package com.hitel.ssai

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.telephony.SmsManager
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.DataOutputStream
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.LinkedBlockingDeque
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** How the link to the customer's phone went out. */
enum class LinkSent(val label:String){NO("아직 보내지 않음"),SENDING("문자를 보내는 중"),YES("문자로 보냄"),FAILED("문자를 보내지 못함")}
/** One call's face video. The address belongs to this call and dies with it. */
data class FaceState(val who:String,val number:String,val url:String,val fromMenu:Boolean=false,val relay:Boolean=false,val viewer:Boolean=false,val playing:Boolean=false,val path:String="",
    val language:String="",val live:Boolean=false,val mask:Boolean=false,val tracked:Boolean=false,val front:Boolean=true,val sent:LinkSent=LinkSent.NO,val voice:String="",val note:String="",val seen:Boolean=false,val began:Long=System.currentTimeMillis())

object FacePrefs {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-call",Context.MODE_PRIVATE)
    /** What the customer sees above the picture. */
    fun name(c:Context)=prefs(c).getString("faceName","").orEmpty()
    /** The mail address used last, so it need not be typed again. */
    fun mail(c:Context)=prefs(c).getString("faceMail","").orEmpty()
    fun setMail(c:Context,to:String)=prefs(c).edit().putString("faceMail",to).apply()
    /** How the owner looks when the video begins. */
    fun mask(c:Context)=prefs(c).getBoolean("faceMask",false)
    fun setMask(c:Context,on:Boolean)=prefs(c).edit().putBoolean("faceMask",on).apply()
    fun front(c:Context)=prefs(c).getBoolean("faceFront",true)
    fun setFront(c:Context,on:Boolean)=prefs(c).edit().putBoolean("faceFront",on).apply()
    fun setName(c:Context,name:String)=prefs(c).edit().putString("faceName",name.trim().take(30)).apply()
}

/** What can be decided without a phone. */
object FaceTalk {
    const val RELAY="https://hitel-relay-production.up.railway.app"
    /** The relay works the address out of the phone's secret in the same way, so nobody else can take it. */
    fun code(secret:String):String {
        val abc="abcdefghijklmnopqrstuvwxyz234567";var bits=0;var value=0;val out=StringBuilder()
        for(b in MessageDigest.getInstance("SHA-256").digest(("hitel-phone:$secret").toByteArray())){
            value=(value shl 8) or (b.toInt() and 255);bits+=8
            while(bits>=5&&out.length<12){out.append(abc[(value ushr (bits-5)) and 31]);bits-=5}
            value=value and ((1 shl bits)-1)
        }
        return out.toString()
    }
    /** Only mobile numbers can open a link. */
    fun textable(number:String)=Switchboard.number(number)?.takeIf{it.matches(Regex("01[016789]\\d{7,8}"))||it.startsWith("+")&&!it.startsWith("+82")}
    /** A plain check; the mail app does the rest. */
    fun mail(address:String)=address.trim().takeIf{it.matches(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}"))}
    fun subject(name:String)="[${name.ifBlank{"영상 상담"}}] 영상 상담 주소"
    fun message(name:String,url:String)="[${name.ifBlank{"영상 상담"}}] 통화하면서 얼굴을 볼 수 있는 주소입니다. 전화는 끊지 마세요.\n$url"
}

object FaceCall {
    private const val TAG="SsaiFace"
    var state by mutableStateOf<FaceState?>(null);private set
    private val main=Handler(Looper.getMainLooper())
    private lateinit var app:Context
    /** Tests point this at a relay of their own. */
    internal var relay=FaceTalk.RELAY
    private var run:Run?=null
    var camera:FaceCamera?=null;private set
    private fun edit(r:Run,change:(FaceState)->FaceState)=main.post{if(run===r)state?.let{state=change(it)}}

    /** The engine is a program of its own, so whatever happens to it the call and the app go on. */
    private class Run(val process:Process) {
        val out=LinkedBlockingDeque<Pair<Char,ByteArray>>()
        @Volatile var open=true
        fun put(type:Char,body:ByteArray,key:Boolean=false){
            // When the phone cannot keep up, older pictures are worth less than the newest full one.
            if(type=='V'&&out.size>12){if(!key)return;out.removeAll{it.first=='V'}}
            out.offer(type to body)
        }
        fun stop(){open=false;thread(name="face-stop"){runCatching{out.clear();if(!process.waitFor(3,TimeUnit.SECONDS))process.destroy()}}}
    }

    fun allowed(c:Context,p:String)=ContextCompat.checkSelfPermission(c,p)==PackageManager.PERMISSION_GRANTED

    /** Makes this call's address. The camera stays off until the owner shows their face. Returns what is in the way, or null. */
    fun start(context:Context,who:String,number:String,fromMenu:Boolean=false):String? {
        app=context.applicationContext
        if(state!=null)return null
        val program=File(app.applicationInfo.nativeLibraryDir,"libssaiface.so")
        if(!program.exists())return "이 휴대폰에서는 영상 상담을 쓸 수 없습니다."
        val secret=ByteArray(32).also{SecureRandom().nextBytes(it)}.joinToString(""){"%02x".format(it)}
        val r=runCatching{Run(ProcessBuilder(program.path).apply{environment().apply{put("HITEL_PHONE_SECRET",secret);put("HITEL_RELAY_URL",relay)}}.start())}
            .getOrElse{Log.e(TAG,"engine",it);return "영상 상담을 시작하지 못했습니다."}
        run=r
        FaceCaptions.reset(app);redialing=false
        state=FaceState(who,FaceTalk.textable(number).orEmpty(),relay+"/s/"+FaceTalk.code(secret),fromMenu,front=FacePrefs.front(app)||FacePrefs.mask(app))
        thread(name="face-out"){
            runCatching{DataOutputStream(r.process.outputStream.buffered(1 shl 16)).use{o->
                while(r.open){val (type,body)=r.out.poll(500,TimeUnit.MILLISECONDS)?:continue
                    o.writeInt(body.size);o.writeByte(type.code);o.write(body);if(r.out.isEmpty())o.flush()}
            }}
        }
        thread(name="face-log"){runCatching{r.process.errorStream.bufferedReader().forEachLine{Log.i(TAG,it)}}}
        thread(name="face-in"){
            runCatching{r.process.inputStream.bufferedReader().forEachLine{line(r,it)}}
            // It ends by itself only when something went wrong.
            if(r.open)main.post{if(run===r){val note="영상 연결이 멈췄습니다. 전화는 계속됩니다.";close();ended=note}}
        }
        tell()
        return null
    }
    /** Why the last session stopped by itself, for the screen that was showing it. */
    var ended by mutableStateOf("");private set
    fun seen(){ended=""}

    private fun line(r:Run,l:String){
        val rest=l.substringAfter(' ',"")
        when(l.substringBefore(' ')){
            "STATUS"->{val o=runCatching{JsonParser.parseString(rest).asJsonObject}.getOrNull()?:return
                val viewer=o.get("viewer")?.asBoolean==true
                edit(r){it.copy(relay=o.get("relay")?.asString=="connected",viewer=viewer,playing=it.playing&&viewer,path=o.get("path")?.asString.orEmpty())}}
            "CODEC"->main.post{if(run===r){codec=rest;camera?.encode(rest)}}
            "KEYFRAME"->main.post{if(run===r)camera?.key()}
            "BITRATE"->main.post{if(run===r)rest.toIntOrNull()?.let{camera?.bitrate(it)}}
            "DATA"->{val o=runCatching{JsonParser.parseString(rest).asJsonObject}.getOrNull()?:return
                when(o.get("t")?.asString){"hello"->{val code=o.get("lang")?.asString.orEmpty().take(2);main.post{if(run===r&&state!=null){state=state!!.copy(language=code);FaceCaptions.language(code)}}}
                    "say"->{val said=o.get("text")?.asString.orEmpty().trim().take(400);main.post{if(run===r&&said.isNotEmpty())FaceCaptions.wrote(said)}}
                    "playing"->edit(r){it.copy(playing=true,seen=true)}}}
        }
    }
    private var codec=""
    private fun tell(){
        val s=state?:return
        val o=JsonObject().apply{addProperty("t","state");addProperty("mode",if(s.live)"live" else "wait");addProperty("name",FacePrefs.name(app));addProperty("mask",s.mask)}
        run?.put('J',o.toString().toByteArray())
    }

    /** A line under the picture on the customer's page. [heard] tells them that the call is being listened to. */
    fun caption(id:String,text:String,heard:Boolean){
        val o=JsonObject().apply{addProperty("t","caption");addProperty("id",id);addProperty("text",text.take(600));addProperty("ai",CaptionTalk.foreign(FaceCaptions.language));addProperty("heard",heard)}
        run?.put('J',o.toString().toByteArray())
    }
    fun voice(code:String){state=state?.copy(voice=code)}
    /** The owner calls back in person: the call ends, the picture and its address stay. */
    var redialing=false;private set
    fun redial(){
        val s=state?:return
        if(s.number.isEmpty())return
        redialing=true;state=s.copy(voice="REDIAL",fromMenu=false);withdraw(app)
        com.aicallagent.app.CallAccessibilityService.hangUp()
        val r=run;main.postDelayed({if(redialing&&run===r)close()},90_000)
    }
    /** The old call is over; dials the new one. */
    internal fun dialAgain(){
        val s=state?:return
        main.postDelayed({if(redialing&&state!=null)runCatching{app.startActivity(Intent(Intent.ACTION_CALL,Uri.fromParts("tel",s.number,null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
            .onFailure{Log.w(TAG,"redial",it);redialing=false;state=state?.copy(voice="FAILED",note="다시 걸지 못했습니다. 전화 앱에서 걸어 주세요.")}},1200)
    }
    internal fun dialed(){redialing=false;state=state?.copy(voice="DONE")}

    /** Shows the owner. Must be called while SSAI is on screen: Android keeps the camera from apps in the background. */
    fun show(){
        val r=run?:return
        if(camera!=null||!allowed(app,Manifest.permission.CAMERA))return
        runCatching{ContextCompat.startForegroundService(app,Intent(app,FaceService::class.java))}.onFailure{Log.w(TAG,"service",it)}
        val c=FaceCamera(app,object:FaceCamera.Listener{
            override fun picture(key:Boolean,us:Long,data:ByteArray){
                val b=java.nio.ByteBuffer.allocate(9+data.size).put(if(key)1 else 0).putLong(us).put(data).array()
                r.put('V',b,key)
            }
            override fun camera(running:Boolean,mask:Boolean,face:Boolean,why:String){main.post{
                val s=state;if(run!==r||s==null)return@post
                state=s.copy(live=running,mask=mask,tracked=face,note=why)
                if(s.live!=running||s.mask!=mask)tell()
            }}
        })
        camera=c
        state?.let{c.use(it.front,FacePrefs.mask(app))}
        c.start()
        if(codec.isNotEmpty())c.encode(codec)
    }
    fun face(front:Boolean,mask:Boolean){val s=state?:return;state=s.copy(front=front,note="");camera?.use(front||mask,mask)}

    /** Sends the address by text message from this phone's own number. */
    fun send(){
        val s=state?:return;val r=run?:return
        if(s.number.isEmpty()||s.sent==LinkSent.SENDING)return
        if(!allowed(app,Manifest.permission.SEND_SMS)){state=s.copy(sent=LinkSent.FAILED,note="문자 보내기 권한이 필요합니다.");return}
        state=s.copy(sent=LinkSent.SENDING,note="")
        val action="com.hitel.ssai.LINK_SENT"
        val done=object:android.content.BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){
            val ok=resultCode==android.app.Activity.RESULT_OK
            runCatching{app.unregisterReceiver(this)}
            edit(r){it.copy(sent=if(ok)LinkSent.YES else LinkSent.FAILED,note=if(ok)"" else "문자를 보내지 못했습니다. 주소를 직접 보내 주세요.")}
        }}
        ContextCompat.registerReceiver(app,done,android.content.IntentFilter(action),ContextCompat.RECEIVER_NOT_EXPORTED)
        runCatching{
            @Suppress("DEPRECATION") val sms=if(Build.VERSION.SDK_INT>=31)app.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            val parts=sms.divideMessage(FaceTalk.message(FacePrefs.name(app),s.url))
            val sent=PendingIntent.getBroadcast(app,81,Intent(action).setPackage(app.packageName),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
            sms.sendMultipartTextMessage(s.number,null,parts,ArrayList<PendingIntent?>(parts.size).apply{repeat(parts.size){add(if(it==parts.size-1)sent else null)}},null)
        }.onFailure{Log.w(TAG,"sms",it);runCatching{app.unregisterReceiver(done)};state=state?.copy(sent=LinkSent.FAILED,note="문자를 보내지 못했습니다. 주소를 직접 보내 주세요.")}
    }
    /** Opens the message app with the text ready; the owner presses send. */
    fun compose(context:Context){val s=state?:return
        runCatching{context.startActivity(Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+s.number)).putExtra("sms_body",FaceTalk.message(FacePrefs.name(app),s.url)))}}
    /** Opens the phone's mail app with the address and text ready; the owner presses send there. False when there is no mail app. */
    fun mail(context:Context,to:String):Boolean {
        val s=state?:return false
        FacePrefs.setMail(app,to)
        val name=FacePrefs.name(app)
        return runCatching{context.startActivity(Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:"+Uri.encode(to,"@")+"?subject="+Uri.encode(FaceTalk.subject(name))+"&body="+Uri.encode(FaceTalk.message(name,s.url)))))}.isSuccess
    }
    fun link()=state?.let{FaceTalk.message(FacePrefs.name(app),it.url)}.orEmpty()
    fun wrote(number:String){state=state?.copy(number=FaceTalk.textable(number).orEmpty())}

    /** The call is over, or the owner ended the video: the address stops working at once. */
    fun close(){
        val last=state?:return
        redialing=false
        if(!last.seen)FaceCaptions.stop() else if(!last.fromMenu)CallCenter.keepVideo(last)
        camera?.close();camera=null;codec=""
        run?.stop();run=null;state=null
        app.stopService(Intent(app,FaceService::class.java))
        runCatching{app.getSystemService(NotificationManager::class.java).cancel(ASK)}
    }

    // ---- Notifications ----
    private const val ASK=74
    private fun opens(c:Context,id:String,code:Int)=PendingIntent.getActivity(c,code,Intent(c,MainActivity::class.java).setAction("open:face:$id").putExtra("page","face").putExtra("id",id)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun channel(c:Context,id:String,name:String,level:Int):String{c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(id,name,level));return id}
    /** The owner is on a call of their own: one tap leads to the video. */
    fun offer(c:Context,who:String,number:String){runCatching{c.getSystemService(NotificationManager::class.java).notify(ASK,Notification.Builder(c,channel(c,"face-offer","통화 중 영상 상담",NotificationManager.IMPORTANCE_LOW))
        .setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("통화 중 · 영상 상담을 할 수 있어요").setContentText(who).setContentIntent(opens(c,"call:$number",82))
        .addAction(Notification.Action.Builder(null,"영상 상담",opens(c,"call:$number",82)).build()).build())}}
    /** A customer chose the video on the menu and is waiting for a person. */
    fun ask(c:Context,who:String){runCatching{c.getSystemService(NotificationManager::class.java).notify(ASK,Notification.Builder(c,channel(c,"face-ask","영상 상담 요청",NotificationManager.IMPORTANCE_HIGH))
        .setSmallIcon(android.R.drawable.ic_menu_camera).setCategory(Notification.CATEGORY_CALL).setContentTitle("영상 상담을 기다리고 있어요").setContentText(who).setContentIntent(opens(c,"menu",83))
        .addAction(Notification.Action.Builder(null,"얼굴 보이며 이어받기",opens(c,"menu",83)).build()).build())}}
    /** Something the owner has to know while Samsung's screen covers SSAI. */
    fun tellOwner(c:Context,title:String,text:String,redial:Boolean=false){runCatching{c.getSystemService(NotificationManager::class.java).notify(ASK,Notification.Builder(c,channel(c,"face-ask","영상 상담 요청",NotificationManager.IMPORTANCE_HIGH))
        .setSmallIcon(android.R.drawable.ic_menu_camera).setAutoCancel(true).setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text)).setContentIntent(opens(c,"",86))
        .apply{if(redial)addAction(Notification.Action.Builder(null,"끊고 내가 다시 걸기",PendingIntent.getBroadcast(c,87,Intent(c,CallActions::class.java).setAction("face-redial"),PendingIntent.FLAG_IMMUTABLE)).build())}.build())}}
    /** SSAI comes back in front once Samsung's screen has done its part. */
    fun front(c:Context){runCatching{c.startActivity(Intent(c,MainActivity::class.java).setAction("open:face:").putExtra("page","face").putExtra("id","").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK))}}
    fun withdraw(c:Context){runCatching{c.getSystemService(NotificationManager::class.java).cancel(ASK)}}
    internal fun sharing(c:Context)=Notification.Builder(c,channel(c,"face-live","얼굴 영상 전송",NotificationManager.IMPORTANCE_LOW)).setSmallIcon(android.R.drawable.ic_menu_camera).setOngoing(true)
        .setContentTitle("상대방에게 내 얼굴을 보여 주는 중").setContentText("누르면 영상 상담 화면을 엽니다.").setContentIntent(opens(c,"menu",84))
        .addAction(Notification.Action.Builder(null,"영상 끝내기",PendingIntent.getBroadcast(c,85,Intent(c,CallActions::class.java).setAction("face-stop"),PendingIntent.FLAG_IMMUTABLE)).build()).build()
    /** For instrumented tests of the screens. */
    internal fun preview(s:FaceState?){state=s}
}

/** Keeps the camera while Samsung's call screen covers SSAI. */
class FaceService:Service(){
    private var wake:PowerManager.WakeLock?=null
    override fun onBind(i:Intent?):IBinder?=null
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
        runCatching{
            if(Build.VERSION.SDK_INT>=30)startForeground(73,FaceCall.sharing(this),ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA) else startForeground(73,FaceCall.sharing(this))
            if(wake==null)wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssai:face").apply{acquire(3*3600_000L)}
        }.onFailure{Log.w("SsaiFace","foreground",it);stopSelf()}
        if(FaceCall.state==null)stopSelf()
        return START_NOT_STICKY
    }
    override fun onDestroy(){wake?.let{if(it.isHeld)it.release()};wake=null;super.onDestroy()}
}
