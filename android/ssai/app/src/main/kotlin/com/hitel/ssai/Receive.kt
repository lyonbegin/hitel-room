package com.hitel.ssai

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 받기: whether calls are taken now, how each situation is answered, and trying it out.

private val soft=Color(0xff26364e);private val seam=Color(0xffdce4f0)
internal fun state(l:PhoneLine,active:Boolean,live:Boolean)=when{l.name.isBlank()||l.greeting.isBlank()->ItemState.DRAFT;!l.tested->ItemState.TRY;active&&live->ItemState.ON;else->ItemState.OFF}

/** 받기 › 지금 */
@Composable fun ReceiveScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val s=store.state;val l=s.line();val c=LocalContext.current
    var live by remember{mutableStateOf(CallPrefs.live(c))}
    var sure by remember{mutableStateOf(false)};var picking by remember{mutableStateOf(false)}
    fun on(){
        if(CallCenter.ready(c)){CallCenter.setLive(c,true);live=true;notify("이제 크루가 전화를 받습니다.")}
        else nav.go(if(CallCenter.needs(c).any{it.key=="model"&&!it.ok}&&Needs.all(c).none{it.must&&!it.ok})"models" else "permissions")
    }
    DeskPage("받기",nav,receiveTabs(nav),0){
        Spacer(Modifier.height(8.dp))
        NeedLine(nav,rememberTrouble(),Needs.page(c))
        OwnCalls.session?.takeIf{it.live}?.let{Spacer(Modifier.height(8.dp));OwnCallCard(it)}
        FaceCall.state?.let{f->Spacer(Modifier.height(8.dp));DeskCard{DeskRow(if(f.live)"상대방에게 내 얼굴을 보여 주는 중" else "영상 상담 준비됨",f.who,{DeskBadge(icon=Lucide.Camera)}){nav.go("face")}}}
        CallCenter.live?.let{call->
            Spacer(Modifier.height(8.dp))
            DeskCard{Column(Modifier.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Chips{Chip(if(call.owner)"직접 통화 중" else call.status.label,Tone.GREEN);Chip(if(call.incoming)"대신 받은 전화" else "대신 건 전화",Tone.GRAY)}
                Label(call.who,17f,750)
                if(FaceCall.state?.fromMenu==true&&!call.owner)DeskButton("얼굴 보이며 이어받기",icon=Lucide.Camera){nav.go("face","menu")}
                if(call.stuck)DeskInfo("AI가 통화를 이어가지 못하고 있습니다. 통화 화면에서 직접 이어받아 주세요.")
                call.lines.takeLast(6).forEach{Speech(if(it.role=="user")"상대방" else "AI",it.text,it.role=="user")}
                DeskInfo("통화 중에는 삼성 통화 화면이 보여야 AI가 듣고 답할 수 있습니다.")
                DeskButton("통화 화면 보기"){com.aicallagent.app.CallAccessibilityService.showCall()}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    if(!call.owner)DeskButton("내가 이어받기",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){CallCenter.takeOver()}
                    DeskButton("끊기",Modifier.weight(1f),background=Color(0xfffff6f5),color=Color(0xffae3930)){CallCenter.hangUp()}
                }
            }}
        }
        val now=Switchboard.now(s,l,koreaNow());val rule=l.rule(now)
        Column(Modifier.fillMaxWidth().padding(top=10.dp).background(if(live)Color(0xffe3f6ec) else Color(0xfff1f4fa),RoundedCornerShape(22.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Chips{Chip(if(live)"응대 켜짐" else "응대 꺼짐",if(live)Tone.GREEN else Tone.GRAY);if(live)Chip("지금 · "+now.label,Tone.GRAY)}
            Label(if(!live)"전화 응대가 꺼져 있어요" else when(rule.by){AnswerBy.AFTER_RING->"${l.ringSeconds}초 동안 안 받으면\n크루가 받아요";AnswerBy.NOW->"전화가 오면\n크루가 바로 받아요";AnswerBy.TAKE->"크루가 용건만 받아 둬요";AnswerBy.TELL->"안내만 하고 끊어요";AnswerBy.OFF->"지금은 크루가 받지 않아요"},22f,780,line=1.35f)
            DeskInfo(if(live)"응대 세트 · "+l.name+" · "+CallPrefs.engineName(c) else "켜면 이 휴대폰에 오는 전화를 정한 대로 크루가 받습니다.")
            Spacer(Modifier.height(2.dp))
            if(live)Plain("전화 응대 끄기"){CallCenter.setLive(c,false);live=false} else DeskButton("전화 응대 켜기",icon=SsaiIcons.Phone){if(l.tested)on() else sure=true}
        }
        if(live){
            DeskHeading("잠깐 맡기기")
            if(s.holdUntil>System.currentTimeMillis())DeskCard{Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Label(clockText(s.holdUntil)+"까지 크루가 바로 받아요",16f,700);Plain("내가 다시 받기"){store.update{it.copy(holdUntil=0)}}
            }}
            else{
                DeskInfo("손이 바쁠 때 누르면 그동안 오는 전화를 크루가 바로 받습니다.",Modifier.padding(bottom=8.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    fun hold(until:Long)=store.update{it.copy(holdUntil=until)}
                    listOf("30분" to 30L,"1시간" to 60L).forEach{(n,m)->DeskButton(n,Modifier.weight(1f),background=Color(0xfff1f5ff),color=Blue){hold(System.currentTimeMillis()+m*60_000)}}
                    DeskButton("오늘 끝까지",Modifier.weight(1.3f),background=Color(0xfff1f5ff),color=Blue){hold(koreaNow().toLocalDate().plusDays(1).atStartOfDay(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli()-1000)}
                }
            }
        }
        if(FaceCall.state==null&&CallCenter.live==null){
            DeskHeading("영상 상담")
            val number=CallCenter.ownCall
            DeskInfo(if(number==null)"상대방에게 주소를 보내면 앱 없이도 내 얼굴을 보며 이야기할 수 있습니다." else number.ifBlank{"통화 중"}+" · 전화를 끊지 않고 내 얼굴을 보여 줄 수 있습니다.",Modifier.padding(bottom=8.dp))
            DeskButton("영상 상담",icon=Lucide.Camera,background=if(number==null)Color.White else Blue,color=if(number==null)soft else Color.White,outline=if(number==null)seam else null){nav.go("face",if(number==null)"" else "call:"+number)}
        }
        DeskHeading("쓰는 응대 세트",if(s.lines.size>1)"바꾸기" else ""){picking=true}
        DeskCard{DeskRow(l.name,state(l,true,live).label+" · 상황별 응대와 용건 메뉴",{DeskBadge(icon=SsaiIcons.Receive)}){nav.go("set",l.id)}}
        val last=s.records.filter{it.realCall}.maxByOrNull{it.time}
        if(last!=null){DeskHeading("마지막 전화","모두 보기"){nav.tab("records")};DeskCard{RecordRow(last,nav)}}
    }
    if(picking)Sheet("쓸 응대 세트",{picking=false}){s.lines.forEach{x->ChoiceRow(x.name+(if(x.tested)"" else " · 시험 필요"),if(x.id==l.id)Lucide.Check else null,x.id==l.id){store.update{it.copy(selectedLineId=x.id)};picking=false}}}
    if(sure)Confirm("아직 시험하지 않은 세트예요","손님 역할로 한 번 시험해 본 뒤 켜는 것이 좋습니다. 그래도 지금 켤까요?",{sure=false}){on()}
}

/** 받기 › 응대 세트 */
@Composable internal fun SetsScreen(store:SsaiStore,nav:Navigation){
    val s=store.state;val live=CallPrefs.live(LocalContext.current)
    var making by remember{mutableStateOf(false)}
    DeskPage("받기",nav,receiveTabs(nav),1){
        Spacer(Modifier.height(14.dp))
        DeskInfo("상황마다 전화를 어떻게 받을지 묶어 둔 것입니다. 한 번에 하나만 씁니다.",Modifier.padding(bottom=10.dp))
        DeskCard{s.lines.forEach{l->key(l.id){
            val on=l.id==s.line().id
            DeskRow(l.name.ifBlank{"이름 없음"},(if(on)"지금 쓰는 세트 · " else "")+"용건 메뉴 ${l.assignments.size}개",{DeskBadge(icon=SsaiIcons.Receive)}){nav.go("set",l.id)}
            Chips{StateChip(state(l,on,live));Chip(l.origin,Tone.GRAY)};Spacer(Modifier.height(10.dp))
        }}}
        Spacer(Modifier.height(12.dp))
        DeskButton("응대 세트 만들기",icon=SsaiIcons.Add){making=true}
    }
    fun add(l:PhoneLine){val n=l.copy(id=uid(),edited=System.currentTimeMillis());making=false;store.update{it.putLine(n)};nav.go("set",n.id)}
    if(making)Sheet("무엇으로 만들까요?",{making=false}){
        Packs.all.forEach{p->ChoiceRow(p.set.name+" · SSAI 공식"){add(p.set)}}
        ChoiceRow("기본 응대로 새로 만들기",SsaiIcons.Add){add(Move.up(AppState()).line().copy(name="새 응대"))}
    }
}
@Composable internal fun SetScreen(store:SsaiStore,l:PhoneLine,nav:Navigation,notify:(String)->Unit){
    val s=store.state;val live=CallPrefs.live(LocalContext.current);val on=s.line().id==l.id;val st=state(l,on,live)
    var delete by remember{mutableStateOf(false)};var old by remember{mutableStateOf(false)}
    DetailPage(l.name,nav,listOf("복사" to {val n=l.copy(id=uid(),name=l.name+" 복사",origin=Origin.MINE,past=null,tested=false,edited=System.currentTimeMillis());store.update{it.putLine(n)};nav.back();nav.go("set",n.id)})+
        (if(l.past.isNullOrEmpty())emptyList() else listOf("이전 버전" to {old=true}))+(if(s.lines.size>1&&!on)listOf("삭제" to {delete=true}) else emptyList())){
        StateHead(st,l.origin,when(st){ItemState.DRAFT->"이름과 첫인사를 적어 주세요.";ItemState.TRY->"새로 만들었거나 내용이 바뀌었습니다. 손님 역할로 한 번 해 보세요.";ItemState.ON->"지금 이 세트로 전화를 받고 있습니다.";else->if(on)"준비됐습니다. 받기 › 지금에서 켜면 이 세트로 받습니다." else "시험을 마쳤습니다. 쓰려면 아래 버튼을 누르세요."},
            when(st){ItemState.DRAFT->"이어서 채우기";ItemState.TRY->"시험하기";ItemState.ON->"";else->if(on)"" else "이 세트로 바꾸기"}){
            when(st){ItemState.DRAFT->nav.go("line",l.id);ItemState.TRY->nav.go("trial",l.id);else->{store.update{it.copy(selectedLineId=l.id)};notify("이제 이 세트로 전화를 받습니다.")}}
        }
        if(!on&&st==ItemState.TRY)DeskLink("시험하지 않고 이 세트로 바꾸기"){store.update{it.copy(selectedLineId=l.id)};notify("이 세트로 바꿨습니다.")}
        DeskHeading("첫인사","고치기"){nav.go("line",l.id)}
        NoteBox(s.shop.fill(l.greeting))
        DeskHeading("상황별 응대")
        DeskCard{Situation.entries.filter{it!=Situation.HOLD}.forEach{x->
            val r=l.rule(x)
            DeskRow(x.label,r.by.label+(if(x==Situation.BUSY)" · "+(if(clock(l.busyFrom)==null)"시간을 정하지 않음" else l.busyFrom+"~"+l.busyTo) else if(x==Situation.REST&&clock(s.shop.restFrom)==null)" · 쉬는 시간을 정하지 않음" else "")){nav.go("rule",l.id+"|"+x.name)}
        }}
        DeskInfo("영업시간과 휴무일은 메뉴 › 우리 가게에서 가져옵니다. 지금은 "+Switchboard.now(s,l,koreaNow()).label+"입니다.")
        DeskHeading("용건 메뉴")
        DeskInfo("손님의 말을 듣고 맞는 크루에게 연결합니다. 손님은 번호를 누르지 않고 말로 고릅니다.")
        DeskCard{
            if(l.assignments.isEmpty())DeskZero("연결한 크루가 없습니다.","크루가 없으면 용건과 연락처만 받아 둡니다.")
            l.assignments.sortedBy{it.digit}.forEach{a->DeskRow(a.digit.toString()+"번 · "+a.title,if(a.video)"영상 상담 · 못 받으면 "+(s.crew(a.crewId)?.takeIf{it.operational}?.shown?.name?:"용건 접수") else (s.crew(a.crewId)?.shown?.name.orEmpty())+(if(s.crew(a.crewId)?.operational==true)"" else " · 지금은 일할 수 없음"),{DeskBadge(a.digit.toString())}){nav.go("assignment",l.id+"|"+a.id)}}
            DeskButton("번호 추가",icon=SsaiIcons.Add){nav.go("assignment",l.id+"|")};Spacer(Modifier.height(10.dp))
        }
        DeskHeading("누가 전화했는지에 따라")
        DeskCard{
            DeskRow("연락처 묶음","가까운 사람은 받지 않고, 거래처는 "+(s.crew(l.partner)?.takeIf{it.operational}?.shown?.name?:"용건 메뉴")+"에 연결",{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("people")}
            l.exceptions.forEach{e->DeskRow(e.name.ifBlank{e.number},e.number+" · "+(s.crew(e.crewId)?.shown?.name?:e.action.label)+(if(e.enabled)"" else " · 꺼짐"),{DeskBadge(icon=SsaiIcons.Phone)}){nav.go("exception",l.id+"|"+e.id)}}
            DeskLink("이 번호만 다르게 받기"){nav.go("exception",l.id+"|")}
        }
        if(st!=ItemState.TRY){DeskHeading("시험");DeskInfo("시간과 전화한 사람을 바꿔 가며 손님 역할로 말해 봅니다. 실제 전화는 걸지 않습니다.");Plain("시험 전화 하기"){nav.go("trial",l.id)}}
        val calls=s.records.filter{it.lineId==l.id&&it.realCall}.sortedByDescending{it.time}.take(3)
        if(calls.isNotEmpty()){DeskHeading("결과");DeskCard{calls.forEach{RecordRow(it,nav)}}}
    }
    if(old)Sheet("이전 버전",{old=false}){l.past.orEmpty().reversed().forEach{v->ChoiceRow("버전 ${v.version} · "+timeText(v.edited)){store.update{it.putLine(l.change(v.copy(id=l.id)))};old=false;notify("이전 내용으로 되돌렸습니다. 한 번 시험해 주세요.")}}}
    if(delete)Confirm("응대 세트 삭제","이 세트와 용건 메뉴를 지웁니다. 크루와 기록은 남습니다.",{delete=false}){nav.back();store.update{it.copy(lines=it.lines.filterNot{x->x.id==l.id})}}
}
@Composable private fun FormSheet(title:String,nav:Navigation,content:@Composable ColumnScope.()->Unit){
    Sheet(title,{nav.back()}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)}
}
/** Sheets are opened with "set|item". */
private fun AppState.set(id:String)=lines.firstOrNull{it.id==id.substringBefore('|')}?:line()
@Composable fun LineEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val was=store.state.set(id);var l by remember(id){mutableStateOf(was)}
    FormSheet("이름과 첫인사",nav){
        Input("세트 이름",l.name,{l=l.copy(name=it.take(30))})
        Input("첫인사",l.greeting,{l=l.copy(greeting=it.take(300))},true)
        Hint("{가게}라고 적은 곳에는 우리 가게 이름이 들어갑니다. AI가 받았다는 말이 없으면 앞에 자동으로 붙입니다.")
        Select("몇 초 울린 뒤 크루가 받을까요",listOf(10,15,20,25),l.ringSeconds,{it.toString()+"초"}){l=l.copy(ringSeconds=it)}
        val crews=store.state.crews.filter{it.operational}
        if(crews.isNotEmpty())Select("거래처 전화를 받을 크루",listOf("")+crews.map{it.id},l.partner.takeIf{p->crews.any{it.id==p}}.orEmpty(),{p->crews.find{it.id==p}?.shown?.name?:"용건 메뉴에서 고르기"}){l=l.copy(partner=it)}
        Primary("저장"){if(l.name.isBlank()||l.greeting.isBlank())notify("이름과 첫인사를 적어 주세요.") else{store.update{it.putLine(was.change(l))};nav.back()}}
    }
}
@Composable internal fun RuleEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val l=store.state.set(id);val x=Situation.entries.find{it.name==id.substringAfter('|')}?:Situation.OPEN
    var r by remember(id){mutableStateOf(l.rule(x))};var from by remember(id){mutableStateOf(l.busyFrom)};var to by remember(id){mutableStateOf(l.busyTo)}
    FormSheet(x.label,nav){
        Hint(x.detail)
        if(x==Situation.BUSY){TimeRow(from,to,"바쁜 시간 시작","바쁜 시간 끝"){a,b->from=a;to=b};Hint("비워 두면 바쁜 시간이 없습니다.")}
        Column{AnswerBy.entries.forEach{a->Row(Modifier.fillMaxWidth().heightIn(min=60.dp).clickable(role=Role.RadioButton){r=r.copy(by=a)}.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            RadioButton(r.by==a,null);Spacer(Modifier.width(12.dp));Column{Label(a.label,15f,650,if(r.by==a)Blue else Ink);Label(a.detail,13f,400,Muted)}
        }}}
        if(r.by==AnswerBy.TAKE||r.by==AnswerBy.TELL){Input(if(r.by==AnswerBy.TAKE)"먼저 할 말 (선택)" else "안내할 말",r.say,{r=r.copy(say=it.take(300))},true);Hint("{다음 영업}이라고 적으면 다시 여는 날과 시각이 들어갑니다.")}
        Primary("저장"){
            val none=from.isBlank()&&to.isBlank();val a=timeOf(from);val b=timeOf(to)
            if(x==Situation.BUSY&&!none&&(a==null||b==null))notify("시간을 11:30처럼 적어 주세요.")
            else{store.update{it.putLine(l.change(l.copy(rules=l.rules.orEmpty()+(x.name to r),busyFrom=if(x!=Situation.BUSY)l.busyFrom else if(none)"" else a!!,busyTo=if(x!=Situation.BUSY)l.busyTo else if(none)"" else b!!)))};nav.back()}
        }
    }
}
@Composable fun AssignmentEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.set(id);val item=id.substringAfter('|');val old=l.assignments.firstOrNull{it.id==item}
    val free=(1..9).filter{n->l.assignments.none{it.digit==n&&it.id!=item}}
    var digit by rememberSaveable{mutableIntStateOf(old?.digit?:0)}
    var crewId by rememberSaveable{mutableStateOf(old?.crewId?:item.removePrefix("crew:").takeIf{item.startsWith("crew:")}.orEmpty())}
    var video by rememberSaveable{mutableStateOf(old?.video==true)}
    var title by rememberSaveable{mutableStateOf(old?.title.orEmpty())}
    var confirm by remember{mutableStateOf(false)}
    val available=s.crews.filter{it.operational}
    FormSheet(if(old==null)"용건 추가" else "용건 고치기",nav){
        Select("번호",free,digit.takeIf{it!=0},{it.toString()+"번"}){digit=it}
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Label("이 용건이면",14f,650)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Pill("크루가 응대",!video){video=false};Pill("영상 상담",video){video=true}}
        }
        if(!video&&available.isEmpty()){Hint("일할 수 있는 크루가 없습니다. 먼저 크루를 채용해 주세요.");Primary("크루 채용하기"){nav.go("create")}}
        else{
            if(video){
                Hint("상대방 휴대폰으로 주소를 문자로 보내고 나에게 알립니다. 내가 이어받으면 상대방이 내 얼굴을 보면서 전화로 이야기합니다.")
                Select("내가 못 받을 때",listOf("")+available.map{it.id},crewId.takeIf{c->available.any{it.id==c}}.orEmpty(),{c->available.firstOrNull{it.id==c}?.live?.profile?.name?:"용건 접수"}){crewId=it}
            }else Select("맡을 크루",available,available.firstOrNull{it.id==crewId},{it.live!!.profile.name}){crewId=it.id}
            Input("손님에게 말할 용건 이름",title,{title=it.take(20)},placeholder=if(video)"영상 상담" else "예) 예약 문의")
            Primary("번호 연결 저장",digit!=0&&(video||available.any{it.id==crewId})){
                runCatching{Switchboard.assign(s,l,Assignment(old?.id?:uid(),digit,crewId.takeIf{c->available.any{it.id==c}}.orEmpty(),Method.PHONE,title.ifBlank{if(video)"영상 상담" else s.crew(crewId)?.live?.profile?.name.orEmpty()},video))}
                    .onSuccess{n->store.update{it.putLine(l.change(n))};nav.back()}.onFailure{notify(it.message?:"저장하지 못했습니다.")}
            }
        }
        if(old!=null)Danger("이 용건 삭제"){confirm=true}
    }
    if(confirm)Confirm("용건 삭제","크루는 그대로 두고 이 연결만 지웁니다.",{confirm=false}){store.update{it.putLine(l.change(l.copy(assignments=l.assignments.filterNot{a->a.id==item})))};nav.back()}
}
@Composable fun ExceptionEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.set(id);val item=id.substringAfter('|');val old=l.exceptions.firstOrNull{it.id==item}
    var e by remember(id){mutableStateOf((old?:NumberException(number="",action=Action.MESSAGE)).copy(method=Method.PHONE))}
    FormSheet("이 번호만 다르게 받기",nav){
        Input("이름 (선택)",e.name,{e=e.copy(name=it)});Input("전화번호",e.number,{e=e.copy(number=it)})
        Select("응대 방법",listOf(Action.MESSAGE,Action.HUMAN,Action.ANSWER,Action.CREW),e.action,{when(it){Action.MESSAGE->"용건 접수";Action.HUMAN->"내가 연락하겠다고 안내";Action.ANSWER->"정한 말만 하고 끊기";else->"크루에게 바로 연결"}}){e=e.copy(action=it)}
        if(e.action==Action.CREW){val crews=s.crews.filter{it.operational};Select("맡을 크루",crews,crews.firstOrNull{it.id==e.crewId},{it.shown.name}){e=e.copy(crewId=it.id)}}
        if(e.action==Action.ANSWER)Input("안내할 말",e.text,{e=e.copy(text=it)},true)
        Check("사용",e.enabled){e=e.copy(enabled=it)}
        Primary("저장"){runCatching{Switchboard.exception(s,l,e)}.onSuccess{n->store.update{it.putLine(l.change(n))};nav.back()}.onFailure{notify(it.message?:"저장하지 못했습니다.")}}
        if(old!=null)Danger("삭제"){store.update{it.putLine(l.change(l.copy(exceptions=l.exceptions.filterNot{a->a.id==item})))};nav.back()}
    }
}

/** A rehearsal: the owner plays the customer, and the same desk that answers real calls answers here. */
@Composable fun TrialScreen(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val s=store.state;val l=s.set(id);val direct=id.substringAfter('|',"").removePrefix("crew:")
    var now by rememberSaveable{mutableStateOf(Switchboard.now(s,l,koreaNow()).takeIf{it!=Situation.HOLD}?:Situation.OPEN)}
    var who by rememberSaveable{mutableStateOf("처음 온 손님")}
    var desk by remember{mutableStateOf<CallDesk?>(null)}
    var lines by remember{mutableStateOf<List<Turn>>(emptyList())}
    var ended by remember{mutableStateOf(false)};var busy by remember{mutableStateOf(false)}
    var text by remember{mutableStateOf("")};var fault by remember{mutableStateOf("")}
    val group=who.takeIf{it in Groups.all}
    // The owner did not pick up: that is when a crew is needed at all.
    val d=if(direct.isNotEmpty())Decision(Action.CREW,direct,Method.PHONE) else Switchboard.decide(s,l,"",now,true,group=group)
    fun start(){
        val k=CallDesk(s,l,d,if(CallPrefs.local(c))900 else 5000);desk=k
        val hello=k.opening();lines=listOf(Turn("assistant",hello.text));ended=hello.end;fault=""
    }
    fun say(){
        val k=desk?:return;val q=text.trim()
        if(q.isEmpty()||busy)return
        text="";fault="";busy=true;lines=lines+Turn("user",q)
        val history=lines.map{it.role to it.text}
        scope.launch{
            try{
                k.route(q)
                val system=k.prompt(q);val choice=Ai.choice(c,AiUse.CALL)
                val raw=if(AiRoute.cloud(choice))withContext(Dispatchers.IO){CallAi.complete(c,system,history,40000)} else Ai.local(c,choice,system,history,16000,300,150)
                val out=CallTalk.spoken(raw);k.heard(out)
                lines=lines+Turn("assistant",out.text.ifBlank{"감사합니다. 안녕히 계세요."});ended=out.end
            }catch(e:CancellationException){throw e}
            catch(e:Exception){fault=if((e as? CallAiException)?.code=="KEY")"설정 › AI에서 쓸 AI를 확인해 주세요." else e.message?.takeIf{m->m.any{it in '가'..'힣'}}?:"답을 받지 못했습니다. 인터넷을 확인하고 다시 말해 주세요."}
            finally{busy=false}
        }
    }
    fun finish(ok:Boolean){
        val k=desk
        if(lines.any{it.role=="user"}){
            val r=Record(lineId=l.id,crewId=k?.crewId.orEmpty(),crewName=k?.profile?.name.orEmpty(),caller=who+" 역할",channel=Record.TRIAL,turns=lines,status="시험",closed=true)
            store.update{it.putRecord(r)}
        }
        if(ok&&direct.isEmpty())store.update{x->x.lines.find{it.id==l.id}?.let{x.putLine(it.copy(tested=true))}?:x}
        nav.back()
    }
    DeskPage(if(direct.isEmpty())"시험 전화" else "크루 시험 전화",nav,emptyList(),0,back=true){Column(Modifier.padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(desk==null){
            DeskInfo("손님 역할로 말해 보세요. 실제 전화와 같은 방식으로 답합니다. 전화를 걸거나 문자를 보내지는 않습니다.")
            if(direct.isEmpty()){
                Label("언제",14f,650);Choices(Situation.entries.map{it.label},now.label){x->now=Situation.entries.first{it.label==x}}
                Label("누가",14f,650);Choices(listOf("처음 온 손님")+Groups.all,who){who=it}
                NoteBox(when{
                    d.action==Action.SKIP&&group==Groups.FAMILY->"크루가 받지 않고 평소처럼 울립니다."
                    d.action==Action.SKIP->"이 상황에서는 크루가 받지 않습니다."
                    l.rule(now).by==AnswerBy.AFTER_RING->"${l.ringSeconds}초 동안 내가 안 받으면 크루가 받습니다."
                    else->"크루가 바로 받습니다."})
            }
            if(d.action==Action.SKIP)Primary("이대로 좋아요"){finish(true)} else Primary("전화 걸기"){start()}
        }else{
            Chips{Chip("시험 중",Tone.ORANGE);if(direct.isEmpty())Chip(now.label+" · "+who,Tone.GRAY);desk!!.profile?.let{Chip(it.name,Tone.GRAY)}}
            lines.forEach{Speech(if(it.role=="user")"손님 (나)" else desk!!.profile?.name?:"AI 직원",it.text,it.role=="user")}
            if(busy)DeskInfo("답하는 중입니다.")
            if(fault.isNotEmpty())NeedLine(nav,fault,"models")
            if(ended)DeskInfo("크루가 통화를 마쳤습니다.")
            else{Input("손님이 할 말",text,{text=it.take(300)},placeholder="예) 내일 저녁 7시에 네 명 되나요?");DeskButton("말하기"){say()}}
            if(lines.any{it.role=="user"}){
                val kind=Work.guess(lines,desk!!.profile?.job.orEmpty())
                DeskHeading("통화가 끝나면 이런 업무 카드가 생겨요")
                DeskCard{DeskRow(Work.title(kind.first,kind.second),"빠진 것 · "+Work.form(kind.first).filter{it !in kind.second}.joinToString(", ").ifBlank{"없음"},{DeskBadge(icon=SsaiIcons.Time)},false)}
            }
            if(direct.isEmpty()){Primary("잘 받네요, 시험 마치기"){finish(true)};Secondary("고칠 게 있어요"){finish(false)}} else Primary("시험 마치기"){finish(true)}
            DeskLink("처음부터 다시"){desk=null;lines=emptyList();ended=false;fault=""}
        }
    }}
}
