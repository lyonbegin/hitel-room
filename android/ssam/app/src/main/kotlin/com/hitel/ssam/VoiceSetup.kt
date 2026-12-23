package com.hitel.ssam

// 음성 안내 창과 STT·TTS 설정
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

// 1:1 쌤이나 책에 처음 들어왔을 때 한 번, 그 뒤로는 음성 버튼을 눌렀는데 준비가 안 됐을 때 뜬다
@Composable fun VoiceGuide(vm:TutorModel){
    val ctx=LocalContext.current
    fun close(){vm.voiceGuide=false;Speech.noteAsked(ctx)}
    AlertDialog({close()},modifier=Modifier.testTag("voice-guide"),title={Heading("음성을 골라 주세요")},text={
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text("쌤과 말로 공부하려면 두 가지가 필요해요.",color=ink,fontSize=15.sp,lineHeight=22.sp)
            for((name,now,ok) in listOf(Triple("말 듣기 (STT)",Speech.state(Speech.stt),Speech.ear!=null),Triple("말하기 (TTS)",Speech.state(Speech.tts),Speech.mouth!=null)))
                Column(Modifier.fillMaxWidth().background(if(ok)Color(0xFFEAF4F0) else Color(0xFFFFF7E3),RoundedCornerShape(12.dp)).padding(12.dp)){Text(name,fontWeight=FontWeight.Bold,fontSize=15.sp,color=ink);Small(now)}
        }
    },confirmButton={Button({close();vm.voiceSetup=true},Modifier.testTag("voice-guide-go"),colors=ButtonDefaults.buttonColors(containerColor=green)){Text("STT·TTS 설정하기")}},
        dismissButton={TextButton({Speech.trial=true;close();vm.runVoice()},Modifier.testTag("voice-guide-phone")){Text("우선 폰 기본으로",color=gray)}})
}

@Composable private fun Pick(title:String,detail:String,on:Boolean,ready:Boolean,tag:String,choose:()->Unit,extra:@Composable ColumnScope.()->Unit={}){
    val shape=RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(shape).border(if(on)2.dp else 1.dp,if(on)green else Color(0xFFDADFDD),shape).clickable(onClick=choose).testTag(tag).padding(start=6.dp,end=14.dp,top=10.dp,bottom=12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            RadioButton(on,choose,colors=RadioButtonDefaults.colors(selectedColor=green))
            Text(title,Modifier.weight(1f),fontSize=16.sp,fontWeight=FontWeight.Bold,color=ink)
            Text(if(ready)"준비됨" else "파일 필요",fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=if(ready)green else Color(0xFF8A5A00))
        }
        Column(Modifier.padding(start=48.dp)){Small(detail);extra()}
    }
}
@Composable private fun PackActions(p:Pack,tag:String,chosen:()->Unit){
    val ctx=LocalContext.current
    val file=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null){chosen();p.load(ctx,it)}}
    if(p.progress>=0){
        LinearProgressIndicator({p.progress},Modifier.fillMaxWidth().padding(top=10.dp),color=green)
        Row(verticalAlignment=Alignment.CenterVertically){Small("${(p.progress*100).toInt()}%");Spacer(Modifier.weight(1f));TextButton({p.cancel()}){Text("취소",color=gray)}}
    }else if(!p.ready)Row(Modifier.padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Act("받기 ${p.size/1_000_000}MB",tag,true){chosen();p.fetch(ctx)}
        Act("파일 불러오기"){file.launch(arrayOf("*/*"))}
    }
    if(p.problem.isNotEmpty())Small(p.problem,Color(0xFFB3261E))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun VoiceSetup(vm:TutorModel,close:()->Unit)=Sheet("음성 설정",close){
    VoiceParts(vm)
    Spacer(Modifier.height(18.dp))
    Btn(if(Speech.settled)"완료" else "나중에 하기",Modifier.testTag("voice-done")){close()}
}
// 창에서는 모두, 설정 화면에서는 stt·tts·tone 가운데 하나만 보여 준다
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun VoiceParts(vm:TutorModel,only:String=""){
    val ctx=LocalContext.current
    val r=vm.reader
    val scope=rememberCoroutineScope()
    var trial by remember{mutableStateOf<Job?>(null)}
    var heard by remember{mutableStateOf("")}
    var hearing by remember{mutableStateOf(false)}
    val voice=remember{BookVoice(ctx)}
    DisposableEffect(Unit){onDispose{trial?.cancel();voice.release()}}
    LaunchedEffect(Unit){Speech.check(ctx)}
    val zip=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)Speech.loadSoda(ctx,it)}
    fun say(text:String,who:String){trial?.cancel();trial=scope.launch{voice.say(text,who,r.rate)}}
    fun listen(){
        if(hearing){Ears.finish();return}
        trial?.cancel();heard="듣고 있어요. 말해 보세요…";hearing=true
        trial=scope.launch{
            try{heard=Ears.hear(ctx,"ko-KR"){heard=it}?.let{"들은 말: $it"}?:"말소리를 알아듣지 못했어요."}
            catch(e:TutorError){heard=e.message.orEmpty()}finally{hearing=false}
        }
    }
    val permit=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){if(it)listen() else heard="마이크 권한이 필요해요."}
    if(only.isEmpty()||only=="stt"){
        Para("말 듣기 (STT)",18,25,700,modifier=Modifier.padding(top=8.dp,bottom=4.dp))
        Pick(Stt.SODA.title,Stt.SODA.detail,Speech.stt==Stt.SODA,Speech.sodaKo,"stt-soda",{Speech.choose(ctx,Stt.SODA)}){
            if(!Speech.sodaFits)Small("이 폰은 지원하지 않아요 (안드로이드 12 이상 64비트 필요).",Color(0xFFB3261E))
            else{
                Small("한국어 ${if(Speech.sodaKo)"준비됨" else "없음"} · 영어 ${if(Speech.sodaEn)"준비됨" else "없음"}")
                if(Speech.importing)Row(Modifier.padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){CircularProgressIndicator(Modifier.size(18.dp),color=green,strokeWidth=2.dp);Spacer(Modifier.width(8.dp));Small("확인하고 있어요…")}
                else Box(Modifier.padding(top=8.dp)){Act("ZIP 불러오기","soda-load",!Speech.sodaKo){Speech.choose(ctx,Stt.SODA);zip.launch(arrayOf("application/zip","application/octet-stream","*/*"))}}
            }
            if(Speech.problem.isNotEmpty())Small(Speech.problem,Color(0xFFB3261E))
        }
        Pick(Stt.SENSE.title,Stt.SENSE.detail,Speech.stt==Stt.SENSE,Speech.sense.ready,"stt-sense",{Speech.choose(ctx,Stt.SENSE)}){
            PackActions(Speech.sense,"sense-fetch"){Speech.choose(ctx,Stt.SENSE)}
            if(Speech.sense.ready)TextButton({Ears.release();scope.launch{Speech.sense.wipe(ctx)}},contentPadding=PaddingValues(0.dp)){Text("지우기",color=gray)}
        }
        Pick(Stt.PHONE.title,Stt.PHONE.detail,Speech.stt==Stt.PHONE,true,"stt-phone",{Speech.choose(ctx,Stt.PHONE)})
        Row(Modifier.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Act(if(hearing)"그만 듣기" else "마이크 시험","stt-try",true){if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)listen() else permit.launch(Manifest.permission.RECORD_AUDIO)}
            if(heard.isNotEmpty())Text(heard,Modifier.weight(1f).testTag("stt-heard"),fontSize=14.sp,lineHeight=20.sp,color=ink)
        }
    }
    if(only.isEmpty()||only=="tts"){
        Para("말하기 (TTS)",18,25,700,modifier=Modifier.padding(top=18.dp,bottom=4.dp))
        Pick(Tts.SUPER.title,Tts.SUPER.detail,Speech.tts==Tts.SUPER,SuperVoice.ready,"tts-super",{Speech.choose(ctx,Tts.SUPER)}){
            PackActions(SuperVoice.pack,"voice-fetch"){Speech.choose(ctx,Tts.SUPER)}
            if(SuperVoice.ready)TextButton({trial?.cancel();SuperVoice.delete(ctx)},contentPadding=PaddingValues(0.dp)){Text("지우기",color=gray)}
        }
        Pick(Tts.PHONE.title,Tts.PHONE.detail,Speech.tts==Tts.PHONE,true,"tts-phone",{Speech.choose(ctx,Tts.PHONE)})
    }
    if(only.isEmpty()||only=="tone"){
        if(Speech.tts==Tts.SUPER&&SuperVoice.ready)for((who,now) in listOf("쌤" to SuperVoice.teacher,"친구" to SuperVoice.friend)){
            Para("$who 목소리",15,22,700,modifier=Modifier.padding(top=10.dp,bottom=6.dp))
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){SuperVoice.names.forEachIndexed{n,label->Act(label,strong=n==now){SuperVoice.choose(ctx,who=="친구",n);say(if(who=="친구")"우유가 다 떨어져서요!" else "안녕하세요. 같이 읽어 볼까요?",who)}}}
        }
        Para("말하기 속도",15,22,700,modifier=Modifier.padding(top=12.dp,bottom=6.dp))
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){listOf(.8f,.9f,1f,1.1f,1.2f,1.4f).forEach{v->Act("${v}배",strong=r.rate==v){r.pace(v)}}}
        Row(Modifier.padding(top=12.dp)){Act("목소리 시험","tts-try",true){if(Speech.mouth==null)heard="말하기(TTS)를 먼저 준비해 주세요." else say("안녕하세요. We ran out of milk. 같이 읽어 볼까요?","쌤")}}
        if(only=="tone"&&heard.isNotEmpty())Small(heard,modifier=Modifier.padding(top=8.dp))
    }
}
