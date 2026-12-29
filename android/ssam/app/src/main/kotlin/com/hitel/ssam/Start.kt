package com.hitel.ssam

// 공부하는 곳(학교·학원·혼자). 메뉴의 "공부하는 곳"에서만 연다
import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*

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
