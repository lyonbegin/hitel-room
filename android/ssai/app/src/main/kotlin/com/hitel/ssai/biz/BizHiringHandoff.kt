package com.hitel.ssai.biz

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

internal object BizHiringHandoff {
    val messageTasks=setOf("B099","B104","B105")
    val calendarTasks=setOf("B095","B105","B108")
    fun phone(value:String):String=value.trim().replace("-","").replace(" ","").also{require(it.matches(Regex("[+]?[0-9]{8,15}")))}
    fun times(date:String,start:String,end:String):Pair<Long,Long>{
        require(date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))&&listOf(start,end).all{it.matches(Regex("[0-9]{2}:[0-9]{2}"))})
        val fmt=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)
        val zone=ZoneId.of("Asia/Seoul")
        val a=LocalDateTime.parse("$date $start",fmt).atZone(zone).toInstant().toEpochMilli()
        val b=LocalDateTime.parse("$date $end",fmt).atZone(zone).toInstant().toEpochMilli()
        require(b>a);return a to b
    }
    fun sms(number:String,message:String):Intent{
        require(message.isNotBlank()&&message.length<=1200)
        return Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",phone(number),null)).putExtra("sms_body",message)
    }
    fun calendar(title:String,date:String,start:String,end:String,location:String):Intent{
        require(title.isNotBlank()&&title.length<=120&&location.length<=200)
        val (a,b)=times(date,start,end)
        return Intent(Intent.ACTION_INSERT,CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,a).putExtra(CalendarContract.EXTRA_EVENT_END_TIME,b)
            .putExtra(CalendarContract.Events.TITLE,title).putExtra(CalendarContract.Events.EVENT_LOCATION,location)
            .putExtra(CalendarContract.Events.EVENT_TIMEZONE,"Asia/Seoul")
    }
}
@Composable internal fun BizHiringHandoffPanel(task:BizTask,enabled:Boolean){
    if(task.id !in BizHiringHandoff.messageTasks&&task.id !in BizHiringHandoff.calendarTasks)return
    val context=LocalContext.current
    var expanded by remember(task.id){mutableStateOf(false)}
    var number by remember(task.id){mutableStateOf("")}
    var message by remember(task.id){mutableStateOf("")}
    var title by remember(task.id){mutableStateOf("면접")}
    var date by remember(task.id){mutableStateOf("")}
    var start by remember(task.id){mutableStateOf("")}
    var end by remember(task.id){mutableStateOf("")}
    var location by remember(task.id){mutableStateOf("")}
    var confirmSms by remember(task.id){mutableStateOf(false)}
    var confirmCalendar by remember(task.id){mutableStateOf(false)}
    var notice by remember(task.id){mutableStateOf("")}
    Section("채용 연락·일정 실행")
    Secondary(if(expanded)"연락·일정 닫기" else "연락·일정 준비",enabled){
        expanded=!expanded;if(!expanded){number="";message="";date="";start="";end="";location="";notice=""}
    }
    if(!expanded)return
    Hint("기기의 문자 또는 캘린더 앱을 열어 직접 확인하고 발송·저장합니다. 입력값을 비즈 기록이나 AI에 저장·전송하지 않습니다. 실제 발송·저장 여부는 여기에서 확인할 수 없습니다.")
    if(task.id in BizHiringHandoff.messageTasks){
        Input("수신번호",number,{if(enabled)number=it.take(25)})
        Input("직접 확정한 안내 문구",message,{if(enabled)message=it.take(1200)},multi=true)
        Primary("문자 작성 화면 열기",enabled&&message.isNotBlank()&&runCatching{BizHiringHandoff.phone(number)}.isSuccess){confirmSms=true}
        if(confirmSms)Confirm("문자 앱으로 전달","입력한 번호와 안내 문구를 문자 앱에 전달합니다. 실제 발송 버튼은 문자 앱에서 직접 누르셔야 합니다.",{confirmSms=false}){
            runCatching{context.startActivity(BizHiringHandoff.sms(number,message))}.onSuccess{number="";message="";notice="문자 작성 화면 열기를 요청했습니다. 발송 여부는 문자 앱에서 확인해 주세요."}.onFailure{notice="문자 앱을 열지 못했습니다."}
        }
    }
    if(task.id in BizHiringHandoff.calendarTasks){
        Input("일정 제목",title,{if(enabled)title=it.take(120)})
        Input("날짜(한국시간)",date,{if(enabled)date=it.take(10)},placeholder="YYYY-MM-DD")
        Input("시작 시간",start,{if(enabled)start=it.take(5)},placeholder="HH:mm")
        Input("종료 시간",end,{if(enabled)end=it.take(5)},placeholder="HH:mm")
        Input("면접 장소(선택)",location,{if(enabled)location=it.take(200)})
        Primary("캘린더 등록 화면 열기",enabled&&title.isNotBlank()&&runCatching{BizHiringHandoff.times(date,start,end)}.isSuccess){confirmCalendar=true}
        if(confirmCalendar)Confirm("캘린더 앱으로 전달","입력한 일정만 캘린더 앱에 전달합니다. 저장과 계정 선택은 캘린더 앱에서 직접 진행해 주세요.",{confirmCalendar=false}){
            runCatching{context.startActivity(BizHiringHandoff.calendar(title,date,start,end,location))}.onSuccess{title="면접";date="";start="";end="";location="";notice="캘린더 등록 화면 열기를 요청했습니다. 저장 여부는 캘린더 앱에서 확인해 주세요."}.onFailure{notice="캘린더 앱을 열지 못했습니다."}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
