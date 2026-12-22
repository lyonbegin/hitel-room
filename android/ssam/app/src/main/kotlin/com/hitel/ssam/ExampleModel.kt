package com.hitel.ssam

// 체험 예시·알림·기간별 과정·맞춤 학습·오답 복습의 저장 자료와 계산 (index.html의 각 script)
import androidx.compose.runtime.*
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class SampleState(val status:String="ready",val answers:List<Int> = emptyList(),val lastAt:Long=0)
data class Note(val id:String="",val kind:String="",val title:String="",val desc:String="",val route:String="",val ref:String="",val at:Long=0,val read:Boolean=false)
data class RemindCfg(val daily:Boolean=true,val weekly:Boolean=true,val review:Boolean=true,val time:String="18:00",val weekday:Int=1)
data class PlanDay(val course:String="",val checked:Boolean=false)
data class Try(val first:Int=0,val last:Int=0)
data class Tried(val checked:String="",val complete:Boolean=false,val wrong:Boolean?=null)
data class Personal(val subject:String="수학",val level:String="",val grade:Int=0,val goal:String="전체",val unit:String="u10",val choice:Int=-1,
    val stage:String="help",val answers:Map<String,Tried> = emptyMap(),val query:String="")
data class Checked(val resolved:Boolean=false,val choice:Int=0,val at:Long=0)
data class Demo(val samples:Map<String,SampleState> = emptyMap(),val started:Boolean=false,val inbox:List<Note> = emptyList(),val cfg:RemindCfg=RemindCfg(),
    val weekKey:String="",val plan:List<PlanDay> = emptyList(),val timed:Map<String,Map<String,Try>> = emptyMap(),val personal:Personal=Personal(),
    val reviews:Map<String,Checked> = emptyMap(),val current:String="",
    // 체험 홈에서 직접 추가한 교재 수업 ("과목번호,교재번호")과 열어 본 수업
    val added:List<String> = emptyList(),val opened:List<String> = emptyList())

class ClassModal(val mode:String,val id:String="",val pos:Int=0)
class Attempt(val week:Int,val question:Picked_,val choice:Int=-1,val checked:Boolean=false){
    fun with(choice:Int=this.choice,checked:Boolean=this.checked)=Attempt(week,question,choice,checked)
}
class Picked_(val course:Sample,val index:Int,val unit:Unit_)

internal val statusNames=mapOf("active" to "수강 중","ready" to "시작 전","done" to "완료","paused" to "일시중지")

private val zone get()=ZoneId.systemDefault()
fun localDay(d:LocalDate=LocalDate.now(zone))=d.toString()
fun monday(d:LocalDate=LocalDate.now(zone)):LocalDate=d.minusDays((d.dayOfWeek.value-1).toLong())
fun dateLabel(t:Long):String{
    if(t<=0)return "학습 기록 없음"
    val d=LocalDateTime.ofInstant(Instant.ofEpochMilli(t),zone)
    val now=LocalDate.now(zone)
    val day=when(d.toLocalDate()){now->"오늘";now.minusDays(1)->"어제";else->"${d.monthValue}월 ${d.dayOfMonth}일"}
    return "%s %02d:%02d".format(day,d.hour,d.minute)
}
fun season(d:LocalDate=LocalDate.now(zone))=when(d.monthValue){12,1,2->"겨울방학";7,8->"여름방학";else->"학기 중"}

// ── 예시 수업 ──
val TutorModel.demo get()=explore.demo
fun TutorModel.keep(next:Demo){explore.demo=next}
val TutorModel.samples get()=explore.catalog.samples
fun TutorModel.sample(id:String)=samples.find{it.id==id}
fun TutorModel.state(id:String)=demo.samples[id]?:SampleState()
fun TutorModel.wrongIndexes(c:Sample)=state(c.id).answers.mapIndexedNotNull{i,a->if(a!=c.units.getOrNull(i)?.answer)i else null}
fun TutorModel.progress(c:Sample)=Math.round(state(c.id).answers.size*100f/c.units.size)
fun TutorModel.subjectOf(c:Sample)=explore.catalog.five.getOrElse(c.subject){""}
fun TutorModel.latestStudy()=samples.filter{state(it.id).status=="active"&&state(it.id).answers.isNotEmpty()}.maxByOrNull{state(it.id).lastAt}
fun TutorModel.hasSampleActivity()=samples.any{state(it.id).answers.isNotEmpty()}
private fun TutorModel.put(id:String,next:SampleState,started:Boolean=demo.started)=keep(demo.copy(samples=demo.samples+(id to next),started=started))

private fun TutorModel.seeded():Map<String,SampleState>{
    val now=System.currentTimeMillis()
    return samples.associate{c->c.id to SampleState(c.status,c.units.take(c.count).mapIndexed{i,u->if(i in c.wrong)(u.answer+1)%u.choices.size else u.answer},
        if(c.hours>0)now-c.hours*3600000L else 0)}
}
// 체험 예시 불러오기 / 체험 종료
fun TutorModel.startExample(){keep(demo.copy(samples=seeded()));explore.example=true;explore.homeHidden=false}
fun TutorModel.endExample(){explore.example=false;explore.modal=null;explore.pages.clear();navigate(Screen.Home)}
fun TutorModel.resetExample(){
    keep(Demo(samples=seeded(),cfg=demo.cfg,started=demo.started))
    explore.modal=null;explore.attempt=null
}

// '이 교재로 학습에 추가'. 웹처럼 과목마다 한 권만 남긴다
fun TutorModel.addClass(ref:String){
    val same=ref.substringBefore(',')+","
    val opened=demo.opened.any{it.startsWith(same)}
    keep(demo.copy(added=demo.added.filterNot{it.startsWith(same)}+ref,opened=if(opened)(demo.opened+ref).distinct() else demo.opened))
}

// ── 수업 창 ──
fun TutorModel.showClass(mode:String,id:String="",pos:Int=0){explore.choice=-1;explore.modal=ClassModal(mode,id,pos)}
fun TutorModel.study(id:String){
    val c=sample(id)?:return
    val st=state(id)
    if(st.status=="done"){put(id,st,true);showClass("result",id);return}
    put(id,st.copy(status="active",lastAt=System.currentTimeMillis()),true)
    showClass("question",id,st.answers.size.coerceAtMost(c.units.size))
}
fun TutorModel.checkClass(){
    val m=explore.modal?:return
    val c=sample(m.id)?:return
    val st=state(c.id)
    if(m.mode!="question"||explore.choice<0||st.answers.size!=m.pos)return
    val answers=st.answers+explore.choice
    put(c.id,SampleState(if(answers.size==c.units.size)"done" else "active",answers,System.currentTimeMillis()),true)
    showClass("feedback",c.id,answers.size-1)
}
fun TutorModel.pauseClass(id:String){put(id,state(id).copy(status="paused"));explore.modal=null}
fun TutorModel.restartClass(id:String){put(id,SampleState());study(id)}

// ── 알림 ──
val TutorModel.unread get()=demo.inbox.count{!it.read}
fun TutorModel.plan():List<PlanDay>{
    val key=localDay(monday())
    if(demo.weekKey==key&&demo.plan.size==7)return demo.plan
    return List(7){PlanDay(samples[it%samples.size].id)}
}
fun TutorModel.togglePlan(i:Int){
    val next=plan().mapIndexed{n,d->if(n==i)d.copy(checked=!d.checked) else d}
    keep(demo.copy(weekKey=localDay(monday()),plan=next))
}
fun TutorModel.tick(){
    val now=LocalTime.now(zone);val day=localDay();val cfg=demo.cfg
    val time="%02d:%02d".format(now.hour,now.minute)
    val inbox=demo.inbox.toMutableList()
    fun add(kind:String,tag:String,title:String,desc:String,route:String,ref:String=""){
        val id="$kind:$tag"
        if(inbox.none{it.id==id})inbox.add(0,Note(id,kind,title,desc,route,ref,System.currentTimeMillis()))
    }
    if(cfg.daily&&time>=cfg.time){
        val left=book.classes.filter{!it.day().done}
        left.firstOrNull()?.let{add("teacher",day,it.plan.teacher+"쌤 · "+it.course.name,it.day().goal+" · 남은 목표 ${left.size}개","learning")}
    }
    if(explore.example&&demo.started){
        val c=latestStudy()
        if(cfg.daily&&time>=cfg.time&&c!=null)add("daily",day,"오늘의 수업 알림",c.title+" · 남은 ${c.units.size-state(c.id).answers.size}문항","my-study")
        if(cfg.weekly&&LocalDate.now(zone).dayOfWeek.value>=cfg.weekday)add("weekly",localDay(monday()),"주간 계획 안내","이번 주 미완료 ${plan().count{!it.checked}}개","weekly-plan")
        val w=samples.find{wrongIndexes(it).isNotEmpty()}
        if(cfg.review&&w!=null)add("review",day,"복습할 문항이 있어요",w.title+" · "+w.units[wrongIndexes(w).first()].name,"my-wrongs",w.id)
    }
    if(inbox.size!=demo.inbox.size)keep(demo.copy(inbox=inbox.take(100)))
}

// ── 오답 복습 ──
class Wrong(val id:String,val course:String,val index:Int,val subject:String,val title:String,val unit:String,val at:Long,val source:String,val available:Boolean)
fun TutorModel.wrongList():List<Wrong>{
    val now=System.currentTimeMillis()
    val list=samples.flatMap{c->wrongIndexes(c).map{i->Wrong(c.id+":"+i,c.id,i,subjectOf(c),c.title,c.units[i].name,state(c.id).lastAt.takeIf{it>0}?:now,"예시 수업",true)}}
    val missing=if(hasSampleActivity())listOf(Wrong("missing-paper","",0,"수학","학교 시험지 4번","시험 범위",now-86400000,"원문 연결 대기 예시",false)) else emptyList()
    return (list+missing).sortedByDescending{it.at}
}
fun TutorModel.openWrong(id:String){
    keep(demo.copy(current=id,started=true));explore.choice=-1;explore.checked=false
    page(if(wrongList().find{it.id==id}?.available==true)"review-item" else "material-fallback")
}

// ── 기간별 과정 ──
fun TutorModel.track()=explore.catalog.tracks.let{all->all.find{it.id==explore.trackId}?:all.first()}
fun TutorModel.trackKey(t:Track=track())=t.id+"-"+explore.catalog.five.indexOf(explore.timedSubject)
fun TutorModel.answers(t:Track=track()):Map<String,Try> = demo.timed[trackKey(t)].orEmpty()
fun TutorModel.timedCourse()=explore.catalog.subjectCourse(explore.timedSubject)?:samples.first()
fun TutorModel.questionFor(w:Int):Picked_{
    val c=timedCourse()
    val alt=samples.filter{subjectOf(it)==explore.timedSubject}
    var source=c;var i=w%c.units.size
    val id=track().id
    if(id=="review"&&w==0){
        alt.find{wrongIndexes(it).isNotEmpty()}?.let{source=it;i=wrongIndexes(it).first()}
    }else if(id=="review"&&w==1){source=alt.getOrNull(1)?:c;i=1}
    else if(id=="exam"&&w==2){source=alt.getOrNull(1)?:c;i=0}
    else if(id=="vacation"&&w==3){
        val prior=answers()
        val missed=(0..2).firstOrNull{n->prior["$n"]?.let{it.last!=questionFor(n).unit.answer}==true}
        if(missed!=null)return questionFor(missed)
        source=alt.getOrNull(1)?:c;i=3
    }else if(w>=2){source=alt.getOrNull(1)?:c;i=w%source.units.size}
    return Picked_(source,i,source.units[i])
}
fun TutorModel.openWeek(week:Int,showOld:Boolean){
    explore.week=week
    val old=answers()["$week"]
    explore.attempt=Attempt(week,questionFor(week)).let{if(showOld&&old!=null)it.with(old.last,true) else it}
    if(explore.pages.lastOrNull()!="timed-lesson")page("timed-lesson")
}
fun TutorModel.checkWeek(){
    val a=explore.attempt?:return
    if(a.choice<0)return
    val old=answers()["${a.week}"]
    val next=answers()+("${a.week}" to Try(old?.first?:a.choice,a.choice))
    keep(demo.copy(timed=demo.timed+(trackKey() to next)))
    explore.attempt=a.with(checked=true)
}

// ── 맞춤 학습 ──
fun TutorModel.personal():Personal{
    val p=demo.personal;val me=profile
    return if(p.level.isNotEmpty())p else p.copy(level=me?.level?:"고",grade=me?.grade?:2)
}
fun TutorModel.keepPersonal(p:Personal)=keep(demo.copy(personal=p))
fun TutorModel.seed(id:String=personal().unit)=explore.catalog.seeds.let{all->all.find{it.id==id}?:all.first()}
fun TutorModel.needs(u:Seed)=personal().answers[u.id]?.wrong?:(u.level=="고"&&u.subject in listOf("수학","영어","과학"))
fun TutorModel.units()=personal().let{p->explore.catalog.seeds.filter{it.level==p.level&&it.subject==p.subject}}
fun TutorModel.openHelp(id:String,stage:String){
    val p=personal()
    keepPersonal(p.copy(unit=id,stage=stage,choice=-1,answers=p.answers+(id to (p.answers[id]?:Tried()).copy(checked=""))))
    if(explore.pages.lastOrNull()!="personal-help")page("personal-help")
}
fun TutorModel.checkPersonal(){
    val p=personal()
    if(p.choice<0)return
    val u=seed(p.unit);var t=(p.answers[p.unit]?:Tried()).copy(checked=p.stage)
    if(p.stage=="original")t=t.copy(complete=p.choice==u.answer,wrong=p.choice!=u.answer)
    keepPersonal(p.copy(answers=p.answers+(p.unit to t)))
}
