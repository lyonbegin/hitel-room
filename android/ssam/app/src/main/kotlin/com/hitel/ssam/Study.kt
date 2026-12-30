package com.hitel.ssam

import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

fun uid() = UUID.randomUUID().toString()
fun today() = LocalDate.now(ZoneId.of("Asia/Seoul")).toString()
data class Scene(val id:Int,val sub:String,val grade:String,val tags:String,val need:String,val title:String,val term:String,val min:Int,val units:List<List<String>>)
data class Course(val id:String,val name:String,val level:String,val grade:Int,val subject:String,val goals:List<String>,val focus:String,val books:List<String>)
data class Quiz(val id:String,val course:String,val unit:String,val question:String,val choices:List<String>,val answer:Int,val explanation:String)
data class Education(val subjects:List<String>,val subjectArt:Map<String,List<Int>>,val examples:Map<String,List<String>>,val goals:Map<String,List<String>>,val courses:List<Scene>,val quick:List<List<String>>,val aim:List<String>,val catalog:List<Course>,val quizzes:List<Quiz>)
data class Plan(val subject:String="",val grade:String="",val goal:String="전체 강좌",val title:String="새 수업",val minutes:Int=20,val quantity:Int=0,val units:List<String> = emptyList(),val detail:String="",val page:Int=0,val choice:String="",val confirmed:Boolean=false,val book:String="") {
    val description get()=listOf(grade,subject,goal,"하루 "+minutes+"분",if(quantity>0) "$quantity"+"문제씩" else "").filter{it.isNotBlank()}.joinToString(" · ")
    val teacher get()=mapOf("수학" to "수리","국어" to "글빛","영어" to "리듬","과학" to "탐구","정보" to "코딩")[subject] ?: subject
    fun revise(text:String,subjects:List<String>):Plan {
        val sub=subjects.sortedByDescending{it.length}.find{text.contains(it)} ?: subject
        val m=Regex("""([초중고])(?:등학교|학교|등)?\s*([1-6])""").find(text)?.groupValues
        val g=if(m!=null&&(m[1]=="초"||m[2].toInt()<=3)) m[1]+m[2] else grade
        fun count(pattern:String,limit:Int,default:Int)=Regex(pattern).find(text)?.groupValues?.get(1)?.toIntOrNull()?.takeIf{it in 1..limit} ?: default
        val target=listOf("내신","수능","선행","심화","기초","복습","문제집","개념").firstOrNull{text.contains(it)} ?: goal
        val changed=sub!=subject||g!=grade
        return copy(subject=sub,grade=g,goal=if(target=="기초") "개념" else target,minutes=count("""(\d+)\s*분""",180,minutes),quantity=count("""(\d+)\s*(문제|개|문항)""",100,quantity),
            title=if(changed) "$sub 수업" else title,units=if(changed) emptyList() else units,detail=text.take(300),
            page=if(Regex("다른|새로운|다시 추천").containsMatchIn(text)) page+1 else 0,choice="",confirmed=false,book="")
    }
    fun matches(c:Course):Boolean {
        val g=Regex("([초중고])([1-6])").find(grade)?.groupValues ?: return true
        return c.level=="공통·미지정" || c.level==g[1]+"등" && c.grade in listOf(0,g[2].toInt())
    }
    fun rank(rows:List<Course>):List<Course> {
        val g=Regex("([초중고])([1-6])").find(grade)?.groupValues
        val parts=("$title $detail").split(Regex("[^가-힣a-zA-Z0-9]+")).filter{it.length>1}
        val target=if(goal=="문제집") "교재완성" else goal
        val pool=rows.filter{subject.isBlank()||it.subject==subject}
        val sorted=pool.filter(::matches).ifEmpty{pool}.sortedByDescending{c->
            var score=if(g!=null&&g[1]+"등"==c.level)14 else 0
            if(g!=null&&g[2].toInt()==c.grade)score+=15
            if(target in c.goals)score+=28
            if(target in c.name)score+=8
            for(t in parts)score+=if(t in c.name||t in c.focus)15 else if(t.take(2) in c.name)4 else 0
            if(goal in listOf("내신","수능") && Regex("중간|기말|모의고사|기출").containsMatchIn(c.name))score+=5
            if(g==null&&c.level=="공통·미지정")score+=4
            score
        }
        val first=sorted.distinctBy{it.subject to it.focus}
        val ordered=first+(sorted-first.toSet())
        return (ordered+ordered).drop(page*3%ordered.size.coerceAtLeast(1)).take(minOf(3,ordered.size))
    }
}

data class Receipt(val status:String="",val progress:Int=0,val required:Boolean=false,val understood:Boolean=false,val feedback:String="",val next:String="",val question:String="",val answer:String="")
data class Day(val date:String=today(),val goal:String,val quantity:Int,val report:Receipt=Receipt(),val thread:String=uid()) {
    val done get()=report.status=="met"&&report.required&&report.understood&&report.progress==quantity
    fun accept(receipt:Receipt):Day {
        if(done||receipt.progress !in report.progress..quantity||receipt.status !in listOf("waiting","review","met")||receipt.feedback.isBlank())return this
        return copy(report=receipt).let { if(receipt.status=="met"&&!it.done)this else it }
    }
}
/** book: 이 수업에서 펴는 내 책(이 폰의 책 번호). page: 다음에 펼 쪽. coach: 고른 쌤 */
data class Enrollment(val course:Course,val plan:Plan,val days:List<Day> = emptyList(),val bookId:String?=null,val bookPage:Int=0,val coach:String?=null) {
    fun day(date:String=today()):Day {
        days.find{it.date==date}?.let{return it}
        val previous=days.filter{it.date<date}.maxByOrNull{it.date}
        val goal=previous?.report?.next?.takeIf{it.isNotBlank()}?:plan.units.getOrNull(days.count{it.date<date&&it.done})?:course.focus.ifBlank{course.name}
        return Day(date,goal,plan.quantity.takeIf{it>0}?:3)
    }
    fun save(d:Day)=copy(days=days.filterNot{it.date==d.date}+d)
}
data class Turn(val role:String,val text:String,val photos:List<String> = emptyList(),val id:String=uid(),val state:String?=null,val hidden:String="",val card:BookCard?=null,val place:String?=null,val note:Receipt?=null)
data class Session(val id:String=uid(),val name:String="자유 질문",val plan:Plan?=null,val courseId:String="",val date:String="",val turns:List<Turn> = emptyList(),val draft:String="",val photos:List<String> = emptyList(),val partial:String="",val issue:String="",val retry:Turn?=null,val scope:List<String> = emptyList())
data class Notebook(val sessions:List<Session> = emptyList(),val classes:List<Enrollment> = emptyList(),val effort:Int=1,val current:String="",val grade:String="",val school:String="")
