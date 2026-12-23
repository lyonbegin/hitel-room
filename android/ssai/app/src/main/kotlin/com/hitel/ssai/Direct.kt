package com.hitel.ssai

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** The states have the numbers Android's DownloadManager uses. */
internal data class Download(val status:Int=0,val done:Long=0,val total:Long=0)

/**
 * Receives a file over whatever connection the app has. Android's DownloadManager waits for a network the system calls usable,
 * which a VPN through a computer's USB cable may never be. Continues where it stopped, also after the app was closed.
 */
internal object Direct {
    /** Stored in place of a DownloadManager number. */
    const val ID=-2L
    private const val RUNNING=2;private const val PAUSED=4;private const val DONE=8;private const val FAILED=16
    private class Work(@Volatile var state:Download){@Volatile var stop=false}
    private class Refused:IOException()
    private val works=ConcurrentHashMap<String,Work>()
    /** Starts or goes on when nothing is running for this file, and says how far it is. */
    @Synchronized fun state(url:String,to:File,bytes:Long):Download {
        works[to.path]?.let{return it.state}
        val w=Work(Download(RUNNING,to.length(),bytes));works[to.path]=w
        Thread({run(w,url,to,bytes)},"ssai-direct").apply{isDaemon=true}.start()
        return w.state
    }
    /** Forgets the work. The file stays unless [delete]. */
    @Synchronized fun stop(to:File,delete:Boolean){works.remove(to.path)?.stop=true;if(delete)to.delete()}
    private fun run(w:Work,url:String,to:File,bytes:Long) {
        to.parentFile?.mkdirs()
        if(to.length()>bytes)to.delete()
        while(!w.stop&&to.length()<bytes){
            try{part(w,url,to,bytes)}
            catch(_:Refused){w.state=Download(FAILED,to.length(),bytes);return}
            catch(_:Exception){if(w.stop)return;w.state=Download(PAUSED,to.length(),bytes);Thread.sleep(retry)}
        }
        if(!w.stop)w.state=Download(DONE,bytes,bytes)
    }
    internal var retry=3000L
    private fun part(w:Work,url:String,to:File,bytes:Long) {
        val have=to.length()
        val c=URL(url).openConnection() as HttpURLConnection
        try{
            c.connectTimeout=20_000;c.readTimeout=30_000;c.setRequestProperty("Accept-Encoding","identity")
            if(have>0)c.setRequestProperty("Range","bytes=$have-")
            val code=c.responseCode
            if(code in 400..499&&code!=408&&code!=429)throw Refused()
            if(code!=200&&code!=206)throw IOException("HTTP $code")
            val more=code==206
            var at=if(more)have else 0L
            c.inputStream.use{i->FileOutputStream(to,more).use{o->
                val b=ByteArray(1 shl 16)
                while(!w.stop){
                    val n=i.read(b);if(n<0)break
                    if(at+n>bytes)throw Refused()
                    o.write(b,0,n);at+=n;w.state=Download(RUNNING,at,bytes)
                }
            }}
            if(!w.stop&&at<bytes)throw IOException("short")
        }finally{c.disconnect()}
    }
}
