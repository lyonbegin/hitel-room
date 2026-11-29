package com.google.ai.edge.gallery.customtasks.xrlanguageteacher.services

import android.media.AudioTimestamp
import android.media.AudioTrack
import com.google.ai.edge.gallery.services.tts.SpeechTimeline
import java.util.ArrayDeque
import kotlin.math.abs

/** The sole PCM FIFO carries the original word ID, packet sequence and byte offset. */
internal data class TracedPcmPacket(
  val bytes: ByteArray,
  val traceId: Long,
  val streamId: Long,
  val packetId: Long,
  val streamByteOffset: Long,
)

/** Records hardware playback positions without blocking on a word boundary.
 * AudioTimestamp is a presentation estimate, never an acoustic measurement.
 */
internal class PcmPlaybackTimeline {
  private data class Marker(val packet: TracedPcmPacket, val frame: Long, val stage: String)
  private val pending = ArrayDeque<Marker>()
  private val firstSignal = mutableSetOf<Long>()
  private var track: AudioTrack? = null
  private var previousHead = -1L

  @Synchronized
  fun wrote(t: AudioTrack, packet: TracedPcmPacket, offset: Int, written: Int, startFrame: Long) {
    if (written <= 0) return
    track = t
    val endFrame = startFrame + written / 2
    var signalFrame = -1L
    var peak = 0
    var squares = 0.0
    for (i in offset until offset + written step 2) {
      val sample = ((packet.bytes[i].toInt() and 255) or (packet.bytes[i+1].toInt() shl 8)).toShort().toInt()
      val magnitude = abs(sample)
      peak = maxOf(peak, magnitude)
      squares += sample.toDouble() * sample
      if (signalFrame < 0 && magnitude >= 128) signalFrame = startFrame + (i-offset)/2
    }
    val detail = "stream=${packet.streamId} packet=${packet.packetId} streamByteOffset=${packet.streamByteOffset+offset} frameStart=$startFrame frameEnd=$endFrame peak=$peak rms=${kotlin.math.sqrt(squares/(written/2))} signalFrame=$signalFrame threshold=128 route=${t.routedDevice?.type}"
    SpeechTimeline.event("PCM_FRAME_MAP", packet.traceId, detail = detail)
    pending.add(Marker(packet, startFrame+1, "PCM_PACKET_HEAD_START"))
    if (signalFrame >= 0 && firstSignal.add(packet.traceId)) {
      pending.add(Marker(packet, signalFrame+1, "WORD_SIGNAL_HEAD_REACHED"))
      SpeechTimeline.event("WORD_SIGNAL_FRAME", packet.traceId, detail = detail)
    }
    pending.add(Marker(packet, endFrame, "PCM_PACKET_HEAD_END"))
    observe()
  }

  @Synchronized
  fun observe() {
    val t = track ?: return
    if (pending.isEmpty()) return
    val head = runCatching { t.playbackHeadPosition.toLong() and 0xffffffffL }.getOrNull() ?: return
    if (head == previousHead && pending.peek()?.frame?.let { it > head } != false) return
    previousHead = head
    val ts = AudioTimestamp()
    val valid = runCatching { t.getTimestamp(ts) }.getOrDefault(false)
    while (pending.peek()?.let { it.frame <= head } == true) {
      val m = pending.remove()
      val p = m.packet
      val estimate = if (valid && ts.framePosition >= m.frame) ts.nanoTime - (ts.framePosition-m.frame)*1_000_000_000L/24000L else -1L
      SpeechTimeline.event(m.stage, p.traceId, detail = "stream=${p.streamId} packet=${p.packetId} targetFrame=${m.frame} observedHead=$head timestampValid=$valid timestampFrame=${ts.framePosition} audioNanoTime=${ts.nanoTime} estimatedPresentationNanoTime=$estimate observedNanoTime=${System.nanoTime()} route=${t.routedDevice?.type} underruns=${t.underrunCount}")
    }
  }

  @Synchronized
  fun finish() {
    observe()
    while (pending.isNotEmpty()) {
      val m = pending.remove()
      SpeechTimeline.event("PCM_FRAME_NOT_OBSERVED", m.packet.traceId, detail = "stream=${m.packet.streamId} packet=${m.packet.packetId} targetFrame=${m.frame} stage=${m.stage}")
    }
    track = null
  }
}
