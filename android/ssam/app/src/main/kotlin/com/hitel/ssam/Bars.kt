package com.hitel.ssam

// 첫 화면, 수업, 쌤 대화가 함께 쓰는 줄: 위의 아이콘 줄, 아래의 메뉴 줄, 입력창 안의 동그란 단추
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

/** 대화 화면에서 별 모양 쌤을 뜻하는 번호 */
internal const val STAR=9
/** 아이콘 줄과 입력창의 선 색. 그림 위에서는 흰색, 흰 수업 화면에서는 진한 남색 */
internal val LocalPen=staticCompositionLocalOf{Color.White}
/** 가르치는 이의 얼굴. 마을 쌤은 캐릭터, 첫 화면의 쌤은 별 */
@Composable internal fun Face(k:Int,modifier:Modifier=Modifier){if(k in 0..4)WhoPic(k,modifier) else Image(painterResource(R.drawable.ssam_buddy),"쌤",modifier)}

private fun DrawScope.pen(w:Float=1.8f)=Stroke(w.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round)
private val soft9=Color(0x40FFFFFF)

// ---- 입력창 안의 동그라미
@Composable internal fun PlusDot(tag:String,say:String,on:Boolean=true,go:()->Unit)=Dot(tag,say,on,go){pen9,soft9->drawCircle(soft9);val h=size.width*.2f;val w=1.8.dp.toPx();drawLine(pen9,center-Offset(h,0f),center+Offset(h,0f),w,StrokeCap.Round);drawLine(pen9,center-Offset(0f,h),center+Offset(0f,h),w,StrokeCap.Round)}
@Composable internal fun MicDot(tag:String,say:String,hearing:Boolean=false,on:Boolean=true,go:()->Unit)=Dot(tag,say,on,go){pen0,soft9->val pen9=if(hearing)Color.White else pen0
    drawCircle(if(hearing)Color(0xFFD2533F) else soft9);val w=1.7.dp.toPx();val s=size.width
    drawRoundRect(pen9,Offset(s*.42f,s*.26f),Size(s*.16f,s*.28f),CornerRadius(s*.08f),style=Stroke(w));drawArc(pen9,0f,180f,false,Offset(s*.34f,s*.34f),Size(s*.32f,s*.28f),style=Stroke(w,cap=StrokeCap.Round));drawLine(pen9,Offset(s*.5f,s*.62f),Offset(s*.5f,s*.72f),w,StrokeCap.Round)}
/** 흰 동그라미. 글이 없으면 소리 물결, 있으면 화살표, 대답하는 중이면 네모 */
@Composable internal fun GoDot(tag:String,say:String,mode:Int,on:Boolean=true,go:()->Unit)=Dot(tag,say,on,go){pen9,_->
    drawCircle(pen9);val w=2.dp.toPx();val s=size.width;val c=if(pen9==Color.White)Color(0xFF1D5562) else Color.White
    when(mode){
        0->listOf(.12f,.3f,.2f,.34f,.14f).forEachIndexed{i,h->val x=s*(.3f+i*.1f);drawLine(c,Offset(x,s*(.5f-h/2)),Offset(x,s*(.5f+h/2)),w,StrokeCap.Round)}
        1->{drawLine(c,Offset(s*.5f,s*.3f),Offset(s*.5f,s*.7f),w,StrokeCap.Round);drawPath(Path().apply{moveTo(s*.34f,s*.46f);lineTo(s*.5f,s*.3f);lineTo(s*.66f,s*.46f)},c,style=pen(2f))}
        else->drawRoundRect(c,Offset(s*.36f,s*.36f),Size(s*.28f,s*.28f),CornerRadius(s*.05f))
    }}
@Composable private fun Dot(tag:String,say:String,on:Boolean,go:()->Unit,draw:DrawScope.(Color,Color)->Unit)=Box(Modifier.size(44.dp).clip(CircleShape).clickable(enabled=on,onClick=go).testTag(tag).semantics{contentDescription=say},contentAlignment=Alignment.Center){val p=LocalPen.current;Canvas(Modifier.size(38.dp)){draw(p,if(p==Color.White)soft9 else Color(0xFFE7E9F4))}}
/** 뒤의 그림이 비치는 투명한 입력창의 모양. 까맣지 않다 */
internal val barShape=RoundedCornerShape(28.dp)
/** 흰 화면의 입력창. 옅은 회색에 얇은 선 */
internal fun Modifier.cloud()=clip(barShape).background(Color(0xFFF5F6FB)).border(1.2.dp,Color(0xFFCDD1E4),barShape)
internal fun Modifier.glass()=clip(barShape).background(Color(0x38FFFFFF)).border(1.2.dp,Color(0xCCFFFFFF),barShape)

// ---- 위의 줄: 메뉴, 배터리, 몬, 용돈
@Composable internal fun TopRow(vm:TutorModel)=Row(Modifier.fillMaxWidth().height(54.dp).padding(start=8.dp,end=6.dp),verticalAlignment=Alignment.CenterVertically){MenuSpot(vm);Spacer(Modifier.weight(1f));Status9(vm)}
@Composable internal fun MenuSpot(vm:TutorModel){val ink9=LocalPen.current
        Spot9("menu","메뉴",{vm.mo="menu"}){Canvas(Modifier.size(24.dp)){val w=2.dp.toPx();drawLine(ink9,Offset(size.width*.04f,size.height*.32f),Offset(size.width*.96f,size.height*.32f),w,StrokeCap.Round);drawLine(ink9,Offset(size.width*.04f,size.height*.68f),Offset(size.width*.6f,size.height*.68f),w,StrokeCap.Round)};if(vm.unread>0)Box(Modifier.align(Alignment.TopEnd).padding(9.dp)){Gem(true,10.dp,Color.Transparent)}}
}
/** 배터리, 몬, 용돈 */
@Composable internal fun RowScope.Status9(vm:TutorModel){
    val b=Town.book;val ink9=LocalPen.current
        Spot9("hearts","배터리 ${b.charge}%, 여분 팩 ${b.hearts}개",{Village.heartSheet=true}){
            Canvas(Modifier.size(34.dp)){val w=3.dp.toPx();val o=Offset(w/2,w/2);val z=Size(size.width-w,size.height-w);drawArc(ink9.copy(alpha=.3f),0f,360f,false,o,z,style=Stroke(w));drawArc(ink9,-90f,3.6f*b.charge.coerceIn(0,100),false,o,z,style=Stroke(w,cap=StrokeCap.Round))}
            androidx.compose.material3.Text("${b.charge}",color=ink9,style=androidx.compose.ui.text.TextStyle(fontFamily=moFont,fontWeight=androidx.compose.ui.text.font.FontWeight.Medium,fontSize=(if(b.charge>99)11 else 13).sp))}
        Spot9("my-mons","내 몬 ${b.mons.size}마리",{vm.mo="mons"}){
            Canvas(Modifier.size(30.dp)){val s=size.width;val p=pen()
                drawPath(Path().apply{moveTo(s*.5f,s*.06f);lineTo(s*.35f,s*.27f);lineTo(s*.65f,s*.27f);close()},ink9,style=p);drawCircle(ink9,s*.115f,Offset(s*.5f,s*.4f),style=p)
                drawPath(Path().apply{moveTo(s*.4f,s*.53f);cubicTo(s*.27f,s*.62f,s*.26f,s*.8f,s*.24f,s*.93f);lineTo(s*.76f,s*.93f);cubicTo(s*.74f,s*.8f,s*.73f,s*.62f,s*.6f,s*.53f)},ink9,style=p)}
            if(b.offers.isNotEmpty())Box(Modifier.align(Alignment.TopEnd).padding(9.dp)){Gem(true,10.dp,Color.Transparent)}}
        Spot9("my-money","받은 용돈 ${won9(Quests.received)}",{vm.mo="money"}){
            Canvas(Modifier.size(30.dp)){val s=size.width;val p=pen();drawCircle(ink9,s*.44f,style=p);drawPath(Path().apply{moveTo(s*.28f,s*.36f);lineTo(s*.39f,s*.66f);lineTo(s*.5f,s*.4f);lineTo(s*.61f,s*.66f);lineTo(s*.72f,s*.36f);moveTo(s*.25f,s*.5f);lineTo(s*.75f,s*.5f)},ink9,style=pen(1.6f))}
            if(Quests.owed.isNotEmpty())Box(Modifier.align(Alignment.TopEnd).padding(9.dp)){Gem(true,10.dp,Color.Transparent)}}
}
@Composable private fun Spot9(tag:String,say:String,go:()->Unit,body:@Composable BoxScope.()->Unit)=Box(Modifier.size(50.dp).clip(CircleShape).clickable(onClick=go).testTag(tag).semantics{contentDescription=say},contentAlignment=Alignment.Center,content=body)

/** 마을을 뜻하는 상자 그림 */
private fun DrawScope.cube9(s:Float,ink9:Color){
            fun face(a:Float,b:Float,c:Float,d:Float,e:Float,f:Float,g:Float,h:Float,k:Float)=drawPath(Path().apply{moveTo(s*a,s*b);lineTo(s*c,s*d);lineTo(s*e,s*f);lineTo(s*g,s*h);close()},ink9.copy(alpha=k))
            face(.5f,.06f,.84f,.24f,.5f,.42f,.16f,.24f,1f);face(.16f,.29f,.47f,.46f,.47f,.92f,.16f,.74f,.92f);face(.84f,.29f,.53f,.46f,.53f,.92f,.84f,.74f,.66f)
}
/** 홈으로 가는 단추. 집 그림과 글자를 함께 쓴다 */
@Composable internal fun HomeSpot(tag:String,color:Color,modifier:Modifier=Modifier,go:()->Unit)=Column(modifier.size(48.dp,52.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick=go).testTag(tag).semantics(true){contentDescription="홈으로 가기"},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    Canvas(Modifier.size(23.dp)){val s=size.width;val p=pen(2f)
        drawPath(Path().apply{moveTo(s*.06f,s*.5f);lineTo(s*.5f,s*.1f);lineTo(s*.94f,s*.5f)},color,style=p)
        drawPath(Path().apply{moveTo(s*.2f,s*.42f);lineTo(s*.2f,s*.92f);lineTo(s*.8f,s*.92f);lineTo(s*.8f,s*.42f)},color,style=p)
        drawPath(Path().apply{moveTo(s*.42f,s*.92f);lineTo(s*.42f,s*.64f);lineTo(s*.58f,s*.64f);lineTo(s*.58f,s*.92f)},color,style=p)}
    Mo("홈",13,color,bold=true,lines=1)
}
/** 강의와 마을을 오가는 두 칸. 두 화면에서 같은 모양이고, 지금 있는 쪽이 진하다 */
@Composable internal fun Switch9(face:Int,village:Boolean,go:(Boolean)->Unit){
    val dark=Color(0xFF22284E)
    @Composable fun Half(name:String,tag:String,on:Boolean,to:Boolean,pic:@Composable ()->Unit)=Row(Modifier.clip(CircleShape).background(if(!on)Color.Transparent else if(village)Color.White else dark).clickable(enabled=!on){go(to)}.testTag(tag).semantics{contentDescription=name+"로 가기";selected=on}.height(42.dp).padding(start=4.dp,end=11.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFDDEBE4)),contentAlignment=Alignment.Center){pic()}
        Mo(name,16,if(on!=village)Color.White else dark,Modifier.padding(start=5.dp),bold=true,lines=1)}
    Row(Modifier.clip(CircleShape).background(if(village)Color(0xC40B2A30) else Color(0xFFE7E9F6)).padding(3.dp).testTag("switch"),verticalAlignment=Alignment.CenterVertically){
        Half("강의","to-talk",!village,false){Face(face,Modifier.size(29.dp))}
        Half("마을","nest",village,true){SubPic("village",Modifier.fillMaxSize())}
    }
}
/** 강의 화면의 배터리, 몬, 용돈. 무엇인지 알 수 있게 그림과 숫자를 함께 쓴다 */
@Composable internal fun Status10(vm:TutorModel,modifier:Modifier=Modifier){
    val b=Town.book;val ink9=LocalPen.current
    @Composable fun One(tag:String,say:String,mark:Boolean,go:()->Unit,body:@Composable RowScope.()->Unit)=Box(Modifier.clip(CircleShape).clickable(onClick=go).testTag(tag).semantics{contentDescription=say}){
        Row(Modifier.height(44.dp).padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically,content=body)
        if(mark)Box(Modifier.align(Alignment.TopEnd).padding(top=5.dp)){Gem(true,9.dp,Color.Transparent)}}
    Row(modifier.clip(CircleShape).background(Color(0xF0FFFFFF)).padding(horizontal=3.dp).testTag("float"),verticalAlignment=Alignment.CenterVertically){
        One("hearts","배터리 ${b.charge}%, 여분 팩 ${b.hearts}개",false,{Village.heartSheet=true}){Cell(b.charge,Modifier.size(26.dp,14.dp));Mo("${b.charge}%",14,ink9,Modifier.padding(start=4.dp),bold=true,lines=1)}
        One("my-mons","내 몬 ${b.mons.size}마리",b.offers.isNotEmpty(),{vm.mo="mons"}){MonPic(b.mons.lastOrNull()?.kind?:0,Modifier.size(22.dp));Mo("${b.mons.size}",14,ink9,Modifier.padding(start=2.dp),bold=true,lines=1)}
        One("my-money","받은 용돈 ${won9(Quests.received)}",Quests.owed.isNotEmpty(),{vm.mo="money"}){Mo("₩ "+"%,d".format(Quests.received),14,ink9,bold=true,lines=1)}
    }
}

// ---- 맨 아래의 줄: 마을, 내 미션, 내 서재, 친구
@Composable internal fun NavRow(vm:TutorModel,village:String="nav-village",say:String="마을",go:()->Unit){
    if(WindowInsets.ime.getBottom(LocalDensity.current)>0)return
    val ink9=LocalPen.current
    Row(Modifier.fillMaxWidth().padding(horizontal=26.dp).padding(bottom=6.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        Nav9(village,say,true,go){s->
            cube9(s,ink9)}
        Nav9("nav-quests","내 미션",false,{vm.mo="quests"}){s->drawPath(Path().apply{moveTo(s*.06f,s*.9f);lineTo(s*.32f,s*.9f);lineTo(s*.32f,s*.7f);lineTo(s*.52f,s*.7f);lineTo(s*.52f,s*.5f);lineTo(s*.72f,s*.5f);lineTo(s*.72f,s*.08f);lineTo(s*.95f,s*.17f);lineTo(s*.72f,s*.27f);moveTo(s*.72f,s*.5f);lineTo(s*.72f,s*.9f);lineTo(s*.32f,s*.9f)},ink9,style=pen())}
        Nav9("nav-shelf","내 서재",false,{vm.openLearning("library")}){s->val p=pen();drawRect(ink9,Offset(s*.08f,s*.14f),Size(s*.2f,s*.74f),style=p);drawRect(ink9,Offset(s*.28f,s*.14f),Size(s*.2f,s*.74f),style=p);rotate(-14f,Offset(s*.72f,s*.5f)){drawRect(ink9,Offset(s*.6f,s*.14f),Size(s*.21f,s*.74f),style=p)};drawLine(ink9,Offset(s*.1f,s*.32f),Offset(s*.47f,s*.32f),1.6.dp.toPx())}
        Nav9("nav-friends","친구",false,{vm.mo="friends"}){s->val p=pen();drawCircle(ink9,s*.16f,Offset(s*.38f,s*.3f),style=p);drawPath(Path().apply{moveTo(s*.08f,s*.88f);cubicTo(s*.08f,s*.62f,s*.2f,s*.56f,s*.38f,s*.56f);cubicTo(s*.56f,s*.56f,s*.68f,s*.62f,s*.68f,s*.88f);close()},ink9,style=p);drawArc(ink9,-80f,170f,false,Offset(s*.52f,s*.16f),Size(s*.28f,s*.28f),style=p);drawPath(Path().apply{moveTo(s*.76f,s*.58f);cubicTo(s*.9f,s*.62f,s*.94f,s*.74f,s*.94f,s*.86f)},ink9,style=p)}
    }
}
@Composable private fun Nav9(tag:String,say:String,on:Boolean,go:()->Unit,draw:DrawScope.(Float)->Unit)=Box(Modifier.size(70.dp,48.dp).clip(CircleShape).clickable(onClick=go).testTag(tag).semantics{contentDescription=say;selected=on},contentAlignment=Alignment.Center){
    if(on)Box(Modifier.size(68.dp,42.dp).clip(CircleShape).background(LocalPen.current.let{if(it==Color.White)soft9 else Color(0xFFE7E9F4)}).border(1.dp,LocalPen.current.copy(alpha=if(LocalPen.current==Color.White).6f else .12f),CircleShape));Canvas(Modifier.size(25.dp)){draw(size.width)}}
