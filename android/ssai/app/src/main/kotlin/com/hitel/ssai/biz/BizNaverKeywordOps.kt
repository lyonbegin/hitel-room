package com.hitel.ssai.biz

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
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

/** One keyword at a time, in a verified OFF Powerlink group. Never activates ads. */
internal object BizNaverKeywordOps {
    const val path="/ncc/keywords"
    fun validKeyword(s:String)=s.length in 1..50&&s==s.trim()&&s.none{it.isISOControl()}
    private fun str(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
    private fun locked(o:JsonObject)=str(o,"userLock") in listOf("true","1")
    private fun matches(o:JsonObject,a:BizExternalAction)=str(o,"nccAdgroupId")==a.template&&str(o,"keyword")==a.name&&BizNaverAdOps.validId(str(o,"nccKeywordId"))
    private fun id(o:JsonObject)=str(o,"nccKeywordId")
    private fun groupOff(a:BizExternalAction,groups:()->List<BizNaverGroup>)=groups().singleOrNull{it.id==a.template&&it.campaign==a.campaign&&it.pc==a.pc&&it.mobile==a.mobile}?.locked==true
    private fun array(o:JsonObject)=JsonArray().apply{add(o)}
    fun create(a:BizExternalAction,groups:()->List<BizNaverGroup>,exchange:(String,JsonArray?)->List<JsonObject>):BizNaverOutcome{
        if(a.kind!="keyword"||!validKeyword(a.name)||!BizNaverAdOps.validId(a.template))return BizNaverOutcome("not_sent",note="키워드 입력 오류")
        val before=try{
            if(!groupOff(a,groups))return BizNaverOutcome("not_sent",note="광고그룹 OFF 미확인")
            exchange("GET",null)
        }catch(e:Exception){return BizNaverOutcome("not_sent",note="사전 조회 실패")}
        if(before.any{str(it,"keyword").equals(a.name,ignoreCase=true)})return BizNaverOutcome("not_sent",note="동일 키워드가 존재합니다.")
        var createdId=""
        try{
            if(!groupOff(a,groups))return BizNaverOutcome("not_sent",note="광고그룹 상태 변경")
            val created=exchange("POST",array(JsonObject().apply{addProperty("keyword",a.name)})).single()
            if(!matches(created,a)||before.any{id(it)==id(created)})return BizNaverOutcome("uncertain",note="등록 응답 불일치")
            createdId=id(created)
            exchange("PUT",array(created.deepCopy().apply{addProperty("userLock",true)}))
            return verify(a.copy(remoteId=createdId),groups,exchange)
        }catch(e:Exception){return BizNaverOutcome("uncertain",createdId,"등록/OFF 결과 미확인. 재등록하지 마세요.")}
    }
    fun verify(a:BizExternalAction,groups:()->List<BizNaverGroup>,exchange:(String,JsonArray?)->List<JsonObject>):BizNaverOutcome{
        return try{
            require(a.kind=="keyword")
            val row=exchange("GET",null).singleOrNull{matches(it,a)&&(a.remoteId.isBlank()||id(it)==a.remoteId)}
            if(row!=null&&locked(row)&&groupOff(a,groups))BizNaverOutcome(if(a.remoteId.isBlank())"matched_locked" else "verified_locked",id(row),"키워드 및 그룹 OFF 재조회 확인")
            else BizNaverOutcome("uncertain",a.remoteId,"키워드와 그룹의 OFF 상태를 확인하지 못했습니다.")
        }catch(e:Exception){BizNaverOutcome("uncertain",a.remoteId,"조회 대사 실패")}
    }
    fun request(a:BizExternalAction,license:String,secret:String,method:String,body:JsonArray?,now:Long=System.currentTimeMillis()):Request{
        require(a.kind=="keyword"&&a.account.matches(Regex("[0-9]{1,20}"))&&BizNaverAdOps.validId(a.template)&&validKeyword(a.name))
        require(listOf(license,secret).all{it.length in 1..512&&it.all{c->c.code in 33..126}})
        require(method in listOf("GET","POST","PUT"))
        val url=(BizNaverSearchAds.endpoint+path).toHttpUrl().newBuilder()
        if(method=="PUT"){
            val item=body?.singleOrNull()?.asJsonObject?:error("missing keyword")
            require(matches(item,a)&&locked(item));url.addQueryParameter("fields","userLock")
        }else{
            url.addQueryParameter("nccAdgroupId",a.template)
            if(method=="GET")require(body==null)
            else{val item=body?.singleOrNull()?.asJsonObject?:error("missing keyword");require(item.keySet()==setOf("keyword")&&str(item,"keyword")==a.name)}
        }
        val mac=Mac.getInstance("HmacSHA256").apply{init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8),"HmacSHA256"))}
        val signature=Base64.getEncoder().encodeToString(mac.doFinal("$now.$method.$path".toByteArray(Charsets.UTF_8)))
        val b=Request.Builder().url(url.build()).header("X-Timestamp",now.toString()).header("X-Customer",a.account)
            .header("X-API-KEY",license).header("X-Signature",signature).header("Accept","application/json")
        return if(method=="GET")b.get().build() else b.method(method,body.toString().toRequestBody("application/json".toMediaType())).build()
    }
    private suspend fun execute(a:BizExternalAction,license:String,secret:String,write:Boolean):BizNaverOutcome=withContext(Dispatchers.IO){
        val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        fun read(r:Request):String=client.newCall(r).execute().use{response->
            check(response.isSuccessful);val source=response.body?.source()?:error("empty response")
            check(!source.request(2L*1024*1024+1));source.readUtf8()
        }
        val groups={BizNaverAdOps.rawGroups(read(BizNaverAdOps.request(a.account,license,secret,"GET",BizNaverAdOps.base))).map(BizNaverAdOps::group)}
        val exchange:(String,JsonArray?)->List<JsonObject> = {method,body->BizNaverAdOps.rawGroups(read(request(a,license,secret,method,body)))}
        if(write)create(a,groups,exchange) else verify(a,groups,exchange)
    }
    suspend fun create(a:BizExternalAction,license:String,secret:String)=execute(a,license,secret,true)
    suspend fun verify(a:BizExternalAction,license:String,secret:String)=execute(a,license,secret,false)
}
