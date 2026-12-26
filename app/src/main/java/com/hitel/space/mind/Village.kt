package com.hitel.space.mind

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.os.Process
import android.util.Log
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream

/** Keeps the village alive while the app is out of sight: the Python program, its web server and Gemma live in this process. */
class Village : Service() {
    companion object {
        const val TAG = "SpaceVillage"
        @Volatile @JvmField var port = 0
        @Volatile @JvmField var problem = ""
        @JvmField val token: String = UUID.randomUUID().toString()
        @Volatile private var started = false
        @JvmStatic fun open(c: Context) { c.startForegroundService(Intent(c, Village::class.java)) }
    }

    private var lock: PowerManager.WakeLock? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        if (intent?.action == "off") {
            stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
            Process.killProcess(Process.myPid())              // the village is written down as it goes, so it can simply end
            return START_NOT_STICKY
        }
        startForeground(1, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        Think.attach(this); awake(true)
        MainActivity.gemma(this)!!.start()
        if (!started) { started = true; Thread(::begin, "village").start() }
        return START_STICKY
    }

    fun awake(on: Boolean) {
        val l = lock ?: getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "space:village").also { it.setReferenceCounted(false); lock = it }
        if (on) l.acquire() else l.release()
    }

    private fun note(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("v", "마을", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val off = PendingIntent.getService(this, 1, Intent(this, Village::class.java).setAction("off"), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "v").setSmallIcon(R.drawable.ic_front).setContentTitle("몬들이 마을에서 살고 있어요").setContentText("폰 안의 Gemma 4가 생각합니다")
            .setContentIntent(open).setOngoing(true).setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(Notification.Action.Builder(null, "마을 끄기", off).build()).build()
    }

    /** The Python program is unpacked once for each version of the app; the villages in it are never touched. */
    private fun unpack(): File {
        val home = File(filesDir, "village"); val stamp = File(home, ".version")
        val mine = packageManager.getPackageInfo(packageName, 0).let { "${it.longVersionCode}-${it.lastUpdateTime}" }
        if (stamp.isFile && stamp.readText() == mine) return home
        for (d in listOf("space", "web", "shims", "civsim", "agentopia/src")) File(home, d).deleteRecursively()
        ZipInputStream(assets.open("village.zip").buffered(1 shl 16)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val f = File(home, e.name)
                require(f.canonicalPath.startsWith(home.canonicalPath + File.separator))
                if (e.isDirectory) f.mkdirs() else { f.parentFile!!.mkdirs(); f.outputStream().use { z.copyTo(it, 1 shl 16) } }
            }
        }
        stamp.writeText(mine)
        return home
    }

    private fun begin() {
        try {
            val t = System.currentTimeMillis()
            val home = unpack()
            if (!Python.isStarted()) Python.start(AndroidPlatform(this))
            val prefs = getSharedPreferences("village", MODE_PRIVATE)
            val fresh = prefs.getBoolean("fresh", false)
            if (fresh) prefs.edit().remove("fresh").commit()
            port = Python.getInstance().getModule("village_start").callAttr("start", home.path, Think, token, fresh).toInt()
            Log.i(TAG, "open on $port after ${System.currentTimeMillis() - t}ms")
        } catch (e: Throwable) {
            Log.e(TAG, "begin", e); problem = Log.getStackTraceString(e).take(3000)
        }
    }
    override fun onDestroy() { awake(false); super.onDestroy() }
}
