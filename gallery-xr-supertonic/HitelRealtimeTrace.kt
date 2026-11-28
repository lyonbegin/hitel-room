package com.google.ai.edge.gallery.common

import android.os.SystemClock
import android.util.Log
import java.util.concurrent.atomic.AtomicLong
import org.json.JSONObject

/** Local-only debug trace of generated reply text and audio handoffs. */
object HitelRealtimeTrace {
  private val sequence=AtomicLong()
  fun event(stage:String, detail:String="") {
    Log.i("HITEL_RT_TRACE","seq="+sequence.incrementAndGet()+" t="+SystemClock.elapsedRealtimeNanos()+" stage="+stage+" thread="+Thread.currentThread().name+" "+detail)
  }
  fun text(stage:String, value:String, detail:String="") {
    val seq=sequence.incrementAndGet()
    val t=SystemClock.elapsedRealtimeNanos()
    val parts=value.chunked(320).ifEmpty { listOf("") }
    parts.forEachIndexed { i, part ->
      Log.i("HITEL_RT_TRACE","seq=$seq t=$t stage=$stage part=${i+1}/${parts.size} chars=${value.length} $detail text="+JSONObject.quote(part))
    }
  }
}
