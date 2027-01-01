package com.hitel.ssai.biz
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizSafetyRecordsPanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizSafetyRecordsData,busy:Boolean,update:(BizSafetyRecordsData)->Unit,save:()->Unit){
    if(!BizSafetyRecords.enabled(task))return
    val app=LocalContext.current
    var notice by remember{mutableStateOf("")}
    var report by remember(d,ctx){mutableStateOf("")}
    var exportText by remember{mutableStateOf("")}
    val output=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null&&exportText.isNotBlank())runCatching{app.contentResolver.openOutputStream(uri)?.use{it.write(exportText.toByteArray(Charsets.UTF_8))}?:error("출력 실패")}.onSuccess{notice="확인 자료를 저장했습니다."}.onFailure{notice="저장 실패"}
        exportText=""
    }
    Section("측정·교육 확인 기록")
    Hint("입력된 수치와 사실만 대조합니다. 법정 기준 판단 또는 현장 안전 인증이 아닙니다.")
    if("measurement_review" in task.allowed_tools){
        Hint("내부 ID, 측정값, 단위, 사용자가 확인한 상한 기준값, 기준 단위, 출처, 교정 증빙 ID(선택). 동일 단위만 비교합니다.")
        ctx.evidence.filter{it.caseId==record.id}.forEach{e->Hint(e.label+" / "+e.id)}
        Secondary("빈 측정표 넣기",!busy&&d.measurements.isBlank()){update(d.copy(measurements=BizSafetyRecords.measurementHeader+"\n"))}
        Input("측정표",d.measurements,{if(!busy)update(d.copy(measurements=it.take(150000)))},multi=true)
    }
    if("training_prepare" in task.allowed_tools||"training_record" in task.allowed_tools){
        Input("교육 주제",d.topic,{if(!busy)update(d.copy(topic=it.take(200),confirmedSession=false))})
        Input("교육 담당 표시명",d.trainerAlias,{if(!busy)update(d.copy(trainerAlias=it.take(120),confirmedSession=false))})
        Input("교육 일자",d.trainingDate,{if(!busy)update(d.copy(trainingDate=it.take(10),confirmedSession=false))},placeholder="YYYY-MM-DD")
        Input("시작 시간",d.start,{if(!busy)update(d.copy(start=it.take(5),confirmedSession=false))},placeholder="HH:mm")
        Input("종료 시간",d.end,{if(!busy)update(d.copy(end=it.take(5),confirmedSession=false))},placeholder="HH:mm")
        Input("교육 언어 코드",d.language,{if(!busy)update(d.copy(language=it.take(12),confirmedSession=false))},placeholder="ko")
        Input("확인한 위험 및 교육 내용",d.hazardNotes,{if(!busy)update(d.copy(hazardNotes=it.take(10000),confirmedSession=false))},multi=true)
        if("training_record" in task.allowed_tools){
            Hint("실제로 교육한 경우만 내부 참가자 ID, 참석 분, 상태(참석/부분참석/불참/미확인)를 기록하십시오.")
            Secondary("빈 참석표 넣기",!busy&&d.attendance.isBlank()){update(d.copy(attendance=BizSafetyRecords.attendanceHeader+"\n",confirmedSession=false))}
            Input("참석 기록표",d.attendance,{if(!busy)update(d.copy(attendance=it.take(150000),confirmedSession=false))},multi=true)
            Pill(if(d.confirmedSession)"사용자 실시 확인됨" else "실제 실시 확인(본인)",d.confirmedSession){if(!busy)update(d.copy(confirmedSession=!d.confirmedSession))}
        }
    }
    Primary("기록 저장",!busy){save()}
    task.allowed_tools.filter{it in BizSafetyRecords.handlers}.forEach{n->
        Secondary(when(n){"measurement_review"->"측정값·기준값 대조";"training_prepare"->"교육 계획 내역 정리";else->"실제 참석 기록 대조"},!busy){
            runCatching{BizSafetyRecords.report(n,record,ctx,d)}.onSuccess{report=it;notice="내부 확인 결과 생성 완료."}.onFailure{report="";notice=it.message?:"입력 자료 확인 필요"}
        }
    }
    if(report.isNotBlank()){CardBlock{SelectionContainer{Text(report.take(6000))}}
        Secondary("내부 확인 자료 내보내기",!busy){exportText=report;output.launch(task.id+"_안전보건확인.txt")}}
    if(notice.isNotBlank())Hint(notice)
}
