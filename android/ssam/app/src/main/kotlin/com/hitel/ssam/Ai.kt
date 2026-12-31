package com.hitel.ssam

// 1:1 쌤이 쓸 AI. 고르지 않으면 쌤이 주는 기본 AI를 쓰고, 내 키를 넣은 AI나 폰 안의 Gemma로 바꿀 수 있다.
// 고른 AI가 실패하면 이유를 보여 준다. 다른 AI로 몰래 바꾸지 않는다
import android.content.Context
import androidx.compose.runtime.*
import com.google.gson.*
import kotlinx.coroutines.*
import java.io.*
import java.net.URL
import java.util.Base64
import javax.net.ssl.HttpsURLConnection

/** cloud: 내 키를 넣어 쓰는 것. model: '자동'일 때 쓰는 모델 */
enum class AiKind(val id:String,val title:String,val detail:String,val model:String="",val cloud:Boolean=false,val prefix:String=""){
    BASE("base","쌤 기본 제공","바로 쓸 수 있어요.","gpt-6-luna"),
    OPENAI("openai","내 OpenAI","내 API 키로 써요.","gpt-6-luna",true,"sk-"),
    CLAUDE("claude","내 Claude","내 API 키로 써요.","claude-sonnet-5-6",true,"sk-ant-"),
    GEMINI("gemini","내 Gemini","내 API 키로 써요.","gemini-3.8-flash",true),
    GEMMA("gemma","폰 안의 Gemma","마을의 몬과 새 책 만들기에 써요.")
}
fun aiKeyFits(k:AiKind,key:String)=key.length>=20&&key.none{it.isWhitespace()}&&key.startsWith(k.prefix)&&!(k!=AiKind.CLAUDE&&key.startsWith("sk-ant-"))

object Ai {
    var kind by mutableStateOf(AiKind.BASE)
        private set
    private val picked=mutableStateMapOf<AiKind,String>()
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_ai",0)
    fun check(c:Context){
        val kept=prefs(c).getString("kind",null)
        // 예전 버전에서 넣어 둔 OpenAI 키는 그대로 이어서 쓴다
        // 1:1 쌤은 API로만 대화한다. 예전에 폰 안의 Gemma를 골랐던 사람은 기본 AI로 돌아온다
        kind=AiKind.entries.find{it.id==kept&&it!=AiKind.GEMMA}?:if(DeviceKey.load(c).isNotEmpty())AiKind.OPENAI else AiKind.BASE
        for(k in AiKind.entries)if(k.cloud)picked[k]=prefs(c).getString("model-"+k.id,"").orEmpty()
    }
    fun choose(c:Context,k:AiKind){kind=k;prefs(c).edit().putString("kind",k.id).commit()}
    /** 비어 있으면 자동 */
    fun picked(k:AiKind)=picked[k].orEmpty()
    fun model(k:AiKind)=picked(k).ifEmpty{k.model}
    fun chooseModel(c:Context,k:AiKind,model:String){picked[k]=model;prefs(c).edit().putString("model-"+k.id,model).apply()}
    fun tutor(c:Context,folder:File):TutorBackend{
        check(c)
        if(!Cloud.offers(kind))return Refuse("지금은 ${kind.title}를 쓸 수 없어요. AI 설정에서 다른 AI를 골라 주세요.")
        return Counted(kind.id,when(kind){
            AiKind.BASE->BaseTutor(folder)
            AiKind.OPENAI,AiKind.GEMINI->OpenAiTutor(folder,DeviceKey.load(c,kind.id),kind,model(kind))
            AiKind.CLAUDE->ClaudeTutor(folder,DeviceKey.load(c,kind.id),model(kind))
            AiKind.GEMMA->{Gemma.check(c);GemmaTutor(c.applicationContext,folder)}
        })
    }

    /** 이 키로 쓸 수 있는 모델 이름. 목록만 물어보므로 요금이 들지 않는다 */
    fun models(k:AiKind,key:String):List<String>{
        val c=URL(when(k){
            AiKind.CLAUDE->"https://api.anthropic.com/v1/models?limit=100"
            AiKind.GEMINI->"https://generativelanguage.googleapis.com/v1beta/models?pageSize=200"
            else->"https://api.openai.com/v1/models"
        }).openConnection() as HttpsURLConnection
        try{
            c.connectTimeout=12000;c.readTimeout=20000;c.instanceFollowRedirects=false
            when(k){
                AiKind.CLAUDE->{c.setRequestProperty("x-api-key",key);c.setRequestProperty("anthropic-version","2023-06-01")}
                AiKind.GEMINI->c.setRequestProperty("x-goog-api-key",key)
                else->c.setRequestProperty("Authorization","Bearer $key")
            }
            val code=c.responseCode
            if(code!=200)throw TutorError(aiProblem(k,code,true))
            return aiModels(k,c.inputStream.bufferedReader().use{it.readText()})
        }finally{c.disconnect()}
    }
}
private val oldGpt=Regex("audio|image|realtime|transcribe|tts|search|codex|instruct|chat|-pro")
fun aiModels(k:AiKind,body:String):List<String>{
    val o=JsonParser.parseString(body).asJsonObject
    fun rows(name:String)=o.getAsJsonArray(name)?.map{it.asJsonObject}.orEmpty()
    return when(k){
        AiKind.GEMINI->rows("models").filter{m->m.getAsJsonArray("supportedGenerationMethods")?.any{it.asString=="generateContent"}==true}
            .map{it["name"].asString.removePrefix("models/")}.filter{it.startsWith("gemini-")&&!Regex("image|tts|audio|live|embedding|robotics|computer").containsMatchIn(it)}
        AiKind.CLAUDE->rows("data").map{it["id"].asString}.filter{it.startsWith("claude-")}
        else->rows("data").map{it["id"].asString}.filter{Regex("^gpt-([5-9]|\\d\\d)").containsMatchIn(it)&&!oldGpt.containsMatchIn(it)}
    }.distinct().sortedDescending()
}
fun aiProblem(k:AiKind,code:Int,asking:Boolean=false)=when(code){
    400->if(asking)"키가 올바른지 확인해 주세요." else "고른 모델이 요청을 받지 않았어요. AI 설정에서 모델을 '자동'으로 바꿔 보세요."
    401,403->if(k==AiKind.BASE)"기본 AI를 쓸 수 없어요. AI 설정을 확인해 주세요." else "키가 올바르지 않거나 권한이 없어요. AI 설정에서 확인해 주세요."
    404->"고른 모델을 찾지 못했어요. AI 설정에서 다른 모델을 골라 주세요."
    429->"이용 한도에 도달했어요. 잠시 후 다시 시도해 주세요."
    else->"연결 오류 ($code). 다시 시도해 주세요."
}
private class Refuse(private val why:String):TutorBackend{override fun respond(query:Request,emit:(String)->Unit):Output=throw TutorError(why)}
/** 관리 화면에서 볼 수 있게 몇 번 답했는지만 알린다. 대화 내용은 보내지 않는다 */
private class Counted(private val id:String,private val real:TutorBackend):TutorBackend{
    @Volatile private var stopped=false
    override fun cancel(){stopped=true;real.cancel()}
    override fun respond(query:Request,emit:(String)->Unit):Output{
        var ok=false
        try{return real.respond(query,emit).also{ok=true}}finally{if(!stopped&&id!=AiKind.BASE.id)Cloud.used(id,ok)}
    }
}
/** 쌤 기본 제공: 쌤 서버가 AI를 대신 부르고 답만 흘려보낸다. 로그인하지 않아도 쓴다. 횟수는 서버가 센다 */
class BaseTutor(private val folder:File):TutorBackend{
    @Volatile private var connection:java.net.HttpURLConnection?=null
    override fun cancel(){connection?.disconnect()}
    override fun respond(query:Request,emit:(String)->Unit):Output{
        val data=OpenAiTutor(folder).payload(query).toByteArray()
        val c:java.net.HttpURLConnection
        val code=try{
            c=Cloud.open("/v1/ai/chat");connection=c
            c.requestMethod="POST";c.doOutput=true;c.connectTimeout=20000;c.readTimeout=120000
            if(query.effort>=2)c.readTimeout=600000
            c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","text/event-stream")
            c.setFixedLengthStreamingMode(data.size);c.outputStream.use{it.write(data)};c.responseCode
        }catch(e:IOException){connection?.disconnect();connection=null;throw TutorError("쌤 서버에 연결하지 못했어요. 인터넷을 확인해 주세요.")}
        try{
            if(code!=200)throw TutorError(runCatching{JsonParser.parseString(c.errorStream.use{it.readBytes().decodeToString()}).asJsonObject["error"].asString}.getOrDefault(aiProblem(AiKind.BASE,code)))
            return c.inputStream.bufferedReader().use{TutorStream.read(it,emit)}
        }finally{c.disconnect();connection=null}
    }
}
internal fun photoData(folder:File,name:String):String=Base64.getEncoder().encodeToString(File(folder,name).readBytes())

class ClaudeTutor(private val folder:File,private val key:String,private val model:String):TutorBackend {
    @Volatile private var connection:HttpsURLConnection?=null
    override fun cancel(){connection?.disconnect()}
    fun payload(query:Request):String{
        val rows=mutableListOf<Map<String,Any>>()
        for(t in query.turns.takeLast(60).dropWhile{it.role!="user"}){
            val text=(t.text+"\n"+t.hidden).trim()
            val parts=mutableListOf<Map<String,Any>>()
            t.photos.take(3).forEach{f->parts.add(mapOf("type" to "image","source" to mapOf("type" to "base64","media_type" to "image/jpeg","data" to photoData(folder,f))))}
            if(text.isNotEmpty())parts.add(mapOf("type" to "text","text" to text))
            if(parts.isNotEmpty())rows.add(mapOf("role" to t.role,"content" to parts))
        }
        val effort=efforts[query.effort].let{if(it=="none")"low" else it}
        return json.toJson(mapOf("model" to model,"max_tokens" to 16000,"system" to query.system,"messages" to rows,"stream" to true,"output_config" to mapOf("effort" to effort)))
    }
    override fun respond(query:Request,emit:(String)->Unit):Output{
        if(!aiKeyFits(AiKind.CLAUDE,key))throw TutorError("Claude 키가 없어요. AI 설정에서 넣어 주세요.")
        val data=payload(query).toByteArray()
        val c=URL("https://api.anthropic.com/v1/messages").openConnection() as HttpsURLConnection
        connection=c
        try{
            c.requestMethod="POST";c.doOutput=true;c.instanceFollowRedirects=false
            c.connectTimeout=20000;c.readTimeout=120000
            c.setRequestProperty("x-api-key",key)
            c.setRequestProperty("anthropic-version","2023-06-01")
            c.setRequestProperty("Content-Type","application/json")
            c.setRequestProperty("Accept","text/event-stream")
            c.setFixedLengthStreamingMode(data.size)
            c.outputStream.use{it.write(data)}
            if(c.responseCode!=200)throw TutorError(aiProblem(AiKind.CLAUDE,c.responseCode))
            return c.inputStream.bufferedReader().use{TutorStream.readClaude(it,emit)}
        }finally{c.disconnect();connection=null}
    }
}

/** 폰 안의 Gemma는 긴 지시문과 화면 언어를 다루지 못해서, 짧은 지시문을 주고 글로만 답하게 한다 */
class GemmaTutor(private val app:Context,private val folder:File):TutorBackend {
    @Volatile private var job:Job?=null
    override fun cancel(){job?.cancel()}
    override fun respond(query:Request,emit:(String)->Unit):Output{
        if(Gemma.now()==null)throw TutorError("Gemma 모델이 아직 없어요. AI 설정에서 받아 주세요.")
        if(Remake.queue.any{it.state=="doing"})throw TutorError("Gemma가 새 책을 만들고 있어요. 만들기를 잠시 멈춘 뒤 다시 물어봐 주세요.")
        val last=query.turns.lastOrNull()?:throw TutorError("질문을 적어 주세요.")
        val past=query.turns.dropLast(1).takeLast(6).joinToString("\n"){(if(it.role=="user")"학생: " else "쌤: ")+(if(it.role=="user")it.text else spoken(it.text)).take(500)}
        val text=(if(past.isEmpty())"" else "지금까지의 대화:\n$past\n\n학생의 말:\n")+(last.text+"\n"+last.hidden).trim().ifEmpty{"사진을 보고 도와주세요."}
        val image=last.photos.firstOrNull()?.let{File(folder,it).readBytes()}
        val raw=try{runBlocking{job=coroutineContext[Job];GemmaEngine.ask(app,GemmaAsk(query.brief.ifEmpty{query.system},text.take(7000),image,limit=if(query.brief.isEmpty())1800 else 900,heat=.5))}}
            catch(e:GemmaDown){throw TutorError(e.message.orEmpty())}finally{job=null}
        return TutorStream.finish(raw,true)
    }
}
