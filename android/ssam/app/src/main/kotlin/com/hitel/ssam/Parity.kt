package com.hitel.ssam

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.gson.Gson

private data class LocalRoom(val title:String="",val capacity:Int=5,val total:Int=0,val members:Int=1,val checks:List<String> = emptyList(),val timer:Long=0L)
private data class LocalMission(val subjects:List<String> = emptyList(),val level:Int=2,val amount:Int=10000,val sponsor:String="",val completed:List<String> = emptyList())
private class LocalParity(context:Context){
    private val prefs=context.getSharedPreferences("ssam_parity",Context.MODE_PRIVATE)
    private val gson=Gson()
    var room by mutableStateOf(runCatching{gson.fromJson(prefs.getString("room",null),LocalRoom::class.java)}.getOrNull()?:LocalRoom())
    var mission by mutableStateOf(runCatching{gson.fromJson(prefs.getString("mission",null),LocalMission::class.java)}.getOrNull()?:LocalMission())
    fun save(){prefs.edit().putString("room",gson.toJson(room)).putString("mission",gson.toJson(mission)).apply()}
}
@Composable fun TogetherNative(vm:TutorModel){
    val context=LocalContext.current
    val state=remember{LocalParity(context)}
    var page by remember{mutableStateOf("home")}
    var query by remember{mutableStateOf("")}
    var fee by remember{mutableStateOf("50000")}
    var capacity by remember{mutableStateOf(5)}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{Heading("함께",25);Small("공부방 · 이 기기의 로컬 초안")}
        if(page!="home")item{TextButton({page="home"}){Text("함께 홈")}}
        when(page){
            "home"->item{
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Chip("빈자리 찾기"){page="find"}
                    Chip("친구와 시작",true){page="create"}
                    Chip("초대장"){page="invite"}
                    Chip("내 공부방"){page="room"}
                }
            }
            "find"->item{Heading("빈자리 찾기");OutlinedTextField(query,{query=it},label={Text("교재·과정 검색")});Small("공개 모집 서버가 연결되지 않았습니다. 실제 모집 목록은 표시하지 않습니다.")}
            "invite"->item{Heading("초대장");Small("초대 서버 미연결 · 수신된 초대 없음")}
            "create"->item{
                Heading("공부방 만들기")
                OutlinedTextField(query,{query=it},label={Text("강좌명")})
                OutlinedTextField(fee,{fee=it.filter(Char::isDigit)},label={Text("전체 수강료")})
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){(2..5).forEach{n->Chip(n.toString(),capacity==n){capacity=n}}}
                Button(onClick={state.room=LocalRoom(query.trim(),capacity,fee.toIntOrNull()?:0);state.save();page="room"},enabled=query.isNotBlank()&&fee.toIntOrNull()!=null){Text("로컬 공부방 저장")}
            }
            "study"->item{
                Heading("오늘의 공부")
                val day=java.time.LocalDate.now().toString()
                val tasks=listOf("개념 이해","문제 풀이","복습 확인")
                tasks.forEachIndexed{i,t->val key="$day-$i";Row{Checkbox(key in state.room.checks,{checked->state.room=state.room.copy(checks=if(checked)state.room.checks+key else state.room.checks-key);state.save()});Text(t)}}
                Small("자가 체크 "+tasks.indices.count{"$day-$it" in state.room.checks}+" / 3")
                Chip("쌤과 공부하기",true){vm.open()}
            }
            "focus"->item{
                Heading("집중 타이머")
                var now by remember{mutableStateOf(System.currentTimeMillis())}
                LaunchedEffect(state.room.timer){while(state.room.timer>0){now=System.currentTimeMillis();kotlinx.coroutines.delay(1000)}}
                val seconds=if(state.room.timer>0)((now-state.room.timer)/1000).coerceAtLeast(0) else 0L
                Heading("%02d:%02d".format(seconds/60,seconds%60),32)
                Chip(if(state.room.timer>0)"종료" else "시작",true){state.room=state.room.copy(timer=if(state.room.timer>0)0L else System.currentTimeMillis());state.save()}
                Small("개인 집중 시간 · 친구 실시간 동기화 미연결")
            }
            "room"->item{
                val r=state.room
                if(r.title.isBlank())Small("저장된 공부방이 없습니다.") else {
                    Heading(r.title);Small("참여 ${r.members} / ${r.capacity}명")
                    Heading("마감 인원별 1인 수강료",16)
                    (1..r.capacity).reversed().forEach{n->Small("${n}명 · ${r.total/n}원"+if(r.total%n>0)" (나머지 ${r.total%n}원 별도 배분)" else "")}
                    Chip("1:1 쌤과 공부",true){vm.open()}
                    Chip("오늘의 공부"){page="study"}
                    Chip("친구와 집중하기"){page="focus"}
                    Small("실제 모집·결제·초대는 아직 연결되지 않았습니다.")
                }
            }
        }
    }
}
@Composable fun MissionNative(vm:TutorModel){
    val context=LocalContext.current
    val state=remember{LocalParity(context)}
    var page by remember{mutableStateOf("home")}
    var amount by remember{mutableStateOf(state.mission.amount.toString())}
    var sponsor by remember{mutableStateOf(state.mission.sponsor)}
    val m=state.mission
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        item{Heading("용돈미션",25);Small("주간 학습 계획 · 로컬 초안")}
        if(page!="home")item{TextButton({page="home"}){Text("미션 홈")}}
        when(page){
            "home"->item{
                Heading("주간 목표")
                Small("${m.subjects.size}과목 · ${m.level}단계 · ${m.amount}원")
                Small("후원자: "+m.sponsor.ifBlank{"미설정"})
                Chip("미션 설정",true){page="plan"}
                Chip("요일별 학습 계획"){page="week"}
                Chip("후원 및 용돈 기록"){page="wallet"}
            }
            "plan"->item{
                Heading("참여 과목")
                vm.data.subjects.forEach{s->FilterChip(selected=s in m.subjects,onClick={state.mission=m.copy(subjects=if(s in m.subjects)m.subjects-s else m.subjects+s);state.save()},label={Text(s)})}
                Heading("난이도",16)
                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){(1..4).forEach{n->Chip(n.toString(),m.level==n){state.mission=m.copy(level=n);state.save()}}}
                OutlinedTextField(amount,{amount=it.filter(Char::isDigit)},label={Text("주당 용돈 (원)")})
                OutlinedTextField(sponsor,{sponsor=it},label={Text("후원자 이름")})
                Button(onClick={state.mission=m.copy(amount=amount.toInt(),sponsor=sponsor.trim());state.save();page="home"},enabled=(amount.toIntOrNull()?:0) in 1..1000000){Text("계획 저장")}
            }
            "week"->item{
                listOf("월","화","수","목","금","토","일").forEach{d->
                    Heading(d,16)
                    m.subjects.forEach{s->val key=java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).toString()+"-"+d+"-"+s;Row{Checkbox(key in m.completed,{checked->state.mission=m.copy(completed=if(checked)m.completed+key else m.completed-key);state.save()});Text(s)}}
                }
                Chip("쌤과 공부하기",true){vm.open()}
                Small("자가 체크 기록입니다. 튜터의 이해 확인과 자동 연동되지 않습니다.")
            }
            "wallet"->item{Heading("후원 및 용돈 기록");Small("실제 후원 승인·지급 기록 없음. 결제 서버 미연결.")}
        }
    }
}
