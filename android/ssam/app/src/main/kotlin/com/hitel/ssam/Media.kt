package com.hitel.ssam

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.*
import android.speech.tts.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File
import java.util.Locale

private fun compressPhoto(ctx:Context,uri:Uri,dest:File){
    val resolver=ctx.contentResolver
    val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    resolver.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,options)}
    require(options.outWidth>0&&options.outHeight>0)
    while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize.coerceAtLeast(1)>2200)options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
    options.inJustDecodeBounds=false
    val image=resolver.openInputStream(uri)!!.use{BitmapFactory.decodeStream(it,null,options)} ?: error("photo")
    try{dest.outputStream().use{check(image.compress(Bitmap.CompressFormat.JPEG,87,it))}}finally{image.recycle()}
}
@Composable fun Thumbnails(vm:TutorModel,files:List<String>,remove:Boolean){
    var preview by remember{mutableStateOf("")}
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        for(f in files)key(f){
            val path=File(vm.folder,f).path
            val b=remember{BitmapFactory.decodeFile(path,BitmapFactory.Options().apply{inSampleSize=4})?.asImageBitmap()}
            Box{
                b?.let{Image(it,"첨부 사진",Modifier.size(66.dp).clip(round).clickable{preview=path},contentScale=ContentScale.Crop)}
                if(remove)Icon(Icons.Outlined.Close,"사진 삭제",Modifier.align(Alignment.TopEnd).size(25.dp).background(Color.White,CircleShape).clickable{vm.change(vm.session.copy(photos=files-f))})
            }
        }
    }
    if(preview.isNotEmpty())AlertDialog(onDismissRequest={preview=""},text={
        remember(preview){BitmapFactory.decodeFile(preview)?.asImageBitmap()}?.let{Image(it,"사진 미리보기",Modifier.fillMaxWidth())}
    },confirmButton={TextButton({preview=""}){Text("확인")}})
}

class Voice(val ctx:Context,val vm:TutorModel):RecognitionListener {
    var listening by mutableStateOf(false)
    var speaking by mutableStateOf(false)
    var rms by mutableFloatStateOf(0f)
    private var tts:TextToSpeech?=null
    private var better:Job?=null
    private val scope=MainScope()
    fun hush(){better?.cancel();tts?.stop();speaking=false}
    var ready=false
    var engine:SpeechRecognizer?=null
    private val owner=vm.session.id
    private var active=true
    private val main=android.os.Handler(android.os.Looper.getMainLooper())
    fun initialize(){
        SuperVoice.check(ctx)
        tts=TextToSpeech(ctx){status->
            if(active&&status==TextToSpeech.SUCCESS){
                ready=(tts?.setLanguage(Locale.KOREAN)?:-1)>=0
                tts?.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
                    override fun onStart(id:String?){}
                    override fun onDone(id:String?){main.post{speaking=false}}
                    override fun onError(id:String?){main.post{speaking=false}}
                })
            }
        }
    }
    fun read(text:String){
        if(speaking){hush();return}
        if(SuperVoice.ready){
            val said=spoken(text)
            if(said.isNotBlank()){speaking=true;better=scope.launch{try{SuperVoice.play(ctx,said.take(3900),"쌤",vm.reader.rate)}catch(e:CancellationException){throw e}catch(e:Exception){vm.notice="목소리를 재생하지 못했어요."};speaking=false}}
            return
        }
        if(!ready){vm.notice="기기에서 한국어 음성을 준비할 수 없어요.";return}
        val words=Regex("\"(?:[^\"\\\\]|\\\\.)*\"").findAll(text).mapNotNull{runCatching{json.fromJson(it.value,String::class.java)}.getOrNull()}.filter{it.any{ch->ch in '가'..'힣'}}.joinToString(". ")
        if(words.isNotBlank())speaking=tts?.speak(words.take(3900),TextToSpeech.QUEUE_FLUSH,null,uid())==TextToSpeech.SUCCESS
    }
    fun start(){
        hush()
        if(!SpeechRecognizer.isRecognitionAvailable(ctx)){vm.notice="이 기기에서 음성 인식을 사용할 수 없어요.";return}
        engine?.destroy()
        engine=SpeechRecognizer.createSpeechRecognizer(ctx).also{it.setRecognitionListener(this)}
        listening=true
        engine?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR").putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
    }
    fun cancel(){listening=false;engine?.cancel()}
    fun release(){active=false;cancel();engine?.destroy();hush();scope.cancel();tts?.shutdown()}
    override fun onResults(b:Bundle?){
        if(active&&listening&&vm.session.id==owner)b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let{vm.edit((vm.session.draft+" "+it).trim())}
        listening=false
    }
    override fun onError(e:Int){if(listening&&active)vm.notice="음성을 인식하지 못했어요.";listening=false}
    override fun onRmsChanged(value:Float){rms=value}
    override fun onPartialResults(b:Bundle?){}
    override fun onReadyForSpeech(b:Bundle?){}
    override fun onBeginningOfSpeech(){}
    override fun onEndOfSpeech(){}
    override fun onBufferReceived(data:ByteArray?){}
    override fun onEvent(e:Int,b:Bundle?){}
}

@Composable fun MediaActions(vm:TutorModel,voice:Voice,panel:String,show:(String)->Unit,loading:(Boolean)->Unit){
    val ctx=LocalContext.current
    val s=vm.session
    val scope=rememberCoroutineScope()
    fun add(uris:List<Uri>){
        scope.launch{
            loading(true)
            try{
                for(uri in uris.take(3-s.photos.size)){
                    val name=uid()+".jpg"
                    withContext(Dispatchers.IO){compressPhoto(ctx,uri,File(vm.folder,name))}
                    vm.addPhoto(s.id,name)
                }
            }catch(e:Exception){vm.notice="사진을 불러오지 못했어요."}finally{loading(false)}
        }
    }
    val gallery=rememberLauncherForActivityResult(GetMultipleContents()){add(it)}
    val uri=remember{FileProvider.getUriForFile(ctx,ctx.packageName+".camera",File(ctx.cacheDir,"camera").apply{mkdirs()}.resolve(s.id+".jpg"))}
    val camera=rememberLauncherForActivityResult(TakePicture()){if(it)add(listOf(uri))}
    val record=rememberLauncherForActivityResult(RequestPermission()){if(it)voice.start()else vm.notice="마이크 권한이 필요해요."}
    if(panel=="음성")LaunchedEffect(panel){
        show("")
        if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)voice.start() else record.launch(Manifest.permission.RECORD_AUDIO)
    }
    if(panel=="첨부")AlertDialog(onDismissRequest={show("")},title={Heading("학습 자료 추가")},text={
        Column{
            Small("사진을 최대 3장까지 첨부하고 보내기 전에 확인하세요.")
            TextButton({show("");gallery.launch("image/*")},enabled=s.photos.size<3){Text("앨범에서 선택")}
            TextButton({show("");runCatching{camera.launch(uri)}.onFailure{vm.notice="카메라를 열 수 없어요."}},enabled=s.photos.size<3){Text("사진 촬영")}
            TextButton({show("책")}){Text("내 책 펴기")}
            TextButton({show("자료")}){Text("연습 문항 고르기")}
        }
    },confirmButton={TextButton({show("")}){Text("닫기")}})
}
