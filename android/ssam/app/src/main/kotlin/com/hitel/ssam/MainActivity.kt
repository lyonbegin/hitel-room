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
import java.time.LocalDate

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
        setContent {
            val vm=model
            MaterialTheme(colorScheme=lightColorScheme(primary=blue,background=Color.White,surface=Color.White,onSurface=ink)){
                BackHandler(vm.screen!=Screen.Home){vm.navigate(if(vm.screen==Screen.Tutor)vm.origin else Screen.Home)}
                Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                    val tutor=vm.screen==Screen.Tutor
                    Column(Modifier.widthIn(max=if(tutor)520.dp else 466.dp).fillMaxSize()){
                        if(tutor)key(vm.session.id){Tutor(vm)}
                        else {
                            Box(Modifier.weight(1f)){when(vm.screen){Screen.Home->Home(vm);Screen.Together->Together(vm);Screen.Missions->Missions(vm);else->MyClasses(vm)}}
                            if(vm.screen!=Screen.Missions)BottomNav(vm)
                        }
                    }
                }
            }
        }
    }
    override fun onStop(){model.save();super.onStop()}
}

@Composable fun Heading(text:String,size:Int=20){Text(text,fontSize=size.sp,lineHeight=(size+8).sp,fontWeight=FontWeight.Bold,color=ink)}
@Composable fun Small(text:String,color:Color=gray){Text(text,fontSize=13.sp,lineHeight=19.sp,color=color)}
@Composable fun Chip(text:String,active:Boolean=false,modifier:Modifier=Modifier,action:()->Unit){
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(if(active)blue else soft).clickable(onClick=action).padding(horizontal=13.dp,vertical=11.dp)){
        Text(text,color=if(active)Color.White else ink,fontSize=14.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium)
    }
}
@Composable fun MyClasses(vm:TutorModel){
    var tomorrow by remember{mutableStateOf(false)}
    val date=LocalDate.parse(today()).plusDays(if(tomorrow)1L else 0L).toString()
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        item{Heading("나의 수업",25)}
        if(vm.book.classes.isEmpty())item{
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                Small("쌤과 강좌를 확정하면 오늘의 목표가 여기에 표시돼요.")
                Chip("강좌 찾기",true){vm.navigate(Screen.Home)}
            }
        }else item{
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
                Chip("오늘",!tomorrow){tomorrow=false};Chip("내일",tomorrow){tomorrow=true};Small(date)
            }
        }
        items(vm.book.classes,key={it.course.id}){row->
            val d=remember(date,row){row.day(date)}
            var editing by remember(date){mutableStateOf(false)}
            Column(Modifier.fillMaxWidth().background(soft,round).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Small(row.plan.teacher+"쌤  ·  "+row.plan.description,blue)
                Heading(row.course.name,18)
                if(row.plan.book.isNotBlank())Small(row.plan.book)
                HorizontalDivider(color=Color(0xFFD9E1F0))
                Heading(if(tomorrow)"내일의 목표" else "오늘의 목표",15)
                if(editing){
                    var value by remember{mutableStateOf(d.goal)}
                    OutlinedTextField(value,{value=it},label={Text("학습 목표")})
                    Chip("목표 저장",true){if(value.isNotBlank()){vm.updateDay(row.course.id,d.copy(goal=value));editing=false}}
                }else{
                    Text(d.goal,color=ink)
                    Small("필수 "+d.report.progress+" / "+d.quantity+"문제  ·  "+if(d.done)"이해 확인 완료" else if(!d.report.required)"쌤의 확인 요청에 답해 주세요" else "이해 확인이 남았어요",if(d.done)green else gray)
                    if(d.report.feedback.isNotBlank())Small(d.report.feedback)
                    if(d.report.question.isNotBlank()&&!d.done)Small(d.report.question,blue)
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        if(!tomorrow)Chip("1:1 쌤 수업",true,Modifier.testTag("lesson")){vm.lesson(row)}
                        if(d.report.progress==0&&vm.book.sessions.none{it.id==d.thread&&it.turns.isNotEmpty()})Chip("목표 수정"){editing=true}
                    }
                }
                row.days.filter{it.date<date}.sortedByDescending{it.date}.take(7).forEach{old->
                    Small(old.date+"  "+if(old.done)"완료" else "진행 "+old.report.progress+"/"+old.quantity)
                }
            }
        }
    }
}
