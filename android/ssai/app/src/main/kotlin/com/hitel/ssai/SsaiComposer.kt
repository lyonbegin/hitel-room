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

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.*
import kotlin.math.roundToInt

private val guides=listOf("짧고 바로 핵심만 답해요. 가장 빨라요.","필요한 답변을 빠르게 제공해요.","업무 단계를 나눠 차근차근 안내해요.","예시와 자세한 설명을 포함해 답변이 길어질 수 있어요.","배경과 근거를 자세히 살펴 답변 시간이 더 걸려요.","가능한 한 자세히 안내해 답변 길이와 시간이 가장 길 수 있어요.")
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SsaiComposer(s:ComposerState,store:SsaiStore,nav:Navigation,chatId:String,busy:Boolean,answer:Boolean,failed:Boolean,
    error:String,reading:String,pose:Int,welcome:Boolean,canScroll:Boolean,onBottom:()->Unit,onSend:()->Unit,onStop:()->Unit,onRetry:()->Unit){
    val ctx=LocalContext.current
    val coroutine=rememberCoroutineScope()
    var cameraFile by rememberSaveable{mutableStateOf("")}
    val cameraDir=File(ctx.cacheDir,"ssai-camera")
    DisposableEffect(s){
        onDispose{s.close()}
    }
    LaunchedEffect(s.text){if(s.typing){delay(1100);s.typing=false}}
    fun accept(uris:List<Uri>,temporary:File?=null){
        if(uris.isEmpty())return
        val space=3-s.photos.size
        s.preparing=true
        s.fault=if(uris.size>space)"사진은 한 번에 3장까지 첨부할 수 있어요." else ""
        coroutine.launch{
            try{
                val added=withContext(Dispatchers.IO){uris.take(space).mapNotNull{uri->runCatching{storePhoto(ctx,uri)}.getOrNull()}}
                s.photos=(s.photos+added).take(3)
                if(added.size<minOf(uris.size,space))s.fault="일부 사진을 읽지 못했어요."
            }finally{s.preparing=false;temporary?.delete()}
        }
    }
    val album=rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()){accept(it)}
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()){ok->
        val f=File(cameraDir,cameraFile)
        if(ok)accept(listOf(Uri.fromFile(f)),f)else if(f.isFile)f.delete()
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(granted)s.listen()else {s.autoVoice=false;s.fault="음성 입력에는 마이크 권한이 필요해요."}
    }
    LaunchedEffect(chatId){
        if(s.autoVoice){
            store.update{old->old.putChat(old.chats.first{it.id==chatId}.copy(voiceStart=false))}
            if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)s.listen()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    LaunchedEffect(s.sendRecognized){
        if(s.sendRecognized){s.sendRecognized=false;onSend()}
    }
    val hearing=s.voice=="mic"
    val speak=s.voice=="read"
    val status=when{
        hearing->"듣는 중";speak->"답변을 읽고 있어요";s.preparing->"사진 준비 중…"
        busy->if(answer)"답변을 작성하고 있어요" else "생각 중…";failed->"전송 안 됨";else->""
    }
    val canSend=!s.preparing&&(s.text.isNotBlank()||s.photos.isNotEmpty())
    val level=effortOptions.indexOfFirst{it.first==s.effort}.coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,bottom=18.dp)){
        Row(Modifier.fillMaxWidth().height(54.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.width(60.dp),contentAlignment=Alignment.Center){
                if(!welcome&&s.voice.isEmpty())SsaiBuddy(pose,s.panel.isNotEmpty()||s.photos.isNotEmpty(),s.focus||s.text.isNotEmpty(),if(pose==0)40.dp else 46.dp)
            }
            Text(status,Modifier.weight(1f),fontSize=12.sp,color=Color(0xff294feb),lineHeight=15.sp)
            if(canScroll&&!hearing)IconButton(onClick=onBottom,modifier=Modifier.size(40.dp)){
                Icon(Icons.Default.ArrowDownward,"맨 아래로",Modifier.size(28.dp).background(Color(0xfff3f5f7),CircleShape).padding(5.dp),tint=Ink)
            }
            if(reading.isNotEmpty()&&!busy&&!hearing)TextButton(onClick={s.read(reading)},colors=ButtonDefaults.textButtonColors(contentColor=Color(0xff294feb))){
                Icon(Icons.Default.VolumeUp,null,Modifier.size(16.dp));Spacer(Modifier.width(5.dp));Text(if(speak)"중지" else "읽어 주기",fontSize=12.sp)
            }
        }
        if(failed||s.fault.isNotEmpty())Row(Modifier.fillMaxWidth().padding(start=10.dp),verticalAlignment=Alignment.CenterVertically){
            Text(s.fault.ifEmpty{error.ifBlank{"답변을 받지 못했어요. 질문과 사진은 보관했어요."}},Modifier.weight(1f),fontSize=13.sp,lineHeight=17.sp,color=Color(0xff873c37))
            if(failed)TextButton(onClick=onRetry){Text("재시도")}else IconButton(onClick={s.fault=""}){Icon(Icons.Default.Close,"알림 닫기")}
        }
        val shape=RoundedCornerShape(22.dp)
        Column(Modifier.fillMaxWidth()
            .background(Color.White,shape).border(1.dp,if(s.focus)Color(0xff294feb) else Color(0xffbdbdbd),shape)
            .padding(start=15.dp,end=12.dp,top=14.dp,bottom=9.dp)){
            if(s.photos.isNotEmpty())Row(Modifier.padding(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                s.photos.forEachIndexed{i,id->Box{
                    PhotoThumb(id)
                    Box(Modifier.align(Alignment.TopEnd).size(26.dp).background(Color(0xbb151b2b),CircleShape).clickable{
                        s.photos=s.photos-id
                        photoFile(ctx,id).delete()
                    },contentAlignment=Alignment.Center){Icon(Icons.Default.Close,"사진 "+(i+1)+" 삭제",Modifier.size(16.dp),tint=Color.White)}
                }}
            }
            BasicTextField(s.text,{s.text=it;s.typing=true;s.fault=""},
                modifier=Modifier.fillMaxWidth().heightIn(min=26.dp,max=120.dp).onFocusChanged{s.focus=it.isFocused}.testTag("chat-input"),
                readOnly=hearing,maxLines=5,cursorBrush=SolidColor(Color(0xff294feb)),textStyle=TextStyle(fontFamily=Pretendard,color=Ink,fontSize=16.sp,lineHeight=24.sp),
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),
                keyboardActions=KeyboardActions(onSend={if(canSend&&!busy)onSend()}),
                decorationBox={inner->Box{if(s.text.isEmpty())Text(if(welcome)"SSAI에게 질문하세요…" else "이어서 말씀하세요",color=Color(0xff737681),fontSize=16.sp,lineHeight=24.sp);inner()}})
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                if(hearing){
                    TextButton(onClick={s.silence();s.text=s.previous}){Text("취소")}
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick={s.endListening()}){Text("녹음 종료")}
                }else{
                    Box(Modifier.weight(1f).height(44.dp).clickable{s.panel="effort"}.testTag("effort"),contentAlignment=Alignment.CenterStart){
                        Text("답변　"+effortOptions[level].second,fontSize=12.sp,color=Color(0xff294feb),fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    IconButton(onClick={if(ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)s.listen() else permission.launch(Manifest.permission.RECORD_AUDIO)},enabled=!busy,modifier=Modifier.size(44.dp)){Icon(Icons.Default.Mic,"마이크",Modifier.size(21.dp))}
                    IconButton(onClick={if(s.photos.size==3)s.fault="사진은 3장까지 첨부할 수 있어요." else s.panel="photo"},enabled=!busy&&!s.preparing,modifier=Modifier.size(44.dp)){Icon(Icons.Default.Add,"사진 첨부")}
                    Spacer(Modifier.width(5.dp))
                    val sendColor=if(busy||canSend)Color(0xff294feb)else Color(0xffd5d9d7)
                    Box(Modifier.size(44.dp).clip(CircleShape).background(sendColor)
                        .clickable(enabled=busy||canSend,onClick=if(busy)onStop else onSend),contentAlignment=Alignment.Center){
                        Icon(if(busy)Icons.Default.Stop else Icons.Default.ArrowUpward,if(busy)"응답 중지" else "전송",Modifier.size(22.dp),tint=Color.White)
                    }
                }
            }
        }
    }
    if(s.panel.isNotBlank()){
        ModalBottomSheet(onDismissRequest={s.panel=""},containerColor=Color.White,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
            Column(Modifier.fillMaxWidth().padding(start=20.dp,end=20.dp,bottom=22.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(when(s.panel){"effort"->"답변 방식";"photo"->"사진 첨부";"voice"->"말을 알아듣는 파일이 필요해요";else->"대화 목록"},Modifier.weight(1f),fontSize=19.sp,fontWeight=FontWeight.Bold)
                    IconButton(onClick={s.panel=""}){Icon(Icons.Default.Close,"닫기")}
                }
                when(s.panel){
                    "voice"->{
                        var getting by remember{mutableStateOf("")};var trouble by remember{mutableStateOf("")}
                        fun go(phone:Boolean){s.panel="";s.listen(phone)}
                        Text("이 휴대폰에는 폰 안에서 말을 알아듣는 한국어 파일이 아직 없어요. 한 번 받으면 인터넷 없이도 됩니다.",Modifier.padding(vertical=14.dp),fontSize=14.sp,lineHeight=21.sp)
                        if(trouble.isNotEmpty())Text(trouble,Modifier.padding(bottom=12.dp),fontSize=13.sp,lineHeight=19.sp,color=Color(0xff873c37))
                        Primary(getting.ifEmpty{"한국어 파일 받기"},getting.isEmpty()){
                            trouble="";getting="준비 중"
                            coroutine.launch{
                                val why=Ears.fetchKorean{getting=it}
                                getting=""
                                if(why.isEmpty()){VoicePrefs.setStt(ctx,Stt.MLKIT);go(false)} else trouble=why
                            }
                        }
                        RowItem("가지고 있는 SODA 파일 불러오기",icon=Icons.Default.FolderOpen){s.panel="";nav.go("voice")}
                        RowItem("이번만 인터넷으로 말하기","휴대폰 기본 음성 인식",Icons.Default.Mic){go(true)}
                        if(Mouths.missing(ctx))RowItem("읽어 주는 목소리도 받기","129MB",Icons.Default.VolumeUp){VoicePrefs.tts(ctx).file?.let{if(VoiceFiles.progress(ctx,it)==null)VoiceFiles.fetch(ctx,it)};s.panel="";nav.go("voice")}
                    }
                    "effort"->{
                        var choice by remember{mutableIntStateOf(level)}
                        Slider(choice.toFloat(),{choice=it.roundToInt()},valueRange=0f..5f,steps=4)
                        Row{effortOptions.forEachIndexed{i,v->
                            Box(Modifier.weight(1f).heightIn(min=48.dp).clickable{choice=i},contentAlignment=Alignment.Center){
                                Text(v.second,fontSize=12.sp,lineHeight=16.sp,fontWeight=if(choice==i)FontWeight.Bold else FontWeight.Normal,
                                    color=if(choice==i)Blue else Ink,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }}
                        Text(guides[choice],Modifier.padding(vertical=18.dp),fontSize=14.sp)
                        Primary("적용"){s.applyEffort(choice);s.panel=""}
                    }
                    "photo"->{
                        RowItem("카메라 촬영",icon=Icons.Default.PhotoCamera){
                            s.panel=""
                            runCatching{
                                cameraDir.mkdirs()
                                val file=File.createTempFile("capture-",".jpg",cameraDir);cameraFile=file.name
                                camera.launch(FileProvider.getUriForFile(ctx,ctx.packageName+".photo",file))
                            }.onFailure{s.fault="카메라 앱을 열 수 없습니다."}
                        }
                        RowItem("사진 앨범",icon=Icons.Default.Image){s.panel="";runCatching{album.launch("image/*")}.onFailure{s.fault="앨범을 열 수 없어요."}}
                    }
                    else->{
                        val chats=store.state.chats.filter{it.turns.isNotEmpty()||!it.draft.isNullOrEmpty()||!it.draftPhotos.isNullOrEmpty()}.sortedByDescending{it.updated}
                        if(chats.isEmpty())Text("저장된 대화가 없습니다.",Modifier.padding(vertical=20.dp))
                        LazyColumn(Modifier.heightIn(max=460.dp)){
                            items(chats,key={it.id}){c->RowItem(c.title,timeText(c.updated),if(chatId==c.id)Icons.Default.Check else Icons.Default.ChatBubbleOutline){
                                s.panel="";nav.replaceChat(c.id)
                            }}
                        }
                    }
                }
            }
        }
    }
}
