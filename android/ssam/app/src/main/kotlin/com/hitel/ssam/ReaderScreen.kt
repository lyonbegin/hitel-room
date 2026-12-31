package com.hitel.ssam

// 쌤이 붙어 있는 PDF 리더: 책은 화면 전체, 말은 문장 옆 풍선, 입력창은 맨 아래
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.math.roundToInt

private val marker=Color(0xFFFFE58A)
private val voiceMark=Color(0xFFBDEBDD)
private val bubbleEdge=Color(0xFFBFD9D1)

private class PdfPages(file:File){
    private val fd=ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY)
    private val pdf=PdfRenderer(fd)
    private val gate=Mutex()
    private var shut=false
    val ratios:List<Float> =(0 until pdf.pageCount).map{n->pdf.openPage(n).use{it.height/it.width.toFloat()}}
    suspend fun draw(n:Int,width:Int):ImageBitmap?=withContext(Dispatchers.IO){gate.withLock{
        if(shut)null else pdf.openPage(n).use{p->
            val b=Bitmap.createBitmap(width,(width*p.height/p.width.toFloat()).roundToInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
            b.eraseColor(android.graphics.Color.WHITE)
            p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);b.asImageBitmap()
        }
    }}
    suspend fun close()=withContext(NonCancellable+Dispatchers.IO){gate.withLock{shut=true;pdf.close();fd.close()}}
}

@Composable private fun BookPage(r:Reader,pages:PdfPages,n:Int,width:Dp,zoom:Float){
    val b=r.book?:return
    val px=with(LocalDensity.current){(width.toPx()*zoom).roundToInt()}
    val crisp=px.coerceIn(1,2200)
    val image by produceState<ImageBitmap?>(null,n,crisp){value=pages.draw(n,crisp)}
    LaunchedEffect(b.id,n){r.phrasesOf(b,n)}
    val rows=r.phrasesNow(n)
    val focus=r.focus?.takeIf{it.page==n}
    val talked=r.placesOn(n)
    val kept=r.saved.filter{it.book==b.id&&it.page==n}.map{it.at}
    Box(Modifier.width(width*zoom).aspectRatio(1/pages.ratios[n]).background(Color.White).testTag("page$n")
        .pointerInput(rows,n){detectTapGestures{p->
            val x=p.x/size.width;val y=p.y/size.height
            // 손가락 크기를 생각해 위아래로 조금 넓게 잡는다
            val i=rows.indexOfFirst{it.boxes.any{(l,t,rr,bb)->x in l-.02f..rr+.02f&&y in t..bb}}.takeIf{it>=0}
                ?:rows.indexOfFirst{it.boxes.any{(l,t,rr,bb)->x in l-.03f..rr+.03f&&y in t-.012f..bb+.012f}}
            r.tap(if(i>=0)Spot(n,i) else null)
        }}
        .semantics{contentDescription="${n+1}쪽"}
        .drawWithCache{onDrawBehind{
            image?.let{drawImage(it,dstSize=IntSize(size.width.roundToInt(),size.height.roundToInt()))}
            fun area(q:List<Float>)=Offset(q[0]*size.width,q[1]*size.height) to Size((q[2]-q[0])*size.width,(q[3]-q[1])*size.height)
            focus?.let{rows.getOrNull(it.at)}?.boxes?.forEach{q->val (o,s)=area(q);drawRoundRect(if(r.playing)voiceMark else marker,o,s,CornerRadius(6f),blendMode=BlendMode.Multiply)}
            for(i in kept)rows.getOrNull(i)?.boxes?.forEach{q->val (o,s)=area(q);drawLine(blue,Offset(o.x,o.y+s.height),Offset(o.x+s.width,o.y+s.height),3f)}
            // 이야기를 나눈 문장 끝에 작은 풍선 표시를 남긴다
            for(i in talked)rows.getOrNull(i)?.boxes?.lastOrNull()?.let{q->
                val w=9.dp.toPx();val x=(q[2]*size.width+3.dp.toPx()).coerceAtMost(size.width-w-2);val y=q[1]*size.height
                drawRoundRect(green,Offset(x,y),Size(w,w*.76f),CornerRadius(w*.25f))
                drawPath(Path().apply{moveTo(x+w*.22f,y+w*.7f);lineTo(x+w*.22f,y+w*1.05f);lineTo(x+w*.55f,y+w*.7f);close()},green)
            }
        }}){
        if(image==null)CircularProgressIndicator(Modifier.align(Alignment.Center).size(26.dp),color=green,strokeWidth=2.dp)
        // 우리식으로 다시 쓴 곳에는 문장 끝에 주석 표시를 붙인다
        val wide=width*zoom;val high=wide*pages.ratios[n]
        // 문제 번호 앞에 앉아 기다리는 몬. 맞힌 문제에는 표시를 남긴다
        val vm=LocalReaderModel.current
        val day=vm.lessonNow()?.second
        LaunchedEffect(b.id,n){Sheets.of(vm,b,n,false)}
        val chances=remember(rows,day,Town.book,r.code,Sheets.now(b.id,n)){r.chances(vm,n)}
        chances.forEach{c->
            val q=rows.getOrNull(c.at)?.boxes?.firstOrNull()?:return@forEach
            if(c.done)Icon(Icons.Outlined.CheckCircle,"맞힌 문제",Modifier.offset((wide*q[0]-20.dp).coerceAtLeast(0.dp),high*q[1]-1.dp).size(18.dp),tint=green)
            else if(c.kind>=0)Box(Modifier.offset((wide*q[0]-40.dp).coerceAtLeast(0.dp),(high*q[1]-30.dp).coerceAtLeast(0.dp)).size(48.dp).clip(CircleShape).clickable{r.solve(c)}.testTag("mon${n}_${c.at}").semantics{contentDescription=monName(c.kind)+" 기다리는 문제"}){MonPic(c.kind,Modifier.fillMaxSize())}
        }
        Remake.made[b.id].orEmpty().filter{it.page==n&&!it.blank}.forEach{m->
            val q=rows.getOrNull(m.core)?.boxes?.firstOrNull()?:listOf(.8f,.01f,.86f,.03f)
            Box(Modifier.offset((wide*q[2]+4.dp).coerceIn(0.dp,wide-46.dp),(high*q[1]-6.dp).coerceAtLeast(2.dp)).clip(CircleShape).background(Color(0xFFFFF0C2)).border(1.dp,Color(0xFFE2B93B),CircleShape).clickable{r.showMade(m)}.testTag("note${m.page}_${m.at}").padding(horizontal=9.dp,vertical=4.dp)){Text("해설",fontSize=12.sp,lineHeight=16.sp,fontWeight=FontWeight.Bold,color=Color(0xFF7A5B10))}
        }
    }
}

@Composable internal fun Act(label:String,tag:String="",strong:Boolean=false,go:()->Unit){
    Box(Modifier.clip(CircleShape).background(if(strong)green else Color(0xFFEAF4F0)).clickable(onClick=go).then(if(tag.isEmpty())Modifier else Modifier.testTag(tag)).padding(horizontal=12.dp,vertical=8.dp)){
        Text(label,fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,color=if(strong)Color.White else green)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Balloons(vm:TutorModel,r:Reader,mic:(()->Unit)->Unit){
    val b=r.bubble?:return
    val live=b.kind==BubbleKind.Talk&&vm.busy
    val words=if(live)spoken(vm.session.partial).ifEmpty{"생각하고 있어요…"} else b.tutor
    var open by remember(b.kind,b.mine,r.focus){mutableStateOf(false)}
    var cut by remember(words){mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        if(b.mine.isNotBlank()||r.hearing)Box(Modifier.align(Alignment.End).widthIn(max=290.dp).background(green,RoundedCornerShape(16.dp,4.dp,16.dp,16.dp)).padding(horizontal=13.dp,vertical=9.dp).testTag("mine")){
            Text(b.mine.ifBlank{"…"},color=Color.White,fontSize=15.sp,lineHeight=21.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
        }
        val friend=b.who=="친구"
        val shape=if(friend)RoundedCornerShape(16.dp,4.dp,16.dp,16.dp) else RoundedCornerShape(4.dp,16.dp,16.dp,16.dp)
        Column(Modifier.align(if(friend)Alignment.End else Alignment.Start).widthIn(max=340.dp).background(if(friend)Color(0xFFFFF7E3) else Color.White,shape).border(1.dp,if(friend)Color(0xFFEBD9A4) else bubbleEdge,shape).padding(start=12.dp,end=6.dp,top=6.dp,bottom=10.dp).testTag("tutor")){
            Row(verticalAlignment=Alignment.CenterVertically){
                if(!friend)Buddy(when{r.hearing->7;live->2;r.playing->3;else->0},26)
                Spacer(Modifier.width(4.dp))
                r.met?.takeIf{b.kind==BubbleKind.Info}?.let{MonPic(it.kind,Modifier.size(54.dp).testTag("met"))}
                Text(b.who,fontSize=13.sp,fontWeight=FontWeight.Bold,color=if(friend)Color(0xFF7A5B10) else green)
                Spacer(Modifier.width(14.dp))
                if(!live&&!r.hearing&&!r.playing&&b.kind!=BubbleKind.Menu&&b.kind!=BubbleKind.Info)Icon(Icons.Outlined.VolumeUp,"다시 듣기",Modifier.size(32.dp).clip(CircleShape).clickable{r.repeat()}.padding(7.dp),tint=green)
                if(!live)Icon(Icons.Outlined.Close,"풍선 닫기",Modifier.size(32.dp).clip(CircleShape).clickable{r.dismiss()}.padding(8.dp),tint=gray)
            }
            if(b.words.isNotEmpty())Text(buildAnnotatedString{b.words.forEachIndexed{i,(w,ok)->
                if(i>0)append(" ")
                withStyle(if(ok)SpanStyle(color=ink) else SpanStyle(color=Color(0xFFB83424),fontWeight=FontWeight.Bold,textDecoration=androidx.compose.ui.text.style.TextDecoration.Underline)){append(w)}
            }},Modifier.padding(end=6.dp,bottom=5.dp),fontSize=16.sp,lineHeight=23.sp)
            Text(words,Modifier.padding(end=6.dp).then(if(open)Modifier.heightIn(max=210.dp).verticalScroll(rememberScrollState()) else Modifier),fontSize=15.sp,lineHeight=22.sp,color=ink,
                maxLines=if(open)Int.MAX_VALUE else 4,overflow=TextOverflow.Ellipsis,onTextLayout={if(!open)cut=it.hasVisualOverflow})
            if(!live&&!r.hearing){
                FlowRow(Modifier.padding(top=8.dp,end=6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    if(cut&&!open)Act("더 보기"){open=true}
                    if(b.kind==BubbleKind.Menu){
                        val s=r.focus
                        r.chanceAt(vm,s)?.takeIf{!it.done}?.let{c->Act("이 문제를 쌤과 풀기","solve",true){r.solve(c)}}
                        if(vm.window)Act("이 부분 물어보기","ask-here"){r.ask("이 부분을 모르겠어요.")}
                        if(s!=null&&r.book?.from!="exam")Act(if(Remake.of(r.book?.id.orEmpty(),s.page,RemakeText.around(r.phrasesNow(s.page).map{it.text},s.at).first)!=null)"우리식 해설 보기" else "우리식으로 풀기","remake-here",r.chanceAt(vm,s)==null){r.remakeHere()}
                        Act("무슨 뜻이에요?","meaning"){r.ask("이 문장은 무슨 뜻이에요?")}
                        Act("읽어 주기"){vm.withVoice{r.read(s)}}
                        Act("따라 말하기"){mic{r.practice()}}
                        Act("여기부터 듣기"){vm.withVoice{r.listen()}}
                        if(s!=null)Act(if(r.isSaved(s))"저장됨" else "표현 저장","save"){r.toggleSaved()}
                    }
                    if(b.kind==BubbleKind.Practice)Act("다시 말하기",strong=true){mic{r.practice()}}
                    if(b.kind==BubbleKind.Talk){
                        if("AI 설정" in vm.session.issue)Act("AI 설정"){vm.keySheet=true}
                        if(vm.session.issue.isNotEmpty()&&b.mine.isNotBlank())Act("다시 시도",strong=true){r.ask(b.mine)}
                        else Act("대답하기","answer",true){mic{r.talk()}}
                        r.chanceAt(vm,r.focus)?.takeIf{!it.done&&vm.session.issue.isEmpty()}?.let{c->Act("문제 풀기","solve",true){r.solve(c)}}
                        if(NO_POWER in vm.session.issue)Act("배터리 채우기"){Village.heartSheet=true}
                        b.jump?.takeIf{it.page>0}?.let{c->Act("${c.page}쪽 보기","jump"){vm.openBook(c)}}
                    }
                    if(!r.playing&&!r.preparing&&r.canResume)Act(if(r.mode=="listen")"이어 듣기" else "이어 읽기","resume"){vm.withVoice{r.carryOn()}}
                }
            }
        }
    }
}

private val LocalReaderModel=compositionLocalOf<TutorModel>{error("리더 밖")}
@Composable fun ReaderScreen(vm:TutorModel)=CompositionLocalProvider(LocalReaderModel provides vm){ReaderBody(vm)}
@Composable private fun ReaderBody(vm:TutorModel){
    val r=vm.reader
    val b=r.book?:return
    val ctx=LocalContext.current
    val density=LocalDensity.current
    val keyboard=LocalSoftwareKeyboardController.current
    val focusManager=LocalFocusManager.current
    DisposableEffect(Unit){
        val v=BookVoice(ctx);r.voice=v
        onDispose{r.pause();v.release();if(r.voice===v)r.voice=null}
    }
    LaunchedEffect(Unit){vm.welcomeVoice()}
    LaunchedEffect(Speech.problem){if(Speech.problem.isNotEmpty())vm.notice=Speech.problem}
    var pending by remember{mutableStateOf<(()->Unit)?>(null)}
    val permit=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->
        val go=pending;pending=null
        if(ok)go?.invoke() else vm.notice="마이크 권한이 필요해요."
    }
    fun mic(go:()->Unit){
        keyboard?.hide()
        vm.withVoice{if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)go() else{pending=go;permit.launch(Manifest.permission.RECORD_AUDIO)}}
    }
    val pages by produceState<PdfPages?>(null,b.id){
        val p=try{withContext(Dispatchers.IO){PdfPages(r.file(b.id))}}catch(e:CancellationException){throw e}catch(_:Exception){vm.notice="책을 열지 못했어요.";null}
        value=p
        try{awaitCancellation()}finally{value=null;p?.close()}
    }
    val list=rememberLazyListState(r.page)
    var zoom by remember{mutableFloatStateOf(1f)}
    val side=rememberScrollState()
    var contents by remember{mutableStateOf(false)}
    if(contents)TocSheet(r){contents=false}
    var view by remember{mutableStateOf(IntSize.Zero)}
    Column(Modifier.fillMaxSize().background(Color(0xFFE9ECEB)).testTag("reader")){
        Row(Modifier.fillMaxWidth().height(barHeight).background(Color.White).padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically){
            if(vm.window)IconButton({vm.leaveBook()},Modifier.testTag("book-close")){Icon(Icons.Outlined.Close,"교재 닫기")} else BackButton{vm.leaveBook()}
            Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable{contents=true}.semantics{contentDescription="목차와 쪽 이동"}){
                Text(b.title,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("${r.page+1} / ${b.pages}쪽 · 목차",Modifier.testTag("place"),fontSize=12.sp,lineHeight=16.sp,color=gray)
            }
            IconButton({r.pausePlay();vm.voiceSetup=true}){Icon(Icons.Outlined.RecordVoiceOver,"음성 설정")}
            if(!vm.window)IconButton({vm.openChat()}){Icon(Icons.Outlined.ChatBubbleOutline,"쌤과 대화")}
        }
        if(!vm.window)LessonBand(vm,r)
        // 족보는 풀기만 한다. 새 책을 만들지 않는다
        if(r.book?.from!="exam"&&(!vm.window||r.view=="made"))ViewSwitch(vm,r)
        HorizontalDivider(color=Color(0xFFE3E4E6))
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds().onSizeChanged{view=it}
            .pointerInput(Unit){awaitEachGesture{
                awaitFirstDown(false,PointerEventPass.Initial)
                do{
                    val e=awaitPointerEvent(PointerEventPass.Initial)
                    if(e.changes.count{it.pressed}>1){zoom=(zoom*e.calculateZoom()).coerceIn(1f,3f);e.changes.forEach{it.consume()}}
                }while(e.changes.any{it.pressed})
            }}){
            val wide=maxWidth
            val doc=pages
            if(r.view=="made"){MadeBook(vm,r);Box(Modifier.align(Alignment.BottomCenter).padding(bottom=8.dp)){Balloons(vm,r,::mic)}}
            else if(doc==null)CircularProgressIndicator(Modifier.align(Alignment.Center),color=green)
            else{
                LaunchedEffect(doc,r.scrollTo){
                    val s=r.scrollTo?:return@LaunchedEffect
                    snapshotFlow{view.height}.first{it>0}
                    val top=r.phrasesNow(s.page).getOrNull(s.at)?.boxes?.firstOrNull()?.get(1)?:0f
                    val high=with(density){wide.toPx()}*zoom*doc.ratios[s.page]
                    val shown=list.layoutInfo.visibleItemsInfo.find{it.index==s.page}
                    // 문장은 화면 위쪽에 두고 아래에 풍선 자리를 남긴다
                    val now=shown?.let{it.offset+top*it.size}
                    if(s.at<0||now==null||now<view.height*.05f||now>view.height*.42f)
                        list.animateScrollToItem(s.page,if(s.at<0)0 else (top*high-view.height*.2f).roundToInt().coerceAtLeast(0))
                    r.scrollTo=null
                }
                LaunchedEffect(doc){snapshotFlow{
                    val info=list.layoutInfo
                    // 자동으로 옮기는 동안은 세지 않고, 다 옮긴 뒤의 쪽을 알린다
                    if(r.scrollTo!=null)null else info.visibleItemsInfo.lastOrNull{it.offset<=view.height*.4f}?.index
                }.collect{if(it!=null)r.visible(it)}}
                Box(Modifier.fillMaxSize().horizontalScroll(side,enabled=zoom>1f)){
                    LazyColumn(Modifier.width(wide*zoom).fillMaxHeight().testTag("pages"),state=list,verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=280.dp)){
                        items(b.pages,key={it}){n->BookPage(r,doc,n,wide,zoom)}
                    }
                }
                // 풍선은 고른 문장 바로 아래, 자리가 없으면 위에 놓는다
                Box(Modifier.layout{m,c->
                    val p=m.measure(Constraints(minWidth=c.maxWidth,maxWidth=c.maxWidth,maxHeight=c.maxHeight))
                    layout(p.width,c.maxHeight){
                        val gap=8.dp.roundToPx()
                        val f=r.focus
                        val item=f?.let{q->list.layoutInfo.visibleItemsInfo.find{it.index==q.page}}
                        val boxes=r.phrase(f)?.boxes
                        val floor=(c.maxHeight-p.height-gap).coerceAtLeast(0)
                        if(f==null||boxes.isNullOrEmpty())p.place(0,floor)
                        else if(item!=null){
                            val low=item.offset+(boxes.maxOf{it[3]}*item.size).roundToInt()+gap
                            val high=item.offset+(boxes.minOf{it[1]}*item.size).roundToInt()-gap-p.height
                            if(low<c.maxHeight&&high+p.height>-p.height)p.place(0,if(low<=floor)low else if(high>=0)high else floor)
                        }
                    }
                }){Balloons(vm,r,::mic)}
            }
        }
        if(vm.notice.isNotEmpty())Text(vm.notice,Modifier.fillMaxWidth().background(Color.White).clickable{vm.notice=""}.padding(horizontal=16.dp,vertical=6.dp),color=gray,fontSize=13.sp)
        // 수업 위에 덮인 교재에는 입력창이 없다. 아래에 보이는 대화 입력창 하나만 쓴다
        if(!vm.window||r.playing||r.preparing)HorizontalDivider(color=Color(0xFFE3E4E6))
        if(!vm.window||r.playing||r.preparing)Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal=10.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                if(r.playing||r.preparing){
                    Act("멈춤","pause",true){r.toggle()}
                    Act("‹ 이전"){r.skip(-1)};Act("다음 ›"){r.skip(1)}
                    Text(if(r.mode=="listen")(if(r.preparing)"준비 중" else "듣는 중") else "읽는 중",fontSize=13.sp,color=gray,modifier=Modifier.padding(start=4.dp))
                }else if(r.view=="made"){
                    val m=r.madeNow?.let{x->Remake.of(b.id,x.page,x.at)}?:Remake.made[b.id]?.firstOrNull{!it.blank}
                    if(m!=null)Act(if(r.mode=="made")"이어 읽기" else "새 책 읽어 주기","read-made"){vm.withVoice{if(r.mode=="made")r.carryOn() else r.readMade(m)}}
                    else Text(if(Remake.waiting(b.id).isEmpty())"새 책이 아직 없어요. 위에서 만들어 보세요." else "첫 쪽이 완성되면 읽어 드릴게요.",fontSize=13.sp,color=gray)
                }else{
                    Act("책 읽어 주기","read"){vm.withVoice{r.read(r.focus)}}
                    Act("팟캐스트로 듣기","listen"){vm.withVoice{r.listen()}}
                    if(r.waitingText(r.page))Text("글자를 찾는 중…",fontSize=12.sp,color=gray)
                    else if(!Speech.settled)Text("음성 설정 ›",Modifier.clickable{vm.voiceSetup=true}.padding(8.dp),fontSize=12.sp,color=green)
                }
            }
            if(!vm.window)Row(Modifier.fillMaxWidth().border(1.dp,Color(0xFFBDBDBD),RoundedCornerShape(24.dp)).padding(start=16.dp,end=5.dp,top=5.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically){
                val draft=vm.session.draft
                var value by remember{mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(draft))}
                LaunchedEffect(draft){if(draft!=value.text)value=androidx.compose.ui.text.input.TextFieldValue(draft,TextRange(draft.length))}
                fun go(){val t=value.text;if(t.isNotBlank()&&!vm.busy){keyboard?.hide();focusManager.clearFocus();r.ask(t)}}
                // 보내는 동안 엔진이 보관하는 초안은 이미 풍선에 보이므로 입력창에는 다시 적지 않는다
                BasicTextField(if(vm.busy)androidx.compose.ui.text.input.TextFieldValue("") else value,{value=it;vm.edit(it.text)},Modifier.weight(1f).testTag("ask"),readOnly=vm.busy,maxLines=3,textStyle=TextStyle(fontSize=16.sp,lineHeight=23.sp,color=ink),
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),keyboardActions=KeyboardActions(onSend={go()}),
                    decorationBox={inner->if(value.text.isEmpty()||vm.busy)Text(when{vm.busy->"쌤이 생각하고 있어요";r.playing->"듣다가 물어보세요…";r.focus!=null->"이 부분에 대해 물어보세요…";else->"쌤에게 물어보세요…"},fontSize=16.sp,color=gray,maxLines=1);inner()})
                IconButton({mic{r.talk()}},Modifier.size(44.dp).testTag("mic"),enabled=!vm.busy){Icon(if(r.hearing)Icons.Outlined.Stop else Icons.Outlined.MicNone,if(r.hearing)"말하기 끝" else "말로 물어보기",tint=green)}
                val ready=value.text.isNotBlank()
                IconButton({if(vm.busy)vm.stop() else go()},Modifier.size(44.dp).background(if(vm.busy||ready)green else Color(0xFFD6DAD9),CircleShape).testTag("ask-send"),enabled=vm.busy||ready){
                    Icon(if(vm.busy)Icons.Outlined.Stop else Icons.Outlined.ArrowUpward,if(vm.busy)"중지" else "보내기",tint=Color.White)
                }
            }
        }
    }
}

// ---- 1:1 쌤 대화 안의 교재 카드와 책 고르기
@Composable fun rememberBookPicker(vm:TutorModel,done:(MyBook)->Unit={}):()->Unit{
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)vm.reader.import(uri,done=done)}
    return {runCatching{pick.launch(arrayOf("application/pdf","application/epub+zip","application/octet-stream"))}.onFailure{vm.notice="파일 선택 화면을 열 수 없어요."}}
}
@Composable fun BookCardView(vm:TutorModel,c:BookCard){
    val pick=rememberBookPicker(vm){vm.openBook(BookCard(it.id,1))}
    val shape=RoundedCornerShape(14.dp)
    val b=vm.reader.books.find{it.id==c.book}
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp,bubbleEdge,shape).background(Color(0xFFF6FBF9)).padding(14.dp).testTag("bookcard"),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Icon(Icons.Outlined.MenuBook,null,Modifier.size(20.dp),tint=green);Spacer(Modifier.width(8.dp))
            Text(if(c.mode=="add")"책을 넣으면 함께 볼 수 있어요" else b?.title?:"삭제한 책이에요",fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=2)
        }
        if(c.mode=="add")Act("책 파일 추가","card-add",true){pick()}
        else if(b!=null){
            Small(listOf("${c.page}쪽",c.note.orEmpty()).filter{it.isNotBlank()}.joinToString(" · "))
            if(!c.quote.isNullOrBlank())Text(c.quote,fontSize=15.sp,lineHeight=22.sp,color=ink,maxLines=3,overflow=TextOverflow.Ellipsis)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Act("교재 펴기","card-open",c.mode!="listen"){vm.openBook(c.copy(mode="read"))}
                Act("팟캐스트로 듣기","card-listen",c.mode=="listen"){vm.openBook(c.copy(mode="listen"))}
            }
        }
    }
}
@Composable internal fun BookRows(vm:TutorModel,manage:Boolean=false,opened:()->Unit={}){
    var asking by remember{mutableStateOf<MyBook?>(null)}
    vm.reader.books.forEach{b->
        Column(Modifier.fillMaxWidth().testTag("mybook")){
            Row(Modifier.fillMaxWidth().clickable{opened();vm.openBook(BookCard(b.id,b.page+1))}.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                Icon(Icons.Outlined.MenuBook,null,Modifier.size(24.dp),tint=green);Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)){Para(b.title,16,23,600);Muted13(b.kind.uppercase()+" · ${b.page+1} / ${b.pages}쪽")}
                if(manage)Icon(Icons.Outlined.DeleteOutline,b.title+" 삭제",Modifier.size(40.dp).clip(CircleShape).clickable{asking=b}.padding(9.dp),tint=gray)
            }
            Row(Modifier.padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Act("쌤과 읽기"){opened();vm.openBook(BookCard(b.id,b.page+1))}
                Act("팟캐스트로 듣기"){opened();vm.openBook(BookCard(b.id,b.page+1,mode="listen"))}
            }
            Line3()
        }
    }
    asking?.let{b->AlertDialog({asking=null},title={Heading("책을 삭제할까요?")},text={Text("'${b.title}' 파일과 저장한 표현이 이 기기에서 지워져요. 쌤과 나눈 대화는 남아요.")},
        confirmButton={TextButton({vm.reader.remove(b.id);asking=null}){Text("삭제")}},dismissButton={TextButton({asking=null}){Text("취소")}})}
}
@Composable fun BookSheet(vm:TutorModel,close:()->Unit){
    val pick=rememberBookPicker(vm){close();vm.openBook(BookCard(it.id,1))}
    Sheet("내 책 펴기",close){
        if(vm.reader.books.isEmpty())Para("PDF나 EPUB 책을 넣으면 쌤과 함께 읽고 들을 수 있어요.",modifier=Modifier.padding(vertical=10.dp))
        BookRows(vm,opened=close)
        Spacer(Modifier.height(12.dp));Btn("책 파일 추가"){pick()}
        if(vm.notice.isNotEmpty())Muted13(vm.notice,Modifier.padding(top=8.dp))
    }
}
@Composable internal fun MyFiles(vm:TutorModel){
    val r=vm.reader
    val pick=rememberBookPicker(vm)
    Block("내 책 파일"){
        Muted13("이 기기에만 저장돼요. 질문하면 고른 문장과 그 쪽의 글이 AI로 전송돼요.")
        BookRows(vm,true)
        Spacer(Modifier.height(12.dp));BoxBtn("+ 책 파일 추가 (PDF·EPUB)",Modifier.testTag("add-book"),size=15,height=42.dp){pick()}
        if(vm.notice.isNotEmpty())Muted13(vm.notice,Modifier.padding(top=8.dp))
    }
    if(r.saved.isNotEmpty())Block("저장한 표현 ${r.saved.size}개"){
        r.saved.take(30).forEach{p->Column(Modifier.fillMaxWidth().clickable{vm.openBook(BookCard(p.book,p.page+1,p.text))}){
            Para(p.text,15,22,modifier=Modifier.padding(top=11.dp));Muted13("${p.page+1}쪽",Modifier.padding(bottom=11.dp));Line3()
        }}
    }
}

@Composable private fun TocSheet(r:Reader,close:()->Unit){
    val b=r.book?:return
    var number by remember{mutableStateOf("")}
    var wrong by remember{mutableStateOf(false)}
    Sheet("목차와 쪽 이동",close){
        Row(Modifier.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(number,{number=it.filter(Char::isDigit).take(5);wrong=false},Modifier.weight(1f).testTag("page-number"),singleLine=true,isError=wrong,label={Text("쪽 번호 (1~${b.pages})")},
                keyboardOptions=KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
            Act("이동","page-go",true){val n=number.toIntOrNull();if(n!=null&&n in 1..b.pages){r.go(n-1);close()} else wrong=true}
        }
        if(wrong)Para("1부터 ${b.pages} 사이의 번호를 적어 주세요.",13,20,400,Color(0xFFB3261E))
        if(r.toc.isEmpty())Muted13("이 책에는 목차 정보가 없어요.",Modifier.padding(vertical=10.dp))
        r.toc.take(400).forEach{t->Row(Modifier.fillMaxWidth().clickable{r.go(t.page);close()}.padding(start=(t.depth*14).dp,top=11.dp,bottom=11.dp),verticalAlignment=Alignment.CenterVertically){
            Para(t.title.ifBlank{"제목 없음"},15,22,if(t.depth==0)600 else 400,modifier=Modifier.weight(1f));Word("${t.page+1}쪽",13,20,400,webMuted)
        }}
    }
}
