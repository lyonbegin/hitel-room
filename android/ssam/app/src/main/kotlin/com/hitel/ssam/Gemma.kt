package com.hitel.ssam

// 폰 안에서 도는 Gemma: AI Edge Gallery처럼 두 모델을 나란히 보여 주고, 받은 것을 골라 쓴다. 글과 그림은 밖으로 나가지 않는다
import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.*
import com.google.ai.edge.litertlm.*
import kotlinx.coroutines.*
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil

/** 주소와 판은 Google AI Edge Gallery 1.0.23의 목록을 따른다 */
data class GemmaOffer(val id:String,val title:String,val repo:String,val file:String,val commit:String,val bytes:Long,val ram:Int,val sha:String,val tag:String,val detail:String){
    val url get()="https://huggingface.co/$repo/resolve/$commit/$file?download=true"
    val size get()="%.1fGB".format(bytes/1e9)
}
object Gemma {
    val offers=listOf(
        GemmaOffer("e2b","Gemma 4 E2B","litert-community/gemma-4-E2B-it-litert-lm","gemma-4-E2B-it.litertlm","6e5c4f1e395deb959c494953478fa5cec4b8008f",2_588_147_712,8,
            "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c","가볍고 빠름","대부분의 폰에 알맞아요. 메모리 8GB 이상을 권해요."),
        GemmaOffer("e4b","Gemma 4 E4B","litert-community/gemma-4-E4B-it-litert-lm","gemma-4-E4B-it.litertlm","28299f30ee4d43294517a4ac93abd6163412f07f",3_659_530_240,12,
            "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0","더 정확함","해설이 더 매끄럽지만 시간이 두 배쯤 걸려요. 메모리 12GB 이상을 권해요."))
    val ready=mutableStateMapOf<String,Boolean>()
    /** 내려받는 정도(0~1). 받고 있지 않으면 없다 */
    val progress=mutableStateMapOf<String,Float>()
    val problem=mutableStateMapOf<String,String>()
    var chosen by mutableStateOf("")
        private set
    var cpuOnly by mutableStateOf(false)
        private set
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val jobs=mutableMapOf<String,Job>()
    /** LiteRT-LM은 64비트 폰에서만 돈다 */
    val fits get()=Build.SUPPORTED_64_BIT_ABIS.isNotEmpty()
    val downloading get()=progress.isNotEmpty()
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_gemma",0)
    private fun root(c:Context)=File(c.noBackupFilesDir,"gemma").apply{mkdirs()}
    fun file(c:Context,o:GemmaOffer)=File(root(c),o.file)
    private fun part(c:Context,o:GemmaOffer)=File(root(c),o.file+".part")
    fun check(c:Context){
        for(o in offers)ready[o.id]=file(c,o).length()==o.bytes
        cpuOnly=prefs(c).getBoolean("cpu",false)
        val kept=prefs(c).getString("chosen","").orEmpty()
        chosen=kept.takeIf{ready[it]==true}?:offers.find{ready[it.id]==true}?.id.orEmpty()
    }
    fun now()=offers.find{it.id==chosen&&ready[it.id]==true}
    fun choose(c:Context,id:String){if(ready[id]!=true)return;chosen=id;prefs(c).edit().putString("chosen",id).apply()}
    fun useCpu(c:Context,on:Boolean){cpuOnly=on;prefs(c).edit().putBoolean("cpu",on).putBoolean("gpuFailed",false).putBoolean("gpuGood",false).putInt("fell",0).apply();GemmaEngine.close()}
    fun held(c:Context,o:GemmaOffer)=part(c,o).length()/o.bytes.toFloat()
    /** 폰에 표시된 메모리(GB). 시스템은 조금 적게 알려 준다 */
    fun memory(c:Context)=ActivityManager.MemoryInfo().let{c.getSystemService(ActivityManager::class.java).getMemoryInfo(it);ceil(it.totalMem/1073741824.0).toInt()}
    fun metered(c:Context)=c.getSystemService(android.net.ConnectivityManager::class.java).isActiveNetworkMetered

    fun fetch(context:Context,o:GemmaOffer)=begin(context,o){c->
        // 끊긴 곳부터 이어 받는다
        val dest=part(c,o)
        if(dest.length()>o.bytes)dest.delete()
        var tries=0
        while(dest.length()<o.bytes){
            val from=dest.length()
            try{
                val link=URL(o.url).openConnection() as HttpURLConnection
                try{
                    link.connectTimeout=20000;link.readTimeout=30000
                    if(from>0)link.setRequestProperty("Range","bytes=$from-")
                    val code=link.responseCode
                    if(code!=200&&code!=206)throw TutorError(if(code==404)"모델 주소가 바뀌었어요. 앱을 새로 받아 주세요." else "모델 서버가 답하지 않아요 ($code). 잠시 후 다시 눌러 주세요.")
                    link.inputStream.use{copy(it,dest,code==206,o)}
                }finally{link.disconnect()}
                tries=0
            }catch(e:IOException){if(++tries>5)throw TutorError("연결이 끊겼어요. 다시 누르면 받던 곳부터 이어 받아요.");delay(3000L*tries)}
        }
    }
    fun load(context:Context,o:GemmaOffer,uri:Uri)=begin(context,o){c->
        val dest=part(c,o);dest.delete()
        (c.contentResolver.openInputStream(uri)?:throw TutorError("파일을 열지 못했어요.")).use{copy(it,dest,false,o)}
    }
    fun cancel(id:String){jobs[id]?.cancel()}
    fun delete(c:Context,o:GemmaOffer){
        GemmaEngine.close()
        scope.launch{withContext(Dispatchers.IO){file(c,o).delete();part(c,o).delete();File(c.cacheDir,"gemma").deleteRecursively()};check(c)}
    }
    private suspend fun copy(input:InputStream,dest:File,more:Boolean,o:GemmaOffer){
        FileOutputStream(dest,more).use{out->
            val buf=ByteArray(1 shl 18);var count=if(more)dest.length() else 0L;var told=count
            while(true){
                currentCoroutineContext().ensureActive()
                val n=input.read(buf);if(n<0)break
                count+=n;if(count>o.bytes)throw TutorError("다른 파일이에요. ${o.file} 파일을 골라 주세요.")
                out.write(buf,0,n)
                if(count-told>8_000_000){told=count;val p=count/o.bytes.toFloat()*.97f;withContext(Dispatchers.Main){progress[o.id]=p}}
            }
        }
    }
    private fun begin(context:Context,o:GemmaOffer,get:suspend (Context)->Unit){
        if(jobs[o.id]?.isActive==true)return
        val c=context.applicationContext
        problem.remove(o.id);progress[o.id]=held(c,o)
        jobs[o.id]=scope.launch{
            try{
                withContext(Dispatchers.IO){
                    val need=o.bytes-part(c,o).length()+500_000_000
                    if(root(c).usableSpace<need)throw TutorError("저장 공간이 부족해요. ${"%.1f".format((need-root(c).usableSpace)/1e9)}GB를 더 비워 주세요.")
                    get(c)
                    val done=part(c,o)
                    if(done.length()!=o.bytes)throw TutorError("파일 크기가 달라요. ${o.file} 파일인지 확인해 주세요.")
                    val sha=MessageDigest.getInstance("SHA-256")
                    done.inputStream().use{s->val b=ByteArray(1 shl 20);while(true){ensureActive();val n=s.read(b);if(n<0)break;sha.update(b,0,n)}}
                    if(sha.digest().joinToString(""){"%02x".format(it)}!=o.sha){done.delete();throw TutorError("파일이 원본과 달라서 지웠어요. 다시 받아 주세요.")}
                    file(c,o).delete()
                    if(!done.renameTo(file(c,o)))throw IOException("rename")
                }
                val first=now()==null
                ready[o.id]=true;if(first)choose(c,o.id)
                Remake.wake(c)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){problem[o.id]=if(e is TutorError)e.message.orEmpty() else "모델을 저장하지 못했어요. 저장 공간을 확인해 주세요."}
            finally{progress.remove(o.id)}
        }
        RemakeService.start(c)
    }

    // 그래픽 칩에서 앱이 꺼진 적이 있으면 다음부터는 CPU로 돈다. 답을 낸 적이 있는 폰이면 사람이 앱을 닫은 것일 수 있어서, 답 없이 세 번 잇달아 꺼져야 바꾼다
    internal fun gpuAllowed(c:Context):Boolean{
        val p=prefs(c);val good=p.getBoolean("gpuGood",false)
        if(p.getBoolean("trying",false)){val fell=p.getInt("fell",0)+1;p.edit().putBoolean("trying",false).putInt("fell",fell).putBoolean("gpuFailed",!good||fell>=3).commit()}
        // 예전 판이 잘 되던 폰을 CPU로 잘못 바꿔 둔 것은 한 번 되돌린다
        else if(good&&p.getBoolean("gpuFailed",false)&&p.getInt("fell",0)==0)p.edit().putBoolean("gpuFailed",false).putInt("fell",2).commit()
        return !cpuOnly&&!p.getBoolean("gpuFailed",false)
    }
    internal fun trying(c:Context,on:Boolean){prefs(c).edit().putBoolean("trying",on).commit()}
    /** 이 폰의 그래픽 칩이 답을 끝까지 낸 적이 있는지 */
    internal fun gpuGood(c:Context)=prefs(c).getBoolean("gpuGood",false)
    internal fun gpuWorked(c:Context){val p=prefs(c);if(!gpuGood(c)||p.getBoolean("trying",false))p.edit().putBoolean("gpuGood",true).putBoolean("trying",false).putInt("fell",0).commit()}
    internal fun gpuFailed(c:Context){prefs(c).edit().putBoolean("gpuFailed",true).putBoolean("trying",false).putInt("fell",3).commit()}
}

data class GemmaAsk(val system:String,val text:String,val image:ByteArray?=null,val think:Int=0,val limit:Int=1800,val heat:Double=.6,val seed:Int=1)
class GemmaDown(message:String):Exception(message)
object GemmaEngine {
    private val worker=Executors.newSingleThreadExecutor{Thread(null,it,"gemma",16L shl 20)}
    private var engine:Engine?=null
    private var loaded=""
    private var sees=false
    /** 사진을 읽는 부분을 열지 못하는 폰 */
    private var blind=""
    /** 모델을 여는 중. 10초 넘게 걸려서 화면에 알린다 */
    var opening by mutableStateOf(false)
        private set
    @Volatile var gpu=false
        private set
    private val gate=Any()
    private var active:Conversation?=null
    /** 시험에서 모델 대신 답하는 자리 */
    @Volatile var stand:((GemmaAsk)->String)?=null

    suspend fun ask(context:Context,q:GemmaAsk):String{
        stand?.let{s->return withContext(Dispatchers.IO){s(q)}}
        val c=context.applicationContext
        val o=Gemma.now()?:throw GemmaDown("먼저 Gemma 모델을 받아 주세요.")
        return suspendCancellableCoroutine{k->
            k.invokeOnCancellation{synchronized(gate){runCatching{active?.cancelProcess()}}}
            worker.execute{
                if(!k.isActive)return@execute
                try{val s=run(c,o,q,k::isActive);if(k.isActive)k.resumeWith(Result.success(s))}
                catch(e:Throwable){if(k.isActive)k.resumeWithException(when(e){is GemmaDown->e;is OutOfMemoryError->GemmaDown("메모리가 부족해요. 다른 앱을 닫거나 E2B를 골라 주세요.");else->{android.util.Log.w("SSAM","gemma",e);TutorError("Gemma가 답을 마치지 못했어요.")}})}
            }
        }
    }
    fun close(){worker.execute(::drop)}
    private fun log(what:String,from:Long,more:String=""){android.util.Log.i("SSAM","gemma $what ${(System.nanoTime()-from)/1_000_000}ms ${if(gpu)"gpu" else "cpu"} $more")}
    private fun drop(){if(engine==null)return;val t=System.nanoTime();runCatching{engine?.close()};engine=null;loaded="";log("close",t)}
    private fun open(c:Context,o:GemmaOffer,onGpu:Boolean,look:Boolean){
        val cache=File(c.cacheDir,"gemma").apply{mkdirs()}
        Engine.setNativeMinLogSeverity(LogSeverity.ERROR)
        fun make(eyes:Boolean)=Engine(EngineConfig(Gemma.file(c,o).absolutePath,if(onGpu)Backend.GPU() else Backend.CPU(),
            visionBackend=if(!eyes)null else if(onGpu)Backend.GPU() else Backend.CPU(),maxNumTokens=8192,cacheDir=cache.absolutePath))
        val t=System.nanoTime()
        // 마을은 글만 쓰므로 사진을 읽는 부분은 사진이 올 때 연다
        var e=make(look)
        try{e.initialize();sees=look}catch(first:Exception){
            // 사진을 읽는 부분만 안 되는 폰에서는 글자만으로 한다
            runCatching{e.close()};if(!look)throw first
            e=make(false)
            try{e.initialize();sees=false;blind=o.id}catch(x:Exception){runCatching{e.close()};throw x}
        }
        engine=e;loaded=o.id;gpu=onGpu;log("open",t,"eyes=$sees")
    }
    private fun run(c:Context,o:GemmaOffer,q:GemmaAsk,on:()->Boolean):String=try{once(c,o,q,on)}catch(e:Exception){
        if(!gpu||!on()||e is GemmaDown)throw e
        // 열리기는 하는데 답을 못 내는 그래픽 칩은 CPU로 바꾸고, 잘 되던 폰이면 다시 열어 한 번 더 한다
        android.util.Log.w("SSAM","gemma gpu answer",e)
        if(!Gemma.gpuGood(c))Gemma.gpuFailed(c)
        // 멈춘 그래픽 엔진은 닫는 데 10분 넘게 걸리기도 해서, 20초만 기다리고 나머지는 뒤에서 닫는다
        val stuck=engine;engine=null;loaded=""
        Thread{runCatching{stuck?.close()}}.apply{isDaemon=true;start();join(20_000)}
        once(c,o,q,on)
    }
    private fun once(c:Context,o:GemmaOffer,q:GemmaAsk,on:()->Boolean):String{
        val look=q.image!=null&&blind!=o.id
        if(loaded!=o.id||look&&!sees)try{
            opening=true;drop()
            if(Gemma.gpuAllowed(c)){
                Gemma.trying(c,true)
                try{open(c,o,true,look)}catch(e:Exception){android.util.Log.w("SSAM","gemma gpu",e);Gemma.gpuFailed(c)}
            }
            if(engine==null)try{open(c,o,false,look)}catch(e:Exception){android.util.Log.w("SSAM","gemma cpu",e);throw GemmaDown("이 폰에서 ${o.title}를 열지 못했어요. 메모리가 부족하면 다른 앱을 닫거나 E2B를 골라 주세요.")}
        }finally{opening=false}
        if(!on())return ""
        val talk=engine!!.createConversation(ConversationConfig(systemInstruction=Contents.of(q.system),
            samplerConfig=SamplerConfig(topK=40,topP=.92,temperature=q.heat,seed=q.seed),maxOutputToken=q.limit,thinkingConfig=ThinkingConfig(q.think>0,q.think)))
        try{
            synchronized(gate){active=talk}
            if(!on())return ""
            val parts=buildList<Content>{if(q.image!=null&&sees)add(Content.ImageBytes(q.image));add(Content.Text(q.text))}
            val t=System.nanoTime()
            val back=talk.sendMessage(Contents.of(parts))
            log("answer",t,"image=${q.image!=null} think=${q.think} tokens=${runCatching{talk.getTokenCount()}.getOrDefault(-1)}")
            if(gpu)Gemma.gpuWorked(c)
            return back.contents.contents.filterIsInstance<Content.Text>().joinToString(""){it.text}.trim()
        }catch(e:Exception){if(gpu)Gemma.trying(c,false);throw e}
        finally{synchronized(gate){active=null;runCatching{talk.close()}}}
    }
}
