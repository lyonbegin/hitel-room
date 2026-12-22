package com.hitel.ssam

// 알림·주간 계획·인쇄 자료, 오늘의 공부·나의 대화·오답 복습 (index.html ssam-reminders, ssam-my-study-route)
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*

// ── 공통 부품 (.rem-card, .time-card, .study-card, .personal-card) ──
@Composable internal fun WebCard(title:String,modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.fillMaxWidth().padding(top=9.dp)){
        Column(Modifier.fillMaxWidth().padding(vertical=13.dp)){
            if(title.isNotEmpty())Para(title,20,28,700,modifier=Modifier.padding(bottom=5.dp))
            content()
        }
        Line3()
    }
}
@Composable internal fun Meta(text:String,modifier:Modifier=Modifier)=Para(text,13,20,400,webMuted,modifier.fillMaxWidth())
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Actions2(modifier:Modifier=Modifier,top:Dp=10.dp,content:@Composable FlowRowScope.()->Unit){
    FlowRow(modifier.fillMaxWidth().padding(top=top,bottom=2.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
// 문항 선택지 (.time-choice, .study-choice, .personal-answer)
@Composable internal fun Answer(text:String,selected:Boolean,enabled:Boolean=true,tag:String="",onClick:()->Unit){
    val shape=RoundedCornerShape(5.dp)
    Box(Modifier.padding(vertical=4.dp).fillMaxWidth().alpha(if(enabled)1f else .5f).heightIn(min=44.dp).clip(shape).background(if(selected)webTint else Color.White)
        .border(1.dp,if(selected)webAccent else Color(0xFFD6D6D6),shape).clickable(enabled=enabled,onClick=onClick).testTag(tag).padding(horizontal=12.dp,vertical=10.dp),
        contentAlignment=Alignment.CenterStart){Para(text,15,22,400,if(selected)Color(0xFF17614E) else webInk)}
}
@Composable internal fun Feedback(title:String,body:String){
    Column(Modifier.padding(top=8.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(10.dp)).padding(14.dp)){
        Para(title,15,22,700);Para(body,15,23)
    }
}
@Composable internal fun Notice(title:String,text:String,onClose:()->Unit){
    AlertDialog(onDismissRequest=onClose,containerColor=Color.White,title={Para(title,20,28,700)},text={Para(text,15,22)},
        confirmButton={TextButton(onClose){Text("확인")}})
}
@Composable internal fun FindBar(value:String,hint:String,onSearch:(String)->Unit){
    var q by remember(value){mutableStateOf(value)}
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
        BasicTextField(q,{q=it.take(60)},Modifier.weight(1f).testTag("find"),singleLine=true,textStyle=webStyle(15,22,400,webInk),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={onSearch(q.trim())}),
            decorationBox={inner->Box(Modifier.fillMaxWidth().height(42.dp).border(1.dp,Color(0xFFBDBDBD),CircleShape).padding(horizontal=16.dp),contentAlignment=Alignment.CenterStart){
                if(q.isEmpty())Word(hint,15,22,400,Color(0xFF777777));inner()
            }})
        Spacer(Modifier.width(7.dp))
        Box(Modifier.size(55.dp,40.dp).clip(CircleShape).background(webAccent).clickable{onSearch(q.trim())}.testTag("find-go"),contentAlignment=Alignment.Center){Word("검색",14,22,600,Color.White)}
    }
}
internal fun TutorModel.subjectBook(subject:Int)=explore.catalog.books[explore.catalog.five.getOrNull(subject)]?.firstOrNull()

// ── 알림 ──
private fun postNotice(context:Context,note:Note){
    if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
    val manager=context.getSystemService(NotificationManager::class.java)
    if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel("study","학습 안내",NotificationManager.IMPORTANCE_DEFAULT))
    val open=android.app.PendingIntent.getActivity(context,0,android.content.Intent(context,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),android.app.PendingIntent.FLAG_IMMUTABLE)
    val builder=if(Build.VERSION.SDK_INT>=26)android.app.Notification.Builder(context,"study") else @Suppress("DEPRECATION") android.app.Notification.Builder(context)
    manager.notify(note.id.hashCode(),builder.setSmallIcon(R.drawable.ic_ssam).setContentTitle(note.title).setContentText(note.desc).setContentIntent(open).setAutoCancel(true).build())
}
// 앱이 열려 있는 동안 30초마다 안내할 것이 있는지 본다 (웹 tick)
@Composable fun ReminderClock(vm:TutorModel){
    val context=LocalContext.current
    LaunchedEffect(Unit){
        while(true){
            val before=vm.demo.inbox.map{it.id}.toSet()
            vm.tick()
            vm.demo.inbox.filter{it.id !in before}.forEach{postNotice(context,it)}
            kotlinx.coroutines.delay(30000)
        }
    }
}

private fun TutorModel.follow(route:String){
    val on=explore.example
    when(route){
        "learning"->openLearning("today")
        "my-study"->if(on)page("my-study") else openLearning("today")
        "weekly-plan"->if(on)page("weekly-plan") else openLearning("plan")
        "my-wrongs"->if(on)page("my-wrongs") else openLearning("records")
        else->page(route)
    }
}

@Composable internal fun Notifications(vm:TutorModel){
    Page(vm,"알림"){
        item{Actions2(top=0.dp){
            BoxBtn("알림 설정"){vm.page("reminder-settings")}
            BoxBtn("주간 계획"){vm.follow("weekly-plan")}
            BoxBtn("인쇄 자료 찾기"){vm.page("print-search")}
            BoxBtn("모두 읽음"){vm.keep(vm.demo.copy(inbox=vm.demo.inbox.map{it.copy(read=true)}))}
        }}
        vm.demo.inbox.forEach{n->
            item(key=n.id){WebCard(n.title){
                val book=if(n.kind=="review")vm.sample(n.ref)?.let{vm.subjectBook(it.subject)} else null
                Row(verticalAlignment=Alignment.Top){
                    if(book!=null){Cover(book.isbn,Modifier.size(52.dp,74.dp),true);Spacer(Modifier.width(12.dp))}
                    Column(Modifier.weight(1f)){
                        Meta((if(n.read)"읽음" else "새 알림")+" · "+dateLabel(n.at))
                        Meta(n.desc)
                        Actions2{BoxBtn("바로 열기",Modifier.testTag("open-note")){
                            vm.keep(vm.demo.copy(inbox=vm.demo.inbox.map{if(it.id==n.id)it.copy(read=true) else it}));vm.follow(n.route)}}
                    }
                }
            }}
        }
        if(vm.demo.inbox.isEmpty())item{Meta("아직 알림이 없어요.")}
    }
}

@Composable private fun FormLabel(text:String)=Para(text,14,22,500,Color(0xFF454545),Modifier.padding(top=14.dp,bottom=6.dp))

@Composable internal fun ReminderSettings(vm:TutorModel){
    val context=LocalContext.current
    var cfg by remember{mutableStateOf(vm.demo.cfg)}
    var result by remember{mutableStateOf("")}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->
        result=if(ok)"알림 권한이 허용됐어요." else "알림 권한이 허용되지 않았어요."
    }
    val example=vm.explore.example
    val days=listOf("월요일","화요일","수요일","목요일","금요일","토요일","일요일")
    val parts=cfg.time.split(":").map{it.toIntOrNull()?:0}
    fun shown(h:Int,m:Int)="%s %02d:%02d".format(if(h<12)"오전" else "오후",(h+11)%12+1,m)
    Page(vm,"알림 설정"){
        item{Meta("설정한 시각이 지나면 앱이 열려 있는 동안 하루 한 번 안내해요. 앱을 닫은 뒤 예약 발송은 지원하지 않습니다.",Modifier.padding(bottom=8.dp))}
        item{
            Column{
                @Composable fun check(label:String,on:Boolean,set:(Boolean)->Unit){
                    Row(Modifier.fillMaxWidth().clickable{set(!on)}.padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
                        CheckBox19(on);Spacer(Modifier.width(10.dp));Para(label,14,22,500,Color(0xFF454545))
                    }
                    Line3()
                }
                check("오늘의 수업",cfg.daily){cfg=cfg.copy(daily=it)}
                if(example){
                    check("주간 계획",cfg.weekly){cfg=cfg.copy(weekly=it)}
                    check("오답 복습",cfg.review){cfg=cfg.copy(review=it)}
                }
                FormLabel("오늘의 수업 시간")
                val shape=RoundedCornerShape(5.dp)
                Row(Modifier.fillMaxWidth().height(44.dp).border(1.dp,webEdge,shape).clip(shape).clickable{
                    TimePickerDialog(context,{_,h,m->cfg=cfg.copy(time="%02d:%02d".format(h,m))},parts[0],parts.getOrElse(1){0},false).show()
                }.testTag("time").padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Word(shown(parts[0],parts.getOrElse(1){0}),16,22);Spacer(Modifier.weight(1f));Icon24("M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2",webInk,17.dp,1.8f)
                }
                if(example){
                    FormLabel("주간 안내 요일")
                    WebSelect(days[(cfg.weekday-1).coerceIn(0,6)],days,Modifier.fillMaxWidth(),44.dp,webEdge,16){cfg=cfg.copy(weekday=days.indexOf(it)+1)}
                }
                Wide("설정 저장",Modifier.padding(top=4.dp)){
                    vm.keep(vm.demo.copy(cfg=cfg))
                    val before=vm.demo.inbox.map{it.id}.toSet()
                    vm.tick();vm.demo.inbox.filter{it.id !in before}.forEach{postNotice(context,it)};vm.back()}
            }
        }
        item{Actions2{
            BoxBtn("알림 권한 요청"){
                if(Build.VERSION.SDK_INT>=33&&context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                else result=if(context.getSystemService(NotificationManager::class.java).areNotificationsEnabled())"알림 권한이 허용됐어요." else "알림 권한이 허용되지 않았어요."
            }
            BoxBtn("안내 미리보기",Modifier.testTag("preview-note")){
                val c=vm.latestStudy()
                val note=Note("preview:${System.currentTimeMillis()}","preview","오늘의 수업 안내 예시",c?.title?:"진행 중인 수업 없음","my-study","",System.currentTimeMillis())
                vm.keep(vm.demo.copy(inbox=listOf(note)+vm.demo.inbox));postNotice(context,note);vm.back()
            }
        }}
        item{Meta("기기의 알림 설정에 따라 알림 표시가 달라집니다.")}
    }
    if(result.isNotEmpty())Notice("알림 권한",result){result=""}
}

@Composable internal fun WeeklyPlanPage(vm:TutorModel){
    val plan=vm.plan();val start=monday()
    Page(vm,"주간 학습 계획"){
        item{Meta("${localDay(start)} 시작 · 미완료 ${plan.count{!it.checked}}개")}
        plan.forEachIndexed{i,d->
            item(key=i){WebCard("${Week.days[i]}요일 · ${localDay(start.plusDays(i.toLong()))}"){
                val c=vm.sample(d.course)?:vm.samples.first()
                Meta(c.title+" · "+if(d.checked)"계획 확인 완료" else "계획 미확인")
                Actions2{
                    BoxBtn("수업 열기"){vm.study(c.id)}
                    BoxBtn(if(d.checked)"확인 취소" else "계획 확인",Modifier.testTag("check$i")){vm.togglePlan(i)}
                }
            }}
        }
    }
}

// ── 인쇄 자료 ──
private class Print(val id:String,val code:String,val sample:Sample,val unit:Unit_)
private fun TutorModel.prints()=samples.flatMap{c->c.units.mapIndexed{i,u->Print(c.id+":"+i,"SS-"+c.id.uppercase()+"-"+"%02d".format(i+1),c,u)}}

@Composable internal fun PrintSearch(vm:TutorModel){
    val x=vm.explore
    val q=x.printQuery.lowercase()
    val match=vm.prints().filter{(it.code+" "+it.sample.title+" "+it.unit.name+" "+it.id).lowercase().contains(q)}
    Page(vm,"인쇄 자료 찾기"){
        item{Meta("인쇄물의 수업 번호, 단원명으로 찾으세요.")}
        item{FindBar(x.printQuery,"예: SS-MATH-POWERS-02"){x.printQuery=it}}
        item{Meta("${match.size}개 예시 자료")}
        match.forEach{v->
            item(key=v.id){WebCard(v.code){
                Meta(v.sample.title+" · "+v.unit.name)
                Actions2{BoxBtn("인쇄 자료 열기",Modifier.testTag("print-open")){x.printId=v.id;vm.page("print-lesson")}}
            }}
        }
    }
}

private const val WEB_LESSON="https://lyonbegin.github.io/hitel-room/education/ssam-demo/home-review/?lesson="
@Composable internal fun PrintLesson(vm:TutorModel){
    val x=vm.explore;val context=LocalContext.current;val uri=LocalUriHandler.current
    val v=vm.prints().find{it.id==x.printId}
    if(v==null){
        Page(vm,"자료를 찾을 수 없어요"){
            item{Meta("수업 번호를 다시 확인해 주세요.")}
            item{Actions2{BoxBtn("번호 다시 입력"){vm.back()}}}
        }
        return
    }
    Page(vm,"인쇄 자료"){
        item{Actions2(top=0.dp){
            BoxBtn("인쇄 / PDF 저장"){printSheet(context,v.code,v.sample.title,v.code+" · "+v.unit.name+" · 창작 예시",listOf(v.unit.question to v.unit.choices),listOf(""))}
            BoxBtn("해당 단원 열기",Modifier.testTag("print-study")){
                if(x.example)vm.study(v.sample.id)
                else x.material=Material(v.sample.title+" · "+v.code,vm.subjectOf(v.sample),v.unit.name,listOf(listOf(v.unit.question)+v.unit.choices))
            }
        }}
        item{
            val shape=RoundedCornerShape(8.dp)
            Column(Modifier.padding(top=8.dp).fillMaxWidth().border(1.dp,Color(0xFFD5D5D5),shape).padding(16.dp)){
                Para(v.sample.title,20,28,700)
                Meta(v.code+" · "+v.unit.name+" · 창작 예시",Modifier.padding(bottom=4.dp))
                Line3()
                Column(Modifier.padding(vertical=12.dp)){
                    Para(v.unit.question,15,22,700)
                    v.unit.choices.forEachIndexed{i,a->Para("${i+1}) $a",15,22)}
                }
                Meta("수업 번호를 자료 찾기에 입력하면 같은 단원을 열 수 있어요.")
                Box(Modifier.heightIn(min=28.dp).clickable{uri.openUri(WEB_LESSON+v.code+"#print-lesson")},contentAlignment=Alignment.CenterStart){Para("이 인쇄 자료 연결",15,22)}
            }
        }
    }
}

// ── 오늘의 공부·대화·오답 ──
@Composable internal fun MyStudy(vm:TutorModel){
    val c=vm.latestStudy()
    val thread=vm.book.sessions.firstOrNull{it.turns.isNotEmpty()}
    Page(vm,"오늘의 내 공부",onBack={vm.toPage("my-class")}){
        item{Meta(dateLabel(System.currentTimeMillis())+" · 진행 중인 학습")}
        item{
            if(c!=null)WebCard(c.title){
                val n=vm.state(c.id).answers.size
                Meta("목표 · "+c.goal)
                Meta("남은 분량 ${c.units.size-n}문항 · ${c.units.getOrElse(n){c.units.last()}.name}")
                Actions2{
                    if(thread!=null)BoxBtn("마지막 질문 이어서"){vm.open(thread)} else BoxBtn("예시 문제 풀기",Modifier.testTag("continue")){vm.study(c.id)}
                    BoxBtn("오늘 요약"){vm.page("study-summary")}
                }
            }else Meta("진행 중인 예시 수업이 없습니다.",Modifier.padding(top=12.dp))
        }
        item{Actions2{
            BoxBtn("나의 대화"){vm.page("my-dialogues")}
            BoxBtn("오답 복습"){vm.page("my-wrongs")}
        }}
    }
}

@Composable internal fun StudySummary(vm:TutorModel){
    val c=vm.latestStudy()
    Page(vm,"오늘의 학습 요약"){
        item{WebCard(c?.title?:"학습 기록"){
            Meta(if(c!=null)"푼 문항 ${vm.state(c.id).answers.size}개 · 남은 문항 ${c.units.size-vm.state(c.id).answers.size}개" else "진행 중인 수업 없음")
            Actions2{
                BoxBtn("오답 보기"){vm.page("my-wrongs")}
                BoxBtn("내 수업으로"){vm.page("my-class")}
            }
        }}
    }
}

@Composable internal fun Dialogues(vm:TutorModel){
    val logs=vm.book.sessions.filter{it.turns.isNotEmpty()}
    val examples=if(vm.explore.example)vm.samples.filter{vm.state(it.id).answers.isNotEmpty()}.take(3) else emptyList()
    Page(vm,"나의 대화",onBack={vm.toPage("my-class")}){
        item{Meta("최근 질문과 자료 출처를 확인하세요.")}
        logs.forEach{s->
            item(key=s.id){WebCard(s.name){
                Meta((s.plan?.subject?.ifEmpty{null}?:"자유 질문")+(if(s.date.isNotEmpty())" · "+s.date else "")+" · 1:1 쌤")
                Para(s.turns.firstOrNull{it.role=="user"}?.text?.ifEmpty{null}?:"사진 질문",15,22)
                Actions2{BoxBtn("대화 열기"){vm.open(s)}}
            }}
        }
        examples.forEach{c->
            item(key="ex-"+c.id){WebCard(c.title){
                val u=c.units.first();val at=vm.state(c.id).lastAt
                Meta(vm.subjectOf(c)+" · "+dateLabel(if(at>0)at else System.currentTimeMillis())+" · 예시 대화")
                Para(u.question,15,22);Para(u.explanation,15,22)
                Actions2{BoxBtn("대화 열기"){vm.open(Session(name=c.title,draft=Material(c.title,vm.subjectOf(c),u.name,listOf(listOf(u.question)+u.choices)).text()))}}
            }}
        }
        if(logs.isEmpty()&&examples.isEmpty())item{Meta("아직 저장된 대화가 없어요.",Modifier.padding(top=12.dp))}
    }
}

@Composable internal fun Wrongs(vm:TutorModel){
    val x=vm.explore
    val reviews=vm.demo.reviews
    val list=vm.wrongList().filter{x.wrongFilter=="전체"||(x.wrongFilter=="해결")==(reviews[it.id]?.resolved==true)}
    Page(vm,"오답 복습",onBack={vm.toPage("my-class")}){
        item{Meta("예시 학습과 복습 기록")}
        item{Pills(listOf("전체","미해결","해결"),x.wrongFilter,Modifier.padding(top=12.dp)){x.wrongFilter=it}}
        list.forEach{w->
            item(key=w.id){WebCard(w.title){
                Meta(w.subject+" · "+dateLabel(w.at)+" · "+w.source+" · "+(if(reviews[w.id]?.resolved==true)"해결" else "미해결"))
                Actions2{BoxBtn(if(w.available)"문항 복습" else "원문 확인",Modifier.testTag(if(w.available)"review" else "source")){vm.openWrong(w.id)}}
            }}
        }
        if(list.isEmpty())item{Meta("해당 오답이 없어요.",Modifier.padding(top=12.dp))}
    }
}

// 개념 그림 (viewBox 300×110)
@Composable private fun Figure(course:String){
    val graph=course in listOf("math-powers","math-log")
    if(!graph&&course!="science-cell")return
    val axes=remember{webPath("M25 85H275M65 100V12")}
    val curve=remember{webPath("M30 85Q115 84 160 63T260 12")}
    val shape=RoundedCornerShape(5.dp)
    Box(Modifier.padding(top=18.dp).fillMaxWidth().background(Color(0xFFFAFAFA),shape).border(1.dp,line3,shape).padding(1.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.size(if(graph)57.dp else 164.dp,if(graph)21.dp else 60.dp)){
            val k=size.height/110f
            val dx=(size.width-300f*k)/2
            drawContext.canvas.save();drawContext.canvas.translate(dx,0f)
            scale(k,k,Offset.Zero){
                if(graph){
                    drawPath(axes,Color(0xFF929AAC),style=Stroke(1.5f))
                    drawPath(curve,webAccent,style=Stroke(3f))
                }else{
                    drawOval(Color(0xFFE4F1E9),Offset(80f,16f),Size(140f,78f));drawOval(Color(0xFF41865A),Offset(80f,16f),Size(140f,78f),style=Stroke(1.5f))
                    drawCircle(Color(0xFFB5B5E7),17f,Offset(150f,55f));drawCircle(webAccent,17f,Offset(150f,55f),style=Stroke(1.5f))
                }
            }
            drawContext.canvas.restore()
        }
    }
}

@Composable internal fun ReviewItem(vm:TutorModel){
    val x=vm.explore
    val w=vm.wrongList().find{it.id==vm.demo.current&&it.available}
    val c=w?.let{vm.sample(it.course)}
    if(w==null||c==null){
        // 답을 고쳐 목록에서 빠진 경우에도 같은 문항을 계속 보여준다
        val parts=vm.demo.current.split(":")
        val s=vm.sample(parts[0])
        if(s==null){Fallback(vm);return}
        ReviewBody(vm,x,s,parts.getOrNull(1)?.toIntOrNull()?:0)
    }else ReviewBody(vm,x,c,w.index)
}
@Composable private fun ReviewBody(vm:TutorModel,x:Explore,c:Sample,index:Int){
    val u=c.units.getOrElse(index){c.units.first()}
    val id=c.id+":"+index
    val done=vm.demo.reviews[id]
    val subject=vm.subjectOf(c)
    Page(vm,"오답 문항 복습",onBack={vm.toPage("my-wrongs")}){
        item{Meta("$subject · 예시 수업 · ${u.name}")}
        item{Figure(c.id)}
        item{WebCard(u.question){
            u.choices.forEachIndexed{i,v->Answer(v,x.choice==i,tag="choice$i"){x.choice=i;x.checked=false}}
            if(x.checked)Meta((if(x.choice==u.answer)"정답이에요. 해결로 표시했어요. " else "다시 살펴봐요. ")+u.explanation,Modifier.padding(top=4.dp))
            if(done!=null)Meta("최근 복습 · "+dateLabel(done.at)+" · "+(if(done.resolved)"해결" else "미해결"))
            Actions2{
                BoxBtn("답 확인",Modifier.testTag("check"),enabled=x.choice>=0){
                    vm.keep(vm.demo.copy(reviews=vm.demo.reviews+(id to Checked(x.choice==u.answer,x.choice,System.currentTimeMillis()))));x.checked=true}
                BoxBtn("이 문항으로 1:1 쌤"){vm.open(Session(name=c.title,draft=Material(c.title,subject,u.name,listOf(listOf(u.question)+u.choices)).text()))}
            }
        }}
    }
}

@Composable internal fun Fallback(vm:TutorModel){
    var message by remember{mutableStateOf(false)}
    Page(vm,"자료를 열 수 없어요",onBack={vm.toPage("my-wrongs")}){
        item{WebCard("원문 연결 확인"){
            Meta("이 예시 문항의 원문 자료가 아직 연결되지 않았습니다. 기존 학습 기록은 유지됩니다.")
            Actions2{
                BoxBtn("원문 다시 시도"){message=true}
                BoxBtn("일반 연습 열기",Modifier.testTag("general")){vm.study("math-powers")}
            }
        }}
    }
    if(message)Notice("원문 연결 상태","원문 연결이 아직 준비되지 않았어요. 일반 연습을 이용할 수 있어요."){message=false}
}
