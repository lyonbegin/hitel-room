package com.hitel.ssai.biz
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizCalendarSlotsPanel(record:BizRecord,d:BizCalendarSlotsData,busy:Boolean,update:(BizCalendarSlotsData)->Unit,save:()->Boolean){
    val app=LocalContext.current
    val scope=rememberCoroutineScope()
    var working by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var pending by remember{mutableStateOf<BizCalendarSlotsData?>(null)}
    fun read(input:BizCalendarSlotsData){
        working=true
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO){BizCalendarSlots.query(app,input)}
                update(result)
                notice=if(save())"기기 캘린더 빈 시간 후보를 저장했습니다." else "저장 실패. 다시 조회하십시오."
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice="캘린더 접근 또는 날짜·시간 조회에 실패했습니다."}finally{working=false}
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        val input=pending;pending=null
        if(granted&&input!=null)read(input) else notice="캘린더 읽기 권한이 없어 조회하지 않았습니다."
    }
    Section("기기 캘린더 빈 시간 조회")
    Hint("읽기 권한을 허용하면 지정 범위의 일정 시작·종료와 무료/취소 여부만 조회합니다. 제목·참석자·본문은 읽지 않습니다. 기관 또는 상대방 예약 가능시간은 아닙니다.")
    val enabled=!busy&&!working&&pending==null
    fun changed(next:BizCalendarSlotsData){if(enabled)update(next.copy(checkedAt=0,slots=emptyList()))}
    Input("조회 날짜",d.date,{changed(d.copy(date=it.take(10)))},placeholder="YYYY-MM-DD")
    Input("조회 시작",d.start,{changed(d.copy(start=it.take(5)))},placeholder="HH:mm")
    Input("조회 종료",d.end,{changed(d.copy(end=it.take(5)))},placeholder="HH:mm")
    listOf(15,30,60,90,120).forEach{m->Pill(m.toString()+"분",d.minutes==m){changed(d.copy(minutes=m))}}
    Primary("기기 캘린더 조회",enabled){
        runCatching{BizHiringHandoff.times(d.date,d.start,d.end)}.onSuccess{
            if(app.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED)read(d)
            else{pending=d;permission.launch(Manifest.permission.READ_CALENDAR)}
        }.onFailure{notice="조회 날짜와 시작·종료 시간을 확인하십시오."}
    }
    if(BizCalendarSlots.fresh(d)){
        Hint("조회 결과: "+d.slots.size+"개 후보 · 서울 시간")
        d.slots.forEach{Hint(BizCalendarSlots.format(it))}
    }else if(d.checkedAt>0)Hint("조회 결과가 오래되었습니다. 다시 조회하십시오.")
    if(notice.isNotBlank())Hint(notice)
}
