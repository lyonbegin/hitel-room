package com.hitel.ssam

// 마을 화면. 게임은 assets/village의 웹 화면 하나이고, 여기서 저장, 세금, 몬의 물음을 앱과 잇는다.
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
    /** 지금 도는 세계. 비어 있으면 혼자 하는 마을들, 아니면 함께하는 마을 하나 */
    var world by mutableStateOf("")
        private set
    private const val PAGE="file:///android_asset/village/index.html"
    private var web:WebView?=null
    private var shown=false
    /** 앱을 내렸는데 마을만 도는 중. 그림은 쉬고 시간은 보내 준다 */
    private var dark=false
    /** 서버의 저장본을 심는 동안 옛 모습을 덮어쓰지 않게 한다 */
    @Volatile internal var hold=false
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
    /** 세계를 옮길 때마다 하나씩 는다. 마을 화면은 이 수가 바뀌면 새로 만든다 */
    var turn by mutableIntStateOf(0)
        private set
    /** 지금 나가는 중인 마을. 나가는 동안 화면이 다시 들어가지 않게 한다 */
    internal var parting=""
    private var want=""
    private var vm:TutorModel?=null
    private var life=0

    private fun file(c:Context)=File(File(c.filesDir,"village").apply{mkdirs()},if(world.isEmpty())"world.json" else "w-$world.json")
    internal val context get()=app
    fun attach(c:Context,model:TutorModel){app=c.applicationContext;vm=model;TownCloud.days={vm?.book?.classes.orEmpty().filter{e->Town.book.villages.any{it.id==e.course.id&&it.share.isNotEmpty()}}.map{e->val d=e.day();mapOf("village" to e.course.id,"progress" to d.report.progress,"quantity" to d.quantity,"done" to d.done)}}}
    /** 다른 세계로 옮긴다. 지금 세계는 저장하고 닫는다 */
    fun enter(id:String,then:()->Unit={}){
        if(id==world){then();return}
        fun go(){Team.leave();close();world=id;turn++;then()}
        if(ready)run("G9.save()"){go()} else go()
    }
    /** 페이지에 시키고 끝날 때까지 기다린다 */
    internal fun home()=File(File(app.filesDir,"village").apply{mkdirs()},"world.json")
    internal suspend fun call(js:String):String=suspendCancellableCoroutine{k->if(web==null||!ready)k.resumeWith(Result.success("null")) else run(js){if(k.isActive)k.resumeWith(Result.success(it))}}

    @SuppressLint("SetJavaScriptEnabled")
    fun view(c:Context):WebView{
        web?.let{(it.parent as? ViewGroup)?.removeView(it);(it.context as? MutableContextWrapper)?.baseContext=c;return it}
        app=c.applicationContext;ready=false;life++
        return WebView(MutableContextWrapper(c)).also{w->
            web=w
            w.layoutParams=ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT)
            w.settings.apply{javaScriptEnabled=true;allowFileAccess=true;allowContentAccess=false;blockNetworkLoads=true;setSupportZoom(false);textZoom=100}
            w.setBackgroundColor(0xFFFBE7D2.toInt());w.clipToOutline=true;w.overScrollMode=android.view.View.OVER_SCROLL_NEVER;w.isVerticalScrollBarEnabled=false
            w.webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=true
                // 그림을 그리는 쪽이 죽어도 앱은 살려 둔다. 마을은 저장본에서 다시 연다
                override fun onRenderProcessGone(v:WebView,d:RenderProcessGoneDetail):Boolean{if(web===v){close();again()};return true}
            }
            w.webChromeClient=object:WebChromeClient(){override fun onConsoleMessage(m:ConsoleMessage):Boolean{if(m.messageLevel()==ConsoleMessage.MessageLevel.ERROR)android.util.Log.w("SSAM","village ${m.message().take(400)} ${m.lineNumber()}");return true}}
            w.addJavascriptInterface(Bridge(life),"Ssam")
            w.loadUrl(PAGE)
        }
    }
    /** 화면이 죽은 때들. 5분 안에 세 번까지는 저장한 곳에서 스스로 다시 열고, 그 뒤에는 알리고 멈춘다 */
    private val falls=ArrayDeque<Long>()
    private fun again(){
        val now=System.currentTimeMillis();while(falls.isNotEmpty()&&now-falls.first()>300_000)falls.removeFirst()
        falls.addLast(now)
        if(falls.size>3){problem="마을 화면이 멈춰서 닫았어요. 다시 열면 저장한 곳부터 이어져요.";return}
        scope.launch{delay(1000);if(web!=null)return@launch;if(dark)alone() else turn++}
    }
    private fun run(js:String,back:((String)->Unit)?=null){web?.evaluateJavascript("try{$js}catch(e){console.error(e.stack||e);null}",back)}

    /** 장부에 있는 마을, 몬, 땅을 알려 준다. 게임은 아직 없는 것만 더한다 */
    fun sync(){
        if(!ready)return
        val b=Town.book
        val s=TownCloud.shares.find{it.id==world}
        if(world.isNotEmpty()&&s==null)return
        val d=if(s!=null)mapOf("hearts" to b.coins,"villages" to listOf(mapOf("id" to s.id,"name" to s.name)),"mons" to s.mons.map{mapOf("id" to it.id,"kind" to it.kind,"village" to s.id,"key" to if(it.open)it.id else "")},"lands" to s.lands.map{mapOf("id" to it,"village" to s.id)})
            else{val own=b.villages.filter{it.share.isEmpty()};val ids=own.map{it.id}.toSet();mapOf("hearts" to b.coins,"villages" to own.map{mapOf("id" to it.id,"name" to it.name)},
                "mons" to b.mons.filter{it.village in ids}.map{mapOf("id" to it.id,"kind" to it.kind,"village" to it.village,"key" to if(it.page>=0&&it.book.isNotEmpty())it.id else "")},"lands" to b.lands.filter{it.village in ids})}
        run("G9.sync("+json.toJson(d)+")")
    }
    /** 화면의 모습: all 내 세계, full 마을 하나, mini 수업 중의 작은 마을. top은 위쪽 알림 줄의 높이 */
    private var kind="";private var high=0;private var low=0
    fun frame(v:String,top:Int,bottom:Int=0){kind=v;high=top;low=bottom;if(ready)pose()}
    private var press=""
    /** 마을 화면의 단추를 대신 누른다: books 살림, mons 가방, fast 빠르기 */
    fun panel(k:String){press=k;if(ready&&kind=="full")tapPanel()}
    private fun tapPanel(){val k=press;press="";if(k.isNotEmpty())scope.launch{delay(700);run("G9.panel(${json.toJson(k)})")}}
    private fun pose(){
        if(kind.isEmpty())return
        val rows=if(kind=="all")Town.book.villages.map{v->
            val e=vm?.book?.classes?.find{it.course.id==v.id};val d=e?.day();val q=Quests.now(v.id);val left=d?.let{it.report.progress<it.quantity}==true
            mapOf("id" to v.id,"name" to Quests.shown(v.id),"sub" to (if(d==null)"" else if(left)"${d.report.progress}/${d.quantity}" else "오늘 끝")+(Weather.skies[v.id]?.clouds?.size?.takeIf{it>0&&v.share.isEmpty()}?.let{", 비 ${it}곳"}?:""),"steps" to (q?.days?:-1),"done" to !left,"wait" to (q?.state=="ask"),"size" to 4+(TownCloud.shares.find{it.id==v.share}?.lands?.size?:0)*6)} else null
        run("G9.screen(${json.toJson(kind)},${rows?.let{json.toJson(it)}?:"null"},$high,$low)");if(kind=="full")tapPanel()
    }
    /** 수업의 마을을 보여 준다. 함께하는 마을이면 그 세계로 옮긴다 */
    fun look(village:String){
        val share=Town.book.villages.find{it.id==village}?.share.orEmpty().takeIf{it!=parting}.orEmpty()
        enter(share){see(share.ifEmpty{village})}
    }
    /** 화면에 보이는 마을의 수업 */
    val course get()=TownCloud.shares.find{it.id==world}?.village?:at.ifEmpty{Town.book.villages.lastOrNull{it.share.isEmpty()}?.id.orEmpty()}
    private fun see(village:String){want=village;if(ready&&village.isNotEmpty()){run("G9.at(${json.toJson(village)})");want=""}}
    fun show(){shown=true;beat?.cancel();beat=null;if(ready){run("G9.hide(0)");wake()};pulse();Team.start()}
    fun hide(){shown=false;if(ready)run("G9.hide(1)");pulse()}
    /** 앱을 내리면 저장하고 멈춘다 */
    fun sleep(){
        if(keep&&VillageKeep.start(app)){if(ready)run("G9.hide(1)");return}
        rest()
    }
    /** 그만 돈다. 함께하는 마을이면 마지막 모습을 올리고 다음 친구에게 넘긴다 */
    fun rest(){dark=false;beat?.cancel();beat=null;if(ready)run("G9.hide(1);G9.brain(0,'')"){Team.leave();web?.onPause()} else{Team.leave();web?.onPause()};VillageMind.stop()}
    /** 앱을 꺼도 도는 것을 켰는지 */
    var keep by mutableStateOf(false)
        private set
    fun keepOn(on:Boolean){keep=on;app.getSharedPreferences("ssam_village",0).edit().putBoolean("keep",on).apply()}
    fun loadKeep(c:Context){keep=c.getSharedPreferences("ssam_village",0).getBoolean("keep",false);dev=c.getSharedPreferences("ssam_village",0).getBoolean("dev",false)}
    /** 화면 없이 마을을 돌린다. 홈을 열지 않고 앱을 닫았어도 여기서 연다 */
    fun alone(){dark=true;if(web==null){view(app);shown=false};if(ready){run("G9.hide(1)");wake()};pulse();Team.start()}
    fun awake(){if(!::app.isInitialized)return;sky();dark=false;VillageKeep.stop(app);if(web==null)return;Team.start();web?.onResume();if(ready){run(if(shown)"G9.hide(0)" else "G9.hide(1)");wake();pulse()}}
    /** 보이지 않는 동안 시간을 보내 주고, 살림 소식을 받아 둔다 */
    private fun pulse(){
        beat?.cancel();if(web==null)return
        beat=scope.launch{
            var n=0
            while(isActive){
                if(ready){
                    if(!shown||dark)run("G9.beat()")
                    if(n%4==0)count();if(n%10==5)sky();if(n++%20==0){give();spots();wake();news()}
                }
                delay(if(shown&&!dark)1000 else 500)
            }
        }
    }
    /** 날씨를 지금 시각까지 보내고, 바뀌었으면 마을 화면에 알린다 */
    private var held="";private var heldAt=0L
    fun sky(force:Boolean=false){
        val m=vm?:return;val now=System.currentTimeMillis()
        // 문제를 푸는 동안에는 그 마을의 구름이 늘지 않는다. 30분 동안 한 문제도 안 풀면 다시 흐려진다
        val on=if(m.screen==Screen.Tutor&&!m.villageOpen)m.session.courseId else "";val key=on+"|"+m.book.classes.find{it.course.id==on}?.day()?.report?.progress
        if(key!=held){held=key;heldAt=now}
        Weather.tick(m,if(now-heldAt<1_800_000)on else "",now)
        if(ready&&world.isEmpty()){val t=Weather.news(force);if(t.isNotEmpty())run("G9.sky($t)")}
    }
    /** 수업에서 생긴 재료를 마을에 넣는다. 마을 화면이 아직 없으면 적어 둔 채로 기다린다 */
    fun give(){
        if(!ready||world.isNotEmpty())return
        val l=Raw.queue.take(20);if(l.isEmpty())return
        run("G9.raw("+json.toJson(l)+")"){raw->runCatching{com.google.gson.JsonParser.parseString(json.fromJson(raw,String::class.java)).asJsonArray.forEach{val o=it.asJsonObject;val t={k:String->if(o.has(k))o[k].asString else ""};Raw.landed(t("id"),t("good"),t("name"),t("left").toIntOrNull()?:0)}}.onFailure{android.util.Log.w("SSAM","village raw",it)}}
    }
    private fun spots(){if(world.isEmpty())run("G9.places()"){raw->runCatching{com.google.gson.JsonParser.parseString(json.fromJson(raw,String::class.java)).asJsonObject.entrySet().associate{it.key to it.value.asInt}}.getOrNull()?.let(Weather::places)}}
    private fun news(){for(v in Town.book.villages.filter{it.share==world})run("JSON.stringify(G9.news(${json.toJson(v.share.ifEmpty{v.id})}))"){raw->
        val o=runCatching{com.google.gson.JsonParser.parseString(json.fromJson(raw,String::class.java)).asJsonObject}.getOrNull()?:return@run
        Town.notes[v.id]=listOf("마을 ${o["day"].asInt}일째",o["places"].asString.takeIf{it.isNotEmpty()}?.let{"지은 것은 $it"},"모인 세금 ${o["tax"].asInt}").filterNotNull().joinToString(", ")
    }}
    /** 지금 세계의 마을 은행에 모인 세금 */
    var purse by mutableIntStateOf(0)
        private set
    private fun count()=run("G9.purse()"){purse=it.toDoubleOrNull()?.toInt()?:0}
    /** 마을 은행의 세금을 모두 걷는다 */
    fun collect(){if(ready)run("G9.collect()"){count()}}
    /** 개발할 때 보던 표와 기록 단추 */
    var dev by mutableStateOf(false)
        private set
    fun devOn(on:Boolean){dev=on;app.getSharedPreferences("ssam_village",0).edit().putBoolean("dev",on).apply();if(ready)run("G9.dev(${if(on)1 else 0})")}
    /** 두뇌를 켜거나 끈다. Gemma가 없으면 마을도 멈춘다 */
    fun wake(){
        if(!ready)return
        val team=world.isNotEmpty()
        if(team&&!Team.run){rest=Team.note;return}
        val why=VillageMind.able(app)
        if(why!=rest||why.isEmpty())rest=why
        // Gemma를 아직 받지 않았으면 몬들이 거닐기만 한다. 열이나 배터리 때문에 쉴 때는 가만히 있는다
        run("G9.brain(${if(why.isEmpty())1 else 0},'',${if(Gemma.now()==null)1 else 0})")
    }
    /** 뒤로 가기: 마을 안에서 연 창부터 닫는다 */
    fun back(done:(Boolean)->Unit){if(web==null||!ready){done(false);return};run("G9.shutAll()"){done(it=="1")}}
    fun close(){beat?.cancel();beat=null;VillageMind.stop();ready=false;life++;at="";rest="";purse=0;val w=web;web=null;w?.let{(it.parent as? ViewGroup)?.removeView(it);it.destroy()}}
    /** 다른 계정으로 바꾸기 전에: 저장을 마치고 닫는다 */
    fun leave(){Team.leave();vm=null;close();if(world.isNotEmpty())turn++;world=""}
    internal fun play(on:Boolean){run("G9.watch(${if(on)0 else 1})");if(!on)VillageMind.stop();wake()}

    private class Bridge(private val born:Int){
        private val live get()=born==life
        private fun main(f:()->Unit){scope.launch(Dispatchers.Main){if(live)f()}}
        @JavascriptInterface fun load():String=runCatching{file(app).takeIf{it.exists()}?.readText()}.getOrNull().orEmpty()
        @JavascriptInterface fun save(t:String){if(!live||t.length<20||hold||world.isNotEmpty()&&!Team.run)return;synchronized(Village){runCatching{val f=file(app);val n=File(f.path+".new");n.writeText(t);if(!n.renameTo(f)){f.delete();n.renameTo(f)}}.onFailure{android.util.Log.w("SSAM","village save",it)}}}
        @JavascriptInterface fun lost(why:String){if(world.isNotEmpty()){Team.forget(world);return};runCatching{file(app).copyTo(File(app.filesDir,"village/broken.json"),true)};main{problem="저장한 마을을 읽지 못해 몬들을 새 땅에 다시 놓았어요. ($why)"}}
        @JavascriptInterface fun ready()=main{ready=true;sync();give();spots();sky(true);if(dev)run("G9.dev(1)");if(want.isNotEmpty())see(want);pose();Team.start();if(!shown||dark)run("G9.hide(1)");wake();pulse()}
        @JavascriptInterface fun halt(why:String)=main{rest=why.ifEmpty{"Gemma가 멈췄어요."}}
        @JavascriptInterface fun hearts()=main{heartSheet=true}
        @JavascriptInterface fun open()=main{vm?.mo="make"}
        @JavascriptInterface fun pick(id:String)=main{vm?.enterVillage(id)}
        @JavascriptInterface fun cur(v:String)=main{at=v}
        @JavascriptInterface fun spend(n:Int,why:String):Boolean=runBlocking(Dispatchers.Main){live&&Town.spend(n,why)}
        @JavascriptInterface fun heart(village:String,n:Int,id:String)=main{Town.tax(village,n,id)}
        @JavascriptInterface fun meet(id:String)=main{vm?.let{m->Town.book.mons.find{it.id==id}?.let(m::meetAgain)}}
        @JavascriptInterface fun ask(id:Int,state:String,q:String,options:String)=main{VillageMind.ask(app,id,state,q,options)}
        @JavascriptInterface fun write(id:Int,state:String,q:String)=main{VillageMind.write(app,id,state,q)}
        @JavascriptInterface fun share(name:String,text:String)=main{runCatching{
            val f=File(File(app.cacheDir,"export").apply{mkdirs()},name.replace(Regex("[^가-힣A-Za-z0-9 ._-]"),"_"));f.writeText("\ufeff"+text)
            app.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM,FileProvider.getUriForFile(app,app.packageName+".camera",f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"마을 기록 보내기").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure{problem="기록을 보내지 못했어요."}}
    }
    internal fun answer(id:Int,i:Int,ms:Long,err:String="")=run("G9answer($id,$i,$ms,${json.toJson(err)})")
    internal fun said(id:Int,text:String,ms:Long,err:String="")=run("G9said($id,${json.toJson(text)},$ms,${json.toJson(err)})")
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
        Gemma.now()==null->"몬들이 마을을 키우려면 Gemma 4가 이 폰에 있어야 해요."
        Remake.running->"새 책을 만드는 동안 몬들이 쉬어요."
        else->Remake.tired(c,false)?.let{when{"배터리" in it->"배터리가 적어서 몬들이 쉬어요. 충전하면 다시 움직여요.";else->"폰이 뜨거워서 몬들이 쉬어요. 식으면 다시 움직여요."}}.orEmpty()
    }
    fun prompt(q:String,options:List<String>)=q+"\n"+options.withIndex().joinToString("\n"){"${it.index+1}. ${it.value}"}+"\nAnswer with the number only."
    /** 답의 첫 번호. 보기에 없는 번호면 -1 */
    fun number(out:String,size:Int)=Regex("\\d+").find(out)?.value?.toIntOrNull()?.minus(1)?.takeIf{it in 0 until size}?:-1
    fun stop(){job?.cancel();job=null}
    /** 계획과 흥정은 번호가 아니라 글로 답한다. 비어 있으면 다시 묻고, 앱이 대신 정하지 않는다 */
    fun write(c:Context,id:Int,state:String,q:String){
        job?.cancel()
        job=scope.launch{
            var tries=0
            try{
                while(true){
                    while(able(c).isNotEmpty()){delay(5000)}
                    val from=System.nanoTime()
                    val said=GemmaEngine.ask(c,GemmaAsk(state,q,limit=220,heat=.3,seed=tries+1))
                    val ms=(System.nanoTime()-from)/1_000_000
                    while(log.size>=60)log.removeFirst();log.addLast("${ms}ms, 글 '${said.replace('\n','/').take(160)}'")
                    if(said.isNotBlank()){count++;Village.said(id,said,ms);return@launch}
                    if(++tries>=5){Village.said(id,"",ms,"Gemma가 답을 쓰지 못했어요.");return@launch}
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){android.util.Log.w("SSAM","village write",e);Village.said(id,"",0,if(e is GemmaDown||e is TutorError)e.message.orEmpty() else "Gemma가 답하지 못했어요.")}
        }
    }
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
