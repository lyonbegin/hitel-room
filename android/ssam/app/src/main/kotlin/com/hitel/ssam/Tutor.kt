package com.hitel.ssam

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import app.rive.runtime.kotlin.RiveAnimationView
import com.openui.compose.OpenUIActionEvent
import com.openui.compose.OpenUILibrary
import com.openui.compose.OpenUIView
import com.openui.compose.rememberOpenUIState
import com.openui.intelligentui.IntelligentUI
import com.openui.intelligentui.IntelligentUITheme
import kotlinx.coroutines.delay
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import android.graphics.SurfaceTexture

@Composable fun Buddy(state:Int,size:Int,look:Float=0f){
    val machine="SSAM Reaction"
    var rendered by remember{mutableStateOf(false)}
    val tilt by animateFloatAsState(when(state){1->-5f;2->9f;4->look*12;5->-12f;6->5f;else->0f},label="reaction")
    Box(Modifier.size((size*1.5f).dp,size.dp).testTag("reaction$state"),contentAlignment=Alignment.Center){
        if(!rendered)Image(painterResource(R.drawable.ssam_buddy),"쌤",Modifier.size((size*.85f).dp).graphicsLayer{rotationZ=tilt})
        AndroidView(factory={ctx->object:RiveAnimationView(ctx){
            private var probes=0
            override fun onSurfaceTextureUpdated(surface:SurfaceTexture){
                super.onSurfaceTextureUpdated(surface)
                if(!rendered&&probes++<12){
                    val sample=getBitmap(24,16)?:return
                    val pixels=IntArray(24*16)
                    sample.getPixels(pixels,0,24,0,0,24,16)
                    sample.recycle()
                    if(pixels.any{android.graphics.Color.alpha(it)>80&&android.graphics.Color.blue(it)>android.graphics.Color.red(it)+40})
                        rendered=true
                }
            }
        }.apply{setRiveResource(R.raw.ssam_v5,stateMachineName=machine,autoplay=true)}},
            modifier=Modifier.fillMaxSize().testTag(if(rendered)"riveFrame" else "riveLoading"),update={view->
                view.setNumberState(machine,"reaction",state.toFloat())
                view.setNumberState(machine,"lookX",look)
                view.setNumberState(machine,"lookY",if(state==4)0.45f else 0f)
            })
    }
}
@Composable internal fun RenderTurn(vm:TutorModel,s:Session,t:Turn,stream:Boolean=false){
    val handler=LocalUriHandler.current;val white=LocalPen.current!=Color.White;val night=if(white)-1 else LocalNight.current
    if(t.role=="user"){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
            Column(Modifier.widthIn(max=310.dp).background(if(night>=0)Color(0x4DFFFFFF) else if(white)Color(0xFFE7E9F6) else Color(0xFFEDF6F2),RoundedCornerShape(19.dp)).padding(horizontal=15.dp,vertical=10.dp)){
                if(t.photos.isNotEmpty())Thumbnails(vm,t.photos,false)
                if(t.text.isNotEmpty())Text(t.text,color=if(night>=0)Color.White else ink,fontSize=16.sp,lineHeight=24.sp)
                t.place?.split('|')?.takeIf{it.size==3}?.let{(id,n,at)->if(vm.reader.books.any{it.id==id})
                    Small((n.toInt()+1).toString()+"쪽에서 물어봤어요 ›",if(night>=0)Color.White else green,Modifier.clickable{vm.openBook(BookCard(id,n.toInt()+1,vm.reader.quoteAt(id,n.toInt(),at.toInt())))}.padding(top=5.dp))}
            }
        }
    }else{
        val render=rememberOpenUIState(t.state)
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(night<0&&!white)Text("쌤",fontWeight=FontWeight.Bold,fontSize=14.sp,color=green)
            IntelligentUITheme(darkTheme=night>=0){
                OpenUIView(source=remember(t.text){TutorStream.visible(t.text)},isStreaming=stream,library=OpenUILibrary.IntelligentUI,
                    modifier=Modifier.fillMaxWidth(),state=render,onAction={event->
                        if(vm.session.id==s.id)when(event){
                            is OpenUIActionEvent.ContinueConversation->{
                                val hidden=listOfNotNull(event.context?.toJson(),event.formState?.toJson()).joinToString("\n")
                                val msg=event.message.ifBlank{"선택한 내용 확인"}
                                vm.choose(msg,hidden)
                            }
                            is OpenUIActionEvent.OpenUrl->{
                                if(event.url.startsWith("https://")||event.url.startsWith("http://"))
                                    runCatching{handler.openUri(event.url)}.onFailure{vm.notice="주소를 열 수 없어요."}.let{}
                                else vm.notice="지원되지 않는 주소예요."
                            }
                            is OpenUIActionEvent.Custom->vm.notice="지원되지 않는 외부 동작이에요."
                        }
                    },onStateUpdate={if(!stream)vm.saveForm(s.id,t.id,render.toJson())})
            }
            // AI가 고르는 칸만 그리고 보내는 단추를 빠뜨렸으면 앱이 단추를 붙인다
            if(!stream&&vm.session.turns.lastOrNull()?.id==t.id)pickedIn(t.text,t.state).takeIf{it.isNotEmpty()}?.joinToString(", ")?.let{v->
                Box(Modifier.background(Color(0xFF22284E),RoundedCornerShape(24.dp)).clickable{vm.choose(v,t.state.orEmpty())}.testTag("send-pick").padding(horizontal=20.dp,vertical=12.dp)){Text("$v 고르기",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Bold,maxLines=1)}}
            t.card?.let{if(!stream)BookCardView(vm,it)}
        }
    }
}
@Composable fun Tutor(vm:TutorModel){
    val s=vm.session
    var panel by remember{mutableStateOf("")}
    val list=rememberLazyListState((s.turns.size-1).coerceAtLeast(0))
    val keyboard=LocalSoftwareKeyboardController.current
    val focus=LocalFocusManager.current
    LaunchedEffect(vm.busy,s.turns.size,s.issue){
        if(vm.busy||s.issue.isNotEmpty()||s.turns.isNotEmpty()){focus.clearFocus();keyboard?.hide()}
    }
    val lesson=vm.book.classes.find{it.course.id==s.courseId}
    val d=lesson?.days?.find{it.thread==s.id}
    val empty=s.turns.isEmpty()&&s.retry==null
    LaunchedEffect(s.turns.size,vm.busy,s.partial){
        if(s.turns.isNotEmpty()||vm.busy){
            delay(35)
            val count=list.layoutInfo.totalItemsCount
            if(count>0&&(!vm.busy||s.partial.isEmpty()||!list.canScrollForward||list.layoutInfo.visibleItemsInfo.lastOrNull()?.index==count-1))
                list.scrollToItem(if(s.plan!=null&&!vm.busy)(count-2).coerceAtLeast(0) else count-1)
        }
    }
    LaunchedEffect(Unit){vm.welcomeVoice()}
    LaunchedEffect(vm.pulse){if(vm.pulse!=0){delay(1400);vm.pulse=0}}
    CompositionLocalProvider(LocalNight provides STAR){Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(48.dp).clickable{vm.navigate(vm.origin)}.testTag("back").semantics{contentDescription="뒤로"},contentAlignment=Alignment.Center){Icon(Icons.Outlined.ArrowBackIosNew,null,Modifier.size(21.dp),tint=Color.White)}
            Wh("쌤",20,Modifier.weight(1f).padding(start=2.dp),bold=true,align=TextAlign.Start)
            IconButton({vm.open()}){Icon(Icons.Outlined.Add,"새 대화",tint=Color.White)}
            BatteryMark(moInk)
            Box(Modifier.heightIn(min=48.dp).clickable{panel="목록"}.padding(horizontal=10.dp),contentAlignment=Alignment.Center){Wh("지난 대화",15,bold=true)}
        }
        if(d!=null||s.scope.isNotEmpty()){
            Text(listOfNotNull(lesson?.course?.name,d?.goal,d?.let{it.report.progress.toString()+"/"+it.quantity},if(s.scope.isNotEmpty())"선택 문항 "+s.scope.size+"개" else null).joinToString(" · ")+"  〉",
                Modifier.padding(10.dp).fillMaxWidth().background(Color(0x33FFFFFF),RoundedCornerShape(12.dp)).clickable{panel="자료"}.padding(12.dp),fontSize=14.sp,color=Color.White)
        }
        if(empty){
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                Buddy(if(s.draft.isEmpty())1 else 4,140,((s.draft.length%30)/15f-1f))
                Wh(if(d==null)"무엇이든 물어보세요" else "오늘의 목표를 함께 풀어봐요",22,Modifier.padding(top=6.dp),bold=true)
                if(d!=null)Wh(d.goal,16,Modifier.padding(18.dp))
            }
        }else LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(20.dp)){
            items(s.turns,key={it.id}){t->Said(t){RenderTurn(vm,s,t)}}
            if(vm.busy&&s.retry!=null)item{RenderTurn(vm,s,s.retry)}
            if(s.partial.isNotBlank())item(key="partial"){
                if(s.partial.startsWith("root"))Said(null){RenderTurn(vm,s,Turn("assistant",s.partial,id="partial"),true)}
                else Said(null){Wh(s.partial,17,align=TextAlign.Start)}
            }
            if(s.plan!=null&&!vm.busy)item{PlanCard(vm,s,s.plan)}
        }
        if(!vm.busy&&s.issue.isNotBlank()&&s.issue !in quietIssues){
            Column(Modifier.fillMaxWidth().padding(horizontal=16.dp)){
                Wh(s.issue,15,Modifier.fillMaxWidth(),bold=true,align=TextAlign.Start)
                Row{
                    if(LOGIN&&"로그인" in s.issue&&!Cloud.signedIn)TextButton({vm.loginSheet=true}){Text("로그인",color=Color.White,fontWeight=FontWeight.Bold)}
                    if(NO_POWER in s.issue)TextButton({Village.heartSheet=true}){Text("배터리 채우기",color=Color.White,fontWeight=FontWeight.Bold)}
                    if("AI 설정" in s.issue)TextButton({vm.keySheet=true}){Text("AI 설정",color=Color.White,fontWeight=FontWeight.Bold)}
                    TextButton(vm::retry,Modifier.testTag("retry")){Text("다시 시도",color=Color.White,fontWeight=FontWeight.Bold)}
                }
            }
        }
        if(vm.notice.isNotEmpty())Wh(vm.notice,14,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=16.dp,vertical=4.dp),align=TextAlign.Start)
        Composer(vm,empty,panel){panel=it}
    }}
    if(panel in listOf("목록","자료"))LessonSheet(vm,panel){panel=""}
    if(panel=="책")BookSheet(vm){panel=""}
}

/** 가르치는 이의 말 앞에는 얼굴이 나온다 */
@Composable internal fun Said(t:Turn?,body:@Composable ()->Unit){
    val k=LocalNight.current
    if(k<0||t?.role=="user")body() else Row(Modifier.fillMaxWidth()){Face(k,Modifier.padding(top=2.dp).size(42.dp));Box(Modifier.weight(1f).padding(start=10.dp)){body()}}
}
@Composable private fun PlanCard(vm:TutorModel,s:Session,p:Plan){
    val options=remember(p){p.rank(vm.data.catalog)}
    val picked=vm.data.catalog.find{it.id==p.choice}
    Column(Modifier.fillMaxWidth().background(soft,round).padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Small(if(s.issue.isEmpty())"맞춤 수업" else "교과 목록에서 추천 · 응답 미완료",blue)
        Heading(p.description,16)
        when{
            p.confirmed->Chip("나의 수업 보기",true){vm.openClasses()}
            picked!=null->{
                Heading(picked.name,16)
                Small(p.units.joinToString(" · ").ifBlank{"핵심 개념 확인 · 대표 문제 연습 · 오답 복습"})
                picked.books.forEach{book->Chip(book,p.book==book){vm.change(s.copy(plan=p.copy(book=if(p.book==book)"" else book)))}}
                Chip("이 수업으로 확정",true,Modifier.testTag("confirm")){vm.enroll()}
            }
            else->{
                if(options.firstOrNull()?.let{!p.matches(it)}==true)Small("같은 학년의 강좌가 없어 다른 학년 예시를 가져왔어요.")
                options.forEachIndexed{i,c->
                    Text(c.name,Modifier.fillMaxWidth().background(Color.White,round).testTag("course$i").clickable{vm.choose(c)}.padding(12.dp),fontSize=15.sp,color=blue)
                }
            }
        }
        if(!p.confirmed)Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            if(p.subject.isBlank())listOf("수학","국어","영어","과학","역사").forEach{v->Chip(v){vm.refine(v)}}
            val time=if(p.minutes==15)30 else 15
            Chip(time.toString()+"분씩으로 변경"){vm.refine("하루 "+time+"분으로 바꿔 주세요.")}
            Chip("기초부터"){vm.refine("기초 개념부터 공부할래요.")}
            Chip("다른 강좌"){vm.refine("다른 강좌를 추천해 주세요.",more=true)}
            Chip("새로 시작"){vm.refine("새 수업을 찾을래요.",reset=true)}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun LessonSheet(vm:TutorModel,title:String,close:()->Unit){
    val s=vm.session
    val pool=vm.data.quizzes
    var quiz by remember{mutableStateOf<Quiz?>(null)}
    var answer by remember(quiz){mutableIntStateOf(-1)}
    var checked by remember(quiz){mutableStateOf(false)}
    ModalBottomSheet(onDismissRequest=close,containerColor=Color.White){
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal=18.dp),contentPadding=PaddingValues(bottom=32.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            item{Heading(if(title=="목록")"대화 목록" else "학습 자료")}
            if(title=="목록"){
                items(vm.book.sessions,key={it.id}){item->
                    Chip(item.name+(if(item.draft.isNotBlank())"  ·  작성 중" else ""),s.id==item.id,Modifier.fillMaxWidth()){vm.open(item);close()}
                }
            }else if(quiz==null){
                item{Small("연습 문항을 골라 대화로 가져가세요. 정답 확인만으로 진도가 바뀌지 않아요.")}
                items(pool.groupBy{it.course}.toList()){pair->
                    Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Heading(pair.first,16)
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            pair.second.forEachIndexed{i,q->Chip((i+1).toString()+"번",q.id in s.scope){
                                vm.change(s.copy(scope=if(q.id in s.scope)s.scope-q.id else s.scope+q.id))
                            }}
                        }
                    }
                }
                item{if(s.scope.isNotEmpty())Chip("고른 문항 풀기",true){quiz=pool.first{it.id in s.scope}}}
            }else item{
                val q=quiz!!
                Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Small(q.unit,blue);Heading(q.question,17)
                    q.choices.forEachIndexed{i,v->Chip(v,i==answer){if(!checked)answer=i}}
                    if(checked){
                        Text((if(answer==q.answer)"정답이에요. " else "다시 살펴봐요. ")+q.explanation)
                        Chip("다음 문항"){quiz=pool.filter{it.id in s.scope}.dropWhile{it!=q}.getOrNull(1)}
                    }else if(answer>=0)Chip("답 확인",true){checked=true;vm.pulse=if(answer==q.answer)5 else 6}
                }
            }
            item{TextButton(close){Text("대화로 돌아가기")}}
        }
    }
}
