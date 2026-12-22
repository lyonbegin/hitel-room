package com.hitel.ssam

// 웹 '나의 수업' (home-review/learning.js, learning.css)의 화면
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import com.google.gson.Gson
import kotlinx.coroutines.delay
import java.time.LocalDate

private val navyText=Color(0xFF353B83)
private val soft2=Color(0xFF5E6764)
private val cardEdge=Color(0xFFE1E6E4)
private val lavender=Color(0xFFEDEDFB)
private val subjectOrder=listOf("수학","영어","국어","과학","사회","정보")
private val labels=listOf("today" to "오늘의 수업","teachers" to "내 쌤들","plan" to "학습 계획","records" to "학습 기록",
    "review" to "오답 및 복습","notes" to "대화 및 메모","reports" to "부모 일일 보고")
private val styles=listOf("한 번에 한 질문","그림과 예시 중심","개념부터 천천히","응용문제 중심")
private val blobPath=webPath("M5 23C2 9 13 6 21 9C32 0 44 7 42 19C51 30 41 43 30 41C19 49 9 41 10 36C3 35 0 28 5 23Z")
private val facePath=webPath("M17 21v3m12-3v3m-9 6q3 3 6 0")

private fun dateText(d:String)=LocalDate.parse(d).let{"${it.monthValue}월 ${it.dayOfMonth}일"}
private fun validDay(s:String)=runCatching{LocalDate.parse(s)}.isSuccess

@Composable private fun LText(text:String,size:Int,line:Int,weight:Int=400,color:Color=webInk,modifier:Modifier=Modifier)=Para(text,size,line,weight,color,modifier)
@Composable private fun Muted(text:String,modifier:Modifier=Modifier){LText(text,13,21,400,soft2,modifier.padding(vertical=5.dp))}
@Composable private fun H3(text:String){LText(text,16,24,700,modifier=Modifier.padding(top=14.dp,bottom=5.dp))}
@Composable private fun H2(text:String,trailing:@Composable ()->Unit={}){
    Row(Modifier.fillMaxWidth().padding(top=20.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
        LText(text,18,27,700,modifier=Modifier.weight(1f));trailing()
    }
}
@Composable private fun LCard(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.padding(top=10.dp,bottom=4.dp).fillMaxWidth().border(1.dp,cardEdge,RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp)).background(Color.White).padding(17.dp),content=content)
}
@Composable private fun LLine(a:String,b:String){
    Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
        LText(a,14,21,700,modifier=Modifier.weight(1f))
        LText(b,14,21,400,Color(0xFF565E5E),Modifier.widthIn(max=230.dp))
    }
}
@Composable private fun LLink(text:String,modifier:Modifier=Modifier,onClick:()->Unit){
    Box(modifier.heightIn(min=42.dp).clickable(onClick=onClick),contentAlignment=Alignment.Center){Word(text,14,21,600,webAccent)}
}
@Composable private fun Solid(text:String,modifier:Modifier=Modifier,onClick:()->Unit){
    Box(modifier.heightIn(min=45.dp).clip(RoundedCornerShape(9.dp)).background(webAccent).clickable(onClick=onClick).padding(horizontal=14.dp,vertical=10.dp),
        contentAlignment=Alignment.Center){Word(text,14,21,600,Color.White)}
}
@Composable private fun Pale(text:String,modifier:Modifier=Modifier,onClick:()->Unit){
    Box(modifier.heightIn(min=45.dp).clip(RoundedCornerShape(9.dp)).background(lavender).clickable(onClick=onClick).padding(horizontal=14.dp,vertical=10.dp),
        contentAlignment=Alignment.Center){Word(text,14,21,600,Color(0xFF454A9E))}
}
@Composable private fun Face(subject:String){
    val tone=maxOf(0,subjectOrder.indexOf(subject))
    val back=listOf(0xFFF2EFFF,0xFFFFF2DD,0xFFFFEFF4,0xFFDEF4F3,0xFFE5F0FF,0xFFE5F0FF)[tone]
    val color=listOf(0xFF6154AD,0xFFC77728,0xFFB74774,0xFF197F82,0xFF3C6AB7,0xFF3C6AB7)[tone]
    Box(Modifier.size(42.dp).background(Color(back),RoundedCornerShape(15.dp)).padding(2.dp),contentAlignment=Alignment.TopCenter){
        // 웹에서 실제로 그려지는 크기(23px)
        Canvas(Modifier.size(23.dp)){
            val k=size.width/48f
            scale(k,k,Offset.Zero){
                drawPath(blobPath,Color(color))
                drawPath(facePath,Color.White,style=Stroke(3f,cap=StrokeCap.Round))
                drawCircle(Color(0xFFC5EC79),6f,Offset(39f,9f))
            }
        }
    }
}
@Composable private fun Who(teacher:String,subject:String,info:String,modifier:Modifier=Modifier,onClick:()->Unit){
    Row(modifier.clickable(onClick=onClick),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Face(subject)
        Column{
            Row(verticalAlignment=Alignment.Bottom){Word(teacher+"쌤",16,24,700);Word(" · "+subject,14,21)}
            LText(info,13,20,400,Color(0xFF626866))
        }
    }
}
@Composable private fun Badge(row:LessonRow){
    val text=if(row.done)"완료" else if(row.review)"복습 필요" else if(row.status=="waiting")"답변 대기" else "시작 전"
    val color=if(row.done)Color(0xFF006554) else if(row.review)Color(0xFF954D0B) else Color(0xFF5D4E9B)
    val back=if(row.done)Color(0xFFE2F6ED) else if(row.review)Color(0xFFFFF0DD) else Color(0xFFF1EFFB)
    Box(Modifier.background(back,RoundedCornerShape(20.dp)).padding(horizontal=9.dp,vertical=4.dp)){Word(text,12,18,600,color)}
}
@Composable private fun Select(value:String,options:List<String>,label:String,onPick:(String)->Unit){
    var open by remember{mutableStateOf(false)}
    Box(Modifier.padding(vertical=6.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=44.dp).border(1.dp,Color(0xFFCBD6D3),RoundedCornerShape(8.dp)).clickable{open=true}.padding(horizontal=12.dp)
            .semantics{contentDescription=label},verticalAlignment=Alignment.CenterVertically){
            Word(value,14,21);Spacer(Modifier.weight(1f));Word("⌄",14,21,600,soft2)
        }
        DropdownMenu(open,{open=false},containerColor=Color.White){options.forEach{o->DropdownMenuItem({Word(o,14,21)},{open=false;onPick(o)})}}
    }
}
@Composable private fun Input(value:String,onChange:(String)->Unit,tag:String,lines:Int=1,hint:String=""){
    BasicTextField(value,{onChange(it.take(if(lines>1)1000 else 110))},Modifier.fillMaxWidth().padding(vertical=6.dp).testTag(tag),
        textStyle=webStyle(14,21,400,webInk),minLines=lines,singleLine=lines==1,
        decorationBox={inner->Box(Modifier.fillMaxWidth().heightIn(min=if(lines>1)95.dp else 44.dp).border(1.dp,Color(0xFFCBD6D3),RoundedCornerShape(8.dp)).padding(10.dp),
            contentAlignment=if(lines>1)Alignment.TopStart else Alignment.CenterStart){if(value.isEmpty())LText(hint,14,21,400,Color(0xFF8A8A8A));inner()}})
}

@Composable private fun Days(date:String,selected:String,rows:(String)->List<LessonRow>,onPick:(String)->Unit){
    val monday=Week.add(date,-Week.dow(date).toLong())
    Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
        Week.days.forEachIndexed{i,name->
            val d=Week.add(monday,i.toLong())
            val on=d==selected
            val list=rows(d)
            val color=if(on)Color.White else webInk
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if(on)webAccent else Color.Transparent).clickable{onPick(d)}.padding(top=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Word(name,12,18,400,color);Word(LocalDate.parse(d).dayOfMonth.toString(),15,22,700,color)
                Box(Modifier.height(15.dp)){Word(if(list.isNotEmpty()&&list.all{it.done})"✓" else if(list.isNotEmpty())"•" else "",12,14,700,color)}
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Learn(vm:TutorModel){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ssam_extra",0)}
    val gson=remember{Gson()}
    val g=vm.learnGroup
    var hub by remember(g){mutableStateOf(if(g==0)loadHub(context) else Hub())}
    var tick by remember{mutableIntStateOf(0)}
    var filter by rememberSaveable{mutableStateOf("전체")}
    var menu by remember{mutableStateOf(false)}
    var toast by remember{mutableStateOf("")}
    LaunchedEffect(toast){if(toast.isNotEmpty()){delay(2500);toast=""}}
    fun change(block:Hub.()->Unit){
        val next=gson.fromJson(gson.toJson(hub),Hub::class.java);next.block();hub=next
        if(g==0)saveHub(context,next)
    }
    val rooms=remember{prefs.getString("together",null)?.let{gson.fromJson(it,Rooms::class.java)}?.rooms.orEmpty()}
    val roomKeys=rooms.map{it.course.index}.filter{it in webCourses.indices}.map(::webKey)
    LaunchedEffect(roomKeys){if(g==0)roomKeys.forEach{vm.addCourse(webNumber(it)!!)}}

    // 용돈 약속 (웹 weekly)
    val missionKey="mission-$g"
    var mission by remember(g){mutableStateOf(
        prefs.getString(missionKey,null)?.let{gson.fromJson(it,MissionState::class.java)}?:if(g>0)Week.sample(g) else null)}
    fun saveMission(m:MissionState){mission=m;prefs.edit().putString(missionKey,gson.toJson(m)).apply()}
    LaunchedEffect(g){
        val m=mission?:return@LaunchedEffect
        val next=m.copyDeep();Week.sync(next)
        if(gson.toJson(next)!=gson.toJson(m)||g>0&&!prefs.contains(missionKey))saveMission(next)
    }
    val m=mission
    fun missionId(key:String)=webNumber(key)?:m?.linked?.indexOf(key)?.takeIf{it>=0}?.plus(6)?:-1
    val contracted=m!=null&&m.phase in listOf("active","warm","paused","won","lost")
    val date=if(g>0&&m!=null)Week.add(m.week,m.day.toLong()) else today()

    // 내 수업 목록
    val classes=vm.book.classes
    fun enrollment(key:String)=classes.find{it.course.id==key}?:webNumber(key)?.let(::webEnrollment)
    val roster:List<String> = if(g>0)m?.plan?.ids.orEmpty().filter{it in webCourses.indices}.map(::webKey)
        else (classes.map{it.course.id}+roomKeys).distinct()
    fun bound(key:String)=m!=null&&missionId(key) in m.plan.ids&&m.phase in listOf("pending","warm","active","paused")

    fun unitName(t:Task)=if(m?.plan?.source=="learning")"개 목표" else when(t.id){1->"단어";2->"지문";else->"문제"}
    fun rowOf(e:Enrollment,day:Day,linked:Boolean,plan:DayPlan?):LessonRow{
        val n=webNumber(e.course.id)
        val talked=vm.book.sessions.any{it.id==day.thread&&it.turns.isNotEmpty()}
        val r=day.report
        val status=if(day.done)"done" else if(r.progress>0||r.feedback.isNotBlank()||talked)"waiting" else "new"
        val previous=e.days.filter{it.date<day.date}.maxByOrNull{it.date}?.report
        val request=when{
            plan?.goal?.isNotBlank()==true->"오늘 정한 목표를 함께 시작해 볼까요?"
            previous?.next?.isNotBlank()==true->"지난 수업에 이어 "+previous.next+"부터 살펴볼까요?"
            else->n?.let{webCourses[it].question}?:(day.goal+"부터 함께 살펴볼까요?")
        }
        return LessonRow(e.course.id,day.date,missionId(e.course.id),e.plan.teacher,e.course.subject,e.course.name,e.plan.book,status,
            day.goal,request,if(day.done)"" else r.question,r.feedback,r.next,if(r.progress>0&&!day.done)"${r.progress} / ${day.quantity}" else "",
            linked,r.status=="review",day.thread,day)
    }
    fun todayRows():List<LessonRow>{
        if(g>0){
            val state=m?:return emptyList()
            if(state.phase !in listOf("active","won","lost"))return emptyList()
            return roster.flatMap{key->
                val id=missionId(key);val c=webCourses[id]
                Week.roll(state).filter{it.due==state.day&&it.id==id}.map{t->
                    val special=t.n>0&&!t.done&&id==0
                    val teacher=webEnrollment(id).plan.teacher
                    LessonRow(key,date,id,teacher,c.subject,c.title,c.book,if(t.done)"done" else if(t.n>0)"waiting" else "new",
                        if(special)"등비수열의 공비 확인과 응용" else c.goal,if(special)"어제 어려웠던 공비를 다시 살펴볼까요? 마지막 응용 문제 하나가 남았어요." else c.question,
                        "","","",if(t.n>0&&!t.done)"${t.n} / ${t.qty}${unitName(t)}" else "${t.qty}${unitName(t)}",true,false,"",null)
                }
            }
        }
        val inWeek=m!=null&&m.phase in listOf("active","won","lost")&&date==Week.add(m.week,m.day.toLong())
        val assigned=if(inWeek)Week.roll(m!!).filter{it.due==m.day} else emptyList()
        return roster.mapNotNull{key->
            if(key in hub.paused)return@mapNotNull null
            val e=enrollment(key)?:return@mapNotNull null
            val id=missionId(key)
            val matched=assigned.any{it.id==id}
            val promised=inWeek&&id in m!!.plan.ids&&Week.roll(m).any{it.id==id&&(it.day==m.day||it.due==m.day)}
            if(!matched&&promised)return@mapNotNull null
            val plan=hub.plans[date+"_"+key]
            if(!matched&&plan?.rest==true)return@mapNotNull null
            val stored=e.days.find{it.date==date}
            val day=stored?:e.day(date).let{d->if(plan?.goal?.isNotBlank()==true)d.copy(goal=plan.goal) else d}
            rowOf(e,day,matched,plan)
        }
    }
    val rows=todayRows()
    fun history():List<LessonRow>{
        if(g>0)return rows
        val past=classes.flatMap{e->e.days.filter{it.date!=date}.map{rowOf(e,it,false,hub.plans[it.date+"_"+e.course.id])}}
        return (rows+past).sortedByDescending{it.date}
    }
    val ids=roster
    val doneCount=rows.count{it.done}

    val parts=vm.learn.split("\n")
    val view=parts[0]
    val arg=parts.getOrElse(1){""}
    fun go(to:String,value:String=""){vm.learn=if(value.isEmpty())to else to+"\n"+value;menu=false}
    val back=if(view=="teacher")"teachers" else if(view in listOf("result","review","reports","notes","dialogues"))"records" else "today"
    BackHandler(view!="today"){go(back)}

    fun start(row:LessonRow,extra:Boolean=false){
        if(g>0){vm.open(Session(name=row.title));return}
        if(extra){vm.open(Session(name=row.title+" 복습"));return}
        val e=enrollment(row.key)?:return
        webNumber(row.key)?.let{vm.addCourse(it)}
        if(e.days.none{it.date==today()})row.day?.let{vm.updateDay(row.key,it)}
        vm.lesson(vm.book.classes.first{it.course.id==row.key})
    }
    fun add(n:Int){
        vm.addCourse(n);change{paused.remove(webKey(n))};go("teacher",webKey(n))
    }
    fun toMission(page:String="missions"){vm.openMission(g,page)}

    // 부모 일일 보고 (허용한 항목만)
    fun daily():Daily?{
        if(rows.isEmpty())return null
        val grouped=rows.map{it.subject}.distinct().map{subject->
            val list=rows.filter{it.subject==subject}
            Mark(subject,if(list.all{it.done})"학습 목표를 마쳤어요." else if(list.any{it.review})"핵심 개념을 다시 확인할 예정이에요."
                else if(list.any{it.status=="waiting"})"마지막 응답을 기다리고 있어요." else "오늘 공부를 준비했어요.")
        }
        val prior=hub.reports[Week.add(date,-1)]
        val pending=rows.filter{!it.done}.map{it.subject}.distinct()
        val monday=Week.add(date,-Week.dow(date).toLong())
        val previous=hub.reports.values.count{it.date>=monday&&it.date<date&&it.completed==it.count}
        return Daily(date,prior?.let{if(it.completed==it.count)"달성" else "${it.completed} / ${it.count} 완료"}?:"기록 없음",
            if(pending.isNotEmpty())pending.joinToString(" · ")+" 남은 목표 확인" else "다음 목표 준비",grouped,rows.size,doneCount,
            if(contracted&&m!!.week==monday)Week.daysDone(m) else previous+if(doneCount==rows.size)1 else 0,
            m?.let{Week.total(Week.approved(it))}?:0)
    }
    val report=daily()
    LaunchedEffect(report?.let{gson.toJson(it)}){
        if(g==0&&report!=null&&gson.toJson(hub.reports[report.date])!=gson.toJson(report))change{reports[report.date]=report}
    }

    // ---------- 조각 ----------
    @Composable fun who(row:LessonRow)=Who(row.teacher,row.subject,row.title){go("teacher",row.key)}
    @Composable fun TaskCard(row:LessonRow){
        LCard{
            Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){who(row)};Badge(row)}
            val speech=row.pending.ifBlank{if(row.done||row.status=="waiting")row.feedback.ifBlank{row.request} else row.request}
            LText(speech,15,24,400,modifier=Modifier.padding(top=9.dp,bottom=5.dp).fillMaxWidth()
                .background(Color(0xFFF5F7F6),RoundedCornerShape(topStart=3.dp,topEnd=14.dp,bottomEnd=14.dp,bottomStart=14.dp)).padding(12.dp))
            Muted((if(row.linked)"약속 연계 · " else "")+row.goal+(if(row.info.isNotEmpty())" · "+row.info else ""))
            Row(Modifier.padding(top=2.dp).fillMaxWidth()){
                if(row.done)Pale("수업 결과 보기"){go("result",row.uid)}
                else Solid(if(row.status=="waiting")"이어서 답하기" else row.teacher+"쌤과 수업하기",Modifier.weight(1f).testTag("lesson")){start(row)}
            }
        }
    }
    @Composable fun Picker(){
        webCourses.forEachIndexed{n,c->
            val key=webKey(n)
            if(key !in ids){
                Row(Modifier.fillMaxWidth().padding(vertical=3.dp).padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Who(webEnrollment(n).plan.teacher,c.subject,c.title){go("teacher",key)}}
                    Pale("선택",Modifier.testTag("add$n")){if(g>0)go("teacher",key) else add(n)}
                }
                HorizontalDivider(thickness=1.dp,color=Color(0xFFEEEEEE))
            }
        }
        if(g==0)LLink("전체 쌤 찾기 ›"){vm.navigate(Screen.Home)}
    }
    @Composable fun Summary(){
        Column(Modifier.fillMaxWidth().background(lavender,RoundedCornerShape(18.dp)).padding(start=16.dp,end=16.dp,top=18.dp,bottom=12.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Word(dateText(date)+" · "+Week.days[Week.dow(date)]+"요일",13,20,400,navyText)
                    Word("오늘의 수업",21,30,700,navyText,Modifier.padding(vertical=2.dp))
                }
                Word(if(rows.isNotEmpty())"$doneCount / ${rows.size} 완료" else "목표 없음",14,21,700,navyText)
            }
            Box(Modifier.padding(vertical=12.dp).fillMaxWidth().height(6.dp).background(Color(0xFFCCE7DD),RoundedCornerShape(6.dp))){
                if(rows.isNotEmpty())Box(Modifier.fillMaxWidth(doneCount.toFloat()/rows.size).fillMaxHeight().background(webAccent,RoundedCornerShape(6.dp)))
            }
            Days(date,date,{d->history().filter{it.date==d}}){go("plan",it)}
        }
    }
    @Composable fun TodayView(){
        Summary()
        val late=if(m?.phase=="active")Week.roll(m).filter{it.due<m.day&&!it.done} else emptyList()
        if(late.isNotEmpty())LCard{LLine("보충할 목표","${late.size}개");LLink("보충 일정 정하기"){go("plan")}}
        if(rows.isNotEmpty()){
            H2("쌤의 메시지"){LLink("내 쌤들 ›"){go("teachers")}}
            rows.sortedBy{listOf("waiting","new","done").indexOf(it.status)}.forEach{TaskCard(it)}
        }else if(ids.isNotEmpty()){
            LCard{H3("오늘 예정된 목표가 없어요");Muted("쉬는 날이거나 수업이 일시정지된 상태예요.")}
            LLink("학습 계획 보기"){go("plan")}
        }else{
            LCard{H3("어떤 쌤과 시작할까요?");Muted("쌤을 선택하면 오늘의 목표와 수업을 한곳에서 볼 수 있어요.")}
            Picker()
        }
        if(m?.phase=="active")LCard{LLine("용돈미션 · 이번 주","${Week.daysDone(m)}일 달성");LLink("용돈 약속 보기 ›"){toMission()}}
    }
    fun stateOf(key:String):String{
        val e=enrollment(key)!!
        if(key in hub.paused)return "일시정지"
        if(e.plan.units.isNotEmpty()&&e.days.count{it.done}>=e.plan.units.size)return "완료"
        return if(history().any{it.key==key&&it.status!="new"})"진행 중" else "시작 전"
    }
    @Composable fun CourseCard(key:String){
        val e=enrollment(key)!!
        val row=rows.find{it.key==key}
        val last=history().firstOrNull{it.key==key&&it.feedback.isNotBlank()}
        LCard{
            Who(e.plan.teacher,e.course.subject,e.course.name){go("teacher",key)}
            Muted(listOf(stateOf(key),if(key in roomKeys)"함께 수강" else "",if(bound(key))"용돈 약속 연계" else "").filter{it.isNotEmpty()}.joinToString(" · "))
            Muted(row?.pending?.ifBlank{null}?:row?.feedback?.ifBlank{null}?:last?.feedback?:row?.request?:"다음 수업 준비 중")
            LLink("수업 상세 보기 ›"){go("teacher",key)}
        }
    }
    @Composable fun TeachersView(){
        FlowRow(horizontalArrangement=Arrangement.spacedBy(2.dp)){
            listOf("전체","진행 중","시작 전","일시정지","완료","함께").forEach{s->
                Box(Modifier.heightIn(min=42.dp).clip(RoundedCornerShape(20.dp)).background(if(s==filter)webTint else Color.Transparent).clickable{filter=s}.padding(horizontal=12.dp),
                    contentAlignment=Alignment.Center){Word(s,14,21,600,webAccent)}
            }
        }
        val items=ids.filter{enrollment(it)!=null&&(filter=="전체"||(if(filter=="함께")it in roomKeys else stateOf(it)==filter))}
        items.forEach{CourseCard(it)}
        if(items.isEmpty())Muted("해당하는 쌤이 없어요.")
        H2("쌤 추가하기")
        Picker()
    }
    @Composable fun TeacherView(){
        val e=enrollment(arg)
        if(e==null){TeachersView();return}
        val n=webNumber(arg)
        if(arg !in ids){
            LCard{
                Who(e.plan.teacher,e.course.subject,e.course.name){}
                LLine("교재",e.plan.book.ifBlank{"선택 가능"})
                if(n!=null){Muted(webCourses[n].goal);Muted(webCourses[n].question)}
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    Solid("이 쌤과 공부하기",Modifier.weight(1f)){if(n!=null&&g==0)add(n)}
                    if(g==0)LLink("함께 수강하기"){vm.navigate(Screen.Together)}
                }
            }
            return
        }
        val mine=history().filter{it.key==arg}
        val last=mine.firstOrNull{it.feedback.isNotBlank()}
        val pref=hub.teachers[arg]?:Pref()
        val paired=arg in roomKeys;val paused=arg in hub.paused
        LCard{
            Who(e.plan.teacher,e.course.subject,e.course.name){}
            Muted(listOf(if(paired)"함께 수강" else "개인 수강",if(paused)"일시정지" else if(bound(arg))"용돈 약속 연계" else "",e.plan.book).filter{it.isNotEmpty()}.joinToString(" · "))
            LLine("학습 이력","${mine.count{it.done}}회 완료")
            if(e.plan.units.isNotEmpty())LLine("과정 진도","${e.days.count{it.done}.coerceAtMost(e.plan.units.size)} / ${e.plan.units.size}일")
            FlowRow(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(16.dp)){
                LLink("학습 계획"){go("plan")}
                if(!bound(arg))LLink(if(paused)"재개" else "일시정지"){change{if(arg in this.paused)this.paused.remove(arg) else this.paused.add(arg)};toast="저장했어요."}
                if(g==0)LLink(if(paired)"공부방 보기" else "함께 수강하기"){vm.navigate(Screen.Together)}
            }
        }
        rows.filter{it.key==arg}.forEach{TaskCard(it)}
        LCard{
            H3("쌤의 수업 방식");Muted(pref.style)
            H3("쌤이 파악한 실력");Muted("답변을 바탕으로 확인 중이에요.")
            H3("쌤이 기억하는 내용");Muted(last?.feedback?:"첫 수업을 마치면 확인한 내용을 여기에 남겨요.")
            LLine("복습이 필요한 목표","${mine.count{it.review}}개");LLine("최근 수업 완료","${mine.count{it.done}}건")
            H3("다음 계획");Muted(mine.firstOrNull{it.next.isNotBlank()}?.next?:"오늘의 수업 결과에 따라 정해져요.")
            Row(horizontalArrangement=Arrangement.spacedBy(16.dp)){LLink("대화 및 메모"){go("notes",arg)};LLink("최근 결과"){go("records",arg)}}
        }
        if(e.plan.units.isNotEmpty())LCard{
            var open by remember(arg){mutableStateOf(false)}
            LLink("전체 수업 계획 · ${e.plan.units.size}일 "+if(open)"▴" else "▾"){open=!open}
            if(open)e.plan.units.forEachIndexed{i,unit->LLine("${i+1}일차"+if(i<e.days.count{it.done})" ✓" else "",unit)}
        }
        LCard{
            var style by remember(arg,pref.style){mutableStateOf(pref.style)}
            var load by remember(arg,pref.load){mutableStateOf(pref.load)}
            H3("수업 방식과 학습량")
            Select(style,styles,"수업 방식"){style=it}
            Select(load,listOf("기본","가볍게","집중"),"학습량"){load=it}
            Muted("학습량은 새로 정하는 목표부터 반영해요.")
            Row{Solid("설정 저장",Modifier.weight(1f)){change{teachers[arg]=Pref(style,load)};toast="저장했어요."}}
        }
    }
    @Composable fun PlanView(){
        val d=if(validDay(arg))arg else date
        val approved=m!=null&&m.phase=="active"&&d>=m.week&&d<=Week.add(m.week,6)
        val tasks=if(approved)Week.roll(m!!) else emptyList()
        val late=tasks.filter{it.due<m!!.day&&!it.done}
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            LLink("‹ 지난주"){go("plan",Week.add(d,-7))};LLink("오늘"){go("plan",date)};LLink("다음 주 ›"){go("plan",Week.add(d,7))}
        }
        Days(d,d,{x->history().filter{it.date==x}}){go("plan",it)}
        LLine(dateText(d),"하루 단위 목표")
        fun moveTasks(from:Int,catchUp:Boolean){
            val next=m!!.copyDeep()
            val message=Week.move(next,from,catchUp)
            if(message.isNotEmpty())toast=message else{saveMission(next);toast="보충 일정을 반영했어요."}
        }
        if(late.isNotEmpty())LCard{LLine("지난 과제","${late.size}개");Row{Pale("남은 날에 보충 배치"){moveTasks(m!!.day,true)}}}
        if(approved)LCard{
            H3("약속에 연결된 학습");Muted("확정된 목표는 분량을 유지하며 남은 날로 옮길 수 있어요.")
            val onDay=tasks.filter{Week.add(m!!.week,it.due.toLong())==d}
            onDay.forEach{t->
                val title=if(t.id<6)webCourses[t.id].title else m!!.linked.getOrNull(t.id-6)?.let{enrollment(it)?.course?.name}?:"지난 수업"
                LLine(title,if(t.done)"완료" else "${t.qty}${unitName(t)}")
            }
            if(d>=date&&onDay.any{!it.done})FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp)){
                LLink("다른 날에 보충"){moveTasks(Week.dow(d),false)}
                LLink("일정 제외 요청"){
                    val day=Week.dow(d)
                    if(m!!.issues.any{it.day==day&&it.answer.isEmpty()})toast="이미 확인 중이에요."
                    else{val next=m.copyDeep();next.issues.add(Issue("skip",day,"","해당 날짜를 약속에서 제외해 주세요."));saveMission(next);toast="보호자 확인을 요청했어요."}
                }
            }
            if(m!!.issues.any{it.answer.isEmpty()})Muted("보호자의 확인을 기다리고 있어요.")
            LLink("누락 기록 확인 요청"){toMission("promise")}
        }
        ids.filter{!approved||missionId(it) !in m!!.plan.ids}.forEach{cid->
            val e=enrollment(cid)?:return@forEach
            val stored=e.days.find{it.date==d}
            val started=stored!=null&&rowOf(e,stored,false,null).status!="new"
            key(d+cid){
                if(d<date||started)LCard{
                    Who(e.plan.teacher,e.course.subject,e.course.name){go("teacher",cid)}
                    Muted(stored?.goal?:"기록 없음")
                    if(stored!=null)Row{Badge(rowOf(e,stored,false,null))}
                }else LCard{
                    val saved=hub.plans[d+"_"+cid]
                    var goal by remember(d,cid){mutableStateOf(saved?.goal?.ifBlank{null}?:stored?.goal?:e.day(d).goal)}
                    var load by remember(d,cid){mutableStateOf(saved?.load?.ifBlank{null}?:hub.teachers[cid]?.load?:"기본")}
                    Who(e.plan.teacher,e.course.subject,e.course.name){go("teacher",cid)}
                    LText("학습 목표",14,21,modifier=Modifier.padding(top=10.dp))
                    Input(goal,{goal=it},"goal")
                    Select(load,listOf("기본","가볍게","집중","시험 대비","취약점 보완"),"학습량"){load=it}
                    fun savePlan(rest:Boolean){
                        val value=goal.trim()
                        if(value.isEmpty()){toast="목표를 입력해 주세요.";return}
                        change{plans[d+"_"+cid]=DayPlan(value,load,rest)}
                        if(stored!=null&&g==0)vm.updateDay(cid,stored.copy(goal=value))
                        toast="저장했어요."
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
                        Pale("목표 저장"){savePlan(saved?.rest==true)}
                        LLink(if(saved?.rest==true)"휴식 취소" else "하루 쉬기"){savePlan(saved?.rest!=true)}
                    }
                    if(saved?.rest==true)Muted("휴식으로 지정했어요.")
                }
            }
        }
        if(ids.isEmpty())LLink("쌤 먼저 선택하기"){go("teachers")}
        Muted("다음 날의 목표는 해당 날짜를 선택해 변경하세요. 이미 시작한 목표에는 추가하지 않아요.")
    }
    @Composable fun HistoryView(review:Boolean){
        val list=history().filter{(arg.isEmpty()||it.key==arg)&&(!review||it.review)}
        if(!review){
            val monday=Week.add(date,-Week.dow(date).toLong())
            val week=list.filter{it.date>=monday&&it.date<=date}
            LCard{LLine("이번 주 완료한 목표","${week.count{it.done}} / ${week.size}");LLink("부모 일일 보고 ›"){go("reports")}}
        }
        list.forEach{row->
            LCard{
                LLine(dateText(row.date)+" · "+row.teacher+"쌤 · "+row.title,if(row.done)"완료" else if(row.review)"복습 필요" else if(row.status=="waiting")"답변 대기" else "시작 전")
                Muted(row.goal);Muted(row.feedback.ifBlank{row.request})
                LLink(if(review)"복습 열기" else "상세 보기"){go("result",row.uid)}
            }
        }
        if(list.isEmpty())LCard{H3(if(review)"남은 복습이 없어요" else "아직 기록이 없어요");Muted("쌤과 공부한 뒤 다시 확인해 주세요.")}
    }
    @Composable fun ResultView(){
        val row=history().find{it.uid==arg}
        if(row==null){HistoryView(false);return}
        LCard{
            who(row)
            LLine(dateText(row.date),if(row.done)"완료" else if(row.review)"복습 필요" else if(row.status=="waiting")"답변 대기" else "시작 전")
            H3("학습 목표");Muted(row.goal)
            H3("쌤의 의견");Muted(row.feedback.ifBlank{row.pending.ifBlank{row.request}})
            H3("다음 학습");Muted(row.next.ifBlank{row.pending.ifBlank{"다음 수업 후 안내해요."}})
            Row{
                if(row.done||row.date!=date)Solid("자유 복습",Modifier.weight(1f)){start(row,true)}
                else Solid("수업 이어가기",Modifier.weight(1f)){start(row)}
            }
            LLink("쌤과의 대화 및 메모"){go("notes",row.key)}
        }
        LLink("오늘의 수업으로 돌아가기"){go("today")}
    }
    @Composable fun NotesView(){
        val key=arg.ifEmpty{ids.firstOrNull()?:""}
        val e=enrollment(key)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            ids.forEach{id->
                val item=enrollment(id)?:return@forEach
                val label=item.plan.teacher+"쌤 · "+item.course.name
                if(id==key)Pale(label){go("notes",id)} else LLink(label){go("notes",id)}
            }
        }
        if(e!=null)LCard{
            var text by remember(key){mutableStateOf("")}
            H3(e.course.name+" · 개인 메모")
            Input(text,{text=it},"note",4,"다음 수업에서 물어볼 내용")
            Muted("개인 메모와 대화 원문은 부모 보고에 포함되지 않아요.")
            Row{Solid("메모 저장"){
                val value=text.trim()
                if(value.isEmpty())toast="메모를 입력해 주세요."
                else{change{notes.add(0,Memo_(uid(),value,date,e.plan.teacher,key))};text="";toast="저장했어요."}
            }}
        }
        hub.notes.filter{it.courseId==key}.forEach{n->
            LCard{Muted(n.date+" · "+n.teacher+"쌤");LText(n.text,14,22);LLink("메모 삭제"){change{notes.removeAll{it.id==n.id}};toast="저장했어요."}}
        }
        H2("수업별 대화")
        if(g==0)vm.book.sessions.filter{it.courseId==key&&it.turns.isNotEmpty()}.forEach{s->
            LCard{
                LLine(s.name,s.date)
                Muted(s.turns.firstOrNull{it.role=="user"}?.text.orEmpty().take(90))
                LLink("대화 열기"){vm.open(s)}
            }
        }
        if(g==0)LLink("전체 대화 보기 ›"){go("dialogues")}
    }
    @Composable fun DialoguesView(){
        val list=vm.book.sessions.filter{it.turns.isNotEmpty()}
        list.forEach{s->
            LCard{
                LLine(s.name,s.date)
                Muted(s.turns.firstOrNull{it.role=="user"}?.text.orEmpty().take(90))
                LLink("대화 열기"){vm.open(s)}
            }
        }
        if(list.isEmpty())LCard{H3("아직 대화가 없어요");Muted("1:1 쌤과 나눈 대화가 여기에 모여요.")}
    }
    @Composable fun ReportsView(){
        Muted("날짜별로 한 건씩 갱신합니다. 이 기기에서 보는 요약으로, 외부 발송은 하지 않아요.")
        val list=(hub.reports.values.filter{it.date!=report?.date}+listOfNotNull(report)).sortedByDescending{it.date}
        list.forEach{r->
            LCard{
                LLine(r.date,"${r.completed} / ${r.count} 완료")
                r.grouped.forEach{LLine(it.subject,it.remark)}
                LLine("어제 목표",r.yesterday);LLine("다음 학습",r.nextStudy)
                LLine("이번 주 달성","${r.days}일");LLine("약속한 용돈","%,d원".format(r.amount))
            }
        }
        if(list.isEmpty())LCard{H3("아직 일일 보고가 없어요");Muted("오늘의 목표를 정하면 요약이 표시돼요.")}
    }

    Box(Modifier.fillMaxSize().background(Color.White)){
        key(g,vm.learn){
            Column(Modifier.fillMaxSize().testTag("learn").verticalScroll(rememberScrollState()).padding(start=18.dp,end=18.dp,bottom=40.dp)){
                Row(Modifier.fillMaxWidth().padding(top=16.dp,bottom=10.dp).heightIn(min=42.dp),verticalAlignment=Alignment.CenterVertically){
                    if(view!="today"){
                        Box(Modifier.size(28.dp,42.dp).clickable{go(back)}.semantics{contentDescription="이전 화면"},contentAlignment=Alignment.CenterStart){Word("‹",30,36)}
                        Spacer(Modifier.width(10.dp))
                    }
                    val title=if(view=="today")"나의 수업" else labels.find{it.first==view}?.second?:when(view){"teacher"->"쌤 상세";"result"->"수업 기록";"dialogues"->"나의 대화";else->"나의 수업"}
                    Text(title,Modifier.weight(1f),style=webStyle(23,34,700,webInk).copy(letterSpacing=(-0.045).em))
                    Box(Modifier.size(42.dp).clickable{menu=true}.semantics{contentDescription="전체 메뉴"},contentAlignment=Alignment.Center){Glyph("menu",Color(0xFF222222),22.dp)}
                }
                if(g>0)Row(Modifier.fillMaxWidth().background(Color(0xFFFFF5DF),RoundedCornerShape(8.dp)).padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                    Word("체험 예시 $g · 실제 기록과 분리됨",13,20,400,webInk,Modifier.weight(1f))
                    Word("나의 수업으로",13,20,400,webInk,Modifier.clickable{vm.learnGroup=0;go("today")})
                }
                val current=if(view=="teacher")"teachers" else if(view in listOf("result","review","reports","notes","dialogues"))"records" else view
                Box(Modifier.fillMaxWidth().padding(bottom=16.dp)){
                    HorizontalDivider(Modifier.align(Alignment.BottomCenter),thickness=1.dp,color=Color(0xFFE8E9E9))
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        labels.take(4).forEachIndexed{i,(k,s)->
                            val on=k==current
                            Column(Modifier.weight(1f).testTag("lh$i").clickable{go(k)},horizontalAlignment=Alignment.CenterHorizontally){
                                Box(Modifier.height(42.dp),contentAlignment=Alignment.Center){Word(s,14,21,600,if(on)webAccent else Color(0xFF606467))}
                                Box(Modifier.fillMaxWidth().height(3.dp).background(if(on)webAccent else Color.Transparent))
                            }
                        }
                    }
                }
                when(view){
                    "teachers"->TeachersView()
                    "teacher"->TeacherView()
                    "plan"->PlanView()
                    "records"->HistoryView(false)
                    "review"->HistoryView(true)
                    "result"->ResultView()
                    "notes"->NotesView()
                    "dialogues"->DialoguesView()
                    "reports"->ReportsView()
                    else->TodayView()
                }
                Column(Modifier.padding(top=22.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    labels.drop(4).chunked(2).forEach{pair->
                        Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                            pair.forEach{(k,s)->
                                Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF4F6F6)).clickable{go(k)},contentAlignment=Alignment.Center){
                                    Word("$s ›",14,21,600,Color(0xFF313737))
                                }
                            }
                            if(pair.size==1)Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if(toast.isNotEmpty())Para(toast,14,20,400,Color.White,Modifier.align(Alignment.BottomCenter).padding(16.dp)
            .background(Color(0xFF203934),RoundedCornerShape(12.dp)).padding(horizontal=18.dp,vertical=12.dp))
    }
    if(menu)Sheet("전체 메뉴",{menu=false}){
        listOf<Pair<String,()->Unit>>(
            "쌤 찾기" to {vm.navigate(Screen.Home)},"홈" to {vm.navigate(Screen.Home)},"나의 수업" to {vm.learnGroup=0;go("today")},
            "내 쌤들" to {go("teachers")},"학습 계획" to {go("plan")},"학습 기록" to {go("records")},"대화 및 메모" to {go("notes")},
            "함께" to {vm.navigate(Screen.Together)},"용돈미션" to {vm.openMission(0,"missions")}
        ).forEach{(label,action)->
            Column(Modifier.fillMaxWidth().clickable{menu=false;action()}){
                Box(Modifier.height(50.dp),contentAlignment=Alignment.CenterStart){Word(label,15,22,500)}
                HorizontalDivider(thickness=1.dp,color=webRule)
            }
        }
    }
}
