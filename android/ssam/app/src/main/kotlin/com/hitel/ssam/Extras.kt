package com.hitel.ssam

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.google.gson.Gson
import java.time.DayOfWeek
import java.time.LocalDate

data class Room(val id:String="",val name:String="",val title:String="",val total:Int=0,val others:Int=0,val left:Int=0,val school:Boolean=false,val secret:Boolean=false,val kind:String="")
data class Mine(val room:Room=Room(),val agreed:Boolean=false,val chat:List<String> = emptyList())
data class Rooms(val mine:List<Mine> = emptyList())
data class Pledge(val amount:Int=10000,val picked:List<String> = emptyList(),val sponsor:String="",val note:String="",val state:String="new",val offer:Int=0,val pay:String="",val repeat:Boolean=true,val week:String="",val history:List<String> = emptyList())
data class MissionClass(val id:String,val name:String,val done:List<String>)

private val catalog=listOf(
    Room("seq","대수 · 수리 쌤 · 등촌고","수열 기출 집중 분석",50000,4,1,true,kind="기출문제집"),
    Room("blank","영어 · 리듬 쌤 · 전국","빈칸 추론과 문장 삽입",40000,3,2,kind="수능특강"),
    Room("poem","문학 · 글빛 쌤 · 등촌고","현대시 표현법과 감상",30000,2,3,true,kind="교과서"),
    Room("trig","대수 · 수리 쌤 · 등촌고","삼각함수의 그래프와 주기",50000,3,4,true,kind="교과서"),
    Room("orbit","물리학 · 탐구 쌤 · 전국","행성의 운동",35000,4,5,kind="기출문제집"),
    Room("py","정보 · 코딩 쌤 · 전국","파이썬 알고리즘",45000,2,6,kind="교과서"))

private inline fun <reified T> load(c:Context,key:String,empty:T):T=c.getSharedPreferences("ssam_extra",0).getString(key,null)?.let{Gson().fromJson(it,T::class.java)}?:empty
private fun save(c:Context,key:String,value:Any){c.getSharedPreferences("ssam_extra",0).edit().putString(key,Gson().toJson(value)).apply()}
private fun share(c:Context,text:String){c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"보내기"))}
private fun won(n:Int)="%,d원".format(n)

@Composable private fun Page(title:String,body:@Composable ColumnScope.()->Unit)=Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text(title,fontSize=24.sp,fontWeight=FontWeight.Bold);body()
}
@Composable private fun Act(label:String,enabled:Boolean=true,run:()->Unit)=Button(run,enabled=enabled){Text(label)}
@Composable private fun Pick(label:String,on:Boolean,run:()->Unit)=FilterChip(on,run,{Text(label)})

@Composable fun Together(vm:TutorModel){
    val c=LocalContext.current
    var data by remember{mutableStateOf(load(c,"rooms",Rooms()))}
    var view by remember{mutableStateOf("find")}
    var filter by remember{mutableStateOf("전체")}
    var sort by remember{mutableStateOf("마감순")}
    var input by remember{mutableStateOf("")}
    var private by remember{mutableStateOf(false)}
    var query by remember{mutableStateOf("")}
    fun put(next:Rooms){data=next;save(c,"rooms",next)}
    fun join(r:Room){if(data.mine.none{it.room.id==r.id})put(Rooms(data.mine+Mine(r)));input="";view=r.id}
    fun edit(m:Mine)=put(Rooms(data.mine.map{if(it.room.id==m.room.id)m else it}))
    if(view=="find"){
        val book=vm.book
        // 웹처럼 참여한 방은 목록에서 빼고, 우리 학교는 등촌고를 설정했을 때만 보인다
        val rooms=catalog.withIndex().map{it.index to it.value}.filter{(_,r)->
            data.mine.none{it.room.title==r.title}&&(query.isEmpty()||"${r.name} ${r.title} ${r.kind}".contains(query))&&when(filter){
                "전체"->true;"한 자리 남음"->r.others==4;"우리 학교"->r.school&&book.school.contains("등촌");else->r.kind==filter}
        }.sortedBy{(_,r)->when(sort){"낮은 가격순"->r.total;"참여 많은 순"->-r.others;else->r.left}}
        val year=book.grade.filter(Char::isDigit)
        TogetherFirst(if(book.school.isEmpty())"공동 수강" else book.school+if(year.isEmpty())"" else " ${year}학년",
            rooms,filter,sort,query,{filter=it},{sort=it},{query=it;filter="전체"},
            onMine={view="mine"},onCreate={view="create"},onCode={view="code";input=""},onRoom={view="see:"+it.id},
            onReset={put(Rooms());filter="전체";sort="마감순";query=""})
    }else Page("함께"){
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Pick("방 찾기",false){view="find"};Pick("내 공부방",view=="mine"){view="mine"}
        }
        val mine=data.mine.find{it.room.id==view}
        val preview=catalog.find{"see:"+it.id==view}
        if(view=="create"){
            Text("어떤 강좌를 함께 들을까요?")
            Row{Pick("공개 모집",!private){private=false};Pick("초대 전용",private){private=true}}
            catalog.forEach{r->OutlinedButton({join(r.copy(id="my-"+r.id,others=0,left=7,secret=private))},Modifier.fillMaxWidth()){Text(r.title)}}
        }
        if(view=="code"){
            Text("체험용 초대장 · SSAM25")
            OutlinedTextField(input,{input=it},label={Text("초대 코드")})
            Act("초대장 확인",input.trim().uppercase()=="SSAM25"){view="see:trig"}
        }
        if(preview!=null){
            Text(preview.title,fontWeight=FontWeight.Bold)
            val pay=preview.total/(preview.others+1)
            Text("전체 수강료 ${won(preview.total)}\n참여 시 ${preview.others+1}/5명 · 내 수강료 ${won(pay)}\n최대 추가 부담 ${won(pay-preview.total/5)}\n실제 결제는 없어요.")
            Act("참여하기"){join(preview)}
        }
        if(view=="mine"){
            if(data.mine.isEmpty())Text("아직 참여한 공부방이 없어요")
            data.mine.forEach{m->OutlinedButton({view=m.room.id},Modifier.fillMaxWidth()){Text(m.room.title)}}
        }
        if(mine!=null){
            val r=mine.room
            Text(r.title,fontWeight=FontWeight.Bold)
            Text("모집 방식 ${if(r.secret)"초대 전용" else "공개 모집"}\n참여 인원 ${r.others+1}/5명\n공동 목표: 오늘의 과목별 학습 마치기\n개인 부담액 ${won(r.total/(r.others+1))}")
            Act(if(mine.agreed)"동의 완료 · 결제 대기" else "최종 금액에 동의",!mine.agreed){edit(mine.copy(agreed=true))}
            Act("친구 초대"){share(c,"‘${r.title}’ 같이 공부하자! 체험 초대 코드 SSAM25")}
            Text("공부방 대화 (이 기기에만 저장)")
            mine.chat.forEach{Text("나: $it")}
            OutlinedTextField(input,{input=it},label={Text("메시지")})
            Act("대화 남기기",input.isNotBlank()){edit(mine.copy(chat=mine.chat+input.trim()));input=""}
            Row{TextButton({vm.navigate(Screen.Classes)}){Text("나의 수업에서 이어가기")};TextButton({put(Rooms(data.mine-mine));view="find"}){Text("나가기")}}
        }
    }
}

@Composable fun Missions(vm:TutorModel)=MissionBoard(vm.book.classes.map{e->MissionClass(e.course.id,e.course.name,e.days.filter{it.done}.map{it.date})})

@Composable fun MissionBoard(classes:List<MissionClass>){
    val c=LocalContext.current
    val monday=LocalDate.parse(today()).with(DayOfWeek.MONDAY)
    var p by remember{mutableStateOf(load(c,"pledge",Pledge(week=monday.toString())))}
    var parent by remember{mutableStateOf(false)}
    var custom by remember{mutableStateOf("")}
    fun put(next:Pledge){p=next;save(c,"pledge",next)}
    fun days(m:MissionClass,from:String):Int{val week=(0L..6L).map{LocalDate.parse(from).plusDays(it).toString()};return m.done.distinct().count{it in week}}
    val chosen=classes.filter{it.id in p.picked}
    // 새 주가 되면 지난주를 기록하고 지급 상태를 비운다
    LaunchedEffect(Unit){
        if(p.week!=monday.toString()){
            val ok=chosen.isNotEmpty()&&chosen.all{days(it,p.week)==7}
            val log=if(p.state=="approved")listOf("${p.week} 주 · ${if(ok)"달성" else "미달"} · ${won(p.amount)} · ${p.pay.ifEmpty{"지급 없음"}}") else emptyList()
            put(p.copy(week=monday.toString(),pay="",state=if(p.state=="approved"&&!p.repeat)"new" else p.state,history=log+p.history))
        }
    }
    val success=chosen.isNotEmpty()&&chosen.all{days(it,monday.toString())==7}
    Page(if(parent)"부모님 페이지 미리보기" else "용돈미션"){
        Text("임시 체험: 같은 기기에서만 연결되고 실제 송금은 없어요.")
        TextButton({parent=!parent}){Text(if(parent)"내 화면으로 돌아가기" else "부모님 페이지 열기")}
        chosen.forEach{Text("${it.name} · 이번 주 ${days(it,monday.toString())}/7일")}
        if(parent){
            if(p.state=="pending"){
                Text("${p.sponsor}에게 온 요청: 주 ${won(p.amount)}\n${p.note}")
                Act("약속 승인하기"){put(p.copy(state="approved"));parent=false}
                Act("5,000원 낮춰 제안"){put(p.copy(state="changed",offer=maxOf(1000,p.amount-5000)));parent=false}
                TextButton({put(p.copy(state="rejected"));parent=false}){Text("이번에는 거절하기")}
            }else if(p.state=="approved"&&success&&p.pay.isEmpty())Act("용돈 보냄 표시"){put(p.copy(pay="수령 확인 필요"));parent=false}
            else Text("지금 처리할 요청이 없어요.")
        }else if(p.state=="new"||p.state=="rejected"){
            if(p.state=="rejected")Text("거절됐어요. 조건을 바꿔 다시 요청할 수 있어요.")
            Text("동의한 수업의 하루 목표를 월요일부터 일요일까지 마치면 지급을 요청해요.")
            if(classes.isEmpty())Text("먼저 나의 수업에 강좌를 등록해 주세요.")
            classes.forEach{m->Pick(m.name,m.id in p.picked){put(p.copy(picked=if(m.id in p.picked)p.picked-m.id else p.picked+m.id))}}
            Text("주간 약속 금액 ${won(p.amount)}")
            Row{listOf(5000,10000,20000).forEach{n->Pick(won(n),p.amount==n){put(p.copy(amount=n))}}}
            OutlinedTextField(custom,{v->custom=v.filter(Char::isDigit).take(7);custom.toIntOrNull()?.takeIf{it>0}?.let{put(p.copy(amount=it))}},label={Text("직접 입력")})
            OutlinedTextField(p.sponsor,{put(p.copy(sponsor=it))},label={Text("후원자 이름 또는 관계")})
            OutlinedTextField(p.note,{put(p.copy(note=it))},label={Text("함께 보낼 말")})
            Row{Pick("한 주만",!p.repeat){put(p.copy(repeat=false))};Pick("매주 달성할 때",p.repeat){put(p.copy(repeat=true))}}
            Act("용돈 요청하기",chosen.isNotEmpty()&&p.sponsor.isNotBlank()){put(p.copy(state="pending"))}
        }else when(p.state){
            "pending"->{
                Text("답장을 기다려요")
                Act("요청 공유하기"){share(c,"${p.sponsor}, 일주일 공부를 마치면 용돈 ${won(p.amount)} 약속해 주세요. ${p.note}")}
                TextButton({put(p.copy(state="new"))}){Text("요청 취소")}
            }
            "changed"->{
                Text("새 조건이 왔어요: 주 ${won(p.offer)}")
                Act("제안 수락하기"){put(p.copy(amount=p.offer,state="approved"))}
                TextButton({put(p.copy(state="new"))}){Text("다시 요청하기")}
            }
            else->{
                val paused=p.state=="paused"
                Text(if(paused)"약속을 쉬어 가는 중이에요" else "이번 주 약속 용돈 ${won(p.amount)} · "+p.pay.ifEmpty{if(success)"지급 대기" else "진행 중"})
                if(p.pay=="수령 확인 필요")Act("입금 확인하기"){put(p.copy(pay="수령 완료"))}
                Act(if(paused)"약속 재개" else "잠시 쉬기"){put(p.copy(state=if(paused)"approved" else "paused"))}
                TextButton({put(p.copy(state="new",repeat=false,pay=""))}){Text("약속 종료")}
            }
        }
        if(p.history.isNotEmpty()){Text("지난 기록",fontWeight=FontWeight.Bold);p.history.forEach{Text(it)}}
    }
}
