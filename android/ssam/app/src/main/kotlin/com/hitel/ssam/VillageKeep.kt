package com.hitel.ssam

// 앱을 꺼도 마을이 돌게 한다. 켠 사람만 쓰고, 알림에서 바로 멈출 수 있다. 배터리가 적거나 폰이 뜨거우면 쉰다
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import kotlinx.coroutines.*

class VillageKeep:Service(){
    companion object{
        private const val CHANNEL="village";private const val ID=10
        var on=false
            private set
        fun start(c:Context):Boolean=Town.book.villages.isNotEmpty()&&VillageMind.able(c).isEmpty()&&runCatching{c.startForegroundService(Intent(c,VillageKeep::class.java))}.isSuccess
        fun stop(c:Context){if(on)runCatching{c.stopService(Intent(c,VillageKeep::class.java))}}
    }
    private val scope=MainScope()
    private var wake:PowerManager.WakeLock?=null
    override fun onBind(i:Intent?)=null
    override fun onCreate(){
        super.onCreate();on=true
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"앱을 꺼도 도는 마을",NotificationManager.IMPORTANCE_LOW))
        wake=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ssam:village").apply{setReferenceCounted(false)}
    }
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        val ok=runCatching{
            val n=note()
            if(Build.VERSION.SDK_INT>=34)startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else if(Build.VERSION.SDK_INT>=29)startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(ID,n)
        }.isSuccess
        if(!ok||i?.action=="stop"){if(i?.action=="stop")Village.keepOn(false);end();return START_NOT_STICKY}
        Village.alone()
        scope.coroutineContext.cancelChildren()
        scope.launch{
            var tired=0
            while(true){
                wake?.acquire(3*60*1000L)
                // 쉬어야 하는 까닭이 10분 넘게 이어지면 폰을 놓아준다
                if(VillageMind.able(this@VillageKeep).isEmpty())tired=0 else if(++tired>=20){end();break}
                getSystemService(NotificationManager::class.java).notify(ID,note())
                delay(30_000)
            }
        }
        return START_NOT_STICKY
    }
    private fun end(){Village.rest();stopSelf()}
    private fun note():Notification{
        val open=PendingIntent.getActivity(this,3,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,4,Intent(this,VillageKeep::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
            .setContentTitle(Town.name(Village.course).ifEmpty{"나의 세계"}+" 마을이 살고 있어요").setContentText(Village.rest.ifEmpty{"몬들이 스스로 벌고 짓고 있어요. 배터리 ${Town.book.charge}%, 여분 팩 ${Town.book.hearts}개"})
            .addAction(Notification.Action.Builder(null,"그만 돌기",stop).build()).build()
    }
    override fun onDestroy(){on=false;scope.cancel();runCatching{wake?.release()};super.onDestroy()}
}
