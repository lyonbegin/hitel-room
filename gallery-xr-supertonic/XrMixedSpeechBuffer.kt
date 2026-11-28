package com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models

import com.google.ai.edge.gallery.common.HitelRealtimeTrace

/**
 * Incremental text-to-TTS adapter. Emit the newly completed words in each LLM
 * callback, without a sentence, character-count, timer, or final-reply gate.
 * Hold only the unfinished last word to avoid pronouncing token fragments.
 * The native Supertonic engine is still called with complete text fragments.
 */
internal class XrMixedSpeechBuffer {
  private var committed = ""
  private val tags = Regex("<[^>]*>")
  private val abbreviations = setOf("mr.","mrs.","ms.","dr.","prof.","sr.","jr.","ph.d.","etc.","e.g.","i.e.","vs.","inc.","ltd.","co.","corp.","st.","ave.","blvd.")
  private val marks = ".,!?;:…。！？、，；："
  private val closers = "\"'’”)]}»›」』"

  @Suppress("UNUSED_PARAMETER")
  fun offer(raw: String, done: Boolean, nowMs: Long): List<String> {
    val open = raw.lastIndexOf('<')
    val stable = if (open > raw.lastIndexOf('>')) raw.substring(0, open) else raw
    val plain = tags.replace(stable, "").trimStart()
    // Cumulative source offsets must not silently shift once words were spoken.
    if (!plain.startsWith(committed)) {
      android.util.Log.w("HITEL_SUPERTONIC", "XR_WORD_STREAM_PREFIX_REVISED committed="+committed.length+" current="+plain.length)
      return emptyList()
    }
    val remaining = plain.substring(committed.length)
    if (remaining.isBlank()) return emptyList()
    val cut = if (done) remaining.length else lastWordBoundary(remaining)
    if (cut == 0) {
      HitelRealtimeTrace.text("WORD_PENDING", remaining, "done="+done)
      return emptyList()
    }
    val delta = remaining.substring(0, cut)
    committed += delta
    val text = delta.trim()
    HitelRealtimeTrace.text("WORD_COMMIT", text, "done="+done+" committed="+committed.length)
    // Late punctuation can arrive after its word was already queued; don't
    // invoke the native engine for punctuation alone.
    return if (text.any { it.isLetterOrDigit() }) listOf(text) else emptyList()
  }

  private fun lastWordBoundary(s: String): Int {
    var cut = 0
    for (i in s.indices) {
      val c = s[i]
      if (c.isWhitespace()) {
        cut = i + 1
        continue
      }
      if (c !in marks) continue
      if (c == '.' || c == ',' || c == ':') {
        // A decimal or abbreviation is not a known word boundary.
        if (i > 0 && s[i-1].isDigit() &&
            (i+1 == s.length || s[i+1].isDigit())) continue
        if (c == '.') {
          val tail=s.substring(maxOf(0,i-6),i+1).lowercase()
          if (abbreviations.any { tail.endsWith(it) } ||
              (i>=1 && s[i-1].isUpperCase() && (i<2 || !s[i-2].isLetter()))) continue
        }
      }
      var j=i+1
      while(j<s.length && s[j] in closers) j++
      if (j==s.length || s[j].isWhitespace() || c in "。！？、，；：") cut=j
    }
    return cut
  }
}
