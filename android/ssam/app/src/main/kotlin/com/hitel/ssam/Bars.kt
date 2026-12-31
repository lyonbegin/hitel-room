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
@Composable private fun Dot(tag:String,say:String,on:Boolean,go:()->Unit,draw:DrawScope.(Color,Color)->Unit)=Box(Modifier.size(38.dp).clip(CircleShape).clickable(enabled=on,onClick=go).testTag(tag).semantics{contentDescription=say},contentAlignment=Alignment.Center){val p=LocalPen.current;Canvas(Modifier.size(34.dp)){draw(p,if(p==Color.White)soft9 else Color(0xFFF1F2F7))}}
/** 뒤의 그림이 비치는 투명한 입력창의 모양. 까맣지 않다 */
internal val barShape=RoundedCornerShape(28.dp)
/** 흰 화면의 입력창. 옅은 회색에 얇은 선 */
internal fun Modifier.cloud()=shadow(2.dp,barShape,ambientColor=Color(0x3322284E),spotColor=Color(0x3322284E)).clip(barShape).background(Color.White).border(1.dp,Color(0xFFE1E3EC),barShape)
internal fun Modifier.glass()=clip(barShape).background(Color(0x38FFFFFF)).border(1.dp,Color(0xB3FFFFFF),barShape)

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

/** 집 그림 */
private fun DrawScope.house9(s:Float,color:Color){val p=pen(1.9f)
    drawPath(Path().apply{moveTo(s*.06f,s*.5f);lineTo(s*.5f,s*.1f);lineTo(s*.94f,s*.5f)},color,style=p)
    drawPath(Path().apply{moveTo(s*.2f,s*.42f);lineTo(s*.2f,s*.92f);lineTo(s*.8f,s*.92f);lineTo(s*.8f,s*.42f)},color,style=p)
    drawPath(Path().apply{moveTo(s*.42f,s*.92f);lineTo(s*.42f,s*.64f);lineTo(s*.58f,s*.64f);lineTo(s*.58f,s*.92f)},color,style=p)}
/** 홈으로 가는 단추. 집 그림과 글자를 함께 쓴다 */
@Composable internal fun HomeSpot(tag:String,color:Color,modifier:Modifier=Modifier,go:()->Unit)=Column(modifier.size(48.dp,52.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick=go).testTag(tag).semantics(true){contentDescription="홈으로 가기"},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
    Canvas(Modifier.size(23.dp)){house9(size.width,color)}
    Mo("홈",13,color,bold=true,lines=1)
}
/** 강의와 마을을 오가는 두 칸. 두 화면에서 같은 모양이고, 지금 있는 쪽이 진하다 */
@Composable internal fun Switch9(face:Int,village:Boolean,go:(Boolean)->Unit){
    @Composable fun Half(name:String,tag:String,on:Boolean,to:Boolean,pic:@Composable ()->Unit)=Row(Modifier.then(if(on)Modifier.shadow(1.5.dp,CircleShape,ambientColor=Color(0x4D22284E),spotColor=Color(0x4D22284E)) else Modifier).clip(CircleShape).background(if(on)Color.White else Color.Transparent).clickable(enabled=!on){go(to)}.testTag(tag).semantics{contentDescription=name+"로 가기";selected=on}.height(28.dp).padding(start=3.dp,end=11.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFDDEBE4)),contentAlignment=Alignment.Center){pic()}
        Mo(name,14,if(on)moText else if(village)Color.White else Color(0xFF6A6F88),Modifier.padding(start=5.dp),bold=true,lines=1)}
    Row(Modifier.height(34.dp).clip(CircleShape).background(if(village)Color(0x99102A30) else Color(0xFFEEEFF4)).padding(3.dp).testTag("switch"),verticalAlignment=Alignment.CenterVertically){
        Half("강의","to-talk",!village,false){Face(face,Modifier.size(20.dp))}
        Half("마을","nest",village,true){SubPic("village",Modifier.fillMaxSize())}
    }
}
/** 강의 화면의 배터리. 그림만 두고, 누르면 자세히 나온다 */
@Composable internal fun BatterySpot()=Box(Modifier.size(37.dp,44.dp).clip(RoundedCornerShape(12.dp)).clickable{Village.heartSheet=true}.testTag("hearts").semantics{contentDescription="배터리 ${Town.book.charge}%, 여분 팩 ${Town.book.hearts}개"},contentAlignment=Alignment.Center){
    val n=Town.book.charge.coerceIn(0,100);val line=moText.copy(alpha=.45f)
    Canvas(Modifier.size(25.dp,12.dp)){val u=size.height/12f
        drawRoundRect(line,Offset(.7f*u,.7f*u),Size(21f*u,10.6f*u),CornerRadius(3.4f*u),style=Stroke(1.3f*u))
        drawLine(line,Offset(23.6f*u,4.3f*u),Offset(23.6f*u,7.7f*u),1.5f*u,StrokeCap.Round)
        if(n>0)drawRoundRect(if(n>=40)Color(0xFF2E8B62) else if(n>=15)Color(0xFFE59B1A) else heartRed,Offset(2.4f*u,2.4f*u),Size((17.6f*n/100f).coerceAtLeast(2f)*u,7.2f*u),CornerRadius(2f*u))}
}
/** 강의 화면의 메뉴. 선이 가늘고 오른쪽 끝에 맞춘다 */
@Composable internal fun MenuThin(vm:TutorModel)=Box(Modifier.size(44.dp).clip(CircleShape).clickable{vm.mo="menu"}.testTag("menu").semantics{contentDescription=if(vm.unread>0)"메뉴, 새 알림 있음" else "메뉴"},contentAlignment=Alignment.Center){
    Canvas(Modifier.size(20.dp)){val u=size.width/20f;drawLine(moText,Offset(1.5f*u,6.4f*u),Offset(18.5f*u,6.4f*u),1.7f*u,StrokeCap.Round);drawLine(moText,Offset(7.5f*u,13.6f*u),Offset(18.5f*u,13.6f*u),1.7f*u,StrokeCap.Round)
        if(vm.unread>0){drawCircle(Color.White,4.4f*u,Offset(18.5f*u,3.2f*u));drawCircle(Color(0xFFE59B1A),3f*u,Offset(18.5f*u,3.2f*u))}}
}

// ---- 입력칸 아래의 작은 메뉴 줄: 홈, 내 미션, 내 서재, 친구
private fun shape9(d:String)=androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath()
private val navShapes=listOf(
    "M12 2.6L2.9 10.4C2.4 10.8 2.7 11.6 3.3 11.6L4.6 11.6L4.6 20C4.6 20.9 5.3 21.6 6.2 21.6L9.6 21.6L9.6 16.2C9.6 15.6 10 15.2 10.6 15.2L13.4 15.2C14 15.2 14.4 15.6 14.4 16.2L14.4 21.6L17.8 21.6C18.7 21.6 19.4 20.9 19.4 20L19.4 11.6L20.7 11.6C21.3 11.6 21.6 10.8 21.1 10.4Z",
    "M5.2 2.6C5.8 2.6 6.3 3.1 6.3 3.7L6.3 4.2L18.2 4.2C19.1 4.2 19.6 5.2 19 5.9L16.4 9.2L19 12.5C19.6 13.2 19.1 14.2 18.2 14.2L6.3 14.2L6.3 20.3C6.3 20.9 5.8 21.4 5.2 21.4C4.6 21.4 4.1 20.9 4.1 20.3L4.1 3.7C4.1 3.1 4.6 2.6 5.2 2.6Z",
    "M3.6 3.4L6.8 3.4C7.4 3.4 7.8 3.8 7.8 4.4L7.8 19.6C7.8 20.2 7.4 20.6 6.8 20.6L3.6 20.6C3 20.6 2.6 20.2 2.6 19.6L2.6 4.4C2.6 3.8 3 3.4 3.6 3.4Z M10 3.4L13.2 3.4C13.8 3.4 14.2 3.8 14.2 4.4L14.2 19.6C14.2 20.2 13.8 20.6 13.2 20.6L10 20.6C9.4 20.6 9 20.2 9 19.6L9 4.4C9 3.8 9.4 3.4 10 3.4Z M16.1 5.2L18.7 4.5C19.2 4.4 19.8 4.7 19.9 5.2L23.3 18.4C23.4 18.9 23.1 19.5 22.6 19.6L20 20.3C19.5 20.4 18.9 20.1 18.8 19.6L15.4 6.4C15.3 5.9 15.6 5.3 16.1 5.2Z",
    "M8.6 13.6C4.6 13.6 1.6 16 1.6 19.2C1.6 20.1 2.3 20.8 3.2 20.8L14 20.8C14.9 20.8 15.6 20.1 15.6 19.2C15.6 16 12.6 13.6 8.6 13.6Z M16.6 13.4C18.2 14.7 19.3 16.6 19.3 19.2C19.3 19.8 19.2 20.3 19 20.8L21 20.8C21.9 20.8 22.6 20.1 22.6 19.2C22.6 16.1 20 13.7 16.6 13.4Z").map{d->lazy{shape9(d)}}
/** 채운 작은 그림 넷. 지금 있는 곳만 진하고 뒤에 옅은 바탕이 있다. 글을 적는 동안에는 자리를 비운다 */
@Composable internal fun NavRow(vm:TutorModel,home:Boolean,pose:Int=0){
    if(WindowInsets.ime.getBottom(LocalDensity.current)>0)return
    val dark=LocalPen.current==Color.White
    @Composable fun One(k:Int,tag:String,say:String,on:Boolean,go:()->Unit)=Box(Modifier.size(58.dp,36.dp).clip(CircleShape).background(if(!on)Color.Transparent else if(dark)Color(0x40FFFFFF) else Color(0xFFEEEFF4)).clickable(onClick=go).testTag(tag).semantics{contentDescription=say;selected=on},contentAlignment=Alignment.Center){
        val c=if(dark)Color.White.copy(alpha=if(on)1f else .8f) else if(on)moText else Color(0xFF8E92A6)
        Canvas(Modifier.size(21.dp)){val u=size.width/24f;scale(u,u,Offset.Zero){drawPath(navShapes[k].value,c)
            if(k==3){drawCircle(c,4.1f,Offset(8.6f,7.6f));clipRect(13.6f,0f,24f,13f){drawCircle(c,3.7f,Offset(15.6f,7.7f))}}}}}
    Row(Modifier.fillMaxWidth().padding(horizontal=if(home)26.dp else 8.dp).padding(top=5.dp,bottom=4.dp),horizontalArrangement=Arrangement.SpaceAround,verticalAlignment=Alignment.CenterVertically){
        // 대화 화면에서는 홈 앞에 움직이는 캐릭터가 지금 상태를 보여 준다
        if(!home)Buddy(pose,34)
        One(0,"nav-village","홈",home){vm.mo="";if(!home)vm.navigate(Screen.Home)}
        One(1,"nav-quests","내 미션",false){vm.mo="quests"}
        One(2,"nav-shelf","내 서재",false){vm.openLearning("library")}
        One(3,"nav-friends","친구",false){vm.mo="friends"}
    }
}
