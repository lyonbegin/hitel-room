package com.hitel.ssam

// 폰 안에서 도는 Supertonic 3 목소리. gallery-xr-supertonic의 엔진 구성을 옮겨 왔다
import android.content.Context
import android.media.*
import androidx.compose.runtime.*
import com.k2fsa.sherpa.onnx.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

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
    private const val SOURCE="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
    private const val SHA="82fa96f91c4ef8abaae3a14a3f4153facf88bed821d1f7331cec2700f432c427"
    const val SIZE=128774318L
    private val files=listOf("duration_predictor.int8.onnx","text_encoder.int8.onnx","vector_estimator.int8.onnx","vocoder.int8.onnx","tts.json","unicode_indexer.bin","voice.bin")
    // 0~5번은 높은 목소리, 6~9번은 낮은 목소리
    val names=List(6){"여성 ${it+1}"}+List(4){"남성 ${it+1}"}
    var ready by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(-1f)
        private set
    var problem by mutableStateOf("")
        private set
    var teacher by mutableIntStateOf(0)
        private set
    var friend by mutableIntStateOf(6)
        private set
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val lock=Mutex()
    private var engine:OfflineTts?=null
    private val cache=object:LinkedHashMap<String,FloatArray>(8,.75f,true){override fun removeEldestEntry(e:MutableMap.MutableEntry<String,FloatArray>?)=size>6}
    private var fetching:Job?=null
    private var early:Job?=null
    private fun root(ctx:Context)=File(ctx.filesDir,"supertonic-3-int8-20260511")
    private fun prefs(ctx:Context)=ctx.getSharedPreferences("ssam_voice",0)
    fun check(ctx:Context){
        val dir=root(ctx)
        ready=runCatching{File(dir,".verified").readText()==SHA&&files.all{File(dir,it).length()>0}}.getOrDefault(false)
        teacher=prefs(ctx).getInt("teacher",0).coerceIn(0,9);friend=prefs(ctx).getInt("friend",6).coerceIn(0,9)
    }
    fun choose(ctx:Context,forFriend:Boolean,n:Int){
        if(forFriend)friend=n else teacher=n
        prefs(ctx).edit().putInt("teacher",teacher).putInt("friend",friend).apply()
    }
    fun fetch(context:Context){
        if(fetching?.isActive==true||ready)return
        val ctx=context.applicationContext
        problem="";progress=0f
        fetching=scope.launch{
            try{install(ctx){progress=it};check(ctx)}
            catch(e:CancellationException){throw e}
            catch(e:Exception){problem=if(e is TutorError)e.message.orEmpty() else "목소리를 받지 못했어요. 연결을 확인하고 다시 시도해 주세요."}
            finally{progress=-1f}
        }
    }
    fun cancelFetch(){fetching?.cancel()}
    fun delete(context:Context){
        val ctx=context.applicationContext
        ready=false
        scope.launch{lock.withLock{withContext(Dispatchers.IO){engine?.release();engine=null;cache.clear();root(ctx).deleteRecursively()}}}
    }
    private suspend fun install(ctx:Context,report:(Float)->Unit)=withContext(Dispatchers.IO){
        val target=root(ctx)
        val staging=File(target.parentFile,target.name+".staging")
        val archive=File(target.parentFile,target.name+".part")
        staging.deleteRecursively();archive.delete()
        try{
            if(target.parentFile!!.usableSpace<SIZE*3)throw TutorError("저장 공간이 부족해요. 400MB 이상 비워 주세요.")
            check(staging.mkdirs())
            val c=URL(SOURCE).openConnection() as HttpURLConnection
            c.connectTimeout=20000;c.readTimeout=30000
            val digest=MessageDigest.getInstance("SHA-256")
            var count=0L
            try{
                check(c.responseCode==200)
                c.inputStream.use{input->archive.outputStream().use{out->
                    val buf=ByteArray(65536);var told=0L
                    while(true){
                        ensureActive()
                        val n=input.read(buf)
                        if(n<0)break
                        count+=n;check(count<=SIZE)
                        digest.update(buf,0,n);out.write(buf,0,n)
                        if(count-told>1_000_000){told=count;val p=count/SIZE.toFloat()*.9f;withContext(Dispatchers.Main){report(p)}}
                    }
                }}
            }finally{c.disconnect()}
            check(count==SIZE&&digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}==SHA)
            TarArchiveInputStream(BZip2CompressorInputStream(archive.inputStream().buffered())).use{tar->
                var done=0
                while(true){
                    ensureActive()
                    val e=tar.nextEntry?:break
                    val name=e.name.substringAfterLast('/')
                    if(name !in files&&name!="LICENSE")continue
                    check(e.isFile&&!e.isSymbolicLink&&!e.isLink)
                    File(staging,name).outputStream().use{tar.copyTo(it)}
                    val p=.9f+.1f*(++done)/(files.size+1)
                    withContext(Dispatchers.Main){report(p)}
                }
            }
            check(files.all{File(staging,it).length()>0})
            File(staging,".verified").writeText(SHA)
            target.deleteRecursively();check(staging.renameTo(target))
        }finally{archive.delete();staging.deleteRecursively()}
    }
    // JNI가 invoke(float[])를 이름으로 찾기 때문에 람다 대신 클래스를 쓴다
    @androidx.annotation.Keep private class Heard(private val body:(FloatArray)->Int):(FloatArray)->Int{override fun invoke(p1:FloatArray)=body(p1)}
    private fun load(ctx:Context):OfflineTts=engine?:run{
        val dir=root(ctx)
        fun at(n:Int)=File(dir,files[n]).absolutePath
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
