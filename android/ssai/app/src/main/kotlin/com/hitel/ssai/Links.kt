package com.hitel.ssai

import android.app.Application
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.util.concurrent.Executors

// 내 링크: addresses the owner puts on Instagram, KakaoTalk or a leaflet. Whoever opens one can only call; where it leads is the owner's choice.

data class LinkHours(val days:List<Int> = emptyList(),val from:String="",val to:String="")
data class MyLink(val code:String="",val title:String="",val camera:String="face",val lang:String="auto",val hours:LinkHours?=null,val say:String="",val on:Boolean=true,val calls:Int=0){
    val url get()=LinkTalk.url(code)
}
/** One call as the relay remembers it. */
data class LinkLog(val id:String="",val link:String="",val title:String="",val lang:String="ko",val state:String="",val contact:String="",val message:String="",val began:Long=0,val answered:Long=0,val ended:Long=0,val edited:Long=0)

/** What can be decided without a phone. */
object LinkTalk {
    const val HOME="https://ssai-production.up.railway.app"
    val cameras=linkedMapOf("face" to "내 얼굴","mask" to "가면 쓴 얼굴","back" to "뒤 카메라 (시술·물건)")
    val languages=linkedMapOf("auto" to "손님 휴대폰 언어대로","ko" to "한국어","en" to "영어","vi" to "베트남어","ja" to "일본어","zh" to "중국어")
    /** Told to the customer once, before anything they say is recognised. */
    val told=mapOf("en" to "Captions are on: this call is transcribed and translated by AI.","vi" to "Đã bật phụ đề: cuộc gọi được AI ghi lại và dịch.","ja" to "字幕オン：通話はAIで文字起こし・翻訳されます。","zh" to "已开启字幕：通话由 AI 转写并翻译。")
    fun url(code:String)="$HOME/v/$code"
    fun hours(s:Shop)=LinkHours(s.days.sorted(),s.open,s.close)
    fun who(l:LinkLog)=who(l.title,l.lang)
    fun who(title:String,lang:String)="손님"+(if(CaptionTalk.foreign(lang))"("+CaptionTalk.name(lang)+")" else "")+" · "+title
    fun said(state:String)=when(state){"missed"->"받지 못함";"declined"->"거절함";"cancelled"->"손님이 끊음";"message"->"메모를 남김";else->"상담 완료"}
    fun number(contact:String)=Regex("\\+?[0-9][0-9 ()-]{6,17}[0-9]").find(contact)?.value?.let(Switchboard::number).orEmpty()
    fun recordId(call:String)="link-$call"
    /** The relay's memory becomes a record, and a note becomes work to do. What the phone already knows stays. */
    fun keep(s:AppState,l:LinkLog,korean:String=""):AppState {
        val id=recordId(l.id);val old=s.records.find{it.id==id}
        if(l.state=="ringing"||l.state=="answered"&&l.message.isEmpty())return s
        val note=if(l.message.isEmpty())emptyList() else listOf(Turn("user",l.message+(if(korean.isBlank())"" else "\n($korean)")))
        val base=old?:Record(id=id,lineId=s.line().id,crewName="영상 상담",caller=who(l),channel=Record.VIDEO,time=l.began,status=said(l.state),closed=true)
        val fresh=note.isNotEmpty()&&base.context!=l.message
        val next=s.putRecord(if(fresh)base.copy(turns=base.turns+note,context=l.message,summary=base.summary.ifBlank{korean.ifBlank{l.message}.take(120)}) else base)
        return if(!fresh)next else next.putCard(WorkCard(id=id,title=korean.ifBlank{l.message}.lines().first().take(40),who=who(l),number=number(l.contact),note="연락받을 곳 · "+l.contact+"\n"+korean.ifBlank{l.message},record=id))
    }
}

/** The app's side of the SSAI server. The owner is known by a secret that is made on this phone and never shown. */
object LinkCenter {
    private const val TAG="SsaiLink"
    /** Tests point this at a relay of their own. */
    internal var relay=LinkTalk.HOME
    private val io=Executors.newSingleThreadExecutor()
    private val main=Handler(Looper.getMainLooper())
    private val gson=Gson()
    /** Why the phone would not ring, or empty. */
    var trouble by mutableStateOf("");private set
    var busy by mutableStateOf(false);private set
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-link",Context.MODE_PRIVATE)
    @Synchronized fun secret(c:Context)=prefs(c).getString("secret",null)?:ByteArray(32).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it)}.also{prefs(c).edit().putString("secret",it).commit()}
    /** A number for this phone that the desk may know, without turning the links on. */
    internal fun quietly(c:Context){if(!prefs(c).contains("secret"))prefs(c).edit().putBoolean("quiet",true).commit();secret(c)}
    private fun used(c:Context)=prefs(c).contains("secret")&&!prefs(c).getBoolean("quiet",false)

    internal class Refused(val code:Int,val why:String):IOException("$code $why")
    internal fun api(c:Context,method:String,path:String,body:Any?=null):JsonObject {
        val h=URL(relay+path).openConnection() as HttpURLConnection
        try{
            h.requestMethod=method;h.connectTimeout=10000;h.readTimeout=15000;h.instanceFollowRedirects=false
            h.setRequestProperty("Authorization","Bearer "+secret(c))
            if(body!=null){h.doOutput=true;h.setRequestProperty("Content-Type","application/json");h.outputStream.use{it.write(gson.toJson(body).toByteArray())}}
            val ok=h.responseCode in 200..299
            val text=(if(ok)h.inputStream else h.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty()
            val o=runCatching{JsonParser.parseString(text).asJsonObject}.getOrNull()
            if(!ok)throw Refused(h.responseCode,o?.get("error")?.asString.orEmpty())
            return o?:throw IOException("empty")
        }finally{h.disconnect()}
    }
    private fun say(e:Throwable)=when((e as? Refused)?.why){"title"->"링크 이름을 적어 주세요.";"hours"->"영업시간을 확인해 주세요. 우리 가게에서 고칠 수 있습니다.";"too many"->"링크는 50개까지 만들 수 있습니다.";"wait"->"잠시 후 다시 해 주세요."
        "not found"->"이미 지운 링크입니다.";else->if(e is Refused)"연결 서버에 문제가 있습니다. 잠시 후 다시 해 주세요." else "인터넷 연결을 확인해 주세요."}

    // ---- The address the push goes to ----
    private fun firebase(c:Context)=runCatching{FirebaseApp.getInstance()}.isSuccess
    private fun token(c:Context):String? {
        if(!firebase(c))return null
        return runCatching{com.google.android.gms.tasks.Tasks.await(FirebaseMessaging.getInstance().token,20,java.util.concurrent.TimeUnit.SECONDS)}.onFailure{Log.w(TAG,"token",it)}.getOrNull()
    }
    /** Only once there is a link: until then nothing about this phone is told to anyone. */
    private fun register(c:Context,given:String?=null){
        val t=given?:token(c)
        val o=api(c,"POST","/ssai/owner",mapOf("name" to SsaiStore.get(c).state.shop.name,"token" to t.orEmpty()))
        val why=when{!firebase(c)->"이 APK에는 전화 알림 설정이 들어 있지 않습니다.";t==null->"Google Play 서비스에서 알림 주소를 받지 못했습니다. 인터넷 연결을 확인해 주세요.";o.get("push")?.asBoolean!=true->"연결 서버의 푸시 설정이 끝나지 않았습니다.";else->""}
        main.post{trouble=why}
    }
    internal fun newToken(c:Context,t:String){if(used(c))io.execute{runCatching{register(c,t)}.onFailure{Log.w(TAG,"register",it)}}}

    private fun work(c:Context,done:(String?)->Unit={},block:()->Unit){
        busy=true
        io.execute{val e=runCatching(block).exceptionOrNull();if(e!=null)Log.w(TAG,"relay",e);main.post{busy=false;done(e?.let(::say))}}
    }
    /** Brings this phone and the relay together. Quiet when the owner has no link. */
    fun refresh(context:Context,done:(String?)->Unit={}){
        val c=context.applicationContext
        if(!used(c))return
        work(c,done){
            register(c)
            var list=links(c)
            // Links that follow the shop's hours change with them.
            val hours=LinkTalk.hours(SsaiStore.get(c).state.shop)
            list=list.map{l->if(l.hours==null||l.hours.copy(days=l.hours.days.sorted())==hours)l else post(c,l.copy(hours=hours))}
            main.post{SsaiStore.get(c).update{it.copy(links=list)}}
            catchUp(c)
        }
    }
    private fun links(c:Context)=api(c,"GET","/ssai/links").getAsJsonArray("links").map{gson.fromJson(it,MyLink::class.java)}
    private fun post(c:Context,l:MyLink)=gson.fromJson(api(c,"POST","/ssai/links",l).get("link"),MyLink::class.java)
    fun save(context:Context,l:MyLink,done:(MyLink?,String)->Unit){
        val c=context.applicationContext;var made:MyLink?=null
        work(c,{done(made,it.orEmpty())}){
            prefs(c).edit().putBoolean("quiet",false).commit()
            register(c)
            made=post(c,l).copy(calls=l.calls)
            val m=made!!
            main.post{SsaiStore.get(c).update{s->s.copy(links=if(s.links.any{it.code==m.code})s.links.map{if(it.code==m.code)m else it} else s.links+m)}}
        }
    }
    fun remove(context:Context,l:MyLink,done:(String?)->Unit){
        val c=context.applicationContext
        work(c,done){api(c,"DELETE","/ssai/links/"+l.code);main.post{SsaiStore.get(c).update{s->s.copy(links=s.links.filterNot{it.code==l.code})}}}
    }
    /** Asks the relay to ring this phone in a moment, the way a customer would. */
    fun rehearse(context:Context,seconds:Int,done:(String?)->Unit){
        val c=context.applicationContext;var off=false
        work(c,{done(it?:if(off)trouble.ifBlank{"아직 푸시를 보낼 수 없습니다. 잠시 후 다시 해 주세요."} else null)}){register(c);off=api(c,"POST","/ssai/test",mapOf("seconds" to seconds)).get("ok")?.asBoolean!=true}
    }
    fun fetch(context:Context){val c=context.applicationContext;if(used(c))io.execute{runCatching{catchUp(c)}.onFailure{Log.w(TAG,"calls",it)}}}
    /** Calls and notes that came while the app was away. */
    private fun catchUp(c:Context){
        val since=prefs(c).getLong("since",0)
        val calls=api(c,"GET","/ssai/calls?since=$since").getAsJsonArray("calls").map{gson.fromJson(it,LinkLog::class.java)}
        calls.forEach{l->
            val ko=if(l.message.isEmpty()||!CaptionTalk.foreign(l.lang))"" else runCatching{CallAi.complete(c,CaptionTalk.one(CaptionTalk.name(l.lang),"한국어"),listOf("user" to l.message),15000).trim()}.getOrDefault("")
            main.post{
                val store=SsaiStore.get(c);val fresh=l.message.isNotEmpty()&&store.state.records.find{it.id==LinkTalk.recordId(l.id)}?.context!=l.message
                store.update{LinkTalk.keep(it,l,ko)}
                if(fresh)LinkCall.tell(c,l.id,"영상 상담 메모가 왔어요",LinkTalk.who(l)+"\n"+ko.ifBlank{l.message})
            }
            prefs(c).edit().putLong("since",maxOf(since,l.edited)).apply()
        }
    }
    internal fun start(app:Context){
        if(FirebaseApp.getApps(app).isNotEmpty())return
        // google-services.json is put into the owner's own APK when it is packed; it is not part of this public source.
        runCatching{
            val o=app.assets.open("google-services.json").bufferedReader().use{JsonParser.parseReader(it).asJsonObject}
            val p=o.getAsJsonObject("project_info")
            val client=o.getAsJsonArray("client").map{it.asJsonObject}.first{it.getAsJsonObject("client_info").getAsJsonObject("android_client_info").get("package_name").asString==app.packageName}
            FirebaseApp.initializeApp(app,FirebaseOptions.Builder().setApplicationId(client.getAsJsonObject("client_info").get("mobilesdk_app_id").asString)
                .setApiKey(client.getAsJsonArray("api_key")[0].asJsonObject.get("current_key").asString).setProjectId(p.get("project_id").asString).setGcmSenderId(p.get("project_number").asString).build())
        }.onFailure{Log.i(TAG,"no push set-up in this APK")}
    }
}

/** A push can start the app without any screen, so Firebase has to be ready before that. */
class SsaiApplication:Application(){
    override fun onCreate(){super.onCreate();if(android.os.Build.VERSION.SDK_INT<28||getProcessName()==packageName)LinkCenter.start(this)}
}
class LinkPush:FirebaseMessagingService(){
    override fun onNewToken(token:String)=LinkCenter.newToken(this,token)
    override fun onMessageReceived(message:RemoteMessage){
        val d=message.data
        Log.i("SsaiLink","push "+d["type"])
        when(d["type"]){"call","test"->LinkCall.incoming(this,d);"gone"->LinkCall.gone(this,d);"message"->LinkCenter.fetch(this);"notice"->Desk.told(this,d)}
    }
}
