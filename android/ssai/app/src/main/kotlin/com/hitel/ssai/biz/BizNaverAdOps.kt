package com.hitel.ssai.biz

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BizNaverGroup(val id:String,val name:String,val campaign:String,val pc:String,val mobile:String,val locked:Boolean?,val status:String)
internal data class BizExternalAction(
    val id:String,val caseId:String,val businessRef:String,val account:String,val campaign:String,val template:String,
    val pc:String,val mobile:String,val name:String,val status:String="pending",val remoteId:String="",
    val note:String="",val createdAt:Long=System.currentTimeMillis(),val updatedAt:Long=createdAt,val kind:String?=null,
    val creativeDescription:String?=null,val creativePcUrl:String?=null,val creativeMobileUrl:String?=null,
    val deliveryPreview:DeliveryPreview?=null,val deliveryCap:Long?=null,val campaignBudgetPreview:CampaignBudgetPreview?=null
)
internal data class BizNaverOutcome(val state:String,val remoteId:String="",val note:String="")
/** The provider is fixed, with explicit read/create-empty/pause operations. No generic AI URL or activation command. */
internal object BizNaverAdOps {
    const val base="/ncc/adgroups"
    fun validId(s:String)=s.matches(Regex("[A-Za-z0-9_-]{1,100}"))
    fun validName(s:String)=s.isNotBlank()&&s==s.trim()&&s.length<=30&&s.none{it.isISOControl()}
    fun sign(timestamp:Long,method:String,path:String,secret:String):String{
        require(method in listOf("GET","POST","PUT"))
        require(path==base||path.startsWith("$base/")&&validId(path.removePrefix("$base/")))
        val mac=Mac.getInstance("HmacSHA256").apply{init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8),"HmacSHA256"))}
        return Base64.getEncoder().encodeToString(mac.doFinal("$timestamp.$method.$path".toByteArray(Charsets.UTF_8)))
    }
    fun request(account:String,license:String,secret:String,method:String,path:String,body:JsonObject?=null,now:Long=System.currentTimeMillis()):Request{
        require(account.matches(Regex("[0-9]{1,20}")))
        require(listOf(license,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}})
        val url=BizNaverSearchAds.endpoint+path
        val b=Request.Builder().header("X-Timestamp",now.toString()).header("X-Customer",account)
            .header("X-API-KEY",license).header("X-Signature",sign(now,method,path,secret)).header("Accept","application/json")
        val json="application/json".toMediaType()
        return when(method){
            "GET"->{require(path==base&&body==null);b.url(url).get().build()}
            "POST"->{require(path==base&&body!=null);require(body.keySet()==setOf("name","nccCampaignId","pcChannelId","mobileChannelId"));b.url(url).post(body.toString().toRequestBody(json)).build()}
            "PUT"->{require(path!=base&&body!=null);require(body.get("nccAdgroupId")?.asString==path.removePrefix("$base/")&&body.get("userLock")?.asBoolean==true)
                b.url("$url?fields=userLock").put(body.toString().toRequestBody(json)).build()}
            else->error("unsupported")
        }
    }
    private fun str(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
    fun group(o:JsonObject):BizNaverGroup{
        val lock=o.get("userLock")?.takeIf{it.isJsonPrimitive}?.asJsonPrimitive?.let{
            when{it.isBoolean->it.asBoolean;it.isNumber&&it.asString in listOf("0","1")->it.asInt==1;else->null}
        }
        val id=str(o,"nccAdgroupId");require(validId(id))
        return BizNaverGroup(id,str(o,"name").take(200),str(o,"nccCampaignId"),str(o,"pcChannelId"),str(o,"mobileChannelId"),lock,str(o,"status").take(100))
    }
    fun rawGroups(raw:String):List<JsonObject>{val a=JsonParser.parseString(raw).asJsonArray;require(a.size()<=10000);return a.map{it.asJsonObject}}
    fun matches(g:BizNaverGroup,a:BizExternalAction)=g.campaign==a.campaign&&g.name==a.name&&g.pc==a.pc&&g.mobile==a.mobile
    fun createBody(a:BizExternalAction)=JsonObject().apply{
        require(validName(a.name)&&listOf(a.campaign,a.pc,a.mobile,a.template).all(::validId))
        addProperty("name",a.name);addProperty("nccCampaignId",a.campaign);addProperty("pcChannelId",a.pc);addProperty("mobileChannelId",a.mobile)
    }
    fun pauseBody(raw:JsonObject):JsonObject=raw.deepCopy().apply{addProperty("userLock",true)}
    /** Injectable exchange for deterministic testing. Never retry a POST; after ambiguity do not POST again. */
    fun createEmpty(a:BizExternalAction,exchange:(String,String,JsonObject?)->String):BizNaverOutcome{
        val body=runCatching{createBody(a)}.getOrElse{return BizNaverOutcome("not_sent",note="입력값 오류")}
        val before=runCatching{rawGroups(exchange("GET",base,null)).map(::group)}.getOrElse{return BizNaverOutcome("not_sent",note="사전 조회 실패. 등록 요청 미전송.")}
        val template=before.singleOrNull{it.id==a.template}
        if(template==null||template.campaign!=a.campaign||template.pc!=a.pc||template.mobile!=a.mobile)
            return BizNaverOutcome("not_sent",note="확인한 원본 그룹 정보 변경. 등록 요청 미전송.")
        if(before.any{it.campaign==a.campaign&&it.name==a.name})
            return BizNaverOutcome("not_sent",note="같은 이름의 광고그룹이 존재합니다. 등록 요청 미전송.")
        var id=""
        try{
            // New group contains no keywords or creatives; no activation request follows.
            val response=JsonParser.parseString(exchange("POST",base,body)).asJsonObject
            val created=group(response);id=created.id
            if(!matches(created,a)||before.any{it.id==id})
                return BizNaverOutcome("uncertain",id,"등록 응답의 그룹 정보 불일치. 관리자 화면에서 확인해야 합니다.")
            if(created.locked!=true)exchange("PUT","$base/$id",pauseBody(response))
            val after=rawGroups(exchange("GET",base,null)).map(::group).singleOrNull{it.id==id}
            return if(after!=null&&matches(after,a)&&after.locked==true)BizNaverOutcome("verified_locked",id,"빈 광고그룹 등록 및 OFF 재조회 확인")
            else BizNaverOutcome("uncertain",id,"등록 응답은 받았지만 OFF 상태를 아직 확인하지 못했습니다.")
        }catch(e:Exception){return BizNaverOutcome("uncertain",id,"등록 또는 OFF 처리 결과 미확인. 재등록하지 말고 조회로 확인하세요.")}
    }
    fun reconcile(a:BizExternalAction,exchange:(String,String,JsonObject?)->String):BizNaverOutcome{
        return try{
            val candidates=rawGroups(exchange("GET",base,null)).map(::group).filter{matches(it,a)&&(a.remoteId.isBlank()||it.id==a.remoteId)}
            val g=candidates.singleOrNull()
            if(g!=null&&g.locked==true)BizNaverOutcome(if(a.remoteId.isBlank())"matched_locked" else "verified_locked",g.id,"현재 조회에서 동일 정보의 OFF 그룹 확인")
            else BizNaverOutcome("uncertain",a.remoteId,"일치하는 단일 OFF 그룹을 확인하지 못했습니다. 광고 관리자 확인 필요.")
        }catch(e:Exception){BizNaverOutcome("uncertain",a.remoteId,"대사 조회 실패. 다시 등록하지 마세요.")}
    }
    private fun transport(account:String,license:String,secret:String):(String,String,JsonObject?)->String{
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        return {method,path,body->
            http.newCall(request(account,license,secret,method,path,body)).execute().use{r->
                if(!r.isSuccessful)error("HTTP "+r.code)
                val source=r.body?.source()?:error("empty response")
                if(source.request(2L*1024*1024+1))error("response too large")
                source.readUtf8()
            }
        }
    }
    suspend fun list(account:String,license:String,secret:String):List<BizNaverGroup> = withContext(Dispatchers.IO){
        rawGroups(transport(account,license,secret)("GET",base,null)).map(::group)
    }
    suspend fun create(a:BizExternalAction,license:String,secret:String):BizNaverOutcome=withContext(Dispatchers.IO){createEmpty(a,transport(a.account,license,secret))}
    suspend fun verify(a:BizExternalAction,license:String,secret:String):BizNaverOutcome=withContext(Dispatchers.IO){reconcile(a,transport(a.account,license,secret))}
}
