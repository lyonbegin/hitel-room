package com.hitel.ssam

// 웹(home-review/weekly: style.css, main-theme.css)의 색·글꼴·부품을 값 그대로 옮긴 공통 코드.
// 웹의 CSS 1px = 1dp.
import android.content.res.Resources
import android.graphics.fonts.FontStyle
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.*

internal val webAccent=Color(0xFF5055B1)
internal val webInk=Color(0xFF171717)
internal val webMuted=Color(0xFF626262)
internal val webRule=Color(0xFFE5E5E5)
internal val webTint=Color(0xFFEDF6F2)
internal val webSoft=Color(0xFFF5F5F5)
internal val webEdge=Color(0xFFC8C8C8)

// 웹과 같은 글꼴: 영문·숫자는 Roboto, 한글은 Noto Sans KR
@RequiresApi(29)
private fun mixed(res:Resources,weight:Int):android.graphics.Typeface{
    fun family(id:Int)=android.graphics.fonts.FontFamily.Builder(
        android.graphics.fonts.Font.Builder(res,id).setFontVariationSettings("'wght' $weight").setWeight(weight).build()).build()
    return android.graphics.Typeface.CustomFallbackBuilder(family(R.font.roboto)).addCustomFallback(family(R.font.noto_sans_kr))
        .setStyle(FontStyle(weight,FontStyle.FONT_SLANT_UPRIGHT)).setSystemFallback("sans-serif").build()
}

private val cache=HashMap<Int,FontFamily>()

@OptIn(ExperimentalTextApi::class)
private fun family(res:Resources,weight:Int)=cache.getOrPut(weight){
    if(Build.VERSION.SDK_INT>=29)FontFamily(Typeface(mixed(res,weight)))
    else FontFamily(Font(R.font.noto_sans_kr,FontWeight(weight),variationSettings=FontVariation.Settings(FontVariation.weight(weight))))
}

@Composable internal fun webStyle(size:Int,line:Int,weight:Int,color:Color):TextStyle{
    val res=LocalContext.current.resources
    return TextStyle(color=color,fontSize=size.sp,lineHeight=line.sp,fontWeight=FontWeight(weight),fontFamily=family(res,weight),
        fontSynthesis=FontSynthesis.None,letterSpacing=(-0.01).em,localeList=androidx.compose.ui.text.intl.LocaleList("ko-KR"),platformStyle=PlatformTextStyle(includeFontPadding=false),
        lineHeightStyle=LineHeightStyle(LineHeightStyle.Alignment.Center,LineHeightStyle.Trim.None))
}
@Composable internal fun Word(text:String,size:Int,line:Int,weight:Int=400,color:Color=webInk,modifier:Modifier=Modifier){
    Text(text,modifier,style=webStyle(size,line,weight,color),softWrap=false)
}

// 선 아이콘: 웹의 path를 그대로 쓴다
private val paths=mapOf(
    "home" to "M2 11 12 2l10 9M5 10v11h14V10",
    "bag" to "M3 7h18v14H3zM8 7V3h8v4",
    "group" to "M2 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M2 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0",
    "coin" to "M2 12a10 10 0 1 0 20 0 10 10 0 0 0-20 0M6 8l3 9 3-8 3 8 3-9M6 12h12",
    "search" to "M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0M16 16l5 5",
    "help" to "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M9 9a3 3 0 1 1 4 3q-1 .5-1 2M12 17v.3",
    "plus" to "M5 12h14M12 5v14",
    "key" to "M14 11h.1M10 14a6 6 0 1 1 4 2l-2 2H9v3H3v-3l6-6",
    "chart" to "M3 11l6-5 5 2 7-6m-5 0h5v5M4 19v2m7-6v6m8-10v10",
    "book" to "M2 4Q7 2 12 5Q17 2 22 4V20Q17 18 12 21Q7 18 2 20ZM12 5v16",
    "chev" to "M9 6l6 6-6 6",
    "close" to "M6 6l12 12M6 18 18 6",
    "back" to "M15 5l-7 7 7 7",
    "menu" to "M4 6h16M4 12h16M4 18h16",
    "people" to "M12 13a5 5 0 1 0-5 0M2 21a7.5 7.5 0 0 1 15 0M16 3q7 4 2 10q4 2 4 8",
    "wallet" to "M20 8V4H5a2 2 0 0 0 0 4h16v13H5a2 2 0 0 1-2-2V6m19 7h-6v4h6z",
    "calendar" to "M4 5h16v16H4ZM8 3v4m8-4v4M4 10h16M8 15h2m4 0h2",
    "edit" to "M4 16 17 3l4 4L8 20l-5 1ZM14 6l4 4",
    "ok" to "M5 12l5 5 9-10")

internal fun webPath(data:String)=PathParser().parsePathString(data).toPath()

@Composable internal fun Glyph(name:String,color:Color,size:Dp=22.dp){
    val p=remember(name){webPath(paths.getValue(name))}
    Canvas(Modifier.size(size)){val k=this.size.width/24f;scale(k,k,Offset.Zero){drawPath(p,color,style=Stroke(1.6f,cap=StrokeCap.Round,join=StrokeJoin.Round))}}
}

private val body=webPath("M9 35Q5 9 27 13Q38 17 46 12Q70 1 71 29Q71 38 78 45Q89 66 63 69Q55 69 49 80Q40 92 29 78Q24 69 14 69Q-6 65 4 48Z")
private val mouth=webPath("M35 52q5 6 11 0")
private fun DrawScope.face(){
    drawPath(body,Color(0xFF5749AB));drawCircle(Color(0xFFB9E962),7.5f,Offset(68f,17f))
    listOf(27f,49f).forEach{drawRoundRect(Color(0xFFE1F8C4),Offset(it,37f),Size(5f,10f),CornerRadius(2.5f,3f))}
    drawPath(mouth,Color(0xFFE1F8C4),style=Stroke(2.8f,cap=StrokeCap.Round))
}

// 배너 그림 (viewBox 164×127)
@Composable internal fun Art(modifier:Modifier){
    val blob=remember{webPath("M22 127Q-14 65 30 28T164 6V127Z")}
    val rays=remember{webPath("M52 17l-5-8m15 4L61 2m10 13 5-9")}
    val heart=remember{webPath("M119 34Q96 9 117 14Q129 10 127 22Z")}
    val laptop=remember{webPath("M47 85q-2-8 7-8h70q8 0 6 8l-6 38H54Z")}
    Canvas(modifier.aspectRatio(164f/127f)){
        val k=size.width/164f
        scale(k,k,Offset.Zero){
            drawPath(blob,Color(0xFFD1F0BA))
            translate(20f,13f){rotate(-7f,Offset(40f,40f)){face()}}
            drawPath(rays,Color(0xFFFBD046),style=Stroke(5f))
            translate(93f,34f){scale(.79f,.79f,Offset.Zero){face()}}
            drawPath(heart,Color(0xFFDF7364))
            drawPath(laptop,Color(0xFF64A2BA))
            drawCircle(Color(0xFFD1F5B1),6f,Offset(89f,100f))
            listOf(49f to 35f,127f to -35f).forEach{(x,turn)->
                val at=if(x<100f)93f else 86f
                rotate(turn,Offset(x,at)){drawOval(Color(0xFF7261BF),Offset(x-10f,at-7f),Size(20f,14f))}
            }
        }
    }
}

// 용돈미션 배너 그림 (웹 art(true))
@Composable internal fun MissionArt(modifier:Modifier){
    val rays=remember{webPath("M52 17l-5-8m15 4L61 2m10 13 5-9")}
    val stripe=remember{webPath("M44 83h83")}
    val coins=remember{webPath("M26 88l6 13 5-14 5 14 5-13m-22 5h24m81-55 4 9 3-10 3 10 4-9m-15 4h16")}
    val spark=remember{webPath("M24 38l3 9 9 3-9 3-3 10-3-10-9-3 9-3Z")}
    Canvas(modifier.aspectRatio(164f/127f)){
        val k=size.width/164f
        scale(k,k,Offset.Zero){
            translate(42f,12f){rotate(-7f,Offset(40f,40f)){face()}}
            drawPath(rays,Color(0xFFFBD046),style=Stroke(5f))
            rotate(7f,Offset(90f,89f)){
                drawRoundRect(Color(0xFF8472EC),Offset(40f,73f),Size(92f,48f),CornerRadius(10f))
                drawPath(stripe,Color(0xFFC6BFFF),style=Stroke(3f))
                drawRoundRect(Color(0xFF4839A9),Offset(105f,89f),Size(31f,20f),CornerRadius(6f))
                drawCircle(Color(0xFFFFE678),3f,Offset(115f,99f))
            }
            listOf(Offset(37f,93f) to 19f,Offset(137f,42f) to 14f).forEach{(c,r)->drawCircle(Color(0xFFFFCD4B),r,c);drawCircle(Color(0xFFFFF0A9),r,c,style=Stroke(3f))}
            drawPath(coins,Color(0xFFAD6100),style=Stroke(2.5f,join=StrokeJoin.Round))
            drawPath(spark,Color.White)
            listOf(58f to 35f,127f to -35f).forEach{(x,turn)->
                val at=if(x<100f)93f else 86f
                rotate(turn,Offset(x,at)){drawOval(Color(0xFF7261BF),Offset(x-10f,at-7f),Size(20f,14f))}
            }
        }
    }
}

@Composable internal fun Thumb(index:Int){
    Box(Modifier.size(44.dp).background(webSoft,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
        when(index){
            1->Word("Aa",22,22,700,webAccent)
            2->Glyph("book",webAccent,28.dp)
            5->Canvas(Modifier.size(28.dp)){
                // viewBox 0 4 82 84
                val k=size.width/84f
                translate((size.width-82f*k)/2f,0f){scale(k,k,Offset.Zero){translate(0f,-4f){face()}}}
            }
            else->Glyph("chart",webAccent,28.dp)
        }
    }
}


// 여러 줄 글. 웹의 word-break:keep-all처럼 낱말 중간에서 줄을 바꾸지 않는다.
@Composable internal fun Para(text:String,size:Int=15,line:Int=22,weight:Int=400,color:Color=webInk,modifier:Modifier=Modifier,align:TextAlign=TextAlign.Start){
    Text(text,modifier,style=webStyle(size,line,weight,color).copy(textAlign=align,
        lineBreak=LineBreak(LineBreak.Strategy.Simple,LineBreak.Strictness.Normal,LineBreak.WordBreak.Phrase)))
}
// .btn, .btn.light, .btn.gray
@Composable internal fun Btn(label:String,modifier:Modifier=Modifier,kind:String="solid",icon:String="",enabled:Boolean=true,onClick:()->Unit){
    val back=when(kind){"light"->webTint;"gray"->webSoft;else->webAccent}
    val color=when(kind){"light"->webAccent;"gray"->webInk;else->Color.White}
    Row(modifier.fillMaxWidth().heightIn(min=44.dp).clip(RoundedCornerShape(5.dp)).background(back)
        .then(when(kind){"light"->Modifier.border(1.dp,webAccent,RoundedCornerShape(5.dp));"gray"->Modifier.border(1.dp,webRule,RoundedCornerShape(5.dp));else->Modifier})
        .clickable(enabled=enabled,onClick=onClick).padding(horizontal=12.dp,vertical=10.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        if(icon.isNotEmpty()){Glyph(icon,color);Spacer(Modifier.width(6.dp))}
        Word(label,15,22,600,color)
    }
}
// 아래에서 올라오는 창 (웹 dialog)
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun Sheet(title:String,onClose:()->Unit,action:String="",onAction:()->Unit={},body:@Composable ColumnScope.()->Unit){
    val state=rememberModalBottomSheetState(skipPartiallyExpanded=true)
    val max=(LocalConfiguration.current.screenHeightDp*.85f).dp
    ModalBottomSheet(onClose,sheetState=state,shape=RoundedCornerShape(topStart=16.dp,topEnd=16.dp),containerColor=Color.White,
        dragHandle=null,scrimColor=Color(0x66000000)){
        Column(Modifier.fillMaxWidth().heightIn(max=max)){
            Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                Para(title,20,28,700,modifier=Modifier.weight(1f))
                Box(Modifier.size(32.dp,40.dp).clickable(onClick=onClose).semantics{contentDescription="닫기"},contentAlignment=Alignment.Center){Glyph("close",webInk)}
            }
            HorizontalDivider(thickness=1.dp,color=webRule)
            Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=16.dp,bottom=24.dp),content=body)
            if(action.isNotEmpty()){
                HorizontalDivider(thickness=1.dp,color=webRule)
                Box(Modifier.padding(start=16.dp,end=16.dp,top=12.dp,bottom=16.dp)){Btn(action,Modifier.testTag("action"),onClick=onAction)}
            }
        }
    }
}
// input
@Composable internal fun Field(value:String,onChange:(String)->Unit,modifier:Modifier=Modifier,hint:String="",number:Boolean=false,pill:Boolean=false,limit:Int=150){
    val shape=RoundedCornerShape(if(pill)22.dp else 5.dp)
    BasicTextField(value,{onChange(it.take(limit))},modifier.fillMaxWidth().padding(vertical=8.dp),singleLine=true,
        textStyle=webStyle(16,22,400,webInk),keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Number else KeyboardType.Text),
        decorationBox={inner->Box(Modifier.fillMaxWidth().heightIn(min=44.dp).border(1.dp,webEdge,shape).padding(horizontal=12.dp,vertical=10.dp),contentAlignment=Alignment.CenterStart){
            if(value.isEmpty()&&hint.isNotEmpty())Word(hint,16,22,400,Color(0xFF8A8A8A));inner()
        }})
}
// .seg
@Composable internal fun Seg(items:List<String>,selected:Int,boxed:Boolean=false,onPick:(Int)->Unit){
    Row(Modifier.fillMaxWidth().padding(vertical=10.dp).background(Color(0xFFF2F2F2),RoundedCornerShape(8.dp)).padding(3.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
        items.forEachIndexed{i,label->
            val on=i==selected
            Box(Modifier.weight(1f).heightIn(min=36.dp).clip(RoundedCornerShape(5.dp)).background(if(on||boxed)Color.White else Color.Transparent)
                .then(if(boxed)Modifier.border(1.dp,if(on)webAccent else webEdge,RoundedCornerShape(5.dp)) else Modifier).clickable{onPick(i)},contentAlignment=Alignment.Center){
                Word(label,14,20,if(on)600 else 500,if(on)webAccent else webMuted)
            }
        }
    }
}
// .detail
@Composable internal fun Detail(key:String,value:String){
    Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        Word(key,15,22,400,webMuted);Para(value,15,22,700,modifier=Modifier.weight(1f),align=TextAlign.End)
    }
}
// .choice
@Composable internal fun Choice(onClick:()->Unit,selected:Boolean=false,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.padding(top=10.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if(selected)webTint else Color.White)
        .border(1.dp,if(selected)webAccent else webEdge,RoundedCornerShape(8.dp)).clickable(onClick=onClick).padding(14.dp),content=content)
}
// .title (구역 제목)
@Composable internal fun Title(text:String,first:Boolean=false,trailing:@Composable ()->Unit={}){
    Row(Modifier.fillMaxWidth().padding(top=if(first)0.dp else 24.dp,bottom=12.dp).heightIn(min=28.dp),verticalAlignment=Alignment.CenterVertically){
        Word(text,20,28,700);Spacer(Modifier.weight(1f));trailing()
    }
}
// 상단 머리말과 탭
@Composable internal fun Header(title:String,sub:String="",actions:@Composable RowScope.()->Unit={}){
    Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
        Word(title,20,28,700)
        if(sub.isNotEmpty()){
            Spacer(Modifier.width(8.dp));Box(Modifier.size(1.dp,14.dp).background(webRule));Spacer(Modifier.width(8.dp))
            Word(sub,12,14,400,webMuted)
        }
        Spacer(Modifier.weight(1f));actions()
    }
    HorizontalDivider(thickness=1.dp,color=webRule)
}
@Composable internal fun HeaderIcon(name:String,label:String,onClick:()->Unit){
    Box(Modifier.size(32.dp,40.dp).clickable(onClick=onClick).semantics{contentDescription=label},contentAlignment=Alignment.Center){Glyph(name,webInk)}
}
@Composable internal fun Tabs(labels:List<String>,selected:Int,onPick:(Int)->Unit){
    Box(Modifier.fillMaxWidth().height(45.dp)){
        HorizontalDivider(Modifier.align(Alignment.BottomCenter),thickness=1.dp,color=webRule)
        Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)){
            labels.forEachIndexed{i,label->
                val on=i==selected
                Column(Modifier.width(IntrinsicSize.Max).height(45.dp).testTag("tab$i").clickable{onPick(i)}){
                    Box(Modifier.height(43.dp),contentAlignment=Alignment.Center){Word(label,14,22,if(on)700 else 500,if(on)webAccent else webMuted)}
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if(on)webAccent else Color.Transparent))
                }
            }
        }
    }
}

// 웹 함께 화면의 하단 메뉴
@Composable fun WeekNav(vm:TutorModel){
    Column(Modifier.fillMaxWidth().background(Color.White)){
        HorizontalDivider(thickness=1.dp,color=webRule)
        Row(Modifier.fillMaxWidth().height(58.dp)){
            listOf("홈" to "home","나의 수업" to "bag","1:1 쌤" to "","함께" to "group","용돈미션" to "coin").forEachIndexed{i,(label,icon)->
                // 기간별·맞춤·오늘의 공부 화면은 '나의 수업'에 불이 켜진다
                val study=vm.screen==Screen.Explore&&vm.explore.pages.lastOrNull().orEmpty().let{p->p=="my-class"||p=="study-summary"||p=="review-item"||p=="material-fallback"||listOf("timed","personal","my-").any{p.startsWith(it)}&&p!="my-books"}
                val on=vm.screen.ordinal==i||i==1&&study
                val color=if(on)webAccent else Color(0xFF555555)
                Box(Modifier.weight(1f).fillMaxHeight().testTag("nav$i").clickable{
                    when(i){0->vm.navigate(Screen.Home);1->vm.openClasses();2->vm.open();3->vm.navigate(Screen.Together);else->vm.openMission()}
                }){
                    if(i==2){
                        Canvas(Modifier.align(Alignment.TopCenter).padding(top=7.dp).size(19.dp)){
                            // viewBox 3 3 54 54
                            val k=size.width/54f
                            scale(k,k,Offset.Zero){translate(-3f,-1f){
                                drawPath(navBody,Color(0xFF5049A6));drawCircle(Color(0xFFB6E95E),5f,Offset(46f,10f))
                                drawPath(navFace,Color.White,style=Stroke(3f))
                            }}
                        }
                        Word(label,12,18,500,color,Modifier.align(Alignment.BottomCenter).padding(bottom=7.dp))
                    }else Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){
                        Glyph(icon,color,23.dp);Word(label,12,18,if(on)600 else 400,color)
                    }
                }
            }
        }
    }
}
private val navBody=webPath("M9 21Q5 1 24 8Q49 -1 49 17Q67 37 46 42Q29 65 19 45Q-5 42 9 21")
private val navFace=webPath("M22 23v5m14-5v5m-11 6q4 5 9 0")
