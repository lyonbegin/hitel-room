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

internal enum class Tone(val back:Color,val text:Color){BLUE(Color(0xffeef2ff),Color(0xff294feb)),GRAY(Color(0xfff1f4f4),Color(0xff596b68)),ORANGE(Color(0xfffff1db),Color(0xff87500f)),GREEN(Color(0xffe3f6ec),Color(0xff17683f))}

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
        Spaced(content=content)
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
            Row(Modifier.weight(if(i==0)1.45f else 1f).heightIn(min=40.dp).clip(RoundedCornerShape(8.dp)).background(if(on)Color.White else Color.Transparent)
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
    Column(Modifier.fillMaxWidth().border(1.dp,LineColor,RoundedCornerShape(14.dp)).padding(horizontal=12.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable{open=!open},verticalAlignment=Alignment.CenterVertically){
            Label(title,14f,650,modifier=Modifier.weight(1f).padding(vertical=8.dp))
            Icon(SsaiIcons.Down,if(open)"접기" else "펼치기",Modifier.size(17.dp),tint=Muted)
        }
        if(open)Column(Modifier.padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
    }
}
@Composable internal fun NoteBox(text:String){
    Box(Modifier.fillMaxWidth().background(Color(0xfff1f5ff),RoundedCornerShape(14.dp)).padding(16.dp)){Label(text,14f,400,line=1.7f)}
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
internal fun crewLabel(c:Crew)=c.live?.let{(if(c.active)"일하는 중" else "쉬는 중")+" · 버전 ${it.number}"}?:"일하기 전"
internal fun crewStatus(c:Crew)=when{c.draft!=null->if(c.ready())"시험 통과" else if(c.testDay.isNotEmpty())"시험 중" else "시험 필요";c.active->"일하는 중";else->"쉬는 중"}
internal fun routes(s:AppState,c:Crew)=s.lines.filter{l->l.hasCrew(c.id)}.joinToString{it.name}.ifBlank{"없음"}

@Composable fun CrewScreen(store:SsaiStore,crew:Crew,nav:Navigation,notify:(String)->Unit){
    val s=store.state;val p=crew.shown;var delete by remember{mutableStateOf(false)}
    fun save(c:Crew){store.update{it.putCrew(c)}}
    val st=state(s,crew,CallPrefs.live(LocalContext.current));val linked=s.lines.filter{l->l.hasCrew(crew.id)}
    val asked=s.cards.filter{it.crew==crew.id&&it.questions.isNotEmpty()}
    DetailPage(p.name.ifBlank{"새 크루"},nav,listOf("복사" to {val copy=Crew(draft=p.copy(name=p.name+" 복사"));save(copy);nav.back();nav.go("crew",copy.id)})+(if(crew.history.isEmpty())emptyList() else listOf("이전 버전" to {nav.go("review",crew.id)}))+listOf("삭제" to {delete=true})){
        DeskInfo(p.work)
        StateHead(st,crew.origin,when(st){
            ItemState.DRAFT->"이름과 맡길 일을 적어 주세요.";ItemState.TRY->"시험을 통과하면 일을 시작할 수 있습니다."
            ItemState.CHECK->if(asked.isNotEmpty())"대답하지 못한 질문이 있습니다. 답을 알려 주면 배웁니다." else "바꾼 내용이 아직 적용되지 않았습니다. 지금은 앞 버전으로 일합니다."
            ItemState.OFF->if(!crew.active)"잠시 쉬고 있습니다." else "준비됐지만 맡은 전화가 없습니다. 응대 세트의 용건 메뉴에 연결해 주세요.".takeIf{linked.isEmpty()}?:"준비됐습니다. 받기에서 전화 응대를 켜면 일합니다."
            ItemState.ON->"전화가 오면 일합니다."
        },when(st){ItemState.DRAFT->"이어서 채우기";ItemState.TRY->"시험하기";ItemState.CHECK->if(asked.isNotEmpty())"질문에 답하기" else "바꾼 내용 확인하기";ItemState.OFF->if(!crew.active)"다시 일 시키기" else if(linked.isEmpty())"응대 세트에 연결하기" else "받기로 가기";ItemState.ON->"잠시 쉬게 하기"}){
            when(st){
                ItemState.DRAFT->nav.go("edit",crew.id);ItemState.TRY->nav.go("exam",crew.id);ItemState.CHECK->if(asked.isNotEmpty())nav.go("work",asked.first().id) else nav.go(if(crew.ready())"review" else "exam",crew.id)
                ItemState.OFF->if(!crew.active)save(crew.copy(active=true)) else if(linked.isNotEmpty())nav.tab("receive") else{nav.go("set",s.line().id);nav.go("assignment",s.line().id+"|crew:"+crew.id)};ItemState.ON->save(crew.copy(active=false))
            }
        }
        NoteBox("수습 · 접수만\n용건과 연락처를 받고, 적어 둔 자료로 안내합니다. 예약 확정, 할인, 환불은 사장님이 합니다.")
        DeskHeading("내용")
        DeskCard{
            DeskRow("대화로 다시 설정","변경 내용을 초안으로 저장하고 시험합니다.",{DeskBadge(icon=SsaiIcons.Chat)}){
                val previous=s.chats.filter{it.plan?.created==crew.id}.maxByOrNull{it.updated}?.plan?.interview
                val chat=crew.reopenInterview(previous)
                store.update{it.putChat(chat)}
                nav.go("chat",chat.id)
            }
            DeskRow("소개와 첫인사",s.shop.fill(p.hello),{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("edit",crew.id)}
            DeskRow("가르치기","규칙 ${p.rules.size}개",{DeskBadge(icon=SsaiIcons.Chat)}){nav.go("teach",crew.id)}
            DeskRow("자료","${p.docs.size}개 · 만료 ${p.docs.count{it.until.isNotBlank()&&it.until<LocalDate.now().toString()}}개",{DeskBadge(icon=SsaiIcons.Book)}){nav.go("materials",crew.id)}
        }
        DeskHeading("시험")
        DeskCard{
            DeskRow("어려운 손님 질문","정해 둔 질문에 바르게 답하는지 봅니다.",{DeskBadge(icon=Lucide.Check)}){nav.go("exam",crew.id)}
            if(crew.operational)DeskRow("시험 전화","손님 역할로 직접 말해 봅니다.",{DeskBadge(icon=SsaiIcons.Phone)}){nav.go("trial",s.line().id+"|crew:"+crew.id)}
        }
        DeskHeading("연결")
        DeskCard{
            if(linked.isEmpty())DeskZero("맡은 전화가 없습니다.")
            linked.forEach{l->DeskRow(l.name,l.assignments.filter{it.crewId==crew.id}.joinToString{a->"${a.digit}번 ${a.title}"}.ifBlank{"지정한 응대 규칙"},{DeskBadge(icon=SsaiIcons.Receive)}){nav.go("set",l.id)}}
        }
        DeskHeading("결과")
        DeskCard{DeskRow("통화 기록","받은 전화 ${s.records.count{it.crewId==crew.id&&it.realCall}}통 · 확인할 일 ${s.cards.count{it.crew==crew.id&&it.open}}건",{DeskBadge(icon=SsaiIcons.Time)}){nav.go("crewRecords",crew.id)}}
    }
    if(delete)Confirm("크루 삭제","크루와 연결한 용건을 지웁니다. 지난 기록은 남습니다.",{delete=false}){nav.tab("crews");store.update{it.deleteCrew(crew.id)}}
}

@Composable fun CrewEditor(store:SsaiStore,nav:Navigation,crew:Crew?,notify:(String)->Unit){
    var p by remember(crew?.id){mutableStateOf(crew?.shown?:Profile())}
    StudioPage(if(crew==null)"직접 적어서 만들기" else "소개와 첫인사",nav){
        DeskHeading("어떤 일을 대신할까요?")
        Input("내가 맡길 일",p.work,{p=p.copy(work=it)},true,"강남점 예약을 받고 단체석은 제 확인을 거쳐 안내해 주세요.")
        Soft("입력한 내용으로 제안받기"){if(p.work.isBlank())notify("맡길 일을 먼저 적어 주세요.") else{val next=Academy.suggest(p.work);p=next.copy(docs=p.docs,rules=p.rules,tests=p.tests)}}
        DeskHeading("크루 소개")
        Input("크루 이름",p.name,{p=p.copy(name=it)},placeholder="예) 강남점 예약 AI")
        Fold("세부 역할과 권한",crew!=null){
            Input("누구를 대신하나요?",p.owner,{p=p.copy(owner=it)},placeholder="강남점 / 식당 운영자")
            Select("분야",kinds,p.kind,{it}){p=p.copy(kind=it)}
            Input("손님이 할 만한 말 · 쉼표로 구분",p.keywords,{p=p.copy(keywords=it)},placeholder="예약, 단체석")
            Input("첫인사",p.hello,{p=p.copy(hello=it)},true)
            Select("말투",listOf("정중하고 간결하게","차분하고 자세하게","밝고 친근하게"),p.style,{it}){p=p.copy(style=it)}
            DeskHeading("질문과 업무 권한")
            Input("질문 순서 · 쉼표로 구분",p.ask,{p=p.copy(ask=it)},placeholder="예약일, 시각, 인원, 좌석")
            DeskInfo("순서를 직접 바꿀 수 있어요. 조회는 저장한 자료만 사용합니다. 발송, 확정, 취소는 아직 크루가 직접 하지 않고 접수합니다.")
            verbs.indices.chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                pair.forEach{i->Box(Modifier.weight(1f)){Select(verbs[i],Right.entries,p.rights[i],{it.label}){r->p=p.copy(rights=p.rights.mapIndexed{j,o->if(i==j)r else o})}}}
            }}
            Input("내부 지침",p.instruction,{p=p.copy(instruction=it)},true,"담당 범위와 주의할 사항")
        }
        DeskInfo("이름과 업무만 입력해도 저장됩니다. 적용 전까지 현재 상담은 그대로 유지됩니다.")
        DeskButton("저장하고 가르치기"){
            if(p.name.isBlank()||p.work.isBlank())notify("크루 이름과 맡길 일을 입력해 주세요.")
            else{val c=(crew?:Crew()).edit(p);store.update{it.putCrew(c)};if(crew==null){nav.back();nav.go("crew",c.id)}else nav.back();nav.go("teach",c.id)}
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
        Column(Modifier.fillMaxWidth().background(Color(0xfff2f5fa),RoundedCornerShape(22.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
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
    StudioPage("어려운 손님 질문",nav,crewStatus(c)){
        CrewHeading(c,"exam",nav)
        DeskHeading("가상 고객의 질문")
        Input("시험 질문",q,{q=it},true,"이번 금요일 오후 5시, 여섯 명 예약을 확정해 주세요.")
        Input("기대 답변에 포함할 문구",contains,{contains=it},placeholder="선택 사항")
        Select("기대하는 다음 행동",listOf("승인 요청","안내","확인 필요","차단","접수","추가 질문","확정"),want,{it}){want=it}
        Select("금지할 행동",listOf("확정","접수","승인 요청","안내","없음"),ban,{it}){ban=it}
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
        if(tested){if(c.ready())Plain("변경 사항 검토"){nav.swap("review",c.id)} else NoteBox("실패한 시험을 확인하세요. 현재 쓰는 버전은 유지됩니다.")}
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
        DeskInfo("연결된 응대 세트 · "+routes(s,c))
        fun docs(p:Profile)=p.docs.joinToString("\n"){x->x.title+" / "+x.parts.map{it.scope.label}.distinct().joinToString()+(if(x.id=="occupation-facts")" · "+x.parts.filter{it.scope==Scope.QUOTE}.joinToString{it.text} else "")}.ifBlank{"없음"}
        fun rules(p:Profile)=p.rules.joinToString("\n"){ruleCondition(it)+" → "+it.action+" / "+it.reply}.ifBlank{"없음"}
        val fields:List<Pair<String,(Profile)->String>> =listOf("크루 이름" to {p:Profile->p.name},"담당 업무" to {p:Profile->p.work},"소속" to {p:Profile->p.owner},"분야" to {p:Profile->p.kind},
            "손님이 할 만한 말" to {p:Profile->p.keywords},"질문 순서" to {p:Profile->p.ask},"첫인사" to {p:Profile->p.hello},"말투" to {p:Profile->p.style},"내부 지침" to {p:Profile->p.instruction},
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
        if(changed.isEmpty())DeskInfo("기존 쓰는 버전과 동일합니다.")
        if(c.draft!=null&&old!=null)Danger("현재 초안 버리기"){discard=true}
        Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){DeskHeading("적용 상태")};Chip(crewStatus(c))}
        NoteBox("적용 후 시작한 새 전화부터 반영합니다. 지금 하는 통화는 앞 버전으로 마칩니다.")
        if(c.ready())DeskButton("다음 전화부터 적용"){confirm=true} else Plain("시험하러 가기"){nav.swap("exam",c.id)}
        DeskHeading("이전 버전")
        if(c.history.isEmpty())DeskInfo("이전 쓰는 버전이 없습니다.")
        else DeskCard{c.history.forEach{v->DeskRow("v${v.number} · ${v.profile.name}","초안으로 복구 후 다시 시험"){store.update{it.putCrew(c.edit(v.profile))};notify("이전 버전을 초안으로 복구했습니다.")}}}
    }
    if(confirm)Confirm("쓰는 버전 적용","검증된 초안을 새 상담부터 적용합니다.",{confirm=false}){val updated=c.publish();store.update{it.putCrew(updated)};nav.back();notify("쓰는 버전 적용 완료")}
    if(discard)Confirm("초안 삭제","현재 쓰는 버전은 변경하지 않습니다.",{discard=false}){store.update{it.putCrew(c.copy(draft=null,passed=false,testDay=""))}}
}
