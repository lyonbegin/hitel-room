package com.hitel.ssam

import com.google.gson.*
import java.io.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

val json=GsonBuilder().disableHtmlEscaping().setStrictness(Strictness.STRICT).create()
val efforts=listOf("none","low","medium","high","xhigh","max")
val effortNames=listOf("바로 답변","빠르게","차근차근","자세히","깊이 있게","최대한 자세히")
fun asUi(t:String)="root = Col([answer])\nanswer = Text("+json.toJson(t)+")"
data class Output(val source:String,val receipt:Receipt?,val card:BookCard?=null,val raw:String="",val hidden:String="")
class TutorError(message:String):Exception(message)
object TutorStream {
    private val marker=Regex("SSAM_(RESULT|BOOK)\\b")
    private class Seg(val kind:String,val from:Int,val to:Int,val text:String)
    /** 앱이 읽을 기록(SSAM_RESULT, SSAM_BOOK)의 자리. 줄 맨 앞이 아니라 화면에 그릴 글 안에 적어도 찾는다 */
    private fun segs(raw:String):List<Seg>{
        val out=mutableListOf<Seg>();var from=0
        while(true){
            val m=marker.find(raw,from)?:break
            var k=m.range.last+1;while(k<raw.length&&(raw[k].isWhitespace()||raw[k] in ":`*="||raw[k]=='\\'&&raw.getOrNull(k+1)=='n')){k+=if(raw[k]=='\\')2 else 1}
            var end=raw.length;var text=""
            if(k<raw.length&&raw[k]=='{'){var depth=0;for(x in k until raw.length){if(raw[x]=='{')depth++ else if(raw[x]=='}'&&--depth==0){end=x+1;break}};text=raw.substring(k,end)}
            else if(k<raw.length)end=raw.indexOf('\n',m.range.first).let{if(it<0)raw.length else it}
            out+=Seg(m.groupValues[1],m.range.first,end,text);from=end
        }
        return out
    }
    fun visible(raw:String):String {
        val b=StringBuilder();var at=0
        for(x in segs(raw)){b.append(raw,at,x.from);while(b.isNotEmpty()&&b.last() in "`* \t")b.setLength(b.length-1);while(b.endsWith("\\n"))b.setLength(b.length-2);at=x.to;while(at<raw.length&&raw[at] in "`*")at++}
        b.append(raw,at,raw.length)
        val body=b.toString().replace(Regex("SSAM_?[A-Z]*$"),"")
        val last=body.substringAfterLast('\n').trimStart()
        return if(last.isNotEmpty()&&listOf("SSAM_RESULT","SSAM_BOOK").any{it.startsWith(last)})body.dropLast(last.length).trimEnd() else body.trim()
    }
    private fun data(text:String)=runCatching{json.fromJson(text,JsonObject::class.java)}.getOrNull()?:runCatching{json.fromJson(text.replace("\\\"","\"").replace("\\n"," "),JsonObject::class.java)}.getOrNull()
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
        val all=segs(raw)
        val card=all.firstOrNull{it.kind=="BOOK"}?.let{x->data(x.text)?.let{o->runCatching{json.fromJson(o,BookCard::class.java)}.getOrNull()}}
        val receipt=all.lastOrNull{it.kind=="RESULT"}?.let{x->runCatching {
            val o=data(x.text)!!
            require(listOf("understood","required").all{o.getAsJsonPrimitive(it).isBoolean})
            require(o.getAsJsonPrimitive("progress").isNumber&&o["progress"].asString.matches(Regex("[0-9]+")))
            require(listOf("status","feedback").all{o.getAsJsonPrimitive(it).isString})
            Receipt(o["status"].asString,o["progress"].asInt,o["required"].asBoolean,o["understood"].asBoolean,o["feedback"].asString,
                o.get("next")?.takeIf{it.isJsonPrimitive}?.asString.orEmpty(),o.get("question")?.takeIf{it.isJsonPrimitive}?.asString.orEmpty(),o.get("answer")?.takeIf{it.isJsonPrimitive}?.asString.orEmpty().trim().take(300))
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
