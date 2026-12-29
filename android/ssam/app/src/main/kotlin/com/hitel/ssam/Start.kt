package com.hitel.ssam

// 처음 켰을 때: 이 앱이 무엇인지 세 장으로 보여 주고, 어디에서 공부하는지 묻는다. 그림은 진짜 게임 화면이다
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch

object Start{
    var done by mutableStateOf(true)
        private set
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("ssam_start",0)
    fun load(c:Context,fresh:Boolean){done=prefs(c).getBoolean("done",false)||!fresh}
    fun finish(c:Context){prefs(c).edit().putBoolean("done",true).apply();done=true}
}
/** 공부하는 곳. 우리 반 마을을 찾을 때만 쓴다 */
data class Belong(val kind:String="",val school:String="",val grade:String="",val room:String="",val academy:String="",val group:String=""){
    /** 같은 반이면 같은 말이 된다. 반을 적지 않았으면 비어 있다 */
    val key get()=when{kind=="학교"&&school.isNotBlank()&&room.isNotBlank()->"학교|$school|$grade|$room";kind=="학원"&&academy.isNotBlank()&&group.isNotBlank()->"학원|$academy|$group";else->""}
    val label get()=when(kind){"학교"->listOf(school,grade,if(room.isNotBlank())"${room}반" else "").filter{it.isNotBlank()}.joinToString(" ");"학원"->listOf(academy,group).filter{it.isNotBlank()}.joinToString(" ");else->"혼자 공부해요"}
    companion object{
        var now by mutableStateOf(Belong())
            private set
        fun load(c:Context){now=runCatching{json.fromJson(c.applicationContext.getSharedPreferences("ssam_extra",0).getString("belong",null),Belong::class.java)}.getOrNull()?:Belong()}
        fun keep(c:Context,b:Belong){now=b;c.applicationContext.getSharedPreferences("ssam_extra",0).edit().putString("belong",json.toJson(b)).apply()}
    }
}

private val night=Color(0xFF2B2459)
@Composable private fun Art(name:String,modifier:Modifier){
    val c=LocalContext.current
    val pic=remember(name){runCatching{c.assets.open("start/$name.webp").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
    if(pic!=null)Image(pic,null,modifier,contentScale=ContentScale.Crop)
}
@Composable private fun Slide(name:String,title:String,line:String,art:@Composable BoxScope.()->Unit={Art(name,Modifier.fillMaxSize())})=Column(Modifier.fillMaxSize()){
    Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){art();Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(90.dp).background(Brush.verticalGradient(listOf(Color.Transparent,night))))}
    Text(title,Modifier.fillMaxWidth().padding(horizontal=24.dp),color=Color.White,fontSize=27.sp,lineHeight=37.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
    Text(line,Modifier.fillMaxWidth().padding(start=28.dp,end=28.dp,top=8.dp,bottom=10.dp),color=Color(0xFFD9D3F2),fontSize=16.sp,lineHeight=24.sp,textAlign=TextAlign.Center)
}
@Composable fun StartFlow(vm:TutorModel){
    var asking by rememberSaveable{mutableStateOf(false)}
    if(asking){BackHandler{asking=false};BelongPage(vm,"어디에서 공부해요?",{asking=false}){Start.finish(it)};return}
    val pager=rememberPagerState{3};val scope=rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(night).testTag("start")){
        HorizontalPager(pager,Modifier.weight(1f)){n->when(n){
            0->Slide("worlds","교재마다 마을이 하나씩","공부하는 만큼 내 마을이 늘어나요")
            1->Slide("","문제를 풀면 몬을 만나요","셋 가운데 하나를 골라 데려가세요"){
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFB9688E),Color(0xFF5B3F86),night))))
                Row(Modifier.fillMaxWidth().padding(horizontal=18.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(0 to 0,18 to 1,11 to 3).forEach{(k,t)->Column(Modifier.weight(1f).background(Color(0x26FFFFFF),RoundedCornerShape(20.dp)).padding(vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    MonPic(k,Modifier.size(104.dp));Text(traits[t],color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold)}}}
            }
            else->Slide("build","몬들이 일하고 마을을 지어요","몬이 낸 세금은 배터리가 되고, 배터리로 또 공부해요")
        }}
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement=Arrangement.Center){repeat(3){Box(Modifier.padding(4.dp).size(if(it==pager.currentPage)20.dp else 8.dp,8.dp).background(if(it==pager.currentPage)Color.White else Color(0x66FFFFFF),CircleShape))}}
        Box(Modifier.padding(start=20.dp,end=20.dp,bottom=20.dp).fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFD45E)).clickable{if(pager.currentPage<2)scope.launch{pager.animateScrollToPage(pager.currentPage+1)} else asking=true}.testTag("start-next"),contentAlignment=Alignment.Center){
            Text(if(pager.currentPage<2)"다음" else "시작하기",color=night,fontSize=18.sp,fontWeight=FontWeight.Bold)}
    }
}

@Composable private fun AskLine(label:String)=Para(label,15,22,600,modifier=Modifier.padding(top=14.dp))
/** 소속 고르기. 이름이나 전화번호는 묻지 않는다 */
@Composable fun BelongPage(vm:TutorModel,title:String,back:()->Unit,done:(Context)->Unit){
    val c=LocalContext.current;val old=Belong.now;val p=vm.profile
    var kind by rememberSaveable{mutableStateOf(old.kind)}
    var school by rememberSaveable{mutableStateOf(old.school.ifEmpty{p?.school.orEmpty()})}
    var level by rememberSaveable{mutableStateOf(p?.level?:"중")};var grade by rememberSaveable{mutableIntStateOf(p?.grade?:1)}
    var room by rememberSaveable{mutableStateOf(old.room)};var academy by rememberSaveable{mutableStateOf(old.academy)};var group by rememberSaveable{mutableStateOf(old.group)}
    val levels=listOf("초","중","고");val top=if(level=="초")6 else 3
    val ready=when(kind){"학교"->school.isNotBlank();"학원"->academy.isNotBlank();"혼자"->true;else->false}
    Column(Modifier.fillMaxSize().background(Color.White).testTag("belong")){
        TopBar(title,back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=14.dp)){
            for((k,t) in listOf("학교" to "학교, 학년, 반으로 우리 반 마을을 찾아요","학원" to "학원과 수강반으로 함께 짓는 마을을 찾아요","혼자" to "내 마을만 지어요. 나중에 바꿀 수 있어요"))
                Box(Modifier.testTag("belong-$k")){Choice({kind=k},kind==k){Para(if(k=="혼자")"혼자 할래요" else k,17,25,700);Para(t,14,21,400,webMuted)}}
            if(kind=="학교"){
                AskLine("학교 이름");Field(school,{school=it},Modifier.testTag("belong-school"),"예: 한빛중학교",limit=40)
            }
            if(kind=="학교"||kind=="학원"||kind=="혼자"){
                AskLine("학년");Seg(listOf("초등","중등","고등"),levels.indexOf(level)){level=levels[it];grade=grade.coerceAtMost(if(level=="초")6 else 3)}
                Seg((1..top).map{"$it"},grade-1){grade=it+1}
            }
            if(kind=="학교"){AskLine("반 (없으면 비워 두세요)");Field(room,{v->room=v.filter{it.isLetterOrDigit()}},Modifier.testTag("belong-room"),"예: 3",limit=10)}
            if(kind=="학원"){AskLine("학원 이름");Field(academy,{academy=it},hint="예: 한빛학원",limit=40);AskLine("수강반");Field(group,{group=it},hint="예: 중2 수학 화목반",limit=40)}
            if(kind=="학교"||kind=="학원")Muted13("반 친구에게는 마을 이름과 사람 수만 보여요. 마을에 들어오려면 초대 코드가 있어야 해요.",Modifier.padding(top=12.dp))
        }
        Box(Modifier.padding(16.dp)){Btn("다음",Modifier.testTag("belong-go"),enabled=ready){
            Belong.keep(c,Belong(kind,school.trim(),level+grade,room.trim(),academy.trim(),group.trim()))
            vm.configure(if(kind=="학교")school.trim() else vm.book.school,level+grade);done(c)
        }}
    }
}
