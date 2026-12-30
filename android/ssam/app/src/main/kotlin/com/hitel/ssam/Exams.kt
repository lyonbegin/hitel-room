package com.hitel.ssam

// 학교 족보: 서버에 PDF가 올라와 있는 시험지만 보인다. 학교 찾기 → 그 학교 시험지 → 내 서재에 넣기
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import java.io.File
import java.net.*

data class ExamSchool(val school:String="",val region:String="",val level:String="",val n:Int=0)
data class ExamPaper(val no:String="",val title:String="",val school:String="",val region:String="",val level:String="",val grade:String="",val term:String="",val kind:String="",val subject:String="",val year:Int?=null,val questions:Int?=null)
private fun tail(v:String,t:String)=if(v.isNotEmpty()&&v.all(Char::isDigit))v+t else v
internal val ExamPaper.time get()=listOf(year?.let{"${it}년"}.orEmpty(),tail(term,"학기"),kind).filter{it.isNotEmpty()}.joinToString(" ").ifEmpty{title}
internal val ExamPaper.about get()=listOf(tail(grade,"학년"),subject,questions?.let{"${it}문항"}.orEmpty()).filter{it.isNotEmpty()}.joinToString(" · ")
/** 한빛고와 한빛고등학교를 같은 학교로 본다 */
internal fun schoolKey(s:String)=s.replace(" ","").replace(Regex("고등학교$"),"고").replace(Regex("중학교$"),"중").replace(Regex("초등학교$"),"초")

class Exams{
    var query by mutableStateOf("");var level by mutableStateOf("");var region by mutableStateOf("")
    var schools by mutableStateOf<List<ExamSchool>?>(null);var levels by mutableStateOf(emptyList<String>());var regions by mutableStateOf(emptyList<String>());var total by mutableStateOf(-1)
    var problem by mutableStateOf("")
    val papers=mutableStateMapOf<ExamSchool,List<ExamPaper>>()
    /** 받고 있는 시험지와 받은 비율 */
    var getting by mutableStateOf<Pair<String,Int>?>(null)
    fun paper(no:String)=papers.values.firstNotNullOfOrNull{l->l.find{it.no==no}}
    private fun q(s:String)=Uri.encode(s)
    private suspend fun <T> net(go:()->T):T?=try{withContext(Dispatchers.IO){go()}.also{problem=""}}catch(e:CancellationException){throw e}catch(e:CloudError){problem=e.message.orEmpty();null}catch(e:Exception){problem="족보를 불러오지 못했어요. 인터넷 연결을 확인해 주세요.";null}
    private fun ask(name:String,lv:String,rg:String)=Cloud.ask("GET","/v1/exams/schools?q=${q(name)}&level=${q(lv)}&region=${q(rg)}")
    private fun rows(o:com.google.gson.JsonObject)=o.getAsJsonArray("schools").map{json.fromJson(it,ExamSchool::class.java)}
    suspend fun find(){
        val o=net{ask(query.trim(),level,region)}?:return
        schools=rows(o);levels=o.getAsJsonArray("levels").map{it.asString};regions=o.getAsJsonArray("regions").map{it.asString};total=o.get("total").asInt
    }
    /** 이름으로 학교를 찾는다. 족보 화면에서 찾던 것은 건드리지 않는다 */
    suspend fun named(name:String):List<ExamSchool>{val o=net{ask(name,"","")}?:return emptyList();return rows(o)}
    /** 내 학교가 족보에 있으면 찾아 준다 */
    suspend fun mine(p:Profile?):ExamSchool?{
        val name=p?.school?.trim()?.ifEmpty{null}?:return null
        val o=net{ask(schoolKey(name).dropLast(1).ifEmpty{name},"","")}?:return null
        return rows(o).filter{schoolKey(it.school)==schoolKey(name)}.singleOrNull()
    }
    suspend fun load(s:ExamSchool){
        val o=net{Cloud.ask("GET","/v1/exams?school=${q(s.school)}&region=${q(s.region)}&level=${q(s.level)}")}?:return
        papers[s]=o.getAsJsonArray("exams").map{json.fromJson(it,ExamPaper::class.java)}
    }
}
/** 시험지를 받아 내 서재에 넣는다. 한 번 받은 것은 다시 받지 않는다 */
fun TutorModel.keepExam(p:ExamPaper,then:(MyBook)->Unit={}){
    val x=explore.exams;val s=explore.store
    if(x.getting!=null||examBook(p.no)!=null)return
    x.getting=p.no to 0
    viewModelScope.launch{
        try{
            val file=withContext(Dispatchers.IO){
                val o=Cloud.ask("GET","/v1/exams/file?no="+Uri.encode(p.no))
                val dir=File(getApplication<android.app.Application>().cacheDir,"exam-file").apply{deleteRecursively();mkdirs()}
                val out=File(dir,"${p.school} ${p.time} ${tail(p.grade,"학년")} ${p.subject}".replace(Regex("[^가-힣A-Za-z0-9 ._()-]")," ").replace(Regex("\\s+")," ").trim().take(60)+".pdf")
                fetchFile(o.get("url").asString,o.get("size").asLong,out){n->if(x.getting?.second!=n)x.getting=p.no to n};out
            }
            reader.import(Uri.fromFile(file),"exam"){row->file.delete();s.copied("exam-"+p.no,row.id);then(row)}
        }catch(e:CancellationException){throw e}
        catch(e:CloudError){x.problem=e.message.orEmpty()}
        catch(e:Exception){android.util.Log.w("SSAM","exam file",e);x.problem="시험지를 받지 못했어요. 인터넷 연결을 확인해 주세요."}
        finally{x.getting=null}
    }
}
fun TutorModel.examBook(no:String)=explore.store.copies["exam-$no"]?.let{id->reader.books.find{it.id==id}}

/** 시험지 PDF의 첫 페이지. 서버가 처음 뽑는 동안은 조금 기다렸다 다시 묻는다 */
private object ExamCovers{
    private val mem=android.util.LruCache<String,ImageBitmap>(60);private val gate=Semaphore(4)
    fun ready(no:String):ImageBitmap?=mem.get(no)
    suspend fun load(c:android.content.Context,no:String):ImageBitmap?{
        ready(no)?.let{return it}
        val f=File(File(c.cacheDir,"covers").apply{mkdirs()},"exam-"+no.filter{it.isLetterOrDigit()||it=='-'})
        for(k in 0..5){
            val r=gate.withPermit{withContext(Dispatchers.IO){runCatching{
                if(!f.exists()){
                    val o=Cloud.ask("GET","/v1/exams/cover?no="+Uri.encode(no));if(o.has("none"))return@runCatching null
                    if(!o.has("url"))error("wait")
                    val h=URL(o.get("url").asString).openConnection() as HttpURLConnection
                    val d=try{h.connectTimeout=10000;h.readTimeout=20000;if(h.responseCode!=200)error("cover");h.inputStream.use{it.readBytes()}}finally{h.disconnect()}
                    val t=File(f.path+".part");t.writeBytes(d);t.renameTo(f)
                }
                (android.graphics.BitmapFactory.decodeFile(f.path)?:run{f.delete();error("bad")}).asImageBitmap().also{mem.put(no,it)}
            }}}
            if(r.isSuccess)return r.getOrNull()
            delay(3000)
        }
        return null
    }
}
@Composable internal fun ExamCover(no:String,w:Dp,h:Dp){
    val ctx=LocalContext.current.applicationContext
    val pic by produceState(ExamCovers.ready(no),no){if(value==null)value=ExamCovers.load(ctx,no)}
    val shape=RoundedCornerShape(5.dp);val m=Modifier.size(w,h).clip(shape).border(1.dp,Color(0xFFDDE2E4),shape);val p=pic
    if(p!=null)Image(p,"시험지 첫 페이지",m.background(Color.White).testTag("exam-cover"),contentScale=ContentScale.Crop) else Box(m.background(Color(0xFFF4F6F6)))
}

// ---- 화면
@Composable private fun Frame0(vm:TutorModel,title:String,content:LazyListScope.()->Unit)=Page(vm,title,content=content)
@Composable private fun Pick0(items:List<Pair<String,String>>,now:String,tag:String,go:(String)->Unit){
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){items.forEach{(k,t)->val on=k==now
        Box(Modifier.clip(CircleShape).background(if(on)webAccent else Color(0xFFF4F6F6)).clickable{go(k)}.testTag("$tag-$k").semantics{selected=on}.padding(horizontal=15.dp,vertical=9.dp)){Word(t,14,20,600,if(on)Color.White else webInk)}}}
}
@Composable private fun Trouble(x:Exams,again:()->Unit){
    Row(Modifier.fillMaxWidth().padding(bottom=12.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF6DD)).clickable(onClick=again).testTag("exam-problem").padding(14.dp),verticalAlignment=Alignment.CenterVertically){Para(x.problem,14,20,color=Color(0xFF5A4300),modifier=Modifier.weight(1f));Word("다시",14,20,700,Color(0xFF5A4300))}
}
@Composable internal fun ExamHome(vm:TutorModel){
    val x=vm.explore.exams;val p=vm.profile
    var search by rememberSaveable{mutableStateOf(x.query.isNotEmpty())};var mine by remember{mutableStateOf<ExamSchool?>(null)};var looked by remember{mutableStateOf(search||p==null)}
    LaunchedEffect(p?.school){if(!search&&p!=null){mine=x.mine(p);looked=true}}
    val m=mine
    if(!looked){Frame0(vm,"학교 족보"){item{Muted13("우리 학교 족보를 찾는 중이에요.")}};return}
    if(!search&&m!=null){ExamList(vm,m){search=true};return}
    ExamSearch(vm)
}
@Composable private fun ExamSearch(vm:TutorModel){
    val x=vm.explore.exams;val scope=rememberCoroutineScope()
    LaunchedEffect(x.query,x.level,x.region){if(x.schools!=null)delay(300);x.find()}
    Frame0(vm,"학교 족보"){
        item{BasicTextField(x.query,{x.query=it},Modifier.fillMaxWidth().padding(bottom=12.dp).testTag("exam-query"),singleLine=true,textStyle=webStyle(16,23,400,webInk),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            decorationBox={inner->Box(Modifier.fillMaxWidth().height(50.dp).background(Color(0xFFF4F6F6),CircleShape).padding(horizontal=18.dp),contentAlignment=Alignment.CenterStart){if(x.query.isEmpty())Word("학교 이름 검색",16,23,400,Color(0xFF6B7075));inner()}})}
        if(x.problem.isNotEmpty())item{Trouble(x){scope.launch{x.find()}}}
        if(x.levels.size>1)item{Pick0(listOf("" to "전체")+x.levels.map{it to it},x.level,"exam-level"){x.level=it}}
        if(x.regions.size>1)item{Pick0(listOf("" to "모든 지역")+x.regions.map{it to it},x.region,"exam-region"){x.region=it}}
        val list=x.schools
        if(list==null){if(x.problem.isEmpty())item{Muted13("족보를 불러오는 중이에요.")}}
        else if(list.isEmpty())item{Box(Modifier.testTag("exam-empty")){Empty(if(x.total==0)"아직 올라온 시험지가 없어요." else "찾는 학교의 시험지가 아직 없어요.")}}
        else{
            item{Muted13("시험지 ${"%,d".format(x.total)}개",Modifier.padding(bottom=4.dp))}
            items(list,key={it.school+"\t"+it.region+"\t"+it.level}){s->Column{Row(Modifier.fillMaxWidth().clickable{vm.page("school-of:"+listOf(s.school,s.region,s.level).joinToString("\t"))}.testTag("exam-school").padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Para(s.school,16,23,600);Muted13(listOf(s.region,"시험지 ${"%,d".format(s.n)}개").filter{it.isNotEmpty()}.joinToString(" · "))};Word("›",20,24,400,chevron)};Line3()}}
        }
    }
}
@Composable internal fun ExamSchoolPage(vm:TutorModel,key:String){val k=key.split("\t");ExamList(vm,ExamSchool(k[0],k.getOrElse(1){""},k.getOrElse(2){""}),null)}
@Composable private fun ExamList(vm:TutorModel,at:ExamSchool,other:(()->Unit)?){
    val x=vm.explore.exams;val s=at.copy(n=0);val scope=rememberCoroutineScope();val all=x.papers[s]
    LaunchedEffect(s){x.load(s)}
    val grades=all.orEmpty().map{it.grade}.filter{it.isNotEmpty()}.distinct().sorted()
    var grade by rememberSaveable(s.school){mutableStateOf<String?>(null)};var subject by rememberSaveable(s.school){mutableStateOf("")}
    // 내 학교면 내 학년부터 보여 준다
    val mine=vm.profile?.takeIf{schoolKey(it.school)==schoolKey(s.school)}?.grade?.toString();val g=(grade?:mine.orEmpty()).takeIf{it in grades}.orEmpty()
    val some=all.orEmpty().filter{g.isEmpty()||it.grade==g};val subjects=some.groupBy{it.subject}.filterKeys{it.isNotEmpty()}.entries.sortedByDescending{it.value.size}.map{it.key};val sub=subject.takeIf{it in subjects}.orEmpty()
    val list=some.filter{sub.isEmpty()||it.subject==sub}
    Frame0(vm,"학교 족보"){
        item{Row(Modifier.fillMaxWidth().padding(bottom=14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Para(s.school,22,30,700);if(s.region.isNotEmpty())Muted13(s.region)};if(other!=null)BoxBtn("다른 학교 찾기",Modifier.testTag("exam-other"),height=44.dp){other()}}}
        if(x.problem.isNotEmpty())item{Trouble(x){scope.launch{x.load(s)}}}
        if(all==null){if(x.problem.isEmpty())item{Muted13("시험지를 불러오는 중이에요.")}}
        else{
            if(grades.size>1)item{Pick0(listOf("" to "모든 학년")+grades.map{it to tail(it,"학년")},g,"exam-grade"){grade=it}}
            if(subjects.size>1)item{Pick0(listOf("" to "모든 과목")+subjects.map{it to it},sub,"exam-subject"){subject=it}}
            if(list.isEmpty())item{Empty("아직 올라온 시험지가 없어요.")}
            items(list,key={it.no}){PaperLine(vm,it)}
        }
    }
}
@Composable private fun PaperLine(vm:TutorModel,p:ExamPaper){
    Column{Row(Modifier.fillMaxWidth().clickable{vm.page("exam:"+p.no)}.testTag("exam-paper").padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
        ExamCover(p.no,54.dp,74.dp);Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)){Para(p.time,16,23,600);Muted13(p.about)}
        if(vm.examBook(p.no)!=null)Word("서재에 있음",13,18,600,webAccent)};Line3()}
}
@Composable internal fun ExamPage(vm:TutorModel,no:String){
    val x=vm.explore.exams;val p=x.paper(no)
    if(p==null){ExamHome(vm);return}
    val have=vm.examBook(no);val now=x.getting
    // 같은 학교, 같은 학년, 같은 과목의 다른 해
    val more=x.papers.values.firstOrNull{l->l.any{it.no==no}}.orEmpty().filter{it.no!=no&&it.grade==p.grade&&it.subject==p.subject}.sortedWith(compareByDescending<ExamPaper>{it.term==p.term&&it.kind==p.kind}.thenByDescending{it.year?:0}).take(8)
    Frame0(vm,"시험지"){
        item{Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){ExamCover(no,210.dp,290.dp)}}
        item{Column(Modifier.padding(top=18.dp,bottom=16.dp)){Para(p.time,22,30,700);Muted13(listOf(p.school,p.about).filter{it.isNotEmpty()}.joinToString(" · "))}}
        if(x.problem.isNotEmpty())item{Trouble(x){vm.keepExam(p)}}
        if(have!=null)item{Btn(if(vm.book.classes.any{it.bookId==have.id})"이 족보의 마을로 가기" else "이 족보로 용돈미션 만들기",Modifier.fillMaxWidth().testTag("exam-raise")){vm.pickedBook(have)};Spacer(Modifier.height(8.dp))}
        item{if(have!=null)Btn("시험지 풀기",Modifier.fillMaxWidth().testTag("exam-open"),kind="light"){vm.openBook(BookCard(have.id,have.page+1))}
            else Btn(if(now?.first==no)"받는 중 ${now.second}%" else "내 서재에 넣기",Modifier.fillMaxWidth().testTag("exam-keep"),enabled=now==null){x.problem="";vm.keepExam(p)}}
        if(have!=null)item{Muted13("내 서재의 족보에 있어요.",Modifier.padding(top=10.dp))}
        if(more.isNotEmpty()){item{Para("같은 과목 다른 시험",18,26,700,modifier=Modifier.padding(top=28.dp))};items(more,key={it.no}){PaperLine(vm,it)}}
    }
}
