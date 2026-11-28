package com.google.ai.edge.gallery.services.tts

import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.MultilingualTtsSegment
import com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services.collectReadySpeechBatches
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class ReadySpeechBatchesTest {
  private fun word(text: String, id: Long, language: String = "na", filler: Boolean = false) =
    MultilingualTtsSegment(text, language, false, isFiller = filler, traceId = id)

  @Test fun firstAndLaterSingleWordsDoNotWaitForClosureOrAnotherWord() = runBlocking {
    withTimeout(2000) {
      val input = Channel<MultilingualTtsSegment>(Channel.UNLIMITED)
      input.send(word("first", 1))
      val batches = mutableListOf<List<Long>>()
      collectReadySpeechBatches(input.receiveAsFlow()) { batch ->
        batches.add(batch.map { it.traceId })
        when (batches.size) {
          1 -> input.send(word("second", 2))
          2 -> input.close()
        }
      }
      assertEquals(listOf(listOf(1L), listOf(2L)), batches)
    }
  }

  @Test fun wordsArrivingDuringSynthesisAreCombinedWithoutReordering() = runBlocking {
    withTimeout(2000) {
      val input = Channel<MultilingualTtsSegment>(Channel.UNLIMITED)
      input.send(word("first", 1))
      val batches = mutableListOf<List<Long>>()
      collectReadySpeechBatches(input.receiveAsFlow()) { batch ->
        batches.add(batch.map { it.traceId })
        if (batches.size == 1) {
          input.send(word("second", 2))
          input.send(word("third", 3))
          input.close()
          yield()
        }
      }
      assertEquals(listOf(listOf(1L), listOf(2L, 3L)), batches)
    }
  }

  @Test fun limitsAndFillerBoundariesPreserveEveryOriginalSegment() = runBlocking {
    val source = (1L..20L).map { word("word$it", it) } +
      listOf(word("filler", 21, filler = true), word("english", 22, "en"), word("mixed", 23))
    val batches = mutableListOf<List<MultilingualTtsSegment>>()
    collectReadySpeechBatches(source.asFlow()) { batches.add(it) }
    assertEquals(source, batches.flatten())
    assertEquals(1, batches.first().size)
    assertTrue(batches.all { it.size <= 8 })
    assertTrue(batches.filter { it.size > 1 }.all { it.joinToString(" ") { w -> w.text }.length <= 120 })
    assertTrue(batches.filter { it.any { w -> w.traceId >= 21 } }.all { it.size == 1 })
  }

  @Test fun consumerFailureCancelsTheInputCollector() {
    var inputFinished = false
    val failure = IllegalStateException("consumer failure")
    try {
      runBlocking {
        collectReadySpeechBatches(flow {
          try {
            emit(word("first", 1))
            awaitCancellation()
          } finally { inputFinished = true }
        }) { throw failure }
      }
      fail("Expected consumer failure")
    } catch (actual: IllegalStateException) {
      assertSame(failure, actual)
    }
    assertTrue(inputFinished)
  }
}
