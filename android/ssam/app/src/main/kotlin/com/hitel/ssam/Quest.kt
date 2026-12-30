package com.hitel.ssam

// 7일 용돈미션: 마을(교재)마다 하나씩 돈다. 해내면 부모님이 확인하면서 다음 미션을 승인하고, 하루를 거르면 첫날부터 다시 시작한다.
// 셈은 서버의 quests.ts와 같다. 로그인하지 않았거나 서버가 아직 모르면 이 폰에만 적는다
import android.content.Context
import androidx.compose.runtime.*
import com.google.gson.*
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import java.time.LocalDate

/** state: ask 승인 기다림, run 하는 중, won 해냄, paid 보냄, got 받음, fail 다시 시작함. start: 첫날, at: 끝난 날, here: 학생의 폰에서 확인함 */
data class Quest(val id:String="q-"+uid(),val village:String="",val name:String="",val coach:String="",val count:Int=5,val amount:Int=0,val pid:String="",val who:String="",
    val state:String="ask",val start:String="",val days:Int=0,val at:String="",val say:String="",val here:Boolean=false)
/** 용돈을 주는 사람과 이어진 정도. code: 아직 이어지지 않았을 때 보낼 코드 */
data class QuestLink(val pid:String="",val who:String="",val code:String="",val linked:Boolean=false,val name:String="")
/** 내가 응원하는 학생 */
data class Helping(val id:String="",val student:String="",val who:String="",val today:Map<String,Boolean> = emptyMap(),val rows:List<Quest> = emptyList())

object QuestRule{
    const val LENGTH=7
    private fun add(d:String,n:Long)=LocalDate.parse(d).plusDays(n).toString()
    private fun next(q:Quest)=q.copy(id="q-"+uid(),state="ask",start="",days=0,at="",say="",here=false)
    /** 오늘까지의 기록으로 앞으로 돌린다 */
    fun tick(rows:List<Quest>,done:(String)->Set<String>,now:String=today()):List<Quest> = rows.flatMap{q->
        if(q.state!="run")listOf(q) else{
            val d=done(q.village);var n=0;var at=q.start
            while(n<LENGTH&&at in d){n++;at=add(at,1)}
            val first=if(now in d)1 else 0
            when{
                n==LENGTH->listOf(q.copy(days=n,state="won",at=add(at,-1)),next(q))
                // 하루도 하지 못했으면 실패로 남기지 않고 오늘부터 다시 센다
                at<now&&n==0->listOf(q.copy(start=now,days=first))
                at<now->listOf(q.copy(days=n,state="fail",at=at),next(q).copy(state="run",start=now,days=first,here=q.here))
                else->listOf(q.copy(days=n))
            }
        }
    }
    /** 승인. 앞 미션을 끝낸 날과 겹치지 않게 그다음 날부터 센다 */
    fun approve(rows:List<Quest>,id:String,now:String=today()):List<Quest>{
        val q=rows.find{it.id==id&&it.state=="ask"}?:return rows
        val last=rows.filter{it.village==q.village&&it.state in setOf("won","paid","got")}.maxOfOrNull{it.at}.orEmpty()
        return rows.map{if(it.id==id)it.copy(state="run",start=if(last>=now)add(last,1) else now,days=0,here=true) else it}
    }
    /** 학생이 한 일 하나를 이 폰의 장부에 적는다. 부모님의 폰이 이어져 있으면 승인과 지급은 적지 않는다 */
    fun act(rows:List<Quest>,o:Map<String,Any?>,alone:(String)->Boolean,now:String=today()):List<Quest>{
        val id=o["id"] as? String;val q=rows.find{it.id==id}
        fun swap(f:(Quest)->Quest)=rows.map{if(it===q)f(it) else it}
        return when(o["t"]){
            "make"->if(q!=null||rows.any{it.village==o["village"]&&it.state in setOf("ask","run")})rows else rows+json.fromJson(json.toJson(o-"t"),Quest::class.java)
            "edit"->if(q?.state=="ask")swap{it.copy(count=(o["count"] as Number).toInt(),amount=(o["amount"] as Number).toInt(),coach=(o["coach"] as? String)?.ifEmpty{null}?:it.coach,say="")} else rows
            "drop"->if(q?.state=="ask"||q?.state=="run")rows-q else rows
            "here"->if(q?.state=="ask"&&alone(q.pid))approve(rows,q.id,now) else rows
            "pay"->if(q?.state=="won"&&alone(q.pid))swap{it.copy(state="paid",here=true)} else rows
            "got"->if(q?.state=="paid")swap{it.copy(state="got")} else rows
            "name"->rows.map{if(it.village==o["village"])it.copy(name=o["name"].toString()) else it}
            else->rows
        }
    }
}

object Quests{
    var rows by mutableStateOf<List<Quest>>(emptyList())
        private set
    var links by mutableStateOf<List<QuestLink>>(emptyList())
        private set
    var helping by mutableStateOf<List<Helping>>(emptyList())
        private set
    /** 직접 고친 마을 이름 */
    var names by mutableStateOf<Map<String,String>>(emptyMap())
        private set
    /** 서버가 7일 미션을 아는지. 모르면 부모님은 이 폰에서 확인한다 */
    var live by mutableStateOf(false)
        private set
    var note by mutableStateOf("")
    private var out=listOf<Map<String,Any?>>()
    private var app:Context?=null
    private var life=0
    private var wait:Job?=null
    private var busy=false
    private var again=false
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    /** 마을마다 하루 분량을 다 푼 날들 */
    private var done:Map<String,List<String>> = emptyMap()
    private fun prefs()=app?.getSharedPreferences("ssam_village",0)
    private inline fun <reified T> read(key:String):T?=runCatching{json.fromJson<T>(prefs()?.getString(key,null),object:TypeToken<T>(){}.type)}.getOrNull()
    fun load(c:Context){
        life++;busy=false;again=false;wait?.cancel();app=c.applicationContext;note="";helping=emptyList()
        rows=read<List<Quest>>("quests").orEmpty();links=read<List<QuestLink>>("quest-links").orEmpty();names=read<Map<String,String>>("names").orEmpty();out=read<List<Map<String,Any?>>>("quest-out").orEmpty();live=prefs()?.getBoolean("quest-live",false)==true
    }
    private fun store(){prefs()?.edit()?.putString("quests",json.toJson(rows))?.putString("quest-links",json.toJson(links))?.putString("names",json.toJson(names))?.putString("quest-out",json.toJson(out))?.putBoolean("quest-live",live)?.apply()}
    private fun alone(pid:String)=links.none{it.pid==pid&&it.linked}
    fun link(pid:String)=links.find{it.pid==pid}
    /** 수업 기록이 바뀔 때마다 부른다 */
    fun touch(classes:List<Enrollment>){
        done=classes.associate{e->e.course.id to e.days.filter{it.quantity>0&&it.report.progress>=it.quantity}.map{it.date}.sorted().takeLast(40)}
        settle();if(rows.isNotEmpty())soon()
    }
    private fun settle(){
        var next=QuestRule.tick(rows,{done[it].orEmpty().toSet()})
        // 용돈 없이 하는 미션은 기다릴 사람이 없으니 바로 이어진다
        for(q in next.filter{it.state=="ask"&&it.amount==0&&alone(it.pid)}){next=QuestRule.tick(QuestRule.approve(next,q.id),{done[it].orEmpty().toSet()});if(Cloud.signedIn)out=out+mapOf("t" to "here","id" to q.id)}
        if(next!=rows){rows=next;store()}
    }
    private fun act(vararg ops:Map<String,Any?>){
        for(o in ops)rows=QuestRule.act(rows,o,::alone)
        if(Cloud.signedIn)out=out+ops;settle();store();soon(200)
    }
    fun of(village:String)=rows.filter{it.village==village}
    /** 지금 보여 줄 미션: 하는 중, 없으면 승인을 기다리는 것 */
    fun now(village:String)=rows.lastOrNull{it.village==village&&it.state=="run"}?:rows.lastOrNull{it.village==village&&it.state=="ask"}
    /** 해냈는데 아직 받지 못한 용돈 */
    val owed get()=rows.filter{it.state=="won"||it.state=="paid"}
    val received get()=rows.filter{it.state=="got"}.sumOf{it.amount}
    fun make(village:String,name:String,coach:String,count:Int,amount:Int,who:String):Quest?{
        val pid=links.find{it.who==who}?.pid?:rows.find{it.who==who}?.pid?:("p-"+uid().take(12))
        val q=Quest(village=village,name=name,coach=coach,count=count,amount=amount,pid=pid,who=who)
        act(mapOf("t" to "make","id" to q.id,"village" to village,"name" to name,"coach" to coach,"count" to count,"amount" to amount,"pid" to pid,"who" to who,"state" to "ask"));return now(village)
    }
    fun edit(q:Quest,count:Int,amount:Int,coach:String="")=act(mapOf("t" to "edit","id" to q.id,"count" to count,"amount" to amount,"coach" to coach))
    fun drop(q:Quest)=act(mapOf("t" to "drop","id" to q.id))
    /** 부모님이 이 폰에서 승인 */
    fun here(q:Quest)=act(mapOf("t" to "here","id" to q.id))
    /** 부모님이 이 폰에서 지급을 적고, 준비된 다음 미션까지 승인 */
    fun pay(q:Quest,next:Boolean){act(mapOf("t" to "pay","id" to q.id));if(next)rows.lastOrNull{it.village==q.village&&it.state=="ask"}?.let(::here)}
    /** 시험에서만 쓴다: 미션이 며칠 전에 시작한 것으로 한다 */
    internal fun backdate(village:String,n:Long){rows=rows.map{if(it.village==village&&it.state=="run")it.copy(start=LocalDate.parse(today()).minusDays(n).toString()) else it};settle();store()}
    fun got(q:Quest)=act(mapOf("t" to "got","id" to q.id))
    fun rename(village:String,name:String){names=if(name.isBlank())names-village else names+(village to name.trim().take(12));act(mapOf("t" to "name","village" to village,"name" to shown(village)))}
    fun shown(village:String)=names[village]?:shortNames(Town.book.villages.map{it.id to it.name})[village]?:Town.name(village)

    fun soon(ms:Long=1500){if(!Cloud.signedIn||app==null)return;wait?.cancel();wait=scope.launch{delay(ms);pull()}}
    /** 서버와 맞춘다. 부모님이면 학생들의 미션도 받는다 */
    suspend fun pull():Boolean=withContext(Dispatchers.Main.immediate){
        if(!Cloud.signedIn||app==null)return@withContext false
        if(busy){again=true;return@withContext false}
        busy=true;val born=life;var ok=false
        try{
            do{
                again=false
                // 서버에 처음 올릴 때는 이 폰에 적어 둔 것을 차례로 다시 보낸다
                val seed=if(live)emptyList() else rows.filter{it.state in setOf("ask","run")}.flatMap{q->listOf(mapOf("t" to "make","id" to q.id,"village" to q.village,"name" to q.name,"coach" to q.coach,"count" to q.count,"amount" to q.amount,"pid" to q.pid,"who" to q.who))+(if(q.state=="run")listOf(mapOf("t" to "here","id" to q.id)) else emptyList())}
                val send=if(live)out else seed
                val o=withContext(Dispatchers.IO){Cloud.ask("POST","/v1/quest",mapOf("ops" to send,"done" to done))}
                if(born!=life)return@withContext false
                val left=if(live)out.drop(send.size) else emptyList();val first=!live;live=true;out=left;take(o,left.isEmpty(),first);ok=true
            }while(out.isNotEmpty()||again)
            note=""
        }catch(e:CancellationException){throw e}
        catch(e:Exception){if(born==life){if(e is CloudError&&e.code==404)live=false;note=if(e is CloudError&&e.code==404)"" else netWhy(e)}}
        finally{if(born==life)busy=false}
        ok
    }
    private fun take(o:JsonObject,all:Boolean,first:Boolean=false){
        links=o.getAsJsonArray("links").map{json.fromJson(it,QuestLink::class.java)}
        helping=o.getAsJsonArray("helping").map{json.fromJson(it,Helping::class.java)}
        if(all){val got=o.getAsJsonArray("rows").map{json.fromJson(it,Quest::class.java)};val ids=got.map{it.id}.toSet()
            // 서버가 없던 때에 끝낸 미션의 기록은 이 폰에 남긴다
            rows=(if(first)rows.filter{it.id !in ids&&it.state !in setOf("ask","run")} else rows.filter{it.id !in ids&&it.here&&it.state in setOf("got","fail")})+got}
        store()
    }
    private suspend fun ask(path:String,body:Any):String=withContext(Dispatchers.Main.immediate){
        if(!Cloud.signedIn)return@withContext "로그인해 주세요."
        try{val o=withContext(Dispatchers.IO){Cloud.ask("POST",path,body)};live=true;take(o,out.isEmpty());""}catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)}
    }
    suspend fun join(code:String)=ask("/v1/quest/join",mapOf("code" to code))
    suspend fun unlink(pid:String)=ask("/v1/quest/unlink",mapOf("pid" to pid))
    suspend fun leave(h:Helping)=ask("/v1/quest/unlink",mapOf("link" to h.id))
    /** 부모님의 답. act: ok 승인, no 다음에, pay 보냈어요 */
    suspend fun answer(h:Helping,q:Quest,act:String,amount:Int?=null,count:Int?=null,next:Boolean=true,say:String="")=ask("/v1/quest/answer",mapOf("link" to h.id,"id" to q.id,"do" to act,"next" to next,"say" to say)+listOfNotNull(amount?.let{"amount" to it},count?.let{"count" to it}))
}

private val drop1=Regex("\\([^)]*\\)|\\[[^\\]]*\\]|【[^】]*】|\\d{2}\\s*개정|개정판|\\b20\\d{2}(학년도|년)?|문제집|교재|기출문제|족보|자습서|[_·|]")
private val subjects9=listOf("수학","영어","국어","과학","사회","역사","한국사","물리","화학","생명","지구","한문","기술")
private fun wide9(t:String)=t.replace(Regex("확\\s*[-–—·_/]?\\s*통(?![가-힣])"),"확률과 통계")
/** 화면 위에 적는 교재 이름. 줄이지 않는다 */
fun fullName(title:String)=wide9(title.removeSuffix(".pdf")).replace(drop1," ").split(Regex("\\s+")).filter{w->w.any{it.isLetterOrDigit()}}.joinToString(" ").ifEmpty{title.trim()}
/** 교재 이름을 마을 이름으로 줄인다. 겹치면 학년이나 과목을 붙인다 */
fun shortName(title:String):String{
    val t=fullName(title);if(t.startsWith("확률과 통계"))return "확률과 통계"
    val words=t.split(' ')
    val school=words.find{Regex(".{1,8}(초|중|고)(등?학교)?").matches(it)&&it.length>2}
    if(school!=null){val s=school.replace(Regex("(초|중|고)등?학교$"),"$1");val sub=subjects9.find{it in t};return if(sub!=null&&sub !in s)"$s $sub" else s}
    val first=words.first();val second=words.getOrNull(1)
    // 낱말 하나로는 무엇인지 모를 때(두 글자보다 짧거나 학년·과목뿐일 때)는 다음 낱말까지 쓴다
    val vague=first.length<2||Regex("(초|중|고)?(등|학)?\\d?|중학|고등").matches(first)||first in subjects9
    return (if(vague&&second!=null)"$first $second" else first).take(10)
}
private fun gradeMark(title:String)=Regex("(초|중|고)(?:등|학교|학)?\\s*(?:수학|영어|국어|과학|사회|역사)?\\s*(\\d)").find(title)?.let{it.groupValues[1]+it.groupValues[2]}
fun shortNames(all:List<Pair<String,String>>):Map<String,String>{
    val short=all.associate{(id,t)->id to shortName(t)}.toMutableMap()
    for((_,same) in all.groupBy{short.getValue(it.first)}.filter{it.value.size>1}){
        val marks=same.map{(_,t)->listOf(gradeMark(t),subjects9.find{it in t},t.takeLast(4).trim())}
        val k=(0..2).firstOrNull{i->marks.all{it[i]!=null}&&marks.map{it[i]}.distinct().size==marks.size}
        same.forEachIndexed{i,(id,_)->short[id]=short.getValue(id)+" "+(k?.let{marks[i][it]}?:"${i+1}")}
    }
    return short
}
