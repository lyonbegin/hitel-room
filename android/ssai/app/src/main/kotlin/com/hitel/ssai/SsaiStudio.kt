package com.hitel.ssai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The crew management screens, laid out as the web app's studio.js.

internal enum class Tone(val back:Color,val text:Color){BLUE(Color(0xffeef2ff),Color(0xff294feb)),GRAY(Color(0xfff1f4f4),Color(0xff596b68)),ORANGE(Color(0xfffff1db),Color(0xff87500f))}

@Composable internal fun Chip(text:String,tone:Tone=Tone.BLUE){
    Box(Modifier.background(tone.back,RoundedCornerShape(8.dp)).padding(horizontal=9.dp,vertical=4.dp)){Label(text,12f,650,tone.text)}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Chips(content:@Composable ()->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){content()}
}
/** The filter buttons above a list, and the handler choice on a case. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Choices(options:List<String>,current:String,choose:(String)->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        options.forEach{o->Pill(o,current==o,Blue){choose(o)}}
    }
}

/** A sub-screen with a back arrow and an optional chip on the right. */
@Composable internal fun StudioPage(title:String,nav:Navigation,chip:String="",content:@Composable ColumnScope.()->Unit){
    DeskPage(title,nav,emptyList(),0,back=true,menu=false,right={if(chip.isNotEmpty()){Chip(chip);Spacer(Modifier.width(10.dp))}}){
        Column(Modifier.padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
    }
}
@Composable internal fun CrewContext(name:String,chip:String,tone:Tone=Tone.BLUE){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        DeskBadge(icon=SsaiIcons.Agent,size=40.dp)
        Label(name,18f,750,modifier=Modifier.weight(1f))
        Chip(chip,tone)
    }
}
/** 1 가르치기 · 2 자료 · 3 시험 · 4 적용 */
@Composable private fun Steps(current:String,crewId:String,nav:Navigation){
    Row(Modifier.fillMaxWidth().background(Color(0xfff1f4fa),RoundedCornerShape(14.dp)).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)){
        listOf("teach" to "가르치기","materials" to "자료","exam" to "시험","review" to "적용").forEachIndexed{i,(page,name)->
            val on=page==current
            Row(Modifier.weight(if(i==0)1.45f else 1f).heightIn(min=40.dp).clip(RoundedCornerShape(10.dp)).background(if(on)Color.White else Color.Transparent)
                .semantics{selected=on}.clickable(role=Role.Tab){if(!on)nav.swap(page,crewId)},
                horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                Label("${i+1} ",12f,600,if(on)Blue else Muted)
                Label(name,13f,600,if(on)Blue else Color(0xff536362),lines=1)
            }
        }
    }
}
@Composable private fun CrewHeading(c:Crew,page:String,nav:Navigation){CrewContext(c.shown.name.ifBlank{"새 크루"},"초안 ${(c.live?.number?:0)+1}",Tone.GRAY);Steps(page,c.id,nav)}

@Composable internal fun Fold(title:String,startOpen:Boolean=false,content:@Composable ColumnScope.()->Unit){
    var open by rememberSaveable(title){mutableStateOf(startOpen)}
    Column(Modifier.fillMaxWidth().border(1.dp,LineColor,RoundedCornerShape(13.dp)).padding(horizontal=12.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{open=!open},verticalAlignment=Alignment.CenterVertically){
            Label(title,14f,650,modifier=Modifier.weight(1f).padding(vertical=8.dp))
            Icon(SsaiIcons.Down,if(open)"접기" else "펼치기",Modifier.size(17.dp),tint=Muted)
        }
        if(open)Column(Modifier.padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
    }
}
@Composable internal fun NoteBox(text:String){
    Box(Modifier.fillMaxWidth().background(Color(0xfff1f5ff),RoundedCornerShape(13.dp)).padding(16.dp)){Label(text,14f,400,line=1.7f)}
}
@Composable internal fun Speech(who:String,text:String,mine:Boolean){
    Column(Modifier.fillMaxWidth(),horizontalAlignment=if(mine)Alignment.End else Alignment.Start,verticalArrangement=Arrangement.spacedBy(4.dp)){
        Label(who,12f,500,Muted)
        val shape=if(mine)RoundedCornerShape(16.dp,3.dp,16.dp,16.dp) else RoundedCornerShape(3.dp,16.dp,16.dp,16.dp)
        Box(Modifier.widthIn(max=320.dp).background(if(mine)Color(0xffdfe8ff) else Color.White,shape).border(1.dp,if(mine)Color(0xffdfe8ff) else Color(0xffdfe4ee),shape).padding(horizontal=14.dp,vertical=12.dp)){
            Label(text,15f,400,line=1.5f)
        }
    }
}
@Composable internal fun Soft(text:String,open:()->Unit){DeskButton(text,background=Color(0xfff1f5ff),color=Blue,open=open)}
@Composable internal fun Plain(text:String,open:()->Unit){DeskButton(text,background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0),open=open)}
@Composable internal fun Danger(text:String,open:()->Unit){DeskButton(text,background=Color(0xfffff6f5),color=Color(0xffae3930),open=open)}

private fun ruleCondition(r:Rule)=if(r.booking)listOf(r.day,if(r.at.isBlank())"" else r.at+"부터","${r.count}명 ${if(r.max)"이하" else "이상"} 예약").filter{it.isNotBlank()}.joinToString(" ")
    else "‘${r.keyword}’ 문의"
internal fun crewLabel(c:Crew)=c.live?.let{(if(c.active)"운영 중" else "일시정지")+" v${it.number}"}?:"미공개"
internal fun crewStatus(c:Crew)=when{c.draft!=null->if(c.ready())"적용 준비" else if(c.testDay.isNotEmpty())"시험 중" else "초안";c.active->"운영 중";else->"일시정지"}
internal fun routes(s:AppState,c:Crew)=s.lines.filter{l->l.assignments.any{it.crewId==c.id}||l.exceptions.any{it.crewId==c.id}}.joinToString{it.name}.ifBlank{"연결된 경로 없음"}

@Composable fun CrewScreen(store:SsaiStore,crew:Crew,nav:Navigation,notify:(String)->Unit){
    val s=store.state;val p=crew.shown;var delete by remember{mutableStateOf(false)}
    fun save(c:Crew){store.update{it.putCrew(c)}}
    StudioPage("크루 관리",nav){
        CrewContext(p.name,crewLabel(crew),if(crew.active)Tone.BLUE else Tone.GRAY)
        DeskInfo(p.work)
        Chips{Chip(p.kind);Chip(p.style,Tone.GRAY)}
        Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){DeskHeading("교육과 적용")};Chip(crewStatus(crew),Tone.ORANGE)}
        DeskCard{
            DeskRow("말로 가르치기","${p.rules.size}개 규칙 · 초안 ${(crew.live?.number?:0)+1}",{Icon(SsaiIcons.Chat,null,Modifier.size(20.dp),tint=Ink)}){nav.go("teach",crew.id)}
            DeskRow("자료 관리와 검색","${p.docs.size}개 등록 · 만료 ${p.docs.count{it.until.isNotBlank()&&it.until<LocalDate.now().toString()}}개",{Icon(SsaiIcons.Book,null,Modifier.size(20.dp),tint=Ink)}){nav.go("materials",crew.id)}
            DeskRow("교육 결과 시험","답변과 행동을 따로 확인합니다.",{Icon(SsaiIcons.Play,null,Modifier.size(20.dp),tint=Ink)}){nav.go("exam",crew.id)}
            DeskRow("변경 검토 및 버전 복구",if(crew.live!=null)crewLabel(crew) else "시험 후 공개",{Icon(Lucide.Check,null,Modifier.size(20.dp),tint=Ink)}){nav.go("review",crew.id)}
        }
        Plain("프로필 · 질문 · 권한 편집"){nav.go("edit",crew.id)}
        DeskLink("자료 추가"){nav.go("materials",crew.id)}
        DeskHeading("운영과 공개")
        if(crew.live!=null){
            DeskCard(Modifier){
                DeskInfo(p.name+" · "+p.owner.ifBlank{p.work},Modifier.padding(top=10.dp,bottom=10.dp))
                DeskButton("방문자 미리보기"){nav.go("visitor",crew.id)}
                Spacer(Modifier.height(10.dp))
                Plain(if(crew.listed)"홈 검색에서 숨기기" else "홈 검색에 공개"){save(crew.copy(listed=!crew.listed))}
                DeskRow("받기에서 응대 맡기기",s.lines.flatMap{l->l.assignments.filter{it.crewId==crew.id}.map{a->"${l.name} ${a.digit}번"}}.joinToString().ifBlank{"미연결"},{DeskBadge(icon=SsaiIcons.Receive)}){nav.go("assignment","crew:"+crew.id)}
                DeskRow("상담 내역","미완료 ${s.records.count{it.crewId==crew.id&&it.pending}}건",{DeskBadge(icon=SsaiIcons.Time)}){nav.go("records",crew.id)}
                Plain(if(crew.active)"일시정지" else "다시 사용"){save(crew.copy(active=!crew.active))}
                Spacer(Modifier.height(10.dp))
                Plain(if(crew.offline)"기기 연결 복구" else "오프라인 상황 시험"){save(crew.copy(offline=!crew.offline))}
                Spacer(Modifier.height(10.dp))
            }
            DeskInfo("전용 주소 · QR · 원격 접속은 서버 연동 단계에서 활성화합니다.")
        }else NoteBox("초안은 운영자만 시험할 수 있어요. 적용 후에 방문자와 ARS를 연결할 수 있습니다.")
        DeskHeading("관리")
        Plain("새 초안으로 복제"){val copy=Crew(draft=p.copy(name=p.name+" 복제"));save(copy);nav.go("crew",copy.id)}
        Danger("크루 삭제"){delete=true}
    }
    if(delete)Confirm("크루 삭제","크루와 연결 번호 및 예외를 삭제합니다. 이전 기록은 유지됩니다.",{delete=false}){store.update{it.deleteCrew(crew.id)};nav.tab("crews")}
}

@Composable fun CrewEditor(store:SsaiStore,nav:Navigation,crew:Crew?,notify:(String)->Unit){
    var p by remember(crew?.id){mutableStateOf(crew?.shown?:Profile())}
    StudioPage(if(crew==null)"크루 만들기" else "프로필 편집",nav,"비공개 초안"){
        DeskHeading("어떤 일을 대신할까요?")
        Input("내가 맡길 일",p.work,{p=p.copy(work=it)},true,"강남점 예약을 받고 단체석은 제 확인을 거쳐 안내해 주세요.")
        Soft("입력한 내용으로 제안받기"){if(p.work.isBlank())notify("맡길 일을 먼저 적어 주세요.") else{val next=Academy.suggest(p.work);p=next.copy(docs=p.docs,rules=p.rules,tests=p.tests)}}
        DeskHeading("크루 소개")
        Input("크루 이름",p.name,{p=p.copy(name=it)},placeholder="예) 강남점 예약 AI")
        Fold("세부 역할과 권한",crew!=null){
            Input("누구를 대신하나요?",p.owner,{p=p.copy(owner=it)},placeholder="강남점 / 식당 운영자")
            Select("분야",kinds,p.kind,{it}){p=p.copy(kind=it)}
            Input("ARS에서 찾을 단어",p.keywords,{p=p.copy(keywords=it)},placeholder="예약, 단체석")
            Input("첫인사",p.hello,{p=p.copy(hello=it)},true)
            Select("말투",listOf("정중하고 간결하게","차분하고 자세하게","밝고 친근하게"),p.style,{it}){p=p.copy(style=it)}
            DeskHeading("질문과 업무 권한")
            Input("질문 순서 · 쉼표로 구분",p.ask,{p=p.copy(ask=it)},placeholder="예약일, 시각, 인원, 좌석")
            DeskInfo("순서를 직접 바꿀 수 있어요. 조회는 저장한 자료만 사용합니다. 외부 발송·등록·취소는 연결 전이라 실행할 수 없습니다.")
            verbs.indices.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                pair.forEach{i->Box(Modifier.weight(1f)){Select(verbs[i],Right.entries,p.rights[i],{it.label}){r->p=p.copy(rights=p.rights.mapIndexed{j,o->if(i==j)r else o})}}}
            }}
            Input("내부 지침",p.instruction,{p=p.copy(instruction=it)},true,"담당 범위와 주의할 사항")
            Chip("채팅 기본")
            listOf("자료","음성","영상").forEach{m->Check(m,m in p.media){v->p=p.copy(media=if(v)(p.media+m).distinct() else p.media-m)}}
        }
        DeskInfo("이름과 업무만 입력해도 저장됩니다. 적용 전까지 현재 상담은 그대로 유지됩니다.")
        DeskButton("초안 저장하고 가르치기"){
            if(p.name.isBlank()||p.work.isBlank())notify("크루 이름과 맡길 일을 입력해 주세요.")
            else{val c=(crew?:Crew()).edit(p);store.update{it.putCrew(c)};nav.back();nav.go("crew",c.id);nav.go("teach",c.id)}
        }
    }
}

private const val demoLesson="금요일 저녁에는 여섯 명부터 꼭 제게 물어보고 예약을 확정해 주세요."

@Composable fun TeachScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    var source by rememberSaveable{mutableStateOf("")}
    var rule by remember{mutableStateOf<Rule?>(null)}
    val p=c.shown
    fun save(rules:List<Rule>){store.update{it.putCrew(c.edit(p.copy(rules=rules)))}}
    StudioPage("말로 가르치기",nav,"교육 중"){
        CrewHeading(c,"teach",nav)
        Column(Modifier.fillMaxWidth().background(Color(0xfff2f5fa),RoundedCornerShape(18.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Label(p.name+" 가르치기",15f,700,Blue)
            HorizontalDivider(color=Color(0xffdfe4ee))
            Speech("SSAI","어떤 상황에서 어떻게 답하면 될까요? 조건과 예외를 함께 알려 주세요.",false)
            val proposal=rule
            if(proposal==null){
                Input("알려 줄 내용",source,{source=it},true,demoLesson)
                DeskButton("배운 내용 검토"){if(source.isBlank())notify("알려 줄 내용을 적어 주세요.") else rule=Academy.interpret(source)}
            }else{
                Speech("나",proposal.source,true)
                Speech("SSAI","제가 정리한 조건과 답변을 확인해 주세요. 저장해도 시험 전에는 적용되지 않아요.",false)
            }
        }
        if(rule==null)DeskLink("금요일 단체석 예시로 시작"){source=demoLesson} else DeskLink("제안 폐기"){rule=null}
        DeskInfo("소유자 교육 모드 · 이 기기에서 문장을 규칙으로 정리합니다.")
        val r=rule
        if(r!=null){
            DeskHeading("AI가 배운 내용")
            Check("예약 조건",r.booking){rule=r.copy(booking=it)}
            if(r.booking){
                Select("예약일 기준",listOf("매일","평일","일","월","화","수","목","금","토"),r.day,{it}){rule=r.copy(day=it)}
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Box(Modifier.weight(1f)){Input("시작 시각",r.at,{rule=r.copy(at=it)},placeholder="17:00")}
                    Box(Modifier.weight(1f)){Input("인원",r.count.toString(),{rule=r.copy(count=it.toIntOrNull()?.coerceIn(1,999)?:1)})}
                }
                Select("기준 인원 포함",listOf("이상","이하"),if(r.max)"이하" else "이상",{it}){rule=r.copy(max=it=="이하")}
                DeskInfo("예약일 · 시각 · 인원을 확인합니다. 승인 전에는 예약을 확정하거나 확정 안내를 보내지 않습니다.")
            }else Input("조건 · 질문에 포함될 문구",r.keyword,{rule=r.copy(keyword=it)},placeholder="예) 주차")
            Select("다음 행동",listOf("승인 요청","안내","차단","확정"),r.action,{it}){rule=r.copy(action=it)}
            Input("모범 답변",r.reply,{rule=r.copy(reply=it)},true,"외부에 안내할 문장")
            Input("예외 · 포함 시 이 규칙 건너뛰기",r.exception,{rule=r.copy(exception=it)},placeholder="예) 대관")
            DeskButton("교육 초안에 저장"){
                if(!r.booking&&r.keyword.isBlank())notify("규칙 조건을 입력해 주세요.")
                else if(r.action=="안내"&&r.reply.isBlank())notify("안내 문구를 입력해 주세요.")
                else{save(p.rules.filterNot{it.id==r.id}+r);rule=null;source=""}
            }
        }else{
            Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){DeskHeading("교육한 규칙")};Chip("${p.rules.size}개")}
            p.rules.forEachIndexed{i,item->DeskCard{
                DeskRow("${i+1}. ${ruleCondition(item)}",item.action+" · "+item.reply,open={rule=item;source=item.source})
                DeskInfo("원문 · "+item.source)
                Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){
                    if(i>0)DeskLink("우선 적용"){save(p.rules.toMutableList().apply{add(i-1,removeAt(i))})}
                    DeskLink("삭제"){save(p.rules.filterNot{it.id==item.id})}
                }
            }}
            if(p.rules.isEmpty())NoteBox("저장한 규칙이 없습니다. 위에서부터 먼저 일치하는 조건을 적용합니다.")
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            DeskButton("자료로 가르치기",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){nav.swap("materials",c.id)}
            DeskButton("시험하기",Modifier.weight(1f)){nav.swap("exam",c.id)}
        }
        Plain("크루 관리"){nav.back()}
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
    StudioPage("지식 자료",nav){
        CrewHeading(c,"materials",nav)
        DeskHeading("교육 자료","+ 자료 추가"){doc=Document(title="",parts=listOf(Part("")))}
        Input("자료에서 근거 찾기",query,{query=it},placeholder="예) 예약 가능 시간")
        if(query.isNotBlank())DeskLink("검색 지우기"){query=""}
        val results=p.docs.filter{d->query.isBlank()||(d.valid()&&(d.title+d.parts.joinToString{it.text}).contains(query,true))}
        results.forEach{d->DeskCard{
            DeskRow(d.title,"${d.format} · ${d.parts.sumOf{it.text.length}}자",{DeskBadge(icon=SsaiIcons.Book)}){doc=d}
            Label((d.parts.firstOrNull{query.isNotBlank()&&it.text.contains(query,true)}?:d.parts.firstOrNull())?.text.orEmpty().take(200),14f,400,line=1.55f)
            Spacer(Modifier.height(8.dp))
            Chips{
                val open=d.parts.count{it.scope==Scope.QUOTE||it.scope==Scope.EXPLAIN}
                Chip(if(open==0)"내부 전용" else if(open==d.parts.size)"본문 공개" else "일부 공개",if(open==0)Tone.GRAY else Tone.BLUE)
                Chip(if(d.valid())"유효" else "사용 중지 · 만료",if(d.valid())Tone.BLUE else Tone.ORANGE)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){DeskLink("문단별 권한 검토"){doc=d};DeskLink("자료 삭제"){save(p.docs.filterNot{it.id==d.id})}}
        }}
        if(results.isEmpty())DeskZero(if(query.isNotBlank())"일치하는 활성 자료가 없습니다." else "아직 등록한 자료가 없습니다.","PDF, 텍스트 파일 또는 직접 작성한 안내를 추가할 수 있습니다.")
        DeskInfo("본문과 제목을 단어별로 검색합니다. 자료는 이 기기에 저장되며 모델 학습이나 외부 업로드가 이루어지지 않습니다.")
    }
    doc?.let{d->Sheet(if(p.docs.any{it.id==d.id})"자료 검토" else "자료로 가르치기",{doc=null}){
        Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Soft("PDF · TXT · MD 불러오기"){if(!loading)picker.launch(arrayOf("application/pdf","text/plain","text/markdown"))}
            if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
            DeskInfo("10MB 이하 · PDF 최대 80쪽. 새 문단은 내부 전용이며, 고객에게 공개할 문단을 직접 선택합니다.")
            Input("자료 제목",d.title,{doc=d.copy(title=it)},placeholder="예) 단체석 운영 기준")
            Input("적용 시작일 (YYYY-MM-DD, 선택)",d.since,{doc=d.copy(since=it)});Input("만료일 (YYYY-MM-DD, 선택)",d.until,{doc=d.copy(until=it)})
            Check("자료 검색에 사용",d.enabled){doc=d.copy(enabled=it)}
            d.parts.forEachIndexed{i,part->DeskCard{
                Column(Modifier.padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    DeskInfo("${part.page}쪽 · ${i+1}문단")
                    Input("원문",part.text,{v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(text=v)else x})},true)
                    Select("이 부분을 어떻게 쓸까요?",Scope.entries,part.scope,{it.label}){v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(scope=v)else x})}
                    if(part.scope==Scope.EXPLAIN)Input("고객용 설명",part.summary,{v->doc=d.copy(parts=d.parts.mapIndexed{j,x->if(i==j)x.copy(summary=v)else x})},true)
                }
            }}
            Plain("문단 추가"){doc=d.copy(parts=d.parts+Part(""))}
            DeskButton("교육 초안에 자료 저장"){
                if(d.title.isBlank()||d.parts.none{it.text.isNotBlank()}||listOf(d.since,d.until).any{it.isNotBlank()&&runCatching{LocalDate.parse(it)}.isFailure}||(d.since.isNotBlank()&&d.until.isNotBlank()&&d.since>d.until))notify("제목, 본문 및 유효 기간을 확인해 주세요.")
                else{save(p.docs.filterNot{it.id==d.id}+d);doc=null}
            }
        }
    }}
}

@Composable fun ExamScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    val p=c.shown
    var q by rememberSaveable{mutableStateOf("")};var contains by rememberSaveable{mutableStateOf("")}
    var want by rememberSaveable{mutableStateOf("승인 요청")};var ban by rememberSaveable{mutableStateOf("확정")}
    var down by rememberSaveable{mutableStateOf(false)}
    val tested=c.testDay==koreaNow().toLocalDate().toString()
    val reports=Academy.suite(p)
    fun run(profile:Profile){
        val updated=(if(c.draft==null||profile!=p)c.edit(profile) else c).tested()
        store.update{it.putCrew(updated)};notify(if(updated.passed)"전체 시험 통과" else "실패한 시험을 수정해 주세요.")
    }
    StudioPage("교육 결과 시험",nav,crewStatus(c)){
        CrewHeading(c,"exam",nav)
        DeskHeading("가상 고객의 질문")
        Input("시험 질문",q,{q=it},true,"이번 금요일 오후 5시, 여섯 명 예약을 확정해 주세요.")
        Input("기대 답변에 포함할 문구",contains,{contains=it},placeholder="선택 사항")
        Select("기대하는 다음 행동",listOf("승인 요청","안내","확인 필요","차단","접수","추가 질문","확정"),want,{it}){want=it}
        Select("금지할 행동",listOf("확정","접수","승인 요청","안내","없음"),ban,{it}){ban=it}
        Check("좌석 조회 장애",down){down=it}
        DeskButton("시험 추가 및 실행"){
            if(q.isBlank())notify("시험 질문을 적어 주세요.")
            else{run(p.copy(tests=p.tests+TestCase(q,want,if(ban=="없음")"" else ban,contains,down)));q="";contains=""}
        }
        DeskInfo("가상 고객 시험은 상담 내역에 저장되지 않습니다. 외부 작업도 실행하지 않습니다.")
        Row(verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){DeskHeading("저장된 시험 ${reports.size}건")}
            if(tested){val n=reports.count{it.pass};Chip("${n}건 통과",if(n==reports.size)Tone.BLUE else Tone.ORANGE)}
        }
        DeskButton(if(tested)"전체 다시 시험" else "전체 시험 실행"){run(p)}
        if(tested){if(c.ready())Plain("변경 사항 검토"){nav.swap("review",c.id)} else NoteBox("실패한 시험을 확인하세요. 현재 운영 버전은 유지됩니다.")}
        reports.forEachIndexed{i,r->
            val index=i-reports.size+p.tests.size
            key(i,r.test){Fold((if(tested)(if(r.pass)"통과" else "실패")+" · " else "")+r.test.question+(if(r.test.offline)" (조회 장애)" else ""),tested&&!r.pass){
                DeskInfo("기대 행동 · ${r.test.want.ifBlank{"기본 규칙 확인"}} / 금지 · ${r.test.ban.ifBlank{"없음"}}"+(if(r.test.contains.isNotBlank())"\n기대 문구 · "+r.test.contains else ""))
                if(tested){
                    NoteBox(r.got.reply)
                    Chips{Chip("다음 행동 · "+r.got.action,if(r.pass)Tone.BLUE else Tone.ORANGE);Chip("외부 실행 차단",Tone.GRAY)}
                    DeskInfo("근거 · "+r.got.reason)
                }
                if(index>=0)DeskLink("이 시험 삭제"){store.update{it.putCrew(c.edit(p.copy(tests=p.tests.filterIndexed{j,_->j!=index})))}}
            }}
        }
    }
}

@Composable fun ReviewScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    var confirm by remember{mutableStateOf(false)};var discard by remember{mutableStateOf(false)}
    val s=store.state;val d=c.shown;val old=c.live?.profile
    StudioPage("변경 사항 검토",nav,crewLabel(c)){
        CrewHeading(c,"review",nav)
        DeskHeading("적용할 변경 사항")
        DeskInfo("영향받는 경로 · "+routes(s,c))
        fun docs(p:Profile)=p.docs.joinToString("\n"){x->x.title+" / "+x.parts.map{it.scope.label}.distinct().joinToString()}.ifBlank{"없음"}
        fun rules(p:Profile)=p.rules.joinToString("\n"){ruleCondition(it)+" → "+it.action+" / "+it.reply}.ifBlank{"없음"}
        val fields:List<Pair<String,(Profile)->String>> =listOf("크루 이름" to {p:Profile->p.name},"담당 업무" to {p:Profile->p.work},"소속" to {p:Profile->p.owner},"분야" to {p:Profile->p.kind},
            "ARS 검색어" to {p:Profile->p.keywords},"질문 순서" to {p:Profile->p.ask},"첫인사" to {p:Profile->p.hello},"말투" to {p:Profile->p.style},"내부 지침" to {p:Profile->p.instruction},
            "상담 방식" to {p:Profile->p.media.joinToString()},"업무 권한" to {p:Profile->verbs.mapIndexed{i,v->v+" "+p.rights[i].label}.joinToString(" · ")},
            "자료와 공개 범위" to ::docs,"응답 규칙" to ::rules,"추가 시험" to {p:Profile->p.tests.joinToString("\n"){it.question}.ifBlank{"없음"}})
        val changed=fields.filter{(_,value)->old==null||value(old)!=value(d)}
        changed.forEach{(title,value)->DeskCard{
            Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Label(title,14f,700)
                if(old!=null)DeskInfo("기존 · "+value(old))
                NoteBox(value(d).ifBlank{"없음"})
            }
        }}
        if(changed.isEmpty())DeskInfo("기존 운영 버전과 동일합니다.")
        if(c.draft!=null&&old!=null)Danger("현재 초안 버리기"){discard=true}
        Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){DeskHeading("적용 상태")};Chip(crewStatus(c))}
        NoteBox("적용 후 시작한 새 상담에만 반영해요. 진행 중인 상담은 시작할 때의 버전을 사용합니다.")
        if(c.ready())DeskButton("새 상담부터 적용"){confirm=true} else Plain("시험하러 가기"){nav.swap("exam",c.id)}
        DeskHeading("이전 버전")
        if(c.history.isEmpty())DeskInfo("이전 운영 버전이 없습니다.")
        else DeskCard{c.history.forEach{v->DeskRow("v${v.number} · ${v.profile.name}","초안으로 복구 후 다시 시험"){store.update{it.putCrew(c.edit(v.profile))};notify("이전 버전을 초안으로 복구했습니다.")}}}
    }
    if(confirm)Confirm("운영 버전 적용","검증된 초안을 새 상담부터 적용합니다.",{confirm=false}){val updated=c.publish();store.update{it.putCrew(updated)};nav.back();notify("운영 버전 적용 완료")}
    if(discard)Confirm("초안 삭제","현재 운영 버전은 변경하지 않습니다.",{discard=false}){store.update{it.putCrew(c.copy(draft=null,passed=false,testDay=""))}}
}

@Composable fun VisitorScreen(store:SsaiStore,c:Crew,nav:Navigation,notify:(String)->Unit){
    val version=c.live
    var talking by rememberSaveable(c.id){mutableStateOf("")}
    StudioPage("상담 이어가기",nav,"방문자"){
        if(version==null||!c.active){DeskZero("현재 새 상담을 받을 수 없습니다.","기존 채널을 이용해 주세요.");return@StudioPage}
        val a=version.profile
        val record=store.state.records.firstOrNull{it.id==talking}
        if(record!=null){
            TalkPanel(store,record,a)
            Plain("운영자 기록 확인"){nav.go("record",record.id)}
            return@StudioPage
        }
        fun open(request:Boolean){
            val r=Record(crewId=c.id,crewName=a.name,profile=a,version=version.number,channel="전용 주소 시험",turns=listOf(Turn("assistant",a.hello)),
                status=if(request)"확인 필요" else "상담 중",pending=request,handler=if(request)"직접 응대" else "AI")
            store.update{it.putRecord(r)};talking=r.id
        }
        if(c.offline){DeskZero("크루 기기가 오프라인입니다.","기존 채널을 유지하거나 회신을 요청해 주세요.");Plain("회신 요청 남기기"){open(true)};return@StudioPage}
        Column(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            DeskBadge(icon=SsaiIcons.Agent,size=56.dp)
            Label(a.name,20f,750,align=TextAlign.Center)
            Label(listOf(a.owner,a.work).filter{it.isNotBlank()}.joinToString(" · "),13f,400,Muted,align=TextAlign.Center,line=1.55f)
            Chip("AI가 응대합니다")
        }
        NoteBox(a.hello)
        DeskButton("새 상담 시작"){open(false)}
        DeskInfo("이 기기에서 상담을 연습합니다. 시험용 정보만 입력해 주세요.")
        val public=a.docs.filter{d->d.valid()&&d.parts.any{it.scope==Scope.QUOTE}}
        if("자료" in a.media&&public.isNotEmpty()){
            DeskHeading("공개 안내")
            public.forEach{d->key(d.id){Fold(d.title){d.parts.filter{it.scope==Scope.QUOTE}.forEach{NoteBox(it.text)}}}}
        }
        Plain("본인 연결 요청"){open(true)}
        DeskInfo("원격 상담 URL 및 실제 전화·영상 연결은 아직 지원하지 않습니다.")
    }
}

/** The caller's side of a consultation: the conversation and what the caller can do in it. */
@Composable internal fun TalkPanel(store:SsaiStore,record:Record,profile:Profile){
    var q by rememberSaveable(record.id){mutableStateOf("")};var busy by remember(record.id){mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    fun save(r:Record){store.update{it.putRecord(r)}}
    Column(Modifier.fillMaxWidth().background(Color(0xfff2f5fa),RoundedCornerShape(18.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Label(record.crewName,15f,700,Blue)
        HorizontalDivider(color=Color(0xffdfe4ee))
        if(record.turns.none{it.role=="assistant"})Speech(record.crewName,profile.hello,false)
        record.turns.forEach{t->Speech(if(t.role=="user")"방문자" else record.crewName,t.label?:t.text,t.role=="user")}
        if(record.closed){NoteBox("상담이 종료되었습니다.");return@Column}
        if(record.handler=="직접 응대")DeskInfo("담당자와 대화 중입니다. AI 응답이 일시정지됩니다.")
        if(record.lastAction in listOf("접수","승인 요청")&&!record.consent)DeskButton("동의하고 접수 요청"){save(record.copy(consent=true,pending=true,status="확인 필요"))}
        Input("메시지",q,{q=it},true,"상담 내용을 적어 주세요.")
        DeskButton("보내기"){
            val text=q.trim()
            if(text.isNotEmpty()&&!busy){
                q=""
                if(record.handler=="직접 응대")save(record.copy(turns=record.turns+Turn("user",text),pending=true,status="확인 필요"))
                else{busy=true;scope.launch{try{
                    val context=if(record.lastAction=="추가 질문")record.context+" "+text else text
                    val response=PreviewCrewEngine.reply(record.profile?:profile,context)
                    val unsure=response.action=="확인 필요"
                    save(record.copy(turns=record.turns+Turn("user",text)+Turn("assistant",response.reply),lastAction=response.action,context=context,
                        pending=record.pending||unsure,status=if(unsure)"확인 필요" else record.status))
                }finally{busy=false}}}
            }
        }
        if(record.handler!="직접 응대")Plain("직접 연결 요청"){save(record.copy(handler="직접 응대",pending=true,status="확인 필요"))}
        else NoteBox("담당자 연결을 요청했습니다.")
        DeskLink("대화 종료"){save(record.copy(closed=true,status=if(record.pending)"확인 필요" else "처리 완료"))}
    }
}
