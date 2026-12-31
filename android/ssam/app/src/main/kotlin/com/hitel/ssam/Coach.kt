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
    Coach("solve","문제 쌤","문제를 하나씩 물으며 풀어요","응용문제 중심","집중",20,true,"무엇을 구하는 문제인지부터 묻고, 짧은 질문으로 다음 걸음을 스스로 찾게 하세요."),
    Coach("ahead","선행 쌤","처음 보는 단원을 그림과 예시로 배워요","그림과 예시 중심","기본",8,true,"학생이 처음 배우는 내용이라고 보고, 익숙한 예를 하나 들어 물으세요."),
    Coach("exam","단기 쌤","시험에 잘 나오는 것만 빠르게 풀어요","응용문제 중심","집중",30,true,"시험에서 시간을 아끼는 방법과 자주 틀리는 곳을 짚어 물으세요."),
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
/** 교재로 마을을 만든다. 같은 교재면 있던 마을을 쓴다 */
fun TutorModel.raise(b:MyBook,subject:String,c:Coach,then:(String)->Unit){
    if(raising)return
    raising=true
    viewModelScope.launch{
        try{val e=newClass(b,subject,reader.dose(b,c));guideWith(e.course.id,c);then(e.course.id)}
        finally{raising=false}
    }
}
/** 마을에 7일 용돈미션을 걸고 부모님께 보낼 화면으로 간다 */
fun TutorModel.quest(village:String,c:Coach,count:Int,amount:Int,who:String){
    val old=Quests.now(village)
    if(old==null)Quests.make(village,Quests.shown(village),c.id,count,amount,who) else if(old.state=="ask")Quests.edit(old,count,amount,c.id)
    navigate(Screen.Home);Making.fresh();mo="sent:$village"
}
/** 교재를 골랐다. 이미 이 교재의 마을이 있으면 그 마을로, 없으면 가르칠 쌤을 고르러 간다 */
fun TutorModel.pickedBook(b:MyBook){
    val had=book.classes.find{it.bookId==b.id}
    navigate(Screen.Home);visit=""
    if(had==null)mo="coach:"+b.id else if(Quests.now(had.course.id)==null)mo="terms:${had.course.id}|${had.coach.orEmpty()}" else{mo="";lesson(had)}
}

@Composable private fun CoachCard(c:Coach,count:Int,on:Boolean,go:()->Unit)=Row(Modifier.fillMaxWidth().padding(bottom=10.dp).clip(RoundedCornerShape(16.dp)).background(if(on)Color(0xFFEAF4F0) else Color.White)
    .border(if(on)2.dp else 1.dp,if(on)green else webEdge,RoundedCornerShape(16.dp)).clickable(onClick=go).testTag("coach-${c.id}").padding(16.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Para(c.name,18,26,700);Para(c.line,15,22,400,webMuted)}
    Spacer(Modifier.width(12.dp))
    Column(horizontalAlignment=Alignment.End){Word("하루",12,16,400,webMuted);Word("${count}문제",17,24,700,if(on)green else webInk)}
}
internal val subjectList=listOf("수학","영어","국어","과학","사회","역사")
/** 책 이름에서 과목을 짐작한다. 모르면 지난번 과목 */
internal fun TutorModel.guessSubject(title:String):String=subjectList.find{it in title}?:when{listOf("대수","기하","미적","확통","쎈","수1","수2").any{it in title}->"수학";listOf("영단어","독해","리딩","grammar","english").any{it in title.lowercase()}->"영어";listOf("문학","비문학","독서").any{it in title}->"국어"
    else->book.classes.firstOrNull()?.course?.subject?.takeIf{it in subjectList}?:"수학"}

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
