package com.hitel.ssam

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.io.File

enum class Screen { Home, Classes, Tutor, Together, Missions, Explore, Reader }
/** 학생이 스스로 멈춘 것이라 화면에 알리지 않는 말 */
internal val quietIssues=setOf("답변을 중지했어요.","전송이 중단됐어요.")
class TutorModel(app:Application):AndroidViewModel(app) {
    init{Cloud.init(app);Town.load(app);Quests.load(app);Weather.load(app);Raw.load(app)}
    /** 다른 계정으로 바뀌어 더는 쓰지 않는 화면 자료. 폰에 다시 적지 않는다 */
    var gone=false
    val folder=File(app.filesDir,"photos").apply{mkdirs()}
    private val storage=app.getSharedPreferences("ssam",0)
    val data=app.assets.open("education.json").bufferedReader().use{json.fromJson(it,Education::class.java)}
    internal val prompt by lazy{app.assets.open("openui-prompt.txt").bufferedReader().use{it.readText()}}
    var book by mutableStateOf(runCatching{json.fromJson(storage.getString("study",null),Notebook::class.java)}.getOrNull()?:Notebook())
        private set
    var screen by mutableStateOf(Screen.Home)
        private set
    val explore=Explore(app)
    val reader by lazy{Reader(this)}
    // 대화에서 열면 그 대화를, 책장에서 바로 열면 그 책의 대화를 이어 간다
    fun openBook(c:BookCard){
        val b=reader.books.find{it.id==c.book}?:return
        // 수업 중에 그 교재를 보려는 것이면 대화 위에 창으로 띄운다. 풀던 문제는 그대로 둔다
        if(screen==Screen.Tutor&&lessonKey.isNotEmpty()&&reader.book?.id==b.id){reader.from=Screen.Tutor;navigate(Screen.Reader);reader.show(c.page-1,c.quote.orEmpty());return}
        if(busy){if(screen==Screen.Tutor||screen==Screen.Reader)return else stop()}
        if(screen!=Screen.Reader)reader.from=screen
        // 수업에 묶은 책은 오늘 수업의 대화로 이어 간다. 그래야 진도가 남고 몬을 만난다
        val mine=if(screen==Screen.Tutor||screen==Screen.Reader)null else book.classes.find{it.bookId==b.id}
        if(mine!=null)enter(mine)
        else if(screen!=Screen.Tutor&&screen!=Screen.Reader){
            val id="book-"+b.id
            val s=book.sessions.find{it.id==id}?:Session(id,b.title)
            record(book.copy(current=id,sessions=listOf(s)+book.sessions.filterNot{it.id==id}))
        }
        if(screen!=Screen.Reader)navigate(Screen.Reader)
        reader.open(b,c.page-1,c.quote.orEmpty(),c.mode.orEmpty())
    }
    /** 수업 대화 위에 뜬 교재 창인지. 창을 닫아도 풀던 문제는 그대로다 */
    val window get()=screen==Screen.Reader&&reader.from==Screen.Tutor&&lessonKey.isNotEmpty()
    fun leaveBook(){if(!window)reader.close();navigate(reader.from)}
    fun openChat(){if(lessonKey.isEmpty())reader.close();navigate(Screen.Tutor)}
    /** 마을 위에 덮인 화면(MoPages)의 이름과, 크게 보고 있는 마을 */
    var mo by mutableStateOf("")
    var visit by mutableStateOf("")
    /** 친구를 부를 마을 */
    var teamFor=""
    /** 새 마을의 과목 */
    var makeSubject=""
    /** 수업 중에 마을을 크게 보고 있는지 */
    var villageOpen by mutableStateOf(false)
    /** 나중에 고르기로 미뤄 둔 상 */
    var later by mutableStateOf("")
    /** 마을로 날아가는 몬 */
    var flying by mutableStateOf<Flight?>(null)
    /** 교재에서 다음 문제를 찾는 중 */
    var finding by mutableStateOf(false)
    /** 교재의 문제를 읽지 못해 다시 시도할 수 있는지 */
    var lost by mutableStateOf(false)
    fun see(village:String,panel:String=""){navigate(Screen.Home);mo="";visit=village;if(panel.isNotEmpty())Village.panel(panel)}
    /** 마을을 눌렀다: 그 마을 쌤과 바로 수업한다. 수업에서 뺀 마을은 구경만 한다 */
    fun enterVillage(id:String){book.classes.find{it.course.id==id}?.let(::lesson)?:see(id)}
    // 자료탐색·학교 시험 족보·쌤 찾기 화면 이동
    fun page(name:String){
        val pages=explore.pages
        if(screen!=Screen.Explore){
            if(screen!=Screen.Tutor)explore.from=screen
            pages.clear();navigate(Screen.Explore)
        }
        if(pages.lastOrNull()!=name)pages.add(name)
    }
    fun back(){
        val pages=explore.pages
        if(pages.isNotEmpty())pages.removeAt(pages.lastIndex)
        if(pages.isEmpty())navigate(explore.from)
    }
    fun openLearning(view:String){learnGroup=0;learn=view;navigate(Screen.Classes)}
    fun openTeacher(id:String)=openLearning("teacher\n"+id)
    // 쌤 과정을 내 수업에 담기 (웹 ensureMine)
    fun addCatalog(c:KCourse,bookTitle:String=""):Enrollment{
        book.classes.find{it.course.id==c.id}?.let{old->
            if(bookTitle.isEmpty())return old
            val next=old.copy(plan=old.plan.copy(book=bookTitle))
            record(book.copy(classes=book.classes.map{if(it.course.id==c.id)next else it}))
            return next
        }
        val title=c.shownTitle()
        val row=Enrollment(Course(c.id,title,c.level,c.grade,c.subject,c.goals,c.focus,listOf(bookTitle).filter{it.isNotEmpty()}),
            Plan(subject=c.subject,goal="개념",title=title,book=bookTitle,units=dailyTopics(c),confirmed=true))
        record(book.copy(classes=listOf(row)+book.classes))
        return row
    }
    fun addClass(e:Enrollment){record(book.copy(classes=listOf(e)+book.classes.filterNot{it.course.id==e.course.id}))}
    fun updateClass(id:String,fast:Boolean=false,f:(Enrollment)->Enrollment){record(book.copy(classes=book.classes.map{if(it.course.id==id)f(it) else it}),fast)}
    /** 마친 수업 결과를 보여 줄 대화 번호 */
    var finished by mutableStateOf("")
    var explainSheet by mutableStateOf(false)
    var bindSheet by mutableStateOf(false)
    /** 새 마을을 만드는 중 */
    var raising by mutableStateOf(false)
    /** 이 말을 소리 내어 읽어 달라. 입력창이 받아서 읽는다 */
    var readAsk by mutableStateOf("")
    /** 마을 설정과 친구 초대 코드 창 */
    var teamSheet by mutableStateOf(false)
    var codeSheet by mutableStateOf(false)
    var binding=""
    fun removeCourse(id:String){record(book.copy(classes=book.classes.filterNot{it.course.id==id}))}
    fun startCourse(c:KCourse){learnGroup=0;learn="teacher\n"+c.id;val row=addCatalog(c);lesson(row)}
    fun askAbout(course:String,topic:String){open(Session(name=course,draft="$course 과정의 '$topic' 부분을 질문할게요. "))}
    fun together(c:KCourse,bookTitle:String){
        val teacher=addCatalog(c,bookTitle).plan.teacher
        explore.room=TCourse(100+c.id.hashCode().and(0xffff),c.subject,teacher,c.shownTitle(),1,0,"",bookTitle)
        navigate(Screen.Together)
    }
    fun isBound(id:String):Boolean{
        val raw=getApplication<Application>().getSharedPreferences("ssam_extra",0).getString("mission-0",null)?:return false
        val m=runCatching{json.fromJson(raw,MissionState::class.java)}.getOrNull()?:return false
        val at=m.linked.indexOf(id)
        return at>=0&&at+6 in m.plan.ids&&m.phase in listOf("pending","warm","active","paused")
    }
    var origin=Screen.Home
    // 나의 수업에서 보고 있는 화면과 체험 예시 번호, 용돈미션을 열 때 보여줄 곳
    var learn by mutableStateOf("today")
    var learnGroup by mutableIntStateOf(0)
    var missionGroup=0
        private set
    var missionPage="missions"
        private set
    fun openClasses(group:Int=0){learnGroup=group;learn="today";navigate(Screen.Classes)}
    fun openMission(){navigate(Screen.Home);visit="";mo="money"}
    /** 예전 주간 약속. 하던 것이 있으면 설정에서 연다 */
    fun openPromise(group:Int=0,page:String="missions"){missionGroup=group;missionPage=page;navigate(Screen.Missions)}
    fun addCourse(number:Int){
        val row=webEnrollment(number)
        if(book.classes.none{it.course.id==row.course.id})record(book.copy(classes=book.classes+row))
    }
    val session get()=book.sessions.find{it.id==book.current}?:Session(id="")
    var busy by mutableStateOf(false)
        private set
    var pulse by mutableIntStateOf(0)
    var notice by mutableStateOf("")
    var injected:TutorBackend?=null
    /** 시험용 답에도 배터리를 쓰게 한다 */
    var meter=false
    /** 맞힌 문제의 몬을 고르는 창 */
    var pickOpen by mutableStateOf(false)
    private var running:TutorBackend?=null
    fun tutor():TutorBackend=Ai.tutor(getApplication(),folder)
    // 홈의 사진 질문: 대화를 열자마자 카메라를 켠다
    var cameraAsk by mutableStateOf(false)
    fun askPhoto(){open();cameraAsk=true}
    var keySheet by mutableStateOf(false)
    var voiceGuide by mutableStateOf(false)
    var voiceSetup by mutableStateOf(false)
    var gemmaSheet by mutableStateOf(false)
    var makeSheet by mutableStateOf(false)
    var loginSheet by mutableStateOf(false)
    private var afterVoice:(()->Unit)?=null
    // 음성이 준비됐으면 바로 하고, 아니면 STT·TTS 안내 창부터 띄운다
    fun withVoice(go:()->Unit){if(Speech.settled)go() else{afterVoice=go;voiceGuide=true}}
    fun runVoice(){val go=afterVoice;afterVoice=null;go?.invoke()}
    fun welcomeVoice(){Speech.check(getApplication());if(!Speech.settled&&!Speech.asked){afterVoice=null;voiceGuide=true}}
    private var task:Job?=null
    private var saving:Job?=null
    private var serial=0
    fun save(){if(!gone)storage.edit().putString("study",json.toJson(book)).apply()}
    private fun record(state:Notebook,fast:Boolean=false){
        val classes=book.classes!==state.classes
        book=state;saving?.cancel()
        if(classes){settle();Quests.touch(state.classes)}
        if(fast)saving=viewModelScope.launch{delay(350);save()} else save()
        Sync.soon(this)
    }
    /** 다른 폰에서 온 기록을 받아들인다 */
    fun take(change:(Notebook)->Notebook){book=change(book);save();settle();Quests.touch(book.classes)}
    /** 수업마다 마을 하나 */
    fun settle(){if(!gone)Town.change{it.settle(book.classes.map{c->c.course.id to c.course.name})}}
    /** 쌤에게 묻지 않고 앱이 대화에 적는 말. 배터리를 쓰지 않는다 */
    fun jot(vararg t:Turn){val s=session;change(s.copy(turns=s.turns+t))}
    fun change(s:Session,fast:Boolean=false){
        if(s.id!=book.current)return
        record(book.copy(sessions=book.sessions.map{if(it.id==s.id)s else it}),fast)
    }
    fun edit(text:String){change(session.copy(draft=text),true)}
    /** 다른 대화로 옮겨 가기 전에 받던 답을 거기까지 남기고 멈춘다 */
    private fun leaveTalk(next:String){if(busy&&next!=book.current)stop()}
    fun addPhoto(id:String,path:String){
        if(!busy&&id==book.current&&session.photos.size<3)change(session.copy(photos=session.photos+path))
        else File(folder,path).delete()
    }
    fun saveForm(id:String,turn:String,value:String){
        if(session.id==id&&session.turns.any{it.id==turn&&it.state!=value})
            change(session.copy(turns=session.turns.map{if(it.id==turn)it.copy(state=value)else it}),true)
    }
    fun configure(school:String,grade:String){record(book.copy(school=school,grade=grade))}
    fun setEffort(index:Int){record(book.copy(effort=index))}
    fun navigate(next:Screen){
        // 화면을 옮겨도 받던 답은 끝까지 받는다. 다른 대화를 열 때만 멈춘다
        // 수업을 나가면 대화 뒤에 펴 두었던 교재도 덮는다
        if(next!=Screen.Tutor&&next!=Screen.Reader&&(screen==Screen.Tutor||screen==Screen.Reader)){reader.quit();villageOpen=false;flying=null}
        if(next!=Screen.Home)visit=""
        if(next==Screen.Tutor&&screen==Screen.Reader){if(reader.from!=Screen.Tutor)origin=reader.from}
        else if(next==Screen.Tutor&&screen!=Screen.Tutor)origin=screen
        screen=next;notice="";pulse=0
    }
    fun open(s:Session=Session()){
        navigate(Screen.Tutor)
        val target=book.sessions.find{it.id==s.id}?:s
        leaveTalk(target.id)
        record(book.copy(current=target.id,sessions=listOf(target)+book.sessions.filterNot{it.id==target.id}))
    }
    fun start(p:Plan,request:String){
        open(Session(name=p.title,plan=p))
        send(Turn("user",request),p)
    }
    fun refine(text:String,reset:Boolean=false,more:Boolean=false){
        val p=session.plan?:return
        if(busy)return
        val next=when {
            reset->Plan(grade=p.grade)
            more->p.copy(page=p.page+1,choice="",confirmed=false,book="")
            else->p.revise(text,data.subjects)
        }
        send(Turn("user",text),next)
    }
    fun choose(c:Course){
        val s=session
        val p=s.plan?:return
        if(busy||p.confirmed||p.choice.isNotBlank()||c !in p.rank(data.catalog))return
        val next=p.copy(subject=c.subject,choice=c.id,units=if(p.subject==c.subject)p.units else emptyList())
        change(s.copy(plan=next,turns=s.turns+Turn("user",c.name+" 수업으로 할래요.")+Turn("assistant",asUi(c.name+" 수업을 골랐어요. "+next.description+" 조건으로 시작할까요?")),retry=null,issue="",partial="",draft=if(s.retry!=null)"" else s.draft))
    }
    fun enroll(){
        val p=session.plan?:return
        val c=data.catalog.find{it.id==p.choice&&it.subject==p.subject}?:return
        if(busy||p.confirmed||p.book.isNotEmpty()&&p.book !in c.books)return
        val next=p.copy(confirmed=true)
        val old=book.classes.find{it.course.id==c.id}
        val row=old?.copy(plan=next)?:Enrollment(c,next)
        val updated=session.copy(plan=next,turns=session.turns+Turn("user","이 수업으로 확정")+Turn("assistant",asUi("나의 수업에서 이어서 시작해요.")))
        record(book.copy(classes=listOf(row)+book.classes.filterNot{it.course.id==c.id},sessions=book.sessions.map{if(it.id==session.id)updated else it}))
        openClasses()
    }
    fun updateDay(id:String,d:Day){
        record(book.copy(classes=book.classes.map{if(it.course.id==id)it.save(d) else it}));Village.sky()
    }
    /** 화면을 옮기지 않고 오늘 수업의 대화를 고른다 */
    private fun enter(c:Enrollment){
        val d=c.day();updateDay(c.course.id,d)
        val s=book.sessions.find{it.id==d.thread}?:Session(id=d.thread,name=c.course.name,courseId=c.course.id,date=d.date)
        leaveTalk(s.id);record(book.copy(current=s.id,sessions=listOf(s)+book.sessions.filterNot{it.id==s.id}))
    }
    /** 오늘 수업: 마을 쌤과의 문답이 열린다. 교재는 뒤에 펴 두고, 볼 때만 창으로 띄운다 */
    fun lesson(c:Enrollment,page:Int=c.bookPage,quote:String=""){
        val d=c.day()
        updateDay(c.course.id,d)
        open(Session(id=d.thread,name=c.course.name,courseId=c.course.id,date=d.date))
        mo="";villageOpen=false
        val b=c.bookId?.let{id->reader.books.find{it.id==id}};if(b==null){reader.quit();return}
        reader.open(b,page);study(page,quote)
    }
    private fun brief(s:Session):String{
        val row=book.classes.find{it.course.id==s.courseId}
        val goal=row?.days?.find{it.thread==s.id}?.goal.orEmpty()
        val style=loadHub(getApplication()).let{it.teachers[s.courseId]?:it.base}?.style.orEmpty()+(row?.guide?.rule?.let{" $it"}.orEmpty())
        return "당신은 학생과 한국어로 대화하는 1:1 쌤입니다. 쉬운 말로 세 문장 안팎으로 답하고, 한 번에 한 단계씩만 알려 주세요. 문제를 물으면 답을 바로 말하지 말고 힌트나 질문을 하나 주세요. 모르는 것은 모른다고 하세요. 표와 코드는 쓰지 마세요."+
            (if(style.isEmpty())"" else " 수업 방식은 '$style'입니다.")+(if(row==null)"" else "\n수업: "+row.course.name+(if(goal.isEmpty())"" else " · 오늘의 목표: $goal"))+
            (if(screen==Screen.Reader&&!window)reader.rules("").take(3500) else reader.coaching())+(if(s.courseId.isEmpty()&&s.plan==null&&!s.id.startsWith("book-"))standing() else "")
    }
    /** 앱이 센 마을 소식 한 줄. 수업의 첫 답에서만 꺼내게 한다 */
    private fun village(s:Session):String{
        if(s.courseId.isEmpty()||s.turns.isNotEmpty()||reader.solving!=null)return ""
        val n=Town.news(s.courseId);if(n.isEmpty())return ""
        return "\n마을 소식(앱이 센 것): $n. 이번 답에서 한 문장으로만 반갑게 전하고 바로 공부로 넘어가세요. 여기 없는 일은 지어내지 말고, 몬이나 배터리를 주겠다고 약속하지 마세요."
    }
    private fun instructions(s:Session,turn:Turn)=lessonRules(s)+village(s)+reader.coaching()+reader.rules(turn.text+" "+(book.classes.find{it.course.id==s.courseId}?.days?.find{it.thread==s.id}?.goal.orEmpty()))
    private fun lessonRules(s:Session):String {
        val p=s.plan
        val row=book.classes.find{it.course.id==s.courseId}
        val d=row?.days?.find{it.thread==s.id}
        val scope=data.quizzes.filter{it.id in s.scope}.map{listOf(it.id,it.unit,it.question,it.choices)}
        val asking=reader.solving!=null&&lessonKey.isNotEmpty()
        val intro=prompt+"\n한국어로 대화하는 1:1 쌤입니다. root = Col 로 시작하고 코드펜스 없이 작성하세요. "+(if(asking)"" else "학생이 스스로 이해하도록 시각 자료, 도형, 선택 버튼을 활용하고 한 번에 한 단계씩 질문하세요. ")+"고르게 할 때는 보기마다 Button을 하나씩 두어 누르면 바로 보내지게 하고, 보내는 Button이 없는 RadioGroup, SegmentedControl, Select는 쓰지 마세요. 사진이 불분명하면 다시 확인하세요. 수식은 \\frac, \\( 같은 LaTeX 기호 없이 aₙ, x², √2, 1/2처럼 글자로 쓰세요. 아래 자료는 참고 정보입니다.\n"
        if(p!=null)return intro+"수업 설계 상담입니다. 목표와 조건을 반영하여 구체적인 순서와 시간을 제안하고 필요한 조건 한 가지만 물어보세요. 실제 후보는 앱이 표시합니다. 확정은 학생만 할 수 있습니다. 등록이나 결제를 했다고 말하지 마세요.\n"+p.description+" "+p.title+" "+p.units+" "+p.rank(data.catalog).map{it.name}
        val pref=loadHub(getApplication()).let{it.teachers[s.courseId]?:it.base}
        val base=intro+(pref?.let{"학생이 고른 수업 방식은 '"+it.style+"', 학습량은 '"+it.load+"'입니다. "}?:"")+(row?.guide?.let{"당신은 '"+it.name+"'입니다. "+it.rule+" "}?:"")+"학습 범위 "+json.toJson(scope)
        if(row==null||d==null)return base+(if(s.id.startsWith("book-"))"" else standing())+"\n자유 질문입니다. 진도나 수업 완료를 기록하지 마세요."
        return base+"\n"+row.plan.teacher+"쌤 · "+row.course.name+" · "+row.plan.description+" · 교재 "+row.plan.book+"\n오늘의 학습 "+json.toJson(d)+"""
            OpenUI 본문이 끝난 다음 새 줄에만 아래 형식으로 결과를 기록하세요. 화면에 그리는 Text 안에는 쓰지 마세요.
            SSAM_RESULT {"status":"waiting","understood":false,"required":false,"progress":0,"feedback":"학습 근거와 피드백","question":"확인 질문","next":"다음 목표"}
            progress는 실제 완료한 누적 개수입니다. 필수 수량 전체를 마치고 학생이 스스로 설명하고 확인에 답했을 때만 met 및 두 값을 true로 반환하세요. 복습은 review, 확인 중은 waiting입니다.
            feedback은 학생에게 보이는 한 문장입니다. 학생이 방금 알아낸 것이나 지금 배우는 개념을 학생에게 말하듯 쓰세요. next는 다음에 할 것을 짧게 쓰세요.
        """.trimIndent()+(if(row.bookId!=null)"\n이 수업에서는 결과 JSON에 \"answer\"도 넣으세요. 학생의 마지막 말이 중간 질문에 대한 답이 아니라 지금 푸는 문제의 최종 답일 때만 그 답을 그대로 적고, 아니면 빈칸으로 둡니다. 최종 답이 맞았다고 직접 말하지 말고 반드시 answer에 적어 앱에 넘기세요. answer를 적을 때 본문은 '확인해 볼게.' 한마디만 쓰세요. 맞고 틀림은 앱이 채점합니다." else "")
    }
    /** 미리 짠 수업의 중간 장면인지. 그때의 "3번" 같은 말은 원래 문제의 답이 아니다 */
    fun midway():Boolean{
        val c=reader.solving?:return false;val b=reader.book?:return false
        if(lessonKey.isEmpty())return false
        val scenes=Sheets.now(b.id,c)?.road?.let{LessonGuide.read(it)}?:return false
        val at=LessonGuide.at(session.turns,"${b.id}|${c.page}|${c.item}")?:return false
        return at<scenes.lastIndex
    }
    /** 풀고 있는 교재 문제에 미리 짠 수업이 있으면 그 수업이 답한다. 사진을 보낸 말은 쌤 AI에게 간다 */
    private fun guide(turn:Turn):TutorBackend?{
        val c=reader.solving?:return null;val b=reader.book?:return null
        if(lessonKey.isEmpty()||turn.photos.isNotEmpty()&&turn.text!=LEAD)return null
        val scenes=Sheets.now(b.id,c)?.road?.let{LessonGuide.read(it)}?:return null
        val key="${b.id}|${c.page}|${c.item}"
        val at=if(turn.text==LEAD)null else LessonGuide.at(session.turns,key)?:return null
        return GuideTutor(getApplication<Application>(),scenes,key,at,turn.text)
    }
    fun send(turn:Turn=Turn("user",session.draft.trim(),session.photos),plan:Plan?=null,retrying:Boolean=false){
        val old=session
        if(busy||old.id.isBlank()||turn.text.isBlank()&&turn.photos.isEmpty())return
        val next=plan?:if(retrying)old.plan else old.plan?.revise(turn.text,data.subjects)
        val s=old.copy(plan=next,draft=if(old.draft.trim()==turn.text.trim())"" else old.draft,photos=old.photos-turn.photos.toSet(),partial="",retry=turn,issue="전송이 중단됐어요.",
            name=if(old.name=="자유 질문"&&old.turns.isEmpty())turn.text.take(24).ifEmpty{"사진 질문"} else old.name)
        val gate=heartGate(next!=null)
        if(gate.isNotEmpty()){change(s.copy(issue=gate));return}
        val lesson=lessonKey;val quiz=reader.solving;var tried=""
        change(s);busy=true;pulse=0
        val backend=guide(turn)?:injected?:tutor()
        val attempt=++serial
        running=backend
        val request=Request(instructions(s,turn),s.turns+turn,book.effort,brief(s))
        fun active()=serial==attempt&&session.id==s.id&&busy
        task=viewModelScope.launch{
            try{
                val result=withContext(Dispatchers.IO){
                    var last=0L
                    backend.respond(request){part->
                        val now=System.nanoTime()
                        if(now-last>40_000_000){
                            last=now
                            viewModelScope.launch(Dispatchers.Main){if(active())book=book.copy(sessions=book.sessions.map{if(it.id==s.id)it.copy(partial=part)else it})}
                        }
                    }
                }
                if(!active())return@launch
                val completed=session.copy(turns=session.turns+turn+Turn("assistant",result.source,card=if(quiz!=null&&lesson.isNotEmpty())null else reader.check(result.card),note=result.receipt,hidden=result.hidden),partial="",issue="",retry=null)
                val classes=book.classes.map{row->
                    val d=row.days.find{it.thread==s.id&&it.date==s.date&&it.date==today()}
                    if(row.course.id!=s.courseId||d==null||result.receipt==null||row.bookId!=null&&reader.books.any{it.id==row.bookId})row else {
                        val day=d.accept(result.receipt)
                        if(day.done&&!d.done)pulse=5
                        if(day.report.status=="review")pulse=6
                        row.save(day)
                    }
                }
                record(book.copy(classes=classes,sessions=book.sessions.map{if(it.id==s.id)completed else it}))
                // 쌤의 질문에 한 답만큼 마을에 재료가 생긴다. 마지막 장면의 답은 채점한 뒤에 센다
                (backend as? GuideTutor)?.heard?.takeIf{quiz!=null&&lesson.isNotEmpty()&&(!it.last||it.kind=="모름"||it.kind=="딴말")}?.let{h->viewModelScope.launch{val near=Raw.near(getApplication<Application>(),h);Raw.earn(s.courseId,lesson+"|"+quiz!!.key,"ask${h.at}",near,Raw.ASK)}}
                heartPaid(next!=null);if(lesson.isNotEmpty()){
                    val was=book.classes.find{it.course.id==s.courseId}?.days?.find{it.thread==s.id}?.report?.progress?:0
                    // AI가 answer를 빠뜨리고 스스로 끝났다고 적었으면 학생의 마지막 말을 답으로 채점한다
                    tried=result.receipt?.let{n->n.answer.ifEmpty{if(turn.text!=LEAD&&(n.status=="met"||n.progress>was))turn.text else ""}}.orEmpty()}
                if(lesson.isNotEmpty())finishIfDone(s.courseId,lesson)
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                if(active())change(session.copy(issue=if(e is TutorError)e.message.orEmpty() else "응답을 받지 못했어요. 연결을 확인해 주세요."))
            }finally{if(serial==attempt&&busy){busy=false;running=null}}
            // 대화로 낸 최종 답이면 이어서 채점한다
            if(tried.isNotEmpty()&&quiz!=null&&serial==attempt&&session.id==s.id&&reader.solving?.key==quiz.key)reader.hand(this@TutorModel,quiz,tried,true)
        }
    }
    fun retry(){
        val s=session
        send(s.retry?:return,retrying=true)
    }
    fun stop(){
        if(!busy)return
        serial++;busy=false;task?.cancel()
        val b=running
        running=null
        viewModelScope.launch(Dispatchers.IO){b?.cancel()}
        // 내 말과 여기까지 받은 답은 대화에 남긴다
        val s=session;val t=s.retry;val half=s.partial
        val kept=if(t==null)emptyList() else listOf(t)+if(half.isBlank())emptyList() else listOf(Turn("assistant",if(half.startsWith("root"))half else asUi(half)))
        change(s.copy(turns=s.turns+kept,retry=null,partial="",issue=""))
    }
    override fun onCleared(){reader.close();running?.cancel();super.onCleared()}
}
