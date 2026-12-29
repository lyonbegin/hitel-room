package com.hitel.ssam

// 마을 위에 덮이는 화면들: 담임 쌤, 용돈미션 만들기, 용돈, 몬, 내 미션, 햄버거. vm.mo에 적힌 이름의 화면이 뜬다
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

@Composable fun MoHost(vm:TutorModel){
    val at=vm.mo;fun close(){vm.mo=""}
    val key=at.substringBefore(':');val arg=at.substringAfter(':',"")
    when(key){
        "ssam"->Homeroom(vm,::close)
        "make"->MakePage(vm,::close)
        "coach"->CoachPick(vm,arg,::close)
        "terms"->TermsPage(vm,arg.substringBefore('|'),arg.substringAfter('|'),::close)
        "sent"->SentPage(vm,arg,::close)
        "money"->MoneyPage(vm,::close)
        "quests"->QuestsPage(vm,arg,::close)
        "mons"->MonsPage(vm,::close)
        "menu"->MenuPage(vm,::close)
    }
}
private fun TutorModel.nameOf(village:String)=Quests.shown(village)
/** 오늘 아직 끝내지 못한 마을. 미션이 있는 곳, 적게 남은 곳부터 */
internal fun TutorModel.waiting()=book.classes.map{e->val d=e.day();Triple(e,Quests.now(e.course.id),(d.quantity-d.report.progress).coerceAtLeast(0))}.filter{it.third>0}.sortedWith(compareBy({it.second?.state!="run"},{-(it.second?.days?:0)},{it.third}))

// ---- 담임 쌤: 나의 모든 것을 안다
private val roads:List<Pair<Regex,Pair<String,(TutorModel)->Unit>>> =listOf(
    Regex("알림") to ("알림" to {it.page("notifications")}),Regex("설정|배경|글자 크기|목소리|음성") to ("설정" to {it.page("settings")}),
    Regex("용돈|돈 받|조르") to ("용돈" to {it.mo="money"}),Regex("미션|약속|기록") to ("내 미션" to {it.mo="quests"}),
    Regex("배터리|세금|충전") to ("배터리" to {Village.heartSheet=true}),Regex("서재|내 책|받아 둔") to ("내 서재" to {it.openLearning("library")}),
    Regex("오답|복습|계획|결과|내 수업|나의 수업") to ("나의 수업" to {it.openClasses()}),Regex("족보|기출") to ("학교 족보" to {it.page("school")}),
    Regex("책방|문제집|교재|새 마을|마을 만들") to ("용돈미션 만들기" to {it.mo="make"}),Regex("친구") to ("친구" to {it.mo="menu"}),
    Regex("로그인|계정|로그아웃|비밀번호") to ("계정" to {it.page("settings-account")}),Regex("몬|도감") to ("몬" to {it.mo="mons"}))
/** 화면을 찾는 말이면 갈 곳. 공부 질문처럼 길거나 묻는 말이면 null */
internal fun roadOf(t:String)=if(t.length>24||Regex("뭐야|무엇|왜|풀어|설명|어떻게 풀|뜻").containsMatchIn(t))null else roads.find{it.first.containsMatchIn(t)}?.second
/** 담임 쌤에게 건네는 지금 상황 */
internal fun TutorModel.standing():String{
    val b=Town.book
    return "\n당신은 이 학생의 담임 쌤입니다. 마을 하나가 교재 하나이고, 교재마다 따로 가르치는 쌤이 있습니다. 당신은 강의를 대신하지 않고 전체를 살피며, 무엇이든 물으면 답합니다. 교재의 문제를 풀고 싶어 하면 그 마을로 가 보라고 하세요. 아래는 앱이 센 지금 상황입니다. 여기 없는 숫자는 지어내지 마세요.\n"+
        book.classes.joinToString("\n"){e->val d=e.day();val q=Quests.now(e.course.id);"- ${nameOf(e.course.id)}(${e.course.name}): 오늘 ${d.report.progress}/${d.quantity}문제"+(when(q?.state){"run"->", 7일 미션 ${q.days}일 해냄, 용돈 ${won9(q.amount)}";"ask"->", 미션은 ${q.who}의 승인을 기다리는 중";else->""})}.ifEmpty{"- 아직 마을이 없음"}+
        "\n배터리 ${b.charge}%와 여분 ${b.hearts}개, 몬 ${b.mons.size}마리, 지금까지 받은 용돈 ${won9(Quests.received)}"
}
@Composable private fun Homeroom(vm:TutorModel,close:()->Unit){
    BackHandler{close()}
    val left=vm.waiting();val owed=Quests.owed;var text by rememberSaveable{mutableStateOf("")}
    val keys=LocalSoftwareKeyboardController.current
    fun go(t:String,free:Boolean=false){if(t.isBlank())return;keys?.hide();val r=if(free)null else roadOf(t);if(r!=null){close();r.second(vm)} else{close();vm.open(Session());vm.send(Turn("user",t.trim()))}}
    Column(Modifier.fillMaxSize()){
        Box(Modifier.weight(1f).fillMaxWidth().clickable(remember{androidx.compose.foundation.interaction.MutableInteractionSource()},null,onClick=close))
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x008A4F93),Color(0xF08A4F93),Color(0xFA4A2A66)))).navigationBarsPadding().imePadding().padding(horizontal=24.dp).padding(top=54.dp,bottom=16.dp).testTag("homeroom"),horizontalAlignment=Alignment.CenterHorizontally){
            val first=left.firstOrNull()
            Mo(when{first!=null&&first.second?.state=="run"->"${vm.nameOf(first.first.course.id)}, 오늘 ${first.third}문제 남았어. ${first.second!!.days+1}일째야. 갈까?"
                first!=null->"${vm.nameOf(first.first.course.id)}부터 해 볼까? 오늘 ${first.third}문제야."
                vm.book.classes.isEmpty()->"안녕! 용돈미션을 하나 만들면 첫 마을이 생겨. 같이 골라 볼까?"
                else->"오늘 할 것을 다 했어. 멋지다! 더 하고 싶은 게 있어?"},20,bold=true,align=TextAlign.Center,modifier=Modifier.testTag("homeroom-say"))
            if(owed.isNotEmpty())Mo("받을 용돈 ${won9(owed.sumOf{it.amount})}이 기다리고 있어.",16,moGold,Modifier.padding(top=6.dp),align=TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                left.take(3).forEachIndexed{i,(e,q,n)->MoPick("${vm.nameOf(e.course.id)} 마을로 가기",(e.guide?.name?:"쌤")+"이 기다려요","${n}문제",modifier=Modifier.testTag("homeroom-go$i")){close();vm.lesson(e)}}
                if(vm.book.classes.isEmpty())MoPick("용돈미션 만들기","교재와 쌤을 골라요",modifier=Modifier.testTag("homeroom-make")){vm.mo="make"}
                else MoPick("내 미션 보기","지난 미션과 받은 용돈"){vm.mo="quests"}
            }
            Row(Modifier.padding(top=16.dp).fillMaxWidth().border(1.2.dp,moCream).padding(start=16.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
                BasicTextField(text,{text=it.take(1500)},Modifier.weight(1f).heightIn(min=52.dp,max=140.dp).padding(vertical=14.dp).testTag("homeroom-ask"),textStyle=TextStyle(fontFamily=moFont,fontWeight=FontWeight.Medium,fontSize=17.sp,lineHeight=24.sp,color=moCream),cursorBrush=SolidColor(moGold),
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={go(text)}),decorationBox={inner->if(text.isEmpty())Mo("무엇이든 물어보세요",17);inner()})
                if(text.isBlank())MoLink("사진",size=16){close();vm.askPhoto()} else MoLink("보내기",Modifier.testTag("homeroom-send"),size=16){go(text)}
            }
            MoLink("지난 대화",size=15){close();vm.open()}
        }
    }
}

// ---- 용돈미션 만들기: 교재 → 마을 쌤 → 금액 → 부모님
@Composable private fun MakePage(vm:TutorModel,close:()->Unit)=MoPage("용돈미션 만들기",close,"make"){
    var shelf by rememberSaveable{mutableStateOf(false)}
    val near by produceState<List<Near>?>(null,Belong.now.key,Cloud.signedIn){value=TownCloud.near(Belong.now.key)}
    Mo("교재를 고르면 그 이름으로 마을이 생겨요",17,align=TextAlign.Center);Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){MoTile("문제집",tag="from-books",width=88.dp){vm.mo="";vm.page("books")};MoTile("학교 족보",tag="from-school",width=88.dp){vm.mo="";vm.page("school")}}
    Spacer(Modifier.height(18.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){MoTile("내 서재",tag="from-shelf",width=88.dp){shelf=!shelf};MoTile("친구",tag="from-code",width=88.dp,title="친구 코드"){if(Cloud.signedIn)vm.codeSheet=true else vm.loginSheet=true}}
    if(shelf)Column(Modifier.padding(top=18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(vm.reader.books.isEmpty())Mo("받아 둔 교재가 아직 없어요.",16,align=TextAlign.Center,modifier=Modifier.fillMaxWidth())
        vm.reader.books.take(30).forEach{b->MoPick(b.title,if(b.from=="exam")"족보" else "${b.pages}쪽",if(vm.book.classes.any{it.bookId==b.id})"마을 있음" else "",modifier=Modifier.testTag("shelf-pick")){vm.pickedBook(b)}}
        MoLink("내 서재 열기",size=15){vm.mo="";vm.openLearning("library")}
    }
    if(!near.isNullOrEmpty())Column(Modifier.padding(top=22.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Mo("우리 반에 있는 마을",17,bold=true);near!!.forEach{n->MoPick(n.name,"${n.n}명",if(n.full)"가득 참" else "코드로 들어가기"){if(!n.full)vm.codeSheet=true}}}
    MoLink("추천 수업에서 고르기",Modifier.padding(top=14.dp).testTag("from-lessons")){vm.mo="";vm.page("new-village")}
}
@Composable private fun CoachPick(vm:TutorModel,book:String,close:()->Unit){
    val b=vm.reader.books.find{it.id==book}
    if(b==null){LaunchedEffect(Unit){close()};return}
    var subject by rememberSaveable(book){mutableStateOf(vm.guessSubject(b.title))}
    var pick by rememberSaveable(book){mutableStateOf(if(b.from=="exam")"exam" else "concept")}
    val list=coachesFor(subject);val c=list.find{it.id==pick}?:list.first()
    MoPage("누구와 할까?",close,"coach",foot={MoGo("${c.name}과 하기",Modifier.testTag("coach-go")){vm.makeSubject=subject;vm.mo="terms:${b.id}|${c.id}"}}){
        Mo(shortName(b.title),19,bold=true,align=TextAlign.Center);Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center){subjectList.forEach{s->Box(Modifier.heightIn(min=46.dp).clickable{subject=s}.padding(horizontal=11.dp),contentAlignment=Alignment.Center){Mo(s,17,if(s==subject)moGold else moCream,bold=s==subject)}}}
        Column(Modifier.padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){list.forEach{x->MoPick(x.name,x.line,"하루 ${vm.reader.dose(b,x)}문제",x.id==c.id,Modifier.testTag("coach-${x.id}")){pick=x.id}}}
    }
}
private val payers=listOf("엄마","아빠","할머니","할아버지","선생님")
@Composable private fun Amount(n:Int,set:(Int)->Unit)=Row(verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(56.dp).clickable{set((n-1000).coerceAtLeast(0))}.testTag("less"),contentAlignment=Alignment.Center){Mo("−",32)}
    Mo(if(n==0)"용돈 없이" else won9(n),32,align=TextAlign.Center,modifier=Modifier.widthIn(min=170.dp).testTag("amount"))
    Box(Modifier.size(56.dp).clickable{set((n+1000).coerceAtMost(100_000))}.testTag("more"),contentAlignment=Alignment.Center){Mo("+",32)}
}
/** book이 마을 번호면 있는 마을에 새 미션을 건다 */
@Composable private fun TermsPage(vm:TutorModel,book:String,coach:String,close:()->Unit){
    val b=vm.reader.books.find{it.id==book};val row=vm.book.classes.find{it.course.id==book};val old=row?.let{Quests.now(it.course.id)?.takeIf{q->q.state=="ask"}}
    if(b==null&&row==null){LaunchedEffect(Unit){close()};return}
    val c=coaches.find{it.id==coach}?:row?.guide?:coaches[0]
    var amount by rememberSaveable{mutableIntStateOf(old?.amount?:Quests.rows.lastOrNull()?.amount?:5000)};var who by rememberSaveable{mutableStateOf(old?.who?:Quests.rows.lastOrNull()?.who?:"엄마")}
    val count=b?.let{vm.reader.dose(it,c)}?:row!!.plan.quantity.coerceAtLeast(1)
    MoPage("7일 해내면 얼마?",close,"terms",foot={MoGo(if(vm.raising)"마을을 만들고 있어요…" else if(amount==0)"바로 시작하기" else "${who}에게 보내기",Modifier.testTag("terms-go"),!vm.raising){
        if(b!=null)vm.raise(b,vm.makeSubject.ifEmpty{vm.guessSubject(b.title)},c){id->vm.quest(id,c,count,amount,who)} else vm.quest(row!!.course.id,c,count,amount,who)}}){
        Mo("${b?.let{shortName(it.title)}?:vm.nameOf(book)}, ${c.name}과 하루 ${count}문제",18,align=TextAlign.Center)
        Pips(0,QuestRule.LENGTH,22.dp,modifier=Modifier.padding(top=18.dp,bottom=20.dp));Amount(amount){amount=it}
        if(amount>0){Mo("누가 주나요?",17,modifier=Modifier.padding(top=22.dp,bottom=4.dp));Row(Modifier.horizontalScroll(rememberScrollState())){payers.forEach{p->Box(Modifier.heightIn(min=48.dp).clickable{who=p}.testTag("payer-$p").padding(horizontal=12.dp),contentAlignment=Alignment.Center){Mo(p,18,if(p==who)moGold else moCream,bold=p==who)}}}}
        Mo("하루라도 못 하면 첫날부터 다시 시작해요. 마을과 몬은 그대로 남아요.",15,align=TextAlign.Center,modifier=Modifier.padding(top=18.dp))
    }
}
@Composable private fun SentPage(vm:TutorModel,village:String,close:()->Unit){
    val q=Quests.now(village);val c=LocalContext.current;val row=vm.book.classes.find{it.course.id==village}
    if(q==null){LaunchedEffect(Unit){close()};return}
    val link=Quests.link(q.pid);val name=vm.nameOf(village)
    MoPage(if(q.state=="run")"미션 시작!" else "${q.who}의 승인을 기다려요",close,"sent",exit="내 세계 보기",foot={MoGo("${row?.guide?.name?:"쌤"}과 공부하러 가기",Modifier.testTag("sent-go")){close();row?.let{vm.lesson(it)}}}){
        Mo("$name, 7일 해내면 ${if(q.amount==0)"성공" else won9(q.amount)}",19,bold=true,align=TextAlign.Center);Pips(q.days,7,22.dp,modifier=Modifier.padding(vertical=20.dp))
        if(q.state=="ask"){
            if(link!=null&&link.linked)Mo("${link.name}님의 폰으로 보냈어요. 승인하면 그날부터 7일을 세요.",17,align=TextAlign.Center)
            else{
                if(link!=null&&link.code.isNotEmpty()){Mo("${q.who}의 폰에서 앱을 열고 이 코드를 넣으면 이어져요",16,align=TextAlign.Center);Mo(shown(link.code),30,bold=true,wide=.08f,modifier=Modifier.padding(vertical=8.dp).testTag("quest-code"))
                    MoLink("코드 보내기"){sendText(c,"쌤 용돈미션: $name 교재를 7일 동안 하루도 빠짐없이 하면 ${won9(q.amount)}! 앱에 로그인하고 '내 미션'에서 이 코드를 넣어 승인해 주세요: ${shown(link.code)}")}}
                else if(!Cloud.signedIn)Mo("로그인하면 ${q.who}의 폰에서 승인할 수 있어요.",16,align=TextAlign.Center)
                MoLink("${q.who}가 이 폰에서 승인하기",Modifier.padding(top=8.dp).testTag("approve-here")){Quests.here(q)}
            }
            Mo("승인을 기다리는 동안에도 공부하고 몬을 모을 수 있어요.",15,align=TextAlign.Center,modifier=Modifier.padding(top=14.dp))
        }
    }
}

// ---- 용돈: 받을 것, 기다리는 것, 지금 하는 것
@Composable private fun MoneyPage(vm:TutorModel,close:()->Unit)=MoPage("용돈",close,"money",foot={if(Quests.rows.isEmpty())MoGo("용돈미션 만들기",Modifier.testTag("money-make")){vm.mo="make"}}){
    val c=LocalContext.current;LaunchedEffect(Unit){Quests.pull()}
    Mo(won9(Quests.received),40,modifier=Modifier.testTag("received"));Mo("지금까지 받은 용돈",16)
    val owed=Quests.owed;val live=Quests.rows.filter{it.state=="run"||it.state=="ask"}
    if(owed.isNotEmpty()){Head("받을 용돈");owed.forEach{q->Column(Modifier.fillMaxWidth().padding(vertical=6.dp)){
        MoPick(vm.nameOf(q.village),if(q.state=="paid")"${q.who}가 보냈어요" else "7일을 해냈어요",won9(q.amount)){vm.mo="quests:"+q.village}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
            if(q.state=="paid")MoLink("받았어요",Modifier.testTag("got"),moGold){Quests.got(q)}
            else{MoLink("조르기"){sendText(c,"${q.who}! ${vm.nameOf(q.village)} 7일 미션을 해냈어요. 약속한 용돈 ${won9(q.amount)} 주세요!")};if(Quests.link(q.pid)?.linked!=true)MoLink("${q.who}가 확인",Modifier.testTag("pay-here")){Quests.pay(q,true)}}
        }}}}
    if(live.isNotEmpty()){Head("지금 하는 미션");Column(verticalArrangement=Arrangement.spacedBy(8.dp)){live.forEach{q->QuestLine(vm,q){vm.mo=if(q.state=="ask")"sent:"+q.village else "quests:"+q.village}}}}
    val bare=vm.book.classes.filter{Quests.now(it.course.id)==null}
    if(bare.isNotEmpty()){Head("미션이 없는 마을");Column(verticalArrangement=Arrangement.spacedBy(8.dp)){bare.forEach{e->MoPick(vm.nameOf(e.course.id),"용돈미션 걸기",modifier=Modifier.testTag("bare")){vm.mo="terms:${e.course.id}|${e.coach.orEmpty()}"}}}}
    if(Quests.note.isNotEmpty())Mo(Quests.note,15,moGold,Modifier.padding(top=16.dp),align=TextAlign.Center)
}
@Composable private fun Head(t:String)=Mo(t,18,bold=true,modifier=Modifier.fillMaxWidth().padding(top=26.dp,bottom=8.dp))
@Composable private fun QuestLine(vm:TutorModel,q:Quest,go:()->Unit)=Column(Modifier.fillMaxWidth().background(Color(0x14FFFAF0)).clickable(onClick=go).testTag("quest-line").padding(horizontal=16.dp,vertical=13.dp)){
    Row(verticalAlignment=Alignment.CenterVertically){Mo(vm.nameOf(q.village),18,modifier=Modifier.weight(1f),bold=true);Mo(if(q.amount==0)"" else won9(q.amount),17,bold=true)}
    Row(Modifier.padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){Pips(q.days,7);Spacer(Modifier.weight(1f));Mo(when(q.state){"ask"->"승인 기다림";"run"->"${(q.days+1).coerceAtMost(7)}일째";"won"->"성공";"paid"->"보냈어요";"got"->"받음";else->"다시 시작"},15)}
    if(q.say.isNotEmpty())Mo("“${q.say}”",15,moGold,Modifier.padding(top=6.dp))
}

// ---- 내 미션: 마을마다 지금 미션과 지난 미션. 부모님이면 응원하는 학생이 먼저 보인다
@Composable private fun QuestsPage(vm:TutorModel,only:String,close:()->Unit)=MoPage(if(only.isEmpty())"내 미션" else vm.nameOf(only),close,"quests"){
    LaunchedEffect(Unit){Quests.pull()}
    var asking by remember{mutableStateOf(false)}
    if(asking)CodeSheet("학생이 보낸 코드","학생의 미션 화면에 있는 8자리 코드예요. 부모님 계정으로 로그인한 폰에서 넣어 주세요.",{asking=false}){Quests.join(it)}
    if(only.isEmpty())Quests.helping.forEach{h->Helped(h)}
    val mine=Town.book.villages.filter{(only.isEmpty()||it.id==only)&&Quests.of(it.id).isNotEmpty()}
    if(mine.isEmpty()&&Quests.helping.isEmpty())Mo("아직 용돈미션이 없어요.",17,align=TextAlign.Center)
    mine.forEach{v->
        val all=Quests.of(v.id);val now=Quests.now(v.id)
        if(only.isEmpty())Head(vm.nameOf(v.id))
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            now?.let{QuestLine(vm,it){if(it.state=="ask")vm.mo="sent:"+v.id}}
            all.filter{it!==now&&it.state!="ask"}.asReversed().take(if(only.isEmpty())2 else 200).forEach{q->Row(Modifier.fillMaxWidth().testTag("quest-past").clickable{vm.mo="quests:"+v.id}.padding(horizontal=16.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
                Pips(q.days,7,13.dp,modifier=Modifier.weight(1f));Column(horizontalAlignment=Alignment.End){Mo(when(q.state){"won"->"기다리는 중";"paid"->"보냈어요";"got"->"받음";else->"다시 시작"}+(if(q.state!="fail"&&q.amount>0)" "+won9(q.amount) else ""),15,if(q.state=="fail")moCream else moGold);Mo(q.at.drop(5).replace('-','.'),13)}}}
            if(only.isEmpty()&&all.size>3)MoLink("모두 보기",size=15){vm.mo="quests:"+v.id}
        }
        if(only.isNotEmpty())Manage(vm,v.id,now,close)
    }
    if(only.isEmpty())MoLink("부모님이신가요? 학생의 코드 넣기",Modifier.padding(top=20.dp).testTag("parent-code"),size=16){if(Cloud.signedIn)asking=true else vm.loginSheet=true}
    if(Quests.note.isNotEmpty())Mo(Quests.note,15,moGold,Modifier.padding(top=12.dp),align=TextAlign.Center)
}
/** 마을 하나의 이름, 쌤, 미션을 고친다 */
@Composable private fun Manage(vm:TutorModel,id:String,now:Quest?,close:()->Unit){
    var name by remember(id){mutableStateOf(Quests.shown(id))};var sure by remember{mutableStateOf(false)}
    Head("마을 이름")
    Row(Modifier.fillMaxWidth().border(1.dp,moCream).padding(start=16.dp),verticalAlignment=Alignment.CenterVertically){BasicTextField(name,{name=it.take(12)},Modifier.weight(1f).padding(vertical=14.dp).testTag("village-name"),singleLine=true,textStyle=TextStyle(fontFamily=moFont,fontWeight=FontWeight.Medium,fontSize=18.sp,color=moCream),cursorBrush=SolidColor(moGold));MoLink("바꾸기",Modifier.testTag("rename"),size=16){Quests.rename(id,name)}}
    Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.SpaceBetween){
        MoLink("쌤 바꾸기",size=16){vm.mo="";vm.page("coach-of:$id")};MoLink("친구 초대",size=16){vm.teamFor=id;vm.teamSheet=true}
        if(now!=null)MoLink(if(sure)"정말 그만두기" else "미션 그만두기",Modifier.testTag("quest-drop"),if(sure)moGold else moCream,16){if(sure){Quests.drop(now);sure=false} else sure=true}
    }
}
@Composable private fun Helped(h:Helping){
    val scope=rememberCoroutineScope();var note by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    fun act(f:suspend ()->String){if(busy)return;busy=true;scope.launch{note=f();busy=false}}
    Head("${h.student}의 미션")
    if(h.rows.none{it.state in setOf("ask","run","won")})Mo("지금은 확인할 미션이 없어요.",16)
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){h.rows.filter{it.state in setOf("ask","run","won")}.filterNot{a->a.state=="ask"&&h.rows.any{it.village==a.village&&it.state=="won"}}.forEach{q->
        var amount by remember(q.id,q.amount){mutableIntStateOf(q.amount)}
        Column(Modifier.fillMaxWidth().background(Color(0x1FFFFAF0)).padding(16.dp).testTag("help-${q.state}"),horizontalAlignment=Alignment.CenterHorizontally){
            Row(Modifier.fillMaxWidth()){Mo(q.name,18,modifier=Modifier.weight(1f),bold=true);Mo("하루 ${q.count}문제",16)}
            Pips(q.days,7,modifier=Modifier.padding(vertical=12.dp))
            when(q.state){
                "run"->Mo(if(h.today[q.id]==true)"오늘 할 것을 마쳤어요" else "오늘은 아직이에요",16)
                "ask"->{Mo("7일을 하루도 빠짐없이 해내면",16);Amount(amount){amount=it};MoGo("승인하기",Modifier.testTag("approve"),!busy){act{Quests.answer(h,q,"ok",amount=amount)}};MoLink("다음에 하기",size=15){act{Quests.answer(h,q,"no",say="다음에 하자")}}}
                else->{Mo("7일을 해냈어요! 약속한 용돈 ${won9(q.amount)}",17,moGold,bold=true,align=TextAlign.Center);Mo("다음 미션",16,modifier=Modifier.padding(top=8.dp));Amount(amount){amount=it};MoGo("보냈어요, 다음 미션도 승인",Modifier.testTag("paid-next"),!busy){act{Quests.answer(h,q,"pay",amount=amount)}};MoLink("보내기만 하기",size=15){act{Quests.answer(h,q,"pay",next=false)}}}
            }
        }
    }}
    val got=h.rows.filter{it.state=="paid"||it.state=="got"};if(got.isNotEmpty())Mo("지금까지 보낸 용돈 ${won9(got.sumOf{it.amount})}",15,modifier=Modifier.padding(top=8.dp))
    if(note.isNotEmpty())Mo(note,15,moGold,Modifier.padding(top=8.dp))
    MoLink("이 학생 그만 보기",size=14){act{Quests.leave(h)}}
}

// ---- 몬: 내 전리품
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun MonsPage(vm:TutorModel,close:()->Unit)=MoPage("내 몬 ${Town.book.mons.size}",close,"mons"){
    val b=Town.book;var on by remember{mutableStateOf<Mon?>(null)}
    if(b.offers.isNotEmpty())MoPick("데려갈 몬 고르기","맞힌 문제에서 기다리고 있어요","${b.offers.size}번",modifier=Modifier.testTag("offers")){vm.pickOpen=true}
    if(b.mons.isEmpty())Mo("문제를 맞히면 몬을 데려와요.",17)
    b.villages.forEach{v->val mine=b.of(v.id);if(mine.isNotEmpty()){
        Row(Modifier.fillMaxWidth().clickable{vm.mo="";vm.see(v.id)}.padding(top=24.dp,bottom=8.dp)){Mo(vm.nameOf(v.id),18,modifier=Modifier.weight(1f),bold=true);Mo("${mine.size}마리, 마을 보기",15)}
        FlowRow(Modifier.fillMaxWidth(),maxItemsInEachRow=4){mine.forEach{m->Column(Modifier.fillMaxWidth(.25f).clickable{on=if(on==m)null else m}.testTag("mon").padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){MonPic(m.kind,Modifier.size(66.dp));Mo(traits[traitOf(m.trait,m.id)],14,if(on==m)moGold else moCream)}}}
        on?.takeIf{it.village==v.id}?.let{m->Column(Modifier.fillMaxWidth().background(Color(0x1FFFFAF0)).padding(16.dp)){Mo(monName(m.kind),18,bold=true);Mo(traitSay[traitOf(m.trait,m.id)],15);Mo(if(m.quote.isNotEmpty())"만난 문제: "+m.quote.take(90) else m.how.ifEmpty{"첫 몬"},15,modifier=Modifier.padding(top=4.dp));if(m.page>=0&&m.book.isNotEmpty())MoLink("그 문제 다시 보기",size=15){vm.mo="";vm.meetAgain(m)}}}
    }}
}

// ---- 햄버거
@Composable private fun MenuPage(vm:TutorModel,close:()->Unit)=MoPage("메뉴",close,"menu-page"){
    var friends by remember{mutableStateOf(false)}
    fun go(f:()->Unit){close();f()}
    MoPick("내 미션","지금 미션과 지난 미션, 받은 용돈",modifier=Modifier.testTag("menu-내 미션")){vm.mo="quests"};Spacer(Modifier.height(22.dp))
    listOf(listOf("나의 수업","내 서재","학교와 반"),listOf("살림","친구","알림"),listOf("계정","설정")).forEach{r->Row(Modifier.fillMaxWidth().padding(bottom=14.dp),horizontalArrangement=Arrangement.SpaceEvenly){r.forEach{n->MoTile(n,width=80.dp,tag="menu-$n",dot=n=="알림"&&vm.unread>0){when(n){
        "나의 수업"->go{vm.openClasses()};"내 서재"->go{vm.openLearning("library")};"학교와 반"->go{vm.page("belong")}
        "살림"->go{val v=Village.at.ifEmpty{Town.book.villages.lastOrNull()?.id.orEmpty()};if(v.isEmpty())vm.notice="마을을 먼저 만들어 주세요." else vm.see(v,"books")}
        "친구"->friends=!friends;"알림"->go{vm.page("notifications")};"계정"->go{vm.page("settings-account")};else->go{vm.page("settings")}}}}}}
    if(friends)Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        Mo("어느 마을을 함께 키울까요?",17,bold=true);Town.book.villages.forEach{v->val s=TownCloud.shares.find{it.village==v.id};MoPick(vm.nameOf(v.id),if(s==null)"혼자 키우는 마을" else "${s.members.size}명이 함께",modifier=Modifier.testTag("friend-village")){vm.teamFor=v.id;vm.teamSheet=true}}
        MoLink("친구의 코드로 들어가기",Modifier.testTag("friend-code"),size=16){if(Cloud.signedIn)vm.codeSheet=true else vm.loginSheet=true}
    }
}
