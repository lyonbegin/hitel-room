package com.hitel.ssai

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aicallagent.app.CallAccessibilityService
import com.aicallagent.app.local.LocalModelRuntime
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun gb(bytes:Long)=if(bytes<100_000_000)"%.0fMB".format(bytes/1e6) else "%.1fGB".format(bytes/1e9)
private fun modelError(code:String)=when(code){
    ""->"";"CANCELLED"->"취소했습니다.";"STORAGE"->"저장 공간이 부족합니다.";"INVALID_MODEL","HASH_MISMATCH","MODEL_SIZE"->"사용할 수 없는 모델 파일입니다."
    "MEMORY"->"메모리가 부족합니다. 더 작은 모델을 사용해 주세요.";"TIMEOUT"->"시간이 너무 오래 걸려 중단했습니다.";"LOAD_FAILED"->"모델을 불러오지 못했습니다. CPU 방식이나 다른 모델로 바꿔 보세요."
    else->"모델을 처리하지 못했습니다. ($code)"
}
/** Asks either the system's download or the app's own, see [Direct]. */
internal fun download(c:Context,id:Long,url:String,to:File,bytes:Long):Download? {
    if(id==Direct.ID)return if(url.isEmpty())null else Direct.state(url,to,bytes)
    if(id<0)return null
    val manager=c.getSystemService(DownloadManager::class.java)
    return manager.query(DownloadManager.Query().setFilterById(id))?.use{
        if(!it.moveToFirst())return null
        Download(it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
            it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)))
    }
}

internal fun forget(c:Context,id:Long,to:File){if(id>=0)c.getSystemService(DownloadManager::class.java).remove(id);Direct.stop(to,true)}
/** The system has not begun after a while: it does not accept this connection. */
internal class Stall{
    private var id=-1L;private var since=0L
    fun of(now:Long,d:Download?):Boolean {
        val waiting=now>=0&&d!=null&&d.done==0L&&(d.status==DownloadManager.STATUS_PENDING||d.status==DownloadManager.STATUS_PAUSED)
        if(!waiting||now!=id){id=if(waiting)now else -1;since=SystemClock.elapsedRealtime();return false}
        return SystemClock.elapsedRealtime()-since>10_000
    }
}
@Composable internal fun KeepOn(on:Boolean){val v=androidx.compose.ui.platform.LocalView.current;DisposableEffect(on){v.keepScreenOn=on;onDispose{v.keepScreenOn=false}}}

/** Which model does what, and the models kept on this phone. */
@Composable fun ModelScreen(nav:Navigation,notify:(String)->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val runtime=remember{if(CallPrefs.localSupported())runCatching{LocalModelRuntime.get(context)}.getOrNull() else null}
    var snapshot by remember{mutableStateOf(runtime?.snapshot())}
    var models by remember{mutableStateOf(runtime?.models().orEmpty())}
    fun choices()=AiUse.entries.associateWith{Ai.choice(context,it)}
    var chosen by remember{mutableStateOf(choices())}
    var gpu by remember{mutableStateOf(runtime?.selectedGpu()==true)}
    var loading by remember{mutableStateOf<Download?>(null)}
    var testing by remember{mutableStateOf("")}
    var answer by remember{mutableStateOf("")}
    var remove by remember{mutableStateOf<String?>(null)}
    var live by remember{mutableStateOf(CallPrefs.live(context))}
    // The phone holds the model while it waits for calls, so it cannot be swapped underneath it.
    val held=runtime?.callOwned()==true
    val busy=snapshot?.busy==true
    fun target(name:String)=File(context.getExternalFilesDir(null),"models/$name")
    fun direct(){val name=CallPrefs.downloadName(context);forget(context,CallPrefs.download(context),target(name));CallPrefs.setDownload(context,Direct.ID,name)}
    KeepOn(loading?.status==DownloadManager.STATUS_RUNNING)
    LaunchedEffect(runtime){
        val stall=Stall()
        while(true){
            if(runtime!=null){
                snapshot=runtime.snapshot()
                models=withContext(Dispatchers.IO){runtime.models()}
                chosen=choices()
            }
            val id=CallPrefs.download(context)
            loading=withContext(Dispatchers.IO){CallPrefs.downloadName(context).let{n->val o=ModelCatalog.of(n);download(context,id,o?.url.orEmpty(),target(n),o?.bytes?:0)}}
            val name=CallPrefs.downloadName(context)
            if(stall.of(id,loading))direct()
            if(loading?.status==DownloadManager.STATUS_SUCCESSFUL&&runtime!=null&&!runtime.callOwned()&&!runtime.snapshot().busy){
                val file=File(context.getExternalFilesDir(null),"models/$name")
                val present=models.any{it.name==name&&it.bytes==file.length()}
                if(file.exists()&&!present&&runtime.snapshot().error.isEmpty())runtime.importSelectedModel({file.inputStream()},file.length(),name)
                else{
                    if(present)notify("모델을 사용할 준비가 됐습니다. 위에서 어디에 쓸지 골라 주세요.")
                    forget(context,id,file)
                    CallPrefs.setDownload(context,-1,"")
                }
            }
            delay(500)
        }
    }
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri==null||runtime==null)return@rememberLauncherForActivityResult
        var name="";var size=-1L
        runCatching{context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE),null,null,null)?.use{
            if(it.moveToFirst()){name=it.getString(0).orEmpty();size=if(it.isNull(1))-1 else it.getLong(1)}
        }}
        if(!runtime.importSelectedModel({context.contentResolver.openInputStream(uri)},size,name.ifBlank{"내 모델"}))notify("지금은 불러올 수 없습니다. 잠시 후 다시 시도해 주세요.")
    }
    fun trial(hash:String,label:String){
        answer="";testing=label
        scope.launch{
            val start=SystemClock.elapsedRealtime()
            val system=CallTalk.manner+"전화를 대신 받은 상담원입니다.";val said="안녕하세요. 지금 통화할 수 있나요?"
            answer=label+": "+runCatching{if(hash.isEmpty())withContext(Dispatchers.IO){CallAi.complete(context,system,listOf("user" to said))} else Ai.local(context,hash,system,listOf("user" to said),8000,200,150)}
                .fold({it+"\n("+"%.1f".format((SystemClock.elapsedRealtime()-start)/1000.0)+"초)"},{when((it as? CallAiException)?.code){"KEY"->"AI 연결 키를 확인해 주세요.";"RATE"->"요청이 많습니다. 잠시 후 다시 시도해 주세요.";null->it.message?.takeIf{m->m.any{c->c in '가'..'힣'}}?:"답변을 만들지 못했습니다.";else->"연결하지 못했습니다. 인터넷을 확인해 주세요."}})
            testing=""
        }
    }
    Page("AI 모델",nav){
        DeskHeading("용도별 모델")
        AiUse.entries.forEach{use->
            Select(use.title,(if(use==AiUse.APPS)emptyList() else listOf(""))+models.map{it.sha256},chosen[use]?.takeIf{it.isNotEmpty()||use!=AiUse.APPS},{h->if(h.isEmpty())"GPT" else models.find{it.sha256==h}?.let{"폰 안 · "+ModelCatalog.title(it.name)}?:"폰 안의 모델"}){h->
                when{
                    h==chosen[use]->Unit
                    Ai.choose(context,use,h)->{chosen=chosen+(use to h);if(use==AiUse.CALL)CallAccessibilityService.sync()}
                    else->notify("전화 응대를 잠시 끄고 바꿔 주세요.")
                }
            }
            Hint(use.detail)
            if(use==AiUse.APPS&&models.isEmpty())Hint("아래에서 Gemma 4 E2B를 받으면 자동으로 선택됩니다.")
            val offer=chosen[use]?.takeIf{it.isNotEmpty()}?.let{h->models.find{it.sha256==h}}?.let{ModelCatalog.of(it.name)}
            if(use==AiUse.APPS&&offer?.apps==false)Hint("앱 조작에는 Gemma 4를 권합니다. 이 모델은 자주 실패할 수 있습니다.")
        }
        DeskInfo("GPT는 바로 쓸 수 있고 내용이 OpenAI로 전송됩니다. 폰 안의 모델은 내용이 밖으로 나가지 않지만 더 느립니다. 액션 채팅에서 사진이 있는 질문과 크루 만들기는 폰 안의 모델을 골라도 GPT가 답합니다.")
        if(models.isEmpty()&&runtime!=null)Hint("폰 안의 모델을 쓰려면 아래 보관함에서 먼저 받아 주세요.")
        if(chosen.values.filter{it.isNotEmpty()}.distinct().size>1)Hint("용도마다 다른 폰 안 모델을 고르면 바뀔 때마다 불러오는 시간이 걸립니다. 전화 응대를 켜 둔 동안에는 전화용 모델만 켜집니다.")
        RowItem("음성","말을 글로 "+VoicePrefs.stt(context).title+" · 글을 말로 "+VoicePrefs.tts(context).title,SsaiIcons.Voice){nav.go("voice")}

        DeskHeading("모델 보관함")
        if(runtime==null)DeskZero("이 휴대폰에서는 폰 안의 모델을 쓸 수 없습니다.","Android 12 이상의 64비트 기기가 필요합니다.")
        else{
            if(held){
                DeskInfo("전화 응대에 모델을 사용하고 있습니다. 모델을 더하거나 지우려면 응대를 잠시 꺼 주세요.")
                if(live)Secondary("전화 응대 끄기"){CallCenter.setLive(context,false);live=false}
            }
            if(models.isEmpty())DeskZero("받아 둔 모델이 없습니다.")
            else DeskCard{models.forEach{m->
                val uses=AiUse.entries.filter{chosen[it]==m.sha256}.joinToString(", "){it.title}
                DeskRow(ModelCatalog.title(m.name)+" · "+gb(m.bytes),if(uses.isEmpty())"쓰는 곳 없음" else uses+"에 사용",null,false)
                Row(horizontalArrangement=Arrangement.spacedBy(18.dp)){
                    DeskLink(if(testing==ModelCatalog.title(m.name))"답변 만드는 중" else "시험 답변"){if(testing.isEmpty())trial(m.sha256,ModelCatalog.title(m.name))}
                    DeskLink("삭제"){if(held||busy)notify("지금은 삭제할 수 없습니다.") else remove=m.sha256}
                }
            }}
            snapshot?.let{s->
                val doing=when(s.operation){"IMPORT"->"모델을 저장하고 확인하고 있습니다.";"LOAD"->"모델을 불러오고 있습니다.";"DELETE"->"삭제하고 있습니다.";else->""}
                if(s.busy&&doing.isNotEmpty())DeskInfo(doing)
                else if(s.error.isNotEmpty()&&testing.isEmpty()&&answer.isBlank())DeskInfo(modelError(s.error))
            }
        }
        if(testing.isNotEmpty())DeskInfo(testing+"의 답변을 만들고 있습니다. 처음에는 모델을 불러오느라 오래 걸릴 수 있습니다.")
        if(answer.isNotBlank())NoteBox(answer)
        if(runtime!=null){
            DeskHeading("모델 추가")
            val d=loading
            if(d!=null&&d.status!=DownloadManager.STATUS_SUCCESSFUL){
                NoteBox(ModelCatalog.title(CallPrefs.downloadName(context))+" · "+when(d.status){
                    DownloadManager.STATUS_PAUSED->"연결을 기다리는 중 · 연결되면 이어받습니다."
                    DownloadManager.STATUS_FAILED->"받지 못했습니다. 로그인이 필요한 모델이면 받는 곳을 열어 직접 받아 주세요."
                    else->if(d.total>0)gb(d.done)+" / "+gb(d.total) else "시작하는 중"
                })
                if(d.total>0)LinearProgressIndicator(progress={(d.done.toFloat()/d.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Blue)
                if(d.status==DownloadManager.STATUS_FAILED)ModelCatalog.of(CallPrefs.downloadName(context))?.let{o->Secondary("받는 곳 열기"){runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(o.page)))}}}
                if(d.status!=DownloadManager.STATUS_RUNNING&&CallPrefs.download(context)>=0)Secondary("앱에서 직접 받기"){direct()}
                if(CallPrefs.download(context)==Direct.ID)Hint("앱이 직접 받고 있습니다. 다 받을 때까지 이 화면을 켜 두세요. 끊겨도 받은 곳부터 이어받습니다.")
                Secondary(if(d.status==DownloadManager.STATUS_FAILED)"닫기" else "받기 취소"){
                    forget(context,CallPrefs.download(context),target(CallPrefs.downloadName(context)))
                    CallPrefs.setDownload(context,-1,"");loading=null
                }
            }else if(d==null){
                ModelCatalog.offers.filter{o->models.none{it.name==o.file}}.forEach{o->
                    DeskRow(o.title+" 받기",gb(o.bytes)+" · "+o.detail+ModelCatalog.warning(context,o).let{if(it.isEmpty())"" else "\n"+it}+(if(o.login)"\nHugging Face에 로그인하고 사용 조건에 동의해야 받을 수 있습니다. 받은 뒤 아래에서 파일을 불러오세요." else ""),{DeskBadge(icon=SsaiIcons.Add)}){
                        val folder=context.getExternalFilesDir(null)
                        if(o.login)runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(o.page)))}.onFailure{notify("인터넷 앱을 열 수 없습니다.")}
                        // The download is copied into private storage before it is deleted.
                        else if(folder==null||folder.usableSpace<o.bytes*2)notify("저장 공간이 "+gb(o.bytes*2)+" 이상 필요합니다.")
                        else{
                            File(folder,"models/"+o.file).delete()
                            val request=DownloadManager.Request(Uri.parse(o.url)).setTitle(o.title).setDescription("SSAI 모델")
                                .setAllowedOverMetered(true).setAllowedOverRoaming(false)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalFilesDir(context,null,"models/"+o.file)
                            runCatching{context.getSystemService(DownloadManager::class.java).enqueue(request)}
                                .onSuccess{CallPrefs.setDownload(context,it,o.file);notify("받기 시작합니다. 다 받으면 이 화면을 다시 열어 주세요.")}
                                .onFailure{notify("받기를 시작하지 못했습니다.")}
                        }
                    }
                }
                Hint("와이파이가 아니어도 받습니다. 모바일 데이터면 요금이 나올 수 있습니다. 다 받은 뒤 이 화면을 열면 저장과 확인을 마칩니다. 모델은 Hugging Face에서 받으며 모델마다 사용 조건이 다릅니다.")
            }
            Secondary("폰에 있는 모델 파일 불러오기",!busy&&!held){pick.launch(arrayOf("*/*"))}
            Hint("확장자가 .litertlm인 LiteRT-LM 모델을 사용할 수 있습니다.")
            Select("실행 방식",listOf(false,true),gpu,{if(it)"GPU · 빠르지만 일부 기기에서 안 될 수 있음" else "CPU · 대부분의 기기에서 동작"}){
                if(held)notify("전화 응대를 잠시 끄고 바꿔 주세요.") else{gpu=it;runtime.selectGpu(it);if(!busy)runtime.release()}
            }
        }
        DeskHeading("GPT 연결")
        Secondary(if(testing=="GPT")"답변 만드는 중" else "GPT 시험 답변",testing.isEmpty()){trial("","GPT")}
        RowItem("AI 연결 키",if(DeviceKey.load(context).isNotEmpty())"이 휴대폰에 저장한 키를 사용합니다." else if(CallAi.key(context).isNotBlank())"기본 키를 사용합니다. 내 키로 바꿀 수 있습니다." else "내 OpenAI 키를 입력해 주세요.",SsaiIcons.Chat){nav.go("key")}
    }
    remove?.let{hash->Confirm("모델 삭제","이 휴대폰에서 모델 파일을 지웁니다.",{remove=null}){
        val wasCall=models.any{it.active&&it.sha256==hash}
        if(runtime?.deleteModel(hash)==true){
            val lost=Ai.forget(context,hash,wasCall);chosen=choices()
            if(lost.isNotEmpty())notify(lost.joinToString(", ")+" 모델을 GPT로 바꿨습니다. 내용이 OpenAI로 전송됩니다.")
        }else notify("지금은 삭제할 수 없습니다.")
    }}
}

@Composable fun PhoneSetupScreen(nav:Navigation,notify:(String)->Unit) {
    val context=LocalContext.current
    var needs by remember{mutableStateOf(CallCenter.needs(context))}
    var live by remember{mutableStateOf(CallPrefs.live(context))}
    LaunchedEffect(Unit){while(true){needs=CallCenter.needs(context);delay(1000)}}
    val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){result->
        needs=CallCenter.needs(context)
        if(result.values.any{!it})notify("허용하지 않은 권한은 앱 정보 › 권한에서 바꿀 수 있습니다.")
    }
    fun appInfo()=runCatching{context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",context.packageName,null)))}
    Page("전화 연결",nav){
        DeskInfo("갤럭시의 텍스트 통화를 이용해 AI가 전화를 받고 겁니다. 아래를 한 번씩 확인해 주세요.")
        DeskCard{needs.forEach{n->
            DeskRow(n.title,n.detail,{DeskBadge(if(n.ok)"✓" else "!")}){
                when(n.key){
                    "phone"->runCatching{context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))}
                    "permission"->ask.launch(arrayOf(Manifest.permission.READ_PHONE_STATE,Manifest.permission.ANSWER_PHONE_CALLS,Manifest.permission.CALL_PHONE))
                    "access"->runCatching{context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
                    "model"->nav.go("models")
                    "number"->ask.launch(arrayOf(Manifest.permission.READ_CALL_LOG))
                    "notice"->if(Build.VERSION.SDK_INT>=33)ask.launch(arrayOf("android.permission.POST_NOTIFICATIONS"))
                }
            }
        }}
        val on=needs.none{it.required&&!it.ok}
        if(on)Primary(if(live)"실제 전화 응대 끄기" else "실제 전화 응대 켜기"){live=!live;CallCenter.setLive(context,live);notify(if(live)"이제 AI가 설정한 조건에 맞는 전화를 받습니다." else "전화 응대를 껐습니다.")}
        else Hint("선택이 아닌 항목이 모두 ✓가 되면 응대를 켤 수 있습니다. 대신 전화는 응대를 켜지 않아도 쓸 수 있습니다.")
        if(needs.any{it.key=="access"&&!it.ok}){
            DeskHeading("접근성에서 SSAI가 눌리지 않으면")
            DeskInfo("직접 설치한 앱은 안드로이드가 접근성을 막아 둡니다. 접근성에서 SSAI를 한 번 누른 뒤, 앱 정보 오른쪽 위 점 세 개에서 ‘제한된 설정 허용’을 선택하고 다시 켜 주세요.")
            Secondary("SSAI 앱 정보 열기"){appInfo()}
        }
        DeskHeading("알아 두세요")
        DeskInfo("접근성 권한은 삼성 통화 화면에서 텍스트 통화를 켜고 답을 입력하는 데만 씁니다.\n\n상대방에게는 AI가 응대한다고 먼저 말합니다. 응대 기록은 이 휴대폰에 저장됩니다.\n\n통화 중에 내가 이어받으려면 알림의 ‘내가 이어받기’를 누르세요.")
    }
}
