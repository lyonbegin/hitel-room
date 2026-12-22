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

data class Pledge(val amount:Int=10000,val picked:List<String> = emptyList(),val sponsor:String="",val note:String="",val state:String="new",val offer:Int=0,val pay:String="",val repeat:Boolean=true,val week:String="",val history:List<String> = emptyList())
data class MissionClass(val id:String,val name:String,val done:List<String>)

private inline fun <reified T> load(c:Context,key:String,empty:T):T=c.getSharedPreferences("ssam_extra",0).getString(key,null)?.let{Gson().fromJson(it,T::class.java)}?:empty
private fun save(c:Context,key:String,value:Any){c.getSharedPreferences("ssam_extra",0).edit().putString(key,Gson().toJson(value)).apply()}
private fun share(c:Context,text:String){c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"보내기"))}
private fun won(n:Int)="%,d원".format(n)

@Composable private fun Page(title:String,body:@Composable ColumnScope.()->Unit)=Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text(title,fontSize=24.sp,fontWeight=FontWeight.Bold);body()
}
@Composable private fun Act(label:String,enabled:Boolean=true,run:()->Unit)=Button(run,enabled=enabled){Text(label)}
@Composable private fun Pick(label:String,on:Boolean,run:()->Unit)=FilterChip(on,run,{Text(label)})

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
