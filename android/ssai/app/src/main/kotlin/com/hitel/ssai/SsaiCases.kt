package com.hitel.ssai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// The record list and case screens (desk.js history/detail, studio.js caseView).

private fun recordTitle(r:Record)=(r.turns.lastOrNull{it.role=="user"}?.let{it.label?:it.text}?:r.caller.ifBlank{r.status}).take(80)

private const val corrected="답변을 교정했습니다."

@Composable fun ImproveScreen(store:SsaiStore,nav:Navigation){
    StudioPage("답변을 보완할 질문",nav){
        var any=false
        store.state.crews.forEach{c->
            val mine=store.state.records.filter{it.crewId==c.id}
            val groups=listOf("근거 부족" to mine.filter{it.lastAction=="확인 필요"},"답변 교정" to mine.filter{corrected in it.notes},"인계 요청" to mine.filter{it.handler=="직접 응대"})
                .filter{it.second.isNotEmpty()}
            if(groups.isNotEmpty()){
                any=true
                DeskHeading(c.shown.name)
                groups.forEach{(name,items)->key(c.id,name){Fold("$name ${items.size}건",true){
                    items.forEach{r->DeskRow(recordTitle(r),r.channel+" · "+timeText(r.time)){nav.go("record",r.id)}}
                }}}
            }
        }
        if(!any)DeskZero("보완할 질문이 없습니다.","근거 부족, 수정한 답변, 인계 요청을 여기에 모읍니다.")
    }
}

@Composable fun RecordsScreen(store:SsaiStore,nav:Navigation,kind:String){
    val phone=kind=="phone"||kind=="pending"
    val crewSide=!phone
    var query by rememberSaveable{mutableStateOf("")};var filter by rememberSaveable{mutableStateOf(if(kind=="pending")"확인 필요" else "전체")}
    var picked by rememberSaveable{mutableStateOf(if(kind.isNotBlank()&&kind !in listOf("phone","pending","crew"))kind else "")}
    val s=store.state
    val data=s.records.filter{r->(if(phone)r.lineId.isNotBlank()||r.channel==Record.OUTGOING else r.crewId.isNotBlank())&&(picked.isEmpty()||(if(phone)r.lineId==picked else r.crewId==picked))}
    val body:@Composable ColumnScope.()->Unit={
        Column(Modifier.padding(top=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            if(crewSide&&data.isNotEmpty())Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                listOf("전체" to data.size,"확인 필요" to data.count{it.pending},"처리 완료" to data.count{it.closed}).forEach{(name,n)->
                    DeskButton("$n\n$name",Modifier.weight(1f),background=if(filter==name)Color(0xffe9f0ff) else Color(0xfff3f6fb),color=if(filter==name)Blue else Color(0xff52617a)){filter=name}
                }
            }
            DeskHeading(if(phone)"확인할 연락 ${data.count{it.pending}}건" else "응대 기록","필터 초기화"){filter="전체";query="";picked=""}
            if(crewSide&&data.any{it.lastAction=="확인 필요"||it.handler=="직접 응대"||corrected in it.notes})
                DeskCard{DeskRow("답변을 보완할 질문","미해결 문의와 수정한 답변",{DeskBadge(icon=SsaiIcons.Book)}){nav.go("improve")}}
            if(data.isNotEmpty())DeskInfo("실제 통화와 수신 테스트, 미리보기 기록이 함께 표시됩니다.")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Box(Modifier.weight(1f)){
                    val options=listOf("")+if(phone)s.lines.map{it.id} else s.crews.map{it.id}
                    Select(if(phone)"경로" else "크루",options,picked,{id->if(id.isEmpty())(if(phone)"모든 경로" else "모든 크루") else if(phone)s.lines.firstOrNull{it.id==id}?.name.orEmpty() else s.crew(id)?.shown?.name.orEmpty()}){picked=it}
                }
                Box(Modifier.weight(1f)){Input("검색",query,{query=it},placeholder="용건, 이름")}
            }
            if(phone||data.isEmpty())Choices(listOf("전체","확인 필요","처리 완료"),filter){filter=it}
            val rows=data.filter{r->(when(filter){"확인 필요"->r.pending;"처리 완료"->r.closed;else->true})&&(r.caller+r.crewName+r.channel+r.turns.joinToString{it.text}).contains(query,true)}.sortedByDescending{it.time}
            if(rows.isNotEmpty())DeskCard{rows.forEach{r->
                DeskRow(recordTitle(r),listOf(r.channel,r.crewName,timeText(r.time)).filter{it.isNotBlank()}.joinToString(" · ")){nav.go("record",r.id)}
                Chip(r.status,if(r.pending)Tone.ORANGE else Tone.GRAY);Spacer(Modifier.height(8.dp))
            }} else DeskZero("표시할 기록이 없습니다.","수신 테스트에서 안내를 마치거나 요청을 남기면 여기에서 확인할 수 있습니다.")
        }
    }
    if(phone)DeskPage("받기",nav,listOf("수신 관리" to {nav.tab("receive")},"응대 기록" to {}),1,content=body)
    else DeskPage("AI 크루",nav,crewTabs(nav),2,content=body)
}

@Composable fun RecordScreen(store:SsaiStore,record:Record,nav:Navigation,notify:(String)->Unit){
    var q by rememberSaveable{mutableStateOf("")};var note by rememberSaveable{mutableStateOf("")}
    var reply by rememberSaveable{mutableStateOf("")};var keyword by rememberSaveable{mutableStateOf("")}
    var scopeChoice by rememberSaveable{mutableStateOf("이번 상담만")}
    var delete by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope();var busy by remember{mutableStateOf(false)}
    fun save(r:Record){store.update{it.putRecord(r)}}
    val byCrew=record.crewId.isNotBlank()
    val crew=store.state.crew(record.crewId)
    StudioPage(if(byCrew)"상담 상세" else "응대 상세",nav,if(byCrew)"운영자" else ""){
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){DeskHeading(record.crewName.ifBlank{"ARS 자체 응대"})}
            Chip(record.status,if(record.pending)Tone.ORANGE else Tone.GRAY)
        }
        DeskInfo(record.channel+" · "+timeText(record.time)+(if(byCrew)" · ${if(record.realCall)"크루" else "연습 상담"} v${record.version}" else ""))
        if(record.caller.isNotBlank())NoteBox(record.caller)
        if(record.context.isNotBlank()&&record.channel==Record.OUTGOING)NoteBox("용건 · "+record.context)
        if(record.summary.isNotBlank()){DeskHeading("요약");NoteBox(record.summary)}
        record.turns.forEach{t->Speech(if(t.role=="user")(if(record.channel==Record.OWN)"통화 내용" else if(record.realCall)"상대방" else "방문자") else (if(record.channel==Record.VIDEO)"나" else record.crewName.ifBlank{"SSAI"}),t.label?:t.text,t.role=="user")}
        if(record.turns.isEmpty())NoteBox("남긴 용건 없음")
        if(byCrew&&!record.closed&&record.profile!=null&&record.handler=="AI"){
            Input("메시지",q,{q=it},true,"상담 내용을 적어 주세요.")
            DeskButton("보내기"){
                val text=q.trim()
                if(text.isNotEmpty()&&!busy){
                    q="";busy=true
                    scope.launch{try{
                        val context=if(record.lastAction=="추가 질문")record.context+" "+text else text
                        val response=PreviewCrewEngine.reply(record.profile,context)
                        save(record.copy(turns=record.turns+Turn("user",text)+Turn("assistant",response.reply),lastAction=response.action,context=context))
                    }finally{busy=false}}
                }
            }
            if(record.lastAction in listOf("접수","승인 요청")&&!record.consent)DeskButton("동의하고 접수 요청"){save(record.copy(consent=true,pending=true,status="확인 필요"))}
        }
        DeskHeading(if(byCrew)"업무 처리" else "운영자 처리")
        if(record.closed){
            NoteBox("업무 완료 · "+record.status)
            if(record.pending)Plain("미완료 처리 재개"){save(record.copy(closed=false,status="확인 필요"))}
        }else{
            Choices(listOf("직접 응대","공동 참여","AI 응대"),if(record.handler=="AI")"AI 응대" else record.handler){h->save(record.copy(handler=if(h=="AI 응대")"AI" else h))}
            DeskInfo("응대 담당을 기록합니다. 상대방에게 메시지가 발송되지 않습니다.")
            if(record.pending)DeskCard{
                Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Chips{Chip(record.status);Chip(if(record.status.contains("등록 시험 완료"))"등록 완료" else "등록 전",Tone.GRAY)}
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        DeskButton("승인 기록",Modifier.weight(1f)){save(record.copy(status="승인 완료 · 미등록"))}
                        DeskButton("반려 기록",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){save(record.copy(status="반려"))}
                    }
                    if(record.status=="승인 완료 · 미등록")DeskButton("예약 등록 시험"){save(record.copy(status="등록 시험 완료 · 미통보"))}
                    if(record.status.contains("등록 시험 완료")||record.status=="통보 실패 시험"){
                        DeskButton("고객 통보 시험"){save(record.copy(status="처리 완료 · 시험",pending=false,closed=true))}
                        Plain("통보 실패 상황 시험"){save(record.copy(status="통보 실패 시험"))}
                    }
                    DeskInfo("이 기기에만 기록합니다. 실제 예약과 발송은 실행되지 않습니다.")
                }
            }
            DeskButton(if(byCrew)"업무 완료" else "처리 완료"){save(record.copy(closed=true,pending=false,status="처리 완료"))}
            Plain("대화 종료"){save(record.copy(closed=true,status=if(record.pending)"확인 필요" else "처리 완료"))}
        }
        Fold(if(byCrew)"내부 지시와 메모" else "나만 보는 메모",true){
            record.notes.forEach{NoteBox(it)}
            Input("운영자만 보는 메모",note,{note=it},true,"외부에 전달되지 않습니다.")
            Plain("메모 저장"){if(note.isNotBlank()){save(record.copy(notes=record.notes+note));note=""}}
        }
        if(crew!=null){
            DeskHeading("답변 교정")
            val options=if(record.closed)listOf("교육 초안에도 추가") else listOf("이번 상담만","교육 초안에도 추가")
            val chosen=if(scopeChoice in options)scopeChoice else options.first()
            Select("수정 범위",options,chosen,{it}){scopeChoice=it}
            Input("수정한 답변",reply,{reply=it},true,"고객에게 전달할 내용")
            if(chosen=="교육 초안에도 추가"){
                Input("재교육 조건 · 개인정보 제외",keyword,{keyword=it},placeholder="예) 단체석 운영 시간")
                DeskInfo("직접 작성한 조건과 답변만 저장합니다. 이름과 연락처 등 개인정보는 지워 주세요.")
            }
            Plain("수정한 답변 저장"){
                if(reply.isBlank()||(chosen=="교육 초안에도 추가"&&keyword.isBlank()))notify("답변과 조건을 입력해 주세요.")
                else{
                    if(chosen=="교육 초안에도 추가")store.update{st->st.crew(crew.id)?.let{c->st.putCrew(c.edit(c.shown.copy(rules=c.shown.rules+Rule(source=reply,keyword=keyword,action="안내",reply=reply))))}?:st}
                    save(record.copy(turns=if(record.closed)record.turns else record.turns+Turn("assistant",reply),
                        notes=if(corrected in record.notes)record.notes else record.notes+corrected))
                    reply="";keyword="";notify("저장했습니다.")
                }
            }
        }
        Danger("기록 삭제"){delete=true}
        DeskInfo(if(record.realCall)"이 휴대폰에서 실제로 이뤄진 통화입니다. 승인과 완료 표시는 기록만 하며 상대방에게 알리지 않습니다." else "실제 승인·예약 등록·통지와 통화는 수행하지 않습니다.")
    }
    if(delete)Confirm("기록 삭제","이 상담과 메모를 삭제합니다.",{delete=false}){store.update{it.copy(records=it.records.filterNot{r->r.id==record.id})};nav.back()}
}
