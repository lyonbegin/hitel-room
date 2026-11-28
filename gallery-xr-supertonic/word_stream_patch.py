"""Applied after patch.py against the pinned upstream; every anchor must match exactly."""
from pathlib import Path
import shutil

def apply(root, here):
    base = root/'Android/src/app/src/main/java/com/google/ai/edge/gallery'
    xr = 'customtasks/xrlanguageteacher/'
    controller = xr+'viewmodels/XrLanguageTeacherLessonController.kt'
    coord = xr+'services/XrLanguageTeacherTtsCoordinator.kt'
    player = xr+'services/PcmAudioStreamPlayer.kt'
    def edit(path, old, new, count=1):
        p=base/path; s=p.read_text()
        assert s.count(old)==count, (path,s.count(old),old)
        p.write_text(s.replace(old,new))
    def trace_import(path):
        p=base/path; s=p.read_text(); i=s.index('\n',s.index('package '))+1
        p.write_text(s[:i]+'\nimport com.google.ai.edge.gallery.services.tts.SpeechTimeline\n'+s[i:])
    shutil.copy2(here/'SpeechTimeline.kt',base/'services/tts/SpeechTimeline.kt')
    for p in [controller,coord,player]: trace_import(p)
    edit(xr+'models/XrLanguageTeacherDialogueFormatter.kt','  val presynthesizedFiller: PresynthesizedFiller? = null,','  val presynthesizedFiller: PresynthesizedFiller? = null,\n  val traceId: Long = 0,')
    edit('services/tts/TtsConfig.kt','  val supertonicSteps: Int? = null,','  val supertonicSteps: Int? = null,\n  val traceId: Long = 0,')
    edit(controller,'          val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = "na", isTargetLanguage = false))','''          val traceId = SpeechTimeline.nextId()
          SpeechTimeline.event("TEXT_ENQUEUE_BEGIN", traceId, part)
          val sent = ttsChannel?.trySend(MultilingualTtsSegment(text = part, languageCode = "na", isTargetLanguage = false, traceId = traceId))
          SpeechTimeline.event("TEXT_ENQUEUE_END", traceId, part, "success=${sent?.isSuccess}")''')
    edit(controller,'        resultListener = { partialResult, done, _ ->','''        resultListener = { partialResult, done, _ ->
          SpeechTimeline.event("LLM_CALLBACK", text = partialResult, detail = "epoch=$turnEpoch done=$done")''')
    edit(controller,'            fullReplyBuilder.append(partialResult)','''            SpeechTimeline.event("TEXT_APPEND_BEGIN", text = partialResult, detail = "before=${fullReplyBuilder.length}")
            fullReplyBuilder.append(partialResult)
            SpeechTimeline.event("TEXT_APPEND_END", text = fullReplyBuilder.toString())''')
    edit(controller,'            _uiState.update { current ->','''            SpeechTimeline.event("UI_STATE_BEGIN", text = streamingState.replyWithTargetTags)
            _uiState.update { current ->''')
    edit(controller,'            if (!ttsFinishedForReply && mixedSpeech != null) {','''            SpeechTimeline.event("UI_STATE_END", text = _uiState.value.teacherDialogue)
            if (!ttsFinishedForReply && mixedSpeech != null) {''')
    edit(controller,'          finishStreamingTts()','''          SpeechTimeline.event("TEXT_INPUT_CLOSED")
          finishStreamingTts()''')
    # Record every lifecycle wait separately; do not remove cancellation/engine ownership guards.
    for statement in ['previousPlaybackJob?.cancelAndJoin()', 'previousPrewarmJob?.cancelAndJoin()', 'pendingStopJob?.join()', 'prepareTtsJob?.join()']:
        p=base/coord; s=p.read_text()
        # Apply to the playback entry point only.
        a=s.index('internal fun XrLanguageTeacherViewModel.launchTtsPlayback(')
        b=s.index('private sealed interface PreparedTtsSegment',a)
        block=s[a:b]; assert block.count(statement)==1
        block=block.replace(statement, 'SpeechTimeline.event("WAIT_BEGIN", detail = "'+statement+'")\n      '+statement+'\n      SpeechTimeline.event("WAIT_END", detail = "'+statement+'")')
        p.write_text(s[:a]+block+s[b:])
    edit(coord,'        segmentsFlow.collect { segment ->','''        segmentsFlow.collect { segment ->
          SpeechTimeline.event("TEXT_DEQUEUE", segment.traceId, segment.text, "filler=${segment.isFiller}")''')
    edit(coord,'              } else cfg\n            }','              } else cfg\n            }.copy(traceId = segment.traceId)')
    edit(coord,'                prepareTtsServiceForConfig(baseConfig)','''                SpeechTimeline.event("PREPARE_BEGIN", segment.traceId, cleanSpoken)
                prepareTtsServiceForConfig(baseConfig).also { SpeechTimeline.event("PREPARE_END", segment.traceId) }''')
    edit(coord,'    val pcmChannel: Channel<ByteArray>,','    val pcmChannel: Channel<ByteArray>,\n    val traceId: Long = 0,')
    edit(coord,'                  pcmChannel = pcmChannel,','                  pcmChannel = pcmChannel,\n                  traceId = segment.traceId,',2)
    edit(coord,'                            val unusedSend = pcmChannel.trySend(chunk)','''                            SpeechTimeline.event("FIFO_SEND", segment.traceId, detail = "bytes=${chunk.size}")
                            val unusedSend = pcmChannel.trySend(chunk)
                            check(unusedSend.isSuccess) { "PCM channel closed" }''')
    edit(coord,'              streamJob.invokeOnCompletion { activeEngineJobs.remove(streamJob) }','''              streamJob.invokeOnCompletion { activeEngineJobs.remove(streamJob) }
              // One ordered native producer, independent from the concurrent PCM consumer.
              // Joining synthesis here does not await playback or final LLM input.
              if (config.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3) streamJob.join()''')
    edit(coord,'continuousPcm = prepared.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3)','continuousPcm = prepared.modelId == TtsModelIdentifier.SHERPA_SUPERTONIC_3, traceId = prepared.traceId)')
    edit(player,'    onHeadAdvanced: (() -> Unit)? = null,','    onHeadAdvanced: (() -> Unit)? = null,\n    traceId: Long = 0,')
    edit(player,'return playContinuousPcm(pcmFlow, onFirstWrite, onHeadAdvanced)','return playContinuousPcm(pcmFlow, onFirstWrite, onHeadAdvanced, traceId)')
    edit(player,'    onHeadAdvanced: (() -> Unit)?,','    onHeadAdvanced: (() -> Unit)?,\n    traceId: Long,')
    edit(player,'      if (pcm.isEmpty()) return@collect','''      if (pcm.isEmpty()) return@collect
      SpeechTimeline.event("FIFO_RECEIVE", traceId, detail = "bytes=${pcm.size}")''')
    edit(player,'        val written = writeChunk(track, pcm, offset, count)','''        SpeechTimeline.event("AUDIO_WRITE_BEGIN", traceId, detail = "offset=$offset count=$count total=$totalBytesWritten")
        val written = writeChunk(track, pcm, offset, count)
        val timestamp = android.media.AudioTimestamp()
        val timestampValid = track.getTimestamp(timestamp)
        SpeechTimeline.event("AUDIO_WRITE_END", traceId, detail = "written=$written head=${track.playbackHeadPosition.toLong() and 0xffffffffL} timestampValid=$timestampValid frame=${timestamp.framePosition} audioNanoTime=${timestamp.nanoTime} underruns=${track.underrunCount}")''')
    edit(player,'          onHeadAdvanced?.invoke()','''          SpeechTimeline.event("PLAYBACK_HEAD_ADVANCED", traceId, detail = "head=$head segmentStart=$initialFrames")
          onHeadAdvanced?.invoke()''')
    edit(player,'    awaitDrain(track = track, initialFrames = 0L, totalBytesWritten = totalFrames * BYTES_PER_FRAME)','''    SpeechTimeline.event("FINAL_DRAIN_BEGIN", detail = "frames=$totalFrames")
    awaitDrain(track = track, initialFrames = 0L, totalBytesWritten = totalFrames * BYTES_PER_FRAME)
    SpeechTimeline.event("FINAL_DRAIN_END", detail = "head=${track.playbackHeadPosition}")''')
    # Draw probes on the actual HUD text and legacy camera dialogue surfaces.
    hud=xr+'views/cameraview/XrLanguageTeacherCameraHudView.kt'
    camera=xr+'views/cameraview/XrLanguageTeacherCameraView.kt'
    for path in [hud,camera]:
        p=base/path; s=p.read_text(); i=s.index('\n',s.index('package '))+1
        p.write_text(s[:i]+'\nimport com.google.ai.edge.gallery.services.tts.speechDrawTrace\n'+s[i:])
    edit(hud,'  if (dialogueText.isBlank()) return','''  if (dialogueText.isBlank()) return
  val textRevisionMs = remember(dialogueText) { android.os.SystemClock.elapsedRealtime() }''')
    edit(hud,'        Column(modifier = Modifier.weight(1f)) {','''        Column(modifier = Modifier.weight(1f)) {
          Text(text = "화면 반영 ${textRevisionMs} ms", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.inverseOnSurface)''')
    edit(hud,'Modifier.fillMaxWidth().heightIn(max = 232.dp).verticalScroll(scrollState)','Modifier.fillMaxWidth().heightIn(max = 232.dp).verticalScroll(scrollState).speechDrawTrace("HUD", dialogueText)')
    edit(camera,'              text = teacherDialogue,','''              text = teacherDialogue,
              modifier = Modifier.speechDrawTrace("CAMERA_DIALOGUE", teacherDialogue),''')
    # Update the pre-existing instrumentation expectations to word dispatch.
    test=root/'Android/src/app/src/androidTest/java/com/google/ai/edge/gallery/services/tts/SupertonicDeviceTest.kt'
    s=test.read_text()
    s=s.replace('listOf("Hello world.")','listOf("Hello", "world.")')
    s=s.replace('assertTrue(hud.offer(hudText("점심 은요, <target>lunch</target>"),false,0).isEmpty())','assertEquals(listOf("점심", "은요,"),hud.offer(hudText("점심 은요, <target>lunch</target>"),false,0))')
    s=s.replace('listOf("점심 은요, lunch 를 먹을까요?")','listOf("lunch", "를", "먹을까요?")')
    s=s.replace('listOf("What should we eat?")','listOf("What", "should", "we", "eat?")')
    # The initial input now has no punctuation: old sentence-only code cannot pass.
    s=s.replace('live.offer("안녕하세요. Hello",false,0)','live.offer("안녕하세요 Hello",false,0)')
    s=s.replace('live.offer("안녕하세요. Hello world. 한국어와 English 혼합 시험입니다.",true,finalAt.get())','live.offer("안녕하세요 Hello world 한국어와 English 혼합 시험입니다",true,finalAt.get())')
    s=s.replace('    val context=InstrumentationRegistry.getInstrumentation().targetContext', '    val words=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()\n    assertTrue(words.offer("문장",false,0).isEmpty())\n    assertEquals(listOf("문장이"),words.offer("문장이 ",false,10))\n    assertEquals(listOf("끝나기"),words.offer("문장이 끝나기 ",false,20))\n    assertEquals(listOf("전에"),words.offer("문장이 끝나기 전에 다음",false,30))\n    assertTrue(words.offer("문장이 끝나기 전에 다음",false,40).isEmpty())\n    assertEquals(listOf("다음"),words.offer("문장이 끝나기 전에 다음",true,50))\n    assertTrue(words.offer("문장이 끝나기 전에 다음",true,60).isEmpty())\n    val tags=com.google.ai.edge.gallery.customtasks.xrlanguageteacher.models.XrMixedSpeechBuffer()\n    assertTrue(tags.offer("<tar",false,0).isEmpty())\n    assertEquals(listOf("Hello"), tags.offer("<target>Hello</target> wor",false,1))\n    assertEquals(listOf("world"), tags.offer("<target>Hello</target> world ",false,2))\n    android.util.Log.i("HITEL_SUPERTONIC","WORD_BEFORE_SENTENCE_PASS")\n    val context=InstrumentationRegistry.getInstrumentation().targetContext')
    test.write_text(s)
    print('WORD_STREAM_AND_TIMELINE_PATCH_APPLIED')
