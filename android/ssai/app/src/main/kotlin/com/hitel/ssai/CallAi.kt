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
    fun download(c:Context)=prefs(c).getLong("download",-1)
    fun downloadName(c:Context)=prefs(c).getString("downloadName","").orEmpty()
    fun setDownload(c:Context,id:Long,name:String)=prefs(c).edit().putLong("download",id).putString("downloadName",name).apply()
    fun engineName(c:Context)=if(local(c))localName(c) else "GPT"
    private fun localName(c:Context)=runCatching{LocalModelRuntime.get(c).models().firstOrNull{it.active}?.name?.removeSuffix(".litertlm")}.getOrNull()?:"폰 안 모델"
}

/** Carries a code from the call engine's fixed list, never server text. */
class CallAiException(val code:String):IOException(code)

object CallAi {
    fun key(c:Context):String {
        val bundled=runCatching{c.assets.open("ssai-api-key.txt").bufferedReader().use{it.readText().trim()}}.getOrDefault("")
        return DeviceKey.resolve(DeviceKey.load(c),bundled)
    }
    /** Blocking. [open] receives a function that drops the connection. */
    fun complete(c:Context,system:String,lines:List<Pair<String,String>>,timeoutMs:Int=25000,open:(()->Unit)->Unit={}):String {
        val key=key(c)
        if(key.isBlank())throw CallAiException("KEY")
        val body=CallTalk.payload(system,lines).toByteArray(Charsets.UTF_8)
        val connection=URL(ActionProtocol.endpoint).openConnection() as HttpURLConnection
        open{connection.disconnect()}
        try{
            connection.instanceFollowRedirects=false
            connection.requestMethod="POST";connection.doOutput=true
            connection.connectTimeout=8000;connection.readTimeout=timeoutMs
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Authorization","Bearer $key")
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
        if(CallAi.key(context).isBlank())return false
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
