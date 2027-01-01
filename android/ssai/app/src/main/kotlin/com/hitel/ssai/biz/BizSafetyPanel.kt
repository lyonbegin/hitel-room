package com.hitel.ssai.biz

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizSafetyPanel(task:BizTask,caseId:String,data:BizSafetyData,files:List<BizEvidence>,enabled:Boolean,
    update:(BizSafetyData)->Unit,save:()->Unit){
    if(!BizSafety.enabled(task))return
    val context=LocalContext.current
    var report by remember(data,files){mutableStateOf("")}
    var notice by remember{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null&&report.isNotBlank())runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(report.toByteArray(Charsets.UTF_8))}?:error("출력 없음")}
            .onSuccess{notice="내부 기록을 내보냈습니다."}.onFailure{notice="내보내지 못했습니다."}
    }
    Section("현장 관찰 및 시정조치")
    Hint("실제 현장 담당자가 확인한 사실만 기록하십시오. 이 기록은 전문 검사나 법정 위험성평가를 대신하지 않습니다.")
    Input("현장 내부 명칭",data.site,{if(enabled)update(data.copy(site=it.take(150)))})
    Input("현장 확인 날짜",data.date,{if(enabled)update(data.copy(date=it.take(10)))},placeholder="YYYY-MM-DD")
    data.entries.forEachIndexed{i,item->key(item.id){
        fun edit(n:BizSafetyItem){if(enabled)update(data.copy(entries=data.entries.map{if(it.id==item.id)n else it}))}
        CardBlock{
            Label("점검 항목 ${i+1}",15f,700)
            Input("공정·구역",item.area,{edit(item.copy(area=it.take(150)))})
            Input("확인할 항목·실제 관찰",item.question,{edit(item.copy(question=it.take(1000)))},multi=true)
            BizSafety.statuses.chunked(2).forEach{r->Row{r.forEach{status->Pill(status,item.status==status){edit(item.copy(status=status))}}}}
            Input("조치 내용",item.action,{edit(item.copy(action=it.take(1000)))},multi=true)
            Input("담당 내부 코드",item.owner,{edit(item.copy(owner=it.take(100)))})
            Input("확인한 조치 기한",item.due,{edit(item.copy(due=it.take(10)))})
            if("risk_assess" in task.allowed_tools){
                Hint("사용자가 확인한 1~5 내부 참고 척도. 법정 판정·위험도 기준은 자동 적용하지 않습니다.")
                Input("심각도(선택)",item.severity,{edit(item.copy(severity=it.take(1)))})
                Input("발생 가능성(선택)",item.likelihood,{edit(item.copy(likelihood=it.take(1)))})
            }
            Input("실제 조치 확인 기록",item.verification,{edit(item.copy(verification=it.take(1000)))},multi=true)
            Pill("증빙 미연결",item.evidenceRef.isBlank()){edit(item.copy(evidenceRef=""))}
            files.forEach{f->Pill(f.label.take(30),f.id==item.evidenceRef){edit(item.copy(evidenceRef=f.id))}}
            Secondary("항목 삭제",enabled){update(data.copy(entries=data.entries.filter{it.id!=item.id}))}
        }
    }}
    Secondary("점검 항목 추가",enabled&&data.entries.size<100){update(data.copy(entries=data.entries+BizSafetyItem()))}
    Primary("현장 기록 저장",enabled){save()}
    Primary("내부 점검·시정조치 기록 생성",enabled){
        runCatching{BizSafety.report(data,BizContext(evidence=files),caseId)}.onSuccess{report=it;notice="사용자 입력 기록의 검토용 문서입니다.";save()}
            .onFailure{report="";notice=it.message?:"입력값 확인이 필요합니다."}
    }
    if(report.isNotBlank()){
        CardBlock{SelectionContainer{Text(report.take(6000)+(if(report.length>6000)"\n… 전체는 파일로 내보낼 수 있습니다." else ""))}}
        Secondary("점검 기록 내보내기",enabled){export.launch(task.id+"_현장기록.txt")}
    }
    if(notice.isNotBlank())Hint(notice)
}
