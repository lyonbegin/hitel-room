package com.hitel.ssam

import android.content.Context
import android.os.*
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.gson.JsonObject
import kotlinx.coroutines.*

data class TownState(
    val hearts:Int=3, val count:Int=1, val land:Int=0, val rate:Int=500,
    val names:List<String> = emptyList(), val code:String="", val host:Boolean=false,
    val revision:Int=0, val saved:JsonObject?=null, val solved:List<String> = emptyList(),
    val earned:Int=0, val done:Boolean=false, val day:String=today()
)

class Villages(private val ctx:Context){
    private val owner=Cloud.person?.id.orEmpty()
    private val p=ctx.getSharedPreferences("villages_"+owner,0)
    private val machine=uid()
    val cache=mutableStateMapOf<String,TownState>()
    var selected by mutableStateOf("")
    var mode by mutableStateOf("")
    var offline by mutableStateOf(!Cloud.signedIn)
    var message by mutableStateOf("")
    var balance by mutableIntStateOf(p.getInt("balance",3))
    var challenge by mutableStateOf("")
    fun read(id:String):TownState=(cache[id]?:if(!offline)TownState(hearts=balance) else runCatching{
        json.fromJson(p.getString("local:$id",null),TownState::class.java)
    }.getOrNull())?.let{if(it.day!=today())it.copy(earned=0,done=false,day=today()) else it}?:TownState()
    fun link(id:String)=p.getString("pdf:$id","").orEmpty()
    fun attach(id:String,book:String){p.edit().putString("pdf:$id",book).apply()}
    fun byBook(id:String)=p.all.entries.firstOrNull{it.key.startsWith("pdf:")&&it.value==id}?.key?.removePrefix("pdf:")
    fun rememberPlace(id:String,q:String,card:BookCard){p.edit().putString("spot:$id:$q",json.toJson(card)).apply()}
    fun place(id:String,q:String)=runCatching{json.fromJson(p.getString("spot:$id:$q",null),BookCard::class.java)}.getOrNull()
    fun saveLocal(id:String,t:TownState){
        if(!offline)return
        val old=read(id)
        val add=(t.saved?.get("issued")?.asInt?:0)-(old.saved?.get("issued")?.asInt?:0)
        if(add<0)return
        val next=t.copy(hearts=balance+add)
        p.edit().putString("local:$id",json.toJson(next)).putInt("balance",next.hearts).apply()
        balance=next.hearts
        cache[id]=next
    }
    suspend fun request(id:String,action:String,extra:Map<String,Any> = emptyMap()):TownState{
        check(Cloud.signedIn&&Cloud.person?.id==owner){"로그인이 필요해요."}
        val body=mapOf("course" to id,"action" to action,"device" to machine)+extra
        val res=withContext(Dispatchers.IO){Cloud.ask("POST","/v1/village",body)}
        val state=json.fromJson(res,TownState::class.java)
        if(offline){cache.clear();offline=false}
        cache[id]=state
        balance=state.hearts
        return state
    }
    fun practice(){
        cache.clear();offline=true;balance=p.getInt("balance",3)
    }
    fun localDay(id:String,d:Day){
        if(!offline||!d.done)return
        val t=read(id)
        if(!t.done)saveLocal(id,t.copy(land=t.land+1,done=true))
    }
}

internal fun TutorModel.villageBook(e:Enrollment)=reader.books.find{it.id==town.link(e.course.id)}
fun TutorModel.seeTown(id:String,manage:Boolean=false){
    if(screen==Screen.Reader)reader.close()
    town.selected=id;town.mode=if(manage)"friends" else ""
    navigate(Screen.Home)
}
fun TutorModel.bookCourse(b:MyBook){
    val id="pdf-"+b.id
    if(book.classes.none{it.course.id==id}){
        val s=if(b.from=="exam")"기출" else "교재"
        val row=Enrollment(Course(id,b.title,"",0,s,emptyList(),b.title,listOf(b.title)),
            Plan(title=b.title,book=b.title,subject=s,confirmed=true,quantity=3))
        take{it.copy(classes=listOf(row)+it.classes)}
        Sync.soon(this)
    }
    town.attach(id,b.id)
    seeTown(id,true)
}
private val leaf=Color(0xFF116D5D)
private val lilac=Color(0xFFEFEDFF)
@Composable private fun TownRow(head:String,sub:String,action:()->Unit){
    Row(Modifier.fillMaxWidth().clip(round).background(Color.White).clickable(onClick=action).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Box(Modifier.size(42.dp).background(lilac,round),contentAlignment=Alignment.Center){Glyph("home",webAccent)}
        Column(Modifier.weight(1f)){Heading(head,16);Small(sub)}
        Glyph("chev",gray,18.dp)
    }
}

@Composable fun VillageWorld(vm:TutorModel){
    val v=vm.town
    val c=LocalContext.current
    val courses=vm.book.classes
    val row=courses.find{it.course.id==v.selected}
    val scope=rememberCoroutineScope()
    LaunchedEffect(Unit){Gemma.check(c);Ai.check(c)}
    BackHandler(v.mode!=""||row!=null){
        if(v.mode.isNotEmpty())v.mode="" else v.selected=""
    }
    if(v.mode=="all"){
        Column{TextButton({v.mode="new"}){Text("‹ 새 마을 만들기")};Box(Modifier.weight(1f)){Home(vm)}}
        return
    }
    if(row!=null){key(row.course.id){TownView(vm,row)};return}
    LaunchedEffect(courses.map{it.course.id},Cloud.signedIn){
        if(Cloud.signedIn)for(e in courses){
            try{v.request(e.course.id,"info");v.message=""}
            catch(e:CancellationException){throw e}
            catch(e:Exception){if(v.cache.isEmpty())v.practice();v.message="마을 서버에 연결할 수 없어 이 기기의 연습 기록을 표시합니다.";break}
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF5F6FA))){
        TopBar(if(v.mode=="new")"새 마을 만들기" else "나의 세계",if(v.mode=="new"){{v.mode=""}} else null){MenuButton{vm.explore.menu=true}}
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
            if(v.mode=="new"){
                Heading("무엇으로 공부할까요?",22)
                TownRow("문제집","쌤 책방에서 고르기"){vm.page("books")}
                TownRow("학교 시험 족보","학교별 기출시험 검색"){vm.page("school")}
                TownRow("강좌","과목과 목표별로 쌤 찾기"){vm.enter(Filter())}
                TownRow("AI 맞춤 수업","나에게 맞는 계획 세우기"){v.mode="all"}
                TownRow("내 서재","받은 책으로 마을 만들기"){vm.openLearning("library")}
                Small("수업을 담으면 마을이 열려요. 마을 안에서 친구를 초대하거나 같은 수업의 코드로 참여할 수 있어요.")
                return@Column
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFFE1F3EB),round).padding(18.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Small(if(v.offline)"이 기기 · 연습" else "수업 마을",leaf)
                    Heading("마을 "+courses.size+"개   ♥ "+if(courses.isEmpty())"0" else v.balance,22)
                    Small("오늘 수업 "+courses.count{it.day().done}+"개 완료",leaf)
                }
                Art(Modifier.width(108.dp))
            }
            Button({v.mode="new"},Modifier.fillMaxWidth(),shape=round,colors=ButtonDefaults.buttonColors(containerColor=webAccent)){Text("＋  새 마을 만들기")}
            if(v.message.isNotEmpty())Small(v.message)
            if(courses.isEmpty()){
                Heading("첫 마을을 만나 보세요")
                Small("수업을 담으면 몬 한 마리가 정착하고, 처음 한 번 하트 3개를 받아요.")
                TownRow("연습 마을 · 지수와 로그","먼저 한 문제 풀어 보기"){
                    val q=vm.data.quizzes.firstOrNull{it.id=="math-powers:0"}?:vm.data.quizzes.first()
                    val id=q.id.substringBefore(":")
                    val course=vm.data.catalog.find{it.id==id}?:Course(id,q.course,"",0,"수학",emptyList(),q.unit,emptyList())
                    vm.take{it.copy(classes=it.classes+Enrollment(course,Plan(subject=course.subject,title=q.course,confirmed=true)))}
                    Sync.soon(vm);vm.seeTown(id)
                }
            }
            courses.forEach{e->
                val t=v.read(e.course.id)
                TownRow(e.course.name+" 마을","몬 "+t.count+"마리 · "+(if(t.names.size>1)t.names.size.toString()+"명 함께" else "개인")+" · 오늘 "+e.day().report.progress+"/"+e.day().quantity){vm.seeTown(e.course.id)}
            }
            TownRow("마을의 두뇌",Gemma.now()?.title?:"Gemma 준비하기"){vm.gemmaSheet=true}
            if(!Cloud.signedIn)TextButton({vm.loginSheet=true}){Text("로그인하고 친구와 함께하기")}
        }
    }
}

@Composable private fun TownView(vm:TutorModel,e:Enrollment){
    val v=vm.town
    val id=e.course.id
    val c=LocalContext.current
    val t=v.read(id)
    var text by remember{mutableStateOf("")}
    var error by remember{mutableStateOf("")}
    var online by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var pending by remember{mutableStateOf<JsonObject?>(null)}
    var code by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    val active=Gemma.now()!=null&&Gemma.fits
    val owner=LocalLifecycleOwner.current
    var visible by remember{mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
    DisposableEffect(owner){
        val observer=LifecycleEventObserver{_,event->visible=event.targetState.isAtLeast(Lifecycle.State.RESUMED)}
        owner.lifecycle.addObserver(observer)
        onDispose{owner.lifecycle.removeObserver(observer)}
    }
    LaunchedEffect(retry,visible,active){
        if(!visible){pending=null;online=false;return@LaunchedEffect}
        if(!Cloud.signedIn)return@LaunchedEffect
        try{
            while(isActive){
                val snapshot=pending
                val more=mutableMapOf<String,Any>("canRun" to active)
                if(snapshot!=null&&online&&v.read(id).host){more["saved"]=snapshot;more["revision"]=v.read(id).revision}
                v.request(id,"poll",more)
                if(pending===snapshot)pending=null
                online=true;error=""
                delay(9000)
            }
        }catch(ex:CancellationException){throw ex}
        catch(ex:Exception){
            pending=null
            if(!online&&v.cache.isEmpty())v.practice()
            online=false;error="마을 서버 연결 대기 · 다시 시도"
        }
    }
    val live=(online&&t.host)||v.offline
    val day=e.day()
    val reward=remember(id){
        runCatching{
            val m=json.fromJson(c.getSharedPreferences("ssam_extra",0).getString("mission-0",null),MissionState::class.java)
            if((webNumber(id)?:m.linked.indexOf(id).let{if(it>=0)it+6 else -1}) in m.plan.ids)Week.total(Week.approved(m)) else 0
        }.getOrDefault(0)
    }
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
            HeaderIcon("back","나의 세계"){v.selected="";v.mode=""}
            Column(Modifier.weight(1f)){
                Heading(e.course.name,16)
                Small("오늘 "+day.report.progress+"/"+day.quantity+" · 몬 "+t.count+" · ♥ "+v.balance+if(reward>0)" · 주간 "+reward+"원" else "")
            }
            TextButton({vm.gemmaSheet=true}){Text("두뇌")}
        }
        Box(Modifier.fillMaxWidth().weight(1f)){
            key(live,t.count,t.land,if(live)0 else t.revision,retry){
                GameSurface(t,active&&live&&visible,live,{text=it}){save->
                    if(v.offline)v.saveLocal(id,v.read(id).copy(saved=save))
                    else if(online&&v.read(id).host)pending=save
                }
            }
        }
        Column(Modifier.padding(horizontal=14.dp,vertical=5.dp)){
            val bank=(pending?:t.saved)?.get("bank")?.asInt?:0
            Small("세금·이자 "+bank+" / "+t.rate+" → ♥ 1  · "+if(v.offline)"기기 연습" else if(live)"운영 중" else "관람 중",leaf)
            if(error.isNotEmpty())Small(error,webAccent,Modifier.clickable{retry++})
            Small(if(!active)"두뇌에서 Gemma를 받으면 몬이 활동해요." else text,gray)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                TextButton({v.mode="friends"}){Text("함께 하기")}
                TextButton({v.mode="mons"}){Text("몬 보기")}
                TextButton({v.mode="book"}){Text("교재")}
                TextButton({v.challenge=id}){Text("문제 풀기")}
            }
            Button({vm.lesson(e)},Modifier.fillMaxWidth(),shape=round){
                Text(if(day.done)"오늘 수업 확인" else if(day.report.progress>0)"수업 이어가기" else if(Ai.kind==AiKind.BASE&&!v.offline)"오늘 수업 시작 · 첫 응답 시 ♥ 1" else "오늘 수업 시작")
            }
        }
    }
    if(v.mode=="friends")Sheet("함께 하기",{v.mode=""}){
        Small("같은 수업의 몬들이 한 마을에서 일해요. 세금과 이자로 생긴 하트는 한 개씩 차례로 받아요.")
        if(t.names.isNotEmpty())Detail("참여 학생",t.names.joinToString(" · "))
        if(!Cloud.signedIn)Btn("로그인"){v.mode="";vm.loginSheet=true}
        else if(!online)Btn("서버 연결 다시 시도"){retry++}
        else {
            if(t.code.isNotBlank())Detail("초대 코드",t.code)
            fun change(action:String){scope.launch{
                runCatching{v.request(id,action,mapOf("code" to code.trim().uppercase()))}.onSuccess{pending=null;retry++;error=""}.onFailure{error=it.message.orEmpty()}
            }}
            if(t.code.isBlank()&&t.names.size<=1)Btn("친구 초대 코드 만들기"){change("invite")}
            Field(code,{code=it},hint="같은 수업 초대 코드")
            Btn("공동 마을 참여",enabled=code.isNotBlank()){change("join")}
            Small("새 개인 마을에서만 참여할 수 있어요. 기존 공동 마을은 그대로 유지됩니다.")
        }
        Small(error)
    }
    if(v.mode=="book")Sheet("교재 연결",{v.mode=""}){
        vm.reader.books.forEach{b->Choice({v.attach(id,b.id);v.mode="";vm.lesson(e)},v.link(id)==b.id){Para(b.title)}}
        Btn("내 서재에서 찾기"){v.mode="";vm.openLearning("library")}
    }
    if(v.mode=="mons")Sheet("우리 마을의 몬",{v.mode=""}){
        Detail("전체",t.count.toString()+"마리")
        Small("첫 정착 몬 1마리 · 오늘 내가 얻은 몬 "+t.earned+"/3")
        t.solved.forEach{qid->
            val q=vm.data.quizzes.find{it.id==qid}
            Choice({v.mode="";v.place(id,qid)?.let{vm.openBook(it)}?:run{v.challenge=id}}){Para(q?.question?:"교재 문제 · "+qid.takeLast(8))}
        }
    }
}

@Suppress("SetJavaScriptEnabled")
@Composable private fun GameSurface(state:TownState,run:Boolean,write:Boolean,status:(String)->Unit,save:(JsonObject)->Unit){
    val scope=rememberCoroutineScope()
    val active by rememberUpdatedState(run)
    val onSaved by rememberUpdatedState(save)
    var browser by remember{mutableStateOf<WebView?>(null)}
    var pageReady by remember{mutableStateOf(false)}
    var idle by remember{mutableStateOf(false)}
    LaunchedEffect(run,Remake.running,pageReady){
        while(isActive){
            val c=browser?.context
            val battery=c?.getSystemService(android.os.BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?:100
            val heat=if(Build.VERSION.SDK_INT>=29)c?.getSystemService(PowerManager::class.java)?.currentThermalStatus?:0 else 0
            val why=when{
                !run->""
                Remake.running->"새 책을 만드는 동안 쉬고 있어요."
                battery in 0..14->"배터리가 15% 미만이라 쉬고 있어요."
                heat>=3->"기기가 식으면 다시 시작해요."
                else->""
            }
            val wait=why.isNotEmpty()
            if(wait!=idle||wait)status(why)
            idle=wait
            delay(3000)
        }
    }
    LaunchedEffect(run,idle,pageReady){if(pageReady)browser?.evaluateJavascript("window.ssamRun("+(run&&!idle)+")",null)}
    DisposableEffect(Unit){
        onDispose{browser?.apply{removeJavascriptInterface("Ssam");stopLoading();destroy()}}
    }
    AndroidView(modifier=Modifier.fillMaxSize(),factory={ctx->
        val config=json.toJson(mapOf("saved" to state.saved,"count" to state.count,"land" to state.land,"rate" to state.rate,"write" to write,"run" to false))
        val w=WebView(ctx)
        browser=w
        w.settings.apply{javaScriptEnabled=true;allowFileAccess=false;allowContentAccess=false;blockNetworkLoads=true}
        w.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
            override fun shouldInterceptRequest(view:WebView,request:WebResourceRequest):WebResourceResponse{
                val url=request.url.toString()
                val file=url.substringAfterLast('/')
                if(file in listOf("index.html","game.js")&&url=="https://appassets.androidplatform.net/"+file)
                    return WebResourceResponse(if(file=="game.js")"application/javascript" else "text/html","UTF-8",ctx.assets.open(file))
                return WebResourceResponse("text/plain","UTF-8","".byteInputStream())
            }
        }
        w.addJavascriptInterface(object{
            @JavascriptInterface fun boot()=config
            @JavascriptInterface fun ready(){scope.launch{pageReady=true;status("")}}
            @JavascriptInterface fun issue(why:String){scope.launch{status("마을 멈춤 · "+why.take(75))}}
            @JavascriptInterface fun save(raw:String){
                if(!write||raw.length>2000000)return
                val snapshot=runCatching{json.fromJson(raw,JsonObject::class.java)}.getOrNull()?:return
                scope.launch{if(active)onSaved(snapshot)}
            }
            @JavascriptInterface fun choose(task:String,n:Int){
                scope.launch{
                    if(!write||n !in 1..80)return@launch
                    while(!active||idle||Remake.running)delay(1000)
                    try{
                        val before=SystemClock.elapsedRealtime()
                        val answer=GemmaEngine.ask(ctx,GemmaAsk("Choose one feasible action for this village resident. Return only one integer from 1 to "+n+".",task.take(12500),limit=12,heat=.15))
                        val i=Regex("[0-9]+").find(answer)?.value?.toIntOrNull()?:0
                        status("Gemma · "+(SystemClock.elapsedRealtime()-before)+" ms")
                        w.evaluateJavascript("window.ssamAnswer("+i+")",null)
                    }catch(e:CancellationException){throw e}
                    catch(e:Exception){w.evaluateJavascript("window.ssamAnswer(0)",null);status(e.message.orEmpty())}
                }
            }
        },"Ssam")
        w.loadUrl("https://appassets.androidplatform.net/index.html")
        w
    })
}

@Composable fun VillageStrip(vm:TutorModel){
    val id=vm.session.courseId
    val e=vm.book.classes.find{it.course.id==id}?:return
    val v=vm.town
    val t=v.read(id)
    val d=e.day()
    Row(Modifier.fillMaxWidth().background(lilac).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
        Small(if(d.done)"수업 완료 · 오늘 몬 "+t.earned+" · 땅 "+t.land+" · ♥ "+v.balance else "목표 "+d.report.progress+"/"+d.quantity+"  ·  ♥ "+v.balance+"  ·  오늘 몬 "+t.earned+"/3",ink,Modifier.weight(1f))
        Word("문제",14,20,600,webAccent,Modifier.clickable{v.challenge=id}.padding(6.dp))
        Word("마을 보기",14,20,600,webAccent,Modifier.clickable(enabled=!vm.busy){vm.seeTown(id)}.padding(6.dp))
    }
}

@Composable fun VillageChallenge(vm:TutorModel){
    val v=vm.town
    val id=v.challenge
    val e=vm.book.classes.find{it.course.id==id}?:return
    val scope=rememberCoroutineScope()
    var result by remember(id){mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var answer by remember(id){mutableStateOf("")}
    val t=v.read(id)
    val q=if(vm.screen==Screen.Reader&&vm.reader.phrase(vm.reader.focus)!=null&&!v.offline)null else vm.data.quizzes.firstOrNull{(it.id.substringBefore(":")==id||it.course==e.course.name)&&it.id !in t.solved}
    val r=vm.reader
    val phrase=if(vm.screen==Screen.Reader)r.phrase(r.focus)?.text.orEmpty() else ""
    Sheet("몬에게 설명하기",{v.challenge=""}){
        Small("정답을 확인하면 몬이 정착해요. 같은 문제는 한 번만, 하루 수업당 최대 3마리예요.")
        fun submit(index:Int){
            if(busy)return
            busy=true
            val card=if(phrase.isNotEmpty())BookCard(r.book?.id,r.page+1,phrase) else null
            scope.launch{
                try{
                    val next=if(v.offline){
                        if(q==null||q.answer!=index){result="다시 생각해 보세요. "+q?.explanation.orEmpty();return@launch}
                        val fresh=v.read(id)
                        if(q.id in fresh.solved||fresh.earned>=3)return@launch
                        fresh.copy(count=fresh.count+1,earned=fresh.earned+1,solved=fresh.solved+q.id).also{v.saveLocal(id,it)}
                    }else v.request(id,"grade",mapOf("qid" to (q?.id?:""),"index" to index,"question" to phrase,"answer" to answer))
                    if(next.earned<=t.earned){result="아직 통과하지 못했어요. 풀이와 이유를 확인해 주세요.";return@launch}
                    if(card!=null)v.rememberPlace(id,next.solved.last(),card)
                    result="몬 한 마리가 마을로 갔어요! "+q?.explanation.orEmpty()
                    answer=""
                    val d=e.day()
                    if(!d.done&&next.earned>d.report.progress)vm.updateDay(id,d.copy(report=d.report.copy(progress=minOf(next.earned,d.quantity),status="waiting",feedback="문제 통과 · 이해 확인이 남았어요.")))
                }catch(x:Exception){result=x.message.orEmpty()}
                finally{busy=false}
            }
        }
        if(result.isNotEmpty())Para(result,modifier=Modifier.padding(vertical=12.dp))
        if(t.earned>=3)Heading("오늘 몬 3마리가 모두 정착했어요.",16)
        else if(q!=null){
            Heading(q.question,18)
            q.choices.forEachIndexed{i,s->Choice({submit(i)}){Para(s)}}
        }else if(phrase.isNotEmpty()&&!v.offline){
            Para(phrase);Field(answer,{answer=it},hint="답과 풀이를 적어 주세요",limit=1000)
            Btn("채점 받기",enabled=!busy&&answer.isNotBlank()){submit(-1)}
        }else{
            Small(if(v.offline)"연습용 채점 문항이 없어요. 교재 서술형 채점은 마을 서버 연결이 필요해요." else "수업 교재에서 문제 문장을 선택한 다음 풀이를 제출해 주세요.")
            Btn("수업으로 이동"){v.challenge="";if(vm.screen!=Screen.Reader)vm.lesson(e)}
        }
    }
}
