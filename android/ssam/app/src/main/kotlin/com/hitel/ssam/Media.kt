package com.hitel.ssam

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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

class Voice(val ctx:Context,val vm:TutorModel){
    var listening by mutableStateOf(false)
    var speaking by mutableStateOf(false)
    var rms by mutableFloatStateOf(0f)
    private val owner=vm.session.id
    private var active=true
    private val scope=MainScope()
    private var mouth:BookVoice?=null
    private var reading:Job?=null
    private var hearing:Job?=null
    fun initialize(){Speech.check(ctx);mouth=BookVoice(ctx)}
    fun hush(){reading?.cancel();mouth?.quiet();speaking=false}
    fun read(text:String){
        if(speaking){hush();return}
        val said=spoken(text)
        if(said.isBlank())return
        vm.withVoice{
            speaking=true
            reading=scope.launch{try{speechPieces(said.take(3900),600).forEach{mouth?.say(it,"쌤",vm.reader.rate)}}finally{speaking=false}}
        }
    }
    fun start(){
        hush();cancel();listening=true
        hearing=scope.launch{
            try{
                val said=Ears.hear(ctx,"ko-KR",{rms=it*10-3}){}
                if(active&&listening&&vm.session.id==owner){if(said.isNullOrBlank())vm.notice="음성을 인식하지 못했어요." else vm.edit((vm.session.draft+" "+said).trim())}
            }catch(e:TutorError){vm.notice=e.message.orEmpty()}
            finally{listening=false}
        }
    }
    fun finish()=Ears.finish()
    fun cancel(){listening=false;hearing?.cancel()}
    fun release(){active=false;cancel();hush();scope.cancel();mouth?.release()}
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
    LaunchedEffect(vm.cameraAsk){if(vm.cameraAsk){vm.cameraAsk=false;runCatching{camera.launch(uri)}.onFailure{vm.notice="카메라를 열 수 없어요."}}}
    val record=rememberLauncherForActivityResult(RequestPermission()){if(it)voice.start()else vm.notice="마이크 권한이 필요해요."}
    if(panel=="음성")LaunchedEffect(panel){
        show("")
        vm.withVoice{if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)voice.start() else record.launch(Manifest.permission.RECORD_AUDIO)}
    }
    if(panel=="첨부")AlertDialog(onDismissRequest={show("")},title={Heading("학습 자료 추가")},text={
        Column{
            Small("사진을 최대 3장까지 첨부하고 보내기 전에 확인하세요.")
            TextButton({show("");gallery.launch("image/*")},enabled=s.photos.size<3){Text("앨범에서 선택")}
            TextButton({show("");runCatching{camera.launch(uri)}.onFailure{vm.notice="카메라를 열 수 없어요."}},enabled=s.photos.size<3){Text("사진 촬영")}
            TextButton({show("책")}){Text("내 책 펴기")}
            TextButton({show("자료")}){Text("연습 문항 고르기")}
            TextButton({show("설명")}){Text("설명 깊이: ${effortNames[vm.book.effort]}")}
        }
    },confirmButton={TextButton({show("")}){Text("닫기")}})
}
