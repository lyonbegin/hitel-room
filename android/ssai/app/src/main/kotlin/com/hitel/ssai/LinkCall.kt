package com.hitel.ssai

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.hitel.speakeronly.CallEars
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

enum class LinkStage{RING,JOINING,LIVE,OVER}
/** A customer calling through one of the owner's links. */
data class LinkState(val id:String,val title:String,val lang:String="ko",val stage:LinkStage=LinkStage.RING,val camera:String="face",val live:Boolean=false,val tracked:Boolean=false,
    val muted:Boolean=false,val speaker:Boolean=true,val theirs:Boolean=false,val captions:Boolean=false,val lines:List<FaceLine> = emptyList(),val note:String="",val why:String="",
    val practice:Boolean=false,val joined:Long=0,val broken:Boolean=false,val began:Long=System.currentTimeMillis()){
    val who get()=LinkTalk.who(title,lang)
    val active get()=stage!=LinkStage.OVER
}

/** The phone's end of a link call: it rings, and only after 받기 do picture and sound begin, straight between the two phones. */
object LinkCall {
    private const val TAG="SsaiLink";private const val RING=76;const val TALK=77;private const val SAID=78
    var state by mutableStateOf<LinkState?>(null);private set
    var picture by mutableStateOf<VideoTrack?>(null);private set
    var camera by mutableStateOf<FaceCamera?>(null);private set
    val egl get()=talk?.egl
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadExecutor()
    private lateinit var app:Context
    private val http by lazy{OkHttpClient.Builder().pingInterval(15,TimeUnit.SECONDS).connectTimeout(10,TimeUnit.SECONDS).readTimeout(0,TimeUnit.SECONDS).build()}
    private var ws:WebSocket?=null;private var joined=false;private var accepted=false
    private var talk:Talk?=null;private var wake:PowerManager.WakeLock?=null
    private val timeout=Runnable{state?.let{if(it.stage==LinkStage.RING||it.stage==LinkStage.JOINING)finish("missed")}}
    private fun edit(change:(LinkState)->LinkState){state=state?.let(change)}
    private fun manager(c:Context)=c.getSystemService(NotificationManager::class.java)

    // ---- Ringing ----
    fun incoming(context:Context,d:Map<String,String>){
        val c=context.applicationContext;val id=d["call"]?:return
        // Awake until the owner has had their chance to answer.
        val lock=c.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssai:link").apply{setReferenceCounted(false);acquire(50_000)}
        main.post{
            app=c
            if(state?.active==true){lock.release();return@post}
            clear();wake=lock
            state=LinkState(id,d["title"].orEmpty(),d["lang"]?:"ko",camera=d["camera"]?.takeIf{it in LinkTalk.cameras}?:"face",practice=d["type"]=="test")
            ring(c)
            main.removeCallbacks(timeout);main.postDelayed(timeout,45_000)
            if(!state!!.practice)connect(id)
            // With SSAI on the screen there is no need to go through the notification.
            runCatching{c.startActivity(screen(c,""))}
        }
    }
    /** The customer gave up, or nobody answered, before this phone had joined. */
    fun gone(context:Context,d:Map<String,String>){
        val c=context.applicationContext
        main.post{app=c;val s=state;if(s?.id==d["call"]&&s?.active==true){if(s.stage==LinkStage.RING)finish(d["state"]?:"missed")} else if(s?.id!=d["call"])missed(c,d["call"].orEmpty(),LinkTalk.who(d["title"].orEmpty(),d["lang"]?:"ko"))}
        LinkCenter.fetch(c)
    }
    private fun screen(c:Context,action:String)=Intent(c,RingActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    private fun opens(c:Context,action:String,code:Int)=PendingIntent.getActivity(c,code,screen(c,action),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun does(c:Context,action:String,code:Int)=PendingIntent.getBroadcast(c,code,Intent(c,LinkActions::class.java).setAction(action),PendingIntent.FLAG_IMMUTABLE)
    internal fun ringChannel(c:Context):String{
        manager(c).createNotificationChannel(NotificationChannel("link-ring","내 링크로 걸려 온 전화",NotificationManager.IMPORTANCE_HIGH).apply{
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            enableVibration(true);vibrationPattern=longArrayOf(0,1000,900,1000,900);lockscreenVisibility=Notification.VISIBILITY_PUBLIC})
        return "link-ring"
    }
    private fun ring(c:Context){
        val s=state?:return
        val b=Notification.Builder(c,ringChannel(c)).setSmallIcon(android.R.drawable.sym_call_incoming).setCategory(Notification.CATEGORY_CALL).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentTitle(if(s.practice)"연습 전화" else s.who).setContentText("SSAI 영상 상담").setOngoing(true).setTimeoutAfter(45_000)
            .setContentIntent(opens(c,"",91)).setFullScreenIntent(opens(c,"",91),true)
        if(Build.VERSION.SDK_INT>=31)b.setStyle(Notification.CallStyle.forIncomingCall(Person.Builder().setName(if(s.practice)"연습 전화" else s.who).setImportant(true).build(),does(c,"link-decline",92),opens(c,"accept",93)))
        else b.addAction(Notification.Action.Builder(null,"거절",does(c,"link-decline",92)).build()).addAction(Notification.Action.Builder(null,"받기",opens(c,"accept",93)).build())
        // It rings on, as a phone does, until it is answered.
        runCatching{manager(c).notify(RING,b.build().apply{flags=flags or Notification.FLAG_INSISTENT})}.onFailure{Log.w(TAG,"ring",it)}
    }
    // While the call screen is in front it makes the sound itself, so no banner lies over it.
    private var bell:android.media.Ringtone?=null
    val sounding get()=bell!=null||::app.isInitialized&&runCatching{manager(app).activeNotifications.any{it.id==RING}}.getOrDefault(false)
    @Suppress("DEPRECATION") fun inFront(c:Context,yes:Boolean){
        if(!yes){if(bell!=null){hush();if(state?.stage==LinkStage.RING)ring(c.applicationContext)};return}
        if(state?.stage!=LinkStage.RING||bell!=null)return
        val look=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val r=runCatching{RingtoneManager.getRingtone(c.applicationContext,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))}.getOrNull()?:return
        r.audioAttributes=look;if(Build.VERSION.SDK_INT>=28)r.isLooping=true
        runCatching{r.play()}.onFailure{return}
        bell=r
        if(c.getSystemService(AudioManager::class.java).ringerMode!=AudioManager.RINGER_MODE_SILENT)runCatching{c.getSystemService(android.os.Vibrator::class.java).vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0,1000,900),0),look)}
        manager(c).cancel(RING)
    }
    private fun hush(){bell?.let{b->runCatching{b.stop()};runCatching{app.getSystemService(android.os.Vibrator::class.java).cancel()}};bell=null}
    private fun missed(c:Context,id:String,who:String)=tell(c,id,"받지 못한 영상 상담",who)
    /** Said once, and kept in the list of notices. */
    fun tell(c:Context,id:String,title:String,text:String){
        manager(c).createNotificationChannel(NotificationChannel("link-said","내 링크 소식",NotificationManager.IMPORTANCE_HIGH))
        val record=LinkTalk.recordId(id)
        if(SsaiStore.get(c).state.notices.any{it.id==record&&it.title==title&&title=="받지 못한 영상 상담"})return
        SsaiStore.get(c).update{it.notice(Notice(title=title,text=text.replace('\n',' ').take(120),page="record",id=record))}
        runCatching{manager(c).notify(id,SAID,Notification.Builder(c,"link-said").setSmallIcon(android.R.drawable.sym_call_missed).setAutoCancel(true).setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(PendingIntent.getActivity(c,id.hashCode(),Intent(c,MainActivity::class.java).setAction("open:link:$id").putExtra("page","record").putExtra("id",record).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build())}
    }

    // ---- The owner's buttons ----
    /** Needs the microphone; without the camera the customer hears but does not see. */
    fun accept(){
        val s=state?:return
        if(s.stage!=LinkStage.RING)return
        manager(app).cancel(RING);hush()
        if(s.practice){state=s.copy(stage=LinkStage.OVER,why="practice");clear();leave(6000);return}
        accepted=true;state=s.copy(stage=LinkStage.JOINING)
        runCatching{ContextCompat.startForegroundService(app,Intent(app,LinkService::class.java))}.onFailure{Log.w(TAG,"service",it)}
        if(joined)send("accept")
    }
    fun decline(){val s=state?:return;if(s.stage==LinkStage.RING){if(!s.practice)send("decline");finish("declined")}}
    fun hang(){if(state?.active==true){send("hang");finish("ended")}}
    fun mute(){edit{it.copy(muted=!it.muted)};talk?.mute(state!!.muted)}
    fun speaker(){edit{it.copy(speaker=!it.speaker)};talk?.route(state!!.speaker)}
    fun look(kind:String){val s=state?:return;state=s.copy(camera=kind,note="");camera?.use(kind!="back",kind=="mask")}
    fun captions(on:Boolean){
        val s=state?:return
        if(on&&CallAi.key(app).isBlank()){state=s.copy(note="자막을 쓰려면 설정 › AI에서 OpenAI 키를 연결해 주세요.");return}
        state=s.copy(captions=on,note="")
        if(on)listen(s.lang) else{ears.forEach{it.close()};ears=emptyList()}
    }
    /** The end is shown for a moment, also when nobody looks at the screen just then. */
    private fun leave(ms:Long){val id=state?.id;main.postDelayed({if(state?.id==id&&state?.active==false)state=null},ms)}

    // ---- The relay carries only the signals ----
    private fun send(type:String,fill:JsonObject.()->Unit={}){ws?.send(JsonObject().apply{addProperty("type",type);fill()}.toString())}
    private fun connect(id:String,tries:Int=0){
        val old=ws
        lateinit var mine:WebSocket
        fun on(block:()->Unit)=main.post{if(ws===mine&&state?.id==id&&state?.active==true)block()}
        fun again()=on{joined=false;if(tries<40)main.postDelayed({if(ws===mine&&state?.id==id&&state?.active==true)connect(id,tries+1)},800) else finish("ended")}
        mine=http.newWebSocket(Request.Builder().url(LinkCenter.relay+"/ssai/ws").build(),object:WebSocketListener(){
            override fun onOpen(w:WebSocket,response:Response){w.send(JsonObject().apply{addProperty("type","join");addProperty("role","phone");addProperty("call",id);addProperty("secret",LinkCenter.secret(app))}.toString())}
            override fun onMessage(w:WebSocket,text:String){on{runCatching{hear(JsonParser.parseString(text).asJsonObject)}.onFailure{Log.w(TAG,"signal",it)}}}
            override fun onClosing(w:WebSocket,code:Int,reason:String){w.close(1000,null);again()}
            override fun onFailure(w:WebSocket,t:Throwable,r:Response?){Log.i(TAG,"relay "+t.message);again()}
        })
        ws=mine;old?.cancel()
    }
    private fun hear(o:JsonObject){
        when(o.get("type")?.asString){
            "call"->{joined=true
                if(o.get("state")?.asString=="ringing"){if(accepted)send("accept")}
                else if(talk==null)begin(o.getAsJsonArray("iceServers")) else{talk?.flush();if(state?.broken==true)send("again")}}
            "accepted"->begin(o.getAsJsonArray("iceServers"))
            "signal"->talk?.signal(o.getAsJsonObject("data"))
            "camera"->edit{it.copy(theirs=o.get("on")?.asBoolean==true)}
            "over"->finish(when(val w=o.get("state")?.asString){"gone",null->if(state?.stage==LinkStage.RING)"cancelled" else "ended";else->w})
        }
    }
    private fun begin(ice:JsonArray?){
        if(talk!=null)return
        main.removeCallbacks(timeout)
        edit{it.copy(stage=LinkStage.LIVE)}
        val t=runCatching{Talk(app,ice?:JsonArray())}.getOrElse{Log.e(TAG,"webrtc",it);edit{s->s.copy(note="이 휴대폰에서 영상 상담을 시작하지 못했습니다.")};send("hang");finish("ended");return}
        talk=t
        if(FaceCall.allowed(app,Manifest.permission.CAMERA)){
            val c=FaceCamera(app,object:FaceCamera.Listener{
                override fun picture(key:Boolean,us:Long,data:ByteArray)=Unit
                override fun camera(running:Boolean,mask:Boolean,face:Boolean,why:String){main.post{if(talk===t)edit{it.copy(live=running,tracked=face,note=why,camera=if(it.camera=="mask"&&running&&!mask&&why.isNotEmpty())"face" else it.camera)}}}
            })
            camera=c;val kind=state!!.camera
            c.use(kind!="back",kind=="mask");c.feed(t.surface);c.start()
        }else edit{it.copy(note="카메라 권한이 없어 목소리만 들립니다.")}
        if(CaptionTalk.foreign(state!!.lang)&&FaceCaptions.auto(app)&&CallAi.key(app).isNotBlank())captions(true)
    }

    /** [why]: ended, missed, cancelled, declined */
    private fun finish(why:String){
        val s=state?:return
        if(!s.active)return
        state=s.copy(stage=LinkStage.OVER,why=why,live=false,theirs=false)
        manager(app).cancel(RING)
        val wasLive=s.stage==LinkStage.LIVE
        clear();leave(if(s.practice)6000 else 2500)
        if(s.practice)return
        if(wasLive)keep(s) else if(why=="missed"||why=="cancelled")missed(app,s.id,s.who)
        // The relay writes the end down a moment later; notes left after the call come the same way.
        main.postDelayed({LinkCenter.fetch(app)},if(wasLive)6000 else 1500)
    }
    private fun clear(){
        hush()
        main.removeCallbacks(timeout);accepted=false;joined=false
        ears.forEach{it.close()};ears=emptyList()
        camera?.close();camera=null;picture=null
        talk?.close();talk=null
        val w=ws;ws=null;main.postDelayed({w?.close(1000,null)},300)
        wake?.let{if(it.isHeld)it.release()};wake=null
        if(::app.isInitialized)app.stopService(Intent(app,LinkService::class.java))
    }
    private fun keep(s:LinkState){
        val c=app;val store=SsaiStore.get(c);val id=LinkTalk.recordId(s.id)
        // The last sentence is still being recognised.
        main.postDelayed({
            val lines=late.takeIf{it.first==s.id}?.second?:s.lines
            store.update{it.putRecord((it.records.find{r->r.id==id}?:Record(id=id,lineId=it.line().id,crewName="영상 상담",caller=s.who,channel=Record.VIDEO,time=s.began,status="상담 완료",closed=true)).let{r->r.copy(turns=lines.map(CaptionTalk::turn)+r.turns)})}
            if(lines.isNotEmpty()&&!CallPrefs.local(c))worker.execute{
                val text=runCatching{CallAi.complete(c,CallTalk.videoSummary,listOf("user" to lines.joinToString("\n"){(if(it.mine)"주인: " else "고객: ")+CaptionTalk.turn(it).text}),40000).trim()}.getOrDefault("")
                if(text.isNotBlank())main.post{store.update{st->st.records.find{it.id==id}?.let{r->st.putRecord(r.copy(summary=text.take(600)))}?:st}}
            }
        },4000)
    }

    // ---- Captions: each voice is heard by itself, so nobody has to guess who spoke ----
    @Volatile private var ears=emptyList<CallEars>()
    private var late="" to emptyList<FaceLine>()
    private fun listen(code:String){
        val id=state?.id?:return;val key=CallAi.key(app);val foreign=CaptionTalk.foreign(code);val lang=CaptionTalk.name(code)
        fun ear(mine:Boolean)=CallEars(key,if(mine)"한국어로 하는 상담입니다." else (if(foreign)lang else "한국어")+"로 하는 상담입니다.",object:CallEars.Listener{
            override fun heard(text:String){worker.execute{
                val to=if(!foreign)"" else runCatching{CallAi.complete(app,if(mine)CaptionTalk.one("한국어",lang) else CaptionTalk.one(lang,"한국어"),listOf("user" to text),15000).trim()}.getOrDefault("")
                main.post{
                    val line=FaceLine(mine,text,to)
                    // The last words may be recognised after the call, when its screen is already gone.
                    late=id to ((if(late.first==id)late.second else emptyList())+line).takeLast(400)
                    if(state?.id==id){edit{it.copy(lines=late.second,note="")};if(mine&&state?.active==true)send("caption"){addProperty("text",(to.ifBlank{text}).take(600))}}
                }
            }}
            override fun failed(why:String){main.post{if(state?.id==id)edit{it.copy(note="자막을 만들지 못했습니다. 통화는 계속됩니다.")}}}
        })
        ears=listOf(ear(true),ear(false))
        LinkTalk.told[code]?.let{t->send("caption"){addProperty("text",t)}}
    }

    // ---- Picture and sound ----
    private class Talk(private val app:Context,ice:JsonArray){
        val egl:EglBase=EglBase.create()
        private val thread=HandlerThread("link-rtc").apply{start()};private val rtc=Handler(thread.looper)
        private val audio=app.getSystemService(AudioManager::class.java)
        private val helper=SurfaceTextureHelper.create("link-video",egl.eglBaseContext)
        val surface:Surface
        private val device:JavaAudioDeviceModule;private val factory:PeerConnectionFactory;private val peer:PeerConnection
        private val videoSource:VideoSource;private val audioSource:AudioSource;private val voice:AudioTrack;private val video:VideoTrack
        private val early=ArrayList<IceCandidate>();private var remote=false;private var closed=false
        private val held=ArrayList<JsonObject>()
        private var focus:AudioFocusRequest?=null
        private val before=audio.mode
        init{
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(app).createInitializationOptions())
            device=JavaAudioDeviceModule.builder(app).setUseHardwareAcousticEchoCanceler(true).setUseHardwareNoiseSuppressor(true)
                .setSamplesReadyCallback{s->ears.firstOrNull()?.let{e->if(state?.muted!=true)e.pcm(s.data,s.sampleRate,s.channelCount)}}.createAudioDeviceModule()
            factory=PeerConnectionFactory.builder().setAudioDeviceModule(device).setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext,true,true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext)).createPeerConnectionFactory()
            videoSource=factory.createVideoSource(false)
            helper.setTextureSize(FaceCamera.W,FaceCamera.H);surface=Surface(helper.surfaceTexture)
            videoSource.capturerObserver.onCapturerStarted(true)
            helper.startListening{f->videoSource.capturerObserver.onFrameCaptured(f)}
            video=factory.createVideoTrack("face",videoSource);audioSource=factory.createAudioSource(MediaConstraints());voice=factory.createAudioTrack("voice",audioSource)
            val servers=ice.mapNotNull{e->runCatching{val o=e.asJsonObject;val u=o.get("urls").let{x->if(x.isJsonArray)x.asJsonArray.map{it.asString} else listOf(x.asString)}
                PeerConnection.IceServer.builder(u).setUsername(o.get("username")?.asString.orEmpty()).setPassword(o.get("credential")?.asString.orEmpty()).createIceServer()}.getOrNull()}
            val config=PeerConnection.RTCConfiguration(servers).apply{sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN;continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY}
            peer=factory.createPeerConnection(config,object:PeerConnection.Observer{
                override fun onIceCandidate(c:IceCandidate){out(JsonObject().apply{addProperty("candidate",c.sdp);addProperty("sdpMid",c.sdpMid);addProperty("sdpMLineIndex",c.sdpMLineIndex)})}
                override fun onConnectionChange(s:PeerConnection.PeerConnectionState){Log.i(TAG,"peer $s");main.post{if(talk===this@Talk)when(s){
                    PeerConnection.PeerConnectionState.CONNECTED->edit{it.copy(joined=if(it.joined==0L)System.currentTimeMillis() else it.joined,broken=false)}
                    PeerConnection.PeerConnectionState.DISCONNECTED,PeerConnection.PeerConnectionState.FAILED->edit{it.copy(broken=true)}
                    else->Unit}}}
                override fun onTrack(t:RtpTransceiver){when(val k=t.receiver.track()){
                    is VideoTrack->main.post{if(talk===this@Talk)picture=k}
                    is AudioTrack->k.addSink{data,bits,rate,channels,frames,_->if(bits==16)ears.getOrNull(1)?.let{e->val b=ByteArray(frames*channels*2);data.duplicate().get(b);e.pcm(b,rate,channels)}}
                }}
                override fun onSignalingChange(s:PeerConnection.SignalingState)=Unit
                override fun onIceConnectionChange(s:PeerConnection.IceConnectionState)=Unit
                override fun onIceConnectionReceivingChange(b:Boolean)=Unit
                override fun onIceGatheringChange(s:PeerConnection.IceGatheringState)=Unit
                override fun onIceCandidatesRemoved(c:Array<out IceCandidate>)=Unit
                override fun onAddStream(s:MediaStream)=Unit
                override fun onRemoveStream(s:MediaStream)=Unit
                override fun onDataChannel(d:DataChannel)=Unit
                override fun onRenegotiationNeeded()=Unit
            })?:error("no peer connection")
            peer.addTrack(voice,listOf("ssai"));peer.addTrack(video,listOf("ssai"))
            focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).build().also{audio.requestAudioFocus(it)}
            audio.mode=AudioManager.MODE_IN_COMMUNICATION
            route(true)
        }
        private open class Sdp(val what:String):SdpObserver{
            override fun onCreateSuccess(d:SessionDescription)=Unit
            override fun onSetSuccess()=Unit
            override fun onCreateFailure(e:String?){Log.w(TAG,"$what $e")}
            override fun onSetFailure(e:String?){Log.w(TAG,"$what $e")}
        }
        /** While the relay is away, what has to be said is kept. */
        private fun out(data:JsonObject){main.post{if(talk===this||talk==null){if(LinkCall.joined)send("signal"){add("data",data)} else held.add(data)}}}
        fun flush(){val h=held.toList();held.clear();h.forEach{d->send("signal"){add("data",d)}}}
        fun signal(o:JsonObject){rtc.post{
            if(closed)return@post
            if(o.has("sdp")){
                peer.setRemoteDescription(object:Sdp("remote"){override fun onSetSuccess(){rtc.post{if(!closed){
                    remote=true;early.forEach{peer.addIceCandidate(it)};early.clear()
                    peer.createAnswer(object:Sdp("answer"){override fun onCreateSuccess(d:SessionDescription){rtc.post{if(!closed)peer.setLocalDescription(object:Sdp("local"){override fun onSetSuccess(){out(JsonObject().apply{addProperty("type","answer");addProperty("sdp",d.description)})}},d)}}},MediaConstraints())
                }}}},SessionDescription(SessionDescription.Type.OFFER,o.get("sdp").asString))
            }else if(o.get("candidate")?.isJsonNull==false){
                val c=IceCandidate(o.get("sdpMid")?.takeIf{!it.isJsonNull}?.asString,o.get("sdpMLineIndex")?.takeIf{!it.isJsonNull}?.asInt?:0,o.get("candidate").asString)
                if(remote)peer.addIceCandidate(c) else early.add(c)
            }
        }}
        fun mute(on:Boolean){voice.setEnabled(!on)}
        /** An earphone that is connected is always preferred. */
        @Suppress("DEPRECATION") fun route(loud:Boolean){
            if(Build.VERSION.SDK_INT>=31){
                val near=setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO,AudioDeviceInfo.TYPE_BLE_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADSET,AudioDeviceInfo.TYPE_WIRED_HEADPHONES,AudioDeviceInfo.TYPE_USB_HEADSET)
                val all=audio.availableCommunicationDevices
                val to=all.firstOrNull{it.type in near}?:all.firstOrNull{it.type==if(loud)AudioDeviceInfo.TYPE_BUILTIN_SPEAKER else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE}
                if(to!=null)runCatching{audio.setCommunicationDevice(to)}
            }else audio.isSpeakerphoneOn=loud&&!audio.isWiredHeadsetOn&&!audio.isBluetoothScoOn
        }
        fun close(){
            if(Build.VERSION.SDK_INT>=31)audio.clearCommunicationDevice() else @Suppress("DEPRECATION"){audio.isSpeakerphoneOn=false}
            audio.mode=if(before==AudioManager.MODE_IN_COMMUNICATION)AudioManager.MODE_NORMAL else before;focus?.let{audio.abandonAudioFocusRequest(it)}
            // The camera draws into this surface and the screens into this context; both leave a moment later.
            main.postDelayed({rtc.post{
                closed=true
                runCatching{helper.stopListening();peer.dispose();video.dispose();voice.dispose();videoSource.dispose();audioSource.dispose();factory.dispose();device.release();surface.release();helper.dispose();egl.release()}.onFailure{Log.w(TAG,"close",it)}
                thread.quitSafely()
            }},700)
        }
    }
    internal fun talking(c:Context):Notification {
        manager(c).createNotificationChannel(NotificationChannel("link-live","영상 상담 중",NotificationManager.IMPORTANCE_LOW))
        val b=Notification.Builder(c,"link-live").setSmallIcon(android.R.drawable.sym_call_incoming).setOngoing(true).setCategory(Notification.CATEGORY_CALL).setContentTitle(state?.who?:"영상 상담").setContentText("영상 상담 중 · 누르면 화면을 엽니다").setContentIntent(opens(c,"",91))
        if(Build.VERSION.SDK_INT>=31)b.setStyle(Notification.CallStyle.forOngoingCall(Person.Builder().setName(state?.who?:"영상 상담").build(),does(c,"link-hang",94))) else b.addAction(Notification.Action.Builder(null,"끊기",does(c,"link-hang",94)).build())
        return b.build()
    }
    /** For instrumented tests of the screens. */
    internal fun preview(c:Context,s:LinkState?){app=c.applicationContext;state=s}
}
class LinkActions:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){when(i.action){"link-decline"->LinkCall.decline();"link-hang"->LinkCall.hang()}}}

/** Keeps camera and microphone while the owner looks at something else. */
class LinkService:Service(){
    private var wake:PowerManager.WakeLock?=null
    override fun onBind(i:Intent?):IBinder?=null
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
        runCatching{
            val n=LinkCall.talking(this)
            var kind=0
            if(FaceCall.allowed(this,Manifest.permission.RECORD_AUDIO))kind=kind or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            if(FaceCall.allowed(this,Manifest.permission.CAMERA))kind=kind or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
            if(Build.VERSION.SDK_INT>=30)startForeground(LinkCall.TALK,n,kind) else startForeground(LinkCall.TALK,n)
            if(wake==null)wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssai:link-live").apply{acquire(3*3600_000L)}
        }.onFailure{Log.w("SsaiLink","foreground",it);stopSelf()}
        if(LinkCall.state?.active!=true)stopSelf()
        return START_NOT_STICKY
    }
    override fun onDestroy(){wake?.let{if(it.isHeld)it.release()};wake=null;super.onDestroy()}
}
