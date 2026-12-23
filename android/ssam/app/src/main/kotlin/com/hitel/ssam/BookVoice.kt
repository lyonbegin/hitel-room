package com.hitel.ssam

// 책 위 대화의 소리. 음성을 쓸 수 없으면 읽는 데 걸릴 시간만큼 기다려 풍선으로만 진행한다
import android.content.Context
import android.speech.tts.*
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.coroutines.resume

class BookVoice(private val ctx:Context){
    private val ready=CompletableDeferred<Boolean>()
    private val tts=TextToSpeech(ctx){ready.complete(it==TextToSpeech.SUCCESS)}
    private val waiting=java.util.concurrent.ConcurrentHashMap<String,CancellableContinuation<Unit>>()
    init{
        tts.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(id:String?){}
            override fun onDone(id:String?){id?.let{waiting.remove(it)}?.resume(Unit)}
            @Deprecated("Deprecated in Java") override fun onError(id:String?){id?.let{waiting.remove(it)}?.resume(Unit)}
            override fun onError(id:String?,code:Int){id?.let{waiting.remove(it)}?.resume(Unit)}
        })
    }
    init{Speech.check(ctx)}
    fun ahead(text:String,who:String,rate:Float){if(Speech.mouth==Tts.SUPER)SuperVoice.ahead(ctx,text,who,rate)}
    suspend fun say(text:String,who:String,rate:Float){
        val words=speechText(text.take(1500))
        val mouth=Speech.mouth
        // 고른 목소리로만 읽는다. 준비가 안 됐으면 풍선만 보여 주고 읽는 시간만큼 기다린다
        if(mouth==Tts.SUPER)try{SuperVoice.play(ctx,text.take(1500),who,rate);return}catch(e:CancellationException){throw e}catch(e:Exception){android.util.Log.w("SSAM","supertonic",e);Speech.problem="Supertonic 소리를 만들지 못했어요. 음성 설정을 확인해 주세요."}
        if(words.isBlank())return
        val silent=(words.length*70L/rate).toLong().coerceIn(900,9000)
        val place=if(hangul(words))Locale.KOREAN else Locale.US
        if(mouth!=Tts.PHONE){delay(silent);return}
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
    suspend fun hear(language:String,partial:(String)->Unit)=Ears.hear(ctx,language,partial=partial)
    fun finish()=Ears.finish()
    fun quiet(){SuperVoice.quiet();runCatching{tts.stop()}}
    fun release(){quiet();runCatching{tts.shutdown()}}
}
