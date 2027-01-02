package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizProcedurePanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,update:(BizProcedureData)->Unit,save:()->Boolean){
    val spec=BizProcedureOps.spec(t.id)
    val d=r.procedureData?:BizProcedureData()
    var notice by remember(r.id){mutableStateOf("")}
    var confirm by remember(r.id){mutableStateOf(false)}
    fun edit(next:BizProcedureData){if(enabled)update(next.copy(digest=""))}
    Section(spec.title)
    Hint("직접 확인한 사실·첨부자료만 대조합니다. 법정 서식 검증 또는 실제 기관 접수가 아닙니다.")
    Input(spec.reference,d.reference,{edit(d.copy(reference=it.take(300)))})
    if(spec.date.isNotBlank())Input(spec.date,d.date,{edit(d.copy(date=it.take(10)))},placeholder="YYYY-MM-DD")
    if(spec.asOf.isNotBlank())Input(spec.asOf,d.asOf,{edit(d.copy(asOf=it.take(10)))},placeholder="YYYY-MM-DD")
    Hint("한 줄에 한 항목을 입력하고 | 로 값을 구분하십시오.")
    Input(spec.rows,d.rows,{edit(d.copy(rows=it.take(30000)))},multi=true)
    if(spec.comparison.isNotBlank())Input(spec.comparison,d.comparison,{edit(d.copy(comparison=it.take(30000)))},multi=true)
    Section("현재 업무 증빙")
    c.evidence.filter{it.caseId==r.id}.forEach{e->Pill(e.label,d.evidence[e.id]==e.sha256){
        edit(d.copy(evidence=if(e.id in d.evidence)d.evidence-e.id else d.evidence+(e.id to e.sha256)))
    }}
    if(d.evidence.keys.any{id->c.evidence.none{it.caseId==r.id&&it.id==id&&it.sha256==d.evidence[id]}})
        Secondary("변경·삭제 증빙 연결 제거",enabled){edit(d.copy(evidence=d.evidence.filter{(id,hash)->c.evidence.any{it.caseId==r.id&&it.id==id&&it.sha256==hash}}))}
    val result=runCatching{BizProcedureOps.evaluate(t,r,c,d)}
    result.onSuccess{values->values.filterKeys{it !in setOf("task_id","submitted","official_verified","legal_requirements_verified")}.forEach{(k,v)->Hint(k+": "+v)}}.onFailure{Hint(it.message?:"대조 자료 확인 필요")}
    Hint(if(BizProcedureOps.current(t,r,c))"현재 확인된 내부 자료가 유효합니다." else "현재 자료를 대조하고 확인하십시오. 불일치하면 준비 마침으로 표시하지 않습니다.")
    Primary("현재 자료 확인 및 저장",enabled&&result.isSuccess){confirm=true}
    if(confirm)Confirm("대조 자료 확인","첨부 및 입력 자료를 직접 확인한 기록을 저장합니다. 실제 발급·제출·법적 판단은 수행하지 않습니다.",{confirm=false}){
        confirm=false
        runCatching{BizProcedureOps.evaluate(t,r,c,d);update(d.copy(digest=BizProcedureOps.digest(t,r,d)));check(save())}
            .onSuccess{notice="검토 기록 저장 완료"}.onFailure{notice=it.message?:"저장 실패"}
    }
    if(notice.isNotBlank())Hint(notice)
}
