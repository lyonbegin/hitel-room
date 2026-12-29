package com.hitel.ssam

// 홈: 내 마을들. 가운데는 살아 있는 마을 화면이고, 아래에는 지금 보는 마을의 오늘 수업이 있다
import android.graphics.BitmapFactory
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
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch

internal val heartRed=Color(0xFFE8524F)
@Composable internal fun MonPic(kind:Int,modifier:Modifier=Modifier){
    val c=LocalContext.current
    val pic=remember(kind){runCatching{c.assets.open("mons/${kind%monNames.size}.webp").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
    if(pic!=null)Image(pic,monName(kind),modifier,contentScale=ContentScale.Fit) else Spacer(modifier)
}
private val amber=Color(0xFFE59B1A)
/** 배터리 그림. 남은 만큼 차 있다 */
@Composable internal fun Cell(percent:Int,modifier:Modifier=Modifier){
    val color=if(percent>=40)green else if(percent>=15)amber else heartRed
    Canvas(modifier){val h=size.height;val w=size.width*.9f;val s=h*.12f;val r=androidx.compose.ui.geometry.CornerRadius(h*.24f)
        drawRoundRect(webInk,androidx.compose.ui.geometry.Offset(s/2,s/2),androidx.compose.ui.geometry.Size(w-s,h-s),r,style=androidx.compose.ui.graphics.drawscope.Stroke(s))
        drawRoundRect(webInk,androidx.compose.ui.geometry.Offset(w+s*.3f,h*.3f),androidx.compose.ui.geometry.Size(size.width-w-s*.3f,h*.4f),androidx.compose.ui.geometry.CornerRadius(s*.6f))
        val x=(w-s*4)*percent.coerceIn(0,100)/100f;if(x>0)drawRoundRect(color,androidx.compose.ui.geometry.Offset(s*2,s*2),androidx.compose.ui.geometry.Size(x,h-s*4),androidx.compose.ui.geometry.CornerRadius(h*.12f))}
}
@Composable internal fun BatteryMark(modifier:Modifier=Modifier,go:()->Unit={Village.heartSheet=true}){
    val b=Town.book
    Row(modifier.clip(CircleShape).clickable(onClick=go).testTag("hearts").semantics{contentDescription="배터리 ${b.charge}%, 여분 팩 ${b.hearts}개"}.padding(horizontal=8.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
        Cell(b.charge,Modifier.size(26.dp,14.dp));Spacer(Modifier.width(5.dp))
        Text("${b.charge}%",fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,color=ink)
        if(b.hearts>0)Text(" +${b.hearts}",fontSize=13.sp,lineHeight=20.sp,color=gray)
    }
}

@Composable fun World(vm:TutorModel){
    val town=Town.book
    val c=LocalContext.current
    Column(Modifier.fillMaxSize().background(Color.White).testTag("world")){
        Row(Modifier.fillMaxWidth().height(barHeight).padding(start=16.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
            Text("나의 세계",Modifier.weight(1f),style=webStyle(20,28,700,webInk))
            BatteryMark()
            IconButton({vm.teamSheet=true},Modifier.testTag("team")){Icon(Icons.Outlined.Group,"친구와 함께 하기, 마을 설정",tint=webInk)}
            IconButton({vm.page("new-village")},Modifier.testTag("new-village")){Icon(Icons.Outlined.Add,"새 마을 만들기",tint=webInk)}
            IconButton({vm.page("notifications")},Modifier.testTag("bell")){Box{Icon(Icons.Outlined.Notifications,"알림",tint=webInk);if(vm.unread>0)Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(heartRed,CircleShape))}}
            MenuButton{vm.explore.menu=true}
        }
        if(TownCloud.shares.isNotEmpty())Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Chip("내 마을",Village.world.isEmpty(),Modifier.testTag("world-mine")){Village.enter("")}
            TownCloud.shares.forEach{s->Chip("${s.name} · ${s.members.size}명",Village.world==s.id,Modifier.testTag("world-team")){Village.enter(s.id)}}
        }
        Box(Modifier.weight(1f).fillMaxWidth()){
            key(Village.world){
                AndroidView(factory={Village.view(it)},modifier=Modifier.fillMaxSize().testTag("village"))
                DisposableEffect(Unit){Village.show();onDispose{Village.hide()}}
            }
            if(!Village.ready)Box(Modifier.fillMaxSize().background(Color(0xFFFBE7D2)),contentAlignment=Alignment.Center){Text("마을로 가는 중…",fontSize=15.sp,color=Color(0xFF5A3A52))}
        }
        if(Village.ready&&Village.rest.isNotEmpty())Row(Modifier.fillMaxWidth().background(Color(0xFFFFF7E3)).padding(start=16.dp,end=8.dp,top=4.dp,bottom=4.dp).testTag("rest"),verticalAlignment=Alignment.CenterVertically){
            Text(Village.rest,Modifier.weight(1f).padding(vertical=6.dp),fontSize=14.sp,lineHeight=20.sp,color=Color(0xFF6B4E12))
            if(Gemma.fits&&Gemma.now()==null)TextButton({vm.gemmaSheet=true},Modifier.testTag("get-gemma")){Text(Gemma.progress.values.firstOrNull()?.let{"받는 중 ${(it*100).toInt()}%"}?:"받기")}
            else if(Gemma.now()!=null&&!Remake.running&&Village.world.isEmpty())TextButton({Village.wake()}){Text("다시")}
        }
        if(Village.problem.isNotEmpty())Text(Village.problem,Modifier.fillMaxWidth().clickable{Village.problem=""}.padding(horizontal=16.dp,vertical=6.dp),fontSize=13.sp,lineHeight=19.sp,color=gray)
        TaxStrip(vm)
        LessonStrip(vm)
        if(vm.notice.isNotEmpty())Text(vm.notice,Modifier.fillMaxWidth().clickable{vm.notice=""}.padding(horizontal=16.dp,vertical=6.dp),fontSize=13.sp,lineHeight=19.sp,color=gray)
    }
    LaunchedEffect(Unit){Gemma.check(c);Village.wake()}
}

/** 몬들이 낸 세금과 아직 고르지 않은 몬 */
@Composable private fun TaxStrip(vm:TutorModel){
    val b=Town.book
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){kotlinx.coroutines.delay(20_000);now=System.currentTimeMillis()}}
    val watching=Village.world.isNotEmpty()&&!Team.run
    val sum=b.waiting(now)+(if(watching)0 else Village.purse)
    if(b.offers.isNotEmpty())Row(Modifier.fillMaxWidth().background(Color(0xFFEAF4F0)).clickable{vm.pickOpen=true}.testTag("offers").padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
        b.offers.last().picks.forEach{MonPic(it.kind,Modifier.size(30.dp))}
        Text("데려갈 몬을 골라 주세요 ${b.offers.size}번",Modifier.weight(1f).padding(start=8.dp),fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=green);Text("고르기 ›",fontSize=14.sp,color=green)
    }
    HorizontalDivider(thickness=1.dp,color=webRule)
    Row(Modifier.fillMaxWidth().padding(start=16.dp,end=12.dp,top=4.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically){
        Text("모인 세금",fontSize=14.sp,lineHeight=20.sp,color=gray);Text(" $sum",Modifier.weight(1f).testTag("tax-now"),fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,color=ink)
        TextButton({now=System.currentTimeMillis();if(!watching)Village.collect() else Town.change{it.gather()};Village.heartSheet=true},Modifier.testTag("collect"),enabled=sum>0){Text("걷기",fontSize=15.sp,fontWeight=FontWeight.Bold,color=if(sum>0)green else gray)}
    }
}

/** 지금 보는 마을의 오늘 수업 */
@Composable private fun LessonStrip(vm:TutorModel){
    val at=Village.course
    val c=LocalContext.current
    val pay=remember(at,vm.book.classes,MissionCloud.rev){weekPay(c)}
    val e=vm.book.classes.find{it.course.id==at}
    HorizontalDivider(thickness=1.dp,color=webRule)
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(start=16.dp,end=12.dp,top=8.dp,bottom=8.dp).testTag("strip"),verticalAlignment=Alignment.CenterVertically){
        if(e==null)Text(if(Town.book.villages.any{it.id==at})"수업에서 뺀 마을이에요. 몬들은 그대로 살아요." else "마을을 좌우로 넘겨 보세요.",Modifier.weight(1f),fontSize=14.sp,lineHeight=20.sp,color=gray)
        else{
            val d=e.day();val b=e.bookId?.let{id->vm.reader.books.find{it.id==id}}
            Column(Modifier.weight(1f)){
                Text(if(d.done)"오늘 수업을 마쳤어요" else "오늘 목표 ${d.report.progress} / ${d.quantity}",fontSize=13.sp,lineHeight=18.sp,color=if(d.done)green else gray,fontWeight=FontWeight.SemiBold)
                Text(d.goal,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(b==null)Text("교재를 이으면 문제마다 몬을 만나요 ›",Modifier.clickable{vm.binding=e.course.id;vm.bindSheet=true}.testTag("bind-book").padding(vertical=4.dp),fontSize=13.sp,lineHeight=18.sp,color=green)
                else Text((e.guide?.let{"${it.name} · "}?:"")+"${b.title} · ${e.bookPage+1}쪽",fontSize=13.sp,lineHeight=18.sp,color=gray,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(pay.isNotEmpty())Text(pay,Modifier.clickable{vm.openMission()}.testTag("week-pay").padding(top=2.dp),fontSize=13.sp,lineHeight=18.sp,color=webAccent,fontWeight=FontWeight.SemiBold)
            }
            Spacer(Modifier.width(10.dp))
            Button({if(b!=null&&d.report.progress==0)vm.page("mission:"+e.course.id) else vm.lesson(e)},Modifier.testTag("start-lesson"),shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=green),contentPadding=PaddingValues(horizontal=16.dp,vertical=12.dp)){
                Text(if(d.done)"더 하기" else if(d.report.progress>0)"이어서" else "오늘 미션",fontSize=15.sp,fontWeight=FontWeight.Bold)
            }
        }
    }
}

internal fun sendText(c:android.content.Context,text:String){runCatching{c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,text),"초대 코드 보내기").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}}
/** 초대 코드를 받는 칸. go는 안 된 까닭을 돌려주고, 되면 빈 글을 돌려준다 */
@Composable internal fun CodeSheet(title:String,about:String,close:()->Unit,go:suspend (String)->String){
    var code by remember{mutableStateOf("")};var note by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    Sheet(title,{if(!busy)close()}){
        Muted13(about,Modifier.padding(bottom=10.dp))
        OutlinedTextField(code,{code=it.uppercase().take(12);note=""},Modifier.fillMaxWidth().testTag("code-input"),singleLine=true,placeholder={Text("예: ABCD-2345")},textStyle=androidx.compose.ui.text.TextStyle(fontSize=20.sp,letterSpacing=2.sp,color=ink))
        if(note.isNotEmpty())Text(note,Modifier.padding(top=8.dp).testTag("code-note"),fontSize=14.sp,lineHeight=20.sp,color=Color(0xFFB83424))
        Spacer(Modifier.height(14.dp))
        Btn(if(busy)"확인하고 있어요…" else "들어가기",Modifier.testTag("code-go"),enabled=!busy&&code.count{it.isLetterOrDigit()}>=8){busy=true;scope.launch{val w=go(code);busy=false;if(w.isEmpty())close() else note=w}}
    }
}

/** 마을 설정: 친구와 함께 하기, 앱을 꺼도 돌기 */
@Composable internal fun TeamSheet(vm:TutorModel){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val at=Village.course;val s=TownCloud.shares.find{it.village==at}
    var note by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var sure by remember{mutableStateOf<Friend?>(null)}
    fun act(go:suspend ()->String){if(busy)return;busy=true;note="";scope.launch{note=go();busy=false}}
    if(vm.codeSheet){CodeSheet("친구의 마을에 들어가기","친구가 보낸 8자리 코드예요. 같은 수업이 내 수업에도 생겨요.",{vm.codeSheet=false}){code->TownCloud.join(vm,code).also{if(it.isEmpty()){vm.teamSheet=false;vm.navigate(Screen.Home)}}};return}
    Sheet(Town.name(at).ifEmpty{"마을 설정"},{if(!busy)vm.teamSheet=false}){
        if(!Cloud.signedIn){Para("로그인하면 친구와 마을을 함께 키울 수 있어요.",16,24);Spacer(Modifier.height(12.dp));Btn("로그인"){vm.teamSheet=false;vm.loginSheet=true}}
        else if(s==null&&!Cloud.on("together"))Muted13("친구와 함께 하기는 잠시 쉬고 있어요.")
        else if(s==null){
            Para("친구와 함께 하기",17,25,700)
            Muted13("친구가 수업을 하면 그 몬도 이 마을에 와서 살아요. 마을에서 걷은 세금은 똑같이 나눠 가져요. 5명까지 함께할 수 있어요.",Modifier.padding(top=4.dp,bottom=12.dp))
            if(vm.book.classes.any{it.course.id==at})Btn(if(busy)"마을을 옮기고 있어요…" else "이 마을을 친구에게 열기",Modifier.testTag("team-open"),enabled=!busy){act{TownCloud.open(vm,at)}}
        }else{
            Para("초대 코드",15,22,600)
            Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                Text(shown(s.code),Modifier.weight(1f).testTag("team-code"),fontSize=26.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,color=ink,letterSpacing=2.sp)
                BoxBtn("보내기",size=14,height=42.dp){sendText(c,"쌤 마을에서 '${s.name}' 마을을 함께 키우자! 새 마을 만들기에서 초대 코드를 넣어 줘: ${shown(s.code)}")}
            }
            Para("함께하는 친구 ${s.members.size}명",17,25,700,modifier=Modifier.padding(top=14.dp,bottom=4.dp))
            s.members.forEach{f->Row(Modifier.fillMaxWidth().padding(vertical=9.dp).testTag("friend"),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){Text(f.name+(if(f.me)" (나)" else ""),fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,color=ink)
                    Text("몬 ${f.mons}마리 · "+(f.today?.let{if(it.done)"오늘 수업을 마쳤어요" else "오늘 ${it.progress} / ${it.quantity}"}?:"오늘은 아직")+(if(s.runner==f.seat)" · 이 폰이 마을을 움직여요" else if(f.here)" · 보고 있어요" else ""),fontSize=13.sp,lineHeight=19.sp,color=gray)}
                if(s.owner&&!f.me)TextButton({sure=f}){Text("내보내기",color=gray,fontSize=14.sp)}
            };Line3()}
            Actions2{if(s.owner)BoxBtn("초대 코드 바꾸기",size=14,height=42.dp){act{TownCloud.recode(s.id)}};BoxBtn("이 마을에서 나가기",Modifier.testTag("team-leave"),size=14,height=42.dp){sure=s.members.find{it.me}}}
        }
        if(note.isNotEmpty())Text(note,Modifier.padding(top=10.dp).testTag("team-note"),fontSize=14.sp,lineHeight=20.sp,color=Color(0xFFB83424))
        if(Cloud.signedIn)Text("초대 코드로 친구의 마을에 들어가기 ›",Modifier.padding(top=12.dp).clickable{vm.codeSheet=true}.testTag("team-join").padding(vertical=8.dp),fontSize=15.sp,color=green,fontWeight=FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().padding(top=14.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Para("앱을 꺼도 마을이 돌기",16,24,700);Muted13("알림이 떠 있는 동안 몬들이 계속 살아요. 배터리를 많이 쓰고, 15% 아래이거나 폰이 뜨거우면 쉬어요.")}
            Switch(Village.keep,{Village.keepOn(it);if(it&&android.os.Build.VERSION.SDK_INT>=33)(c as? android.app.Activity)?.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),41)},Modifier.testTag("keep"),colors=SwitchDefaults.colors(checkedTrackColor=green))
        }
        Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Para("기록과 표 보기",16,24,700);Muted13("몬이 무엇을 골랐는지, 시장 값과 시설을 살림에서 자세히 봐요.")}
            Switch(Village.dev,{Village.devOn(it)},Modifier.testTag("dev"),colors=SwitchDefaults.colors(checkedTrackColor=green))}
    }
    sure?.let{f->AlertDialog({sure=null},title={Heading(if(f.me)"마을에서 나갈까요?" else "${f.name}을(를) 내보낼까요?")},text={Text(if(f.me)"내 몬들은 혼자 하는 마을로 돌아와요. 함께 지은 것과 그동안 번 돈은 이 마을에 남아요." else "그 친구의 몬들도 함께 떠나요. 초대 코드가 새로 바뀌어요.")},
        confirmButton={TextButton({val seat=if(f.me)0 else f.seat;sure=null;act{TownCloud.leave(s!!.id,seat)}},Modifier.testTag("sure-go")){Text(if(f.me)"나가기" else "내보내기",color=Color(0xFFB83424))}},dismissButton={TextButton({sure=null}){Text("취소")}})}
}

/** 배터리: 쓰는 중인 팩과 여분의 팩, 세금을 팩으로 바꾸기 */
@Composable internal fun HeartSheet(vm:TutorModel){
    val b=Town.book
    Sheet("배터리",{Village.heartSheet=false}){
        Row(verticalAlignment=Alignment.CenterVertically){
            Cell(b.charge,Modifier.size(74.dp,38.dp));Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)){Text("${b.charge}%",fontSize=28.sp,lineHeight=36.sp,fontWeight=FontWeight.Bold,color=ink);Text("여분 팩 ${b.hearts}개",Modifier.testTag("heart-count"),fontSize=15.sp,lineHeight=21.sp,color=gray)}
        }
        Muted13("쌤이 질문에 답하거나 답을 채점할 때마다 줄어요. 다 쓰면 여분 팩이 저절로 들어와요.",Modifier.padding(top=8.dp))
        Row(Modifier.padding(top=18.dp).fillMaxWidth().background(Color(0xFFFFF8E6),RoundedCornerShape(16.dp)).padding(16.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){Text("걷은 세금",fontSize=14.sp,lineHeight=20.sp,color=gray);Text("${b.coins}",Modifier.testTag("coins"),fontSize=26.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,color=ink);Text("세금 ${TownBook.PACK} → 팩 1개",fontSize=14.sp,lineHeight=20.sp,color=gray)}
            Button({Town.change{it.swap()}},Modifier.testTag("swap"),enabled=b.coins>=TownBook.PACK,shape=RoundedCornerShape(12.dp),colors=ButtonDefaults.buttonColors(containerColor=green)){Text("바꾸기",fontSize=16.sp,fontWeight=FontWeight.Bold)}
        }
        Muted13(if(b.coins>=TownBook.PACK)"지금 바꿀 수 있어요." else "${TownBook.PACK-b.coins}만 더 모으면 팩 하나로 바꿀 수 있어요. 지금은 한 시간에 ${6+2*b.mons.size}쯤 모이고, 몬이 많을수록 빨라요. 하루치까지 쌓여요.",Modifier.padding(top=8.dp))
        Row(Modifier.padding(top=16.dp).fillMaxWidth().border(1.dp,webRule,RoundedCornerShape(16.dp)).padding(16.dp).testTag("plus"),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Para("구독",16,23,700);Muted13("매일 배터리 팩이 가득 차요. 부모님이 신청해요.")};Word("준비 중",14,20,600,webMuted)}
        val rows=(b.rows.map{it to "팩"}+b.taxes.map{it to "세금"}).sortedByDescending{it.first.time}.take(40)
        if(rows.isNotEmpty())Para("오간 기록",16,24,700,modifier=Modifier.padding(top=20.dp,bottom=4.dp))
        rows.forEach{(r,k)->Row(Modifier.fillMaxWidth().padding(vertical=8.dp)){Text(r.why,Modifier.weight(1f),fontSize=15.sp,lineHeight=21.sp,color=ink);Text(k+" "+(if(r.n>0)"+" else "")+r.n,fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,color=if(r.n>0)green else gray)};Line3()}
    }
}

/** 설명하기: 배운 것을 자기 말로 적는다 */
@Composable internal fun ExplainSheet(vm:TutorModel){
    val d=vm.lessonNow()?.second
    var text by remember{mutableStateOf("")}
    var note by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var ok by remember{mutableStateOf(false)}
    Sheet("오늘 배운 것 설명하기",{if(!busy)vm.explainSheet=false}){
        Para("오늘 배운 것을 친구에게 말하듯 설명해 보세요. 까닭이나 예를 하나 넣어 주세요.",16,24)
        if(d!=null)Muted13("오늘의 목표: ${d.goal}",Modifier.padding(top=4.dp,bottom=10.dp))
        if(!ok)OutlinedTextField(text,{text=it.take(1500);note=""},Modifier.fillMaxWidth().heightIn(min=130.dp).testTag("explain"),placeholder={Text("예: 기울기는 x가 1 커질 때 y가 얼마나 변하는지예요. 왜냐하면…")})
        if(note.isNotEmpty())Text(note,Modifier.fillMaxWidth().padding(top=10.dp).testTag("explain-note"),fontSize=15.sp,lineHeight=22.sp,color=if(ok)green else Color(0xFFB83424))
        Spacer(Modifier.height(14.dp))
        if(ok)Btn("닫기"){vm.explainSheet=false}
        else Btn(if(busy)"듣고 있어요…" else "다 썼어요",Modifier.testTag("explain-go"),enabled=!busy&&text.isNotBlank()){busy=true;vm.explain(text){t,good->busy=false;note=t;ok=good;if(good&&vm.finished.isNotEmpty())vm.explainSheet=false}}
    }
}

/** 오늘 수업을 마친 뒤 한 장 */
@Composable internal fun FinishSheet(vm:TutorModel){
    val row=vm.book.classes.find{e->e.days.any{it.thread==vm.finished}}
    val mons=Town.book.from(vm.finished)
    fun close(){vm.finished=""}
    Sheet("오늘 수업을 마쳤어요",::close){
        if(mons.isNotEmpty())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center){mons.takeLast(4).forEach{Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){MonPic(it.kind,Modifier.size(76.dp));Text(monName(it.kind),fontSize=15.sp,fontWeight=FontWeight.Bold,color=ink);Small(traits[traitOf(it.trait,it.id)])}}}
        Spacer(Modifier.height(12.dp))
        Detail("새로 온 몬",if(mons.isEmpty())"없음" else "${mons.size}마리");Detail("마을 땅","넓어졌어요");Detail("배터리","${Town.book.charge}% + 여분 ${Town.book.hearts}개")
        Spacer(Modifier.height(14.dp))
        Btn("마을 보기",Modifier.testTag("see-village")){close();if(vm.screen==Screen.Reader)vm.reader.close();vm.navigate(Screen.Home);row?.let{Village.look(it.course.id)}}
        Spacer(Modifier.height(8.dp));Btn("더 공부하기",kind="light"){close()}
        Spacer(Modifier.height(8.dp));Btn("용돈 조르기",Modifier.testTag("ask-money"),kind="gray"){close();if(vm.screen==Screen.Reader)vm.reader.close();vm.openMission()}
    }
}

/** 책과 수업 잇기. binding이 있으면 그 수업의 책을 고르고, 없으면 지금 편 책을 묶을 수업을 고른다 */
@Composable internal fun BindSheet(vm:TutorModel){
    val course=vm.book.classes.find{it.course.id==vm.binding}
    fun close(){vm.bindSheet=false;vm.binding=""}
    val pick=rememberBookPicker(vm){b->if(course!=null){vm.bind(course.course.id,b,0);close()}}
    if(course!=null)Sheet("수업에 쓸 책",::close){
        Muted13("책을 묶으면 수업을 열 때 이어서 볼 쪽이 바로 펴지고, 문제마다 몬을 만날 수 있어요.",Modifier.padding(bottom=8.dp))
        vm.reader.books.forEach{b->SheetRow(b.title,Modifier.testTag("bind-pick")){vm.bind(course.course.id,b);close()}}
                Spacer(Modifier.height(10.dp));Btn("내 책 파일 넣기"){pick()}
    }else{
        val b=vm.reader.book?:return
        Sheet("이 책으로 수업하기",::close){
            Para(b.title,17,25,700)
            Spacer(Modifier.height(14.dp))
            Btn("새 마을 만들기",Modifier.testTag("bind-new")){close();vm.reader.close();vm.navigate(Screen.Home);vm.page("coach:"+b.id)}
            val mine=vm.book.classes.filter{c->c.bookId==null||vm.reader.books.none{it.id==c.bookId}}
            if(mine.isNotEmpty()){
                Para("이미 있는 수업에 묶기",15,22,700,modifier=Modifier.padding(top=20.dp))
                mine.forEach{e->SheetRow(e.course.name,Modifier.testTag("bind-class")){close();vm.bind(e.course.id,b);vm.book.classes.find{it.course.id==e.course.id}?.let{vm.lesson(it,b.page)}}}
            }
        }
    }
}

// ---- 리더 안
/** 책 제목 아래 한 줄: 오늘 목표, 오늘 데려온 몬, 배터리 */
@Composable internal fun LessonBand(vm:TutorModel,r:Reader){
    val now=vm.lessonNow();val b=r.book?:return
    Row(Modifier.fillMaxWidth().background(Color(0xFFF2FAF7)).padding(start=14.dp,end=6.dp).heightIn(min=40.dp).testTag("band"),verticalAlignment=Alignment.CenterVertically){
        if(now==null||now.first.bookId!=b.id){
            Text(if(now==null)"수업에 묶으면 진도가 남고 몬을 만나요" else "이 책은 지금 수업에 묶이지 않았어요",Modifier.weight(1f),fontSize=13.sp,lineHeight=18.sp,color=gray)
            TextButton({vm.binding="";vm.bindSheet=true},Modifier.testTag("bind")){Text("수업에 묶기",color=green,fontSize=14.sp)}
        }else{
            val (_,d)=now
            val got=Town.book.from(d.thread).size
            Text(if(d.done)"오늘 수업 완료" else "오늘 ${d.report.progress} / ${d.quantity}",Modifier.testTag("goal"),fontSize=14.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,color=green)
            Spacer(Modifier.width(10.dp))
            Text(if(got>0)"오늘 데려온 몬 $got" else "문제를 누르면 풀 수 있어요",Modifier.weight(1f),fontSize=13.sp,lineHeight=18.sp,color=gray,maxLines=1)
            if(vm.canExplain())TextButton({vm.explainSheet=true},Modifier.testTag("explain-open"),contentPadding=PaddingValues(horizontal=8.dp)){Text("설명하기",color=green,fontSize=14.sp)}
            BatteryMark()
        }
    }
}
