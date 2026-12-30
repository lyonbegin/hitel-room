package com.hitel.ssam

// 마을 쌤과의 문답 수업. 대화가 주인공이고, 교재는 볼 때만 창으로 뜬다. 오른쪽 위에는 이 마을의 지금 모습이 흐리게 보이고,
// 얻은 몬은 그리로 날아간다. 누르면 마을이 화면 가득 커지고, 말풍선을 누르면 하던 대화로 돌아온다
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.roundToInt

private val nest=RoundedCornerShape(14.dp)
/** 수업 화면의 배경. 마을마다 다른 그림을 멀리 흐리게 깐다 */
private val lands=listOf("shop","level2","course0","stage","pay","exam","intro","book0")
private val sheet=RoundedCornerShape(18.dp)

/** 화면 안의 자리. 몬이 날아갈 때 쓴다 */
private class Places{var root by mutableStateOf(Offset.Zero);var nest by mutableStateOf(Offset.Zero);val cards=mutableStateMapOf<Int,Offset>()}

@Composable fun LessonScreen(vm:TutorModel){
    val s=vm.session;val row=vm.book.classes.find{it.course.id==s.courseId};val d=row?.days?.find{it.thread==s.id}
    if(row==null||d==null){LaunchedEffect(s.id){if(vm.screen==Screen.Tutor)vm.navigate(Screen.Home)};return}
    val course=row.course.id;val open=vm.villageOpen;val at=remember{Places()}
    val top=with(LocalDensity.current){WindowInsets.statusBars.getTop(this).toDp()}
    var glow by remember{mutableStateOf(false)}
    BackHandler(open){Village.back{if(!it)vm.villageOpen=false}}
    LaunchedEffect(course,open,Village.ready,top){Village.look(course);Village.frame(if(open)"full" else "mini",top.value.toInt())}
    Box(Modifier.fillMaxSize().onGloballyPositioned{at.root=it.positionInRoot()}.testTag("lesson")){
        val land=lands[(vm.book.classes.indexOf(row)).coerceAtLeast(0)%lands.size];val deep=deepOf(land)
        Scenery(land,true);Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(deep.copy(alpha=.55f),deep.copy(alpha=.78f),deep.copy(alpha=.9f)))))
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().then(if(open)Modifier.alpha(0f).clearAndSetSemantics{} else Modifier),horizontalAlignment=Alignment.CenterHorizontally){Column(Modifier.widthIn(max=620.dp).fillMaxWidth()){CompositionLocalProvider(LocalNight provides (row.guide?.let(::faceOf)?:3)){Talk(vm,row,d,at)}}}
        // 이 마을의 지금 모습. 자리만 바뀌고 같은 마을 화면이 계속 산다
        Box(if(open)Modifier.fillMaxSize() else Modifier.align(Alignment.TopEnd).padding(top=top+8.dp,end=12.dp).size(112.dp).onGloballyPositioned{at.nest=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)}){
            key(Village.turn){
                AndroidView(factory={Village.view(it)},modifier=Modifier.fillMaxSize().then(if(open)Modifier else Modifier.clip(nest).alpha(if(glow)1f else .72f)).testTag("village"))
                DisposableEffect(Unit){Village.show();onDispose{Village.hide()}}
            }
            if(!open)Box(Modifier.fillMaxSize().clip(nest).border(if(glow)3.dp else 1.6.dp,if(glow)moGold else Color.White,nest).clickable{vm.villageOpen=true}.testTag("nest").semantics{contentDescription="마을 크게 보기"})
        }
        if(open)Column(Modifier.fillMaxSize().safeDrawingPadding()){
            Box(Modifier.size(56.dp).clickable{vm.villageOpen=false}.testTag("to-talk").semantics{contentDescription="대화로 돌아가기"},contentAlignment=Alignment.Center){Chevron(moInk)}
            Spacer(Modifier.weight(1f))
            val last=s.turns.lastOrNull{it.role=="assistant"}?.let{spoken(it.text)}.orEmpty().ifEmpty{"이어서 해 볼까?"}
            Bubble9(last.take(70),"talk-bubble",Modifier.padding(start=14.dp,bottom=126.dp)){vm.villageOpen=false}
        }
        vm.flying?.let{f->Fly(f,at){vm.takeMon(f.key,f.n,course);vm.flying=null;glow=true}}
    }
    LaunchedEffect(glow){if(glow){delay(2200);glow=false}}
    LaunchedEffect(Unit){vm.welcomeVoice();Village.wake()}
}
@Composable private fun Chevron(c:Color)=Canvas(Modifier.size(22.dp)){val w=2.dp.toPx();drawLine(c,Offset(size.width*.7f,size.height*.1f),Offset(size.width*.25f,size.height*.5f),w,StrokeCap.Round);drawLine(c,Offset(size.width*.25f,size.height*.5f),Offset(size.width*.7f,size.height*.9f),w,StrokeCap.Round)}

/** 고른 몬이 곡선을 그리며 마을로 날아간다 */
@Composable private fun Fly(f:Flight,at:Places,land:()->Unit){
    val t=remember(f.key){Animatable(0f)};val size=104.dp;val half=with(LocalDensity.current){size.toPx()/2}
    val from=(at.cards[f.n]?:Offset(half*4,half*10))-at.root;val to=at.nest-at.root
    LaunchedEffect(f.key){t.animateTo(1f,tween(1150,easing=FastOutSlowInEasing));land()}
    val k=t.value;val mid=Offset((from.x+to.x)/2-half,minOf(from.y,to.y)-half*.2f)
    val p=from*((1-k)*(1-k))+mid*(2*k*(1-k))+to*(k*k)
    MonPic(f.kind,Modifier.offset{IntOffset((p.x-half).roundToInt(),(p.y-half).roundToInt())}.size(size).scale(1f-.72f*k).rotate((k*14)-7).testTag("flying"))
}

@Composable private fun ColumnScope.Talk(vm:TutorModel,row:Enrollment,d:Day,at:Places){
    val s=vm.session;val r=vm.reader;val quiz=r.solving;val offer=vm.picking
    var panel by remember{mutableStateOf("")}
    val list=rememberLazyListState((s.turns.size-1).coerceAtLeast(0));val keys=LocalSoftwareKeyboardController.current;val focus=LocalFocusManager.current
    val met=d.report.progress>=d.quantity
    LaunchedEffect(vm.busy,s.turns.size,s.issue){if(vm.busy||s.issue.isNotEmpty()){focus.clearFocus();keys?.hide()}}
    LaunchedEffect(s.turns.size,vm.busy,s.partial.length/60,offer?.key,vm.finding,r.grading){delay(40);val n=list.layoutInfo.totalItemsCount;if(n>0)list.animateScrollToItem(n-1)}
    // 오른쪽 위 112칸은 마을 자리다
    Row(Modifier.fillMaxWidth().height(124.dp).padding(end=128.dp)){
        Box(Modifier.size(48.dp).clickable{vm.navigate(Screen.Home)}.testTag("back").semantics{contentDescription="내 세계로"},contentAlignment=Alignment.Center){Chevron(moInk)}
        Column(Modifier.weight(1f).padding(top=10.dp)){
            Mo(Quests.shown(row.course.id),21,moInk,bold=true,lines=1);Mo(row.guide?.name?:"쌤",15,moInk,lines=1)
            Row(Modifier.padding(top=5.dp).testTag("today"),verticalAlignment=Alignment.CenterVertically){
                if(d.quantity<=7)Pips(d.report.progress,d.quantity,15.dp,moInk) else Mo("오늘 ${d.report.progress} / ${d.quantity}",16,moInk,bold=true)
                Spacer(Modifier.width(8.dp));BatteryMark(moInk)
            }
        }
    }
    LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("talk"),list,contentPadding=PaddingValues(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        if(s.turns.isEmpty()&&!vm.busy)item{Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){WhoPic(LocalNight.current,Modifier.size(150.dp));Mo(if(row.bookId==null)"오늘은 ${d.goal}. 무엇부터 볼까?" else "안녕! 오늘은 ${d.quantity}문제를 같이 풀 거야.",18,moInk,bold=true,align=TextAlign.Center)}}
        items(s.turns,key={it.id}){t->if(t.role=="user"&&t.text==LEAD)ProblemCard(vm,t) else if(t.role=="user")RenderTurn(vm,s,t) else Paper{RenderTurn(vm,s,t)}}
        if(vm.busy&&s.retry!=null)item(key="retry"){if(s.retry.text==LEAD)ProblemCard(vm,s.retry) else RenderTurn(vm,s,s.retry)}
        if(s.partial.isNotBlank())item(key="partial"){if(s.partial.startsWith("root"))Paper{RenderTurn(vm,s,Turn("assistant",s.partial,id="partial"),true)} else Mo(s.partial,17,moInk)}
        if(vm.finding||r.grading)item(key="wait"){Row(verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(20.dp),color=Color.White,strokeWidth=2.dp);Mo(if(r.grading)"답을 확인하고 있어" else "교재에서 문제를 찾고 있어",16,moInk,Modifier.padding(start=10.dp))}}
        if(offer!=null&&vm.flying==null)item(key="pick"){Pick(vm,offer,at)}
        else if(quiz==null&&!vm.busy&&!vm.finding&&!r.grading&&vm.flying==null&&s.turns.isNotEmpty()&&row.bookId!=null)item(key="next"){if(met)DayEnd(vm,row,d) else Column(Modifier.fillMaxWidth()){MoGoDark("다음 문제","next"){vm.nextProblem()}}}
    }
    val issue=if(vm.busy)"" else r.note.ifEmpty{s.issue}
    if(issue.isNotEmpty())Column(Modifier.fillMaxWidth().padding(horizontal=18.dp)){
        Mo(issue,15,Color.White,Modifier.testTag("grade-note"),bold=true)
        Row{if("로그인" in issue&&!Cloud.signedIn)MoLink("로그인",size=15){vm.loginSheet=true};if(NO_POWER in issue)MoLink("배터리 채우기",size=15){Village.heartSheet=true};if("AI 설정" in issue)MoLink("AI 설정",size=15){vm.keySheet=true}
            if(s.issue.isNotEmpty())MoLink("다시 시도",Modifier.testTag("retry"),size=15){vm.retry()}}
    }
    if(vm.notice.isNotEmpty())Mo(vm.notice,14,moInk,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=18.dp,vertical=4.dp))
    // 고르는 문제면 보기를 바로 누를 수 있다
    val marks=remember(quiz?.key,r.page){quiz?.let{c->val t=r.phrasesNow(c.page).let{p->p.subList(c.at.coerceAtMost(p.size),(c.end+1).coerceAtMost(p.size))}.joinToString(" "){it.text};"①②③④⑤".filter{it in t}.map{it.toString()}}.orEmpty().takeIf{it.size>1}.orEmpty()}
    Row(Modifier.fillMaxWidth().padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){
        if(vm.lessonBook!=null)MoLink("교재 보기",Modifier.testTag("open-book"),size=16){keys?.hide();val b=vm.lessonBook!!;val c=quiz;vm.openBook(BookCard(b.id,(c?.page?:r.page)+1,c?.let{r.quoteAt(b.id,it.page,it.at)}))}
        else MoLink("교재 잇기",Modifier.testTag("bind-book"),size=16){vm.binding=row.course.id;vm.bindSheet=true}
        marks.forEach{m->Box(Modifier.size(44.dp).clickable(enabled=!vm.busy&&!r.grading){quiz?.let{r.hand(vm,it,m)}}.testTag("mark$m"),contentAlignment=Alignment.Center){Mo(m,23,moInk,bold=true)}}
        Spacer(Modifier.weight(1f))
        if(quiz!=null&&s.draft.isNotBlank()&&!vm.busy&&!r.grading)Box(Modifier.heightIn(min=46.dp).clip(RoundedCornerShape(4.dp)).background(moRust).clickable{keys?.hide();focus.clearFocus();r.hand(vm,quiz,s.draft)}.testTag("hand").padding(horizontal=16.dp,vertical=11.dp)){Mo("이게 답이에요",16,bold=true)}
        else if(quiz==null&&vm.canExplain()&&met)MoLink("배운 것 설명하기",Modifier.testTag("explain-open"),size=16){vm.explainSheet=true}
    }
    Composer(vm,s.turns.isEmpty(),panel,{val t=s.draft.trim();if(quiz!=null&&t.isNotEmpty())r.ask(t) else vm.send()}){panel=it}
    if(panel in listOf("목록","자료"))LessonSheet(vm,panel){panel=""}
    if(panel=="책")BookSheet(vm){panel=""}
}

@Composable private fun Paper(body:@Composable ()->Unit)=Box(Modifier.fillMaxWidth().clip(sheet).background(Color(0x61000000)).border(1.dp,Color(0x33FFFFFF),sheet).padding(horizontal=15.dp,vertical=12.dp)){body()}
/** 지금 푸는 교재의 그 부분. 누르면 교재 창이 그 자리로 열린다 */
@Composable private fun ProblemCard(vm:TutorModel,t:Turn){
    val (book,page,line)=t.place?.split('|')?.takeIf{it.size==3}?:return
    val pic=remember(t.photos){t.photos.firstOrNull()?.let{BitmapFactory.decodeFile(File(vm.folder,it).path)?.asImageBitmap()}}
    fun open(){if(vm.reader.books.any{it.id==book})vm.openBook(BookCard(book,page.toInt()+1,vm.reader.quoteAt(book,page.toInt(),line.toInt())))}
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color.White).border(1.2.dp,Color(0x33284A55),RoundedCornerShape(6.dp)).clickable{open()}.testTag("problem").padding(12.dp)){
        if(pic!=null)Image(pic,"교재의 문제",Modifier.fillMaxWidth().heightIn(max=230.dp),contentScale=ContentScale.Fit)
        else Mo(vm.reader.quoteAt(book,page.toInt(),line.toInt()).ifEmpty{"교재의 문제"},17,moText)
        Mo("${page.toInt()+1}쪽, 교재에서 크게 보기",14,moText,Modifier.padding(top=8.dp),bold=true)
    }
}
@Composable private fun Pick(vm:TutorModel,o:MonOffer,at:Places)=Column(Modifier.fillMaxWidth().testTag("pick-row"),horizontalAlignment=Alignment.CenterHorizontally){
    Mo("누구를 마을로 보낼까?",20,moInk,Modifier.padding(bottom=10.dp),bold=true)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){o.picks.forEachIndexed{i,p->
        Column(Modifier.weight(1f).clip(nest).background(Color(0x38FFFFFF)).clickable{vm.flying=Flight(o.key,i,p.kind)}.testTag("mon-pick$i").padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
            MonPic(p.kind,Modifier.size(88.dp).onGloballyPositioned{at.cards[i]=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)})
            Mo(traits[p.trait],19,bold=true);Mo(traitSay[p.trait],13,moInk,Modifier.padding(horizontal=4.dp),align=TextAlign.Center)
        }}}
    Mo("이 마을에는 ${traits[Town.book.need(o.village)]}${eul(traits[Town.book.need(o.village)])} 잘하는 몬이 적어요",15,moInk,Modifier.padding(top=10.dp),align=TextAlign.Center)
}
@Composable private fun MoGoDark(label:String,tag:String,go:()->Unit)=Box(Modifier.fillMaxWidth().heightIn(min=54.dp).clip(RoundedCornerShape(4.dp)).background(moRust).clickable(onClick=go).testTag(tag).padding(14.dp),contentAlignment=Alignment.Center){Mo(label,18,bold=true)}
/** 오늘 분량을 다 풀었다 */
@Composable private fun DayEnd(vm:TutorModel,row:Enrollment,d:Day){
    val id=row.course.id;val q=Quests.now(id);val won=Quests.of(id).lastOrNull{it.state=="won"&&it.at==today()}
    Column(Modifier.fillMaxWidth().testTag("day-end"),horizontalAlignment=Alignment.CenterHorizontally){
        Mo(if(won!=null)"7일을 해냈어!" else "오늘 할 것을 다 했어!",22,moInk,bold=true,align=TextAlign.Center)
        val show=won?:q;if(show!=null&&show.state!="ask"){Pips(show.days,QuestRule.LENGTH,26.dp,moInk,Modifier.padding(vertical=14.dp));Mo(if(won!=null)"${won.who}에게 알리면 ${won9(won.amount)}을 받고 다음 미션이 시작돼" else if(show.start>today())"새 미션은 내일부터 시작이야" else "길이 한 칸 이어졌어. ${show.days}일째!",16,moInk,align=TextAlign.Center)}
        else Mo(if(q==null)"이 마을에 용돈미션을 걸면 하루하루가 길이 돼" else "승인을 받으면 그날부터 길이 이어져",16,moInk,Modifier.padding(vertical=10.dp),align=TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        MoGoDark(if(won!=null)"용돈 받으러 가기" else if(q==null)"용돈미션 걸기" else "내 세계로 가기","day-home"){vm.navigate(Screen.Home);if(won!=null)vm.mo="money" else if(q==null)vm.mo="terms:$id|${row.coach.orEmpty()}"}
        MoLink("더 풀래",Modifier.testTag("more-problems"),size=16){vm.nextProblem()}
    }
}
