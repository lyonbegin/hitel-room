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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hitel.soda.sdk.LocalSodaSdk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun seconds(ms:Long)="%.1f초".format(ms/1000.0)

/** What is still missing before SSAI can work in other apps. */
@Composable private fun Readiness(nav:Navigation) {
    val c=LocalContext.current
    var needs by remember{mutableStateOf(AppCenter.needs(c))}
    LaunchedEffect(Unit){while(true){needs=AppCenter.needs(c);delay(1000)}}
    val on=needs.first{it.key=="on"}.ok
    if(!on)Primary("앱 조작 켜기"){AppPrefs.setEnabled(c,true);needs=AppCenter.needs(c)}
    DeskCard{needs.filter{it.key!="on"}.forEach{n->DeskRow(n.title,n.detail,{DeskBadge(if(n.ok)"✓" else "!")}){
        if(n.key=="access")runCatching{c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))} else nav.go("models")
    }}}
    if(needs.any{it.key=="access"&&!it.ok}){
        DeskInfo("접근성에서 SSAI가 눌리지 않으면 앱 정보 오른쪽 위 점 세 개에서 ‘제한된 설정 허용’을 선택하고 다시 켜 주세요.")
        Secondary("SSAI 앱 정보 열기"){runCatching{c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",c.packageName,null)))}}
    }
    if(on)Row{DeskLink("앱 조작 끄기"){AppPrefs.setEnabled(c,false);AppCenter.stop();needs=AppCenter.needs(c)}}
}
@Composable private fun SkillRow(s:Skill,open:Boolean,toggle:()->Unit,forget:()->Unit,share:()->Unit) {
    DeskRow(s.goal,(if(s.runs==0)"연습 "+seconds(s.lastMs) else "${s.runs}번 함 · 최근 "+seconds(s.lastMs))+(if(s.steps.any{AppScreenText.asks(it)})" · 누르기 전에 물어봄" else ""),null){toggle()}
    if(open)Column(Modifier.padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        if(s.phrases.isNotEmpty())Hint("이렇게 말하면 바로 합니다: "+s.phrases.takeLast(3).joinToString(" / "))
        s.steps.forEachIndexed{i,x->Hint("${i+1}. "+AppRunner.label(x,emptyMap())+(if(AppScreenText.asks(x))" (누르기 전에 물어봄)" else ""))}
        Row(horizontalArrangement=Arrangement.spacedBy(18.dp)){DeskLink("SKILL.md 내보내기",share);DeskLink("지우기",forget)}
    }
}
internal object AppScreenText{fun asks(s:SkillStep)=s.mark?.let{Caution.of(UiNode(0,it.label,it.id),Screen("",emptyList()))!=Caution.Kind.FREE}==true}

/** Skills that can be run, and the way to them. */
@Composable fun AppControlScreen(nav:Navigation,notify:(String)->Unit) {
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var forget by remember{mutableStateOf<Skill?>(null)}
    var opened by remember{mutableStateOf("")}
    var incoming by remember{mutableStateOf<Skill?>(null)}
    var sending by remember{mutableStateOf<Skill?>(null)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")){uri->val s=sending;sending=null
        if(uri!=null&&s!=null)scope.launch{val ok=withContext(Dispatchers.IO){runCatching{c.contentResolver.openOutputStream(uri)!!.use{it.write(SkillBook.text(s).toByteArray())}}.isSuccess};notify(if(ok)"저장했습니다." else "저장하지 못했습니다.")}}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            val text=withContext(Dispatchers.IO){runCatching{c.contentResolver.openInputStream(uri)!!.use{it.readNBytes(200_000).decodeToString()}}.getOrNull()}
            val s=text?.let(SkillFile::read)
            if(s==null)notify("앱 조작 순서가 들어 있는 SKILL.md가 아닙니다.") else incoming=s
        }
    }
    Page("스킬",nav){
        DeskInfo("액션 채팅에서 시키면 GPT는 무슨 앱이 필요한지만 정하고, 앱을 여는 일은 휴대폰 안에서 합니다. 스킬이 있으면 AI 없이 바로 하고, 없으면 Gemma가 해 보면서 스킬로 만듭니다.")
        NoteBox("다른 앱의 화면은 휴대폰 밖으로 나가지 않습니다. 보내기, 호출, 주문, 삭제 같은 버튼은 스킬이라도 누르기 전에 물어보고, 결제와 비밀번호 앞에서는 멈춥니다.")
        Readiness(nav)
        Primary("앱 학습시키기"){nav.go("learn")}
        val skills=SkillBook.skills
        DeskHeading("배운 스킬"+if(skills.isEmpty())"" else " ${skills.size}개")
        if(skills.isEmpty())DeskZero("아직 스킬이 없습니다.","앱을 골라 학습시키면 여기에 모입니다.")
        skills.groupBy{it.app}.forEach{(app,list)->
            Label(app,15f,700,modifier=Modifier.padding(top=8.dp))
            DeskCard{list.forEach{s->SkillRow(s,opened==s.id,{opened=if(opened==s.id)"" else s.id},{forget=s}){sending=s;save.launch(SkillFile.folder(s)+"-SKILL.md")}}}
        }
        Secondary("SKILL.md 가져오기"){pick.launch(arrayOf("*/*"))}
        Hint("Edge Gallery와 같은 형식입니다. 앱을 누르는 순서가 들어 있는 스킬만 가져올 수 있습니다.")
    }
    forget?.let{s->Confirm("스킬 지우기","“"+s.goal+"” 스킬을 지웁니다.",{forget=null}){SkillBook.forget(s.id)}}
    incoming?.let{s->Confirm("이 스킬을 가져올까요?",s.app+" · "+s.goal+"\n\n"+s.steps.mapIndexed{i,x->"${i+1}. "+AppRunner.label(x,emptyMap())}.joinToString("\n")+"\n\n다른 사람이 만든 스킬이면 순서를 꼭 확인해 주세요.",{incoming=null}){SkillBook.keep(s.copy(id=uid(),runs=0));notify("스킬을 가져왔습니다.")}}
}

/** Choose an app; Gemma walks through it and turns what it can do into skills. */
@Composable fun LearnScreen(nav:Navigation,pkg:String,notify:(String)->Unit) {
    val c=LocalContext.current
    if(pkg.isBlank()){
        var q by remember{mutableStateOf("")}
        var apps by remember{mutableStateOf<List<InstalledApps.Entry>>(emptyList())}
        LaunchedEffect(Unit){apps=withContext(Dispatchers.IO){InstalledApps.list(c)}}
        Page("학습시키기",nav){
            DeskInfo("앱을 고르면 Gemma가 그 앱을 살펴보고, 할 수 있는 일을 스킬로 만듭니다.")
            AppCenter.learning?.takeIf{it.running}?.let{l->NoteBox(l.app+" 학습 중 · "+l.stage);Secondary("진행 상황 보기"){nav.go("learn",l.pkg)}}
            Input("앱 찾기",q,{q=it},placeholder="앱 이름")
            if(apps.isEmpty())DeskInfo("앱 목록을 읽고 있습니다.")
            DeskCard{apps.filter{q.isBlank()||AppTalk.squash(it.label).contains(AppTalk.squash(q))}.forEach{a->key(a.pkg){
                val n=SkillBook.skills.count{it.pkg==a.pkg}
                DeskRow(a.label,if(n>0)"스킬 ${n}개" else "",{AppIcon(a.pkg)}){nav.go("learn",a.pkg)}
            }}}
        }
        return
    }
    val name=remember(pkg){InstalledApps.label(c,pkg)}
    val l=AppCenter.learning?.takeIf{it.pkg==pkg}
    var task by remember{mutableStateOf("")}
    var value by remember{mutableStateOf("")}
    var facts by remember{mutableStateOf<AppFacts?>(null)}
    var opened by remember{mutableStateOf("")}
    var showMap by remember{mutableStateOf(false)}
    LaunchedEffect(pkg){facts=withContext(Dispatchers.IO){AppReader.read(c,pkg,name)}}
    val busy=AppCenter.live!=null
    Page(name,nav){
        if(l!=null){
            NoteBox((if(l.running)"" else "학습 끝 · ")+l.stage+(if(l.detail.isBlank())"" else "\n"+l.detail))
            if(l.running)Primary("멈추기"){AppCenter.stop()}
            if(!l.named)Hint("폰 안의 모델을 쓰지 못해 스킬 이름을 간단히 붙였습니다.")
        }
        if(l?.running!=true){
            Readiness(nav)
            fun go(t:String,v:String){when{!AppCenter.ready(c)->notify("위의 준비를 먼저 마쳐 주세요.");busy->notify("지금 다른 일을 하고 있습니다.");else->AppCenter.learn(pkg,t,v)}}
            DeskHeading("이 앱 전체 학습")
            DeskInfo("화면을 하나씩 열어 보며 앱 지도를 만들고, 할 수 있는 일을 스킬로 정리해 연습까지 합니다. 보통 몇 분에서 20분쯤 걸리며 언제든 멈출 수 있습니다. 로그인이 필요한 앱은 먼저 로그인해 주세요. 하는 동안 휴대폰을 쓸 수 없습니다.")
            Primary("전체 학습 시작",!busy){go("","")}
            DeskHeading("한 가지만 학습")
            Input("배울 일",task,{task=it.take(100)},placeholder="예: 서울역까지 택시 부르기")
            Input("다음에 달라질 말 (없으면 비워 두세요)",value,{value=it.take(40)},placeholder="예: 서울역")
            Secondary("이 일 학습 시작",!busy&&task.isNotBlank()){if(value.isNotBlank()&&!task.contains(value.trim()))notify("달라질 말이 배울 일 안에 있어야 합니다.") else go(task,value)}
            Hint("호출, 보내기, 주문, 삭제, 결제 같은 버튼은 학습 중에 누르지 않습니다. 그 앞에서 멈추고 위치만 기억합니다.")
        }
        val skills=SkillBook.skills.filter{it.pkg==pkg}
        if(skills.isNotEmpty()){
            DeskHeading("이 앱의 스킬 ${skills.size}개")
            DeskCard{skills.forEach{s->SkillRow(s,opened==s.id,{opened=if(opened==s.id)"" else s.id},{SkillBook.forget(s.id)}){nav.go("appControl")}}}
        }
        val map=l?.map?:remember(pkg,l?.running){AppCenter.mapOf(pkg)}
        if(map!=null){
            DeskHeading("앱 지도",if(showMap)"접기" else "펼치기"){showMap=!showMap}
            DeskInfo("화면 ${map.pages.size}개를 살펴봤습니다.")
            if(showMap)DeskCard{map.pages.forEach{p->DeskRow("${p.id}. "+p.title.ifBlank{"제목 없는 화면"},p.controls.take(12).joinToString(" · ")+(if(p.finals.isEmpty())"" else "\n물어보고 누를 것: "+p.finals.joinToString(", "){it.first}),null,false)}}
        }
        facts?.let{f->
            DeskHeading("앱에서 읽은 정보")
            DeskInfo("버전 "+f.version.ifBlank{"알 수 없음"}+" · 바로 가는 주소 ${f.links.size}개 · 바로가기 ${f.shortcuts.size}개 · 앱 검색 "+(if(f.search)"지원" else "없음")+" · 화면 배치 파일 "+(if(f.layouts>0)"${f.layouts}개" else "읽을 수 없음"))
        }
    }
}
@Composable private fun AppIcon(pkg:String) {
    val c=LocalContext.current
    val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,pkg){value=withContext(Dispatchers.IO){runCatching{
        val d=c.packageManager.getApplicationIcon(pkg);val b=android.graphics.Bitmap.createBitmap(96,96,android.graphics.Bitmap.Config.ARGB_8888)
        d.setBounds(0,0,96,96);d.draw(android.graphics.Canvas(b));b.asImageBitmap()}.getOrNull()}}
    Box(Modifier.size(36.dp)){icon?.let{Image(it,null,Modifier.fillMaxSize())}}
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
    LaunchedEffect(Unit){val stalls=files.associateWith{Stall()};while(true){
        for(f in files){
            val d=withContext(Dispatchers.IO){VoiceFiles.progress(c,f)}
            if(stalls.getValue(f).of(VoicePrefs.job(c,f),d))VoiceFiles.direct(c,f)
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
        val d=remember(tick){VoiceFiles.progress(c,f)}
        KeepOn(d?.status==DownloadManager.STATUS_RUNNING)
        val ready=remember(tick){VoiceFiles.path(c,f)!=null}
        when{
            working==f.name->DeskInfo("저장하고 확인하고 있습니다.")
            ready->Row{DeskLink("받은 파일 지우기"){VoiceFiles.delete(c,f);tick++}}
            d!=null&&d.status!=DownloadManager.STATUS_FAILED->{
                DeskInfo(if(d.status==DownloadManager.STATUS_PAUSED)"연결되면 이어받습니다." else gb(d.done)+" / "+gb(f.bytes))
                if(d.total>0)LinearProgressIndicator(progress={(d.done.toFloat()/d.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Blue)
                Row{DeskLink("받기 취소"){VoiceFiles.cancel(c,f);tick++}}
            }
            else->Row{DeskLink("받기 · "+gb(f.bytes)){if(!VoiceFiles.fetch(c,f))notify("저장 공간이 부족하거나 받기를 시작하지 못했습니다.") else notify("받기 시작합니다.");tick++}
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
