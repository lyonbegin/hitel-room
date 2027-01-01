package com.hitel.ssai.biz
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizCalendarCommitPanel(task:BizTask,record:BizRecord,plan:BizAppointmentPlan,busy:Boolean){
    val app=LocalContext.current;val scope=rememberCoroutineScope()
    var entries by remember{mutableStateOf<List<BizCalendarChoice>>(emptyList())}
    var chosen by remember{mutableStateOf<Long?>(null)}
    var status by remember(record.id){mutableStateOf<BizCalendarCommitData?>(null)}
    var readable by remember{mutableStateOf(false)}
    var working by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var authorized by remember{mutableStateOf(BizCalendarCommit.hasPermission(app))}
    val permissions=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){authorized=BizCalendarCommit.hasPermission(app);notice=if(authorized)"권한을 확인했습니다. 목록을 조회하십시오." else "캘린더 권한이 필요합니다."}
    LaunchedEffect(record.id){runCatching{withContext(Dispatchers.IO){BizCalendarCommit.read(app,record.id)}}.onSuccess{status=it;readable=true}.onFailure{notice="일정 기록을 읽을 수 없습니다."}}
    Section("기기 캘린더 직접 등록")
    Hint("선택한 캘린더에 실제 일정을 저장하고 대조합니다. 계정 설정에 따라 공유·동기화될 수 있습니다. 참석자 초대나 외부 기관 예약은 수행하지 않습니다.")
    val enabled=!busy&&!working
    if(!authorized)Secondary("캘린더 읽기·쓰기 권한 요청",enabled){permissions.launch(arrayOf(Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR))}
    if(authorized)Secondary("쓰기 가능한 캘린더 조회",enabled){
        working=true
        scope.launch{try{entries=withContext(Dispatchers.IO){BizCalendarCommit.choices(app)};chosen=null;notice="캘린더 "+entries.size+"개 조회"}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice="캘린더 목록 조회 실패"}finally{working=false}}
    }
    entries.forEach{e->Pill(e.name.ifBlank{"캘린더 "+e.id},chosen==e.id){if(enabled)chosen=e.id}}
    Primary("실제 일정 저장 확인",enabled&&authorized&&readable&&status==null&&chosen!=null&&plan.confirmed&&record.businessRef!=null){confirm=true}
    if(confirm)Confirm("캘린더에 실제 일정 저장",entries.firstOrNull{it.id==chosen}?.name.orEmpty()+"\n"+plan.title+"\n"+plan.date+" "+plan.start+"–"+plan.end+"\n"+plan.location+"\n이 일정은 선택 캘린더의 공유 설정을 따릅니다.",{confirm=false}){
        val id=chosen;working=true
        scope.launch{
            try{status=withContext(Dispatchers.IO){BizCalendarCommit.insert(app,task,record,plan,id?:error("캘린더 선택 필요"))};notice="캘린더 저장 후 대조가 완료되었습니다."}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){status=runCatching{withContext(Dispatchers.IO){BizCalendarCommit.read(app,record.id)}}.getOrNull();readable=false;notice=e.message?:"일정 등록 실패. 다시 열어 기록을 확인하십시오."}
            finally{working=false}
        }
    }
    status?.let{Hint("등록 기록: "+it.state+" · 외부 예약 미확인")}
    if(notice.isNotBlank())Hint(notice)
}
