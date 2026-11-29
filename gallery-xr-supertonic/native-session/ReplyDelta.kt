package com.google.ai.edge.gallery.services.tts

/** Converts the formatter's cumulative snapshots into a stream; retains split markup. */
internal class ReplyDelta {
  private val tags = Regex("<[^>]*>")
  private var committed = ""
  private var finished = false

  fun offer(raw: String, done: Boolean, send: (String, Boolean) -> Boolean) {
    if (finished) return
    val open = raw.lastIndexOf('<')
    val stable = if (open > raw.lastIndexOf('>')) raw.substring(0, open) else raw
    var plain = tags.replace(stable, "")
    if (!done && plain.lastOrNull()?.isHighSurrogate() == true) plain = plain.dropLast(1)
    // The formatter can revise a previously submitted prefix. Its audio is already
    // owned by the worker. Continue from its submitted UTF-16 offset without replay.
    if (plain.length < committed.length && !done) return
    var offset = minOf(committed.length, plain.length)
    if (offset in 1 until plain.length && plain[offset].isLowSurrogate() &&
      plain[offset - 1].isHighSurrogate()) offset++
    val delta = plain.substring(offset)
    if ((delta.isNotEmpty() || done) && send(delta, done)) {
      if (plain.length >= committed.length) committed = plain
      finished = done
    }
  }
}
