package com.hitel.ssam

// 웹 '나의 수업'의 자료와 계산 (home-review/learning-core.js)
import android.content.Context
import com.google.gson.Gson

data class WebCourse(val subject:String,val title:String,val book:String,val goal:String,val question:String)
internal val webCourses=listOf(
    WebCourse("수학","수열 기출 집중 분석","기출문제집","수열의 규칙을 찾고 근거 설명하기","등차수열과 등비수열은 어떤 점이 다를까요?"),
    WebCourse("영어","빈칸 추론과 문장 삽입","수능특강","문장 사이의 연결 단서로 빈칸 추론하기","빈칸 앞뒤 문장은 어떤 관계일까요?"),
    WebCourse("국어","현대시 표현법과 감상","교과서","시의 표현법과 그 효과 설명하기","가장 눈에 띄는 시어는 무엇인가요?"),
    WebCourse("수학","삼각함수의 그래프와 주기","교과서","그래프에서 기본 주기 찾기","그래프가 같은 모양으로 반복되는 간격을 찾아볼까요?"),
    WebCourse("과학","행성의 운동","기출문제집","행성의 공전 주기와 궤도의 관계 설명하기","궤도가 더 큰 행성은 공전 주기가 어떻게 달라질까요?"),
    WebCourse("정보","파이썬 알고리즘","교과서","반복문의 실행 순서 설명하기","반복문은 어떤 순서로 실행될까요?"))

fun webKey(n:Int)="web-$n"
fun webNumber(key:String)=if(key.startsWith("web-"))key.drop(4).toIntOrNull() else null
fun webEnrollment(n:Int):Enrollment{
    val c=webCourses[n]
    return Enrollment(Course(webKey(n),c.title,"공통·미지정",0,c.subject,listOf(c.goal),c.goal,listOf(c.book)),
        Plan(subject=c.subject,goal="개념",title=c.title,book=c.book,confirmed=true))
}

class DayPlan(var goal:String="",var load:String="",var rest:Boolean=false)
class Memo_(var id:String="",var text:String="",var date:String="",var teacher:String="",var courseId:String="")
class Pref(var style:String="한 번에 한 질문",var load:String="기본")
class Mark(var subject:String="",var remark:String="")
class Daily(var date:String="",var yesterday:String="",var nextStudy:String="",var grouped:List<Mark> = emptyList(),
    var count:Int=0,var completed:Int=0,var days:Int=0,var amount:Int=0)
class Hub(
    var plans:MutableMap<String,DayPlan> = mutableMapOf(),var notes:MutableList<Memo_> = mutableListOf(),
    var teachers:MutableMap<String,Pref> = mutableMapOf(),var paused:MutableList<String> = mutableListOf(),
    var reports:MutableMap<String,Daily> = mutableMapOf(),
    /** 설정에서 고른 전체 기본값. 쌤마다 따로 정한 것이 있으면 그것을 쓴다 */
    var base:Pref?=null
)
fun loadHub(context:Context):Hub=context.getSharedPreferences("ssam_extra",0).getString("hub",null)
    ?.let{runCatching{Gson().fromJson(it,Hub::class.java)}.getOrNull()}?:Hub()
fun saveHub(context:Context,hub:Hub){context.getSharedPreferences("ssam_extra",0).edit().putString("hub",Gson().toJson(hub)).apply()}

// 화면에 보이는 '하루 목표' 한 건
data class LessonRow(
    val key:String,val date:String,val id:Int,val teacher:String,val subject:String,val title:String,val book:String,
    val status:String,val goal:String,val request:String,val pending:String,val feedback:String,val next:String,
    val info:String,val linked:Boolean,val review:Boolean,val thread:String,val day:Day?
){
    val uid get()=date+"_"+key
    val done get()=status=="done"
}
