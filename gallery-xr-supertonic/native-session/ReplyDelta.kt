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
    // A late shorter snapshot cannot retract speech. Resume at a matching prefix.
    if (!plain.startsWith(committed)) {
      if (done && send("", true)) finished = true
      return
    }
    val delta = plain.substring(committed.length)
    if ((delta.isNotEmpty() || done) && send(delta, done)) {
      committed = plain
      finished = done
    }
  }
}
