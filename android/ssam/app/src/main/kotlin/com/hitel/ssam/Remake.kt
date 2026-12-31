package com.hitel.ssam

// 우리식으로 만들기: 책을 한 쪽씩(문제집은 한 문제씩) 폰 안의 Gemma에게 맡겨 새 해설로 쌓아 간다. 화면이 닫혀도 이어지고, 원본은 바꾸지 않는다
import android.content.*
import android.graphics.*
import android.graphics.pdf.PdfRenderer
import android.os.*
import androidx.compose.runtime.*
import com.google.gson.reflect.TypeToken
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.*
import java.io.*
import kotlin.math.*

data class MakeJob(val book:String="",val page:Int=0,val at:Int=-1,val state:String="wait",val note:String=""){val key get()="$book|$page|$at"}

/** 그림의 네 가장자리를 [왼쪽, 위, 오른쪽, 아래] 점으로 맞춘다. 잘린 획이 있으면 최대 5%까지 바깥으로 넓힌다 */
internal fun snug(w:Int,h:Int,q:List<Float>,ink:(Int,Int)->Boolean):List<Int>{
    var l=(q[0]*w).toInt().coerceIn(0,w-2);var t=(q[1]*h).toInt().coerceIn(0,h-2);var r=(q[2]*w).toInt().coerceIn(l+1,w-1);var b=(q[3]*h).toInt().coerceIn(t+1,h-1)
    val dx=w/20;val dy=h/20;val l0=l;val t0=t;val r0=r;val b0=b
    fun col(x:Int)=(t..b).any{ink(x,it)}
    fun line(y:Int)=(l..r).any{ink(it,y)}
    repeat(2){while(l>0&&l0-l<dx&&col(l))l--;while(r<w-1&&r-r0<dx&&col(r))r++;while(t>0&&t0-t<dy&&line(t))t--;while(b<h-1&&b-b0<dy&&line(b))b++}
    val pad=w/200
    return listOf((l-pad).coerceAtLeast(0),(t-pad).coerceAtLeast(0),(r+pad).coerceAtMost(w-1),(b+pad).coerceAtMost(h-1))
}

object Remake {
    val levels=linkedMapOf("easy" to "아주 쉽게","middle" to "보통","deep" to "깊이 있게")
    var queue by mutableStateOf<List<MakeJob>>(emptyList())
        private set
    var paused by mutableStateOf(false)
        private set
    var running by mutableStateOf(false)
        private set
    /** 지금 하는 일, 또는 기다리는 까닭 */
    var status by mutableStateOf("")
        private set
    var problem by mutableStateOf("")
    var level by mutableStateOf("easy")
        private set
    var charging by mutableStateOf(false)
        private set
    /** 책마다 만든 해설. 쪽과 문장 순서로 늘어놓는다 */
    val made=mutableStateMapOf<String,List<Made>>()
    private val names=mutableStateMapOf<String,String>()
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var job:Job?=null
    private var ready=false
    /** 읽고 있는 자리에서 가까운 것부터 만든다 */
    private var here=Spot(0,-1);private var hereBook=""
    private lateinit var app:Context
    private lateinit var texts:Map<String,String>
    private lateinit var cards:List<OriginCard>
    private lateinit var voices:Map<String,String>
    private lateinit var foreign:Map<String,String>

    fun init(c:Context){
        if(ready)return
        ready=true;app=c.applicationContext
        fun read(n:String)=app.assets.open("remake/$n").bufferedReader().use{it.readText()}
        texts=listOf("read","solve","write","show","tasks").associateWith{read("$it.txt")}
        cards=json.fromJson(read("cards.json"),object:TypeToken<List<OriginCard>>(){}.type)
        foreign=json.fromJson(read("foreign.json"),object:TypeToken<Map<String,String>>(){}.type)
        voices=json.fromJson(read("levels.json"),object:TypeToken<Map<String,String>>(){}.type)
        val p=prefs();level=p.getString("level","easy")!!;charging=p.getBoolean("charging",false);paused=p.getBoolean("paused",false)
        queue=runCatching{json.fromJson<List<MakeJob>>(p.getString("queue","[]"),object:TypeToken<List<MakeJob>>(){}.type)}.getOrNull().orEmpty().map{if(it.state=="doing")it.copy(state="wait") else it}
        names.putAll(runCatching{json.fromJson<Map<String,String>>(p.getString("names","{}"),object:TypeToken<Map<String,String>>(){}.type)}.getOrNull().orEmpty())
        Gemma.check(app)
    }
    /** 다른 계정으로 바꿀 때: 하던 일을 멈추고 처음부터 다시 읽는다 */
    fun reset(){job?.cancel();job=null;ready=false;queue=emptyList();made.clear();names.clear();paused=false;problem="";status=""}
    private fun prefs()=app.getSharedPreferences("ssam_remake",0)
    private fun keep(){prefs().edit().putString("queue",json.toJson(queue)).putString("names",json.toJson(names.toMap())).putBoolean("paused",paused).apply()}
    private fun home(book:String)=File(app.filesDir,"books/$book")
    private fun shelf(book:String)=File(home(book),"made")
    private fun store(book:String,m:Made)=File(shelf(book),"${m.page}_${m.at}.json")
    fun title(book:String)=names[book].orEmpty()
    fun chooseLevel(v:String){level=v;prefs().edit().putString("level",v).apply()}
    fun onlyCharging(v:Boolean){charging=v;prefs().edit().putBoolean("charging",v).apply()}
    fun look(book:String,page:Int){hereBook=book;here=Spot(page,-1)}

    fun open(c:Context,book:String){
        init(c)
        scope.launch{gather(book)}
    }
    private suspend fun gather(book:String){
        if(book in made)return
        val rows=withContext(Dispatchers.IO){shelf(book).listFiles().orEmpty().filter{it.name.endsWith(".json")}.mapNotNull{f->runCatching{f.reader().use{json.fromJson(it,Made::class.java)}}.getOrNull()}}
        // 읽는 사이에 새로 만든 것이 있으면 그것을 앞세운다
        val now=made[book].orEmpty()
        made[book]=(rows.filter{r->now.none{it.page==r.page&&it.at==r.at}}+now).sortedWith(order)
    }
    private val order=compareBy<Made>({it.page},{it.at})
    fun of(book:String,page:Int,at:Int)=made[book]?.find{it.page==page&&it.at==at}
    fun waiting(book:String)=queue.filter{it.book==book&&it.state!="fail"}

    // ---- 맡기기
    fun add(c:Context,book:MyBook,pages:Iterable<Int>,at:Int=-1,again:Boolean=false,first:Boolean=false){
        init(c);names[book.id]=book.title;problem=""
        val have=made[book.id].orEmpty()
        val rows=pages.map{MakeJob(book.id,it,at)}.filter{j->again||have.none{it.page==j.page&&(it.at==at||at<0)}}
        val old=queue.filterNot{q->rows.any{it.key==q.key}&&q.state!="doing"}
        val fresh=rows.filter{r->old.none{it.key==r.key}}
        queue=if(first)fresh+old else old+fresh
        if(first||fresh.isNotEmpty())paused=false
        keep();wake(c)
    }
    private fun able()=!paused&&queue.any{it.state=="wait"}&&(Gemma.now()!=null||GemmaEngine.stand!=null)
    fun wake(c:Context){init(c);if(able()){run();RemakeService.start(c)}}
    fun wakeQuietly(c:Context){init(c);if(able())run()}
    fun pause(){paused=true;status="잠시 멈췄어요.";keep();job?.cancel()}
    fun resume(c:Context){paused=false;problem="";queue=queue.map{if(it.state=="fail")it.copy(state="wait",note="") else it};keep();wake(c)}
    fun drop(book:String,only:MakeJob?=null){
        val now=queue.find{it.state=="doing"}
        queue=queue.filterNot{it.book==book&&(only==null||it.key==only.key)};keep()
        if(now!=null&&queue.none{it.key==now.key})job?.cancel()
    }
    fun forget(book:String){if(!ready)return;drop(book);made.remove(book);names.remove(book);keep()}
    fun erase(book:String,m:Made){made[book]=made[book].orEmpty()-m;scope.launch(Dispatchers.IO){store(book,m).delete()}}

    private fun set(j:MakeJob,state:String,note:String=""){queue=queue.map{if(it.key==j.key)it.copy(state=state,note=note) else it};keep()}
    private fun next():MakeJob?{
        val wait=queue.filter{it.state=="wait"}
        return wait.firstOrNull{it.at>=0&&it==queue.first()}?:wait.filter{it.book==hereBook&&it.page>=here.page}.minWithOrNull(compareBy({it.page},{it.at}))?:wait.firstOrNull()
    }
    private fun run(){
        if(job?.isActive==true)return
        job=scope.launch{
            running=true
            try{
                while(!paused){
                    val j=next()?:break
                    rest()?.let{why->status=why;delay(15_000);return@let true}?.let{continue}
                    set(j,"doing");status="${j.page+1}쪽을 읽고 있어요."
                    try{
                        make(j);queue=queue.filterNot{it.key==j.key};keep();problem=""
                    }catch(e:CancellationException){set(j,"wait");throw e}
                    catch(e:GemmaDown){set(j,"wait");problem=e.message.orEmpty();paused=true;keep()}
                    catch(e:Exception){android.util.Log.w("SSAM","remake",e);set(j,"fail",if(e is TutorError)e.message.orEmpty() else "이 쪽은 만들지 못했어요.")}
                    // 뜨거울 때는 쪽 사이에 쉬어 간다
                    if(heat(app)>=PowerManager.THERMAL_STATUS_MODERATE){status="폰을 식히는 중이에요.";delay(20_000)}
                }
            }finally{running=false;if(!paused)status="";GemmaEngine.close()}
        }.also{it.invokeOnCompletion{scope.launch{yield();if(!paused&&job?.isActive!=true&&queue.any{it.state=="wait"})wake(app)}}}
    }
    private fun heat(app:Context)=if(Build.VERSION.SDK_INT>=29)app.getSystemService(PowerManager::class.java).currentThermalStatus else 0
    private fun rest():String?=tired(app,charging)
    /** 배터리가 적거나 폰이 뜨거워 쉬어야 하는 까닭. 마을도 같은 규칙을 쓴다 */
    internal fun tired(app:Context,charging:Boolean):String?{
        val b=app.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged=(b?.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)?:0)!=0
        val left=b?.let{it.getIntExtra(BatteryManager.EXTRA_LEVEL,100)*100/it.getIntExtra(BatteryManager.EXTRA_SCALE,100).coerceAtLeast(1)}?:100
        return when{
            charging&&!plugged->"충전기를 꽂으면 이어서 만들어요."
            left<15&&!plugged->"배터리가 적어서 쉬고 있어요. 충전하면 이어서 만들어요."
            heat(app)>=PowerManager.THERMAL_STATUS_SEVERE->"폰이 뜨거워서 쉬고 있어요."
            else->null
        }
    }

    // ---- 한 쪽, 한 문제 만들기
    private val library=object:LinkedHashMap<String,List<Phrase>>(16,.75f,true){override fun removeEldestEntry(e:MutableMap.MutableEntry<String,List<Phrase>>?)=size>12}
    private var indexed:Pair<String,Map<Int,List<Phrase>>>?=null
    private suspend fun rows(book:String,page:Int):List<Phrase>{
        library["$book|$page"]?.let{return it}
        return withContext(Dispatchers.IO){
            val saved=indexed?.takeIf{it.first==book&&page in it.second}?.second?:File(home(book),"text.json").takeIf{it.exists()}?.let{f->
                runCatching{f.bufferedReader().use{json.fromJson<Map<Int,List<Phrase>>>(it,object:TypeToken<Map<Int,List<Phrase>>>(){}.type)}}.getOrNull()}?.also{indexed=book to it}
            saved?.get(page)?:run{
                PDFBoxResourceLoader.init(app)
                val file=File(home(book),"book.pdf")
                val (found,sure)=runCatching{PdfText.open(file).use{PdfText.read(it,page)}}.getOrDefault(emptyList<Phrase>() to false)
                if(sure)found else runCatching{Ocr.read(file,page)}.getOrElse{if(it is CancellationException)throw it;emptyList()}.takeIf{s->s.sumOf{it.text.length}>found.sumOf{it.text.length}/2}?:found
            }
        }.also{library["$book|$page"]=it}
    }
    /** 쪽 전체나 문제 부분만 잘라 Gemma가 볼 사진으로 만든다 */
    private suspend fun photo(book:String,page:Int,area:RectF,size:Float=1100f)=withContext(Dispatchers.IO){runCatching{
        ParcelFileDescriptor.open(File(home(book),"book.pdf"),ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->r.openPage(page).use{p->
            val w=area.width()*p.width;val h=area.height()*p.height
            val k=min(size/max(w,h),4f)
            val b=Bitmap.createBitmap((w*k).roundToInt().coerceAtLeast(8),(h*k).roundToInt().coerceAtLeast(8),Bitmap.Config.ARGB_8888)
            b.eraseColor(Color.WHITE)
            p.render(b,null,Matrix().apply{setScale(k,k);postTranslate(-area.left*p.width*k,-area.top*p.height*k)},PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            ByteArrayOutputStream().also{b.compress(Bitmap.CompressFormat.JPEG,88,it);b.recycle()}.toByteArray()
        }}}
    }.getOrNull()}
    private fun area(all:List<Phrase>,span:IntRange):RectF{
        val boxes=span.flatMap{all.getOrNull(it)?.boxes.orEmpty()}
        if(boxes.isEmpty())return RectF(0f,0f,1f,1f)
        // 오른쪽 단에서 시작하는 문제가 있으면 두 단짜리 쪽이다. 푸는 문제가 있는 단만 자른다
        val head=boxes[0];val two=all.any{it.boxes.isNotEmpty()&&it.boxes[0][0]>=.44f&&RemakeText.starts(it.text)}&&all.any{it.boxes.isNotEmpty()&&it.boxes[0][0]<.3f}
        if(two){
            val right=head[0]>=.44f;fun inside(b:List<Float>)=(b[0]>=.44f)==right
            val own=boxes.filter{inside(it)&&it[1]>=head[1]-.01f};val up=head[1];val foot=own.maxOfOrNull{it[3]}?:head[3]
            val under=all.indices.filter{it>span.last}.flatMap{all[it].boxes}.filter{inside(it)&&it[1]>up+.005f}.minOfOrNull{it[1]}
            return RectF(if(right).49f else 0f,(up-.012f).coerceAtLeast(0f),if(right)1f else .51f,(maxOf(foot,minOf(under?:1f,foot+.3f))+.004f).coerceAtMost(1f))
        }
        val l=boxes.minOf{it[0]};val r=boxes.maxOf{it[2]};val top=boxes.minOf{it[1]}
        // 문제 옆이나 아래의 그림까지 들어오도록 같은 단의 다음 글 앞까지 넓힌다
        val side=when{r<=.56f->0f to .53f;l>=.44f->.47f to 1f;else->0f to 1f}
        val below=all.indices.filter{it>span.last}.flatMap{all[it].boxes}.filter{it[1]>top+.005f&&it[0]<side.second&&it[2]>side.first}.minOfOrNull{it[1]}
        val low=maxOf(boxes.maxOf{it[3]},minOf(below?:1f,boxes.maxOf{it[3]}+.3f))
        return RectF(side.first,(top-.012f).coerceAtLeast(0f),side.second,(low+.004f).coerceAtMost(1f))
    }
    /** 문제 부분만 잘라 낸 사진. 리더에서 쌤에게 물을 때와 채점할 때 쓴다 */
    internal suspend fun whole(book:String,page:Int)=photo(book,page,RectF(0f,0f,1f,1f),2000f)
    /** 문제에 딸린 그림. AI가 짚은 가장자리가 그림을 자르면 빈 줄이 나올 때까지 조금씩 넓힌다 */
    internal suspend fun figure(book:String,page:Int,q:List<Float>):ByteArray?{
        val raw=photo(book,page,RectF(0f,0f,1f,1f),2200f)?:return null
        return withContext(Dispatchers.Default){runCatching{
            val b=BitmapFactory.decodeByteArray(raw,0,raw.size);val w=b.width;val h=b.height
            val px=IntArray(w*h);b.getPixels(px,0,w,0,0,w,h)
            val (l,t,r,m)=snug(w,h,q){x,y->val c=px[y*w+x];(Color.red(c)+Color.green(c)+Color.blue(c))<540}
            val cut=Bitmap.createBitmap(b,l,t,r-l,m-t)
            ByteArrayOutputStream().also{cut.compress(Bitmap.CompressFormat.JPEG,90,it);if(cut!==b)cut.recycle();b.recycle()}.toByteArray()
        }.getOrNull()}
    }
    internal suspend fun snip(book:String,page:Int,all:List<Phrase>,span:IntRange)=photo(book,page,area(all,span))
    private suspend fun ask(q:GemmaAsk)=GemmaEngine.ask(app,q)

    private suspend fun make(j:MakeJob){
        gather(j.book)
        val all=rows(j.book,j.page)
        val words=all.map{it.text}
        if(j.at<0){
            val list=RemakeText.problems(words)
            if(list.isNotEmpty()){
                // 문제집 쪽은 문제마다 따로 만든다
                val have=made[j.book].orEmpty()
                val each=list.map{MakeJob(j.book,j.page,it.first)}.filter{n->queue.none{it.key==n.key}&&have.none{it.page==j.page&&it.at==n.at}}
                queue=queue.flatMap{if(it.key==j.key)listOf(it)+each else listOf(it)};return
            }
        }
        val began=SystemClock.elapsedRealtime()
        val solving=j.at>=0&&RemakeText.problems(words).any{j.at in it}
        val span=if(j.at>=0)RemakeText.around(words,j.at) else words.indices
        val part=span.mapNotNull(words::getOrNull)
        if(j.at<0&&part.sumOf{it.length}<15){finish(j,Made(j.page,-1,kind="skip",topic="글이 거의 없는 쪽이에요."),began);return}
        // 여러 문제가 함께 쓰는 글이나 표가 앞에 있으면 같이 보여 준다
        val shared=if(solving)words.take(RemakeText.problems(words).first().first).joinToString(" ").takeIf{s->Regex("다음|읽고|보고|물음|표는|그림").containsMatchIn(s)}?.take(1200).orEmpty() else ""
        val source=(if(shared.isEmpty())"" else "함께 쓰는 글: $shared\n")+RemakeText.numbered(part)
        val picture=photo(j.book,j.page,if(j.at>=0&&span.last<all.size)area(all,span) else RectF(0f,0f,1f,1f))
        val where="${j.page+1}쪽"
        val tongue=!solving&&RemakeText.foreign(part.joinToString(" "))

        // 1. 읽고 푼다. 답은 식에 넣어 확인하고, 틀리면 한 번 더 푼다
        var notes="";var proof="";var answer="";var equation=""
        if(solving){
            for(turn in 1..2){
                status=if(turn==1)"$where 문제를 풀고 있어요." else "$where 답을 다시 확인하고 있어요."
                val more=if(turn==2)"\n\n앞서 구한 답 '$answer'은 식에 넣으면 맞지 않았다. 처음부터 다시 풀어라." else ""
                notes=ask(GemmaAsk(texts["solve"]!!,"본문:\n$source$more",picture,1500,3000,.3,turn))
                answer=RemakeText.field(notes,"답");equation=RemakeText.field(notes,"식")
                val ok=if(equation.isEmpty()||answer.isEmpty())null else Proof.solves(equation,answer)
                proof=when(ok){true->"ok";false->"wrong";null->"open"}
                if(proof!="wrong"&&Proof.wrongSums(notes).isEmpty()&&answer.isNotEmpty())break
            }
            if(answer.isEmpty()&&RemakeText.field(notes,"주제").isEmpty())throw TutorError("이 문제를 읽지 못했어요.")
        }else{
            status="$where 내용을 읽고 있어요."
            notes=ask(GemmaAsk(texts["read"]!!+(if(tongue)foreign["read"].orEmpty() else ""),"본문:\n$source",picture,0,900,.3))
            if(j.at<0&&!tongue&&RemakeText.field(notes,"종류").startsWith("기타")&&RemakeText.frontMatter(part.joinToString(" "))){finish(j,Made(j.page,-1,kind="skip",topic="표지나 목차 같은 쪽이라 그대로 두었어요."),began);return}
        }
        val topic=RemakeText.field(notes,"주제").take(40);val principle=RemakeText.field(notes,"원리").take(40)
        val card=RemakeText.card(cards,principle,topic,part.joinToString(" "))

        // 2. 뿌리부터 새로 쓴다
        val rules=texts["write"]!!.replace("{{level}}",voices[level].orEmpty()).replace("{{origin}}",RemakeText.origin(card))
            .replace("{{base}}","'${principle.ifEmpty{topic.ifEmpty{"이 내용"}}}'이 무엇인지, 왜 성립하는지. 눈에 그려지는 쉬운 예 하나와 함께 3~6문장")
            .replace("{{back}}",if(solving)"앞의 원리로 원래 문제를 다시 보고, 답이 왜 그렇게 되는지" else "앞의 원리로 원래 내용을 다시 보면 무엇이 보이는지")+(if(tongue)foreign["write"].orEmpty() else "")
        val known=shared+" "+part.joinToString(" ")+" "+card?.origin.orEmpty()
        var best=emptyMap<Int,String>()
        for(turn in 1..2){
            status=if(turn==1)"$where 해설을 쓰고 있어요." else "$where 빠진 곳을 다시 쓰고 있어요."
            val out=ask(GemmaAsk(rules,"정리된 내용:\n$notes\n\n원본:\n"+part.joinToString("\n").take(3200),null,0,2200,.6,turn))
            val got=RemakeText.sections(out).mapValues{Proof.keepKnown(it.value,known)}.filterValues{it.isNotBlank()}
            // 두 번째 글에서는 빠진 부분만 채운다
            best=if(best.isEmpty())got else got+best
            if(best.size>=6&&3 in best)break
        }
        if(6 !in best&&best.isNotEmpty()){
            status="$where 해 볼 거리를 쓰고 있어요."
            val out=ask(GemmaAsk(texts["tasks"]!!,"정리된 내용:\n"+notes.take(1200)+"\n\n해설:\n"+best[3].orEmpty().take(900),null,0,300,.6))
            RemakeText.tasks(out)?.let{Proof.keepKnown(it,known)}?.takeIf{it.isNotBlank()}?.let{best=best+(6 to it)}
        }
        if(best.size<3)throw TutorError("해설을 끝까지 쓰지 못했어요.")

        // 3. 그림을 고른다. 식을 알면 앱이 고르고, 아니면 Gemma에게 묻는다
        status="$where 그림을 그리고 있어요."
        var fig=(if(solving)RemakeText.tangent(part.joinToString(" "))?:(if(proof=="ok")Figures.forEquation(equation,answer) else null) else null)
        if(fig==null){
            val shown=ask(GemmaAsk(texts["show"]!!,"정리된 내용:\n"+notes.take(1500)+"\n\n쉽게 풀어 보기:\n"+best[3].orEmpty().take(900),null,0,160,.2))
            fig=Figures.read(shown)
        }
        val steps=RemakeText.steps(best[3].orEmpty())
        if(fig==null&&steps.size>=2)fig=Figures.check(Fig("흐름",steps))
        // 출발점 카드에 그림이 있으면 시작 이야기에 함께 넣는다
        val first=card?.figure?.takeIf{it.isNotEmpty()}?.let(Figures::read)?.takeIf{it.kind!=fig?.kind}
        val parts=RemakeText.titles.indices.mapNotNull{i->
            val text=if(i==1&&card!=null)card.origin+(best[1]?.let{"\n\n"+it}.orEmpty()) else best[i]?:return@mapNotNull null
            MadePart(RemakeText.titles[i],Proof.pretty(text),if(i==3)fig else if(i==1)first else null)
        }.let{p->if(fig!=null&&p.none{it.title==RemakeText.titles[3]})p.mapIndexed{i,x->if(i==p.lastIndex)x.copy(fig=fig) else x} else p}
        val doubt=Proof.wrongSums(best.values.joinToString("\n"))
        val core=if(j.at>=0)j.at else (Regex("\\d+").find(RemakeText.field(notes,"문장"))?.value?.toIntOrNull()?.minus(1)?:0).coerceIn(0,(words.size-1).coerceAtLeast(0))
        finish(j,Made(j.page,j.at,core,if(solving)"solve" else "read",Proof.pretty(topic),Proof.pretty(principle),Proof.pretty(answer),if(solving)proof else "",card?.name.orEmpty(),doubt.map(Proof::pretty),parts,Gemma.now()?.title.orEmpty(),level),began)
    }
    private suspend fun finish(j:MakeJob,m:Made,began:Long){
        val row=m.copy(seconds=((SystemClock.elapsedRealtime()-began)/1000).toInt())
        withContext(Dispatchers.IO){if(home(j.book).exists()){shelf(j.book).mkdirs();val f=store(j.book,row);val t=File(f.path+".tmp");t.writeText(json.toJson(row));t.renameTo(f)}}
        made[j.book]=(made[j.book].orEmpty().filterNot{it.page==row.page&&it.at==row.at}+row).sortedWith(order)
    }
}
