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
import com.aicallagent.app.local.LocalModelSession
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Models published for the same on-phone runtime. The files need no login. */
private data class ModelOffer(val title:String,val file:String,val bytes:Long,val detail:String) {
    val url get()="https://huggingface.co/litert-community/"+file.removeSuffix(".litertlm")+"-litert-lm/resolve/main/"+file
}
private val modelOffers=listOf(
    ModelOffer("Gemma 4 E2B","gemma-4-E2B-it.litertlm",2_588_147_712,"2.6GB · 빠른 답변에 알맞음"),
    ModelOffer("Gemma 4 E4B","gemma-4-E4B-it.litertlm",3_660_000_000,"3.7GB · 더 자연스럽지만 고급형 휴대폰 권장"))
private fun gb(bytes:Long)="%.1fGB".format(bytes/1e9)
private fun modelError(code:String)=when(code){
    ""->"";"CANCELLED"->"취소했습니다.";"STORAGE"->"저장 공간이 부족합니다.";"INVALID_MODEL","HASH_MISMATCH","MODEL_SIZE"->"사용할 수 없는 모델 파일입니다."
    "MEMORY"->"메모리가 부족합니다. 더 작은 모델을 사용해 주세요.";"TIMEOUT"->"시간이 너무 오래 걸려 중단했습니다.";"LOAD_FAILED"->"모델을 불러오지 못했습니다. CPU 방식이나 다른 모델로 바꿔 보세요."
    else->"모델을 처리하지 못했습니다. ($code)"
}
private data class Download(val status:Int=0,val done:Long=0,val total:Long=0)
private fun download(c:Context,id:Long):Download? {
    if(id<0)return null
    val manager=c.getSystemService(DownloadManager::class.java)
    return manager.query(DownloadManager.Query().setFilterById(id))?.use{
        if(!it.moveToFirst())return null
        Download(it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
            it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)))
    }
}

@Composable fun ModelScreen(nav:Navigation,notify:(String)->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var local by remember{mutableStateOf(CallPrefs.local(context))}
    val runtime=remember{if(CallPrefs.localSupported())runCatching{LocalModelRuntime.get(context)}.getOrNull() else null}
    var snapshot by remember{mutableStateOf(runtime?.snapshot())}
    var models by remember{mutableStateOf(runtime?.models().orEmpty())}
    var gpu by remember{mutableStateOf(runtime?.selectedGpu()==true)}
    var loading by remember{mutableStateOf<Download?>(null)}
    var testing by remember{mutableStateOf(false)}
    var answer by remember{mutableStateOf("")}
    var remove by remember{mutableStateOf<String?>(null)}
    var live by remember{mutableStateOf(CallPrefs.live(context))}
    // The phone holds the model while it waits for calls, so it cannot be swapped underneath it.
    val held=runtime?.callOwned()==true
    val busy=snapshot?.busy==true
    LaunchedEffect(runtime){
        while(true){
            if(runtime!=null){
                snapshot=runtime.snapshot()
                models=withContext(Dispatchers.IO){runtime.models()}
            }
            val id=CallPrefs.download(context)
            loading=withContext(Dispatchers.IO){download(context,id)}
            val name=CallPrefs.downloadName(context)
            if(loading?.status==DownloadManager.STATUS_SUCCESSFUL&&runtime!=null&&!runtime.callOwned()&&!runtime.snapshot().busy){
                val file=File(context.getExternalFilesDir(null),"models/$name")
                val present=models.any{it.name==name&&it.bytes==file.length()}
                if(file.exists()&&!present&&runtime.snapshot().error.isEmpty())runtime.importSelectedModel({file.inputStream()},file.length(),name)
                else{
                    if(present)notify("모델을 사용할 준비가 됐습니다.")
                    file.delete()
                    context.getSystemService(DownloadManager::class.java).remove(id)
                    CallPrefs.setDownload(context,-1,"")
                }
            }
            if(testing&&runtime!=null&&CallPrefs.local(context)){
                val s=runtime.snapshot()
                if(!s.busy)when{
                    s.error.isNotEmpty()->{answer=modelError(s.error);testing=false}
                    s.session.state==LocalModelSession.State.READY&&s.session.answer.isNotEmpty()->{answer=s.session.answer+"\n("+"%.1f".format(s.session.elapsedMs/1000.0)+"초)";testing=false}
                    s.session.state==LocalModelSession.State.READY->runtime.generate()
                    else->runtime.load(gpu)
                }
            }
            delay(500)
        }
    }
    DisposableEffect(runtime){onDispose{if(runtime!=null&&!runtime.callOwned()&&!runtime.snapshot().busy)runtime.release()}}
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri==null||runtime==null)return@rememberLauncherForActivityResult
        var name="";var size=-1L
        runCatching{context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE),null,null,null)?.use{
            if(it.moveToFirst()){name=it.getString(0).orEmpty();size=if(it.isNull(1))-1 else it.getLong(1)}
        }}
        if(!runtime.importSelectedModel({context.contentResolver.openInputStream(uri)},size,name.ifBlank{"내 모델"}))notify("지금은 불러올 수 없습니다. 잠시 후 다시 시도해 주세요.")
    }
    Page("AI 모델",nav){
        DeskHeading("통화 모델")
        DeskInfo("대신 받는 전화와 대신 거는 전화에서 상대방과 대화하는 모델입니다. 액션 채팅은 GPT를 사용합니다.")
        fun choose(on:Boolean){
            if(on==local)return
            CallPrefs.setLocal(context,on);local=on;answer="";testing=false
            CallAccessibilityService.sync()
        }
        DeskCard{
            ChoiceRow("GPT",if(!local)Lucide.Check else null,!local){choose(false)}
            DeskInfo("바로 쓸 수 있습니다. 인터넷이 필요하고 통화 내용이 OpenAI로 전송됩니다.",Modifier.padding(vertical=10.dp))
            ChoiceRow("폰 안의 모델",if(local)Lucide.Check else null,local){
                if(runtime==null)notify("Android 12 이상에서 사용할 수 있습니다.")
                else if(models.none{it.active})notify("먼저 아래에서 모델을 받아 주세요.")
                else choose(true)
            }
            DeskInfo("통화 내용이 밖으로 나가지 않습니다. 속도와 품질은 휴대폰 성능에 따라 다릅니다.",Modifier.padding(vertical=10.dp))
        }
        if(testing)DeskInfo("답변을 만들고 있습니다. 처음에는 모델을 불러오느라 오래 걸릴 수 있습니다.")
        else Secondary("시험 답변 받아 보기",!busy&&!(local&&held)){
            answer=""
            testing=true
            if(!CallPrefs.local(context))scope.launch{
                val start=SystemClock.elapsedRealtime()
                answer=withContext(Dispatchers.IO){runCatching{CallAi.complete(context,CallTalk.manner+"전화를 대신 받은 상담원입니다.",listOf("user" to "안녕하세요. 지금 통화할 수 있나요?"))}}
                    .fold({it+"\n("+"%.1f".format((SystemClock.elapsedRealtime()-start)/1000.0)+"초)"},{when((it as? CallAiException)?.code){"KEY"->"AI 연결 키를 확인해 주세요.";"RATE"->"요청이 많습니다. 잠시 후 다시 시도해 주세요.";else->"연결하지 못했습니다. 인터넷을 확인해 주세요."}})
                testing=false
            }else if(runtime?.snapshot()?.session?.state==LocalModelSession.State.READY)runtime.generate()
        }
        if(answer.isNotBlank())NoteBox(answer)

        DeskHeading("내 폰의 모델")
        if(runtime==null)DeskZero("이 휴대폰에서는 폰 안의 모델을 쓸 수 없습니다.","Android 12 이상의 64비트 기기가 필요합니다.")
        else{
            if(held){
                DeskInfo("전화 응대에 모델을 사용하고 있습니다. 바꾸려면 응대를 잠시 꺼 주세요.")
                if(live)Secondary("전화 응대 끄기"){CallCenter.setLive(context,false);live=false}
            }
            if(models.isEmpty())DeskZero("받아 둔 모델이 없습니다.")
            else DeskCard{models.forEach{m->
                ChoiceRow(m.name.removeSuffix(".litertlm")+" · "+gb(m.bytes),if(m.active)Lucide.Check else null,m.active){
                    if(!m.active&&!runtime.selectModel(m.sha256))notify("지금은 바꿀 수 없습니다.")
                }
                Row{DeskLink("삭제"){if(held||busy)notify("지금은 삭제할 수 없습니다.") else remove=m.sha256}}
            }}
            snapshot?.let{s->
                val doing=when(s.operation){"IMPORT"->"모델을 저장하고 확인하고 있습니다.";"LOAD"->"모델을 불러오고 있습니다.";"DELETE"->"삭제하고 있습니다.";else->""}
                if(s.busy&&doing.isNotEmpty())DeskInfo(doing)
                else if(s.error.isNotEmpty()&&!testing&&answer.isBlank())DeskInfo(modelError(s.error))
            }
            DeskHeading("모델 추가")
            val d=loading
            if(d!=null&&d.status!=DownloadManager.STATUS_SUCCESSFUL){
                NoteBox(CallPrefs.downloadName(context).removeSuffix(".litertlm")+" · "+when(d.status){
                    DownloadManager.STATUS_PAUSED->"대기 중 · 와이파이에 연결되면 이어받습니다."
                    DownloadManager.STATUS_FAILED->"받지 못했습니다."
                    else->if(d.total>0)gb(d.done)+" / "+gb(d.total) else "시작하는 중"
                })
                if(d.total>0)LinearProgressIndicator(progress={(d.done.toFloat()/d.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Blue)
                Secondary(if(d.status==DownloadManager.STATUS_FAILED)"닫기" else "받기 취소"){
                    context.getSystemService(DownloadManager::class.java).remove(CallPrefs.download(context))
                    CallPrefs.setDownload(context,-1,"");loading=null
                }
            }else if(d==null){
                modelOffers.filter{o->models.none{it.name==o.file}}.forEach{o->
                    DeskRow(o.title+" 받기",o.detail,{DeskBadge(icon=SsaiIcons.Add)}){
                        val folder=context.getExternalFilesDir(null)
                        // The download is copied into private storage before it is deleted.
                        if(folder==null||folder.usableSpace<o.bytes*2)notify("저장 공간이 "+gb(o.bytes*2)+" 이상 필요합니다.")
                        else{
                            File(folder,"models/"+o.file).delete()
                            val request=DownloadManager.Request(Uri.parse(o.url)).setTitle(o.title).setDescription("SSAI 통화 모델")
                                .setAllowedOverMetered(false).setAllowedOverRoaming(false)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalFilesDir(context,null,"models/"+o.file)
                            runCatching{context.getSystemService(DownloadManager::class.java).enqueue(request)}
                                .onSuccess{CallPrefs.setDownload(context,it,o.file);notify("와이파이에서 받기 시작합니다. 다 받으면 이 화면을 다시 열어 주세요.")}
                                .onFailure{notify("받기를 시작하지 못했습니다.")}
                        }
                    }
                }
                Hint("와이파이에서만 받습니다. 다 받은 뒤 이 화면을 열면 저장과 확인을 마칩니다. Gemma 4는 Google이 Apache 2.0으로 공개한 모델이며 Hugging Face의 litert-community에서 받습니다.")
            }
            Secondary("폰에 있는 모델 파일 불러오기",!busy&&!held){pick.launch(arrayOf("*/*"))}
            Hint("확장자가 .litertlm인 LiteRT-LM 모델을 사용할 수 있습니다.")
            Select("실행 방식",listOf(false,true),gpu,{if(it)"GPU · 빠르지만 일부 기기에서 안 될 수 있음" else "CPU · 대부분의 기기에서 동작"}){
                if(held)notify("전화 응대를 잠시 끄고 바꿔 주세요.") else{gpu=it;runtime.selectGpu(it);if(!busy)runtime.release()}
            }
        }
        DeskHeading("GPT 연결")
        RowItem("AI 연결 키",if(DeviceKey.load(context).isNotEmpty())"이 휴대폰에 저장한 키를 사용합니다." else if(CallAi.key(context).isNotBlank())"기본 키를 사용합니다. 내 키로 바꿀 수 있습니다." else "내 OpenAI 키를 입력해 주세요.",SsaiIcons.Chat){nav.go("key")}
    }
    remove?.let{hash->Confirm("모델 삭제","이 휴대폰에서 모델 파일을 지웁니다.",{remove=null}){
        if(runtime?.deleteModel(hash)==true){if(models.any{it.active&&it.sha256==hash}&&local){CallPrefs.setLocal(context,false);local=false;notify("통화 모델을 GPT로 바꿨습니다. 통화 내용이 OpenAI로 전송됩니다.")}}
        else notify("지금은 삭제할 수 없습니다.")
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
