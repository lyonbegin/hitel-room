package com.hitel.ssam

import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.rive.runtime.kotlin.core.Rive

val blue=Color(0xFF325DE9)
val green=Color(0xFF00836C)
val gray=Color(0xFF626A77)
val ink=Color(0xFF182232)
val soft=Color(0xFFF4F7FF)
val round=RoundedCornerShape(16.dp)
class MainActivity:ComponentActivity(){
    val model by viewModels<TutorModel>()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The original artboard uses solid paths. The Canvas backend also supports
        // devices where the default GPU renderer produces a transparent texture.
        @Suppress("DEPRECATION")
        Rive.init(applicationContext, app.rive.runtime.kotlin.core.RendererType.Canvas)
        // 앱이 꺼지기 전에 맡겨 둔 새 책 만들기를 이어 간다
        Remake.wake(this)
        setContent {
            val vm=model
            MaterialTheme(colorScheme=lightColorScheme(primary=blue,background=Color.White,surface=Color.White,onSurface=ink)){
                BackHandler(vm.screen!=Screen.Home){if(vm.screen==Screen.Explore)vm.back() else if(vm.screen==Screen.Reader)vm.leaveBook() else vm.navigate(if(vm.screen==Screen.Tutor)vm.origin else Screen.Home)}
                Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                    val tutor=vm.screen==Screen.Tutor
                    if(vm.screen==Screen.Reader)Box(Modifier.widthIn(max=900.dp).fillMaxSize()){ReaderScreen(vm)}
                    else Column(Modifier.widthIn(max=if(tutor)520.dp else 466.dp).fillMaxSize()){
                        if(tutor)key(vm.session.id){Tutor(vm)}
                        else {
                            Box(Modifier.weight(1f)){when(vm.screen){Screen.Home->if(vm.explore.example)ExampleHome(vm) else Home(vm);Screen.Together->Together(vm);Screen.Missions->Missions(vm);Screen.Explore->ExploreScreens(vm);else->Learn(vm)}}
                            if(vm.screen!=Screen.Missions)BottomNav(vm)
                        }
                    }
                    Overlays(vm)
                    ReminderClock(vm)
                }
            }
        }
    }
    override fun onStop(){if(!model.reader.active)model.reader.pause();model.save();super.onStop()}
}

@Composable fun Heading(text:String,size:Int=20){Text(text,fontSize=size.sp,lineHeight=(size+8).sp,fontWeight=FontWeight.Bold,color=ink)}
@Composable fun Small(text:String,color:Color=gray,modifier:Modifier=Modifier){Text(text,modifier,fontSize=13.sp,lineHeight=19.sp,color=color)}
@Composable fun Chip(text:String,active:Boolean=false,modifier:Modifier=Modifier,action:()->Unit){
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if(active)blue else soft).clickable(onClick=action).padding(horizontal=13.dp,vertical=11.dp)){
        Text(text,color=if(active)Color.White else ink,fontSize=14.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium)
    }
}
