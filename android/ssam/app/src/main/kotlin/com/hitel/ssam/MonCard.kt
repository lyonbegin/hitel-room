package com.hitel.ssam

// 몬의 능력 보이기. 글과 숫자는 모두 Tribes.kt의 표에서 온다
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

/** 종족 이름표. 색과 그림과 글로 함께 알린다 */
@Composable internal fun TribeTag(kind:Int,size:Int,modifier:Modifier=Modifier){
    val t=tribeOf(kind);val shape=remember(t.icon){PathParser().parsePathString(t.icon).toPath()}
    Row(modifier.clip(CircleShape).background(Color(t.color)).padding(horizontal=(size*.55f).dp,vertical=(size*.2f).dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.size((size*1.1f).dp)){scale(this.size.width/24f,this.size.width/24f,Offset9){drawPath(shape,Color.White,style=Stroke(2.2f,cap=StrokeCap.Round,join=StrokeJoin.Round))}}
        Spacer(Modifier.width(4.dp));Mo(t.name,size,Color.White,bold=true,lines=1)
    }
}
private val Offset9=androidx.compose.ui.geometry.Offset.Zero
/** 점수 셋. wide면 그 점수가 무엇을 바꾸는지도 적는다 */
@Composable internal fun Scores(kind:Int,color:Color,wide:Boolean){
    val k=kinOf(kind);val t=tribeOf(kind)
    statNames.forEachIndexed{i,n->val s=k.score[i]
        Row(Modifier.fillMaxWidth().padding(vertical=2.dp).semantics(mergeDescendants=true){contentDescription="$n 5점에 ${s}점. ${if(wide)t.what[i] else ""}"},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(wide)Arrangement.Start else Arrangement.SpaceBetween){
            Mo(n,if(wide)16 else 13,color,if(wide)Modifier.width(60.dp) else Modifier,lines=1)
            Row(horizontalArrangement=Arrangement.spacedBy(if(wide)4.dp else 2.dp)){repeat(5){Box(Modifier.size(if(wide)10.dp else 7.dp).clip(CircleShape).background(if(it<s)color else color.copy(alpha=.22f)))}}
            if(wide)Mo(t.what[i],15,color,Modifier.padding(start=12.dp).weight(1f))
        }
    }
}
/** 다 하는 몬이 일마다 얼마나 하는지 */
@Composable private fun Parts(kind:Int,color:Color,size:Int){val k=kinOf(kind);if(k.tribe==TownBook.ALL)Mo(jobNames.mapIndexed{i,n->"$n ${if(i==k.lean)30 else 20}%"}.joinToString("  "),size,color,align=TextAlign.Center)}
/** 셋 중 하나를 고를 때의 카드 아래쪽 */
@Composable internal fun PickFace(kind:Int,gone:Boolean)=Column(Modifier.fillMaxWidth().padding(horizontal=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Mo(monName(kind),17,moText,bold=true,align=TextAlign.Center,lines=1);Spacer(Modifier.height(4.dp));TribeTag(kind,13)
    Box(Modifier.heightIn(min=24.dp).padding(top=3.dp)){if(gone)Mo("마을에 없어요!",13,moRust,bold=true,lines=1)}
    Column(Modifier.padding(top=2.dp,bottom=6.dp)){Scores(kind,moText,false)}
    Mo(kinOf(kind).say,14,moText,align=TextAlign.Center);if(kinOf(kind).tribe==TownBook.ALL){Spacer(Modifier.height(4.dp));Parts(kind,moText,12)}
}
/** 능력 전부: 특기, 점수, 할 수 있는 일과 못 하는 일, 성격 */
@Composable internal fun MonAbility(kind:Int,color:Color,modifier:Modifier=Modifier)=Column(modifier.fillMaxWidth()){
    val k=kinOf(kind);val t=tribeOf(kind)
    Mo(k.say,17,color,bold=true);Spacer(Modifier.height(6.dp));Scores(kind,color,true)
    Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)){
        listOf(Triple("할 수 있어요","○",t.can),Triple("못 해요","✕",t.no)).forEach{(h,m,l)->if(l.isNotEmpty())Column(Modifier.weight(1f)){Mo(h,15,color,bold=true);l.forEach{Mo("$m $it",15,color)}}}
    }
    if(k.tribe==TownBook.ALL){Spacer(Modifier.height(6.dp));Parts(kind,color,15)}
    Mo("성격은 "+moods[k.mood],15,color,Modifier.padding(top=10.dp))
}
