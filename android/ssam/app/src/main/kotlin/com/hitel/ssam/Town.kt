package com.hitel.ssam

// 마을 장부: 수업마다 마을 하나, 강의 중에 만난 몬, 수업을 마쳐 넓어진 땅, 하트. 마을 그림과 살림은 게임 화면(Village.kt)이 맡는다
import android.content.Context
import androidx.compose.runtime.*
import java.security.MessageDigest

/** 서로 다른 24종이 여덟 벌까지 있다. kind를 24로 나눈 나머지가 종류다 */
val monNames=listOf("토리봉","퐁이","별콩","막둥이","갯돌","뿌리사슴","솜구름","딸랑이","이끼북","몽글이","붕붕콩","두더기","흙뭉이","가마동","대장쿵","갉작이","찌릿콩","딸깍이","다리몽","뚝딱콩","책갈피","수레몽","흥정게","둥둥이")
fun monName(kind:Int)=monNames[kind%monNames.size]+(if(kind<monNames.size)"" else " ${kind/monNames.size+1}")

/** share: 친구와 함께하는 마을이면 서버의 번호 */
data class TownHouse(val id:String="",val name:String="",val day:String=today(),val share:String="")
/** key: 만난 문제. 책의 내용으로 만든 번호와 쪽, 문장이라 같은 책을 다시 넣어도 같다 */
data class Mon(val id:String=uid(),val kind:Int=0,val village:String="",val key:String="",val how:String="",val lesson:String="",
    val book:String="",val page:Int=0,val at:Int=0,val quote:String="",val day:String=today())
data class TownLand(val id:String="",val village:String="")
data class HeartRow(val id:String=uid(),val n:Int=0,val why:String="",val time:Long=System.currentTimeMillis())
/** 틀려서 아직 못 온 몬 */
data class Missed(val key:String="",val village:String="",val book:String="",val page:Int=0,val at:Int=0,val quote:String="",val day:String=today())
data class TownBook(val villages:List<TownHouse> = emptyList(),val mons:List<Mon> = emptyList(),val lands:List<TownLand> = emptyList(),
    val hearts:Int=0,val rows:List<HeartRow> = emptyList(),val opened:List<String> = emptyList(),val free:Int=FREE,
    val solved:List<String> = emptyList(),val missed:List<Missed> = emptyList(),val seats:Map<String,Int> = emptyMap(),val gift:Boolean=false){
    companion object{
        /** 시작값. 써 보면서 고친다 */
        const val FREE=10
        const val GIFT=3
        const val PER_LESSON=3
        const val KINDS=24*8
    }
    fun of(village:String)=mons.filter{it.village==village}
    fun from(lesson:String)=mons.filter{it.lesson==lesson}
    fun left(lesson:String)=(PER_LESSON-from(lesson).size).coerceAtLeast(0)

    /** 새 수업이 생기면 마을과 첫 몬을 준다. 이름이 바뀐 수업은 마을 이름도 바꾼다 */
    fun settle(classes:List<Pair<String,String>>):TownBook{
        var b=this
        for((id,name) in classes.asReversed()){
            val old=b.villages.find{it.id==id}
            if(old!=null){if(old.name!=name)b=b.copy(villages=b.villages.map{if(it.id==id)it.copy(name=name) else it});continue}
            b=b.copy(villages=b.villages+TownHouse(id,name))
            b=b.meet(Mon(village=id,key="first|$id",how="첫 몬"))
        }
        if(!b.gift&&b.villages.isNotEmpty())b=b.copy(gift=true).heart(GIFT,"첫 마을 선물","gift")
        return b
    }
    /** 아직 안 쓴 몬 가운데 이 문제에 앉을 몬. 한 번 정한 자리는 바뀌지 않는다 */
    fun seat(key:String):Int{
        seats[key]?.let{return it}
        val used=mons.map{it.kind}.toSet()+seats.values
        val free=(0 until KINDS).filter{it !in used}.ifEmpty{(0 until KINDS).filter{k->mons.none{it.kind==k}}}
        if(free.isEmpty())return -1
        val lot=free.filter{it/24==free.first()/24}
        val n=MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).take(3).fold(0){a,b->a*256+(b.toInt() and 255)}
        return lot[n%lot.size]
    }
    fun sit(keys:List<String>)=keys.fold(this){b,k->if(k in b.seats||b.mons.any{it.key==k})b else b.seat(k).let{s->if(s<0)b else b.copy(seats=b.seats+(k to s))}}
    fun meet(m:Mon):TownBook{
        if(m.key.isNotEmpty()&&mons.any{it.key==m.key})return this
        val s=seat(m.key.ifEmpty{m.id});if(s<0)return this
        return copy(mons=mons+m.copy(kind=s),seats=seats-m.key,missed=missed.filterNot{it.key==m.key})
    }
    fun heart(n:Int,why:String,id:String=uid()):TownBook{
        if(rows.any{it.id==id}||hearts+n<0)return this
        return copy(hearts=hearts+n,rows=(listOf(HeartRow(id,n,why))+rows).take(400))
    }
    fun land(lesson:String,village:String)=if(lands.any{it.id==lesson})this else copy(lands=lands+TownLand(lesson,village))

    /** 이 대화에서 쌤에게 물을 수 있는지. lesson이 비어 있으면 자유 질문이다 */
    fun canAsk(lesson:String)=if(lesson.isNotEmpty())lesson in opened||hearts>0 else free>0||hearts>0
    /** 답을 받은 뒤에만 쓴다. 수업은 하트 하나로 끝날 때까지, 자유 질문은 하트 하나로 열 번 */
    fun paid(lesson:String,name:String):TownBook=when{
        lesson.isNotEmpty()->if(lesson in opened)this else heart(-1,"$name 수업 열기","open|$lesson").copy(opened=(opened+lesson).takeLast(300))
        free>0->copy(free=free-1)
        else->heart(-1,"자유 질문 ${FREE}번").copy(free=FREE-1)
    }
    fun pass(key:String)=if(key in solved)this else copy(solved=solved+key,missed=missed.filterNot{it.key==key})
    fun fail(m:Missed)=if(m.key in solved||missed.any{it.key==m.key})this else copy(missed=(missed+m).takeLast(200))
}

object Town {
    var book by mutableStateOf(TownBook())
        internal set
    private var app:Context?=null
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_village",0)
    fun load(c:Context){app=c.applicationContext;book=runCatching{json.fromJson(prefs(c).getString("book",null),TownBook::class.java)}.getOrNull()?:TownBook();TownCloud.load(c)}
    /** 화면 쓰레드에서만 바꾼다 */
    fun change(f:(TownBook)->TownBook){
        val old=book;val next=f(old);if(next===old)return
        TownCloud.note(old,next);keep(next)
    }
    internal fun keep(next:TownBook){
        book=next;app?.let{prefs(it).edit().putString("book",json.toJson(next)).apply()}
        Village.sync()
    }
    /** 마을 은행의 세금이 하트가 됐다. 함께하는 마을이면 서버가 친구들과 나눠 준다 */
    fun tax(village:String,n:Int,id:String){
        if(n !in 1..500)return
        if(TownCloud.shares.any{it.id==village}){TownCloud.add("tax","village" to village,"n" to n,"id" to id);return}
        val key="tax|$village|$id";if(book.rows.any{it.id==key})return
        change{it.heart(n,"${name(village).ifEmpty{"마을"}} 세금",key)};TownCloud.add("tax","village" to village,"n" to n,"id" to "$village|$id")
    }
    fun spend(n:Int,why:String):Boolean{if(n<1||book.hearts<n)return false;repeat(n){val id=uid();change{it.heart(-1,why,"spend|$id")}};return true}
    fun name(village:String)=book.villages.find{it.id==village}?.name.orEmpty()
    /** 마을 화면이 알려 준 지금 살림. 쌤에게 한 줄로 건넨다 */
    val notes=mutableStateMapOf<String,String>()
    fun news(village:String):String{
        val b=book;val m=b.of(village);if(b.villages.none{it.id==village})return ""
        return "'${name(village)}' 마을에 몬 ${m.size}마리"+(m.lastOrNull{it.key.isNotEmpty()&&!it.key.startsWith("first|")}?.let{", 가장 최근에 온 몬은 ${monName(it.kind)}"}?:"")+(notes[village]?.takeIf{it.isNotEmpty()}?.let{", $it"}?:"")
    }
}
