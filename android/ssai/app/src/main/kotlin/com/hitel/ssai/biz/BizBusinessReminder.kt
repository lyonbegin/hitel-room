package com.hitel.ssai.biz

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal object BizBusinessReminder {
    private const val ACTION="com.hitel.ssai.BIZ_DAILY_REMINDER"
    private const val CHANNEL="ssai_biz_daily"
    private fun alarmIntent(context:Context)=PendingIntent.getBroadcast(context,6101,Intent(context,BizReminderReceiver::class.java).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(context:Context,enabled:Boolean){
        val alarm=context.getSystemService(AlarmManager::class.java)
        val pi=alarmIntent(context);alarm.cancel(pi)
        if(!enabled)return
        val now=ZonedDateTime.now(ZoneId.of("Asia/Seoul"))
        var next=now.toLocalDate().atTime(9,0).atZone(now.zone)
        if(!next.isAfter(now))next=next.plusDays(1)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.toInstant().toEpochMilli(),pi)
    }
    fun receive(context:Context,action:String?){
        val db=BizDatabase(context)
        try {
            val active=db.businesses().filter{it.ops?.remindersEnabled==true}
            if(action==ACTION&&active.isNotEmpty()){
                val today=LocalDate.now(ZoneId.of("Asia/Seoul"))
                val records=db.all()
                val count=active.sumOf{p->BizOperations.calendar(p,records,null,today.minusDays(7),today.plusDays(30)).count{BizScopedPermit.eventCurrent(p,it.event)&&BizOperations.dueForReminder(it,today)}}
                if(count>0&&(Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)){
                    val nm=context.getSystemService(NotificationManager::class.java)
                    nm.createNotificationChannel(NotificationChannel(CHANNEL,"비즈 업무 일정",NotificationManager.IMPORTANCE_DEFAULT))
                    val intent=context.packageManager.getLaunchIntentForPackage(context.packageName)
                    val launch=intent?.let{PendingIntent.getActivity(context,6102,it,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)}
                    val n=Notification.Builder(context,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("비즈 업무 확인").setContentText("확인이 필요한 일정이 "+count+"건 있습니다.")
                        .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
                    if(launch!=null)n.setContentIntent(launch)
                    nm.notify(6103,n.build())
                }
            }
            schedule(context,active.isNotEmpty())
        }finally{db.close()}
    }
}
class BizReminderReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        val pending=goAsync()
        Thread{try{runCatching{BizBusinessReminder.receive(context,intent.action)}}finally{pending.finish()}}.start()
    }
}
