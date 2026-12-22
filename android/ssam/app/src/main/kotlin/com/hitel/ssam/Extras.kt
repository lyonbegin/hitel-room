package com.hitel.ssam

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate

private fun share(c:Context,text:String){
    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"보내기"))
}
// 이번 주 월~금 중 완료한 날 수
private fun doneDays(e:Enrollment):Int{
    val monday=LocalDate.parse(today()).with(DayOfWeek.MONDAY)
    val week=(0L..4L).map{monday.plusDays(it).toString()}
    return e.days.filter{it.done&&it.date in week}.map{it.date}.distinct().size
}

@Composable fun Together(vm:TutorModel){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ssam_extra",0)}
    var rooms by remember{mutableStateOf(prefs.getStringSet("rooms",emptySet())!!.toSet())}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("함께",fontSize=25.sp,fontWeight=FontWeight.Bold)
        Text("체험판: 초대 문구만 보냅니다. 친구의 학습 기록은 연동되지 않습니다.")
        if(vm.book.classes.isEmpty())Text("먼저 나의 수업에 강좌를 등록해 주세요.")
        vm.book.classes.forEach{e->
            val open=e.course.id in rooms
            Text(e.course.name+" · 이번 주 "+doneDays(e)+"/5일",fontWeight=FontWeight.Bold)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedButton({
                    rooms=if(open)rooms-e.course.id else rooms+e.course.id
                    prefs.edit().putStringSet("rooms",rooms).apply()
                }){Text(if(open)"공부방 닫기" else "공부방 만들기")}
                if(open)Button({share(context,"‘${e.course.name}’ 같이 공부하자!")}){Text("친구 초대")}
            }
        }
    }
}

@Composable fun Missions(vm:TutorModel){
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ssam_extra",0)}
    var picked by remember{mutableStateOf(prefs.getStringSet("mission",emptySet())!!.toSet())}
    var amount by remember{mutableStateOf(prefs.getString("amount","10000")!!)}
    val chosen=vm.book.classes.filter{it.course.id in picked}
    val success=chosen.isNotEmpty()&&chosen.all{doneDays(it)>=5}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("용돈미션",fontSize=25.sp,fontWeight=FontWeight.Bold)
        Text("체험판: 실제 송금은 없고, 기록은 이 기기에만 저장됩니다.")
        if(vm.book.classes.isEmpty())Text("먼저 나의 수업에 강좌를 등록해 주세요.")
        vm.book.classes.forEach{e->
            FilterChip(e.course.id in picked,{
                picked=if(e.course.id in picked)picked-e.course.id else picked+e.course.id
                prefs.edit().putStringSet("mission",picked).apply()
            },{Text(e.course.name+" "+doneDays(e)+"/5일")})
        }
        OutlinedTextField(amount,{
            amount=it.filter(Char::isDigit).take(7)
            prefs.edit().putString("amount",amount).apply()
        },label={Text("주당 용돈(원)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        Text(if(success)"이번 주 미션 성공!" else "고른 과목을 월~금 모두 완료하면 성공이에요.")
        Button({
            val names=chosen.joinToString{it.course.name}
            share(context,if(success)"$names 미션 성공! 약속한 용돈 ${amount}원 부탁해요." else "$names 평일 5일 공부하면 용돈 ${amount}원 약속해 주세요.")
        },enabled=chosen.isNotEmpty()&&amount.isNotEmpty()){Text(if(success)"성공 알리기" else "용돈 조르기")}
    }
}
