package com.hitel.ssam

// 교재 하나를 가르치는 여러 쌤. 쌤마다 방식과 하루 분량이 다르고, 같은 마을의 친구라도 서로 다른 쌤을 고를 수 있다
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/** count: 하루에 푸는 문제 수. lead: 문제를 펴면 쌤이 먼저 묻는지. only: 이 과목에서만 보인다. style과 load는 수업 방식 설정과 같은 말을 쓴다 */
data class Coach(val id:String,val name:String,val line:String,val style:String,val load:String,val count:Int,val lead:Boolean,val rule:String,val only:List<String> = emptyList())
/** 쌤 목록. 이름, 방식, 분량은 여기만 고치면 된다 */
val coaches=listOf(
    Coach("concept","개념 쌤","개념부터 하나씩 물으며 배워요","개념부터 천천히","가볍게",5,true,"문제에 쓰이는 개념을 먼저 짚고, 그 개념이 이 문제의 어디에 쓰이는지 찾게 하세요."),
    Coach("solve","문제 쌤","바로 풀고 막힐 때만 도와줘요","응용문제 중심","집중",20,false,"학생이 스스로 풀게 두고, 막힌 곳만 짧게 물어 다음 걸음을 찾게 하세요."),
    Coach("ahead","선행 쌤","처음 보는 단원을 그림과 예시로 배워요","그림과 예시 중심","기본",8,true,"학생이 처음 배우는 내용이라고 보고, 익숙한 예를 하나 들어 물으세요."),
    Coach("exam","단기 쌤","시험에 잘 나오는 것만 빠르게 풀어요","응용문제 중심","집중",30,false,"시험에서 시간을 아끼는 방법과 자주 틀리는 곳을 짚어 물으세요."),
    Coach("talk","말하기 쌤","소리 내어 답하며 배워요","한 번에 한 질문","기본",8,true,"짧은 문장으로 소리 내어 답하게 하고, 더 자연스러운 표현을 하나씩 물으세요.",listOf("영어")),
    Coach("word","어휘 쌤","낱말 뜻부터 잡고 문제로 가요","그림과 예시 중심","기본",10,true,"문제에 나온 낱말의 뜻을 먼저 묻고, 그 낱말로 문장을 이해하게 하세요.",listOf("영어","국어")))
fun coachesFor(subject:String)=coaches.filter{it.only.isEmpty()||it.only.any{s->s in subject}}
val Enrollment.guide get()=coaches.find{it.id==coach}

/** 이 교재에 맞는 하루 분량. 문제가 쌤의 분량보다 적으면 있는 만큼만 한다 */
fun Reader.dose(b:MyBook,c:Coach):Int{val all=problemsIn(b);return if(all in 1 until c.count)all else c.count}

/** 쌤을 정한다. 이미 하던 수업이면 남은 분량은 다음 날부터 바뀐다 */
fun TutorModel.guideWith(course:String,c:Coach){
    val row=book.classes.find{it.course.id==course}?:return
    val b=row.bookId?.let{id->reader.books.find{it.id==id}}
    val count=b?.let{reader.dose(it,c)}?:c.count
    updateClass(course){e->
        val t=e.days.find{it.date==today()}
        // 아직 시작하지 않은 오늘은 새 분량으로 바꾼다
        e.copy(coach=c.id,plan=e.plan.copy(quantity=count),days=if(t!=null&&t.report==Receipt())e.days.map{if(it===t)it.copy(quantity=count) else it} else e.days)}
    val app=getApplication<android.app.Application>();val hub=loadHub(app);hub.teachers[course]=Pref(c.style,c.load);saveHub(app,hub)
}
/** 교재로 마을을 만들고 오늘의 미션으로 간다. 같은 교재면 있던 마을을 쓴다 */
fun TutorModel.raise(b:MyBook,subject:String,c:Coach){
    if(raising)return
    raising=true
    viewModelScope.launch{
        try{val e=newClass(b,subject,reader.dose(b,c));guideWith(e.course.id,c);explore.pages.clear();explore.from=Screen.Home;navigate(Screen.Home);page("mission:"+e.course.id)}
        finally{raising=false}
    }
}
/** 교재를 골랐다. 이미 이 교재의 마을이 있으면 그 마을의 미션으로 간다 */
fun TutorModel.pickedBook(b:MyBook){
    val had=book.classes.find{it.bookId==b.id}
    page(if(had!=null)"mission:"+had.course.id else "coach:"+b.id)
}
/** 미션을 시작한다. 뒤로 가면 마을로 돌아온다 */
fun TutorModel.begin(course:String){
    val e=book.classes.find{it.course.id==course}?:return
    explore.pages.clear();explore.from=Screen.Home;navigate(Screen.Home);lesson(e)
}

@Composable private fun CoachCard(c:Coach,count:Int,on:Boolean,go:()->Unit)=Row(Modifier.fillMaxWidth().padding(bottom=10.dp).clip(RoundedCornerShape(16.dp)).background(if(on)Color(0xFFEAF4F0) else Color.White)
    .border(if(on)2.dp else 1.dp,if(on)green else webEdge,RoundedCornerShape(16.dp)).clickable(onClick=go).testTag("coach-${c.id}").padding(16.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Para(c.name,18,26,700);Para(c.line,15,22,400,webMuted)}
    Spacer(Modifier.width(12.dp))
    Column(horizontalAlignment=Alignment.End){Word("하루",12,16,400,webMuted);Word("${count}문제",17,24,700,if(on)green else webInk)}
}
private val subjectList=listOf("수학","영어","국어","과학","사회","역사")
/** 책 이름에서 과목을 짐작한다. 모르면 지난번 과목 */
internal fun TutorModel.guessSubject(title:String):String=subjectList.find{it in title}?:when{listOf("대수","기하","미적","확통","쎈","수1","수2").any{it in title}->"수학";listOf("영단어","독해","리딩","grammar","english").any{it in title.lowercase()}->"영어";listOf("문학","비문학","독서").any{it in title}->"국어"
    else->book.classes.firstOrNull()?.course?.subject?.takeIf{it in subjectList}?:"수학"}

/** 새 마을을 가르칠 쌤 고르기 */
@Composable internal fun CoachPage(vm:TutorModel,book:String){
    val b=vm.reader.books.find{it.id==book}
    if(b==null){Page(vm,"쌤 고르기"){item{Empty("이 교재가 폰에 없어요. 교재를 다시 골라 주세요.")}};return}
    var subject by rememberSaveable(book){mutableStateOf(vm.guessSubject(b.title))}
    var pick by rememberSaveable(book){mutableStateOf(if(b.from=="exam")"exam" else "concept")}
    val list=coachesFor(subject);val c=list.find{it.id==pick}?:list.first()
    Column(Modifier.fillMaxSize()){
        Box(Modifier.weight(1f)){Page(vm,"나를 가르칠 쌤"){
            item{Para(b.title,20,28,700,modifier=Modifier.padding(bottom=2.dp));Muted13("같은 교재라도 쌤마다 방식과 분량이 달라요. 나중에 바꿀 수 있어요.")}
            item{Seg(subjectList,subjectList.indexOf(subject)){subject=subjectList[it]}}
            list.forEach{x->item(key=x.id){CoachCard(x,vm.reader.dose(b,x),x.id==c.id){pick=x.id}}}
        }}
        Box(Modifier.background(Color.White).padding(16.dp)){Btn(if(vm.raising)"마을을 만들고 있어요…" else "${c.name}으로 시작",Modifier.testTag("coach-go"),enabled=!vm.raising){vm.raise(b,subject,c)}}
    }
}
/** 하던 마을의 쌤 바꾸기 */
@Composable internal fun CoachChange(vm:TutorModel,course:String){
    val e=vm.book.classes.find{it.course.id==course};val b=e?.bookId?.let{id->vm.reader.books.find{it.id==id}}
    Page(vm,"쌤 바꾸기"){
        if(e==null)item{Empty("이 수업을 찾지 못했어요.")}
        else{
            item{Para(e.course.name,20,28,700,modifier=Modifier.padding(bottom=12.dp))}
            coachesFor(e.course.subject).forEach{x->item(key=x.id){CoachCard(x,b?.let{vm.reader.dose(it,x)}?:x.count,x.id==e.coach){vm.guideWith(course,x);vm.back()}}}
        }
    }
}
/** 쌤이 오늘의 미션을 알려 준다. 앱이 하는 말이라 배터리를 쓰지 않는다 */
@Composable internal fun MissionPage(vm:TutorModel,course:String){
    val e=vm.book.classes.find{it.course.id==course}
    if(e==null){Page(vm,"오늘의 미션"){item{Empty("이 수업을 찾지 못했어요.")}};return}
    val d=e.day();val town=Town.book;val g=e.guide;val left=(d.quantity-d.report.progress).coerceAtLeast(0)
    val mons=town.of(course).takeLast(5);val need=town.need(course)
    Column(Modifier.fillMaxSize()){
        Box(Modifier.weight(1f)){Page(vm,"오늘의 미션"){
            item{Row(verticalAlignment=Alignment.CenterVertically){
                Buddy(if(d.done)5 else 1,72);Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)){Word(g?.name?:"1:1 쌤",15,22,700,green);Para(e.course.name,20,28,700)}
            }}
            item{Column(Modifier.padding(top=14.dp).fillMaxWidth().background(Color(0xFFF2FAF7),RoundedCornerShape(16.dp)).padding(18.dp)){
                Para(if(d.done)"오늘 분량을 다 했어요. 더 풀면 몬을 더 만날 수 있어요." else if(d.report.progress>0)"이어서 ${left}문제를 더 풀어요." else "오늘은 ${d.quantity}문제를 풀어요.",19,28,700,modifier=Modifier.testTag("mission-say"))
                Para("내가 하나씩 물어볼게요. 답을 찾아 맞히면 몬 셋 가운데 하나를 데려갈 수 있어요.",16,25,modifier=Modifier.padding(top=8.dp))
            }}
            item{Column(Modifier.padding(top=16.dp)){
                Detail("오늘 분량","${d.report.progress} / ${d.quantity}문제")
                Detail("배터리",if(town.canAsk())"${town.charge}%"+(if(town.hearts>0)" + 여분 ${town.hearts}개" else "") else "없음")
                Detail("마을의 몬","${town.of(course).size}마리")
                Detail("마을에 필요한 일",traits[need])
            }}
            if(mons.isNotEmpty())item{Row(Modifier.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){mons.forEach{MonPic(it.kind,Modifier.size(58.dp))}}}
            item{TextLink("쌤 바꾸기 ›",Modifier.padding(top=8.dp).testTag("coach-change")){vm.page("coach-of:$course")}}
        }}
        Column(Modifier.background(Color.White).padding(16.dp)){
            if(e.bookId==null||vm.reader.books.none{it.id==e.bookId}){Muted13("이 폰에 교재가 없어요. 교재를 이으면 문제마다 몬을 만나요.",Modifier.padding(bottom=8.dp));Btn("교재 잇기",Modifier.testTag("mission-bind")){vm.binding=course;vm.bindSheet=true};Spacer(Modifier.height(8.dp));Btn("쌤과 이야기하기",kind="light"){vm.begin(course)}}
            else if(!town.canAsk())Btn("배터리 채우기"){Village.heartSheet=true}
            else Btn(if(d.report.progress>0)"이어서 하기" else "시작",Modifier.testTag("mission-go")){vm.begin(course)}
        }
    }
}
