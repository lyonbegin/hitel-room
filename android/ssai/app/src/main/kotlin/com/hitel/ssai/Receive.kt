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
import java.time.LocalDateTime
import java.time.LocalTime

@Composable fun ReceiveScreen(store:SsaiStore,nav:Navigation){
    val s=store.state;val l=s.line()
    val records=s.records.filter{it.lineId in s.lines.map{a->a.id}&&it.channel!=Record.OWN}
    val pending=records.filter{it.pending}
    var picking by remember{mutableStateOf(false)}
    val context=LocalContext.current
    var liveOn by remember{mutableStateOf(CallPrefs.live(context))}
    DeskPage("받기",nav,listOf("수신 관리" to {},"응대 기록" to {nav.go("records","phone")}),0,right={
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.padding(end=6.dp)){
            val on=liveOn&&l.enabled
            Box(Modifier.size(7.dp).background(if(on)Color(0xff2fa36b) else Color(0xffdf9a40),CircleShape));Label(if(on)"실제 응대 켜짐" else "실제 응대 꺼짐",12f,500,Color(0xff536362))
        }
    }){
        // Summary card
        Column(Modifier.fillMaxWidth().padding(top=18.dp,bottom=6.dp)
            .background(Brush.linearGradient(listOf(Color(0xfff1f5ff),Color(0xffe6eeff))),RoundedCornerShape(23.dp))
            .border(1.dp,Color(0xffdce6ff),RoundedCornerShape(23.dp)).padding(start=16.dp,end=16.dp,top=19.dp,bottom=15.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Box(Modifier.size(48.dp).background(Blue,RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center){Icon(SsaiIcons.Phone,null,Modifier.size(27.dp),tint=Color.White)}
                Column(Modifier.weight(1f)){
                    Label("전화 대신 받기",13f,650,Color(0xff536c9c))
                    Label(if(!l.enabled)"전화 응대 꺼짐" else if(liveOn)"AI가 전화를 대신 받아요" else "전화 연결 전이에요",21f,780,Color(0xff17376c))
                }
            }
            Label(if(liveOn)"통화 모델 "+CallPrefs.engineName(context)+" · 텍스트 통화로 응대" else "지금은 설정과 시험만 됩니다. 켜면 이 휴대폰에 오는 전화를 AI가 받습니다.",12f,550,Color(0xff52668b),Modifier.padding(vertical=13.dp))
            DeskButton(if(liveOn)"실제 전화 응대 끄기" else "실제 전화 응대 켜기",Modifier.fillMaxWidth().padding(bottom=12.dp),SsaiIcons.Phone,if(liveOn)Color.White else Blue,if(liveOn)Color(0xff26364e) else Color.White,if(liveOn)Color(0xffdce4f0) else null){
                if(liveOn){CallCenter.setLive(context,false);liveOn=false}
                else if(CallCenter.ready(context)){CallCenter.setLive(context,true);liveOn=true}
                else nav.go("phoneSetup")
            }
            Row(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(16.dp)).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                listOf("받은 전화" to records.size,"처리 완료" to records.count{it.closed},"확인 필요" to pending.size).forEach{(label,n)->
                    Column(Modifier.weight(1f).heightIn(min=73.dp).clip(RoundedCornerShape(12.dp)).clickable{nav.go("records",if(label=="확인 필요")"pending" else "phone")},
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                        Label(n.toString(),24f,800,if(label=="확인 필요")Color(0xffa15a19) else Blue,line=1.1f)
                        Label(label,12f,600,Color(0xff566784))
                    }
                }
            }
        }
        OwnCalls.session?.takeIf{it.live}?.let{Spacer(Modifier.height(8.dp));OwnCallCard(it)}
        FaceCall.state?.let{f->Spacer(Modifier.height(8.dp));DeskCard{DeskRow(if(f.live)"상대방에게 내 얼굴을 보여 주는 중" else "영상 상담 준비됨",f.who,{DeskBadge(icon=Lucide.Camera)}){nav.go("face")}}}
        if(FaceCall.state==null&&CallCenter.live==null)CallCenter.ownCall?.let{number->
            Spacer(Modifier.height(8.dp))
            DeskCard{Column(Modifier.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Chips{Chip("내 통화")}
                Label(number.ifBlank{"통화 중"},17f,750)
                DeskInfo("전화를 끊지 않고 상대방에게 내 얼굴을 보여 줄 수 있습니다. 상대방은 앱이 없어도 됩니다.")
                DeskButton("영상 상담",icon=Lucide.Camera){nav.go("face","call:"+number)}
            }}
        }
        CallCenter.live?.let{call->
            Spacer(Modifier.height(8.dp))
            DeskCard{
                Column(Modifier.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Chips{Chip(if(call.owner)"직접 통화 중" else call.status.label);Chip(if(call.incoming)"대신 받은 전화" else "대신 건 전화",Tone.GRAY)}
                    Label(call.who,17f,750)
                    if(FaceCall.state?.fromMenu==true&&!call.owner)DeskButton("얼굴 보이며 이어받기",icon=Lucide.Camera){nav.go("face","menu")}
                    if(call.stuck)DeskInfo("AI가 통화를 이어가지 못하고 있습니다. 통화 화면에서 직접 이어받아 주세요.")
                    call.lines.takeLast(6).forEach{Speech(if(it.role=="user")"상대방" else "AI",it.text,it.role=="user")}
                    DeskInfo("통화 중에는 삼성 통화 화면이 보여야 AI가 듣고 답할 수 있습니다.")
                    DeskButton("통화 화면 보기"){com.aicallagent.app.CallAccessibilityService.showCall()}
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        if(!call.owner)DeskButton("내가 이어받기",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){CallCenter.takeOver()}
                        DeskButton("끊기",Modifier.weight(1f),background=Color.White,color=Color(0xff9b2c2c),outline=Color(0xffdce4f0)){CallCenter.hangUp()}
                    }
                }
            }
        }
        if(s.lines.size>1)Row(Modifier.heightIn(min=64.dp).clickable{picking=true},verticalAlignment=Alignment.CenterVertically){
            Label(l.name,18f,750);Spacer(Modifier.width(8.dp));Icon(SsaiIcons.Down,"전화 경로 선택",Modifier.size(17.dp))
        }
        // Phone card
        Column(Modifier.fillMaxWidth().padding(top=6.dp).background(Color(0xff131b2d),RoundedCornerShape(22.dp)).padding(17.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Label(l.name+" · "+l.number.ifBlank{"번호 미등록"},13f,500,Color(0xffb9dad3),Modifier.weight(1f))
                Row(Modifier.heightIn(min=36.dp).clip(RoundedCornerShape(25.dp)).background(if(l.enabled)Color(0xff24574e) else Color(0xff32514e))
                    .toggleable(l.enabled,role=Role.Switch){v->store.update{it.putLine(l.copy(enabled=v))}}.padding(horizontal=11.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(7.dp).background(Color(0xff73e1ab),CircleShape));Spacer(Modifier.width(6.dp))
                    Label(if(l.enabled)"경로 켜짐" else "경로 꺼짐",12f,650,if(l.enabled)Color(0xffd1f8e8) else Color(0xfff5e3ce))
                }
            }
            Row(Modifier.padding(top=19.dp,bottom=15.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Icon(SsaiIcons.Voice,null,Modifier.padding(top=4.dp).size(20.dp),tint=Color(0xff90e3c9))
                Label(l.greeting,17f,600,Color.White,line=1.65f)
            }
            HorizontalDivider(color=Color(0xff386059))
            Row(Modifier.fillMaxWidth().heightIn(min=42.dp).clickable{nav.go("line",l.id)},verticalAlignment=Alignment.CenterVertically){
                Label(l.receiveWhen.label+" · ARS 번호 선택",13f,500,Color(0xffc8e3dd),Modifier.weight(1f))
                Icon(SsaiIcons.Edit,null,Modifier.size(16.dp),tint=Color(0xffc8e3dd))
            }
            Row(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                DeskButton("전화 수신 테스트",Modifier.weight(1f),SsaiIcons.Play,Color.White,Blue){nav.go("trial",l.id)}
                DeskButton("전화 설정",Modifier.weight(1f),background=Color(0xff26364e),outline=Color(0xff52617a)){nav.go("line",l.id)}
            }
        }
        DeskHeading("ARS 번호 메뉴")
        DeskInfo("지정한 번호를 제외한 모든 전화는 아래 메뉴로 안내합니다. 실제 전화에서는 번호를 누르는 대신 말로 고릅니다.",Modifier.padding(bottom=8.dp))
        DeskCard{
            if(l.assignments.isEmpty())DeskZero("연결한 번호가 없습니다.","번호마다 AI 콜이나 영상 상담을 연결할 수 있습니다.")
            l.assignments.sortedBy{it.digit}.forEach{a->
                DeskRow(a.digit.toString()+"번 · "+a.title,if(a.video)"영상 상담 · 못 받으면 "+(s.crew(a.crewId)?.takeIf{it.operational}?.shown?.name?:"메시지 접수") else "AI 콜 · "+a.method.label+(if(s.crew(a.crewId)?.operational==true)"" else " · 응대 불가"),{DeskBadge(a.digit.toString())}){nav.go("assignment",a.id)}
                HorizontalDivider(color=Color(0xffedf1f0))
            }
            DeskRow("본인 연결 요청","요청 기록 접수",{DeskBadge("0")},chevron=false)
            val ready=s.crews.any{it.operational}
            DeskButton("번호 추가",icon=SsaiIcons.Add){nav.go("assignment")}
            Spacer(Modifier.height(8.dp))
            if(ready){DeskButton("새 크루 만들기",background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){nav.go("create")};Spacer(Modifier.height(10.dp))}
            else if(s.crews.isEmpty()){DeskButton("내 크루 만들기",background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){nav.go("create")};Spacer(Modifier.height(10.dp))}
            else DeskLink("내 크루에서 운영 설정"){nav.tab("crews")}
        }
        DeskHeading("특정 전화번호 예외","추가"){nav.go("exception")}
        DeskCard{
            DeskInfo("직접 지정한 번호만 별도로 처리합니다. 저장하지 않은 번호는 모두 ARS로 안내합니다.",Modifier.padding(top=8.dp))
            if(l.exceptions.isEmpty())DeskZero("지정한 번호 없음")
            l.exceptions.forEach{e->DeskRow(e.name.ifBlank{e.number},e.number+" · "+(s.crew(e.crewId)?.shown?.name?:e.action.label)+(if(e.enabled)"" else " · 꺼짐"),{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("exception",e.id)}}
            DeskButton("전화번호 예외 추가",icon=SsaiIcons.Add,background=Color(0xfff1f5ff),color=Blue){nav.go("exception")}
            Spacer(Modifier.height(8.dp))
        }
        DeskHeading("확인할 전화","전체 기록"){nav.go("records","phone")}
        DeskCard{
            if(pending.isEmpty())DeskZero("확인할 전화가 없습니다.")
            pending.take(3).forEach{r->DeskRow(r.caller.ifBlank{"번호 미입력"},r.status+" · "+timeText(r.time)){nav.go("record",r.id)}}
        }
        Spacer(Modifier.height(8.dp))
        DeskLink("추가 전화 경로 설정"){picking=true}
        DeskLink("전화 연결과 권한"){nav.go("phoneSetup")}
        DeskLink("내 통화 글로 남기기"){nav.go("recording")}
        DeskLink("영상 상담 화면 열기"){nav.go("face")}
        DeskInfo("실제 응대는 내 휴대전화 경로에 적용됩니다. 다른 전화로 돌려주기는 지원하지 않습니다. 기록은 이 기기에 저장됩니다.")
    }
    if(picking)Sheet("수신 경로 선택",{picking=false}){
        s.lines.forEach{line->ChoiceRow(line.name+" · "+if(line.enabled)line.receiveWhen.label else "응대 꺼짐",if(line.id==l.id)Lucide.Check else null,line.id==l.id){
            store.update{it.copy(selectedLineId=line.id)};picking=false}}
        Spacer(Modifier.height(12.dp))
        DeskButton("새 경로 추가",icon=SsaiIcons.Add){picking=false;nav.go("line","new")}
    }
}
@Composable private fun FormSheet(title:String,nav:Navigation,content:@Composable ColumnScope.()->Unit){
    Sheet(title,{nav.back()}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)}
}
@Composable fun LineEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val old=store.state.lines.firstOrNull{it.id==id};var l by remember(id){mutableStateOf(old?:PhoneLine(name=""))}
    var confirm by remember{mutableStateOf(false)}
    FormSheet(if(old==null)"전화 경로 추가" else "전화 수신 설정",nav){
        Input("전화 이름",l.name,{l=l.copy(name=it)})
        Input("전화번호 표기",l.number,{l=l.copy(number=it)})
        Select("대신 받을 시점",ReceiveWhen.entries,l.receiveWhen,{it.label}){l=l.copy(receiveWhen=it)}
        if(l.receiveWhen in listOf(ReceiveWhen.HOURS,ReceiveWhen.OUTSIDE)){
            Row(horizontalArrangement=Arrangement.spacedBy(1.dp)){(listOf(1,2,3,4,5,6,0)).forEach{n->FilterChip(n in l.days,{l=l.copy(days=if(n in l.days)l.days-n else l.days+n)},{Text("일월화수목금토"[n].toString())},modifier=Modifier.weight(1f))}}
            Input("시작 (HH:mm)",l.start,{l=l.copy(start=it)});Input("종료 (HH:mm)",l.end,{l=l.copy(end=it)})
        }
        if(l.receiveWhen==ReceiveWhen.MISSED)Select("몇 초 울린 뒤 받을까요",listOf(10,15,20,25),l.ringSeconds,{it.toString()+"초"}){l=l.copy(ringSeconds=it)}
        Input("ARS 첫인사",l.greeting,{l=l.copy(greeting=it)},true)
        Primary("설정 저장"){
            if(l.name.isBlank()||l.greeting.isBlank()|| (l.receiveWhen in listOf(ReceiveWhen.HOURS,ReceiveWhen.OUTSIDE)&&(l.days.isEmpty()||runCatching{LocalTime.parse(l.start);LocalTime.parse(l.end)}.isFailure)))notify("이름, 첫인사, 응대 시간을 확인해 주세요.")
            else {store.update{it.putLine(l)};nav.back()}
        }
        if(old!=null&&store.state.lines.size>1)Secondary("전화 경로 삭제"){confirm=true}
    }
    if(confirm)Confirm("전화 경로 삭제","이 경로의 ARS 연결·예외 설정을 삭제합니다. 이전 기록은 유지됩니다.",{confirm=false}){
        store.update{s->val lines=s.lines.filterNot{it.id==l.id};s.copy(lines=lines,selectedLineId=lines.first().id)};nav.back()
    }
}
@Composable fun AssignmentEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.line();val old=l.assignments.firstOrNull{it.id==id}
    var digit by rememberSaveable{mutableIntStateOf(old?.digit?:0)}
    var crewId by rememberSaveable{mutableStateOf(old?.crewId?:id.removePrefix("crew:").takeIf{id.startsWith("crew:")}.orEmpty())}
    var method by rememberSaveable{mutableStateOf(old?.method)}
    var video by rememberSaveable{mutableStateOf(old?.video==true)}
    var title by rememberSaveable{mutableStateOf(old?.title.orEmpty())}
    var confirm by remember{mutableStateOf(false)}
    val available=s.crews.filter{it.operational}
    FormSheet(if(old==null)"ARS 번호 추가" else "ARS 번호 수정",nav){
        Select("ARS 번호",(1..9).filter{n->l.assignments.none{it.digit==n&&it.id!=id}},digit.takeIf{it!=0},{it.toString()+"번"}){digit=it}
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Label("이 번호를 고르면",14f,650)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Pill("AI 콜",!video){video=false};Pill("영상 상담",video){video=true}}
        }
        if(video){
            Hint("상대방 휴대폰으로 주소를 문자로 보내고 나에게 알립니다. 내가 이어받으면 상대방이 내 얼굴을 보면서 전화로 이야기합니다.")
            Select("내가 못 받을 때",listOf("")+available.map{it.id},crewId.takeIf{c->c.isEmpty()||available.any{it.id==c}}?:"",{c->available.firstOrNull{it.id==c}?.let{"AI 크루 · "+it.live!!.profile.name}?:"메시지 접수"}){crewId=it}
            Input("ARS 안내 이름 (선택)",title,{title=it},placeholder="영상 상담")
            Primary("번호 연결 저장",digit!=0){
                runCatching{Switchboard.assign(s,l,Assignment(old?.id?:uid(),digit,crewId.takeIf{c->available.any{it.id==c}}.orEmpty(),Method.PHONE,title.ifBlank{"영상 상담"},true))}
                    .onSuccess{updated->store.update{it.putLine(updated)};nav.back()}.onFailure{notify(it.message?:"연결 오류")}
            }
        }else if(available.isEmpty()){Hint("운영 중인 크루가 없습니다. 크루를 만들고 교육 결과를 적용해 주세요.");Primary("내 크루 만들기"){nav.go("create")}}
        else{
            Select("AI 크루",available,available.firstOrNull{it.id==crewId},{it.live!!.profile.name}){crewId=it.id}
            Select("연결 방식",Method.entries,method,{it.label}){method=it}
            Input("ARS 안내 이름 (선택)",title,{title=it})
            Hint("전화 응대는 통화를 유지합니다. 보이는 ARS는 문자 링크 발송 성공 후에만 통화를 종료합니다.")
            Primary("번호 연결 저장",digit!=0&&available.any{it.id==crewId}&&method!=null){
                runCatching{Switchboard.assign(s,l,Assignment(old?.id?:uid(),digit,crewId,method!!,title.ifBlank{s.crew(crewId)?.live?.profile?.name.orEmpty()}))}
                    .onSuccess{updated->store.update{it.putLine(updated)};nav.back()}.onFailure{notify(it.message?:"연결 오류")}
            }
        }
        if(old!=null)Secondary("이 번호 삭제"){confirm=true}
    }
    if(confirm)Confirm("번호 삭제","크루는 유지하고 이 번호 연결만 해제합니다.",{confirm=false}){store.update{it.putLine(l.copy(assignments=l.assignments.filterNot{a->a.id==id}))};nav.back()}
}
@Composable fun ExceptionEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.line();val old=l.exceptions.firstOrNull{it.id==id}
    var e by remember(id){mutableStateOf(old?:NumberException(number="",action=Action.MESSAGE))}
    var confirm by remember{mutableStateOf(false)}
    FormSheet("특정 전화번호 예외",nav){
        Input("이름 (선택)",e.name,{e=e.copy(name=it)});Input("전화번호",e.number,{e=e.copy(number=it)})
        Select("응대 방법",listOf(Action.MESSAGE,Action.HUMAN,Action.ANSWER,Action.CREW),e.action,{it.label}){e=e.copy(action=it)}
        if(e.action==Action.CREW){val crews=s.crews.filter{it.operational};Select("AI 크루",crews,crews.firstOrNull{it.id==e.crewId},{it.shown.name}){e=e.copy(crewId=it.id)}
            Select("연결 방식",Method.entries,e.method,{it.label}){e=e.copy(method=it)}}
        if(e.action==Action.ANSWER)Input("지정 안내 문구",e.text,{e=e.copy(text=it)},true)
        Check("예외 사용",e.enabled){e=e.copy(enabled=it)}
        Hint("번호가 정확히 일치할 때만 적용합니다. 알 수 없는 번호는 일반 ARS로 연결합니다.")
        Primary("예외 저장"){runCatching{Switchboard.exception(s,l,e)}.onSuccess{updated->store.update{it.putLine(updated)};nav.back()}.onFailure{notify(it.message?:"저장 오류")}}
        if(old!=null)Secondary("예외 삭제"){confirm=true}
    }
    if(confirm)Confirm("예외 삭제","이 번호는 기본 ARS로 안내됩니다.",{confirm=false}){store.update{it.putLine(l.copy(exceptions=l.exceptions.filterNot{a->a.id==id}))};nav.back()}
}
private fun createRecord(s:AppState,l:PhoneLine,t:Trial):Record {
    val c=s.crew(t.decision.crewId);val version=c?.live
    return Record(lineId=l.id,crewId=c?.id.orEmpty(),crewName=version?.profile?.name.orEmpty(),caller=t.caller,
        channel=if(t.phoneEnded)"보이는 ARS 시험" else "전화 수신 시험",profile=version?.profile,version=version?.number?:0,
        turns=version?.let{listOf(Turn("assistant",it.profile.hello))}?:emptyList())
}
@Composable fun TrialScreen(store:SsaiStore,nav:Navigation,lineId:String,notify:(String)->Unit){
    val s=store.state;val l=s.lines.firstOrNull{it.id==lineId}?:s.line()
    var caller by rememberSaveable{mutableStateOf("")};var missed by rememberSaveable{mutableStateOf(true)}
    var time by rememberSaveable{mutableStateOf(koreaNow().withSecond(0).withNano(0).toString())}
    var trial by remember{mutableStateOf<Trial?>(null)}
    var message by rememberSaveable{mutableStateOf("")}
    var sender by rememberSaveable{mutableStateOf("")};var contact by rememberSaveable{mutableStateOf("")}
    var agreed by rememberSaveable{mutableStateOf(false)};var talking by rememberSaveable{mutableStateOf("")}
    fun route(d:Decision,t:Trial){trial=t.copy(step=Switchboard.step(d),decision=d)}
    fun record(t:Trial,status:String,pending:Boolean){val made=createRecord(store.state,l,t);val r=made.copy(caller=listOf(sender,contact,made.caller).filter{it.isNotBlank()}.joinToString(" · "),status=status,pending=pending,closed=!pending,turns=if(message.isBlank())emptyList()else listOf(Turn("user",message)));store.update{it.putRecord(r)};trial=t.copy(step=TrialStep.DONE,recordId=r.id)}
    fun consult(t:Trial){
        val c=store.state.crew(t.decision.crewId)
        if(c?.operational!=true){route(Decision(Action.MESSAGE),t);return}
        val r=createRecord(store.state,l,t);store.update{it.putRecord(r)};talking=r.id
    }
    Page(if(trial==null)"전화 수신 테스트" else l.name,nav,actions={if(trial!=null)DeskLink("시험 종료"){nav.tab("receive")}}){
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){Badge(if(trial==null)"실제 전화·문자 미연결" else "전화 수신 시험")}
            if(trial!=null)DeskLink("수신 조건 변경"){trial=null;message="";talking="";agreed=false}
        }
        if(trial==null){
            Input("수신 일시 · 한국 시간",time,{time=it});Input("발신 번호 · 시험용",caller,{caller=it});Check("전화를 받지 못한 상황",missed){missed=it}
            Primary("수신 시험 시작"){val dt=runCatching{LocalDateTime.parse(time)}.getOrNull();if(dt==null)notify("yyyy-MM-ddTHH:mm 형식으로 입력해 주세요.")else{val d=Switchboard.incoming(store.state,l,caller,dt,missed);trial=Trial(l.id,caller,missed,time,Switchboard.step(d),d)}}
        }else if(store.state.records.any{it.id==talking}){
            val record=store.state.records.first{it.id==talking}
            Badge(if(trial!!.phoneEnded)"보이는 ARS · 웹 상담 시험" else "전화 유지 · 음성 응대 시험")
            TalkPanel(store,record,record.profile?:Profile())
            Plain("운영자 기록 확인"){nav.go("record",record.id)}
            Plain("테스트 마치기"){nav.tab("receive")}
        }else{
            val t=trial!!
            when(t.step){
                TrialStep.SKIP->{Text("대신 받지 않는 조건입니다.",fontWeight=FontWeight.Bold);Hint("현재 설정에서 이 전화에는 응대하지 않습니다.")}
                TrialStep.MENU->{
                    Column(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Icon(SsaiIcons.Voice,null,Modifier.size(34.dp),tint=Blue)
                        Label(l.greeting,17f,700,line=1.55f,align=TextAlign.Center)
                    }
                    Section("번호로 선택하기")
                    DeskCard{
                        l.assignments.sortedBy{it.digit}.forEach{a->
                            DeskRow(a.title,if(a.video)"영상 상담" else a.method.label,{DeskBadge(a.digit.toString())}){route(Switchboard.choose(store.state,l,a.digit),t)}
                            HorizontalDivider(color=LineColor)
                        }
                        DeskRow("본인 연결 요청","",{DeskBadge("0")}){route(Decision(Action.HUMAN),t)}
                    }
                    Pill("메시지 남기기"){route(Decision(Action.MESSAGE),t)}
                    Hint("실제 키패드가 아닌 기기 내 번호 선택 시험입니다.")
                }
                TrialStep.INVITE->{Section("보이는 ARS 문자 발송 시험");Hint("실제 문자를 발송하지 않습니다. 발송 성공 시험 후에만 전화 종료 상태로 바뀝니다.");Primary("문자 발송 성공 시험 · 전화 종료"){trial=Switchboard.sms(t,true)};Secondary("발송 실패 시험 · 전화 유지"){trial=Switchboard.sms(t,false)}}
                TrialStep.SMS_SENT->{Badge("전화 종료 · 문자 발송 성공 시험");Primary("보이는 ARS 상담 열기"){consult(t)}}
                TrialStep.SMS_FAILED->{Badge("발송 실패 · 전화 유지");Primary("메시지 접수"){route(Decision(Action.MESSAGE),t)};Secondary("다시 ARS 메뉴"){route(Decision(Action.MENU),t)}}
                TrialStep.VIDEO->{
                    Badge("영상 상담 시험");Text("실제 전화에서는 이때 상대방에게 주소가 문자로 가고, 나에게 ‘얼굴 보이며 이어받기’ 알림이 뜹니다.")
                    Hint("여기서는 문자를 보내지 않습니다. 아래에서 주소를 만들어 다른 기기로 직접 열어 볼 수 있습니다.")
                    Primary("영상 상담 화면 열기"){nav.go("face")}
                    Secondary("내가 못 받은 상황 시험"){if(s.crew(t.decision.crewId)?.operational==true)route(Decision(Action.CREW,t.decision.crewId,Method.PHONE),t) else route(Decision(Action.MESSAGE),t)}
                }
                TrialStep.CONSULT->{Text(s.crew(t.decision.crewId)?.live?.profile?.name.orEmpty());Badge("전화 유지 · 음성 응대 시험");Primary("크루 상담 시작"){consult(t)}}
                TrialStep.MESSAGE,TrialStep.HUMAN->{
                    val human=t.step==TrialStep.HUMAN
                    Section(if(human)"본인 연결 요청" else "메시지 남기기")
                    Input("연락하신 분",sender,{sender=it},placeholder="예) 방문 고객")
                    Input("회신 방법",contact,{contact=it},placeholder="예) 이 채널로 회신")
                    Input("남길 용건",message,{message=it},true,"원하시는 내용을 적어 주세요.")
                    Check("입력한 내용을 이 기기의 응대 기록에 저장합니다.",agreed){agreed=it}
                    Hint("실제 통화나 발송은 이루어지지 않습니다. 시험 정보만 입력해 주세요.")
                    Primary(if(human)"연결 요청 남기기" else "메시지 접수"){
                        if(message.isBlank()||!agreed)notify("용건을 적고 저장에 동의해 주세요.") else record(t,"확인 필요",true)
                    }
                }
                TrialStep.ANSWER->{Text(t.decision.text);Primary("안내 완료"){record(t,"안내 완료",false)}}
                TrialStep.DONE->{
                    DeskZero("접수 완료","이 기기의 응대 기록에 저장했습니다.")
                    Primary("운영자 기록 확인"){nav.go("record",t.recordId.orEmpty())}
                    Secondary("테스트 마치기"){nav.tab("receive")}
                }
            }
        }
    }
}
