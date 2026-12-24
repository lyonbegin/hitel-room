package com.hitel.ssai

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 받기, set up by looking at a picture of the call instead of filling in a form.

internal val Leaf=Color(0xff17683f)
private val Night=Color(0xff131b2d);private val Dusk=Color(0xff26314a);private val Mist=Color(0xffb9c4dc);private val Rail=Color(0xffc9d3e6)

// ---- Drawn people ----
internal object Faces {
    private fun draw(w:Float,h:Float,vararg parts:Triple<String,Long,Float>):ImageVector {
        val b=ImageVector.Builder("face",w.dp,h.dp,w,h)
        parts.forEach{(d,c,line)->if(line==0f)b.addPath(addPathNodes(d),fill=SolidColor(Color(c))) else b.addPath(addPathNodes(d),stroke=SolidColor(Color(c)),strokeLineWidth=line,strokeLineCap=StrokeCap.Round)}
        return b.build()
    }
    val owner by lazy{draw(210f,230f,Triple("M15 230c0-62 40-88 90-88s90 26 90 88z",0xff294feb,0f),Triple("M85 118h40v34a20 20 0 0 1-40 0z",0xffe9b894,0f),Triple("M62 82a43 51 0 1 0 86 0a43 51 0 1 0-86 0z",0xfff5c9a6,0f),
        Triple("M60 82c-8-52 24-66 47-65 30 1 50 22 42 65-6-20-16-31-26-35-20 12-46 12-63 35z",0xff2b2230,0f),Triple("M85 84a4 4 0 1 0 8 0a4 4 0 1 0-8 0z",0xff2b2230,0f),Triple("M117 84a4 4 0 1 0 8 0a4 4 0 1 0-8 0z",0xff2b2230,0f),Triple("M90 106c9 9 21 9 30 0",0xff2b2230,4f))}
    val mask by lazy{draw(210f,230f,Triple("M15 230c0-62 40-88 90-88s90 26 90 88z",0xff294feb,0f),Triple("M40 88C26 18 62 8 75 38h60c13-30 49-20 35 50 0 46-26 70-65 70S40 134 40 88z",0xffffb454,0f),
        Triple("M72 88a9 9 0 1 0 18 0a9 9 0 1 0-18 0z",0xff2b2230,0f),Triple("M120 88a9 9 0 1 0 18 0a9 9 0 1 0-18 0z",0xff2b2230,0f),Triple("M95 112h20l-10 11z",0xff2b2230,0f),Triple("M86 134c13 9 25 9 38 0",0xff2b2230,4.5f))}
}
internal fun wayIcon(w:Way)=when(w){Way.MENU->Lucide.Keypad;Way.CREW->Lucide.Bot;Way.VIDEO->Lucide.Video;Way.NOTE->Lucide.Note}

// ---- Shared pieces ----
@Composable internal fun Tinted(back:Color,modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.fillMaxWidth().background(back,RoundedCornerShape(24.dp)).padding(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}
/** One stop of a call on its way, with its name under it. */
@Composable internal fun RowScope.Stop(icon:ImageVector,text:String,ink:Color=Blue,full:Boolean=false){
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
        Box(Modifier.size(52.dp).background(if(full)ink else Color.White,CircleShape),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(25.dp),tint=if(full)Color.White else ink)}
        Label(text,12f,700,align=TextAlign.Center,line=1.3f)
    }
}
@Composable internal fun Onward(){Box(Modifier.height(52.dp),contentAlignment=Alignment.Center){Icon(SsaiIcons.Arrow,null,Modifier.size(18.dp),tint=Color(0xff7c8799))}}
@Composable internal fun OnOff(name:String,on:Boolean,ink:Color=Blue,change:(Boolean)->Unit){
    Switch(on,change,Modifier.semantics{contentDescription=name}.testTag(name),colors=SwitchDefaults.colors(checkedTrackColor=ink,uncheckedTrackColor=Color(0xff98a3b5),uncheckedThumbColor=Color.White,uncheckedBorderColor=Color.Transparent))
}
/** A choice shown as a picture. */
@Composable private fun Pick(icon:ImageVector,name:String,detail:String,on:Boolean,modifier:Modifier,min:Dp=104.dp,act:()->Unit){
    Column(modifier.heightIn(min=min).clip(RoundedCornerShape(16.dp)).background(if(on)Color(0xffeef2ff) else Color.White).border(2.dp,if(on)Blue else LineColor,RoundedCornerShape(16.dp))
        .semantics{selected=on}.clickable(role=Role.RadioButton,onClick=act).padding(11.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
        Icon(icon,null,Modifier.size(28.dp),tint=if(on)Blue else Muted)
        Column{Label(name,15f,700);if(detail.isNotEmpty())Label(detail,12f,400,Muted)}
    }
}
@Composable private fun Grid2(items:List<@Composable (Modifier)->Unit>){
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){items.chunked(2).forEach{pair->Row(Modifier.height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(8.dp)){pair.forEach{it(Modifier.weight(1f).fillMaxHeight())};if(pair.size==1)Spacer(Modifier.weight(1f))}}}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun CrewPick(store:SsaiStore,chosen:String,none:String?,pick:(String)->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(none!=null)Pill(none,store.state.crew(chosen)?.operational!=true,Blue){pick("")}
        store.state.crews.filter{it.operational}.forEach{c->Pill(c.shown.name,c.id==chosen,Blue){pick(c.id)}}
    }
}
/** Small changes made one after another count as one: only the first keeps the version before it. */
private fun AppState.tweak(l:PhoneLine,next:PhoneLine)=putLine(if(l.version>1&&!l.tested&&System.currentTimeMillis()-l.edited<600_000)next.copy(tested=false,edited=System.currentTimeMillis()) else l.change(next))
private fun AppState.lineOf(id:String)=lines.firstOrNull{it.id==id.substringBefore('|')}?:line()
private fun situationOf(id:String,s:AppState,l:PhoneLine)=Situation.entries.find{it.name==id.substringAfter('|',"")}?:Switchboard.now(s,l,koreaNow()).takeIf{it!=Situation.HOLD}?:Situation.OPEN
internal fun shortTitle(p:Profile)=p.job.removeSuffix(" 문의").ifBlank{p.keywords.split(Regex("[,，]")).first().trim()}.ifBlank{p.name}.take(12)
/** The whole rule in one sentence, the way it would be told to a friend. */
internal fun told(l:PhoneLine,x:Situation):String {
    val start=when(x){Situation.OPEN->"영업 중에는";Situation.BUSY->"바쁜 시간에는";Situation.REST->"쉬는 시간에는";Situation.CLOSED->"영업이 끝나면";Situation.HOLIDAY->"휴무일에는";Situation.HOLD->"맡긴 동안에는"}
    return start+" "+plainly(l,x)
}
internal fun plainly(l:PhoneLine,x:Situation):String {
    val r=l.rule(x)
    return when(r.by){
        AnswerBy.OFF->"크루가 받지 않고 내 폰만 울려요."
        AnswerBy.TELL->"정한 말만 하고 끊어요."
        else->(if(r.meFirst)"${l.seconds(x)}초 동안 내가 안 받으면 " else "전화가 오면 바로 ")+when(r.way){Way.MENU->"번호 안내가 나와요.";Way.CREW->"크루가 이야기해요.";Way.VIDEO->"영상 링크를 보내고 나를 불러요.";Way.NOTE->"용건만 받아 둬요."}
    }
}

// ---- First page ----
@Composable internal fun PhoneCard(store:SsaiStore,nav:Navigation,live:Boolean,flip:(Boolean)->Unit){
    val s=store.state;val l=s.line();val now=Switchboard.now(s,l,koreaNow());val r=l.rule(now)
    Tinted(Color(0xffeef2ff)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Label("전화번호로 오면",19f,800);Label(if(live)"지금은 ${now.label} · 이렇게 받아요" else "꺼짐 · 평소처럼 내 폰만 울려요",13f,400,Color(0xff4e5a6e))}
            OnOff("전화 대신 받기",live,change=flip)
        }
        Row(Modifier.alpha(if(live)1f else .6f)){
            Stop(Lucide.Phone,"손님이\n전화")
            if(r.by==AnswerBy.OFF){Onward();Stop(Lucide.Smartphone,"내 폰만\n울려요",full=true)}
            else{
                if(r.meFirst){Onward();Stop(Lucide.Smartphone,"내 폰\n${l.seconds(now)}초")}
                Onward()
                if(r.by==AnswerBy.TELL)Stop(Lucide.Note,"안내하고\n끊기",full=true) else Stop(wayIcon(r.way),when(r.way){Way.MENU->"번호 안내\n(말로 선택)";Way.CREW->"크루가\n응대";Way.VIDEO->"영상\n상담";Way.NOTE->"용건만\n받기"},full=true)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            DeskButton("전화 설정",Modifier.weight(1f)){nav.go("flow",l.id)}
            DeskButton("걸어 보기",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e)){nav.go("callTry",l.id)}
        }
    }
}

// ---- 전화 설정 ----
@Composable private fun Rung(icon:ImageVector,back:Color,ink:Color,last:Boolean=false,content:@Composable ColumnScope.()->Unit){
    Row(Modifier.height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Column(Modifier.width(44.dp).fillMaxHeight(),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.size(44.dp).background(back,CircleShape),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(22.dp),tint=ink)}
            if(!last)Box(Modifier.weight(1f).width(3.dp).background(Rail))
        }
        Column(Modifier.weight(1f).padding(bottom=if(last)0.dp else 18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
    }
}
@Composable private fun Round(sign:String,name:String,act:()->Unit){Box(Modifier.size(46.dp).clip(CircleShape).border(1.dp,Rail,CircleShape).semantics{contentDescription=name}.clickable(role=Role.Button,onClick=act),contentAlignment=Alignment.Center){Label(sign,20f,600)}}
@Composable internal fun FlowScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.lineOf(id)
    var x by rememberSaveable{mutableStateOf(situationOf(id,s,l))}
    val r=l.rule(x);val crews=s.crews.filter{it.operational}
    fun put(n:SetRule)=store.update{it.tweak(l,l.copy(rules=l.rules.orEmpty()+(x.name to n)))}
    fun go(w:Way)=put(r.go(w).let{if(w==Way.CREW&&s.crew(it.crew)?.operational!=true)it.copy(crew=crews.firstOrNull()?.id.orEmpty()) else it})
    val fixed=r.by==AnswerBy.OFF||r.by==AnswerBy.TELL
    DeskPage("전화번호로 오면",nav,emptyList(),0,back=true){
        Row(Modifier.padding(top=14.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
            Situation.entries.filter{it!=Situation.HOLD}.forEach{k->val on=k==x
                Box(Modifier.weight(if(k==Situation.OPEN)1.25f else 1f).heightIn(min=44.dp).clip(RoundedCornerShape(10.dp)).background(if(on)Blue else Color(0xffe9eefd)).semantics{selected=on}.clickable(role=Role.Tab){x=k},contentAlignment=Alignment.Center){Label(k.label,12.5f,700,if(on)Color.White else Color(0xff26407f),lines=1)}
            }
        }
        val shop=s.shop
        Row(Modifier.padding(top=4.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
            Label(when(x){Situation.OPEN->shop.hoursText();Situation.BUSY->if(clock(l.busyFrom)==null)"시간을 정하지 않음" else l.busyFrom+"~"+l.busyTo;Situation.REST->if(clock(shop.restFrom)==null)"시간을 정하지 않음" else shop.restFrom+"~"+shop.restTo;Situation.CLOSED->shop.close+"부터 다시 열 때까지";else->"쉬는 요일과 정한 날"},13f,400,Muted,Modifier.weight(1f))
            DeskLink("시간 바꾸기"){if(x==Situation.BUSY)nav.go("rule",l.id+"|"+x.name) else nav.go("shop")}
        }
        Rung(Lucide.Phone,Night,Color.White){Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.CenterStart){Label("손님 전화가 오면",17f,700)}}
        Rung(Lucide.Smartphone,if(r.meFirst||r.by==AnswerBy.OFF)Color(0xffdde5ff) else Pale,if(r.meFirst||r.by==AnswerBy.OFF)Blue else Color(0xff7c8799)){
            Row(Modifier.background(Pale,RoundedCornerShape(14.dp)).padding(4.dp)){
                listOf("내 폰이 먼저 울려요" to true,"바로 넘겨요" to false).forEach{(name,me)->val on=!fixed&&r.meFirst==me
                    Box(Modifier.weight(1f).heightIn(min=46.dp).clip(RoundedCornerShape(11.dp)).background(if(on)Color.White else Color.Transparent).semantics{selected=on}.clickable(role=Role.RadioButton){put(r.first(me))}.padding(horizontal=4.dp),contentAlignment=Alignment.Center){Label(name,14f,700,if(on)Blue else Muted,align=TextAlign.Center)}
                }
            }
            if(r.meFirst){
                val sec=l.seconds(x)
                Row(verticalAlignment=Alignment.CenterVertically){
                    Round("−","짧게"){put(r.copy(seconds=(sec-5).coerceAtLeast(5)))}
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){Label("${sec}초",22f,800);Label("내 폰이 울리는 시간",12f,400,Muted)}
                    Round("+","길게"){put(r.copy(seconds=(sec+5).coerceAtMost(25)))}
                }
                Label("내가 받으면 직접 통화 · 통화 중에도 영상을 켤 수 있어요",13f,500,Leaf,Modifier.fillMaxWidth().background(Color(0xffe3f6ec),RoundedCornerShape(10.dp)).padding(horizontal=12.dp,vertical=8.dp))
            }
        }
        Rung(SsaiIcons.Arrow,Blue,Color.White,true){
            Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.CenterStart){Label(if(r.meFirst)"내가 안 받으면" else if(r.by==AnswerBy.OFF)"크루는 받지 않아요" else "바로",17f,700)}
            Grid2(Way.entries.map<Way,@Composable (Modifier)->Unit>{w->{m->Pick(wayIcon(w),w.label,w.detail,!fixed&&r.way==w,m){go(w)}}})
            if(!fixed)when(r.way){
                Way.MENU->DeskButton("번호마다 연결할 곳 정하기",background=Color(0xfff1f5ff),color=Blue,icon=Lucide.Keypad){nav.go("keypad",l.id)}
                Way.VIDEO->DeskButton("링크와 내 모습 정하기",background=Color(0xfff1f5ff),color=Blue,icon=Lucide.Video){nav.go("videoSetup",l.id+"|"+x.name)}
                Way.CREW->if(crews.isEmpty()){DeskInfo("아직 일할 크루가 없어서 용건만 받아 둡니다.");DeskButton("크루 채용하기",background=Color(0xfff1f5ff),color=Blue){nav.go("create")}} else CrewPick(store,r.crew,null){put(r.copy(crew=it))}
                Way.NOTE->DeskLink("먼저 할 말 적기"){nav.go("rule",l.id+"|"+x.name)}
            }
            if(r.by==AnswerBy.TELL)DeskLink("안내할 말 적기"){nav.go("rule",l.id+"|"+x.name)}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Pill("안내만 하고 끊기",r.by==AnswerBy.TELL,Blue){put(r.copy(by=AnswerBy.TELL))};Pill("크루가 안 받기",r.by==AnswerBy.OFF,Blue){put(r.copy(by=AnswerBy.OFF))}}
        }
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().background(Pale,RoundedCornerShape(18.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Label(told(l,x),15f,650)
            DeskButton("이대로 전화 걸어 보기"){nav.go("callTry",l.id+"|"+x.name)}
        }
        Spacer(Modifier.height(10.dp))
        DeskCard{
            DeskRow("사람마다 다르게","단골, 거래처, 가까운 사람, 받지 않을 번호",{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("peopleFlow",l.id)}
            DeskRow("첫인사와 자세한 설정",s.shop.fill(l.greeting),{DeskBadge(icon=SsaiIcons.Edit)}){nav.go("set",l.id)}
        }
    }
}

// ---- 번호 안내 ----
@Composable private fun Key(n:String,name:String,filled:Boolean,on:Boolean,dead:Boolean,modifier:Modifier,act:()->Unit){
    Column(modifier.height(64.dp).clip(RoundedCornerShape(18.dp)).background(if(filled)Blue else if(dead)Color.Transparent else Dusk).border(2.dp,if(on)Color.White else Color.Transparent,RoundedCornerShape(18.dp))
        .then(if(dead)Modifier else Modifier.semantics{selected=on;contentDescription=n+"번 "+name.ifBlank{"비어 있음"}}.testTag("key-$n").clickable(role=Role.Button,onClick=act)),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        Label(n,21f,700,if(filled)Color.White else Mist);if(!dead)Label(name.ifBlank{"+"},12f,700,if(filled)Color.White else Mist,lines=1)
    }
}
private val pad=listOf("1","2","3","4","5","6","7","8","9","*","0","#")
@Composable private fun Keypad(l:PhoneLine,at:Int,edit:Boolean,press:(Int)->Unit){
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){pad.chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{n->
        val d=n.toIntOrNull();val a=l.assignments.find{it.digit==d}
        Key(n,a?.title.orEmpty(),a!=null,d==at&&edit,d==null||!edit&&a==null,Modifier.weight(1f)){press(d!!)}
    }}}}
}
@Composable private fun Heard(text:String){
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Icon(Lucide.AudioLines,null,Modifier.padding(top=2.dp).size(22.dp),tint=Color(0xff9db2ff));Label(text,15f,500,Color.White,line=1.5f)}
}
@Composable internal fun KeypadScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.lineOf(id)
    var at by rememberSaveable{mutableIntStateOf(id.substringAfter('|',"").toIntOrNull()?:l.assignments.minByOrNull{it.digit}?.digit?:1)}
    var words by remember{mutableStateOf<Assignment?>(null)}
    val a=l.assignments.find{it.digit==at};val crews=s.crews.filter{it.operational}
    fun put(n:Assignment)=runCatching{Switchboard.assign(s,l,n)}.onSuccess{k->store.update{it.tweak(l,k)}}.onFailure{notify(it.message?:"저장하지 못했습니다.")}
    val base=Assignment(a?.id?:uid(),at,"",Method.PHONE,"")
    val hint=a?.takeIf{it.crewed}?.crewId
    DeskPage("번호 안내 꾸미기",nav,emptyList(),0,back=true){
        DeskInfo("손님에게는 이렇게 들려요. 번호를 눌러 연결할 곳을 정하세요.",Modifier.padding(top=14.dp,bottom=10.dp))
        Column(Modifier.fillMaxWidth().background(Night,RoundedCornerShape(28.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Heard(CallDesk(s,l,Decision(Action.MENU)).opening().text)
            Keypad(l,at,true){at=it}
        }
        DeskInfo("손님은 버튼을 누르지 않고 “${at}번이요”처럼 말로 고릅니다. 삼성 텍스트 통화에서는 누른 번호를 앱이 알 수 없기 때문입니다.",Modifier.padding(top=8.dp))
        DeskHeading("${at}번을 고르면")
        Grid2(listOf<@Composable (Modifier)->Unit>(
            {m->Pick(Lucide.Bot,"크루가 응대","묻고 답하고 접수해요",a?.crewed==true,m,88.dp){val c=crews.firstOrNull();if(c==null){notify("먼저 크루를 채용해 주세요.");nav.go("create")} else if(a?.crewed!=true)put(base.copy(crewId=c.id,title=shortTitle(c.shown)))}},
            {m->Pick(Lucide.Video,"영상 상담","링크를 보내고 나를 불러요",a?.video==true,m,88.dp){if(a?.video!=true)put(base.copy(title="영상 상담",video=true))}},
            {m->Pick(SsaiIcons.Profile,"나에게 연결","내 폰에 알리고 기다려요",a?.to==Assignment.ME,m,88.dp){if(a?.to!=Assignment.ME)put(base.copy(title="사장님 연결",to=Assignment.ME))}},
            {m->Pick(Lucide.AudioLines,"정한 말 안내","적어 둔 말을 읽어 줘요",a?.to==Assignment.SAY,m,88.dp){words=if(a?.to==Assignment.SAY)a else base.copy(title="위치 안내",to=Assignment.SAY,say=s.shop.address)}}))
        if(hint!=null&&crews.size>1){Label("맡을 크루",14f,650,modifier=Modifier.padding(top=12.dp,bottom=8.dp));CrewPick(store,hint,null){c->put(a!!.copy(crewId=c,title=s.crew(c)?.shown?.let(::shortTitle)?:a.title))}}
        if(a!=null){
            DeskInfo(when{a.to==Assignment.ME->"내 폰에 ‘손님이 직접 통화를 원해요’라고 알립니다. 못 받으면 크루가 용건과 번호를 받아 둡니다.";a.to==Assignment.SAY->"“"+a.say.orEmpty().take(60)+"”라고 읽어 주고 더 궁금한 것이 있는지 물어봅니다.";a.video->"손님에게 영상 주소를 문자로 보내고 나를 부릅니다. 못 받으면 크루가 용건을 받아 둡니다.";else->(s.crew(a.crewId)?.shown?.name?:"크루")+"가 이어서 묻고 접수합니다."},Modifier.padding(top=10.dp))
            Row(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                DeskButton(if(a.to==Assignment.SAY)"이름과 할 말" else "이름 바꾸기",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){words=a}
                DeskButton("번호 비우기",Modifier.weight(1f),background=Color.White,color=Color(0xffae3930),outline=Color(0xffdce4f0)){store.update{it.tweak(l,l.copy(assignments=l.assignments.filterNot{k->k.id==a.id}))}}
            }
            if(a.video)DeskLink("영상 링크와 내 모습 정하기"){nav.go("videoSetup",l.id+"|#"+at)}
        }
        Spacer(Modifier.height(14.dp))
        DeskButton("손님처럼 걸어 보기"){nav.go("callTry",l.id)}
    }
    words?.let{was->key(was.id){
        var title by remember{mutableStateOf(was.title)};var say by remember{mutableStateOf(was.say.orEmpty())}
        Sheet("${was.digit}번",{words=null}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Input("손님에게 들리는 이름",title,{title=it.take(12)})
            if(was.to==Assignment.SAY)Input("읽어 줄 말",say,{say=it.take(300)},true,"예) 강서구청역 3번 출구에서 걸어서 5분입니다.")
            Primary("저장"){if(title.isBlank()||was.to==Assignment.SAY&&say.isBlank())notify("빈칸을 채워 주세요.") else{put(was.copy(title=title.trim(),say=if(was.to==Assignment.SAY)say.trim() else was.say));words=null}}
        }}
    }}
}

// ---- 영상 상담 ----
@Composable private fun Portrait(mask:Boolean,modifier:Modifier){Image(if(mask)Faces.mask else Faces.owner,if(mask)"가면을 쓴 모습" else "내 얼굴이 보이는 모습",modifier)}
@Composable internal fun VideoSetupScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val c=LocalContext.current;val s=store.state;val l=s.lineOf(id);val rest=id.substringAfter('|',"")
    var mask by remember{mutableStateOf(FacePrefs.mask(c))};var front by remember{mutableStateOf(FacePrefs.front(c))};var words by remember{mutableStateOf(FaceCaptions.auto(c))}
    var name by remember{mutableStateOf(FacePrefs.name(c).ifBlank{s.shop.name})}
    var sms by remember{mutableStateOf(FaceCall.allowed(c,Manifest.permission.SEND_SMS))};var cam by remember{mutableStateOf(FaceCall.allowed(c,Manifest.permission.CAMERA))}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){sms=FaceCall.allowed(c,Manifest.permission.SEND_SMS);cam=FaceCall.allowed(c,Manifest.permission.CAMERA);if(!sms||!cam)notify("허용하지 않은 권한은 휴대폰의 앱 정보 › 권한에서 바꿀 수 있습니다.")}
    val number=l.assignments.find{"#"+it.digit==rest};val x=situationOf(id,s,l)
    DeskPage("영상 상담 꾸미기",nav,emptyList(),0,back=true){
        if(!sms||!cam){Spacer(Modifier.height(14.dp));Column(Modifier.fillMaxWidth().background(Color(0xfffff1db),RoundedCornerShape(16.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Label("영상 상담을 하려면 "+listOfNotNull("문자".takeIf{!sms},"카메라".takeIf{!cam}).joinToString("와 ")+" 권한이 필요해요",14f,650);DeskButton("권한 허용하기"){ask.launch(arrayOf(Manifest.permission.SEND_SMS,Manifest.permission.CAMERA))}}}
        DeskHeading("손님이 받는 문자")
        Tinted(Pale){
            Label("["+name.ifBlank{"영상 상담"}+"] 통화하면서 얼굴을 볼 수 있는 주소입니다. 전화는 끊지 마세요.",14f,400,modifier=Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(6.dp,18.dp,18.dp,18.dp)).padding(14.dp),line=1.55f)
            Input("손님에게 보이는 이름",name,{name=it.take(30);FacePrefs.setName(c,name)})
        }
        DeskInfo("내 폰 번호로 문자를 자동으로 보냅니다. 집 전화나 번호를 숨긴 손님에게는 문자를 보낼 수 없어 크루가 용건을 받습니다.",Modifier.padding(top=8.dp))
        DeskHeading("손님에게 보이는 모습")
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Box(Modifier.size(128.dp,228.dp).clip(RoundedCornerShape(22.dp)).background(Night)){
                Label(name.ifBlank{"영상 상담"},13f,700,Color.White,Modifier.align(Alignment.TopCenter).padding(top=14.dp,start=8.dp,end=8.dp),1)
                if(front||mask)Portrait(mask,Modifier.align(Alignment.BottomCenter).fillMaxWidth()) else Icon(Lucide.Camera,"뒤 카메라",Modifier.align(Alignment.Center).size(44.dp),tint=Mist)
                if(words)Label("Yes, we are open.",12f,700,Ink,Modifier.align(Alignment.BottomCenter).padding(9.dp).background(Color.White,RoundedCornerShape(9.dp)).padding(horizontal=8.dp,vertical=5.dp),1)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
                @Composable fun line(n:String,on:Boolean,set:(Boolean)->Unit)=Row(Modifier.fillMaxWidth().heightIn(min=56.dp).background(Pale,RoundedCornerShape(14.dp)).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){Label(n,14f,700,modifier=Modifier.weight(1f));OnOff(n,on,change=set)}
                line("앞 카메라",front||mask){v->if(mask&&!v)notify("가면은 앞 카메라에서만 쓸 수 있습니다.") else{front=v;FacePrefs.setFront(c,v)}}
                line("가면 쓰기",mask){v->if(!v){mask=false;FacePrefs.setMask(c,false)} else askMask(c,notify){mask=true;FacePrefs.setMask(c,true)}}
                line("번역 자막",words){v->words=v;FaceCaptions.setAuto(c,v)}
                DeskInfo("통화 중에도 바꿀 수 있어요.")
            }
        }
        DeskHeading("내가 바로 못 받으면")
        CrewPick(store,number?.crewId?:l.rule(x).crew,"용건만 받기"){k->store.update{it.tweak(l,if(number!=null)l.copy(assignments=l.assignments.map{a->if(a.id==number.id)a.copy(crewId=k) else a}) else l.copy(rules=l.rules.orEmpty()+(x.name to l.rule(x).copy(crew=k))))}}
        DeskInfo("손님이 기다리는 동안 크루가 용건을 물어보고 있습니다. 내가 이어받으면 얼굴이 보입니다.",Modifier.padding(top=8.dp))
        Spacer(Modifier.height(14.dp))
        DeskButton("어떻게 진행되는지 보기"){nav.go("callTry",l.id+"|"+if(number!=null)"" else x.name)}
    }
}

// ---- 사람마다 다르게 ----
private fun personIcon(g:String)=when(g){Groups.REGULAR->SsaiIcons.Star;Groups.PARTNER->SsaiIcons.Bag;Groups.FAMILY->Lucide.Heart;Groups.BLOCK->Lucide.Ban;else->SsaiIcons.Profile}
private fun wayIcon(w:PersonWay)=when(w){PersonWay.FLOW->SsaiIcons.Arrow;PersonWay.VIDEO->Lucide.Video;PersonWay.CREW->Lucide.Bot;PersonWay.ME->Lucide.Smartphone;PersonWay.REFUSE->Lucide.Ban}
@Composable internal fun PeopleFlowScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.lineOf(id);val crews=s.crews.filter{it.operational};var edit by remember{mutableStateOf<String?>(null)}
    fun set(g:String,w:PersonWay,crew:String=l.partner)=store.update{it.tweak(l,l.copy(groups=l.groups.orEmpty()+(g to w),partner=crew))}
    @Composable fun row(name:String,back:Color,way:String,what:String,act:()->Unit)=Row(Modifier.fillMaxWidth().heightIn(min=98.dp).clip(RoundedCornerShape(20.dp)).background(Pale).clickable(role=Role.Button,onClick=act).padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.width(88.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){Box(Modifier.size(48.dp).background(back,CircleShape),contentAlignment=Alignment.Center){Icon(personIcon(name),null,Modifier.size(25.dp),tint=Ink)};Label(name,13f,700,align=TextAlign.Center)}
        Icon(SsaiIcons.Arrow,null,Modifier.size(20.dp),tint=Color(0xff7c8799))
        Column(Modifier.weight(1f).background(Color.White,RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=11.dp)){Label(way,15f,700,Blue);Label(what,12f,400,Muted)}
    }
    DeskPage("사람마다 다르게",nav,emptyList(),0,back=true){Column(Modifier.padding(top=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        DeskInfo("누가 걸었는지에 따라 바로 갈 곳입니다. 줄을 눌러 바꾸세요.")
        if(!Needs.all(LocalContext.current).first{it.key=="number"}.ok)NeedLine(nav,"누가 걸었는지 알려면 발신 번호 확인 권한이 필요해요")
        row("처음 온 손님",Color(0xffdde5ff),PersonWay.FLOW.label,PersonWay.FLOW.detail){nav.go("flow",l.id)}
        listOf(Groups.REGULAR to 0xffffe3b3,Groups.PARTNER to 0xffcfefe0,Groups.FAMILY to 0xffffd6da,Groups.BLOCK to 0xffe0e4ec).forEach{(g,color)->
            val w=l.way(g);val n=s.contacts.count{it.group==g}
            row(g,Color(color),if(w==PersonWay.CREW)s.crew(l.partner)?.takeIf{it.operational}?.shown?.name?:"정한 순서대로" else w.label,w.detail+" · "+(if(n==0)"아직 넣은 사람 없음" else "${n}명")){edit=g}
        }
        DeskButton("연락처에서 사람 넣기",background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0),icon=SsaiIcons.Add){nav.go("people")}
        DeskButton("다른 사람이 되어 걸어 보기"){nav.go("callTry",l.id)}
    }}
    edit?.let{g->Sheet(g+" 전화는",{edit=null}){Column(Modifier.padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Grid2(PersonWay.entries.map<PersonWay,@Composable (Modifier)->Unit>{w->{m->Pick(wayIcon(w),w.label,w.detail,l.way(g)==w,m,92.dp){if(w==PersonWay.CREW&&crews.isEmpty())notify("먼저 크루를 채용해 주세요.") else{set(g,w,if(w==PersonWay.CREW&&crews.none{it.id==l.partner})crews.first().id else l.partner);if(w!=PersonWay.CREW||crews.size<2)edit=null}}}})
        if(l.way(g)==PersonWay.CREW&&crews.size>1){Label("맡을 크루",14f,650);CrewPick(store,l.partner,null){set(g,PersonWay.CREW,it);edit=null}}
    }}}
}

// ---- 전화 걸어 보기 ----
@Composable private fun OneLine(all:List<String>,chosen:String,pick:(String)->Unit){Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){all.forEach{n->Pill(n,n==chosen,Blue){pick(n)}}}}
private enum class Act{RING,ME,MENU,CREW,SENT,WAIT,FACE,CALLING,SAY,NOTE,TELL,ALONE,DONE,VIDEO_DONE}
/** Both phones on one screen. It follows the same rules as a real call, but calls nobody. */
@Composable internal fun CallTryScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.lineOf(id);val shop=s.shop.name.ifBlank{"우리 가게"}
    var x by rememberSaveable{mutableStateOf(situationOf(id,s,l))};var who by rememberSaveable{mutableStateOf("처음 온 손님")}
    val group=who.takeIf{it in Groups.all}
    fun decide(missed:Boolean)=Switchboard.decide(s,l,"",x,missed,group=group)
    var act by rememberSaveable{mutableStateOf(Act.RING)};var heard by rememberSaveable{mutableStateOf("")};var crew by rememberSaveable{mutableStateOf("")}
    fun pick(a:Assignment){crew=a.crewId;act=when{a.video->Act.SENT;a.to==Assignment.ME->Act.CALLING;a.to==Assignment.SAY->{heard=s.shop.fill(a.say.orEmpty())+" 더 궁금한 것이 있으신가요?";Act.SAY};else->{heard=s.crew(a.crewId)?.live?.profile?.at(s.shop)?.hello.orEmpty();Act.CREW}}}
    fun take(d:Decision){
        val k=CallDesk(s,l,d);k.link=LinkSent.YES;heard=k.opening().text;crew=k.crewId
        act=when(d.action){Action.SKIP->Act.ALONE;Action.VIDEO->Act.SENT;Action.ANSWER->Act.TELL;Action.MESSAGE,Action.HUMAN->Act.NOTE;else->if(k.crewId.isNotEmpty())Act.CREW else if(l.assignments.isEmpty())Act.NOTE else Act.MENU}
    }
    fun ring(){act=Act.RING}
    val name=s.crew(crew)?.takeIf{it.operational}?.shown?.name?:"크루"
    val at=decide(false).action!=Action.SKIP;val sec=l.seconds(x)
    data class View(val status:String,val said:String,val mine:String,val hint:String,val acts:List<Pair<String,()->Unit>>)
    val v=when(act){
        Act.RING->if(at)View("전화 거는 중","","내 폰은 울리지 않고 바로 넘어가요","아래 버튼을 누르면 손님이 듣는 것부터 보여 드려요.",listOf("이어서 보기" to {take(decide(false))}))
            else View("전화 거는 중","","내 폰이 울리고 있어요","두 가지를 모두 눌러 보세요.",listOf("안 받기" to {take(decide(true))},"내가 받기" to {act=Act.ME}))
        Act.ME->View("통화 중","네, ${shop}입니다.","직접 통화 중이에요","직접 받은 전화에서도 바로 영상을 켤 수 있어요.",listOf("처음부터" to ::ring,"얼굴도 보여 주기" to {act=Act.SENT}))
        Act.MENU->View("통화 중",heard,if(at)"번호 안내가 나오고 있어요" else "${sec}초가 지나 번호 안내로 넘어갔어요","손님이 되어 위의 번호를 골라 보세요. 실제로는 말로 고릅니다.",listOf("지금 내가 받기" to {act=Act.ME}))
        Act.SAY->View("통화 중",heard,"적어 둔 말을 읽어 주고 있어요","끝나면 다시 용건을 물어봅니다.",listOf("번호 안내로" to {take(Decision(Action.MENU))},"통화 끝" to {act=Act.DONE}))
        Act.CREW->View(name+"와 통화 중",heard,"크루가 응대하고 있어요","크루가 실제로 어떻게 답하는지는 직접 말해 볼 수 있어요.",listOf("내가 이어받기" to {act=Act.ME},"통화 끝" to {act=Act.DONE}))
        Act.NOTE->View("통화 중",heard.ifBlank{"용건과 연락받으실 번호를 남겨 주세요."},"용건을 받아 두고 있어요","통화가 끝나면 메뉴의 ‘내가 확인할 일’에 남아요.",listOf("내가 이어받기" to {act=Act.ME},"통화 끝" to {act=Act.DONE}))
        Act.TELL->View("통화 끝",heard,"안내만 하고 끊었어요","",listOf("처음부터" to ::ring))
        Act.ALONE->View("받지 않음","","크루가 받지 않았어요","평소처럼 부재중 전화로 남아요.",listOf("처음부터" to ::ring))
        Act.CALLING->View("통화 중","사장님을 부르고 있습니다. 잠시만 기다려 주세요.","손님이 직접 통화를 원해요","못 받으면 크루가 용건과 번호를 받아 둬요.",listOf("못 받아요" to {heard="";act=Act.NOTE},"내가 이어받기" to {act=Act.ME}))
        Act.SENT->View("통화 중 · 문자가 왔어요","","손님에게 영상 링크를 보냈어요","손님 폰의 문자를 누르거나, 내 폰에서 받아 보세요.",listOf("못 받아요" to {heard="지금은 영상 연결이 어렵습니다. 용건을 먼저 말씀해 주시겠어요?";act=if(s.crew(crew)?.operational==true)Act.CREW else Act.NOTE},"얼굴 보이며 받기" to {act=Act.FACE}))
        Act.WAIT->View("통화 중","담당자를 부르고 있습니다. 잠시만 기다려 주세요.","손님이 링크를 열었어요","손님 화면에는 기다려 달라는 안내가 보여요.",listOf("못 받아요" to {heard="지금은 영상 연결이 어렵습니다. 용건을 먼저 말씀해 주시겠어요?";act=if(s.crew(crew)?.operational==true)Act.CREW else Act.NOTE},"얼굴 보이며 받기" to {act=Act.FACE}))
        Act.FACE->View("통화 중","","손님이 내 얼굴을 보고 있어요","소리는 전화로, 얼굴은 링크로 전해져요.",listOf("영상 끝내기" to {act=Act.ME},"통화 끝" to {act=Act.VIDEO_DONE}))
        Act.DONE->View("통화 끝","감사합니다. 확인하고 연락드리겠습니다.","업무 카드가 생겨요","메뉴의 ‘내가 확인할 일’에 보여요.",listOf("처음부터" to ::ring))
        Act.VIDEO_DONE->View("통화 끝","링크는 이제 열리지 않아요.","영상 상담 기록이 남아요","나눈 말과 요약을 기록에서 볼 수 있어요.",listOf("처음부터" to ::ring))
    }
    DeskPage("전화 걸어 보기",nav,emptyList(),0,back=true){Column(Modifier.padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        OneLine(Situation.entries.filter{it!=Situation.HOLD}.map{it.label},x.label){n->x=Situation.entries.first{it.label==n};ring()}
        OneLine(listOf("처음 온 손님")+Groups.all,who){who=it;ring()}
        Label("손님 폰",14f,700,modifier=Modifier.padding(top=4.dp))
        Column(Modifier.fillMaxWidth().heightIn(min=270.dp).background(Night,RoundedCornerShape(32.dp)).padding(horizontal=18.dp,vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
            Column(horizontalAlignment=Alignment.CenterHorizontally){Label(shop,20f,800,Color.White);Label(v.status,13f,400,Mist)}
            if(v.said.isNotEmpty())Box(Modifier.fillMaxWidth().background(Dusk,RoundedCornerShape(16.dp)).padding(14.dp)){Heard(v.said)}
            when(act){
                Act.MENU->Keypad(l,-1,false){d->l.assignments.find{it.digit==d}?.let(::pick)}
                Act.SENT->Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).clickable(role=Role.Button){act=Act.WAIT}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Label("새 문자 · "+shop,12f,700,Muted);Label("통화하면서 얼굴을 볼 수 있는 주소입니다. 전화는 끊지 마세요.",14f,400,line=1.5f)
                    Label("눌러서 얼굴 보기",14f,700,Color.White,Modifier.fillMaxWidth().background(Blue,RoundedCornerShape(12.dp)).padding(11.dp),align=TextAlign.Center)
                }
                Act.FACE->Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xffdce5ff)),contentAlignment=Alignment.BottomCenter){Portrait(FacePrefs.mask(LocalContext.current),Modifier.height(226.dp).width(206.dp))}
                Act.RING,Act.ALONE,Act.CALLING,Act.WAIT->Box(Modifier.padding(top=14.dp).size(112.dp).background(Dusk,CircleShape),contentAlignment=Alignment.Center){Icon(Lucide.Phone,null,Modifier.size(50.dp),tint=Color(0xff9db2ff))}
                else->Unit
            }
        }
        Label("같은 때 내 폰",14f,700,modifier=Modifier.padding(top=4.dp))
        Tinted(Pale){
            Label(v.mine,16f,700)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){v.acts.forEachIndexed{i,(n,go)->val main=i==v.acts.lastIndex;DeskButton(n,Modifier.weight(1f),background=if(main)Blue else Color.White,color=if(main)Color.White else Color(0xff26364e),outline=if(main)null else Rail,open=go)}}
            if(v.hint.isNotEmpty())DeskInfo(v.hint)
        }
        if(act==Act.CREW)DeskButton("크루와 직접 말해 보기",background=Color(0xfff1f5ff),color=Blue){nav.go("trial",l.id)}
        if(l.tested)DeskInfo("확인을 마친 설정입니다.") else DeskButton("이대로 좋아요"){store.update{it.putLine(l.copy(tested=true))};nav.back();notify("확인을 마쳤습니다. 받기에서 켜면 이대로 받습니다.")}
    }}
}
