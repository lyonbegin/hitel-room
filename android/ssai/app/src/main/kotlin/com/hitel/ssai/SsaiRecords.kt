package com.hitel.ssai

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// 받기 › 기록: every call in one list, whoever took it.

internal fun receiveTabs(nav:Navigation)=listOf<Pair<String,()->Unit>>("지금" to {nav.tab("receive")},"응대 세트" to {nav.tab("sets")},"기록" to {nav.tab("records")})
private fun recordTitle(r:Record)=r.summary.ifBlank{r.turns.lastOrNull{it.role=="user"}?.let{it.label?:it.text}?:r.status}.take(80)
private const val corrected="답변을 교정했습니다."

@Composable internal fun RecordRow(r:Record,nav:Navigation)=DeskRow(r.caller.ifBlank{r.crewName.ifBlank{"번호 확인 안 됨"}},recordTitle(r)+"\n"+listOf(r.channel,if(r.crewName in listOf("내 통화","대신 전화","영상 상담"))"" else r.crewName,timeText(r.time)).filter{it.isNotBlank()}.joinToString(" · ")){nav.go("record",r.id)}
@Composable internal fun RecordsScreen(store:SsaiStore,nav:Navigation,crewId:String){
    var query by rememberSaveable{mutableStateOf("")};var filter by rememberSaveable(crewId){mutableStateOf("전체")}
    val kinds=mapOf("받은 전화" to Record.INCOMING,"건 전화" to Record.OUTGOING,"내 통화" to Record.OWN,"영상 상담" to Record.VIDEO)
    val crew=store.state.crew(crewId)
    val body:@Composable ColumnScope.()->Unit={
        Column(Modifier.padding(top=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Choices(listOf("전체")+kinds.keys+"시험",filter){filter=it}
            Input("검색",query,{query=it},placeholder="이름, 번호, 나눈 말")
            val rows=store.state.records.filter{r->(crewId.isEmpty()||r.crewId==crewId)&&(when(filter){"전체"->r.realCall;"시험"->!r.realCall;else->r.channel==kinds[filter]})&&(r.caller+r.crewName+r.summary+r.turns.joinToString{it.text}).contains(query.trim(),true)}.sortedByDescending{it.time}
            if(rows.isEmpty())DeskZero("표시할 기록이 없습니다.",if(filter=="시험")"응대 세트나 크루에서 시험하면 여기에 남습니다." else "크루가 받은 전화와 대신 건 전화가 여기에 남습니다.")
            else DeskCard{rows.take(200).forEach{RecordRow(it,nav)}}
        }
    }
    if(crew==null)DeskPage("받기",nav,receiveTabs(nav),2,content=body) else DeskPage(crew.shown.name+" 기록",nav,emptyList(),0,back=true,content=body)
}

@Composable internal fun RecordScreen(store:SsaiStore,record:Record,nav:Navigation,notify:(String)->Unit){
    var note by rememberSaveable{mutableStateOf("")};var reply by rememberSaveable{mutableStateOf("")};var question by rememberSaveable{mutableStateOf("")}
    var delete by remember{mutableStateOf(false)}
    fun save(r:Record){store.update{it.putRecord(r)}}
    val crew=store.state.crew(record.crewId);val card=store.state.cards.find{it.record==record.id}
    DetailPage("통화 기록",nav,listOf("삭제" to {delete=true})){
        Label(record.caller.ifBlank{record.crewName.ifBlank{"번호 확인 안 됨"}},20f,760)
        DeskInfo(listOf(record.channel,record.crewName,timeText(record.time)).filter{it.isNotBlank()}.distinct().joinToString(" · "))
        if(!record.realCall)Chips{Chip("시험",Tone.GRAY)}
        if(record.context.isNotBlank()&&record.channel==Record.OUTGOING)NoteBox("용건 · "+record.context)
        if(record.summary.isNotBlank()){DeskHeading("요약");NoteBox(record.summary)}
        if(card!=null)DeskCard{DeskRow(card.title.ifBlank{card.kind},"업무 카드 · "+card.state.label,{DeskBadge(icon=SsaiIcons.Time)}){nav.go("work",card.id)}}
        else if(record.pending)DeskButton("확인했어요"){save(record.copy(pending=false,closed=true,status="처리 완료"))}
        DeskHeading("나눈 말")
        record.turns.forEach{t->Speech(if(t.role=="user")(if(record.channel==Record.OWN)"통화 내용" else if(record.realCall)"상대방" else "손님 역할") else (if(record.channel==Record.VIDEO)"나" else record.crewName.ifBlank{"SSAI"}),t.label?:t.text,t.role=="user")}
        if(record.turns.isEmpty())DeskInfo("나눈 말이 없습니다.")
        if(crew!=null)Fold("크루에게 바른 답 가르치기"){
            Input("이런 질문에는",question,{question=it.take(120)},placeholder="예) 단체석 있나요?")
            Input("이렇게 답하기",reply,{reply=it.take(400)},true)
            DeskInfo("다음 전화부터 씁니다. 손님의 이름과 연락처는 적지 마세요.")
            Plain("가르치기"){
                if(reply.isBlank()||question.isBlank())notify("질문과 답을 적어 주세요.")
                else{
                    val next=crew.learn(question.trim(),reply.trim())
                    store.update{it.putCrew(next).putRecord(if(corrected in record.notes)record else record.copy(notes=record.notes+corrected))}
                    notify(if(next.live?.number!=crew.live?.number)"배웠습니다." else "초안에 넣었습니다. 시험한 뒤 적용해 주세요.");question="";reply=""
                }
            }
        }
        Fold("나만 보는 메모"+if(record.notes.isEmpty())"" else " ${record.notes.size}"){
            record.notes.forEach{NoteBox(it)}
            Input("메모",note,{note=it},true)
            Plain("메모 저장"){if(note.isNotBlank()){save(record.copy(notes=record.notes+note.trim()));note=""}}
        }
    }
    if(delete)Confirm("기록 삭제","이 통화의 기록과 메모를 지웁니다. 업무 카드는 남습니다.",{delete=false}){store.update{it.copy(records=it.records.filterNot{r->r.id==record.id})};nav.back()}
}
