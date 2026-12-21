package com.hitel.ssai

import androidx.compose.foundation.background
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
import java.time.LocalDateTime
import java.time.LocalTime

@Composable fun ReceiveScreen(store:SsaiStore,nav:Navigation){
    val s=store.state;val l=s.line()
    val records=s.records.filter{it.lineId in s.lines.map{a->a.id}}
    Page("받기",nav,false,actions={IconButton(onClick={nav.go("settings")}){Icon(Icons.Default.Settings,"설정")}}){
        Row{TextButton(onClick={}){Text("수신 관리",fontWeight=FontWeight.Bold)};TextButton(onClick={nav.go("records","phone")}){Text("응대 기록")}}
        Column(Modifier.fillMaxWidth().background(Blue,RoundedCornerShape(24.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text("전화 대신 받기",color=Color.White.copy(alpha=.8f));Text(if(l.enabled)"AI가 전화를 대신 받아요" else "전화 응대 꺼짐",fontSize=24.sp,fontWeight=FontWeight.Bold,color=Color.White)
            Text(PreviewPhoneEngine.capability(),fontSize=13.sp,color=Color.White.copy(alpha=.85f))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                listOf("받은 전화" to records.size,"처리 완료" to records.count{it.closed},"확인 필요" to records.count{it.pending}).forEach{(label,n)->TextButton(onClick={nav.go("records",if(label=="확인 필요")"pending" else "phone")}){Column(horizontalAlignment=Alignment.CenterHorizontally){Text(n.toString(),fontSize=24.sp,color=Color.White,fontWeight=FontWeight.Bold);Text(label,color=Color.White,fontSize=12.sp)}}}
            }
        }
        if(s.lines.size>1)Select("전화 경로",s.lines,l,{it.name}){v->store.update{it.copy(selectedLineId=v.id)}}
        CardBlock {
            Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(l.name,fontWeight=FontWeight.Bold);Hint(l.number.ifBlank{"번호 미등록"})};Switch(l.enabled,{v->store.update{it.putLine(l.copy(enabled=v))}})}
            Text(l.greeting)
            Hint(l.receiveWhen.label+" · ARS 번호 선택")
            Primary("전화 수신 테스트"){nav.go("trial",l.id)}
            Secondary("전화 설정"){nav.go("line",l.id)}
        }
        Section("ARS 번호 메뉴")
        Hint("지정한 번호를 제외한 모든 전화는 아래 메뉴로 안내합니다.")
        CardBlock{
            if(l.assignments.isEmpty())Hint("연결한 크루가 없습니다. 크루 없이도 본인 연결 요청과 메시지 접수가 가능합니다.")
            l.assignments.sortedBy{it.digit}.forEach{a->RowItem("${a.digit}번 · ${a.title}",a.method.label+(if(s.crew(a.crewId)?.operational==true)"" else " · 응대 불가")){nav.go("assignment",a.id)}}
            Text("0번 · 본인 연결 요청",fontWeight=FontWeight.SemiBold);Hint("요청 기록 접수")
            if(s.crews.any{it.operational})Primary("번호에 크루 연결"){nav.go("assignment")}
            else Primary("내 크루 만들기"){nav.go("create")}
            if(s.crews.isNotEmpty())Secondary("내 크루에서 운영 설정"){nav.tab("crews")}
        }
        Section("특정 전화번호 예외","추가"){nav.go("exception")}
        CardBlock{
            Hint("직접 지정한 번호만 별도로 처리합니다. 저장하지 않은 번호는 모두 ARS로 안내합니다.")
            if(l.exceptions.isEmpty())Hint("지정한 번호 없음")
            l.exceptions.forEach{e->RowItem(e.name.ifBlank{e.number},e.number+" · "+(s.crew(e.crewId)?.shown?.name?:e.action.label)+(if(e.enabled)"" else " · 꺼짐"),Icons.Default.Person){nav.go("exception",e.id)}}
            Secondary("전화번호 예외 추가"){nav.go("exception")}
        }
        Section("확인할 전화","전체 기록"){nav.go("records","phone")}
        CardBlock{val pending=records.filter{it.pending};if(pending.isEmpty())Hint("확인할 전화가 없습니다.");pending.take(3).forEach{RowItem(it.caller.ifBlank{"번호 미입력"},it.status){nav.go("record",it.id)}}}
        Secondary("추가 전화 경로 설정"){nav.go("line","new")}
        Hint("실제 통화, 문자 발송과 원격 연결은 아직 지원하지 않습니다. 설정과 시험 결과는 이 기기에 보관됩니다.")
    }
}
@Composable fun LineEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val old=store.state.lines.firstOrNull{it.id==id};var l by remember(id){mutableStateOf(old?:PhoneLine(name=""))}
    var confirm by remember{mutableStateOf(false)}
    Page(if(old==null)"전화 경로 추가" else "전화 수신 설정",nav){
        Input("전화 이름",l.name,{l=l.copy(name=it)})
        Input("전화번호 표기",l.number,{l=l.copy(number=it)})
        Select("대신 받을 시점",ReceiveWhen.entries,l.receiveWhen,{it.label}){l=l.copy(receiveWhen=it)}
        if(l.receiveWhen in listOf(ReceiveWhen.HOURS,ReceiveWhen.OUTSIDE)){
            Row(horizontalArrangement=Arrangement.spacedBy(1.dp)){(listOf(1,2,3,4,5,6,0)).forEach{n->FilterChip(n in l.days,{l=l.copy(days=if(n in l.days)l.days-n else l.days+n)},{Text("일월화수목금토"[n].toString())},modifier=Modifier.weight(1f))}}
            Input("시작 (HH:mm)",l.start,{l=l.copy(start=it)});Input("종료 (HH:mm)",l.end,{l=l.copy(end=it)})
        }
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
    var title by rememberSaveable{mutableStateOf(old?.title.orEmpty())}
    var confirm by remember{mutableStateOf(false)}
    val available=s.crews.filter{it.operational}
    Page(if(old==null)"ARS 번호에 크루 연결" else "ARS 번호 수정",nav){
        if(available.isEmpty()){Hint("운영 중인 크루가 없습니다. 크루를 만들고 교육 결과를 적용해 주세요.");Primary("내 크루 만들기"){nav.go("create")};return@Page}
        Select("ARS 번호",(1..9).filter{n->l.assignments.none{it.digit==n&&it.id!=id}},digit.takeIf{it!=0},{it.toString()+"번"}){digit=it}
        Select("AI 크루",available,available.firstOrNull{it.id==crewId},{it.live!!.profile.name}){crewId=it.id}
        Select("연결 방식",Method.entries,method,{it.label}){method=it}
        Input("ARS 안내 이름 (선택)",title,{title=it})
        Hint("전화 응대는 통화를 유지합니다. 보이는 ARS는 문자 링크 발송 성공 후에만 통화를 종료합니다.")
        Primary("번호 연결 저장",digit!=0&&crewId.isNotEmpty()&&method!=null){
            runCatching{Switchboard.assign(s,l,Assignment(old?.id?:uid(),digit,crewId,method!!,title.ifBlank{s.crew(crewId)?.live?.profile?.name.orEmpty()}))}
                .onSuccess{updated->store.update{it.putLine(updated)};nav.back()}.onFailure{notify(it.message?:"연결 오류")}
        }
        if(old!=null)Secondary("이 번호 삭제"){confirm=true}
    }
    if(confirm)Confirm("번호 삭제","크루는 유지하고 이 번호 연결만 해제합니다.",{confirm=false}){store.update{it.putLine(l.copy(assignments=l.assignments.filterNot{a->a.id==id}))};nav.back()}
}
@Composable fun ExceptionEditor(store:SsaiStore,nav:Navigation,id:String,notify:(String)->Unit){
    val s=store.state;val l=s.line();val old=l.exceptions.firstOrNull{it.id==id}
    var e by remember(id){mutableStateOf(old?:NumberException(number="",action=Action.MESSAGE))}
    var confirm by remember{mutableStateOf(false)}
    Page("특정 전화번호 예외",nav){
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
    fun route(d:Decision,t:Trial){trial=t.copy(step=Switchboard.step(d),decision=d)}
    fun record(t:Trial,status:String,pending:Boolean){val r=createRecord(store.state,l,t).copy(status=status,pending=pending,closed=!pending,turns=if(message.isBlank())emptyList()else listOf(Turn("user",message)));store.update{it.putRecord(r)};trial=t.copy(step=TrialStep.DONE,recordId=r.id)}
    fun consult(t:Trial){
        val c=store.state.crew(t.decision.crewId)
        if(c?.operational!=true){route(Decision(Action.MESSAGE),t);return}
        val r=createRecord(store.state,l,t);store.update{it.putRecord(r)};nav.go("record",r.id)
    }
    Page("전화 수신 테스트",nav){
        Badge("실제 전화·문자 미연결")
        if(trial==null){
            Input("수신 일시 · 한국 시간",time,{time=it});Input("발신 번호 · 시험용",caller,{caller=it});Check("전화를 받지 못한 상황",missed){missed=it}
            Primary("수신 시험 시작"){val dt=runCatching{LocalDateTime.parse(time)}.getOrNull();if(dt==null)notify("yyyy-MM-ddTHH:mm 형식으로 입력해 주세요.")else{val d=Switchboard.incoming(store.state,l,caller,dt,missed);trial=Trial(l.id,caller,missed,time,Switchboard.step(d),d)}}
        }else{
            val t=trial!!
            when(t.step){
                TrialStep.SKIP->{Text("대신 받지 않는 조건입니다.",fontWeight=FontWeight.Bold);Hint("현재 설정에서 이 전화에는 응대하지 않습니다.")}
                TrialStep.MENU->{Text(l.greeting,fontWeight=FontWeight.Bold);l.assignments.sortedBy{it.digit}.forEach{a->Primary("${a.digit}번 · ${a.title}"){route(Switchboard.choose(store.state,l,a.digit),t)}};Secondary("0번 · 본인 연결 요청"){route(Decision(Action.HUMAN),t)};Secondary("메시지 접수"){route(Decision(Action.MESSAGE),t)};Hint("실제 키패드가 아닌 기기 내 번호 선택 시험입니다.")}
                TrialStep.INVITE->{Section("보이는 ARS 문자 발송 시험");Hint("실제 문자를 발송하지 않습니다. 발송 성공 시험 후에만 전화 종료 상태로 바뀝니다.");Primary("문자 발송 성공 시험 · 전화 종료"){trial=Switchboard.sms(t,true)};Secondary("발송 실패 시험 · 전화 유지"){trial=Switchboard.sms(t,false)}}
                TrialStep.SMS_SENT->{Badge("전화 종료 · 문자 발송 성공 시험");Primary("보이는 ARS 상담 열기"){consult(t)}}
                TrialStep.SMS_FAILED->{Badge("발송 실패 · 전화 유지");Primary("메시지 접수"){route(Decision(Action.MESSAGE),t)};Secondary("다시 ARS 메뉴"){route(Decision(Action.MENU),t)}}
                TrialStep.CONSULT->{Text(s.crew(t.decision.crewId)?.live?.profile?.name.orEmpty());Badge("전화 유지 · 음성 응대 시험");Primary("크루 상담 시작"){consult(t)}}
                TrialStep.MESSAGE,TrialStep.HUMAN->{Section(if(t.step==TrialStep.HUMAN)"본인 연결 요청" else "메시지 접수");Input("용건 및 회신 요청",message,{message=it},true);Primary("요청 기록 접수",message.isNotBlank()){record(t,"확인 필요",true)};Hint("실제 본인 연결 또는 자동 통보는 실행되지 않습니다.")}
                TrialStep.ANSWER->{Text(t.decision.text);Primary("안내 완료"){record(t,"안내 완료",false)}}
                TrialStep.DONE->{Badge("시험 기록 저장 완료");Primary("기록 보기"){nav.go("record",t.recordId.orEmpty())}}
            }
            Secondary("수신 조건 변경"){trial=null;message=""}
        }
    }
}
