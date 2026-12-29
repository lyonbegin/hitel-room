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
        Cloud.init(this)
        // 앱이 꺼지기 전에 맡겨 둔 새 책 만들기를 이어 간다
        Remake.wake(this)
        Village.attach(this,model);model.settle();Belong.load(this);Start.load(this,Town.book.villages.isEmpty()&&model.book.classes.isEmpty())
        setContent {
            val vm=model
            MaterialTheme(colorScheme=lightColorScheme(primary=blue,background=Color.White,surface=Color.White,onSurface=ink)){
                BackHandler(vm.screen!=Screen.Home){if(vm.screen==Screen.Explore)vm.back() else if(vm.screen==Screen.Reader)vm.leaveBook() else vm.navigate(if(vm.screen==Screen.Tutor)vm.origin else Screen.Home)}
                Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                    val tutor=vm.screen==Screen.Tutor
                    if(!Start.done)Box(Modifier.widthIn(max=520.dp).fillMaxSize()){StartFlow(vm)}
                    else if(vm.screen==Screen.Reader)Box(Modifier.widthIn(max=900.dp).fillMaxSize()){ReaderScreen(vm)}
                    else Column(Modifier.widthIn(max=if(tutor)520.dp else 466.dp).fillMaxSize()){
                        if(tutor)key(vm.session.id){Tutor(vm)}
                        else {
                            Box(Modifier.weight(1f)){when(vm.screen){Screen.Home->if(vm.explore.example)ExampleHome(vm) else if(Town.book.villages.isEmpty())FirstHome(vm) else World(vm);Screen.Together->if(Cloud.on("together"))Together(vm) else Resting(vm,"함께");Screen.Missions->if(Cloud.on("mission"))Missions(vm) else Resting(vm,"용돈미션");Screen.Explore->ExploreScreens(vm);else->Learn(vm)}}
                            if(vm.screen!=Screen.Missions||!Cloud.on("mission"))WeekNav(vm)
                        }
                    }
                    Overlays(vm)
                    BackHandler(vm.screen==Screen.Home&&Town.book.villages.isNotEmpty()&&!vm.explore.example){Village.back{if(!it)finish()}}
                    ReminderClock(vm)
                    CloudGate(vm)
                }
            }
        }
    }
    override fun onStart(){super.onStart();Village.awake()}
    override fun onStop(){Village.sleep();if(!model.reader.active)model.reader.pause();model.save();if(!model.gone)Sync.now(model);super.onStop()}
    /** 로그인·로그아웃으로 주인이 바뀌면 폰의 기록을 갈아 끼우고 화면을 새로 연다 */
    fun switchTo(who:String){
        val old=model
        old.save();old.gone=true;Remake.reset();Village.leave()
        viewModelStore.clear()
        People.swap(applicationContext,who)
        recreate()
    }
}

@Composable fun Heading(text:String,size:Int=20){Text(text,fontSize=size.sp,lineHeight=(size+8).sp,fontWeight=FontWeight.Bold,color=ink)}
@Composable fun Small(text:String,color:Color=gray,modifier:Modifier=Modifier){Text(text,modifier,fontSize=13.sp,lineHeight=19.sp,color=color)}
@Composable fun Chip(text:String,active:Boolean=false,modifier:Modifier=Modifier,action:()->Unit){
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if(active)blue else soft).clickable(onClick=action).padding(horizontal=13.dp,vertical=11.dp)){
        Text(text,color=if(active)Color.White else ink,fontSize=14.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium)
    }
}
