package com.hitel.ssam

// 마을과 같은 모양의 부품: 얇은 글씨, 타일 그림, 육각 단추. 흰 칸이나 막대를 쓰지 않고 마을 위에 바로 놓는다
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

internal val moFont=FontFamily(Font(R.font.gothic_light,FontWeight.Light),Font(R.font.gothic_medium,FontWeight.Medium))
/** 흰 종이 위에 쓰는 글씨. 그림 위의 글씨는 모두 흰색이다 */
internal val moText=Color(0xFF22284E)
internal val moInk=Color.White
internal val moCream=Color.White
internal val moRust=Color(0xFFBC5236)
internal val moGold=Color(0xFFFFD45E)

@Composable internal fun Mo(text:String,size:Int,color:Color=moCream,modifier:Modifier=Modifier,bold:Boolean=false,align:TextAlign=TextAlign.Start,wide:Float=0f,lines:Int=Int.MAX_VALUE)=
    Text(text,modifier,color=if(color==moGold)Color.White else color,textAlign=align,maxLines=lines,overflow=TextOverflow.Ellipsis,style=TextStyle(fontFamily=moFont,fontWeight=if(bold||color==moGold)FontWeight.Medium else FontWeight.Light,fontSize=size.sp,lineHeight=(size*1.42f).sp,letterSpacing=wide.em,lineBreak=LineBreak.Heading,shadow=if(color.luminance()<.6f)null else Shadow(Color(0x66000000),Offset(0f,1.5f),6f)))

// 타일 그림. 66×62 칸에 그린다. f: 채움, e: 겹치는 곳은 비움, s: 선
private const val T1="M33 26l31 17-31 17L2 43z"
private const val T2="M14 36.4L2 43l31 17 31-17-12-6.6"
private val moPaths:Map<String,List<Pair<Char,String>>> =mapOf(
    "몬" to listOf('s' to T1,'s' to "M33 34l17 9.3-17 9.3-17-9.3z",'f' to "M28 12a5 5 0 1 0 10 0a5 5 0 1 0-10 0z",'f' to "M33 17l9 26c-4 4-14 4-18 0z"),
    "쌤" to listOf('s' to T1,'f' to "M15 6h36v23H37l-4 9-4-9H15z"),
    "용돈미션" to listOf('s' to T1,'f' to "M33 5l12 15-12 15-12-15z",'s' to "M21 35l12 7 12-7M21 39.5l12 7 12-7"),
    "문제집" to listOf('s' to T2,'f' to "M32 14c-5-4-11-5-17-4v26c6-1 12 0 17 4zM34 14c5-4 11-5 17-4v26c-6-1-12 0-17 4z"),
    "내 서재" to listOf('s' to T2,'f' to "M33 28l17 9-17 9-17-9zM33 7l17 9-17 9-17-9z",'s' to "M16 26.5l17 9 17-9M16 16v21M50 16v21"),
    "학교 족보" to listOf('s' to T2,'e' to "M19 5h28v35l-14 6-14-6zM25 13v2.5h16V13zM25 20v2.5h16V20zM25 27v2.5h10V27z"),
    "친구" to listOf('s' to T1,'f' to "M18.5 15a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0-9 0z",'f' to "M23 19l8 22c-4 3-12 3-16 0z",'f' to "M38.5 15a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0-9 0z",'f' to "M43 19l8 22c-4 3-12 3-16 0z"),
    "알림" to listOf('s' to T2,'f' to "M33 5a11 11 0 0 1 11 11c0 11 4 15 5 18H17c1-3 5-7 5-18A11 11 0 0 1 33 5z",'f' to "M28 37h10l-5 6z"),
    "살림" to listOf('s' to T1,'f' to "M33 31l12 6.5-12 6.5-12-6.5z",'s' to "M21 31.5l12 6.5 12-6.5M21 25.5L33 32l12-6.5M33 13l12 6.5L33 26l-12-6.5z"),
    "나의 수업" to listOf('s' to T2,'e' to "M17 12h32v26l-16 7-16-7zM22 18v14h22V18z",'f' to "M25 7h4v8h-4zM37 7h4v8h-4z"),
    "설정" to listOf('s' to T2,'s' to "M22 8v32M33 4v42M44 8v32",'f' to "M22 24l6 5-6 5-6-5zM33 12l6 5-6 5-6-5zM44 25l6 5-6 5-6-5z"),
    "계정" to listOf('s' to T2,'f' to "M25 13a8 8 0 1 0 16 0a8 8 0 1 0-16 0z",'f' to "M33 24l15 13-15 9-15-9z"),
    "학교와 반" to listOf('s' to T2,'e' to "M33 4l17 11v21l-17 9-17-9V15zM29 39V28h8v11l-4 2z"))
private val built=HashMap<String,Path>()
private fun path(d:String,even:Boolean=false)=built.getOrPut(d){webPath(d).also{if(even)it.fillType=PathFillType.EvenOdd}}
@Composable internal fun MoIcon(name:String,tint:Color,width:Dp)=Canvas(Modifier.size(width,width*62/66)){
    val k=size.width/66f
    scale(k,k,Offset.Zero){moPaths[name].orEmpty().forEach{(t,d)->if(t=='s')drawPath(path(d),tint,style=Stroke(1.4f,cap=StrokeCap.Round,join=StrokeJoin.Round)) else drawPath(path(d,t=='e'),tint)}}
}
internal val gem=webPath("M10 1l9 11-9 11-9-11z")
@Composable internal fun Gem(on:Boolean,width:Dp=17.dp,line:Color=moCream)=Canvas(Modifier.size(width,width*24/20)){val k=size.width/20f;scale(k,k,Offset.Zero){if(on)drawPath(gem,moGold);drawPath(gem,line,style=Stroke(1.5f))}}
@Composable internal fun Pips(n:Int,of:Int,width:Dp=17.dp,line:Color=moCream,modifier:Modifier=Modifier)=Row(modifier.semantics{contentDescription="$of 가운데 $n"},horizontalArrangement=Arrangement.spacedBy(width*.32f)){repeat(of.coerceAtMost(10)){Gem(it<n,width,line)}}

internal fun Modifier.tap(tag:String="",on:Boolean=true,go:()->Unit)=this.clickable(enabled=on,onClick=go).then(if(tag.isEmpty())Modifier else Modifier.testTag(tag))
@Composable internal fun MoTile(name:String,tint:Color=moCream,width:Dp=74.dp,label:Int=16,dot:Boolean=false,tag:String="tile-$name",title:String=name,go:()->Unit)=Column(Modifier.tap(tag,go=go).padding(horizontal=6.dp,vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Box{MoIcon(name,tint,width);if(dot)Box(Modifier.align(Alignment.TopEnd).padding(end=6.dp)){Gem(true,10.dp,Color.Transparent)}}
    Mo(title,label,tint,Modifier.padding(top=5.dp),align=TextAlign.Center)
}
private val hexa=GenericShape{s,_->val a=s.height*.32f;moveTo(a,0f);lineTo(s.width-a,0f);lineTo(s.width,s.height/2);lineTo(s.width-a,s.height);lineTo(a,s.height);lineTo(0f,s.height/2);close()}
/** 한 화면에 하나만 두는 큰 단추 */
@Composable internal fun MoGo(label:String,modifier:Modifier=Modifier,on:Boolean=true,go:()->Unit)=Box(modifier.fillMaxWidth().heightIn(min=56.dp).alpha(if(on)1f else .45f).clip(hexa).background(moRust).clickable(enabled=on,onClick=go).padding(horizontal=26.dp,vertical=12.dp),contentAlignment=Alignment.Center){Mo(label,18,bold=true,align=TextAlign.Center)}
/** 밑줄 단추 */
@Composable internal fun MoLink(label:String,modifier:Modifier=Modifier,color:Color=moCream,size:Int=17,go:()->Unit)=Box(modifier.heightIn(min=48.dp).clickable(onClick=go).padding(horizontal=6.dp),contentAlignment=Alignment.Center){
    Mo(label,size,color,Modifier.drawBehind{drawLine(color,Offset(0f,this.size.height),Offset(this.size.width,this.size.height),1.2.dp.toPx())}.padding(bottom=2.dp),bold=true)}
/** 고르는 줄 */
@Composable internal fun MoPick(title:String,sub:String="",tail:String="",on:Boolean=false,modifier:Modifier=Modifier,go:()->Unit)=Row(modifier.fillMaxWidth().background(if(on)Color(0x33FFFAF0) else Color(0x14FFFAF0)).then(if(on)Modifier.border(1.2.dp,moCream) else Modifier).clickable(onClick=go).padding(horizontal=16.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Mo(title,18,bold=true);if(sub.isNotEmpty())Mo(sub,15)}
    if(tail.isNotEmpty())Mo(tail,16,modifier=Modifier.padding(start=12.dp),bold=true)
}
/** 마을 위에 덮이는 화면. 뒤의 마을이 비쳐 보인다 */
@Composable internal fun MoPage(title:String,close:()->Unit,tag:String="mo",exit:String="마을로 돌아가기",pic:String="shop",foot:@Composable ColumnScope.()->Unit={},body:@Composable ColumnScope.()->Unit){
    BackHandler{close()}
    Box(Modifier.fillMaxSize().pointerInput(Unit){detectTapGestures{}}){
    val deep=deepOf(pic);Scenery(pic,true);Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(deep.copy(alpha=.62f),deep.copy(alpha=.8f),deep.copy(alpha=.94f)))))
    Column(Modifier.fillMaxSize().safeDrawingPadding().testTag(tag),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.weight(1f).widthIn(max=520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Mo(title,28,modifier=Modifier.padding(top=34.dp,bottom=22.dp).semantics{heading()},align=TextAlign.Center,wide=if(title.length<=6).18f else 0f)
            body();Spacer(Modifier.height(20.dp))
        }
        Column(Modifier.widthIn(max=520.dp).fillMaxWidth().padding(horizontal=24.dp).padding(bottom=14.dp),horizontalAlignment=Alignment.CenterHorizontally){foot();if(exit.isNotEmpty())MoLink(exit,Modifier.testTag("mo-close"),go=close)}
    }}
}
internal fun won9(n:Int)="%,d원".format(n)
