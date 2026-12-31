package com.hitel.ssai

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aicallagent.app.CallAccessibilityService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.*

/** Learned skills, each a folder with a SKILL.md as in AI Edge Gallery. How often and how fast they ran is kept beside them. */
object SkillBook {
    var skills by mutableStateOf<List<Skill>>(emptyList());private set
    private data class Use(val runs:Int=0,val fails:Int=0,val learnedMs:Long=0,val lastMs:Long=0,val created:Long=0,val used:Long=0)
    /** Where a skill came from and what it was last seen working with. */
    data class Note(val origin:String=Origin.MINE,val app:String="",val phone:String="",val model:String="",val trouble:String="",val off:Boolean=false)
    var notes by mutableStateOf<Map<String,Note>>(emptyMap());private set
    fun note(id:String)=notes[id]?:Note()
    private lateinit var context:Context
    /** Skills that may be run: two failures in a row, or the owner, put one aside. */
    val usable get()=skills.filter{!stopped(it)}
    fun stopped(s:Skill)=s.fails>=2||note(s.id).off
    /** The app has been updated since the skill last worked. It may still work. */
    fun changed(s:Skill)=note(s.id).app.let{it.isNotEmpty()&&InstalledApps.version(context,s.pkg).let{v->v.isNotEmpty()&&v!=it}}
    internal fun state(s:Skill)=when{stopped(s)->ItemState.OFF;s.steps.isEmpty()->ItemState.DRAFT;s.fails>0||changed(s)->ItemState.CHECK;s.runs==0&&note(s.id).app.isEmpty()->ItemState.TRY;else->ItemState.ON}
    private fun here(s:Skill)=note(s.id).copy(app=InstalledApps.version(context,s.pkg),phone=Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE,model=Ai.name(context,AiUse.APPS),trouble="",off=false)
    private var root:File?=null
    private fun file(s:Skill)=File(File(root,SkillFile.folder(s)),"SKILL.md")
    @Synchronized fun open(c:Context) {
        if(root!=null)return
        context=c.applicationContext
        root=File(c.filesDir,"skills").apply{mkdirs()}
        notes=runCatching{Gson().fromJson<Map<String,Note>>(File(root,"notes.json").readText(),object:TypeToken<Map<String,Note>>(){}.type)}.getOrNull().orEmpty()
        val uses=runCatching{Gson().fromJson<Map<String,Use>>(File(root,"use.json").readText(),object:TypeToken<Map<String,Use>>(){}.type)}.getOrNull().orEmpty()
        skills=root!!.listFiles().orEmpty().filter{it.isDirectory}.mapNotNull{runCatching{SkillFile.read(File(it,"SKILL.md").readText())}.getOrNull()}
            .map{s->uses[s.id]?.let{u->s.copy(runs=u.runs,fails=u.fails,learnedMs=u.learnedMs,lastMs=u.lastMs,created=u.created,used=u.used)}?:s}.sortedByDescending{it.used}
        // Version 0.4.0 kept everything in one file.
        val old=File(c.filesDir,"ssai-skills.json")
        if(old.isFile){
            runCatching{Gson().fromJson<List<Skill>>(old.readText(),object:TypeToken<List<Skill>>(){}.type)}.getOrNull()?.filter{it.steps.isNotEmpty()}?.forEach{save(it)}
            old.delete()
        }
    }
    @Synchronized private fun put(id:String,n:Note?){notes=if(n==null)notes-id else notes+(id to n);runCatching{File(root,"notes.json").writeText(Gson().toJson(notes))}}
    private fun note(){runCatching{File(root,"use.json").writeText(Gson().toJson(skills.associate{it.id to Use(it.runs,it.fails,it.learnedMs,it.lastMs,it.created,it.used)}))}}
    @Synchronized private fun save(s:Skill) {
        val before=find(s.id)
        if(before!=null&&SkillFile.folder(before)!=SkillFile.folder(s))file(before).parentFile?.deleteRecursively()
        runCatching{val f=file(s);f.parentFile?.mkdirs();val part=File(f.path+".part");part.writeText(SkillFile.write(s));part.renameTo(f)}
        skills=(skills.filterNot{it.id==s.id}+s).sortedByDescending{it.used};note()
    }
    fun find(id:String)=skills.find{it.id==id}
    fun of(pkg:String)=usable.filter{it.pkg==pkg&&it.steps.isNotEmpty()}
    /** The skill for a job: the one that was named, or one that says exactly the same. */
    fun match(j:AppJob)=find(j.skill)?.takeIf{!stopped(it)&&it.slots.toSet()==j.values.keys}?:of(j.pkg).find{it.slots.toSet()==j.values.keys&&AppTalk.squash(it.goal)==AppTalk.squash(j.goal)}
    fun learned(s:Skill,ms:Long){put(s.id,here(s));save(s.copy(runs=s.runs+1,fails=0,lastMs=ms,used=System.currentTimeMillis()))}
    /** Keeps a practised skill. One with the same steps or the same job is replaced, not doubled. */
    fun keep(s:Skill,origin:String=Origin.MINE):Skill {
        val same=skills.find{it.pkg==s.pkg&&(it.steps==s.steps||AppTalk.squash(it.goal)==AppTalk.squash(s.goal))}
        val next=if(same==null)s else s.copy(id=same.id,runs=same.runs,used=same.used,created=same.created,lastMs=same.lastMs,version=same.version+1,phrases=(same.phrases.filter{p->AppTalk.slots(p).toSet()==s.slots.toSet()}+s.phrases).distinct().takeLast(12))
        save(next);put(next.id,if(origin==Origin.TAKEN)Note(origin) else here(next));return next
    }
    /** After two failures in a row the skill is put aside, so the next run works the job out again. It is not deleted. */
    fun failed(id:String,why:String=""){find(id)?.let{put(id,note(id).copy(trouble=why.take(300)));save(it.copy(fails=it.fails+1))}}
    fun use(id:String,on:Boolean){find(id)?.let{put(id,note(id).copy(off=!on));if(on&&it.fails>0)save(it.copy(fails=1))}}
    @Synchronized fun forget(id:String){find(id)?.let{file(it).parentFile?.deleteRecursively()};skills=skills.filterNot{it.id==id};put(id,null);note()}
    fun text(s:Skill)=SkillFile.write(s)
}

object AppPrefs {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-apps",Context.MODE_PRIVATE)
    /** Off until the owner has read what it does and turned it on. */
    fun enabled(c:Context)=prefs(c).getBoolean("on",false)
    fun setEnabled(c:Context,on:Boolean)=prefs(c).edit().putBoolean("on",on).apply()
}

/** Finds an app by the name people use for it. */
internal object InstalledApps {
    private val names=listOf(listOf("유튜브","youtube","유튭"),listOf("유튜브뮤직","youtubemusic"),listOf("카카오톡","카톡","kakaotalk"),listOf("인스타그램","인스타","instagram"),listOf("크롬","chrome"),
        listOf("네이버지도","navermap"),listOf("네이버","naver"),listOf("구글지도","지도","maps","googlemaps","구글맵"),listOf("플레이스토어","play스토어","playstore","googleplay스토어"),listOf("지메일","gmail"),
        listOf("넷플릭스","netflix"),listOf("페이스북","facebook"),listOf("메시지","문자","messages"),listOf("설정","settings"),listOf("시계","알람","clock"),listOf("캘린더","달력","calendar"),listOf("갤러리","gallery"),
        listOf("사진","googlephotos","photos"),listOf("삼성노트","samsungnotes"),listOf("계산기","calculator"),listOf("날씨","weather"),listOf("텔레그램","telegram"),listOf("카카오t","카카오티","카카오택시","kakaot"),listOf("카카오맵","kakaomap","다음지도"),listOf("티맵","tmap"),listOf("배달의민족","배민"),listOf("쿠팡","coupang"),listOf("트립닷컴","tripcom","trip"),listOf("우버","uber","우버택시"),listOf("와우패스","wowpass"),listOf("똑닥","ddocdoc"),listOf("알바천국"),listOf("토스","toss"),listOf("다방","dabang"),listOf("정부24","정부이십사","gov24"),listOf("당근","당근마켓","karrot"),listOf("g마켓","지마켓","gmarket"),listOf("ssg닷컴","ssg","쓱닷컴"),listOf("캐치테이블","catchtable"),listOf("요기요","yogiyo"),listOf("알바몬","albamon"),listOf("틱톡","tiktok"),listOf("스포티파이","spotify"))
    private val packages=mapOf("유튜브" to "com.google.android.youtube","카카오톡" to "com.kakao.talk","인스타그램" to "com.instagram.android","크롬" to "com.android.chrome","네이버지도" to "com.nhn.android.nmap","네이버" to "com.nhn.android.search",
        "구글지도" to "com.google.android.apps.maps","플레이스토어" to "com.android.vending","지메일" to "com.google.android.gm","설정" to "com.android.settings","유튜브뮤직" to "com.google.android.apps.youtube.music","카카오t" to "com.kakao.taxi","카카오맵" to "net.daum.android.map","티맵" to "com.skt.tmap.ku","배달의민족" to "com.sampleapp","쿠팡" to "com.coupang.mobile","넷플릭스" to "com.netflix.mediaclient","트립닷컴" to "ctrip.english","우버" to "com.ubercab","와우패스" to "com.wow.wowpass","똑닥" to "com.bbros.sayup","알바천국" to "kr.co.alba.webappalba.m","토스" to "viva.republica.toss","다방" to "kr.co.station3.dabang","정부24" to "kr.go.minwon.m","당근" to "com.towneers.www","캐치테이블" to "co.kr.catchtable.android.catchtable_app","알바몬" to "com.albamon.app")
    private var cache:List<Pair<String,String>> = emptyList();private var at=0L
    @Synchronized private fun all(c:Context):List<Pair<String,String>> {
        if(cache.isEmpty()||SystemClock.elapsedRealtime()-at>60_000){
            val pm=c.packageManager
            cache=pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).filter{it.activityInfo.packageName!=c.packageName}
                .map{AppTalk.squash(it.loadLabel(pm).toString()) to it.activityInfo.packageName}.distinct()
            at=SystemClock.elapsedRealtime()
        }
        return cache
    }
    data class Entry(val pkg:String,val label:String)
    /** Every app on the home screen, for choosing one to learn. */
    fun list(c:Context):List<Entry> {
        val pm=c.packageManager
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0).map{Entry(it.activityInfo.packageName,it.loadLabel(pm).toString())}
            .filter{it.pkg!=c.packageName}.distinctBy{it.pkg}.sortedWith(compareBy(java.text.Collator.getInstance(java.util.Locale.KOREAN)){it.label})
    }
    fun version(c:Context,pkg:String)=runCatching{c.packageManager.getPackageInfo(pkg,0).versionName.orEmpty()}.getOrDefault("")
    fun label(c:Context,pkg:String)=runCatching{c.packageManager.let{it.getApplicationLabel(it.getApplicationInfo(pkg,0)).toString()}}.getOrDefault(pkg)
    fun has(c:Context,pkg:String)=pkg.isNotBlank()&&c.packageManager.getLaunchIntentForPackage(pkg)!=null
    @Synchronized fun forget(){at=0;cache=emptyList()}
    /** The package most people mean by a name, whether or not it is installed. */
    fun usual(name:String)=AppTalk.squash(name).removeSuffix("앱").let{q->packages[names.find{q in it}?.first()?:q]}.orEmpty()
    /** [name] may be a package. A wrong app is worse than none, so a loose match is only used for names nobody gave a package for. */
    fun find(c:Context,name:String,pkg:String=""):String? {
        if(has(c,pkg))return pkg
        if(name.contains('.')&&has(c,name))return name
        val apps=all(c);val q=AppTalk.squash(name).removeSuffix("앱")
        if(q.isEmpty())return null
        val group=names.find{q in it}?:listOf(q)
        usual(name).takeIf{has(c,it)}?.let{return it}
        apps.firstOrNull{it.first in group}?.let{return it.second}
        if(pkg.isNotBlank()||usual(name).isNotBlank())return null
        return apps.filter{a->a.first.length>1&&group.any{it.length>1&&(a.first.startsWith(it)||it.startsWith(a.first))}}.minByOrNull{it.first.length}?.second
    }
    private val doing=Regex("열어|켜|실행|틀어|재생|검색|찾아|보내|들어가|눌러|봐 ?줘|해 ?줘|바꿔|맞춰|추가")
    /** Whether a sentence plainly asks for something in an app that is on this phone. */
    fun asked(c:Context,said:String):Boolean {
        // A taxi is called for real or not at all; the made-up comparison has no place here.
        if(Regex("택시|카카오\\s*[티tT](\\W|$)|대리운전").containsMatchIn(said))return true
        if(!doing.containsMatchIn(said))return false
        val q=AppTalk.squash(said)
        val words=names.flatten().filter{it.length>1}+all(c).map{it.first}.filter{it.length>2}
        return words.any{w->Regex(Regex.escape(w)+"(앱)?(에서|에|으로|로|을|를|열|켜|실행)").containsMatchIn(q)}&&words.any{q.contains(it)&&find(c,it)!=null}
    }
}

/** A small bar over the other app: what is going on, a stop button, and questions. Needs no extra permission. */
@SuppressLint("SetTextI18n") internal class JobBar {
    private val main=Handler(Looper.getMainLooper())
    private var box:LinearLayout?=null;private var text:TextView?=null;private var left:TextView?=null;private var right:TextView?=null;private var owner:AccessibilityService?=null
    private val hide=Runnable{close()}
    private fun build(s:AccessibilityService):Boolean {
        if(box!=null&&owner===s)return true
        close()
        val d=s.resources.displayMetrics.density
        fun dp(v:Int)=(v*d).toInt()
        fun button()=TextView(s).apply{setTextColor(Color.WHITE);textSize=14f;setPadding(dp(14),dp(11),dp(14),dp(11));setTypeface(typeface,android.graphics.Typeface.BOLD)}
        val t=TextView(s).apply{setTextColor(Color.WHITE);textSize=14f;maxLines=7}
        val a=button();val b=button()
        val keys=LinearLayout(s).apply{gravity=Gravity.END;addView(a);addView(b)}
        val view=LinearLayout(s).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(8),dp(2));addView(t);addView(keys)
            background=GradientDrawable().apply{setColor(0xF2131B2D.toInt());cornerRadius=20*d}}
        val p=WindowManager.LayoutParams(minOf(s.resources.displayMetrics.widthPixels-dp(24),dp(440)),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT)
            .apply{gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL;y=dp(64);title="SSAI"}
        return runCatching{s.getSystemService(WindowManager::class.java).addView(view,p)}.isSuccess.also{if(it){box=view;text=t;left=a;right=b;owner=s}}
    }
    fun show(s:AccessibilityService,words:String,first:Pair<String,()->Unit>?,second:Pair<String,()->Unit>?,forMs:Long=0)=main.post{
        main.removeCallbacks(hide)
        if(!build(s))return@post
        text?.text=words
        for((view,key) in listOf(left to first,right to second)){
            view?.visibility=if(key==null)android.view.View.GONE else android.view.View.VISIBLE
            view?.text=key?.first.orEmpty();view?.setOnClickListener{key?.second?.invoke()}
        }
        if(forMs>0)main.postDelayed(hide,forMs)
    }
    /** Steps out of the way of a touch that has to land on the app underneath. */
    fun seeThrough(on:Boolean)=main.post{
        val v=box?:return@post;val p=v.layoutParams as WindowManager.LayoutParams
        p.flags=if(on)p.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        runCatching{owner?.getSystemService(WindowManager::class.java)?.updateViewLayout(v,p)}
    }
    fun close(){
        main.removeCallbacks(hide)
        val v=box?:return;val s=owner
        box=null;owner=null
        main.post{runCatching{s?.getSystemService(WindowManager::class.java)?.removeView(v)}}
    }
}

/** Reads and touches the other app through the accessibility service. */
internal class PhoneHands(private val ctx:Context,private val bar:JobBar,private val stopped:()->Boolean,private val report:(String,Boolean)->Unit):Hands {
    private var held:List<AccessibilityNodeInfo> = emptyList()
    private val service get()=CallAccessibilityService.live()
    private fun root():AccessibilityNodeInfo? {
        val s=service?:return null
        if(Build.VERSION.SDK_INT>=33)s.clearCache()
        fun other(n:AccessibilityNodeInfo?)=n!=null&&n.packageName!=null&&n.packageName.toString() !in listOf(ctx.packageName,"com.android.systemui")
        s.rootInActiveWindow?.let{if(other(it))return it}
        return s.windows.filter{it.type==AccessibilityWindowInfo.TYPE_APPLICATION&&(it.isActive||it.isFocused)}.firstNotNullOfOrNull{w->w.root?.takeIf{other(it)}}
    }
    override suspend fun screen():Screen=withContext(Dispatchers.Default){read()}
    private fun read():Screen {
        val top=root()?:return Screen(if(service?.rootInActiveWindow?.packageName?.toString()==ctx.packageName)StartTalk.OWN else ctx.packageName,emptyList()).also{held=emptyList()}
        val nodes=ArrayList<UiNode>();val infos=ArrayList<AccessibilityNodeInfo>()
        // Some apps leave the text empty and put the words into the description.
        fun said(v:AccessibilityNodeInfo)=(v.text?.takeIf{it.isNotBlank()}?:v.contentDescription)?.toString()?.trim().orEmpty()
        fun words(v:AccessibilityNodeInfo,limit:Int):String {
            val own=said(v)
            if(own.isNotEmpty())return own
            val out=StringBuilder()
            for(i in 0 until minOf(v.childCount,30)){
                val c=v.getChild(i)?:continue
                if(!c.isVisibleToUser||c.isPassword)continue
                if(limit<=0||c.isClickable&&c.isEnabled)continue
                words(c,limit-1).takeIf{it.isNotEmpty()}?.let{if(out.isNotEmpty())out.append('\n');out.append(it)}
                if(out.length>120)break
            }
            return out.toString().take(140)
        }
        fun walk(v:AccessibilityNodeInfo,depth:Int,anchor:String,index:Int,covered:String,level:Int) {
            if(nodes.size>=700||level>60)return
            val seen=v.isVisibleToUser
            val id=v.viewIdResourceName.orEmpty()
            // A name floating over a box is made of the same stuff as the box in some apps (Trip.com); nothing goes into it.
            val box=v.isEditable&&v.className?.toString().orEmpty().substringAfterLast('.')!="TextView"
            var next=covered;var deeper=depth
            if(seen){
                val cls="."+v.className?.toString().orEmpty().substringAfterLast('.')
                val tap=(v.isClickable||v.isCheckable)&&v.isEnabled
                val own=if(v.isPassword||box&&v.isShowingHintText)"" else said(v)
                val label=when{v.isPassword->"";box->own.ifEmpty{v.hintText?.toString().orEmpty()};own.isNotEmpty()->own;tap->words(v,4);else->""}
                val useful=label.isNotEmpty()||tap||box||v.isScrollable||v.isLongClickable||id.isNotEmpty()
                if(useful){
                    nodes.add(UiNode(nodes.size+1,label.take(1200),id,cls,anchor,index,tap||v.isLongClickable&&v.isEnabled,box,v.isScrollable,if(v.isCheckable)v.isChecked else null,v.isPassword,v.isFocused,depth,
                        own=tap||box||label.isEmpty()||!covered.contains(label),
                        filled=box&&!v.isShowingHintText&&!v.text.isNullOrEmpty(),hint=if(box)v.hintText?.toString().orEmpty().take(120) else ""))
                    infos.add(v)
                    deeper=depth+1
                }
                if(tap&&own.isEmpty()&&label.isNotEmpty())next=label
            }
            val inside=if(id.isNotEmpty())id else anchor
            for(i in 0 until v.childCount)v.getChild(i)?.let{walk(it,deeper,inside,i,next,level+1)}
        }
        walk(top,0,"",0,"",0)
        // A small menu that has come up over the page is a window of its own (Naver's sign-up menu).
        runCatching{top.window?.layer?.let{z->service?.windows.orEmpty().filter{it.type==AccessibilityWindowInfo.TYPE_APPLICATION&&it.layer>z}.sortedBy{it.layer}.mapNotNull{it.root}.filter{it.packageName==top.packageName&&it.windowId!=top.windowId}.forEach{walk(it,0,"",0,"",0)}}}
        held=infos
        return Screen(top.packageName?.toString().orEmpty(),nodes)
    }
    private fun info(n:UiNode)=held.getOrNull(n.n-1)
    /** Where something is on the screen now. */
    fun bounds(n:UiNode):Rect? = info(n)?.let{v->v.refresh();Rect().also(v::getBoundsInScreen).takeIf{!it.isEmpty}}
    /** How far down the screen the keyboard begins, or 0 when it is closed. */
    fun keyboard():Int = service?.windows?.firstOrNull{it.type==AccessibilityWindowInfo.TYPE_INPUT_METHOD}?.let{w->Rect().also(w::getBoundsInScreen).takeIf{it.height()>200}?.top}?:0
    /** Brings an app back as it was left. */
    fun resume(pkg:String):Boolean {
        val intent=ctx.packageManager.getLaunchIntentForPackage(pkg)?:return false
        return runCatching{service!!.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))}.isSuccess
    }
    override suspend fun open(app:String):String? {
        val pkg=InstalledApps.find(ctx,app)?:return null
        val from=service?:return null
        val intent=ctx.packageManager.getLaunchIntentForPackage(pkg)?:return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if(runCatching{from.startActivity(intent)}.isFailure)return null
        return pkg.takeIf{arrives(it)}
    }
    override suspend fun link(url:String,app:String):Boolean {
        val pkg=InstalledApps.find(ctx,app)?:return false
        val from=service?:return false
        // Only the app that was asked for may open the address.
        val intent=Intent(Intent.ACTION_VIEW,Uri.parse(url)).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching{from.startActivity(intent)}.isSuccess&&arrives(pkg)
    }
    override suspend fun search(text:String,app:String):Boolean {
        val pkg=InstalledApps.find(ctx,app)?:return false
        val from=service?:return false
        val intent=AppReader.searchIntent(ctx,pkg,text)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)?:return false
        return runCatching{from.startActivity(intent)}.isSuccess&&arrives(pkg)
    }
    override suspend fun shortcut(id:String,app:String):Boolean {
        val pkg=InstalledApps.find(ctx,app)?:return false
        val from=service?:return false
        val intent=AppReader.shortcut(ctx,pkg,id)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)?:return false
        return runCatching{from.startActivity(intent)}.isSuccess&&arrives(pkg)
    }
    override suspend fun share(text:String,part:String,app:String):Boolean {
        val pkg=InstalledApps.find(ctx,app)?:return false
        val from=service?:return false
        val intent=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text).setClassName(pkg,part).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if(runCatching{from.startActivity(intent)}.isFailure)return false
        // The app takes the words and closes again; there is no screen to wait for.
        delay(1500);return true
    }
    /** "App isn't responding" of some other app lies over everything. Choosing to wait closes it and harms nothing. */
    private fun waitForSlowApp(){service?.windows?.forEach{w->w.root?.takeIf{it.packageName=="android"}?.findAccessibilityNodeInfosByViewId("android:id/aerr_wait")?.firstOrNull()?.performAction(AccessibilityNodeInfo.ACTION_CLICK)}}
    private suspend fun arrives(pkg:String):Boolean {
        val until=now()+8000
        while(now()<until){if(root()?.packageName?.toString()==pkg)return true;waitForSlowApp();delay(100)}
        return false
    }
    override suspend fun tap(node:UiNode,long:Boolean):Boolean {
        val v=info(node)?:return false
        val action=if(long)AccessibilityNodeInfo.ACTION_LONG_CLICK else AccessibilityNodeInfo.ACTION_CLICK
        var t:AccessibilityNodeInfo?=v;var up=0
        while(t!=null&&up++<5){
            if((if(long)t.isLongClickable else t.isClickable)&&t.performAction(action))return true
            t=t.parent
        }
        val r=Rect().also(v::getBoundsInScreen)
        if(r.isEmpty)return false
        return touch(Path().apply{moveTo(r.exactCenterX(),r.exactCenterY())},if(long)700 else 80)
    }
    /** The button lying over the middle of a line, as at the bottom of a list of terms. */
    fun cover(node:UiNode,nodes:List<UiNode>):Rect? {
        val r=bounds(node)?:return null;val x=r.centerX();val y=r.centerY()
        // What lies in the page under a small menu does not cover the menu.
        val w=info(node)?.windowId
        return nodes.filter{it.n!=node.n&&it.tap&&it.label!=node.label&&info(it)?.windowId==w}.mapNotNull(::bounds).filter{it.height()<r.height()*4&&x in it.left..it.right&&y in it.top-60..it.bottom&&it.top>r.top&&it.top<r.bottom-2}.minByOrNull{it.top}
    }
    /** Touches a button that has a picture but no name: its place, in dp from the right (below zero: from the left) and from the top of the app. */
    suspend fun spot(right:Int,top:Int):Boolean {
        val m=ctx.resources.displayMetrics;val bar=service?.windows?.firstOrNull{it.type==AccessibilityWindowInfo.TYPE_SYSTEM&&Rect().also(it::getBoundsInScreen).let{r->r.top==0&&r.height()<m.density*60}}?.let{Rect().also(it::getBoundsInScreen).height()}?:(m.density*32).toInt()
        return touch(Path().apply{moveTo(if(right>=0)m.widthPixels-right*m.density else -right*m.density,bar+top*m.density)},80)
    }
    suspend fun bottom():Boolean {
        val r=screen().nodes.filter{it.cls==".WebView"}.mapNotNull(::bounds).maxByOrNull{it.height()}?:return false
        val m=ctx.resources.displayMetrics;val nav=root()?.let{t->fun find(v:AccessibilityNodeInfo,l:Int):Int?{if(v.viewIdResourceName.orEmpty().endsWith("navigationBarBackground"))return Rect().also(v::getBoundsInScreen).top;if(l>6)return null;for(i in 0 until v.childCount)v.getChild(i)?.let{find(it,l+1)}?.let{return it};return null};find(t,0)}
        return point(r.exactCenterX(),minOf(r.bottom,nav?:r.bottom,m.heightPixels)-28*m.density)
    }
    suspend fun point(x:Float,y:Float)=touch(Path().apply{moveTo(x,y)},80)
    /** Moves the page up a little, with the finger starting at the height given. */
    suspend fun nudge(from:Float):Boolean {
        val m=ctx.resources.displayMetrics;val x=m.widthPixels/2f;val y=from.coerceIn(m.heightPixels*.45f,m.heightPixels*.8f)
        return touch(Path().apply{moveTo(x,y);lineTo(x,y-m.heightPixels*.2f)},500)
    }
    suspend fun touch(node:UiNode):Boolean {
        val r=bounds(node)?:return false
        return touch(Path().apply{moveTo(r.exactCenterX(),r.exactCenterY())},80)
    }
    private suspend fun touch(path:Path,ms:Long):Boolean {
        val s=service?:return false
        bar.seeThrough(true);delay(60)
        try{return withTimeoutOrNull(5000){suspendCancellableCoroutine{k->
            val sent=s.dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,ms)).build(),object:AccessibilityService.GestureResultCallback(){
                override fun onCompleted(g:GestureDescription?){if(k.isActive)k.resume(true)}
                override fun onCancelled(g:GestureDescription?){if(k.isActive)k.resume(false)}
            },null)
            if(!sent&&k.isActive)k.resume(false)
        }}==true}finally{bar.seeThrough(false)}
    }
    override suspend fun type(node:UiNode,text:String):Boolean {
        val v=info(node)?:return false
        if(v.isPassword)return false
        if(!v.isFocused&&!v.performAction(AccessibilityNodeInfo.ACTION_FOCUS))v.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        return v.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply{putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text)})
    }
    /** A web view describes its page only once it is asked in earnest: it is given the focus, and moved a finger's breadth and back. */
    suspend fun wake():Boolean {
        fun web(v:AccessibilityNodeInfo,level:Int):AccessibilityNodeInfo? {
            if(v.className?.toString().orEmpty().endsWith("WebView"))return v
            if(level>30)return null
            for(i in 0 until v.childCount)v.getChild(i)?.let{web(it,level+1)}?.let{return it}
            return null
        }
        val w=root()?.let{web(it,0)}?:return false
        w.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS);delay(200);w.performAction(AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
        val r=Rect().also(w::getBoundsInScreen);val x=r.exactCenterX();val y=r.exactCenterY()
        touch(Path().apply{moveTo(x,y);lineTo(x,y-90)},300);delay(250);touch(Path().apply{moveTo(x,y-90);lineTo(x,y)},300)
        return true
    }
    fun installed(pkg:String)=ctx.packageManager.getLaunchIntentForPackage(pkg)!=null
    /** For the boxes of a sign-up. Unlike [type] this also works where what is typed is hidden. */
    suspend fun put(node:UiNode,text:String):Boolean {
        val v=info(node)?:return false
        if(!v.isFocused&&!v.performAction(AccessibilityNodeInfo.ACTION_FOCUS))v.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        delay(120)
        return v.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,Bundle().apply{putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text)})
    }
    /** Types key by key, the way a keyboard does. Some pages only listen to that and take a box for empty although it is full. */
    suspend fun retype(node:UiNode,text:String):Boolean {
        val v=info(node)?:return false
        fun there()=v.refresh()&&v.text?.toString()?.trim()==text
        if(Build.VERSION.SDK_INT>=33){
            v.performAction(AccessibilityNodeInfo.ACTION_FOCUS);v.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            var c:android.accessibilityservice.InputMethod.AccessibilityInputConnection?=null
            for(i in 0..14){c=service?.inputMethod?.currentInputConnection;if(c!=null&&v.refresh()&&v.isFocused)break;delay(100)}
            if(c!=null){
                delay(150);val was=v.text?.length?:0
                c.setSelection(was,was);c.deleteSurroundingText(was+4,0);delay(200)
                val map=android.view.KeyCharacterMap.load(android.view.KeyCharacterMap.VIRTUAL_KEYBOARD)
                for(k in text){val e=map.getEvents(charArrayOf(k));if(e!=null)e.forEach{c.sendKeyEvent(it)} else c.commitText(k.toString(),1,null);delay(45)}
                delay(250)
                if(there()){v.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS);delay(200);return true}
            }
        }
        // Without that: once with the last letter missing, so that the page hears of the change with the rest already there.
        put(node,text.dropLast(1));delay(250)
        return put(node,text).also{delay(150);v.performAction(AccessibilityNodeInfo.ACTION_CLEAR_FOCUS)}
    }
    /** The lines of writing on the screen with their places, read from a picture that never leaves the phone and is not kept. */
    suspend fun picture():List<Pair<String,Rect>> {
        val s=service?:return emptyList()
        val shot=withTimeoutOrNull(3000){suspendCancellableCoroutine<android.graphics.Bitmap?>{k->
            s.takeScreenshot(android.view.Display.DEFAULT_DISPLAY,ctx.mainExecutor,object:AccessibilityService.TakeScreenshotCallback{
                override fun onSuccess(r:AccessibilityService.ScreenshotResult){
                    val b=runCatching{r.hardwareBuffer.use{h->android.graphics.Bitmap.wrapHardwareBuffer(h,r.colorSpace)?.copy(android.graphics.Bitmap.Config.ARGB_8888,false)}}.getOrNull()
                    if(k.isActive)k.resume(b)
                }
                override fun onFailure(code:Int){if(k.isActive)k.resume(null)}
            })
        }}?:return emptyList()
        val reader=com.google.mlkit.vision.text.TextRecognition.getClient(com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions.Builder().build())
        try{return withTimeoutOrNull(6000){suspendCancellableCoroutine{k->
            reader.process(com.google.mlkit.vision.common.InputImage.fromBitmap(shot,0))
                .addOnSuccessListener{t->if(k.isActive)k.resume(t.textBlocks.flatMap{it.lines}.mapNotNull{l->l.boundingBox?.let{l.text to it}})}
                .addOnFailureListener{if(k.isActive)k.resume(emptyList())}
        }}.orEmpty()}finally{reader.close();shot.recycle()}
    }
    override suspend fun enter():Boolean {
        if(Build.VERSION.SDK_INT<30)return false
        val v=root()?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?:return false
        return v.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
    }
    override suspend fun scroll(node:UiNode?,direction:String):Boolean {
        val up=direction=="up"
        node?.let(::info)?.let{if(it.performAction(if(up)AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD else AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))return true}
        val m=ctx.resources.displayMetrics;val x=m.widthPixels/2f
        return touch(Path().apply{moveTo(x,m.heightPixels*(if(up).35f else .65f));lineTo(x,m.heightPixels*(if(up).65f else .35f))},350)
    }
    override suspend fun back(){service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)}
    override suspend fun home(){service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)}
    override suspend fun confirm(question:String):Boolean {
        val s=service?:return false
        return withTimeoutOrNull(180_000){suspendCancellableCoroutine{k->
            bar.show(s,question,"누르지 않기" to {if(k.isActive)k.resume(false)},"누르기" to {if(k.isActive)k.resume(true)})
        }}==true
    }
    override fun blocked():String {
        val s=service
        return when{
            stopped()->"멈췄어요."
            s==null->"접근성에서 SSAI가 꺼져 멈췄어요."
            CallAccessibilityService.phoneBusy()||CallCenter.live!=null->"전화 때문에 멈췄어요. 통화가 끝나면 다시 시켜 주세요."
            !ctx.getSystemService(PowerManager::class.java).isInteractive||ctx.getSystemService(KeyguardManager::class.java).isKeyguardLocked->"휴대폰 화면이 꺼져 멈췄어요."
            else->""
        }
    }
    override fun progress(text:String,replay:Boolean)=report(text,replay)
    override suspend fun pause(ms:Long)=delay(ms)
    override fun now()=SystemClock.elapsedRealtime()
}

/** Which skills a request led to when it last worked. Names and words are not kept, only the shape of the request. */
private object Written {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-commands",Context.MODE_PRIVATE)
    private fun table(c:Context,a:PhoneAsk)=InstalledApps.find(c,a.app)?.let{AppManuals.of(it)}
    fun find(c:Context,a:PhoneAsk):List<Int>? = table(c,a)?.let{prefs(c).getString(ManualPlan.shape(it,a),null)}?.split(',')?.mapNotNull{it.toIntOrNull()}?.ifEmpty{null}
    fun keep(c:Context,m:Manual,a:PhoneAsk,skills:List<Int>){val p=prefs(c);p.edit().apply{if(p.all.size>200)clear()}.putString(ManualPlan.shape(m,a),skills.joinToString(",")).apply()}
    fun drop(c:Context,m:Manual,a:PhoneAsk)=prefs(c).edit().remove(ManualPlan.shape(m,a)).apply()
}

/** What learning an app is doing right now, for the screen. */
data class Learning(val pkg:String,val app:String,val stage:String,val detail:String="",val running:Boolean=true,val map:AppMap?=null,val kept:List<Skill> = emptyList(),val tried:Int=0,val named:Boolean=true)

/** One place that starts, shows and ends work in other apps. One job at a time. */
object AppCenter {
    data class Live(val chatId:String,val app:String,val step:String,val replay:Boolean)
    var live by mutableStateOf<Live?>(null);private set
    var learning by mutableStateOf<Learning?>(null);private set
    private lateinit var app:Context
    private var started=false
    private val store get()=SsaiStore.get(app)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val bar=JobBar()
    private var work:Job?=null
    @Volatile private var halt=false
    /** Tests put a scripted model here. */
    internal var brain:((Context)->Brain)={c->object:Brain{
        override suspend fun think(system:String,user:String)=Ai.think(c,AiUse.APPS,system,user)
        override suspend fun act(system:String,user:String,opened:Boolean)=Ai.think(c,AiUse.APPS,AppRunner.toolRules(opened),user,AppAction.offer(opened))
    }}

    fun start(context:Context) {
        if(started)return
        started=true;app=context.applicationContext
        SkillBook.open(app);AppWords.open(app)
        Learned.open(File(app.filesDir,"manuals"))
        AppManuals.load(runCatching{app.assets.list("manuals").orEmpty().filter{it.endsWith(".json")}.map{n->app.assets.open("manuals/$n").bufferedReader().use{it.readText()}}}.getOrDefault(emptyList()))
        StartTables.load(runCatching{app.assets.list("start").orEmpty().filter{it.endsWith(".json")}.map{n->app.assets.open("start/$n").bufferedReader().use{it.readText()}}}.getOrDefault(emptyList()))
        store.state.chats.filter{it.job?.status?.active==true}.forEach{c->store.update{it.putChat(c.copy(job=c.job!!.copy(status=JobStatus.STOPPED)))}}
    }
    data class Need(val key:String,val title:String,val detail:String,val ok:Boolean)
    fun needs(c:Context)=listOf(
        Need("on","앱 조작 켜기","시킨 일을 하거나 학습하는 동안에만 다른 앱의 화면을 읽고 누릅니다.",AppPrefs.enabled(c)),
        Need("access","접근성에서 SSAI 켜기",if(Build.VERSION.SDK_INT<31)"Android 12 이상이 필요합니다." else "전화 응대와 같은 항목입니다. 이미 켰다면 그대로 쓰면 됩니다.",CallAccessibilityService.isServiceConnected()),
        Need("model","폰 안의 모델 준비",Ai.name(c,AiUse.APPS)+" · 새 일을 배울 때 필요합니다. 배운 스킬은 모델 없이 실행됩니다.",Ai.ready(c,AiUse.APPS)))
    fun ready(c:Context)=needs(c).all{it.ok||it.key=="model"}

    /** A skill that this sentence asks for word by word. No AI is involved. Null sends the sentence on as usual. */
    fun recall(said:String):AppJob? = if(!started||!ready(app)||live!=null)null else AppTalk.recall(said,SkillBook.usable.filter{it.steps.isNotEmpty()&&!AppManuals.has(it.pkg)&&InstalledApps.has(app,it.pkg.ifBlank{InstalledApps.find(app,it.app).orEmpty()})})
    fun asked(said:String)=started&&InstalledApps.asked(app,said)
    /** Puts jobs into the chat, ready to be started one after another. */
    fun offer(c:Chat,said:String,jobs:List<AppJob>)=if(jobs.isEmpty())c else jobs.map{it.copy(said=if(jobs.size==1)said else "",status=JobStatus.WAITING)}.let{c.copy(job=it[0],jobs=it.drop(1))}
    fun offer(c:Chat,said:String,j:AppJob)=offer(c,said,listOf(j))
    private fun change(chatId:String,edit:(AppJob)->AppJob){store.update{s->val c=s.chats.find{it.id==chatId};val j=c?.job;if(j==null)s else s.putChat(c.copy(job=edit(j)))}}
    private fun say(chatId:String,text:String){store.update{s->s.chats.find{it.id==chatId}?.let{c->s.putChat(c.copy(turns=c.turns+Turn("assistant",text),updated=System.currentTimeMillis()))}?:s}}
    private fun hands(onStep:(String,Boolean)->Unit):PhoneHands {
        halt=false
        CallAccessibilityService.workInApps(true)
        return PhoneHands(app,bar,{halt}){text,replay->scope.launch{
            val l=live?:return@launch
            live=l.copy(step=text,replay=replay);onStep(text,replay)
            CallAccessibilityService.live()?.let{s->bar.show(s,(if(l.chatId.isEmpty())l.app+" 학습 중 · " else if(AppManuals.has(InstalledApps.find(app,l.app).orEmpty()))"스킬표로 하는 중 · " else if(replay)"스킬로 하는 중 · " else "Gemma가 하는 중 · ")+text,null,"멈추기" to ::stop)}
        }}
    }
    private fun runner(hands:Hands,practice:Boolean=false,guide:String="",log:RunLog?=null):AppRunner {
        val room=Ai.window(app,AiUse.APPS)
        return AppRunner(hands,brain(app),(room/7).coerceIn(900,3000),1_200_000,practice,guide.take(room/20),log)
    }

    fun begin(chatId:String) {
        if(!started)return
        val asked=store.state.chats.find{it.id==chatId}?.job?:return
        if(live!=null){change(chatId){it.copy(status=JobStatus.STOPPED)};say(chatId,"지금 "+live!!.app+"에서 다른 일을 하고 있어요. 끝나면 다시 말씀해 주세요.");return}
        val pkg=InstalledApps.find(app,asked.app,asked.pkg)
        if(pkg==null){change(chatId){it.copy(status=JobStatus.INSTALL,pkg=InstalledApps.usual(it.app).ifBlank{it.pkg})};return}
        val job=asked.copy(pkg=pkg,status=JobStatus.RUNNING)
        // An app with a skill table: the model on the phone writes the commands from it.
        val manual=AppManuals.of(pkg)
        if(manual!=null){single(chatId,job,manual);return}
        val skill=SkillBook.match(job)
        val known=skill?.steps?.isNotEmpty()==true&&!job.answer
        if(!ready(app)||!known&&!Ai.ready(app,AiUse.APPS)&&!scripted){change(chatId){it.copy(status=JobStatus.SETUP,pkg=pkg)};return}
        live=Live(chatId,job.app,"시작하는 중",known)
        change(chatId){job}
        val hands=hands{_,_->}
        work=scope.launch{
            var used=skill
            val r=try{withContext(Dispatchers.Default){
                var todo=job
                if(used==null)choose(job)?.let{(s,values)->used=s;todo=job.copy(goal=s.goal,values=values,answer=job.answer||s.answer)}
                runner(hands,guide=map(pkg)).run(todo,used)
            }}catch(e:CancellationException){Outcome(JobStatus.STOPPED,"멈췄어요.")}
                catch(e:IOException){Outcome(JobStatus.FAILED,e.message?.takeIf{it.isNotBlank()}?:"폰 안의 모델이 답하지 못했어요.")}
                catch(e:Exception){android.util.Log.w("AppCenter","JOB_FAILED",e);Outcome(JobStatus.FAILED,"앱을 조작하는 중에 문제가 생겨 멈췄어요.")}
            finish(chatId,job,used,r)
        }
    }
    /** A request that came without a function call, for example from a card: the result is told in the chat. */
    private fun single(chatId:String,job:AppJob,manual:Manual) {
        val asked=PhoneAsk(job.app,"",job.text,PhoneTool.fields.keys.associateWith{job.values[it].orEmpty()}.filterValues{it.isNotBlank()})
        if(!able(asked)){change(chatId){it.copy(status=JobStatus.SETUP,pkg=job.pkg)};return}
        work=scope.launch{val log=record(chatId,asked,manual);val r=one(chatId,job,manual,asked,log);log.end(r.status.label,r.stage,if(r.status==JobStatus.DONE)"" else r.text,r.fix);finish(chatId,job,null,r)}
    }
    private fun able(asked:PhoneAsk)=ready(app)&&(Ai.ready(app,AiUse.APPS)||scripted||Written.find(app,asked)!=null)
    /** One request: the model on the phone writes the commands, they are compared with the table, and the program carries them out. */
    private suspend fun one(chatId:String,first:AppJob,manual:Manual,given:PhoneAsk,log:RunLog):Outcome {
        live=Live(chatId,first.app,"명령을 만드는 중",true)
        // Maps and taxis need coordinates. Which place was meant is told with the result.
        val (asked,where)=try{withContext(Dispatchers.IO){Places.fill(app,manual,given)}}catch(e:Places.Problem){
            log.put("장소",e.say);return Outcome(JobStatus.STOPPED,e.say+(if(e.permission)" 휴대폰 설정 › 애플리케이션 › SSAI › 권한에서 위치를 허용해 주세요." else ""),stage=Remedies.ASKED)}
        if(where.isNotEmpty())log.put("장소",where)
        val job=first.copy(values=asked.values)
        change(chatId){job.copy(log=log.name)}
        val hands=hands{_,_->}
        val begun=SystemClock.elapsedRealtime();var wrote=0L;var thinks=0
        return try{withContext(Dispatchers.Default){
            hands.progress("명령을 만드는 중",true)
            // A request that worked before, with other names: the same commands again, without waiting for the model.
            var p=Written.find(app,asked)?.let{ManualPlan.known(manual,asked,it)}
            val solver=solver(manual)
            if(p==null&&asked.kind==Remedies.OTHER&&manual.skills.none{it.kind==Remedies.OTHER}&&solver!=null)p=ManualPlan(no=true)
            if(p!=null)log.put("Gemma 없이",if(p.no)"이 일의 스킬이 아직 없어 바로 AI에게 물어봄" else "전에 된 부탁이라 스킬표에서 바로 가져옴")
            else try{
                val b=brain(app)
                suspend fun write(error:String):ManualPlan {
                    val q=ManualPlan.question(manual,asked,error);val from=SystemClock.elapsedRealtime();thinks++
                    val raw=b.think(ManualPlan.rules,q)
                    return ManualPlan.read(raw,manual,asked).also{log.add("Gemma","물음" to q.take(9000),"답" to raw.take(3000),"ms" to SystemClock.elapsedRealtime()-from,"판정" to it.error.ifEmpty{if(it.no)"표에 맞는 스킬이 없다고 함" else if(it.fixed.isEmpty())"표와 같음" else "코드가 고침"})}
                }
                p=write("")
                if(p.error.isNotEmpty())p=write(p.error)
                if(p.fixed.isNotEmpty())log.put("고친 명령",p.fixed)
            }catch(e:IOException){
                // The model on the phone could not answer. The way can still be asked for.
                if(solver==null)throw e
                log.put("Gemma 오류",e.toString());p=ManualPlan(error=e.message.orEmpty())
            }
            val plan=p?:ManualPlan(no=true)
            log.put("스킬",plan.skills.map{n->"$n. "+manual.skill(n)?.name.orEmpty()})
            wrote=SystemClock.elapsedRealtime()-begun
            android.util.Log.i("AppCenter","COMMANDS app=${job.app} kind=${asked.kind} skills=${plan.skills} steps=${plan.steps.size} thinks=$thinks ms=$wrote error=${plan.error} fixed=${plan.fixed} log=${log.name}")
            when{
                plan.ask.isNotEmpty()->Outcome(JobStatus.STOPPED,plan.ask,stage=Remedies.ASKED)
                (plan.no||plan.error.isNotEmpty())&&solver!=null->runner(hands,log=log).follow(job,ManualPlan(values=asked.values),manual,solver)
                plan.no->Outcome(JobStatus.FAILED,"스킬표에서 그 일에 맞는 것을 찾지 못했어요.",stage="스킬 고르기",fix="스킬표 ‘"+asked.kind+"’에 이 부탁에 맞는 스킬을 더하거나 이름을 고치기: "+asked.want)
                plan.error.isNotEmpty()->Outcome(JobStatus.FAILED,"폰 안의 모델이 명령을 만들지 못했어요.",stage="명령 만들기",fix="Gemma의 답이 쓸 수 없음: "+plan.error)
                else->runner(hands,log=log).follow(job,plan,manual,solver)
            }.let{r->
                keep(manual,asked,r,log)
            }.let{r->if(where.isEmpty()||r.status !in listOf(JobStatus.DONE,JobStatus.HANDOVER))r else r.copy(text=where.joinToString("\n")+"\n"+r.text)}.let{r->r.copy(ms=SystemClock.elapsedRealtime()-begun,thinks=r.thinks+thinks,replay=thinks==0&&r.thinks==0,steps=listOf("명령 만들기 %.1f초".format(wrote/1000.0)+(if(thinks==0)" (전에 한 일이라 AI 없이)" else "")+(if(plan.skills.isEmpty())"" else " · 스킬 "+plan.skills.joinToString(", ")))+r.steps)}
        }}catch(e:CancellationException){
                if(!halt){log.end("취소됨","대화","끝나기 전에 새 말을 하거나 대화를 닫아 취소됐어요. 시작한 지 "+(SystemClock.elapsedRealtime()-begun)/1000+"초");throw e}
                Outcome(JobStatus.STOPPED,"멈췄어요.",stage="주인이 멈춤")
            }
            catch(e:IOException){log.put("오류",e.stackTraceToString().take(4000));Outcome(JobStatus.FAILED,e.message?.takeIf{it.isNotBlank()}?:"폰 안의 모델이 답하지 못했어요.",stage="폰 안의 모델",fix="오류 칸을 볼 것 · 실행 방식 "+log.backend)}
            catch(e:Exception){android.util.Log.w("AppCenter","COMMANDS_FAILED",e);log.put("오류",e.stackTraceToString().take(4000));Outcome(JobStatus.FAILED,"앱을 조작하는 중에 문제가 생겨 멈췄어요.",stage="앱 코드",fix="오류 칸의 첫 줄: "+e.toString().take(300))}
    }
    private fun solver(m:Manual):Solver? = if(scripted)null else AiRoute.of(app,AiUse.CHAT)?.takeIf{it.url==ActionProtocol.endpoint}?.let{t->
        OpenAiSolver(t,m.app,runCatching{app.assets.open("maps/"+m.pkg+".txt").bufferedReader().use{it.readText()}}.getOrDefault(""))}
    /** Remembers what worked: which skills this kind of request led to, and a way that was newly found or put right. */
    private fun keep(m:Manual,asked:PhoneAsk,r:Outcome,log:RunLog):Outcome {
        if(r.status==JobStatus.FAILED){Written.drop(app,m,asked);r.skills.forEach{Learned.failed(m.pkg,it)};AppManuals.renew();return r}
        if(r.status!=JobStatus.DONE)return r
        r.skills.forEach{Learned.worked(m.pkg,it)}
        var skills=r.skills
        if(r.learned.isNotEmpty()&&r.skills.size<=1){
            val old=r.skills.firstOrNull()?.let(m::skill)
            val name=old?.name?:r.name.ifBlank{AppTalk.template(asked.want,asked.values)}.take(60)
            Remedies.skill(old?.no?:Learned.next(m.pkg),name,old?.kind?:asked.kind.ifBlank{Remedies.OTHER},r.learned.map{AppWords.named(m.pkg,it)})?.let{s->
                Learned.keep(AppManuals.original(m.pkg)?:m,s);AppManuals.renew();skills=listOf(s.no)
                log.put("배운 스킬",(if(old==null)"새로 만듦: " else "고침: ")+s.no+". "+s.name);log.put("배운 순서",s.steps.map{it.line(emptyMap())})
            }?:log.put("배우지 않음","처음부터 다시 할 수 있는 순서가 아님")
        }
        if(skills.isNotEmpty())Written.keep(app,m,asked,skills)
        return r.copy(skills=skills)
    }
    /** The chat AI answered without asking the phone, though it was about an app. */
    fun untold(chatId:String,said:String,answer:String) {
        if(!started||!InstalledApps.asked(app,said))return
        runCatching{val name=tables().firstOrNull()?.app?:"앱";record(chatId,PhoneAsk(name,"","",emptyMap()),AppManuals.all.firstOrNull()).apply{put("OpenAI의 답",answer.take(1500));end("폰에 시키지 않음","OpenAI","OpenAI가 폰에 시키지 않고 대화로 답했어요.")}}
    }
    /** Opens the file for one request. */
    private fun record(chatId:String,a:PhoneAsk,m:Manual?):RunLog {
        val gpu=app.getSharedPreferences("local_model",Context.MODE_PRIVATE).getBoolean("gpu",false)
        return RunLogs.open(app,a.app).apply{
            backend=if(gpu)"GPU" else "CPU"
            put("시작 시각",RunLog.clock(System.currentTimeMillis()))
            put("주인이 한 말",store.state.chats.find{it.id==chatId}?.turns?.lastOrNull{it.role=="user"}?.text?.take(500))
            put("OpenAI의 요청",mapOf("app" to a.app,"kind" to a.kind,"want" to a.want)+a.values)
            put("환경",mapOf("SSAI" to InstalledApps.version(app,app.packageName),"휴대폰" to Build.MODEL+" Android "+Build.VERSION.RELEASE,a.app to InstalledApps.find(app,a.app)?.let{InstalledApps.version(app,it)},"스킬표" to m?.version,"모델" to Ai.name(app,AiUse.APPS),"실행 방식" to backend))
        }
    }
    /** The apps SSAI can install and lead into, on this phone or not. */
    fun startable():List<StartTable> = if(!started||!AppPrefs.enabled(app))emptyList() else StartTables.all
    /** The apps on this phone that have a skill table. */
    fun tables():List<Manual> = if(!started||!AppPrefs.enabled(app))emptyList() else AppManuals.all.filter{InstalledApps.has(app,it.pkg)}
    /** What the chat AI asked for, one after another. The answers go back to the AI, not into the chat. */
    suspend fun fetch(chatId:String,asks:List<PhoneAsk>):List<PhoneAnswer> = withContext(Dispatchers.Main.immediate){
        val out=mutableListOf<PhoneAnswer>();var hand=false;var words="";var fell=false
        fun add(a:PhoneAsk,log:RunLog,status:String,text:String,r:Outcome?=null,did:String="",can:String="") {
            val x=PhoneAnswer(a.app,a.want,status,text.take(3200),did,if(status=="됨")"" else r?.stage.orEmpty(),can,if(status=="못 함")r?.screen.orEmpty().take(900) else "")
            out.add(x);log.put("OpenAI에 돌려준 값",x)
            log.end(status,if(status=="됨")"" else r?.stage?:"시작 전",if(status=="됨")"" else text,if(status=="됨")"" else r?.fix.orEmpty())
        }
        fun note(a:PhoneAsk)=record(chatId,a,InstalledApps.find(app,a.app)?.let{AppManuals.of(it)})
        if(live!=null){asks.forEach{add(it,note(it),"멈춤","휴대폰이 지금 다른 일을 하고 있습니다.")};return@withContext out}
        halt=false
        try{
            for(a in asks){
                val log=note(a)
                val pkg=InstalledApps.find(app,a.app);val manual=pkg?.let{AppManuals.of(it)}
                if(pkg==null||manual==null){add(a,log,"할 수 없음","이 앱은 휴대폰에 없거나 스킬표가 없습니다.");continue}
                if(halt||hand){add(a,log,"하지 않음","앞의 일에서 멈춰 시작하지 않았습니다.");continue}
                if(a.then&&fell){add(a,log,"하지 않음","앞의 일이 되지 않아 시작하지 않았습니다.");continue}
                fell=true
                val job=a.job(pkg)
                if(!able(a)){
                    change0(chatId,job.copy(status=JobStatus.SETUP,log=log.name));add(a,log,"준비 필요","대화의 카드에서 준비를 마쳐야 합니다: "+needs(app).filter{!it.ok}.joinToString(", "){it.title});continue
                }
                val lacks=ManualPlan.missing(manual,a)
                if(lacks.isNotEmpty()){add(a,log,"값이 필요함",lacks.joinToString(", ")+"을(를) 주인에게 물어보세요.");continue}
                change0(chatId,job)
                val r=one(chatId,job,manual,a,log)
                val did=r.skills.joinToString(", "){n->AppManuals.of(pkg)?.skill(n)?.name.orEmpty()}
                fell=r.status!=JobStatus.DONE
                live=null
                change(chatId){it.copy(status=r.status,steps=r.steps,replay=r.replay,thinks=r.thinks,ms=r.ms)}
                when(r.status){
                    JobStatus.DONE->add(a,log,"됨",r.text,r,did)
                    JobStatus.HANDOVER->{hand=true;words=r.text;add(a,log,"직접 마무리",r.text,r,did)}
                    JobStatus.STOPPED->if(r.stage==Remedies.ABSENT)add(a,log,Remedies.ABSENT,r.text,r) else if(r.stage==Remedies.ASKED)add(a,log,"값이 필요함",r.text+" 주인에게 물어보고 답을 들으면 다시 시키세요.",r,did) else{halt=true;add(a,log,"멈춤",r.text,r,did)}
                    else->add(a,log,"못 함",r.text,r,did,if(r.skills.isEmpty())ManualPlan.choices(manual,a).joinToString(", "){it.name} else "")
                }
            }
        }finally{
            live=null;CallAccessibilityService.workInApps(false)
            val s=CallAccessibilityService.live()
            // The answer is spoken in the chat, so the chat comes back; unless the owner has to go on in the app.
            if(hand&&s!=null)bar.show(s,words.take(300),"닫기" to bar::close,"대화로 가기" to {bar.close();back(s,"chat",chatId)},0)
            else{bar.close();if(s!=null&&out.any{it.status in listOf("됨","못 함","멈춤")})back(s,"chat",chatId)}
        }
        out
    }
    private fun change0(chatId:String,job:AppJob){store.update{s->s.chats.find{it.id==chatId}?.let{c->s.putChat(c.copy(job=job,jobs=null))}?:s}}
    // ---- From installing an app to the first screen where it can be used ----

    /** Leads the owner from the Play Store to the end of signing up. What came of it goes back to the chat AI. */
    suspend fun setup(chatId:String,a:StartTool.Ask):StartResult = withContext(Dispatchers.Main.immediate){
        app.getExternalFilesDir("start")?.let(StartTables::over)
        val t=StartTables.of(a.app)?:return@withContext StartResult("할 수 없음","이 앱은 안내할 표가 없습니다.")
        if(!started||live!=null)return@withContext StartResult("멈춤","휴대폰이 지금 다른 일을 하고 있습니다.")
        if(!ready(app))return@withContext StartResult("준비 필요","SSAI 설정에서 준비를 마쳐야 합니다: "+needs(app).filter{!it.ok&&it.key!="model"}.joinToString(", "){it.title})
        val log=RunLogs.open(app,t.app).apply{put("시작 시각",RunLog.clock(System.currentTimeMillis()));put("일","설치와 가입 안내");put("전에 가입",a.account)}
        live=Live(chatId,t.app,"가입 안내",true)
        val hands=hands{_,_->};val guide=GuideBar(app,::stop)
        // Read while this app is still on the screen: only now can Android ask.
        PhoneBasics.allowedAny(app,Manifest.permission.READ_SMS)
        val inbox=CodeInbox(app)
        val r=try{withContext(Dispatchers.Default){
            var why=""
            if(!InstalledApps.has(app,t.pkg))why=fetch(hands,AppJob(app=t.app,pkg=t.pkg,goal="설치"))
            bar.close()
            if(why.isNotEmpty())StartResult(if(halt)"멈춤" else "설치 안 됨",why)
            // A permission window may come up before the app itself does.
            else if(hands.open(t.pkg)==null&&!hands.resume(t.pkg))StartResult("못 함",t.app+"을(를) 열지 못했어요.")
            else{
                val ko=java.util.Locale.getDefault().language=="ko"
                StartGuide(PhoneStage(app,hands,guide,ko,inbox),t,a.account,ko,AiRoute.of(app,AiUse.CHAT)?.takeIf{it.url==ActionProtocol.endpoint}?.let{OpenAiHint(it,ko)},me=MyInfoBox.now(app).takeIf{it.confirmed}).run()
            }
        }}catch(e:CancellationException){log.end("취소됨","대화","대화를 닫거나 새 말을 해서 취소됐어요.");throw e}
            catch(e:Exception){android.util.Log.w("AppCenter","SETUP_FAILED",e);log.put("오류",e.stackTraceToString().take(4000));StartResult("못 함","안내하는 중에 문제가 생겨 멈췄어요.")}
            finally{live=null;inbox.close();CallAccessibilityService.workInApps(false);bar.close();guide.close()}
        val lack=t.with.takeIf{it.isNotBlank()&&r.status!="됨"&&!InstalledApps.has(app,InstalledApps.usual(it))}.orEmpty()
        log.put("지나온 화면",r.trail);log.put("OpenAI에 돌려준 값",r);log.end(r.status,r.at,if(r.status=="됨")"" else r.text)
        CallAccessibilityService.live()?.let{back(it,"chat",chatId)}
        if(r.status=="됨"&&r.trail.any{it=="가입 완료 화면"||("아이디" in it||"비밀번호" in it)&&("만듦" in it||"씀" in it)})SignIds.done(app,t.pkg)
        r.copy(first=lack)
    }
    /** Changes the password in the app itself. The new one is kept beside the old one until the app says that it took it. */
    fun changePass(pkg:String,new:String,told:(PassResult)->Unit) {
        val t=StartTables.all.firstOrNull{it.pkg==pkg};val now=SignIds.now(app)[pkg]
        if(!started||live!=null){told(PassResult("멈춤","휴대폰이 지금 다른 일을 하고 있어요."));return}
        if(!ready(app)){told(PassResult("멈춤","SSAI 설정에서 준비를 먼저 마쳐 주세요."));return}
        if(t==null||t.change.isEmpty()||now==null){told(PassResult("못 함","이 앱은 비밀번호를 바꾸는 길을 아직 몰라요."));return}
        if(!SignIds.put(app,pkg,now.copy(next=new))){told(PassResult("못 함","저장하지 못해서 바꾸지 않았어요."));return}
        val log=RunLogs.open(app,t.app).apply{put("시작 시각",RunLog.clock(System.currentTimeMillis()));put("일","비밀번호 바꾸기")}
        live=Live("",t.app,"비밀번호 바꾸기",true)
        val hands=hands{_,_->};val guide=GuideBar(app,::stop)
        work=scope.launch{
            var r=PassResult("확인 필요","중간에 멈췄어요. 앱에서 비밀번호를 한 번 확인해 주세요.")
            try{r=withContext(Dispatchers.Default){
                bar.close()
                if(hands.open(pkg)==null&&!hands.resume(pkg))PassResult("못 함",t.app+"을(를) 열지 못했어요.") else PassGuide(PhoneStage(app,hands,guide,true),t,now.pass,new).run()
            }}catch(e:CancellationException){throw e}
                catch(e:Exception){android.util.Log.w("AppCenter","PASS_FAILED "+e.javaClass.simpleName)}
                finally{
                    live=null;CallAccessibilityService.workInApps(false);bar.close();guide.close()
                    when(r.status){"됨"->{SignIds.pass(app,pkg,now.app,now.id,new);SignIds.done(app,pkg)};"확인 필요"->{};else->SignIds.put(app,pkg,now)}
                    log.end(r.status,"비밀번호",r.text)
                    CallAccessibilityService.live()?.let{back(it,"myInfo","")}
                    told(r)
                }
        }
    }
    /** Tests run without a stored model. */
    internal var scripted=false
    /** Lets Gemma pick from the skills of this app. Its choice counts only when every value comes from what the owner said. */
    private suspend fun choose(job:AppJob):Pair<Skill,Map<String,String>>? {
        val some=SkillBook.of(job.pkg).filter{it.handover.isEmpty()}.take(10)
        if(some.isEmpty()||scripted||!Ai.ready(app,AiUse.APPS))return null
        val raw=runCatching{brain(app).think("주인의 부탁과 똑같은 일을 하는 스킬을 고릅니다. 하나라도 다르면 0을 고르세요. JSON 한 줄로만 답하세요: {\"skill\":번호,\"values\":{\"이름\":\"값\"}}",
            "부탁: "+job.text+"\n값: "+Gson().toJson(job.values)+"\n스킬:\n"+some.mapIndexed{i,s->"${i+1}. "+s.goal}.joinToString("\n"))}.getOrNull()?:return null
        return runCatching{
            val o=com.google.gson.JsonParser.parseString(raw.substring(raw.indexOf('{'),raw.lastIndexOf('}')+1)).asJsonObject
            val s=some.getOrNull(o.get("skill").asInt-1)?:return@runCatching null
            val v=o.get("values")?.takeIf{it.isJsonObject}?.asJsonObject?.entrySet().orEmpty().associate{it.key.trim('{','}') to it.value.asString}
            // Every word of the request has to have a place in the skill, or something would be left undone.
            if(v.keys!=s.slots.toSet()||v.values.any{x->job.values.values.none{it.equals(x,true)}&&!job.text.contains(x)}||job.values.values.any{x->v.values.none{it.equals(x,true)}})null else s to v
        }.getOrNull()
    }
    private fun finish(chatId:String,job:AppJob,skill:Skill?,r:Outcome) {
        live=null;work=null
        CallAccessibilityService.workInApps(false)
        if(r.skill!=null)SkillBook.learned(r.skill,r.ms) else if(skill!=null&&r.status==JobStatus.FAILED)SkillBook.failed(skill.id,r.text)
        (r.skill?:skill)?.let{if(r.status in listOf(JobStatus.DONE,JobStatus.HANDOVER,JobStatus.FAILED))Desk.result(app,it,r.status!=JobStatus.FAILED,r.steps.size)}
        change(chatId){it.copy(status=r.status,steps=r.steps,replay=r.replay,thinks=r.thinks,ms=r.ms,skill=r.skill?.id?:it.skill)}
        say(chatId,r.text)
        val next=store.state.chats.find{it.id==chatId}?.jobs.orEmpty()
        val s=CallAccessibilityService.live()
        if(r.status==JobStatus.DONE&&next.isNotEmpty()){
            // The next app of the same request, with what has been found out so far.
            store.update{st->st.chats.find{it.id==chatId}?.let{c->st.putChat(c.copy(job=next[0].copy(before=listOf(job.before,job.app+": "+r.text).filter{it.isNotBlank()}.joinToString("\n").takeLast(600)),jobs=next.drop(1)))}?:st}
            begin(chatId)
            if(live==null&&s!=null){bar.show(s,"다음은 "+next[0].app+"입니다. 대화에서 확인해 주세요.","닫기" to bar::close,"대화로 가기" to {bar.close();back(s,"chat",chatId)},0)}
            return
        }
        if(s!=null)bar.show(s,r.text.take(300),"닫기" to bar::close,"대화로 가기" to {bar.close();back(s,"chat",chatId)},9000) else bar.close()
    }
    private fun back(from:Context,page:String,id:String){runCatching{from.startActivity(Intent(app,MainActivity::class.java).setAction("open:$page:$id").putExtra("page",page).putExtra("id",id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))}}
    fun stop(){halt=true;work?.cancel();work=null}

    // ---- Installing an app that is missing ----

    /** Opens the app's page in the Play Store, asks on that page, presses install and goes on when the app is there. */
    fun install(chatId:String) {
        val job=store.state.chats.find{it.id==chatId}?.job?:return
        if(live!=null)return
        if(!ready(app)){change(chatId){it.copy(status=JobStatus.SETUP)};return}
        live=Live(chatId,"Play 스토어","여는 중",false)
        change(chatId){it.copy(status=JobStatus.INSTALLING)}
        val hands=hands{_,_->}
        work=scope.launch{
            val fault=try{withContext(Dispatchers.Default){fetch(hands,job)}}catch(e:CancellationException){"설치를 멈췄어요."}catch(e:Exception){android.util.Log.w("AppCenter","INSTALL_FAILED",e);"설치를 진행하지 못했어요."}
            live=null;work=null
            CallAccessibilityService.workInApps(false);bar.close()
            if(fault.isEmpty()){say(chatId,job.app+"을(를) 설치했어요. 이어서 할게요.");begin(chatId)}
            else{change(chatId){it.copy(status=JobStatus.INSTALL)};say(chatId,fault)}
        }
    }
    private suspend fun fetch(hands:PhoneHands,job:AppJob):String {
        val from=CallAccessibilityService.live()?:return "접근성에서 SSAI를 켜 주세요."
        val store="com.android.vending"
        val page=if(job.pkg.isNotBlank())"market://details?id="+job.pkg else "market://search?c=apps&q="+Uri.encode(job.app)
        if(runCatching{from.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(page)).setPackage(store).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))}.isFailure)return "Play 스토어를 열 수 없어요."
        fun there():Boolean{InstalledApps.forget();return if(job.pkg.isNotBlank())InstalledApps.has(app,job.pkg) else InstalledApps.find(app,job.app)!=null}
        if(job.pkg.isBlank())hands.progress("알맞은 앱을 골라 설치해 주세요. 설치되면 이어서 합니다.",false)
        else{
            hands.progress(job.app+" 찾는 중",false)
            val until=hands.now()+25_000;var button:UiNode?=null;var page1:Screen?=null
            while(button==null){
                hands.blocked().takeIf{it.isNotEmpty()}?.let{return it}
                val s=hands.screen()
                if(s.app==store){
                    button=s.nodes.firstOrNull{it.tap&&installWord.matches(it.label.trim())};page1=s
                    if(button==null&&s.nodes.any{Regex("찾을 수 없|not found|isn't available|사용할 수 없",RegexOption.IGNORE_CASE).containsMatchIn(it.label)})return "Play 스토어에서 "+job.app+"을(를) 찾지 못했어요. 앱 이름을 다시 알려 주세요."
                }
                if(hands.now()>until)return "설치 버튼을 찾지 못했어요. 유료 앱이거나 로그인이 필요할 수 있어요. Play 스토어에서 직접 확인해 주세요."
                hands.pause(300)
            }
            val about=page1!!.nodes.takeWhile{it.n!=button.n}.map{it.label.trim()}.filter{it.length in 2..60&&!Regex("뒤로|검색|더보기|옵션|navigate|search|more|google play|share|공유",RegexOption.IGNORE_CASE).containsMatchIn(it)}.distinct().take(2)
            if(!hands.confirm(job.app+"을(를) Play 스토어에서 설치할까요?"))return "설치하지 않았어요."
            if(!hands.tap(button))return "설치 버튼을 누르지 못했어요."
        }
        val until=hands.now()+600_000
        while(!there()){
            hands.blocked().takeIf{it.isNotEmpty()}?.let{return it}
            if(hands.now()>until)return "설치가 끝나지 않았어요. 설치가 끝나면 이어서 하기를 눌러 주세요."
            if(job.pkg.isNotBlank())hands.progress(job.app+" 설치하는 중",false)
            hands.pause(1500)
        }
        return ""
    }
    private val installWord=Regex("설치|install",RegexOption.IGNORE_CASE)

    // ---- Learning an app ----

    private fun mapFile(pkg:String)=File(File(app.filesDir,"app-maps").apply{mkdirs()},"$pkg.json")
    /** The outline of an app that was explored before, as a hint for new jobs in it. */
    private fun map(pkg:String)=runCatching{Gson().fromJson(mapFile(pkg).readText(),AppMap::class.java).outline()}.getOrDefault("")
    fun mapOf(pkg:String):AppMap? = if(!started)null else runCatching{Gson().fromJson(mapFile(pkg).readText(),AppMap::class.java)}.getOrNull()
    fun dismiss(){if(learning?.running!=true)learning=null}
    /** [task] is one thing to learn, with the words in it that will change; empty means the whole app. */
    fun learn(pkg:String,task:String="",value:String="") {
        if(!started||live!=null||!ready(app))return
        val name=InstalledApps.label(app,pkg)
        live=Live("",name,"앱 정보 읽는 중",false)
        learning=Learning(pkg,name,"앱 정보 읽는 중")
        val hands=hands{text,_->learning=learning?.copy(detail=text)}
        fun stage(s:String,d:String="")=scope.launch{learning=learning?.copy(stage=s,detail=d);live=live?.copy(step=s)}
        work=scope.launch{
            var note="";var kept=listOf<Skill>();var map:AppMap?=mapOf(pkg)
            try{withContext(Dispatchers.Default){
                val facts=AppReader.read(app,pkg,name)
                if(task.isNotBlank()){
                    stage("Gemma가 배우는 중")
                    val slot=if(value.isBlank())"" else slotName(task,value)
                    val values=if(slot.isEmpty())emptyMap() else mapOf(slot to value.trim())
                    val r=runner(hands,true,map?.outline().orEmpty()).run(AppJob(app=name,pkg=pkg,goal=AppTalk.template(task.trim(),values),values=values,said=name+"에서 "+task.trim()))
                    if(r.skill!=null){val s=SkillBook.keep(r.skill.copy(learnedMs=r.ms));kept=kept+s} else note=r.text
                }else{
                    stage("화면을 살펴보는 중")
                    val m=Explorer(hands,facts).run();map=m
                    runCatching{mapFile(pkg).writeText(Gson().toJson(m))}
                    scope.launch{learning=learning?.copy(map=m)}
                    if(m.note.isNotEmpty())note=m.note
                    val all=Candidates.from(m)
                    stage("Gemma가 할 수 있는 일을 정리하는 중","${all.size}가지")
                    val names=HashMap<Int,Candidates.Named?>();var spoke=true
                    if(scripted||Ai.ready(app,AiUse.APPS))try{
                        for(some in all.filter{Candidates.foreign(it)}.chunked(6))names.putAll(Candidates.words(brain(app).think(Candidates.wordRules,Candidates.askWords(name,some)),name,some))
                        for(c in all.filter{Candidates.sentence(it)})names.putAll(Candidates.read(brain(app).think(Candidates.rules,Candidates.ask(facts,listOf(c))),name,listOf(c)))
                    }catch(e:IOException){spoke=false;note=e.message.orEmpty()}
                    else spoke=all.none{Candidates.foreign(it)||Candidates.sentence(it)}
                    scope.launch{learning=learning?.copy(named=spoke)}
                    var tried=0;val used=HashSet<String>()
                    for(c in all){
                        if(c.n in names&&names[c.n]==null)continue
                        hands.blocked().takeIf{it.isNotEmpty()}?.let{throw Explorer.Stopped(it)}
                        // Two skills with one name could not be told apart.
                        val label=listOfNotNull(names[c.n],Candidates.plain(name,c)).firstOrNull{used.add(AppTalk.squash(it.goal))}?:continue
                        val skill=Candidates.skill(facts,c,label)
                        stage("배운 것을 연습하는 중",skill.goal);tried++
                        // Practised once from the beginning, without a model and without pressing the last button.
                        val r=AppRunner(hands,{_,_->throw IOException("practice")},practice=true,limitMs=60_000).let{x->try{x.run(AppJob(app=name,pkg=pkg,goal=skill.goal,values=c.values,said=AppTalk.fill(skill.phrases[0],c.values)),skill)}catch(e:IOException){null}}
                        if(r?.status==JobStatus.DONE)kept=kept+SkillBook.keep(skill.copy(learnedMs=r.ms,lastMs=r.ms))
                        val now=kept;val n=tried
                        scope.launch{learning=learning?.copy(kept=now,tried=n)}
                    }
                }
            }}catch(e:CancellationException){note="학습을 멈췄어요."}
                catch(e:Explorer.Stopped){note=e.why}
                catch(e:IOException){note=e.message?.takeIf{it.isNotBlank()}?:"폰 안의 모델이 답하지 못했어요."}
                catch(e:Exception){android.util.Log.w("AppCenter","LEARN_FAILED",e);note="학습하는 중에 문제가 생겨 멈췄어요."}
            live=null;work=null
            CallAccessibilityService.workInApps(false)
            val done=if(kept.isEmpty())"새로 배운 스킬이 없어요." else "스킬 ${kept.size}개를 배웠어요."
            learning=learning?.copy(stage=done,detail=note,running=false,kept=kept,map=map)
            val s=CallAccessibilityService.live()
            if(s!=null)bar.show(s,name+" · "+done+(if(note.isEmpty())"" else "\n"+note),"닫기" to bar::close,"결과 보기" to {bar.close();back(s,"learn",pkg)},0) else bar.close()
        }
    }
    internal fun slotName(task:String,value:String):String {
        val after=task.substringAfter(value.trim(),"").trimStart()
        return when{after.startsWith("까지")||after.startsWith("으로 가")||after.startsWith("로 가")->"도착지";after.startsWith("에서")->"출발지";after.startsWith("에게")||after.startsWith("한테")->"받는 사람";else->"검색어"}
    }
}
