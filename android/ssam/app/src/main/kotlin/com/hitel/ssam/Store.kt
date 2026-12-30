package com.hitel.ssam

// 쌤 책방의 내용과 상태. 책, 코너 이름, 문구, 화면 순서를 모두 서버의 SQL에서 받아 온다.
// 책방은 로그인과 상관없이 서버에서 받는다. 받은 것은 폰에 두었다가 인터넷이 없을 때 쓴다. assets/shelf.json에는 분류만 있고 책은 없다
import android.content.*
import android.net.Uri
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.viewModelScope
import com.google.gson.*
import kotlinx.coroutines.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

data class SubjectTag(val code:String,val name:String,val nick:String,val line:String,val color:Long,val art:String)
data class CourseTag(val code:String,val level:String,val short:String,val name:String,val nick:String,val line:String,val color:Long)
data class MoodTag(val code:String,val name:String,val nick:String,val line:String,val color:Long)
data class Corner(val kind:String,val title:String,val note:String,val opts:JsonObject,val level:String)
data class StoreBook(val id:Int,val title:String,val series:String,val subject:String,val course:String,val mood:String,val edition:String,val detail:String,val line:String,val buy:String,val cover:String=""){val key get()="b$id"}
/** get: 서버에 파일이 있고 앱에서 받아도 되는 자료 */
data class StoreItem(val doc:String,val book:Int,val title:String,val part:String,val no:Int,val get:Boolean=false)
/** 책 목록을 거르는 조건. 화면 이름에 그대로 적어 뒤로 가기에서도 살아 있게 한다 */
data class Pick(val level:String="",val course:String="",val subject:String="",val mood:String="",val series:String=""){
    override fun toString()=listOf(level,course,subject,mood,series).joinToString(";")
    companion object{fun of(s:String)=s.split(";",limit=5).let{Pick(it.getOrElse(0){""},it.getOrElse(1){""},it.getOrElse(2){""},it.getOrElse(3){""},it.getOrElse(4){""})}}
}

class StoreData(private val o:JsonObject){
    private fun rows(k:String)=o.getAsJsonArray(k).map{it.asJsonArray}
    private fun JsonArray.s(i:Int)=if(i<size()&&!this[i].isJsonNull)this[i].asString else ""
    private fun JsonArray.color(i:Int)=0xFF000000L or (s(i).removePrefix("#").toLongOrNull(16)?:0x33415C)
    private val texts=o.getAsJsonObject("texts").entrySet().associate{it.key to it.value.asString}
    fun text(k:String,or:String="")=texts[k]?:or
    val levels=rows("levels").map{it.s(0) to it.s(1)}
    val subjects=rows("subjects").map{SubjectTag(it.s(0),it.s(1),it.s(2),it.s(3),it.color(4),it.s(5))}
    val courses=rows("courses").map{CourseTag(it.s(0),it.s(1),it.s(2),it.s(3),it.s(4),it.s(5),it.color(6))}
    val moods=rows("moods").map{MoodTag(it.s(0),it.s(1),it.s(2),it.s(3),it.color(4))}
    val corners=rows("sections").map{Corner(it.s(0),it.s(1),it.s(2),it[3].takeIf{v->v.isJsonObject}?.asJsonObject?:JsonObject(),it.s(4))}
    val course=courses.associateBy{it.code};val subject=subjects.associateBy{it.code};val mood=moods.associateBy{it.code}
    val books=rows("books").map{StoreBook(it[0].asInt,it.s(1),it.s(2),it.s(3),it.s(4),it.s(5),it.s(6),it.s(7),it.s(8),it.s(9),it.s(10))}.filter{it.course in course&&it.subject in subject&&it.mood in mood}
    val book=books.associateBy{it.id}
    val items=rows("items").map{StoreItem(it.s(0),it[1].asInt,it.s(2),it.s(3),it[4].asInt,it.size()>5&&it[5].asInt==1)}.groupBy{it.book}
    init{require(levels.isNotEmpty()&&courses.isNotEmpty()&&corners.isNotEmpty()){"책방 자료가 비었다"}}
    fun size(b:StoreBook)=items[b.id]?.size?:0
    fun size(l:Collection<StoreBook>)=l.sumOf(::size)
    fun coursesOf(level:String)=courses.filter{it.level==level}
    /** 목차에는 책이 있는 것만 보인다 */
    private val filled=books.map{it.course}.toSet()
    fun shownCourses(level:String)=courses.filter{it.level==level&&it.code in filled}
    val shownLevels=levels.filter{(k,_)->shownCourses(k).isNotEmpty()}
    fun shown(code:String)=course[code]?.takeIf{code in filled}
    fun firstShown(level:String?)=courses.firstOrNull{it.code in filled&&it.level==level}?:courses.firstOrNull{it.code in filled}
    fun list(p:Pick)=books.filter{b->(p.level.isEmpty()||course[b.course]?.level==p.level)&&(p.course.isEmpty()||b.course==p.course)&&(p.subject.isEmpty()||b.subject==p.subject)&&(p.mood.isEmpty()||b.mood==p.mood)&&(p.series.isEmpty()||b.series==p.series)}.sortedByDescending(::size)
    /** 개념 → 유형 → 심화처럼, 상황마다 가장 많이 모인 시리즈를 한 권씩 */
    fun path(p:Pick,moods:List<String>)=moods.mapNotNull{m->list(p.copy(mood=m)).firstOrNull{it.series.isNotEmpty()}}
    fun series(p:Pick)=list(p).filter{it.series.isNotEmpty()}.groupBy{it.series}.map{it.key to size(it.value)}.sortedByDescending{it.second}
    /** 구성: 본책, 교사용…으로 묶고 이름이 같은 자료는 하나로 */
    fun parts(b:StoreBook)=items[b.id].orEmpty().groupBy{it.part}.map{(k,v)->k to v.groupBy{it.title}.map{it.key to it.value.size}}.sortedBy{(k,_)->order.indexOf(k).let{if(it<0)99 else it}}
    private val index by lazy{books.map{b->val c=course.getValue(b.course)
        flat(b.title) to flat(listOf(b.title,b.series,c.short,c.name,(if(c.level=="m")"중" else if(c.level=="h")"고등" else "")+c.short,ALIAS[b.course].orEmpty(),subject.getValue(b.subject).name,b.detail,mood.getValue(b.mood).name,items[b.id].orEmpty().take(40).joinToString(" "){it.title}).joinToString(" "))}}
    fun search(q:String):List<StoreBook>{
        val words=q.trim().split(Regex("\\s+")).map(::flat).filter{it.isNotEmpty()};if(words.isEmpty())return emptyList()
        val whole=flat(q)
        return books.indices.mapNotNull{i->val (t,a)=index[i];if(words.all{it in a})books[i] to (when{t==whole->0;t.startsWith(whole)->1;words.all{it in t}->2;else->3}) else null}.sortedWith(compareBy({it.second},{-size(it.first)})).map{it.first}
    }
    companion object{
        private val order=listOf("본책","교사용","정답·해설","빠른 정답","부록·워크북","분석·변형","단원별")
        private val ALIAS=mapOf("hm1" to "수학상","hm2" to "수학하","halg" to "수1수학1","hcal1" to "미적1수2수학2","hcal2" to "미적2미적분","hprob" to "확통","hsci" to "과탐","hsoc" to "사탐")
        fun flat(s:String)=Normalizer.normalize(s.replace("Ⅰ","1").replace("Ⅱ","2"),Normalizer.Form.NFKC).lowercase().filter{it.isLetterOrDigit()}
        fun read(s:String)=StoreData(json.fromJson(s,JsonObject::class.java))
    }
}

/** 올라온 PDF의 첫 페이지. 서버는 잠깐 쓸 주소만 알려 주고 그림은 보관함에서 바로 받는다. 한 번 받은 것은 폰에 둔다 */
object Covers{
    private val mem=android.util.LruCache<String,androidx.compose.ui.graphics.ImageBitmap>(60)
    private val gate=kotlinx.coroutines.sync.Semaphore(4)
    private val missed=java.util.concurrent.ConcurrentHashMap<String,Long>()
    fun ready(key:String)=if(key.isEmpty())null else mem.get(key)
    suspend fun load(c:Context,key:String):androidx.compose.ui.graphics.ImageBitmap?{
        ready(key)?.let{return it}
        if(key.isEmpty()||(missed[key]?:0L)>System.currentTimeMillis()-60_000)return null
        gate.acquire()
        try{return withContext(Dispatchers.IO){runCatching{
            val f=File(File(c.cacheDir,"covers").apply{mkdirs()},key.filter{it.isLetterOrDigit()||it=='-'})
            if(!f.exists()){
                val u=Cloud.ask("GET","/v1/cover?key="+Uri.encode(key)).get("url").asString
                val h=URL(u).openConnection() as HttpURLConnection
                val data=try{h.connectTimeout=10000;h.readTimeout=20000;if(h.responseCode!=200)error("cover ${h.responseCode}");h.inputStream.use{it.readBytes()}}finally{h.disconnect()}
                val t=File(f.path+".part");t.writeBytes(data);t.renameTo(f)
            }
            val b=android.graphics.BitmapFactory.decodeFile(f.path)?:run{f.delete();error("not a picture")}
            b.asImageBitmap().also{mem.put(key,it)}
        }.onFailure{missed[key]=System.currentTimeMillis()}.getOrNull()}}finally{gate.release()}
    }
}

/** 버킷의 임시 주소에서 파일을 받는다. 끝까지 받지 못하면 실패로 본다 */
internal fun fetchFile(url:String,size:Long,out:File,tick:(Int)->Unit){
    val c=URL(url).openConnection() as HttpURLConnection
    try{
        c.connectTimeout=10000;c.readTimeout=30000
        if(c.responseCode!=200)throw CloudError(c.responseCode,"파일을 받지 못했어요 (${c.responseCode}).")
        var got=0L
        c.inputStream.use{input->out.outputStream().use{output->
            val buffer=ByteArray(64*1024)
            while(true){val n=input.read(buffer);if(n<0)break;output.write(buffer,0,n);got+=n;tick((got*100/size.coerceAtLeast(1)).toInt().coerceAtMost(100))}
        }}
        if(got!=size)throw java.io.IOException("short")
    }finally{c.disconnect()}
}
/** 받아 온 책방, 찜한 책, 책에 이어 둔 내 PDF */
class Store(private val app:Context){
    private val prefs=app.getSharedPreferences("ssam_store",0)
    private val home=File(app.filesDir,"store")
    private val kept=File(home,"shelf.json")
    private fun bundle()=app.assets.open("shelf.json").use{it.readBytes()}
    /** 시험에서만 쓰는 다른 서버: 주소와 토큰 */
    var server:Pair<String,String>?=null
    private val linked get()=server!=null||Cloud.base.isNotEmpty()
    var data by mutableStateOf(runCatching{StoreData.read(kept.readText())}.getOrElse{StoreData.read(bundle().decodeToString())})
        private set
    var offline by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    private var asked=0L
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    var likes by mutableStateOf(prefs.getStringSet("likes",emptySet()).orEmpty().toSet())
        private set
    var links by mutableStateOf(prefs.all.filterKeys{it.startsWith("pdf-")}.map{it.key.drop(4) to it.value.toString()}.toMap())
        private set
    val scroll=mutableMapOf<String,LazyListState>()
    var course by mutableStateOf(prefs.getString("course","").orEmpty())
        private set
    /** 받아 둔 자료: 문서 ID → 내 책 ID */
    var copies by mutableStateOf(prefs.all.filterKeys{it.startsWith("doc-")}.map{it.key.drop(4) to it.value.toString()}.toMap())
        private set
    fun copied(doc:String,id:String){copies=copies+(doc to id);prefs.edit().putString("doc-$doc",id).apply()}
    /** 지금 받고 있는 문서와 받은 비율 */
    var getting by mutableStateOf<Pair<String,Int>?>(null)
    /** 서버에서 책 파일 하나를 받아 dir에 둔다. 주소는 서버가 잠깐만 열어 준다 */
    fun download(item:StoreItem,dir:File):File{
        val r=call("GET","/v1/file?doc="+Uri.encode(item.doc))
        val o=runCatching{json.fromJson(r.second,JsonObject::class.java)}.getOrNull()
        if(r.first!=200||o==null)throw CloudError(r.first,o?.get("error")?.asString?:"파일을 받지 못했어요 (${r.first}).")
        val size=o.get("size").asLong;val ext=if(o.get("name").asString.endsWith(".epub",true))"epub" else "pdf"
        dir.deleteRecursively();dir.mkdirs()
        val out=File(dir,item.title.replace(Regex("[^가-힣A-Za-z0-9 ._()-]")," ").trim().take(60).ifEmpty{"책"}+"."+ext)
        fetchFile(o.get("url").asString,size,out){p->if(getting?.second!=p)getting=item.doc to p}
        return out
    }
    fun stand(code:String){course=code;prefs.edit().putString("course",code).apply();scroll.remove("home")}
    fun like(b:StoreBook){likes=if(b.key in likes)likes-b.key else likes+b.key;prefs.edit().putStringSet("likes",likes).apply()}
    fun link(b:StoreBook,pdf:String){links=links+(b.key to pdf);prefs.edit().putString("pdf-"+b.key,pdf).apply()}
    fun unlink(b:StoreBook){links=links-b.key;prefs.edit().remove("pdf-"+b.key).apply()}
    fun shopUrl(b:StoreBook)=b.buy.takeIf{it.startsWith("https://")}?:("https://search.kyobobook.co.kr/search?keyword="+Uri.encode(b.title))

    private fun call(method:String,path:String,body:Any?=null,tag:String=""):Triple<Int,String,String>{
        val (url,key)=server?:return Cloud.call(method,path,body,tag)
        val c=URL(url+path).openConnection() as HttpURLConnection
        try{
            c.requestMethod=method;c.connectTimeout=8000;c.readTimeout=30000;c.setRequestProperty("Authorization","Bearer $key");if(tag.isNotEmpty())c.setRequestProperty("If-None-Match",tag)
            if(body!=null){val data=json.toJson(body).encodeToByteArray();c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(data.size);c.outputStream.use{it.write(data)}}
            val code=c.responseCode
            return Triple(code,(if(code<400)c.inputStream else c.errorStream)?.use{it.readBytes().decodeToString()}.orEmpty(),c.getHeaderField("ETag").orEmpty())
        }finally{c.disconnect()}
    }
    private fun fetch():StoreData?{
        val r=call("GET","/v1/shelf",tag=if(kept.exists())prefs.getString("tag","").orEmpty() else "")
        // 관리자가 아직 자료를 넣지 않았으면 빈 책방 그대로 둔다
        if(r.first==304||r.first==409&&"empty" in r.second)return null
        check(r.first==200){"책방 서버 ${r.first}"}
        val d=StoreData.read(r.second);home.mkdirs();File(home,"shelf.tmp").let{it.writeText(r.second);check(it.renameTo(kept))};prefs.edit().putString("tag",r.third).apply();return d
    }
    /** 찜과 PDF 연결은 책 번호로 남긴다. 예전 버전의 '과정|제목'은 이름으로 찾아 옮기고, 예전 앱에 들어 있던 지어낸 책에서 고른 것은 버린다 */
    private fun move(first:Boolean,now:StoreData){
        val names=now.books.associateBy{it.course+"|"+it.title}
        fun to(k:String)=if('|' in k)names[k]?.key?:k else k.takeIf{!first}
        val l=likes.mapNotNull(::to).toSet();val m=links.entries.mapNotNull{(k,v)->to(k)?.let{it to v}}.toMap()
        if(l==likes&&m==links)return
        val e=prefs.edit().putStringSet("likes",l);links.keys.forEach{e.remove("pdf-$it")};m.forEach{(k,v)->e.putString("pdf-$k",v)};e.apply()
        likes=l;links=m
    }
    init{move(false,data)}
    fun takeLikes(v:Set<String>){likes=v;prefs.edit().putStringSet("likes",v).apply()}
    /** 책방을 열 때마다 새 내용이 있는지 본다. 1분 안에는 다시 묻지 않는다 */
    fun refresh(force:Boolean=false,done:()->Unit={}){
        if(!linked||busy||(!force&&System.currentTimeMillis()-asked<60_000)){done();return}
        busy=true;asked=System.currentTimeMillis()
        scope.launch{
            val sample=!kept.exists()
            try{withContext(Dispatchers.IO){fetch()}?.let{move(sample,it);data=it};offline=false}catch(e:CancellationException){throw e}catch(e:Exception){offline=true;asked=0}
            finally{busy=false;done()}
        }
    }
    /** 정체불명 책의 이름표를 제안한다. 관리자가 확인하면 모두의 책방이 바뀐다 */
    fun label(b:StoreBook,title:String,subject:String,course:String,done:(String)->Unit){
        val doc=data.items[b.id]?.firstOrNull()?.doc
        if((server==null&&!Cloud.signedIn)||doc==null){done("로그인하면 이름표를 붙일 수 있어요.");return}
        scope.launch{
            val r=withContext(Dispatchers.IO){runCatching{call("POST","/v1/label",mapOf("document_id" to doc,"title" to title,"subject" to subject,"course" to course))}.getOrNull()}
            when{r?.first==200->done("");r==null->done("인터넷 연결을 확인해 주세요.");else->done(runCatching{json.fromJson(r.second,JsonObject::class.java)["error"].asString}.getOrDefault("이름표를 붙이지 못했어요."))}
        }
    }
}
fun TutorModel.pdfOf(b:StoreBook)=explore.store.links[b.key]?.let{id->reader.books.find{it.id==id}}
/** 내 PDF가 이어진 책이면 바로 만들기 창을 연다 */
fun TutorModel.makeMine(pdf:MyBook){if(busy)return;openBook(BookCard(pdf.id,pdf.page+1));if(reader.book?.id==pdf.id){reader.showMade();if(Remake.made[pdf.id].orEmpty().none{!it.blank}&&Remake.waiting(pdf.id).isEmpty())makeSheet=true}}
/** 내 책을 리더에서 원본 그대로 연다. 읽던 쪽부터 보인다 */
fun TutorModel.viewMine(pdf:MyBook)=openBook(BookCard(pdf.id,pdf.page+1))
/** 서버의 자료를 받아 내 책으로 넣고 then(만들기나 보기)으로 넘긴다. 한 번 받은 것은 다시 받지 않는다 */
fun TutorModel.makeFrom(b:StoreBook,item:StoreItem,then:(MyBook)->Unit={makeMine(it)}){
    val s=explore.store
    reader.books.find{it.id==s.copies[item.doc]}?.let{then(it);return}
    if(s.getting!=null)return
    s.getting=item.doc to 0
    viewModelScope.launch{
        try{
            val file=withContext(Dispatchers.IO){s.download(item,File(getApplication<android.app.Application>().cacheDir,"store-file"))}
            reader.import(Uri.fromFile(file),"store"){row->
                file.delete();s.copied(item.doc,row.id)
                // 받는 동안 다른 화면으로 갔으면 끌고 오지 않는다
                if(screen==Screen.Explore&&explore.pages.lastOrNull()=="store-book:${b.id}"||screen==Screen.Home&&mo=="make:book")then(row) else notice="'${row.title}'을 내 서재에 넣었어요."
            }
        }catch(e:CancellationException){throw e}
        catch(e:CloudError){notice=e.message.orEmpty()}
        catch(e:Exception){android.util.Log.w("SSAM","store file",e);notice="파일을 받지 못했어요. 인터넷 연결을 확인해 주세요."}
        finally{s.getting=null}
    }
}
/** 처음 서는 과정: 고른 적이 있으면 그곳, 아니면 내 학년 */
fun TutorModel.standing(d:StoreData,month:Int=java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)+1):CourseTag{
    val p=profile;val half=if(month in 3..8)"1" else "2"
    val guess=when(p?.level){"초"->"e${p.grade}";"중"->"m${p.grade}$half";"고"->when("${p.grade}"){"1"->"hm$half";"2"->"halg";else->"hcal2"};else->"m21"}
    return d.shown(explore.store.course)?:d.shown(guess)?:d.firstShown((d.course[explore.store.course]?:d.course[guess])?.level)?:d.courses.first()
}
