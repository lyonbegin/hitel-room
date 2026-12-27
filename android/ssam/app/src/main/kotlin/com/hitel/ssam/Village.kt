package com.hitel.ssam

// 마을 화면. 게임은 assets/village의 웹 화면 하나이고, 여기서 저장, 하트, 몬의 물음을 앱과 잇는다.
// 다른 화면을 보는 동안에도 그림만 쉬고 마을은 계속 산다. 앱을 내리면 멈춘다
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File

@SuppressLint("StaticFieldLeak")
object Village {
    private const val PAGE="file:///android_asset/village/index.html"
    private var web:WebView?=null
    private var shown=false
    private var beat:Job?=null
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private lateinit var app:Context
    var ready by mutableStateOf(false)
        private set
    /** 지금 보고 있는 마을 */
    var at by mutableStateOf("")
        private set
    /** 몬이 쉬고 있는 까닭. 비어 있으면 살고 있다 */
    var rest by mutableStateOf("")
        private set
    var heartSheet by mutableStateOf(false)
    var problem by mutableStateOf("")
    private var want=""
    private var vm:TutorModel?=null
    private var life=0

    private fun file(c:Context)=File(File(c.filesDir,"village").apply{mkdirs()},"world.json")
    fun attach(c:Context,model:TutorModel){app=c.applicationContext;vm=model}

    @SuppressLint("SetJavaScriptEnabled")
    fun view(c:Context):WebView{
        web?.let{(it.parent as? ViewGroup)?.removeView(it);(it.context as? MutableContextWrapper)?.baseContext=c;return it}
        app=c.applicationContext;ready=false;life++
        return WebView(MutableContextWrapper(c)).also{w->
            web=w
            w.layoutParams=ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT)
            w.settings.apply{javaScriptEnabled=true;allowFileAccess=true;allowContentAccess=false;blockNetworkLoads=true;setSupportZoom(false);textZoom=100}
            w.setBackgroundColor(0xFFFBE7D2.toInt());w.overScrollMode=android.view.View.OVER_SCROLL_NEVER;w.isVerticalScrollBarEnabled=false
            w.webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=true
                // 그림을 그리는 쪽이 죽어도 앱은 살려 둔다. 마을은 저장본에서 다시 연다
                override fun onRenderProcessGone(v:WebView,d:RenderProcessGoneDetail):Boolean{if(web===v){close();problem="마을 화면이 멈춰서 닫았어요. 다시 열면 저장한 곳부터 이어져요."};return true}
            }
            w.webChromeClient=object:WebChromeClient(){override fun onConsoleMessage(m:ConsoleMessage):Boolean{if(m.messageLevel()==ConsoleMessage.MessageLevel.ERROR)android.util.Log.w("SSAM","village ${m.message().take(400)} ${m.lineNumber()}");return true}}
            w.addJavascriptInterface(Bridge(life),"Ssam")
            w.loadUrl(PAGE)
        }
    }
    private fun run(js:String,back:((String)->Unit)?=null){web?.evaluateJavascript("try{$js}catch(e){console.error(e.stack||e);null}",back)}

    /** 장부에 있는 마을, 몬, 땅을 알려 준다. 게임은 아직 없는 것만 더한다 */
    fun sync(){
        if(!ready)return
        val b=Town.book
        run("G9.sync("+json.toJson(mapOf("hearts" to b.hearts,"villages" to b.villages.map{mapOf("id" to it.id,"name" to it.name)},
            "mons" to b.mons.map{mapOf("id" to it.id,"kind" to it.kind,"village" to it.village,"key" to if(it.page>=0&&it.book.isNotEmpty())it.id else "")},"lands" to b.lands))+")")
    }
    fun look(village:String){want=village;if(ready&&village.isNotEmpty()){run("G9.at(${json.toJson(village)})");want=""}}
    fun show(){shown=true;beat?.cancel();beat=null;if(ready){run("G9.hide(0)");wake()};pulse()}
    fun hide(){shown=false;if(ready)run("G9.hide(1)");pulse()}
    /** 앱을 내리면 저장하고 멈춘다 */
    fun sleep(){beat?.cancel();beat=null;if(ready)run("G9.hide(1);G9.brain(0,'')");VillageMind.stop();web?.onPause()}
    fun awake(){if(web==null)return;web?.onResume();if(ready){run(if(shown)"G9.hide(0)" else "G9.hide(1)");wake();pulse()}}
    /** 보이지 않는 동안 시간을 보내 주고, 살림 소식을 받아 둔다 */
    private fun pulse(){
        beat?.cancel();if(web==null)return
        beat=scope.launch{
            var n=0
            while(isActive){
                if(ready){
                    if(!shown)run("G9.beat()")
                    if(n++%20==0){wake();news()}
                }
                delay(if(shown)1000 else 500)
            }
        }
    }
    private fun news(){for(v in Town.book.villages)run("JSON.stringify(G9.news(${json.toJson(v.id)}))"){raw->
        val o=runCatching{com.google.gson.JsonParser.parseString(json.fromJson(raw,String::class.java)).asJsonObject}.getOrNull()?:return@run
        Town.notes[v.id]=listOf("마을 ${o["day"].asInt}일째",o["places"].asString.takeIf{it.isNotEmpty()}?.let{"지은 것은 $it"},"모인 세금 ${o["tax"].asInt}").filterNotNull().joinToString(", ")
    }}
    /** 두뇌를 켜거나 끈다. Gemma가 없으면 마을도 멈춘다 */
    fun wake(){
        if(!ready)return
        val why=VillageMind.able(app)
        if(why!=rest||why.isEmpty())rest=why
        run("G9.brain(${if(why.isEmpty())1 else 0},'')")
    }
    /** 뒤로 가기: 마을 안에서 연 창부터 닫는다 */
    fun back(done:(Boolean)->Unit){if(web==null||!ready){done(false);return};run("G9.shutAll()"){done(it=="1")}}
    fun close(){beat?.cancel();beat=null;VillageMind.stop();ready=false;life++;at="";rest="";val w=web;web=null;w?.let{(it.parent as? ViewGroup)?.removeView(it);it.destroy()}}
    /** 다른 계정으로 바꾸기 전에: 저장을 마치고 닫는다 */
    fun leave(){vm=null;close()}

    private class Bridge(private val born:Int){
        private val live get()=born==life
        private fun main(f:()->Unit){scope.launch(Dispatchers.Main){if(live)f()}}
        @JavascriptInterface fun load():String=runCatching{file(app).takeIf{it.exists()}?.readText()}.getOrNull().orEmpty()
        @JavascriptInterface fun save(t:String){if(!live||t.length<20)return;synchronized(Village){runCatching{val f=file(app);val n=File(f.path+".new");n.writeText(t);if(!n.renameTo(f)){f.delete();n.renameTo(f)}}.onFailure{android.util.Log.w("SSAM","village save",it)}}}
        @JavascriptInterface fun lost(why:String){runCatching{file(app).copyTo(File(app.filesDir,"village/broken.json"),true)};main{problem="저장한 마을을 읽지 못해 몬들을 새 땅에 다시 놓았어요. ($why)"}}
        @JavascriptInterface fun ready()=main{ready=true;sync();if(want.isNotEmpty())look(want);if(!shown)run("G9.hide(1)");wake();pulse()}
        @JavascriptInterface fun halt(why:String)=main{rest=why.ifEmpty{"Gemma가 멈췄어요."}}
        @JavascriptInterface fun hearts()=main{heartSheet=true}
        @JavascriptInterface fun open()=main{vm?.page("new-village")}
        @JavascriptInterface fun cur(v:String)=main{at=v}
        @JavascriptInterface fun spend(n:Int,why:String):Boolean=runBlocking(Dispatchers.Main){if(!live||n<1||Town.book.hearts<n)false else{Town.change{it.heart(-n,why)};true}}
        @JavascriptInterface fun heart(village:String,n:Int,id:String)=main{if(n in 1..500)Town.change{it.heart(n,"${Town.name(village).ifEmpty{"마을"}} 세금","tax|$id")}}
        @JavascriptInterface fun meet(id:String)=main{vm?.let{m->Town.book.mons.find{it.id==id}?.let(m::meetAgain)}}
        @JavascriptInterface fun ask(id:Int,state:String,q:String,options:String)=main{VillageMind.ask(app,id,state,q,options)}
        @JavascriptInterface fun share(name:String,text:String)=main{runCatching{
            val f=File(File(app.cacheDir,"export").apply{mkdirs()},name.replace(Regex("[^가-힣A-Za-z0-9 ._-]"),"_"));f.writeText("\ufeff"+text)
            app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM,FileProvider.getUriForFile(app,app.packageName+".camera",f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"마을 기록 보내기").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure{problem="기록을 보내지 못했어요."}}
    }
    internal fun answer(id:Int,i:Int,ms:Long,err:String="")=run("G9answer($id,$i,$ms,${json.toJson(err)})")
}

/** 몬의 물음에 폰 안의 Gemma가 답한다. 번호를 못 고르면 다시 묻고, 앱이 대신 고르지 않는다 */
object VillageMind {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var job:Job?=null
    var count=0
        private set
    /** 최근에 고른 것. 걸린 시간과 고른 말을 남겨 문제를 찾을 때 본다 */
    val log=ArrayDeque<String>()
    /** 지금 생각할 수 없는 까닭 */
    fun able(c:Context):String=when{
        GemmaEngine.stand!=null->""
        !Gemma.fits->"이 폰은 Gemma를 돌릴 수 없어서 마을을 보기만 할 수 있어요."
        Gemma.now()==null->"몬이 움직이려면 Gemma 4가 이 폰에 있어야 해요."
        Remake.running->"새 책을 만드는 동안 몬들이 쉬어요."
        else->Remake.tired(c,false)?.let{when{"배터리" in it->"배터리가 적어서 몬들이 쉬어요. 충전하면 다시 움직여요.";else->"폰이 뜨거워서 몬들이 쉬어요. 식으면 다시 움직여요."}}.orEmpty()
    }
    fun prompt(q:String,options:List<String>)=q+"\n"+options.withIndex().joinToString("\n"){"${it.index+1}. ${it.value}"}+"\nAnswer with the number only."
    /** 답의 첫 번호. 보기에 없는 번호면 -1 */
    fun number(out:String,size:Int)=Regex("\\d+").find(out)?.value?.toIntOrNull()?.minus(1)?.takeIf{it in 0 until size}?:-1
    fun stop(){job?.cancel();job=null}
    fun ask(c:Context,id:Int,state:String,q:String,raw:String){
        job?.cancel()
        job=scope.launch{
            val options=runCatching{json.fromJson(raw,Array<String>::class.java).toList()}.getOrDefault(emptyList())
            val system=state+"\nYou choose for this villager. Reply with one number only: the number of your choice."
            var tries=0
            try{
                while(true){
                    // 새 책 만들기, 배터리, 열 때문에 쉴 때는 물음을 버리지 않고 기다린다
                    while(able(c).isNotEmpty()){delay(5000)}
                    val from=System.nanoTime()
                    val said=GemmaEngine.ask(c,GemmaAsk(system,prompt(q,options),limit=8,heat=if(tries==0).1 else .5,seed=tries+1))
                    val n=number(said,options.size);val ms=(System.nanoTime()-from)/1_000_000
                    while(log.size>=60)log.removeFirst();log.addLast("${ms}ms, 보기 ${options.size}개, 답 '${said.take(20)}' → ${options.getOrNull(n)?.take(90)?:"번호 없음"}")
                    if(n>=0){count++;Village.answer(id,n,ms);return@launch}
                    if(++tries>=5){Village.answer(id,-1,ms,"Gemma가 번호를 고르지 못했어요.");return@launch}
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){android.util.Log.w("SSAM","village ask",e);Village.answer(id,-1,0,if(e is GemmaDown||e is TutorError)e.message.orEmpty() else "Gemma가 답하지 못했어요.")}
        }
    }
}
