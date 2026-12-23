package com.hitel.ssai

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

/** What was learned, kept as one readable file on this phone. */
object SkillBook {
    var skills by mutableStateOf<List<Skill>>(emptyList());private set
    private var file:File?=null
    @Synchronized fun open(c:Context) {
        if(file!=null)return
        file=File(c.filesDir,"ssai-skills.json")
        skills=runCatching{Gson().fromJson<List<Skill>>(file!!.readText(),object:TypeToken<List<Skill>>(){}.type)}.getOrNull()?.filterNotNull().orEmpty()
    }
    @Synchronized private fun save(next:List<Skill>) {
        skills=next.sortedByDescending{it.used}.take(200)
        val target=file?:return
        runCatching{val part=File(target.path+".part");part.writeText(Gson().toJson(skills));part.renameTo(target)}
    }
    fun find(id:String)=skills.find{it.id==id}
    fun learned(s:Skill,ms:Long)=save(skills.filterNot{it.id==s.id}+s.copy(runs=s.runs+1,fails=0,lastMs=ms,used=System.currentTimeMillis()))
    /** After two failures in a row the steps are thrown away, so the next run learns them again. */
    fun failed(id:String)=save(skills.map{s->if(s.id!=id)s else if(s.fails>=1)s.copy(fails=0,steps=emptyList()) else s.copy(fails=s.fails+1)})
    fun relearn(id:String)=save(skills.map{if(it.id==id)it.copy(steps=emptyList(),fails=0) else it})
    fun forget(id:String)=save(skills.filterNot{it.id==id})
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
        listOf("사진","googlephotos","photos"),listOf("삼성노트","samsungnotes"),listOf("계산기","calculator"),listOf("날씨","weather"),listOf("텔레그램","telegram"),listOf("배달의민족","배민"),listOf("쿠팡","coupang"),listOf("틱톡","tiktok"),listOf("스포티파이","spotify"))
    private val packages=mapOf("유튜브" to "com.google.android.youtube","카카오톡" to "com.kakao.talk","인스타그램" to "com.instagram.android","크롬" to "com.android.chrome","네이버지도" to "com.nhn.android.nmap","네이버" to "com.nhn.android.search",
        "구글지도" to "com.google.android.apps.maps","플레이스토어" to "com.android.vending","지메일" to "com.google.android.gm","설정" to "com.android.settings","유튜브뮤직" to "com.google.android.apps.youtube.music")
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
    fun find(c:Context,name:String):String? {
        val apps=all(c);val q=AppTalk.squash(name).removeSuffix("앱")
        if(q.isEmpty())return null
        val group=names.find{q in it}?:listOf(q)
        group.firstOrNull()?.let{packages[it]}?.let{p->if(apps.any{it.second==p})return p}
        return apps.firstOrNull{it.first in group}?.second?:apps.filter{a->a.first.length>1&&group.any{it.length>1&&(a.first.contains(it)||it.contains(a.first))}}.minByOrNull{it.first.length}?.second
    }
    private val doing=Regex("열어|켜|실행|틀어|재생|검색|찾아|보내|들어가|눌러|봐 ?줘|해 ?줘|바꿔|맞춰|추가")
    /** Whether a sentence plainly asks for something in an app that is on this phone. */
    fun asked(c:Context,said:String):Boolean {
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
        val top=root()?:return Screen(ctx.packageName,emptyList()).also{held=emptyList()}
        val nodes=ArrayList<UiNode>();val infos=ArrayList<AccessibilityNodeInfo>()
        fun words(v:AccessibilityNodeInfo,limit:Int):String {
            val own=(v.text?:v.contentDescription)?.toString()?.trim().orEmpty()
            if(own.isNotEmpty())return own
            val out=StringBuilder()
            for(i in 0 until minOf(v.childCount,30)){
                val c=v.getChild(i)?:continue
                if(!c.isVisibleToUser||c.isPassword)continue
                if(limit<=0||c.isClickable&&c.isEnabled)continue
                words(c,limit-1).takeIf{it.isNotEmpty()}?.let{if(out.isNotEmpty())out.append(' ');out.append(it)}
                if(out.length>120)break
            }
            return out.toString().take(140)
        }
        fun walk(v:AccessibilityNodeInfo,depth:Int,anchor:String,index:Int,covered:String,level:Int) {
            if(nodes.size>=700||level>60)return
            val seen=v.isVisibleToUser
            val id=v.viewIdResourceName.orEmpty()
            var next=covered;var deeper=depth
            if(seen){
                val cls="."+v.className?.toString().orEmpty().substringAfterLast('.')
                val tap=(v.isClickable||v.isCheckable)&&v.isEnabled
                val own=if(v.isPassword||v.isEditable&&v.isShowingHintText)"" else (v.text?:v.contentDescription)?.toString()?.trim().orEmpty()
                val label=when{v.isPassword->"";v.isEditable->own.ifEmpty{v.hintText?.toString().orEmpty()};own.isNotEmpty()->own;tap->words(v,4);else->""}
                val useful=label.isNotEmpty()||tap||v.isEditable||v.isScrollable||v.isLongClickable||id.isNotEmpty()
                if(useful){
                    nodes.add(UiNode(nodes.size+1,label.take(200),id,cls,anchor,index,tap||v.isLongClickable&&v.isEnabled,v.isEditable,v.isScrollable,if(v.isCheckable)v.isChecked else null,v.isPassword,v.isFocused,depth,
                        own=tap||v.isEditable||label.isEmpty()||!covered.contains(label)))
                    infos.add(v)
                    deeper=depth+1
                }
                if(tap&&own.isEmpty()&&label.isNotEmpty())next=label
            }
            val inside=if(id.isNotEmpty())id else anchor
            for(i in 0 until v.childCount)v.getChild(i)?.let{walk(it,deeper,inside,i,next,level+1)}
        }
        walk(top,0,"",0,"",0)
        held=infos
        return Screen(top.packageName?.toString().orEmpty(),nodes)
    }
    private fun info(n:UiNode)=held.getOrNull(n.n-1)
    override suspend fun open(app:String,fresh:Boolean):String? {
        val pkg=InstalledApps.find(ctx,app)?:return null
        val from=service?:return null
        val intent=ctx.packageManager.getLaunchIntentForPackage(pkg)?:return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or if(fresh)Intent.FLAG_ACTIVITY_CLEAR_TASK else Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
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
    private suspend fun arrives(pkg:String):Boolean {
        val until=now()+8000
        while(now()<until){if(root()?.packageName?.toString()==pkg)return true;delay(100)}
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
        return withTimeoutOrNull(60_000){suspendCancellableCoroutine{k->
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

/** One place that starts, shows and ends work in other apps. One job at a time. */
object AppCenter {
    data class Live(val chatId:String,val app:String,val step:String,val replay:Boolean)
    var live by mutableStateOf<Live?>(null);private set
    private lateinit var app:Context
    private var started=false
    private val store get()=SsaiStore.get(app)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val bar=JobBar()
    private var work:Job?=null
    @Volatile private var halt=false
    /** Tests put a scripted model here. */
    internal var brain:((Context)->Brain)={c->Brain{system,user->Ai.think(c,AiUse.APPS,system,user)}}

    fun start(context:Context) {
        if(started)return
        started=true;app=context.applicationContext
        SkillBook.open(app)
        store.state.chats.filter{it.job?.status?.active==true}.forEach{c->store.update{it.putChat(c.copy(job=c.job!!.copy(status=JobStatus.STOPPED)))}}
    }
    data class Need(val key:String,val title:String,val detail:String,val ok:Boolean)
    fun needs(c:Context)=listOf(
        Need("on","앱 조작 켜기","시킨 일을 하는 동안에만 다른 앱의 화면을 읽고 누릅니다.",AppPrefs.enabled(c)),
        Need("access","접근성에서 SSAI 켜기",if(Build.VERSION.SDK_INT<31)"Android 12 이상이 필요합니다." else "전화 응대와 같은 항목입니다. 이미 켰다면 그대로 쓰면 됩니다.",CallAccessibilityService.isServiceConnected()),
        Need("model","앱 조작 모델 준비",Ai.name(c,AiUse.APPS),Ai.ready(c,AiUse.APPS)))
    fun ready(c:Context)=needs(c).all{it.ok}

    /** A job learned before, recognised without any AI. Null sends the sentence on as usual. */
    fun recall(said:String):AppJob? = if(!started||!ready(app)||live!=null)null else AppTalk.recall(said,SkillBook.skills.filter{it.steps.isNotEmpty()})
    fun asked(said:String)=started&&AppPrefs.enabled(app)&&InstalledApps.asked(app,said)
    /** Puts the job into the chat, ready to be started. */
    fun offer(c:Chat,said:String,j:AppJob)=c.copy(job=j.copy(said=said,status=JobStatus.RUNNING))
    private fun change(chatId:String,edit:(AppJob)->AppJob){store.update{s->val c=s.chats.find{it.id==chatId};val j=c?.job;if(j==null)s else s.putChat(c.copy(job=edit(j)))}}
    private fun say(chatId:String,text:String){store.update{s->s.chats.find{it.id==chatId}?.let{c->s.putChat(c.copy(turns=c.turns+Turn("assistant",text),updated=System.currentTimeMillis()))}?:s}}

    fun begin(chatId:String) {
        if(!started)return
        val job=store.state.chats.find{it.id==chatId}?.job?:return
        if(live!=null){change(chatId){it.copy(status=JobStatus.STOPPED)};say(chatId,"지금 "+live!!.app+"에서 다른 일을 하고 있어요. 끝나면 다시 말씀해 주세요.");return}
        if(!ready(app)){change(chatId){it.copy(status=JobStatus.SETUP)};return}
        if(InstalledApps.find(app,job.app)==null){change(chatId){it.copy(status=JobStatus.FAILED)};say(chatId,"이 휴대폰에서 "+job.app+" 앱을 찾지 못했어요.");return}
        val skill=SkillBook.find(job.skill)?.takeIf{it.slots.toSet()==job.values.keys}
        halt=false
        live=Live(chatId,job.app,"시작하는 중",skill?.steps?.isNotEmpty()==true)
        change(chatId){it.copy(status=JobStatus.RUNNING)}
        CallAccessibilityService.workInApps(true)
        val hands=PhoneHands(app,bar,{halt}){text,replay->scope.launch{
            val l=live?:return@launch
            live=l.copy(step=text,replay=replay)
            CallAccessibilityService.live()?.let{s->bar.show(s,(if(replay)"배운 대로 하는 중 · " else "SSAI가 하는 중 · ")+text,null,"멈추기" to ::stop)}
        }}
        val small=Ai.window(app,AiUse.APPS)
        work=scope.launch{
            val r=try{withContext(Dispatchers.Default){AppRunner(hands,brain(app),if(small>=60000)9000 else (small/6).coerceIn(900,3500),if(small>=60000)300_000 else 900_000).run(job,skill)}}
                catch(e:CancellationException){Outcome(JobStatus.STOPPED,"멈췄어요.")}
                catch(e:IOException){Outcome(JobStatus.FAILED,e.message?.takeIf{it.isNotBlank()}?:"AI에 연결하지 못했어요.")}
                catch(e:Exception){android.util.Log.w("AppCenter","JOB_FAILED",e);Outcome(JobStatus.FAILED,"앱을 조작하는 중에 문제가 생겨 멈췄어요.")}
            finish(chatId,job,skill,r)
        }
    }
    private fun finish(chatId:String,job:AppJob,skill:Skill?,r:Outcome) {
        live=null;work=null
        CallAccessibilityService.workInApps(false)
        if(r.skill!=null)SkillBook.learned(r.skill,r.ms) else if(skill!=null&&r.status==JobStatus.FAILED)SkillBook.failed(skill.id)
        change(chatId){it.copy(status=r.status,steps=r.steps,replay=r.replay,thinks=r.thinks,ms=r.ms,skill=r.skill?.id?:it.skill)}
        say(chatId,r.text)
        val s=CallAccessibilityService.live()
        if(s!=null)bar.show(s,r.text.take(300),"닫기" to bar::close,"대화로 가기" to {bar.close();back(s,chatId)},9000) else bar.close()
    }
    private fun back(from:Context,chatId:String){runCatching{from.startActivity(Intent(app,MainActivity::class.java).setAction("open:chat:$chatId").putExtra("page","chat").putExtra("id",chatId)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))}}
    fun stop(){halt=true;work?.cancel()}
}
