package com.hitel.ssai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable fun CrewsScreen(store:SsaiStore,nav:Navigation){
    var filter by rememberSaveable{mutableStateOf("전체")}
    val state=store.state
    Page("AI 크루",nav,false,actions={IconButton(onClick={nav.go("settings")}){Icon(Icons.Default.Settings,"설정")}}){
        Row(horizontalArrangement=Arrangement.spacedBy(2.dp)){TextButton(onClick={nav.go("create")}){Text("크루 만들기")};TextButton(onClick={filter="전체"}){Text("내 크루",fontWeight=FontWeight.Bold)};TextButton(onClick={nav.go("records","crew")}){Text("응대 기록")}}
        if(state.crews.isEmpty()){Section("아직 만든 크루가 없어요");Hint("전화와 채팅으로 고객 문의를 받을 첫 크루를 만들어 보세요.");Primary("내 크루 만들기"){nav.go("create")}}
        else{
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("전체","운영 중","초안","일시정지","미연결").forEach{f->FilterChip(filter==f,{filter=f},{Text(f)})}}
            state.crews.filter{c->when(filter){"운영 중"->c.operational;"초안"->c.draft!=null;"일시정지"->c.live!=null&&!c.active;"미연결"->state.lines.none{l->l.assignments.any{it.crewId==c.id}||l.exceptions.any{it.crewId==c.id}};else->true}}.forEach{c->
                CardBlock{RowItem(c.shown.name.ifBlank{"새 크루"},c.shown.work,Icons.Default.Person){nav.go("crew",c.id)}
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Badge(if(c.operational)"운영 중 v${c.live?.number}" else if(c.live==null)"초안" else "일시 정지");if(c.draft!=null)Badge("미적용 초안")}
                    Hint("연결 ${state.lines.count{l->l.assignments.any{it.crewId==c.id}}}개 · 미완료 ${state.records.count{it.crewId==c.id&&it.pending}}건")
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={nav.go("teach",c.id)},modifier=Modifier.weight(1f)){Text("가르치기")};OutlinedButton(onClick={nav.go("materials",c.id)},modifier=Modifier.weight(1f)){Text("자료 ${c.shown.docs.size}개")}}
                }
            }
            Primary("새 크루 만들기"){nav.go("create")}
        }
    }
}
@Composable fun CrewEditor(store:SsaiStore,nav:Navigation,crew:Crew?,notify:(String)->Unit){
    var p by remember(crew?.id){mutableStateOf(crew?.shown?:Profile())}
    Page(if(crew==null)"크루 만들기" else "프로필 편집",nav){
        Badge("비공개 초안")
        Section("어떤 문의를 대신 받을까요?")
        if(crew==null){Row(Modifier.horizontalScroll(rememberScrollState())){listOf("매장 예약","주식 자료","보험 안내","부동산 문의","교육 문의","개인 연락").forEach{item->TextButton(onClick={p=Academy.suggest(item)}){Text(item)}}}}
        Input("내가 맡길 일",p.work,{p=p.copy(work=it)},true)
        Secondary("입력한 내용으로 제안받기",p.work.isNotBlank()){val suggestion=Academy.suggest(p.work);p=suggestion.copy(docs=p.docs,rules=p.rules,tests=p.tests)}
        Input("크루 이름",p.name,{p=p.copy(name=it)});Input("누구를 대신하나요?",p.owner,{p=p.copy(owner=it)})
        Select("분야",kinds,p.kind,{it}){p=p.copy(kind=it)}
        Input("ARS에서 찾을 단어",p.keywords,{p=p.copy(keywords=it)});Input("첫인사",p.hello,{p=p.copy(hello=it)},true)
        Select("말투",listOf("정중하고 간결하게","차분하고 자세하게","밝고 친근하게"),p.style,{it}){p=p.copy(style=it)}
        Section("질문과 업무 권한")
        Input("질문 순서 · 쉼표로 구분",p.ask,{p=p.copy(ask=it)})
        verbs.forEachIndexed{i,v->Select(v,Right.entries,p.rights[i],{it.label}){r->p=p.copy(rights=p.rights.mapIndexed{j,o->if(i==j)r else o})}}
        Input("내부 지침",p.instruction,{p=p.copy(instruction=it)},true)
        listOf("자료","음성","영상").forEach{m->Check(m,m in p.media){v->p=p.copy(media=if(v)(p.media+m).distinct()else p.media-m)}}
        Hint("외부 발송·등록·취소는 엔진 연결 전에는 실행되지 않습니다.")
        Primary("초안 저장하고 가르치기"){
            if(p.name.isBlank()||p.work.isBlank())notify("크루 이름과 맡길 일을 입력해 주세요.")
            else{val c=(crew?:Crew()).edit(p);store.update{it.putCrew(c)};nav.go("crew",c.id)}
        }
    }
}
@Composable fun CrewScreen(store:SsaiStore,crew:Crew,nav:Navigation,notify:(String)->Unit){
    val s=store.state;val p=crew.shown;var delete by remember{mutableStateOf(false)}
    fun save(c:Crew){store.update{it.putCrew(c)}}
    Page("크루 관리",nav){
        CardBlock{Text(p.name,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.headlineSmall);Hint(p.work);Badge(if(crew.operational)"운영 중 v${crew.live?.number}" else "초안 / 일시정지")}
        Section("교육과 적용")
        CardBlock{
            RowItem("말로 가르치기","${p.rules.size}개 규칙",Icons.Default.Chat){nav.go("teach",crew.id)}
            RowItem("자료 관리와 검색","${p.docs.size}개 등록",Icons.Default.Description){nav.go("materials",crew.id)}
            RowItem("교육 결과 시험",if(crew.passed)"시험 통과" else "답변과 행동 확인",Icons.Default.PlayArrow){nav.go("exam",crew.id)}
            RowItem("변경 검토 및 버전 복구","새 상담부터 적용",Icons.Default.CheckCircle){nav.go("review",crew.id)}
        }
        Secondary("프로필 · 질문 · 권한 편집"){nav.go("edit",crew.id)}
        Section("운영과 공개")
        if(crew.live!=null){
            Primary("방문자 미리보기"){nav.go("visitor",crew.id)}
            Secondary(if(crew.listed)"홈 검색에서 숨기기" else "홈 검색에 공개"){save(crew.copy(listed=!crew.listed))}
            Hint("전용 주소 · QR · 원격 접속은 서버 연동 단계에서 활성화합니다.")
            RowItem("받기에서 응대 맡기기",s.lines.flatMap{l->l.assignments.filter{it.crewId==crew.id}.map{a->"${l.name} ${a.digit}번"}}.joinToString().ifBlank{"미연결"}){nav.go("assignment","crew:"+crew.id)}
            RowItem("상담 내역","미완료 ${s.records.count{it.crewId==crew.id&&it.pending}}건"){nav.go("records",crew.id)}
            Secondary(if(crew.active)"일시정지" else "다시 사용"){save(crew.copy(active=!crew.active))}
            Secondary(if(crew.offline)"기기 연결 복구 시험" else "오프라인 상황 시험"){save(crew.copy(offline=!crew.offline))}
        }else Hint("초안은 운영자만 시험할 수 있습니다. 적용 후 ARS에 연결할 수 있습니다.")
        Section("관리")
        Secondary("새 초안으로 복제"){val copy=Crew(draft=p.copy(name=p.name+" 복제"));save(copy);nav.go("crew",copy.id)}
        Secondary("크루 삭제"){delete=true}
    }
    if(delete)Confirm("크루 삭제","크루와 연결 번호 및 예외를 삭제합니다. 이전 기록은 유지됩니다.",{delete=false}){store.update{it.deleteCrew(crew.id)};nav.tab("crews")}
}
@Composable fun TeachScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    var source by rememberSaveable{mutableStateOf("")}
    var rule by remember{mutableStateOf<Rule?>(null)}
    val p=c.shown
    fun save(rules:List<Rule>){store.update{it.putCrew(c.edit(p.copy(rules=rules)))}}
    Page("말로 가르치기",nav){
        Hint("어떤 상황에서 어떻게 답하면 될까요? 조건과 예외를 함께 알려 주세요.")
        Input("교육 내용",source,{source=it},true)
        Secondary("금요일 저녁에는 여섯 명부터 제게 물어보고 예약을 확정"){source="금요일 17시부터 여섯 명 이상이면 꼭 제게 물어보고 예약을 확정해 주세요."}
        Primary("교육 규칙 제안",source.isNotBlank()){rule=Academy.interpret(source)}
        rule?.let{r->CardBlock{
            Text("제안 규칙",fontWeight=FontWeight.Bold)
            Check("예약 조건",r.booking){rule=r.copy(booking=it)}
            if(r.booking){Select("요일",listOf("매일","평일","일","월","화","수","목","금","토"),r.day,{it}){rule=r.copy(day=it)}
                Input("시각부터 (HH:mm)",r.at,{rule=r.copy(at=it)})
                Input("인원",r.count.toString(),{rule=r.copy(count=it.toIntOrNull()?.coerceIn(1,999)?:1)});Check("이하 조건",r.max){rule=r.copy(max=it)}}
            else Input("인식 단어 (크루 내부 교육용)",r.keyword,{rule=r.copy(keyword=it)})
            Select("기대 행동",listOf("안내","승인 요청","차단","확정"),r.action,{it}){rule=r.copy(action=it)}
            Input("안내 답변",r.reply,{rule=r.copy(reply=it)},true);Input("예외 조건",r.exception,{rule=r.copy(exception=it)})
            Primary("교육 초안에 저장"){if(!r.booking&&r.keyword.isBlank())notify("규칙 조건을 입력해 주세요.")else if(r.action=="안내"&&r.reply.isBlank())notify("안내 문구를 입력해 주세요.")else{save(p.rules.filterNot{it.id==r.id}+r);rule=null;source=""}}
            Secondary("제안 취소"){rule=null}
        }}
        Section("교육한 규칙")
        p.rules.forEachIndexed{i,r->CardBlock{Text(r.source.ifBlank{r.keyword},fontWeight=FontWeight.Bold);Hint(r.action+" · "+r.reply)
            Row{TextButton(onClick={rule=r;source=r.source}){Text("수정")};TextButton(enabled=i>0,onClick={save(p.rules.toMutableList().apply{add(i-1,removeAt(i))})}){Text("우선")};TextButton(onClick={save(p.rules.filterNot{it.id==r.id})}){Text("삭제")}}
        }}
        Secondary("교육 결과 시험"){nav.go("exam",c.id)}
    }
}
@Composable fun MaterialsScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    val p=c.shown;val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    var doc by remember{mutableStateOf<Document?>(null)}
    var query by rememberSaveable{mutableStateOf("")};var loading by remember{mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){scope.launch{loading=true;try{doc=withContext(Dispatchers.IO){extractDocument(ctx,uri,uri.lastPathSegment?.substringAfterLast('/')?.take(100)?: "등록 자료")}}catch(e:Exception){notify(e.message?:"자료 읽기 실패")}finally{loading=false}}}
    }
    fun save(docs:List<Document>){val current=store.state.crew(c.id)?:return;store.update{it.putCrew(current.edit(current.shown.copy(docs=docs)))}}
    Page("자료 관리와 검색",nav){
        Input("자료 검색",query,{query=it})
        Primary("PDF · TXT · MD 파일 등록",!loading){picker.launch(arrayOf("application/pdf","text/plain","text/markdown"))}
        Secondary("안내문 직접 작성"){doc=Document(title="",parts=listOf(Part("")))}
        if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
        Hint("파일 텍스트만 추출합니다. 기본은 내부 자료이며, 고객에게 공개할 문단을 직접 선택해야 합니다.")
        if(doc==null)p.docs.filter{d->query.isBlank()||(d.title+d.parts.joinToString{it.text}).contains(query,true)}.forEach{d->CardBlock{
            Text(d.title,fontWeight=FontWeight.Bold);Badge(if(d.valid())"유효" else "사용 중지 · 만료");Hint("${d.format} · ${d.parts.size}개 문단")
            Secondary("자료와 문단 공개 범위 편집"){doc=d}
            TextButton(onClick={save(p.docs.filterNot{it.id==d.id})}){Text("자료 삭제")}
        }}
        doc?.let{d->
            Section("자료 편집")
            Input("자료 제목",d.title,{doc=d.copy(title=it)});Check("사용",d.enabled){doc=d.copy(enabled=it)}
            Input("적용 시작일 (YYYY-MM-DD, 선택)",d.since,{doc=d.copy(since=it)});Input("만료일 (YYYY-MM-DD, 선택)",d.until,{doc=d.copy(until=it)})
            d.parts.forEachIndexed{i,part->CardBlock{
                Hint("${part.page}쪽 · ${i+1}문단")
                Input("원문",part.text,{v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(text=v)else x})},true)
                Select("공개 범위",Scope.entries,part.scope,{it.label}){v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(scope=v)else x})}
                if(part.scope==Scope.EXPLAIN)Input("고객용 설명",part.summary,{v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(summary=v)else x})},true)
            }}
            Secondary("문단 추가"){doc=d.copy(parts=d.parts+Part(""))}
            Primary("교육 초안에 자료 저장"){
                if(d.title.isBlank()||d.parts.none{it.text.isNotBlank()}||listOf(d.since,d.until).any{it.isNotBlank()&&runCatching{java.time.LocalDate.parse(it)}.isFailure}||(d.since.isNotBlank()&&d.until.isNotBlank()&&d.since>d.until))notify("제목, 본문 및 유효 기간을 확인해 주세요.")
                else {save(p.docs.filterNot{it.id==d.id}+d);doc=null}
            }
            Secondary("편집 취소"){doc=null}
        }
    }
}
@Composable fun ExamScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    val p=c.shown;var q by rememberSaveable{mutableStateOf("")};var expected by rememberSaveable{mutableStateOf("안내")};var result by remember{mutableStateOf<Result?>(null)}
    Page("교육 결과 시험",nav){
        Input("가상 고객의 질문",q,{q=it},true);Primary("답변 시험",q.isNotBlank()){result=Academy.answer(p,q)}
        result?.let{CardBlock{Badge(it.action);Text(it.reply);Hint(it.reason)}}
        Select("기대 행동",listOf("안내","차단","승인 요청","접수","추가 질문","확인 필요","확정"),expected,{it}){expected=it}
        Secondary("질문을 시험에 추가",q.isNotBlank()){store.update{it.putCrew(c.edit(p.copy(tests=p.tests+TestCase(q,expected))))};q=""}
        val reports=Academy.suite(p)
        Section("저장된 시험 ${reports.size}건")
        reports.forEach{r->CardBlock{Badge(if(r.pass)"통과" else "실패");Text(r.test.question);Hint("예상: ${r.test.want.ifBlank{"제한 조건"}} · 실제: ${r.got.action}");Text(r.got.reply)}}
        Primary("전체 시험 실행"){val updated=(if(c.draft==null)c.edit(p)else c).tested();store.update{it.putCrew(updated)};notify(if(updated.passed)"전체 시험 통과" else "실패한 시험을 수정해 주세요.")}
        Secondary("변경 사항 검토"){nav.go("review",c.id)}
    }
}
@Composable fun ReviewScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    var confirm by remember{mutableStateOf(false)};var discard by remember{mutableStateOf(false)}
    Page("변경 검토 및 버전 복구",nav){
        val p=c.draft
        Badge(if(c.ready())"시험 통과 · 적용 가능" else if(p==null)"운영 버전" else "시험 필요")
        if(p!=null){Section("적용할 변경 사항");CardBlock{Text(p.name,fontWeight=FontWeight.Bold);Text(p.work);Hint("첫인사: ${p.hello}\n질문 순서: ${p.ask}\n규칙 ${p.rules.size}개 · 자료 ${p.docs.size}개");p.docs.forEach{Hint(it.title+" · "+it.parts.map{v->v.scope.label}.distinct().joinToString())}}
            Hint("변경은 새 상담에만 반영됩니다. 진행 중인 상담은 시작한 버전의 자료·권한을 유지합니다.")
            Primary("새 상담부터 적용",c.ready()){confirm=true}
            Secondary("전체 시험 실행"){nav.go("exam",c.id)}
            if(c.live!=null)Secondary("교육 초안 삭제"){discard=true}
        }
        c.live?.let{Badge("현재 운영 v${it.number}")}
        Section("이전 버전")
        if(c.history.isEmpty())Hint("아직 이전 버전이 없습니다.")
        c.history.forEach{v->RowItem("v${v.number} · ${v.profile.name}","복구는 새 초안에 반영합니다."){store.update{it.putCrew(c.edit(v.profile))};notify("이전 버전을 초안으로 복구했습니다.")}}
    }
    if(confirm)Confirm("운영 버전 적용","검증된 초안을 새 상담부터 적용합니다.",{confirm=false}){val updated=c.publish();store.update{it.putCrew(updated)};nav.back();notify("운영 버전 적용 완료")}
    if(discard)Confirm("초안 삭제","현재 운영 버전은 변경하지 않습니다.",{discard=false}){store.update{it.putCrew(c.copy(draft=null,passed=false,testDay=""))}}
}
@Composable fun VisitorScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    val version=c.live
    Page("방문자 미리보기",nav){if(version==null||!c.operational){Hint("현재 상담할 수 없습니다.");return@Page}
        Text(version.profile.name,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.headlineSmall);Text(version.profile.hello);Hint(version.profile.work)
        version.profile.docs.filter{it.valid()}.forEach{d->d.parts.filter{it.scope==Scope.QUOTE}.forEach{p->CardBlock{Text(d.title);Text(p.text)}}}
        Check("상담 기록은 로컬 연습 기록입니다.",true){}
        Primary("상담 시작 시험"){val r=Record(crewId=c.id,crewName=version.profile.name,profile=version.profile,version=version.number,channel="방문자 예시",turns=listOf(Turn("assistant",version.profile.hello)));store.update{it.putRecord(r)};nav.go("record",r.id)}
        Hint("원격 상담 URL 및 실제 전화·영상 연결은 아직 지원하지 않습니다.")
    }
}
@Composable fun RecordsScreen(store:SsaiStore,nav:Navigation,kind:String){
    var query by rememberSaveable{mutableStateOf("")};var filter by rememberSaveable{mutableStateOf(if(kind=="pending")"확인 필요" else "전체")}
    Page("응대 기록",nav){
        Input("기록 검색",query,{query=it})
        Row(Modifier.horizontalScroll(rememberScrollState())){listOf("전체","확인 필요","처리 완료").forEach{f->FilterChip(filter==f,{filter=f},{Text(f)})}}
        val records=store.state.records.filter{r->when(kind){"phone","pending"->r.lineId.isNotBlank();"crew"->r.crewId.isNotBlank();""->true;else->r.crewId==kind}&&(when(filter){"확인 필요"->r.pending;"처리 완료"->r.closed;else->true})&&(r.caller+r.crewName+r.turns.joinToString{it.text}).contains(query,true)}.sortedByDescending{it.time}
        if(records.isEmpty())Hint("응대 기록이 없습니다.")
        records.forEach{r->RowItem(r.crewName.ifBlank{r.caller.ifBlank{"전화 수신"}},r.channel+" · "+r.status+" · "+timeText(r.time),Icons.Default.History){nav.go("record",r.id)}}
    }
}
@Composable fun RecordScreen(store:SsaiStore,record:Record,nav:Navigation,notify:(String)->Unit){
    var q by rememberSaveable{mutableStateOf("")};var note by rememberSaveable{mutableStateOf("")}
    var delete by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope();var busy by remember{mutableStateOf(false)}
    fun save(r:Record){store.update{it.putRecord(r)}}
    Page(record.crewName.ifBlank{"응대 기록"},nav){
        Badge(record.status);Hint(record.channel+" · "+timeText(record.time)+" · 연습 상담 v"+record.version)
        record.turns.forEach{t->Bubble(t)}
        if(!record.closed&&record.profile!=null&&record.handler=="AI"){
            Input("고객의 질문",q,{q=it},true)
            Primary("응대 시험",q.isNotBlank()&&!busy){
                val text=q;q="";busy=true
                scope.launch{try {
                    val context=if(record.lastAction=="추가 질문")record.context+" "+text else text
                    val response=PreviewCrewEngine.reply(record.profile,context)
                    save(record.copy(turns=record.turns+Turn("user",text)+Turn("assistant",response.reply),lastAction=response.action,context=context))
                }finally{busy=false}}
            }
            if(record.lastAction in listOf("접수","승인 요청")&&!record.consent)Primary("고객 동의 · 요청 접수"){save(record.copy(consent=true,pending=true,status="확인 필요"))}
        }
        Section("업무 처리")
        if(!record.closed){
            if(record.profile!=null)Secondary(if(record.handler=="AI")"직접 응대로 변경" else "AI 응대로 변경"){save(record.copy(handler=if(record.handler=="AI")"직접 응대" else "AI"))}
            if(record.pending){Primary("승인 시험"){save(record.copy(status="승인 완료 · 미등록"))};Secondary("보류"){save(record.copy(status="보류",pending=true))}
                if(record.status=="승인 완료 · 미등록")Secondary("등록 시험"){save(record.copy(status="등록 시험 완료 · 미통보"))}
                if(record.status.contains("등록 시험 완료")||record.status=="통보 실패 시험"){Secondary("통보 성공 시험"){save(record.copy(status="처리 완료 · 시험",pending=false,closed=true))};Secondary("통보 실패 시험"){save(record.copy(status="통보 실패 시험"))}}
            }
            Secondary("응대 종료"){save(record.copy(closed=true,status=if(record.pending)"확인 필요" else "처리 완료"))}
        }
        Input("운영자 메모",note,{note=it},true);Secondary("메모 저장",note.isNotBlank()){save(record.copy(notes=record.notes+note));note=""}
        record.notes.forEach{CardBlock{Text(it)}}
        if(record.pending&&record.closed)Secondary("미완료 처리 재개"){save(record.copy(closed=false,status="확인 필요"))}
        Secondary("기록 삭제"){delete=true}
        Hint("실제 승인·예약 등록·통지와 통화는 수행하지 않습니다.")
    }
    if(delete)Confirm("기록 삭제","이 상담과 메모를 삭제합니다.",{delete=false}){store.update{it.copy(records=it.records.filterNot{r->r.id==record.id})};nav.back()}
}

/** Native guided setup. Template requests and questions stay on the device until explicit save. */
@Composable fun CrewBuilderScreen(store:SsaiStore,catalog:Catalog,nav:Navigation,notify:(String)->Unit){
    var work by rememberSaveable{mutableStateOf("")}
    var owner by rememberSaveable{mutableStateOf("")}
    var facts by rememberSaveable{mutableStateOf("")}
    var name by rememberSaveable{mutableStateOf("")}
    var hello by rememberSaveable{mutableStateOf("")}
    var keywords by rememberSaveable{mutableStateOf("")}
    var kind by rememberSaveable{mutableStateOf("기타")}
    var phase by rememberSaveable{mutableIntStateOf(0)}
    var sector by rememberSaveable{mutableStateOf("전체")}
    val origin=nav.stack.any{it.page=="receive"}
    fun begin(p:Profile){work=p.work;name=p.name;hello=p.hello;keywords=p.keywords;kind=p.kind;owner=p.owner;phase=1}
    fun save(publish:Boolean){
        if(name.isBlank()||work.isBlank()||hello.isBlank()||keywords.isBlank()){notify("크루 이름, 담당 문의, 첫인사와 연결 키워드를 확인해 주세요.");return}
        if(store.state.crews.any{it.shown.name==name||it.live?.profile?.name==name}){notify("같은 이름의 크루가 있습니다.");return}
        val docs=if(facts.isBlank())emptyList()else listOf(Document(title=name+" 안내",parts=facts.lines().filter{it.isNotBlank()}.map{Part(it,scope=Scope.QUOTE)}))
        val p=Academy.suggest(work).copy(name=name,owner=owner,kind=kind,keywords=keywords,hello=hello,docs=docs)
        var crew=Crew(draft=p)
        if(publish){crew=crew.tested();if(!crew.ready()){notify("시험을 통과하지 못했습니다. 초안으로 저장해 주세요.");return};crew=crew.publish()}
        store.update{it.putCrew(crew)}
        if(publish&&origin)nav.go("assignment","crew:"+crew.id)else nav.go("crew",crew.id)
    }
    Page("AI 크루 만들기",nav){
        if(origin)Badge("받기 · "+store.state.line().name)
        if(phase==0){
            Section("어떤 문의를 대신 받을까요?")
            Input("크루에게 맡길 고객 문의",work,{work=it},true)
            Primary("액션에서 내 크루 만들기",work.isNotBlank()){begin(Academy.suggest(work))}
            Section("업종별 응대 예시")
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                (listOf("전체")+catalog.sectors.map{it.name}).forEach{v->FilterChip(sector==v,{sector=v},{Text(v)})}
            }
            catalog.sectors.filter{sector=="전체"||it.name==sector}.forEach{s->
                Section(s.name)
                s.templates.forEach{t->CardBlock{RowItem(t.name+" 크루 만들기",t.work,Icons.Default.Person){begin(Academy.suggest(t.work).copy(name=t.name+" 크루",kind=t.kind,keywords=t.keywords))}}}
            }
            Secondary("직접 입력해 초안 만들기"){nav.go("createForm")}
        }else{
            Bubble(Turn("user","이런 문의를 받을 크루를 만들어 줘. $work"))
            Bubble(Turn("assistant","고객에게 어떤 이름으로 인사할까요? 가게 이름이나 선생님 이름을 알려 주세요."))
            Input("누구를 대신하나요?",owner,{owner=it})
            if(phase==1)Primary("다음"){if(owner.isNotBlank()){name=owner+" 크루";hello="안녕하세요. $owner AI 크루입니다. 무엇을 도와드릴까요?"};phase=2}
            if(phase>=2){
                Bubble(Turn("assistant","고객에게 알려도 되는 내용만 입력해 주세요. 가격, 운영 시간, 신청 방법 등을 한 줄씩 적거나 나중에 추가할 수 있어요."))
                Input("고객에게 공개할 안내 (선택)",facts,{facts=it},true)
                if(phase==2)Primary("설정안 검토"){phase=3}
            }
            if(phase==3){
                Section("크루 설정 확인")
                Input("크루 이름",name,{name=it});Input("담당 문의",work,{work=it},true);Input("연결 키워드",keywords,{keywords=it});Input("첫인사",hello,{hello=it},true)
                Select("분야",kinds,kind,{it}){kind=it}
                Hint("직접 확인한 안내 문단만 고객용으로 저장합니다. 전화번호 분류에는 키워드를 사용하지 않습니다.")
                Primary("초안 저장"){save(false)}
                Secondary("검증 후 운영 적용"){save(true)}
            }
            Secondary("처음부터 다시 작성"){phase=0}
        }
    }
}
