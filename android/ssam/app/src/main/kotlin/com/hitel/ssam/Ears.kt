package com.hitel.ssam

// 말 듣기(STT)와 말하기(TTS)를 고르고, 고른 엔진으로만 듣는다. 준비가 안 된 엔진을 몰래 다른 것으로 바꾸지 않는다
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.*
import android.net.Uri
import android.os.*
import android.speech.*
import androidx.compose.runtime.*
import com.hitel.soda.sdk.LocalSodaSdk
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.math.abs

enum class Stt(val title:String,val detail:String){
    SODA("SODA (로컬)","가지고 계신 SODA ZIP을 불러와 폰 안에서 알아들어요. 구글 음성 서비스가 맞는 버전이어야 해요."),
    SENSE("SenseVoice (로컬)","한국어와 영어를 폰 안에서 알아들어요. 163MB를 한 번 받아요."),
    PHONE("폰 기본","폰에 설정된 음성 인식을 써요. 말소리가 음성 인식 회사로 갈 수 있어요.")
}
enum class Tts(val title:String,val detail:String){
    SUPER("Supertonic 3 (로컬)","자연스러운 목소리를 폰 안에서 만들어요. 129MB를 한 번 받아요."),
    PHONE("폰 기본","폰에 설정된 목소리로 읽어요.")
}

object Speech {
    var stt by mutableStateOf<Stt?>(null)
        private set
    var tts by mutableStateOf<Tts?>(null)
        private set
    // 이번에 앱을 켠 동안만 폰 기본으로 해 보기
    var trial by mutableStateOf(false)
    var asked=false
        private set
    var sodaKo by mutableStateOf(false)
        private set
    var sodaEn by mutableStateOf(false)
        private set
    var importing by mutableStateOf(false)
        private set
    var problem by mutableStateOf("")
    val sense=Pack("sense-voice-int8-20240717","https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2024-07-17.tar.bz2",
        "7d1efa2138a65b0b488df37f8b89e3d91a60676e416f515b952358d83dfd347e",163002883L,listOf("model.int8.onnx","tokens.txt"))
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_speech",0)
    fun check(c:Context){
        stt=Stt.entries.find{it.name==prefs(c).getString("stt","")};tts=Tts.entries.find{it.name==prefs(c).getString("tts","")}
        asked=prefs(c).getBoolean("asked",false)
        sense.check(c);SuperVoice.check(c);checkSoda(c)
    }
    private fun checkSoda(c:Context){sodaKo=sodaFits&&LocalSodaSdk.installed(c,"ko-KR");sodaEn=sodaFits&&LocalSodaSdk.installed(c,"en-US")}
    val sodaFits get()=Build.VERSION.SDK_INT>=31&&LocalSodaSdk.supportsDevice()
    fun choose(c:Context,v:Stt){stt=v;prefs(c).edit().putString("stt",v.name).apply()}
    fun choose(c:Context,v:Tts){tts=v;prefs(c).edit().putString("tts",v.name).apply()}
    fun noteAsked(c:Context){asked=true;prefs(c).edit().putBoolean("asked",true).apply()}
    fun ready(v:Stt)=when(v){Stt.SODA->sodaKo;Stt.SENSE->sense.ready;Stt.PHONE->true}
    fun ready(v:Tts)=when(v){Tts.SUPER->SuperVoice.ready;Tts.PHONE->true}
    val ear get()=stt?.takeIf(::ready)?:if(trial)Stt.PHONE else null
    val mouth get()=tts?.takeIf(::ready)?:if(trial)Tts.PHONE else null
    val settled get()=ear!=null&&mouth!=null
    fun state(v:Stt?)=if(v==null)"아직 고르지 않았어요" else v.title+if(ready(v))" · 준비됨" else " · 파일이 필요해요"
    fun state(v:Tts?)=if(v==null)"아직 고르지 않았어요" else v.title+if(ready(v))" · 준비됨" else " · 파일이 필요해요"
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    fun loadSoda(context:Context,uri:Uri){
        if(importing)return
        val c=context.applicationContext
        importing=true;problem=""
        scope.launch{
            val r=withContext(Dispatchers.IO){try{Result.success(LocalSodaSdk(c){_,_->}.use{it.importModel(uri)})}catch(e:Exception){Result.failure(e)}catch(e:LinkageError){Result.failure(e)}}
            importing=false;checkSoda(c)
            r.onSuccess{if(sodaKo)choose(c,Stt.SODA) else problem="영어 파일을 불러왔어요. 한국어 ZIP도 불러와 주세요."}.onFailure{e->
                android.util.Log.w("SSAM","soda import",e)
                val m=e.message.orEmpty()
                problem=when{
                    "SHA-1" in m||"Size limit" in m->"확인된 SODA 파일이 아니에요. Gallery에서 쓰던 한국어(v5072)나 영어(v3072) ZIP을 골라 주세요."
                    "Engine version" in m||"library" in m||e is android.content.pm.PackageManager.NameNotFoundException->"이 폰의 구글 음성 서비스 버전이 SODA와 맞지 않아요. SenseVoice를 써 주세요."
                    else->"SODA를 불러오지 못했어요. SenseVoice를 써 주세요."
                }
            }
        }
    }
}

object Ears {
    @Volatile private var ending=false
    private var phone:SpeechRecognizer?=null
    private val lock=Mutex()
    private var recognizer:OfflineRecognizer?=null
    private var spokenLanguage=""
    fun finish(){ending=true;phone?.stopListening()}
    // 끝까지 들은 말. 못 알아들으면 null, 엔진 문제는 TutorError
    suspend fun hear(ctx:Context,language:String,level:(Float)->Unit={},partial:(String)->Unit):String?{
        ending=false
        return when(Speech.ear){
            null->throw TutorError("말 듣기(STT)를 먼저 골라 주세요.")
            Stt.PHONE->byPhone(ctx,language,level,partial)
            Stt.SODA->if(language!="ko-KR"&&!Speech.sodaEn){
                if(Speech.sense.ready)bySense(ctx,language,level,partial) else throw TutorError("영어로 말하려면 음성 설정에서 SODA 영어 ZIP을 불러오거나 SenseVoice를 받아 주세요.")
            }else bySoda(ctx,language,level,partial)
            Stt.SENSE->bySense(ctx,language,level,partial)
        }
    }
    private suspend fun byPhone(ctx:Context,language:String,level:(Float)->Unit,partial:(String)->Unit):String?=withContext(Dispatchers.Main){
        if(!SpeechRecognizer.isRecognitionAvailable(ctx))throw TutorError("이 폰에는 기본 음성 인식이 없어요. 음성 설정에서 다른 것을 골라 주세요.")
        suspendCancellableCoroutine{c->
            val e=SpeechRecognizer.createSpeechRecognizer(ctx)
            phone=e
            fun end(text:String?){if(c.isActive)c.resume(text);e.destroy();if(phone===e)phone=null}
            fun words(b:Bundle?)=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            c.invokeOnCancellation{Handler(Looper.getMainLooper()).post{runCatching{e.cancel();e.destroy()};if(phone===e)phone=null}}
            e.setRecognitionListener(object:RecognitionListener{
                override fun onResults(b:Bundle?)=end(words(b))
                override fun onError(code:Int)=end(null)
                override fun onPartialResults(b:Bundle?){words(b)?.takeIf{it.isNotBlank()&&c.isActive}?.let(partial)}
                override fun onReadyForSpeech(b:Bundle?){}
                override fun onBeginningOfSpeech(){}
                override fun onRmsChanged(v:Float)=level(((v+2)/12f).coerceIn(0f,1f))
                override fun onBufferReceived(d:ByteArray?){}
                override fun onEndOfSpeech(){}
                override fun onEvent(t:Int,b:Bundle?){}
            })
            e.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,language)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true))
        }
    }
    // 말이 끝나고 조용해지면 저절로 멈춘다
    @SuppressLint("MissingPermission") private suspend fun record(level:(Float)->Unit,quietAfter:Long=1500,each:suspend (ShortArray,Int)->Unit)=withContext(Dispatchers.IO){
        val min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)
        val r=AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(min,16000*2*4))
        try{
            if(r.state!=AudioRecord.STATE_INITIALIZED)throw TutorError("마이크를 쓸 수 없어요. 다른 앱이 쓰고 있는지 확인해 주세요.")
            r.startRecording()
            val b=ShortArray(512);val gate=SpeechGate(quietAfter)
            while(isActive&&!ending){
                val n=r.read(b,0,b.size)
                if(n<=0)break
                var sum=0.0;for(i in 0 until n)sum+=b[i].toDouble()*b[i]
                val loud=(kotlin.math.sqrt(sum/n)/32768).toFloat()
                withContext(Dispatchers.Main){level((loud*9).coerceIn(0f,1f))}
                each(b,n)
                if(gate.done(loud,n/16f))break
            }
        }finally{runCatching{r.stop()};r.release()}
    }
    private suspend fun bySoda(ctx:Context,language:String,level:(Float)->Unit,partial:(String)->Unit):String?{
        val done=StringBuilder();var latest=""
        val main=Handler(Looper.getMainLooper())
        try{withContext(Dispatchers.IO){
            LocalSodaSdk(ctx){text,last->synchronized(done){
                latest=(done.toString()+" "+text.trim()).trim()
                if(last){done.clear();done.append(latest)}
                val now=latest;main.post{partial(now)}
            }}.use{sdk->
                sdk.prepare(language);sdk.start()
                record(level){b,n->val bytes=ByteArray(n*2);for(i in 0 until n){bytes[i*2]=b[i].toByte();bytes[i*2+1]=(b[i].toInt() shr 8).toByte()};sdk.push(bytes,bytes.size)}
                sdk.finish()
            }
        }}catch(e:CancellationException){throw e}catch(e:TutorError){throw e}
        catch(e:Exception){android.util.Log.w("SSAM","soda",e);throw TutorError("SODA를 시작하지 못했어요. 음성 설정에서 SenseVoice를 골라 주세요.")}
        catch(e:LinkageError){throw TutorError("이 폰에서는 SODA를 쓸 수 없어요. 음성 설정에서 SenseVoice를 골라 주세요.")}
        return synchronized(done){latest.ifBlank{null}}
    }
    private suspend fun bySense(ctx:Context,language:String,level:(Float)->Unit,partial:(String)->Unit):String?=coroutineScope{
        var pcm=FloatArray(16000*8);var size=0;var tried=0
        var early:Job?=null
        val warm=launch(Dispatchers.IO){lock.withLock{open(ctx,language)}}
        record(level){b,n->
            if(size+n>pcm.size)pcm=pcm.copyOf(pcm.size*2)
            for(i in 0 until n)pcm[size+i]=b[i]/32768f
            size+=n
            // 말하는 동안에도 1초마다 지금까지 들은 말을 보여 준다
            if(size-tried>16000&&early?.isActive!=true){
                tried=size;val now=pcm.copyOf(size)
                early=launch(Dispatchers.Default){val t=text(ctx,now,16000,language);if(t.isNotBlank())withContext(Dispatchers.Main){partial(t)}}
            }
        }
        early?.cancelAndJoin();warm.join()
        text(ctx,pcm.copyOf(size),16000,language).ifBlank{null}
    }
    private fun open(ctx:Context,language:String):OfflineRecognizer{
        val lang=if(language.startsWith("en"))"en" else "ko"
        recognizer?.let{if(spokenLanguage==lang)return it;it.release();recognizer=null}
        val p=Speech.sense
        return OfflineRecognizer(config=OfflineRecognizerConfig(modelConfig=OfflineModelConfig(senseVoice=OfflineSenseVoiceModelConfig(model=p.path(ctx,0),language=lang,useInverseTextNormalization=false),
            tokens=p.path(ctx,1),numThreads=Runtime.getRuntime().availableProcessors().coerceIn(2,4),provider="cpu",debug=false))).also{recognizer=it;spokenLanguage=lang}
    }
    suspend fun text(ctx:Context,samples:FloatArray,rate:Int,language:String):String=withContext(Dispatchers.IO){lock.withLock{
        if(samples.size<rate/4||samples.maxOf{abs(it)}<.004f)return@withLock ""
        val r=open(ctx,language);val s=r.createStream()
        try{s.acceptWaveform(samples,rate);r.decode(s);r.getResult(s).text.trim()}finally{s.release()}
    }}
    fun release(){CoroutineScope(Dispatchers.IO).launch{lock.withLock{recognizer?.release();recognizer=null}}}
}
// 소리 크기로 말의 시작과 끝을 가린다
class SpeechGate(private val quietAfter:Long,private val waitFor:Long=9000,private val longest:Long=40000){
    // 최근 1.6초에서 가장 조용했던 크기를 주변 소음으로 본다
    private val recent=ArrayDeque<Float>();private var time=0f;private var talk=0f;private var quiet=0f
    fun done(loud:Float,ms:Float):Boolean{
        time+=ms
        recent.addLast(loud);if(recent.size>50)recent.removeFirst()
        val on=loud>maxOf(recent.min()*2.6f,.009f)
        if(on){talk+=ms;quiet=0f} else quiet+=ms
        return if(talk>=220)quiet>=quietAfter||time>=longest else time>=waitFor
    }
}
