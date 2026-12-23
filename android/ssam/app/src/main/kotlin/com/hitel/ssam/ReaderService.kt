package com.hitel.ssam

// 화면을 끄거나 다른 앱을 써도 책 읽기와 팟캐스트를 이어 준다
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.*
import android.media.session.*
import android.os.*
import kotlinx.coroutines.*
import androidx.compose.runtime.snapshotFlow

class ReaderService:Service(){
    companion object{
        var reader:Reader?=null
        private const val CHANNEL="reading"
        fun start(ctx:Context,r:Reader){
            reader=r
            runCatching{ctx.startForegroundService(Intent(ctx,ReaderService::class.java))}
        }
    }
    private val scope=MainScope()
    private lateinit var session:MediaSession
    private lateinit var audio:AudioManager
    private lateinit var focus:AudioFocusRequest
    private var wake:PowerManager.WakeLock?=null
    private var waiting=false
    private val unplugged=object:BroadcastReceiver(){override fun onReceive(c:Context?,i:Intent?){reader?.pausePlay()}}
    override fun onBind(i:Intent?)=null
    override fun onCreate(){
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"책 읽기와 팟캐스트",NotificationManager.IMPORTANCE_LOW))
        audio=getSystemService(AudioManager::class.java)
        session=MediaSession(this,"SSAM reader").apply{
            setCallback(object:MediaSession.Callback(){
                override fun onPlay(){reader?.carryOn()}
                override fun onPause(){reader?.pausePlay()}
                override fun onStop(){reader?.pausePlay();stopSelf()}
                override fun onSkipToNext(){reader?.skip(1)}
                override fun onSkipToPrevious(){reader?.skip(-1)}
            });isActive=true
        }
        focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener{when(it){
                // 전화 같은 짧은 방해가 끝나면 저절로 이어 간다
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK->if(reader?.playing==true){waiting=true;reader?.pausePlay()}
                AudioManager.AUDIOFOCUS_LOSS->{waiting=false;reader?.pausePlay()}
                AudioManager.AUDIOFOCUS_GAIN->if(waiting){waiting=false;reader?.carryOn()}
            }}.build()
        wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssam:reader").apply{setReferenceCounted(false)}
        val filter=IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if(Build.VERSION.SDK_INT>=33)registerReceiver(unplugged,filter,RECEIVER_NOT_EXPORTED) else registerReceiver(unplugged,filter)
        var held=false
        scope.launch{
            snapshotFlow{reader?.let{Triple(it.active,it.book?.title.orEmpty(),it.nowLine)}}.collect{s->
                if(s==null||s.second.isEmpty()){stopSelf();return@collect}
                if(s.first){
                    wake?.acquire(4*60*60*1000L)
                    if(!held){held=true;audio.requestAudioFocus(focus)}
                }else{wake?.release();if(!waiting&&held){held=false;audio.abandonAudioFocusRequest(focus)}}
                getSystemService(NotificationManager::class.java).notify(7,note(s.first,s.second,s.third))
            }
        }
        // 멈춘 채 오래 두면 알림을 거둔다
        scope.launch{var idle=0;while(true){delay(30_000);idle=if(reader?.active==true)0 else idle+1;if(idle>=20)stopSelf()}}
    }
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        val r=reader
        val n=note(r?.active==true,r?.book?.title.orEmpty(),r?.nowLine.orEmpty())
        if(Build.VERSION.SDK_INT>=29)startForeground(7,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) else startForeground(7,n)
        when(i?.action){"toggle"->if(r?.active==true)r.pausePlay() else r?.carryOn();"next"->r?.skip(1);"back"->r?.skip(-1);"stop"->{r?.pausePlay();stopSelf()}}
        if(r==null)stopSelf()
        return START_NOT_STICKY
    }
    private fun act(name:String,label:String,icon:Int)=Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,icon),label,
        PendingIntent.getService(this,name.hashCode(),Intent(this,ReaderService::class.java).setAction(name),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
    private fun note(on:Boolean,title:String,line:String):Notification{
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title).putString(MediaMetadata.METADATA_KEY_ARTIST,line).build())
        session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_STOP)
            .setState(if(on)PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,PlaybackState.PLAYBACK_POSITION_UNKNOWN,1f).build())
        return Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText(line).setOngoing(on).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(PendingIntent.getActivity(this,1,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE))
            .addAction(act("back","이전 문장",android.R.drawable.ic_media_previous)).addAction(act("toggle",if(on)"멈춤" else "이어 듣기",if(on)android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)).addAction(act("next","다음 문장",android.R.drawable.ic_media_next))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0,1,2)).build()
    }
    override fun onTaskRemoved(i:Intent?){reader?.pausePlay();stopSelf()}
    override fun onDestroy(){
        scope.cancel();runCatching{unregisterReceiver(unplugged)};audio.abandonAudioFocusRequest(focus)
        wake?.release();session.release();super.onDestroy()
    }
}
