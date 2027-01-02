package com.hitel.ssam

// 문제마다 API가 미리 짠 수업(장면 화면과 갈래)을 대화에 하나씩 올린다. 글로 한 답은 폰 안의 Gemma가 갈래 번호만 고른다
import android.content.Context
import com.google.gson.*
import kotlinx.coroutines.*

data class GuideWay(val kind:String="",val `when`:String="",val button:String="",val say:String="")
data class GuideScene(val ask:String="",val see:String="",val ways:List<GuideWay> = emptyList(),val screen:String="")

object LessonGuide {
    private val head=Regex("(?m)^\\s*\\[장면[^\\]\\n]*]\\s*$")
    private val split=Regex("(?m)^\\s*\\[화면]\\s*$")
    /** AI가 보낸 수업을 장면으로 나눈다. 하나라도 읽지 못하면 null */
    fun read(raw:String):List<GuideScene>?{
        val parts=raw.replace(Regex("(?m)^\\s*```.*$"),"").split(head).drop(1)
        val out=parts.map{p->
            val two=p.split(split);if(two.size!=2)return null
            val s=runCatching{json.fromJson(two[0].trim(),GuideScene::class.java)}.getOrNull()?:return null
            val screen=two[1].trim().lines().filterNot{it.trim().startsWith("SSAM_")}.joinToString("\n")
            if(!screen.startsWith("root")||runCatching{s.ask.isNotBlank()&&s.ways.any{it.kind=="맞음"}}.getOrDefault(false).not())return null
            s.copy(screen=screen)
        }
        return out.takeIf{it.size>=3}
    }
    private fun bare(t:String)=t.filter{it.isLetterOrDigit()||it in '①'..'⑨'||it=='-'}
    /** 누른 단추처럼 글이 똑같으면 Gemma에게 묻지 않는다 */
    fun pressed(s:GuideScene,said:String)=s.ways.indexOfFirst{it.button.isNotBlank()&&bare(it.button)==bare(said)}
    fun question(s:GuideScene,said:String)="그림에 보이는 것: ${s.see}\n쌤의 질문: ${s.ask}\n갈래:\n"+
        s.ways.mapIndexed{i,w->"${i+1}. [${w.kind}] ${w.`when`}"}.joinToString("\n")+"\n\n학생의 말: \"${said.take(200)}\"\n번호:"
    fun picked(answer:String,s:GuideScene)=Regex("\\d+").find(answer)?.value?.toIntOrNull()?.minus(1)?.takeIf{it in s.ways.indices}
    private fun tagged(key:String,scene:Int)="GUIDE $key $scene"
    /** 이 문제에서 지금 학생이 보고 있는 장면. 아직 시작하지 않았으면 null */
    fun at(turns:List<Turn>,key:String)=turns.lastOrNull{it.role=="assistant"&&it.hidden.startsWith("GUIDE $key ")}?.hidden?.substringAfterLast(' ')?.toIntOrNull()
    private fun with(screen:String,say:String)=if(say.isBlank())screen else screen.replaceFirst(Regex("root\\s*=\\s*Col\\(\\s*\\["),Regex.escapeReplacement("root = Col([Text("+json.toJson(say)+", \"md\", \"info\"), "))
    fun open(scenes:List<GuideScene>,key:String)=Output(scenes[0].screen,null,hidden=tagged(key,0))
    /** 고른 갈래대로: 맞으면 다음 장면, 아니면 그 자리에서 한마디. 마지막 장면의 보기는 앱이 채점한다 */
    fun move(scenes:List<GuideScene>,key:String,now:Int,way:Int,said:String):Output{
        val s=scenes[now.coerceIn(scenes.indices)];val w=s.ways[way];val pass=w.kind=="맞음"||w.kind=="앞질러"
        if(now==scenes.lastIndex&&w.kind!="모름"&&w.kind!="딴말")return Output(asUi("확인해 볼게."),Receipt("waiting",answer=w.button.ifBlank{said}),hidden=tagged(key,now))
        return if(pass)Output(with(scenes[now+1].screen,w.say),null,hidden=tagged(key,now+1))
        else Output(asUi(w.say.ifBlank{s.ask}),null,hidden=tagged(key,now))
    }
}

/** 이 문제의 수업을 대화의 AI 자리에 끼운다. 첫 장면은 바로, 그 뒤는 단추 또는 Gemma가 고른 갈래로 */
class GuideTutor(private val app:Context,private val scenes:List<GuideScene>,private val key:String,private val now:Int?,private val said:String):TutorBackend{
    @Volatile private var job:Job?=null
    /** 학생의 답이 어느 갈래였는지. 마을에 생길 재료의 양을 정할 때 쓴다 */
    @Volatile var heard:Heard?=null;private set
    override fun cancel(){job?.cancel()}
    override fun respond(query:Request,emit:(String)->Unit):Output{
        val n=now?:return LessonGuide.open(scenes,key)
        val s=scenes[n.coerceIn(scenes.indices)]
        val hit=LessonGuide.pressed(s,said)
        if(hit>=0)heard=Heard(n,n==scenes.lastIndex,s.ways[hit].kind,s,said)
        if(hit>=0)return LessonGuide.move(scenes,key,n,hit,said)
        Gemma.check(app)
        if(Gemma.now()==null&&GemmaEngine.stand==null)throw TutorError("Gemma 모델이 아직 없어요. AI 설정에서 받아 주세요.")
        val rule=app.assets.open("guide.txt").bufferedReader().use{it.readText()}
        val answer=try{runBlocking{job=coroutineContext[Job];GemmaEngine.ask(app,GemmaAsk(rule,LessonGuide.question(s,said),limit=8,heat=.1))}}
            catch(e:GemmaDown){throw TutorError(e.message.orEmpty())}finally{job=null}
        val way=LessonGuide.picked(answer,s)?:return Output(asUi("무슨 뜻인지 한 번만 더 말해 줄래?"),null,hidden="GUIDE $key $n")
        heard=Heard(n,n==scenes.lastIndex,s.ways[way].kind,s,said)
        return LessonGuide.move(scenes,key,n,way,said)
    }
}
