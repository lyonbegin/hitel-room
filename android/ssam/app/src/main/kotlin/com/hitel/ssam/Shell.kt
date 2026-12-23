package com.hitel.ssam

// 모든 화면이 함께 쓰는 상단 바. 첫 화면(홈·나의 수업·함께·용돈미션)에는 전체 메뉴, 그 아래 화면에는 뒤로만 둔다
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal val barHeight=56.dp
@Composable internal fun MenuButton(modifier:Modifier=Modifier,go:()->Unit){
    Box(modifier.size(48.dp).clip(CircleShape).clickable(onClick=go).testTag("menu").semantics{contentDescription="전체 메뉴"},contentAlignment=Alignment.Center){
        Icon24("M3 6h18M3 12h18M3 18h18",webInk,24.dp,1.8f)
    }
}
@Composable internal fun BackButton(tint:Color=webInk,tag:String="back",go:()->Unit){
    IconButton(go,Modifier.testTag(tag)){Icon(Icons.Outlined.ChevronLeft,"뒤로",tint=tint)}
}
@Composable internal fun TopBar(title:String,onBack:(()->Unit)?=null,sub:String="",tag:String="back",actions:@Composable RowScope.()->Unit={}){
    Row(Modifier.fillMaxWidth().height(barHeight).background(Color.White).padding(start=if(onBack==null)16.dp else 4.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically){
        if(onBack!=null)BackButton(tag=tag,go=onBack)
        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){
            Text(title,Modifier.weight(1f,fill=false),style=webStyle(20,28,700,webInk),maxLines=1,overflow=TextOverflow.Ellipsis)
            if(sub.isNotEmpty()){Spacer(Modifier.width(8.dp));Word(sub,12,18,400,webMuted)}
        }
        actions()
    }
    Line3()
}
