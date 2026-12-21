package com.hitel.ssai

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import app.rive.runtime.kotlin.RiveAnimationView
import androidx.compose.material.icons.outlined.Home

internal fun reaction(voice:String,running:Boolean,answer:Boolean,error:Boolean,pending:Boolean,pulse:Int,text:String,typing:Boolean,focus:Boolean,welcome:Boolean)=when{
    voice=="mic"->7
    voice=="read"->3
    running->if(answer)3 else 2
    error->6
    pending->2
    pulse>0->pulse
    text.isNotEmpty()->if(typing)4 else 6
    focus->4
    welcome->1
    else->0
}
private const val machine="SSAM Reaction"
@Composable fun SsaiBuddy(pose:Int,lookX:Boolean,lookY:Boolean,width:Dp) {
    val ctx=LocalContext.current
    val bytes=remember{ctx.assets.open("ssam-v5.riv").use{it.readBytes()}}
    val size by animateDpAsState(width,tween(380),label="buddy")
    Box(Modifier.size(size).testTag("buddy-$pose"),contentAlignment=Alignment.Center){
        AndroidView(factory={context->
            RiveAnimationView(context).apply{
                setRiveBytes(bytes,stateMachineName=machine,autoplay=true)
            }
        },modifier=Modifier.requiredSize(size*1.64f,size*1.0933f),update={view->
            val inputs=Triple(pose,lookX,lookY)
            if(view.tag!=inputs){
                view.setNumberState(machine,"reaction",pose.toFloat())
                view.setNumberState(machine,"lookX",if(lookX)1f else 0f)
                view.setNumberState(machine,"lookY",if(lookY)1f else 0f)
                view.tag=inputs
            }
        })
    }
}
@Composable fun VoiceMeter(level:Float) {
    val motion=rememberInfiniteTransition(label="meter")
    val phase by motion.animateFloat(0f,6.283f,infiniteRepeatable(tween(900,easing=LinearEasing)),label="wave")
    Canvas(Modifier.size(150.dp,28.dp)){
        repeat(32){i->
            val x=(i+.5f)*size.width/32f
            val amp=2.dp.toPx()+level.coerceIn(.08f,1f)*size.height*.39f*kotlin.math.abs(kotlin.math.sin(i*.72f+phase))
            drawLine(Blue,Offset(x,size.height/2-amp),Offset(x,size.height/2+amp),2.dp.toPx(),StrokeCap.Round)
        }
    }
}
@Composable fun ActionNav(page:String,select:(String)->Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding(),horizontalAlignment=Alignment.CenterHorizontally){
        HorizontalDivider(color=LineColor)
        Row(Modifier.widthIn(max=520.dp).fillMaxWidth().height(71.dp),verticalAlignment=Alignment.CenterVertically){
            listOf("home" to "홈","chat" to "액션","receive" to "받기","crews" to "AI 크루").forEach{(id,label)->
                val selected=id==page||page=="chatList"&&id=="chat"
                val color=if(selected)Color(0xff314ee9) else Color(0xff647087)
                Column(Modifier.weight(1f).fillMaxHeight().testTag("nav-"+if(id=="chat")"chatList" else id)
                    .clickable{if(!selected||page=="chatList")select(id)},horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.Center){
                    Box(Modifier.size(34.dp,31.dp),contentAlignment=Alignment.Center){
                        if(id=="chat")Canvas(Modifier.size(34.dp,30.dp)){
                            val colors=listOf(0xff18bad4,0xff177cff,0xff4050f7,0xff7354f6)
                            listOf(14,26,20,11).forEachIndexed{i,dp->
                                val x=(4+i*8).dp.toPx()
                                val dy=(dp-5).dp.toPx()/2
                                drawLine(Color(colors[i]),Offset(x+dy*.21f,size.height/2-dy),Offset(x-dy*.21f,size.height/2+dy),5.6.dp.toPx(),StrokeCap.Round)
                            }
                        }else {
                            Icon(when(id){"home"->androidx.compose.material.icons.Icons.Outlined.Home;"receive"->Icons.Default.PhoneInTalk;else->Icons.Default.PersonAddAlt},null,tint=color)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(label,fontSize=13.sp,lineHeight=17.sp,fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,color=color)
                }
            }
        }
    }
}
