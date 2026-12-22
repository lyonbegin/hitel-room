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
                            if(vm.screen==Screen.Home)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                                TextButton({vm.navigate(Screen.Together)}){Text("함께")}
                                TextButton({vm.navigate(Screen.Missions)}){Text("용돈미션")}
                            }
                            HorizontalDivider(color=Color(0xFFE6EAF1))
                            Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceEvenly){
                                listOf("홈" to Icons.Outlined.Home,"나의 수업" to Icons.Outlined.MenuBook,"1:1 쌤" to Icons.Outlined.AutoAwesome).forEachIndexed{i,item->
                                    val tint=if(vm.screen.ordinal==i)blue else gray
                                    Column(Modifier.weight(1f).clickable{when(i){0->vm.navigate(Screen.Home);1->vm.navigate(Screen.Classes);else->vm.open()}}.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                                        Icon(item.second,null,tint=tint)
                                        Text(item.first,color=tint,fontSize=12.sp,fontWeight=FontWeight.Bold)
                                    }
                                }
                            }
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
@Composable fun Home(vm:TutorModel){
    val data=vm.data
    var sub by rememberSaveable{mutableStateOf("")}
    var goal by rememberSaveable{mutableStateOf("")}
    var search by rememberSaveable{mutableStateOf("")}
    var edit by remember{mutableStateOf(false)}
    val profile=vm.book
    val featured=data.courses.filter{it.id in listOf(0,5,8,11,16)}
    fun start(request:String,scene:Scene?=null){
        val p=Plan(sub.ifEmpty{scene?.sub.orEmpty()},profile.grade.ifEmpty{scene?.grade.orEmpty()},goal.ifBlank{"전체 강좌"},
            scene?.title?:listOf(sub,goal).filter{it.isNotBlank()}.joinToString(" ").ifBlank{"맞춤 수업"},
            scene?.min?:if(goal=="짧은 수업")15 else 20,units=scene?.units?.map{it.first()}.orEmpty())
        vm.start(if(scene==null)p.revise(request,data.subjects)else p,request)
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        item{
            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically){
                Text("쌤",color=blue,fontSize=30.sp,fontWeight=FontWeight.Black)
                Spacer(Modifier.weight(1f))
                TextButton({edit=true}){Text((profile.school+" "+profile.grade).trim().ifEmpty{"학교·학년 설정"}+"  〉")}
            }
        }
        item{
            Row(Modifier.padding(horizontal=18.dp).fillMaxWidth().border(1.dp,blue,round).padding(start=14.dp),verticalAlignment=Alignment.CenterVertically){
                androidx.compose.foundation.text.BasicTextField(search,{search=it},Modifier.weight(1f),singleLine=true,
                    textStyle=MaterialTheme.typography.bodyLarge,decorationBox={inner->if(search.isEmpty())Small("과목이나 공부할 내용을 입력하세요");inner()})
                IconButton({if(search.isNotBlank())start(search) else vm.open()}){Icon(Icons.Outlined.Search,"쌤과 수업 찾기",tint=blue)}
            }
        }
        item{LazyRow(contentPadding=PaddingValues(horizontal=14.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(listOf("")+data.subjects){s->
                Text(s.ifEmpty{"추천"},color=if(s==sub)blue else gray,fontWeight=FontWeight.Bold,
                    modifier=Modifier.clickable{sub=s;goal=""}.padding(7.dp))
            }
        }}
        if(sub==""&&goal=="")item{
            val pager=rememberPagerState{featured.size}
            val ctx=LocalContext.current
            HorizontalPager(pager,contentPadding=PaddingValues(horizontal=18.dp),pageSpacing=10.dp){index->
                val c=featured[index]
                val photo=remember(c.id){runCatching{ctx.assets.open("study-photos/"+c.id+".webp").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
                Box(Modifier.fillMaxWidth().height(190.dp).clip(round).background(blue).clickable{start(c.title+" 수업을 저에게 맞게 설계해 주세요.",c)}){
                    photo?.let{Image(it,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE8142249),Color(0x44142249)))))
                    Column(Modifier.fillMaxHeight().padding(20.dp),verticalArrangement=Arrangement.SpaceBetween){
                        Small(c.grade+"   ·   "+c.sub,Color.White)
                        Text(c.need,fontSize=22.sp,lineHeight=31.sp,fontWeight=FontWeight.Bold,color=Color.White)
                        Small("쌤과 수업 정하기   〉",Color.White)
                    }
                    SmallCounter(index+1,featured.size)
                }
            }
        }
        item{Row(Modifier.fillMaxWidth().padding(horizontal=8.dp)){
            data.quick.forEachIndexed{i,q->
                val color=Color(android.graphics.Color.parseColor(q[2]))
                Column(Modifier.weight(1f).clickable{goal=if(goal==q[1])"" else q[1]}.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Box(Modifier.size(44.dp).background(if(goal==q[1])color else Color(android.graphics.Color.parseColor(q[3])),round),contentAlignment=Alignment.Center){
                        Icon(listOf(Icons.Outlined.EditNote,Icons.Outlined.School,Icons.Outlined.MenuBook,Icons.Outlined.Schedule,Icons.Outlined.GridView)[i],null,tint=if(goal==q[1])Color.White else color)
                    }
                    Spacer(Modifier.height(6.dp));Text(q[1],fontSize=12.sp,color=ink,fontWeight=FontWeight.SemiBold)
                }
            }
        }}
        item{
            val examples=data.goals[goal]?:data.examples[sub]?:listOf("고1 수학, 하루 20분씩 개념부터","영어 내신을 2주 동안 준비할래요","국어 독서 문제를 매일 3개씩 풀래요")
            Column(Modifier.padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Heading(if(sub+goal=="")"어떤 수업을 찾으세요?" else "$sub $goal 수업 정하기".trim())
                Small("예시를 고르면 쌤과 시간과 분량을 조정할 수 있어요.")
                examples.forEachIndexed{i,e->Chip(e,false,Modifier.fillMaxWidth().testTag("example$i")){start(e)}}
                if(sub+goal!="")Chip("쌤에게 직접 요청하기",true){start("$sub $goal 수업을 추천해 주세요.".trim())}
            }
        }
        if(profile.sessions.isNotEmpty())item{
            Column(Modifier.padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Heading("최근 대화",17)
                profile.sessions.take(3).forEach{s->Chip(s.name+"   〉",false,Modifier.fillMaxWidth()){vm.open(s)}}
            }
        }
    }
    if(edit){
        var school by remember{mutableStateOf(profile.school)}
        var grade by remember{mutableStateOf(profile.grade)}
        AlertDialog(onDismissRequest={edit=false},title={Heading("학교와 학년")},text={
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                OutlinedTextField(school,{school=it},label={Text("학교")},singleLine=true)
                OutlinedTextField(grade,{grade=it},label={Text("학년 (예시 중2, 고1)")},singleLine=true)
            }
        },confirmButton={TextButton({vm.configure(school.trim(),grade.trim());edit=false}){Text("저장")}})
    }
}
@Composable private fun BoxScope.SmallCounter(i:Int,n:Int){
    Text("$i / $n",Modifier.align(Alignment.BottomEnd).padding(14.dp).background(Color(0x77000000),round).padding(horizontal=9.dp,vertical=3.dp),color=Color.White,fontSize=11.sp)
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
