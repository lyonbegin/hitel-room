package com.hitel.ssam

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.delay

@Composable fun Composer(vm:TutorModel,empty:Boolean,panel:String,send:()->Unit={vm.send()},show:(String)->Unit){
    val ctx=LocalContext.current
    val s=vm.session;val night=LocalNight.current;val dark=night>=0;val pen=if(dark)Color.White else ink
    val voice=remember{Voice(ctx,vm)}
    DisposableEffect(voice){voice.initialize();onDispose{voice.release()}}
    var loading by remember{mutableStateOf(false)}
    // 음성 대화에서 들은 말도 적어서 보낸 것과 같은 길로 간다. 화면이 적은 글을 받은 다음에 보낸다
    val latest by rememberUpdatedState(send)
    MediaActions(vm,voice,panel,show,{said->vm.edit(said);delay(150);latest()}){loading=it}
    LaunchedEffect(vm.pulse){if(vm.pulse!=0){delay(1800);vm.pulse=0}}
    var typing by remember{mutableStateOf(false)}
    var focus by remember{mutableStateOf(false)}
    var value by remember{mutableStateOf(TextFieldValue(s.draft,TextRange(s.draft.length)))}
    LaunchedEffect(s.draft){
        if(s.draft!=value.text)value=TextFieldValue(s.draft,TextRange(s.draft.length))
        typing=s.draft.isNotEmpty();delay(700);typing=false
    }
    LaunchedEffect(vm.readAsk){if(vm.readAsk.isNotEmpty()){voice.read(vm.readAsk);vm.readAsk=""}}
    LaunchedEffect(vm.busy){if(vm.busy&&!voice.talking){voice.cancel();if(voice.speaking)voice.hush()}}
    val pose=when {
        voice.listening->7
        voice.speaking->3
        vm.busy->if(s.partial.isNotEmpty())3 else 2
        vm.reader.grading->2
        s.issue.isNotEmpty()&&s.issue !in quietIssues->6
        loading||panel!=""||s.photos.isNotEmpty()->2
        vm.pulse!=0->vm.pulse
        typing||focus->4
        else->0
    }
    val last=s.turns.lastOrNull{it.role=="assistant"}
    val ready=(s.draft.isNotBlank()||s.photos.isNotEmpty())&&!loading&&!voice.listening
    if(dark){
        Bar(vm,voice,value,{value=it;vm.edit(it.text)},{focus=it},ready,loading,pose,send,show)
    }else if(!empty||voice.listening||loading){
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).height(if(voice.listening)98.dp else 58.dp),verticalAlignment=Alignment.CenterVertically){
            if(dark)WhoPic(night,Modifier.size(if(voice.listening)88.dp else 54.dp)) else Buddy(pose,if(voice.listening)90 else 52,if(typing)(s.draft.length%25)/12f-1f else 0f)
            if(voice.listening){
                Canvas(Modifier.weight(1f).height(44.dp)){
                    val w=size.width/32
                    for(i in 0..31){
                        val h=(voice.rms+5).coerceIn(1f,15f)/15f*size.height*(.3f+.7f*abs(sin(i+voice.rms)))
                        drawRect(if(dark)Color.White else green,androidx.compose.ui.geometry.Offset(w*i,(size.height-h)/2),androidx.compose.ui.geometry.Size(w*.6f,h))
                    }
                }
                TextButton({voice.cancel()}){Text("취소",color=if(dark)Color.White else Color.Unspecified)}
                TextButton({voice.finish()}){Text("완료",color=if(dark)Color.White else Color.Unspecified)}
            }else{
                Small(when{loading->"사진 준비 중…";vm.busy&&s.partial.isNotEmpty()->"답변을 작성하고 있어요";vm.busy->"생각 중…";voice.speaking->"설명을 읽고 있어요";else->""},if(dark)Color.White else gray)
                Spacer(Modifier.weight(1f))
                if(!vm.busy&&last!=null)TextButton({voice.read(last.text)}){
                    Icon(Icons.Outlined.VolumeUp,null,Modifier.size(17.dp),tint=if(dark)Color.White else green)
                    Small(if(voice.speaking)" 중지" else " 읽어 주기",if(dark)Color.White else green)
                }
            }
        }
    }
    if(!dark)Column(Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp,top=4.dp).fillMaxWidth().border(1.dp,if(dark)Color(0x99FFFFFF) else Color(0xFFBDBDBD),RoundedCornerShape(18.dp)).background(if(dark)Color(0x59000000) else Color.White,RoundedCornerShape(18.dp)).padding(start=15.dp,end=10.dp,top=14.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        if(s.photos.isNotEmpty()&&!vm.busy)Thumbnails(vm,s.photos,true)
        BasicTextField(value,{next->value=next;vm.edit(next.text)},Modifier.fillMaxWidth().heightIn(min=25.dp).testTag("draft").onFocusChanged{focus=it.isFocused}.onPreviewKeyEvent{e->
            if(e.type==KeyEventType.KeyDown&&e.key==Key.Enter&&!e.isShiftPressed&&value.composition==null&&ready&&!vm.busy){send();true}else false
        },readOnly=voice.listening,maxLines=5,textStyle=TextStyle(fontSize=16.sp,lineHeight=24.sp,color=pen),cursorBrush=androidx.compose.ui.graphics.SolidColor(pen),
            decorationBox={inner->if(value.text.isEmpty())Text(if(s.courseId.isBlank())"쌤에게 질문하세요…" else "제가 생각한 방법은…",fontSize=16.sp,color=if(dark)Color(0xCCFFFFFF) else gray);inner()})
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("설명   "+effortNames[vm.book.effort],Modifier.weight(1f).clickable(enabled=!vm.busy){show("설명")}.padding(vertical=12.dp),color=if(dark)Color.White else green,fontWeight=FontWeight.Bold,fontSize=12.sp)
            IconButton({show("음성")},Modifier.size(42.dp),enabled=!vm.busy&&!voice.listening&&!loading){Icon(Icons.Outlined.MicNone,"음성 입력",tint=pen)}
            IconButton({show("첨부")},Modifier.size(42.dp),enabled=!vm.busy&&!voice.listening&&!loading){Icon(Icons.Outlined.Add,"첨부",tint=pen)}
            IconButton({if(vm.busy)vm.stop() else send()},Modifier.size(44.dp).background(if(vm.busy||ready)(if(dark)moRust else green) else if(dark)Color(0x40FFFFFF) else Color(0xFFD6DAD9),CircleShape).testTag("send"),enabled=ready||vm.busy){
                Icon(if(vm.busy)Icons.Outlined.Stop else Icons.Outlined.ArrowUpward,if(vm.busy)"중지" else "보내기",tint=Color.White)
            }
        }
    }
    if(panel=="설명"){
        var n by remember{mutableIntStateOf(vm.book.effort)}
        AlertDialog(onDismissRequest={show("")},title={Heading("설명 수준")},text={
            Column{
                Text(effortNames[n],color=green,fontWeight=FontWeight.Bold)
                Slider(n.toFloat(),{n=it.roundToInt()},valueRange=0f..5f,steps=4)
                Small(Ai.kind.title+"  ·  "+(n+1)+" / 6")
                Small("깊이 생각할수록 답변 시간이 길어질 수 있어요.")
            }
        },confirmButton={TextButton({vm.setEffort(n);show("")}){Text("적용")}})
    }
}

/** 수업과 쌤 대화의 입력창. 첫 화면과 같은 투명한 흰 테두리 한 줄이다. 더하기는 사진과 책, 마이크는 말하기, 흰 동그라미는 보내기 */
@Composable private fun Bar(vm:TutorModel,voice:Voice,value:TextFieldValue,edit:(TextFieldValue)->Unit,focus:(Boolean)->Unit,ready:Boolean,loading:Boolean,pose:Int,send:()->Unit,show:(String)->Unit){
    val pen=LocalPen.current;val white=pen!=Color.White
    @Composable fun Say9(t:String,size:Int,m:Modifier=Modifier,bold:Boolean=false,left:Boolean=false)=if(white)Mo(t,size,pen,m,bold,lines=1) else Wh(t,size,m,bold=bold,align=if(left)androidx.compose.ui.text.style.TextAlign.Start else androidx.compose.ui.text.style.TextAlign.Center,lines=1)
    val s=vm.session;val last=s.turns.lastOrNull{it.role=="assistant"};val free=!vm.busy&&!voice.listening&&!loading
    if(voice.talking){
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).heightIn(min=64.dp).then(if(white)Modifier.cloud() else Modifier.glass()).padding(horizontal=16.dp).testTag("talking"),verticalAlignment=Alignment.CenterVertically){
            Say9(when{voice.listening->"듣고 있어요";voice.speaking->"쌤이 말하고 있어요";else->"생각하고 있어요"},16,Modifier.weight(1f),bold=true,left=true)
            if(voice.listening)MoLink("다 말했어",color=pen,size=16){voice.finish()}
            MoLink("끄기",Modifier.testTag("talk-end"),pen,16){voice.endTalk();if(vm.busy)vm.stop()}
        }
    }else if(voice.listening)Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).height(64.dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.weight(1f).height(44.dp)){val w=size.width/32;for(i in 0..31){val h=(voice.rms+5).coerceIn(1f,15f)/15f*size.height*(.3f+.7f*abs(sin(i+voice.rms)));drawRect(pen,androidx.compose.ui.geometry.Offset(w*i,(size.height-h)/2),androidx.compose.ui.geometry.Size(w*.6f,h))}}
        MoLink("취소",color=pen,size=16){voice.cancel()};MoLink("완료",color=pen,size=16){voice.finish()}
    }else{
        val line=when{loading->"사진을 준비하고 있어요";vm.busy&&s.partial.isNotEmpty()->"";vm.busy->"생각하고 있어요";voice.speaking->"설명을 읽고 있어요";else->""}
        if(line.isNotEmpty()||s.turns.isNotEmpty()&&!white)Row(Modifier.fillMaxWidth().padding(horizontal=18.dp).height(if(white&&!voice.speaking)26.dp else 44.dp),verticalAlignment=Alignment.CenterVertically){
            Say9(line,14,Modifier.weight(1f),left=true)
            if(!white)Box(Modifier.heightIn(min=44.dp).clickable(enabled=!vm.busy){show("설명")}.testTag("effort").padding(horizontal=8.dp),contentAlignment=Alignment.Center){Wh("설명 ${effortNames[vm.book.effort]}",14,bold=true)}
            if(!vm.busy&&last!=null&&(!white||voice.speaking))Box(Modifier.heightIn(min=44.dp).clickable{voice.read(last.text)}.testTag(if(white)"read-stop" else "read").padding(horizontal=8.dp),contentAlignment=Alignment.Center){Say9(if(voice.speaking)"그만 읽기" else "읽어 주기",14,bold=true)}
        }
    }
    if(s.photos.isNotEmpty()&&!vm.busy)Box(Modifier.padding(horizontal=20.dp,vertical=6.dp)){Thumbnails(vm,s.photos,true)}
    // 얇은 입력칸 한 줄, 그 아래 작은 메뉴 줄
    if(!voice.talking)Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).heightIn(min=48.dp).then(if(white)Modifier.cloud() else Modifier.glass()).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically){
        PlusDot("attach","첨부",free){show("첨부")}
        BasicTextField(value,edit,Modifier.weight(1f).padding(horizontal=8.dp,vertical=9.dp).testTag("draft").onFocusChanged{focus(it.isFocused)}.onPreviewKeyEvent{e->
            if(e.type==KeyEventType.KeyDown&&e.key==Key.Enter&&!e.isShiftPressed&&value.composition==null&&ready&&!vm.busy){send();true}else false
        },readOnly=voice.listening,maxLines=5,textStyle=TextStyle(fontFamily=moFont,fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=22.sp,color=pen),cursorBrush=androidx.compose.ui.graphics.SolidColor(pen),
            decorationBox={inner->if(value.text.isEmpty()){val hint=if(voice.listening)"듣고 있어요…" else if(s.courseId.isBlank())"쌤에게 물어보세요" else "네 생각을 말해 보세요";if(white)Mo(hint,16,Color(0xFF7C8198),lines=1) else Say9(hint,16,left=true)};inner()})
        MicDot("mic","음성 입력",voice.listening,free||voice.listening){if(voice.listening)voice.finish() else show("음성")}
        Spacer(Modifier.width(4.dp))
        GoDot("send",if(vm.busy)"중지" else if(ready)"보내기" else "음성 대화",if(vm.busy)2 else if(ready)1 else 0,vm.busy||ready||free){if(vm.busy)vm.stop() else if(ready)send() else show("대화")}
    }
    NavRow(vm,false,pose)
}
