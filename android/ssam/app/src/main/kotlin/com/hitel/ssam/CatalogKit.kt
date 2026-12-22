package com.hitel.ssam

// 자료탐색·쌤 찾기·학교정보 화면의 공통 부품 (웹 #section-view의 크기·색 값 그대로)
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal val line3=Color(0xFFE3E3E3)
internal val btnEdge=Color(0xFFD4D4D4)
internal val chevron=Color(0xFF868E9E)

private val subjectPaths=mapOf(
    "수학" to "M3 20 20 3v17zM11 17l6-6v6zM5 17l2 2m1-5 2 2",
    "영어" to "M3 19 9 5l6 14M5 15h8M16 12c6-4 6 7 0 7-4 0-4-5 1-5h4",
    "국어" to "M3 5h7a3 3 0 0 1 3 3v12a4 4 0 0 0-4-3H3zM21 5h-5a3 3 0 0 0-3 3v12a4 4 0 0 1 4-3h4z",
    "과학" to "M9 3h6m-5 0v7l-6 9q-1 2 2 2h12q3 0 2-2l-6-9V3M7 16h10",
    "사회" to "M3 9 12 3l9 6zM5 11v7m5-7v7m4-7v7m5-7v7M3 21h18",
    "역사" to "M3 9 12 3l9 6zM5 11v7m5-7v7m4-7v7m5-7v7M3 21h18",
    "정보" to "M8 7l-5 5 5 5m8-10 5 5-5 5m-3-13-3 16")
internal const val paperPath="M6 3h9l4 4v14H6zM14 3v5h5M9 12h7M9 16h7"
internal val tilePaths=mapOf(
    "수학" to "M3 20h18L3 2v18zM7 16h7L7 9v7z","영어" to "M3 20 10 4l7 16M6 14h8M18 10h4m-2-2v8",
    "국어" to "M3 5c4-1 7 0 9 2 2-2 5-3 9-2v14c-4-1-7 0-9 2-2-2-5-3-9-2zM12 7v14",
    "과학" to "M9 3h6m-5 0v7l-6 9a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2l-6-9V3M7 16h10",
    "사회" to "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM2 12h20M12 2c-5 5-5 15 0 20 5-5 5-15 0-20z",
    "자료" to "M5 2h10l4 4v16H5zM14 2v5h5M8 12h8m-8 4h8","홈" to "M2 11 12 2l10 9M5 10v11h14V10",
    "함께" to "M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21v-2a6 6 0 0 1 12 0v2M16 5a4 4 0 0 1 0 8m1 2a5 5 0 0 1 5 5v1",
    "용돈미션" to "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM8 9l2 7 2-6 2 6 2-7M7 12h10",
    "알림" to "M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6",
    "학교족보" to "M3 9 12 3l9 6zM5 11v7m5-7v7m4-7v7m5-7v7M3 21h18")

@Composable internal fun Icon24(data:String,color:Color,size:Dp,width:Float=1.6f){
    val path=remember(data){webPath(data)}
    Canvas(Modifier.size(size)){val k=this.size.width/24f;scale(k,k,Offset.Zero){drawPath(path,color,style=Stroke(width,cap=StrokeCap.Round,join=StrokeJoin.Round))}}
}
@Composable internal fun SubjectIcon(subject:String,color:Color=webInk,size:Dp=23.dp)=Icon24(subjectPaths[subject]?:subjectPaths.getValue("국어"),color,size,1.5f)

@Composable internal fun Line3()=HorizontalDivider(thickness=1.dp,color=line3)

// 과목 그림 또는 문서 그림이 든 회색 칸
@Composable internal fun Tile(width:Dp,height:Dp,data:String=paperPath,icon:Dp=26.dp){
    Box(Modifier.size(width,height).background(webSoft,RoundedCornerShape(3.dp)),contentAlignment=Alignment.Center){Icon24(data,Color(0xFF777777),icon,1.5f)}
}
@Composable internal fun Cover(isbn:String,modifier:Modifier,raised:Boolean=false){
    val context=LocalContext.current
    val image=remember(isbn){runCatching{context.assets.open("covers/$isbn.jpg").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
    val m=if(raised)modifier.shadow(5.dp,RoundedCornerShape(1.dp)).background(webSoft) else modifier
    if(image!=null)Image(image,null,m,contentScale=ContentScale.Fit) else Box(m.background(webSoft))
}

// 머리말 (.cat-head)
@Composable internal fun CatHead(title:String,onBack:()->Unit,onMenu:()->Unit,back:String="‹ 뒤로"){
    Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.height(44.dp).widthIn(min=40.dp).clickable(onClick=onBack).testTag("back"),contentAlignment=Alignment.Center){Word(back,13,22,500,Color(0xFF343434))}
        Spacer(Modifier.width(10.dp))
        Text(title,Modifier.weight(1f),style=webStyle(20,28,700,webInk),maxLines=1,overflow=TextOverflow.Ellipsis)
        Box(Modifier.size(40.dp).clickable(onClick=onMenu).semantics{contentDescription="전체 메뉴"},contentAlignment=Alignment.Center){Icon24("M3 6h18M3 12h18M3 18h18",Color(0xFF343434),22.dp,1.6f)}
    }
    Line3()
}

@Composable internal fun Muted13(text:String,modifier:Modifier=Modifier)=Para(text,13,20,400,webMuted,modifier.fillMaxWidth())

// 둥근 선택 칩 (.cat-tabs)
@Composable internal fun Pills(items:List<String>,selected:String,modifier:Modifier=Modifier,small:Boolean=false,onPick:(String)->Unit){
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        items.forEach{s->
            val on=s==selected
            Box(Modifier.height(if(small)34.dp else 36.dp).clip(CircleShape).background(if(on)Color(0xFF333333) else if(small)webSoft else Color(0xFFF2F2F2))
                .clickable{onPick(s)}.padding(horizontal=13.dp).widthIn(min=26.dp),contentAlignment=Alignment.Center){
                Word(s,13,22,if(on)600 else 500,if(on)Color.White else Color(0xFF444444))
            }
        }
    }
}

// 구역: 위 선 + 큰 제목
@Composable internal fun Block(title:String,modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.fillMaxWidth().padding(top=22.dp)){
        Line3();Spacer(Modifier.height(16.dp))
        Para(title,20,28,700)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
@Composable internal fun KbHeading(title:String,action:String,onAction:()->Unit){
    Row(Modifier.fillMaxWidth().padding(top=22.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
        Text(title,Modifier.weight(1f),style=webStyle(18,28,700,webInk))
        Box(Modifier.height(32.dp).clickable(onClick=onAction),contentAlignment=Alignment.Center){Word(action,13,22,600,webAccent)}
    }
}
// .cat-row
@Composable internal fun CatRow(title:String,sub:String,onClick:()->Unit,modifier:Modifier=Modifier,lead:(@Composable ()->Unit)?=null){
    Column(modifier.fillMaxWidth().clickable(onClick=onClick)){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            if(lead!=null){lead();Spacer(Modifier.width(12.dp))}
            Column(Modifier.weight(1f)){Para(title,16,23,600);Muted13(sub)}
            Spacer(Modifier.width(12.dp));Word("›",20,22,400,Color(0xFF777777))
        }
        Line3()
    }
}
// .kb-row: 쌤 과정 한 줄
@Composable internal fun CourseRow(c:KCourse,refs:Int,onClick:()->Unit){
    Column(Modifier.fillMaxWidth().clickable(onClick=onClick).testTag("course")){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            SubjectIcon(c.subject)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)){
                Para(c.badge(),12,17,600,webAccent)
                Para(c.shownTitle(),15,21,700,modifier=Modifier.padding(top=2.dp,bottom=2.dp))
                Para(if(refs>0)"연결 자료 후보 ${comma(refs)}건" else "${durationWeeks(c)}주 학습 계획",12,17,400,webMuted)
            }
            Spacer(Modifier.width(8.dp));Word("›",24,22,400,chevron)
        }
        Line3()
    }
}
internal fun comma(n:Int)="%,d".format(n)

@Composable internal fun Empty(text:String){
    Box(Modifier.fillMaxWidth().padding(vertical=12.dp).background(webSoft,RoundedCornerShape(12.dp)).padding(20.dp)){Para(text,15,22)}
}
// 교재 표지 + 제목 (.learn-hero)
@Composable internal fun BookHero(isbn:String,title:String,note:String){
    Column(Modifier.fillMaxWidth().padding(bottom=16.dp)){
        Row(Modifier.fillMaxWidth().padding(top=15.dp,bottom=18.dp),verticalAlignment=Alignment.Top){
            Cover(isbn,Modifier.size(72.dp,96.dp),true)
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)){Para(title,20,28,700,modifier=Modifier.padding(top=1.dp,bottom=5.dp));Muted13(note)}
        }
        Line3()
    }
}
// .primary
@Composable internal fun Wide(label:String,modifier:Modifier=Modifier,outline:Boolean=false,onClick:()->Unit){
    val shape=RoundedCornerShape(5.dp)
    Box(modifier.padding(top=10.dp).fillMaxWidth().height(48.dp).clip(shape).background(if(outline)Color.White else webAccent)
        .then(if(outline)Modifier.border(1.dp,Color(0xFFA9CFC1),shape) else Modifier).clickable(onClick=onClick),contentAlignment=Alignment.Center){
        Word(label,15,22,600,if(outline)webAccent else Color.White)
    }
}
// 테두리 있는 작은 단추
@Composable internal fun BoxBtn(label:String,modifier:Modifier=Modifier,solid:Boolean=false,enabled:Boolean=true,color:Color=webAccent,weight:Int=600,size:Int=13,height:Dp=36.dp,onClick:()->Unit){
    val shape=RoundedCornerShape(if(height>36.dp)6.dp else 5.dp)
    Box(modifier.alpha(if(enabled)1f else .45f).height(height).clip(shape).background(if(solid)webAccent else Color.White)
        .border(1.dp,if(solid)webAccent else btnEdge,shape).clickable(enabled=enabled,onClick=onClick).padding(horizontal=11.dp),contentAlignment=Alignment.Center){
        Word(label,size,22,weight,if(solid)Color.White else color)
    }
}
@Composable internal fun TextLink(label:String,modifier:Modifier=Modifier,size:Int=15,onClick:()->Unit){
    Box(modifier.heightIn(min=40.dp).clickable(onClick=onClick),contentAlignment=Alignment.CenterStart){Word(label,size,22,600,webAccent)}
}
@Composable internal fun CheckBox19(checked:Boolean){
    val shape=RoundedCornerShape(3.dp)
    Box(Modifier.size(19.dp).clip(shape).background(if(checked)webAccent else Color.White).border(1.dp,if(checked)webAccent else Color(0xFF767676),shape),contentAlignment=Alignment.Center){
        if(checked)Glyph("ok",Color.White,17.dp)
    }
}
@Composable internal fun CheckRow(checked:Boolean,title:String,sub:String,modifier:Modifier=Modifier,gap:Dp=0.dp,onToggle:()->Unit){
    Column(modifier.fillMaxWidth().clickable(onClick=onToggle)){
        Row(Modifier.fillMaxWidth().padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
            CheckBox19(checked);Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)){Para(title,15,22,700);Muted13(sub,Modifier.padding(top=gap))}
        }
        Line3()
    }
}
// select
@Composable internal fun WebSelect(value:String,options:List<String>,modifier:Modifier=Modifier,height:Dp=38.dp,edge:Color=webRule,size:Int=13,
    show:(String)->String={it},onPick:(String)->Unit){
    var open by remember{mutableStateOf(false)}
    Box(modifier){
        val shape=RoundedCornerShape(5.dp)
        Row(Modifier.fillMaxWidth().height(height).clip(shape).border(1.dp,edge,shape).clickable{open=true}.padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically){
            Text(show(value),Modifier.weight(1f),style=webStyle(size,20,400,webInk),maxLines=1,overflow=TextOverflow.Ellipsis)
            Icon24("M6 9l6 6 6-6",webInk,15.dp,2.2f)
        }
        DropdownMenu(open,{open=false},Modifier.heightIn(max=360.dp).background(Color.White)){
            options.forEach{v->DropdownMenuItem({Para(show(v),14,20,if(v==value)700 else 400,if(v==value)webAccent else webInk)},{open=false;onPick(v)})}
        }
    }
}
