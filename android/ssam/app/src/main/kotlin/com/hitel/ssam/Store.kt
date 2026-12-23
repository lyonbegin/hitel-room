package com.hitel.ssam

// 쌤 책방의 내용과 상태. 분류·메뉴·책은 모두 assets/store.json에서 읽으므로 그 파일만 바꾸면 책방 내용이 바뀐다
import android.content.*
import android.net.Uri
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import com.google.gson.JsonArray
import com.google.gson.JsonObject

data class StoreBook(val id:Int,val title:String,val author:String,val publisher:String,val isbn:String,val shop:String,val date:String){
    val key get()=isbn.ifEmpty{shop}
    val day get()=if(date.length==8)"${date.take(4)}.${date.substring(4,6)}.${date.takeLast(2)}" else ""
    val by get()=listOf(author,publisher).filter{it.isNotEmpty()}.distinct().joinToString(" · ")
}
/** ranked가 거짓이면 받은 순위가 없어 순위 숫자를 보이지 않는다 */
data class StoreCat(val code:String,val name:String,val parent:String,val list:List<Int>,val more:List<Int>,val ranked:Boolean)
data class StoreHero(val small:String,val big:String,val note:String,val go:String)

class StoreData(o:JsonObject){
    val name:String=o["name"].asString
    val asof:String=o["asof"].asString
    val menu=o.getAsJsonArray("menu").map{it.asJsonArray}.map{it[0].asString to it[1].asString}
    val hero=o.getAsJsonArray("hero").map{it.asJsonArray}.map{StoreHero(it[0].asString,it[1].asString,it[2].asString,it[3].asString)}
    val books=o.getAsJsonArray("books").mapIndexed{i,b->b.asJsonArray.let{StoreBook(i,it[0].asString,it[1].asString,it[2].asString,it[3].asString,it[4].asString,it[5].asString)}}
    private fun ids(a:JsonArray)=a.map{it.asInt}.filter{it in books.indices}
    val cats=o.getAsJsonArray("cats").map{it.asJsonArray}.map{StoreCat(it[0].asString,it[1].asString,it[2].asString,ids(it[3].asJsonArray),ids(it[4].asJsonArray),it[5].asInt==1)}.associateBy{it.code}
    val groups=o.getAsJsonArray("groups").mapNotNull{cats[it.asString]}
    private val home:Map<Int,List<String>> by lazy{val m=HashMap<Int,MutableList<String>>();cats.values.forEach{c->c.list.forEach{m.getOrPut(it){mutableListOf()}.add(c.code)}};m}
    fun subs(code:String)=cats.values.filter{it.parent==code&&it.list.isNotEmpty()}
    fun of(c:StoreCat)=c.list.map(books::get)
    fun all(c:StoreCat)=(c.list+c.more).map(books::get)
    fun group(b:StoreBook)=home[b.id].orEmpty().let{h->groups.find{g->h.any{it==g.code||cats[it]?.parent==g.code}}}
    /** 이 책이 든 분류와 그 안의 순위 */
    fun places(b:StoreBook)=home[b.id].orEmpty().mapNotNull{cats[it]}.map{it to if(it.ranked)it.list.indexOf(b.id)+1 else 0}
    fun out(b:StoreBook)=b.date.isEmpty()||b.date<=asof
    /** 나온 지 얼마 안 된 책 */
    fun fresh(c:StoreCat?=null,limit:Int=30)=(if(c==null)books else all(c)).filter{it.date.isNotEmpty()&&out(it)}.sortedByDescending{it.date}.take(limit)
    fun soon(limit:Int=12)=(groups.take(5).flatMap(::all).distinct()+books).distinct().filterNot(::out).sortedBy{it.date}.distinct().take(limit)
    private fun flat(s:String)=s.lowercase().filter{it.isLetterOrDigit()}
    private val index by lazy{books.map{flat(it.title) to flat(it.title+it.author+it.publisher+it.isbn)}}
    fun search(q:String):List<StoreBook>{
        val words=q.trim().split(Regex("\\s+")).map(::flat).filter{it.isNotEmpty()}
        if(words.isEmpty())return emptyList()
        val whole=flat(q)
        return books.mapNotNull{b->val (t,a)=index[b.id]
            if(words.all{it in a})b to (when{t.startsWith(whole)->0;whole in t->1;words.all{it in t}->2;else->3}) else null}.sortedBy{it.second}.map{it.first}
    }
}

/** 찜한 책과, 책방의 책에 이어 둔 내 PDF */
class Store(private val app:Context){
    private val prefs=app.getSharedPreferences("ssam_store",0)
    val data by lazy{app.assets.open("store.json").reader().use{StoreData(json.fromJson(it,JsonObject::class.java))}}
    var likes by mutableStateOf(prefs.getStringSet("likes",emptySet()).orEmpty().toSet())
        private set
    var links by mutableStateOf(prefs.all.filterKeys{it.startsWith("pdf-")}.map{it.key.drop(4) to it.value.toString()}.toMap())
        private set
    /** 화면을 오가도 보던 자리를 기억한다 */
    val scroll=mutableMapOf<String,LazyListState>()
    var tab by mutableStateOf("")
    fun like(b:StoreBook){likes=if(b.key in likes)likes-b.key else likes+b.key;prefs.edit().putStringSet("likes",likes).apply()}
    fun link(b:StoreBook,pdf:String){links=links+(b.key to pdf);prefs.edit().putString("pdf-"+b.key,pdf).apply()}
    fun unlink(b:StoreBook){links=links-b.key;prefs.edit().remove("pdf-"+b.key).apply()}
    fun shopUrl(b:StoreBook)=if(Regex("S\\d+").matches(b.shop))"https://product.kyobobook.co.kr/detail/${b.shop}" else "https://search.kyobobook.co.kr/search?keyword="+Uri.encode(b.isbn.ifEmpty{b.title})
}
fun TutorModel.pdfOf(b:StoreBook)=explore.store.links[b.key]?.let{id->reader.books.find{it.id==id}}
fun TutorModel.storeGo(to:String){when{
    to=="make"->page("store-how");to=="best"->page("store-best");to=="new"->page("store-new");to=="all"->page("store-all");to=="pick"->page("store-pick")
    to=="mine"->page("my-books");to.startsWith("cat:")->page("store-cat:"+to.drop(4));to.startsWith("book:")->page("store-"+to)}}
/** 내 PDF가 이어진 책이면 바로 만들기 창을 연다 */
fun TutorModel.makeMine(pdf:MyBook){if(busy)return;openBook(BookCard(pdf.id,pdf.page+1));if(reader.book?.id==pdf.id){reader.showMade();if(Remake.made[pdf.id].orEmpty().none{!it.blank}&&Remake.waiting(pdf.id).isEmpty())makeSheet=true}}
