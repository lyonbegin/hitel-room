package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.speech.*
import android.speech.tts.*
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File
import java.util.Locale

internal fun photoFile(ctx:Context,id:String):File {
    require(Regex("[a-f0-9-]{36}\\.jpg").matches(id))
    return File(ctx.filesDir,"ssai-photos/$id")
}
internal fun storePhoto(ctx:Context,uri:Uri):String {
    val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    ctx.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opts)}
    var sample=1
    while(maxOf(opts.outWidth,opts.outHeight)/sample>1800)sample*=2
    val bitmap=ctx.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}?:error("photo")
    val id=uid()+".jpg"
    val file=photoFile(ctx,id)
    file.parentFile?.mkdirs()
    file.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,85,it))}
    bitmap.recycle()
    return id
}
internal fun photoData(ctx:Context,id:String)="data:image/jpeg;base64,"+Base64.encodeToString(photoFile(ctx,id).readBytes(),Base64.NO_WRAP)
@Composable internal fun PhotoThumb(id:String){
    val ctx=LocalContext.current
    val bitmap=remember(id){runCatching{BitmapFactory.decodeFile(photoFile(ctx,id).path,BitmapFactory.Options().apply{inSampleSize=4})?.asImageBitmap()}.getOrNull()}
    if(bitmap!=null)Image(bitmap,"첨부 사진",Modifier.size(68.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Crop)
}

internal val effortOptions=listOf("none" to "바로 답변","low" to "빠르게","medium" to "차근차근","high" to "자세히","xhigh" to "깊이 있게","max" to "최대한 자세히")
internal class ComposerState(val ctx:Context,c:Chat){
    private val prefs=ctx.getSharedPreferences("ssai-action",Context.MODE_PRIVATE)
    var effort by mutableStateOf(prefs.getString("effort","low")?:"low")
    fun applyEffort(index:Int){effort=effortOptions[index].first;prefs.edit().putString("effort",effort).apply()}
    var text by mutableStateOf(c.draft.orEmpty())
    var photos by mutableStateOf(c.draftPhotos.orEmpty())
    var preparing by mutableStateOf(false)
    var panel by mutableStateOf("")
    var fault by mutableStateOf("")
    var typing by mutableStateOf(false)
    var focus by mutableStateOf(false)
    var voice by mutableStateOf("")
    var level by mutableFloatStateOf(0f)
    var tts:TextToSpeech?=null
    var rec:SpeechRecognizer?=null
    var previous=""
    var autoVoice=c.voiceStart
    var sendRecognized by mutableStateOf(false)
    private var session=0
    fun silence(){
        session++
        autoVoice=false
        tts?.stop();rec?.destroy();rec=null
        voice="";level=0f
    }
    fun listen(){
        val submitOnce=autoVoice
        silence();fault=""
        if(!SpeechRecognizer.isRecognitionAvailable(ctx)){fault="이 기기에서 음성 인식을 사용할 수 없어요.";return}
        previous=text
        val id=session
        runCatching{
            val sr=SpeechRecognizer.createSpeechRecognizer(ctx)
            rec=sr
            sr.setRecognitionListener(object:RecognitionListener{
                private fun apply(data:Bundle?){
                    if(id!=session)return
                    data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let{text=(previous+" "+it).trim()}
                }
                override fun onPartialResults(partialResults:Bundle?)=apply(partialResults)
                override fun onResults(results:Bundle?){if(id==session){apply(results);voice="";if(submitOnce&&text.isNotBlank())sendRecognized=true}}
                override fun onRmsChanged(rmsdB:Float){if(id==session)level=(rmsdB+2)/12f}
                override fun onError(error:Int){if(id==session){voice="";fault="음성을 인식하지 못했어요. 다시 말씀해 주세요."}}
                override fun onBeginningOfSpeech(){}
                override fun onEndOfSpeech(){}
                override fun onReadyForSpeech(params:Bundle?){}
                override fun onBufferReceived(buffer:ByteArray?){}
                override fun onEvent(eventType:Int,params:Bundle?){}
            })
            voice="mic"
            sr.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ko-KR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
            })
        }.onFailure{silence();fault="음성 인식을 시작할 수 없어요."}
    }
    fun read(answer:String) {
        if(voice=="read"){silence();return}
        silence();fault=""
        val id=session
        val engine=tts?:return
        val handler=Handler(Looper.getMainLooper())
        engine.language=Locale.KOREAN
        val parts=answer.chunked(2800)
        engine.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(utteranceId:String?){handler.post{if(session==id)level=.7f}}
            override fun onDone(utteranceId:String?){handler.post{if(session==id&&utteranceId==parts.lastIndex.toString())voice=""}}
            override fun onError(utteranceId:String?){handler.post{if(session==id){voice="";fault="답변을 읽을 수 없어요."}}}
        })
        voice="read"
        parts.forEachIndexed{i,str->if(engine.speak(str,TextToSpeech.QUEUE_ADD,null,i.toString())==TextToSpeech.ERROR){silence();fault="기기 음성 설정을 확인해 주세요.";return}}
    }
}
