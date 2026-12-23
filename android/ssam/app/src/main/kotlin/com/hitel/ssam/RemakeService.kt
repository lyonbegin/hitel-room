package com.hitel.ssam

// 앱을 닫아도 모델 받기와 새 책 만들기를 이어 준다. 끝나면 알림으로 알린다
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.*

class RemakeService:Service(){
    companion object{
        private const val CHANNEL="remake";private const val ID=8;private const val DONE=9
        fun start(c:Context){runCatching{c.startForegroundService(Intent(c,RemakeService::class.java))}}
    }
    private val scope=MainScope()
    private var wake:PowerManager.WakeLock?=null
    private var made=0
    private var book=""
    override fun onBind(i:Intent?)=null
    override fun onCreate(){
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"새 책 만들기",NotificationManager.IMPORTANCE_LOW))
        Remake.init(this)
        wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssam:remake").apply{setReferenceCounted(false)}
        scope.launch{
            var idle=0;var last=Remake.queue.size
            while(true){
                val busy=Remake.running||Gemma.downloading
                if(busy){idle=0;wake?.acquire(10*60*1000L);book=Remake.queue.firstOrNull()?.book?:book} else idle++
                val n=Remake.queue.count{it.state!="fail"};if(n<last)made+=last-n;last=n
                if(idle>=3){if(!Remake.paused&&made>0&&n==0)done();stopSelf();break}
                delay(1000)
            }
        }
        scope.launch{snapshotFlow{Triple(Remake.status,Remake.queue.count{it.state!="fail"},Gemma.progress.values.firstOrNull()?.let{(it*100).toInt()})}.collect{getSystemService(NotificationManager::class.java).notify(ID,note())}}
    }
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        val ok=runCatching{
            val n=note()
            if(Build.VERSION.SDK_INT>=34)startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else if(Build.VERSION.SDK_INT>=29)startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(ID,n)
        }.isSuccess
        if(!ok){stopSelf();return START_NOT_STICKY}
        when(i?.action){"pause"->Remake.pause();"stop"->{Gemma.offers.forEach{Gemma.cancel(it.id)}};else->if(!Remake.running)Remake.wakeQuietly(this)}
        // 시스템이 메모리 때문에 껐다면 다시 켜서 이어 간다
        return START_STICKY
    }
    private fun open()=PendingIntent.getActivity(this,2,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
    private fun act(name:String,label:String)=Notification.Action.Builder(null,label,PendingIntent.getService(this,name.hashCode(),Intent(this,RemakeService::class.java).setAction(name),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
    private fun note():Notification{
        val get=Gemma.progress.entries.firstOrNull()
        val left=Remake.queue.count{it.state!="fail"}
        val b=Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_edit).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open())
        if(get!=null&&!Remake.running)b.setContentTitle("${Gemma.offers.find{it.id==get.key}?.title} 받는 중").setContentText("${(get.value*100).toInt()}%").setProgress(100,(get.value*100).toInt(),false).addAction(act("stop","그만 받기"))
        else b.setContentTitle(Remake.title(Remake.queue.firstOrNull()?.book.orEmpty()).ifEmpty{"새 책 만들기"}).setContentText(Remake.status.ifEmpty{"준비하고 있어요."}+if(left>1)" · 남은 것 ${left}개" else "").addAction(act("pause","잠시 멈춤"))
        return b.build()
    }
    private fun done(){getSystemService(NotificationManager::class.java).notify(DONE,Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_edit).setContentTitle("새 책이 준비됐어요").setContentText(Remake.title(book).ifEmpty{"맡긴 쪽을 모두 만들었어요."}).setAutoCancel(true).setContentIntent(open()).build())}
    override fun onDestroy(){scope.cancel();runCatching{wake?.release()};super.onDestroy()}
}
