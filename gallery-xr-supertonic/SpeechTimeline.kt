package com.google.ai.edge.gallery.services.tts

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import java.util.concurrent.atomic.AtomicLong
import org.json.JSONObject

/** One monotonic clock for callback, UI draw, native synthesis and audio hardware observations. */
internal object SpeechTimeline {
  private val sequence = AtomicLong()
  private val eventSequence = AtomicLong()
  fun nextId(): Long = sequence.incrementAndGet()
  fun event(stage: String, id: Long = 0, text: String = "", detail: String = "") {
    val ns = SystemClock.elapsedRealtimeNanos()
    val eventId = eventSequence.incrementAndGet()
    val nanoTime = System.nanoTime()
    // Split long strings so Android's log-line limit cannot silently lose the text.
    val pieces = if (text.isEmpty()) listOf("") else text.chunked(500)
    pieces.forEachIndexed { index, part ->
      Log.i("HITEL_TIMELINE", JSONObject().put("event", stage).put("id", id)
        .put("eventSeq", eventId).put("monoNs", ns).put("nanoTime", nanoTime).put("wallMs", System.currentTimeMillis())
        .put("thread", Thread.currentThread().name).put("textPart", index)
        .put("textParts", pieces.size).put("text", part).put("detail", detail).toString())
    }
  }
}

/** Records the draw command once per displayed text revision, not every animation frame.
 * UI_DRAW is a Compose draw observation, not a claim about physical display scan-out.
 */
@Composable
internal fun Modifier.speechDrawTrace(surface: String, text: String): Modifier {
  val drawn = remember(surface, text) { java.util.concurrent.atomic.AtomicBoolean(false) }
  return drawWithContent {
    drawContent()
    if (drawn.compareAndSet(false, true)) SpeechTimeline.event("UI_DRAW", text = text, detail = surface)
  }
}
