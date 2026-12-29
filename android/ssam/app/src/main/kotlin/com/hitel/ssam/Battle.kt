package com.hitel.ssam

// 문제 하나를 쌤과 함께 푸는 자리: 위에는 교재, 아래에는 쌤의 질문과 내 답. 최종 답을 맞히면 몬 셋 가운데 하나를 고른다
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable private fun Said(text:String,mine:Boolean,modifier:Modifier=Modifier)=Box(Modifier.fillMaxWidth(),contentAlignment=if(mine)Alignment.CenterEnd else Alignment.CenterStart){
    Text(text,modifier.widthIn(max=310.dp).background(if(mine)green else Color(0xFFF2F6F5),if(mine)RoundedCornerShape(16.dp,4.dp,16.dp,16.dp) else RoundedCornerShape(4.dp,16.dp,16.dp,16.dp)).padding(horizontal=13.dp,vertical=9.dp),fontSize=16.sp,lineHeight=23.sp,color=if(mine)Color.White else ink)
}
@Composable internal fun StudyPanel(vm:TutorModel,r:Reader,c:Chance,mic:(()->Unit)->Unit){
    var text by remember(c.key){mutableStateOf("")}
    val source=remember(c.key){val p=r.phrasesNow(c.page);p.subList(c.at.coerceAtMost(p.size),(c.end+1).coerceAtMost(p.size)).joinToString(" "){it.text}}
    val marks=remember(source){"①②③④⑤".filter{it in source}.map{it.toString()}}
    val focus=LocalFocusManager.current;val keys=LocalSoftwareKeyboardController.current
    val talk=r.talked(c);val live=vm.busy;val wait=live||r.grading||r.hearing
    val issue=vm.session.issue
    val list=rememberLazyListState()
    val lines=talk.size+(if(live)1 else 0)+(if(r.note.isNotEmpty())1 else 0)
    LaunchedEffect(lines,vm.session.partial.length/40){val n=list.layoutInfo.totalItemsCount;if(n>0)list.scrollToItem(n-1)}
    fun send(){val t=text.trim();if(t.isNotEmpty()&&!wait){keys?.hide();focus.clearFocus();r.note="";text="";r.ask(t)}}
    val tall=(LocalConfiguration.current.screenHeightDp*.5f).dp
    Column(Modifier.fillMaxWidth().background(Color.White).testTag("solve-panel")){
        Row(Modifier.fillMaxWidth().padding(start=14.dp,end=4.dp,top=6.dp),verticalAlignment=Alignment.CenterVertically){
            Text(vm.lessonNow()?.first?.guide?.name?:"쌤",fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=green)
            Spacer(Modifier.width(10.dp))
            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){
                TownBook.picks(c.key).forEach{MonPic(it.kind,Modifier.size(34.dp))}
                Text("맞히면 하나",Modifier.padding(start=4.dp),fontSize=13.sp,lineHeight=18.sp,color=gray,maxLines=1)
            }
            IconButton({r.dismiss()},Modifier.testTag("later"),enabled=!wait){Icon(Icons.Outlined.Close,"그만 풀기",tint=gray)}
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max=tall*.55f).testTag("talk"),list,contentPadding=PaddingValues(horizontal=14.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(talk.isEmpty()&&!live)item{Said(if(c.back)"지난번에 어려워했던 문제예요. 다시 해 볼까요?" else "먼저 스스로 풀어 봐요. 막히면 나에게 물어보세요.",false)}
            talk.forEach{(q,a)->
                if(q!=LEAD)item{Said(q,true,Modifier.testTag("mine"))}
                if(a.isNotBlank())item{Said(a,false,Modifier.testTag("tutor"))}
            }
            if(live){
                vm.session.retry?.text?.takeIf{it!=LEAD}?.let{q->item{Said(q,true,Modifier.testTag("mine"))}}
                item{Said(spoken(vm.session.partial).ifEmpty{"생각하고 있어요…"},false)}
            }
            if(r.note.isNotEmpty())item{Text(r.note,Modifier.testTag("grade-note"),fontSize=15.sp,lineHeight=22.sp,color=Color(0xFFB83424))}
            if(!live&&issue.isNotEmpty())item{Column{
                Text(issue,fontSize=14.sp,lineHeight=20.sp,color=Color(0xFFB83424))
                Row(Modifier.padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    if(NO_POWER in issue)Act("배터리 채우기","charge",true){Village.heartSheet=true}
                    else Act("다시 시도","again",true){r.ask(vm.session.retry?.text?.ifBlank{null}?:LEAD)}
                    if("AI 설정" in issue)Act("AI 설정"){vm.keySheet=true}
                }
            }}
        }
        Column(Modifier.padding(start=12.dp,end=12.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(marks.size>1)Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){marks.forEach{m->Act(m,"pick$m",text.startsWith(m)){text=m+text.dropWhile{it in "①②③④⑤"}}}}
            Row(verticalAlignment=Alignment.Bottom){
                OutlinedTextField(text,{text=it.take(1200)},Modifier.weight(1f).heightIn(max=120.dp).testTag("answer-input"),placeholder={Text("답이나 궁금한 것을 적어요",fontSize=15.sp)},textStyle=androidx.compose.ui.text.TextStyle(fontSize=16.sp,lineHeight=22.sp,color=ink),shape=RoundedCornerShape(14.dp),
                    colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=green,focusedContainerColor=Color.White,unfocusedContainerColor=Color.White))
                IconButton({mic{r.talk()}},Modifier.size(48.dp).testTag("study-mic"),enabled=!live&&!r.grading){Icon(if(r.hearing)Icons.Outlined.Stop else Icons.Outlined.MicNone,if(r.hearing)"말하기 끝" else "말로 답하기",tint=green)}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                val filled=text.isNotBlank()
                Big(if(filled)"쌤에게 말하기" else if(talk.isEmpty())"쌤, 물어봐 주세요" else "힌트 주세요",false,!wait,Modifier.weight(1f).testTag("hint")){if(filled)send() else if(talk.isEmpty()){r.note="";r.lead()} else{r.note="";r.ask("힌트 하나만 주세요.")}}
                Big(if(r.grading)"채점하고 있어요…" else "답 내기",true,!wait&&filled,Modifier.weight(1f).testTag("hand")){keys?.hide();focus.clearFocus();r.note="";r.hand(vm,c,text)}
            }
        }
    }
}
@Composable private fun Big(label:String,strong:Boolean,on:Boolean,modifier:Modifier,go:()->Unit)=Box(modifier.heightIn(min=48.dp).clip(RoundedCornerShape(14.dp)).background(if(!strong)Color(0xFFEAF4F0) else if(on)green else Color(0xFFD6DAD9)).clickable(enabled=on,onClick=go).padding(horizontal=8.dp,vertical=12.dp),contentAlignment=Alignment.Center){
    Text(label,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,color=if(strong)Color.White else green,textAlign=TextAlign.Center)
}

/** 맞힌 문제의 몬 고르기. 닫아도 사라지지 않고 마을에서 다시 고를 수 있다 */
@Composable internal fun PickSheet(vm:TutorModel){
    val town=Town.book;val o=town.offers.lastOrNull()?:return
    val homes=town.villages.filter{v->v.id==o.village||vm.book.classes.any{it.course.id==v.id}}
    var to by remember(o.key){mutableStateOf(o.village)}
    var on by remember(o.key){mutableIntStateOf(-1)}
    val need=town.need(to)
    Sheet("맞았어요! 누구를 데려갈까요?",{vm.pickOpen=false}){
        Row(Modifier.fillMaxWidth().testTag("pick-row"),horizontalArrangement=Arrangement.spacedBy(8.dp)){o.picks.forEachIndexed{i,p->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if(on==i)Color(0xFFEAF4F0) else Color(0xFFF7F7F9)).border(if(on==i)2.dp else 1.dp,if(on==i)green else webRule,RoundedCornerShape(18.dp)).clickable{on=i}.testTag("mon-pick$i").padding(horizontal=6.dp,vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally){
                MonPic(p.kind,Modifier.size(88.dp));Para(monName(p.kind),15,21,600,align=TextAlign.Center)
                Para(traits[p.trait],19,27,700,green,align=TextAlign.Center);Para(traitSay[p.trait],13,18,400,webMuted,align=TextAlign.Center)
            }}}
        Para("이 마을에 필요한 일: ${traits[need]}",15,22,600,modifier=Modifier.padding(top=14.dp))
        if(homes.size>1){
            Muted13("보낼 마을",Modifier.padding(top=12.dp,bottom=6.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){homes.forEach{v->Chip(v.name,v.id==to){to=v.id}}}
        }
        Spacer(Modifier.height(16.dp))
        Btn(if(on<0)"한 마리를 골라 주세요" else "${monName(o.picks[on].kind)} 데려가기",Modifier.testTag("mon-take"),enabled=on>=0){vm.takeMon(o.key,on,to)}
    }
}
