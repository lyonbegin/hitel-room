package com.hitel.ssam

// 폰 안에서 도는 Supertonic 3 목소리. gallery-xr-supertonic의 엔진 구성을 옮겨 왔다
import android.content.Context
import android.media.*
import androidx.compose.runtime.*
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// 긴 말은 문장 단위로 나눠 앞부분부터 들려준다
fun speechPieces(text:String,limit:Int=140):List<String>{
    val out=mutableListOf<String>()
    val now=StringBuilder()
    for(part in text.split(Regex("(?<=[.?!。…])\\s+"))){
        var rest=part.trim()
        while(rest.length>limit){
            val cut=rest.lastIndexOfAny(charArrayOf(',',' '),limit).takeIf{it>limit/3}?:(limit-1)
            if(now.isNotEmpty()){out.add(now.toString());now.clear()}
            out.add(rest.take(cut+1).trim());rest=rest.drop(cut+1).trim()
        }
        if(now.isNotEmpty()&&now.length+rest.length+1>limit){out.add(now.toString());now.clear()}
        if(rest.isNotEmpty()){if(now.isNotEmpty())now.append(' ');now.append(rest)}
    }
    if(now.isNotEmpty())out.add(now.toString())
    return out.filter{p->p.any{it.isLetterOrDigit()}}
}
fun speechText(text:String)=text.replace(Regex("_{2,}|\\(\\s{2,}\\)"),if(hangul(text))" 빈칸 " else " blank ")
    .replace(Regex("[*#`~|<>▪■□◆※•]")," ").replace(Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}]"),"").replace(Regex("\\s+")," ").trim()
fun speechLanguage(text:String)=if(!hangul(text))"en" else if(text.any{it in 'a'..'z'||it in 'A'..'Z'})"na" else "ko"

object SuperVoice {
    val pack=Pack("supertonic-3-int8-20260511","https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2",
        "82fa96f91c4ef8abaae3a14a3f4153facf88bed821d1f7331cec2700f432c427",128774318L,
        listOf("duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin"))
    val ready get()=pack.ready
    // 0~5번은 높은 목소리, 6~9번은 낮은 목소리
    val names=List(6){"여성 ${it+1}"}+List(4){"남성 ${it+1}"}
    var teacher by mutableIntStateOf(0)
        private set
    var friend by mutableIntStateOf(6)
        private set
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val lock=Mutex()
    private var engine:OfflineTts?=null
    private val cache=object:LinkedHashMap<String,FloatArray>(8,.75f,true){override fun removeEldestEntry(e:MutableMap.MutableEntry<String,FloatArray>?)=size>6}
    private var early:Job?=null
    private fun prefs(ctx:Context)=ctx.getSharedPreferences("ssam_voice",0)
    fun check(ctx:Context){
        pack.check(ctx)
        teacher=prefs(ctx).getInt("teacher",0).coerceIn(0,9);friend=prefs(ctx).getInt("friend",6).coerceIn(0,9)
    }
    fun choose(ctx:Context,forFriend:Boolean,n:Int){
        if(forFriend)friend=n else teacher=n
        prefs(ctx).edit().putInt("teacher",teacher).putInt("friend",friend).apply()
    }
    fun delete(context:Context){
        val ctx=context.applicationContext
        scope.launch{pack.wipe(ctx);lock.withLock{withContext(Dispatchers.IO){engine?.release();engine=null;cache.clear()}}}
    }
    // JNI가 invoke(float[])를 이름으로 찾기 때문에 람다 대신 클래스를 쓴다
    @androidx.annotation.Keep private class Heard(private val body:(FloatArray)->Int):(FloatArray)->Int{override fun invoke(p1:FloatArray)=body(p1)}
    private fun load(ctx:Context):OfflineTts=engine?:run{
        fun at(n:Int)=pack.path(ctx,n)
        OfflineTts(config=OfflineTtsConfig(model=OfflineTtsModelConfig(supertonic=OfflineTtsSupertonicModelConfig(
            durationPredictor=at(0),textEncoder=at(1),vectorEstimator=at(2),vocoder=at(3),ttsJson=at(4),unicodeIndexer=at(5),voiceStyle=at(6)),
            numThreads=Runtime.getRuntime().availableProcessors().coerceIn(2,4),provider="cpu",debug=false))).also{engine=it}
    }
    suspend fun make(ctx:Context,text:String,sid:Int,speed:Float):Pair<FloatArray,Int> =withContext(Dispatchers.IO){lock.withLock{
        ensureActive()
        val tts=load(ctx)
        val key="$sid|$speed|$text"
        val samples=cache[key]?:run{
            val job=coroutineContext[Job]
            val out=tts.generateWithConfigAndCallback(text,GenerationConfig(sid=sid,speed=speed,numSteps=6,extra=mapOf("lang" to speechLanguage(text))),Heard{if(job?.isActive!=false)1 else 0})
            ensureActive()
            check(out.samples.isNotEmpty())
            out.samples.also{cache[key]=it}
        }
        samples to tts.sampleRate()
    }}
    private fun sid(who:String)=if(who=="친구")friend else teacher
    // 다음 말을 미리 만들어 말 사이가 비지 않게 한다
    fun ahead(ctx:Context,text:String,who:String,speed:Float){
        if(!ready)return
        early?.cancel()
        early=scope.launch{runCatching{speechPieces(speechText(text)).firstOrNull()?.let{make(ctx,it,sid(who),speed)}}}
    }
    fun quiet(){early?.cancel()}
    suspend fun play(ctx:Context,text:String,who:String,speed:Float){
        val parts=speechPieces(speechText(text))
        if(parts.isEmpty())return
        val sid=sid(who)
        coroutineScope{
            var next:Deferred<Pair<FloatArray,Int>>?=async{make(ctx,parts[0],sid,speed)}
            var track:AudioTrack?=null
            var written=0L
            try{
                for(i in parts.indices){
                    val (samples,rate)=next!!.await()
                    next=parts.getOrNull(i+1)?.let{p->async{make(ctx,p,sid,speed)}}
                    val t=track?:open(rate).also{track=it;it.play()}
                    withContext(Dispatchers.IO){
                        var at=0
                        while(at<samples.size){
                            ensureActive()
                            val n=t.write(samples,at,minOf(4096,samples.size-at),AudioTrack.WRITE_BLOCKING)
                            if(n<=0)throw IllegalStateException("audio $n")
                            at+=n;written+=n
                        }
                    }
                }
                // 짧은 말도 재생이 시작되도록 끝에 조용한 구간을 붙인다
                track?.let{t->
                    withContext(Dispatchers.IO){val hush=FloatArray(t.bufferSizeInFrames);t.write(hush,0,hush.size,AudioTrack.WRITE_BLOCKING)}
                    withTimeoutOrNull((t.bufferSizeInFrames*1000L/t.sampleRate)*3+1500){while(t.playbackHeadPosition.toLong().and(0xffffffffL)<written)delay(20)}
                }
            }finally{next?.cancel();track?.let{runCatching{it.pause();it.flush()};it.release()}}
        }
    }
    private fun open(rate:Int):AudioTrack{
        val least=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_FLOAT)
        return AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(maxOf(least,rate/4*4)).build()
    }
}
