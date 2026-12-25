package com.hitel.ssai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.util.concurrent.Executors

// 계정, 앱 버전, 공지, 문의, 스킬 공유. 무엇을 알리고 막을지는 관리 서버가 정하고, 폰은 받아서 보여 준다.

data class Account(val login:String="",val name:String="",val google:Boolean=false,val admin:Boolean=false)
data class AppUpdate(val code:Int=0,val name:String="",val url:String="",val note:String="",val required:Boolean=false)
data class Inquiry(val id:Int=0,val body:String="",val reply:String="",val at:Long=0)
data class SharedSkill(val id:Int=0,val app:String="",val goal:String="",val status:String="",val note:String=""){val said get()=when(status){"yes"->"공개됨";"no"->"돌려받음"+(if(note.isBlank())"" else " · "+note);else->"확인을 기다리는 중"}}

/** What the desk says about this phone. Everything the phone does by itself goes on without it. */
internal object Desk {
    private const val TAG="SsaiDesk"
    private val io=Executors.newSingleThreadExecutor()
    private val main=Handler(Looper.getMainLooper())
    private val gson=Gson()
    var account by mutableStateOf<Account?>(null);private set
    var update by mutableStateOf<AppUpdate?>(null);private set
    /** The words to show while the service is being repaired, or empty. */
    var closed by mutableStateOf("");private set
    var flags by mutableStateOf<Map<String,Boolean>>(emptyMap());private set
    var busy by mutableStateOf(false);private set
    /** An update that need not be done is offered once per start of the app. */
    var later by mutableStateOf(false)
    private var asked=0L
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-desk",Context.MODE_PRIVATE)
    fun on(flag:String)=flags[flag]!=false
    /** Telling the desk whether a shared skill worked. Off until the owner turns it on. */
    fun tells(c:Context)=prefs(c).getBoolean("tells",false)
    fun setTells(c:Context,v:Boolean)=prefs(c).edit().putBoolean("tells",v).apply()

    /** Reads what was known last, so that a phone without a connection still knows who is signed in. */
    fun start(c:Context){
        val p=prefs(c)
        account=runCatching{gson.fromJson(p.getString("account",null),Account::class.java)}.getOrNull()
        val before=Thread.getDefaultUncaughtExceptionHandler()
        if(before !is Watch)Thread.setDefaultUncaughtExceptionHandler(Watch(c.applicationContext,before))
    }
    /** Keeps where the app fell, never what was on the screen or said: messages can hold a customer's words. */
    private class Watch(val c:Context,val next:Thread.UncaughtExceptionHandler?):Thread.UncaughtExceptionHandler{
        override fun uncaughtException(t:Thread,e:Throwable){runCatching{prefs(c).edit().putString("fell",gson.toJson(mapOf("message" to fault(e),"stack" to trace(e)))).commit()};next?.uncaughtException(t,e)}
    }
    internal fun fault(e:Throwable)=generateSequence(e){it.cause}.take(5).last().javaClass.name
    internal fun trace(e:Throwable)=generateSequence(e){it.cause}.take(5).joinToString("\n"){x->x.javaClass.name+"\n"+x.stackTrace.take(25).joinToString("\n"){"  "+it}}.take(6000)

    fun hello(context:Context,now:Boolean=false,done:()->Unit={}){
        val c=context.applicationContext;val at=System.currentTimeMillis()
        if(!now&&at-asked<60_000)return
        // Emulators are not customers' phones; tests bring a server of their own.
        if(LinkCenter.relay==LinkTalk.HOME&&Build.HARDWARE in listOf("ranchu","goldfish"))return
        asked=at
        io.execute{runCatching{
            val info=c.packageManager.getPackageInfo(c.packageName,0)
            @Suppress("DEPRECATION") val code=info.versionCode
            LinkCenter.quietly(c)
            val o=LinkCenter.api(c,"POST","/ssai/hello",mapOf("model" to Build.MODEL,"android" to Build.VERSION.RELEASE,"code" to code,"app" to info.versionName.orEmpty()))
            prefs(c).getString("fell",null)?.let{raw->
                val f=gson.fromJson(raw,JsonObject::class.java)
                LinkCenter.api(c,"POST","/ssai/errors",mapOf("app" to info.versionName.orEmpty(),"phone" to Build.MODEL+" · Android "+Build.VERSION.RELEASE,"message" to f["message"].asString,"stack" to f["stack"].asString))
                prefs(c).edit().remove("fell").apply()
            }
            main.post{take(c,o)}
        }.onFailure{Log.i(TAG,"hello: "+it.message)};main.post(done)}
    }
    private fun take(c:Context,o:JsonObject){
        set(c,runCatching{gson.fromJson(o.get("account"),Account::class.java)}.getOrNull())
        closed=if(o.get("closed")?.asBoolean==true)o.get("closed_note")?.asString.orEmpty().ifBlank{"지금 점검하고 있습니다. 전화 응대와 폰 안의 기능은 그대로 됩니다."} else ""
        flags=o.getAsJsonObject("flags")?.entrySet().orEmpty().associate{it.key to it.value.asBoolean}
        update=o.get("update")?.takeIf{it.isJsonObject}?.let{gson.fromJson(it,AppUpdate::class.java)}
        // Notices and answers stand with the phone's own notices, each once.
        val known=prefs(c).getStringSet("known",null).orEmpty();val fresh=mutableListOf<Pair<String,Notice>>()
        o.getAsJsonArray("notices")?.forEach{val n=it.asJsonObject;val id="n"+n["id"].asInt;if(id !in known)fresh+=id to Notice(time=n["at"].asLong*1000,title=n["title"].asString,text=n["body"].asString,page="notice",id=id)}
        o.getAsJsonArray("replies")?.forEach{val n=it.asJsonObject;val id="r"+n["id"].asInt+"-"+n["at"].asLong;if(id !in known)fresh+=id to Notice(time=n["at"].asLong*1000,title="문의에 답이 왔어요",text=n["reply"].asString,page="notice",id=id)}
        if(fresh.isNotEmpty()){
            SsaiStore.get(c).update{s->fresh.sortedBy{it.second.time}.fold(s){x,(_,n)->x.notice(n)}}
            prefs(c).edit().putStringSet("known",known+fresh.map{it.first}).apply()
        }
    }
    private fun set(c:Context,a:Account?){account=a;prefs(c).edit().putString("account",a?.let(gson::toJson)).apply()}

    private fun <T> work(c:Context,done:(T?,String)->Unit,block:()->T){
        busy=true
        io.execute{
            val r=runCatching{LinkCenter.quietly(c);block()};r.exceptionOrNull()?.let{Log.i(TAG,"desk: "+it.message)}
            main.post{busy=false;done(r.getOrNull(),r.exceptionOrNull()?.let{e->(e as? LinkCenter.Refused)?.why?.takeIf{w->w.any{it in '가'..'힣'}}?:"서버에 연결하지 못했습니다. 인터넷 연결을 확인해 주세요."}.orEmpty())}
        }
    }
    private fun enter(c:Context,path:String,body:Map<String,String>,done:(String)->Unit){
        work(c,{a:Account?,why->if(a!=null)set(c,a);done(why)}){
            val info=c.packageManager.getPackageInfo(c.packageName,0)
            @Suppress("DEPRECATION") LinkCenter.api(c,"POST","/ssai/hello",mapOf("model" to Build.MODEL,"android" to Build.VERSION.RELEASE,"code" to info.versionCode,"app" to info.versionName.orEmpty()))
            gson.fromJson(LinkCenter.api(c,"POST",path,body).get("account"),Account::class.java)
        }
    }
    fun signUp(c:Context,login:String,password:String,name:String,done:(String)->Unit)=enter(c,"/ssai/signup",mapOf("login" to login,"password" to password,"name" to name),done)
    fun signIn(c:Context,login:String,password:String,done:(String)->Unit)=enter(c,"/ssai/login",mapOf("login" to login,"password" to password),done)
    /** This phone's number at the desk. */
    internal fun number(c:Context):String{LinkCenter.quietly(c);return java.security.MessageDigest.getInstance("SHA-256").digest(("ssai-owner:"+LinkCenter.secret(c)).toByteArray()).joinToString(""){"%02x".format(it)}}
    fun google(c:Context,token:String,done:(String)->Unit)=enter(c,"/ssai/google",mapOf("token" to token),done)
    /** An address that opens the desk once, for the phone's own browser. */
    fun desk(c:Context,done:(String?,String)->Unit)=work(c,done){LinkCenter.relay+LinkCenter.api(c,"POST","/ssai/desk",emptyMap<String,String>()).get("url").asString}
    fun signOut(c:Context,done:(String)->Unit)=work(c,{r:Boolean?,why->if(r==true)set(c,null);done(why)}){LinkCenter.api(c,"POST","/ssai/logout",emptyMap<String,String>());true}
    fun leaveGoogle(c:Context,token:String,done:(String)->Unit)=work(c,{r:Boolean?,why->if(r==true)set(c,null);done(why)}){LinkCenter.api(c,"POST","/ssai/leave",mapOf("google" to token));true}
    fun leave(c:Context,password:String,done:(String)->Unit)=work(c,{r:Boolean?,why->if(r==true)set(c,null);done(why)}){LinkCenter.api(c,"POST","/ssai/leave",mapOf("password" to password));true}
    fun password(c:Context,old:String,new:String,done:(String)->Unit)=work(c,{_:Boolean?,why->done(why)}){LinkCenter.api(c,"POST","/ssai/password",mapOf("old" to old,"password" to new));true}

    // ---- Keeping the shop on the server ----
    /** The shop, its crews, sets and requests. Calls, records, chats and customers' numbers stay on the phone. */
    internal fun pack(s:AppState)=mapOf("shop" to s.shop,"crews" to s.crews,"lines" to s.lines.map{it.copy(exceptions=emptyList())},"favors" to s.favors)
    internal data class Packed(val shop:Shop?=null,val crews:List<Crew>?=null,val lines:List<PhoneLine>?=null,val favors:List<Favor>?=null)
    internal fun unpack(s:AppState,p:Packed)=s.copy(shop=p.shop?:s.shop,crews=p.crews?:s.crews,lines=p.lines?.takeIf{it.isNotEmpty()}?.map{l->l.copy(exceptions=s.lines.find{it.id==l.id}?.exceptions.orEmpty())}?:s.lines,favors=p.favors?:s.favors,start=Start.DONE)
    fun keep(c:Context,done:(String)->Unit){val data=pack(SsaiStore.get(c).state);work(c,{_:Boolean?,why->done(why)}){LinkCenter.api(c,"POST","/ssai/backup",mapOf("data" to data));true}}
    data class Kept(val at:Long=0,val phone:String="",internal val data:Packed?=null)
    fun kept(c:Context,done:(Kept?,String)->Unit)=work(c,done){val o=LinkCenter.api(c,"GET","/ssai/backup");if(o.get("data")?.isJsonObject!=true)Kept() else Kept(o["at"].asLong*1000,o["phone"].asString,gson.fromJson(o["data"],Packed::class.java))}
    fun bring(c:Context,k:Kept){k.data?.let{p->SsaiStore.get(c).update{unpack(it,p)}}}

    // ---- Asking and sharing ----
    fun ask(c:Context,text:String,done:(String)->Unit)=work(c,{_:Boolean?,why->done(why)}){LinkCenter.api(c,"POST","/ssai/tickets",mapOf("body" to text));true}
    fun asks(c:Context,done:(List<Inquiry>)->Unit)=work(c,{r:List<Inquiry>?,_->done(r.orEmpty())}){LinkCenter.api(c,"GET","/ssai/tickets").getAsJsonArray("rows").map{gson.fromJson(it,Inquiry::class.java)}}
    fun shares(c:Context,done:(List<SharedSkill>)->Unit)=work(c,{r:List<SharedSkill>?,_->done(r.orEmpty())}){LinkCenter.api(c,"GET","/ssai/skills/mine").getAsJsonArray("rows").map{gson.fromJson(it,SharedSkill::class.java)}}
    /** What would be sent: the steps, without the sentences the owner said, which can hold names and places. */
    internal fun clean(s:Skill)=SkillFile.write(s.copy(phrases=s.phrases.filter{AppTalk.slots(it).toSet()==s.slots.toSet()&&s.slots.isNotEmpty()}.takeLast(3)))
    fun share(c:Context,s:Skill,done:(String)->Unit)=work(c,{_:Boolean?,why->done(why)}){LinkCenter.api(c,"POST","/ssai/skills/share",mapOf("file" to clean(s),"version" to InstalledApps.version(c,s.pkg)));true}
    /** Only for a skill the server knows, and only when the owner has agreed. No words, no screen, no values. */
    fun result(context:Context,s:Skill,ok:Boolean,step:Int){
        val c=context.applicationContext
        if(!tells(c))return
        val known=HomeFeed.doc.skills.find{it.shared=="shared"&&AppTalk.squash(it.goal)==AppTalk.squash(s.goal)&&(it.pkg.isEmpty()||it.pkg==s.pkg)}?:return
        io.execute{runCatching{LinkCenter.api(c,"POST","/ssai/skills/result",mapOf("skill" to known.id,"ok" to ok,"step" to step.toString(),"version" to InstalledApps.version(c,s.pkg)))}.onFailure{Log.i(TAG,"result: "+it.message)}}
    }
    /** A notice that was pushed. The words come again with the next hello, so only the bell rings here. */
    fun told(c:Context,d:Map<String,String>){
        val m=c.getSystemService(NotificationManager::class.java)
        m.createNotificationChannel(NotificationChannel("desk-notice","SSAI 공지",NotificationManager.IMPORTANCE_DEFAULT))
        val open=PendingIntent.getActivity(c,71,Intent(c,MainActivity::class.java).setAction("open:notices").putExtra("page","notices").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        runCatching{m.notify(71,NotificationCompat.Builder(c,"desk-notice").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(d["title"].orEmpty()).setContentText(d["text"].orEmpty()).setStyle(NotificationCompat.BigTextStyle().bigText(d["text"].orEmpty())).setContentIntent(open).setAutoCancel(true).build())}
        hello(c,true)
    }
    internal fun forget(c:Context){prefs(c).edit().clear().commit();account=null;update=null;closed="";flags=emptyMap();later=false;asked=0}
}

// ---- On the screen ----
/** Over the whole app: the update that has to be made, or one that can wait. */
@Composable internal fun DeskGate(){
    val c=LocalContext.current;val u=Desk.update?:return
    if(!u.required&&Desk.later)return
    fun open()=runCatching{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(u.url)))}
    Dialog({if(!u.required)Desk.later=true},DialogProperties(dismissOnBackPress=!u.required,dismissOnClickOutside=!u.required)){
        Column(Modifier.background(Color.White,RoundedCornerShape(22.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Label("새 버전 "+u.name,20f,780)
            Label(if(u.required)"이 버전부터는 업데이트해야 계속 쓸 수 있습니다. 지금 앱 위에 설치하면 내용은 그대로 남습니다." else "지금 앱 위에 설치하면 내용은 그대로 남습니다.",14f,400,Muted,line=1.6f)
            if(u.note.isNotBlank())Label(u.note,14f,450,line=1.6f)
            if(u.url.startsWith("https://"))DeskButton("업데이트 받기"){open()} else DeskInfo("받을 주소가 아직 없습니다. 관리자에게 문의해 주세요.")
            if(!u.required)Plain("나중에"){Desk.later=true}
        }
    }
}
@Composable internal fun ClosedLine(){
    if(Desk.closed.isNotEmpty())Box(Modifier.fillMaxWidth().background(Color(0xfffff1db)).padding(horizontal=18.dp,vertical=9.dp)){Label(Desk.closed,13f,600,Color(0xff7a4b00),line=1.5f)}
}
@Composable internal fun AccountScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val me=Desk.account
    if(me==null){SignScreen(nav,notify);return}
    var kept by remember{mutableStateOf<Desk.Kept?>(null)};var mine by remember{mutableStateOf<List<SharedSkill>>(emptyList())}
    var bring by remember{mutableStateOf(false)};var out by remember{mutableStateOf(false)};var change by remember{mutableStateOf(false)};var leave by remember{mutableStateOf(false)}
    LaunchedEffect(me.login){Desk.kept(c){k,_->kept=k};Desk.shares(c){mine=it}}
    Page("계정",nav){
        DeskCard{DeskRow(me.name,me.login+(if(me.google)" · 구글 로그인" else ""),{DeskBadge(icon=SsaiIcons.Profile,size=44.dp)},false)}
        DeskHeading("서버에 보관")
        DeskInfo("우리 가게, 크루(가르친 자료 포함), 응대 세트, 부탁을 서버에 보관해 두면 다른 폰에서 가져올 수 있습니다. 통화 기록, 대화, 손님 번호는 보내지 않습니다.")
        kept?.let{DeskInfo(if(it.at==0L)"아직 보관한 것이 없습니다." else "마지막 보관 · "+timeText(it.at)+" · "+it.phone)}
        DeskButton("지금 내용 보관하기",enabled=!Desk.busy){Desk.keep(c){why->notify(why.ifEmpty{"서버에 보관했습니다."});if(why.isEmpty())Desk.kept(c){k,_->kept=k}}}
        if((kept?.at?:0L)>0)Plain("보관한 것 가져오기"){bring=true}
        DeskHeading("내가 공유한 스킬")
        if(mine.isEmpty())DeskInfo("아직 없습니다. 스킬 화면에서 ‘다른 사람과 공유하기’를 누르면 확인을 거쳐 공개됩니다.")
        else DeskCard{mine.forEach{DeskRow(it.goal,it.app+" · "+it.said,chevron=false)}}
        DeskHeading("계정 관리")
        if(!me.google){GoogleButton("구글 계정 연결하기",notify){t->Desk.google(c,t){why->notify(why.ifEmpty{"구글 계정을 연결했습니다."})}};Plain("비밀번호 바꾸기"){change=true}}
        Plain("로그아웃"){out=true}
        Danger("계정 탈퇴"){leave=true}
    }
    if(bring)Confirm("보관한 것 가져오기","이 폰의 우리 가게, 크루, 응대 세트, 부탁이 보관한 내용으로 바뀝니다. 통화 기록과 대화는 그대로입니다.",{bring=false}){kept?.let{Desk.bring(c,it)};notify("가져왔습니다.")}
    if(out)Confirm("로그아웃","이 폰에 있는 내용은 그대로 남습니다.",{out=false}){Desk.signOut(c){why->notify(why.ifEmpty{"로그아웃했습니다."})}}
    if(change)PasswordSheet({change=false}){a,b->Desk.password(c,a,b){why->notify(why.ifEmpty{"비밀번호를 바꿨습니다. 다른 폰에서는 로그아웃됩니다."});if(why.isEmpty())change=false}}
    if(leave){
        var p by remember{mutableStateOf("")}
        Sheet("계정 탈퇴",{leave=false}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            DeskInfo("서버에 보관한 내용과 문의가 지워지고 되돌릴 수 없습니다. 이 폰에 있는 내용은 남습니다.")
            if(me.google)GoogleButton("구글로 확인하고 탈퇴하기",notify){t->Desk.leaveGoogle(c,t){why->notify(why.ifEmpty{"탈퇴했습니다."});if(why.isEmpty())leave=false}}
            else Input("지금 비밀번호",p,{p=it},secret=true)
            if(!me.google)Danger("탈퇴하기"){Desk.leave(c,p){why->notify(why.ifEmpty{"탈퇴했습니다."});if(why.isEmpty())leave=false}}
        }}
    }
}
@Composable private fun PasswordSheet(close:()->Unit,save:(String,String)->Unit){
    var old by remember{mutableStateOf("")};var new by remember{mutableStateOf("")}
    Sheet("비밀번호 바꾸기",close){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Input("지금 비밀번호",old,{old=it},secret=true);Input("새 비밀번호 (8자 이상)",new,{new=it},secret=true)
        Primary("바꾸기",old.isNotEmpty()&&new.length>=8&&!Desk.busy){save(old,new)}
    }}
}
@Composable private fun SignScreen(nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current
    var own by remember{mutableStateOf(false)};var join by remember{mutableStateOf(false)};var id by remember{mutableStateOf("")};var pass by remember{mutableStateOf("")};var name by remember{mutableStateOf("")}
    Page(if(join)"회원가입" else "로그인",nav){
        DeskInfo("로그인하지 않아도 전화 받기와 액션은 그대로 쓸 수 있습니다. 로그인하면 가게와 크루를 서버에 보관하고, 배운 스킬을 다른 사람과 나눌 수 있습니다.")
        if(!own){
            GoogleButton("Google로 계속하기",notify){t->Desk.google(c,t){why->notify(why.ifEmpty{"로그인했습니다."})}}
            DeskInfo("처음이면 바로 가입됩니다. 구글에서 이름과 이메일만 받습니다.")
            DeskLink("아이디와 비밀번호로 로그인"){own=true}
            return@Page
        }
        if(join)Input("이름",name,{name=it.take(30)})
        Input("아이디",id,{id=it.trim().take(60)},placeholder="영문 소문자와 숫자 4자 이상")
        Input("비밀번호",pass,{pass=it.take(100)},placeholder=if(join)"8자 이상" else "",secret=true)
        val ready=id.length>=4&&pass.length>=(if(join)8 else 1)&&(!join||name.isNotBlank())&&!Desk.busy
        val end:(String)->Unit={why->if(why.isEmpty()){pass="";notify(if(join)"가입했습니다." else "로그인했습니다.")} else notify(why)}
        Primary(if(join)"가입하기" else "로그인하기",ready){if(join)Desk.signUp(c,id,pass,name.trim(),end) else Desk.signIn(c,id,pass,end)}
        if(join||Desk.on("signup"))Plain(if(join)"이미 계정이 있어요" else "처음이에요. 가입할게요"){join=!join}
    }
}
/** White, with the four-colour G, as Google asks of such a button. */
@Composable internal fun GoogleButton(text:String,notify:(String)->Unit,done:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope();var open by remember{mutableStateOf(false)}
    val end:(Pair<String,String>)->Unit={(t,why)->open=false;if(t.isNotEmpty())done(t) else if(why.isNotEmpty())notify(why)}
    val list=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()){end(GoogleSign.read(it.data))}
    Row(Modifier.fillMaxWidth().heightIn(min=52.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(1.dp,Color(0xff747775),RoundedCornerShape(14.dp)).clickable(!open&&!Desk.busy,role=androidx.compose.ui.semantics.Role.Button){
        open=true
        val fake=GoogleSign.fake;if(fake!=null)scope.launch{end(fake(Desk.number(c)) to "")} else GoogleSign.start(c,{list.launch(it)}){end("" to it)}
    }.padding(horizontal=14.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.google_g),null,Modifier.size(20.dp));Spacer(Modifier.width(10.dp));Label(text,15f,650,Color(0xff1f1f1f))
    }
}
/** One notice from the desk, whole. */
@Composable internal fun NoticeScreen(store:SsaiStore,nav:Navigation,id:String){
    val n=store.state.notices.lastOrNull{it.id==id}
    if(n==null){Missing(nav);return}
    Page("알림",nav){Label(n.title,20f,760,line=1.4f);DeskInfo(timeText(n.time));Label(n.text,15f,400,line=1.7f)}
}
@Composable internal fun AskBlock(notify:(String)->Unit){
    val c=LocalContext.current
    var text by remember{mutableStateOf("")};var past by remember{mutableStateOf<List<Inquiry>>(emptyList())}
    LaunchedEffect(Unit){Desk.asks(c){past=it}}
    DeskHeading("문의하기")
    if(Desk.on("ask")){
        DeskInfo("적은 글과 앱 버전, 기종만 보냅니다. 답이 오면 메뉴의 알림에 남습니다.")
        Input("문의 내용",text,{text=it.take(2000)},true,"예) 택시 부르기가 도착지에서 멈춰요")
        Primary("보내기",text.isNotBlank()&&!Desk.busy){Desk.ask(c,text.trim()){why->notify(why.ifEmpty{"보냈습니다."});if(why.isEmpty()){text="";Desk.asks(c){past=it}}}}
    }
    if(past.isNotEmpty())DeskCard{past.forEach{DeskRow(it.body,it.reply.ifBlank{"답변을 기다리는 중"}+" · "+timeText(it.at*1000),chevron=false)}}
}
