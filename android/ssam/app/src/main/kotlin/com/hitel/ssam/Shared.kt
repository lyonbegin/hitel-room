package com.hitel.ssam

// 마을 장부를 서버와 맞추고(TownCloud), 친구와 함께하는 마을을 한 번에 폰 한 대만 움직이게 한다(Team)
import android.content.Context
import android.util.Base64
import androidx.compose.runtime.*
import com.google.gson.*
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import java.io.*
import java.util.zip.*

data class Goal(val progress:Int=0,val quantity:Int=0,val done:Boolean=false)
/** 함께하는 친구. seat는 마을 안에서만 쓰는 번호 */
data class Friend(val seat:Int=0,val name:String="",val me:Boolean=false,val here:Boolean=false,val today:Goal?=null,val mons:Int=0)
data class TeamMon(val id:String="",val kind:Int=0,val trait:Int=-1,val who:Int=0,val mine:Boolean=false,val open:Boolean=false)
/** 친구에게 건네는 수업. 책 파일은 보내지 않는다 */
data class Lent(val course:Course?=null,val plan:Plan?=null,val book:String="")
data class Share(val id:String="",val code:String="",val name:String="",val course:Lent=Lent(),val village:String="",val rev:Int=0,val owner:Boolean=false,val runner:Int=0,
    val members:List<Friend> = emptyList(),val mons:List<TeamMon> = emptyList(),val lands:List<String> = emptyList())

data class Near(val name:String="",val n:Int=0,val full:Boolean=false)

internal fun shown(code:String)=if(code.length==8)code.take(4)+"-"+code.drop(4) else code
internal fun netWhy(e:Throwable)=when(e){is CloudError->if(e.code==404&&e.message=="없는 주소예요")"쌤 서버가 아직 이 기능을 하지 못해요." else e.message.orEmpty();is IOException->"인터넷 연결을 확인해 주세요.";else->{android.util.Log.w("SSAM","team ${e.javaClass.name} ${e.message} at ${e.stackTrace.take(4).joinToString(" < "){it.fileName+":"+it.lineNumber}}");"잠깐 문제가 생겼어요. 다시 해 주세요."}}

/** 폰의 장부에서 바뀐 일을 모아 서버에 보내고, 서버가 센 장부를 받는다. 인터넷이 없으면 모아 두었다가 보낸다 */
object TownCloud {
    var shares by mutableStateOf<List<Share>>(emptyList())
        private set
    var problem by mutableStateOf("")
        private set
    var days:()->List<Map<String,Any?>> = {emptyList()}
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var app:Context?=null
    private var out=listOf<Map<String,Any?>>()
    /** 이 장부가 서버에 올라간 적이 있는지 */
    private var linked=false
    private var wait:Job?=null
    private var busy=false
    private var again=false
    private var life=0
    private fun prefs()=app?.getSharedPreferences("ssam_village",0)
    private fun <T> list(raw:String?,t:TypeToken<List<T>>):List<T> = runCatching{json.fromJson<List<T>>(raw,t.type)}.getOrNull().orEmpty()
    fun load(c:Context){
        life++;busy=false;again=false;wait?.cancel();app=c.applicationContext;linked=prefs()!!.getBoolean("linked",false);problem=""
        out=list(prefs()!!.getString("out",null),object:TypeToken<List<Map<String,Any?>>>(){})
        shares=list(prefs()!!.getString("shares",null),object:TypeToken<List<Share>>(){});Village.loadKeep(c)
    }
    private fun store(){prefs()?.edit()?.putString("out",json.toJson(out))?.putString("shares",json.toJson(shares))?.putBoolean("linked",linked)?.apply()}

    /** 바뀐 것에서 서버에 알릴 일을 뽑는다 */
    fun events(a:TownBook,b:TownBook):List<Map<String,Any?>>{
        val o=mutableListOf<Map<String,Any?>>()
        fun e(t:String,vararg x:Pair<String,Any?>){o+=mapOf("t" to t,"eid" to uid())+x}
        // 서버는 한 번에 1000까지만 받는다. 더 크면 나눠 적는다
        fun pay(id:String,n:Int,why:String){var left=n;var i=0;while(left>0){e("spend","id" to if(i==0)id else "$id-$i","n" to minOf(left,1000),"name" to why);left-=1000;i++}}
        val had=a.villages.associateBy{it.id};for(v in b.villages)if(had[v.id]?.name!=v.name)e("village","id" to v.id,"name" to v.name)
        val paid=a.taxes.map{it.id}.toSet()
        for(r in b.taxes.asReversed())if(r.id !in paid)when(r.id.substringBefore('|')){"drip"->e("drip","id" to r.id.drop(5),"n" to r.n);"swap"->{pay("swap-"+r.id.drop(5),-r.n-TownBook.SERVER_PACK,r.why);e("swap","id" to r.id.drop(5))};"spend"->pay(r.id.drop(6),-r.n,r.why)}
        if(a.free!=b.free)e("free")
        val mons=a.mons.map{it.id}.toSet()
        for(m in b.mons)if(m.id !in mons)e("mon","id" to m.id,"kind" to m.kind,"trait" to m.trait,"village" to m.village,"key" to m.key.ifEmpty{m.id},"how" to m.how,"lesson" to m.lesson,"book" to m.book,"page" to m.page,"at" to m.at,"quote" to m.quote)
        for(l in b.lands)if(l !in a.lands)e("land","id" to l.id,"village" to l.village)
        val done=a.solved.toSet();for(k in b.solved)if(k !in done)e("pass","id" to k)
        val miss=a.missed.map{it.key}.toSet();for(m in b.missed)if(m.key !in miss)e("fail","id" to m.key,"village" to m.village,"book" to m.book,"page" to m.page,"at" to m.at,"quote" to m.quote)
        return o
    }
    fun note(a:TownBook,b:TownBook){
        if(!linked){soon();return}
        val e=events(a,b);if(e.isEmpty())return
        out=out+e;store();soon()
    }
    fun add(t:String,vararg x:Pair<String,Any?>){if(linked){out=out+listOf(mapOf("t" to t,"eid" to uid())+x);store();soon()}}
    fun soon(ms:Long=1500){if(!Cloud.signedIn||app==null)return;wait?.cancel();wait=scope.launch{delay(ms);now()}}
    /** 서버와 맞춘다. 맞췄으면 참 */
    suspend fun now():Boolean=withContext(Dispatchers.Main.immediate){mix()}
    private suspend fun mix():Boolean{
        if(!Cloud.signedIn||app==null)return false
        if(busy){again=true;return false}
        busy=true;val born=life;var ok=false
        try{
            do{
                again=false
                // 처음 올릴 때는 이 폰의 장부를 통째로 보낸다. 마을과 몬은 겹치지 않는 것만 더해지고, 세금과 배터리 팩은 서버에 장부가 없을 때 한 번만 옮겨진다
                val book=Town.book;val first=!linked
                val send=if(first)events(TownBook(),book).filter{it["t"] !in setOf("free","spend","swap","drip")} else out
                val body=mutableMapOf<String,Any?>("events" to send,"today" to days())
                if(first&&(book.villages.isNotEmpty()||book.hearts>0))body["seed"]=mapOf("hearts" to book.hearts,"free" to book.free,"coins" to book.coins)
                val asked=turn
                val o=withContext(Dispatchers.IO){Cloud.ask("POST","/v1/town",body)}
                if(born!=life)return false
                if(first){linked=true;out=events(book,Town.book)} else out=out.drop(send.size)
                store();ok=true
                // 묻는 사이에 마을을 열거나 나왔으면 이 답은 옛 모습이다. 버리고 다시 묻는다
                if(asked!=turn)again=true else if(out.isEmpty())accept(o)
            }while(out.isNotEmpty()||again)
            problem=""
        }catch(e:CancellationException){throw e}
        catch(e:Exception){if(born==life){problem=netWhy(e);ok=false}}
        finally{if(born==life)busy=false}
        return ok
    }
    private var turn=0
    /** 마을을 열거나 나온 결과를 받아 적는다 */
    private fun settle(o:JsonObject){turn++;accept(o)}
    private fun accept(o:JsonObject){
        val b=runCatching{json.fromJson(o.get("town"),TownBook::class.java)}.getOrNull()?:return
        shares=o.getAsJsonArray("shares").mapNotNull{runCatching{json.fromJson(it,Share::class.java)}.getOrNull()};store()
        val met=b.mons.map{it.key}.toSet();val old=Town.book
        Town.keep(b.copy(taxes=old.taxes,since=old.since,offers=old.offers.filter{it.key !in met},rule=old.rule))
        if(Village.world.isNotEmpty()&&shares.none{it.id==Village.world}){Village.enter("");Village.problem="함께하던 마을에서 나왔어요. 내 몬들은 내 마을로 돌아왔어요."}
    }
    /** 함께하는 마을 하나의 새 소식 */
    fun take(s:Share){if(shares.find{it.id==s.id}==s)return;shares=shares.map{if(it.id==s.id)s else it};store();Village.sync()}
    private suspend fun ask(path:String,body:Map<String,Any?>):JsonObject=withContext(Dispatchers.IO){Cloud.ask("POST",path,body)}

    /** 지금 보는 마을을 친구에게 연다. 몬과 지은 것, 돈은 그대로 옮겨 간다 */
    suspend fun open(vm:TutorModel,course:String):String=withContext(Dispatchers.Main.immediate){try{
        val row=vm.book.classes.find{it.course.id==course}
        if(row==null)"수업이 있는 마을만 함께할 수 있어요."
        else if(Village.world.isNotEmpty()||!Village.ready)"마을이 열린 다음에 다시 눌러 주세요."
        else if(!now())problem.ifEmpty{"서버와 맞추는 중이에요. 잠시 후 다시 눌러 주세요."}
        else{
            val o=ask("/v1/share",mapOf("village" to course,"circle" to Belong.now.key,"course" to Lent(row.course,row.plan,row.plan.book)))
            val id=o.get("id").asString
            val text=runCatching{json.fromJson(Village.call("G9.fork(${json.toJson(course)},${json.toJson(id)})"),String::class.java)}.getOrNull().orEmpty()
            Team.plant(id,text);settle(o);Village.look(course);""
        }
    }catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)}}
    /** 초대 코드로 들어간다. 같은 수업이 없으면 내 수업에 더한다 */
    suspend fun join(vm:TutorModel,code:String):String=withContext(Dispatchers.Main.immediate){try{
        now()
        val o=ask("/v1/share/join",mapOf("code" to code))
        val l=json.fromJson(o.get("course"),Lent::class.java);val c=l.course!!
        if(vm.book.classes.none{it.course.id==c.id})vm.addClass(Enrollment(c,l.plan?:Plan(subject=c.subject,title=c.name,confirmed=true)))
        else Town.change{b->b.settle(vm.book.classes.map{it.course.id to it.course.name})}
        // 같은 교재가 이 폰에 있으면 바로 잇는다
        if(vm.book.classes.find{it.course.id==c.id}?.bookId==null)vm.reader.books.find{"book-"+vm.reader.codeOf(it).take(16)==c.id}?.let{vm.bind(c.id,it)}
        now();Village.look(c.id);""
    }catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)}}
    /** 우리 반에 이미 있는 마을: 이름과 사람 수. 서버가 아직 모르거나 끊겼으면 null */
    suspend fun near(key:String):List<Near>?=if(key.isEmpty()||!Cloud.signedIn)null else try{withContext(Dispatchers.IO){Cloud.ask("GET","/v1/share/circle?key="+android.net.Uri.encode(key))}.getAsJsonArray("villages").map{json.fromJson(it,Near::class.java)}}catch(e:CancellationException){throw e}catch(e:Exception){null}
    suspend fun leave(id:String,seat:Int=0):String=withContext(Dispatchers.Main.immediate){try{if(seat==0)Village.parting=id;if(seat==0&&Village.world==id)suspendCancellableCoroutine<Unit>{k->Village.enter(""){if(k.isActive)k.resumeWith(Result.success(Unit))}};settle(ask("/v1/share/leave",mapOf("id" to id,"seat" to seat)));""}catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)}finally{if(seat==0)Village.parting=""}}
    suspend fun recode(id:String):String=withContext(Dispatchers.Main.immediate){try{settle(ask("/v1/share/code",mapOf("id" to id)));""}catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)}}
}

/** 함께하는 마을 하나를 돌린다. 서버가 허락한 폰 한 대만 몬을 움직이고, 나머지는 올라온 모습을 받아 본다 */
object Team {
    /** 이 폰이 마을을 움직이는지 */
    var run by mutableStateOf(false)
        private set
    var note by mutableStateOf("")
        private set
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var job:Job?=null
    private var sent=0L
    private var near=0
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_village",0)
    private val app get()=Village.context
    private fun have(id:String)=prefs(app).getInt("rev|$id",-1)
    private fun have(id:String,n:Int){prefs(app).edit().putInt("rev|$id",n).apply()}
    private fun path(id:String)=File(File(app.filesDir,"village").apply{mkdirs()},"w-$id.json")
    /** 저장본이 깨졌으면 서버의 것을 다시 받는다 */
    fun forget(id:String)=have(id,-1)
    /** 처음 떼어 낸 저장본을 심는다 */
    fun plant(id:String,text:String){if(text.length>20){path(id).writeText(text);have(id,0)}}
    private fun zip(f:File)=ByteArrayOutputStream().also{o->GZIPOutputStream(o).use{z->f.inputStream().use{it.copyTo(z)}}}.toByteArray().let{Base64.encodeToString(it,Base64.NO_WRAP)}
    private fun unzip(s:String)=GZIPInputStream(Base64.decode(s,Base64.DEFAULT).inputStream()).use{it.readBytes()}

    fun start(){
        if(job?.isActive==true)return
        if(Village.world.isEmpty()){run=false;note="";job=scope.launch{while(isActive){try{alone()}catch(e:CancellationException){throw e}catch(e:Exception){netWhy(e)};delay(if(Village.ready)300_000 else 3000)}};return}
        note="마을로 가는 중이에요."
        job=scope.launch{while(isActive){try{step()}catch(e:CancellationException){throw e}catch(e:Exception){
            if(e is IOException&&run){note=""} else{stopRun();note=netWhy(e);Village.wake()}
            if(e is CloudError&&e.code==404)TownCloud.now()
        };delay(if(run||near>0)8000 else 12000)}}
    }
    /** 혼자 하는 마을: 서버의 것이 더 나아갔으면 받고, 아니면 5분마다 올려 둔다 */
    private suspend fun alone(){
        if(!Village.ready||!Cloud.signedIn||Village.world.isNotEmpty())return
        val had=have("").coerceAtLeast(0)
        val o=withContext(Dispatchers.IO){Cloud.ask("GET","/v1/town/world?have=$had")}
        val save=o.get("save").asString
        if(Village.world.isNotEmpty()||!Village.ready)return
        if(save.isEmpty()){Village.call("G9.save()");solo();return}
        Village.hold=true
        try{withContext(Dispatchers.IO){Village.home().writeBytes(unzip(save))};if(Village.world.isEmpty()&&Village.call("G9.swap(Ssam.load())")=="1")have("",o.get("rev").asInt)}finally{Village.hold=false}
    }
    private suspend fun solo(){
        val f=Village.home();if(f.length()<20)return
        have("",withContext(Dispatchers.IO){Cloud.ask("POST","/v1/town/world",mapOf("rev" to have("").coerceAtLeast(0),"save" to zip(f)))}.get("rev").asInt)
    }
    private fun stopRun(){if(run){run=false;Village.play(false)}}
    private suspend fun step(){
        val id=Village.world;if(!Village.ready||id.isEmpty())return
        if(!Cloud.signedIn){stopRun();note="로그인하면 함께하는 마을을 볼 수 있어요.";Village.wake();return}
        val why=VillageMind.able(app)
        val o=withContext(Dispatchers.IO){Cloud.ask("POST","/v1/share/beat",mapOf("id" to id,"can" to why.isEmpty()))}
        if(id!=Village.world)return
        val s=json.fromJson(o.get("share"),Share::class.java);TownCloud.take(s);near=o.get("near").asInt
        val rev=o.get("rev").asInt
        if(rev>have(id)){
            // 다른 폰이 그 사이에 움직였다. 올라온 모습부터 받는다
            stopRun()
            val g=withContext(Dispatchers.IO){Cloud.ask("GET","/v1/share/save?id=$id").also{x->if(id==Village.world)x.get("save").asString.takeIf{it.isNotEmpty()}?.let{path(id).writeBytes(unzip(it))}}}
            if(id!=Village.world)return
            if(Village.call("G9.swap(Ssam.load())")!="1")throw IllegalStateException("swap")
            have(id,g.get("rev").asInt)
        }
        val can=o.get("run").asBoolean
        if(can&&!run){run=true;sent=System.currentTimeMillis();note="";Village.play(true)}
        if(!can){
            stopRun()
            note=s.members.find{it.seat==s.runner&&!it.me}?.let{"지금은 ${it.name}의 폰에서 몬들이 움직이고 있어요."}?:why.ifEmpty{"몬을 움직일 폰을 기다리고 있어요."}
            if(have(id)<0)have(id,0)
            Village.play(false)
        }
        if(o.get("hearts").asInt!=Town.book.hearts||o.get("coins")?.asInt!=Town.book.coins)TownCloud.soon(200)
        if(run&&System.currentTimeMillis()-sent>(if(near>0)20_000 else 60_000)||run&&rev==0)upload(id,false)
    }
    private suspend fun upload(id:String,last:Boolean){
        if(!last)Village.call("G9.save()")
        val f=path(id);if(f.length()<20)return
        sent=System.currentTimeMillis()
        val r=withContext(Dispatchers.IO){Cloud.ask("POST","/v1/share/save",mapOf("id" to id,"rev" to have(id).coerceAtLeast(0),"save" to zip(f),"last" to last))}
        have(id,r.get("rev").asInt)
    }
    /** 이 폰이 그만 움직인다. 세금부터 적고, 마지막 모습을 올려 다음 친구가 바로 이어받게 한다. 부르기 전에 저장해 둔다 */
    fun leave(){
        val open=job!=null;job?.cancel();job=null;val id=Village.world;val was=run;run=false;note=""
        if(open&&id.isEmpty()&&Cloud.signedIn&&have("")>=1)scope.launch{try{withTimeout(15000){TownCloud.now();solo()}}catch(e:Exception){android.util.Log.w("SSAM","world last",e)}}
        if(was&&id.isNotEmpty())scope.launch{try{withTimeout(15000){TownCloud.now();upload(id,true)}}catch(e:Exception){android.util.Log.w("SSAM","team last",e)}}
    }
}
