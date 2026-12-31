package com.hitel.ssam

// 마을 장부: 교재마다 마을 하나, 문제를 맞혀 데려온 몬, 수업을 마쳐 넓어진 땅, 세금과 배터리 팩. 마을 그림과 살림은 게임 화면(Village.kt)이 맡는다
import android.content.Context
import androidx.compose.runtime.*
import java.security.MessageDigest

/** 서로 다른 32종이 서른 벌까지 있다. 같은 종류가 한 마을에 여럿 살 수 있다. kind를 32로 나눈 나머지가 종류다 */
val monNames=listOf("꾸러미","별쭉이","돌돌기사","학접이","실몽이","폴짝우편","버섯콩","톱니악어","고리몽","하마장부","새싹토","도토잉","눈뭉이","졸부엉","쓸쓸이","엉디예티","물방코","잔배달","별기린","하품등","보글셰프","깡통배달","폴짝공","나사미","반죽양","칠퐁이","풀달이","네손콩","증기통","가위게","매듭눈","만능발")
/** 몬마다 다른 성향. 게임에서 그 일을 더 빨리 하거나 더 비싸게 판다 */
val traits=listOf("밭일","장사","채집","공사")
val traitSay=listOf("작물을 빨리 길러요","물건을 비싸게 팔아요","야산에서 빨리 캐요","빨리 짓고 고쳐요")
/** 성향이 없던 때의 몬은 번호로 정해 둔다. 언제 물어도 같다 */
fun traitOf(trait:Int,id:String)=if(trait in traits.indices)trait else (id.hashCode() and 0x7fffffff)%traits.size
fun monName(kind:Int)=monNames[kind%monNames.size]+(if(kind<monNames.size)"" else " ${kind/monNames.size+1}")

/** share: 친구와 함께하는 마을이면 서버의 번호 */
data class TownHouse(val id:String="",val name:String="",val day:String=today(),val share:String="")
/** key: 만난 문제. 책의 내용으로 만든 번호와 쪽, 문장이라 같은 책을 다시 넣어도 같다 */
/** trait: 이 몬이 잘하는 일(traits의 번호) */
data class Mon(val id:String=uid(),val kind:Int=0,val trait:Int=-1,val village:String="",val key:String="",val how:String="",val lesson:String="",
    val book:String="",val page:Int=0,val at:Int=0,val quote:String="",val day:String=today())
data class TownLand(val id:String="",val village:String="")
data class HeartRow(val id:String=uid(),val n:Int=0,val why:String="",val time:Long=System.currentTimeMillis())
/** 데려갈 수 있는 몬 하나 */
data class Pick3(val kind:Int=0,val trait:Int=0)
/** 문제를 맞혀 생긴 고르기. 고를 때까지 남아 있다 */
data class MonOffer(val key:String="",val village:String="",val lesson:String="",val how:String="",val book:String="",val page:Int=0,val at:Int=0,val quote:String="",val picks:List<Pick3> = emptyList())
/** 틀려서 아직 못 온 몬 */
data class Missed(val key:String="",val village:String="",val book:String="",val page:Int=0,val at:Int=0,val quote:String="",val day:String=today())
data class TownBook(val villages:List<TownHouse> = emptyList(),val mons:List<Mon> = emptyList(),val lands:List<TownLand> = emptyList(),
    val hearts:Int=0,val rows:List<HeartRow> = emptyList(),val opened:List<String> = emptyList(),val free:Int=FREE,
    val solved:List<String> = emptyList(),val missed:List<Missed> = emptyList(),val gift:Boolean=false,
    /** coins: 걷어 둔 세금. taxes: 세금이 오간 기록. since: 마을 밖에서 내는 세금을 마지막으로 걷은 때 */
    val coins:Int=0,val taxes:List<HeartRow> = emptyList(),val since:Long=0,val offers:List<MonOffer> = emptyList(),val rule:Int=0){
    companion object{
        /** 시작값. 써 보면서 고친다. FREE: 배터리 팩 하나로 하는 질문 수, GIFT: 처음에 주는 여분 팩, PACK: 팩 하나를 바꾸는 세금 */
        const val FREE=50
        const val GIFT=1
        const val PACK=200
        const val SETS=30
        const val KINDS=32*SETS
        /** 문제마다 나오는 몬 셋. 종류도 성향도 서로 다르고, 같은 문제면 언제나 같다 */
        fun picks(key:String):List<Pick3>{
            val h=MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).map{it.toInt() and 255}
            val kinds=(0 until 32).toMutableList();val able=traits.indices.toMutableList()
            // 셋의 생김새가 서로 다르게 한다
            return (0 until 3).map{val k=kinds.removeAt((h[it*2]*256+h[it*2+1])%kinds.size);Pick3(k,able.removeAt(h[it+8]%able.size))}
        }
    }
    fun of(village:String)=mons.filter{it.village==village}
    fun from(lesson:String)=mons.filter{it.lesson==lesson}
    /** 쓰는 중인 팩에 남은 양(%) */
    val charge get()=(free*100/FREE).coerceIn(0,100)
    /** 이 마을에 가장 적은 성향 */
    fun need(village:String):Int{val n=IntArray(traits.size);of(village).forEach{n[traitOf(it.trait,it.id)]++};return n.indices.minByOrNull{n[it]}?:0}
    /** 마을 화면이 꺼져 있어도 몬들이 하던 일을 하며 내는 세금. 한 시간에 6, 몬 하나에 2씩 더. 하루치까지만 쌓인다 */
    fun waiting(now:Long=System.currentTimeMillis())=if(since==0L||villages.isEmpty())0 else ((now-since).coerceIn(0,86_400_000)*(6+2*mons.size)/3_600_000).toInt()

    /** 새 수업이 생기면 마을과 첫 몬을 준다. 이름이 바뀐 수업은 마을 이름도 바꾼다 */
    fun settle(classes:List<Pair<String,String>>):TownBook{
        var b=this
        for((id,name) in classes.asReversed()){
            val old=b.villages.find{it.id==id}
            if(old!=null){if(old.name!=name)b=b.copy(villages=b.villages.map{if(it.id==id)it.copy(name=name) else it});continue}
            b=b.copy(villages=b.villages+TownHouse(id,name))
            val p=picks("first|$id")[0];b=b.meet(Mon(kind=p.kind,trait=p.trait,village=id,key="first|$id",how="첫 몬"))
        }
        if(!b.gift&&b.villages.isNotEmpty())b=b.copy(gift=true).heart(GIFT,"처음 받은 배터리 팩","gift")
        if(b.since==0L&&b.villages.isNotEmpty())b=b.copy(since=System.currentTimeMillis())
        return b
    }
    /** 같은 종류의 다음 벌. 빈 벌이 없으면 -1 */
    fun slot(kind:Int):Int{val used=mons.map{it.kind}.toSet();return (0 until SETS).map{kind%32+it*32}.firstOrNull{it !in used}?:-1}
    fun meet(m:Mon):TownBook{
        if(m.key.isNotEmpty()&&mons.any{it.key==m.key})return this
        val s=slot(m.kind);if(s<0)return this
        return copy(mons=mons+m.copy(kind=s),missed=missed.filterNot{it.key==m.key},offers=offers.filterNot{it.key==m.key})
    }
    /** 문제를 맞혔다. 문제 하나에 한 번만 고를 수 있다 */
    fun win(o:MonOffer)=if(mons.any{it.key==o.key}||offers.any{it.key==o.key})this else copy(offers=offers+o.copy(picks=picks(o.key)))
    /** 고른 몬을 마을로 보낸다 */
    fun take(key:String,n:Int,village:String=""):TownBook{
        val o=offers.find{it.key==key}?:return this;val p=o.picks.getOrNull(n)?:return this
        return meet(Mon(kind=p.kind,trait=p.trait,village=village.ifEmpty{o.village},key=o.key,how=o.how,lesson=o.lesson,book=o.book,page=o.page,at=o.at,quote=o.quote))
    }
    fun coin(n:Int,why:String,id:String=uid()):TownBook{
        if(n==0||taxes.any{it.id==id}||coins+n<0)return this
        return copy(coins=coins+n,taxes=(listOf(HeartRow(id,n,why))+taxes).take(200))
    }
    /** 기다리던 세금을 걷는다 */
    fun gather(now:Long=System.currentTimeMillis()):TownBook{val n=waiting(now);return if(n<1)this else coin(n,"몬들이 낸 세금","drip|$since").copy(since=now)}
    /** 세금을 배터리 팩 하나로 바꾼다 */
    fun swap(id:String=uid())=if(coins<PACK)this else copy(coins=coins-PACK,taxes=(listOf(HeartRow("swap|$id",-PACK,"배터리 팩으로 바꾸기"))+taxes).take(200)).heart(1,"세금으로 바꾼 팩","swap|$id")
    fun heart(n:Int,why:String,id:String=uid()):TownBook{
        if(rows.any{it.id==id}||hearts+n<0)return this
        return copy(hearts=hearts+n,rows=(listOf(HeartRow(id,n,why))+rows).take(400))
    }
    fun land(lesson:String,village:String)=if(lands.any{it.id==lesson})this else copy(lands=lands+TownLand(lesson,village))

    fun canAsk()=free>0||hearts>0
    /** 쌤의 답을 받을 때마다 배터리를 한 칸 쓴다. 팩을 다 쓰면 다음 팩이 들어온다 */
    fun use()=when{free>0->copy(free=free-1);hearts>0->heart(-1,"새 배터리 팩 쓰기").copy(free=FREE-1);else->this}
    fun pass(key:String)=if(key in solved)this else copy(solved=solved+key,missed=missed.filterNot{it.key==key})
    fun fail(m:Missed)=if(m.key in solved||missed.any{it.key==m.key})this else copy(missed=(missed+m).takeLast(200))
}

object Town {
    var book by mutableStateOf(TownBook())
        internal set
    private var app:Context?=null
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_village",0)
    fun load(c:Context){app=c.applicationContext;book=runCatching{json.fromJson(prefs(c).getString("book",null),TownBook::class.java)}.getOrNull()?:TownBook()
        // 하트를 쓰던 때의 장부: 하트는 여분의 팩이 되고, 새 팩 하나를 끼워 준다
        if(book.rule<1)book=book.copy(rule=1,free=TownBook.FREE);TownCloud.load(c)}
    /** 화면 쓰레드에서만 바꾼다 */
    fun change(f:(TownBook)->TownBook){
        val old=book;val next=f(old);if(next===old)return
        TownCloud.note(old,next);keep(next)
    }
    internal fun keep(next:TownBook){
        book=next;app?.let{prefs(it).edit().putString("book",json.toJson(next)).apply()}
        Village.sync()
    }
    /** 마을 은행의 세금을 걷었다. 함께하는 마을이면 서버가 친구들과 나눠 준다 */
    fun tax(village:String,n:Int,id:String){
        if(n !in 1..100_000)return
        if(TownCloud.shares.any{it.id==village}){TownCloud.add("tax","village" to village,"n" to n,"id" to id);return}
        val key="tax|$village|$id";if(book.taxes.any{it.id==key})return
        change{it.coin(n,"${name(village).ifEmpty{"마을"}} 세금",key)};TownCloud.add("tax","village" to village,"n" to n,"id" to "$village|$id")
    }
    /** 몬에게 세금을 빌려준다 */
    fun spend(n:Int,why:String):Boolean{if(n<1||book.coins<n)return false;change{it.coin(-n,why,"spend|"+uid())};return true}
    fun name(village:String)=book.villages.find{it.id==village}?.name.orEmpty()
    /** 마을 화면이 알려 준 지금 살림. 쌤에게 한 줄로 건넨다 */
    val notes=mutableStateMapOf<String,String>()
    fun news(village:String):String{
        val b=book;val m=b.of(village);if(b.villages.none{it.id==village})return ""
        return "'${name(village)}' 마을에 몬 ${m.size}마리"+(m.lastOrNull{it.key.isNotEmpty()&&!it.key.startsWith("first|")}?.let{", 가장 최근에 온 몬은 ${monName(it.kind)}"}?:"")+(notes[village]?.takeIf{it.isNotEmpty()}?.let{", $it"}?:"")
    }
}
