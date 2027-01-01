package com.hitel.ssai.biz

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** TEXT_45 only, in an OFF group. No activation, deletion, bid or budget mutation. */
internal object BizNaverCreativeOps {
    const val path="/ncc/ads"
    private val chars=Regex("""[~!#$%&():;?=+\-/.,"'a-zA-Z0-9가-힣ㄱ-ㅎㅏ-ㅣ ]+""")
    fun validText(s:String,min:Int,max:Int)=s.length in min..max&&s==s.trim()&&chars.matches(s)
    fun validUrl(s:String):Boolean{
        if(s.length !in 1..1024||s!=s.trim()||s.any{it.isWhitespace()||it.isISOControl()}||!s.startsWith("https://"))return false
        val u=s.toHttpUrlOrNull()?:return false
        return u.username.isEmpty()&&u.password.isEmpty()&&u.host.contains(".")
    }
    fun valid(head:String,desc:String,pc:String,mobile:String)=validText(head,1,15)&&validText(desc,20,45)&&validUrl(pc)&&validUrl(mobile)
    private fun valid(a:BizExternalAction)=a.kind=="creative"&&BizNaverAdOps.validId(a.template)&&valid(a.name,a.creativeDescription.orEmpty(),a.creativePcUrl.orEmpty(),a.creativeMobileUrl.orEmpty())
    private fun str(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
    private fun obj(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonObject}?.asJsonObject?:JsonObject()
    private fun id(o:JsonObject)=str(o,"nccAdId")
    private fun locked(o:JsonObject)=str(o,"userLock") in listOf("true","1")
    private fun matches(o:JsonObject,a:BizExternalAction):Boolean{
        val ad=obj(o,"ad")
        return BizNaverAdOps.validId(id(o))&&str(o,"type")=="TEXT_45"&&str(o,"nccAdgroupId")==a.template&&str(ad,"headline")==a.name&&
            str(ad,"description")==a.creativeDescription&&str(obj(ad,"pc"),"final")==a.creativePcUrl&&str(obj(ad,"mobile"),"final")==a.creativeMobileUrl
    }
    private fun groupOff(a:BizExternalAction,groups:()->List<BizNaverGroup>)=groups().singleOrNull{it.id==a.template&&it.campaign==a.campaign&&it.pc==a.pc&&it.mobile==a.mobile}?.locked==true
    fun body(a:BizExternalAction):JsonObject{
        require(valid(a))
        return JsonObject().apply{
            addProperty("nccAdgroupId",a.template);addProperty("type","TEXT_45")
            add("ad",JsonObject().apply{
                addProperty("headline",a.name);addProperty("description",a.creativeDescription)
                add("pc",JsonObject().apply{addProperty("final",a.creativePcUrl)})
                add("mobile",JsonObject().apply{addProperty("final",a.creativeMobileUrl)})
            })
        }
    }
    fun create(a:BizExternalAction,groups:()->List<BizNaverGroup>,exchange:(String,String,JsonObject?)->String):BizNaverOutcome{
        if(!valid(a))return BizNaverOutcome("not_sent",note="소재 입력값 오류")
        val before=try{
            if(!groupOff(a,groups))return BizNaverOutcome("not_sent",note="광고그룹 OFF 미확인")
            BizNaverAdOps.rawGroups(exchange("GET",path,null))
        }catch(e:Exception){return BizNaverOutcome("not_sent",note="사전 조회 실패")}
        if(before.any{matches(it,a)})return BizNaverOutcome("not_sent",note="동일 소재가 이미 존재합니다.")
        var createdId=""
        try{
            if(!groupOff(a,groups))return BizNaverOutcome("not_sent",note="광고그룹 상태 변경")
            val created=JsonParser.parseString(exchange("POST",path,body(a))).asJsonObject
            createdId=id(created).takeIf{BizNaverAdOps.validId(it)}.orEmpty()
            if(!matches(created,a)||before.any{id(it)==createdId})return BizNaverOutcome("uncertain",createdId,"등록 응답 불일치. 관리자 확인 필요")
            if(!locked(created))exchange("PUT","$path/$createdId",created.deepCopy().apply{addProperty("userLock",true)})
            return verify(a.copy(remoteId=createdId),groups,exchange)
        }catch(e:Exception){return BizNaverOutcome("uncertain",createdId,"소재 등록/OFF 결과 미확인. 재등록하지 마세요.")}
    }
    fun verify(a:BizExternalAction,groups:()->List<BizNaverGroup>,exchange:(String,String,JsonObject?)->String):BizNaverOutcome{
        return try{
            require(valid(a))
            val row=BizNaverAdOps.rawGroups(exchange("GET",path,null)).singleOrNull{matches(it,a)&&(a.remoteId.isBlank()||id(it)==a.remoteId)}
            if(row!=null&&locked(row)&&groupOff(a,groups))BizNaverOutcome(if(a.remoteId.isBlank())"matched_locked" else "verified_locked",id(row),"소재 및 그룹 OFF 재조회 확인")
            else BizNaverOutcome("uncertain",a.remoteId,"소재와 그룹의 OFF 상태 미확인")
        }catch(e:Exception){BizNaverOutcome("uncertain",a.remoteId,"소재 조회 대사 실패")}
    }
    fun request(a:BizExternalAction,license:String,secret:String,method:String,route:String,payload:JsonObject?,now:Long=System.currentTimeMillis()):Request{
        require(valid(a)&&a.account.matches(Regex("[0-9]{1,20}")))
        require(listOf(license,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}})
        require(method in listOf("GET","POST","PUT"))
        val url=(BizNaverSearchAds.endpoint+route).toHttpUrl().newBuilder()
        when(method){
            "GET"->{require(route==path&&payload==null);url.addQueryParameter("nccAdgroupId",a.template)}
            "POST"->{require(route==path&&payload==body(a))}
            "PUT"->{require(payload!=null&&matches(payload,a)&&locked(payload)&&route=="$path/"+id(payload));url.addQueryParameter("fields","userLock")}
        }
        val mac=Mac.getInstance("HmacSHA256").apply{init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8),"HmacSHA256"))}
        val signature=Base64.getEncoder().encodeToString(mac.doFinal("$now.$method.$route".toByteArray(Charsets.UTF_8)))
        val b=Request.Builder().url(url.build()).header("X-Timestamp",now.toString()).header("X-Customer",a.account)
            .header("X-API-KEY",license).header("X-Signature",signature).header("Accept","application/json")
        return if(method=="GET")b.get().build() else b.method(method,payload.toString().toRequestBody("application/json".toMediaType())).build()
    }
    private suspend fun execute(a:BizExternalAction,license:String,secret:String,write:Boolean):BizNaverOutcome=withContext(Dispatchers.IO){
        val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        fun read(r:Request):String=client.newCall(r).execute().use{response->
            check(response.isSuccessful);val source=response.body?.source()?:error("empty response")
            check(!source.request(2L*1024*1024+1));source.readUtf8()
        }
        val groups={BizNaverAdOps.rawGroups(read(BizNaverAdOps.request(a.account,license,secret,"GET",BizNaverAdOps.base))).map(BizNaverAdOps::group)}
        val exchange:(String,String,JsonObject?)->String={method,route,payload->read(request(a,license,secret,method,route,payload))}
        if(write)create(a,groups,exchange) else verify(a,groups,exchange)
    }
    suspend fun create(a:BizExternalAction,license:String,secret:String)=execute(a,license,secret,true)
    suspend fun verify(a:BizExternalAction,license:String,secret:String)=execute(a,license,secret,false)
}
