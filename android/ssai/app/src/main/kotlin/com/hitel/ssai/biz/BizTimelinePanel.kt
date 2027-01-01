package com.hitel.ssai.biz

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizTimelinePanel(task:BizTask,record:BizRecord,ctx:BizContext,data:BizTimelineData,busy:Boolean,update:(BizTimelineData)->Unit,save:()->Unit){
    if(!BizTimeline.enabled(task))return
    val app=LocalContext.current
    var date by remember(record.id){mutableStateOf("")}
    var kind by remember(record.id){mutableStateOf(BizTimeline.kinds.first())}
    var issue by remember(record.id){mutableStateOf("")}
    var desc by remember(record.id){mutableStateOf("")}
    var refs by remember(record.id){mutableStateOf(setOf<String>())}
    var report by remember(data,ctx){mutableStateOf("")}
    var exportText by remember{mutableStateOf("")}
    var notice by remember{mutableStateOf("")}
    val evidence=ctx.evidence.filter{it.caseId==record.id}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null&&exportText.isNotBlank())runCatching{app.contentResolver.openOutputStream(uri)?.use{it.write(exportText.toByteArray(Charsets.UTF_8))}?:error("출력 실패")}
            .onSuccess{notice="사실 기록을 저장했습니다."}.onFailure{notice="내보내기 실패"}
        exportText=""
    }
    Section("사실·쟁점·증빙 타임라인")
    Hint("사용자 주장, 상대방 주장, 관찰 기록과 미확인 추정을 분리합니다. 원문은 기기 기록에 저장되며 AI 도구에는 집계만 전달됩니다.")
    if("dispute_facts" in task.allowed_tools){
        Label("요청·고지 문서",14f,650)
        Pill("미지정",data.noticeId.isEmpty()){if(!busy)update(data.copy(noticeId=""))}
        evidence.forEach{e->Pill(e.label,data.noticeId==e.id){if(!busy)update(data.copy(noticeId=e.id))}}
    }
    if("incident_pack" in task.allowed_tools)BizTimeline.reportStates.forEach{s->Pill(s,data.incidentReportState==s){if(!busy)update(data.copy(incidentReportState=s))}}
    data.events.sortedBy{it.date}.forEach{e->
        CardBlock{
            Label(e.date+" · "+e.kind,14f,650);Label(e.issue,15f,700);Hint(e.description)
            Hint("연결 증빙 "+e.evidenceIds.size+"건")
            Secondary("기록 제거",!busy){update(data.copy(events=data.events.filter{it.id!=e.id}));save()}
        }
    }
    Input("사실 발생일",date,{if(!busy)date=it.take(10)},placeholder="YYYY-MM-DD")
    BizTimeline.kinds.forEach{k->Pill(k,k==kind){if(!busy)kind=k}}
    Input("쟁점",issue,{if(!busy)issue=it.take(150)})
    Input("기록 내용",desc,{if(!busy)desc=it.take(3000)},multi=true)
    evidence.forEach{e->Pill(e.label,e.id in refs){if(!busy)refs=if(e.id in refs)refs-e.id else refs+e.id}}
    Primary("사실 기록 추가",!busy&&BizCommon.validDate(date)&&issue.isNotBlank()&&desc.isNotBlank()&&data.events.size<100){
        val next=BizFactEvent(date=date,kind=kind,issue=issue,description=desc,evidenceIds=evidence.map{it.id}.filter{it in refs})
        update(data.copy(events=data.events+next));save();date="";issue="";desc="";refs=emptySet()
    }
    Primary("타임라인 저장",!busy){save()}
    Secondary("타임라인 정리 및 대조",!busy&&data.events.isNotEmpty()){
        runCatching{BizTimeline.report(task,record,ctx,data)}.onSuccess{report=it;notice="일자 및 증빙 연결 확인을 완료했습니다."}.onFailure{report="";notice=it.message?:"자료 확인 필요"}
    }
    if(report.isNotBlank()){
        CardBlock{SelectionContainer{Text(report.take(6000)+(if(report.length>6000)"\n… 전체는 파일 저장으로 확인하십시오." else ""))}}
        Secondary("타임라인 파일 저장",!busy){exportText=report;exporter.launch(task.id+"_사실타임라인.txt")}
    }
    if(notice.isNotBlank())Hint(notice)
}
