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
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal data class DirectJob(val id:String,val caseRef:String,val company:String,val title:String,val conditions:String,val deadline:String,val privacyEmail:String,val open:Boolean,val url:String)
internal data class DirectReview(val status:String,val interviewAt:String,val version:Int)
internal data class DirectApplication(val id:String,val name:String,val email:String,val experience:String,val received:Long,val expires:Long,val review:DirectReview,val noticeStatus:String)
internal data class DirectApplications(val total:Int,val offset:Int,val rows:List<DirectApplication>,val mailConfigured:Boolean)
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
        if(method=="PUT"){require(job!=null&&app!=null&&action=="applications"&&payload!=null);builder.addPathSegment("review");builder.addQueryParameter("case_ref",case);require(payload==reviewPayload(payload.get("status").asString,payload.get("interview_at").asString,payload.get("version").asInt))}
        val notice=method=="POST"&&job!=null&&app!=null&&action=="applications"&&payload!=null
        if(notice){val data=payload?:error("missing");builder.addPathSegment("interview-notice");builder.addQueryParameter("case_ref",case);require(data==noticePayload(data.get("version").asInt,data.get("interview_at").asString,data.get("recipient").asString))}
        if(method=="POST"&&job==null){require(action==null&&payload!=null&&payload.get("case_ref").asString==case)}
        else if(method!="PUT"&&!notice){
            require(payload==null);builder.addQueryParameter("case_ref",case)
            if(action=="applications"&&method=="GET"){require(offset in 0..300);builder.addQueryParameter("offset",offset.toString())}
            require((method=="GET"&&job==null&&action==null)||(method=="GET"&&action=="applications"&&app==null)||(method=="POST"&&action=="close")||(method=="DELETE"&&app!=null))
        }
        val b=Request.Builder().url(builder.build()).header("Authorization","Bearer "+token).header("Accept","application/json")
        return when(method){"GET"->b.get().build();"POST"->b.post((payload?.toString()?:"").toRequestBody(media)).build();"DELETE"->b.delete().build();"PUT"->b.put(payload.toString().toRequestBody(media)).build();else->error("unsupported")}
    }
    val reviewStatuses=linkedMapOf("received" to "접수", "review" to "사업주 검토", "interview" to "면접 예정", "hired" to "채용 확정", "closed" to "종료")
    fun reviewPayload(status:String,interview:String,version:Int):JsonObject{
        require(status in reviewStatuses&&version>=0)
        if(status=="interview"){require(interview.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}")));LocalDateTime.parse(interview)}else require(interview.isBlank())
        return JsonObject().apply{addProperty("status",status);addProperty("interview_at",interview);addProperty("version",version)}
    }
    fun noticePayload(version:Int,interview:String,recipient:String):JsonObject{
        require(version>=1&&recipient.length in 5..200&&recipient.count{it=='@'}==1&&recipient.none{it.isWhitespace()||it in "<>,;"})
        reviewPayload("interview",interview,version)
        return JsonObject().apply{addProperty("version",version);addProperty("interview_at",interview);addProperty("recipient",recipient)}
    }
    val noticeStatuses=setOf("none","pending","accepted","uncertain")
    private fun parseReview(o:JsonObject):DirectReview{
        val r=DirectReview(str(o,"status"),str(o,"interview_at"),o.get("version").asInt);reviewPayload(r.status,r.interviewAt,r.version);return r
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
            DirectApplication(id,str(x,"name").take(80),str(x,"email").take(200),str(x,"experience").take(2000),received,expires,parseReview(x.getAsJsonObject("review")),str(x,"notice_status").also{require(it in noticeStatuses)})
        };require(rows.size<=50&&rows.map{it.id}.distinct().size==rows.size&&rows.size<=total)
        return DirectApplications(total,offset,rows,o.get("mail_configured").asBoolean)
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
    suspend fun review(base:String,token:String,case:String,j:DirectJob,id:String,status:String,interview:String,version:Int):DirectReview{
        val r=send(request(base,token,"PUT",case,j.id,"applications",id,payload=reviewPayload(status,interview,version)))
        require(str(r,"id")==id&&str(r,"case_ref")==case&&str(r,"job_id")==j.id)
        return parseReview(r.getAsJsonObject("review")).also{require(it.status==status&&it.interviewAt==interview&&it.version in version..(version+1))}
    }
    suspend fun notifyInterview(base:String,token:String,case:String,j:DirectJob,a:DirectApplication):String{
        require(a.review.status=="interview")
        val payload=noticePayload(a.review.version,a.review.interviewAt,a.email)
        val r=send(request(base,token,"POST",case,j.id,"applications",a.id,payload=payload))
        require(str(r,"id")==a.id&&str(r,"case_ref")==case&&str(r,"job_id")==j.id&&r.get("version").asInt==a.review.version)
        return str(r,"notice_status").also{require(it in noticeStatuses&&it!="none")}
    }
    suspend fun delete(base:String,token:String,case:String,j:DirectJob,id:String){
        val r=send(request(base,token,"DELETE",case,j.id,"applications",id));require(r.get("deleted").asBoolean&&str(r,"id")==id&&str(r,"case_ref")==case&&str(r,"job_id")==j.id)
    }
}
