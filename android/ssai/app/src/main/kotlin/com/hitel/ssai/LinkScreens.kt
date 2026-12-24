package com.hitel.ssai

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.delay

// 받기 › 내 링크로 오면

private val soft=Color(0xff26364e);private val seam=Color(0xffdce4f0)
private fun goes(l:MyLink)="영상 상담 · "+LinkTalk.cameras[l.camera]
private fun copy(c:Context,l:MyLink,notify:(String)->Unit){c.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(l.title,l.url));notify("주소를 복사했습니다. 프로필 링크에 붙여 넣으세요.")}

/** What the phone needs to ring like a phone. */
internal object LinkNeeds {
    fun left(c:Context)=listOfNotNull(
        PhoneNeed("notice","알림","전화가 오면 알리고 벨을 울립니다.",false,true).takeIf{!c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()},
        PhoneNeed("full","잠금 화면에 전화 화면 띄우기","화면이 꺼져 있어도 받기 버튼이 크게 나옵니다.",false,true).takeIf{Build.VERSION.SDK_INT>=34&&!c.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()},
        PhoneNeed("mic","마이크","손님과 이야기할 때 씁니다.",false,true).takeIf{!FaceCall.allowed(c,Manifest.permission.RECORD_AUDIO)},
        PhoneNeed("camera","카메라","손님에게 보여 줄 때 씁니다.",false,true).takeIf{!FaceCall.allowed(c,Manifest.permission.CAMERA)})
    fun open(c:Context,key:String,ask:(Array<String>)->Unit)=when(key){
        "full"->runCatching{c.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+c.packageName)))}.let{}
        "notice"->if(Build.VERSION.SDK_INT>=33&&!FaceCall.allowed(c,"android.permission.POST_NOTIFICATIONS"))ask(arrayOf("android.permission.POST_NOTIFICATIONS"))
            else runCatching{c.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,c.packageName))}.let{}
        else->openNeed(c,key,ask)
    }
}
@Composable private fun Ready(notify:(String)->Unit){
    val c=LocalContext.current
    var left by remember{mutableStateOf(LinkNeeds.left(c))}
    LaunchedEffect(Unit){while(true){left=LinkNeeds.left(c);delay(1000)}}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){r->left=LinkNeeds.left(c);if(r.values.any{!it})notify("허용하지 않은 권한은 휴대폰의 앱 정보 › 권한에서 바꿀 수 있습니다.")}
    if(LinkCenter.trouble.isNotEmpty())NoteBox("지금은 폰이 울리지 않아요. "+LinkCenter.trouble)
    if(left.isNotEmpty()){DeskHeading("폰이 울리려면 필요해요");DeskCard{left.forEach{n->DeskRow(n.title,n.why,{DeskBadge("!")}){LinkNeeds.open(c,n.key){ask.launch(it)}}}}}
}

/** On the first page of 받기. */
@Composable internal fun LinksCard(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val links=store.state.links
    LaunchedEffect(Unit){LinkCenter.fetch(c)}
    Spacer(Modifier.height(14.dp))
    Tinted(Color(0xffe6f6ee)){
        Column{Label("내 링크로 오면",19f,800);Label(if(links.isEmpty())"링크를 누르면 내 폰이 전화처럼 울려요" else "링크 ${links.size}개 · 저마다 정한 화면으로 가요",13f,400,Color(0xff3f5a4c))}
        if(links.isEmpty())Row{Stop(Lucide.Link,"프로필\n링크 누름",Leaf);Onward();Stop(SsaiIcons.Bell,"내 폰에\n벨과 진동",Leaf);Onward();Stop(Lucide.Video,"얼굴 보며\n상담",Leaf,true)}
        else Column{links.take(4).forEach{l->Row(Modifier.fillMaxWidth().heightIn(min=46.dp).clickable(role=Role.Button){nav.go("link",l.code)},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Label(l.title,14f,700,modifier=Modifier.weight(1f),lines=1);androidx.compose.material3.Icon(SsaiIcons.Arrow,null,Modifier.size(16.dp),tint=Color(0xff5e7a6b));Label(if(l.on)LinkTalk.cameras[l.camera].orEmpty() else "꺼 둠",14f,700,if(l.on)Leaf else Muted,Modifier.weight(1f),1)}}}
        if(links.isEmpty())DeskButton("내 링크 만들기",background=Leaf,icon=SsaiIcons.Add){nav.go("link")}
        else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){DeskButton("내 링크 관리",Modifier.weight(1f),background=Leaf){nav.go("links")};DeskButton("새 링크 만들기",Modifier.weight(1f),background=Color.White,color=soft){nav.go("link")}}
    }
    if(links.isNotEmpty()&&(LinkNeeds.left(c).isNotEmpty()||LinkCenter.trouble.isNotEmpty())){Spacer(Modifier.height(8.dp));NeedLine(nav,"내 링크로 온 전화가 울리지 않을 수 있어요","links")}
}

@Composable internal fun LinksScreen(store:SsaiStore,nav:Navigation,notify:(String)->Unit){
    val c=LocalContext.current;val links=store.state.links
    var qr by remember{mutableStateOf<MyLink?>(null)}
    LaunchedEffect(Unit){LinkCenter.refresh(c){if(it!=null)notify(it)}}
    Page("내 링크",nav){
        DeskInfo("링크마다 무엇을 보여 줄지 내가 정합니다. 손님은 고르지 않고, 누르면 정해 둔 화면이 바로 열립니다.")
        Ready(notify)
        if(links.isEmpty())DeskZero("아직 만든 링크가 없습니다.")
        links.forEach{l->key(l.code){DeskCard{
            DeskRow(l.title,goes(l)+(if(l.hours==null)"" else " · 영업시간에만")+"\n"+(if(l.calls==0)"아직 온 전화가 없음" else "지금까지 ${l.calls}번 걸려 옴"),{DeskBadge(icon=Lucide.Camera)}){nav.go("link",l.code)}
            if(!l.on)Chips{Chip("꺼 둠",Tone.GRAY)}
            Row(Modifier.padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                DeskButton("주소 복사",Modifier.weight(1.3f)){copy(c,l,notify)}
                DeskButton("공유",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,l.url),null))}}
                DeskButton("QR",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){qr=l}
            }
        }}}
        DeskButton("새 링크 만들기",icon=SsaiIcons.Add,background=if(links.isEmpty())Blue else Color(0xfff1f5ff),color=if(links.isEmpty())Color.White else Blue){nav.go("link")}
        if(links.isNotEmpty()){
            DeskHeading("울리는지 확인하기")
            DeskInfo("누르고 10초 안에 화면을 꺼 보세요. 진짜 전화처럼 벨이 울리면 준비가 끝난 것입니다.")
            Plain("연습으로 울려 보기"){LinkCenter.rehearse(c,10){notify(it?:"10초 뒤에 울립니다. 화면을 꺼 보세요.")}}
        }
    }
    qr?.let{l->Sheet(l.title,{qr=null}){Column(Modifier.fillMaxWidth().padding(top=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        val image=remember(l.code){qrCode(l.url)}
        Image(image,"QR 코드",Modifier.size(260.dp).testTag("qr"),filterQuality=FilterQuality.None)
        DeskInfo("손님이 카메라로 비추면 바로 열립니다.")
        Label(l.url,13f,400,Muted,align=TextAlign.Center)
    }}}
}
private fun qrCode(text:String):androidx.compose.ui.graphics.ImageBitmap {
    val m=QRCodeWriter().encode(text,BarcodeFormat.QR_CODE,0,0)
    val p=IntArray(m.width*m.height){i->if(m.get(i%m.width,i/m.width))0xff131b2d.toInt() else -1}
    return android.graphics.Bitmap.createBitmap(p,m.width,m.height,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable internal fun LinkEditor(store:SsaiStore,nav:Navigation,code:String,notify:(String)->Unit){
    val c=LocalContext.current;val s=store.state;val old=s.links.find{it.code==code}
    var l by remember(code){mutableStateOf(old?:MyLink())}
    var delete by remember{mutableStateOf(false)}
    fun pick(kind:String){if(kind=="mask")askMask(c,notify){l=l.copy(camera=kind)} else l=l.copy(camera=kind)}
    DetailPage(if(old==null)"새 링크" else "링크 설정",nav,if(old==null)emptyList() else listOf("삭제" to {delete=true})){
        Input("링크 이름 (나만 봐요)",l.title,{l=l.copy(title=it.take(40))},placeholder="예) 인스타그램")
        DeskHeading("손님에게 무엇을 보여 줄까요?")
        DeskCard{LinkTalk.cameras.forEach{(k,name)->Row(Modifier.fillMaxWidth().heightIn(min=52.dp).clickable(role=Role.RadioButton){pick(k)},verticalAlignment=Alignment.CenterVertically){RadioButton(l.camera==k,null);Spacer(Modifier.width(12.dp));Label(name,15f,if(l.camera==k)700 else 500,if(l.camera==k)Blue else Ink)}}}
        DeskInfo("손님 얼굴은 기본으로 꺼져 있습니다. 손님이 직접 켜야 보입니다.")
        Select("손님 화면 언어",LinkTalk.languages.keys.toList(),l.lang,{LinkTalk.languages[it].orEmpty()}){l=l.copy(lang=it)}
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Label("언제 연결할까요?",14f,650)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Pill("항상",l.hours==null){l=l.copy(hours=null)}
                Pill("영업시간에만",l.hours!=null){if(s.shop.edited==0L)notify("메뉴 › 우리 가게에서 영업시간을 먼저 적어 주세요.") else l=l.copy(hours=LinkTalk.hours(s.shop))}
            }
            Hint(if(l.hours==null)"받지 못하면 손님에게 연락처와 용건을 남겨 달라고 합니다." else s.shop.hoursText()+"에만 울립니다. 그 밖에는 연락처와 용건을 받아 둡니다.")
        }
        Input("손님 화면에 보일 한마디 (선택)",l.say,{l=l.copy(say=it.take(200))},placeholder="예) 시술 전에 편하게 물어보세요")
        Hint("손님 화면에는 가게 이름 “"+s.shop.name.ifBlank{"영상 상담"}+"”이 크게 나옵니다. 이름은 메뉴 › 우리 가게에서 바꿉니다.")
        if(old!=null)Check("이 링크 사용",l.on){l=l.copy(on=it)}
        DeskButton(if(LinkCenter.busy)"저장하는 중" else if(old==null)"링크 만들기" else "저장",enabled=!LinkCenter.busy){
            if(l.title.isBlank())notify("링크 이름을 적어 주세요.")
            else LinkCenter.save(c,l.copy(title=l.title.trim())){made,why->if(made==null)notify(why) else{nav.back();if(old==null&&nav.current.page!="links")nav.go("links");notify(if(old==null)"링크를 만들었습니다. 주소를 복사해 프로필에 붙여 넣으세요." else "저장했습니다. 주소는 그대로입니다.")}}
        }
    }
    if(delete&&old!=null)Confirm("링크 삭제","이 주소를 누른 손님에게는 사용하지 않는 링크라고 나옵니다. 되돌릴 수 없습니다.",{delete=false}){LinkCenter.remove(c,old){if(it==null){nav.back();notify("링크를 지웠습니다.")} else notify(it)}}
}
