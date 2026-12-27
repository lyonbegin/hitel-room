package com.hitel.ssam

// 웹 용돈미션의 계산 (home-review/weekly/model.js, mission.js)을 옮긴 코드
import com.google.gson.Gson
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

class Offer(var amount:Int=0,var once:Boolean=false,var level:Int=2,var msg:String="")
class Person(var name:String="엄마",var amount:Int=10000,var once:Boolean=false,var status:String="wait",var inviting:Boolean=false,
    var note:String="",var msg:String="",var offer:Offer?=null,var id:String="")
class Agreement(var ids:List<Int> = listOf(1),var level:Int=2,var mode:Int=0,var source:String="")
class Prog(var n:Int=0,var goalMet:Boolean?=null)
class Pay(var name:String="",var amount:Int=0,var once:Boolean=false,var status:String="due",var reminded:Boolean=false,
    var message:String="",var thanks:String="",var receivedAt:String="",var pid:String="")
class Past(var id:Int=0,var done:Boolean=false)
class Report(var week:String="",var ok:Boolean=false,var tasks:List<Past> = emptyList(),var percent:Int=0,var pay:MutableList<Pay> = mutableListOf())
class Issue(var type:String="",var day:Int=0,var key:String="",var msg:String="",var answer:String="")
class Change(var amount:Int=10000,var plan:Agreement=Agreement())
class MissionState(
    var phase:String="new",var plan:Agreement=Agreement(),var people:MutableList<Person> = mutableListOf(Person()),
    var note:String="매일 쌤과 공부할게요. 약속한 과제를 다 마치면 용돈으로 응원해 주세요!",
    var week:String=Week.monday(),var day:Int=Week.dow(today()),var part:Int=0,
    var progress:MutableMap<String,Prog> = mutableMapOf(),var moves:MutableMap<String,Int> = mutableMapOf(),
    var history:MutableList<Report> = mutableListOf(),var issues:MutableList<Issue> = mutableListOf(),var clock:String=today(),
    var picked:Boolean=false,var next:Change?=null,var change:Change?=null,var changeReply:String="",var reason:String="",
    var linked:MutableList<String> = mutableListOf(),
    /** 수업 번호마다 과목, 쌤, 이름, 수업 열쇠. 부모님 폰에는 내 수업이 없어서 함께 보낸다 */
    var titles:MutableMap<String,List<String>> = mutableMapOf()
){
    fun copyDeep():MissionState=Gson().fromJson(Gson().toJson(this),MissionState::class.java)
}
data class Task(val id:Int,val day:Int,val key:String,val qty:Int,val min:Int,val due:Int,val n:Int,val done:Boolean)

object Week{
    val days=listOf("월","화","수","목","금","토","일")
    val labels=listOf("첫 방문","수학 한 과목","네 과목 함께","답장 대기","조건 변경 제안","거절 후 다시 요청","시작 전 연습","오늘 이어서 공부","오늘 목표 완료","밀린 과제 보충","질병으로 일정 제외","시험 대비","주간 성공","목표 미달","지급 대기","수령 완료","세 명의 후원","한 번만 후원","4주 과정 마무리","학습 기록 누락","여행 중 잠시 쉬기","다음 주 조건 변경","반복 약속 종료","이미 답한 요청","학습 기록 재확인")
    // 예시 화면마다 처음 여는 쪽
    val samplePages=listOf("missions","missions","missions","missions","promise","missions","missions","missions","missions","missions","missions","week","missions","missions","records","records","promise","promise","missions","support/0","missions","promise","missions","support/0","support/0")
    fun add(t:String,n:Long)=LocalDate.parse(t).plusDays(n).toString()
    fun dow(t:String)=LocalDate.parse(t).dayOfWeek.value-1
    fun monday()=add(today(),-dow(today()).toLong())
    fun fmt(t:String)=LocalDate.parse(t).let{"${it.monthValue}.${it.dayOfMonth}"}
    fun span(week:String)=fmt(week)+" ~ "+fmt(add(week,6))

    private val times=listOf(listOf(15,30,45,60),listOf(12,25,30,40),listOf(13,20,25,30))
    private val sizes=listOf(listOf(10,20,30,40),listOf(14,30,40,50),listOf(1,3,4,5))
    private fun kind(id:Int)=if(id==1||id==2)id else 0
    private fun spec(plan:Agreement,id:Int,day:Int):Task{
        if(plan.source=="learning")return Task(id,day,"$id-$day",1,1,day,0,false)
        val g=kind(id);val level=plan.level-1
        val qty=ceil(sizes[g][level]/(if(day==5)3.0 else if(day==6)2.0 else 1.0)).toInt()
        val min=max(5,(times[g][level]*(if(day==5).8 else if(day==6).7 else 1.0)).roundToInt())
        return Task(id,day,"$id-$day",qty,min,day,0,false)
    }
    fun roll(m:MissionState,plan:Agreement=m.plan):List<Task> = plan.ids.flatMap{id->(0..6).map{spec(plan,id,it)}}.map{t->
        val p=m.progress[t.key]
        t.copy(due=m.moves[t.key]?:t.day,n=p?.n?:0,done=p?.goalMet==true||(p?.goalMet==null&&(p?.n?:0)>=t.qty))
    }.filter{it.due>=0}
    fun percent(a:List<Task>)=if(a.isEmpty())0 else (a.count{it.done}*100.0/a.size).roundToInt()
    private fun remaining(a:List<Task>)=a.sumOf{ceil(it.min*max(0.0,1-it.n.toDouble()/it.qty)).toInt()}
    fun total(ps:List<Person>)=ps.sumOf{it.amount}
    fun totalPay(ps:List<Pay>)=ps.sumOf{it.amount}
    fun approved(m:MissionState)=m.people.filter{it.status=="ok"}
    fun openIssues(m:MissionState)=m.issues.filter{it.answer.isEmpty()}
    fun daysDone(m:MissionState)=roll(m).groupBy{it.due}.count{(_,a)->a.all{it.done}}

    fun settle(m:MissionState){
        if(m.phase!="active"||m.day!=6||openIssues(m).isNotEmpty())return
        val a=roll(m);val ok=a.isNotEmpty()&&a.all{it.done}
        m.phase=if(ok)"won" else "lost"
        val report=Report(m.week,ok,a.map{Past(it.id,it.done)},percent(a),
            if(ok)approved(m).map{Pay(it.name,it.amount,it.once,pid=it.id)}.toMutableList() else mutableListOf())
        m.history=(listOf(report)+m.history.filter{it.week!=m.week}).toMutableList()
    }
    fun activate(m:MissionState){
        if(m.people.firstOrNull()?.status!="ok"||m.phase!="pending")return
        val start=if(dow(today())!=0)add(monday(),7) else monday()
        val last=m.history.firstOrNull()?.week
        m.week=if(last!=null&&last>=start)add(last,7) else start
        m.phase=if(m.week>today())"warm" else "active";m.day=0;m.clock=today()
    }
    fun next(m:MissionState){
        if(m.phase!="won"&&m.phase!="lost")return
        val was=m.people.firstOrNull()
        m.people=m.people.filter{it.status=="ok"&&!it.once}.toMutableList()
        val change=m.next
        if(m.people.isNotEmpty()&&change!=null&&m.people[0]===was){m.plan=change.plan;m.people[0].amount=change.amount}
        m.next=null;m.change=null;m.part++;m.day=0;m.moves=mutableMapOf();m.progress=mutableMapOf();m.issues=mutableListOf();m.week=add(m.week,7)
        m.phase=if(m.people.isNotEmpty())"active" else "ended";m.clock=today()
    }
    /** 못 마쳤던 주의 기록을 후원자가 인정해 주면 다시 셈한다 */
    fun recheck(m:MissionState){
        if(m.phase!="lost"||openIssues(m).isNotEmpty()||m.history.firstOrNull()?.let{it.week==m.week&&!it.ok}!=true||percent(roll(m))!=100)return
        m.phase="active";m.day=6;settle(m)
    }
    fun step(m:MissionState){
        when(m.phase){
            "warm"->{m.phase="active";m.day=0}
            "active"->if(m.day==6)settle(m) else m.day++
            else->next(m)
        }
    }
    fun sync(m:MissionState){
        if(m.clock==today())return
        m.clock=today()
        if(m.phase=="warm"&&m.week<=today())m.phase="active"
        if(m.phase=="active"&&m.week<=today()){
            if(m.week<monday()){m.day=6;settle(m)}else m.day=max(m.day,dow(today()))
        }
    }
    // 못 한 과제를 남은 날에 나눠 담는다 (웹 Week.move). 옮길 수 없으면 이유를 돌려준다
    fun move(m:MissionState,from:Int,catchUp:Boolean):String{
        val tasks=roll(m);val pending=tasks.filter{!it.done&&if(catchUp)it.due<m.day else it.due==from}
        if(pending.isEmpty())return "옮길 과제가 없어요."
        val load=IntArray(7){d->remaining(tasks.filter{it.due==d})}
        val moves=m.moves.toMutableMap()
        for(t in pending){
            val min=remaining(listOf(t))
            val d=(0..6).filter{it>=(if(catchUp)m.day else from+1)&&load[it]+min<=180}.minByOrNull{load[it]}
                ?:return "이번 주에 분배할 시간이 부족해요. 후원자에게 일정 제외를 요청할 수 있어요."
            moves[t.key]=d;load[d]+=min
        }
        m.moves=moves;return ""
    }
    fun sample(n:Int):MissionState{
        val m=MissionState()
        if(n<=1)return m
        m.day=3;m.plan.ids=when(n){2->listOf(0);3->listOf(0,1,2,4);else->listOf(0,1,2)};m.phase=if(n<=3)"new" else if(n<=6)"pending" else "active"
        m.people=mutableListOf(Person(status=if(n<=4)"wait" else if(n==5)"offer" else if(n==6)"no" else "ok"))
        if(n in listOf(8,9,13,15,16,17)){m.people.add(Person("아빠",10000,false,"ok"));m.people.add(Person("할머니",5000,true,"ok"))}
        if(n==5)m.people[0].offer=Offer(15000,false,3,"조금 더 도전해 보면 어때?")
        if(n==6)m.people[0].msg="이번 주는 한 과목으로 시작해 볼까?"
        if(n==7){m.week=add(m.week,7);m.day=0;m.phase="warm"}
        if(n==10)m.day=5
        if(n==12)m.plan.mode=1
        if(n in listOf(13,14,15,16,19,25))m.day=6
        if(n==18)m.people[0].once=true
        if(n==19)m.part=3
        if(n==21){m.phase="paused";m.reason="가족 여행"}
        if(n==22)m.next=Change(10000,Agreement(m.plan.ids,1,m.plan.mode,m.plan.source))
        if(n==23)m.phase="ended"
        if(n==24)m.people[0].msg="이번 주도 응원할게!"
        if(n>=8){
            for(t in roll(m)){
                if(t.due<m.day-(if(n==10)1 else 0)||n==9&&t.due==m.day||n in listOf(13,15,16,25))m.progress[t.key]=Prog(t.qty)
                else if(t.due==m.day&&n in listOf(8,17,19))m.progress[t.key]=Prog(t.qty-1)
            }
            if(n==11)m.issues.add(Issue("skip",3,"","몸이 아파서 오늘 하루 쉬고 싶어요."))
            if(n==20)m.issues.add(Issue("record",3,"0-3","수학을 마쳤는데 기록이 누락됐어요."))
            if(n==25)m.issues.add(Issue("review",6,"1-6","주간 확인 시험의 학습 기록을 한 번 더 확인해 주세요."))
            if(n in listOf(13,14,15,16))settle(m)
            if(n==15){m.history[0].pay[0].status="paid";m.history[0].pay[1].status="sent"}
            if(n==16)m.history[0].pay.forEach{it.status="paid"}
            val past=roll(m).map{Past(it.id,true)}
            for(i in 1..(if(n==19)3 else 1))m.history.add(Report(add(m.week,-7L*i),true,past,100,mutableListOf(Pay("엄마",10000,false,"paid"))))
        }
        return m
    }
}
