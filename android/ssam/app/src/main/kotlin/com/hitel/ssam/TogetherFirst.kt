package com.hitel.ssam

// 웹 함께 첫 화면(home-review/weekly: app.js, style.css, main-theme.css)을 값 그대로 옮긴 화면.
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
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.*

private val accent=Color(0xFF5055B1)
private val webInk=Color(0xFF171717)
private val muted=Color(0xFF626262)
private val rule=Color(0xFFE5E5E5)
private val tint=Color(0xFFEDF6F2)
private val webSoft=Color(0xFFF5F5F5)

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

@Composable private fun style(size:Int,line:Int,weight:Int,color:Color):TextStyle{
    val res=LocalContext.current.resources
    return TextStyle(color=color,fontSize=size.sp,lineHeight=line.sp,fontWeight=FontWeight(weight),fontFamily=family(res,weight),
        fontSynthesis=FontSynthesis.None,letterSpacing=(-0.01).em,platformStyle=PlatformTextStyle(includeFontPadding=false),
        lineHeightStyle=LineHeightStyle(LineHeightStyle.Alignment.Center,LineHeightStyle.Trim.None))
}
@Composable private fun Word(text:String,size:Int,line:Int,weight:Int=400,color:Color=webInk,modifier:Modifier=Modifier){
    Text(text,modifier,style=style(size,line,weight,color),softWrap=false)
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
    "chev" to "M9 6l6 6-6 6")

private fun path(data:String)=PathParser().parsePathString(data).toPath()

@Composable private fun Glyph(name:String,color:Color,size:Dp=22.dp){
    val p=remember(name){path(paths.getValue(name))}
    Canvas(Modifier.size(size)){val k=this.size.width/24f;scale(k,k,Offset.Zero){drawPath(p,color,style=Stroke(1.6f,cap=StrokeCap.Round,join=StrokeJoin.Round))}}
}

private val body=path("M9 35Q5 9 27 13Q38 17 46 12Q70 1 71 29Q71 38 78 45Q89 66 63 69Q55 69 49 80Q40 92 29 78Q24 69 14 69Q-6 65 4 48Z")
private val mouth=path("M35 52q5 6 11 0")
private fun DrawScope.face(){
    drawPath(body,Color(0xFF5749AB));drawCircle(Color(0xFFB9E962),7.5f,Offset(68f,17f))
    listOf(27f,49f).forEach{drawRoundRect(Color(0xFFE1F8C4),Offset(it,37f),Size(5f,10f),CornerRadius(2.5f,3f))}
    drawPath(mouth,Color(0xFFE1F8C4),style=Stroke(2.8f,cap=StrokeCap.Round))
}

// 배너 그림 (viewBox 164×127)
@Composable private fun Art(modifier:Modifier){
    val blob=remember{path("M22 127Q-14 65 30 28T164 6V127Z")}
    val rays=remember{path("M52 17l-5-8m15 4L61 2m10 13 5-9")}
    val heart=remember{path("M119 34Q96 9 117 14Q129 10 127 22Z")}
    val laptop=remember{path("M47 85q-2-8 7-8h70q8 0 6 8l-6 38H54Z")}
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

@Composable private fun Thumb(index:Int){
    Box(Modifier.size(44.dp).background(webSoft,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
        when(index){
            1->Word("Aa",22,22,700,accent)
            2->Glyph("book",accent,28.dp)
            5->Canvas(Modifier.size(28.dp)){
                // viewBox 0 4 82 84
                val k=size.width/84f
                translate((size.width-82f*k)/2f,0f){scale(k,k,Offset.Zero){translate(0f,-4f){face()}}}
            }
            else->Glyph("chart",accent,28.dp)
        }
    }
}

private fun money(n:Int)="%,d원".format(n)

@Composable private fun RoomCard(index:Int,room:Room,compact:Boolean,narrow:Boolean,onClick:()->Unit){
    Column(Modifier.fillMaxWidth().clickable(onClick=onClick)){
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(45.dp),verticalAlignment=Alignment.CenterVertically){
            Thumb(index);Spacer(Modifier.width(if(narrow)8.dp else 12.dp))
            Column(Modifier.weight(1f)){Word(room.name,13,22,400,muted);Word(room.title,16,23,600)}
            Glyph("chev",Color(0xFF888888),17.dp)
        }
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth().height(24.dp),verticalAlignment=Alignment.CenterVertically){
            Row(horizontalArrangement=Arrangement.spacedBy(if(narrow)2.dp else 4.dp)){
                repeat(5){i->Box(Modifier.size(if(narrow)9.dp else 13.dp,5.dp).background(if(i<room.others)accent else rule,RoundedCornerShape(3.dp)))}
            }
            Spacer(Modifier.width(if(narrow)8.dp else 12.dp));Word("${room.others}/5명",13,20,400,muted)
            Spacer(Modifier.weight(1f))
            Word("5명일 때　",13,20,400,muted);Word(money(room.total/5),if(compact)16 else 17,24,700,accent)
        }
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth().height(22.dp),verticalAlignment=Alignment.CenterVertically){
            val warm=room.others==4
            Box(Modifier.background(if(warm)Color(0xFFFCEEEE) else tint,RoundedCornerShape(4.dp)).padding(horizontal=6.dp,vertical=2.dp)){
                Word(if(room.others==5)"모집 완료" else "${5-room.others}자리 남음",12,18,600,if(warm)Color(0xFFAC2835) else Color(0xFF276452))
            }
            Word("　"+if(room.left==1)"내일 마감" else "${room.left}일 뒤 마감",13,20,400,muted)
            Spacer(Modifier.weight(1f))
            Word("혼자 "+money(room.total),13,20,400,muted)
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(thickness=1.dp,color=rule)
    }
}

private val sorts=listOf("마감순","낮은 가격순","참여 많은 순")
private val books=listOf("기출문제집","수능특강","교과서")

@OptIn(ExperimentalLayoutApi::class)
@Composable fun TogetherFirst(
    subtitle:String,rooms:List<Pair<Int,Room>>,filter:String,sort:String,query:String,
    onFilter:(String)->Unit,onSort:(String)->Unit,onQuery:(String)->Unit,
    onMine:()->Unit,onCreate:()->Unit,onCode:()->Unit,onRoom:(Room)->Unit,onReset:()->Unit){
    var dialog by remember{mutableStateOf("")}
    var sorting by remember{mutableStateOf(false)}
    BoxWithConstraints(Modifier.fillMaxSize()){
        val compact=maxWidth<=390.dp
        val narrow=maxWidth<=380.dp
        Column(Modifier.fillMaxSize()){
            // 머리말
            Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
                Word("함께",20,28,700)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(1.dp,14.dp).background(rule))
                Spacer(Modifier.width(8.dp))
                Word(subtitle,12,14,400,muted)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(32.dp,40.dp).clickable{dialog="search"}.semantics{contentDescription="공부방 검색"},contentAlignment=Alignment.Center){Glyph("search",webInk)}
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(32.dp,40.dp).clickable{dialog="help"}.semantics{contentDescription="공동 수강 안내"},contentAlignment=Alignment.Center){Glyph("help",webInk)}
            }
            HorizontalDivider(thickness=1.dp,color=rule)
            Column(Modifier.weight(1f).fillMaxWidth().testTag("together").verticalScroll(rememberScrollState())){
                // 탭
                Box(Modifier.fillMaxWidth().height(45.dp)){
                    HorizontalDivider(Modifier.align(Alignment.BottomCenter),thickness=1.dp,color=rule)
                    Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)){
                        listOf("방 찾기" to true,"내 공부방" to false).forEach{(label,on)->
                            Column(Modifier.width(IntrinsicSize.Max).height(45.dp).clickable{if(!on)onMine()}){
                                Box(Modifier.height(43.dp),contentAlignment=Alignment.Center){Word(label,14,22,if(on)700 else 500,if(on)accent else muted)}
                                Box(Modifier.fillMaxWidth().height(2.dp).background(if(on)accent else Color.Transparent))
                            }
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=16.dp,bottom=24.dp)){
                    // 배너
                    Box(Modifier.fillMaxWidth().heightIn(min=126.dp).clip(RoundedCornerShape(8.dp)).background(tint).clickable{dialog="help"}){
                        Art(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.39f))
                        Column(Modifier.align(Alignment.CenterStart).padding(16.dp)){
                            listOf(listOf("수강료는 " to false,"함께" to true," 나누고" to false),listOf("AI 과외는 " to false,"1:1로" to true)).forEach{parts->
                                Text(buildAnnotatedString{parts.forEach{(t,hi)->if(hi)withStyle(SpanStyle(color=accent)){append(t)} else append(t)}},style=style(20,28,700,webInk))
                            }
                            Spacer(Modifier.height(13.dp))
                            Word("5명 모이면 수강료가 1/5",13,20,400,muted)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // 만들기 · 초대 코드
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        listOf(Triple("plus","공부방 만들기",true),Triple("key","초대 코드 입력",false)).forEach{(icon,label,solid)->
                            val color=if(solid)Color.White else accent
                            Row(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(5.dp)).background(if(solid)accent else tint)
                                .then(if(solid)Modifier else Modifier.border(1.dp,accent,RoundedCornerShape(5.dp)))
                                .clickable{if(solid)onCreate() else onCode()},horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                                Glyph(icon,color,if(narrow)18.dp else 22.dp);Spacer(Modifier.width(6.dp));Word(label,if(compact)14 else 15,22,600,color)
                            }
                        }
                    }
                    // 모집 중인 공부방 · 정렬
                    Row(Modifier.fillMaxWidth().padding(top=24.dp,bottom=12.dp).height(36.dp),verticalAlignment=Alignment.CenterVertically){
                        Word("모집 중인 공부방",20,28,700)
                        Spacer(Modifier.weight(1f))
                        Box{
                            Row(Modifier.width(86.dp).height(36.dp).clickable{sorting=true},verticalAlignment=Alignment.CenterVertically){
                                Word(sort,13,22,600,muted)
                                Spacer(Modifier.weight(1f))
                                val down=remember{path("M3 5l4 4 4-4")}
                                Canvas(Modifier.size(14.dp)){val k=size.width/14f;scale(k,k,Offset.Zero){drawPath(down,Color(0xFF585B67),style=Stroke(1.4f))}}
                            }
                            DropdownMenu(sorting,{sorting=false},containerColor=Color.White){
                                sorts.forEach{s->DropdownMenuItem({Word(s,14,20,if(s==sort)600 else 400)},{onSort(s);sorting=false},Modifier.testTag("sort:$s"))}
                            }
                        }
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf("전체","한 자리 남음","우리 학교","교재별").forEach{name->
                            val byBook=name=="교재별"
                            val on=if(byBook)filter in books else filter==name
                            val label=if(byBook)(if(on)filter else name)+" ﹀" else name
                            Box(Modifier.height(32.dp).clip(RoundedCornerShape(18.dp)).background(if(on)Color(0xFF333333) else Color(0xFFF2F2F2))
                                .clickable{if(byBook)dialog="book" else onFilter(name)}.padding(horizontal=if(compact)10.dp else 12.dp),contentAlignment=Alignment.Center){
                                Word(label,13,20,if(on)600 else 500,if(on)Color.White else Color(0xFF444444))
                            }
                        }
                    }
                    if(query.isNotEmpty())Word("$query 검색 해제",13,22,600,accent,Modifier.padding(top=12.dp).clickable{onQuery("")})
                    rooms.forEach{(index,room)->RoomCard(index,room,compact,narrow){onRoom(room)}}
                    if(rooms.isEmpty())Text("조건에 맞는 모집 중인 공부방이 없어요.",Modifier.fillMaxWidth().padding(top=45.dp,bottom=47.dp),
                        style=style(13,20,400,muted).copy(textAlign=androidx.compose.ui.text.style.TextAlign.Center))
                    FlowRow(Modifier.fillMaxWidth().padding(top=24.dp),horizontalArrangement=Arrangement.Center,itemVerticalAlignment=Alignment.CenterVertically){
                        Word("이 기기에서만 저장돼요. 실제 결제는 없어요. ",12,18,400,muted)
                        Text("공부방 초기화",Modifier.clickable{dialog="reset"}.padding(9.dp),
                            style=style(12,18,600,muted).copy(textDecoration=TextDecoration.Underline))
                    }
                }
            }
        }
    }
    val close={dialog=""}
    when(dialog){
        "help"->AlertDialog(close,{TextButton(close){Text("확인")}},title={Heading("공동 수강 안내")},
            text={Text("강좌 수강료를 마감 인원으로 나눠요. 수업은 AI 쌤과 각자 진행하고, 일정과 대화는 공부방에서 공유해요.")})
        "search"->{
            var value by remember{mutableStateOf(query)}
            AlertDialog(close,{TextButton({onQuery(value.trim());close()}){Text("검색")}},title={Heading("공부방 검색")},
                text={OutlinedTextField(value,{value=it},placeholder={Text("과목, 쌤, 강좌명")},singleLine=true)})
        }
        "book"->AlertDialog(close,{TextButton(close){Text("닫기")}},title={Heading("교재별 보기")},
            text={Column{books.forEach{b->TextButton({onFilter(b);close()},Modifier.fillMaxWidth()){Text(b)}}}})
        "reset"->AlertDialog(close,{TextButton({onReset();close()}){Text("초기화")}},dismissButton={TextButton(close){Text("닫기")}},
            title={Heading("공부방 초기화")},text={Text("이 기기에서 만든 공부방과 대화만 초기화해요.")})
    }
}

// 웹 함께 화면의 하단 메뉴
@Composable fun WeekNav(vm:TutorModel){
    Column(Modifier.fillMaxWidth().background(Color.White)){
        HorizontalDivider(thickness=1.dp,color=rule)
        Row(Modifier.fillMaxWidth().height(58.dp)){
            listOf("홈" to "home","나의 수업" to "bag","1:1 쌤" to "","함께" to "group","용돈미션" to "coin").forEachIndexed{i,(label,icon)->
                val on=vm.screen.ordinal==i
                val color=if(on)accent else Color(0xFF555555)
                Box(Modifier.weight(1f).fillMaxHeight().testTag("nav$i").clickable{
                    when(i){0->vm.navigate(Screen.Home);1->vm.navigate(Screen.Classes);2->vm.open();3->vm.navigate(Screen.Together);else->vm.navigate(Screen.Missions)}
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
private val navBody=path("M9 21Q5 1 24 8Q49 -1 49 17Q67 37 46 42Q29 65 19 45Q-5 42 9 21")
private val navFace=path("M22 23v5m14-5v5m-11 6q4 5 9 0")
