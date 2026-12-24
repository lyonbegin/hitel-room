package com.hitel.ssai

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.aicallagent.app.local.LocalModelRuntime
import com.aicallagent.app.local.ReplyEngine
import com.aicallagent.app.local.ReplyRequest
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** The owner's choices for phone calls. They belong to this phone, so they are kept apart from the app state. */
object CallPrefs {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-call",Context.MODE_PRIVATE)
    /** Whether the AI really answers this phone. Off until the owner turns it on. */
    fun live(c:Context)=prefs(c).getBoolean("live",false)
    fun setLive(c:Context,on:Boolean)=prefs(c).edit().putBoolean("live",on).apply()
    fun localSupported()=Build.VERSION.SDK_INT>=31&&(Build.SUPPORTED_64_BIT_ABIS?.isNotEmpty()==true)
    fun local(c:Context)=localSupported()&&prefs(c).getBoolean("local",false)
    fun setLocal(c:Context,on:Boolean)=prefs(c).edit().putBoolean("local",on).apply()
    /** Whether calls that need nothing from the owner are announced too. They are always in the list of notices. */
    fun tellAll(c:Context)=prefs(c).getBoolean("tellAll",true)
    fun setTellAll(c:Context,on:Boolean)=prefs(c).edit().putBoolean("tellAll",on).apply()
    fun download(c:Context)=prefs(c).getLong("download",-1)
    fun downloadName(c:Context)=prefs(c).getString("downloadName","").orEmpty()
    fun setDownload(c:Context,id:Long,name:String)=prefs(c).edit().putLong("download",id).putString("downloadName",name).apply()
    fun engineName(c:Context)=if(local(c))localName(c) else AiRoute.name(c,Ai.choice(c,AiUse.CALL))
    private fun localName(c:Context)=runCatching{LocalModelRuntime.get(c).models().firstOrNull{it.active}?.name?.removeSuffix(".litertlm")}.getOrNull()?:"폰 안 모델"
}

/** Carries a code from the call engine's fixed list, never server text. */
class CallAiException(val code:String):IOException(code)

object CallAi {
    /** For speech recognition, which only OpenAI offers here. */
    fun key(c:Context):String {
        val bundled=runCatching{c.assets.open("ssai-api-key.txt").bufferedReader().use{it.readText().trim()}}.getOrDefault("")
        return DeviceKey.resolve(DeviceKey.load(c),bundled)
    }
    /** Blocking. [open] receives a function that drops the connection. */
    fun complete(c:Context,system:String,lines:List<Pair<String,String>>,timeoutMs:Int=25000,use:AiUse=AiUse.CALL,open:(()->Unit)->Unit={}):String {
        val route=AiRoute.of(c,use)?:throw CallAiException("KEY")
        val body=route.fit(CallTalk.payload(system,lines)).toByteArray(Charsets.UTF_8)
        val connection=URL(route.url).openConnection() as HttpURLConnection
        open{connection.disconnect()}
        try{
            connection.instanceFollowRedirects=false
            connection.requestMethod="POST";connection.doOutput=true
            connection.connectTimeout=8000;connection.readTimeout=timeoutMs
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Authorization","Bearer "+route.key)
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use{it.write(body)}
            when(connection.responseCode){
                in 200..299->Unit
                401,403->throw CallAiException("KEY")
                429->throw CallAiException("RATE")
                else->throw CallAiException("NETWORK")
            }
            return CallTalk.content(connection.inputStream.bufferedReader(Charsets.UTF_8).use{it.readText()}).ifBlank{throw CallAiException("INVALID_RESPONSE")}
        }catch(e:CallAiException){throw e}
        catch(e:IOException){throw CallAiException("NETWORK")}
        finally{connection.disconnect()}
    }
}

/** GPT as the call service's reply engine. */
class CloudReplyEngine(private val context:Context):ReplyEngine {
    private val worker=Executors.newCachedThreadPool()
    private val main=Handler(Looper.getMainLooper())
    @Volatile private var owner:Any?=null
    private var ticket=0L
    private var abort:(()->Unit)?=null
    override fun prepareForCalls(owner:Any,callback:ReplyEngine.Callback):Boolean {
        if(!AiRoute.ready(context,AiUse.CALL))return false
        this.owner=owner
        main.post{callback.complete("","")}
        return true
    }
    override fun preparationError()="KEY"
    override fun isReady(owner:Any?)=owner!=null&&owner===this.owner
    @Synchronized override fun generate(owner:Any?,request:ReplyRequest,callback:ReplyEngine.Callback):Boolean {
        if(!isReady(owner)||abort!=null)return false
        val id=++ticket
        abort={}
        worker.execute{
            var answer="";var error=""
            try{answer=CallAi.complete(context,request.system,request.history.map{it.role to it.content}){drop->synchronized(this){if(id==ticket)abort=drop}}}
            catch(e:CallAiException){error=e.code}
            catch(e:Exception){error="GENERATION_FAILED"}
            // A cancelled request has already been replaced; its late answer is nobody's.
            val current=synchronized(this){(id==ticket).also{if(it)abort=null}}
            if(current)callback.complete(answer,error)
        }
        return true
    }
    @Synchronized override fun cancel(owner:Any?) {
        val drop=abort?:return
        if(owner!==this.owner)return
        ticket++;abort=null
        worker.execute{runCatching{drop()}}
    }
    override fun release(owner:Any?){if(owner===this.owner){cancel(owner);this.owner=null}}
}

/** One place words are sent to. The address and the key always belong together. */
data class AiTarget(val url:String,val key:String,val model:String,val custom:Boolean=false) {
    /** Puts the model into a request that was written for the default one. */
    fun fit(json:String):String {
        val o=com.google.gson.JsonParser.parseString(json).asJsonObject
        o.addProperty("model",model)
        // Servers of the owner's own often know only the older name of this field.
        if(custom){o.get("max_completion_tokens")?.let{o.add("max_tokens",it)};o.remove("max_completion_tokens");o.remove("reasoning_effort")}
        return o.toString()
    }
}
data class AiProvider(val id:String,val title:String,val url:String,val model:String,val keys:String)
/** The AIs that can be asked over the internet: the one SSAI brings, and those the owner has a key for. */
object AiRoute {
    const val OWN="own:"
    val providers=listOf(
        AiProvider("openai","OpenAI",ActionProtocol.endpoint,ActionProtocol.model,"platform.openai.com에서 만든 키"),
        AiProvider("claude","Claude","https://api.anthropic.com/v1/chat/completions","claude-sonnet-5-6","platform.claude.com에서 만든 키"),
        AiProvider("gemini","Gemini","https://generativelanguage.googleapis.com/v1beta/openai/chat/completions","gemini-3.8-flash","aistudio.google.com에서 만든 키"),
        AiProvider("custom","직접 연결","","","주소를 받은 곳에서 준 키"))
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-models",Context.MODE_PRIVATE)
    private fun slot(id:String)=if(id=="openai")"key" else "key-$id"
    fun key(c:Context,id:String)=DeviceKey.load(c,slot(id))
    fun save(c:Context,id:String,key:String)=DeviceKey.save(c,key,slot(id))
    fun clear(c:Context,id:String)=DeviceKey.clear(c,slot(id))
    fun valid(id:String,key:String)=if(id=="openai")DeviceKey.valid(key) else key.length>=12&&key.none{it.isWhitespace()}
    fun model(c:Context,p:AiProvider)=prefs(c).getString("model-"+p.id,"").orEmpty().ifBlank{p.model}
    fun setModel(c:Context,p:AiProvider,name:String)=prefs(c).edit().putString("model-"+p.id,name.trim()).apply()
    fun url(c:Context,p:AiProvider)=p.url.ifBlank{prefs(c).getString("url-"+p.id,"").orEmpty()}
    fun setUrl(c:Context,p:AiProvider,url:String)=prefs(c).edit().putString("url-"+p.id,url.trim()).apply()
    /** "https://example.com/v1" and the full address both work. Keys never travel unencrypted. */
    fun address(url:String)=url.trim().trimEnd('/').takeIf{it.startsWith("https://")&&it.length>12&&' ' !in it}?.let{if(it.endsWith("/chat/completions"))it else "$it/chat/completions"}
    fun usable(c:Context,p:AiProvider)=key(c,p.id).isNotEmpty()&&address(url(c,p))!=null&&model(c,p).isNotBlank()
    fun provider(choice:String)=if(choice.startsWith(OWN))providers.find{it.id==choice.removePrefix(OWN)} else null
    fun cloud(choice:String)=choice.isEmpty()||choice.startsWith(OWN)
    fun name(c:Context,choice:String)=provider(choice)?.let{it.title+" · 내 키"}?:"SSAI 기본 AI"
    private fun bundled(c:Context)=runCatching{c.assets.open("ssai-api-key.txt").bufferedReader().use{it.readText().trim()}}.getOrDefault("").let{DeviceKey.resolve("",it)}
    /** Null when the chosen AI cannot be used. Another one is never asked in its place. */
    fun of(c:Context,use:AiUse):AiTarget? {
        val choice=Ai.choice(c,use).takeIf(::cloud).orEmpty()
        val p=provider(choice)?:return bundled(c).ifBlank{null}?.let{AiTarget(ActionProtocol.endpoint,it,ActionProtocol.model)}
        return if(usable(c,p))AiTarget(address(url(c,p))!!,key(c,p.id),model(c,p),p.id=="custom") else null
    }
    fun ready(c:Context,use:AiUse)=of(c,use)!=null
    /** Until version 0.8 a saved key was used in place of the default. It stays in use, now under its own name. */
    fun move(c:Context) {
        val p=prefs(c)
        if(p.getBoolean("moved",false))return
        val e=p.edit().putBoolean("moved",true)
        if(key(c,"openai").isNotEmpty())listOf(AiUse.CALL,AiUse.CHAT).filter{p.getString(it.key,"").isNullOrEmpty()}.forEach{e.putString(it.key,OWN+"openai")}
        e.apply()
    }
}
