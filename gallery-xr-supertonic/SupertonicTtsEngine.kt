package com.google.ai.edge.gallery.services.tts

import kotlin.coroutines.EmptyCoroutineContext
import android.content.Context
import android.os.Build
import android.util.Log
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.GenerationConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

/** Independent Sherpa-ONNX backend; no ML Kit or Gemma modifications. */
class SupertonicTtsEngine(private val context: Context) : TtsService {
  companion object {
    const val ID = "sherpa_supertonic_3"
    const val NAME = "Supertonic 3 (TTS)"
    const val MIXED_LANGUAGE_CODE = "na"
    const val URL = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
    const val SHA = "82fa96f91c4ef8abaae3a14a3f4153facf88bed821d1f7331cec2700f432c427"
    const val SIZE = 128774318L
    val LANGUAGES = listOf("ko-KR","en-US","ja-JP","fr-FR","es-ES","de-DE","pt-BR","it-IT","hi-IN","id-ID","ar-SA","ru-RU","nl-NL","pl-PL","tr-TR","da-DK","sv-SE","fi-FI","cs-CZ","bg-BG","el-GR","et-EE","hr-HR","hu-HU","lt-LT","lv-LV","ro-RO","sk-SK","sl-SI","uk-UA","vi-VN")
    val FILES = listOf("duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin")
    private const val TAG = "HITEL_SUPERTONIC"
    fun root(context: Context) = File(context.filesDir,"supertonic-3-int8-20260511")
    fun installed(context: Context): Boolean {
      val dir = root(context)
      return File(dir,".verified").takeIf { it.isFile }?.readText() == SHA &&
        FILES.all { File(dir,it).let { f -> f.isFile && f.length()>0 } }
    }
  }
  private val mutableStatus = MutableStateFlow<TtsServiceStatus>(TtsServiceStatus.NotDownloaded)
  override val status: StateFlow<TtsServiceStatus> = mutableStatus.asStateFlow()
  override val servedModelIds = setOf(ID)
  override val holdsNativeWeights = true
  override val availableModels = listOf(TtsModelMetadata(ID, NAME, TtsEngineType.SUPERTONIC, LANGUAGES, (0..9).map { it.toString() }))
  private val lock = Mutex()
  private val downloadLock = Mutex()
  private val epoch = AtomicLong()
  private val cleanupScope = CoroutineScope(SupervisorJob()+Dispatchers.IO)
  private var engine: OfflineTts? = null
  private var prepared: TtsConfig? = null
  override suspend fun isSupportedOnDevice() = Build.SUPPORTED_ABIS.any { it == "arm64-v8a" || it == "x86_64" }
  override suspend fun checkModelAvailability(modelId: String): TtsModelAvailability =
    if (installed(context)) TtsModelAvailability.Downloaded else TtsModelAvailability.NotDownloaded

  override fun downloadModel(modelId: String, expectedTotalBytes: Long): Flow<TtsDownloadProgress> = flow {
    downloadLock.withLock {
      if (installed(context)) { emit(TtsDownloadProgress(SIZE,SIZE)); return@withLock }
      val target = root(context)
      val staging = File(target.parentFile,target.name+".staging")
      val archive = File(target.parentFile,target.name+".tar.bz2.part")
      staging.deleteRecursively()
      archive.delete()
      check(staging.mkdirs())
      mutableStatus.value = TtsServiceStatus.Downloading
      try {
        check(target.parentFile!!.usableSpace > SIZE*3) { "Insufficient storage for Supertonic" }
        val connection = java.net.URL(URL).openConnection() as HttpURLConnection
        connection.connectTimeout=20000
        connection.readTimeout=30000
        connection.instanceFollowRedirects=true
        val digest=MessageDigest.getInstance("SHA-256")
        var count=0L
        try {
          check(connection.responseCode==200) { "HTTP ${connection.responseCode}" }
          connection.inputStream.use { input ->
            archive.outputStream().use { output ->
              val buf=ByteArray(65536)
              var reported=0L
              while(true) {
                currentCoroutineContext().ensureActive()
                val n=input.read(buf)
                if(n<0) break
                count+=n
                check(count<=SIZE)
                digest.update(buf,0,n)
                output.write(buf,0,n)
                if(count-reported>=1048576) { emit(TtsDownloadProgress(count,SIZE)); reported=count }
              }
            }
          }
        } finally { connection.disconnect() }
        check(count==SIZE)
        check(digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }==SHA) { "Supertonic SHA256 mismatch" }
        TarArchiveInputStream(BZip2CompressorInputStream(archive.inputStream().buffered())).use { tar ->
          while(true) {
            currentCoroutineContext().ensureActive()
            val entry=tar.nextTarEntry ?: break
            val name=entry.name.substringAfterLast('/')
            if(name !in FILES) continue
            check(entry.isFile && !entry.isSymbolicLink && !entry.isLink)
            val file=File(staging,name)
            check(!file.exists())
            file.outputStream().use { output ->
              val buf=ByteArray(65536)
              while(true) {
                currentCoroutineContext().ensureActive()
                val n=tar.read(buf)
                if(n<0) break
                output.write(buf,0,n)
              }
            }
            check(file.length()==entry.size && file.length()>0)
          }
        }
        check(FILES.all { File(staging,it).let { f -> f.isFile && f.length()>0 } })
        File(staging,".verified").writeText(SHA)
        target.deleteRecursively()
        check(staging.renameTo(target))
        check(installed(context))
        mutableStatus.value=TtsServiceStatus.Downloaded
        Log.i(TAG,"MODEL_VERIFIED bytes=$count")
        emit(TtsDownloadProgress(SIZE,SIZE))
      } catch(e: CancellationException) { mutableStatus.value=TtsServiceStatus.NotDownloaded; throw e }
      catch(e: Exception) { mutableStatus.value=TtsServiceStatus.Failed(e); Log.e(TAG,"DOWNLOAD_FAILED",e); throw e }
      finally { archive.delete(); staging.deleteRecursively() }
    }
  }.flowOn(Dispatchers.IO)

  override suspend fun prepare(config:TtsConfig) = withContext(Dispatchers.IO) {
    lock.withLock {
      check(config.modelId==ID)
      try {
        check(installed(context)) { "Supertonic model not installed" }
        if(engine==null) {
          mutableStatus.value=TtsServiceStatus.Initializing
          val dir=root(context)
          fun path(name:String)=File(dir,name).absolutePath
          engine=OfflineTts(config=OfflineTtsConfig(model=OfflineTtsModelConfig(
            supertonic=OfflineTtsSupertonicModelConfig(
              durationPredictor=path(FILES[0]),textEncoder=path(FILES[1]),vectorEstimator=path(FILES[2]),
              vocoder=path(FILES[3]),ttsJson=path(FILES[4]),unicodeIndexer=path(FILES[5]),voiceStyle=path(FILES[6])),
            numThreads=2,provider="cpu",debug=false)))
          Log.i(TAG,"ENGINE_READY rate=${engine!!.sampleRate()} speakers=${engine!!.numSpeakers()}")
        }
        prepared=config.copy(languageCode=MIXED_LANGUAGE_CODE)
        Log.i(TAG,"ENGINE_PREPARE lang=na requested=${config.languageCode} sid=${config.voiceId} instance=${System.identityHashCode(engine)}")
        mutableStatus.value=TtsServiceStatus.Ready
      } catch(e: Exception) { mutableStatus.value=TtsServiceStatus.Failed(e); throw e }
    }
  }

  override fun synthesize(text:String, config:TtsConfig?):TtsOutput = TtsOutput.AudioStream(
    channelFlow { synthesizeToSink(text, config) { send(it) } }.buffer(8).flowOn(Dispatchers.IO)
  )

  /** One native clause queue and one serial synthesis worker per LLM reply. */
  internal suspend fun streamReply(
    config: TtsConfig,
    receive: suspend ((String, Boolean) -> Unit) -> Unit,
    onClause: suspend (String) -> Unit,
    reprepare: suspend () -> SupertonicTtsEngine,
    sink: suspend (ByteArray, Long) -> Unit,
  ): Boolean = coroutineScope {
    val sessionEpoch = epoch.get()
    val handle = NativeClauseQueue.create()
    var wrote = false
    val worker = launch(Dispatchers.IO) {
      var index = 0
      var renderer = this@SupertonicTtsEngine
      while (true) {
        ensureActive()
        val scalars = NativeClauseQueue.take(handle) ?: break
        val text = TtsTextNormalizer.cleanMarkdownForSpeech(String(scalars, 0, scalars.size), stripEmojis = true)
        if (text.isBlank()) continue
        checkGeneration(sessionEpoch)
        val trace = SpeechTimeline.nextId()
        val steps = if (index++ == 0) 4 else 8
        SpeechTimeline.event("SESSION_CLAUSE_BEGIN", trace, text, "steps=$steps")
        onClause(text)
        val clauseConfig = config.copy(traceId = trace, supertonicSteps = steps)
        var sent = false
        suspend fun render() {
          renderer.synthesizeToSink(text, clauseConfig, sessionEpoch = sessionEpoch) { bytes ->
            checkGeneration(sessionEpoch)
            sink(bytes, trace)
            sent = true
            wrote = true
          }
        }
        try {
          render()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          if (sent) throw e
          checkGeneration(sessionEpoch)
          renderer = reprepare()
          render()
        }
        SpeechTimeline.event("SESSION_CLAUSE_END", trace)
      }
    }
    try {
      receive { delta, done ->
        checkGeneration(sessionEpoch)
        if (delta.isNotEmpty()) NativeClauseQueue.append(handle, delta.codePoints().toArray())
        SpeechTimeline.event("SESSION_APPEND", detail = "chars=${delta.length} final=$done")
        if (done) NativeClauseQueue.finish(handle)
      }
      NativeClauseQueue.finish(handle)
      worker.join()
    } finally {
      NativeClauseQueue.cancel(handle)
      withContext(NonCancellable) {
        worker.cancelAndJoin()
        NativeClauseQueue.release(handle)
      }
    }
    wrote
  }

  private fun checkGeneration(expected: Long) {
    if (epoch.get() != expected) throw CancellationException("Supertonic response cancelled")
  }

  // Direct sink for XR dialogue: no whole-callback array or per-segment PCM channel.
  // Native model, language, speaker, speed and steps are unchanged.
  internal suspend fun synthesizeToSink(text:String, config:TtsConfig?, sink:suspend (ByteArray)->Unit) =
    synthesizeToSink(text, config, null, sink)

  private suspend fun synthesizeToSink(text:String, config:TtsConfig?, sessionEpoch:Long?, sink:suspend (ByteArray)->Unit) = withContext(Dispatchers.IO) {
    val jobEpoch=epoch.get()
    val owner=currentCoroutineContext()
    val traceId=config?.traceId ?: 0
    SpeechTimeline.event("NATIVE_LOCK_WAIT", traceId, text)
    lock.withLock {
      SpeechTimeline.event("NATIVE_LOCK_ACQUIRED", traceId, text)
      sessionEpoch?.let { checkGeneration(it) }
      val native=engine ?: throw TtsServiceError.EngineUnavailable("Supertonic not prepared")
      val effective=config ?: prepared ?: throw TtsServiceError.EngineUnavailable("No config")
      val lang=MIXED_LANGUAGE_CODE
      val sid=(effective.voiceId?.toIntOrNull() ?: 0).coerceIn(0,native.numSpeakers()-1)
      val resampler=PcmResampler(native.sampleRate())
      mutableStatus.value=TtsServiceStatus.Synthesizing
      var samplesOut=0L
      var chunks=0L
      try {
        Log.i(TAG,"SYNTHESIS_BEGIN lang=$lang sid=$sid steps=${effective.supertonicSteps ?: 8} chars="+text.length+" instance="+System.identityHashCode(native)+" t="+android.os.SystemClock.elapsedRealtime())
        SpeechTimeline.event("NATIVE_GENERATE_BEGIN", traceId, text)
        native.generateWithConfigAndCallback(text,GenerationConfig(sid=sid,speed=effective.speed ?: 1f,numSteps=effective.supertonicSteps ?: 8,extra=if (sessionEpoch != null) mapOf("lang" to lang, "session_clause" to "1") else mapOf("lang" to lang)), NativeAudioCallback { samples ->
          SpeechTimeline.event("NATIVE_PCM_CALLBACK", traceId, detail="samples=${samples.size} sampleOffset=$samplesOut")
          if(!owner.isActive || epoch.get()!=jobEpoch) 0
          else {
            SpeechTimeline.event("RESAMPLE_BEGIN", traceId)
            val sent=resampler.convertToSink(samples) { pcm ->
              if(!owner.isActive || epoch.get()!=jobEpoch) false
              else {
                if(samplesOut==0L) Log.i(TAG,"FIRST_PCM lang=$lang sid=$sid t="+android.os.SystemClock.elapsedRealtime())
                SpeechTimeline.event("PCM_SEND_BEGIN", traceId, detail="bytes=${pcm.size}")
                runBlocking(owner[Job] ?: EmptyCoroutineContext) {
                  owner.ensureActive()
                  sink(pcm)
                }
                SpeechTimeline.event("PCM_SEND_END", traceId, detail="bytes=${pcm.size}")
                samplesOut+=pcm.size/2
                chunks++
                if(chunks==1L) Log.i(TAG,"XR_NATIVE_PCM_SINK_FIRST bytes="+pcm.size+" t="+android.os.SystemClock.elapsedRealtime())
                true
              }
            }
            SpeechTimeline.event("RESAMPLE_END", traceId, detail="success=$sent samples24k=$samplesOut")
            if(sent && owner.isActive && epoch.get()==jobEpoch) 1 else 0
          }
        })
        SpeechTimeline.event("NATIVE_GENERATE_END", traceId, detail="samples24k=$samplesOut")
        owner.ensureActive()
        if(epoch.get()==jobEpoch) {
          check(samplesOut>0) { "Supertonic produced no PCM" }
          check(samplesOut==resampler.outputSamples) { "PCM sample accounting mismatch" }
          Log.i(TAG,"SYNTHESIS_OK lang=$lang sid=$sid samples24k=$samplesOut")
          Log.i(TAG,"XR_NATIVE_PCM_SINK_COMPLETE chunks=$chunks samples=$samplesOut")
        }
      } catch(e: CancellationException) { throw e }
      catch(e: Exception) { mutableStatus.value=TtsServiceStatus.Failed(e); throw e }
      finally { if(mutableStatus.value==TtsServiceStatus.Synthesizing) mutableStatus.value=TtsServiceStatus.Ready }
    }
  }
  // JNI expects invoke(float[]): java.lang.Integer, not an erased indy lambda.
  @androidx.annotation.Keep
  private class NativeAudioCallback(private val body: (FloatArray) -> Int) : (FloatArray) -> Int {
    override fun invoke(samples: FloatArray): Int = body(samples)
  }
  // Continuous linear resampling; preserves interpolation state across native callbacks.
  internal class PcmResampler(private val rate:Int) {
    private var next=0.0
    private var index=0L
    private var last=0f
    // Port of stable StreamingAacPcmDecoder.pushSample / flushPcm:
    // 32ms at the unchanged 24kHz output rate, flush tail per native callback.
    private val pcm=java.io.ByteArrayOutputStream(1536)
    var outputSamples=0L
      private set
    private fun flushPcm(sink:(ByteArray)->Boolean):Boolean {
      if(pcm.size()==0) return true
      val data=pcm.toByteArray()
      pcm.reset()
      return sink(data)
    }
    fun convertToSink(samples:FloatArray,sink:(ByteArray)->Boolean):Boolean {
      require(rate>0)
      for(s in samples) {
        while(next<=index.toDouble()) {
          val f=if(index==0L) s else last+(s-last)*(next-(index-1)).toFloat()
          val n=(f.coerceIn(-1f,1f)*32767).toInt()
          pcm.write(n and 255); pcm.write((n shr 8) and 255)
          next+=rate/24000.0
          outputSamples++
          if(pcm.size()>=1536 && !flushPcm(sink)) return false
        }
        last=s; index++
      }
      return flushPcm(sink)
    }
  }
  override fun pause() {}
  override fun resume() {}
  override fun stop() { epoch.incrementAndGet() }
  override fun cancel()=stop()
  override suspend fun release() { stop(); withContext(Dispatchers.IO) { lock.withLock { engine?.release();engine=null;prepared=null;mutableStatus.value=if(installed(context)) TtsServiceStatus.Downloaded else TtsServiceStatus.NotDownloaded } } }
  override fun destroy() { stop(); cleanupScope.launch { release() } }
  override suspend fun deleteModel(modelId:String) { downloadLock.withLock { release(); withContext(Dispatchers.IO) { root(context).deleteRecursively(); mutableStatus.value=TtsServiceStatus.NotDownloaded } } }
}
