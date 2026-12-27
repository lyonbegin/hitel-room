package com.hitel.ssai

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.google.mediapipe.tasks.audio.audiotranscriber.AudioTranscriber
import com.google.mediapipe.tasks.audio.audiotranscriber.AudioTranscriberResult
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import com.google.mlkit.genai.speechrecognition.speechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.speechRecognizerRequest
import com.google.mlkit.genai.texttospeech.SpeechSynthesis
import com.google.mlkit.genai.texttospeech.SpeechSynthesizer
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerOptions
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerRequest
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerResponse
import com.hitel.soda.sdk.LocalSodaSdk
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.firstOrNull
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream

/*
 * The voices and recognisers of the owner's Gallery build, behind one small interface each.
 * The call-recording recogniser is separate and unchanged.
 */

/** A voice file to download. */
data class VoiceFile(val name:String,val url:String,val bytes:Long,val sha:String="")
private fun hub(repo:String,commit:String,file:String,bytes:Long)=VoiceFile(file,"https://huggingface.co/$repo/resolve/$commit/$file?download=true",bytes)
enum class Stt(val title:String,val detail:String,val korean:Boolean=true,val file:VoiceFile?=null){
    PHONE("휴대폰 기본","설정된 음성 인식을 그대로 씁니다."),
    MLKIT("ML Kit 기본","구글 음성 서비스로 폰 안에서 인식합니다. 언어 파일을 한 번 받습니다."),
    MLKIT_PLUS("ML Kit 고급","더 정확합니다. 지원하는 최신 고급형 휴대폰에서만 됩니다."),
    SODA("SODA 한국어","가지고 계신 언어 파일(ZIP)을 불러와 폰 안에서 인식합니다. 구글 음성 서비스가 정해진 버전이어야 합니다."),
    PARAKEET("Parakeet 0.6B","유럽 언어용 모델입니다.",false,hub("litert-community/parakeet-tdt-0.6b-v3","3ce205aa928f443f423214195cfe83ebe4802826","parakeet_tdt_0.6b_v3_5s_i8_stateful.litertlm",614_588_752))
}
enum class Tts(val title:String,val detail:String,val korean:Boolean=true,val file:VoiceFile?=null){
    PHONE("휴대폰 기본","설정된 음성을 그대로 씁니다."),
    SUPERTONIC("Supertonic 3","폰 안에서 만드는 자연스러운 음성입니다.",true,VoiceFile("supertonic-3.tar.bz2","https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2",128_774_318,"82fa96f91c4ef8abaae3a14a3f4153facf88bed821d1f7331cec2700f432c427")),
    MLKIT("ML Kit","구글 음성 서비스의 새 음성입니다. 지원하는 휴대폰에서만 됩니다."),
    KOKORO("Kokoro 82M","영어, 일본어 등을 읽습니다.",false,hub("litert-community/Kokoro-82M","81e43a025bccabcbbd487f08bc3ebd65b5fc7295","kokoro_int8_gpu_fp16.litertlm",294_750_530)),
    POCKET("PocketTTS 100M","영어와 유럽 언어를 읽습니다.",false,hub("litert-community/pocket-tts","bca93d6756489f9403f94d66826cfa65f80023a1","pocket_tts_int8.litertlm",760_061_960)),
    PHONON("Phonon 31M","영어만 읽습니다.",false,hub("litert-community/phonon-31m-en","5831f6fe488a37eae179c2a22bb297f9bc175a5c","phonon_int8.litertlm",87_205_888))
}
object VoicePrefs {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-voice",Context.MODE_PRIVATE)
    /** The recogniser inside the phone, unless the owner chose another one. When its files are missing the owner is told; nothing else takes its place unasked. */
    fun stt(c:Context)=Stt.entries.find{it.name==prefs(c).getString("stt","")}?:Stt.SODA
    fun setStt(c:Context,v:Stt)=prefs(c).edit().putString("stt",v.name).apply()
    fun tts(c:Context)=Tts.entries.find{it.name==prefs(c).getString("tts","")}?:Tts.SUPERTONIC
    fun setTts(c:Context,v:Tts)=prefs(c).edit().putString("tts",v.name).apply()
    fun speaker(c:Context)=prefs(c).getInt("speaker",0)
    fun setSpeaker(c:Context,v:Int)=prefs(c).edit().putInt("speaker",v).apply()
    /** A question asked by voice is answered by voice. */
    fun aloud(c:Context)=prefs(c).getBoolean("aloud",true)
    fun setAloud(c:Context,on:Boolean)=prefs(c).edit().putBoolean("aloud",on).apply()
    fun job(c:Context,f:VoiceFile)=prefs(c).getLong("job-"+f.name,-1)
    fun setJob(c:Context,f:VoiceFile,id:Long)=prefs(c).edit().putLong("job-"+f.name,id).apply()
}

object VoiceFiles {
    val parts=listOf("duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin")
    internal fun incoming(c:Context,f:VoiceFile)=File(c.getExternalFilesDir(null),"voice/"+f.name)
    private fun home(c:Context,f:VoiceFile)=File(c.noBackupFilesDir,"voice/"+f.name.removeSuffix(".tar.bz2"))
    fun path(c:Context,f:VoiceFile):File?=home(c,f).takeIf{if(f.name.endsWith(".tar.bz2"))File(it,".ready").isFile else it.isFile&&it.length()==f.bytes}
    fun fetch(c:Context,f:VoiceFile):Boolean {
        val folder=c.getExternalFilesDir(null)?:return false
        if(folder.usableSpace<f.bytes*5/2)return false
        incoming(c,f).delete()
        val r=DownloadManager.Request(Uri.parse(f.url)).setTitle(f.name).setDescription("SSAI 음성").setAllowedOverMetered(true).setAllowedOverRoaming(false)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE).setDestinationInExternalFilesDir(c,null as String?,"voice/"+f.name)
        return runCatching{VoicePrefs.setJob(c,f,c.getSystemService(DownloadManager::class.java).enqueue(r))}.isSuccess
    }
    fun cancel(c:Context,f:VoiceFile){forget(c,VoicePrefs.job(c,f),incoming(c,f));VoicePrefs.setJob(c,f,-1)}
    fun direct(c:Context,f:VoiceFile){cancel(c,f);VoicePrefs.setJob(c,f,Direct.ID)}
    internal fun progress(c:Context,f:VoiceFile)=download(c,VoicePrefs.job(c,f),f.url,incoming(c,f),f.bytes)
    fun delete(c:Context,f:VoiceFile){cancel(c,f);home(c,f).deleteRecursively()}
    /** Checks a finished download and moves it into private storage. Blocking. */
    @Synchronized fun settle(c:Context,f:VoiceFile,from:File=incoming(c,f)) {
        try{
            if(from.length()!=f.bytes)throw IOException("받은 파일이 완전하지 않아요. 다시 받아 주세요.")
            if(f.sha.isNotEmpty()){
                val d=MessageDigest.getInstance("SHA-256")
                from.inputStream().use{i->val b=ByteArray(65536);while(true){val n=i.read(b);if(n<0)break;d.update(b,0,n)}}
                if(d.digest().joinToString(""){"%02x".format(it)}!=f.sha)throw IOException("받은 파일이 원본과 달라 쓰지 않았어요.")
            }
            val to=home(c,f);to.parentFile?.mkdirs()
            if(f.name.endsWith(".tar.bz2"))unpack(from,to) else{
                val part=File(to.path+".part")
                from.inputStream().use{i->part.outputStream().use{i.copyTo(it,65536)}}
                if(!part.renameTo(to))throw IOException("저장하지 못했어요.")
            }
        }finally{from.delete();Direct.stop(from,true);VoicePrefs.setJob(c,f,-1)}
    }
    private fun unpack(archive:File,to:File) {
        val stage=File(to.path+".part");stage.deleteRecursively();stage.mkdirs()
        TarArchiveInputStream(BZip2CompressorInputStream(archive.inputStream().buffered())).use{tar->
            while(true){
                val e=tar.nextEntry?:break
                // Only known names, written flat: nothing in the archive can choose where it goes.
                val name=e.name.substringAfterLast('/')
                if(e.isFile&&name in parts)File(stage,name).outputStream().use{tar.copyTo(it,65536)}
            }
        }
        if(parts.any{File(stage,it).length()==0L})throw IOException("음성 파일이 빠져 있어요. 다시 받아 주세요.")
        File(stage,".ready").writeText("1")
        to.deleteRecursively()
        if(!stage.renameTo(to))throw IOException("저장하지 못했어요.")
    }
}

/** What a recogniser reports. All of it arrives on the main thread. */
interface Hearing{fun heard(text:String);fun level(value:Float);fun ended();fun failed(why:String)}
/** One dictation. [finish] ends it and keeps the words, [cancel] throws them away. */
interface Ear{fun start();fun finish();fun cancel()}

object Ears {
    fun ready(c:Context,s:Stt)=when(s){Stt.SODA->Build.VERSION.SDK_INT>=31&&LocalSodaSdk.installed(c,"ko-KR");Stt.PARAKEET->Build.VERSION.SDK_INT>=31&&VoiceFiles.path(c,s.file!!)!=null;Stt.PHONE->true;else->Build.VERSION.SDK_INT>=31}
    /** Whether the chosen recogniser still needs its files. */
    fun missing(c:Context)=!ready(c,VoicePrefs.stt(c))
    /** The phone's own recogniser over the internet, for this once. */
    fun phone(c:Context,h:Hearing):Ear=PhoneEar(c,h)
    /** Gets Google's Korean file for recognition inside the phone. Returns what went wrong, or an empty string. */
    suspend fun fetchKorean(say:(String)->Unit):String {
        if(Build.VERSION.SDK_INT<31)return "Android 12 이상에서 쓸 수 있어요."
        val client=SpeechRecognition.getClient(speechRecognizerOptions{locale=Locale.KOREA;preferredMode=SpeechRecognizerOptions.Mode.MODE_BASIC})
        return try{
            when(client.checkStatus()){
                FeatureStatus.AVAILABLE->""
                FeatureStatus.UNAVAILABLE->"이 휴대폰은 폰 안 인식을 지원하지 않아요."
                else->{
                    var fault="";var all=0L
                    // The service may wait for a better connection without saying so.
                    val done=withTimeoutOrNull(600_000){client.download().collect{d->when(d){
                        is DownloadStatus.DownloadStarted->{all=d.bytesToDownload;say("받는 중")}
                        is DownloadStatus.DownloadProgress->say("받는 중 "+d.totalBytesDownloaded/1_000_000+"MB"+(if(all>0)" / "+all/1_000_000+"MB" else ""))
                        is DownloadStatus.DownloadFailed->fault="받지 못했어요. 인터넷이나 와이파이 연결을 확인하고 다시 눌러 주세요."
                        else->Unit
                    }}}
                    if(done==null)"10분 동안 받지 못했어요. 와이파이에 연결하고 다시 눌러 주세요."
                    else fault.ifEmpty{if(client.checkStatus()==FeatureStatus.AVAILABLE)"" else "구글 음성 서비스가 나중에 받겠다고 미뤘어요. 와이파이에 연결하고 다시 눌러 주세요."}
                }
            }
        }catch(e:CancellationException){throw e}
        catch(e:Exception){android.util.Log.w("SsaiVoice","KOREAN_FETCH",e);"이 휴대폰의 구글 음성 서비스에서 받지 못했어요."}
        finally{runCatching{client.close()}}
    }
    fun create(c:Context,h:Hearing):Ear=when(val s=VoicePrefs.stt(c)){
        Stt.PHONE->PhoneEar(c,h)
        else->if(!ready(c,s))Unavailable(h,s.title+"의 파일이 없어요. 설정 › 음성에서 준비해 주세요.") else when(s){
            Stt.SODA->SodaEar(c,h);Stt.PARAKEET->ParakeetEar(c,h);else->MlKitEar(h,s==Stt.MLKIT_PLUS)}
    }
}
private class Unavailable(val h:Hearing,val why:String):Ear{override fun start()=h.failed(why);override fun finish(){};override fun cancel(){}}

private class PhoneEar(val c:Context,val h:Hearing):Ear {
    private var sr:SpeechRecognizer?=null
    override fun start() {
        if(!SpeechRecognizer.isRecognitionAvailable(c)){h.failed("이 기기에서 음성 인식을 사용할 수 없어요.");return}
        val r=SpeechRecognizer.createSpeechRecognizer(c);sr=r
        r.setRecognitionListener(object:RecognitionListener{
            private fun words(b:Bundle?)=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            override fun onPartialResults(b:Bundle?){words(b)?.let(h::heard)}
            override fun onResults(b:Bundle?){words(b)?.let(h::heard);h.ended()}
            override fun onRmsChanged(v:Float)=h.level((v+2)/12f)
            override fun onError(e:Int)=h.failed(when(e){
                SpeechRecognizer.ERROR_NETWORK,SpeechRecognizer.ERROR_NETWORK_TIMEOUT,SpeechRecognizer.ERROR_SERVER,11->"인터넷이 끊겨 말을 옮기지 못했어요. 설정 › 음성에서 폰 안 인식을 받으면 인터넷 없이 됩니다."
                SpeechRecognizer.ERROR_NO_MATCH,SpeechRecognizer.ERROR_SPEECH_TIMEOUT->"말소리를 듣지 못했어요. 다시 말씀해 주세요."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS->"마이크를 쓸 수 없어요. 권한을 확인해 주세요."
                SpeechRecognizer.ERROR_AUDIO->"마이크를 다른 앱이 쓰고 있어요."
                else->"음성을 인식하지 못했어요. 다시 말씀해 주세요. ($e)"})
            override fun onBeginningOfSpeech(){}
            override fun onEndOfSpeech(){}
            override fun onReadyForSpeech(p:Bundle?){}
            override fun onBufferReceived(b:ByteArray?){}
            override fun onEvent(t:Int,p:Bundle?){}
        })
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
        })
    }
    override fun finish(){sr?.stopListening()}
    override fun cancel(){sr?.destroy();sr=null}
}
/** The shared part of the engines that run in a coroutine: they stop by themselves after a pause, like the phone's own. */
private abstract class WorkEar(protected val h:Hearing):Ear {
    protected val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    @Volatile protected var ending=false
    private var over=false
    private var spoken=0L
    protected abstract suspend fun listen()
    protected fun say(text:String){if(text.isNotBlank()){spoken=System.nanoTime();scope.launch{if(!over)h.heard(text)}}}
    protected fun loud(v:Float){scope.launch{if(!over)h.level(v)}}
    /** Two seconds without new words, or twelve without any, end the dictation. */
    protected fun quiet(start:Long)=System.nanoTime()-(if(spoken==0L)start else spoken)>(if(spoken==0L)12_000_000_000L else 2_000_000_000L)
    override fun start(){scope.launch{
        val fault=try{listen();if(spoken==0L)"음성을 인식하지 못했어요. 다시 말씀해 주세요." else ""}catch(e:CancellationException){return@launch}
            catch(e:Exception){e.message?.takeIf{m->m.any{it in '가'..'힣'}}?:"이 음성 인식을 시작하지 못했어요. 설정 › 음성에서 다른 것을 골라 주세요."}
            catch(e:LinkageError){"이 휴대폰에서는 이 음성 인식을 쓸 수 없어요."}
        if(!over){over=true;if(fault.isEmpty())h.ended() else h.failed(fault)}
    }}
    override fun finish(){ending=true}
    override fun cancel(){over=true;ending=true;scope.cancel()}
    @SuppressLint("MissingPermission") protected suspend fun record(chunk:Int,each:(ShortArray,Int)->Unit)=withContext(Dispatchers.IO){
        val min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)
        val r=AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(min,chunk*4))
        try{
            if(r.state!=AudioRecord.STATE_INITIALIZED)throw IOException("마이크를 쓸 수 없어요.")
            r.startRecording()
            val start=System.nanoTime();val b=ShortArray(chunk)
            while(isActive&&!ending&&!quiet(start)){
                val n=r.read(b,0,chunk)
                if(n<=0)break
                loud((0 until n).maxOf{abs(b[it].toInt())}/12000f)
                each(b,n)
            }
        }finally{runCatching{r.stop()};r.release()}
    }
}
private class SodaEar(val c:Context,h:Hearing):WorkEar(h) {
    override suspend fun listen()=withContext(Dispatchers.IO){
        val done=StringBuilder()
        LocalSodaSdk(c){text,last->synchronized(done){
            if(last){if(done.isNotEmpty())done.append(' ');done.append(text.trim());say(done.toString())}
            else say((done.toString()+" "+text.trim()).trim())
        }}.use{sdk->
            sdk.prepare("ko-KR");sdk.start()
            record(512){b,n->val bytes=ByteArray(n*2);for(i in 0 until n){bytes[i*2]=b[i].toByte();bytes[i*2+1]=(b[i].toInt() shr 8).toByte()};sdk.push(bytes,bytes.size)}
            sdk.finish()
        }
    }
}
private class ParakeetEar(val c:Context,h:Hearing):WorkEar(h) {
    override suspend fun listen()=withContext(Dispatchers.IO){
        val model=VoiceFiles.path(c,Stt.PARAKEET.file!!)!!
        val cache=File(c.cacheDir,"voice-asr").apply{mkdirs()}
        fun make(d:Delegate)=AudioTranscriber.createFromOptions(c,AudioTranscriber.AudioTranscriberOptions.builder().setBaseOptions(BaseOptions.builder().setModelAssetPath(model.path).setDelegate(d).build())
            .setSampleRateHz(16000).setEnableInterimResults(true).setModelArchitecture(AudioTranscriber.ModelArchitecture.AUTO).setCacheDir(cache.path).build())
        val t=runCatching{make(Delegate.GPU)}.getOrElse{make(Delegate.CPU)}
        val done=StringBuilder()
        fun take(r:AudioTranscriberResult?){r?.segments()?.forEach{s->
            val w=s.transcript().trim()
            if(w.isNotEmpty())if(s.isFinal){if(done.isNotEmpty())done.append(' ');done.append(w);say(done.toString())}else say((done.toString()+" "+w).trim())
        }}
        try{record(8000){b,n->take(t.transcribe(FloatArray(n){b[it]/32768f},false))};take(t.finishStream())}finally{t.close()}
    }
}
private class MlKitEar(h:Hearing,val plus:Boolean):WorkEar(h) {
    override suspend fun listen() {
        val client=SpeechRecognition.getClient(speechRecognizerOptions{locale=Locale.KOREA;preferredMode=if(plus)SpeechRecognizerOptions.Mode.MODE_ADVANCED else SpeechRecognizerOptions.Mode.MODE_BASIC})
        try{
            when(client.checkStatus()){
                FeatureStatus.AVAILABLE->Unit
                FeatureStatus.UNAVAILABLE->throw IOException("이 휴대폰은 이 음성 인식을 지원하지 않아요. 설정 › 음성에서 다른 것을 골라 주세요.")
                else->client.download().collect{if(it is DownloadStatus.DownloadFailed)throw IOException("한국어 파일을 받지 못했어요. 인터넷 연결을 확인해 주세요.")}
            }
            val start=System.nanoTime();val done=StringBuilder()
            val watch=scope.launch{while(!ending&&!quiet(start))delay(150);runCatching{client.stopRecognition()}}
            client.startRecognition(speechRecognizerRequest{audioSource=AudioSource.fromMic()}).collect{r->when(r){
                is SpeechRecognizerResponse.PartialTextResponse->say((done.toString()+" "+r.text.trim()).trim())
                is SpeechRecognizerResponse.FinalTextResponse->{if(r.text.isNotBlank()){if(done.isNotEmpty())done.append(' ');done.append(r.text.trim());say(done.toString())}}
                is SpeechRecognizerResponse.ErrorResponse->throw IOException("음성을 인식하지 못했어요. 다시 말씀해 주세요.")
                else->Unit
            }}
            watch.cancel()
        }finally{runCatching{client.close()}}
    }
}

/** Reads text aloud. [done] gets an empty string at the end, or what went wrong. */
interface Mouth{fun speak(text:String,language:String,done:(String)->Unit);fun stop();fun close()}
object Mouths {
    fun ready(c:Context,t:Tts)=when{t==Tts.PHONE->true;t.file!=null->VoiceFiles.path(c,t.file)!=null&&(t==Tts.SUPERTONIC||Build.VERSION.SDK_INT>=31);else->Build.VERSION.SDK_INT>=31}
    fun missing(c:Context)=!ready(c,VoicePrefs.tts(c))
    fun create(c:Context,t:Tts=VoicePrefs.tts(c)):Mouth=if(!ready(c,t))PhoneMouth(c) else when(t){
        Tts.PHONE->PhoneMouth(c);Tts.SUPERTONIC->SupertonicMouth(c);Tts.MLKIT->MlKitMouth();else->MediaPipeMouth(c,t)}
}
private class PhoneMouth(c:Context):Mouth {
    private var set=false
    private val engine:TextToSpeech=TextToSpeech(c){set=it==TextToSpeech.SUCCESS}
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var turn=0
    override fun speak(text:String,language:String,done:(String)->Unit) {
        val mine=++turn
        fun end(why:String){scope.launch{if(mine==turn){turn++;done(why)}}}
        scope.launch{
            // The engine connects a moment after it is created.
            var waited=0;while(!set&&waited++<30)delay(100)
            if(mine!=turn)return@launch
            engine.language=Locale.forLanguageTag(language)
            val parts=text.chunked(2800)
            engine.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
                override fun onStart(id:String?){}
                override fun onDone(id:String?){if(id=="$mine-${parts.lastIndex}")end("")}
                @Deprecated("") override fun onError(id:String?)=end("답변을 읽을 수 없어요.")
            })
            parts.forEachIndexed{i,p->if(engine.speak(p,if(i==0)TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,null,"$mine-$i")==TextToSpeech.ERROR){end("기기 음성 설정을 확인해 주세요.");return@launch}}
        }
    }
    override fun stop(){turn++;engine.stop()}
    override fun close(){stop();scope.cancel();engine.shutdown()}
}
/** Engines that produce sound samples; this plays them while they are still being made. */
internal abstract class SampleMouth:Mouth {
    protected val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val single=Dispatchers.IO.limitedParallelism(1)
    private var job:Job?=null
    @Volatile protected var halted=false
    /** Runs on one background thread. Hands samples to [play], which returns false when it should stop. */
    protected abstract suspend fun make(text:String,language:String,play:(FloatArray,Int)->Boolean)
    protected abstract fun free()
    /** Tests read the samples here instead of listening. */
    internal var tap:((FloatArray,Int)->Unit)?=null
    override fun speak(text:String,language:String,done:(String)->Unit) {
        stop()
        job=scope.launch{
            val fault=try{withContext(single){
                halted=false
                var track:AudioTrack?=null;var written=0L
                try{
                    for(piece in sentences(text)){
                        if(halted||!isActive)break
                        make(piece,language){s,rate->
                            if(halted||!isActive)return@make false
                            tap?.invoke(s,rate)
                            val t=track?:AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                                .setBufferSizeInBytes(maxOf(AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT),rate)).build().also{track=it;it.play()}
                            val pcm=ShortArray(s.size){(s[it].coerceIn(-1f,1f)*32767).toInt().toShort()}
                            var at=0
                            while(at<pcm.size&&!halted){val n=t.write(pcm,at,minOf(2048,pcm.size-at));if(n<=0)break;at+=n;written+=n}
                            !halted
                        }
                    }
                    track?.let{t->if(!halted){t.stop();var last=-1;while(isActive&&!halted&&t.playbackHeadPosition<written&&t.playbackHeadPosition!=last){last=t.playbackHeadPosition;delay(200)}}}
                    if(written==0L&&!halted)"답변을 읽을 수 없어요." else ""
                }finally{runCatching{track?.pause();track?.flush()};track?.release()}
            }}catch(e:CancellationException){return@launch}
                catch(e:Exception){e.message?.takeIf{m->m.any{it in '가'..'힣'}}?:"이 음성으로 읽지 못했어요. 설정 › 음성에서 다른 것을 골라 주세요."}
                catch(e:LinkageError){"이 휴대폰에서는 이 음성을 쓸 수 없어요."}
            if(!halted)done(fault)
        }
    }
    override fun stop(){halted=true;job?.cancel();job=null}
    // The engine may still be inside a native call, so it is released on its own thread afterwards.
    override fun close(){stop();CoroutineScope(single).launch{runCatching{free()}};scope.cancel()}
    companion object{fun sentences(t:String)=t.split(Regex("(?<=[.!?。])\\s+|\\n+")).map{it.trim()}.filter{it.isNotEmpty()}.flatMap{it.chunked(300)}}
}
internal class SupertonicMouth(private val c:Context):SampleMouth() {
    private var engine:OfflineTts?=null
    // The native side looks for invoke(float[]) returning an Integer, so this must stay a real class.
    private class Sink(val take:(FloatArray)->Int):(FloatArray)->Int{override fun invoke(samples:FloatArray):Int=take(samples)}
    override suspend fun make(text:String,language:String,play:(FloatArray,Int)->Boolean) {
        val dir=VoiceFiles.path(c,Tts.SUPERTONIC.file!!)?:throw IOException("음성 파일을 먼저 받아 주세요.")
        val e=engine?:VoiceFiles.parts.map{File(dir,it).path}.let{p->OfflineTts(config=OfflineTtsConfig(model=OfflineTtsModelConfig(supertonic=OfflineTtsSupertonicModelConfig(durationPredictor=p[0],textEncoder=p[1],vectorEstimator=p[2],
            vocoder=p[3],ttsJson=p[4],unicodeIndexer=p[5],voiceStyle=p[6]),numThreads=2,provider="cpu",debug=false)))}.also{engine=it}
        val rate=e.sampleRate()
        e.generateWithConfigAndCallback(text,GenerationConfig(sid=VoicePrefs.speaker(c).coerceIn(0,e.numSpeakers()-1),speed=1f,numSteps=8,extra=mapOf("lang" to "na")),Sink{if(play(it,rate))1 else 0})
    }
    override fun free(){engine?.release();engine=null}
}
private class MediaPipeMouth(private val c:Context,private val t:Tts):SampleMouth() {
    private var engine:com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech?=null
    override suspend fun make(text:String,language:String,play:(FloatArray,Int)->Boolean) {
        val model=VoiceFiles.path(c,t.file!!)?:throw IOException("음성 파일을 먼저 받아 주세요.")
        fun open(d:Delegate)=com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech.create(TextToSpeechOptions(baseOptions=BaseOptions.builder().setModelAssetPath(model.path).setDelegate(d).build(),
            defaultVoiceId=null,defaultLocale="en-US",cacheDirectory=File(c.cacheDir,"voice-tts").apply{mkdirs()}.path))
        val e=engine?:(if(t==Tts.KOKORO)runCatching{open(Delegate.GPU)}.getOrElse{open(Delegate.CPU)} else open(Delegate.CPU)).also{engine=it}
        if(text.any{it in '가'..'힣'})throw IOException(t.title+"은(는) 한국어를 읽지 못해요. 설정 › 음성에서 다른 음성을 골라 주세요.")
        e.synthesizeStream(text,SynthesisOptions(voiceId=null,locale="en-US")).collect{if(!play(it.samples,it.sampleRateHz))throw CancellationException()}
    }
    override fun free(){engine?.close();engine=null}
}
private class MlKitMouth:Mouth {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var client:SpeechSynthesizer?=null;private var job:Job?=null
    override fun speak(text:String,language:String,done:(String)->Unit) {
        stop()
        job=scope.launch{
            val fault=try{
                val locale=Locale.forLanguageTag(language)
                val s=client?:SpeechSynthesis.getClient(SpeechSynthesizerOptions.Builder(locale).setVoiceFallbackEnabled(false).build()).also{client=it}
                val voice=s.getSupportedVoices(locale).firstOrNull()?:throw IOException("이 휴대폰은 이 음성을 지원하지 않아요. 설정 › 음성에서 다른 것을 골라 주세요.")
                if(s.checkStatus(voice)!=FeatureStatus.AVAILABLE)s.download(voice).collect{if(it is DownloadStatus.DownloadFailed)throw IOException("음성 파일을 받지 못했어요.")}
                for(piece in SampleMouth.sentences(text)){
                    var bad=false
                    withTimeoutOrNull(90_000){s.synthesize(SpeechSynthesizerRequest(input=SpeechSynthesizerRequest.Input.Text(piece,voice),
                        audioAttributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),queueMode=SpeechSynthesizerRequest.QueueMode.QUEUE_ADD))
                        .firstOrNull{r->if(r is SpeechSynthesizerResponse.Error){bad=true;true} else r is SpeechSynthesizerResponse.StatusUpdate&&(r.status==SpeechSynthesizerResponse.Status.DONE||r.status==SpeechSynthesizerResponse.Status.STOP)}}
                    if(bad)throw IOException("이 음성으로 읽지 못했어요.")
                }
                ""
            }catch(e:CancellationException){return@launch}
            catch(e:Exception){e.message?.takeIf{m->m.any{it in '가'..'힣'}}?:"이 음성으로 읽지 못했어요. 설정 › 음성에서 다른 것을 골라 주세요."}
            done(fault)
        }
    }
    override fun stop(){job?.cancel();job=null;runCatching{client?.stop()}}
    override fun close(){stop();scope.cancel();runCatching{client?.close()};client=null}
}
