package com.hitel.ssam

// 책 위 대화의 소리. 음성을 쓸 수 없으면 읽는 데 걸릴 시간만큼 기다려 풍선으로만 진행한다
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.*
import android.speech.tts.*
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.coroutines.resume

class BookVoice(private val ctx:Context){
    private val ready=CompletableDeferred<Boolean>()
    private val tts=TextToSpeech(ctx){ready.complete(it==TextToSpeech.SUCCESS)}
    private var engine:SpeechRecognizer?=null
    private val waiting=java.util.concurrent.ConcurrentHashMap<String,CancellableContinuation<Unit>>()
    init{
        tts.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(id:String?){}
            override fun onDone(id:String?){id?.let{waiting.remove(it)}?.resume(Unit)}
            @Deprecated("Deprecated in Java") override fun onError(id:String?){id?.let{waiting.remove(it)}?.resume(Unit)}
            override fun onError(id:String?,code:Int){id?.let{waiting.remove(it)}?.resume(Unit)}
        })
    }
    init{SuperVoice.check(ctx)}
    fun ahead(text:String,who:String,rate:Float)=SuperVoice.ahead(ctx,text,who,rate)
    suspend fun say(text:String,who:String,rate:Float){
        if(SuperVoice.ready)try{SuperVoice.play(ctx,text.take(1500),who,rate);return}catch(e:CancellationException){throw e}catch(e:Exception){android.util.Log.w("SSAM","supertonic",e)}
        val words=speechText(text.take(1500))
        if(words.isBlank())return
        val silent=(words.length*70L/rate).toLong().coerceIn(900,9000)
        val place=if(hangul(words))Locale.KOREAN else Locale.US
        val able=withTimeoutOrNull(3000){ready.await()}==true&&tts.isLanguageAvailable(place)>=TextToSpeech.LANG_AVAILABLE
        if(!able){delay(silent);return}
        tts.language=place
        // 목소리가 둘 이상이면 친구에게 다른 목소리를 준다
        if(who=="친구"){
            val now=tts.voice
            runCatching{tts.voices}.getOrNull()?.filter{it.locale.language==place.language&&!it.isNetworkConnectionRequired&&it.name!=now?.name}?.minByOrNull{it.name}?.let{tts.voice=it}
        }
        tts.setPitch(if(who=="친구")1.3f else 1f);tts.setSpeechRate(rate)
        val id=uid()
        withTimeoutOrNull((words.length*450/rate).toLong()+8000){
            suspendCancellableCoroutine<Unit>{c->
                waiting[id]=c
                c.invokeOnCancellation{waiting.remove(id);runCatching{tts.stop()}}
                if(tts.speak(words,TextToSpeech.QUEUE_FLUSH,null,id)!=TextToSpeech.SUCCESS)waiting.remove(id)?.resume(Unit)
            }
        }
    }
    val canHear get()=SpeechRecognizer.isRecognitionAvailable(ctx)
    suspend fun hear(language:String,partial:(String)->Unit):String?=withContext(Dispatchers.Main){
        if(!canHear)return@withContext null
        suspendCancellableCoroutine{c->
            val e=SpeechRecognizer.createSpeechRecognizer(ctx)
            engine=e
            fun end(text:String?){if(c.isActive)c.resume(text);e.destroy();if(engine===e)engine=null}
            fun words(b:Bundle?)=b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            c.invokeOnCancellation{android.os.Handler(android.os.Looper.getMainLooper()).post{runCatching{e.cancel();e.destroy()};if(engine===e)engine=null}}
            e.setRecognitionListener(object:RecognitionListener{
                override fun onResults(b:Bundle?)=end(words(b))
                override fun onError(code:Int)=end(null)
                override fun onPartialResults(b:Bundle?){words(b)?.takeIf{it.isNotBlank()&&c.isActive}?.let(partial)}
                override fun onReadyForSpeech(b:Bundle?){}
                override fun onBeginningOfSpeech(){}
                override fun onRmsChanged(v:Float){}
                override fun onBufferReceived(d:ByteArray?){}
                override fun onEndOfSpeech(){}
                override fun onEvent(t:Int,b:Bundle?){}
            })
            e.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,language)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true))
        }
    }
    fun finish(){engine?.stopListening()}
    fun quiet(){SuperVoice.quiet();runCatching{tts.stop()}}
    fun release(){quiet();runCatching{tts.shutdown()};engine?.destroy();engine=null}
}
