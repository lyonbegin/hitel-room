package com.hitel.ssai

import android.Manifest
import android.app.DownloadManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hitel.soda.sdk.LocalSodaSdk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun seconds(ms:Long)="%.1f초".format(ms/1000.0)

/** Turning work in other apps on, and what has been learned so far. */
@Composable fun AppControlScreen(nav:Navigation,notify:(String)->Unit) {
    val c=LocalContext.current
    var needs by remember{mutableStateOf(AppCenter.needs(c))}
    var on by remember{mutableStateOf(AppPrefs.enabled(c))}
    LaunchedEffect(Unit){while(true){needs=AppCenter.needs(c);delay(1000)}}
    var forget by remember{mutableStateOf<Skill?>(null)}
    var opened by remember{mutableStateOf("")}
    Page("앱 조작",nav){
        DeskInfo("액션 채팅에서 “유튜브에서 아이유 틀어 줘”처럼 말하면 SSAI가 그 앱을 열어 대신 누르고 입력합니다. 처음 하는 일은 AI가 화면을 보며 찾아가고, 한 번 성공한 일은 순서를 기억해 다음부터 AI 없이 바로 합니다.")
        NoteBox("일하는 동안 그 앱 화면의 글이 앱 조작 모델로 전달됩니다. 모델이 GPT이면 OpenAI로 전송됩니다. 비밀번호 칸의 내용은 전달하지 않습니다. 보내기, 주문, 삭제 같은 버튼은 누르기 전에 항상 물어보고, 결제와 비밀번호는 직접 하시도록 멈춥니다.")
        if(!on)Primary("앱 조작 켜기"){AppPrefs.setEnabled(c,true);on=true;needs=AppCenter.needs(c)}
        else Secondary("앱 조작 끄기"){AppPrefs.setEnabled(c,false);on=false;AppCenter.stop();needs=AppCenter.needs(c)}
        DeskCard{needs.filter{it.key!="on"}.forEach{n->DeskRow(n.title,n.detail,{DeskBadge(if(n.ok)"✓" else "!")}){
            if(n.key=="access")runCatching{c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))} else nav.go("models")
        }}}
        if(needs.any{it.key=="access"&&!it.ok}){
            DeskInfo("접근성에서 SSAI가 눌리지 않으면 앱 정보 오른쪽 위 점 세 개에서 ‘제한된 설정 허용’을 선택하고 다시 켜 주세요.")
            Secondary("SSAI 앱 정보 열기"){runCatching{c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",c.packageName,null)))}}
        }
        DeskHeading("배운 작업")
        val skills=SkillBook.skills
        if(skills.isEmpty())DeskZero("아직 배운 작업이 없습니다.","한 번 성공한 일이 여기에 저장됩니다.")
        else DeskCard{skills.forEach{s->
            DeskRow(s.app+" · "+s.goal,(if(s.steps.isEmpty())"다음에 할 때 다시 배웁니다." else "${s.runs}번 함 · 처음 "+seconds(s.learnedMs)+(if(s.runs>1)" → 최근 "+seconds(s.lastMs) else "")),null){opened=if(opened==s.id)"" else s.id}
            if(opened==s.id)Column(Modifier.padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                if(s.phrases.isNotEmpty())Hint("이렇게 말하면 바로 합니다: "+s.phrases.takeLast(3).joinToString(" / "))
                s.steps.forEachIndexed{i,x->Hint("${i+1}. "+AppRunner.label(x,emptyMap()))}
                Row(horizontalArrangement=Arrangement.spacedBy(18.dp)){
                    if(s.steps.isNotEmpty())DeskLink("다시 배우기"){SkillBook.relearn(s.id);notify("다음에 할 때 처음부터 다시 배웁니다.")}
                    DeskLink("지우기"){forget=s}
                }
            }
        }}
    }
    forget?.let{s->Confirm("배운 작업 지우기","“"+s.goal+"” 순서를 지웁니다.",{forget=null}){SkillBook.forget(s.id)}}
}

/** Speech recognition for the chat and the voice that reads answers. */
@Composable fun VoiceScreen(nav:Navigation,notify:(String)->Unit) {
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var stt by remember{mutableStateOf(VoicePrefs.stt(c))}
    var tts by remember{mutableStateOf(VoicePrefs.tts(c))}
    var aloud by remember{mutableStateOf(VoicePrefs.aloud(c))}
    var speaker by remember{mutableIntStateOf(VoicePrefs.speaker(c))}
    var tick by remember{mutableIntStateOf(0)}
    var working by remember{mutableStateOf("")}
    var trying by remember{mutableStateOf("")}
    var heard by remember{mutableStateOf("")}
    val files=remember{Stt.entries.mapNotNull{it.file}+Tts.entries.mapNotNull{it.file}}
    LaunchedEffect(Unit){while(true){
        for(f in files){
            val d=withContext(Dispatchers.IO){download(c,VoicePrefs.job(c,f))}
            if(d?.status==DownloadManager.STATUS_SUCCESSFUL&&working.isEmpty()){
                working=f.name
                val r=withContext(Dispatchers.IO){runCatching{VoiceFiles.settle(c,f)}}
                working=""
                notify(r.exceptionOrNull()?.message?.takeIf{m->m.any{it in '가'..'힣'}}?:if(r.isSuccess)"음성을 사용할 준비가 됐습니다." else "음성 파일을 저장하지 못했습니다.")
            }
        }
        tick++;delay(700)
    }}
    val mouth=remember(tts,tick==0){Mouths.create(c,tts)}
    DisposableEffect(mouth){onDispose{mouth.close()}}
    var ear by remember{mutableStateOf<Ear?>(null)}
    DisposableEffect(Unit){onDispose{ear?.cancel()}}
    fun listen(){
        heard="";trying="stt"
        val e=Ears.create(c,object:Hearing{
            override fun heard(text:String){heard=text}
            override fun level(value:Float){}
            override fun ended(){trying="";ear=null}
            override fun failed(why:String){trying="";ear=null;heard=why}
        });ear=e;e.start()
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){if(it)listen() else notify("마이크 권한이 필요합니다.")}
    val zip=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri==null)return@rememberLauncherForActivityResult
        working="SODA"
        scope.launch{
            val r=withContext(Dispatchers.IO){runCatching{LocalSodaSdk(c){_,_->}.use{it.importModel(uri)}}}
            working=""
            r.onSuccess{if(it=="ko-KR"){VoicePrefs.setStt(c,Stt.SODA);stt=Stt.SODA;notify("SODA 한국어를 사용할 준비가 됐습니다.")} else notify("한국어 파일이 아닙니다.")}
                .onFailure{e->android.util.Log.w("SsaiVoice","SODA_IMPORT "+e.javaClass.simpleName);notify("이 파일을 쓰지 못했습니다. Gallery에서 쓰던 한국어 ZIP인지, 구글 음성 서비스가 같은 버전인지 확인해 주세요.")}
        }
    }
    @Composable fun Fetch(f:VoiceFile) {
        val d=remember(tick){download(c,VoicePrefs.job(c,f))}
        val ready=remember(tick){VoiceFiles.path(c,f)!=null}
        when{
            working==f.name->DeskInfo("저장하고 확인하고 있습니다.")
            ready->Row{DeskLink("받은 파일 지우기"){VoiceFiles.delete(c,f);tick++}}
            d!=null&&d.status!=DownloadManager.STATUS_FAILED->{
                DeskInfo(if(d.status==DownloadManager.STATUS_PAUSED)"와이파이에 연결되면 이어받습니다." else gb(d.done)+" / "+gb(f.bytes))
                if(d.total>0)LinearProgressIndicator(progress={(d.done.toFloat()/d.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Blue)
                Row{DeskLink("받기 취소"){VoiceFiles.cancel(c,f);tick++}}
            }
            else->Row{DeskLink("받기 · "+gb(f.bytes)){if(!VoiceFiles.fetch(c,f))notify("저장 공간이 부족하거나 받기를 시작하지 못했습니다.") else notify("와이파이에서 받기 시작합니다.");tick++}
                if(d?.status==DownloadManager.STATUS_FAILED){Spacer(Modifier.width(12.dp));Hint("지난번에는 받지 못했습니다.")}}
        }
    }
    Page("음성",nav){
        DeskHeading("말을 글로 (STT)")
        DeskInfo("액션 채팅의 마이크에 씁니다. 통화 녹음을 글로 바꾸는 엔진은 따로 있고 바뀌지 않습니다.")
        DeskCard{Stt.entries.forEach{v->
            val ready=remember(tick,v){Ears.ready(c,v)}
            ChoiceRow(v.title+if(v.korean)"" else " · 한국어 안 됨",if(v==stt)Lucide.Check else null,v==stt){
                when{
                    ready->{VoicePrefs.setStt(c,v);stt=v}
                    v==Stt.SODA->{if(Build.VERSION.SDK_INT<31||!LocalSodaSdk.supportsDevice())notify("이 휴대폰에서는 쓸 수 없습니다.") else zip.launch(arrayOf("*/*"))}
                    v.file!=null->notify("먼저 파일을 받아 주세요.")
                    else->notify("Android 12 이상에서 사용할 수 있습니다.")
                }
            }
            DeskInfo(v.detail)
            if(v==Stt.SODA){
                if(working=="SODA")DeskInfo("언어 파일을 확인하고 있습니다.")
                else Row{DeskLink(if(ready)"언어 파일 바꾸기" else "언어 파일(ZIP) 불러오기"){if(Build.VERSION.SDK_INT<31||!LocalSodaSdk.supportsDevice())notify("이 휴대폰에서는 쓸 수 없습니다.") else zip.launch(arrayOf("*/*"))}}
            }
            v.file?.let{Fetch(it)}
            Spacer(Modifier.height(8.dp))
        }}
        Secondary(if(trying=="stt")"듣기 끝내기" else "말해서 시험하기",trying!="tts"){
            if(trying=="stt")ear?.finish() else if(c.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)listen() else permission.launch(Manifest.permission.RECORD_AUDIO)
        }
        if(trying=="stt"||heard.isNotBlank())NoteBox(heard.ifBlank{"듣고 있습니다. 말씀해 주세요."})

        DeskHeading("글을 말로 (TTS)")
        DeskInfo("액션 채팅의 답변과 홈 화면을 읽어 줍니다. 전화 통화 음성은 삼성 텍스트 통화가 담당합니다.")
        DeskCard{Tts.entries.forEach{v->
            val ready=remember(tick,v){Mouths.ready(c,v)}
            ChoiceRow(v.title+if(v.korean)"" else " · 한국어 안 됨",if(v==tts)Lucide.Check else null,v==tts){
                if(ready){mouth.stop();trying="";VoicePrefs.setTts(c,v);tts=v} else notify(if(v.file!=null)"먼저 파일을 받아 주세요." else "Android 12 이상에서 사용할 수 있습니다.")
            }
            DeskInfo(v.detail)
            v.file?.let{Fetch(it)}
            Spacer(Modifier.height(8.dp))
        }}
        if(tts==Tts.SUPERTONIC)Select("목소리",(0..9).toList(),speaker,{"목소리 "+(it+1)}){speaker=it;VoicePrefs.setSpeaker(c,it)}
        Secondary(if(trying=="tts")"그만 듣기" else "목소리 들어 보기",trying!="stt"){
            if(trying=="tts"){mouth.stop();trying=""} else{
                trying="tts"
                mouth.speak(if(tts.korean)"안녕하세요. 싸이입니다. 무엇을 도와드릴까요?" else "Hello. This is SSAI. How can I help you?",if(tts.korean)"ko-KR" else "en-US"){why->trying="";if(why.isNotEmpty())notify(why)}
            }
        }
        DeskCard{ChoiceRow("말로 물으면 답도 읽어 주기",if(aloud)Lucide.Check else null,aloud){aloud=!aloud;VoicePrefs.setAloud(c,aloud)}}
    }
}
