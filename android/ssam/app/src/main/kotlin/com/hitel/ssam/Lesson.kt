package com.hitel.ssam

// 마을 쌤과의 문답 수업. 바탕은 흰색이다. 위에는 지금 푸는 교재가 놓이고 그 아래에서 쌤과 이야기한다. 마을은 평소에는 보이지 않다가,
// 맞혀서 몬을 고를 때 교재 자리에 나타나고 고른 몬이 그리로 날아간다. 아래 줄의 마을을 누르면 마을이 화면 가득 보인다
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
private val HEAD=112.dp
private class Places{var root by mutableStateOf(Offset.Zero);var nest by mutableStateOf(Offset.Zero);val cards=mutableStateMapOf<Int,Offset>()}

@Composable fun LessonScreen(vm:TutorModel){
    val s=vm.session;val row=vm.book.classes.find{it.course.id==s.courseId};val d=row?.days?.find{it.thread==s.id}
    if(row==null||d==null){LaunchedEffect(s.id){if(vm.screen==Screen.Tutor)vm.navigate(Screen.Home)};return}
    val course=row.course.id;val open=vm.villageOpen;val at=remember{Places()}
    val top=with(LocalDensity.current){WindowInsets.statusBars.getTop(this).toDp()}
    var glow by remember{mutableStateOf(false)};val party=vm.picking!=null||vm.flying!=null||glow
    val tall=(LocalConfiguration.current.screenHeightDp*.34f).dp
    BackHandler(open){Village.back{if(!it)vm.villageOpen=false}}
    LaunchedEffect(course,open,Village.ready,top){Village.look(course);Village.frame(if(open)"full" else "mini",top.value.toInt())}
    Box(Modifier.fillMaxSize().onGloballyPositioned{at.root=it.positionInRoot()}.testTag("lesson")){
        Box(Modifier.fillMaxSize().background(Color.White))
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().then(if(open)Modifier.alpha(0f).clearAndSetSemantics{} else Modifier),horizontalAlignment=Alignment.CenterHorizontally){Column(Modifier.widthIn(max=620.dp).fillMaxWidth()){CompositionLocalProvider(LocalNight provides (row.guide?.let(::faceOf)?:3),LocalPen provides moText){Talk(vm,row,d,at,party,tall)}}}
        // 마을은 몬을 고르고 보낼 때 교재 자리에 나타난다. 크게 볼 때는 같은 마을이 화면을 채운다
        if(open||party)Box(if(open)Modifier.fillMaxSize() else Modifier.align(Alignment.TopCenter).padding(top=top+HEAD).widthIn(max=620.dp).fillMaxWidth().height(tall).onGloballyPositioned{at.nest=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)}){
            key(Village.turn){
                AndroidView(factory={Village.view(it)},modifier=Modifier.fillMaxSize().testTag("village"))
                DisposableEffect(Unit){Village.show();onDispose{Village.hide()}}
            }
            // 가장자리를 배경 색으로 녹여 네모난 창처럼 보이지 않게 한다
            if(!open){val edge=Color.White;Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to edge,.2f to Color.Transparent,.8f to Color.Transparent,1f to edge)));Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to edge,.12f to Color.Transparent,.88f to Color.Transparent,1f to edge)).testTag("party"))}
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

@Composable private fun ColumnScope.Talk(vm:TutorModel,row:Enrollment,d:Day,at:Places,party:Boolean,tall:Dp){
    val s=vm.session;val r=vm.reader;val quiz=r.solving;val offer=vm.picking
    var panel by remember{mutableStateOf("")}
    val list=rememberLazyListState((s.turns.size-1).coerceAtLeast(0));val keys=LocalSoftwareKeyboardController.current;val focus=LocalFocusManager.current
    val met=d.report.progress>=d.quantity
    LaunchedEffect(vm.busy,s.turns.size,s.issue){if(vm.busy||s.issue.isNotEmpty()){focus.clearFocus();keys?.hide()}}
    LaunchedEffect(s.turns.size,vm.busy,s.partial.length/60,offer?.key,vm.finding,r.grading){delay(40);val n=list.layoutInfo.totalItemsCount;if(n>0)list.animateScrollToItem(n-1)}
    val lead=s.turns.lastOrNull{it.role=="user"&&it.text==LEAD}?:s.retry?.takeIf{it.text==LEAD}
    fun book(){keys?.hide();val b=vm.lessonBook?:return;val c=quiz;vm.openBook(BookCard(b.id,(c?.page?:r.page)+1,c?.let{r.quoteAt(b.id,it.page,it.at)}))}
    val typing=WindowInsets.ime.getBottom(LocalDensity.current)>0
    if(!typing)TopRow(vm)
    Row(Modifier.fillMaxWidth().height(58.dp).padding(start=4.dp,end=14.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(44.dp).clickable{vm.navigate(Screen.Home)}.testTag("back").semantics{contentDescription="내 세계로"},contentAlignment=Alignment.Center){Chevron(moText)}
        BookMark9(Quests.shown(row.course.id),Modifier.clickable(enabled=vm.lessonBook!=null){book()})
        Column(Modifier.weight(1f).padding(start=11.dp)){
            Mo(Quests.shown(row.course.id),20,moText,bold=true,lines=1)
            Row(Modifier.testTag("today"),verticalAlignment=Alignment.CenterVertically){
                Mo((quiz?.let{c->"${c.page+1}쪽"+(numberOf(r.phrasesNow(c.page).getOrNull(c.at)?.text.orEmpty()).let{if(it.isEmpty())"" else " ${it}번"})+", "}?:"")+"오늘 ${d.report.progress} / ${d.quantity}",15,moText,lines=1)
                if(d.quantity<=7){Spacer(Modifier.width(8.dp));Pips(d.report.progress,d.quantity,12.dp,moText)}
            }
        }
    }
    if(party)Spacer(Modifier.height(tall))
    else if(lead!=null)BookCard9(vm,lead,quiz,typing){book()}
    else if(vm.lessonBook!=null)Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp).clip(sheet).background(Color(0xFFFFFCF3)).border(1.dp,Color(0xFFE6E0CF),sheet).clickable{book()}.testTag("open-book").padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically){Mo("교재 보기",17,moText,Modifier.weight(1f),bold=true);Wide()}
    LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("talk"),list,contentPadding=PaddingValues(horizontal=18.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
        if(s.turns.isEmpty()&&!vm.busy)item{Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){Face(LocalNight.current,Modifier.size(130.dp));Mo(if(row.bookId==null)"오늘은 ${d.goal}. 무엇부터 볼까?" else "안녕! 오늘은 ${d.quantity}문제를 같이 풀 거야.",18,moText,bold=true,align=TextAlign.Center)}}
        items(s.turns.filter{it.id!=lead?.id},key={it.id}){t->if(t.role=="user"&&t.text==LEAD)ProblemCard(vm,t) else Said(t){Column{RenderTurn(vm,s,t);if(t.role=="assistant"&&t.id==s.turns.last().id&&!vm.busy&&offer==null)Helps(vm,t,quiz!=null){book()}}}}
        if(vm.busy&&s.retry!=null&&s.retry.id!=lead?.id)item(key="retry"){RenderTurn(vm,s,s.retry)}
        if(s.partial.isNotBlank())item(key="partial"){Said(null){if(s.partial.startsWith("root"))RenderTurn(vm,s,Turn("assistant",s.partial,id="partial"),true) else Mo(s.partial,17,moText)}}
        if(vm.finding||r.grading)item(key="wait"){Row(verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(20.dp),color=moText,strokeWidth=2.dp);Mo(if(r.grading)"답을 확인하고 있어" else "교재에서 문제를 찾고 있어",16,moText,Modifier.padding(start=10.dp))}}
        if(offer!=null&&vm.flying==null)item(key="pick"){Pick(vm,offer,at)}
        else if(quiz==null&&!vm.busy&&!vm.finding&&!r.grading&&vm.flying==null&&s.turns.isNotEmpty()&&row.bookId!=null)item(key="next"){if(met)DayEnd(vm,row,d) else Column(Modifier.fillMaxWidth()){MoGoDark("다음 문제","next"){vm.nextProblem()}}}
    }
    val issue=if(vm.busy)"" else r.note.ifEmpty{s.issue}
    if(issue.isNotEmpty())Column(Modifier.fillMaxWidth().padding(horizontal=18.dp)){
        Mo(issue,15,moText,Modifier.testTag("grade-note"),bold=true)
        Row{if(NO_POWER in issue)MoLink("배터리 채우기",color=moText,size=15){Village.heartSheet=true};if("AI 설정" in issue)MoLink("AI 설정",color=moText,size=15){vm.keySheet=true}
            if(s.issue.isNotEmpty())MoLink("다시 시도",Modifier.testTag("retry"),moText,15){vm.retry()}}
    }
    if(vm.notice.isNotEmpty())Mo(vm.notice,14,moText,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=18.dp,vertical=4.dp))
    val tell=quiz==null&&vm.canExplain()&&met
    if(tell||vm.lessonBook==null)Row(Modifier.fillMaxWidth().padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
        if(vm.lessonBook==null)MoLink("교재 잇기",Modifier.testTag("bind-book"),moText,16){vm.binding=row.course.id;vm.bindSheet=true}
        Spacer(Modifier.weight(1f))
        if(tell)MoLink("배운 것 설명하기",Modifier.testTag("explain-open"),moText,16){vm.explainSheet=true}
    }
    Composer(vm,s.turns.isEmpty(),panel,{val t=s.draft.trim();if(quiz!=null&&t.isNotEmpty())r.ask(t) else vm.send()}){panel=it}
    NavRow(vm,"nest","마을 크게 보기"){keys?.hide();vm.villageOpen=true}
    if(panel in listOf("목록","자료"))LessonSheet(vm,panel){panel=""}
    if(panel=="책")BookSheet(vm){panel=""}
}

/** 작은 교재 그림. 이름의 첫 글자가 표지에 적힌다 */
@Composable private fun BookMark9(name:String,modifier:Modifier)=Box(modifier.size(34.dp,44.dp).clip(RoundedCornerShape(topStart=3.dp,bottomStart=3.dp,topEnd=6.dp,bottomEnd=6.dp)).background(Color(0xFFB8364A)).drawBehind{drawRect(Color(0x33000000),size=androidx.compose.ui.geometry.Size(size.width*.13f,size.height));drawRect(Color(0xFFF6E7CC),Offset(size.width*.26f,size.height*.18f),androidx.compose.ui.geometry.Size(size.width*.6f,size.height*.5f))},contentAlignment=Alignment.TopCenter){Mo(name.trim().take(1),14,moText,Modifier.padding(start=5.dp,top=9.dp),bold=true)}
/** 크게 보기 표시 */
@Composable private fun Wide()=Canvas(Modifier.size(20.dp)){val w=1.9.dp.toPx();val s=size.width;for((a,b) in listOf(1 to -1,-1 to 1)){val e=Offset(s*(.5f+.42f*a),s*(.5f+.42f*b));drawLine(moText,Offset(s*(.5f+.1f*a),s*(.5f+.1f*b)),e,w,StrokeCap.Round);drawLine(moText,e,Offset(e.x-s*.28f*a,e.y),w,StrokeCap.Round);drawLine(moText,e,Offset(e.x,e.y-s*.28f*b),w,StrokeCap.Round)}}
/** 문장 맨 앞의 문제 번호 */
internal fun numberOf(t:String)=Regex("^\\s*(?:\\[|\\()?0*(\\d{1,4})").find(t)?.groupValues?.get(1).orEmpty()
private val now9=Color(0xFF3F55B5)
/** 지금 푸는 교재. 앞뒤 문제는 흐리게, 지금 문제는 테두리 안에 있고 답도 그 안에서 낸다 */
@Composable private fun BookCard9(vm:TutorModel,t:Turn,quiz:Chance?,typing:Boolean,go:()->Unit){
    val (book,page,line)=t.place?.split('|')?.takeIf{it.size==3}?:return
    val r=vm.reader;val n=page.toInt();val rows=r.phrasesNow(n);val keys=LocalSoftwareKeyboardController.current;val focus=LocalFocusManager.current
    val pic=remember(t.photos){t.photos.firstOrNull()?.let{BitmapFactory.decodeFile(File(vm.folder,it).path)?.asImageBitmap()}}
    val spans=remember(rows){RemakeText.problems(rows.map{it.text})};val k=spans.indexOfFirst{line.toInt() in it}
    fun words(i:Int)=spans.getOrNull(i)?.let{x->rows.subList(x.first,(x.last+1).coerceAtMost(rows.size)).joinToString(" "){it.text}}.orEmpty()
    val unit=r.toc.lastOrNull{it.page<=n}?.title?.trim().orEmpty().ifEmpty{"${n+1}쪽"}
    val mine=quiz?.takeIf{it.page==n&&line.toInt() in it.at..it.end}
    @Composable fun Near(s:String)=Mo(s,15,Color(0xFF767B94),Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=5.dp),lines=1)
    Column(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp).clip(sheet).background(Color(0xFFFFFCF3)).border(1.dp,Color(0xFFE6E0CF),sheet).testTag("problem").padding(horizontal=10.dp,vertical=6.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=44.dp).clickable{go()}.testTag("open-book").padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){Mo(unit,16,moText,Modifier.weight(1f),bold=true,lines=1);Wide()}
        if(k>0&&!typing)Near(words(k-1))
        Column(Modifier.fillMaxWidth().clip(nest).background(Color(0xFFFFF3D3)).border(1.6.dp,now9,nest).padding(horizontal=12.dp,vertical=9.dp)){
            if(pic!=null)Image(pic,"교재의 문제",Modifier.fillMaxWidth().heightIn(max=if(typing)90.dp else 150.dp).clickable{go()},contentScale=ContentScale.Fit)
            else Mo(words(k).ifEmpty{r.quoteAt(book,n,line.toInt())}.ifEmpty{"교재의 문제"},17,moText,Modifier.fillMaxWidth().clickable{go()},bold=true,lines=5)
            if(mine!=null)key(mine.key){
                var a by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")};val free=!vm.busy&&!r.grading
                fun hand(x:String){if(x.isNotBlank()&&free){keys?.hide();focus.clearFocus();r.hand(vm,mine,x.trim())}}
                val marks=remember(rows){val w=words(k);"①②③④⑤".filter{it in w}.map{it.toString()}.takeIf{it.size>1}.orEmpty()}
                Row(Modifier.fillMaxWidth().padding(top=7.dp),verticalAlignment=Alignment.CenterVertically){
                    if(marks.isNotEmpty())marks.forEach{m->Box(Modifier.weight(1f).height(46.dp).clickable(enabled=free){hand(m)}.testTag("mark$m"),contentAlignment=Alignment.Center){Mo(m,24,moText,bold=true)}}
                    else{
                        androidx.compose.foundation.text.BasicTextField(a,{a=it.take(200)},Modifier.weight(1f).testTag("answer"),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(fontFamily=moFont,fontWeight=androidx.compose.ui.text.font.FontWeight.Medium,fontSize=17.sp,color=moText),cursorBrush=SolidColor(moText),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Done),keyboardActions=androidx.compose.foundation.text.KeyboardActions(onDone={hand(a)}),
                            decorationBox={inner->Box(Modifier.fillMaxWidth().height(46.dp).clip(barShape).background(Color.White).drawBehind{drawRoundRect(Color(0xFF9AA0B8),cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height/2),style=Stroke(1.2.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),4.dp.toPx()))))}.padding(horizontal=18.dp),contentAlignment=Alignment.CenterStart){if(a.isEmpty())Mo("답",17,Color(0xFF7C8198));inner()}})
                        val on=a.isNotBlank()&&free
                        Box(Modifier.padding(start=10.dp).size(46.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if(on)now9 else Color(0xFFC3BBA8)).clickable(enabled=on){hand(a)}.testTag("hand").semantics{contentDescription="이 답으로 내기"},contentAlignment=Alignment.Center){Canvas(Modifier.size(20.dp)){val w=2.6.dp.toPx();drawLine(Color.White,Offset(size.width*.08f,size.height*.54f),Offset(size.width*.38f,size.height*.84f),w,StrokeCap.Round);drawLine(Color.White,Offset(size.width*.38f,size.height*.84f),Offset(size.width*.94f,size.height*.18f),w,StrokeCap.Round)}}
                    }
                }
            }
        }
        if(k>=0&&k<spans.lastIndex&&!typing)Near(words(k+1))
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
/** 지난 문제. 대화 안에 작게 남는다 */
@Composable private fun ProblemCard(vm:TutorModel,t:Turn){
    val (book,page,line)=t.place?.split('|')?.takeIf{it.size==3}?:return
    val pic=remember(t.photos){t.photos.firstOrNull()?.let{BitmapFactory.decodeFile(File(vm.folder,it).path)?.asImageBitmap()}}
    Column(Modifier.fillMaxWidth().clip(sheet).background(Color(0xFFFFFCF3)).border(1.dp,Color(0xFFE6E0CF),sheet).clickable{if(vm.reader.books.any{it.id==book})vm.openBook(BookCard(book,page.toInt()+1,vm.reader.quoteAt(book,page.toInt(),line.toInt())))}.testTag("problem-old").padding(horizontal=14.dp,vertical=10.dp)){
        Mo("${page.toInt()+1}쪽",14,Color(0xFF5A6080),bold=true)
        if(pic!=null)Image(pic,"교재의 문제",Modifier.fillMaxWidth().heightIn(max=110.dp),contentScale=ContentScale.Fit)
        else Mo(vm.reader.quoteAt(book,page.toInt(),line.toInt()).ifEmpty{"교재의 문제"},16,moText,Modifier.padding(vertical=4.dp),lines=3)
    }
}
@Composable private fun Pick(vm:TutorModel,o:MonOffer,at:Places)=Column(Modifier.fillMaxWidth().testTag("pick-row"),horizontalAlignment=Alignment.CenterHorizontally){
    Mo("누구를 마을로 보낼까?",20,moText,Modifier.padding(bottom=10.dp),bold=true)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){o.picks.forEachIndexed{i,p->
        Column(Modifier.weight(1f).clip(nest).clickable{vm.flying=Flight(o.key,i,p.kind)}.testTag("mon-pick$i").padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.BottomCenter){Stand9(Modifier.fillMaxWidth(.88f).height(46.dp));MonPic(p.kind,Modifier.padding(bottom=26.dp).size(88.dp).onGloballyPositioned{at.cards[i]=it.positionInRoot()+Offset(it.size.width/2f,it.size.height/2f)})}
            Mo(traits[p.trait],19,moText,bold=true);Mo(traitSay[p.trait],13,moText,Modifier.padding(horizontal=4.dp),align=TextAlign.Center)
        }}}
    Mo("이 마을에는 ${traits[Town.book.need(o.village)]}${eul(traits[Town.book.need(o.village)])} 잘하는 몬이 적어요",15,moText,Modifier.padding(top=10.dp),align=TextAlign.Center)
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
