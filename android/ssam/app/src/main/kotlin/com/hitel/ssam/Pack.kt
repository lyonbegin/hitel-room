package com.hitel.ssam

// 음성 모델 묶음 하나: 내려받거나 폰에 있는 파일을 불러오고, 원본과 같은지 확인한 뒤 푼다
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class Pack(private val folder:String,private val source:String,private val sha:String,val size:Long,val files:List<String>){
    var ready by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(-1f)
        private set
    var problem by mutableStateOf("")
        private set
    val archive get()=source.substringAfterLast('/')
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var job:Job?=null
    fun root(ctx:Context)=File(ctx.filesDir,folder)
    fun path(ctx:Context,n:Int):String=File(root(ctx),files[n]).absolutePath
    fun check(ctx:Context){ready=runCatching{File(root(ctx),".verified").readText()==sha&&files.all{File(root(ctx),it).length()>0}}.getOrDefault(false)}
    fun fetch(context:Context)=begin(context){
        val c=URL(source).openConnection() as HttpURLConnection
        c.connectTimeout=20000;c.readTimeout=30000
        if(c.responseCode!=200){c.disconnect();throw IOException("http")}
        c.inputStream
    }
    fun load(context:Context,uri:Uri)=begin(context){context.applicationContext.contentResolver.openInputStream(uri)?:throw IOException("open")}
    fun cancel(){job?.cancel()}
    suspend fun wipe(ctx:Context){ready=false;withContext(Dispatchers.IO){root(ctx).deleteRecursively()}}
    private fun begin(context:Context,open:()->InputStream){
        if(job?.isActive==true)return
        val ctx=context.applicationContext
        problem="";progress=0f
        job=scope.launch{
            try{install(ctx,open);check(ctx)}
            catch(e:CancellationException){throw e}
            catch(e:Exception){problem=if(e is TutorError)e.message.orEmpty() else "파일을 받지 못했어요. 연결을 확인하고 다시 시도해 주세요."}
            finally{progress=-1f}
        }
    }
    private suspend fun install(ctx:Context,open:()->InputStream)=withContext(Dispatchers.IO){
        val target=root(ctx)
        val staging=File(target.parentFile,target.name+".staging")
        val part=File(target.parentFile,target.name+".part")
        staging.deleteRecursively();part.delete()
        try{
            if(target.parentFile!!.usableSpace<size*3)throw TutorError("저장 공간이 부족해요. ${size*3/1_000_000}MB 이상 비워 주세요.")
            staging.mkdirs()
            val digest=MessageDigest.getInstance("SHA-256")
            var count=0L
            open().use{input->part.outputStream().use{out->
                val buf=ByteArray(65536);var told=0L
                while(true){
                    ensureActive()
                    val n=input.read(buf)
                    if(n<0)break
                    count+=n
                    if(count>size)throw TutorError("다른 파일이에요. $archive 파일을 골라 주세요.")
                    digest.update(buf,0,n);out.write(buf,0,n)
                    if(count-told>1_000_000){told=count;val p=count/size.toFloat()*.9f;withContext(Dispatchers.Main){progress=p}}
                }
            }}
            if(count!=size||digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)}!=sha)throw TutorError("파일이 원본과 달라요. $archive 파일인지 확인해 주세요.")
            TarArchiveInputStream(BZip2CompressorInputStream(part.inputStream().buffered())).use{tar->
                var done=0
                while(true){
                    ensureActive()
                    val e=tar.nextEntry?:break
                    val name=e.name.substringAfterLast('/')
                    // 아는 이름만 한 폴더에 푼다
                    if(!e.isFile||e.isSymbolicLink||e.isLink||name !in files&&name!="LICENSE")continue
                    File(staging,name).outputStream().use{tar.copyTo(it)}
                    val p=.9f+.1f*(++done)/(files.size+1)
                    withContext(Dispatchers.Main){progress=p}
                }
            }
            if(files.any{File(staging,it).length()==0L})throw TutorError("모델 파일이 빠져 있어요.")
            File(staging,".verified").writeText(sha)
            target.deleteRecursively()
            if(!staging.renameTo(target))throw IOException("rename")
        }finally{part.delete();staging.deleteRecursively()}
    }
}
