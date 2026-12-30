package com.hitel.ssam

// 웹 용돈미션 (home-review/weekly/mission.js, mission.css, main-theme.css)의 화면과 창
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.google.gson.Gson
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MCourse(val key:String,val subject:String,val teacher:String,val title:String,val doneDates:List<String> = emptyList())
private data class Shown(val id:Int,val subject:String,val teacher:String,val title:String)

private val builtin=listOf(
    Shown(0,"대수","수리","수열 기출 집중 분석"),Shown(1,"영어","리듬","빈칸 추론과 문장 삽입"),Shown(2,"문학","글빛","현대시 표현법과 감상"),
    Shown(3,"대수","수리","삼각함수의 그래프와 주기"),Shown(4,"물리학","탐구","행성의 운동"),Shown(5,"정보","코딩","파이썬 알고리즘"))
private val personNames=listOf("엄마","아빠","할머니","할아버지","이모","삼촌","보호자")
private val term=mapOf("wait" to "답장 대기","ok" to "약속 완료","no" to "거절","offer" to "변경 제안","sent" to "수령 확인 필요","due" to "지급 대기","paid" to "수령 완료")
private val phaseName=mapOf("new" to "시작 전","pending" to "약속 조율 중","warm" to "시작 대기","active" to "진행 중","paused" to "잠시 쉬는 중","won" to "목표 달성","lost" to "목표 미달","ended" to "약속 종료")
private fun won(n:Int)="%,d원".format(n)
private fun valid(n:Int?)=n!=null&&n in 1..1_000_000
private val warnBack=Color(0xFFFCEEEE)
private val warnInk=Color(0xFFAC2835)

@Composable fun Missions(vm:TutorModel){
    var who by rememberSaveable{mutableStateOf("")}
    var asking by remember{mutableStateOf(false)}
    LaunchedEffect(Cloud.signedIn){while(Cloud.signedIn){MissionCloud.pull();delay(15000)}}
    val help=MissionCloud.helping.find{it.id==who}
    if(help!=null)key(help.id){MissionBoard(emptyList(),help=help,onExit={who=""})}
    else MissionBoard(
    vm.book.classes.map{e->MCourse(e.course.id,e.course.subject,e.plan.teacher,e.course.name,e.days.filter{it.done}.map{it.date})},
    onClasses={vm.openClasses(it)},onNav={WeekNav(vm)},onMenu={vm.explore.menu=true},startGroup=vm.missionGroup,startPage=vm.missionPage,vm=vm,top={
        MissionCloud.helping.forEach{h->Row(Modifier.fillMaxWidth().padding(bottom=10.dp).clip(RoundedCornerShape(8.dp)).background(webTint).clickable{who=h.id}.testTag("help").padding(horizontal=14.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Word("${h.student} 학생 응원하기",15,22,700);Sub(helpLine(h),0)};Glyph("chev",webAccent,17.dp)}}
        WeekCard(vm)
        if(LOGIN||Cloud.signedIn)Box(Modifier.padding(bottom=10.dp).testTag("parent-code")){LinkText(if(MissionCloud.helping.isEmpty())"부모님이신가요? 초대 코드 넣기 ›" else "다른 학생 초대 코드 넣기 ›"){if(Cloud.signedIn)asking=true else vm.loginSheet=true}}
    })
    if(asking)CodeSheet("학생이 보낸 초대 코드","학생의 용돈미션 화면에 있는 8자리 코드예요. 부모님 계정으로 로그인한 폰에서 넣어 주세요.",{asking=false}){c->if(MissionCloud.join(c))"" else MissionCloud.note}
}
/** 이번 주에 한 일. 조르기는 메신저로 보낸다. 서버가 없어도 된다 */
@Composable private fun WeekCard(vm:TutorModel){
    val c=androidx.compose.ui.platform.LocalContext.current;val from=Week.monday()
    val days=vm.book.classes.flatMap{it.days}.filter{it.date>=from&&it.report.progress>0}
    val on=days.map{it.date}.distinct().size;val solved=days.sumOf{it.report.progress};val mons=Town.book.mons.count{it.day>=from&&it.lesson.isNotEmpty()}
    if(solved==0)return
    Column(Modifier.padding(bottom=12.dp).fillMaxWidth().background(Color(0xFFFFF8E6),RoundedCornerShape(16.dp)).padding(16.dp).testTag("week-card")){
        Word("이번 주에 한 일",17,25,700);Para("공부 ${on}일 · 맞힌 문제 ${solved}개 · 새로 온 몬 ${mons}마리",15,23,modifier=Modifier.padding(top=4.dp,bottom=12.dp))
        Btn("용돈 조르기",Modifier.testTag("ask-week")){sendText(c,"이번 주에 공부를 ${on}일 했고 문제를 ${solved}개 맞혔어요! 용돈 주시면 안 돼요? 🙏")}
    }
}
private fun helpLine(h:Help):String{
    val p=h.state.people.find{it.id==h.pid}?:return "끝난 약속"
    val due=h.state.history.flatMap{it.pay}.count{it.pid==h.pid&&it.status=="due"}
    return when{due>0->"보낼 용돈이 ${due}건 있어요";p.status=="wait"&&h.state.phase !in listOf("won","lost","ended","new")->"답장을 기다리고 있어요";h.state.change!=null||Week.openIssues(h.state).isNotEmpty()->"확인할 요청이 있어요";h.state.phase=="active"->"이번 주 약속이 진행 중이에요";else->"${phaseName[h.state.phase]}"}
}

// ---------- 화면 부품 ----------
@Composable private fun Sub(text:String,top:Int=5,modifier:Modifier=Modifier,color:Color=webMuted){Para(text,13,21,400,color,modifier.padding(top=top.dp))}
@Composable private fun LinkText(text:String,modifier:Modifier=Modifier,onClick:()->Unit){Word(text,13,22,600,webAccent,modifier.clickable(onClick=onClick).padding(vertical=5.dp))}
@Composable private fun Tag(text:String,modifier:Modifier=Modifier){
    Box(modifier.background(webTint,RoundedCornerShape(4.dp)).padding(horizontal=6.dp,vertical=2.dp)){Word(text,12,18,600,Color(0xFF276452))}
}
@Composable private fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.padding(vertical=14.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp),content=content)
}
@Composable private fun Note(text:String){Para(text,14,21,400,webInk,Modifier.padding(vertical=14.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp))}
@Composable private fun Caption(title:String,first:Boolean=false,trailing:@Composable ()->Unit={})=Title(title,first,trailing)
@Composable private fun Meter(percent:Int){
    Box(Modifier.padding(top=11.dp,bottom=8.dp).fillMaxWidth().height(6.dp).background(Color(0xFFE7E7E7),RoundedCornerShape(5.dp))){
        Box(Modifier.fillMaxWidth(percent.coerceIn(0,100)/100f).fillMaxHeight().background(webAccent,RoundedCornerShape(5.dp)))
    }
}
@Composable private fun MenuRow(text:String,value:String="",icon:String="",compact:Boolean=false,onClick:()->Unit){
    Column(Modifier.fillMaxWidth().clickable(onClick=onClick)){
        Row(Modifier.fillMaxWidth().heightIn(min=if(compact)42.dp else 54.dp).padding(vertical=if(compact)9.dp else 15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(icon.isNotEmpty())Glyph(icon,webAccent)
            Para(text,15,22,500,modifier=Modifier.weight(1f))
            if(value.isNotEmpty())Word(value,13,20,500,webAccent)
            Glyph("chev",Color(0xFF888888),17.dp)
        }
        HorizontalDivider(thickness=1.dp,color=webRule)
    }
}
@Composable private fun Chips(items:List<String>,selected:Int,onPick:(Int)->Unit){
    Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        items.forEachIndexed{i,label->
            val on=i==selected
            Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(5.dp)).background(if(on)webTint else Color.White)
                .border(1.dp,if(on)webAccent else webEdge,RoundedCornerShape(5.dp)).clickable{onPick(i)},contentAlignment=Alignment.Center){
                Word(label,13,20,if(on)600 else 500,if(on)webAccent else webInk)
            }
        }
    }
}
@Composable private fun Avatar(name:String,i:Int){
    Box(Modifier.size(41.dp).background(if(i%3==2)Color(0xFFFFF1DE) else webTint,CircleShape),contentAlignment=Alignment.Center){
        Word(name.take(1),15,22,600,if(i%3==2)Color(0xFF955316) else Color(0xFF276452))
    }
}
@Composable private fun MoneyField(value:String,onChange:(String)->Unit){
    val shown=value.toIntOrNull()?.let{"%,d".format(it)}?:value
    Row(Modifier.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        // 커서가 늘 끝에 있게 한다(쉼표가 끼어들어도 숫자 순서가 섞이지 않도록)
        BasicTextField(TextFieldValue(shown,TextRange(shown.length)),{v->onChange(v.text.filter(Char::isDigit).take(7))},Modifier.weight(1f).testTag("cash"),
            singleLine=true,textStyle=webStyle(20,26,700,webInk).copy(textAlign=TextAlign.End),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
            decorationBox={inner->Box(Modifier.fillMaxWidth().heightIn(min=44.dp).border(1.dp,webEdge,RoundedCornerShape(5.dp)).padding(horizontal=12.dp,vertical=8.dp),contentAlignment=Alignment.CenterEnd){inner()}})
        Word("원",15,22,600)
    }
}
@Composable private fun Memo(label:String,value:String,onChange:(String)->Unit,tag:String){
    Para(label,15,22,600,modifier=Modifier.padding(top=17.dp,bottom=6.dp))
    BasicTextField(value,{onChange(it.take(140))},Modifier.fillMaxWidth().testTag(tag),textStyle=webStyle(16,22,400,webInk),minLines=3,
        decorationBox={inner->Box(Modifier.fillMaxWidth().border(1.dp,webEdge,RoundedCornerShape(5.dp)).padding(horizontal=12.dp,vertical=10.dp)){inner()}})
}
// 배너: .welcome
@Composable private fun Hero(label:String,title:String,detail:String=""){
    Box(Modifier.fillMaxWidth().heightIn(min=132.dp).clip(RoundedCornerShape(8.dp)).background(webTint)){
        Canvas(Modifier.matchParentSize()){
            val d=size.width*.51f;val left=size.width*1.11f-d;val top=size.height*1.43f-d
            rotate(-15f,Offset(left+d/2,top+d/2)){drawRoundRect(Color(0xFFDEEEE7),Offset(left,top),Size(d,d),CornerRadius(d*.45f))}
        }
        BoxWithConstraints(Modifier.matchParentSize()){
            MissionArt(Modifier.align(Alignment.BottomEnd).padding(bottom=maxHeight*.04f).width(maxWidth*.44f).heightIn(max=maxHeight*.95f))
        }
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.63f).padding(start=16.dp,top=16.dp,bottom=16.dp)){
            Word(label,13,20,600,webAccent)
            Para(title,20,28,700,modifier=Modifier.padding(top=6.dp))
            if(detail.isNotEmpty())Sub(detail)
        }
    }
}

// ---------- 본체 ----------
private sealed interface Box_{
    data object Help:Box_;data object Plan:Box_;data object Custom:Box_;data object Reset:Box_;data object Pause:Box_;data object Stop:Box_
    data object Revise:Box_;data object Restart:Box_;data object Upcoming:Box_;data object NextAnyway:Box_;data object EndBlocked:Box_;data object EndAnyway:Box_
    data object Privacy:Box_;data object NoMissing:Box_
    data class EditPerson(val index:Int):Box_;data class Detail_(val index:Int):Box_;data class Counter(val index:Int):Box_;data class Reject(val index:Int):Box_
    data class Ask(val type:String):Box_;data class Receive(val report:Int,val pay:Int):Box_;data class Thank(val report:Int,val pay:Int):Box_
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun MissionBoard(mine:List<MCourse>,onClasses:(Int)->Unit={},onNav:@Composable ()->Unit={},onMenu:()->Unit={},startGroup:Int=0,startPage:String="missions",vm:TutorModel?=null,help:Help?=null,onExit:()->Unit={},top:@Composable ()->Unit={}){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ssam_extra",Context.MODE_PRIVATE)}
    val gson=remember{Gson()}
    var group by rememberSaveable{mutableIntStateOf(startGroup)}
    // 부모님은 자기에게 온 요청만 본다
    fun seat(h:Help)=h.state.people.filter{!it.inviting}.indexOfFirst{it.id==h.pid}
    var route by rememberSaveable{mutableStateOf(if(help!=null)"support/${seat(help)}" else startPage)}
    // 로그인했으면 부모님이 자기 폰에서 답한다. 이 폰의 부모님 체험 화면은 쓰지 않는다
    val live=help==null&&group==0&&vm!=null&&Cloud.signedIn
    val scope=rememberCoroutineScope()
    var pop by remember{mutableStateOf<Box_?>(null)}
    var draft by remember{mutableStateOf<Change?>(null)}
    var filter by remember{mutableIntStateOf(0)}
    var toast by remember{mutableStateOf("")}
    fun load(g:Int):MissionState=prefs.getString("mission-$g",null)?.let{gson.fromJson(it,MissionState::class.java)}?:Week.sample(g)
    var m by remember(group,help?.rev){mutableStateOf(help?.state?:load(group))}
    fun save(value:MissionState){m=value
        if(help!=null){scope.launch{if(!MissionCloud.reply(help,value)){toast=MissionCloud.note;m=MissionCloud.helping.find{it.id==help.id}?.state?:help.state}};return}
        prefs.edit().putString("mission-$group",gson.toJson(value)).apply()}
    fun change(block:MissionState.()->Unit){val next=m.copyDeep();next.block();save(next)}

    // 내 수업과 참여한 공부방이 미션 후보가 된다
    val rooms=remember{prefs.getString("together",null)?.let{gson.fromJson(it,Rooms::class.java)}?.rooms.orEmpty()}
    fun idOf(state:MissionState,key:String)=webNumber(key)?:6+(state.linked+mine.map{it.key}.filter{it !in state.linked&&webNumber(it)==null}).indexOf(key)
    val shown:List<Shown> = builtin+mine.filter{webNumber(it.key)==null}.map{Shown(idOf(m,it.key),it.subject,it.teacher,it.title)}
    fun course(id:Int)=shown.find{it.id==id}?:m.titles["$id"]?.takeIf{it.size>=3}?.let{Shown(id,it[0],it[1],it[2])}?:Shown(id,"","","지난 수업")
    fun available():List<Int> = if(group!=0)(m.plan.ids+listOf(1,0,2,4)).distinct()
        else (rooms.map{it.course.index}.filter{it in 0..5}+mine.map{idOf(m,it.key)}).distinct()

    // 저장된 상태를 오늘과 수업 기록에 맞춘다
    LaunchedEffect(group,mine,m.phase,m.week,m.moves,m.issues){
        if(help!=null)return@LaunchedEffect
        val next=m.copyDeep()
        mine.forEach{if(webNumber(it.key)==null&&it.key !in next.linked)next.linked.add(it.key)}
        if(group==0&&next.phase=="new"){
            next.plan.source="learning"
            val open=(rooms.map{it.course.index}.filter{it in 0..5}+mine.map{idOf(next,it.key)}).distinct()
            next.plan.ids=if(next.picked)next.plan.ids.filter{it in open} else open.take(3)
        }
        Week.sync(next)
        if(group==0&&next.phase=="active"){
            for(t in Week.roll(next)){
                val c=mine.find{idOf(next,it.key)==t.id}
                if(c!=null&&(Week.add(next.week,t.day.toLong()) in c.doneDates||Week.add(next.week,t.due.toLong()) in c.doneDates))next.progress[t.key]=Prog(1,true)
            }
        }
        if(live){
            next.people.forEach{if(it.id.isEmpty())it.id=uid()}
            for(i in next.plan.ids)shown.find{it.id==i}?.let{c->next.titles["$i"]=listOf(c.subject,c.teacher,c.title,mine.find{idOf(next,it.key)==i}?.key.orEmpty())}
            Week.recheck(next)
        }
        if(gson.toJson(next)!=gson.toJson(m))save(next)
    }
    // 서버와 맞춘다. 올리지 않은 것이 없으면 서버의 것을 받고, 있으면 올린다
    if(live)LaunchedEffect(m,MissionCloud.rev){
        delay(500)
        fun sent()=prefs.getString("mission-sent","").orEmpty()
        fun put(s:MissionState){prefs.edit().putString("mission-sent",gson.toJson(s)).putInt("mission-rev",MissionCloud.rev).apply();if(gson.toJson(s)!=gson.toJson(m))save(s)}
        if(MissionCloud.rev==0&&!MissionCloud.pull())return@LaunchedEffect
        val now=gson.toJson(m);val there=MissionCloud.mine
        val dirty=now!=sent()&&!(sent().isEmpty()&&m.phase=="new"&&!m.picked)
        if(there!=null&&MissionCloud.rev!=prefs.getInt("mission-rev",0)&&!dirty){put(there);return@LaunchedEffect}
        if(!dirty||there==null&&m.phase=="new")return@LaunchedEffect
        val seen=MissionCloud.rev
        if(MissionCloud.push(m,vm)){if(gson.toJson(m)==now)MissionCloud.mine?.let(::put) else prefs.edit().putString("mission-sent",now).putInt("mission-rev",MissionCloud.rev).apply()}
        else if(MissionCloud.rev!=seen){MissionCloud.mine?.let(::put);toast="약속이 그 사이에 바뀌어 새로 불러왔어요."}
        else{toast=MissionCloud.note;delay(12000);if("공부 기록" in MissionCloud.note)save(m.copyDeep())}
    }
    LaunchedEffect(toast){if(toast.isNotEmpty()){delay(2600);toast=""}}

    val parts=route.split("/")
    var page=parts[0]
    val arg=parts.getOrNull(1)?.toIntOrNull()
    val arg2=parts.getOrNull(2)?.toIntOrNull()
    fun go(to:String){
        if(help!=null&&!to.startsWith("support")&&!to.startsWith("pay")){if(page=="pay"){pop=null;route="support/${seat(help)}"}else onExit();return}
        if(route=="add"&&to!="add")change{people=people.filter{!it.inviting}.toMutableList()}
        if(to.startsWith("records"))filter=0
        if(to=="edit")draft=null
        pop=null;route=to
    }
    fun close(){pop=null}
    fun hub(){close();onClasses(group)}
    // 화면의 뒤로와 폰의 뒤로가 같은 곳으로 간다
    fun up(p:String)=when(p){"edit","add"->"promise";"report"->"records";"support","pay"->"family";else->"missions"}
    BackHandler(route!="missions"){go(up(page))}

    // 주소를 화면으로 고른다 (웹 render와 같은 순서)
    val lead=m.people.firstOrNull()
    if(page=="report"&&m.history.getOrNull(arg?:-1)==null)page="records"
    if(live&&page in listOf("family","support","pay"))page="missions"
    if(page=="edit"&&!(m.phase in listOf("active","warm","paused")&&lead?.once!=true))page="missions"
    if(page=="invite"&&!(m.phase=="new"&&m.plan.ids.isNotEmpty()))page="missions"
    if(page=="add"&&m.phase !in listOf("pending","warm","active"))page="missions"
    if(page=="support"&&(m.people.filter{!it.inviting}.getOrNull(arg?:-1)==null||m.phase in listOf("new","ended")))page="family"
    if(page=="pay"&&m.history.getOrNull(arg?:-1)?.pay?.getOrNull(arg2?:-1)==null)page="family"
    val planning=(page=="missions"&&m.phase=="new")||(page=="promise"&&m.phase=="new")||page=="edit"
    val conf:Agreement=if(page=="edit")(draft?.plan?:Agreement(m.plan.ids,m.plan.level,m.plan.mode,m.plan.source)) else m.plan
    val amount=if(page=="edit")(draft?.amount?:lead?.amount?:10000) else lead?.amount?:10000
    fun setPlan(ids:List<Int> = conf.ids,money:Int=amount){
        if(page=="edit")draft=Change(money,Agreement(ids,conf.level,conf.mode,conf.source))
        else change{if(ids!=plan.ids){plan.ids=ids;picked=true};people.firstOrNull()?.amount=money}
    }
    fun endWeek(){
        if(Week.openIssues(m).isNotEmpty())pop=Box_.EndBlocked
        else if(Week.percent(Week.roll(m))!=100)pop=Box_.EndAnyway
        else{change{Week.settle(this)};go("missions")}
    }
    fun startOver(){
        draft=null;filter=0;val past=m.history
        save(MissionState(linked=m.linked).also{it.history=past;if(live&&m.people.isNotEmpty())it.people=m.people.map{p->Person(p.name,p.amount,p.once,id=p.id)}.toMutableList()});go("missions")
    }

    @Composable fun PlanSummary(plan:Agreement){
        Para(plan.ids.joinToString(" · "){course(it).title},15,22,700)
        Sub("월~일 · 각 담당 쌤이 정한 하루 필수 목표 달성")
    }
    @Composable fun PersonRow(p:Person,i:Int,edit:Boolean=false){
        Column(Modifier.fillMaxWidth().clickable{pop=if(edit)Box_.EditPerson(i) else Box_.Detail_(i)}){
            Row(Modifier.fillMaxWidth().padding(vertical=15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Avatar(p.name,i)
                Column(Modifier.weight(1f)){
                    Row(verticalAlignment=Alignment.CenterVertically){Word(p.name,15,22,700);if(i==0)Tag("대표",Modifier.padding(start=4.dp))}
                    Sub(if(p.once)"한 주만" else "매주 달성할 때",0)
                }
                Column(horizontalAlignment=Alignment.End){Word(won(p.amount),14,22,700);if(!edit)Word(term[p.status]?:"",13,20,400,webMuted)}
                Glyph(if(edit)"edit" else "chev",Color(0xFF888888),17.dp)
            }
            HorizontalDivider(thickness=1.dp,color=webRule)
        }
    }
    @Composable fun ParentAccess(){
        if(live){
            if(m.phase!="new"&&m.phase!="ended")Column(Modifier.padding(vertical=14.dp).fillMaxWidth().border(1.dp,webRule,RoundedCornerShape(8.dp)).padding(14.dp)){
                Word("부모님과 연결",15,22,600)
                m.people.filter{!it.inviting}.forEach{p->
                    val l=MissionCloud.links.find{it.pid==p.id}
                    Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){Word(p.name,15,22,600);Sub(when{l==null->"초대 코드를 만드는 중이에요";l.linked->"${l.name}님과 연결됐어요";else->"초대 코드 "+shown(l.code)},0,Modifier.testTag("invite-code"))}
                        if(l!=null&&!l.linked)LinkText("보내기"){sendText(context,"쌤 용돈미션 초대장이에요. 쌤 마을 앱에 로그인하고 용돈미션에서 이 코드를 넣어 주세요: "+shown(l.code))}
                        else if(l!=null)LinkText("연결 끊기"){scope.launch{MissionCloud.unlink(MissionCloud.id,p.id)}}
                    }
                }
                Sub(MissionCloud.note.ifEmpty{"부모님은 부모님 폰에서 답해요. 답장은 이 화면을 열면 보여요."})
            }
            return
        }
        if(m.phase=="new"){
            Row(Modifier.fillMaxWidth().padding(top=8.dp).heightIn(min=40.dp).clickable{go("family")},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Glyph("people",webAccent,16.dp);Word("부모님 페이지 미리보기",13,20,600,webAccent);Spacer(Modifier.weight(1f));Tag("임시 체험");Glyph("chev",Color(0xFF888888),17.dp)
            }
            return
        }
        val waiting=if(m.phase !in listOf("ended","won","lost"))m.people.indexOfFirst{it.status=="wait"&&!it.inviting} else -1
        Column(Modifier.padding(vertical=14.dp).fillMaxWidth().border(1.dp,webRule,RoundedCornerShape(8.dp)).padding(14.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Glyph("people",webAccent,18.dp);Word("부모님 페이지",15,22,600);Spacer(Modifier.weight(1f));Tag("임시 체험")
            }
            Sub(if(waiting>=0)"부모님 화면에서 학습 조건을 확인하고 승인·변경·거절할 수 있어요." else "부모님 화면에서 후원 약속과 용돈 지급 내역을 확인할 수 있어요.")
            Row(Modifier.padding(top=10.dp).fillMaxWidth().heightIn(min=44.dp).clip(RoundedCornerShape(5.dp)).background(webTint).border(1.dp,webAccent,RoundedCornerShape(5.dp))
                .clickable{go(if(waiting>=0)"support/$waiting" else "family")},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                Word(if(waiting>=0)"부모님 승인 페이지 열기" else "부모님 페이지 열기",15,22,600,webAccent);Spacer(Modifier.width(6.dp));Glyph("chev",webAccent,16.dp)
            }
            if(waiting>=0&&m.people.size>1)Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){LinkText("전체 후원자 보기"){go("family")}}
            Para("같은 브라우저에서만 요청과 승인 기록이 연결돼요.",12,19,400,webMuted,Modifier.padding(top=5.dp))
        }
    }
    @Composable fun DateStrip(){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
            Week.days.forEachIndexed{i,d->
                val a=Week.roll(m).filter{it.due==i}
                val complete=a.isNotEmpty()&&Week.percent(a)==100
                val current=i==m.day;val behind=!complete&&!current&&i<m.day
                Column(Modifier.weight(1f).clickable{onClasses(group)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Word(d,13,20,if(current)600 else 500,if(current)webAccent else webMuted)
                    Box(Modifier.size(29.dp).background(if(complete)webAccent else if(behind)warnBack else Color.White,CircleShape)
                        .then(if(current&&!complete)Modifier.border(1.dp,webAccent,CircleShape) else Modifier),contentAlignment=Alignment.Center){
                        if(complete)Glyph("ok",Color.White,18.dp)
                        else Word(if(a.isEmpty())"–" else Week.add(m.week,i.toLong()).takeLast(2).toInt().toString(),14,20,600,if(behind)warnInk else if(current)webAccent else webMuted)
                    }
                }
            }
        }
    }
    @Composable fun CourseWrap(finished:Boolean){
        if(group==0||m.part%4!=3)return
        val results=m.history.filter{it.week<m.week}.take(3)
        val count=results.count{it.ok}+if(finished&&m.phase=="won")1 else 0
        Panel{
            Para(if(finished)"4주 학습 결과" else "4주 과정 · 마지막 주",16,23,600)
            Sub((if(finished)"4주 중 ${count}주 목표 달성" else "지난 3주 중 ${count}주 목표 달성")+" · "+Week.fmt(Week.add(m.week,-21))+" ~ "+Week.fmt(Week.add(m.week,6)))
            Meter(count*25)
            Sub(if(finished)"다음 주에는 같은 강좌의 새로운 문제로 연습해요." else "이번 주를 마치면 4주간의 결과를 함께 확인할 수 있어요.")
            LinkText("주차별 결과 보기"){go("records")}
        }
    }
    @Composable fun Payments(r:Report,index:Int){
        r.pay.forEachIndexed{j,p->
            Column(Modifier.fillMaxWidth().padding(vertical=9.dp)){
                Detail(p.name+" · "+term[p.status],won(p.amount))
                if(p.message.isNotEmpty())Sub(p.message)
                when{
                    p.status=="sent"->Btn("입금 확인하기",Modifier.padding(vertical=10.dp),"light"){pop=Box_.Receive(index,j)}
                    p.status=="due"->if(p.reminded)Sub("알림 요청을 남겼어요.") else LinkText("다시 알려드리기"){change{history[index].pay[j].reminded=true}}
                    p.thanks.isNotEmpty()->Sub("내 답장 · "+p.thanks)
                    else->LinkText("감사 인사 남기기"){pop=Box_.Thank(index,j)}
                }
            }
            HorizontalDivider(thickness=1.dp,color=webRule)
        }
    }
    @Composable fun ProgressRows(ids:List<Int>,done:List<Boolean>){
        ids.distinct().forEach{id->val own=ids.indices.filter{ids[it]==id};Detail(course(id).title,"${own.count{done[it]}} / ${own.size}회")}
    }
    @Composable fun StudentReturn(){
        if(help!=null)return
        Row(Modifier.padding(bottom=8.dp).heightIn(min=36.dp).clickable{go("missions")},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
            Glyph("back",webAccent,16.dp);Word("학생 용돈미션으로 돌아가기",13,20,600,webAccent)
        }
    }
    // 웹 display(): 머리말 · 본문 · 아래 실행줄 · 하단 메뉴
    @Composable fun Frame(title:String,back:String="",right:@Composable ()->Unit={},tabs:Boolean=false,nav:Boolean=true,
        bar:(@Composable ColumnScope.()->Unit)?=null,body:@Composable ColumnScope.()->Unit){
        Column(Modifier.fillMaxSize().background(Color.White)){
            TopBar(title,if(back.isEmpty())null else {{go(back)}}){
                right();Spacer(Modifier.width(4.dp))
                HeaderIcon("help","도움말과 목업 안내"){pop=Box_.Help}
                if(back.isEmpty())MenuButton{onMenu()} else Spacer(Modifier.width(8.dp))
            }
            key(page){
                Column(Modifier.weight(1f).fillMaxWidth().testTag("mission").verticalScroll(rememberScrollState())){
                    if(tabs){
                        val names=listOf("missions" to "내 용돈","promise" to "약속","records" to "용돈 내역")
                        Tabs(names.map{it.second},names.indexOfFirst{it.first==page}){go(names[it].first)}
                    }
                    Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=16.dp,bottom=24.dp)){if(help==null&&group==0&&back.isEmpty())top();body()}
                }
            }
            if(bar!=null){
                HorizontalDivider(thickness=1.dp,color=webRule)
                Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=10.dp,bottom=12.dp),horizontalAlignment=Alignment.CenterHorizontally,content=bar)
            }
            if(nav)onNav()
        }
    }
    @Composable fun Summary(left:String,right:@Composable ()->Unit){
        Row(Modifier.fillMaxWidth().padding(bottom=9.dp),verticalAlignment=Alignment.CenterVertically){Word(left,13,20,500,webMuted);Spacer(Modifier.weight(1f));right()}
    }
    @Composable fun Steps(n:Int){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            repeat(2){Box(Modifier.size(17.dp,4.dp).background(if(it<n)webAccent else webRule,RoundedCornerShape(4.dp)))}
            Word("$n / 2",12,18,600,webAccent,Modifier.padding(start=5.dp))
        }
    }

    @Composable fun PlanningPage(){
        val edit=page=="edit"
        Frame(if(edit)"다음 주 용돈 약속" else "용돈미션",back=if(edit)"promise" else "",right={if(!edit)Steps(1)},nav=!edit,bar={
            Summary("${conf.ids.size}개 수업"){
                Row(Modifier.clickable{pop=Box_.Custom},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Word("주 "+won(amount),15,22,700,webAccent);Glyph("edit",webAccent,16.dp)
                }
            }
            Btn(if(edit)"변경 요청하기" else "후원자 고르기",Modifier.testTag("primary")){
                if(group==0&&conf.ids.any{it !in available()})toast="진행 중인 수업을 다시 선택해 주세요."
                else if(conf.ids.isEmpty())toast="수업을 하나 이상 선택해 주세요."
                else if(edit){val wanted=Change(amount,conf);change{this.change=wanted;changeReply=""};draft=null;go("promise")}
                else go("invite")
            }
        }){
            if(edit)Note("대표 후원자가 승인하면 다음 주부터 적용돼요.")
            else{Hero("우리 가족의 주간 약속","공부한 만큼 쌓이는\n이번 주 용돈","나의 수업에서 마친 목표를 여기에 반영해요.");ParentAccess()}
            Caption("약속에 포함할 수업"){LinkText("내 쌤들 ›"){onClasses(group)}}
            val options=available()
            options.forEach{id->
                val c=course(id);val on=id in conf.ids
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if(on)webTint else Color.White)
                    .then(if(on)Modifier.border(1.dp,webAccent,RoundedCornerShape(8.dp)) else Modifier)
                    .clickable{setPlan(if(on)conf.ids-id else conf.ids+id)}.padding(horizontal=8.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Thumb(id);Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)){Sub(c.teacher+"쌤 · "+c.subject,0);Para(c.title,16,23,600)}
                }
                if(!on)HorizontalDivider(thickness=1.dp,color=webRule)
            }
            if(options.isEmpty())Btn("먼저 공부할 쌤 선택하기"){onClasses(group)}
            Sub("동의한 수업의 하루 목표를 월요일부터 일요일까지 마치면 지급을 요청해요. 추가 질문과 자유 복습은 제외해요.")
            LinkText("나의 수업에서 계획 보기"){onClasses(group)}
            Caption("주간 약속 금액"){LinkText("직접 입력"){pop=Box_.Custom}}
            val money=listOf(5000,10000,20000)
            Chips(money.map(::won),money.indexOf(amount)){setPlan(money=money[it])}
            if(m.history.isNotEmpty())MenuRow("지난 기록"){go("records")}
        }
    }
    @Composable fun InvitePage(addOnly:Boolean){
        val people=if(addOnly)m.people.withIndex().filter{it.value.inviting} else m.people.withIndex().toList()
        Frame(if(addOnly)"후원자 추가" else "용돈 조르기",back=if(addOnly)"promise" else "missions",right={if(!addOnly)Steps(2)},nav=false,bar={
            Summary("${people.size}명에게 요청"){Word(won(people.sumOf{it.value.amount}),15,22,700)}
            Btn(if(people.size==1)people[0].value.name+"에게 요청하기" else "용돈 요청하기",Modifier.testTag("primary")){
                if(addOnly&&m.people.none{it.inviting})toast="후원자를 추가해 주세요."
                else{
                    change{
                        this.people.forEach{if(it.inviting||!addOnly){it.note=note};it.inviting=false}
                        if(phase=="new"){if(group==0)plan.source="learning";phase="pending"}
                    }
                    pop=null;route=if(addOnly)"promise" else "missions";toast=if(live)"아래의 초대 코드를 보내 주세요." else "이 기기의 가족 후원함에 저장했어요."
                }
            }
        }){
            Panel{PlanSummary(m.plan);LinkText("달성 조건 확인"){pop=Box_.Plan}}
            Caption("누구에게 부탁할까요?"){LinkText("＋ 추가"){pop=Box_.EditPerson(-1)}}
            people.forEach{PersonRow(it.value,it.index,true)}
            if(people.isEmpty())Btn("후원자 선택",kind="light"){pop=Box_.EditPerson(-1)}
            Sub("첫 후원자가 학습 조건을 확인해요. 추가 후원자는 각자 금액과 횟수를 정할 수 있어요.")
            Memo("함께 보낼 말",m.note,{value->change{note=value}},"letter")
            LinkText("쌤에게 문장 추천받기"){change{note=plan.ids.joinToString("·"){course(it).subject}+" 수업에서 쌤과 정한 목표를 일주일 동안 마칠게요. 용돈으로 응원해 주세요!"}}
            Note(if(live)"주중에 승인하면 다음 월요일부터 시작해요. 요청하면 부모님께 보낼 초대 코드가 나와요. 부모님은 부모님 폰에 앱을 깔고 로그인해서 답해요." else "주중에 승인하면 다음 월요일부터 시작해요. 요청하면 학생 화면에 부모님 승인 페이지 링크가 나타나요. 같은 브라우저에서만 체험할 수 있어요.")
        }
    }
    @Composable fun DashboardPage(){
        val p=m.people.firstOrNull()?:Person()
        val all=m.people.filter{!it.inviting}
        val last=m.history.firstOrNull()
        val approved=Week.approved(m)
        val offered=all.indexOfFirst{it.status=="offer"}
        var bar:(@Composable ColumnScope.()->Unit)?=null
        var body:@Composable ColumnScope.()->Unit
        if(m.phase=="pending"){
            body={
                Hero("주간 약속 · "+won(Week.total(all)),if(offered>=0)"새 조건이 왔어요" else if(p.status=="no")"다시 정해 볼까요?" else "답장을 기다려요",
                    if(p.status=="no")"조건을 바꿔 다시 요청할 수 있어요." else "대표 후원자가 승인하면 시작해요.")
                ParentAccess()
                Caption("후원자 답장"){LinkText("후원자 추가"){go("add")}}
                all.forEachIndexed{i,x->PersonRow(x,i)}
                Panel{PlanSummary(m.plan);LinkText("달성 조건 확인"){pop=Box_.Plan}}
                Note(m.note)
            }
            bar={
                if(offered>=0)Btn("변경 조건 확인하기"){pop=Box_.Detail_(offered)}
                else if(p.status=="no")Btn("신청 내용 수정하기"){pop=Box_.Revise}
                else Btn("요청 내용 보기",kind="light"){go("promise")}
            }
        }else if(m.phase=="warm"){
            body={
                Hero("승인 완료 · "+won(Week.total(approved)),Week.fmt(m.week)+" 월요일에 시작해요","시작 전 연습은 지급 조건에 포함되지 않아요.")
                Panel{PlanSummary(m.plan)}
                Detail("첫 지급 요청일",Week.fmt(Week.add(m.week,6))+" 일요일")
            }
            bar={Btn("나의 수업 보기"){onClasses(group)}}
        }else if(m.phase=="paused"){
            body={Hero("약속 일시정지","쉬어 가는 중이에요",m.reason.ifEmpty{"이번 주에는 지급 요청을 쉬어요."});Panel{PlanSummary(m.plan)}}
            bar={Btn("다음 월요일부터 다시 시작"){change{
                phase="warm";week=Week.add(week,7);if(week<=today())week=Week.add(Week.monday(),7);day=0;progress=mutableMapOf();moves=mutableMapOf();issues=mutableListOf()
            }}}
        }else if(m.phase=="ended"){
            body={Hero("약속 종료","한 주를 마쳤어요","새로운 약속을 시작할 수 있어요.");MenuRow("지난 학습과 용돈 내역"){go("records")}}
            bar={Btn("새 약속 만들기"){startOver()}}
        }else if((m.phase=="won"||m.phase=="lost")&&last!=null){
            val waiting=last.pay.filter{it.status!="paid"}
            val upcoming=approved.filter{!it.once}.sumOf{if(m.next!=null&&it===m.people.firstOrNull())m.next!!.amount else it.amount}
            val again=approved.any{!it.once}
            body={
                Hero(Week.span(m.week)+" · ${last.percent}%",if(last.ok)(if(waiting.isNotEmpty())"약속을 지켰어요!" else "용돈을 받았어요!") else "이번 주는 아쉬워요",
                    if(last.ok)(if(waiting.isNotEmpty())"받을 용돈 "+won(Week.totalPay(waiting)) else "수령 완료 "+won(Week.totalPay(last.pay))) else "남은 과제가 있어 지급 요청은 없어요.")
                MenuRow("이번 주 학습 결과","${last.percent}%","chart"){go("report/0")}
                CourseWrap(true)
                Payments(last,0)
                if(!last.ok)MenuRow("누락된 기록 확인 요청"){pop=Box_.Ask("record")}
                if(Week.openIssues(m).isNotEmpty())Note("후원자가 기록을 확인하고 있어요.")
                if(again)Panel{Para("다음 주에도 이어져요",16,23,600);Sub("월요일부터 반복 후원 "+won(upcoming)+"으로 시작해요.");LinkText("다음 주 약속 보기"){pop=Box_.Upcoming}}
                else Note("이번 주만 후원하는 약속이 끝났어요.")
                ParentAccess()
            }
            bar={Btn(if(again)"다음 주 시작하기" else "새 약속 만들기"){
                if(Week.openIssues(m).isNotEmpty())toast="대표 후원자의 확인을 기다리고 있어요."
                else if(m.change!=null)pop=Box_.NextAnyway
                else{change{Week.next(this)};if(m.phase=="ended")startOver()}
            }}
        }else{
            body={
                val a=Week.roll(m);val done=Week.daysDone(m);val due=a.filter{it.due==m.day}
                val withTasks=a.map{it.due}.toSet().size
                val paid=m.history.flatMap{r->r.pay.map{it to r.week}}
                val month=today().take(7)
                Hero("이번 주 약속 용돈",won(Week.total(approved)),Week.span(m.week)+" · $done / ${withTasks}일 달성")
                Panel{
                    Detail("오늘의 목표",if(due.isNotEmpty())"${due.count{it.done}} / ${due.size} 완료" else "쉬는 날")
                    DateStrip()
                    Meter(if(withTasks>0)done*100/withTasks else 0)
                    Detail("후원자",approved.joinToString(" · "){it.name+" "+won(it.amount)})
                    Detail("지급 예정","약속 달성 시")
                    Detail("수령 대기",won(paid.filter{it.first.status!="paid"}.sumOf{it.first.amount}))
                    Detail("이번 달 받은 용돈",won(paid.filter{it.first.status=="paid"&&it.first.receivedAt.ifEmpty{it.second}.startsWith(month)}.sumOf{it.first.amount}))
                    MenuRow("내 용돈 내역","","wallet"){go("records")}
                }
                if(Week.openIssues(m).isNotEmpty())Note("후원자가 확인 중인 요청이 있어요.")
                CourseWrap(false)
                ParentAccess()
            }
            bar={
                Btn("나의 수업에서 남은 목표 확인하기"){onClasses(group)}
                if(m.day==6)LinkText("주간 결과 확인하기"){endWeek()}
            }
        }
        Frame("용돈미션",tabs=true,bar=bar,body=body)
    }
    @Composable fun PromisePage(){
        val live=m.phase in listOf("active","warm","paused")
        val ongoing=m.phase in listOf("pending","active","warm")
        Frame("용돈미션",tabs=true){
            Hero(phaseName[m.phase]?:"",won(Week.total(Week.approved(m))),if(m.phase=="pending")"승인된 금액 · 요청 "+won(Week.total(m.people)) else "승인한 후원자 ${Week.approved(m).size}명")
            Caption("후원자"){if(ongoing)LinkText("후원자 추가"){go("add")}}
            m.people.forEachIndexed{i,p->PersonRow(p,i)}
            ParentAccess()
            Caption("학습 조건"){LinkText("계획 보기"){pop=Box_.Plan}}
            Panel{PlanSummary(m.plan)}
            Sub("일요일까지 보충과 승인된 예외를 반영한 과제를 모두 마치면 지급을 요청해요.")
            if(m.change!=null)Note("다음 주 변경 요청에 대한 답장을 기다리고 있어요.")
            m.next?.let{Note("다음 주부터 대표 후원 금액 "+won(it.amount))}
            if(m.changeReply.isNotEmpty())Note(m.changeReply)
            if(m.phase=="active"||m.phase=="warm")MenuRow("나의 수업에서 일정 보기","","calendar"){onClasses(group)}
            if(live&&m.people.firstOrNull()?.once!=true)MenuRow("다음 주 약속 변경","","edit"){go("edit")}
            if(m.phase=="active")MenuRow("학습 기록 확인 요청"){
                if(Week.roll(m).none{!it.done&&it.due<=m.day})pop=Box_.NoMissing else pop=Box_.Ask("record")
            }
            m.issues.forEach{Note(it.msg+" · "+it.answer.ifEmpty{"답장 대기"})}
            if(m.phase=="pending"){MenuRow("신청 내용 수정하기"){pop=Box_.Revise};LinkText("요청 취소하고 처음부터 쓰기"){pop=Box_.Restart}}
            if(live)MenuRow(if(m.phase=="paused")"약속 재개" else "잠시 쉬기"){
                if(m.phase=="paused")change{phase="warm";week=Week.add(week,7);if(week<=today())week=Week.add(Week.monday(),7);day=0;progress=mutableMapOf();moves=mutableMapOf();issues=mutableListOf()}
                else pop=Box_.Pause
            }
            if(m.phase!="ended")LinkText("반복 약속 종료"){pop=Box_.Stop}
            MenuRow("후원자에게 보이는 정보"){pop=Box_.Privacy}
        }
    }
    @Composable fun RecordsPage(){
        val all=m.history.flatMap{it.pay};val paid=Week.totalPay(all.filter{it.status=="paid"})
        Frame("용돈미션",tabs=true){
            Hero("지금까지 받은 용돈",won(paid),"기다리는 용돈 "+won(Week.totalPay(all)-paid))
            ParentAccess()
            Caption("주간 기록")
            Chips(listOf("전체","대기 중","받음"),filter){filter=it}
            var rows=0
            m.history.forEachIndexed{i,r->
                val owed=Week.totalPay(r.pay.filter{it.status!="paid"});val got=Week.totalPay(r.pay)-owed
                if(!(filter==1&&owed==0||filter==2&&got==0)){
                    rows++
                    MenuRow(Week.span(r.week)+" · ${r.percent}%",if(r.ok)(if(owed>0)"대기 "+won(owed) else "수령 "+won(got)) else "미달성"){go("report/$i")}
                }
            }
            if(rows==0)Note("해당하는 기록이 없어요. 한 주를 마치면 공부 결과와 용돈 내역이 함께 표시돼요.")
        }
    }
    @Composable fun ReportPage(){
        val r=m.history[arg!!]
        Frame("주간 기록",back="records"){
            Hero(Week.span(r.week),"${r.percent}% 달성",if(r.ok)"약속한 용돈 "+won(Week.totalPay(r.pay)) else "목표 미달 · 지급 요청 없음")
            Caption("약속 달성 현황"){LinkText("나의 수업에서 결과 보기"){onClasses(group)}}
            if(group!=0)ProgressRows(r.tasks.map{it.id},r.tasks.map{it.done})
            Detail("마친 목표","${r.tasks.count{it.done}} / ${r.tasks.size}개")
            Sub(if(r.ok)"주간 학습을 모두 마쳤어요. 다음 주에도 같은 리듬으로 이어 가요." else "어려웠던 과제는 다음 계획에서 분량을 조정해 보세요.")
            if(r.ok){Caption("후원자별 내역");Payments(r,arg)}
        }
    }
    @Composable fun FamilyHome(){
        val ps=m.people.filter{!it.inviting}
        val paid=m.history.flatMapIndexed{i,r->r.pay.mapIndexed{j,p->Triple(p,"pay/$i/$j",r.week)}}
        Frame("가족 후원함",back="missions",right={Tag("후원자")}){
            StudentReturn()
            Hero("가족 후원자 전용","응원할 약속을\n확인해 주세요","이 기기에서만 체험할 수 있어요.")
            if(m.phase=="new"||m.phase=="ended")Note("새로 도착한 요청이 없어요.")
            else{
                Caption("내 이름 선택")
                ps.forEachIndexed{i,p->
                    Column(Modifier.fillMaxWidth().clickable{go("support/$i")}){
                        Row(Modifier.fillMaxWidth().padding(vertical=15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            Avatar(p.name,i)
                            Column(Modifier.weight(1f)){Word(p.name,15,22,700);Sub((if(i==0)"대표 후원자" else "추가 후원자")+" · "+term[p.status])}
                            Word(won(p.amount),15,22,700);Glyph("chev",Color(0xFF888888),17.dp)
                        }
                        HorizontalDivider(thickness=1.dp,color=webRule)
                    }
                }
            }
            if(paid.isNotEmpty()){
                Caption("용돈 지급 내역")
                paid.forEach{(p,to,week)->MenuRow(p.name+" · "+Week.fmt(week)+" 주",term[p.status]+" · "+won(p.amount)){go(to)}}
            }
        }
    }
    @Composable fun SupportPage(){
        val i=arg!!;val p=m.people.filter{!it.inviting}[i]
        val isLead=i==0;val closed=m.phase=="won"||m.phase=="lost"
        val tasks=Week.roll(m)
        var reply by remember(i){mutableStateOf("약속한 만큼만 차근차근 해 보자!")}
        Frame("후원 약속",back="family",right={Tag("후원자")},nav=false,bar=if(p.status=="wait"&&!closed){{
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Btn("조건 바꾸기",Modifier.weight(1f),"light"){pop=Box_.Counter(i)}
                Btn("약속 승인하기",Modifier.weight(1f).testTag("approve")){
                    change{val who=people[i];if(who.status=="wait"){who.msg=reply;who.status="ok";Week.activate(this)}}
                    toast="후원 약속을 승인했어요."
                }
            }
        }} else null){
            StudentReturn()
            Hero(p.name+"에게 온 요청",won(p.amount),if(p.once)"한 주만" else "매주 목표를 달성할 때")
            if(p.status=="wait")Note(if(closed)"이번 주 요청이 마감됐어요." else p.note.ifEmpty{m.note})
            Caption("약속한 학습 조건")
            if(isLead){Panel{PlanSummary(m.plan)};LinkText("달성 조건 확인"){pop=Box_.Plan}}
            else Sub("대표 후원자가 승인한 주간 계획을 모두 마치면 지급을 요청해요. 추가 후원자에게는 성공 여부만 표시돼요.")
            if(p.status=="wait"&&!closed){
                Sub("주중에 대표 후원자가 승인하면 다음 월요일에 시작해요. 승인 시 결제되는 금액은 없어요.")
                Memo("응원 한마디",reply,{reply=it},"reply")
                LinkText("이번에는 거절하기"){pop=Box_.Reject(i)}
            }else if(p.status!="wait")Note((term[p.status]?:"")+" · "+when(p.status){"offer"->"학생의 답장을 기다려요.";"no"->"이번 요청은 거절했어요.";else->"이미 답한 요청이에요."})
            if(p.status=="ok"){
                val wanted=m.change
                if(isLead&&wanted!=null)Panel{
                    Para("다음 주 변경 요청",16,23,600);PlanSummary(wanted.plan);Detail("주간 금액",won(wanted.amount))
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Btn("거절",Modifier.weight(1f),"gray"){change{changeReply="변경 요청이 거절되어 기존 조건을 유지해요.";this.change=null}}
                        Btn("승인",Modifier.weight(1f)){change{next=this.change;changeReply="다음 주 변경을 승인했어요.";this.change=null}}
                    }
                }
                if(isLead)m.issues.forEachIndexed{j,x->
                    Panel{
                        Para(Week.days[x.day]+"요일 · "+when(x.type){"skip"->"일정 제외";"record"->"기록 확인";else->"재확인"},16,23,600)
                        Sub(x.msg)
                        tasks.find{it.key==x.key}?.let{Detail("강좌",course(it.id).title)}
                        if(x.answer.isNotEmpty())Note(x.answer)
                        else Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            fun resolve(ok:Boolean){
                                var blocked=""
                                change{
                                    val z=issues[j];val all=Week.roll(this)
                                    val task=all.find{it.key==z.key}
                                    if(ok){
                                        if(z.type=="skip"){
                                            val affected=all.filter{it.due==z.day&&!it.done}
                                            if(affected.size==all.size)blocked="최소 한 과제는 남겨야 해요." else affected.forEach{moves[it.key]=-1}
                                        }else if(task!=null){
                                            if(group==0&&plan.source=="learning"){if(all.size<2)blocked="최소 한 목표는 남겨야 해요." else moves[z.key]=-1}
                                            else progress[z.key]=Prog(task.qty)
                                        }
                                    }else if((group!=0||plan.source!="learning")&&z.type=="review")progress[z.key]=Prog(0)
                                    if(blocked.isEmpty()){
                                        z.answer=if(ok)"승인" else "반려"
                                        if(phase=="lost"&&ok&&Week.percent(Week.roll(this))==100)phase="active"
                                        if(day==6&&(Week.percent(Week.roll(this))==100||history.firstOrNull()?.week==week))Week.settle(this)
                                    }
                                }
                                if(blocked.isNotEmpty())toast=blocked
                            }
                            Btn("반려",Modifier.weight(1f),"gray"){resolve(false)}
                            Btn("승인",Modifier.weight(1f)){resolve(true)}
                        }
                    }
                }
                if(isLead&&m.phase!="pending"){Caption("주간 학습 보고서"){Tag("${Week.percent(tasks)}%")};ProgressRows(tasks.map{it.id},tasks.map{it.done})}
            }
            if(p.status=="ok")m.history.forEachIndexed{r,report->report.pay.forEachIndexed{j,pay->
                if(if(help!=null)pay.pid==p.id else pay.name==p.name)MenuRow(Week.fmt(report.week)+" 주 · "+term[pay.status],won(pay.amount)){go("pay/$r/$j")}
            }}
        }
    }
    @Composable fun PayPage(){
        val r=m.history[arg!!];val p=r.pay[arg2!!]
        var cheer by remember(route){mutableStateOf("이번 주도 정말 잘했어!")}
        Frame("용돈 보내기",back="family",right={Tag("후원자")},nav=false,bar={
            if(p.status=="due")Btn("송금 기록 남기기",Modifier.testTag("send")){change{val pay=history[arg].pay[arg2];if(pay.status=="due"){pay.status="sent";pay.message=cheer}};toast=if(help!=null)"보냈다고 적었어요." else "예시 송금을 기록했어요."}
            else Btn("후원함으로"){go("family")}
        }){
            StudentReturn()
            Hero(p.name+" · "+Week.span(r.week),won(p.amount),"주간 목표 달성 · "+term[p.status])
            if(p.status=="due"){Note(if(help!=null)"앱이 돈을 옮기지는 않아요. 계좌나 현금으로 준 다음 눌러 주세요." else "송금 절차를 체험하는 화면이에요. 실제 돈은 이동하지 않아요.");Memo("응원 한마디",cheer,{cheer=it},"cheer")}
            else{Note(if(p.status=="sent")"학생이 입금을 확인하면 수령 완료로 바뀌어요." else "학생이 용돈을 받았어요.");if(p.thanks.isNotEmpty())Sub("학생의 답장 · "+p.thanks)}
        }
    }
    fun demo(n:Int){
        val fresh=Week.sample(n)
        prefs.edit().putString("mission-$n",gson.toJson(fresh)).apply()
        m=fresh;draft=null;filter=0;pop=null;group=n;route=Week.samplePages[n-1]
    }
    fun exitDemo(){pop=null;group=0;route="missions"}
    @Composable fun LabPage(){
        Frame("상황별 보기",back="missions",bar={Btn("내 목업으로 돌아가기"){exitDemo()}}){
            Sub("학생과 후원자가 같은 기록을 봅니다. 아래에서 선택한 예시는 내 미션과 별도로 시작해요.")
            val heads=mapOf(0 to "신청 준비",3 to "가족과 약속",7 to "매일 학습",12 to "주간 결과",16 to "후원과 과정",19 to "변경과 예외")
            Week.labels.forEachIndexed{i,label->
                heads[i]?.let{Caption(it)}
                MenuRow(label,if(i+1 in listOf(20,24,25))"후원자" else "학생"){demo(i+1)}
            }
        }
    }
    @Composable fun GuidePage(){
        Frame("용돈 약속 안내",back="missions",bar={Btn("나의 수업 보기"){onClasses(group)}}){
            Hero("나의 수업과 연결","하루 목표를 모아\n주간 약속으로","쌤마다 오늘의 목표를 정하고, 수업 결과를 바탕으로 확인해요.")
            Panel{Para("달성 기준",16,23,600);Sub("그날 약속한 목표를 모두 확인한 날만 달성으로 표시해요. 나의 수업에서 일정을 조정하거나 보충할 수 있어요.")}
            Panel{Para("수령 확인",16,23,600);Sub("이 기기에서 후원자의 지급 기록을 확인한 뒤 받았다고 표시할 수 있어요. 실제 송금은 발생하지 않아요.")}
        }
    }

    Box(Modifier.fillMaxSize()){
        when{
            page=="lab"->LabPage()
            page=="guide"->GuidePage()
            page=="family"->FamilyHome()
            page=="support"->SupportPage()
            page=="pay"->PayPage()
            page=="report"->ReportPage()
            page=="records"->RecordsPage()
            page=="edit"->PlanningPage()
            page=="invite"->InvitePage(false)
            page=="add"->InvitePage(true)
            page=="week"->DashboardPage()
            m.phase=="new"->PlanningPage()
            page=="promise"->PromisePage()
            else->DashboardPage()
        }
        if(toast.isNotEmpty())Para(toast,14,20,400,Color.White,Modifier.align(Alignment.BottomCenter).padding(bottom=76.dp,start=16.dp,end=16.dp)
            .background(Color(0xFF333333),RoundedCornerShape(8.dp)).padding(horizontal=17.dp,vertical=12.dp),TextAlign.Center)
    }

    // ---------- 창 ----------
    @Composable fun ErrorLine(text:String){if(text.isNotEmpty())Para(text,13,20,400,warnInk,Modifier.padding(top=12.dp))}
    when(val box=pop){
        null->{}
        Box_.Help->Sheet("용돈미션 안내",::close){
            val family=page in listOf("family","support","pay")
            if(help==null&&!live)Column(Modifier.padding(bottom=18.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(8.dp)).padding(14.dp)){
                Word("목업 검토"+if(group!=0)" · 예시 $group" else "",13,20,600,webMuted)
                Seg(listOf("학생","후원자"),if(family)1 else 0,true){go(if(it==0)"missions" else "family")}
                if(m.phase=="warm"||m.phase=="active")Btn(if(m.phase=="warm")"월요일부터 시작" else if(m.day==6)"일요일 마감" else "하루 지나기",kind="light"){
                    if(m.phase=="active"&&m.day==6){close();endWeek()}else{change{Week.step(this)};go("missions")}
                }
                MenuRow("상황별 보기","25",compact=true){go("lab")}
                MenuRow("설계 안내",compact=true){go("guide")}
                if(group!=0)LinkText("내 목업으로 돌아가기"){exitDemo()}
            }
            Para("이렇게 진행돼요",16,23,600)
            Sub("나의 수업에서 정한 목표에 용돈을 약속할 수 있어요. 대표 후원자가 승인하면 월요일에 시작해요. 일요일까지 조정된 주간 과제를 모두 완료하면 용돈을 요청해요.")
            if(help==null&&!live)Note("학습은 나의 수업에서 이어 가세요. 후원 메시지와 지급 기록은 이 브라우저에만 저장돼요. 후원자 탭에서 답장을 체험할 수 있어요.")
            if(help!=null)LinkText("이 학생 그만 응원하기"){close();scope.launch{MissionCloud.unlink(help.id,help.pid);onExit()}} else if(!live)LinkText("내 미션 기록 초기화"){pop=Box_.Reset}
        }
        Box_.Plan->Sheet("약속 조건",::close){Panel{PlanSummary(conf)};Sub("확정한 주간 목표와 승인된 예외를 반영합니다. 자유 연습은 별도로 기록해요.")}
        Box_.Custom->{
            var value by remember{mutableStateOf(amount.toString())};var error by remember{mutableStateOf("")}
            Sheet("주간 희망 용돈",::close,"금액 적용",{val v=value.toIntOrNull();if(!valid(v))error="1원부터 100만 원 사이로 입력해 주세요." else{setPlan(money=v!!);close()}}){
                MoneyField(value){value=it}
                val money=listOf(5000,10000,20000)
                Chips(money.map(::won),money.indexOf(value.toIntOrNull())){value=money[it].toString()}
                Sub("약속한 과제를 모두 완료하면 요청할 금액이에요.");ErrorLine(error)
            }
        }
        is Box_.EditPerson->{
            val i=box.index
            val old=m.people.getOrNull(i)?:Person(personNames.firstOrNull{n->m.people.none{it.name==n}}?:"",5000)
            var name by remember(i){mutableStateOf(old.name)};var money by remember(i){mutableStateOf(old.amount.toString())}
            var once by remember(i){mutableStateOf(old.once)};var error by remember(i){mutableStateOf("")}
            Sheet(if(i<0)"후원자 추가" else "후원자와 약속할 내용",::close,"저장하기",{
                val n=name.trim();val v=money.toIntOrNull()
                if(n.isEmpty()||m.people.withIndex().any{it.index!=i&&it.value.name==n})error="다른 후원자와 구분되는 이름을 써 주세요."
                else if(!valid(v))error="1원부터 100만 원 사이의 금액을 입력해 주세요."
                else{
                    val adding=page=="add"
                    change{val p=Person(n,v!!,once,inviting=adding,id=people.getOrNull(i)?.id.orEmpty().ifEmpty{uid()});if(i<0)people.add(p) else people[i]=p}
                    close()
                }
            }){
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    personNames.filter{n->m.people.withIndex().none{it.value.name==n&&it.index!=i}}.forEach{n->
                        Box(Modifier.height(42.dp).widthIn(min=52.dp).clip(RoundedCornerShape(5.dp)).border(1.dp,webEdge,RoundedCornerShape(5.dp)).clickable{name=n}.padding(horizontal=8.dp),contentAlignment=Alignment.Center){Word(n,13,20,500)}
                    }
                }
                Para("후원자 이름 또는 관계",15,22,600,modifier=Modifier.padding(top=17.dp))
                Field(name,{name=it},Modifier.testTag("name"),limit=12)
                Para("희망 용돈",16,23,600);MoneyField(money){money=it}
                val presets=listOf(5000,10000,20000)
                Chips(presets.map(::won),presets.indexOf(money.toIntOrNull())){money=presets[it].toString()}
                Seg(listOf("매주","한 주만"),if(once)1 else 0,true){once=it==1}
                if(i>=0&&m.people.size>1&&page=="invite")LinkText("이 요청 삭제"){change{people.removeAt(i)};close()}
                ErrorLine(error)
            }
        }
        is Box_.Detail_->m.people.getOrNull(box.index)?.let{p->
            val i=box.index;val o=p.offer
            Sheet(p.name+" · "+term[p.status],::close){
                Detail("요청한 금액",won(p.amount));Detail("후원 기간",if(p.once)"한 주만" else "매주")
                if(p.msg.isNotEmpty())Note(p.msg)
                if(p.status=="offer"&&o!=null&&m.phase !in listOf("won","lost","ended")){
                    Panel{Para("새로운 제안",16,23,600);Detail("금액",won(o.amount));Detail("후원 기간",if(o.once)"한 주만" else "매주");Sub(o.msg)}
                    Btn("제안 수락하기"){
                        change{val who=people[i];val offer=who.offer;if(offer!=null&&who.status=="offer"){
                            if(i==0&&plan.source!="learning")plan.level=offer.level
                            who.once=offer.once;who.amount=offer.amount;who.msg=offer.msg;who.status="ok";who.offer=null;Week.activate(this)}}
                        go("missions")
                    }
                    Btn("거절하기",Modifier.padding(top=10.dp),"light"){change{people[i].status="no";people[i].offer=null};close()}
                }
                if(p.status in listOf("wait","no")&&m.phase in listOf("pending","active","warm")){
                    Btn("다시 요청하기",kind="light"){change{people[i].status="wait";people[i].msg="";people[i].offer=null};close();toast="다시 요청했어요."}
                    if(i>0)LinkText("요청 취소"){change{people.removeAt(i)};close()}
                }
                if(p.status=="ok"&&!p.once&&i>0&&(m.phase=="active"||m.phase=="warm"))LinkText("이번 주까지만 후원받기"){change{people[i].once=true};close()}
            }
        }
        is Box_.Counter->m.people.getOrNull(box.index)?.let{p->
            var money by remember{mutableStateOf(p.amount.toString())};var once by remember{mutableStateOf(p.once)}
            var message by remember{mutableStateOf("")};var error by remember{mutableStateOf("")}
            Sheet("조건 변경 제안",::close,"변경 조건 제안하기",{
                val v=money.toIntOrNull()
                if(!valid(v))error="1원부터 100만 원 사이로 입력해 주세요."
                else{change{val who=people[box.index];if(who.status=="wait"){who.offer=Offer(v!!,once,plan.level,message);who.status="offer"}};close()}
            }){
                Para("주간 용돈",16,23,600);MoneyField(money){money=it}
                val presets=listOf(5000,10000,20000)
                Chips(presets.map(::won),presets.indexOf(money.toIntOrNull())){money=presets[it].toString()}
                Seg(listOf("매주","한 주만"),if(once)1 else 0,true){once=it==1}
                Memo("학생에게 전할 말",message,{message=it},"condition");ErrorLine(error)
            }
        }
        is Box_.Reject->{
            var message by remember{mutableStateOf("공부량을 조금 줄여 볼까?")}
            Sheet("거절 사유",::close,"답장하기",{change{val who=people[box.index];if(who.status=="wait"){who.msg=message;who.status="no"}};close()}){
                Memo("학생에게 전할 말",message,{message=it},"reason")
            }
        }
        is Box_.Ask->{
            val skip=box.type=="skip";val day=if(page=="week")arg?:m.day else m.day
            val options=Week.roll(m).filter{!it.done&&it.due<=m.day}
            var picked by remember{mutableStateOf(options.firstOrNull()?.key?:"")}
            var message by remember{mutableStateOf(if(skip)"오늘은 몸이 아파서 쉬고 싶어요." else "공부한 내용이 기록되지 않았어요.")}
            var error by remember{mutableStateOf("")}
            var menu by remember{mutableStateOf(false)}
            Sheet(if(skip)Week.days[day]+"요일 일정 제외" else "학습 기록 확인",::close,"확인 요청하기",{
                val task=options.find{it.key==picked}
                val d=task?.due?:day;val k=if(skip)"" else picked
                if(m.issues.any{it.day==d&&it.key==k&&it.answer.isEmpty()})error="확인을 기다리고 있어요."
                else{change{issues.add(Issue(box.type,d,k,message))};go("promise");toast="대표 후원자에게 확인을 요청했어요."}
            }){
                if(skip)Sub("대표 후원자가 승인하면 이날의 미완료 과제를 주간 목표에서 제외해요.")
                else{
                    Para("기록이 빠진 수업",15,22,600)
                    Box{
                        fun name(key:String)=options.find{it.key==key}?.let{Week.days[it.due]+"요일 · "+course(it.id).title}?:""
                        Box(Modifier.fillMaxWidth().padding(vertical=8.dp).heightIn(min=44.dp).border(1.dp,webEdge,RoundedCornerShape(5.dp)).clickable{menu=true}.padding(horizontal=12.dp),contentAlignment=Alignment.CenterStart){Word(name(picked),16,22)}
                        DropdownMenu(menu,{menu=false},containerColor=Color.White){options.forEach{t->DropdownMenuItem({Word(name(t.key),15,22)},{picked=t.key;menu=false})}}
                    }
                }
                Memo("후원자에게 전할 말",message,{message=it},"reason");ErrorLine(error)
            }
        }
        Box_.NoMissing->Sheet("기록 확인",::close){Sub("확인이 필요한 미완료 과제가 없어요.")}
        Box_.Reset->Sheet("미션 초기화",::close,"초기화",{save(Week.sample(group).also{it.linked=m.linked});go("missions")}){
            Sub("지금 보고 있는 "+(if(group!=0)"예시" else "목업")+"의 학습과 지급 기록만 지워요. 공부방과 다른 예시는 유지돼요.")
        }
        Box_.Pause->{
            var reason by remember{mutableStateOf("가족 여행")}
            Sheet("잠시 쉬기",::close,"이번 주 쉬기",{change{this.reason=reason;phase="paused"};go("missions")}){
                Sub("이번 주에는 용돈을 요청하지 않아요. 다시 시작하면 다음 월요일부터 새로 공부해요.")
                Para("쉬는 이유",15,22,600,modifier=Modifier.padding(top=17.dp))
                Field(reason,{reason=it},Modifier.testTag("pause"),limit=45)
            }
        }
        Box_.Stop->Sheet("반복 약속 종료",::close,"종료하기",{change{phase="ended"};go("missions")}){Sub("진행 중인 미션이 종료됩니다. 이미 마감한 주의 지급 내역은 남아요.")}
        Box_.Revise->Sheet("신청 내용 수정",::close,"수정하기",{
            change{phase="new";picked=true;people=people.map{Person(it.name,it.amount,it.once,id=it.id)}.toMutableList()};go("missions")
        }){Para("기존 요청을 거두고 수업과 금액을 다시 정해요. 후원자와 작성한 문구는 그대로 남아요.")}
        Box_.Restart->Sheet("새로 신청할까요?",::close,"새로 시작",{startOver()}){Sub("현재 요청을 취소하고 새로 작성해요. 지난 주간 기록은 유지돼요.")}
        Box_.Upcoming->{
            val preview=m.copyDeep().also{Week.next(it)}
            val once=Week.approved(m).filter{it.once}
            Sheet("다음 주 약속",::close){
                Detail("기간",Week.span(preview.week));Panel{PlanSummary(preview.plan)}
                Caption("계속 후원하는 가족")
                preview.people.forEach{Detail(it.name,won(it.amount))}
                Detail("다음 주 목표 용돈",won(Week.total(preview.people)))
                if(once.isNotEmpty())Note(once.joinToString(" · "){it.name}+" 후원은 이번 주로 끝나요. 이미 요청한 용돈은 기록에서 확인할 수 있어요.")
                if(m.change!=null)Note("아직 승인되지 않은 변경 요청은 포함하지 않았어요.")
            }
        }
        Box_.NextAnyway->Sheet("변경 요청 답장 대기",::close,"원래 조건으로 시작",{change{Week.next(this)};if(m.phase=="ended")startOver() else go("missions")}){
            Sub("아직 후원자가 답하지 않았어요. 지금 시작하면 변경 요청을 취소하고 원래 조건을 이어 가요.")
        }
        Box_.EndBlocked->Sheet("확인을 기다려 주세요",::close){Sub("대표 후원자가 학습 기록과 일정 요청을 확인한 후 이번 주 결과를 정할 수 있어요.")}
        Box_.EndAnyway->Sheet("주간 목표가 남았어요",::close,"미달성으로 마감",{change{Week.settle(this)};go("missions")}){Sub("남은 과제가 있어요. 지금 마감하면 지급 요청 없이 이번 주가 끝나요.")}
        is Box_.Receive->m.history.getOrNull(box.report)?.pay?.getOrNull(box.pay)?.let{p->
            Sheet("용돈을 받았나요?",::close,"받았어요",{
                change{val pay=history[box.report].pay[box.pay];if(pay.status=="sent"){pay.status="paid";pay.receivedAt=today()}}
                pop=Box_.Thank(box.report,box.pay)
            }){Detail(p.name,won(p.amount));Sub("받았다고 확인하면 수령 내역에 반영돼요.")}
        }
        is Box_.Thank->m.history.getOrNull(box.report)?.pay?.getOrNull(box.pay)?.let{p->
            var message by remember{mutableStateOf("응원해 줘서 고마워요!")}
            Sheet("감사 인사",::close,"인사 남기기",{change{history[box.report].pay[box.pay].thanks=message};close();toast="감사 인사를 남겼어요."}){
                Memo(p.name+"에게",message,{message=it},"thanks")
            }
        }
        Box_.Privacy->Sheet("후원자가 보는 내용",::close){
            Detail("대표 후원자","학습 계획, 과목별 결과, 확인 요청");Detail("추가 후원자","자신의 금액과 달성 여부")
            if(!live&&help==null)Sub("이 목업에서는 한 기기에서 각 역할을 전환해 볼 수 있어요.")
        }
    }
}
