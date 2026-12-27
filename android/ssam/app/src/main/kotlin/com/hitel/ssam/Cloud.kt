package com.hitel.ssam

// 관리 서버와 잇는 곳: 계정, 앱 설정, 기본 AI 키, 문의, 오류. 앱에는 서버 열쇠를 넣지 않고 로그인한 계정의 토큰만 쓴다
import android.content.Context
import android.os.Build
import androidx.compose.runtime.*
import com.google.gson.*
import kotlinx.coroutines.*
import java.io.*
import java.net.HttpURLConnection
import java.net.URL

data class CloudUser(val id:String="",val login:String="",val name:String="")
data class NewVersion(val code:Int=0,val name:String="",val url:String="",val note:String="",val required:Boolean=false)
data class CloudNotice(val id:Int=0,val title:String="",val body:String="",val created_at:String="")
data class CloudInfo(val closed:Boolean=false,val closed_note:String="",val flags:Map<String,Boolean> = emptyMap(),val providers:Map<String,Boolean> = emptyMap(),val notices:List<CloudNotice> = emptyList(),val update:NewVersion?=null)
data class Ticket(val id:Int=0,val body:String="",val reply:String="",val status:String="",val created_at:String="")
/** 서버가 안 된다고 한 것. 인터넷이 끊긴 것은 IOException이다 */
class CloudError(val code:Int,message:String):Exception(message)

object Cloud {
    /** 시험에서는 빈 값(끊긴 상태)이나 시험용 서버로 바꾼다 */
    @Volatile var base="https://ssam-server-production.up.railway.app"
    private lateinit var app:Context
    private var ready=false
    @Volatile private var token=""
    private var device=""
    private var appName="";private var appCode=0L
    var person by mutableStateOf<CloudUser?>(null)
        private set
    /** 로그인이 풀렸지만 이 폰의 기록은 그 계정의 것인 상태 */
    var expired by mutableStateOf(false)
        private set
    var info by mutableStateOf(CloudInfo())
        private set
    val signedIn get()=person!=null&&!expired
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    private fun prefs()=app.getSharedPreferences("ssam_account",0)

    fun init(c:Context){
        if(ready)return
        ready=true;app=c.applicationContext
        val pack=app.packageManager.getPackageInfo(app.packageName,0)
        appName=pack.versionName.orEmpty()
        appCode=if(Build.VERSION.SDK_INT>=28)pack.longVersionCode else @Suppress("DEPRECATION") pack.versionCode.toLong()
        device=prefs().getString("device",null)?:uid().also{prefs().edit().putString("device",it).commit()}
        person=runCatching{json.fromJson(prefs().getString("person",null),CloudUser::class.java)}.getOrNull()
        token=DeviceKey.load(app,"account")
        expired=person!=null&&token.isEmpty()
        info=runCatching{json.fromJson(prefs().getString("info",null),CloudInfo::class.java)}.getOrNull()?:CloudInfo()
        watchCrash()
    }
    /** 관리 화면에서 끈 기능인지. 한 번도 못 받았으면 모두 켜진 것으로 본다 */
    fun on(flag:String)=info.flags[flag]!=false
    fun offers(k:AiKind)=info.providers[k.id]!=false

    fun call(method:String,path:String,body:Any?=null,tag:String=""):Triple<Int,String,String>{
        if(base.isEmpty())throw IOException("offline")
        val sent=token
        val c=URL(base+path).openConnection() as HttpURLConnection
        try{
            c.requestMethod=method;c.connectTimeout=10000;c.readTimeout=if(path=="/v1/lesson-ai"||path=="/v1/village")210000 else 30000;c.instanceFollowRedirects=false
            c.setRequestProperty("x-ssam-device",device);c.setRequestProperty("x-ssam-app",appCode.toString())
            if(sent.isNotEmpty())c.setRequestProperty("Authorization","Bearer $sent")
            if(tag.isNotEmpty())c.setRequestProperty("If-None-Match",tag)
            if(body!=null){
                val data=json.toJson(body).toByteArray()
                c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(data.size);c.outputStream.use{it.write(data)}
            }
            val code=c.responseCode
            val text=(if(code<400)c.inputStream else c.errorStream)?.use{it.readBytes().decodeToString()}.orEmpty()
            if(code==401&&sent.isNotEmpty()&&sent==token||code==403&&"\"blocked\"" in text){DeviceKey.clear(app,"account");token="";if(person!=null)expired=true}
            return Triple(code,text,c.getHeaderField("ETag").orEmpty())
        }finally{c.disconnect()}
    }
    fun ask(method:String,path:String,body:Any?=null):JsonObject{
        val (code,text)=call(method,path,body)
        val o=runCatching{JsonParser.parseString(text).asJsonObject}.getOrNull()
        if(code !in 200..299||o==null)throw CloudError(code,o?.get("error")?.takeIf{it.isJsonPrimitive}?.asString?:"서버가 답하지 않아요 ($code). 잠시 후 다시 시도해 주세요.")
        return o
    }

    /** 앱을 열 때 버전, 공지, 켜고 끈 기능을 받는다. 못 받으면 지난번 것을 쓴다 */
    suspend fun refresh(){
        val o=withContext(Dispatchers.IO){runCatching{sendCrash();ask("GET","/v1/app")}.getOrNull()}?:return
        runCatching{json.fromJson(o,CloudInfo::class.java)}.getOrNull()?.let{info=it;prefs().edit().putString("info",json.toJson(it)).apply()}
    }
    /** 가입하거나 로그인해서 계정과 토큰을 받는다. 폰의 기록을 바꾸는 일은 People이 한다 */
    fun enter(join:Boolean,login:String,password:String,name:String):Pair<CloudUser,String>{
        val o=ask("POST",if(join)"/v1/signup" else "/v1/login",mapOf("login" to login.trim(),"password" to password,"name" to name.trim(),"model" to Build.MANUFACTURER+" "+Build.MODEL,"android" to Build.VERSION.RELEASE,"app" to appName))
        return json.fromJson(o.get("account"),CloudUser::class.java) to o.get("token").asString
    }
    fun settle(p:CloudUser,key:String){
        DeviceKey.save(app,key,"account");token=key
        prefs().edit().putString("person",json.toJson(p)).commit();person=p;expired=false;baseKey=null
    }
    fun leave(){
        DeviceKey.clear(app,"account");token="";baseKey=null
        prefs().edit().remove("person").commit();person=null;expired=false
    }

    // ---- 기본 AI 키: 아무 AI도 고르지 않았을 때만 받고, 메모리에만 잠깐 둔다
    class BaseKey(val key:String,val model:String,val at:Long)
    @Volatile private var baseKey:BaseKey?=null
    fun baseKey():BaseKey{
        baseKey?.takeIf{System.currentTimeMillis()-it.at<600_000}?.let{return it}
        val o=ask("GET","/v1/ai/default")
        return BaseKey("",o.get("model").asString,System.currentTimeMillis()).also{baseKey=it}
    }
    fun forgetKey(){baseKey=null}
    fun used(provider:String,ok:Boolean){
        if(!signedIn)return
        scope.launch{runCatching{ask("POST","/v1/ai/usage",mapOf("provider" to provider,"ok" to ok))}}
    }

    fun tickets():List<Ticket> = ask("GET","/v1/tickets").getAsJsonArray("tickets").map{json.fromJson(it,Ticket::class.java)}
    fun write(body:String){ask("POST","/v1/tickets",mapOf("body" to body,"app" to appName))}

    // ---- 앱이 꺼진 까닭을 적어 두었다가 다음에 켤 때 보낸다. 대화나 책의 글은 넣지 않는다
    private fun crashFile()=File(app.filesDir,"crash.txt")
    private fun watchCrash(){
        val before=Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler{t,e->
            runCatching{
                val lines=generateSequence(e){it.cause}.take(4).joinToString("\n\n"){x->x.javaClass.name+"\n"+x.stackTrace.take(40).joinToString("\n"){"  at $it"}}
                crashFile().writeText(e.javaClass.simpleName+" · "+(e.stackTrace.firstOrNull{it.className.startsWith("com.hitel")}?:e.stackTrace.firstOrNull())+"\n"+lines)
            }
            before?.uncaughtException(t,e)
        }
    }
    private fun sendCrash(){
        val f=crashFile();if(!f.exists())return
        val s=f.readText()
        ask("POST","/v1/errors",mapOf("message" to s.substringBefore('\n'),"stack" to s.substringAfter('\n'),"app" to appName,"phone" to Build.MANUFACTURER+" "+Build.MODEL+" · "+Build.VERSION.RELEASE))
        f.delete()
    }
}

/** 한 폰을 여러 계정이 써도 기록이 섞이지 않게, 로그인한 사람의 기록만 제자리에 두고 나머지는 따로 치워 둔다 */
object People {
    private val names=listOf("ssam","ssam_extra","ssam_store","ssam_reader","ssam_remake","ssam_ai","ssam_secret","ssam_sync")
    private val folders=listOf("books","photos")
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_account",0)
    private fun spot(c:Context,who:String)=File(c.filesDir,"people/"+who.ifEmpty{"guest"})
    fun owner(c:Context)=prefs(c).getString("owner","").orEmpty()
    /** 이 계정으로 바꾸면 폰의 기록을 갈아 끼워야 하는지. 로그인 전에 쓰던 기록은 처음 로그인한 계정이 이어받는다 */
    fun mustSwap(c:Context,to:String)=owner(c).let{it!=to&&(it.isNotEmpty()||to.isEmpty()||spot(c,to).exists())}
    fun adopt(c:Context,to:String){prefs(c).edit().putString("owner",to).commit()}
    fun swap(c:Context,to:String){
        val from=owner(c);if(from==to)return
        val away=spot(c,from);away.deleteRecursively();away.mkdirs()
        for(n in names){
            val p=c.getSharedPreferences(n,0)
            val rows=p.all.mapNotNull{(k,v)->when(v){is String->listOf(k,"s",v);is Boolean->listOf(k,"b","$v");is Int->listOf(k,"i","$v");is Long->listOf(k,"l","$v");is Float->listOf(k,"f","$v");is Set<*>->listOf(k,"t",json.toJson(v));else->null}}
            File(away,"$n.json").writeText(json.toJson(rows));p.edit().clear().commit()
        }
        for(d in folders){val f=File(c.filesDir,d);if(f.exists())f.renameTo(File(away,d));f.mkdirs()}
        val back=spot(c,to)
        if(back.exists()){
            for(n in names){
                val f=File(back,"$n.json");if(!f.exists())continue
                val e=c.getSharedPreferences(n,0).edit()
                for(r in JsonParser.parseString(f.readText()).asJsonArray.map{it.asJsonArray}){
                    val k=r[0].asString;val v=r[2].asString
                    when(r[1].asString){"s"->e.putString(k,v);"b"->e.putBoolean(k,v=="true");"i"->e.putInt(k,v.toInt());"l"->e.putLong(k,v.toLong());"f"->e.putFloat(k,v.toFloat());"t"->e.putStringSet(k,JsonParser.parseString(v).asJsonArray.map{it.asString}.toSet())}
                }
                e.commit()
            }
            for(d in folders){val f=File(back,d);if(f.exists()){File(c.filesDir,d).deleteRecursively();f.renameTo(File(c.filesDir,d))}}
            back.deleteRecursively()
        }
        adopt(c,to)
    }
    fun forget(c:Context,who:String){spot(c,who).deleteRecursively()}
}
