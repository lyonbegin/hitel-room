package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The web app's typeface, bundled from its own variable font file. */
@OptIn(ExperimentalTextApi::class)
val Pretendard=FontFamily(listOf(400,500,600,700,800,900).map{w->
    Font(R.font.pretendard,FontWeight(w),variationSettings=FontVariation.Settings(FontVariation.weight(w)))
})

internal fun ssaiTypography():Typography {
    val base=Typography()
    fun TextStyle.web()=copy(fontFamily=Pretendard,letterSpacing=(-0.02).em)
    return Typography(
        displayLarge=base.displayLarge.web(),displayMedium=base.displayMedium.web(),displaySmall=base.displaySmall.web(),
        headlineLarge=base.headlineLarge.web(),headlineMedium=base.headlineMedium.web(),headlineSmall=base.headlineSmall.web(),
        titleLarge=base.titleLarge.web(),titleMedium=base.titleMedium.web(),titleSmall=base.titleSmall.web(),
        bodyLarge=base.bodyLarge.web(),bodyMedium=base.bodyMedium.web(),bodySmall=base.bodySmall.web(),
        labelLarge=base.labelLarge.web(),labelMedium=base.labelMedium.web(),labelSmall=base.labelSmall.web())
}

/** Text in the web app's sizes: CSS px map to sp one to one. */
@Composable fun Label(text:String,size:Float,weight:Int=400,color:Color=Ink,modifier:Modifier=Modifier,lines:Int=Int.MAX_VALUE,line:Float=1.35f,
                      align:androidx.compose.ui.text.style.TextAlign?=null) {
    Text(text,modifier,color=color,fontSize=size.sp,lineHeight=(size*line).sp,fontWeight=FontWeight(weight),maxLines=lines,
        overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,textAlign=align)
}

/** The four slanted bars of the SSAI mark. */
@Composable fun Mark(height:Dp=31.dp) {
    Canvas(Modifier.size(height*1.1f,height)){
        val unit=size.height/31f
        listOf(Color(0xff18bad4) to 14,Color(0xff177cff) to 26,Color(0xff4050f7) to 20,Color(0xff7354f6) to 11).forEachIndexed{i,(color,h)->
            val x=(4.6f+i*8.3f)*unit
            val half=(h-5.6f)*unit/2
            drawLine(color,Offset(x+half*.21f,center.y-half),Offset(x-half*.21f,center.y+half),5.6f*unit,StrokeCap.Round)
        }
    }
}

@Composable fun IconTap(icon:ImageVector,label:String,modifier:Modifier=Modifier,size:Dp=22.dp,tint:Color=Ink,box:Dp=44.dp,action:()->Unit) {
    Box(modifier.size(box).clip(CircleShape).clickable(role=Role.Button,onClick=action),contentAlignment=Alignment.Center){
        Icon(icon,label,Modifier.size(size),tint=tint)
    }
}

/** A rounded filter chip: dark or blue when chosen. */
@Composable fun Pill(text:String,chosen:Boolean=false,chosenColor:Color=Color(0xff182339),action:()->Unit) {
    Box(Modifier.heightIn(min=38.dp).clip(RoundedCornerShape(22.dp)).background(if(chosen)chosenColor else Color(0xfff2f5fa))
        .clickable(onClick=action).padding(horizontal=15.dp),contentAlignment=Alignment.Center){
        Label(text,14f,630,if(chosen)Color.White else Color(0xff485269),lines=1)
    }
}

/** One day of the week, as wide as its cell. */
@Composable fun DayDot(text:String,on:Boolean,modifier:Modifier,action:()->Unit) {
    Box(modifier.heightIn(min=44.dp).clip(RoundedCornerShape(14.dp)).background(if(on)Blue else Color(0xfff1f4fa)).clickable(role=Role.Checkbox,onClick=action),contentAlignment=Alignment.Center){Label(text,14f,650,if(on)Color.White else Muted)}
}

/** A soft, full-width-in-its-cell button with an optional icon. */
@Composable fun SoftButton(text:String,modifier:Modifier=Modifier,icon:ImageVector?=null,size:Float=15f,background:Color=Color(0xfff3f6fb),
                           color:Color=Ink,iconTint:Color=Blue,min:Dp=54.dp,action:()->Unit) {
    Row(modifier.heightIn(min=min).clip(RoundedCornerShape(14.dp)).background(background).clickable(onClick=action).padding(horizontal=10.dp,vertical=8.dp),
        horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        if(icon!=null){Icon(icon,null,Modifier.size(19.dp),tint=iconTint);Spacer(Modifier.width(7.dp))}
        Label(text,size,640,color,align=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** A bottom sheet with the web app's title row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Sheet(title:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    ModalBottomSheet(onDismissRequest=close,containerColor=Color.White,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,bottom=26.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Label(title,20f,760,modifier=Modifier.weight(1f))
                IconTap(Lucide.X,"닫기",action=close)
            }
            content()
        }
    }
}

/** A tappable line in a sheet or list, with a divider under it. */
@Composable fun ChoiceRow(text:String,icon:ImageVector?=null,chosen:Boolean=false,action:()->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=54.dp).clickable(onClick=action).padding(horizontal=10.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
        Label(text,16f,if(chosen)710 else 580,if(chosen)Blue else Ink,Modifier.weight(1f))
        if(icon!=null)Icon(icon,null,Modifier.size(20.dp),tint=if(chosen)Blue else Muted)
    }
    HorizontalDivider(color=LineColor)
}
