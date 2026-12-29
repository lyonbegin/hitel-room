package com.hitel.ssai

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

internal object ActionProtocol {
    const val endpoint = "https://api.openai.com/v1/chat/completions"
    const val model = "gpt-6-luna"
    private val efforts = setOf("none", "low", "medium", "high", "xhigh", "max")
    private val gson = Gson()

    fun payload(prompt: String, turns: List<Turn>, photo: String?, effort: String): String {
        require(turns.lastOrNull()?.role == "user") { "질문을 입력해 주세요." }
        val history = turns.filter { it.role in listOf("user","assistant") && it.text.isNotBlank() }.takeLast(60)
        val messages = mutableListOf<Map<String,Any>>(mapOf("role" to "system", "content" to prompt))
        history.forEachIndexed { i, t ->
            // Like the web transport, earlier photos stay in the conversation so follow-ups can refer to them.
            val photos=if(t.role!="user")emptyList() else t.photos.orEmpty()
                .ifEmpty{if(i==history.lastIndex)listOfNotNull(photo) else emptyList()}
            val content: Any = if(photos.isNotEmpty()) {
                listOf(mapOf("type" to "text","text" to t.text)) + photos.take(3).map{url->
                    mapOf("type" to "image_url", "image_url" to mapOf("url" to url,"detail" to "high"))
                }
            } else t.text
            messages.add(mapOf("role" to t.role, "content" to content))
        }
        return gson.toJson(mapOf(
            "model" to model, "stream" to true, "messages" to messages,
            "reasoning_effort" to (if(effort in efforts)effort else "low"),
            "max_completion_tokens" to 16000
        ))
    }

    data class Frame(val delta: String="", val done: Boolean=false)

    fun frame(line: String): Frame? {
        if(!line.startsWith("data:"))return null
        val raw=line.removePrefix("data:").trim()
        if(raw=="[DONE]")return Frame(done=true)
        val data=runCatching{JsonParser.parseString(raw).asJsonObject}.getOrNull()?:return null
        if(data.has("error")&&!data.get("error").isJsonNull)throw IOException("AI 응답 오류가 발생했어요.")
        if(data.get("done")?.let{it.isJsonPrimitive&&it.asBoolean}==true)return Frame(done=true)
        val delta=runCatching{
            val choices=data.getAsJsonArray("choices")
            val token=choices?.firstOrNull()?.asJsonObject?.getAsJsonObject("delta")?.get("content")
            if(token!=null&&token.isJsonPrimitive&&token.asJsonPrimitive.isString)token.asString else ""
        }.getOrDefault("")
        return Frame(delta)
    }

    fun statusMessage(status: Int) = when(status) {
        401,403 -> "AI 인증을 완료하지 못했어요. (HTTP $status)"
        429 -> "AI 요청이 잠시 많아요. 잠시 후 다시 시도해 주세요."
        else -> "AI 응답을 받지 못했어요. (HTTP $status)"
    }
}

/** The part of OpenAI that remembers a conversation and can call functions on this phone. */
internal object PhoneProtocol {
    const val endpoint = "https://api.openai.com/v1/responses"
    private val gson = Gson()
    private val efforts = setOf("none", "low", "medium", "high", "xhigh", "max")
    data class Call(val id:String,val name:String,val arguments:String)
    data class Event(val delta:String="",val done:Boolean=false,val response:String="",val calls:List<Call> = emptyList())
    fun developer(text:String):Map<String,Any> = mapOf("role" to "developer","content" to text)
    fun turn(t:Turn):Map<String,Any> = mapOf("role" to t.role,"content" to (if(t.role!="user"||t.photos.isNullOrEmpty())t.text
        else listOf(mapOf("type" to "input_text","text" to t.text))+t.photos.take(3).map{mapOf("type" to "input_image","image_url" to it,"detail" to "high")}))
    fun output(call:Call,text:String):Map<String,Any> = mapOf("type" to "function_call_output","call_id" to call.id,"output" to text)
    /** [previous]: what OpenAI already knows. Then [input] holds only what is new. */
    fun payload(model:String,input:List<Map<String,Any>>,previous:String,tools:List<Map<String,Any>>,effort:String,force:String=""):String = gson.toJson(LinkedHashMap<String,Any>().apply{
        put("model",model);put("stream",true);put("store",true)
        if(previous.isNotEmpty())put("previous_response_id",previous)
        if(tools.isNotEmpty())put("tools",tools)
        if(force.isNotEmpty())put("tool_choice",mapOf("type" to "function","name" to force))
        put("input",input);put("reasoning",mapOf("effort" to (if(effort in efforts)effort else "low")));put("max_output_tokens",16000)
    })
    fun event(line:String):Event? {
        if(!line.startsWith("data:"))return null
        val o=runCatching{JsonParser.parseString(line.removePrefix("data:").trim()).asJsonObject}.getOrNull()?:return null
        return when(o.get("type")?.asString){
            "response.output_text.delta"->Event(delta=o.get("delta")?.asString.orEmpty())
            "response.completed","response.incomplete"->{
                val r=o.getAsJsonObject("response")
                Event(done=true,response=r.get("id")?.asString.orEmpty(),calls=r.getAsJsonArray("output")?.map{it.asJsonObject}.orEmpty().filter{it.get("type")?.asString=="function_call"}
                    .map{Call(it.get("call_id").asString,it.get("name").asString,it.get("arguments")?.asString.orEmpty())})
            }
            "response.failed","error"->throw IOException("AI 응답 오류가 발생했어요.")
            else->null
        }
    }
    /** What OpenAI remembers of one chat: the last answer's id, how many turns it has seen, and which of the later ones are its own words. */
    data class Memory(val response:String,val seen:Int,val mark:Int,val base:Int,val own:Set<String>)
    fun mark(turns:List<Turn>)=turns.joinToString("\u0000"){it.role+it.text}.hashCode()
    /** The turns that are new to OpenAI, or null when it has to be told everything again. */
    fun fresh(m:Memory?,turns:List<Turn>,base:Int):List<Turn>? = if(m==null||m.base!=base||turns.size<=m.seen||mark(turns.take(m.seen))!=m.mark)null
        else turns.drop(m.seen).filterNot{it.role=="assistant"&&it.text in m.own}
}

/** One request to the Responses API. */
internal object OpenAiLink {
    class Forgotten:Exception()
    /** Words are passed on as they come; the end says what the AI wants from the phone. */
    suspend fun ask(route:AiTarget,body:String,remembered:Boolean,onOpen:(()->Unit)->Unit,say:suspend (String)->Unit):PhoneProtocol.Event {
        val bytes=body.toByteArray(Charsets.UTF_8)
        val connection=URL(PhoneProtocol.endpoint).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects=false
        onOpen{connection.disconnect()}
        try{
            connection.requestMethod="POST";connection.doOutput=true
            connection.connectTimeout=15000;connection.readTimeout=120000
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Accept","text/event-stream")
            connection.setRequestProperty("Authorization","Bearer "+route.key)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use{it.write(bytes)}
            val status=connection.responseCode
            // The conversation is no longer kept there: everything is told once more.
            if(remembered&&status in listOf(400,404))throw Forgotten()
            if(status !in 200..299){
                android.util.Log.w("PhoneChat","HTTP $status "+runCatching{connection.errorStream?.bufferedReader()?.use{it.readText().take(400)}}.getOrNull().orEmpty())
                throw IOException(ActionProtocol.statusMessage(status))
            }
            val reader=connection.inputStream.bufferedReader(Charsets.UTF_8)
            while(true){
                val line=reader.readLine()?:break
                val e=PhoneProtocol.event(line)?:continue
                if(e.done)return e
                if(e.delta.isNotEmpty())say(e.delta)
            }
            throw IOException("응답이 중단됐어요. 다시 시도해 주세요.")
        }finally{connection.disconnect()}
    }
}

/** Calls OpenAI directly with the key saved on this phone, or else the one bundled at build time. */
internal class OpenAiChatBackend(context: Context):PhoneReplier {
    private val assets = context.assets
    private val app = context.applicationContext
    private val memory = java.util.concurrent.ConcurrentHashMap<String,PhoneProtocol.Memory>()
    /** Conversations in which the owner has been asked to confirm. Going back without it does not hold up the rest. */
    private val shown=java.util.Collections.synchronizedSet(HashSet<String>())
    private suspend fun info(id:String,v:String)=kotlinx.coroutines.withContext(Dispatchers.Main){val s=SsaiStore.get(app);s.state.chats.find{it.id==id}?.let{c->s.update{it.putChat(c.copy(info=v))}};Unit}
    private suspend fun details(id:String,items:List<MyInfo.Item>,name:String)=info(id,MyInfoTalk.begin(items,name,true))
    private suspend fun show(id:String)=info(id,MyInfoTalk.SHOW+"|")
    override fun replyIn(chat:Chat,onOpen:(()->Unit)->Unit):Flow<String> {
        val route=AiRoute.of(app,AiUse.CHAT)
        val effort=chat.pendingEffort?:"low"
        // A chosen AI of another company has neither the memory nor this kind of function call.
        if(route==null||route.url!=ActionProtocol.endpoint)return reply(chat.turns,chat.pendingPhoto,effort,null,onOpen)
        return flow{
            val have=AppCenter.tables()
            val ways=AppCenter.startable()
            val tools=BasicTool.definitions+listOf(MyInfoTool.definition)+(if(have.isEmpty())emptyList() else listOf<Map<String,Any>>(PhoneTool.definition(have)))+(if(ways.isEmpty())emptyList() else listOf<Map<String,Any>>(StartTool.definition(ways)))
            // What stays the same comes first and is told once: how to answer, this phone, its apps and what they can do.
            val base=assets.open("action-prompt.txt").bufferedReader().use{it.readText()}+AppTalk.instruction+
                (if(have.isEmpty())AppManuals.index() else PhoneTool.intro(android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+", Android "+android.os.Build.VERSION.RELEASE,have))+BasicTool.intro+MyInfoTool.intro+
                StartTool.intro(ways){InstalledApps.has(app,it)}+HomeFeed.known()+AppTalk.known(SkillBook.usable.filter{!AppManuals.has(it.pkg)})
            val turns=chat.turns.filter{it.role in listOf("user","assistant")&&it.text.isNotBlank()}
            require(turns.lastOrNull()?.role=="user"){"질문을 입력해 주세요."}
            fun shown(t:Turn)=if(t.photos.isNullOrEmpty())t else t.copy(photos=t.photos.mapNotNull{runCatching{photoData(app,it)}.getOrNull()})
            fun all()=listOf(PhoneProtocol.developer(base))+turns.takeLast(60).map{PhoneProtocol.turn(shown(it))}
            val known=memory[chat.id];val fresh=PhoneProtocol.fresh(known,turns,base.hashCode())
            var previous=if(fresh==null)"" else known!!.response
            var input=fresh?.map{PhoneProtocol.turn(shown(it))}?:all()
            val own=mutableSetOf<String>();val told=mutableListOf<PhoneAnswer>();var round=0
            while(true){
                val words=StringBuilder()
                val body=PhoneProtocol.payload(route.model,input,previous,if(round<10)tools else emptyList(),effort)
                val end=try{OpenAiLink.ask(route,body,previous.isNotEmpty()&&round==0,onOpen){words.append(it);emit(it)}}
                    catch(e:OpenAiLink.Forgotten){memory.remove(chat.id);previous="";input=all();continue}
                    catch(e:IOException){
                        // The phone has already done its part. That is said rather than doing it twice.
                        if(told.isEmpty()||words.isNotEmpty())throw e
                        emit(told.joinToString("\n"){it.app+": "+it.result}+"\n(AI의 답은 받지 못해 찾은 그대로 보여 드려요.)");return@flow
                    }
                previous=end.response
                if(end.calls.isEmpty()){
                    // It was something for an app, but the phone was not asked. That is written down too.
                    if(round==0&&have.isNotEmpty())AppCenter.untold(chat.id,turns.last().text,words.toString())
                    own.add(responseTurn(words.toString()).text)
                    memory[chat.id]=PhoneProtocol.Memory(end.response,turns.size,PhoneProtocol.mark(turns),base.hashCode(),own)
                    return@flow
                }
                val wanted=end.calls.map{c->c to (if(c.name==PhoneTool.name)PhoneTool.read(c.arguments) else null)}
                if(words.isBlank())"확인해 볼게요.".let{words.append(it);emit(it)}
                own.add(responseTurn(words.toString()).text)
                emit(PhoneReplier.CUT)
                input=wanted.map{(c,asks)->
                    val got=asks?.let{AppCenter.fetch(chat.id,it)}
                    if(got!=null)told+=got
                    if(c.name==StartTool.name){
                        val ask=StartTool.read(c.arguments)
                        val me=MyInfoBox.now(app)
                        val r=if(ask==null)StartResult("못 함","앱 이름을 읽지 못했습니다.")
                            // Asked for once, before the first app: afterwards the boxes are filled in by the phone.
                            else if(!me.confirmed&&!me.asked||!me.confirmed&&!me.empty&&shown.add(chat.id)){
                                details(chat.id,if(me.asked)emptyList() else me.missing,ask.app)
                                StartResult("정보 먼저","가입 칸을 채울 개인 인증 정보를 앱이 지금 주인에게 직접 묻거나 확인받습니다. 끝나면 앱이 가입을 다시 부탁합니다. ‘가입하기 전에 몇 가지만 확인할게요’처럼 한 문장만 말하고, 정보를 직접 묻지 마세요.")
                            } else AppCenter.setup(chat.id,ask)
                        told+=PhoneAnswer(ask?.app?:"휴대폰","가입 안내",r.status,r.text);PhoneProtocol.output(c,StartTool.output(ask?.app.orEmpty(),r))
                    }
                    else if(c.name==MyInfoTool.name){
                        val a=BasicTool.args(c.arguments).orEmpty();val me=MyInfoBox.now(app)
                        val items=MyInfoTool.item(a)?.let{listOf(it)}?:me.missing
                        if(me.confirmed&&(a["action"]=="show"||items.isEmpty()))show(chat.id) else details(chat.id,if(a["action"]=="show"&&!me.empty)emptyList() else items,"")
                        PhoneProtocol.output(c,MyInfoTool.output("됨",me))
                    }
                    else if(c.name in BasicTool.names)PhoneProtocol.output(c,PhoneBasics.run(app,c.name,c.arguments).also{told+=PhoneAnswer("휴대폰","",BasicTool.status(it),BasicTool.told(c.name,it))})
                    else PhoneProtocol.output(c,if(got==null)"{\"error\":\"요청을 읽지 못했습니다. requests에 app, kind, want를 넣어 다시 부르세요.\"}" else PhoneTool.output(got))
                }
                round++
            }
        }.flowOn(Dispatchers.IO)
    }
    override fun reply(turns: List<Turn>, photo: String?, effort: String, plan:CrewPlan?, onOpen:(()->Unit)->Unit): Flow<String> = flow {
        // The default is the key bundled as ssai-api-key.txt; see [AiRoute].
        val route=AiRoute.of(app,AiUse.CHAT)?:throw IOException("고른 AI를 쓸 수 없어요. 설정 › AI에서 확인해 주세요.")
        val prompt=plan?.prompt()?:(assets.open("action-prompt.txt").bufferedReader().use{it.readText()}+AppTalk.instruction+AppManuals.index()+HomeFeed.known()+AppTalk.known(SkillBook.usable.filter{!AppManuals.has(it.pkg)}))
        // A photo that was removed from the device is left out instead of failing the whole conversation.
        val withImages=turns.map{t->if(t.photos.isNullOrEmpty())t else t.copy(photos=t.photos.mapNotNull{runCatching{photoData(app,it)}.getOrNull()})}
        val body=route.fit(ActionProtocol.payload(prompt,withImages,photo,effort)).toByteArray(Charsets.UTF_8)
        val connection=URL(route.url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects=false
        onOpen{connection.disconnect()}
        try {
            connection.requestMethod="POST"
            connection.doOutput=true
            connection.connectTimeout=15000
            connection.readTimeout=120000
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Accept","text/event-stream")
            connection.setRequestProperty("Authorization","Bearer "+route.key)
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use{it.write(body)}
            val status=connection.responseCode
            if(status !in 200..299)throw IOException(ActionProtocol.statusMessage(status))
            if(!connection.contentType.orEmpty().contains("text/event-stream"))throw IOException("AI 응답 형식이 올바르지 않아요.")
            var done=false
            connection.inputStream.bufferedReader(Charsets.UTF_8).useLines{lines->
                for(line in lines){
                    val frame=ActionProtocol.frame(line)?:continue
                    if(frame.done){done=true;break}
                    if(frame.delta.isNotEmpty())emit(frame.delta)
                }
            }
            if(!done)throw IOException("응답이 중단됐어요. 다시 시도해 주세요.")
        }finally{connection.disconnect()}
    }.flowOn(Dispatchers.IO)
}
