package com.hitel.ssai

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.ar.core.ArCoreApk

/** [id]: "call:number" from the owner's own call, "menu" from a waiting customer, or empty when opened by hand. */
@Composable fun FaceScreen(nav:Navigation,id:String,notify:(String)->Unit){
    val context=LocalContext.current
    val face=FaceCall.state
    var begun by rememberSaveableFlag(id)
    fun go(send:Boolean){
        if(!FaceCall.allowed(context,Manifest.permission.CAMERA)){notify("카메라 권한이 있어야 얼굴을 보여 줄 수 있습니다.");return}
        if(CallCenter.live?.owner==false&&FaceCall.state?.fromMenu==true)CallCenter.takeOverWithFace() else{FaceCall.show();FaceCall.withdraw(context)}
        if(send&&FaceCall.state?.let{it.number.isNotEmpty()&&it.sent==LinkSent.NO}==true)FaceCall.send()
    }
    var next by remember{mutableStateOf<(()->Unit)?>(null)}
    var mail by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(FacePrefs.mail(context))}
    var mailNow by remember{mutableStateOf(false)}
    fun sendMail(){
        val to=FaceTalk.mail(mail)
        if(to==null)notify("메일 주소를 확인해 주세요.") else if(!FaceCall.mail(context,to))notify("메일 앱을 찾지 못했습니다. 주소를 복사하거나 공유해 주세요.")
    }
    // Only once the camera runs: Android would not let it start from behind the mail app.
    LaunchedEffect(face?.live){if(mailNow&&face?.live==true){mailNow=false;sendMail()}}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){next?.invoke();next=null}
    fun with(vararg p:String,then:()->Unit){
        val missing=p.filterNot{FaceCall.allowed(context,it)}
        if(missing.isEmpty())then() else{next=then;ask.launch(missing.toTypedArray())}
    }
    fun begin(number:String){
        val trouble=FaceCall.start(context,Switchboard.number(number)?.let{CallTalk.pretty(it)}?:"통화 상대",number)
        if(trouble!=null)notify(trouble) else go(true)
    }
    // Opened from the button of a running call: everything the owner asked for follows without another tap.
    LaunchedEffect(id){
        if(begun)return@LaunchedEffect
        begun=true
        if(id.startsWith("call:")&&FaceCall.state==null)with(Manifest.permission.CAMERA,Manifest.permission.SEND_SMS){begin(id.removePrefix("call:"))}
        else if(id=="menu"&&FaceCall.state?.live==false)with(Manifest.permission.CAMERA){go(false)}
    }
    LaunchedEffect(FaceCall.ended){if(FaceCall.ended.isNotEmpty()){notify(FaceCall.ended);FaceCall.seen()}}
    Page("영상 상담",nav){
        if(face==null){
            var number by remember{mutableStateOf(CallCenter.ownCall.orEmpty())}
            var name by remember{mutableStateOf(FacePrefs.name(context))}
            DeskInfo("전화로 이야기하면서 상대방에게 내 얼굴을 보여 줍니다. 상대방은 앱 없이 문자나 메일로 받은 주소만 누르면 됩니다. 상대방의 얼굴은 받지 않고, 영상은 저장하지 않습니다.")
            Input("상대방 휴대폰 번호 (선택)",number,{number=it})
            Input("상대방 메일 주소 (선택)",mail,{mail=it},placeholder="예) name@example.com")
            Input("상대방에게 보일 이름 (선택)",name,{name=it},placeholder="예) 하이텔 강남점")
            var auto by remember{mutableStateOf(FaceCaptions.auto(context))}
            Check("외국어 손님이면 통화 중에 번역 자막 자동으로 켜기",auto){auto=it;FaceCaptions.setAuto(context,it)}
            Hint("번역 자막을 켜면 통화 녹음이 인식과 번역을 위해 OpenAI로 전송됩니다. 손님 화면에도 알립니다.")
            Primary("영상 상담 시작"){
                if(mail.isNotBlank()&&FaceTalk.mail(mail)==null)notify("메일 주소를 확인해 주세요.")
                else{FacePrefs.setName(context,name);mailNow=mail.isNotBlank();with(Manifest.permission.CAMERA,Manifest.permission.SEND_SMS){begin(number)}}
            }
            Hint("번호를 적으면 주소를 문자로 바로 보냅니다. 메일 주소를 적으면 내용이 채워진 메일 앱이 열리고, 보내기만 누르면 됩니다. 둘 다 적지 않으면 주소를 복사하거나 공유할 수 있습니다. 통화 중에는 알림이나 받기 화면의 영상 상담을 누르세요.")
        }else{
            Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth(.72f).aspectRatio(9f/16f).clip(RoundedCornerShape(22.dp)).background(Color(0xff0c1220)).testTag("face-preview"),contentAlignment=Alignment.Center){
                    if(FaceCall.camera!=null){
                        val camera=FaceCall.camera
                        key(camera){AndroidView(factory={c->SurfaceView(c).apply{holder.addCallback(object:SurfaceHolder.Callback{
                            override fun surfaceCreated(h:SurfaceHolder)=Unit
                            override fun surfaceChanged(h:SurfaceHolder,f:Int,w:Int,hh:Int){camera?.preview(h.surface,w,hh)}
                            override fun surfaceDestroyed(h:SurfaceHolder){camera?.preview(null)}
                        })}},modifier=Modifier.fillMaxSize())}
                    }else Label("카메라가 꺼져 있습니다",14f,500,Color(0xffb9c4dc))
                }
            }
            Chips{
                Chip(when{face.playing->"상대방이 보고 있어요";face.viewer->"상대방이 주소를 열었어요";!face.relay->"주소를 준비하는 중";else->"상대방을 기다리는 중"},if(face.playing)Tone.BLUE else Tone.GRAY)
                if(face.viewer)Chip(if(face.path=="turn")"우회 연결" else "직접 연결",Tone.GRAY)
                if(face.mask)Chip(if(face.tracked)"가면 쓰는 중" else "얼굴을 찾는 중",if(face.tracked)Tone.BLUE else Tone.GRAY)
            }
            if(face.note.isNotEmpty())NoteBox(face.note)
            if(!face.live&&FaceCall.camera==null)Primary(if(CallCenter.live?.owner==false&&face.fromMenu)"얼굴 보이며 이어받기" else "내 얼굴 보여 주기"){with(Manifest.permission.CAMERA){go(false)}}
            when(face.voice){
                "SWITCHING"->DeskInfo("AI 통화를 내 목소리로 바꾸는 중입니다. 통화 화면을 그대로 두세요.")
                "DONE"->if(face.fromMenu)DeskInfo("이제 내 목소리로 통화합니다. 폰을 세워 두려면 통화 화면에서 스피커를 켜 주세요.")
                "REDIAL"->DeskInfo("전화를 다시 걸고 있습니다. 영상과 주소는 그대로입니다.")
                "FAILED"->{
                    NoteBox("내 목소리로 자동으로 바꾸지 못했습니다. 통화 화면에서 ‘음성 통화로 전환’을 누르거나, 끊고 바로 다시 걸어 주세요. 영상은 끊기지 않습니다.")
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        DeskButton("통화 화면 보기",Modifier.weight(1f)){com.aicallagent.app.CallAccessibilityService.showCall()}
                        if(face.number.isNotEmpty())DeskButton("끊고 다시 걸기",Modifier.weight(1f),background=Color.White,color=Color(0xff26364e),outline=Color(0xffdce4f0)){FaceCall.redial()}
                    }
                }
            }
            if(FaceCall.camera!=null){
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Pill("원본 얼굴",!face.mask){FaceCall.face(face.front,false)}
                    Pill("가면",face.mask){askMask(context,notify){FaceCall.face(true,true)}}
                    if(!face.mask)Pill(if(face.front)"뒤 카메라로" else "앞 카메라로"){FaceCall.face(!face.front,false)}
                }
            }
            if(face.viewer||FaceCaptions.lines.isNotEmpty())Talk(nav)
            DeskHeading("상대방에게 보낼 주소")
            DeskCard{
                DeskRow(face.who,face.sent.label,{DeskBadge(icon=SsaiIcons.Phone)},chevron=false)
                if(face.number.isNotEmpty())DeskButton(if(face.sent==LinkSent.YES)"문자 다시 보내기" else "주소를 문자로 보내기"){with(Manifest.permission.SEND_SMS){FaceCall.send()}}
                else DeskInfo("문자를 보낼 수 있는 휴대폰 번호가 없습니다. 메일로 보내거나 주소를 복사해 주세요.")
                Input("메일 주소",mail,{mail=it},placeholder="예) name@example.com")
                Spacer(Modifier.height(8.dp))
                DeskButton("주소를 메일로 보내기"){sendMail()}
                Row(Modifier.padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    val soft=Color(0xff26364e);val seam=Color(0xffdce4f0)
                    DeskButton("복사",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("영상 상담",face.url));notify("주소를 복사했습니다.")}
                    DeskButton("공유",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){runCatching{context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,FaceCall.link()),null))}}
                    if(face.number.isNotEmpty())DeskButton("문자 앱",Modifier.weight(1f),background=Color.White,color=soft,outline=seam){FaceCall.compose(context)}
                }
            }
            Hint("처음 연 한 사람만 볼 수 있습니다. 전화가 끊기거나 영상을 끝내면 주소가 바로 없어집니다.")
            Secondary("영상 끝내기"){FaceCall.close()}
        }
    }
}
@Composable private fun rememberSaveableFlag(id:String)=androidx.compose.runtime.saveable.rememberSaveable(id){mutableStateOf(false)}

/** The mask needs Google's AR service on the phone; without it the owner's own face stays on. */
internal fun askMask(context:Context,notify:(String)->Unit,use:()->Unit){
    val api=ArCoreApk.getInstance()
    when(runCatching{api.checkAvailability(context)}.getOrNull()){
        ArCoreApk.Availability.SUPPORTED_INSTALLED->use()
        ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED,ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD->{
            notify("가면을 쓰려면 AR용 Google Play 서비스를 설치해야 합니다.")
            (context as? Activity)?.let{a->runCatching{api.requestInstall(a,true)}}
        }
        ArCoreApk.Availability.UNKNOWN_CHECKING->notify("가면을 쓸 수 있는지 확인하고 있습니다. 잠시 후 다시 눌러 주세요.")
        ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE->notify("이 휴대폰은 가면을 지원하지 않습니다.")
        else->notify("가면을 쓸 수 있는지 확인하지 못했습니다. 인터넷 연결을 확인해 주세요.")
    }
}

/** What both sides said, each in the owner's language and in the customer's. */
@Composable private fun Talk(nav:Navigation){
    val code=FaceCaptions.language;val foreign=CaptionTalk.foreign(code)
    var text by remember{mutableStateOf("")}
    DeskHeading(if(foreign)"번역 대화 · "+CaptionTalk.name(code) else "글로 나눈 대화")
    if(foreign){
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Pill("번역 자막 켜기",FaceCaptions.on){if(!FaceCaptions.on)FaceCaptions.begin()};Pill("끄기",!FaceCaptions.on){FaceCaptions.stop()}}
        if(FaceCaptions.note.isNotEmpty()){DeskInfo(FaceCaptions.note);if(FaceCaptions.note.contains("폴더"))DeskLink("녹음 폴더 선택하러 가기"){nav.go("recording")}}
        else if(!FaceCaptions.on)DeskInfo("켜면 내 말은 손님 화면에 "+CaptionTalk.name(code)+" 자막으로, 손님 말은 아래에 한국어로 나옵니다.")
    }
    FaceCaptions.lines.takeLast(30).forEach{l->
        val top=if(l.mine||l.shown.isBlank())l.text else l.shown
        val under=if(l.mine)l.shown.takeIf{it!=l.text}.orEmpty() else if(l.shown.isBlank())"" else l.text
        Speech(if(l.mine)"나" else "손님"+(if(l.typed)" · 글" else ""),top+(if(under.isEmpty())"" else "\n"+under),!l.mine)
    }
    Input("손님 화면에 글로 보내기",text,{text=it},placeholder=if(foreign)"한국어로 쓰면 번역해서 보냅니다" else "")
    Secondary("보내기",text.isNotBlank()){FaceCaptions.say(text.trim());text=""}
}
