package com.hitel.ssai.biz

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal data class DirectJob(val id:String,val caseRef:String,val company:String,val title:String,val conditions:String,val deadline:String,val privacyEmail:String,val open:Boolean,val url:String)
internal data class DirectApplication(val id:String,val name:String,val email:String,val experience:String,val received:Long,val expires:Long)
internal data class DirectApplications(val total:Int,val offset:Int,val rows:List<DirectApplication>)
internal object BizDirectHire {
    private val idPattern=Regex("[A-Za-z0-9_-]{16,80}")
    private val media="application/json".toMediaType()
    private val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(35,TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
    fun validId(id:String)=idPattern.matches(id)
    fun origin(raw:String):HttpUrl{
        val u=raw.trim().toHttpUrl()
        require(u.isHttps&&u.encodedUsername.isEmpty()&&u.encodedPassword.isEmpty()&&u.encodedPath=="/"&&u.query==null&&u.fragment==null)
        return u
    }
    fun publishPayload(case:String,company:String,title:String,conditions:String,contact:String,deadline:String):JsonObject{
        require(validId(case)&&company.isNotBlank()&&company.length<=120&&title.isNotBlank()&&title.length<=120&&conditions.isNotBlank()&&conditions.length<=4000)
        require(contact.length in 5..200&&contact.count{it=='@'}==1&&contact.none{it.isWhitespace()||it=='<'||it=='>'})
        require(BizCommon.validDate(deadline))
        val today=LocalDate.now(ZoneId.of("Asia/Seoul"));val end=LocalDate.parse(deadline)
        require(!end.isBefore(today)&&!end.isAfter(today.plusDays(90)))
        return JsonObject().apply{addProperty("case_ref",case);addProperty("company",company.trim());addProperty("title",title.trim());addProperty("conditions",conditions.trim());addProperty("privacy_email",contact.trim());addProperty("deadline",deadline)}
    }
    fun request(base:String,token:String,method:String,case:String,job:String?=null,action:String?=null,app:String?=null,offset:Int=0,payload:JsonObject?=null):Request{
        require(token.length in 32..512&&token.all{it.code in 33..126}&&validId(case))
        val builder=origin(base).newBuilder().addPathSegments("v1/jobs")
        if(job!=null){require(validId(job));builder.addPathSegment(job)}
        if(action!=null){require(job!=null&&action in listOf("close","applications"));builder.addPathSegment(action)}
        if(app!=null){require(action=="applications"&&validId(app));builder.addPathSegment(app)}
        if(method=="POST"&&job==null){require(action==null&&payload!=null&&payload.get("case_ref").asString==case)}
        else{
            require(payload==null);builder.addQueryParameter("case_ref",case)
            if(action=="applications"&&method=="GET"){require(offset in 0..300);builder.addQueryParameter("offset",offset.toString())}
            require((method=="GET"&&job==null&&action==null)||(method=="GET"&&action=="applications"&&app==null)||(method=="POST"&&action=="close")||(method=="DELETE"&&app!=null))
        }
        val b=Request.Builder().url(builder.build()).header("Authorization","Bearer "+token).header("Accept","application/json")
        return when(method){"GET"->b.get().build();"POST"->b.post((payload?.toString()?:"").toRequestBody(media)).build();"DELETE"->b.delete().build();else->error("unsupported")}
    }
    private fun str(o:JsonObject,k:String)=o.get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString?:error("response")
    fun job(o:JsonObject,base:String,case:String):DirectJob{
        val id=str(o,"id");require(validId(id)&&str(o,"case_ref")==case)
        val url=str(o,"url")
        require(url.toHttpUrl()==origin(base).newBuilder().addPathSegment("jobs").addPathSegment(id).build())
        return DirectJob(id,case,str(o,"company").take(120),str(o,"title").take(120),str(o,"conditions").take(4000),str(o,"deadline"),str(o,"privacy_email").take(200),o.get("open").asBoolean,url)
    }
    fun applications(o:JsonObject,case:String,job:String,offset:Int):DirectApplications{
        require(str(o,"job_id")==job&&str(o,"case_ref")==case&&o.get("offset").asInt==offset)
        val total=o.get("total").asInt;require(total in 0..300)
        val rows=o.getAsJsonArray("applications").map{v->
            val x=v.asJsonObject;val id=str(x,"id");require(validId(id))
            val received=x.get("received").asLong;val expires=x.get("expires").asLong;require(received>0&&expires>received)
            DirectApplication(id,str(x,"name").take(80),str(x,"email").take(200),str(x,"experience").take(2000),received,expires)
        };require(rows.size<=50&&rows.map{it.id}.distinct().size==rows.size&&rows.size<=total)
        return DirectApplications(total,offset,rows)
    }
    private suspend fun send(r:Request):JsonObject=withContext(Dispatchers.IO){
        http.newCall(r).execute().use{response->
            if(!response.isSuccessful)error("HTTP "+response.code)
            val source=response.body?.source()?:error("empty")
            require(!source.request(2L*1024*1024+1))
            JsonParser.parseString(source.readUtf8()).asJsonObject
        }
    }
    suspend fun lookup(base:String,token:String,case:String):DirectJob?{
        val x=send(request(base,token,"GET",case)).get("job")?:error("response")
        return if(x.isJsonNull)null else job(x.asJsonObject,base,case)
    }
    suspend fun publish(base:String,token:String,case:String,payload:JsonObject):DirectJob=job(send(request(base,token,"POST",case,payload=payload)),base,case)
    suspend fun close(base:String,token:String,case:String,j:DirectJob):DirectJob=job(send(request(base,token,"POST",case,j.id,"close")),base,case).also{require(it.id==j.id&&!it.open)}
    suspend fun list(base:String,token:String,case:String,j:DirectJob,offset:Int):DirectApplications=applications(send(request(base,token,"GET",case,j.id,"applications",offset=offset)),case,j.id,offset)
    suspend fun delete(base:String,token:String,case:String,j:DirectJob,id:String){
        val r=send(request(base,token,"DELETE",case,j.id,"applications",id));require(r.get("deleted").asBoolean&&str(r,"id")==id&&str(r,"case_ref")==case&&str(r,"job_id")==j.id)
    }
}
