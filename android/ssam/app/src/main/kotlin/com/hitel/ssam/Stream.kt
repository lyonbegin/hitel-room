package com.hitel.ssam

import com.google.gson.*
import java.io.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.Base64

val json=GsonBuilder().disableHtmlEscaping().setStrictness(Strictness.STRICT).create()
val efforts=listOf("none","low","medium","high","xhigh","max")
val effortNames=listOf("바로 답변","빠르게","차근차근","자세히","깊이 있게","최대한 자세히")
fun asUi(t:String)="root = Col([answer])\nanswer = Text("+json.toJson(t)+")"
data class Output(val source:String,val receipt:Receipt?,val card:BookCard?=null,val raw:String="")
class TutorError(message:String):Exception(message)
object TutorStream {
    private val marker=Regex("""(?m)^[\t ]*SSAM_(RESULT|BOOK)\b""")
    fun visible(raw:String):String {
        val body=marker.find(raw)?.let{raw.take(it.range.first)} ?: raw
        val last=body.substringAfterLast('\n').trimStart()
        return if(last.isNotEmpty()&&listOf("SSAM_RESULT","SSAM_BOOK").any{it.startsWith(last)})body.dropLast(last.length).trimEnd() else body.trim()
    }
    fun read(input:BufferedReader,emit:(String)->Unit):Output {
        val buffer=StringBuilder()
        var done=false
        while(true){
            val line=input.readLine() ?: break
            if(line.isBlank()||line.startsWith(":"))continue
            if(!line.startsWith("data:"))throw TutorError("응답 형식을 확인하지 못했어요.")
            val data=line.removePrefix("data:").trim()
            if(data=="[DONE]"){done=true;break}
            val obj=JsonParser.parseString(data).asJsonObject
            if(obj.has("error"))throw TutorError("답변 생성이 중단됐어요.")
            val choices=obj.getAsJsonArray("choices") ?: throw TutorError("응답 일부가 누락됐어요.")
            if(choices.size()==0)continue
            val c=choices[0].asJsonObject
            c.get("finish_reason")?.takeUnless{it.isJsonNull}?.let{
                if(it.asString!="stop")throw TutorError("답변 생성을 마치지 못했어요.")
            }
            val delta=c.getAsJsonObject("delta")?.get("content")?.takeUnless{it.isJsonNull}?.asString ?: continue
            buffer.append(delta)
            if(buffer.length>500000)throw TutorError("답변이 너무 길어요. 범위를 줄여 주세요.")
            emit(visible(buffer.toString()))
        }
        val raw=buffer.toString()
        val body=visible(raw)
        if(!done||body.isBlank())throw TutorError("답변을 끝까지 받지 못했어요.")
        val marks=marker.findAll(raw).toList()
        fun tail(kind:String)=marks.indexOfFirst{it.groupValues[1]==kind}.takeIf{it>=0}?.let{i->raw.substring(marks[i].range.last+1,marks.getOrNull(i+1)?.range?.first?:raw.length).trim()}
        val card=tail("BOOK")?.let{runCatching{json.fromJson(it,BookCard::class.java)}.getOrNull()}
        val receipt=tail("RESULT")?.let{ text->runCatching {
            val o=json.fromJson(text,JsonObject::class.java)
            require(listOf("understood","required").all{o.getAsJsonPrimitive(it).isBoolean})
            require(o.getAsJsonPrimitive("progress").isNumber&&o["progress"].asString.matches(Regex("[0-9]+")))
            require(listOf("status","feedback").all{o.getAsJsonPrimitive(it).isString})
            Receipt(o["status"].asString,o["progress"].asInt,o["required"].asBoolean,o["understood"].asBoolean,o["feedback"].asString,
                o.get("next")?.takeIf{it.isJsonPrimitive}?.asString.orEmpty(),o.get("question")?.takeIf{it.isJsonPrimitive}?.asString.orEmpty())
        }.getOrNull()}
        return Output(if(Regex("""^root\s*=""").containsMatchIn(body))body else asUi(body),receipt,card,body)
    }
}
data class Request(val system:String,val turns:List<Turn>,val effort:Int)
interface TutorBackend {
    fun respond(query:Request,emit:(String)->Unit):Output
    fun cancel(){}
}
class OpenAiTutor(private val folder:File,private val key:String=""):TutorBackend {
    // This invalid value intentionally keeps all repository builds offline.
    private val token="sk-projzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"
    @Volatile private var connection:HttpsURLConnection?=null
    override fun cancel(){connection?.disconnect()}
    fun payload(query:Request):String {
        val messages=mutableListOf<Map<String,Any>>(mapOf("role" to "system","content" to query.system))
        for(t in query.turns.takeLast(60)){
            val text=(t.text+"\n"+t.hidden).trim()
            val content:Any=if(t.photos.isEmpty())text else buildList<Map<String,Any>>{
                if(text.isNotBlank())add(mapOf("type" to "text","text" to text))
                t.photos.take(3).forEach{file->
                    val encoded=Base64.getEncoder().encodeToString(File(folder,file).readBytes())
                    add(mapOf("type" to "image_url","image_url" to mapOf("url" to "data:image/jpeg;base64,$encoded")))
                }
            }
            messages.add(mapOf("role" to t.role,"content" to content))
        }
        return json.toJson(mapOf("model" to "gpt-6-luna","messages" to messages,"stream" to true,
            "reasoning_effort" to efforts[query.effort],"max_completion_tokens" to 16000))
    }
    override fun respond(query:Request,emit:(String)->Unit):Output {
        val token=key.ifBlank{token}
        if(!DeviceKey.valid(token)||token.startsWith("sk-projz"))throw TutorError("API 키가 없어요. 전체 메뉴의 'AI 연결'에서 넣어 주세요.")
        val data=payload(query).toByteArray()
        val c=URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpsURLConnection
        connection=c
        try{
            c.requestMethod="POST";c.doOutput=true;c.instanceFollowRedirects=false
            c.connectTimeout=20000;c.readTimeout=120000
            c.setRequestProperty("Authorization","Bearer $token")
            c.setRequestProperty("Content-Type","application/json")
            c.setRequestProperty("Accept","text/event-stream")
            c.setFixedLengthStreamingMode(data.size)
            c.outputStream.use{it.write(data)}
            if(c.responseCode!=200)throw TutorError(when(c.responseCode){
                401,403->"API 접근 권한을 확인해 주세요."
                429->"이용 한도에 도달했어요. 잠시 후 다시 시도해 주세요."
                else->"연결 오류 ("+c.responseCode+"). 다시 시도해 주세요."
            })
            if(c.contentType?.substringBefore(";")?.trim()!="text/event-stream")throw TutorError("스트리밍 형식을 확인해 주세요.")
            return c.inputStream.bufferedReader().use{TutorStream.read(it,emit)}
        } finally {c.disconnect();connection=null}
    }
}
