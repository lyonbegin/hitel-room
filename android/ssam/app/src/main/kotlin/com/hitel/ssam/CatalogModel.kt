package com.hitel.ssam

// 웹 자료탐색·쌤 찾기·학교 시험 족보의 자료와 계산 (home-review/course-catalog.js, index.html)
import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

class KCourse(val id:String,val title:String,val level:String,val grade:Int,val term:String,val subject:String,
    val goals:List<String>,val kind:String,val focus:String,val prep:Boolean,val tags:List<String>,val sources:List<Int>)
class Doc(val id:String,val title:String,val type:String,val edition:String)
data class CoverBook(val isbn:String="",val title:String="",val publisher:String="",val query:String="")
class Source(val academy:String="",val course:String="",val status:String="",val date:String="",val urls:List<String> = emptyList())
class Unit_(val name:String,val question:String,val choices:List<String>,val answer:Int,val explanation:String)
class Sample(val id:String,val subject:Int,val title:String,val goal:String,val units:List<Unit_>,
    val status:String="ready",val count:Int=0,val wrong:List<Int> = emptyList(),val hours:Int=0)
class Track(val id:String,val name:String,val weeks:List<String>,val mode:List<String>)
class Seed(val id:String,val level:String,val subject:String,val grade:Int,val title:String,val pre:String,val q:String,val choices:List<String>,val answer:Int,val why:String,
    val help:String,val helpChoices:List<String>,val helpAnswer:Int,val helpWhy:String)
class Paper(val school:String,val level:String,val grade:Int,val subject:String,val year:Int,val term:String)
class Line(val subject:String,val headline:String,val title:String,val desc:String)
class ExamQ(val number:Int=0,val page:Int=0,val unit:String="",val question:String="",val choices:List<String> = emptyList(),val answer:Int=0)
class Exam(val id:String="",val school:String="",val level:String="",val grade:Int=0,val subject:String="",val year:Int=0,val term:String="",
    val course:String="",val pages:List<Int> = emptyList(),val questions:List<ExamQ> = emptyList())
class School(val id:String,val name:String,val region:String,val level:String)

data class Profile(val school:String,val level:String,val grade:Int,val books:List<Int>,val academy:String)

internal val goalText=linkedMapOf("내신" to "내신 대비","선행" to "선행","심화" to "심화","대회" to "대회 대비","입시" to "입시 대비","논술" to "논술","자격" to "시험 대비","프로젝트" to "프로젝트","역량" to "역량 강화","개념" to "개념 학습","유형" to "유형 연습","복습" to "복습","실전" to "실전 연습","수능" to "수능 대비","특강" to "특강","응용" to "응용","교재완성" to "교재 완성")
internal val courseLevels=listOf("초등","중등","고등","대학 준비","공통·미지정")

internal fun cleanText(s:String)=s.lowercase().replace(Regex("\\s+"),"")
private fun coverKey(s:String)=Normalizer.normalize(s,Normalizer.Form.NFC).lowercase().replace(Regex("[\\s·()（）\\[\\].,\\-]"),"")
private fun loose(s:String)=s.replace(Regex("20\\d{2}년?"),"").replace("22개정","")

fun Doc.shown():String{
    var v=Normalizer.normalize(title,Normalizer.Form.NFC).replace(Regex("\\s+")," ").trim()
    v=v.replace(Regex("\\s*(?:OK|최종|수정)?\\s*\\.(?:indd|pdf)\\b.*$",RegexOption.IGNORE_CASE),"")
    v=v.replace(Regex("\\s*\\((?:\\d{4}[-.]\\d{1,2}[-.]\\d{1,2}|\\d{1,2}:\\d{2}:\\d{2})[^)]*\\)\\s*$"),"")
    v=v.replace(Regex("\\s+(?:제작|수정|저장)\\s*[:：]?\\s*\\d{4}[-.]\\d{1,2}[-.]\\d{1,2}.*$"),"")
    return v.trim().ifEmpty{"자료 $id"}
}

fun KCourse.shownTitle()=title.removePrefix("공통·미지정 ").replaceFirst("개념 개념","개념").replaceFirst("영어 영어","영어")
fun KCourse.target():String{
    val short=mapOf("초등" to "초","중등" to "중","고등" to "고","대학 준비" to "대")[level].orEmpty()
    if(prep)return "예비 "+short+(if(grade>0)"$grade" else "")
    return if(grade==0)level else short+grade
}
fun KCourse.levelLabel()=if(level=="공통·미지정")"학년 공통" else target()
fun KCourse.tagLabel()=if(id.startsWith("s"))"신규 특강" else kind
fun KCourse.badge()=listOf(subject,levelLabel(),tagLabel()).joinToString(" · ")
fun KCourse.shortName()=focus.removeSuffix(" 분야 탐구")

fun durationWeeks(c:KCourse):Int{
    Regex("(\\d)주").find(c.title)?.let{return it.groupValues[1].toInt().coerceIn(2,4)}
    if("복습" in c.goals)return 2
    if(c.goals.size==1&&c.goals[0]=="개념"&&c.grade>0)return 2
    if(c.goals.size==1&&c.goals[0]=="내신")return 3
    return 4
}
fun weeklyPlan(c:KCourse):List<String>{
    val f=c.focus;val d=durationWeeks(c)
    if(d==2&&"복습" in c.goals)return listOf("직전 오답과 $f 개념 복기","변형 문제 재도전과 당일 문항 복귀")
    if(d==2)return listOf("1주 · $f 핵심 개념과 예제","2주 · 대표 유형, 오답 반영과 다음 문제 선택")
    if(d==3)return listOf("1주 · $f 진단과 학교 시험 범위 대조","2주 · 핵심 개념·유형과 연결 기출","3주 · 겹치는 문항 우선 재도전과 오답 점검")
    if(c.id.startsWith("s")){
        if(c.subject=="전문·진로")return listOf("$f 분야와 직업 알아보기","기초 용어를 사례와 연결하기","관련 자료에서 실제 적용 사례 찾기","$f 탐구 보고서 발표하기")
        if(Regex("시험|수능|모의고사|SAT|TEPS|TOEIC|능력검정").containsMatchIn(c.subject+f))return listOf("$f 출제 범위 파악하기","자주 나오는 유형 분석하기","제한 시간 안에 풀기","오답 원인별로 다시 풀기")
        return listOf("$f 핵심 개념 정리","대표 예제와 풀이 비교","비슷한 문제를 직접 풀기","새로운 문제에 적용하기")
    }
    if("프로젝트" in c.goals)return listOf("목표와 결과물 정하기","필요한 개념·도구 익히기","결과물 제작과 수정","발표·피드백·회고")
    if(c.goals.any{it in listOf("내신","수능","대회","입시","자격")})return listOf("$f 범위와 진단","핵심 개념과 대표 유형","시간을 정한 문제 연습","오답 정리와 최종 점검")
    if("선행" in c.goals)return listOf("선수 개념 확인","$f 핵심 개념","대표 유형 적용","다음 단원 연결과 점검")
    return listOf("$f 기초 확인","핵심 개념과 예제","유형별 연습과 적용","오답 복습과 학습 결과 정리")
}
// 과정의 하루 목표 목록 (웹 dailyPlan의 주제)
fun dailyTopics(c:KCourse):List<String>{
    val weeks=weeklyPlan(c)
    val activities=listOf("개념 살펴보기","예제 확인하기","직접 적용하기","풀이 정리하기","다른 유형 익히기","복습하기","주간 점검하기")
    return (0 until weeks.size*7).map{weeks[it/7]+" · "+activities[it%7]}
}

class Catalog(context:Context){
    val courses:List<KCourse>
    val sources:List<Source>
    val docs:List<Doc>
    private val refs:Map<String,IntArray>
    val match:List<String>
    val books:LinkedHashMap<String,List<CoverBook>>
    val five:List<String>
    val samples:List<Sample>
    val tracks:List<Track>
    val seeds:List<Seed>
    val papers:List<Paper>
    val lines:List<Line>
    val exams:List<Exam>
    val schools:List<School>
    private val covers=HashMap<String,CoverBook>()
    val known:List<CoverBook>
    val lookup:Map<String,KCourse>
    private val inverse:Array<MutableList<KCourse>>
    private val names by lazy{docs.map{cleanText(Normalizer.normalize(it.title,Normalizer.Form.NFC))}}
    private val looseKeys by lazy{docs.map{loose(coverKey(it.shown()))}}
    private val bookCache=HashMap<String,Boolean>()

    init{
        val root=context.assets.open("catalog.json").bufferedReader().use{JsonParser.parseReader(it)}.asJsonObject
        val gson=Gson()
        fun JsonArray.texts()=map{it.asString}
        courses=root.getAsJsonArray("courses").map{it.asJsonArray}.map{r->
            KCourse(r[0].asString,r[1].asString,r[2].asString,if(r[3].isJsonNull)0 else r[3].asInt,r[4].asString,r[5].asString,r[6].asJsonArray.texts(),
                r[7].asString,if(r[8].isJsonNull)"" else r[8].asString,r[9].asInt==1,r[10].asJsonArray.texts(),r[11].asJsonArray.map{it.asInt})
        }
        sources=root.getAsJsonArray("sources").map{gson.fromJson(it,Source::class.java)}
        docs=root.getAsJsonArray("docs").map{it.asJsonArray}.map{r->
            fun s(i:Int)=if(r[i].isJsonNull)"" else r[i].asString
            Doc(s(0),s(1),s(2),s(3))
        }
        refs=root.getAsJsonObject("refs").entrySet().associate{(k,v)->k to v.asJsonArray.map{it.asInt}.toIntArray()}
        match=root.getAsJsonArray("match").texts()
        books=LinkedHashMap()
        root.getAsJsonObject("books").entrySet().forEach{(k,v)->books[k]=v.asJsonArray.map{gson.fromJson(it,CoverBook::class.java)}}
        five=root.getAsJsonArray("five").texts()
        samples=root.getAsJsonArray("samples").map{it.asJsonObject}.map{o->
            Sample(o["id"].asString,o["subject"].asInt,o["title"].asString,o["goal"].asString,o.getAsJsonArray("units").map{it.asJsonArray}.map{u->
                Unit_(u[0].asString,u[1].asString,u[2].asJsonArray.texts(),u[3].asInt,u[4].asString)
            },o["status"].asString,o["count"].asInt,o.getAsJsonArray("wrong").map{it.asInt},o["hours"].asInt)
        }
        tracks=root.getAsJsonArray("tracks").map{gson.fromJson(it,Track::class.java)}
        seeds=root.getAsJsonArray("seeds").map{it.asJsonArray}.mapIndexed{i,r->
            Seed("u$i",r[0].asString,r[1].asString,r[2].asInt,r[3].asString,r[4].asString,r[5].asString,r[6].asJsonArray.texts(),r[7].asInt,r[8].asString,
                r[9].asString,r[10].asJsonArray.texts(),r[11].asInt,r[12].asString)
        }
        papers=root.getAsJsonArray("papers").map{it.asJsonArray}.map{Paper(it[0].asString,it[1].asString,it[2].asInt,it[3].asString,it[4].asInt,it[5].asString)}
        lines=root.getAsJsonArray("lines").map{it.asJsonArray}.map{Line(it[0].asString,it[1].asString,it[2].asString,it[3].asString)}
        exams=root.getAsJsonArray("exams").map{gson.fromJson(it,Exam::class.java)}
        schools=root.getAsJsonArray("schools").map{it.asJsonArray}.map{School(it[0].asString,it[1].asString,it[2].asString,it[3].asString)}
        known=books.values.flatten()+root.getAsJsonArray("extra").map{gson.fromJson(it,CoverBook::class.java)}
        known.forEach{covers[coverKey(it.title)]=it}
        lookup=courses.associateBy{it.id}
        inverse=Array(docs.size){mutableListOf()}
        courses.forEach{c->refsOf(c).forEach{inverse[it/10]+=c}}
    }

    fun refsOf(c:KCourse):IntArray=refs[c.id]?:IntArray(0)
    fun docOf(ref:Int)=docs[ref/10]
    fun matchOf(ref:Int)=match[ref%10]
    fun linkedCourses(index:Int):List<KCourse> = inverse[index]
    fun docIndex(id:String)=docs.indexOfFirst{it.id==id}
    fun coverOf(d:Doc)=covers[coverKey(d.title)]

    fun eligible(c:KCourse,p:Profile?,subject:String="전체",goal:String="맞춤"):Boolean{
        if(subject.isNotEmpty()&&subject!="전체"&&subject !in c.tags)return false
        if(goal.isNotEmpty()&&goal!="맞춤"&&goal !in c.goals)return false
        if(p==null)return true
        val level=mapOf("초" to "초등","중" to "중등","고" to "고등")[p.level].orEmpty()
        return c.level==level&&!c.prep&&(c.grade==p.grade||c.grade==0)
    }
    fun bookMatches(title:String,p:Profile?):Boolean{
        if(p==null)return true
        return bookCache.getOrPut(p.level+p.grade+p.books.joinToString()+"|"+title){
            val key=loose(coverKey(title))
            val wrong=when(p.level){"중"->"고등|고[123]|수능|대수|미적분|기하|확률과통계";"고"->"중등|중[123]|초등|초[123456]";"초"->"중등|중[123]|고등|고[123]|수능";else->""}
            if(wrong.isNotEmpty()&&Regex(wrong).containsMatchIn(key))false else{
                val found=looseKeys.indices.filter{val other=looseKeys[it];other==key||other.contains(key)||key.contains(other)}
                if(found.isEmpty())p.books.any{i->books[five.getOrNull(i)].orEmpty().any{coverKey(it.title)==coverKey(title)}}
                else found.any{i->inverse[i].any{eligible(it,p)}}
            }
        }
    }
    fun courseCover(c:KCourse,p:Profile?):CoverBook?{
        for(k in refsOf(c)){val b=coverOf(docOf(k))?:continue;if(bookMatches(b.title,p))return b}
        return null
    }
    fun findDocs(q:String):List<Int>{
        val key=cleanText(Normalizer.normalize(q,Normalizer.Form.NFC))
        return docs.indices.filter{key.isEmpty()||names[it].contains(key)||docs[it].id==key}
    }
    private fun matchesText(c:KCourse,q:String)=refsOf(c).any{names[it/10].contains(q)||cleanText(match[it%10]).contains(q)}

    // 통합 검색의 쌤 결과
    fun searchCourses(q:String,p:Profile?,subject:String):List<KCourse>{
        val needle=cleanText(q)
        return courses.filter{c->eligible(c,p,subject)&&(cleanText(c.title).contains(needle)||refsOf(c).any{cleanText(match[it%10]).contains(needle)})}
    }
    fun searchDocs(q:String,p:Profile?,subject:String)=findDocs(q).filter{i->p==null||inverse[i].any{eligible(it,p,subject)}}

    private val specials=listOf("s0015","s0031","s0022","s0023","s0052","s0071","s0057","s0038")
    fun rail(p:Profile?,subject:String="전체"):List<KCourse>{
        val ids=specials.filter{id->lookup[id]?.let{eligible(it,p,subject)}==true}
        val more=courses.filter{it.id.startsWith("s")&&eligible(it,p,subject)&&it.id !in ids}.map{it.id}
        return (ids+more).take(8).mapNotNull{lookup[it]}
    }
    fun shelf(p:Profile?,subject:String,goal:String)=courses.filter{refsOf(it).isNotEmpty()&&eligible(it,p,subject,if(goal=="전체")"맞춤" else goal)}
    fun related(c:KCourse,p:Profile?):Pair<Boolean,List<KCourse>>{
        val same=courses.filter{it.id!=c.id&&refsOf(it).isNotEmpty()&&it.subject==c.subject&&eligible(it,p)}
        val broader=mapOf("실과" to listOf("기술·가정","정보"),"융합" to listOf("과학","정보"),"진로" to listOf("전문·진로"))[c.subject].orEmpty()
        val list=same.ifEmpty{courses.filter{refsOf(it).isNotEmpty()&&it.subject in broader&&eligible(it,p)}}
        fun score(x:KCourse)=(if(x.level==c.level)25 else 0)+(if(x.grade==c.grade)16 else 0)+(if(x.term==c.term)6 else 0)+(if(x.focus==c.focus)14 else 0)+(if(x.goals.any{it in c.goals})5 else 0)
        return same.isNotEmpty() to list.sortedByDescending(::score).take(3)
    }
    fun filtered(f:Filter,saved:Set<String>):List<KCourse>{
        val q=cleanText(f.q)
        return courses.filter{c->(f.mode!="new"||c.id.startsWith("s"))&&(f.mode!="linked"||refsOf(c).isNotEmpty())&&(f.level=="전체"||c.level==f.level)
            &&(f.grade=="전체"||c.grade==f.grade.toInt()||c.grade==0)&&(f.term=="전체"||c.term==f.term)&&(f.subject=="전체"||f.subject in c.tags)
            &&(f.goal=="전체"||f.goal in c.goals)&&(f.kind=="전체"||c.kind==f.kind)&&(!f.saved||c.id in saved)
            &&(q.isEmpty()||cleanText((listOf(c.title)+c.tags+c.goals+c.sources.flatMap{listOf(sources[it].course,sources[it].academy)}).joinToString(" ")).contains(q)||matchesText(c,q))}
    }
    val subjects:List<String> by lazy{
        val ko=Collator.getInstance(Locale.KOREAN)
        courses.flatMap{it.tags}.distinct().sortedWith{a,b->ko.compare(a,b)}
    }
    // 학교·학년 설정의 관심 과목
    val interests:List<Pair<String,String>> by lazy{
        val first=listOf("수학","영어","과학")
        (first+subjects.filter{it !in first}).mapIndexed{i,s->(if(i<3)"a${i+1}" else "subject-$i") to s}
    }
    fun subjectCourse(subject:String)=samples.find{five.getOrNull(it.subject)==subject}
}

data class Filter(val mode:String="all",val match:String="전체",val book:String="",val docType:String="전체",val docQuery:String="",val docLimit:Int=8,
    val level:String="전체",val grade:String="전체",val term:String="전체",val subject:String="전체",val goal:String="전체",val kind:String="전체",
    val saved:Boolean=false,val q:String="",val limit:Int=24,val selected:String="")
data class Browse(val subject:String="전체",val goal:String="전체",val type:String="전체",val query:String="",val book:String="0,0",
    val course:String="",val rank:String="수학",val period:String="이번 주")
data class StudyState(val school:String="",val grade:String="",val subject:String="전체",val term:String="전체",val year:String="전체",val exam:String="exam-1",
    val book:String="0,0",val paperSelected:List<String> = emptyList(),val bookSelected:List<String> = emptyList(),val scope:List<Int> = emptyList(),val mix:String="혼합")
data class Kept(val saved:List<String> = emptyList(),val books:Map<String,String> = emptyMap(),val owned:List<String> = emptyList(),
    val schoolId:String="",val region:String="",val ownedIndex:List<Int> = emptyList(),val academy:String="")

data class Material(val title:String,val subject:String,val unit:String,val questions:List<List<String>>,val bookRef:String?=null){
    fun text()="$title · $unit 범위를 공부하고 싶어요."+questions.mapIndexed{i,q->"\n${i+1}. ${q.first()}"+q.drop(1).mapIndexed{j,v->"  ${j+1}) $v"}.joinToString("")}.joinToString("")
}

// 화면 이동과 화면별 선택 상태
class Explore(private val app:Application){
    private val prefs=app.getSharedPreferences("ssam_extra",0)
    private val gson=Gson()
    val catalog by lazy{Catalog(app)}
    private val shop=lazy{Store(app)}
    val store by shop
    val exams=Exams()
    val storeOpen get()=shop.isInitialized()
    val pages=mutableStateListOf<String>()
    var menu by mutableStateOf(false)
    var profileSheet by mutableStateOf(false)
    var missing by mutableStateOf("")
    var material by mutableStateOf<Material?>(null)
    var docSheet by mutableIntStateOf(-1)
    var unit by mutableIntStateOf(0)
    var from=Screen.Home
    var room:TCourse?=null
    // 체험 예시는 앱을 새로 켜면 꺼진다 (웹 sessionStorage)
    var example by mutableStateOf(false)
    var modal by mutableStateOf<ClassModal?>(null)
    var choice by mutableIntStateOf(-1)
    var checked by mutableStateOf(false)
    var classFilter by mutableStateOf("all")
    var wrongFilter by mutableStateOf("전체")
    var timedSubject by mutableStateOf("수학")
    var trackId by mutableStateOf("basic")
    var week by mutableIntStateOf(0)
    var attempt by mutableStateOf<Attempt?>(null)
    var printId by mutableStateOf("math-powers:0")
    var printQuery by mutableStateOf("")
    var homeHidden by mutableStateOf(false)
    var homeGoal by mutableStateOf("맞춤")
    var homePick by mutableStateOf("교재별")
    var homeSubject by mutableIntStateOf(0)
    var filter by mutableStateOf(Filter())
    var browse by mutableStateOf(Browse())
    private fun <T> read(key:String,type:Class<T>):T?=prefs.getString(key,null)?.let{runCatching{gson.fromJson(it,type)}.getOrNull()}
    private var keptState by mutableStateOf(read("catalog",Kept::class.java)?:Kept())
    var kept:Kept
        get()=keptState
        set(value){keptState=value;prefs.edit().putString("catalog",gson.toJson(value)).apply()}
    private var studyState by mutableStateOf(read("school",StudyState::class.java))
    private var demoState by mutableStateOf(read("example",Demo::class.java)?:Demo())
    var demo:Demo
        get()=demoState
        set(value){demoState=value;prefs.edit().putString("example",gson.toJson(value)).apply()}
    fun study(p:Profile?):StudyState=studyState?:StudyState(school=p?.school?:"전체",grade=p?.grade?.toString()?:"전체")
    fun keepStudy(value:StudyState){studyState=value;prefs.edit().putString("school",gson.toJson(value)).apply()}

    fun profile(school:String,grade:String):Profile?{
        val m=Regex("([초중고])\\D*([1-6])").find(grade)?:return null
        if(school.isBlank())return null
        return Profile(school,m.groupValues[1],m.groupValues[2].toInt(),kept.ownedIndex,kept.academy)
    }
}
