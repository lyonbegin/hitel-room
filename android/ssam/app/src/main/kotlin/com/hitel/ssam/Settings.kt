@file:OptIn(ExperimentalLayoutApi::class)
package com.hitel.ssam

// 설정 한곳. 전체 메뉴의 '설정'에서 들어오고, 대화·리더·새 책 만들기의 빠른 변경과 같은 값을 쓴다
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import java.io.File
import java.io.IOException
import kotlinx.coroutines.*

private val badInk=Color(0xFFB3261E)
private val setShape=RoundedCornerShape(12.dp)
private object SetIcon{
    const val PERSON="M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21v-1a7 7 0 0 1 16 0v1"
    const val SPARK="M12 3l2 6 6 2-6 2-2 6-2-6-6-2 6-2z"
    const val MIC="M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM6 11a6 6 0 0 0 12 0M12 17v4"
    const val STYLE="M4 6h16M4 12h10M4 18h13"
    const val BOOK="M5 4h12a2 2 0 0 1 2 2v14H7a2 2 0 0 1-2-2zM9 9h6M9 13h6"
    const val BELL="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6"
    const val TALK="M4 5h16v11H9l-5 4zM8 9h8M8 12h5"
    const val DISK="M4 5h16v6H4zM4 13h16v6H4zM7 8h2M7 16h2"
    const val INFO="M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v5M12 8v0.1"
}

@Composable private fun Group(title:String="",content:@Composable ColumnScope.()->Unit){
    Column(Modifier.padding(bottom=18.dp)){
        if(title.isNotEmpty())Para(title,13,20,600,webMuted,Modifier.padding(start=4.dp,bottom=6.dp))
        Column(Modifier.fillMaxWidth().clip(setShape).border(1.dp,line3,setShape),content=content)
    }
}
@Composable private fun SetRow(label:String,tag:String,value:String="",note:String="",icon:String="",go:()->Unit){
    Row(Modifier.fillMaxWidth().clickable(onClick=go).testTag(tag).heightIn(min=54.dp).padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
        if(icon.isNotEmpty()){Icon24(icon,Color(0xFF555555),21.dp);Spacer(Modifier.width(12.dp))}
        Column(Modifier.weight(1f)){Para(label,16,22);if(note.isNotEmpty())Para(note,13,19,400,webMuted)}
        if(value.isNotEmpty())Para(value,13,19,400,webMuted,Modifier.widthIn(max=150.dp).padding(start=8.dp))
        Spacer(Modifier.width(6.dp));Icon24("M9 6l6 6-6 6",chevron,16.dp,1.8f)
    }
    Line3()
}
@Composable private fun SetInfo(label:String,value:String){
    Row(Modifier.fillMaxWidth().heightIn(min=50.dp).padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
        Para(label,15,22,modifier=Modifier.weight(1f));Para(value,14,20,400,webMuted)
    }
    Line3()
}
@Composable private fun SetSwitch(label:String,note:String,on:Boolean,tag:String,change:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)){Para(label,15,22,600);Para(note,13,19,400,webMuted)}
        Switch(on,change,Modifier.testTag(tag),colors=SwitchDefaults.colors(checkedTrackColor=green))
    }
}
@Composable private fun Choices(items:List<String>,selected:Int,tag:String,pick:(Int)->Unit){
    FlowRow(Modifier.padding(14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        items.forEachIndexed{i,s->Act(s,"$tag$i",i==selected){pick(i)}}
    }
}
private fun one(content:@Composable ColumnScope.()->Unit):LazyListScope.()->Unit={item{Column(Modifier.fillMaxWidth(),content=content)}}

@Composable internal fun SettingsScreens(vm:TutorModel,page:String){
    val ctx=LocalContext.current
    LaunchedEffect(page){Ai.check(ctx);Speech.check(ctx);Remake.init(ctx);Gemma.check(ctx)}
    when(page){
        "settings-account"->Page(vm,"내 계정",content=one{AccountPart(vm)})
        "settings-interest"->Page(vm,"관심 과목",content=one{InterestPart(vm)})
        "settings-books"->Page(vm,"보유 교재",content=one{OwnedPart(vm)})
        "settings-ai"->Page(vm,"AI",content=one{AiSettings(vm)})
        "settings-voice"->Page(vm,"음성",content=one{
            Group{
                SetRow("듣기 (STT)","voice-stt",Speech.stt?.title?:"고르지 않음"){vm.page("settings-voice-stt")}
                SetRow("말하기 (TTS)","voice-tts",Speech.tts?.title?:"고르지 않음"){vm.page("settings-voice-tts")}
                SetRow("목소리와 속도","voice-tone","${vm.reader.rate}배"){vm.page("settings-voice-tone")}
            }
        })
        "settings-voice-stt"->Page(vm,"듣기 (STT)",content=one{VoiceParts(vm,"stt")})
        "settings-voice-tts"->Page(vm,"말하기 (TTS)",content=one{VoiceParts(vm,"tts")})
        "settings-voice-tone"->Page(vm,"목소리와 속도",content=one{VoiceParts(vm,"tone")})
        "settings-study"->Page(vm,"수업 방식",content=one{StudyPart()})
        "settings-make"->Page(vm,"새 책 만들기",content=one{MakePart()})
        "settings-password"->Page(vm,"비밀번호 바꾸기",content=one{PasswordPart(vm)})
        "settings-help"->Page(vm,"공지와 문의",content=one{HelpPart(vm)})
        "settings-storage"->Page(vm,"저장 공간",content=one{StoragePart(vm)})
        "settings-about"->Page(vm,"앱 정보",content=one{AboutPart()})
        else->Page(vm,"설정",content=one{MainPart(vm)})
    }
}

private fun version(c:android.content.Context)=runCatching{c.packageManager.getPackageInfo(c.packageName,0).versionName}.getOrNull().orEmpty()

@Composable private fun MainPart(vm:TutorModel){
    val ctx=LocalContext.current
    val base=remember{loadHub(ctx).base}
    val cfg=vm.demo.cfg
    Group{SetRow("내 계정","set-account",Cloud.person?.let{if(Cloud.expired)"다시 로그인" else it.name}?:"로그인","학교·학년, 관심 과목, 보유 교재",SetIcon.PERSON){vm.page("settings-account")}}
    Group("쌤"){
        SetRow("AI","set-ai",Ai.kind.title,icon=SetIcon.SPARK){vm.page("settings-ai")}
        SetRow("음성","set-voice",Speech.tts?.title?:"고르지 않음",icon=SetIcon.MIC){vm.page("settings-voice")}
        SetRow("수업 방식","set-study",(base?:Pref()).style,icon=SetIcon.STYLE){vm.page("settings-study")}
        SetRow("새 책 만들기","set-make",Gemma.now()?.title?:"모델 없음",icon=SetIcon.BOOK){vm.page("settings-make")}
    }
    Group("앱"){
        SetRow("공지와 문의","set-help",icon=SetIcon.TALK){vm.page("settings-help")}
        SetRow("알림","set-alarm",if(cfg.daily)cfg.time else "꺼짐",icon=SetIcon.BELL){vm.page("reminder-settings")}
        // 7일 미션이 생기기 전에 하던 주간 약속. 하던 것이 있을 때만 보인다
        if(remember{runCatching{json.fromJson(ctx.getSharedPreferences("ssam_extra",0).getString("mission-0",null),MissionState::class.java).phase!="new"}.getOrDefault(false)})SetRow("예전 용돈 약속","set-old-mission",icon=SetIcon.TALK){vm.openPromise()}
        SetRow("체험 예시","set-example",icon=SetIcon.BOOK){vm.startExample();vm.navigate(Screen.Home)}
        SetRow("저장 공간","set-storage",icon=SetIcon.DISK){vm.page("settings-storage")}
        SetRow("앱 정보","set-about",version(ctx),icon=SetIcon.INFO){vm.page("settings-about")}
    }
}

// ---- 내 계정
@Composable private fun AccountPart(vm:TutorModel){
    val x=vm.explore
    SignedPart(vm)
    Group{
        SetRow("학교·학년","account-school",(vm.book.school+" "+vm.book.grade).trim().ifEmpty{"설정하지 않음"}){x.profileSheet=true}
        SetRow("관심 과목","account-interest",x.catalog.interests.find{it.first==x.kept.academy}?.second?:"선택 안 함"){vm.page("settings-interest")}
        SetRow("보유 교재","account-books","${x.kept.ownedIndex.size}권"){vm.page("settings-books")}
    }
    Muted13("학교와 학년을 정하면 추천에 반영해요.")
}
@Composable private fun InterestPart(vm:TutorModel){
    val x=vm.explore
    Muted13("하나를 고르면 바로 저장돼요.",Modifier.padding(bottom=8.dp))
    (listOf("" to "선택 안 함")+x.catalog.interests).forEach{(id,name)->
        Row(Modifier.fillMaxWidth().clickable{x.kept=x.kept.copy(academy=id)}.padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
            RadioButton(x.kept.academy==id,{x.kept=x.kept.copy(academy=id)},colors=RadioButtonDefaults.colors(selectedColor=green));Para(name,15,22)
        }
        Line3()
    }
}
@Composable private fun OwnedPart(vm:TutorModel){
    val x=vm.explore
    Muted13("가지고 있는 교재를 고르면 바로 저장되고 내 교재에 모여요.",Modifier.padding(bottom=8.dp))
    x.catalog.five.forEachIndexed{i,subject->
        val title=x.catalog.books[subject]?.firstOrNull()?.title?:return@forEachIndexed
        val on=i in x.kept.ownedIndex
        CheckRow(on,title,subject){x.kept=x.kept.copy(ownedIndex=if(on)x.kept.ownedIndex-i else (x.kept.ownedIndex+i).sorted())}
    }
}

// ---- AI. 대화에서 연결이 안 될 때 뜨는 창과 설정 화면이 함께 쓴다
@Composable internal fun AiSettings(vm:TutorModel){
    val ctx=LocalContext.current
    var open by remember{mutableStateOf<AiKind?>(null)}
    var saved by remember{mutableStateOf(emptySet<AiKind>())}
    fun look(){saved=AiKind.entries.filter{it.cloud&&DeviceKey.load(ctx,it.id).isNotEmpty()}.toSet()}
    LaunchedEffect(Unit){Ai.check(ctx);Gemma.check(ctx);look()}
    Column{
        Para("1:1 쌤이 쓸 AI",16,24,700,modifier=Modifier.padding(bottom=6.dp))
        AiKind.entries.filter{it!=AiKind.GEMMA&&(Cloud.offers(it)||Ai.kind==it)}.forEach{k->
            val on=Ai.kind==k
            val state=when{on->"사용 중";k.cloud->if(k in saved)"키 있음" else "키 추가";else->if(Cloud.signedIn)"" else "로그인 필요"}
            fun tap(){
                when{
                    k.cloud->{open=k;if(k in saved)Ai.choose(ctx,k)}
                    else->{open=null;Ai.choose(ctx,k)}
                }
            }
            Column(Modifier.fillMaxWidth().padding(vertical=5.dp).clip(setShape).border(if(on)2.dp else 1.dp,if(on)green else line3,setShape)){
                Row(Modifier.fillMaxWidth().clickable{tap()}.testTag("ai-${k.id}").padding(start=4.dp,end=14.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
                    RadioButton(on,{tap()},colors=RadioButtonDefaults.colors(selectedColor=green))
                    Column(Modifier.weight(1f)){Text(k.title,fontSize=16.sp,fontWeight=FontWeight.Bold,color=ink);Small(k.detail)}
                    Text(state,Modifier.padding(start=8.dp),fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=if(on)green else gray)
                }
                if(k.cloud&&(open==k||on))Column(Modifier.padding(start=14.dp,end=14.dp,bottom=14.dp)){KeyPart(k,k in saved){look()}}
            }
        }
        if(Ai.kind!=AiKind.GEMMA){
            Para("답변 깊이",16,24,700,modifier=Modifier.padding(top=16.dp,bottom=8.dp))
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){effortNames.forEachIndexed{i,s->Act(s,"effort$i",vm.book.effort==i){vm.setEffort(i)}}}
            Muted13("깊이 생각할수록 답변이 늦어질 수 있어요.",Modifier.padding(top=8.dp))
        }
    }
}
@Composable private fun KeyPart(k:AiKind,has:Boolean,changed:()->Unit){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var typed by remember(k){mutableStateOf("")}
    var note by remember(k){mutableStateOf("")}
    var good by remember(k){mutableStateOf(false)}
    var models by remember(k){mutableStateOf(emptyList<String>())}
    fun tell(text:String,ok:Boolean){note=text;good=ok}
    val maker=k.title.removePrefix("내 ")
    OutlinedTextField(typed,{typed=it.take(400);note=""},Modifier.fillMaxWidth().testTag("key-input"),singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text(if(has)"다른 키로 바꾸기" else "$maker API 키")})
    Muted13("키는 이 폰 안에 암호화해서 저장하고 ${maker}에 연결할 때만 써요.",Modifier.padding(vertical=8.dp))
    Btn("저장",Modifier.testTag("key-save")){
        val key=DeviceKey.clean(typed)
        if(!aiKeyFits(k,key))tell(if(k.prefix.isEmpty())"키를 다시 확인해 주세요." else "${k.prefix}로 시작하는 $maker 키를 확인해 주세요.",false)
        else if(DeviceKey.save(ctx,key,k.id)){typed="";Ai.choose(ctx,k);changed();tell("저장했어요. 이제 이 AI로 답해요.",true)}
        else tell("저장하지 못했어요.",false)
    }
    if(has){
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
            TextButton({
                tell("확인하고 있어요…",true)
                scope.launch{
                    try{models=withContext(Dispatchers.IO){Ai.models(k,DeviceKey.load(ctx,k.id))};tell("잘 연결됐어요. 모델 ${models.size}개를 쓸 수 있어요.",true)}
                    catch(e:CancellationException){throw e}
                    catch(e:TutorError){tell(e.message.orEmpty(),false)}
                    catch(e:IOException){tell("인터넷 연결을 확인해 주세요.",false)}
                    catch(e:Exception){tell("목록을 읽지 못했어요.",false)}
                }
            },Modifier.testTag("key-check")){Text("연결 확인",color=green)}
            TextButton({
                DeviceKey.clear(ctx,k.id);models=emptyList()
                if(Ai.kind==k){Ai.choose(ctx,AiKind.BASE);tell("키를 지우고 기본 제공으로 돌아왔어요.",true)} else tell("키를 지웠어요.",true)
                changed()
            },Modifier.testTag("key-clear")){Text("키 지우기",color=gray)}
        }
        val auto="자동"
        Para("모델",15,22,600,modifier=Modifier.padding(top=4.dp,bottom=6.dp))
        val now=Ai.picked(k)
        WebSelect(now.ifEmpty{auto},(listOf(auto,now)+models).filter{it.isNotEmpty()}.distinct(),Modifier.fillMaxWidth().testTag("model"),44.dp,line3,15){v->Ai.chooseModel(ctx,k,if(v==auto)"" else v)}
        Muted13(if(models.isEmpty())"'연결 확인'을 누르면 고를 수 있는 모델이 나와요." else "'자동'은 쌤에게 맞춘 모델(${k.model})을 써요.",Modifier.padding(top=6.dp))
    }
    if(note.isNotEmpty())Para(note,14,20,400,if(good)green else badInk,Modifier.padding(top=8.dp).testTag("key-note"))
}

// ---- 수업 방식: 쌤마다 따로 정하지 않았을 때 쓰는 기본값
@Composable private fun StudyPart(){
    val ctx=LocalContext.current
    var now by remember{mutableStateOf((loadHub(ctx).base?:Pref()).let{it.style to it.load})}
    fun keep(style:String,load:String){now=style to load;saveHub(ctx,loadHub(ctx).apply{base=Pref(style,load)})}
    Group("수업 방식"){Choices(lessonStyles,lessonStyles.indexOf(now.first),"style"){keep(lessonStyles[it],now.second)}}
    Group("학습량"){Choices(lessonLoads,lessonLoads.indexOf(now.second),"load"){keep(now.first,lessonLoads[it])}}
    Muted13("모든 쌤에게 쓰는 기본값이에요. 쌤 상세에서 따로 정한 쌤은 그 설정을 따라요.")
}

// ---- 새 책 만들기
@Composable private fun MakePart(){
    Group("누가 읽나요"){val rows=Remake.levels.entries.toList();Choices(rows.map{it.value},rows.indexOfFirst{it.key==Remake.level},"make-level"){Remake.chooseLevel(rows[it].key)}}
    Group{SetSwitch("충전 중에만 만들기","배터리가 걱정되면 켜 두세요.",Remake.charging,"make-charging"){Remake.onlyCharging(it)}}
    GemmaModels()
}

// ---- 저장 공간
private fun File.weight():Long=if(isFile)length() else listFiles()?.sumOf{it.weight()}?:0L
private fun sized(n:Long)=when{n>=1_000_000_000->"%.1fGB".format(n/1e9);n>=1_000_000->"%.0fMB".format(n/1e6);n>0->"1MB 미만";else->"없음"}
@Composable private fun StoragePart(vm:TutorModel){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    val spare=listOf("export","camera","sample-exams.pdf").map{File(ctx.cacheDir,it)}
    var sizes by remember{mutableStateOf<List<Long>?>(null)}
    suspend fun look(){
        sizes=withContext(Dispatchers.IO){listOf(
            File(ctx.noBackupFilesDir,"gemma").weight(),
            Speech.sense.root(ctx).weight()+SuperVoice.pack.root(ctx).weight()+File(ctx.filesDir,"local-soda-ko-KR").weight()+File(ctx.filesDir,"local-soda-en-US").weight(),
            File(ctx.filesDir,"books").weight(),vm.folder.weight(),spare.sumOf{it.weight()})}
    }
    LaunchedEffect(Unit){look()}
    fun at(i:Int)=sizes?.let{sized(it[i])}?:"계산 중"
    Group{
        SetRow("Gemma 모델","space-gemma",at(0)){vm.page("settings-make")}
        SetRow("음성 파일","space-voice",at(1)){vm.page("settings-voice")}
        SetRow("내 책과 만든 새 책","space-books",at(2)){vm.openLearning("library")}
        SetInfo("대화에 넣은 사진",at(3))
        SetInfo("임시 파일",at(4))
    }
    BoxBtn("임시 파일 지우기",Modifier.testTag("space-clear"),size=15,height=44.dp){scope.launch{withContext(Dispatchers.IO){spare.forEach{it.deleteRecursively()}};look()}}
    Muted13("책 파일, 만든 새 책, 사진은 이 폰에만 저장돼요. 앱을 지우면 사라져요. 대화와 수업은 로그인하면 서버에도 저장돼요.",Modifier.padding(top=14.dp))
}

// ---- 앱 정보
@Composable private fun AboutPart(){
    val ctx=LocalContext.current
    val credit=remember{runCatching{ctx.assets.open("ATTRIBUTION.txt").bufferedReader().use{it.readText().trim()}}.getOrDefault("")}
    Group{
        SetInfo("버전",version(ctx))
        SetInfo("폰",Build.MANUFACTURER+" "+Build.MODEL)
        SetInfo("안드로이드",Build.VERSION.RELEASE)
        SetInfo("메모리","${remember{Gemma.memory(ctx)}}GB")
    }
    Para("사용한 자료와 라이선스",16,24,700,modifier=Modifier.padding(bottom=6.dp))
    Para(credit,12,18,400,webMuted)
}
