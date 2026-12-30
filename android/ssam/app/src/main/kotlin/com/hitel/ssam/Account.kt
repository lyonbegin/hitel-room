package com.hitel.ssam

/** 시험하는 동안 로그인을 권하는 단추와 메뉴를 감춘다. 다시 켜려면 true로 바꾼다 */
internal const val LOGIN=false
internal const val LATER="친구와 함께 하기는 아직 준비 중이에요."

// 로그인, 가입, 로그아웃, 비밀번호, 탈퇴, 공지와 문의, 버전 안내
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.*

private val wrong=Color(0xFFB3261E)
private fun why(e:Exception)=when(e){is CloudError->e.message.orEmpty();is IOException->"인터넷 연결을 확인해 주세요.";else->"잠깐 문제가 생겼어요. 다시 시도해 주세요."}
/** 서버에 물어보고, 안 되면 까닭을 글로 돌려준다 */
private suspend fun <T> asking(tell:(String)->Unit,go:()->T):T?=try{withContext(Dispatchers.IO){go()}}catch(e:CancellationException){throw e}catch(e:Exception){tell(why(e));null}
private fun dayOf(t:String)=runCatching{Instant.parse(t).atZone(ZoneId.of("Asia/Seoul")).let{"${it.monthValue}월 ${it.dayOfMonth}일"}}.getOrDefault("")

@Composable private fun Box1(label:String,value:String,tag:String,secret:Boolean=false,change:(String)->Unit)=
    OutlinedTextField(value,{change(it.take(100))},Modifier.fillMaxWidth().padding(bottom=8.dp).testTag(tag),singleLine=true,visualTransformation=if(secret)PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,label={Text(label)})

@Composable internal fun LoginSheet(vm:TutorModel,close:()->Unit){
    val home=LocalActivity.current
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var join by remember{mutableStateOf(false)}
    var login by remember{mutableStateOf(Cloud.person?.login.orEmpty())}
    var name by remember{mutableStateOf("")}
    var pass by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    Sheet(if(join)"회원가입" else "로그인",close){
        if(join)Box1("이름",name,"login-name"){name=it;note=""}
        Box1("아이디",login,"login-id"){login=it.trim();note=""}
        Box1(if(join)"비밀번호 (8자 이상)" else "비밀번호",pass,"login-pass",true){pass=it;note=""}
        if(note.isNotEmpty())Para(note,14,20,400,wrong,Modifier.padding(bottom=8.dp).testTag("login-note"))
        Btn(if(busy)"잠시만요…" else if(join)"가입하고 시작하기" else "로그인",Modifier.testTag("login-go"),enabled=!busy){
            if(login.isBlank()||pass.isEmpty()||join&&name.isBlank())note="빈칸을 채워 주세요."
            else{busy=true;scope.launch{
                val got=asking({note=it}){Cloud.enter(join,login,pass,name)}
                if(got!=null){
                    val (p,key)=got
                    close()
                    if(People.mustSwap(ctx,p.id)&&home is MainActivity)home.runOnUiThread{home.switchTo(p.id);Cloud.settle(p,key)}
                    else{People.adopt(ctx,p.id);Cloud.settle(p,key);Sync.now(vm);TownCloud.soon(3000);vm.explore.store.refresh(true)}
                }
                busy=false
            }}
        }
        if(join||Cloud.on("signup"))TextButton({join=!join;note=""},Modifier.testTag("login-mode")){Text(if(join)"이미 계정이 있어요" else "처음이에요 · 회원가입",color=green)}
        Muted13("로그인하면 대화와 수업을 서버에 저장해 다른 폰에서도 이어 갈 수 있어요.",Modifier.padding(top=4.dp))
    }
}

@Composable internal fun SignedPart(vm:TutorModel){
    val home=LocalActivity.current
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var leaving by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    var pass by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val p=Cloud.person
    LaunchedEffect(Unit){Sync.load(vm)}
    fun out(forget:String=""){
        fun go(){Cloud.leave();if(home is MainActivity)home.switchTo("") else People.swap(ctx,"");if(forget.isNotEmpty())People.forget(ctx,forget)}
        if(home==null)go() else home.runOnUiThread{go()}
    }
    Column(Modifier.fillMaxWidth().padding(bottom=18.dp)){
        if(p==null||Cloud.expired){
            Para(if(p==null)"로그인하지 않았어요" else "${p.name}님, 다시 로그인해 주세요",17,25,700)
            Muted13("로그인하지 않아도 쌤과 대화할 수 있어요. 로그인하면 기록을 서버에 저장해요.",Modifier.padding(top=2.dp,bottom=10.dp))
            Btn(if(p==null)"로그인 · 회원가입" else "다시 로그인",Modifier.testTag("account-login")){vm.loginSheet=true}
            if(p!=null)TextButton({leaving="out"},Modifier.testTag("account-out")){Text("이 폰에서 로그아웃",color=gray)}
        }else{
            Para(p.name,18,26,700,modifier=Modifier.testTag("account-name"));Muted13(p.login)
            Muted13(when{Sync.busy->"기록을 저장하고 있어요…";Sync.problem.isNotEmpty()->"아직 저장하지 못했어요. "+Sync.problem;Sync.last>0->"서버에 저장됨 · "+dateLabel(Sync.last);else->"아직 저장하지 않았어요."},Modifier.padding(top=8.dp).testTag("sync-state"))
            Actions2{
                BoxBtn("지금 저장",Modifier.testTag("sync-now"),size=14,height=42.dp){Sync.now(vm)}
                BoxBtn("비밀번호 바꾸기",size=14,height=42.dp){vm.page("settings-password")}
                BoxBtn("로그아웃",Modifier.testTag("account-out"),size=14,height=42.dp){leaving="out"}
            }
            TextButton({leaving="quit";note="";pass=""},Modifier.testTag("account-quit")){Text("회원 탈퇴",color=gray)}
        }
    }
    if(leaving=="out")AlertDialog({leaving=""},title={Heading("로그아웃할까요?")},text={Text("이 폰의 기록은 따로 보관했다가 다시 로그인하면 보여 드려요."+if(Sync.problem.isNotEmpty())" 아직 서버에 저장하지 못한 기록은 이 폰에만 남아요." else "")},
        confirmButton={TextButton({if(!busy){busy=true;Sync.now(vm){scope.launch{withContext(Dispatchers.IO){runCatching{Cloud.ask("POST","/v1/logout",emptyMap<String,String>())}};leaving="";busy=false;out()}}}},Modifier.testTag("account-out-go")){Text(if(busy)"잠시만요…" else "로그아웃")}},dismissButton={TextButton({leaving=""}){Text("취소")}})
    if(leaving=="quit"&&p!=null)AlertDialog({leaving=""},title={Heading("정말 탈퇴할까요?")},text={Column{Text("서버와 이 폰에 있는 대화, 수업, 책과 만든 새 책이 모두 사라지고 되돌릴 수 없어요.");Spacer(Modifier.height(10.dp));Box1("비밀번호",pass,"quit-pass",true){pass=it;note=""};if(note.isNotEmpty())Text(note,color=wrong)}},
        confirmButton={TextButton({if(!busy){busy=true;scope.launch{val ok=asking({note=it}){Cloud.ask("DELETE","/v1/me",mapOf("password" to pass))};busy=false;if(ok!=null){leaving="";out(p.id)}}}}){Text("탈퇴",color=wrong)}},dismissButton={TextButton({leaving=""}){Text("취소")}})
}

@Composable internal fun PasswordPart(vm:TutorModel){
    val scope=rememberCoroutineScope()
    var old by remember{mutableStateOf("")}
    var next by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    Box1("지금 비밀번호",old,"pass-old",true){old=it;note=""}
    Box1("새 비밀번호 (8자 이상)",next,"pass-new",true){next=it;note=""}
    if(note.isNotEmpty())Para(note,14,20,400,wrong,Modifier.padding(bottom=8.dp))
    Btn("바꾸기"){scope.launch{if(asking({note=it}){Cloud.ask("POST","/v1/password",mapOf("old" to old,"password" to next))}!=null){vm.notice="비밀번호를 바꿨어요. 다른 폰은 다시 로그인해야 해요.";vm.back()}}}
}

@Composable internal fun HelpPart(vm:TutorModel){
    val scope=rememberCoroutineScope()
    var rows by remember{mutableStateOf<List<Ticket>>(emptyList())}
    var text by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    suspend fun look(){if(Cloud.signedIn)asking({note=it}){Cloud.tickets()}?.let{rows=it}}
    LaunchedEffect(Unit){Cloud.refresh();look()}
    Para("공지",17,25,700,modifier=Modifier.padding(bottom=6.dp))
    if(Cloud.info.notices.isEmpty())Muted13("새 공지가 없어요.")
    Cloud.info.notices.forEach{n->Column(Modifier.fillMaxWidth().padding(vertical=10.dp)){Para(n.title,15,22,600);Muted13(dayOf(n.created_at));if(n.body.isNotEmpty())Para(n.body,15,23,modifier=Modifier.padding(top=4.dp))};Line3()}
    Para("문의",17,25,700,modifier=Modifier.padding(top=22.dp,bottom=6.dp))
    if(!Cloud.signedIn){Muted13("로그인하면 문의를 남기고 답변을 받을 수 있어요.",Modifier.padding(bottom=8.dp));Btn("로그인"){vm.loginSheet=true};return}
    OutlinedTextField(text,{text=it.take(2000);note=""},Modifier.fillMaxWidth().heightIn(min=110.dp).testTag("ticket"),label={Text("불편한 점이나 궁금한 점을 적어 주세요")})
    if(note.isNotEmpty())Para(note,14,20,400,wrong,Modifier.padding(top=6.dp))
    Btn("보내기",Modifier.padding(top=8.dp).testTag("ticket-go"),enabled=text.isNotBlank()){scope.launch{if(asking({note=it}){Cloud.write(text)}!=null){text="";look()}}}
    rows.forEach{t->Column(Modifier.fillMaxWidth().padding(vertical=12.dp)){
        Muted13(dayOf(t.created_at)+" · "+if(t.reply.isEmpty())"답변을 기다리고 있어요" else "답변 완료");Para(t.body,15,23)
        if(t.reply.isNotEmpty())Para(t.reply,15,23,modifier=Modifier.padding(top=8.dp).fillMaxWidth().background(webSoft,RoundedCornerShape(10.dp)).padding(12.dp))
    };Line3()}
}

/** 관리 화면에서 잠시 끈 기능 */
@Composable internal fun Resting(vm:TutorModel,name:String,inner:Boolean=false){
    Column(Modifier.fillMaxSize().background(Color.White)){
        TopBar(name,if(inner){{vm.back()}} else null){if(!inner)MenuButton{vm.explore.menu=true}}
        Box(Modifier.padding(16.dp).testTag("resting")){Empty("$name 기능은 잠시 쉬고 있어요. 준비되면 다시 열게요.")}
    }
}

/** 앱을 열 때: 설정과 기록을 받고, 점검과 새 버전을 알린다 */
@Composable internal fun CloudGate(vm:TutorModel){
    val ctx=LocalContext.current
    LaunchedEffect(vm){Cloud.refresh();if(Cloud.signedIn){Sync.now(vm);TownCloud.now()}}
    val i=Cloud.info
    var shut by remember{mutableStateOf(false)}
    var later by remember{mutableIntStateOf(ctx.getSharedPreferences("ssam_account",0).getInt("later",0))}
    if(i.closed&&!shut)AlertDialog({shut=true},title={Heading("점검하고 있어요")},text={Text(i.closed_note.ifEmpty{"잠시 후 다시 열어 주세요. 폰에 있는 책과 기록은 그대로 볼 수 있어요."})},confirmButton={TextButton({shut=true}){Text("확인")}})
    val u=i.update
    if(u!=null&&(u.required||later!=u.code)){
        fun put(){later=u.code;ctx.getSharedPreferences("ssam_account",0).edit().putInt("later",u.code).apply()}
        AlertDialog({if(!u.required)put()},modifier=Modifier.testTag("update"),title={Heading(if(u.required)"업데이트가 필요해요" else "새 버전이 나왔어요")},text={Text(listOf(u.name,u.note).filter{it.isNotEmpty()}.joinToString("\n"))},
            confirmButton={if(u.url.startsWith("https://"))TextButton({runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(u.url)))}.onFailure{vm.notice="인터넷 앱을 열 수 없어요."}}){Text("업데이트")}},
            dismissButton={if(!u.required)TextButton({put()}){Text("나중에")}})
    }
}
