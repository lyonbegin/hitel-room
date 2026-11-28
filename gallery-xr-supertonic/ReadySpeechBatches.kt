package com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services

import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.MultilingualTtsSegment
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Start the first segment immediately. On subsequent calls, combine only text
 * already available while native synthesis was busy. There is no timer, minimum
 * length, sentence gate, or wait for another segment after receiving one.
 * Limits bound work per native call; they never delay an underfilled batch.
 * This queue contains text only. The dialogue still has one PCM FIFO.
 */
internal suspend fun collectReadySpeechBatches(
  input: Flow<MultilingualTtsSegment>,
  consume: suspend (List<MultilingualTtsSegment>) -> Unit,
): Unit = coroutineScope {
  val ready = Channel<MultilingualTtsSegment>(capacity = 64)
  val producer = launch(start = CoroutineStart.UNDISPATCHED) {
    try {
      input.collect { ready.send(it) }
      ready.close()
    } catch (failure: Throwable) {
      ready.close(failure)
      throw failure
    }
  }
  var carried: MultilingualTtsSegment? = null
  var firstBatch = true
  try {
    while (true) {
      val first = carried ?: run {
        val received = ready.receiveCatching()
        received.exceptionOrNull()?.let { throw it }
        received.getOrNull()
      } ?: break
      carried = null
      val batch = arrayListOf(first)
      var characters = first.text.length
      if (!firstBatch && !first.isFiller && first.presynthesizedFiller == null) {
        while (batch.size < 8) {
          val received = ready.tryReceive()
          if (received.isFailure) break
          val next = received.getOrThrow()
          if (next.isFiller || next.presynthesizedFiller != null ||
              next.languageCode != first.languageCode ||
              next.isTargetLanguage != first.isTargetLanguage ||
              characters + 1 + next.text.length > 120) {
            carried = next
            break
          }
          batch.add(next)
          characters += 1 + next.text.length
        }
      }
      firstBatch = false
      consume(batch.toList())
    }
  } finally {
    producer.cancel()
    ready.cancel()
  }
}
