package com.hitel.ssam

// 마을 쌤과의 문답 수업. 바탕은 흰색이다. 위에는 지금 푸는 교재가 놓이고 그 아래에서 쌤과 이야기한다. 마을은 평소에는 보이지 않다가,
// 맞혀서 몬을 고를 때 교재 자리에 나타나고 고른 몬이 그리로 날아간다. 아래 줄의 마을을 누르면 마을이 화면 가득 보인다
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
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
private val sheet=RoundedCornerShape(18.dp)

/** 화면 안의 자리. 몬이 날아갈 때 쓴다 */
/** 위의 아이콘 줄과 마을 이름 줄의 높이 */
private class Places{var root by mutableStateOf(Offset.Zero);var nest by mutableStateOf(Offset.Zero);val cards=mutableStateMapOf<Int,Offset>()}

@Composable fun LessonScreen(vm:TutorModel){
    val s=vm.session;val row=vm.book.classes.find{it.course.id==s.courseId};val d=row?.days?.find{it.thread==s.id}
    if(row==null||d==null){LaunchedEffect(s.id){if(vm.screen==Screen.Tutor)vm.navigate(Screen.Home)};return}
    val course=row.course.id;val open=vm.villageOpen;val at=remember{Places()}
    val top=with(LocalDensity.current){WindowInsets.statusBars.getTop(this).toDp()}
    var glow by remember{mutableStateOf(false)};var came by remember{mutableStateOf("")}
    val prize=vm.picking?.takeIf{it.key!=vm.later};val party=!open&&(prize!=null||vm.flying!=null||glow)
    val tall=(LocalConfiguration.current.screenHeightDp*.42f).dp
    // 교재로 푸는 동안에는 위쪽에 마을이 작게 붙어 있다. 재료가 날아오는 동안만 커진다
    val near=!open&&!party&&vm.lessonBook!=null&&WindowInsets.ime.getBottom(LocalDensity.current)==0&&Town.book.villages.any{it.id==course&&it.share.isEmpty()}
    val got=Raw.last?.takeIf{it.village==course};var grown by remember{mutableStateOf(false)}
    LaunchedEffect(got){if(got!=null&&System.currentTimeMillis()-got.at<3000){grown=true;delay(4200)};grown=false}
    val strip by androidx.compose.animation.core.animateDpAsState(if(!near)0.dp else if(grown)STRIP else 92.dp,tween(420,easing=FastOutSlowInEasing),label="strip")
    BackHandler(party&&vm.flying==null&&prize!=null){vm.later=prize?.key.orEmpty()}
    BackHandler(open){Village.back{if(!it)vm.villageOpen=false}}
    val low=with(LocalDensity.current){WindowInsets.navigationBars.getBottom(this).toDp().value.toInt()}
    LaunchedEffect(course,open,Village.ready,top,low){Village.look(course);Village.frame(if(open)"full" else "mini",top.value.toInt()+(if(open)56 else 0),low)}
    Box(Modifier.fillMaxSize().onGloballyPositioned{at.root=it.positionInRoot()}.testTag("lesson")){
        Box(Modifier.fillMaxSize().background(Color.White))
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().then(if(open||party)Modifier.alpha(0f).clearAndSetSemantics{} else Modifier),horizontalAlignment=Alignment.CenterHorizontally){Column(Modifier.widthIn(max=620.dp).fillMaxWidth()){CompositionLocalProvider(LocalNight provides (row.guide?.let(::faceOf)?:3),LocalPen provides moText){Talk(vm,row,d,strip)}}}
        // 마을은 몬을 고르고 보낼 때 교재 자리에 나타난다. 크게 볼 때는 같은 마을이 화면을 채운다
        if(open||party||near)Box(if(open)Modifier.fillMaxSize() else if(near)Modifier.align(Alignment.TopCenter).padding(top=top+48.dp).widthIn(max=620.dp).fillMaxWidth().height(strip).clipToBounds() else Modifier.align(Alignment.TopCenter).padding(top=top).widthIn(max=620.dp).fillMaxWidth().height(tall).onGloballyPositioned{at.nest=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)}){
            key(Village.turn){
                AndroidView(factory={Village.view(it)},modifier=(if(near)Modifier.fillMaxWidth().requiredHeight(STRIP) else Modifier.fillMaxSize()).testTag("village"))
                DisposableEffect(Unit){Village.show();onDispose{Village.hide()}}
            }
            // 가장자리를 배경 색으로 녹여 네모난 창처럼 보이지 않게 한다
            if(near)StripTop(course,got.takeIf{grown}){vm.villageOpen=true}
            else if(!open){val edge=Color.White;Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to edge,.2f to Color.Transparent,.8f to Color.Transparent,1f to edge)));Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to edge,.12f to Color.Transparent,.88f to Color.Transparent,1f to edge)).testTag("party"))}
        }
        if(open)Column(Modifier.fillMaxSize().safeDrawingPadding()){
            Row(Modifier.fillMaxWidth().padding(start=12.dp,end=12.dp,top=6.dp),verticalAlignment=Alignment.Top){Box(Modifier.padding(top=1.dp)){Switch9(row.guide?.let(::faceOf)?:3,true){vm.villageOpen=false}};Spacer(Modifier.weight(1f))
                HomeSpot("village-home",Color.White,Modifier.background(Color(0xC40B2A30),RoundedCornerShape(14.dp))){vm.navigate(Screen.Home)}}
            Spacer(Modifier.weight(1f))
            // 쌤의 말풍선은 마을을 가려서 두지 않는다. 돌아가는 길은 위의 두 칸 단추다
            Box(Modifier.fillMaxWidth().padding(bottom=126.dp)){WorldNote(vm)}
        }
        // 문제를 풀고 받는 상: 위에는 내 마을, 아래에는 고를 몬 셋
        if(party)Prize(vm,row,prize,came,at,top+tall)
        vm.flying?.let{f->Fly(f,at){came=monName(f.kind);vm.takeMon(f.key,f.n,course);vm.flying=null;glow=true}}
    }
    LaunchedEffect(glow){if(glow){delay(2200);glow=false}}
    val ctx9=LocalContext.current
    LaunchedEffect(course){while(true){Village.sky();delay(10_000)}}
    LaunchedEffect(Unit){vm.welcomeVoice();Gemma.check(ctx9);Village.wake()}
}

/** 고른 몬이 곡선을 그리며 마을로 날아간다 */
@Composable private fun Fly(f:Flight,at:Places,land:()->Unit){
    val t=remember(f.key){Animatable(0f)};val size=104.dp;val half=with(LocalDensity.current){size.toPx()/2}
    val from=(at.cards[f.n]?:Offset(half*4,half*10))-at.root;val to=at.nest-at.root
    LaunchedEffect(f.key){t.animateTo(1f,tween(1150,easing=FastOutSlowInEasing));land()}
    val k=t.value;val mid=Offset((from.x+to.x)/2-half,minOf(from.y,to.y)-half*.2f)
    val p=from*((1-k)*(1-k))+mid*(2*k*(1-k))+to*(k*k)
    MonPic(f.kind,Modifier.offset{IntOffset((p.x-half).roundToInt(),(p.y-half).roundToInt())}.size(size).scale(1f-.72f*k).rotate((k*14)-7).testTag("flying"))
}

private val STRIP=200.dp
/** 작은 마을 위의 표시: 날씨와 방금 생긴 재료. 누르면 마을이 열린다 */
@Composable private fun BoxScope.StripTop(course:String,got:Landed?,open:()->Unit){
    val sky=Weather.skies[course]
    Box(Modifier.matchParentSize().clickable(onClick=open).testTag("strip").semantics{contentDescription="마을 보기"})
    if(sky!=null&&sky.total>0)Row(Modifier.align(Alignment.TopStart).padding(8.dp).clip(barShape).background(Color(0xF2FFFFFF)).padding(start=7.dp,end=12.dp).heightIn(min=30.dp).testTag("sky"),verticalAlignment=Alignment.CenterVertically){
        if(sky.clouds.isNotEmpty())CloudPic(sky.worst,Modifier.size(34.dp,23.dp)) else SunPic(Modifier.size(22.dp))
        Mo(if(sky.left<1)"내일 아침 7시까지 맑음" else if(sky.clouds.isEmpty())"맑음" else if(sky.worst>=4)"비 ${sky.clouds.size}곳, 번개" else "비 ${sky.clouds.size}곳",14,moText,Modifier.padding(start=5.dp),bold=true,lines=1)
    }
    androidx.compose.animation.AnimatedVisibility(got!=null,Modifier.align(Alignment.TopEnd).padding(8.dp),enter=androidx.compose.animation.scaleIn(spring(dampingRatio=.55f,stiffness=320f))+androidx.compose.animation.fadeIn(),exit=androidx.compose.animation.fadeOut()){
        val g=remember{mutableStateOf(got)};if(got!=null)g.value=got
        g.value?.let{Row(Modifier.clip(barShape).background(Color(0xFF2E7D58)).padding(horizontal=14.dp,vertical=4.dp).testTag("raw").semantics(mergeDescendants=true){liveRegion=LiveRegionMode.Polite},verticalAlignment=Alignment.CenterVertically){Mo("${it.good} +${it.n}",20,Color.White,bold=true,lines=1)}}
    }
}
@Composable private fun ColumnScope.Talk(vm:TutorModel,row:Enrollment,d:Day,strip:Dp){
    val s=vm.session;val r=vm.reader;val quiz=r.solving;val offer=vm.picking
    var panel by remember{mutableStateOf("")}
    val list=rememberLazyListState((s.turns.size-1).coerceAtLeast(0));val keys=LocalSoftwareKeyboardController.current;val focus=LocalFocusManager.current
    val met=d.report.progress>=d.quantity
    LaunchedEffect(vm.busy,s.turns.size,s.issue){if(vm.busy||s.issue.isNotEmpty()){focus.clearFocus();keys?.hide()}}
    var follow by remember{mutableStateOf(true)}
    LaunchedEffect(list){list.interactionSource.interactions.collect{if(it is DragInteraction.Start)follow=false}}
    LaunchedEffect(list){snapshotFlow{list.isScrollInProgress}.collect{if(!it&&!list.canScrollForward)follow=true}}
    LaunchedEffect(vm.busy,r.grading){if(vm.busy||r.grading)follow=true}
    LaunchedEffect(s.turns.size,vm.busy,s.partial.length/60,offer?.key,vm.finding,r.grading){delay(40);val n=list.layoutInfo.totalItemsCount;
        // 새 문제가 나오면 끝이 아니라 문제의 첫 줄부터 보인다
        val top=if(s.retry?.text==LEAD)s.turns.size else (s.turns.size-2).takeIf{s.turns.getOrNull(it)?.text==LEAD}?:-1
        if(follow&&n>0)list.animateScrollToItem(if(top in 0 until n&&offer==null&&!r.grading)top else n-1)}
    val lead=s.turns.lastOrNull{it.role=="user"&&it.text==LEAD}?:s.retry?.takeIf{it.text==LEAD}
    // 교재 수업에서는 공부 기록이 답을 미리 알려 주지 않도록, 문제를 다 푼 뒤에 마지막 것만 보인다
    val lastNote=s.turns.lastOrNull{it.note!=null}?.id
    fun book(){keys?.hide();val b=vm.lessonBook?:return;val c=quiz;vm.openBook(BookCard(b.id,(c?.page?:r.page)+1,c?.let{r.quoteAt(b.id,it.page,it.at)}))}
    val name=vm.lessonBook?.title?.let(::fullName)?:Quests.shown(row.course.id)
    // 위는 한 줄뿐이다: 강의와 마을을 오가는 단추, 지금 하는 것, 배터리, 메뉴
    Row(Modifier.fillMaxWidth().height(48.dp).padding(start=12.dp,end=2.dp),verticalAlignment=Alignment.CenterVertically){
        Switch9(LocalNight.current,false){keys?.hide();focus.clearFocus();vm.villageOpen=true}
        Row(Modifier.weight(1f).height(44.dp).clickable(enabled=vm.lessonBook!=null){book()}.padding(start=12.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
            Mo(name,13,moText,Modifier.weight(1f,false),bold=true,lines=2)
            Mo("${d.report.progress}/${d.quantity}",13,Color(0xFF6A6F88),Modifier.padding(start=7.dp).testTag("today").semantics{contentDescription="오늘 ${d.quantity}문제 가운데 ${d.report.progress}문제"},bold=true,lines=1)
        }
        BatterySpot();MenuThin(vm)
    }
    if(strip>0.dp)Spacer(Modifier.height(strip)) else SkyLine(row.course.id){keys?.hide();focus.clearFocus();vm.villageOpen=true}
    Box(Modifier.weight(1f).fillMaxWidth()){
    LazyColumn(Modifier.fillMaxSize().testTag("talk"),list,contentPadding=PaddingValues(start=18.dp,end=18.dp,top=10.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        if(lead==null&&vm.lessonBook!=null)item(key="book"){Row(Modifier.fillMaxWidth().clip(sheet).background(Color(0xFFFFFCF3)).border(1.dp,Color(0xFFE6E0CF),sheet).clickable{book()}.testTag("open-book").padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){Mo("교재 보기",17,moText,Modifier.weight(1f),bold=true);Wide()}}
        if(s.turns.isEmpty()&&!vm.busy&&s.retry==null)item{Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){Face(LocalNight.current,Modifier.size(130.dp));Mo(if(row.bookId==null)"오늘은 ${d.goal}. 무엇부터 볼까?" else "안녕! 오늘은 ${d.quantity}문제를 같이 풀 거야.",18,moText,bold=true,align=TextAlign.Center)}}
        items(s.turns,key={it.id}){t->if(t.role=="user"&&t.text==LEAD)ProblemCard(vm,t) else Column(Modifier.fillMaxWidth()){RenderTurn(vm,s,t);t.note?.let{if(it.answer.isEmpty()&&(row.bookId==null||quiz==null&&!vm.busy&&t.id==lastNote))Note9(it)};if(t.role=="assistant"&&t.id==s.turns.last().id&&!vm.busy&&offer==null)Helps(vm,t,quiz!=null){book()}}}
        if(s.retry!=null&&(vm.busy||s.issue.isNotEmpty()))item(key="retry"){if(s.retry.text==LEAD)ProblemCard(vm,s.retry) else RenderTurn(vm,s,s.retry)}
        if(s.partial.isNotBlank())item(key="partial"){if(s.partial.startsWith("root"))RenderTurn(vm,s,Turn("assistant",s.partial,id="partial"),true) else Mo(plainMath(s.partial),17,moText)}
        if(vm.finding||r.grading)item(key="wait"){Row(verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(20.dp),color=moText,strokeWidth=2.dp);Mo(if(r.grading)"답을 확인하고 있어" else "문제를 읽고 수업을 짜고 있어. 몇 분 걸려",16,moText,Modifier.padding(start=10.dp))}}
        if(offer!=null&&vm.flying==null)item(key="pick"){MoGoDark("상으로 받은 몬 고르기","pick-open"){keys?.hide();vm.later=""}}
        else if(quiz==null&&!vm.lost&&!vm.busy&&!vm.finding&&!r.grading&&vm.flying==null&&s.turns.isNotEmpty()&&row.bookId!=null)item(key="next"){if(met)DayEnd(vm,row,d) else Column(Modifier.fillMaxWidth()){MoGoDark("다음 문제","next"){vm.nextProblem()}}}
    }
    }
    // 내가 멈춘 것은 알리지 않는다. 연결이 안 된 것처럼 알아야 할 것만 보인다
    val issue=if(vm.busy)"" else r.note.ifEmpty{s.issue.takeUnless{it in quietIssues}.orEmpty()}
    if(issue.isNotEmpty())Column(Modifier.fillMaxWidth().padding(horizontal=18.dp)){
        Mo(issue,15,moText,Modifier.testTag("grade-note"),bold=true)
        Row{if(vm.lost)MoLink("다시 시도",Modifier.testTag("again"),moText,15){vm.again()};if(NO_POWER in issue)MoLink("배터리 채우기",color=moText,size=15){Village.heartSheet=true};if("AI 설정" in issue)MoLink("AI 설정",color=moText,size=15){vm.keySheet=true}
            if(s.issue.isNotEmpty()&&s.issue !in quietIssues)MoLink("다시 시도",Modifier.testTag("retry"),moText,15){vm.retry()}}
    }
    if(!vm.busy&&s.retry!=null&&s.issue in quietIssues)MoLink("다시 보내기",Modifier.padding(horizontal=18.dp).testTag("retry"),moText,15){vm.retry()}
    if(vm.notice.isNotEmpty())Mo(vm.notice,14,moText,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=18.dp,vertical=4.dp))
    val tell=quiz==null&&vm.canExplain()&&met
    if(tell||vm.lessonBook==null)Row(Modifier.fillMaxWidth().padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
        if(vm.lessonBook==null)MoLink("교재 잇기",Modifier.testTag("bind-book"),moText,16){vm.binding=row.course.id;vm.bindSheet=true}
        Spacer(Modifier.weight(1f))
        if(tell)MoLink("배운 것 설명하기",Modifier.testTag("explain-open"),moText,16){vm.explainSheet=true}
    }
    // 적은 글을 최종 답으로 바로 낸다. 글을 적는 동안에만 보인다
    if(quiz!=null&&s.draft.isNotBlank()&&!vm.busy&&!r.grading&&s.photos.isEmpty())Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).padding(bottom=6.dp),horizontalArrangement=Arrangement.End){
        Box(Modifier.clip(barShape).background(now9).clickable{val a=s.draft.trim();vm.edit("");keys?.hide();focus.clearFocus();r.hand(vm,quiz,answerIn(a)?:a)}.testTag("hand").padding(horizontal=20.dp,vertical=12.dp)){Mo("정답으로 내기",16,Color.White,bold=true)}
    }
    Composer(vm,s.turns.isEmpty(),panel,{val t=s.draft.trim();val a=if(vm.midway())null else answerIn(t);if(quiz!=null&&a!=null&&s.photos.isEmpty()&&!r.grading){vm.edit("");keys?.hide();r.hand(vm,quiz,a)} else if((quiz!=null||vm.window)&&t.isNotEmpty()&&s.photos.isEmpty()){vm.edit("");r.ask(t)} else{if(vm.window)vm.leaveBook();vm.send()}}){panel=it}
    if(panel in listOf("목록","자료"))LessonSheet(vm,panel){panel=""}
    if(panel=="책")BookSheet(vm){panel=""}
}

/** 작은 교재 그림. 이름의 첫 글자가 표지에 적힌다 */
@Composable private fun BookMark9(name:String,modifier:Modifier)=Box(modifier.size(34.dp,44.dp).clip(RoundedCornerShape(topStart=3.dp,bottomStart=3.dp,topEnd=6.dp,bottomEnd=6.dp)).background(Color(0xFFB8364A)).drawBehind{drawRect(Color(0x33000000),size=androidx.compose.ui.geometry.Size(size.width*.13f,size.height));drawRect(Color(0xFFF6E7CC),Offset(size.width*.26f,size.height*.18f),androidx.compose.ui.geometry.Size(size.width*.6f,size.height*.5f))},contentAlignment=Alignment.TopCenter){Mo(name.trim().take(1),14,moText,Modifier.padding(start=5.dp,top=9.dp),bold=true)}
/** 크게 보기 표시 */
@Composable private fun Wide()=Canvas(Modifier.size(20.dp)){val w=1.9.dp.toPx();val s=size.width;for((a,b) in listOf(1 to -1,-1 to 1)){val e=Offset(s*(.5f+.42f*a),s*(.5f+.42f*b));drawLine(moText,Offset(s*(.5f+.1f*a),s*(.5f+.1f*b)),e,w,StrokeCap.Round);drawLine(moText,e,Offset(e.x-s*.28f*a,e.y),w,StrokeCap.Round);drawLine(moText,e,Offset(e.x,e.y-s*.28f*b),w,StrokeCap.Round)}}
/** 문장 맨 앞의 문제 번호 */
internal fun numberOf(t:String)=Regex("^\\s*(?:문제\\s*)?[\\[(]?0*(\\d{1,4})\\s*[.)\\]]").find(t)?.groupValues?.get(1).orEmpty()
/** 몇 번 문제인지. 글 속의 숫자를 번호로 잘못 읽지 않도록 옆 문제의 번호와 이어지는지 본다. 모르면 빈칸 */
internal fun numberIn(all:List<String>,k:Int):String{
    val own=numberOf(all.getOrElse(k){""}).toIntOrNull();val next=all.getOrNull(k+1)?.let(::numberOf)?.toIntOrNull();val prev=all.getOrNull(k-1)?.let(::numberOf)?.toIntOrNull()
    if(own!=null&&(next==null&&prev==null||next==own+1||prev==own-1))return "$own"
    val guess=next?.minus(1)?:prev?.plus(1)?:return ""
    return if(Regex("(?<!\\d)0*$guess(?!\\d)").containsMatchIn(all.getOrElse(k){""}))"$guess" else ""
}
/** "29번", 번호를 모르면 "1쪽" */
private fun markOf(r:Reader,page:Int,at:Int):String{
    val rows=r.phrasesNow(page).map{it.text};val spans=RemakeText.problems(rows);val k=spans.indexOfFirst{at in it}
    return numberIn(spans.map{x->rows.subList(x.first,(x.last+1).coerceAtMost(rows.size)).joinToString(" ")},k).let{if(it.isEmpty())"${page+1}쪽" else "${it}번"}
}
private val now9=Color(0xFF3F55B5)
/** 문제. AI가 보낸 화면을 그대로 보인다. 원문은 아래 교재 단추로 본다 */
@Composable private fun ProblemCard(vm:TutorModel,t:Turn){
    val (book,page,line)=t.place?.split('|')?.takeIf{it.size==3}?:return
    val r=vm.reader;val n=page.toInt();val at=line.toInt()
    val said=t.hidden.substringAfter(PROBLEM,"")
    val drawn=remember(t.id,t.state){t.state?.let{Turn("assistant",it,id="p-"+t.id)}}
    Column(Modifier.fillMaxWidth().testTag("problem")){
        if(drawn!=null)RenderTurn(vm,vm.session,drawn)
        else{
            // 예전에 낸 문제에는 받아 둔 화면이 없어 글로만 보인다
            Mo(if(said.isNotEmpty())said.substringBefore('\n') else if(r.book?.id==book)remember(r.phrasesNow(n)){markOf(r,n,at)} else "${n+1}쪽",18,moText,bold=true)
            Mo(plainMath(if(said.isNotEmpty())said.substringAfter('\n') else r.quoteAt(book,n,at).ifEmpty{"교재의 문제"}),17,moText,Modifier.padding(top=6.dp),bold=true)
        }
        Box(Modifier.padding(top=12.dp).fillMaxWidth().height(1.dp).background(Color(0xFFD9DCE8)))
    }
}
/** 쌤이 답과 함께 남긴 공부 기록(SSAM_RESULT). 글자 그대로가 아니라 읽을 수 있게 보인다 */
@Composable private fun Note9(n:Receipt){if(n.feedback.isBlank())return
    Column(Modifier.fillMaxWidth().padding(top=8.dp).drawBehind{drawRect(now9,size=androidx.compose.ui.geometry.Size(3.dp.toPx(),size.height))}.padding(start=13.dp,top=2.dp,bottom=2.dp).testTag("note")){
        Mo(plainMath(n.feedback),15,Color(0xFF4A5070));if(n.next.isNotBlank())Mo("다음: "+plainMath(n.next),15,Color(0xFF4A5070),bold=true)
    }
}
/** 쌤의 말 아래 그림 단추: 듣기, 교재, 힌트 */
@Composable private fun Helps(vm:TutorModel,t:Turn,quiz:Boolean,book:()->Unit)=Row(Modifier.padding(top=2.dp)){
    @Composable fun One(tag:String,say:String,go:()->Unit,draw:DrawScope.(Stroke)->Unit)=Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable(onClick=go).testTag(tag).semantics{contentDescription=say},contentAlignment=Alignment.Center){Canvas(Modifier.size(22.dp)){draw(Stroke(1.8.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))}}
    val c=Color(0xFF5A6080)
    One("read","읽어 주기",{vm.readAsk=t.text}){p->val s=size.width;drawPath(Path().apply{moveTo(s*.2f,s*.1f);lineTo(s*.88f,s*.5f);lineTo(s*.2f,s*.9f);close()},c,style=p)}
    if(vm.lessonBook!=null)One("turn-book","교재 보기",book){p->val s=size.width;drawPath(Path().apply{moveTo(s*.5f,s*.22f);cubicTo(s*.36f,s*.12f,s*.18f,s*.1f,s*.04f,s*.14f);lineTo(s*.04f,s*.82f);cubicTo(s*.18f,s*.78f,s*.36f,s*.8f,s*.5f,s*.9f);cubicTo(s*.64f,s*.8f,s*.82f,s*.78f,s*.96f,s*.82f);lineTo(s*.96f,s*.14f);cubicTo(s*.82f,s*.1f,s*.64f,s*.12f,s*.5f,s*.22f);lineTo(s*.5f,s*.9f)},c,style=p)}
    One("hint","힌트",{val say="힌트 하나만 줘.";if(quiz)vm.reader.ask(say,"[학생이 힌트를 눌렀습니다. 정답과 풀이 전체는 말하지 말고, 바로 다음 한 걸음만 떠올리게 하는 힌트를 하나 주세요.]") else vm.send(Turn("user",say))}){p->val s=size.width;drawArc(c,140f,260f,false,Offset(s*.18f,s*.04f),androidx.compose.ui.geometry.Size(s*.64f,s*.64f),style=p);drawLine(c,Offset(s*.26f,s*.56f),Offset(s*.36f,s*.76f),p.width,StrokeCap.Round);drawLine(c,Offset(s*.74f,s*.56f),Offset(s*.64f,s*.76f),p.width,StrokeCap.Round);drawLine(c,Offset(s*.36f,s*.76f),Offset(s*.64f,s*.76f),p.width,StrokeCap.Round);drawLine(c,Offset(s*.4f,s*.93f),Offset(s*.6f,s*.93f),p.width,StrokeCap.Round)}
}
/** 상으로 몬 하나를 고르는 화면. 대화가 어디에 있든 화면 가득 나온다 */
@Composable private fun Prize(vm:TutorModel,row:Enrollment,o:MonOffer?,came:String,at:Places,from:Dp)=Column(Modifier.fillMaxSize().padding(top=from).background(Color.White).navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal=14.dp).testTag("prize"),horizontalAlignment=Alignment.CenterHorizontally){
    val right=o!=null&&o.key.substringBefore('#') in Town.book.solved
    Row(Modifier.widthIn(max=520.dp).fillMaxWidth().heightIn(min=84.dp).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
        Face(row.guide?.let(::faceOf)?:3,Modifier.size(70.dp,78.dp));Spacer(Modifier.width(12.dp))
        Mo(when{vm.flying!=null->"마을로 가는 중!";o==null->"$came${josa(came)} 마을에 왔어!";right->"맞았어!\n누구를 데려갈까?";else->"풀어 본 상이야.\n누구를 데려갈까?"},23,moText,Modifier.weight(1f).semantics{liveRegion=LiveRegionMode.Polite},bold=true)
    }
    if(o!=null&&vm.flying==null){
        val gone=Town.book.missing(o.village)
        Row(Modifier.widthIn(max=520.dp).fillMaxWidth().padding(top=6.dp).testTag("pick-row"),horizontalArrangement=Arrangement.spacedBy(6.dp)){o.picks.forEachIndexed{i,p->
            val pop=remember(o.key){Animatable(0f)};LaunchedEffect(o.key){delay(120L*i);pop.animateTo(1f,spring(dampingRatio=.55f,stiffness=320f))}
            Column(Modifier.weight(1f).scale(pop.value).clip(nest).clickable{vm.flying=Flight(o.key,i,p.kind)}.testTag("mon-pick$i").padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.BottomCenter){Stand9(Modifier.fillMaxWidth(.9f).height(54.dp));MonPic(p.kind,Modifier.padding(bottom=30.dp).size(104.dp).onGloballyPositioned{at.cards[i]=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)})}
                PickFace(p.kind,kinOf(p.kind).tribe in gone)
            }}}
        if(gone.isNotEmpty())Mo("이 마을에 아직 없는 종족: "+gone.joinToString(", "){tribes[it].name},15,moText,Modifier.padding(top=8.dp),align=TextAlign.Center)
        MoLink("나중에 고르기",Modifier.testTag("pick-later"),moText,16){vm.later=o.key}
    }
}
/** 몬이 서는 종이 받침 */
@Composable private fun Stand9(modifier:Modifier)=Canvas(modifier){val w=size.width;val h=size.height;val a=h*.62f
    fun face(c:Color,vararg p:Pair<Float,Float>)=drawPath(Path().apply{p.forEachIndexed{i,(x,y)->if(i==0)moveTo(x,y) else lineTo(x,y)};close()},c)
    face(Color(0xFFE98A62),0f to a/2,w/2 to a,w/2 to h,0f to h-a/2);face(Color(0xFFC9604B),w to a/2,w/2 to a,w/2 to h,w to h-a/2);face(Color(0xFFFBE3C4),w/2 to 0f,w to a/2,w/2 to a,0f to a/2)}
@Composable private fun MoGoDark(label:String,tag:String,go:()->Unit)=Box(Modifier.fillMaxWidth().heightIn(min=54.dp).clip(barShape).background(now9).clickable(onClick=go).testTag(tag).padding(14.dp),contentAlignment=Alignment.Center){Mo(label,18,Color.White,bold=true)}
/** 오늘 분량을 다 풀었다 */
@Composable private fun DayEnd(vm:TutorModel,row:Enrollment,d:Day){
    val id=row.course.id;val q=Quests.now(id);val won=Quests.of(id).lastOrNull{it.state=="won"&&it.at==today()}
    Column(Modifier.fillMaxWidth().testTag("day-end"),horizontalAlignment=Alignment.CenterHorizontally){
        Mo(if(won!=null)"7일을 해냈어!" else "오늘 할 것을 다 했어!",22,moText,bold=true,align=TextAlign.Center)
        val show=won?:q;if(show!=null&&show.state!="ask"){Pips(show.days,QuestRule.LENGTH,26.dp,moText,Modifier.padding(vertical=14.dp));Mo(if(won!=null)"${won.who}에게 알리면 ${won9(won.amount)}을 받고 다음 미션이 시작돼" else if(show.start>today())"새 미션은 내일부터 시작이야" else "길이 한 칸 이어졌어. ${show.days}일째!",16,moText,align=TextAlign.Center)}
        else Mo(if(q==null)"이 마을에 용돈미션을 걸면 하루하루가 길이 돼" else "승인을 받으면 그날부터 길이 이어져",16,moText,Modifier.padding(vertical=10.dp),align=TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        MoGoDark(if(won!=null)"용돈 받으러 가기" else if(q==null)"용돈미션 걸기" else "내 세계로 가기","day-home"){vm.navigate(Screen.Home);if(won!=null)vm.mo="money" else if(q==null)vm.mo="terms:$id|${row.coach.orEmpty()}"}
        MoLink("더 풀래",Modifier.testTag("more-problems"),moText,16){vm.nextProblem()}
    }
}
