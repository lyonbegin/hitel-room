package com.hitel.ssai

import java.io.File
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.*
import org.junit.Test

class DirectTest {
    private val data=ByteArray(300_000){(it*31+it/7).toByte()}
    /** Breaks off every answer after 100,000 bytes, as an unsteady cable would. */
    private fun server(code:Int=200)=ServerSocket(0).also{s->thread(isDaemon=true){while(!s.isClosed)runCatching{s.accept().use{k->
        val head=k.getInputStream().bufferedReader().let{r->generateSequence{r.readLine()}.takeWhile{it.isNotEmpty()}.toList()}
        val from=head.firstNotNullOfOrNull{Regex("(?i)range: bytes=(\\d+)-").find(it)}?.groupValues?.get(1)?.toInt()?:0
        val o=k.getOutputStream()
        if(code!=200)o.write("HTTP/1.1 $code No\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
        else{o.write("HTTP/1.1 ${if(from>0)206 else 200} OK\r\nContent-Length: ${data.size-from}\r\nConnection: close\r\n\r\n".toByteArray());o.write(data,from,minOf(100_000,data.size-from))}
        o.flush()
    }}}}
    private fun wait(url:String,to:File,status:Int):Download{val end=System.currentTimeMillis()+15_000;while(true){val d=Direct.state(url,to,data.size.toLong());if(d.status==status)return d;assertTrue(d.toString(),System.currentTimeMillis()<end);Thread.sleep(20)}}
    @Test fun aBrokenConnectionGoesOnWhereItStopped(){
        Direct.retry=20
        val s=server();val to=File.createTempFile("ssai","bin");to.writeBytes(data.copyOf(50_000))
        assertEquals(300_000L,wait("http://127.0.0.1:${s.localPort}/m",to,8).done);assertArrayEquals(data,to.readBytes())
        Direct.stop(to,true);assertFalse(to.exists());s.close()
    }
    @Test fun aRefusalIsNotRetried(){
        val s=server(404);val to=File.createTempFile("ssai","bin")
        wait("http://127.0.0.1:${s.localPort}/m",to,16);Direct.stop(to,true);s.close()
    }
}
