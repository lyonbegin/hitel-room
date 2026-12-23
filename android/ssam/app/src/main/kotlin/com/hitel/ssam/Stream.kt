package com.hitel.ssam

import com.google.gson.*
import java.io.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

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
        var ended=false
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
                ended=true
            }
            val delta=c.getAsJsonObject("delta")?.get("content")?.takeUnless{it.isJsonNull}?.asString ?: continue
            buffer.append(delta)
            if(buffer.length>500000)throw TutorError("답변이 너무 길어요. 범위를 줄여 주세요.")
            emit(visible(buffer.toString()))
        }
        return finish(buffer.toString(),done||ended)
    }
    /** Claude의 스트림: 조각의 종류가 줄마다 적혀 온다 */
    fun readClaude(input:BufferedReader,emit:(String)->Unit):Output {
        val buffer=StringBuilder()
        var done=false
        while(!done){
            val line=input.readLine() ?: break
            if(!line.startsWith("data:"))continue
            val o=JsonParser.parseString(line.removePrefix("data:").trim()).asJsonObject
            when(o.get("type")?.asString){
                "content_block_delta"->{
                    val d=o.getAsJsonObject("delta")
                    if(d?.get("type")?.asString=="text_delta"){
                        buffer.append(d.get("text").asString)
                        if(buffer.length>500000)throw TutorError("답변이 너무 길어요. 범위를 줄여 주세요.")
                        emit(visible(buffer.toString()))
                    }
                }
                "message_delta"->o.getAsJsonObject("delta")?.get("stop_reason")?.takeUnless{it.isJsonNull}?.asString?.let{
                    if(it=="refusal")throw TutorError("Claude가 이 질문에는 답하지 않았어요. 다르게 물어봐 주세요.")
                    if(it!="end_turn"&&it!="stop_sequence")throw TutorError("답변 생성을 마치지 못했어요.")
                }
                "message_stop"->done=true
                "error"->throw TutorError("답변 생성이 중단됐어요.")
            }
        }
        return finish(buffer.toString(),done)
    }
    fun finish(raw:String,done:Boolean):Output {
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
/** brief: 폰 안의 작은 모델에게 주는 짧은 지시문 */
data class Request(val system:String,val turns:List<Turn>,val effort:Int,val brief:String="")
interface TutorBackend {
    fun respond(query:Request,emit:(String)->Unit):Output
    fun cancel(){}
}
/** OpenAI와, 같은 형식을 받는 Gemini */
class OpenAiTutor(private val folder:File,private val key:String="",private val kind:AiKind=AiKind.BASE,private val model:String=kind.model):TutorBackend {
    @Volatile private var connection:HttpsURLConnection?=null
    override fun cancel(){connection?.disconnect()}
    fun payload(query:Request):String {
        val messages=mutableListOf<Map<String,Any>>(mapOf("role" to "system","content" to query.system))
        for(t in query.turns.takeLast(60)){
            val text=(t.text+"\n"+t.hidden).trim()
            val content:Any=if(t.photos.isEmpty())text else buildList<Map<String,Any>>{
                if(text.isNotBlank())add(mapOf("type" to "text","text" to text))
                t.photos.take(3).forEach{file->add(mapOf("type" to "image_url","image_url" to mapOf("url" to "data:image/jpeg;base64,"+photoData(folder,file))))}
            }
            messages.add(mapOf("role" to t.role,"content" to content))
        }
        val effort=efforts[query.effort]
        val body=mutableMapOf<String,Any>("model" to model,"messages" to messages,"stream" to true)
        if(kind==AiKind.GEMINI)body["reasoning_effort"]=when(effort){"none"->"low";"xhigh","max"->"high";else->effort}
        else{body["reasoning_effort"]=effort;body["max_completion_tokens"]=16000}
        return json.toJson(body)
    }
    override fun respond(query:Request,emit:(String)->Unit):Output {
        if(!aiKeyFits(kind,key))throw TutorError(if(kind==AiKind.BASE)"기본 AI가 아직 이어지지 않았어요. AI 설정에서 내 키를 넣어 주세요." else kind.title.removePrefix("내 ")+" 키가 없어요. AI 설정에서 넣어 주세요.")
        val data=payload(query).toByteArray()
        val c=URL(if(kind==AiKind.GEMINI)"https://generativelanguage.googleapis.com/v1beta/openai/chat/completions" else "https://api.openai.com/v1/chat/completions").openConnection() as HttpsURLConnection
        connection=c
        try{
            c.requestMethod="POST";c.doOutput=true;c.instanceFollowRedirects=false
            c.connectTimeout=20000;c.readTimeout=120000
            c.setRequestProperty("Authorization","Bearer $key")
            c.setRequestProperty("Content-Type","application/json")
            c.setRequestProperty("Accept","text/event-stream")
            c.setFixedLengthStreamingMode(data.size)
            c.outputStream.use{it.write(data)}
            if(c.responseCode!=200)throw TutorError(aiProblem(kind,c.responseCode))
            if(c.contentType?.substringBefore(";")?.trim()!="text/event-stream")throw TutorError("스트리밍 형식을 확인해 주세요.")
            return c.inputStream.bufferedReader().use{TutorStream.read(it,emit)}
        } finally {c.disconnect();connection=null}
    }
}
