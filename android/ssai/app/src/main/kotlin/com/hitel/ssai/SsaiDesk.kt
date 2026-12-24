package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// The "desk" layout the web app uses for receiving calls and managing crews (desk.css).
private val Seam=Color(0xffe7ebf1)
private val Quiet=Color(0xff586477)

/** Set where the parts of a page already have space between them. */
internal val LocalSpaced=compositionLocalOf{false}
@Composable internal fun Spaced(gap:Dp=12.dp,content:@Composable ColumnScope.()->Unit){CompositionLocalProvider(LocalSpaced provides true){Column(Modifier.padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(gap),content=content)}}
/** Header, tabs and a scrolling body. */
@Composable internal fun DeskPage(title:String,nav:Navigation,tabs:List<Pair<String,()->Unit>>,active:Int,
                                  back:Boolean=false,menu:Boolean=!back,link:Pair<String,()->Unit>?=null,right:@Composable RowScope.()->Unit={},content:@Composable ColumnScope.()->Unit){
    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter){
        Column(Modifier.widthIn(max=520.dp).fillMaxSize()){
            Row(Modifier.fillMaxWidth().drawBehind{drawLine(Seam,Offset(0f,size.height),Offset(size.width,size.height),1.dp.toPx())}
                .heightIn(min=60.dp).padding(start=if(back)8.dp else 20.dp,end=8.dp),verticalAlignment=Alignment.CenterVertically){
                if(back)IconTap(SsaiIcons.Back,"뒤로",action=nav::back)
                Label(title,22f,800,modifier=Modifier.weight(1f))
                right()
                if(menu)MenuTap(nav)
            }
            if(tabs.isNotEmpty())DeskTabs(tabs,active,link)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp)){
                content();Spacer(Modifier.height(22.dp))
            }
        }
    }
}
/** The inner menu of a tab, with room for one plain link at its end. */
@Composable internal fun DeskTabs(tabs:List<Pair<String,()->Unit>>,active:Int,link:Pair<String,()->Unit>?=null){
            Row(Modifier.fillMaxWidth().drawBehind{drawLine(Seam,Offset(0f,size.height),Offset(size.width,size.height),1.dp.toPx())}.padding(horizontal=20.dp),
                horizontalArrangement=Arrangement.spacedBy(23.dp)){
                tabs.forEachIndexed{i,(name,open)->
                    Box(Modifier.height(44.dp).width(IntrinsicSize.Max).semantics{selected=i==active}.clickable(role=Role.Tab){if(i!=active)open()},contentAlignment=Alignment.Center){
                        Label(name,15f,if(i==active)750 else 500,if(i==active)Blue else Quiet,lines=1)
                        if(i==active)Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Blue,RoundedCornerShape(3.dp)))
                    }
                }
                if(link!=null){Spacer(Modifier.weight(1f));Box(Modifier.height(44.dp).testTag("thread-list").clickable(role=Role.Button,onClick=link.second),contentAlignment=Alignment.Center){Label(link.first,13f,600,Quiet,lines=1)}}
            }
}

@Composable internal fun DeskHeading(title:String,link:String="",open:()->Unit={}){
    val close=LocalSpaced.current
    Row(Modifier.fillMaxWidth().padding(top=if(close)10.dp else 20.dp,bottom=if(close)0.dp else 8.dp).heightIn(min=if(close)30.dp else 38.dp),verticalAlignment=Alignment.CenterVertically){
        Label(title,18f,750,modifier=Modifier.weight(1f))
        if(link.isNotEmpty())DeskLink(link,open)
    }
}
@Composable internal fun DeskLink(text:String,open:()->Unit){
    Box(Modifier.heightIn(min=38.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick=open).padding(horizontal=2.dp),contentAlignment=Alignment.CenterStart){
        Label(text,13f,600,Blue)
    }
}
@Composable internal fun DeskInfo(text:String,modifier:Modifier=Modifier){Label(text,13f,400,Quiet,modifier,line=1.55f)}
@Composable internal fun DeskCard(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.fillMaxWidth().border(1.dp,Seam,RoundedCornerShape(22.dp)).padding(horizontal=14.dp,vertical=4.dp),content=content)
}
@Composable internal fun DeskZero(title:String,detail:String=""){
    Column(Modifier.fillMaxWidth().padding(vertical=13.dp).background(Color(0xfff1f4fa),RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=25.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        Label(title,15f,700,align=androidx.compose.ui.text.style.TextAlign.Center)
        if(detail.isNotEmpty())Label(detail,13f,400,Quiet,align=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** A numbered or iconed list row. */
@Composable internal fun DeskRow(title:String,detail:String="",lead:(@Composable ()->Unit)?=null,chevron:Boolean=true,open:(()->Unit)?=null){
    Row(Modifier.fillMaxWidth().heightIn(min=58.dp).then(if(open==null)Modifier else Modifier.clickable(onClick=open)).padding(vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        lead?.invoke()
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
            Label(title,15f,650)
            if(detail.isNotEmpty())Label(detail,13f,400,Quiet,line=1.5f)
        }
        if(chevron)Icon(SsaiIcons.Next,null,Modifier.size(16.dp),tint=Color(0xff879693))
    }
}
@Composable internal fun DeskBadge(text:String="",icon:ImageVector?=null,size:Dp=34.dp){
    Box(Modifier.size(size).background(Color(0xffeef2ff),RoundedCornerShape(size/3)),contentAlignment=Alignment.Center){
        if(icon!=null)Icon(icon,null,Modifier.size(size*.52f),tint=Blue) else Label(text,16f,750,Blue)
    }
}

/** The web app's button styles: filled, soft or outlined. */
@Composable internal fun DeskButton(text:String,modifier:Modifier=Modifier.fillMaxWidth(),icon:ImageVector?=null,background:Color=Blue,color:Color=Color.White,
                                    outline:Color?=null,enabled:Boolean=true,open:()->Unit){
    val shape=RoundedCornerShape(14.dp)
    Row(modifier.heightIn(min=48.dp).alpha(if(enabled)1f else .4f).clip(shape).background(background).then(if(outline==null)Modifier else Modifier.border(1.dp,outline,shape))
        .clickable(enabled,role=Role.Button,onClick=open).padding(horizontal=10.dp,vertical=9.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
        if(icon!=null){Icon(icon,null,Modifier.size(19.dp),tint=color);Spacer(Modifier.width(6.dp))}
        Label(text,14f,650,color,align=androidx.compose.ui.text.style.TextAlign.Center)
    }
}
