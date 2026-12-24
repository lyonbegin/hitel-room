package com.hitel.ssam

// 새 책 보기, 움직이는 그림, 만들기 설정, Gemma 고르기
import android.Manifest
import android.content.*
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.roundToInt

private val paperEdge=Color(0xFFDDE3E1)
private val warn=Color(0xFFB3261E)

// ---- Gemma 고르기
@Composable fun GemmaSheet(vm:TutorModel,close:()->Unit)=Sheet("폰 안의 Gemma",close){
    GemmaModels()
    Spacer(Modifier.height(14.dp));Btn("완료",Modifier.testTag("gemma-done")){close()}
}
@Composable internal fun GemmaModels(){
    val ctx=LocalContext.current
    LaunchedEffect(Unit){Remake.init(ctx);Gemma.check(ctx)}
    val memory=remember{Gemma.memory(ctx)}
    var paid by remember{mutableStateOf<GemmaOffer?>(null)}
    var asking by remember{mutableStateOf<GemmaOffer?>(null)}
    paid?.let{o->AlertDialog({paid=null},title={Heading("모바일 데이터로 받을까요?")},text={Text("${o.title}는 ${o.size}예요. 와이파이에서 받는 것을 권해요.")},confirmButton={TextButton({Gemma.fetch(ctx,o);paid=null}){Text("그래도 받기")}},dismissButton={TextButton({paid=null}){Text("나중에")}})}
    asking?.let{o->AlertDialog({asking=null},title={Heading("${o.title}를 지울까요?")},text={Text("만들어 둔 새 책은 그대로 남아요. 다시 쓰려면 ${o.size}를 새로 받아야 해요.")},confirmButton={TextButton({Remake.pause();Gemma.delete(ctx,o);asking=null}){Text("지우기")}},dismissButton={TextButton({asking=null}){Text("취소")}})}
    Column{
        Para("이 폰 안에서 도는 AI예요. 새 책을 만들고, 고르면 1:1 쌤도 맡아요. 내용이 밖으로 나가지 않고 사용료도 없어요.",15,23,modifier=Modifier.padding(top=6.dp,bottom=4.dp))
        Muted13("이 폰의 메모리: ${memory}GB",Modifier.padding(bottom=8.dp))
        if(!Gemma.fits)Para("이 폰은 64비트가 아니라서 Gemma를 쓸 수 없어요.",14,21,600,warn)
        else Gemma.offers.forEach{o->GemmaCard(o,memory,{if(Gemma.metered(ctx))paid=o else Gemma.fetch(ctx,o)},{asking=o})}
        if(Gemma.now()!=null)Row(Modifier.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Para("CPU로만 돌리기",15,22,600);Muted13("켜면 느리지만, 앱이 꺼지거나 글이 깨질 때 도움이 돼요.")}
            Switch(Gemma.cpuOnly,{Gemma.useCpu(ctx,it)},colors=SwitchDefaults.colors(checkedTrackColor=green))
        }
    }
}
@Composable private fun GemmaCard(o:GemmaOffer,memory:Int,fetch:()->Unit,erase:()->Unit){
    val ctx=LocalContext.current
    val ready=Gemma.ready[o.id]==true;val on=ready&&Gemma.chosen==o.id;val going=Gemma.progress[o.id]
    val shape=RoundedCornerShape(14.dp)
    val file=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)Gemma.load(ctx,o,it)}
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp).clip(shape).border(if(on)2.dp else 1.dp,if(on)green else paperEdge,shape).clickable(enabled=ready){Gemma.choose(ctx,o.id)}.testTag("gemma-${o.id}").padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Text(o.title,fontSize=17.sp,fontWeight=FontWeight.Bold,color=ink)
            Text(o.tag,Modifier.background(Color(0xFFEAF4F0),CircleShape).padding(horizontal=8.dp,vertical=3.dp),fontSize=12.sp,color=green,fontWeight=FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(when{on->"사용 중";ready->"받음";else->o.size},fontSize=13.sp,color=if(ready)green else gray,fontWeight=FontWeight.SemiBold)
        }
        Small(o.detail)
        if(memory<o.ram)Small("이 폰은 메모리가 ${memory}GB라서 느리거나 열리지 않을 수 있어요.",Color(0xFF8A5A00))
        if(going!=null){
            LinearProgressIndicator({going},Modifier.fillMaxWidth().padding(top=6.dp),color=green)
            Row(verticalAlignment=Alignment.CenterVertically){Small(if(going>.969f)"원본과 같은지 확인하고 있어요." else "${(going*100).toInt()}% · 앱을 닫아도 계속 받아요");Spacer(Modifier.weight(1f));TextButton({Gemma.cancel(o.id)}){Text("멈춤",color=gray)}}
        }else if(!ready)Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            val held=remember(going){Gemma.held(ctx,o)}
            Act(if(held>0f)"이어 받기 ${(held*100).toInt()}%" else "받기 ${o.size}","gemma-get-${o.id}",true,fetch)
            Act("파일 불러오기"){file.launch(arrayOf("*/*"))}
        }else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            if(!on)Act("이 모델 쓰기","gemma-use-${o.id}",true){Gemma.choose(ctx,o.id)}
            Act("지우기"){erase()}
        }
        Gemma.problem[o.id]?.let{Small(it,warn)}
    }
}

// ---- 무엇을 만들지 고르기
@OptIn(ExperimentalLayoutApi::class)
@Composable fun MakeSheet(vm:TutorModel,close:()->Unit){
    val r=vm.reader;val b=r.book?:return
    val ctx=LocalContext.current
    LaunchedEffect(Unit){Remake.init(ctx)}
    var span by remember{mutableIntStateOf(5)}
    var ask by remember{mutableStateOf(false)}
    val note=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){}
    val from=r.page
    val count=if(span==0)b.pages else minOf(span,b.pages-from)
    fun go(){
        if(Gemma.now()==null&&GemmaEngine.stand==null){vm.gemmaSheet=true}
        if(Build.VERSION.SDK_INT>=33)note.launch(Manifest.permission.POST_NOTIFICATIONS)
        Remake.add(ctx,b,if(span==0)(from until b.pages)+(0 until from) else from until from+count);r.showMade();close()
    }
    if(ask)AlertDialog({ask=false},title={Heading("책 전체를 만들까요?")},text={Text("${b.pages}쪽을 한 쪽씩 만들어요. 한 쪽에 1분에서 몇 분이 걸려서 오래 걸리고, 폰이 따뜻해질 수 있어요. 도중에 언제든 멈출 수 있어요.")},confirmButton={TextButton({ask=false;go()}){Text("만들기")}},dismissButton={TextButton({ask=false}){Text("취소")}})
    Sheet("우리식 새 책 만들기",close){
        Para("왜 중요한지, 무엇 때문에 시작됐는지부터 쉬운 해설과 움직이는 그림으로 다시 써요. 원본은 바뀌지 않아요.",15,23,modifier=Modifier.padding(top=6.dp))
        Para("어디까지",16,24,700,modifier=Modifier.padding(top=16.dp,bottom=8.dp))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){listOf(1 to "이 쪽만",5 to "지금부터 5쪽",20 to "20쪽",0 to "책 전체").forEach{(n,s)->Act(s,"span-$n",span==n){span=n}}}
        Muted13(if(span==0)"지금 쪽부터 끝까지 만들고 앞부분을 만들어요." else "${from+1}쪽"+(if(count>1)"부터 ${from+count}쪽까지" else ""),Modifier.padding(top=6.dp))
        Para("누가 읽나요",16,24,700,modifier=Modifier.padding(top=16.dp,bottom=8.dp))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){Remake.levels.forEach{(k,s)->Act(s,"level-$k",Remake.level==k){Remake.chooseLevel(k)}}}
        Row(Modifier.padding(top=14.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Para("충전 중에만 만들기",15,22,600);Muted13("배터리가 걱정되면 켜 두세요.")}
            Switch(Remake.charging,{Remake.onlyCharging(it)},colors=SwitchDefaults.colors(checkedTrackColor=green))
        }
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF2FAF7)).clickable{vm.gemmaSheet=true}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Para(Gemma.now()?.title?:"Gemma 모델이 아직 없어요",15,22,700);Muted13(if(Gemma.now()==null)"두 가지 중에서 골라 받아 주세요." else "폰 안에서 만들어요. 눌러서 바꿀 수 있어요.")}
            Icon(Icons.Outlined.ChevronRight,null,tint=gray)
        }
        Btn(if(Gemma.now()==null&&GemmaEngine.stand==null)"모델 고르고 시작" else "만들기 시작",Modifier.testTag("make-go")){if(span==0&&b.pages>20)ask=true else go()}
    }
}

// ---- 원본과 새 책을 오가는 줄
@Composable internal fun ViewSwitch(vm:TutorModel,r:Reader){
    val b=r.book?:return
    val n=Remake.made[b.id].orEmpty().count{!it.blank}
    Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal=10.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically){
        Row(Modifier.clip(CircleShape).background(Color(0xFFEDF1F2)).padding(3.dp)){
            for((k,s) in listOf("book" to "원본","made" to if(n>0)"새 책 $n" else "새 책")){
                val on=r.view==k
                Box(Modifier.clip(CircleShape).background(if(on)Color.White else Color.Transparent).clickable{if(k=="made")r.showMade() else r.showBook()}.testTag("view-$k").semantics{selected=on}.padding(horizontal=16.dp,vertical=7.dp)){Text(s,fontSize=14.sp,fontWeight=if(on)FontWeight.Bold else FontWeight.Medium,color=if(on)green else gray)}
            }
        }
        Spacer(Modifier.weight(1f))
        if(r.view=="made"&&n>0){val save=rememberSave(vm,b);Act("PDF"){save()};Spacer(Modifier.width(6.dp))}
        if(Cloud.on("makebook"))Act("우리식으로 만들기","make",true){vm.makeSheet=true}
    }
    Progress(vm,b)
}
@Composable private fun Progress(vm:TutorModel,b:MyBook){
    val ctx=LocalContext.current
    val left=Remake.waiting(b.id).size
    val get=Gemma.progress.entries.firstOrNull()
    if(left==0&&Remake.problem.isEmpty())return
    Row(Modifier.fillMaxWidth().background(Color(0xFFF2FAF7)).padding(start=14.dp,end=6.dp,top=4.dp,bottom=4.dp).testTag("making"),verticalAlignment=Alignment.CenterVertically){
        if(Remake.running&&!Remake.paused)CircularProgressIndicator(Modifier.size(14.dp),color=green,strokeWidth=2.dp)
        val say=when{
            Remake.problem.isNotEmpty()->Remake.problem
            Remake.paused->"잠시 멈췄어요 · 남은 것 $left"
            get!=null&&Gemma.now()==null->"Gemma를 받고 있어요 ${(get.value*100).toInt()}% · 다 받으면 바로 만들어요"
            Gemma.now()==null&&GemmaEngine.stand==null->"Gemma 모델을 받으면 만들기 시작해요"
            else->Remake.status.ifEmpty{"준비하고 있어요."}+" 남은 것 $left"}
        Text(say,Modifier.weight(1f).padding(horizontal=8.dp),fontSize=13.sp,lineHeight=18.sp,color=if(Remake.problem.isNotEmpty())warn else ink)
        if(Remake.problem.isNotEmpty())TextButton({vm.gemmaSheet=true}){Text("모델")}
        else if(Gemma.now()==null&&get==null&&GemmaEngine.stand==null)TextButton({vm.gemmaSheet=true}){Text("모델 받기",color=green)}
        if(Remake.paused)TextButton({Remake.resume(ctx)},Modifier.testTag("make-resume")){Text("이어 만들기",color=green)}
        else if(Remake.running)TextButton({Remake.pause()},Modifier.testTag("make-pause")){Text("멈춤",color=gray)}
        IconButton({Remake.problem="";Remake.drop(b.id)},Modifier.size(34.dp)){Icon(Icons.Outlined.Close,"남은 것 모두 취소",Modifier.size(16.dp),tint=gray)}
    }
}

// ---- 새 책
private sealed interface Row0{val key:String}
private data class Unit0(val m:Made):Row0{override val key="u${m.page}_${m.at}"}
private data class Gap(val from:Int,val to:Int,val waiting:Boolean):Row0{override val key="g$from$waiting"}
private data class Fail(val j:MakeJob):Row0{override val key="f${j.key}"}

@Composable internal fun MadeBook(vm:TutorModel,r:Reader){
    val b=r.book?:return
    val ctx=LocalContext.current
    val made=Remake.made[b.id].orEmpty();val queue=Remake.queue.filter{it.book==b.id}
    val rows=remember(made,queue,b.pages){buildList<Row0>{
        val have=made.groupBy{it.page};val wait=queue.filter{it.state!="fail"}.map{it.page}.toSet();val bad=queue.filter{it.state=="fail"}.groupBy{it.page}
        var from=-1;var kind=false
        fun shut(to:Int){if(from>=0)add(Gap(from,to,kind));from=-1}
        for(n in 0 until b.pages){
            val w=n in wait;val has=n in have||n in bad
            if(has){shut(n-1);have[n]?.forEach{add(Unit0(it))};bad[n]?.forEach{add(Fail(it))};if(w){from=n;kind=true;shut(n)}}
            else{if(from>=0&&kind!=w)shut(n-1);if(from<0){from=n;kind=w}}
        }
        shut(b.pages-1)
    }}
    val list=rememberLazyListState()
    LaunchedEffect(r.madeTo,rows.size){
        val t=r.madeTo?:return@LaunchedEffect
        val i=rows.indexOfFirst{it is Unit0&&it.m.page==t.page&&(t.at<0||it.m.at==t.at)}.takeIf{it>=0}?:rows.indexOfFirst{it is Gap&&t.page in it.from..it.to}
        if(i>=0)list.scrollToItem(i);r.madeTo=null
    }
    // 첫 해설이 완성되면 바로 보여 준다
    var empty by remember(b.id){mutableStateOf(made.isEmpty())}
    LaunchedEffect(made.isEmpty()){if(empty&&made.isNotEmpty()){empty=false;list.scrollToItem(rows.indexOfFirst{it is Unit0}.coerceAtLeast(0))}}
    LaunchedEffect(rows){snapshotFlow{list.firstVisibleItemIndex}.collect{i->(rows.getOrNull(i) as? Unit0)?.let{r.madeNow=it.m};when(val x=rows.getOrNull(i)){is Unit0->r.visible(x.m.page);else->{}}}}
    LazyColumn(Modifier.fillMaxSize().testTag("made"),state=list,verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(start=10.dp,end=10.dp,top=10.dp,bottom=290.dp)){
        items(rows,key={it.key}){x->when(x){
            is Unit0->if(x.m.blank)Plain("${x.m.page+1}쪽 · ${x.m.topic}"){Act("원본 보기"){r.showBook(Spot(x.m.page,-1))};Act("그래도 만들기"){Remake.erase(b.id,x.m);Remake.add(ctx,b,listOf(x.m.page),if(x.m.at<0)0 else x.m.at,again=true,first=true)}} else Paper(vm,r,b,x.m)
            is Fail->Plain("${x.j.page+1}쪽 · ${x.j.note}"){Act("다시 만들기",strong=true){Remake.add(ctx,b,listOf(x.j.page),x.j.at,again=true,first=true)};Act("빼기"){Remake.drop(b.id,x.j)}}
            is Gap->{val t=if(x.from==x.to)"${x.from+1}쪽" else "${x.from+1}~${x.to+1}쪽"
                if(x.waiting)Plain("$t · 만들고 있어요. 완성되면 여기에 나타나요."){}
                else Plain("$t · 아직 만들지 않았어요."){val n=minOf(5,x.to-x.from+1);Act(if(n==1)"이 쪽 만들기" else "여기부터 ${n}쪽 만들기"){if(Gemma.now()==null&&GemmaEngine.stand==null)vm.gemmaSheet=true;Remake.add(ctx,b,x.from until x.from+n)}}}
        }}
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Plain(text:String,acts:@Composable FlowRowScope.()->Unit){
    Column(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(12.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Small(text);FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=acts)}
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Paper(vm:TutorModel,r:Reader,b:MyBook,m:Made){
    val ctx=LocalContext.current;val keyboard=LocalSoftwareKeyboardController.current;val focus=LocalFocusManager.current
    Column(Modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(14.dp)).padding(horizontal=20.dp,vertical=20.dp).testTag("paper${m.page}_${m.at}")){
        Text("원본 ${m.page+1}쪽"+(if(m.at>=0)(if(m.kind=="solve")" · 문제" else " · 고른 부분") else "")+" 보기 ›",Modifier.clip(RoundedCornerShape(6.dp)).clickable{r.showBook(Spot(m.page,if(m.at>=0)m.at else m.core))}.testTag("origin").padding(vertical=4.dp),fontSize=13.sp,color=green,fontWeight=FontWeight.SemiBold)
        Para(m.name.ifEmpty{"해설"},24,33,700,modifier=Modifier.padding(top=2.dp))
        if(m.topic.isNotEmpty()&&m.topic!=m.name)Muted13(m.topic)
        Box(Modifier.padding(top=12.dp,bottom=4.dp).width(36.dp).height(3.dp).background(green))
        m.parts.forEachIndexed{i,p->
            val now=r.madeSpot==Triple(m.page,m.at,i)
            Column(Modifier.fillMaxWidth().padding(top=16.dp).then(if(now)Modifier.background(Color(0xFFF2FAF7),RoundedCornerShape(10.dp)) else Modifier)){
                Text(p.title,Modifier.semantics{heading()},fontSize=17.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold,color=green)
                val think=p.title==RemakeText.titles[5]
                Column(Modifier.padding(top=6.dp).then(if(think)Modifier.fillMaxWidth().background(Color(0xFFFFF7E3),RoundedCornerShape(12.dp)).padding(14.dp) else Modifier),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    p.text.split('\n').filter{it.isNotBlank()}.forEach{t->
                        val n=Regex("^\\s*(\\d+)[.)]\\s*").find(t)
                        if(n==null)Para(t.trim().removePrefix("- "),16,27,color=ink)
                        else Row{Box(Modifier.padding(top=2.dp).size(23.dp).background(Color(0xFFEAF4F0),CircleShape),contentAlignment=Alignment.Center){Text(n.groupValues[1],fontSize=12.sp,fontWeight=FontWeight.Bold,color=green)};Spacer(Modifier.width(10.dp));Para(t.drop(n.range.last+1),16,27,color=ink,modifier=Modifier.weight(1f))}
                    }
                    if(think){
                        var mine by rememberSaveable(m.page,m.at){mutableStateOf("")}
                        OutlinedTextField(mine,{mine=it.take(500)},Modifier.fillMaxWidth().testTag("mine${m.page}_${m.at}"),placeholder={Text("내 생각을 적어 보세요",fontSize=15.sp)},colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=Color.White,unfocusedContainerColor=Color.White,focusedBorderColor=green))
                        if(mine.isNotBlank())Act("쌤에게 확인받기","check-mine",true){keyboard?.hide();focus.clearFocus();r.madeNow=m;r.ask("'${p.text.take(200)}' 이 질문에 대한 내 생각이에요: $mine")}
                    }
                }
                p.fig?.let{FigureView(it)}
            }
        }
        if(m.answer.isNotEmpty()){
            var open by rememberSaveable(m.page,m.at){mutableStateOf(false)}
            Column(Modifier.fillMaxWidth().padding(top=18.dp).background(Color(0xFFF4F7F8),RoundedCornerShape(12.dp)).clickable{open=!open}.testTag("answer").padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(if(open)"답: ${m.answer}" else "답 보기",fontSize=16.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,color=ink)
                if(open)when(m.proof){"ok"->Small("식에 넣어 맞는 것을 확인했어요.",green);"wrong"->Small("식에 넣으면 맞지 않아요. 해설과 답을 그대로 믿지 말고 쌤에게 물어보세요.",warn);else->Small("AI가 푼 답이라 틀릴 수 있어요. 책의 정답과 견주어 보세요.",Color(0xFF8A5A00))}
            }
        }
        if(m.doubt.isNotEmpty())Small("다시 확인할 계산: "+m.doubt.joinToString(", "),warn,Modifier.padding(top=10.dp))
        FlowRow(Modifier.padding(top=18.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Act("읽어 주기","made-read"){vm.withVoice{r.readMade(m)}}
            Act("더 쉽게 물어보기"){r.madeNow=m;r.ask("이 해설을 더 쉽게 설명해 주세요.")}
            Act("다시 만들기"){Remake.add(ctx,b,listOf(m.page),m.at,again=true,first=true);vm.notice="다시 만들고 있어요. 끝나면 새 글로 바뀌어요."}
        }
        Muted13(listOf(m.model,Remake.levels[m.level].orEmpty(),if(m.seconds>0)(if(m.seconds>=60)"${m.seconds/60}분 " else "")+"${m.seconds%60}초" else "").filter{it.isNotEmpty()}.joinToString(" · ")+(if(m.source.isEmpty())" · 역사 자료 없이 쓴 글" else ""),Modifier.padding(top=12.dp))
    }
}

// ---- 움직이는 그림
@Composable internal fun FigureView(f:Fig){
    val ctx=LocalContext.current
    val knobs=remember(f){Figures.knobs(f)}
    val values=remember(f){mutableStateMapOf<String,Float>().apply{knobs.forEach{put(it.name,it.start)}}}
    val face=remember{RemakePdf.face(ctx)}
    val tall=remember(f){Figures.height(f)}
    val say=Figures.caption(f,values)
    Column(Modifier.fillMaxWidth().padding(top=12.dp).border(1.dp,paperEdge,RoundedCornerShape(12.dp)).padding(12.dp).testTag("figure")){
        Canvas(Modifier.fillMaxWidth().aspectRatio(340f/tall).semantics{contentDescription="${f.kind} 그림. $say"}){
            val v=values.toMap()
            drawIntoCanvas{Figures.paint(it.nativeCanvas,f,v,size.width,face)}
        }
        if(say.isNotEmpty())Text(say,Modifier.fillMaxWidth().padding(vertical=8.dp).testTag("figure-say"),fontSize=14.sp,lineHeight=21.sp,color=ink)
        knobs.forEach{k->
            val now=values[k.name]?:k.start
            if(k.high-k.low<=k.step)Act(if(now>.5f)"비우기" else k.label,"knob-${k.name}",true){values[k.name]=if(now>.5f)0f else 1f}
            else Row(verticalAlignment=Alignment.CenterVertically){
                Text(k.label,Modifier.width(96.dp),fontSize=13.sp,lineHeight=18.sp,color=gray)
                Slider(now,{values[k.name]=(k.low+((it-k.low)/k.step).roundToInt()*k.step).coerceIn(k.low,k.high)},Modifier.weight(1f).height(40.dp).testTag("knob-${k.name}").semantics{contentDescription=k.label},valueRange=k.low..k.high,colors=SliderDefaults.colors(thumbColor=green,activeTrackColor=green,activeTickColor=Color.Transparent,inactiveTrackColor=Color(0xFFDDEBE6)))
            }
        }
    }
}

// ---- PDF로 저장하고 보내기
@Composable private fun rememberSave(vm:TutorModel,b:MyBook):()->Unit{
    val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    var asking by remember{mutableStateOf(false)}
    val name=(b.title.replace(Regex("[^가-힣A-Za-z0-9 ._-]")," ").trim().ifEmpty{"새 책"}).take(60)+" 우리식 해설.pdf"
    suspend fun make():File?{vm.notice="PDF를 만들고 있어요.";val f=File(ctx.cacheDir,"export/$name")
        val n=withContext(Dispatchers.Default){runCatching{File(ctx.cacheDir,"export").deleteRecursively();RemakePdf.write(ctx,b.title,Remake.made[b.id].orEmpty(),f)}.onFailure{android.util.Log.w("SSAM","pdf",it)}.getOrDefault(0)}
        vm.notice=if(n>0)"" else "PDF를 만들지 못했어요.";return f.takeIf{n>0}}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->if(uri!=null)scope.launch{
        val f=make()?:return@launch
        vm.notice=if(withContext(Dispatchers.IO){runCatching{ctx.contentResolver.openOutputStream(uri)!!.use{o->f.inputStream().use{it.copyTo(o)}}}.isSuccess})"PDF로 저장했어요." else "PDF를 저장하지 못했어요."
    }}
    if(asking)AlertDialog({asking=false},title={Heading("새 책을 PDF로")},text={Text("만든 해설을 모두 한 파일로 묶어요. 움직이는 그림은 멈춘 그림으로 들어가요. 산 책을 바탕으로 만든 해설은 나만 보는 용도로 써 주세요.")},
        confirmButton={TextButton({asking=false;pick.launch(name)},Modifier.testTag("pdf-save")){Text("폰에 저장")}},
        dismissButton={TextButton({asking=false;scope.launch{make()?.let{f->
            val uri=androidx.core.content.FileProvider.getUriForFile(ctx,ctx.packageName+".camera",f)
            runCatching{ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"PDF 보내기"))}.onFailure{vm.notice="보낼 앱을 찾지 못했어요."}
        }}}){Text("다른 앱으로")}})
    return {asking=true}
}
