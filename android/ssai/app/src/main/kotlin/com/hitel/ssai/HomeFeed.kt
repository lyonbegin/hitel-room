package com.hitel.ssai

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// 홈에 무엇을 어떤 모양으로 보일지, 누르면 어떤 스킬로 이어질지는 서버의 DB가 정한다. 여기서는 받아서 읽기만 한다.

/** Words in Korean, English and Vietnamese, or the same in all of them. */
internal data class Words(val all:List<String> = emptyList()){
    operator fun get(lang:Int)=all.getOrNull(lang)?:all.firstOrNull().orEmpty()
    val isEmpty get()=all.isEmpty()
}
internal data class HomeUse(val skill:String,val values:Map<String,String>)
/** What a card does: words for the action chat with the skills they need, a photo, or a page. */
internal data class HomeDo(val say:Words=Words(),val use:List<HomeUse> = emptyList(),val photo:Boolean=false,val watch:Boolean=false,val go:String="")
internal data class HomeSkill(val id:String,val category:String,val app:String,val pkg:String,val title:String,val goal:String,val answer:Boolean,val shared:String="none",val edited:Long=0){
    fun job(values:Map<String,String>)=AppJob(app=app,pkg=pkg,goal=goal,values=values,answer=answer)
}
internal data class HomeItem(val label:Words=Words(),val photo:String="",val icon:String="",val back:String="",val tint:String="",val button:Words=Words(),val act:HomeDo=HomeDo())
internal data class HomeTopic(val name:String,val photo:String,val icon:String,val items:List<HomeDo>)
internal data class HomeStory(val topic:Int,val title:String,val button:String,val act:HomeDo)
internal data class HomeSection(val id:String,val kind:String,val title:Words=Words(),val note:String="",val link:String="",val eyebrow:Words=Words(),val photo:String="",val icon:String="",val size:String="",val focus:String="",
    val top:Int=-1,val langs:List<String> = emptyList(),val hours:List<Int> = emptyList(),val topic:String="",val skill:String="",val act:HomeDo=HomeDo(),val items:List<HomeItem> = emptyList(),val asks:List<HomeDo> = emptyList(),
    val words:List<String> = emptyList(),val topics:List<HomeTopic> = emptyList(),val deck:List<HomeStory> = emptyList()){
    fun on(lang:Int,hour:Int)=(langs.isEmpty()||listOf("ko","en","vi")[lang] in langs)&&
        (hours.size!=2||(if(hours[0]<=hours[1])hour>=hours[0]&&hour<hours[1] else hour>=hours[0]||hour<hours[1]))
}
internal data class HomeDoc(val skills:List<HomeSkill> = emptyList(),val sections:List<HomeSection> = emptyList(),val sectors:List<Sector> = emptyList()){
    val topics=sections.firstOrNull{it.topics.isNotEmpty()}?.topics.orEmpty()
    fun skill(id:String)=skills.find{it.id==id&&it.shared!="stopped"}
    fun uses(d:HomeDo)=d.use.mapNotNull{u->skill(u.skill)?.let{it to u.values}}.filter{(s,v)->AppTalk.slots(s.goal).toSet()==v.keys}
    /** Every card of the home, wherever it stands. */
    val acts=sections.flatMap{s->listOf(s.act)+s.items.map{it.act}+s.asks+s.topics.flatMap{it.items}+s.deck.map{it.act}}.filterNot{it.say.isEmpty}
    fun act(said:String)=acts.filter{said in it.say.all}.let{all->all.firstOrNull{it.use.isNotEmpty()}?:all.firstOrNull()}

    companion object{
        /** Unknown kinds and broken cards are left out one by one, so that one slip on the server never empties the home. */
        fun read(raw:String):HomeDoc {
            val o=JsonParser.parseString(raw).asJsonObject
            val apps=o.list("apps").associate{it.text("id") to (it.text("name") to it.text("package").takeIf{p->Regex("[A-Za-z]\\w*(\\.\\w+)+").matches(p)}.orEmpty())}
            val skills=o.list("skills").mapNotNull{s->val app=apps[s.text("app")]
                if(app==null||s.text("id").isBlank()||s.text("goal").isBlank())null else HomeSkill(s.text("id"),s.text("category"),app.first,app.second,s.text("title"),s.text("goal"),s.flag("answer"),s.text("shared").ifBlank{"none"},s.number("edited"))}
            val sections=o.list("sections").mapNotNull{runCatching{section(it)}.onFailure{e->Log.w("HomeFeed","section",e)}.getOrNull()}.filter{it.id.isNotBlank()&&it.kind in kinds}.distinctBy{it.id}
            val sectors=o.get("sectors")?.takeIf{it.isJsonArray}?.asJsonArray?.toList().orEmpty().mapNotNull{runCatching{Sector.read(it.asJsonArray)}.getOrNull()}.filter{it.templates.isNotEmpty()}
            return HomeDoc(skills,sections,sectors)
        }
        val kinds=setOf("topics","shortcuts","recent","shared","photos","compare","heading","hero","rows","people","near","snaps","tiles","watch","mine","directory")
        private fun section(o:JsonObject):HomeSection {
            val rows=o.text("kind") in listOf("rows","watch")
            return HomeSection(o.text("id"),o.text("kind"),o.words("title"),o.text("note"),o.text("link"),o.words("eyebrow"),o.text("photo"),o.text("icon"),o.text("size"),o.text("focus"),
                if(o.has("top"))o.number("top").toInt().coerceIn(0,60) else -1,o.texts("langs"),o.get("hours")?.takeIf{it.isJsonArray}?.asJsonArray?.map{it.asInt}.orEmpty(),o.text("topic"),o.text("skill"),act(o.get("do")),
                if(rows)emptyList() else (o.list("items")+o.list("buttons")).map(::item),if(rows)o.list("items").map(::act) else emptyList(),o.texts("items"),
                o.list("topics").map{t->HomeTopic(t.text("name"),t.text("photo"),t.text("icon"),t.list("items").map(::act).filterNot{it.say.isEmpty})}.filter{it.items.isNotEmpty()},
                o.list("deck").map{d->HomeStory(d.number("topic").toInt(),d.text("title"),d.text("button"),act(d.get("do")))})
        }
        private fun item(o:JsonObject)=HomeItem(o.words("label"),o.text("photo"),o.text("icon"),o.text("back"),o.text("tint"),o.words("button"),act(o.get("do")))
        private fun act(e:JsonElement?):HomeDo {
            val o=e?.takeIf{it.isJsonObject}?.asJsonObject?:return HomeDo()
            return HomeDo(o.words("say"),o.list("use").map{u->HomeUse(u.text("skill"),u.get("values")?.takeIf{it.isJsonObject}?.asJsonObject?.entrySet().orEmpty().filter{it.value.isJsonPrimitive}.associate{it.key to it.value.asString})},o.flag("photo"),o.flag("watch"),o.text("go"))
        }
        private fun JsonObject.text(k:String)=get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
        private fun JsonObject.flag(k:String)=get(k)?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isBoolean}?.asBoolean==true
        private fun JsonObject.number(k:String)=get(k)?.takeIf{it.isJsonPrimitive}?.let{runCatching{it.asLong}.getOrNull()}?:0L
        private fun JsonObject.list(k:String)=get(k)?.takeIf{it.isJsonArray}?.asJsonArray?.filter{it.isJsonObject}?.map{it.asJsonObject}.orEmpty()
        private fun JsonObject.texts(k:String)=get(k)?.takeIf{it.isJsonArray}?.asJsonArray?.filter{it.isJsonPrimitive}?.map{it.asString}.orEmpty()
        private fun JsonObject.words(k:String)=Words(if(get(k)?.isJsonArray==true)texts(k) else listOf(text(k)).filter{it.isNotEmpty()})
    }
}

/** Keeps the home that the server sent last. The copy inside the app is only for a phone that has never reached the server. */
internal object HomeFeed {
    var doc by mutableStateOf(HomeDoc());private set
    private var file:File?=null
    private var asked=0L
    private val one=Mutex()
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-home",Context.MODE_PRIVATE)
    fun start(c:Context) {
        if(file!=null)return
        val f=File(c.filesDir,"home.json");file=f
        doc=runCatching{HomeDoc.read(f.readText()).also{require(it.sections.isNotEmpty())}}.getOrElse{
            prefs(c).edit().remove("tag").apply()
            HomeDoc.read(c.assets.open("home.json").bufferedReader().use{it.readText()})
        }
    }
    /** Back to the home that came with the app, as on a new phone. */
    internal fun reset(c:Context){file?.delete();prefs(c).edit().clear().commit();file=null;asked=0;start(c)}
    /** Asks whether the home has changed. Whatever goes wrong, the one that is there stays. */
    suspend fun refresh(c:Context,now:Boolean=false)=one.withLock{
        val at=System.currentTimeMillis()
        if(!now&&at-asked<60_000)return@withLock
        asked=at
        val next=withContext(Dispatchers.IO){runCatching{
            val h=open("/ssai/home")
            try{
                prefs(c).getString("tag",null)?.let{h.setRequestProperty("If-None-Match",it)}
                if(h.responseCode!=200)return@runCatching null
                val raw=h.inputStream.use{read(it,1_000_000)}.decodeToString()
                val d=HomeDoc.read(raw);require(d.sections.isNotEmpty()){"empty home"}
                val f=file!!;val part=File(f.path+".part");part.writeText(raw);if(!part.renameTo(f))throw IOException("home not kept")
                prefs(c).edit().putString("tag",h.getHeaderField("ETag")).apply()
                d
            }finally{h.disconnect()}
        }.onFailure{Log.i("HomeFeed","home stays as it is: "+it.message)}.getOrNull()}
        if(next!=null)doc=next
        halt()
    }
    /** A skill that the server has stopped stops on this phone too, if it came from there. */
    private fun halt(){doc.skills.filter{it.shared=="stopped"}.forEach{s->SkillBook.skills.filter{SkillBook.note(it.id).origin==Origin.TAKEN&&!SkillBook.note(it.id).off&&AppTalk.squash(it.goal)==AppTalk.squash(s.goal)&&(s.pkg.isEmpty()||it.pkg==s.pkg)}.forEach{SkillBook.use(it.id,false)}}}
    private fun open(path:String)=(URL(LinkCenter.relay+path).openConnection() as HttpURLConnection).apply{connectTimeout=8000;readTimeout=12000}
    private fun read(s:java.io.InputStream,most:Int):ByteArray=s.readNBytes(most+1).also{if(it.size>most)throw IOException("too large")}

    /** The jobs behind the words of a card, or null when the words are for the AI alone. */
    fun jobs(said:String):List<AppJob>? = doc.act(said)?.let{doc.uses(it)}?.map{(s,v)->s.job(v)}?.takeIf{it.isNotEmpty()}
    fun watched(said:String)=doc.act(said)?.watch==true
    /** Where the skill for this job is: on this phone, shared on the server, or nowhere yet. */
    fun mine(s:HomeSkill)=SkillBook.usable.any{AppTalk.squash(it.goal)==AppTalk.squash(s.goal)&&(s.pkg.isEmpty()||it.pkg==s.pkg)&&it.steps.isNotEmpty()}
    fun state(s:HomeSkill)=when{mine(s)->"내 폰에 있음";s.shared=="shared"->"공유됨";else->"처음에 AI가 배움"}
    fun state(d:HomeDo)=doc.uses(d).map{state(it.first)}.let{all->when{all.isEmpty()->"";all.all{it==all[0]}->all[0];all.any{it!="처음에 AI가 배움"}->"일부 공유됨";else->all[0]}}
    /** Fetches a shared skill that this phone does not have. False when there is none or it cannot be read. */
    suspend fun take(s:HomeSkill):Boolean {
        if(s.shared!="shared"||mine(s))return mine(s)
        val k=withContext(Dispatchers.IO){runCatching{
            val h=open("/ssai/skills/"+s.id)
            try{if(h.responseCode!=200)null else SkillFile.read(h.inputStream.use{read(it,200_000)}.decodeToString())}finally{h.disconnect()}
        }.getOrNull()}
        // It has to be the job that the card names, in the app that the card names.
        if(k==null||AppTalk.squash(k.goal)!=AppTalk.squash(s.goal)||s.pkg.isNotEmpty()&&k.pkg!=s.pkg)return false
        SkillBook.keep(k.copy(id=uid(),runs=0,fails=0),Origin.TAKEN);return true
    }
    suspend fun take(jobs:List<AppJob>){jobs.forEach{j->doc.skills.find{it.goal==j.goal&&it.app==j.app&&it.shared!="stopped"}?.let{take(it)}}}
    /** What the AI is told: the jobs the server knows, so that words nobody put on a card reach the same skills. */
    fun known()=doc.skills.filter{it.shared!="stopped"&&!AppManuals.has(it.pkg)}.take(60).let{all->if(all.isEmpty())"" else "\n\n휴대폰의 앱으로 할 수 있는 일입니다. 주인의 부탁이 이 중 하나면 글로만 답하지 말고 그 app, package, goal, answer를 그대로 쓰고 values만 채워 //APP 줄을 붙이세요. 비교하는 일은 같은 분류의 앱을 두 개까지 차례로 쓰세요. 값을 모르면 먼저 한 가지만 물어보세요. 없는 가격이나 결과를 지어내지 마세요.\n"+
        all.joinToString("\n"){com.google.gson.Gson().toJson(mapOf("분류" to it.category,"app" to it.app,"package" to it.pkg,"goal" to it.goal,"values" to AppTalk.slots(it.goal).associateWith{""},"answer" to it.answer))}}

    // ---- Pictures that the server names by address ----
    /** Only encrypted addresses, and never larger than a phone picture needs to be. */
    suspend fun picture(c:Context,url:String):ImageBitmap? = withContext(Dispatchers.IO){runCatching{
        require(url.startsWith("https://"))
        val f=File(File(c.cacheDir,"home-photos").apply{mkdirs()},MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString(""){"%02x".format(it)}.take(32))
        if(!f.exists()){
            val h=(URL(url).openConnection() as HttpURLConnection).apply{connectTimeout=8000;readTimeout=15000}
            try{if(h.responseCode!=200)throw IOException("HTTP "+h.responseCode);val b=h.inputStream.use{read(it,3_000_000)};val part=File(f.path+".part");part.writeBytes(b);part.renameTo(f)}finally{h.disconnect()}
        }
        val o=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeFile(f.path,o)
        var by=1;while(o.outWidth/by>1600||o.outHeight/by>1600)by*=2
        BitmapFactory.decodeFile(f.path,BitmapFactory.Options().apply{inSampleSize=by})?.asImageBitmap().also{if(it==null)f.delete()}
    }.getOrNull()}
}
