package com.hitel.ssai

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.hitel.speakeronly.RecordingStt
import app.hitel.speakeronly.RecordingSttService
import com.aicallagent.app.CallAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Turns the owner's own calls into text from Samsung's recording file. The recogniser runs in its own process. */
object OwnCalls {
    data class Session(val who:String,val began:Long,val live:Boolean,val status:String="준비 중",val caption:String="",val text:String="",val button:String="",val file:String="",val ending:Boolean=false)
    var session by mutableStateOf<Session?>(null);private set
    /** What the last file test or call ended with. */
    var result by mutableStateOf("");private set
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-call",Context.MODE_PRIVATE)
    fun enabled(c:Context)=prefs(c).getBoolean("recording",false)
    fun setEnabled(c:Context,on:Boolean)=prefs(c).edit().putBoolean("recording",on).apply()
    fun folder(c:Context)=prefs(c).getString("recordingFolder","").orEmpty()
    fun setFolder(c:Context,uri:String)=prefs(c).edit().putString("recordingFolder",uri).apply()
    fun ready(c:Context)=RecordingStt.engineBundled(c)&&RecordingStt.modelReady(c)&&folder(c).isNotBlank()

    private var link:Link?=null
    private class Link(val app:Context,val uri:String,val live:Boolean,val cloud:String?,val heard:(Session)->Unit,val done:(Session)->Unit):ServiceConnection {
        var remote:Messenger?=null;var finishing=false
        val reply=Messenger(Handler(Looper.getMainLooper()){m->
            val s=session
            if(link===this&&s!=null){
                val v=m.data.getString("text","")
                when(m.what){
                    RecordingSttService.STATUS->session=s.copy(status=v)
                    RecordingSttService.CAPTION->session=s.copy(caption=v)
                    RecordingSttService.TEXT->session=s.copy(text=v)
                    RecordingSttService.FILE->{session=s.copy(file=v);if(live)CallAccessibilityService.recordingFound()}
                    RecordingSttService.DONE->close(this,v)
                }
                if(link===this)session?.let(heard)
            }
            true
        })
        fun send(what:Int,data:Bundle?=null):Boolean=runCatching{remote!!.send(Message.obtain(null,what).also{if(data!=null)it.data=data;it.replyTo=reply})}.isSuccess
        override fun onServiceConnected(n:ComponentName,b:IBinder){
            if(link!==this)return
            remote=Messenger(b)
            if(finishing)return close(this,"통화가 바로 끝나 인식하지 않았습니다.")
            if(!send(RecordingSttService.START,Bundle().apply{putString("uri",uri);putBoolean("folder",live);if(cloud!=null)putString("cloud",cloud)}))close(this,"녹음 STT에 연결하지 못했습니다.")
        }
        override fun onServiceDisconnected(n:ComponentName)=close(this,"녹음 STT가 중단되었습니다.")
        override fun onBindingDied(n:ComponentName)=close(this,"녹음 STT가 중단되었습니다.")
        override fun onNullBinding(n:ComponentName)=close(this,"녹음 STT를 시작하지 못했습니다.")
    }
    private fun close(l:Link,message:String){
        if(link!==l)return
        val s=session
        link=null;session=null
        runCatching{l.app.unbindService(l)}
        if(s!=null){result=message;l.done(s.copy(status=message,caption=""))}
    }
    /** Returns false when another recording is still being finished. */
    fun start(context:Context,uri:String,live:Boolean,who:String,done:(Session)->Unit)=start(context,uri,live,who,null,{},done)
    /** [cloud] is a hint for recognition in any language over the internet; null uses the Korean engine on the phone. */
    fun start(context:Context,uri:String,live:Boolean,who:String,cloud:String?,heard:(Session)->Unit,done:(Session)->Unit):Boolean {
        if(link!=null)return false
        val app=context.applicationContext
        val l=Link(app,uri,live,cloud,heard,done)
        link=l;session=Session(who,System.currentTimeMillis(),live);result=""
        val bound=runCatching{app.bindService(Intent(app,RecordingSttService::class.java),l,Context.BIND_AUTO_CREATE)}.getOrDefault(false)
        if(!bound)close(l,"녹음 STT를 시작하지 못했습니다.")
        return bound
    }
    /** The call is over: recognise what is left in the file, then save. */
    fun finish(){
        val l=link?:return
        l.finishing=true
        session=session?.copy(ending=true,status="남은 녹음을 글로 바꾸는 중")
        if(l.remote!=null&&!l.send(RecordingSttService.FINISH))close(l,"녹음 STT가 중단되었습니다.")
    }
    /** Leaves the recording without saving anything: something else reads it from here on. */
    fun drop(){val l=link?:return;link=null;session=null;runCatching{l.app.unbindService(l)}}
    fun abort(message:String){link?.let{close(it,message)}}
    fun button(code:String){
        val text=when(code){"TAPPED"->"녹음 버튼을 눌렀습니다.";"RECORDING"->"녹음 중";"NOT_FOUND"->"녹음 버튼을 찾지 못했습니다. 통화 화면에서 직접 눌러 주세요.";"UNCONFIRMED"->"녹음 버튼을 눌렀지만 녹음 중 표시를 확인하지 못했습니다.";else->code}
        session=session?.copy(button=text)
    }
    internal fun preview(s:Session?){session=s}
}

@Composable fun RecordingScreen(nav:Navigation,notify:(String)->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var on by remember{mutableStateOf(OwnCalls.enabled(context))}
    var folder by remember{mutableStateOf(OwnCalls.folder(context))}
    val engine=remember{RecordingStt.engineBundled(context)}
    var model by remember{mutableStateOf(RecordingStt.modelReady(context))}
    var importing by remember{mutableStateOf(false)}
    var tested by remember{mutableStateOf("")}
    val s=OwnCalls.session
    val pickFolder=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()){uri->
        if(uri!=null)runCatching{context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            .onSuccess{OwnCalls.setFolder(context,uri.toString());folder=uri.toString()}.onFailure{notify("폴더 권한을 저장하지 못했습니다.")}
    }
    val pickModel=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            importing=true
            scope.launch{
                val outcome=withContext(Dispatchers.IO){runCatching{RecordingStt.importModel(context,uri)}}
                importing=false;model=RecordingStt.modelReady(context)
                notify(outcome.fold({"모델을 저장했습니다."},{"모델을 가져오지 못했습니다. "+it.message.orEmpty().take(120)}))
            }
        }
    }
    val pickFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            tested=""
            val name=runCatching{context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}}.getOrNull()?:"녹음 파일"
            if(!OwnCalls.start(context,uri.toString(),false,name){r->tested=r.text.ifBlank{"인식된 말이 없습니다.\n"+r.status}})notify("지금은 시작할 수 없습니다. 잠시 후 다시 시도해 주세요.")
        }
    }
    Page("통화와 녹음",nav){
        DeskHeading("내 통화 글로 남기기")
        DeskInfo("내가 직접 하는 통화가 연결되면 삼성 전화의 녹음 버튼을 자동으로 누르고, 녹음 파일을 바로 읽어 글로 바꿉니다. AI가 받거나 거는 전화는 텍스트 통화가 이미 글로 바꿔 주므로 여기서 다루지 않습니다.")
        DeskCard{
            DeskRow("음성 인식 엔진",if(engine)"IXIO 엔진이 들어 있습니다." else "이 APK에는 엔진이 없습니다.",{DeskBadge(if(engine)"✓" else "!")},chevron=false)
            DeskRow("음성 인식 모델",if(importing)"가져오는 중입니다. 잠시 기다려 주세요." else if(model)"준비되었습니다. 누르면 다시 가져옵니다." else "IXIO STT 모델 ZIP을 선택해 주세요.",{DeskBadge(if(model)"✓" else "!")}){if(!importing&&s==null)pickModel.launch(arrayOf("application/zip","application/octet-stream","application/x-zip-compressed"))}
            DeskRow("통화 녹음 폴더",if(folder.isBlank())"내장 저장공간의 Recordings › Call 폴더를 선택해 주세요." else Uri.decode(folder).substringAfterLast(':').ifBlank{"선택됨"},{DeskBadge(if(folder.isNotBlank())"✓" else "!")}){if(s==null)pickFolder.launch(null)}
            val access=CallAccessibilityService.isServiceConnected()
            DeskRow("접근성에서 SSAI 켜기",if(access)"녹음 버튼을 누를 수 있습니다." else "권한 점검에서 켜 주세요.",{DeskBadge(if(access)"✓" else "!")}){nav.go("permissions")}
        }
        val ready=engine&&model&&folder.isNotBlank()
        if(ready||on)Primary(if(on)"내 통화 글로 남기기 끄기" else "내 통화 글로 남기기 켜기"){on=!on;OwnCalls.setEnabled(context,on)}
        else Hint("엔진, 모델, 폴더가 모두 준비되면 켤 수 있습니다.")
        DeskHeading("녹음 파일로 시험")
        DeskInfo("전화를 걸지 않고, 이미 있는 삼성 통화 녹음 파일로 글 변환이 되는지 확인합니다.")
        if(s==null)Secondary("녹음 파일 골라 시험하기",engine&&model&&!importing){pickFile.launch(arrayOf("audio/*"))}
        else{
            NoteBox(s.who+"\n"+s.status+(if(s.text.isNotBlank())"\n\n"+s.text else "")+(if(s.caption.isNotBlank())"\n"+s.caption else ""))
            if(!s.live)Secondary("시험 중지"){OwnCalls.abort("시험을 중지했습니다.")}
        }
        if(tested.isNotBlank())NoteBox(tested)
        else if(s==null&&OwnCalls.result.isNotBlank())Hint("마지막 결과: "+OwnCalls.result)
        DeskHeading("알아 두세요")
        DeskInfo("삼성 전화의 녹음 안내가 처음 뜨면 직접 확인해 주세요. SSAI가 대신 동의하지 않습니다.\n\n녹음 버튼은 통화 화면이 보일 때 누를 수 있습니다. 변환한 글은 이 휴대폰의 응대 기록에만 저장되고 OpenAI로 보내지 않습니다.")
    }
}

/** What the owner's running call says so far. */
@Composable internal fun OwnCallCard(s:OwnCalls.Session){
    DeskCard{Column(Modifier.padding(vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        Chips{Chip(if(s.ending)"정리 중" else "내 통화 자막");if(s.button.isNotBlank())Chip(s.button.take(24),if(s.button=="녹음 중")Tone.BLUE else Tone.GRAY)}
        Label(s.who,17f,750)
        if(s.text.isNotBlank())Label(s.text.takeLast(600),14f,400,line=1.6f)
        if(s.caption.isNotBlank())Label(s.caption,15f,600,Blue,line=1.6f)
        if(s.text.isBlank()&&s.caption.isBlank())DeskInfo(s.status)
    }}
}
