"""Replace repeated per-word native calls only when text is already queued."""
from pathlib import Path
import shutil


def apply(root, here):
    base = root / 'Android/src/app/src/main/java/com/google/ai/edge/gallery'
    services = base / 'customtasks/xrlanguageteacher/services'
    shutil.copy2(here / 'ReadySpeechBatches.kt', services / 'ReadySpeechBatches.kt')
    path = services / 'XrLanguageTeacherTtsCoordinator.kt'
    source = path.read_text()
    start = source.index('internal suspend fun XrLanguageTeacherViewModel.streamSupertonicDialogue(')
    end = source.index('internal suspend fun streamSupertonicPcmFifo(', start)
    block = source[start:end]
    old = '    segmentsFlow.collect { segment ->'
    assert block.count(old) == 1
    block = block.replace(old, '''    collectReadySpeechBatches(segmentsFlow) { batch ->
      val segment = if (batch.size == 1) batch.first() else batch.first().copy(
        text = batch.joinToString(" ") { it.text },
        traceId = SpeechTimeline.nextId(),
      )
      SpeechTimeline.event("TEXT_BATCH_READY", segment.traceId, segment.text,
        "members=${batch.size} policy=already_queued_no_timer")
      var sourceOffset = 0
      for (word in batch) {
        SpeechTimeline.event("TEXT_BATCH_MEMBER", word.traceId, word.text,
          "segmentId=${segment.traceId} segmentTextStart=$sourceOffset segmentTextEnd=${sourceOffset + word.text.length}")
        sourceOffset += word.text.length + 1
      }''')
    assert block.count('return@collect') == 1
    block = block.replace('return@collect', 'return@collectReadySpeechBatches')
    path.write_text(source[:start] + block + source[end:])
    # A native call can now contain multiple words. Do not present the first
    # signal of that call as a measured onset for every constituent word.
    timeline = services / 'PcmPlaybackTimeline.kt'
    text = timeline.read_text()
    assert text.count('"WORD_SIGNAL_FRAME"') == 1
    assert text.count('"WORD_SIGNAL_HEAD_REACHED"') == 1
    text = text.replace('"WORD_SIGNAL_FRAME"', '"SEGMENT_SIGNAL_FRAME"')
    text = text.replace('"WORD_SIGNAL_HEAD_REACHED"', '"SEGMENT_SIGNAL_HEAD_REACHED"')
    text = text.replace('original word ID', 'synthesis segment ID')
    timeline.write_text(text)
    tests = root / 'Android/src/app/src/androidTest/java/com/google/ai/edge/gallery/services/tts'
    shutil.copy2(here / 'ReadySpeechBatchesTest.kt', tests / 'ReadySpeechBatchesTest.kt')
    print('READY_TEXT_BACKLOG_BATCHING_APPLIED_NO_TIMER')
