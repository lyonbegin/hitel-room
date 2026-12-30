package com.hitel.ssam

// 마을 만들기: 어디서 → 학년 → 과정 → 상태 → 책 → 쌤 → 쌤 소개 → 용돈. 한 화면에 하나씩 고르고, 엄지로 옆으로 밀면 다음 것이 나온다.
// 아래에는 언제나 대화 줄이 있어 말로도 고를 수 있고, 오른쪽 '한눈에'를 열면 전체에서 바로 고른다
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import kotlin.math.*

/** 그림마다 글씨가 놓이는 자리의 어두운 바탕색. 흰 글씨가 읽히도록 그 화면의 색을 어둡게 한 것이다 */
private val deeps=mapOf("shop" to 0xFF1D4A57,"level" to 0xFF2A4A3B,"course" to 0xFF0F4A47,"mood" to 0xFF8A4A08,"book" to 0xFF4C3F1B,"exam" to 0xFF3A3560,"stage" to 0xFF075049,"intro" to 0xFF43366F,"pay" to 0xFF17504A)
internal fun deepOf(pic:String)=Color(deeps[pic.trimEnd{it.isDigit()}]?:0xFF1D4A57)
private object Pics{
    private val mem=android.util.LruCache<String,ImageBitmap>(6)
    fun of(c:android.content.Context,path:String,small:Boolean=false):ImageBitmap?=mem.get(path+small)?:runCatching{c.assets.open(path).use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{if(small)inSampleSize=16})!!.asImageBitmap()}}.getOrNull()?.also{mem.put(path+small,it)}
}
/** 화면 가득한 그림 한 장. far면 아주 흐리게 깐다 */
@Composable internal fun Scenery(pic:String,far:Boolean=false,modifier:Modifier=Modifier){
    val c=LocalContext.current;val p=remember(pic,far){Pics.of(c,"scn/$pic.webp",far)}
    if(p!=null)Image(p,null,modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=Alignment.TopCenter,filterQuality=if(far)FilterQuality.High else FilterQuality.Low) else Box(modifier.fillMaxSize().background(deepOf(pic)))
}
/** 그림 위의 흰 글씨. 옅은 그늘이 있어 밝은 곳에서도 읽힌다 */
@Composable internal fun Wh(text:String,size:Int,modifier:Modifier=Modifier,bold:Boolean=false,align:TextAlign=TextAlign.Center,lines:Int=Int.MAX_VALUE,dim:Boolean=false)=
    androidx.compose.material3.Text(text,modifier,color=if(dim)Color(0xCCFFFFFF) else Color.White,textAlign=align,maxLines=lines,overflow=TextOverflow.Ellipsis,style=TextStyle(fontFamily=moFont,fontWeight=if(bold)FontWeight.Medium else FontWeight.Light,fontSize=size.sp,lineHeight=(size*1.4f).sp,lineBreak=LineBreak.Heading,shadow=Shadow(Color(0x73000000),Offset(0f,2f),9f)))

// ---- 다섯 캐릭터
internal class Who(val name:String,val say:String,val fast:Int,val close:Int,val warm:Int)
private val whos=listOf(Who("루","시간 없어. 나올 것부터 하자.",5,4,2),Who("피오","먼저 뛰어 봐. 막히면 내가 갈게.",4,3,3),Who("세리아","처음이어도 괜찮아. 그림부터 보자.",2,4,5),Who("모모","천천히. 뿌리부터 내리자.",1,5,5),Who("팝","크게 말해 봐! 틀려도 신나잖아.",4,2,5))
internal fun faceOf(c:Coach)=when(c.id){"exam"->0;"solve"->1;"ahead","word"->2;"concept"->3;else->4}
internal fun whoOf(c:Coach)=whos[faceOf(c)]
@Composable internal fun WhoPic(k:Int,modifier:Modifier=Modifier){val c=LocalContext.current;remember(k){Pics.of(c,"who/$k.webp")}?.let{Image(it,whos[k].name,modifier,contentScale=ContentScale.Fit,alignment=Alignment.BottomCenter)}}

/** 마을 수업의 어두운 배경 위인지. 그렇다면 가르치는 캐릭터의 번호이고, 흰 글씨를 쓴다. 아니면 -1 */
internal val LocalNight=staticCompositionLocalOf{-1}

// ---- 고르는 중인 것
internal object Making{
    var level by mutableStateOf("");var course by mutableStateOf("");var mood by mutableStateOf("")
    /** 말로 찾은 책. 있으면 책 화면은 이것만 보여 준다 */
    var found by mutableStateOf<List<StoreBook>>(emptyList());var words by mutableStateOf("")
    var school by mutableStateOf<ExamSchool?>(null);var term by mutableStateOf("")
    /** 화면마다 지금 보고 있는 차례 */
    val at=mutableStateMapOf<String,Int>()
    fun fresh(){level="";course="";mood="";found=emptyList();words="";school=null;at.clear()}
}
/** 고1 2학기, 중2, 초5처럼 말한 학년을 과정으로 바꾼다 */
internal fun courseIn(t:String,d:StoreData,month:Int=java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)+1):CourseTag?{
    val s=t.replace(" ","")
    d.courses.filter{it.level!="x"&&it.short.length>2&&it.short.replace(" ","") in s}.maxByOrNull{it.short.length}?.let{return it}
    val m=Regex("(초|중|고)(?:등)?(?:학교|학생)?([1-6])(?:학년)?-?(?:([12])학기?)?").find(s)?:return null
    val g=m.groupValues[2];val half=m.groupValues[3].ifEmpty{if(month in 3..8)"1" else "2"}
    val code=when(m.groupValues[1]){"초"->"e$g";"중"->"m$g$half";else->when(g){"1"->"hm$half";"2"->"halg";"3"->"hcal2";else->return null}}
    return d.course[code]
}
/** 대화 줄에 적은 말로 고른다. 알아듣지 못하면 쌤에게 그대로 묻는다 */
internal fun TutorModel.sayPick(raw:String){
    val t=raw.trim();if(t.isEmpty())return
    val d=explore.store.data
    if(Regex("족보|기출문제|중간고사|기말고사").containsMatchIn(t)||Regex("[가-힣]{2,}(고등학교|중학교|초등학교|여고|여중)").containsMatchIn(t)){
        explore.exams.query=Regex("[가-힣]{2,}(?:고등학교|중학교|초등학교|여고|여중|고|중)(?=\\s|$)").find(t)?.value.orEmpty();Making.school=null;Making.at.remove("school");mo="make:school";return}
    val road=if(Regex("찾|책|쎈|문제집").containsMatchIn(t))null else roadOf(t)
    if(road!=null&&"만들기" !in road.first){mo="";road.second(this);return}
    val c=courseIn(t,d);val bare=t.replace(Regex("(찾아|보여|골라|추천해|알려)\\s*(줘|줄래|주세요)|(있어|있나|할래|하고 싶어|이야|이에요|예요)[?!.]*$|문제집|교재|책|\\?"), " ").trim()
    val hits=if(bare.isEmpty())emptyList() else d.search(bare).ifEmpty{if(c==null)emptyList() else d.search(bare.replace(Regex("(초|중|고)\\S*\\s*"),"")+" "+c.short).ifEmpty{emptyList()}}
    // 학년만 말했으면 그 과정으로, 책 이름까지 말했으면 바로 책으로 간다
    val only=c!=null&&Regex("^(초|중|고)?(등학교|등|학교|학생)?\\s*[1-6]?\\s*(학년)?\\s*([12]\\s*학기)?\\s*(수학)?$").matches(bare)
    when{
        c!=null&&(only||hits.isEmpty())&&d.shown(c.code)!=null->{Making.level=c.level;Making.course=c.code;Making.found=emptyList();Making.words="";Making.at.remove("mood");mo="make:mood"}
        hits.isNotEmpty()->{Making.found=hits.take(30);Making.words=t.take(20);Making.at.remove("book");mo="make:book"}
        else->{mo="";open(Session());send(Turn("user",t))}
    }
}

// ---- 화면 틀
private fun DrawScope.arc(c:Color,up:Boolean){val w=2.dp.toPx();val p=Path().apply{moveTo(size.width*.28f,size.height*.58f);lineTo(size.width*.5f,size.height*.38f);lineTo(size.width*.72f,size.height*.58f)};drawPath(p,c,style=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round))}
@Composable private fun Ring(tag:String,say:String,modifier:Modifier=Modifier,size:Dp=44.dp,go:()->Unit,draw:DrawScope.()->Unit)=Box(modifier.size(size.coerceAtLeast(48.dp)).clip(CircleShape).clickable(onClick=go).testTag(tag).semantics{contentDescription=say},contentAlignment=Alignment.Center){Canvas(Modifier.size(size)){drawCircle(Color(0x2E000000));drawCircle(Color.White,this.size.width/2-1.dp.toPx(),style=Stroke(1.6.dp.toPx()));draw()}}
private fun DrawScope.side(left:Boolean,c:Color=Color.White){val w=2.dp.toPx();val k=if(left)1f else -1f;val x=size.width/2;val h=size.height*.17f;val p=Path().apply{moveTo(x+h*.5f*k,size.height/2-h);lineTo(x-h*.5f*k,size.height/2);lineTo(x+h*.5f*k,size.height/2+h)};drawPath(p,c,style=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round))}
/** 그 화면의 큰 단추: 동그라미 화살표와 흰 글씨 */
@Composable internal fun Up(label:String,tag:String,on:Boolean=true,go:()->Unit)=Row(Modifier.heightIn(min=56.dp).alpha(if(on)1f else .55f).clip(CircleShape).clickable(enabled=on,onClick=go).testTag(tag).padding(start=6.dp,end=18.dp),verticalAlignment=Alignment.CenterVertically){
    Canvas(Modifier.size(42.dp)){drawCircle(Color(0x33000000));drawCircle(Color.White,size.width/2-1.dp.toPx(),style=Stroke(1.6.dp.toPx()));arc(Color.White,true)};Wh(label,19,Modifier.padding(start=12.dp),bold=true,lines=1)}
@Composable private fun Dots(n:Int,at:Int)=Row(Modifier.padding(vertical=8.dp).semantics{contentDescription="$n 가운데 ${at+1}"},horizontalArrangement=Arrangement.spacedBy(6.dp)){
    val from=(at-6).coerceIn(0,(n-13).coerceAtLeast(0));for(i in from until minOf(n,from+13))Canvas(Modifier.size(9.dp)){val p=Path().apply{moveTo(size.width/2,0f);lineTo(size.width,size.height/2);lineTo(size.width/2,size.height);lineTo(0f,size.height/2);this.close()};if(i==at)drawPath(p,Color.White) else drawPath(p,Color(0xBFFFFFFF),style=Stroke(1.dp.toPx()))}}
/** 별점처럼 보이는 마름모 다섯 칸 */
@Composable private fun Rate(name:String,n:Int)=Column(Modifier.semantics(true){contentDescription="$name 5점 가운데 ${n}점"},horizontalAlignment=Alignment.CenterHorizontally){Wh(name,15);Row(Modifier.padding(top=3.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){repeat(5){i->Canvas(Modifier.size(11.dp)){val p=Path().apply{moveTo(size.width/2,0f);lineTo(size.width,size.height/2);lineTo(size.width/2,size.height);lineTo(0f,size.height/2);this.close()};if(i<n)drawPath(p,Color.White) else drawPath(p,Color.White,style=Stroke(1.dp.toPx()))}}}}

/** 말로 고르는 줄. 더하기는 사진, 마이크는 말하기, 오른쪽 동그라미는 보내기(비어 있으면 쌤과 대화) */
@Composable internal fun SayBar(vm:TutorModel,hint:String,say:(String)->Unit){
    val ctx=LocalContext.current;val scope=rememberCoroutineScope();val keys=LocalSoftwareKeyboardController.current
    var t by remember{mutableStateOf("")};var hearing by remember{mutableStateOf(false)}
    fun go(){val x=t.trim();if(x.isNotEmpty()){keys?.hide();t="";say(x)}}
    fun hear(){if(hearing){Ears.finish();return};hearing=true;scope.launch{try{val x=Ears.hear(ctx,"ko-KR"){t=it};if(x.isNullOrBlank())vm.notice="음성을 인식하지 못했어요." else{t="";say(x)}}catch(e:TutorError){vm.notice=e.message.orEmpty()}finally{hearing=false}}}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){if(it)hear() else vm.notice="마이크 권한이 필요해요."}
    Row(Modifier.fillMaxWidth().padding(horizontal=14.dp).padding(bottom=10.dp).heightIn(min=56.dp).clip(RoundedCornerShape(28.dp)).background(Color(0x4D000000)).border(1.dp,Color(0x99FFFFFF),RoundedCornerShape(28.dp)).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(44.dp).clip(CircleShape).clickable{vm.mo="";vm.askPhoto()}.testTag("say-photo").semantics{contentDescription="사진으로 묻기"},contentAlignment=Alignment.Center){Canvas(Modifier.size(38.dp)){drawCircle(Color(0x33FFFFFF));val w=1.8.dp.toPx();val h=size.width*.2f;drawLine(Color.White,center-Offset(h,0f),center+Offset(h,0f),w,StrokeCap.Round);drawLine(Color.White,center-Offset(0f,h),center+Offset(0f,h),w,StrokeCap.Round)}}
        BasicTextField(t,{t=it.take(300)},Modifier.weight(1f).padding(horizontal=8.dp,vertical=12.dp).testTag("say"),textStyle=TextStyle(fontFamily=moFont,fontWeight=FontWeight.Medium,fontSize=17.sp,lineHeight=23.sp,color=Color.White),maxLines=3,cursorBrush=SolidColor(Color.White),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={go()}),decorationBox={inner->if(t.isEmpty())Wh(if(hearing)"듣고 있어요…" else hint,17,align=TextAlign.Start,lines=1);inner()})
        Box(Modifier.size(44.dp).clip(CircleShape).clickable{vm.withVoice{if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)hear() else ask.launch(Manifest.permission.RECORD_AUDIO)}}.testTag("say-mic").semantics{contentDescription=if(hearing)"다 말했어요" else "말하기"},contentAlignment=Alignment.Center){Canvas(Modifier.size(38.dp)){drawCircle(if(hearing)Color(0xFFD2533F) else Color(0x33FFFFFF));val w=1.7.dp.toPx();val s=size.width
            drawRoundRect(Color.White,Offset(s*.42f,s*.26f),Size(s*.16f,s*.28f),CornerRadius(s*.08f),style=Stroke(w));drawArc(Color.White,0f,180f,false,Offset(s*.34f,s*.34f),Size(s*.32f,s*.28f),style=Stroke(w,cap=StrokeCap.Round));drawLine(Color.White,Offset(s*.5f,s*.62f),Offset(s*.5f,s*.72f),w,StrokeCap.Round)}}
        Box(Modifier.size(44.dp).clip(CircleShape).clickable{if(t.isBlank()){vm.mo="";vm.open()} else go()}.testTag("say-send").semantics{contentDescription=if(t.isBlank())"쌤과 대화하기" else "보내기"},contentAlignment=Alignment.Center){Canvas(Modifier.size(38.dp)){drawCircle(Color.White);val w=2.dp.toPx();val s=size.width;val c=Color(0xFF1D3A44)
            if(t.isBlank())listOf(.12f,.3f,.2f,.34f,.14f).forEachIndexed{i,h->val x=s*(.3f+i*.1f);drawLine(c,Offset(x,s*(.5f-h/2)),Offset(x,s*(.5f+h/2)),w,StrokeCap.Round)}
            else{drawLine(c,Offset(s*.5f,s*.3f),Offset(s*.5f,s*.7f),w,StrokeCap.Round);drawPath(Path().apply{moveTo(s*.34f,s*.46f);lineTo(s*.5f,s*.3f);lineTo(s*.66f,s*.46f)},c,style=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round))}}}
    }
}
/** 한눈에: 왼쪽은 지금까지 고른 것, 오른쪽은 이 화면에서 고를 수 있는 것 전부 */
internal class Glance(val name:String,val now:String,val go:()->Unit)
internal class Item(val title:String,val sub:String="",val tag:String="",val on:Boolean=false,val go:()->Unit)

@Composable internal fun ScenePage(vm:TutorModel,pic:String,ask:String,tag:String,crumb:String,back:()->Unit,close:()->Unit,hint:String,say:(String)->Unit=vm::sayPick,move:((Int)->Unit)?=null,steps:List<Glance> = emptyList(),items:List<Item> = emptyList(),lift:Float=0f,
    stage:@Composable BoxWithConstraintsScope.()->Unit={},body:@Composable ColumnScope.()->Unit){
    var wide by remember{mutableStateOf(false)};val deep by animateColorAsState(deepOf(pic),tween(500),label="deep")
    BackHandler{if(wide)wide=false else back()}
    val slip=with(LocalDensity.current){44.dp.toPx()};val turn by rememberUpdatedState(move)
    Box(Modifier.fillMaxSize().background(deep).pointerInput(Unit){var x=0f;var done=false;detectHorizontalDragGestures(onDragStart={x=0f;done=false}){_,k->x+=k;if(!done&&abs(x)>slip){done=true;turn?.invoke(if(x<0)1 else -1)}}}.testTag(tag)){
        Crossfade(pic,Modifier.fillMaxSize().graphicsLayer{translationY=-lift*size.height},animationSpec=tween(520),label="scene"){Scenery(it)}
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to deep.copy(alpha=.62f),.2f to deep.copy(alpha=0f),.46f to deep.copy(alpha=0f),.66f to deep.copy(alpha=.74f),.82f to deep.copy(alpha=.95f),1f to deep)))
        BoxWithConstraints(Modifier.fillMaxSize()){stage()}
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),horizontalAlignment=Alignment.CenterHorizontally){
            Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                Ring("back-step","뒤로",go=back){side(true)};Wh(crumb,15,Modifier.weight(1f).padding(horizontal=8.dp),lines=1);Ring("mo-close","닫기",go=close){val h=size.width*.14f;val w=2.dp.toPx();drawLine(Color.White,center-Offset(h,h),center+Offset(h,h),w,StrokeCap.Round);drawLine(Color.White,center+Offset(-h,h),center+Offset(h,-h),w,StrokeCap.Round)}}
            Wh(ask,25,Modifier.padding(horizontal=24.dp,vertical=6.dp).semantics{heading()},bold=true)
            Spacer(Modifier.weight(1f))
            Column(Modifier.widthIn(max=520.dp).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                if(vm.notice.isNotEmpty())Wh(vm.notice,15,Modifier.padding(horizontal=24.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xB3802B1F)).clickable{vm.notice=""}.testTag("make-note").padding(horizontal=14.dp,vertical=8.dp),bold=true)
                body();Spacer(Modifier.height(6.dp));SayBar(vm,hint,say)
            }
        }
        if(items.isNotEmpty())Column(Modifier.align(Alignment.CenterEnd).offset(y=(-10).dp).clip(RoundedCornerShape(topStart=18.dp,bottomStart=18.dp)).background(deep.copy(alpha=.6f)).border(1.dp,Color(0x80FFFFFF),RoundedCornerShape(topStart=18.dp,bottomStart=18.dp)).clickable{wide=true}.testTag("glance").semantics{contentDescription="한눈에 고르기"}.padding(horizontal=10.dp,vertical=13.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Canvas(Modifier.size(22.dp,18.dp)){for(i in 0..2){val y=size.height*(.14f+i*.36f);val r=size.height*.11f;drawPath(Path().apply{moveTo(r*1.4f,y-r*1.3f);lineTo(r*2.8f,y);lineTo(r*1.4f,y+r*1.3f);lineTo(0f,y);this.close()},Color.White);drawLine(Color.White,Offset(size.width*.42f,y),Offset(size.width,y),1.6.dp.toPx(),StrokeCap.Round)}};Wh("한눈에",13,Modifier.padding(top=5.dp),bold=true)}
        AnimatedVisibility(wide,enter=slideInHorizontally{it}+fadeIn(),exit=slideOutHorizontally{it}+fadeOut()){
            Row(Modifier.fillMaxSize()){
                Box(Modifier.weight(.17f).fillMaxHeight().background(deep.copy(alpha=.35f)).clickable{wide=false}.testTag("glance-close").semantics{contentDescription="닫기"})
                Row(Modifier.weight(.83f).fillMaxHeight().background(deep.copy(alpha=.97f)).pointerInput(Unit){detectHorizontalDragGestures{_,k->if(k>26)wide=false}}.safeDrawingPadding().padding(top=56.dp)){
                    if(steps.isNotEmpty())Column(Modifier.width(104.dp).padding(start=16.dp).verticalScroll(rememberScrollState())){steps.forEachIndexed{i,g->val now=i==steps.lastIndex
                        Column(Modifier.fillMaxWidth().clickable{wide=false;g.go()}.testTag("glance-step$i").padding(vertical=11.dp)){Wh(g.name,17,bold=now,align=TextAlign.Start);if(g.now.isNotEmpty())Wh(g.now,13,align=TextAlign.Start,lines=2)}}}
                    Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0x66FFFFFF)))
                    LazyColumn(Modifier.weight(1f).fillMaxHeight().testTag("glance-list"),rememberLazyListState((items.indexOfFirst{it.on}-2).coerceAtLeast(0)),contentPadding=PaddingValues(start=16.dp,end=18.dp,bottom=24.dp)){itemsIndexed(items){i,x->Column(Modifier.fillMaxWidth().clickable{wide=false;x.go()}.testTag(x.tag.ifEmpty{"glance-$i"}).padding(vertical=12.dp)){Wh(x.title,18,bold=x.on,align=TextAlign.Start,lines=2);if(x.sub.isNotEmpty())Wh(x.sub,14,align=TextAlign.Start,lines=2)};Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x40FFFFFF)))}}
                }
            }
        }
    }
}
/** 옆으로 넘기며 고르는 이름 자리: 화살표, 큰 이름, 한 줄 설명, 차례 */
@Composable internal fun Turner(n:Int,at:Int,title:String,sub:String,move:(Int)->Unit,dots:Boolean=true,extra:@Composable ()->Unit={}){
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(enabled=n>1){move(-1)}.alpha(if(n>1)1f else 0f).testTag("prev").semantics{contentDescription="앞의 것"},contentAlignment=Alignment.Center){Canvas(Modifier.size(44.dp)){side(true)}}
        AnimatedContent(Triple(at,title,sub),Modifier.weight(1f),transitionSpec={(slideInHorizontally{(it*.35f).toInt()*(if(targetState.first>=initialState.first)1 else -1)}+fadeIn()) togetherWith fadeOut(tween(120)) using SizeTransform(false)},label="name"){(_,t,s)->Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){Wh(t,if(t.length>16)23 else if(t.length>10)27 else 32,bold=true,lines=2,modifier=Modifier.testTag("pick-title"));if(s.isNotEmpty())Wh(s,16,Modifier.padding(top=2.dp),lines=3)}}
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(enabled=n>1){move(1)}.alpha(if(n>1)1f else 0f).testTag("turn").semantics{contentDescription="다음 것"},contentAlignment=Alignment.Center){Canvas(Modifier.size(44.dp)){side(false)}}
    }
    extra();if(dots&&n>1)Dots(n,at)
}

// ---- 단계
private fun crumb(vararg s:String)=s.filter{it.isNotEmpty()}.joinToString("  ")
@Composable internal fun MakeSteps(vm:TutorModel,step:String,close:()->Unit){
    val s=vm.explore.store;val d=s.data;val m=Making
    LaunchedEffect(Unit){s.refresh()}
    fun to(x:String){vm.mo=if(x.isEmpty())"make" else "make:$x"}
    fun idx(k:String,n:Int)=if(n==0)0 else (m.at[k]?:0).coerceIn(0,n-1)
    fun mover(k:String,n:Int):(Int)->Unit={v->if(n>1)m.at[k]=((m.at[k]?:0).coerceIn(0,n-1)+v+n)%n}
    val steps=buildList{add(Glance("어디서",if(step=="school"||step=="paper")"학교 족보" else "쌤 책방"){to("")})
        if(step=="school"||step=="paper"){add(Glance("학교",m.school?.school.orEmpty()){to("school")});if(step=="paper")add(Glance("시험지",""){})}
        else if(step.isNotEmpty()){add(Glance("학년",d.levels.find{it.first==m.level}?.second.orEmpty()){to("level")});if(step!="level"){add(Glance("과정",d.course[m.course]?.short.orEmpty()){if(m.level.isEmpty())to("level") else to("course")});if(step!="course"){add(Glance("상태",d.mood[m.mood]?.nick.orEmpty()){if(m.course.isEmpty())to("level") else to("mood")});if(step!="mood")add(Glance("책",""){})}}}}
    when(step){
        "level"->{
            val rows=d.shownLevels;val mine=vm.standing(d).level;LaunchedEffect(rows.size){if("level" !in m.at&&rows.isNotEmpty())m.at["level"]=rows.indexOfFirst{it.first==mine}.coerceAtLeast(0)}
            val i=idx("level",rows.size);val now=rows.getOrNull(i);val mv=mover("level",rows.size)
            fun go(k:String){m.level=k;m.found=emptyList();m.words="";m.at.remove("course");to("course")}
            ScenePage(vm,"level${now?.let{listOf("e","m","h","x").indexOf(it.first)}?.coerceAtLeast(0)?:2}","몇 학년이야?","make-level",crumb("책방"),{to("")},close,"고1이야",move=mv,steps=steps,items=rows.mapIndexed{k,(c,t)->Item(t,d.shownCourses(c).take(5).joinToString(", "){it.short},"glance-$c",k==i){m.at["level"]=k}}){
                if(now==null)Nothing0(vm,s) else{Turner(rows.size,i,now.second,d.shownCourses(now.first).let{l->l.take(4).joinToString(", "){it.short}+(if(l.size>4)" …" else "")},mv);Up("이걸로","step-go"){go(now.first)}}}}
        "course"->{
            val rows=d.shownCourses(m.level);val mine=vm.standing(d).code;LaunchedEffect(m.level){if("course" !in m.at)m.at["course"]=rows.indexOfFirst{it.code==mine}.coerceAtLeast(0)}
            val i=idx("course",rows.size);val c=rows.getOrNull(i);val mv=mover("course",rows.size)
            ScenePage(vm,"course${i%3}","어떤 과정이야?","make-course",crumb("책방",d.levels.find{it.first==m.level}?.second.orEmpty()),{to("level")},close,"고1 2학기",move=mv,steps=steps,items=rows.mapIndexed{k,x->Item(x.name,x.nick,"glance-${x.code}",k==i){m.at["course"]=k}}){
                if(c==null)Nothing0(vm,s) else{Turner(rows.size,i,c.short.let{if(it.length<4&&it.contains('-'))c.name else it},c.nick,mv);Up("이걸로","step-go"){m.course=c.code;s.stand(c.code);m.found=emptyList();m.words="";m.at.remove("mood");to("mood")}}}}
        "mood"->{
            val here=Pick(course=m.course);val rows=remember(d,m.course){d.moods.map{it to d.list(here.copy(mood=it.code)).size}.filter{it.second>0}.sortedByDescending{it.second}}
            val i=idx("mood",rows.size);val r=rows.getOrNull(i);val mv=mover("mood",rows.size)
            ScenePage(vm,"mood${moodPic(r?.first?.code.orEmpty())}","지금 어때?","make-mood",crumb("책방",d.course[m.course]?.short.orEmpty()),{to("course")},close,"시험이 얼마 안 남았어",say={t->val hit=moodIn(t)?.let{k->rows.indexOfFirst{it.first.code==k}}?:-1;if(hit>=0)m.at["mood"]=hit else vm.sayPick(t)},move=mv,steps=steps,items=rows.mapIndexed{k,(x,n)->Item(x.nick,"${x.name} ${n}권","mood-${x.code}",k==i){m.at["mood"]=k}}){
                if(r==null)Nothing0(vm,s) else{Turner(rows.size,i,r.first.nick,"${r.first.name} 책 ${r.second}권",mv);Up("이걸로","step-go"){m.mood=r.first.code;m.found=emptyList();m.words="";m.at.remove("book");to("book")}}}}
        "book"->BookStep(vm,d,s,steps,close){to(if(m.words.isNotEmpty())"" else "mood")}
        "school"->SchoolStep(vm,steps,close){to("")}
        "paper"->PaperStep(vm,steps,close){to("school")}
        "shelf"->ShelfStep(vm,close){to("")}
        else->WhereStep(vm,close)
    }
}
private fun moodPic(k:String)=when(k){"type"->0;"concept","book"->1;"top","deep","lit"->2;"school","past","mock"->3;else->4}
internal fun moodIn(t:String)=when{Regex("시험|내신|중간|기말|D-").containsMatchIn(t)->"school";Regex("처음|개념|기억|까먹|몰라").containsMatchIn(t)->"concept";Regex("틀려|틀린|유형|알았는데").containsMatchIn(t)->"type";Regex("어려운|쉬워|심화|지루").containsMatchIn(t)->"top";Regex("계산|연산|느려").containsMatchIn(t)->"calc";Regex("수능|기출").containsMatchIn(t)->"past";Regex("모의").containsMatchIn(t)->"mock";else->null}
/** 책방이 비었거나 불러오지 못했을 때 */
@Composable private fun Nothing0(vm:TutorModel,s:Store){
    Wh(if(s.busy)"책방을 불러오는 중이에요." else if(s.offline)"책방을 불러오지 못했어요. 인터넷 연결을 확인해 주세요." else "아직 파일이 올라온 책이 없어요.",18,Modifier.padding(horizontal=36.dp).testTag("make-empty"),bold=true)
    if(!s.busy)Up("다시 불러오기","make-again"){s.refresh(true)}
    MoLink("내 서재에서 고르기",size=16){vm.mo="make:shelf"}
}
@Composable private fun WhereStep(vm:TutorModel,close:()->Unit){
    val near by produceState<List<Near>?>(null,Belong.now.key,Cloud.signedIn){value=TownCloud.near(Belong.now.key)}
    val m=Making;val i=(m.at["where"]?:0).coerceIn(0,3)
    fun code(){if(Cloud.signedIn)vm.codeSheet=true else vm.loginSheet=true}
    val rows=listOf(listOf("쌤 책방","문제집이 모여 있어요","from-books","shop"),listOf("학교 족보","중간고사, 기말고사 시험지","from-school","exam"),listOf("내 서재",if(vm.reader.books.isEmpty())"받아 둔 교재가 아직 없어요" else "받아 둔 교재 ${vm.reader.books.size}권","from-shelf","book0"),listOf("친구 코드","친구의 마을에 함께 살아요","from-code","intro"))
    fun go(k:Int){when(k){0->{m.fresh();vm.mo="make:level"};1->{m.school=null;vm.mo="make:school"};2->{vm.mo="make:shelf"};else->code()}}
    val mv={v:Int->m.at["where"]=(i+v+4)%4};val r=rows[i]
    ScenePage(vm,r[3],"어디서 고를까?","make","",close,close,"고1 쎈 찾아 줘",move=mv,items=rows.mapIndexed{k,x->Item(x[0],x[1],"glance-$k",k==i){go(k)}}+Item("추천 수업에서 고르기","쌤이 골라 둔 수업","from-lessons"){vm.mo="";vm.page("new-village")}+Item("책방 전체 보기","검색하고 목록으로 보기","all-books"){vm.page("books")}+Item("족보 전체 보기","학교를 찾아 목록으로 보기","all-exams"){vm.page("school")}+
        near.orEmpty().map{n->Item(n.name,"우리 반 마을, ${n.n}명"+if(n.full)", 가득 참" else ""){if(!n.full)code()}}){
        Turner(4,i,r[0],r[1],mv,dots=false)
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),horizontalArrangement=Arrangement.SpaceEvenly){rows.forEachIndexed{k,x->Column(Modifier.heightIn(min=48.dp).clickable{if(k==i)go(k) else m.at["where"]=k}.testTag(x[2]).semantics{selected=k==i}.padding(horizontal=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Wh(x[0],16,bold=k==i);Box(Modifier.padding(top=3.dp).width(26.dp).height(2.dp).background(if(k==i)Color.White else Color.Transparent))}}}
        Up("들어가기","step-go"){go(i)}
    }
}
/** 그림 앞에 세워 둔 책 표지 */
@Composable private fun BoxWithConstraintsScope.Standing(w:Dp=138.dp,h:Dp=194.dp,go:()->Unit={},cover:@Composable ()->Unit)=Box(Modifier.align(Alignment.TopCenter).padding(top=(maxHeight*.56f-h).coerceAtLeast(120.dp)).size(w,h).shadow(22.dp,RoundedCornerShape(6.dp),spotColor=Color.Black,ambientColor=Color.Black).clip(RoundedCornerShape(6.dp)).clickable(onClick=go)){cover()}
@Composable private fun BookStep(vm:TutorModel,d:StoreData,s:Store,steps:List<Glance>,close:()->Unit,back:()->Unit){
    val m=Making;val rows=remember(d,m.course,m.mood,m.found){m.found.ifEmpty{d.list(Pick(course=m.course,mood=m.mood))}.take(120)}
    val i=(m.at["book"]?:0).coerceIn(0,(rows.size-1).coerceAtLeast(0));val b=rows.getOrNull(i);val mv={v:Int->if(rows.size>1)m.at["book"]=(i+v+rows.size)%rows.size}
    var choose by remember{mutableStateOf(false)}
    val ready=b?.let{d.items[it.id].orEmpty().filter{x->x.get}}.orEmpty();val pdf=b?.let{vm.pdfOf(it)};val getting=s.getting?.takeIf{g->ready.any{it.doc==g.first}}
    fun take(x:StoreItem){vm.makeFrom(b!!,x){vm.pickedBook(it)}}
    if(choose&&b!=null)Sheet("어떤 자료로 할까요?",{choose=false}){ready.forEach{x->SheetRow(x.title+"  "+x.part,Modifier.testTag("doc-${x.doc}")){choose=false;take(x)}}}
    ScenePage(vm,"book${i%3}","어떤 책으로 할까?","make-book",if(m.words.isNotEmpty())"‘${m.words}’" else crumb("책방",d.course[m.course]?.short.orEmpty(),d.mood[m.mood]?.name.orEmpty()),back,close,"블랙라벨 있어?",move=mv,steps=steps,items=rows.mapIndexed{k,x->Item(x.title,crumb(d.course[x.course]?.short.orEmpty(),d.mood[x.mood]?.name.orEmpty()),"glance-b${x.id}",k==i){m.at["book"]=k}},
        stage={if(b!=null)Standing(go={vm.page("store-book:${b.id}")}){StoreCover(d,b,Modifier.fillMaxSize(),14)}}){
        if(b==null)Nothing0(vm,s) else{
        Turner(rows.size,i,b.title,crumb(d.course[b.course]?.short.orEmpty(),d.mood[b.mood]?.nick.orEmpty()),mv)
        Up(if(getting!=null)"받는 중 ${getting.second}%" else if(ready.isEmpty()&&pdf==null)"준비 중인 책이에요" else "이 책으로","step-go",getting==null&&(ready.isNotEmpty()||pdf!=null)){when{ready.size>1->choose=true;ready.size==1->take(ready[0]);pdf!=null->vm.pickedBook(pdf)}}
        Row(horizontalArrangement=Arrangement.spacedBy(18.dp)){MoLink("자세히 보기",Modifier.testTag("book-more"),size=15){vm.page("store-book:${b.id}")};MoLink(if(b.key in s.likes)"찜 취소" else "찜하기",Modifier.testTag("book-like"),size=15){s.like(b)}}
        }
    }
}
@Composable private fun ShelfStep(vm:TutorModel,close:()->Unit,back:()->Unit){
    val rows=vm.reader.books;val m=Making;val i=(m.at["shelf"]?:0).coerceIn(0,(rows.size-1).coerceAtLeast(0));val b=rows.getOrNull(i);val mv={v:Int->if(rows.size>1)m.at["shelf"]=(i+v+rows.size)%rows.size}
    fun had(x:MyBook)=vm.book.classes.any{it.bookId==x.id}
    ScenePage(vm,"book${i%3}","어떤 책으로 할까?","make-shelf",crumb("내 서재"),back,close,"책 이름을 말해 보세요",say={t->val k=rows.indexOfFirst{StoreData.flat(t) in StoreData.flat(it.title)};if(k>=0)m.at["shelf"]=k else vm.sayPick(t)},move=mv,items=rows.mapIndexed{k,x->Item(x.title,if(had(x))"마을 있음" else if(x.from=="exam")"족보" else "${x.pages}쪽","shelf-pick",k==i){m.at["shelf"]=k}}){
        if(b==null){Wh("받아 둔 교재가 아직 없어요.",18,bold=true);Up("책방에서 고르기","step-go"){m.fresh();vm.mo="make:level"}}
        else{Turner(rows.size,i,b.title,if(had(b))"이미 마을이 있어요" else if(b.from=="exam")"족보" else "${b.pages}쪽",mv);Up(if(had(b))"그 마을로 가기" else "이 책으로","step-go"){vm.pickedBook(b)}}
        MoLink("내 서재 열기",size=15){vm.mo="";vm.openLearning("library")}
    }
}
@Composable private fun SchoolStep(vm:TutorModel,steps:List<Glance>,close:()->Unit,back:()->Unit){
    val x=vm.explore.exams;val m=Making;var mine by remember{mutableStateOf<ExamSchool?>(null)}
    LaunchedEffect(vm.profile?.school){if(x.query.isEmpty())mine=x.mine(vm.profile)}
    LaunchedEffect(x.query){x.level="";x.region="";x.find()}
    val rows=(listOfNotNull(mine)+x.schools.orEmpty()).distinctBy{it.school+it.region+it.level}
    val i=(m.at["school"]?:0).coerceIn(0,(rows.size-1).coerceAtLeast(0));val p=rows.getOrNull(i);val mv={v:Int->if(rows.size>1)m.at["school"]=(i+v+rows.size)%rows.size}
    ScenePage(vm,"exam","어느 학교야?","make-school",crumb("족보",x.query),back,close,"학교 이름을 말해 보세요",say={t->x.query=t.replace(Regex("족보|기출|시험지|보여|찾아|줘|주세요|우리 학교는?|이야|예요|이에요|[?!.]"),"").trim();m.at.remove("school")},move=mv,steps=steps,items=rows.mapIndexed{k,s->Item(s.school,crumb(s.region,"시험지 ${s.n}개"),"glance-s$k",k==i){m.at["school"]=k}}){
        if(p==null){Wh(when{x.problem.isNotEmpty()->x.problem;x.schools==null->"족보를 불러오는 중이에요.";x.total==0||x.query.isEmpty()->"아직 올라온 시험지가 없어요.";else->"그 학교의 시험지가 아직 없어요."},18,Modifier.padding(horizontal=30.dp).testTag("school-empty"),bold=true);MoLink("족보 전체 보기",size=16){vm.page("school")}}
        else{Turner(rows.size,i,p.school,crumb(p.region,"시험지 ${"%,d".format(p.n)}개"),mv);Up("들어가기","step-go"){m.school=p.copy(n=0);m.term="";m.at.remove("paper");vm.mo="make:paper"}}
    }
}
@Composable private fun PaperStep(vm:TutorModel,steps:List<Glance>,close:()->Unit,back:()->Unit){
    val x=vm.explore.exams;val m=Making;val s=m.school;if(s==null){LaunchedEffect(Unit){vm.mo="make:school"};return}
    LaunchedEffect(s){x.load(s)}
    val grade=vm.profile?.takeIf{schoolKey(it.school)==schoolKey(s.school)}?.grade?.toString()
    val all=x.papers[s];val rows=remember(all,m.term){all.orEmpty().filter{p->m.term.isEmpty()||m.term.split(' ').filter{it.isNotEmpty()}.all{w->w.removeSuffix("학년") in listOf(p.grade,p.subject,p.time,p.title,p.kind).joinToString(" ")}}.sortedByDescending{it.grade==grade}}
    val i=(m.at["paper"]?:0).coerceIn(0,(rows.size-1).coerceAtLeast(0));val p=rows.getOrNull(i);val mv={v:Int->if(rows.size>1)m.at["paper"]=(i+v+rows.size)%rows.size}
    val have=p?.let{vm.examBook(it.no)};val now=x.getting?.takeIf{it.first==p?.no}
    ScenePage(vm,"exam","어떤 시험지야?","make-paper",crumb("족보",s.school),back,close,"2학년 수학 중간고사",say={t->m.term=t.replace(Regex("보여|찾아|줘|주세요|[?!.]"),"").trim();m.at.remove("paper")},move=mv,steps=steps,items=rows.mapIndexed{k,q->Item(q.time,q.about.replace(" · ",", "),"glance-p$k",k==i){m.at["paper"]=k}},
        stage={if(p!=null)Standing(go={vm.page("exam:"+p.no)}){ExamCover(p.no,138.dp,194.dp)}}){
        if(p==null){Wh(when{x.problem.isNotEmpty()->x.problem;all==null->"시험지를 불러오는 중이에요.";m.term.isNotEmpty()->"‘${m.term}’ 시험지는 없어요.";else->"아직 올라온 시험지가 없어요."},18,Modifier.padding(horizontal=30.dp),bold=true);if(m.term.isNotEmpty())Up("모두 보기","step-go"){m.term=""}}
        else{Turner(rows.size,i,p.time,p.about.replace(" · ",", "),mv);Up(if(now!=null)"받는 중 ${now.second}%" else "이 시험지로","step-go",x.getting==null){if(have!=null)vm.pickedBook(have) else{x.problem="";vm.keepExam(p){row->if(vm.mo=="make:paper")vm.pickedBook(row)}}};if(x.problem.isNotEmpty())Wh(x.problem,15)}
    }
}

// ---- 쌤 고르기와 쌤 소개
/** 그림의 (x, y) 자리에 캐릭터를 세운다. 그림은 위를 맞추어 화면을 채운다 */
@Composable private fun BoxWithConstraintsScope.Figure(k:Int,x:Float,y:Float,tall:Float){
    val s=max(maxWidth.value/826f,maxHeight.value/1772f);val h=1772f*s*tall;val cx=maxWidth.value/2+(x-.5f)*826f*s;val cy=1772f*s*y
    // 폰에서 움직임을 꺼 두었으면 숨 쉬는 움직임도 없다
    val ctx=LocalContext.current;val calm=remember{android.provider.Settings.Global.getFloat(ctx.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f}
    val b=if(calm)0f else rememberInfiniteTransition(label="breath").animateFloat(0f,1f,infiniteRepeatable(tween(1900,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="b").value
    Canvas(Modifier.offset((cx-h*.34f).dp,(cy-h*.055f).dp).size((h*.68f).dp,(h*.13f).dp)){drawOval(Brush.radialGradient(listOf(Color(0x8C000000),Color.Transparent)))}
    AnimatedContent(k,Modifier.offset((cx-h*.5f).dp,(cy-h).dp).size(h.dp,h.dp),transitionSpec={(slideInHorizontally{it/2}+fadeIn()) togetherWith (slideOutHorizontally{-it/2}+fadeOut())},label="who"){WhoPic(it,Modifier.fillMaxSize().graphicsLayer{transformOrigin=TransformOrigin(.5f,1f);scaleY=1f+b*.014f;scaleX=1f-b*.006f;rotationZ=(b-.5f)*1.1f})}
}
private fun coachIn(t:String,l:List<Coach>)=when{Regex("다정|친절|천천히|개념|쉽").containsMatchIn(t)->"concept";Regex("빠|시험|급|단기").containsMatchIn(t)->"exam";Regex("혼자|많이|문제").containsMatchIn(t)->"solve";Regex("처음|선행|미리|그림|예습").containsMatchIn(t)->"ahead";Regex("말|회화|소리").containsMatchIn(t)->"talk";Regex("단어|어휘|낱말").containsMatchIn(t)->"word";else->null}?.let{id->l.indexOfFirst{it.id==id}}?.takeIf{it>=0}
@Composable internal fun CoachPick(vm:TutorModel,book:String,close:()->Unit){
    val b=vm.reader.books.find{it.id==book};if(b==null){LaunchedEffect(Unit){close()};return}
    var subject by androidx.compose.runtime.saveable.rememberSaveable(book){mutableStateOf(vm.guessSubject(b.title))}
    var pick by androidx.compose.runtime.saveable.rememberSaveable(book){mutableStateOf(if(b.from=="exam")"exam" else "concept")}
    val list=coachesFor(subject);val i=list.indexOfFirst{it.id==pick}.coerceAtLeast(0);val c=list[i];val w=whoOf(c);val mv={v:Int->pick=list[(i+v+list.size)%list.size].id}
    ScenePage(vm,"stage","누구랑 할까?","coach",shortName(b.title),close,close,"다정한 쌤이 좋아",say={t->val s=subjectList.find{it in t};if(s!=null)subject=s else{val k=coachIn(t,list);if(k!=null)pick=list[k].id else vm.sayPick(t)}},move=mv,
        items=list.map{x->Item("${whoOf(x).name}, ${x.name}",x.line,"glance-c${x.id}",x==c){pick=x.id}}+subjectList.filter{it!=subject}.map{x->Item("과목을 ${x}으로","지금은 $subject"){subject=x}},lift=.055f,stage={Figure(faceOf(c),.5f,.592f,if(faceOf(c)==2).33f else .285f)}){
        Turner(list.size,i,w.name,c.line,mv,dots=false){Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=9.dp),horizontalArrangement=Arrangement.SpaceEvenly){Rate("빠르기",w.fast);Rate("꼼꼼함",w.close);Rate("다정함",w.warm)}}
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),horizontalArrangement=Arrangement.SpaceEvenly){list.forEach{x->Box(Modifier.size(48.dp).clip(CircleShape).clickable{pick=x.id}.testTag("coach-${x.id}").semantics{contentDescription=x.name;selected=x==c},contentAlignment=Alignment.Center){Box(Modifier.size(42.dp).clip(CircleShape).background(if(x==c)Color(0x66FFFFFF) else Color(0x26FFFFFF)).then(if(x==c)Modifier.border(1.6.dp,Color.White,CircleShape) else Modifier).padding(5.dp)){WhoPic(faceOf(x),Modifier.fillMaxSize())}}}}
        Up("이 쌤 만나기","coach-go"){vm.makeSubject=subject;vm.mo="meet:${b.id}|${c.id}"}
    }
}
@Composable internal fun MeetPage(vm:TutorModel,book:String,coach:String,close:()->Unit){
    val b=vm.reader.books.find{it.id==book};val c=coaches.find{it.id==coach};if(b==null||c==null){LaunchedEffect(Unit){close()};return}
    val w=whoOf(c)
    ScenePage(vm,"intro","","meet",crumb("쌤",shortName(b.title)),{vm.mo="coach:$book"},close,"하루에 얼마나 해?",say={t->vm.notice="${w.name}${if(josa(w.name)=="이")"은" else "는"} 하루 ${vm.reader.dose(b,c)}문제를 해. ${c.line}."},stage={Figure(faceOf(c),.5f,.66f,if(faceOf(c)==2).34f else .29f)}){
        Wh(w.name,32,bold=true);Wh(w.say,18,Modifier.padding(horizontal=30.dp),bold=true)
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=14.dp),horizontalArrangement=Arrangement.SpaceEvenly){listOf("${vm.reader.dose(b,c)}문제" to "하루",c.name to "하는 일",(if(c.lead)"먼저 물어요" else "기다려요") to "수업 방식").forEach{(x,n)->Column(horizontalAlignment=Alignment.CenterHorizontally){Wh(x,17,bold=true);Wh(n,14)}}}
        Up("${w.name}${if(josa(w.name)=="이")"이랑" else "랑"} 시작하기","meet-go"){vm.mo="terms:$book|$coach"}
    }
}
private val payers=listOf("엄마","아빠","할머니","할아버지","선생님")
/** 만 원, 5천원, 7000원처럼 말한 금액 */
internal fun wonIn(t:String):Int?{val s=t.replace(",","").replace(" ","");Regex("(이|삼|사|오|육|칠|팔|구)(만|천)원?").find(s)?.let{return ("이삼사오육칠팔구".indexOf(it.groupValues[1])+2)*(if(it.groupValues[2]=="만")10000 else 1000)};Regex("(\\d*)만(?:(\\d)천)?원?").find(s)?.let{return ((it.groupValues[1].toIntOrNull()?:1)*10000+(it.groupValues[2].toIntOrNull()?:0)*1000).coerceIn(0,100_000)};Regex("(\\d*)천원?").find(s)?.let{return (it.groupValues[1].toIntOrNull()?:1).times(1000).coerceIn(0,100_000)};Regex("(\\d{3,6})원?").find(s)?.let{return (it.groupValues[1].toInt()/1000*1000).coerceIn(0,100_000)}
    return null}
/** 용돈. book이 마을 번호면 있는 마을에 새 미션을 건다 */
@Composable internal fun TermsPage(vm:TutorModel,book:String,coach:String,close:()->Unit){
    val b=vm.reader.books.find{it.id==book};val row=vm.book.classes.find{it.course.id==book};val old=row?.let{Quests.now(it.course.id)?.takeIf{q->q.state=="ask"}}
    if(b==null&&row==null){LaunchedEffect(Unit){close()};return}
    val c=coaches.find{it.id==coach}?:row?.guide?:coaches[0]
    var amount by androidx.compose.runtime.saveable.rememberSaveable{mutableIntStateOf(old?.amount?:Quests.rows.lastOrNull()?.amount?:5000)};var who by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(old?.who?:Quests.rows.lastOrNull()?.who?:"엄마")}
    val count=b?.let{vm.reader.dose(it,c)}?:row!!.plan.quantity.coerceAtLeast(1)
    @Composable fun Step(tag:String,plus:Boolean,go:()->Unit)=Ring(tag,if(plus)"천 원 올리기" else "천 원 내리기",go=go){val h=size.width*.18f;val w=2.dp.toPx();drawLine(Color.White,center-Offset(h,0f),center+Offset(h,0f),w,StrokeCap.Round);if(plus)drawLine(Color.White,center-Offset(0f,h),center+Offset(0f,h),w,StrokeCap.Round)}
    ScenePage(vm,"pay","용돈을 얼마로 할까?","terms",crumb("용돈미션"),{if(b!=null)vm.mo="meet:$book|${c.id}" else close()},close,"만 원으로 할래",say={t->val n=wonIn(t);val p=payers.find{it in t};if(n!=null)amount=n;if(p!=null)who=p;if(n==null&&p==null)vm.sayPick(t)}){
        Row(verticalAlignment=Alignment.CenterVertically){Step("less",false){amount=(amount-1000).coerceAtLeast(0)};Wh(if(amount==0)"용돈 없이" else won9(amount),34,Modifier.widthIn(min=176.dp).testTag("amount"),bold=true);Step("more",true){amount=(amount+1000).coerceAtMost(100_000)}}
        Wh("7일 동안 매일 ${count}문제씩 하면 받아요",17,Modifier.padding(top=2.dp));Wh("${b?.let{shortName(it.title)}?:Quests.shown(book)}, ${whoOf(c).name}",15,lines=1)
        if(amount>0)Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=12.dp),horizontalArrangement=Arrangement.Center){payers.forEach{p->Column(Modifier.heightIn(min=48.dp).clickable{who=p}.testTag("payer-$p").semantics{selected=p==who}.padding(horizontal=11.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Wh(p,17,bold=p==who);Box(Modifier.padding(top=3.dp).width(24.dp).height(2.dp).background(if(p==who)Color.White else Color.Transparent))}}}
        Wh("하루를 놓치면 첫날부터 다시 해요. 마을과 몬은 그대로 남아요.",14,Modifier.padding(horizontal=30.dp,vertical=4.dp))
        Up(if(vm.raising)"마을을 만들고 있어요…" else if(amount==0)"바로 시작하기" else "${who}에게 보내기","terms-go",!vm.raising){if(b!=null)vm.raise(b,vm.makeSubject.ifEmpty{vm.guessSubject(b.title)},c){id->vm.quest(id,c,count,amount,who)} else vm.quest(row!!.course.id,c,count,amount,who)}
    }
}
