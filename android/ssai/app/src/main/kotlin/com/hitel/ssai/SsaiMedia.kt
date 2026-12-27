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
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File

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
    if(bitmap!=null)Image(bitmap,"첨부 사진",Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)),contentScale=ContentScale.Crop)
}

internal val effortOptions=listOf("none" to "바로 답변","low" to "빠르게","medium" to "차근차근","high" to "자세히","xhigh" to "깊이 있게","max" to "최대한 자세히")
/** Said once each time the app runs. */
private var toldVoice=false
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
    private var ear:Ear?=null
    private var mouth:Mouth?=null;private var mouthKind:Tts?=null
    var previous=""
    var autoVoice=c.voiceStart
    var sendRecognized by mutableStateOf(false)
    /** The last question was spoken, so its answer is read aloud when it arrives. */
    var answerAloud=false
    private var session=0
    fun silence(){
        session++
        autoVoice=false
        mouth?.stop();ear?.cancel();ear=null
        voice="";level=0f
    }
    fun close(){silence();mouth?.close();mouth=null;mouthKind=null}
    fun endListening(){ear?.finish()}
    /** [phone]: over the internet with the phone's own recogniser, because the owner said so this time. */
    fun listen(phone:Boolean=false){
        val submitOnce=autoVoice
        // Its files are not on this phone: that is said, and the owner decides.
        if(!phone&&Ears.missing(ctx)){panel="voice";return}
        silence();fault=""
        previous=text
        val id=session
        val hearing=object:Hearing{
            override fun heard(text:String){if(id==session)this@ComposerState.text=(previous+" "+text).trim()}
            override fun level(value:Float){if(id==session)level=value}
            override fun ended(){if(id==session){voice="";ear=null;answerAloud=VoicePrefs.aloud(ctx);if(submitOnce&&text.isNotBlank())sendRecognized=true}}
            override fun failed(why:String){if(id==session){voice="";ear=null;fault=why}}
        }
        val e=if(phone)Ears.phone(ctx,hearing) else Ears.create(ctx,hearing)
        ear=e;voice="mic"
        runCatching{e.start()}.onFailure{silence();fault="음성 인식을 시작할 수 없어요."}
    }
    fun read(answer:String) {
        if(voice=="read"){silence();return}
        silence();fault=""
        val id=session
        val kind=VoicePrefs.tts(ctx)
        if(mouth==null||mouthKind!=kind){mouth?.close();mouth=Mouths.create(ctx,kind);mouthKind=kind}
        voice="read";level=.7f
        if(Mouths.missing(ctx)&&!toldVoice){toldVoice=true;fault="받아 둔 목소리가 없어 휴대폰 기본 목소리로 읽어요. 메뉴 › 음성에서 받을 수 있어요."}
        mouth!!.speak(answer,"ko-KR"){why->if(session==id){voice="";level=0f;if(why.isNotEmpty())fault=why}}
    }
}
