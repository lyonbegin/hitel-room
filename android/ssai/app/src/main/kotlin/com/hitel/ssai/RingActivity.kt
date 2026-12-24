package com.hitel.ssai

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

private val Night=Color(0xff0e1526);private val Quiet=Color(0xffc4cee4)

/** The phone's own call screen for a customer who came through a link. It shows over the lock screen. */
class RingActivity:ComponentActivity(){
    private val ask=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){r->
        if(FaceCall.allowed(this,Manifest.permission.RECORD_AUDIO))LinkCall.accept() else said="마이크 권한이 있어야 받을 수 있습니다."
    }
    private var said by mutableStateOf("")
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0),SystemBarStyle.dark(0))
        @Suppress("DEPRECATION") if(Build.VERSION.SDK_INT<27)window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if(savedInstanceState==null)act(intent)
        setContent{MaterialTheme(colorScheme=darkColorScheme(),typography=ssaiTypography()){
            val s=LinkCall.state
            BackHandler{moveTaskToBack(true)}
            LaunchedEffect(s?.id){if(s==null)finishAndRemoveTask() else LinkCall.inFront(this@RingActivity,lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))}
            Box(Modifier.fillMaxSize().background(Night)){when(s?.stage){
                null->Unit
                LinkStage.RING,LinkStage.JOINING->Ringing(s,said,::take){LinkCall.decline()}
                LinkStage.LIVE->Talking(s)
                LinkStage.OVER->Over(s)
            }}
        }}
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);act(intent)}
    override fun onResume(){super.onResume();LinkCall.inFront(this,true)}
    override fun onStop(){super.onStop();LinkCall.inFront(this,false)}
    private fun act(i:Intent){if(i.action=="accept")take()}
    private fun take(){
        val want=listOf(Manifest.permission.RECORD_AUDIO,Manifest.permission.CAMERA).filterNot{FaceCall.allowed(this,it)}
        if(LinkCall.state?.practice==true||want.isEmpty()){LinkCall.accept();return}
        // Android asks for permissions only on an unlocked phone.
        val lock=getSystemService(KeyguardManager::class.java)
        if(lock.isKeyguardLocked)lock.requestDismissKeyguard(this,object:KeyguardManager.KeyguardDismissCallback(){override fun onDismissSucceeded(){ask.launch(want.toTypedArray())}}) else ask.launch(want.toTypedArray())
    }
}
private fun clock(from:Long):String{val s=((System.currentTimeMillis()-from)/1000).coerceAtLeast(0);return "%02d:%02d".format(s/60,s%60)}

@Composable internal fun Ringing(s:LinkState,said:String,take:()->Unit,decline:()->Unit){
    val beat by rememberInfiniteTransition(label="ring").animateFloat(1f,1.25f,infiniteRepeatable(tween(800),RepeatMode.Reverse),label="beat")
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xff2a3f6d),Night))).safeDrawingPadding().padding(horizontal=24.dp,vertical=30.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Label("SSAI 영상 상담",15f,600,Quiet)
        Spacer(Modifier.height(18.dp))
        Label(if(s.practice)"연습 전화" else "손님",34f,760,Color.White)
        Spacer(Modifier.height(8.dp))
        Label(if(s.practice)"벨이 잘 울리는지 확인하는 전화입니다" else "‘"+s.title+"’ 링크로 들어옴 · "+CaptionTalk.name(s.lang),16f,450,Quiet,align=TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Box(contentAlignment=Alignment.Center){
            Box(Modifier.size(132.dp).scale(if(s.stage==LinkStage.RING)beat else 1f).background(Color(0x334c6fff),CircleShape))
            Box(Modifier.size(116.dp).background(Blue,CircleShape),contentAlignment=Alignment.Center){Icon(Lucide.Camera,null,Modifier.size(48.dp),tint=Color.White)}
        }
        Spacer(Modifier.weight(1f))
        Label(said.ifEmpty{if(s.stage==LinkStage.JOINING)"연결하는 중" else if(s.practice)"" else "받으면 손님에게 "+(when(s.camera){"mask"->"가면 쓴 얼굴이";"back"->"뒤 카메라 화면이";else->"내 얼굴이"})+" 보입니다"},15f,500,if(said.isEmpty())Quiet else Color(0xffffc9b8),align=TextAlign.Center)
        Spacer(Modifier.height(30.dp))
        if(s.stage==LinkStage.RING)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
            Round("거절",Lucide.Phone,Color(0xffdd3d35),78,135f,open=decline)
            Round("받기",Lucide.Phone,Color(0xff1fa35b),78,0f,open=take)
        }else Round("끊기",Lucide.Phone,Color(0xffdd3d35),78,135f){LinkCall.hang()}
    }
}
@Composable private fun Round(name:String,icon:ImageVector,color:Color,size:Int,turn:Float=0f,tint:Color=Color.White,open:()->Unit){
    Column(Modifier.widthIn(min=64.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.size(size.dp).clip(CircleShape).background(color).semantics{contentDescription=name}.clickable(role=Role.Button,onClick=open),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size((size*.42f).dp).rotate(turn),tint=tint)}
        Label(name,if(size>70)16f else 13f,600,Color.White,align=TextAlign.Center)
    }
}

/** What the customer sees of me. */
@Composable private fun Mine(modifier:Modifier,small:Boolean){
    val camera=LinkCall.camera
    if(camera!=null)key(camera){AndroidView(factory={c->SurfaceView(c).apply{if(small)setZOrderMediaOverlay(true);holder.addCallback(object:SurfaceHolder.Callback{
        override fun surfaceCreated(h:SurfaceHolder)=Unit
        override fun surfaceChanged(h:SurfaceHolder,f:Int,w:Int,hh:Int){camera.preview(h.surface,w,hh)}
        override fun surfaceDestroyed(h:SurfaceHolder){camera.preview(null)}
    })}},modifier=modifier.testTag("link-mine"))}
    else Box(modifier.background(Color(0xff1b2743)),contentAlignment=Alignment.Center){Label("카메라 꺼짐",14f,500,Quiet)}
}
@Composable private fun Theirs(modifier:Modifier){
    val track=LinkCall.picture;val egl=LinkCall.egl
    if(track!=null&&egl!=null)key(track){AndroidView(factory={c->SurfaceViewRenderer(c).apply{init(egl.eglBaseContext,null);setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);track.addSink(this)}},
        onRelease={v->runCatching{track.removeSink(v)};v.release()},modifier=modifier.testTag("link-theirs"))}
}
@Composable internal fun Talking(s:LinkState){
    val context=androidx.compose.ui.platform.LocalContext.current
    var now by remember{mutableStateOf("")};var said by remember{mutableStateOf("")}
    LaunchedEffect(s.joined){while(s.joined>0){now=clock(s.joined);delay(500)}}
    LaunchedEffect(said){if(said.isNotEmpty()){delay(4000);said=""}}
    // The last thing said stays long enough to be read.
    val last=s.lines.lastOrNull();var shown by remember{mutableStateOf<FaceLine?>(null)}
    LaunchedEffect(last?.id){shown=last;if(last!=null){delay(5000L+last.text.length*90);shown=null}}
    Box(Modifier.fillMaxSize()){
        if(s.theirs)Theirs(Modifier.fillMaxSize()) else Mine(Modifier.fillMaxSize(),false)
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xd9000000),Color(0x99000000),Color.Transparent))).statusBarsPadding().padding(start=18.dp,end=18.dp,top=12.dp,bottom=30.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){Label(s.who,16f,700,Color.White,Modifier.weight(1f),lines=1);Label(if(s.joined==0L)"연결하는 중" else now,15f,600,Color.White)}
            Label(if(s.broken)"연결을 다시 잇는 중입니다" else if(s.theirs)"손님이 얼굴을 켰습니다" else "손님 얼굴 꺼짐 · 손님은 지금 이 화면을 봅니다",13f,450,Quiet)
        }
        if(s.theirs)Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top=74.dp,end=14.dp).size(104.dp,184.dp).clip(RoundedCornerShape(16.dp)).border(1.dp,Color(0x55ffffff),RoundedCornerShape(16.dp))){Mine(Modifier.fillMaxSize(),true)}
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xb3000000),Color(0xe6000000)))).navigationBarsPadding().padding(horizontal=10.dp).padding(top=56.dp,bottom=18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
            val note=said.ifEmpty{s.note}
            if(note.isNotEmpty())Label(note,14f,500,Color(0xffffe2b8),align=TextAlign.Center)
            shown?.let{l->Column(Modifier.background(Color(0xcc000000),RoundedCornerShape(14.dp)).padding(horizontal=14.dp,vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Label(if(l.mine||l.shown.isBlank())l.text else l.shown,18f,650,Color.White,align=TextAlign.Center)
                if(l.shown.isNotBlank())Label(if(l.mine)l.shown else l.text,13f,400,Quiet,align=TextAlign.Center)
            }}
            val dim=Color(0x4dffffff)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                Round(if(s.muted)"소리 켜기" else "소리 끄기",SsaiIcons.Mic,if(s.muted)Color.White else dim,54,tint=if(s.muted)Night else Color.White){LinkCall.mute()}
                Round("스피커",Lucide.Volume2,if(s.speaker)Color.White else dim,54,tint=if(s.speaker)Night else Color.White){LinkCall.speaker()}
                Round("자막",Lucide.Languages,if(s.captions)Color.White else dim,54,tint=if(s.captions)Night else Color.White){LinkCall.captions(!s.captions)}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                Round("가면",SsaiIcons.Profile,if(s.camera=="mask")Color.White else dim,54,tint=if(s.camera=="mask")Night else Color.White){if(s.camera=="mask")LinkCall.look("face") else askMask(context,{said=it}){LinkCall.look("mask")}}
                Round(if(s.camera=="back")"앞 카메라" else "뒤 카메라",Lucide.Camera,dim,54){LinkCall.look(if(s.camera=="back")"face" else "back")}
                Round("끊기",Lucide.Phone,Color(0xffdd3d35),54,135f){LinkCall.hang()}
            }
        }
    }
}
@Composable internal fun Over(s:LinkState){
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterVertically)){
        Label(if(s.practice)(if(s.why=="practice")"잘 울렸습니다" else "연습을 마쳤습니다") else if(s.stage==LinkStage.OVER&&s.why=="ended")"통화가 끝났습니다" else LinkTalk.said(s.why),24f,750,Color.White,align=TextAlign.Center)
        Label(if(s.practice)"손님이 링크를 누르면 이렇게 울립니다. 실제 전화에서는 받는 순간 영상이 연결됩니다." else if(s.joined>0)s.who+" · "+clock(s.joined) else s.who,15f,450,Quiet,align=TextAlign.Center)
        if(s.note.isNotEmpty())Label(s.note,14f,500,Color(0xffffe2b8),align=TextAlign.Center)
    }
}
