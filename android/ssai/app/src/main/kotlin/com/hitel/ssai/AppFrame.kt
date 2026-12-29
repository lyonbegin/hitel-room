package com.hitel.ssai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aicallagent.app.CallAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// What every screen shares: states, the menu behind the three lines, and the settings.

/** The one set of states for requests, skills, sets and crews. */
internal enum class ItemState(val label:String,val tone:Tone){DRAFT("준비 중",Tone.GRAY),TRY("시험 필요",Tone.ORANGE),ON("사용 중",Tone.GREEN),CHECK("확인 필요",Tone.ORANGE),OFF("멈춤",Tone.GRAY)}
@Composable internal fun StateChip(s:ItemState)=Chip(s.label,s.tone)

/** A screen about one thing: back on the left, and what can be done with the whole thing behind the dots. */
@Composable internal fun DetailPage(title:String,nav:Navigation,more:List<Pair<String,()->Unit>> = emptyList(),content:@Composable ColumnScope.()->Unit){
    var open by remember{mutableStateOf(false)}
    DeskPage(title,nav,emptyList(),0,back=true,right={if(more.isNotEmpty())IconTap(Lucide.More,"더 보기"){open=true}}){
        Spaced(content=content)
    }
    if(open)Sheet("더 보기",{open=false}){more.forEach{(name,act)->ChoiceRow(name){open=false;act()}}}
}
/** The first thing on a detail screen: its state, what that means, and the one button that matters most. */
@Composable internal fun StateHead(s:ItemState,origin:String,said:String,button:String="",act:()->Unit={}){
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Chips{StateChip(s);Chip(origin,Tone.GRAY)}
        DeskInfo(said)
        if(button.isNotEmpty()){if(s==ItemState.ON)Plain(button,act) else DeskButton(button,open=act)}
    }
}

// ---- Permissions, asked for in one place ----
internal data class PhoneNeed(val key:String,val title:String,val why:String,val ok:Boolean,val must:Boolean)
internal object Needs {
    private fun has(c:Context,vararg p:String)=p.all{ContextCompat.checkSelfPermission(c,it)==PackageManager.PERMISSION_GRANTED}
    fun all(c:Context):List<PhoneNeed> = CallCenter.needs(c).filter{it.key!="model"}.map{PhoneNeed(it.key,it.title,it.detail,it.ok,it.required)}+listOf(
        PhoneNeed("sms","문자 보내기","영상 상담 주소를 상대방에게 문자로 보냅니다. 다른 문자는 보내기 전 화면까지만 열어 드립니다.",has(c,Manifest.permission.SEND_SMS),false),
        PhoneNeed("camera","카메라","영상 상담에서 내 얼굴을 보여 줄 때만 씁니다.",has(c,Manifest.permission.CAMERA),false),
        PhoneNeed("mic","마이크","액션에서 말로 시킬 때 씁니다.",has(c,Manifest.permission.RECORD_AUDIO),false))
    fun access()=CallAccessibilityService.isServiceConnected()
    /** Only what the owner has turned on and cannot work until they do something about it. */
    fun trouble(c:Context):String = when{
        CallPrefs.live(c)->CallCenter.needs(c).firstOrNull{it.required&&!it.ok}?.let{"전화 응대가 멈춰 있어요 · "+it.title}.orEmpty()
        AppPrefs.enabled(c)&&!access()->"앱 조작을 쓸 수 없어요 · 접근성에서 SSAI 켜기"
        Ears.missing(c)&&Mouths.missing(c)->"말을 알아듣는 파일과 목소리가 없어요 · 받기"
        Ears.missing(c)->"말을 알아듣는 파일이 없어요 · 받기"
        Mouths.missing(c)->"읽어 주는 목소리가 없어요 · 받기"
        else->""
    }
    fun page(c:Context)=if(CallPrefs.live(c)&&CallCenter.needs(c).any{it.key=="model"&&!it.ok})"models" else if(!CallPrefs.live(c)&&!(AppPrefs.enabled(c)&&!access())&&(Ears.missing(c)||Mouths.missing(c)))"voice" else "permissions"
}
/** One line instead of the whole explanation; it leads to the page that has it. */
@Composable internal fun NeedLine(nav:Navigation,text:String,page:String="permissions"){
    if(text.isEmpty())return
    Box(Modifier.fillMaxWidth().padding(vertical=6.dp).background(Color(0xfffff1db),RoundedCornerShape(14.dp)).padding(horizontal=14.dp)){DeskRow(text,"눌러서 해결하기"){nav.go(page)}}
}
@Composable internal fun rememberTrouble():String {
    val c=LocalContext.current
    var said by remember{mutableStateOf(Needs.trouble(c))}
    LaunchedEffect(Unit){while(true){delay(1500);said=Needs.trouble(c)}}
    return said
}
@Composable internal fun MenuTap(nav:Navigation){
    val bad=rememberTrouble().isNotEmpty()
    Box{IconTap(SsaiIcons.Menu,"메뉴"){nav.go("menu")};if(bad)Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(9.dp).background(Color(0xffd9482b),CircleShape))}
}
@Composable internal fun PermissionScreen(nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current
    var needs by remember{mutableStateOf(Needs.all(c))}
    LaunchedEffect(Unit){while(true){needs=Needs.all(c);delay(1000)}}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){r->needs=Needs.all(c);if(r.values.any{!it})notify("허용하지 않은 권한은 휴대폰의 앱 정보 › 권한에서 바꿀 수 있습니다.")}
    fun open(n:PhoneNeed)=openNeed(c,n.key){ask.launch(it)}
    Page("권한 점검",nav){
        val left=needs.filter{it.must&&!it.ok}
        DeskInfo(if(left.isEmpty())"전화 응대에 꼭 필요한 권한은 모두 준비됐습니다." else "전화 응대를 켜려면 ${left.size}가지가 더 필요합니다. 하나씩 눌러 주세요.")
        listOf("전화 응대에 꼭 필요" to needs.filter{it.must},"쓸 때 필요" to needs.filter{!it.must}).forEach{(name,list)->
            DeskHeading(name)
            DeskCard{list.sortedBy{it.ok}.forEach{n->DeskRow(n.title,n.why,{DeskBadge(if(n.ok)"✓" else "!")}){open(n)}}}
        }
        if(needs.any{it.key=="access"&&!it.ok}){
            DeskHeading("접근성에서 SSAI가 눌리지 않으면")
            DeskInfo("직접 설치한 앱은 안드로이드가 접근성을 막아 둡니다. 접근성에서 SSAI를 한 번 누른 뒤, 앱 정보 오른쪽 위 점 세 개에서 ‘제한된 설정 허용’을 선택하고 다시 켜 주세요.")
        }
        Plain("SSAI 앱 정보 열기"){runCatching{c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",c.packageName,null)))}}
    }
}
internal fun openNeed(c:Context,key:String,ask:(Array<String>)->Unit){
    when(key){
        "phone"->runCatching{c.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))}
        "permission"->ask(arrayOf(Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS,Manifest.permission.CALL_PHONE))
        "access"->runCatching{c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
        "number"->ask(arrayOf(Manifest.permission.READ_CALL_LOG))
        "notice"->if(Build.VERSION.SDK_INT>=33)ask(arrayOf("android.permission.POST_NOTIFICATIONS"))
        "sms"->ask(arrayOf(Manifest.permission.SEND_SMS))
        "camera"->ask(arrayOf(Manifest.permission.CAMERA))
        "mic"->ask(arrayOf(Manifest.permission.RECORD_AUDIO))
    }
}

// ---- The menu ----
internal fun version(c:Context)=runCatching{c.packageManager.getPackageInfo(c.packageName,0).versionName}.getOrNull().orEmpty()
@Composable internal fun MenuScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val shop=store.state.shop;val trouble=rememberTrouble()
    DeskPage("메뉴",nav,emptyList(),0,menu=false,right={IconTap(Lucide.X,"닫기",action=nav::back)}){
        Spacer(Modifier.height(14.dp))
        NeedLine(nav,trouble,Needs.page(c))
        DeskCard{DeskRow(shop.name.ifBlank{if(shop.personal)"내 정보" else "우리 가게"},if(shop.edited>0&&!shop.personal)listOf(shop.sector,shop.hoursText()).filter{it.isNotBlank()}.joinToString(" · ") else "이름과 영업시간을 한 번만 적으면 모든 크루가 씁니다.",{DeskBadge(icon=Lucide.House,size=44.dp)}){nav.go("shop")}}
        Spacer(Modifier.height(10.dp))
        DeskCard{DeskRow(Desk.account?.name?:"로그인",Desk.account?.login?:"가게와 크루를 서버에 보관하고 스킬을 나눕니다",{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("account")}}
        DeskHeading("알림과 관리")
        DeskCard{
            val open=store.state.cards.count{it.open}
            DeskRow("내가 확인할 일",if(open>0)"확인할 일 ${open}개" else "크루가 받은 전화에서 생긴 일",{DeskBadge(icon=SsaiIcons.Time)}){nav.go("works")}
            if(store.state.start!=Start.DONE)DeskRow("가게 한 벌로 시작하기","업종을 고르면 크루와 전화 응대가 준비됩니다",{DeskBadge(icon=SsaiIcons.Bag)}){nav.go("start")}
            val fresh=store.state.notices.count{!it.seen}
            DeskRow("알림",if(fresh>0)"새 알림 ${fresh}개" else "지난 알림",{DeskBadge(icon=SsaiIcons.Bell)}){nav.go("notices")}
            DeskRow("설정","AI, 음성, 통화, 권한",{DeskBadge(icon=Lucide.Settings2)}){nav.go("settings")}
            if(Desk.account?.admin==true)DeskRow("관리 서버","누르면 바로 열립니다",{DeskBadge(icon=SsaiIcons.Grid)}){Desk.desk(c){url,why->if(url==null)notify(why) else runCatching{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{notify("인터넷 앱을 열지 못했습니다.")}}}
            DeskRow("도움말과 문의","사용 방법, 문제 알리기",{DeskBadge(icon=Lucide.Info)}){nav.go("help")}
        }
        DeskInfo("SSAI "+version(c),Modifier.padding(top=18.dp))
    }
}
@Composable internal fun NoticesScreen(store:SsaiStore,nav:Navigation){
    val rows=store.state.notices.sortedByDescending{it.time}
    LaunchedEffect(Unit){if(store.state.notices.any{!it.seen})store.update{s->s.copy(notices=s.notices.map{it.copy(seen=true)})}}
    Page("알림",nav){
        if(rows.isEmpty())DeskZero("지난 알림이 없습니다.","전화가 오거나 맡긴 일이 끝나면 여기에 남습니다.")
        else DeskCard{rows.forEach{n->DeskRow(n.title,listOf(n.text.take(90),timeText(n.time)).filter{it.isNotBlank()}.joinToString(" · ")){nav.go(n.page.ifBlank{"home"},n.id)}}}
    }
}
@Composable internal fun HelpScreen(nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current
    Page("도움말과 문의",nav){
        listOf(
            "처음 시작하기" to "메뉴의 ‘가게 한 벌로 시작하기’에서 업종을 고르면 크루, 응대 세트, 부탁이 준비됩니다. 우리 가게 정보를 적고, 시험 전화를 해 본 뒤 받기에서 켜세요.",
            "전화는 어떻게 받나요" to "갤럭시의 텍스트 통화를 이용합니다. 통화 중에는 삼성 통화 화면이 보여야 크루가 듣고 답할 수 있습니다. 알림의 ‘내가 이어받기’를 누르면 바로 이어받습니다.",
            "크루가 모르는 것을 물어보면" to "지어내지 않고 용건을 받아 둡니다. 메뉴의 ‘내가 확인할 일’에서 답을 적어 주면 크루가 배우고 다음부터 직접 답합니다.",
            "예약을 확정해 주나요" to "지금은 접수까지만 합니다. 업무 카드에서 캘린더에 넣고, 확인 문자를 열어 직접 보내세요.",
            "내용은 어디에 저장되나요" to "이 휴대폰에 저장합니다. 로그인하고 ‘지금 내용 보관하기’를 누르면 우리 가게, 크루, 응대 세트, 부탁만 서버에도 둡니다. 고른 AI에는 답을 만드는 데 필요한 말이 전송됩니다. 폰 안의 AI를 고르면 전송하지 않습니다."
        ).forEach{(q,a)->Fold(q){Label(a,14f,400,line=1.7f)}}
        AskBlock(notify)
        DeskHeading("문제 알리기")
        DeskInfo("앱 버전과 휴대폰 정보, 준비되지 않은 항목을 글로 만들어 드립니다. 보낼 곳은 직접 고르세요. 통화 내용과 전화번호는 넣지 않습니다.")
        Plain("문제 내용 만들어 보내기"){
            val text="SSAI "+version(c)+"\n"+Build.MANUFACTURER+" "+Build.MODEL+" · Android "+Build.VERSION.RELEASE+"\n준비되지 않은 것: "+Needs.all(c).filter{!it.ok}.joinToString(", "){it.title}.ifBlank{"없음"}+"\n전화 AI: "+Ai.name(c,AiUse.CALL)+"\n\n어떤 문제가 있었나요?\n"
            runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),null))}
        }
    }
}

// ---- Settings: what is decided once and then left alone ----
@Composable internal fun SettingsScreen(nav:Navigation){
    val c=LocalContext.current;val trouble=rememberTrouble()
    Page("설정",nav){
        DeskCard{
            @Composable fun row(name:String,detail:String,icon:ImageVector,page:String)=DeskRow(name,detail,{DeskBadge(icon=icon)}){nav.go(page)}
            row("AI","전화 "+Ai.name(c,AiUse.CALL)+" · 대화 "+Ai.name(c,AiUse.CHAT),SsaiIcons.Chat,"models")
            row("음성","듣기 "+VoicePrefs.stt(c).title+" · 읽기 "+VoicePrefs.tts(c).title,SsaiIcons.Voice,"voice")
            row("통화와 녹음",if(OwnCalls.enabled(c))"내 통화를 글로 남기는 중" else "내 통화 글로 남기기, 녹음 폴더",SsaiIcons.Phone,"recording")
            row("개인 인증 정보",MyInfoBox.now(c).let{when{it.empty->"가입할 때 쓸 이름, 생년월일, 통신사, 번호";!it.confirmed->"확인해 주세요";it.missing.isEmpty()->"모두 채워짐";else->it.missing.joinToString(", "){m->m.ko}+" 비어 있음"}},SsaiIcons.Profile,"myInfo")
            row("앱 조작",if(AppPrefs.enabled(c))"켜짐" else "꺼짐",SsaiIcons.Grid,"appSettings")
            row("알림 받기",if(CallPrefs.tellAll(c))"모든 전화" else "확인할 전화만",SsaiIcons.Bell,"noticeSettings")
            row("권한 점검",trouble.ifBlank{"전화, 접근성, 문자, 카메라, 마이크, 알림"},Lucide.Check,"permissions")
            row("데이터와 앱 정보","내려받기, 지우기, 버전",Lucide.Info,"data")
        }
    }
}
@Composable internal fun AppSettingsScreen(nav:Navigation){
    val c=LocalContext.current
    var on by remember{mutableStateOf(AppPrefs.enabled(c))}
    Page("앱 조작",nav){
        DeskInfo("액션에서 시킨 일을 다른 앱에서 대신 합니다. 시킨 일을 하거나 가르치는 동안에만 다른 앱의 화면을 읽고 누릅니다.")
        Chips{Chip(if(on)"켜짐" else "꺼짐",if(on)Tone.GREEN else Tone.GRAY)}
        if(on)Plain("앱 조작 끄기"){on=false;AppPrefs.setEnabled(c,false);AppCenter.stop()} else DeskButton("앱 조작 켜기"){on=true;AppPrefs.setEnabled(c,true)}
        if(on&&!Needs.access())NeedLine(nav,"접근성에서 SSAI를 켜 주세요")
        if(on&&!Ai.ready(c,AiUse.APPS))NeedLine(nav,"새 일을 배우려면 폰 안의 AI가 필요해요","models")
        NoteBox("다른 앱의 화면은 휴대폰 안의 모델이 읽습니다. 막히거나 처음 하는 일이면 그 화면의 글자를 대화 AI에 보내 방법을 물어봅니다. 비밀번호 칸은 보내지 않습니다. 보내기, 호출, 주문, 삭제 같은 버튼은 누르기 전에 물어보고, 결제와 비밀번호 앞에서는 멈춥니다.")
    }
}
@Composable internal fun NoticeSettingsScreen(nav:Navigation){
    val c=LocalContext.current
    var all by remember{mutableStateOf(CallPrefs.tellAll(c))}
    fun set(v:Boolean){all=v;CallPrefs.setTellAll(c,v)}
    Page("알림 받기",nav){
        DeskInfo("크루가 받은 전화 가운데 어떤 것을 바로 알릴까요? 알리지 않은 것도 메뉴 › 알림에 남습니다.")
        DeskCard{
            ChoiceRow("모든 전화",if(all)Lucide.Check else null,all){set(true)}
            ChoiceRow("내가 확인할 전화만",if(!all)Lucide.Check else null,!all){set(false)}
        }
        DeskInfo("급한 전화와 응대가 멈춘 일은 항상 알립니다. 소리와 진동은 휴대폰의 알림 설정에서 바꿀 수 있습니다.")
        Plain("휴대폰 알림 설정 열기"){runCatching{c.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,c.packageName))}}
    }
}
@Composable internal fun DataScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var reset by remember{mutableStateOf(false)};var records by remember{mutableStateOf(false)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null){val text=store.export();scope.launch{val ok=withContext(Dispatchers.IO){runCatching{c.contentResolver.openOutputStream(uri)!!.use{it.write(text.toByteArray())}}.isSuccess};notify(if(ok)"저장했습니다." else "저장하지 못했습니다.")}}
    }
    Page("데이터와 앱 정보",nav){
        val s=store.state
        DeskHeading("이 휴대폰에 있는 것")
        DeskCard{
            DeskRow("크루 ${s.crews.size}명 · 응대 세트 ${s.lines.size}개","부탁 ${s.favors.size}개 · 스킬 ${SkillBook.skills.size}개",chevron=false)
            DeskRow("업무 카드 ${s.cards.size}장 · 통화 기록 ${s.records.size}건","대화 ${s.chats.count{it.turns.isNotEmpty()}}개",chevron=false)
        }
        DeskInfo("모두 이 휴대폰에 저장합니다. 앱을 지우면 함께 지워집니다. 메뉴 › 계정에서 가게와 크루를 서버에 보관할 수 있습니다.")
        Plain("파일로 내려받기"){save.launch("SSAI-data.json")}
        DeskInfo("통화 내용과 전화번호가 들어 있으니 안전한 곳에 보관하세요. API 키와 스킬, 폰 안의 AI는 들어 있지 않습니다.")
        DeskHeading("지우기")
        Danger("통화 기록과 업무 카드 지우기"){records=true}
        Danger("모두 지우고 처음부터"){reset=true}
        DeskHeading("서버로 보내는 것")
        DeskInfo("앱을 열면 기종, 안드로이드와 앱 버전을 관리 서버에 알려 업데이트와 공지를 받습니다. 앱이 갑자기 꺼지면 멈춘 위치만 보냅니다. 대화와 통화 내용은 보내지 않습니다.")
        var tells by remember{mutableStateOf(Desk.tells(c))}
        Check("공유 스킬의 성공·실패 알리기 (스킬 번호, 막힌 단계, 앱 버전, 기종만)",tells){tells=it;Desk.setTells(c,it)}
        DeskHeading("앱 정보")
        DeskInfo("SSAI "+version(c)+"\n"+Build.MODEL+" · Android "+Build.VERSION.RELEASE)
    }
    if(records)Confirm("기록 지우기","통화 기록과 업무 카드를 모두 지웁니다. 크루와 설정은 남습니다.",{records=false}){store.update{it.copy(records=emptyList(),cards=emptyList(),notices=emptyList())};notify("지웠습니다.")}
    if(reset)Confirm("모두 지우기","크루, 응대 세트, 기록, 대화를 모두 지우고 전화 응대를 끕니다. 되돌릴 수 없습니다.",{reset=false}){store.reset();notify("모두 지웠습니다.");nav.tab("home")}
}

// ---- The shop: written once, used by every crew and set ----
@Composable internal fun DayPicker(days:List<Int>,change:(List<Int>)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf(1,2,3,4,5,6,0).forEach{n->DayDot("일월화수목금토"[n].toString(),n in days,Modifier.weight(1f)){change(if(n in days)days-n else days+n)}}}
}
@Composable internal fun TimeRow(from:String,to:String,a:String,b:String,change:(String,String)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.weight(1f)){Input(a,from,{change(it,to)},placeholder="09:00")}
        Box(Modifier.weight(1f)){Input(b,to,{change(from,it)},placeholder="18:00")}
    }
}
/** "9", "9:30" and "0930" are what people type. Null when it is not a time. */
internal fun timeOf(text:String):String? {
    val d=text.trim().replace("：",":")
    val m=Regex("(\\d{1,2})(?::?(\\d{2}))?").matchEntire(d)?:return null
    val h=m.groupValues[1].toInt();val min=m.groupValues[2].ifEmpty{"0"}.toInt()
    return if(h==24&&min==0)"00:00" else if(h>23||min>59)null else "%02d:%02d".format(h,min)
}
/** What is wrong with the written times, or the shop with them in one form. */
internal fun Shop.checked():Shop? {
    val a=timeOf(open)?:return null;val b=timeOf(close)?:return null
    val c=if(restFrom.isBlank()&&restTo.isBlank())"" to "" else (timeOf(restFrom)?:return null) to (timeOf(restTo)?:return null)
    return copy(open=a,close=b,restFrom=c.first,restTo=c.second,edited=System.currentTimeMillis())
}
@Composable internal fun ShopScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    var p by remember{mutableStateOf(store.state.shop)}
    var day by remember{mutableStateOf("")}
    Page(if(p.personal)"내 정보" else "우리 가게",nav){
        DeskInfo("여기에 한 번 적으면 모든 크루와 응대 세트가 함께 씁니다.")
        Input(if(p.personal)"이름 (선택)" else "가게 이름",p.name,{p=p.copy(name=it.take(40))},placeholder=if(p.personal)"" else "예) 하늘미용실")
        if(!p.personal)Select("업종",Packs.all.filter{!it.personal}.map{it.sector}+"그 밖의 업종",p.sector.ifBlank{null},{it}){p=p.copy(sector=it)}
        DeskHeading(if(p.personal)"전화를 받을 수 있는 시간" else "영업시간")
        DayPicker(p.days){p=p.copy(days=it)}
        TimeRow(p.open,p.close,"시작","끝"){a,b->p=p.copy(open=a,close=b)}
        TimeRow(p.restFrom,p.restTo,"쉬는 시간 시작 (선택)","쉬는 시간 끝"){a,b->p=p.copy(restFrom=a,restTo=b)}
        DeskInfo("새벽까지 영업하면 끝 시각을 02:00처럼 적으세요. 시작과 끝이 같으면 24시간입니다.")
        DeskHeading("임시 휴무일")
        if(p.off.isNotEmpty())Chips{p.off.sorted().forEach{d->Pill("$d ✕"){p=p.copy(off=p.off-d)}}}
        Input("날짜",day,{day=it},placeholder="예) 12월 25일")
        if(day.isNotBlank())Soft("휴무일 추가"){val d=Work.day(day,koreaNow().toLocalDate());if(d==null)notify("12월 25일이나 2026-12-25처럼 적어 주세요.") else{p=p.copy(off=(p.off+d.toString()).distinct());day=""}}
        DeskHeading("손님에게 알려도 되는 정보")
        DeskInfo("빈칸은 크루가 모른다고 하고 용건을 받아 둡니다.")
        Input("주소와 오시는 길",p.address,{p=p.copy(address=it.take(300))},true)
        Input("주차",p.parking,{p=p.copy(parking=it.take(300))},placeholder="예) 건물 지하 2시간 무료")
        Input("가격",p.prices,{p=p.copy(prices=it.take(1500))},true,"예) 커트 3만 원, 펌 12만 원부터")
        Input("그 밖의 안내",p.notes,{p=p.copy(notes=it.take(1500))},true)
        DeskButton("저장"){
            val ok=p.checked()
            if(ok==null)notify("시간을 09:00처럼 적어 주세요.") else if(ok.days.isEmpty())notify("영업하는 요일을 하나 이상 골라 주세요.") else{store.update{it.copy(shop=ok)};notify("저장했습니다. 다음 전화부터 적용합니다.");nav.back()}
        }
        DeskHeading("연락처 묶음")
        DeskCard{DeskRow("사람별 응대","가까운 사람, 단골, 거래처, 받지 않을 번호 · ${store.state.contacts.size}명",{DeskBadge(icon=SsaiIcons.Profile)}){nav.go("people")}}
    }
}
@Composable internal fun PeopleScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    var edit by remember{mutableStateOf<Contact?>(null)}
    val all=store.state.contacts
    Page("연락처 묶음",nav){
        DeskInfo("묶음에 넣은 번호는 누구인지에 따라 다르게 받습니다. 발신 번호 확인 권한이 있어야 구분할 수 있습니다.")
        if(!Needs.all(LocalContext.current).first{it.key=="number"}.ok)NeedLine(nav,"발신 번호 확인 권한이 필요해요")
        (Groups.all+"묶음 없음").forEach{g->
            val some=all.filter{(it.group?:"묶음 없음")==g}
            if(some.isNotEmpty()||g!="묶음 없음"){
                DeskHeading(g);if(g in Groups.all)DeskInfo(store.state.line().way(g).let{it.label+" · "+it.detail})
                if(some.isNotEmpty())DeskCard{some.forEach{p->DeskRow(p.name,p.number){edit=p}}}
            }
        }
        DeskButton("번호 추가",icon=SsaiIcons.Add){edit=Contact(name="",number="",group=Groups.REGULAR)}
    }
    edit?.let{start->key(start.id){
        var p by remember{mutableStateOf(start)}
        Sheet(if(start.number.isEmpty())"번호 추가" else "번호 고치기",{edit=null}){Column(Modifier.padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Input("이름",p.name,{p=p.copy(name=it.take(40))});Input("전화번호",p.number,{p=p.copy(number=it)})
            Select("묶음",listOf("")+Groups.all,p.group.orEmpty(),{it.ifEmpty{"묶음 없음"}}){p=p.copy(group=it.ifEmpty{null})}
            Primary("저장"){
                val n=Switchboard.number(p.number)
                if(p.name.isBlank()||n==null)notify("이름과 전화번호를 확인해 주세요.")
                else if(all.any{it.id!=p.id&&Switchboard.number(it.number)==n})notify("이미 있는 번호입니다.")
                else{store.update{s->s.copy(contacts=s.contacts.filterNot{it.id==p.id}+p)};edit=null}
            }
            if(start.number.isNotEmpty())Danger("삭제"){store.update{s->s.copy(contacts=s.contacts.filterNot{it.id==p.id})};edit=null}
        }}
    }}
}
