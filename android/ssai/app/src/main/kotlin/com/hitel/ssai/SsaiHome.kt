package com.hitel.ssai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId

// 홈: what is happening now and what is left to do today.

/** Opens a chat with a request: the words, the favor they came from, and whether only a plan is wanted. */
internal typealias Ask=(String,String,Boolean)->Unit

internal fun today(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneId.of("Asia/Seoul")).toLocalDate()==koreaNow().toLocalDate()

@Composable fun HomeScreen(store:SsaiStore,nav:Navigation,ask:Ask){
    val c=LocalContext.current;val s=store.state
    var text by rememberSaveable{mutableStateOf("")}
    var running by remember{mutableStateOf<Favor?>(null)}
    val live=CallPrefs.live(c)
    DeskPage("홈",nav,emptyList(),0){
        NeedLine(nav,rememberTrouble(),Needs.page(c))
        val call=CallCenter.live
        val held=s.holdUntil>System.currentTimeMillis()
        Row(Modifier.fillMaxWidth().padding(top=14.dp).clip(RoundedCornerShape(22.dp)).background(if(call!=null||live)Color(0xffe3f6ec) else Color(0xfff1f4fa)).clickable{nav.tab("receive")}.padding(16.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Box(Modifier.size(10.dp).background(if(call!=null||live)Color(0xff23985a) else Color(0xff98a3b5),CircleShape))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Label(when{call!=null->call.who+" · "+(if(call.owner)"직접 통화 중" else call.status.label);!live->"전화 응대가 꺼져 있어요";else->"크루가 전화를 대신 받아요"},17f,750)
                val now=Switchboard.now(s,s.line(),koreaNow())
                DeskInfo(if(!live)"받기에서 켤 수 있어요" else (if(held)"잠깐 맡김 · "+clockText(s.holdUntil)+"까지" else now.label+" · "+s.line().rule(now).by.label))
            }
            Icon(SsaiIcons.Next,null,Modifier.size(16.dp),tint=Muted)
        }
        if(s.start!=Start.DONE){
            Spacer(Modifier.height(12.dp))
            DeskCard{Column(Modifier.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Label(if(s.start==0)"가게 한 벌로 시작하기" else "이어서 준비하기",18f,750)
                DeskInfo(if(s.start==0)"업종을 고르면 크루와 전화 응대, 자주 쓰는 부탁이 한 번에 준비됩니다." else "남은 단계 · "+Start.names.drop(s.start).joinToString(", "))
                DeskButton(if(s.start==0)"업종 고르기" else "이어서 하기"){nav.go("start")}
                DeskLink("다음에 할게요"){store.update{it.copy(start=Start.DONE)}}
            }}
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().heightIn(min=58.dp).border(1.5.dp,Color(0xffb9c6f5),RoundedCornerShape(22.dp)).padding(start=16.dp,end=6.dp),verticalAlignment=Alignment.CenterVertically){
            fun send(){val q=text.trim();text="";ask(q,"",false)}
            BasicTextField(text,{text=it.take(300)},Modifier.weight(1f).testTag("home-input"),singleLine=true,textStyle=TextStyle(fontFamily=Pretendard,color=Ink,fontSize=16.sp),cursorBrush=SolidColor(Blue),
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={if(text.isNotBlank())send()}),
                decorationBox={inner->Box(contentAlignment=Alignment.CenterStart){if(text.isEmpty())Label("무엇을 시킬까요?",16f,400,Color(0xff606b80),lines=1);inner()}})
            Box(Modifier.size(46.dp).clip(CircleShape).background(Blue).clickable{send()},contentAlignment=Alignment.Center){Icon(SsaiIcons.Arrow,if(text.isBlank())"대화 열기" else "액션 보내기",Modifier.size(20.dp),tint=Color.White)}
        }
        val open=s.cards.filter{it.open}.sortedWith(compareByDescending<WorkCard>{it.urgent}.thenByDescending{it.time})
        DeskHeading("내가 확인할 일"+if(open.isEmpty())"" else " ${open.size}",if(s.cards.isEmpty())"" else "모두 보기"){nav.go("works")}
        if(open.isEmpty())DeskZero("확인할 일이 없어요.",if(s.cards.isEmpty())"크루가 받은 전화에서 할 일이 생기면 여기에 모입니다." else "")
        else DeskCard{open.take(5).forEach{WorkRow(it,nav)}}
        val doneToday=s.cards.filter{it.state==WorkState.DONE&&!it.open&&today(it.edited)}
        val calls=s.records.filter{it.realCall&&today(it.time)}
        DeskHeading("오늘 처리한 일")
        if(calls.isEmpty()&&doneToday.isEmpty())DeskInfo("오늘은 아직 없어요.")
        else{
            DeskInfo("전화 ${calls.size}통 · 처리한 일 ${doneToday.size}건")
            if(doneToday.isNotEmpty())DeskCard(Modifier.padding(top=8.dp)){doneToday.sortedByDescending{it.edited}.take(3).forEach{WorkRow(it,nav)}}
        }
        DeskHeading("자주 쓰는 부탁",if(s.favors.isEmpty())"" else "모두 보기"){nav.tab("favors")}
        if(s.favors.isEmpty())DeskCard{DeskRow("부탁 만들기","자주 시키는 일을 저장해 두고 한 번에 시키세요.",{DeskBadge(icon=SsaiIcons.Add)}){nav.tab("favors")}}
        else DeskCard{s.favors.sortedByDescending{it.runs*1_000_000L+it.used/1_000_000}.take(4).forEach{f->DeskRow(f.name,f.text){if(f.slots.isEmpty())runFavor(store,ask,f,emptyMap(),false) else running=f}}}
    }
    running?.let{f->FavorSheet(f,{running=null}){v,dry->running=null;runFavor(store,ask,f,v,dry)}}
}
internal fun clockText(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneId.of("Asia/Seoul")).let{"%02d:%02d".format(it.hour,it.minute)}

// ---- Work cards ----
@Composable internal fun WorkRow(c:WorkCard,nav:Navigation){
    Column{
        DeskRow((if(c.urgent)"급함 · " else "")+c.title.ifBlank{c.kind},listOf(if(c.who in c.title)"" else c.who,if(c.questions.isNotEmpty())"크루가 모르는 질문 ${c.questions.size}개" else Work.line(c).take(70),timeText(c.time)).filter{it.isNotBlank()}.joinToString(" · "),
            {DeskBadge(icon=when(c.kind){"불만"->SsaiIcons.Bell;"메시지","문의"->SsaiIcons.Chat;"확인 전화"->SsaiIcons.Phone;"수리 접수"->SsaiIcons.Tool;"주문"->SsaiIcons.Bag;else->SsaiIcons.Time})}){nav.go("work",c.id)}
    }
}
@Composable internal fun WorksScreen(store:SsaiStore,nav:Navigation){
    var filter by rememberSaveable{mutableStateOf(WorkState.ASK.label)}
    Page("할 일",nav){
        Choices(WorkState.entries.map{it.label},filter){filter=it}
        val rows=store.state.cards.filter{if(filter==WorkState.ASK.label)it.open else it.state.label==filter&&!it.open}.sortedByDescending{it.time}
        if(rows.isEmpty())DeskZero("표시할 일이 없습니다.") else DeskCard{rows.take(200).forEach{WorkRow(it,nav)}}
    }
}
/** Hands an event to the calendar app, which shows it and leaves saving to the owner. */
private fun calendar(c:Context,w:WorkCard,shop:Shop)=runCatching{
    val at=Work.slot(w)!!
    c.startActivity(Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI).putExtra(CalendarContract.Events.TITLE,w.kind+" · "+w.who).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,at.from).putExtra(CalendarContract.EXTRA_EVENT_END_TIME,at.to)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY,at.allDay).putExtra(CalendarContract.Events.EVENT_LOCATION,w.fields["주소"]?:shop.address).putExtra(CalendarContract.Events.DESCRIPTION,Work.form(w.kind).mapNotNull{f->w.fields[f]?.let{"$f: $it"}}.joinToString("\n")+"\n"+w.number))
}.isSuccess
@Composable internal fun WorkScreen(store:SsaiStore,w:WorkCard,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current
    var delete by remember{mutableStateOf(false)};var edit by remember{mutableStateOf(false)}
    fun put(n:WorkCard){store.update{s->
        val next=s.putCard(n)
        // The call behind it is settled together with the work.
        val r=s.records.find{it.id==n.record}
        if(r==null||r.pending==(n.state==WorkState.ASK))next else next.putRecord(r.copy(pending=n.state==WorkState.ASK,closed=n.state!=WorkState.ASK,status=if(n.state==WorkState.ASK)"확인 필요" else "처리 완료"))
    }}
    DetailPage(w.kind,nav,listOf("고치기" to {edit=true},"삭제" to {delete=true})){
        Chips{Chip(w.state.label,when(w.state){WorkState.ASK->Tone.ORANGE;WorkState.DONE->Tone.GREEN;else->Tone.GRAY});if(w.urgent)Chip("급함",Tone.ORANGE)}
        Label(w.title.ifBlank{w.kind},20f,760)
        DeskInfo(listOf(w.who,if(w.number.isBlank()||CallTalk.pretty(w.number) in w.who)"" else CallTalk.pretty(w.number),timeText(w.time)).filter{it.isNotBlank()}.joinToString(" · "))
        if(w.note.isNotBlank())NoteBox(w.note)
        w.questions.forEach{q->key(q){
            var a by rememberSaveable(q){mutableStateOf("")}
            DeskCard{Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Label("크루가 몰라서 못 한 답",13f,650,Color(0xff87500f));Label(q,16f,700)
                Input("손님에게 할 답",a,{a=it.take(400)},true,"예) 테라스 자리만 반려견과 함께 앉을 수 있어요.")
                DeskButton("크루에게 알려 주기"){
                    if(a.isBlank())notify("답을 적어 주세요.") else{
                        val before=store.state.crew(w.crew)?.live?.number
                        store.update{it.answer(w,q,a.trim())}
                        val after=store.state.crew(w.crew)
                        notify(when{after==null->"크루가 없어 카드에만 남겼습니다.";after.live?.number!=before->"배웠습니다. 다음 전화부터 이렇게 답합니다.";else->"초안에 넣었습니다. 크루 화면에서 시험한 뒤 적용해 주세요."})
                    }
                }
                DeskLink("답하지 않고 넘기기"){put(w.copy(questions=w.questions-q,edited=System.currentTimeMillis()))}
            }}
        }}
        if(Work.form(w.kind).isNotEmpty()){
            DeskHeading("내용","고치기"){edit=true}
            DeskCard{Work.form(w.kind).forEach{f->val v=w.fields[f].orEmpty();Row(Modifier.fillMaxWidth().padding(vertical=10.dp)){Label(f,14f,500,Muted,Modifier.width(96.dp));Label(v.ifBlank{"확인하지 못함"},15f,if(v.isBlank())400 else 650,if(v.isBlank())Color(0xff87500f) else Ink,Modifier.weight(1f))}}}
        }
        if(w.state==WorkState.ASK||w.state==WorkState.DOING){
            DeskHeading("처리하기")
            if(w.number.isNotBlank())Plain("직접 전화하기"){runCatching{c.startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+w.number)))}.onFailure{notify("전화 앱을 열 수 없습니다.")}}
            if(Work.slot(w)!=null)Plain("캘린더에 넣기"){if(calendar(c,w,store.state.shop))put(w.with(WorkState.DOING,"캘린더 입력 화면을 열었어요.")) else notify("캘린더 앱을 열 수 없습니다.")}
            if(w.number.isNotBlank()&&Work.form(w.kind).isNotEmpty())Plain("확인 문자 쓰기"){
                runCatching{c.startActivity(Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+w.number)).putExtra("sms_body",Work.message(w,store.state.shop)))}
                    .onSuccess{put(w.with(WorkState.DOING,"확인 문자 화면을 열었어요."))}.onFailure{notify("문자 앱을 열 수 없습니다.")}
            }
            DeskInfo("캘린더와 문자는 내용을 채운 화면까지만 엽니다. 저장과 보내기는 직접 눌러 주세요.")
            DeskButton("처리했어요"){put(w.with(WorkState.DONE,"처리했다고 표시했어요."));nav.back()}
            DeskLink("취소된 일로 표시"){put(w.with(WorkState.DROPPED,"취소된 일로 표시했어요."));nav.back()}
        }else Plain("다시 확인할 일로"){put(w.with(WorkState.ASK,"다시 확인할 일로 옮겼어요."))}
        if(w.record.isNotBlank()||w.chat.isNotBlank()){
            DeskHeading("연결")
            DeskCard{
                if(store.state.records.any{it.id==w.record})DeskRow("통화 기록","나눈 대화 보기",{DeskBadge(icon=SsaiIcons.Phone)}){nav.go("record",w.record)}
                if(store.state.chats.any{it.id==w.chat})DeskRow("시킨 대화","액션에서 보기",{DeskBadge(icon=SsaiIcons.Chat)}){nav.go("chat",w.chat)}
                store.state.crew(w.crew)?.let{k->DeskRow(k.shown.name,"맡은 크루",{DeskBadge(icon=SsaiIcons.Agent)}){nav.go("crew",k.id)}}
            }
        }
        if(w.log.isNotEmpty()){DeskHeading("한 일");w.log.takeLast(10).forEach{DeskInfo("· $it")}}
    }
    if(delete)Confirm("업무 카드 삭제","이 카드를 지웁니다. 통화 기록은 남습니다.",{delete=false}){store.update{s->s.copy(cards=s.cards.filterNot{it.id==w.id})};nav.back()}
    if(edit){
        var p by remember{mutableStateOf(w)}
        Sheet("업무 카드 고치기",{edit=false}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Select("종류",(Work.forms.keys+w.kind).distinct(),p.kind,{it}){p=p.copy(kind=it)}
            Input("손님 이름",p.who,{p=p.copy(who=it.take(40))})
            Work.form(p.kind).forEach{f->Input(f,p.fields[f].orEmpty(),{v->p=p.copy(fields=p.fields+(f to v.take(200)))},placeholder=when{"날짜" in f->"2026-12-25";f=="시각"->"19:00";else->""})}
            Primary("저장"){put(p.copy(title=if(Work.form(p.kind).isEmpty())p.title else Work.title(p.kind,p.fields),edited=System.currentTimeMillis()));edit=false}
        }}
    }
}
