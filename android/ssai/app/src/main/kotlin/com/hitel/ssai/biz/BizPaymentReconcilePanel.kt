package com.hitel.ssai.biz
import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizPaymentReconcilePanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizPaymentReconcileData,busy:Boolean,update:(BizPaymentReconcileData)->Unit,save:()->Boolean){
    val plan=record.actionPlans?.payment?:return
    if(!plan.confirmed)return
    var notice by remember{mutableStateOf("")}
    Section("실제 납부 증빙과 준비 금액 대사")
    Hint("기관 또는 은행에서 직접 처리한 영수증을 연결하십시오. 계좌·인증정보는 입력하지 않습니다. 금액 대조 결과는 기관 인증 또는 자동 납부가 아닙니다.")
    fun change(next:BizPaymentReconcileData){if(!busy)update(next.copy(confirmed=false))}
    ctx.evidence.filter{it.caseId==record.id&&it.id!=plan.evidenceId&&it.kind in setOf("고지·영수증","증빙")}.forEach{e->
        Pill(e.label,d.receiptEvidenceId==e.id){change(d.copy(expectedEvidenceId=plan.evidenceId,receiptEvidenceId=e.id,receiptEvidenceHash=e.sha256))}
    }
    Input("영수증에 확인된 실제 지급 금액(원)",d.confirmedPaidAmount,{change(d.copy(confirmedPaidAmount=it.take(13)))})
    Input("영수증에 표시된 지급일",d.paidDate,{change(d.copy(paidDate=it.take(10)))},placeholder="YYYY-MM-DD")
    Primary("납부 증빙 대조 및 기록",!busy){
        runCatching{val next=d.copy(expectedEvidenceId=plan.evidenceId,confirmed=true);BizOfficialExecution.payment(task,record,ctx,next);next}
            .onSuccess{update(it);notice=if(save())"납부 금액 대사를 기기에 기록했습니다." else "저장 실패."}.onFailure{notice=it.message?:"납부 증빙 확인 필요"}
    }
    runCatching{BizOfficialExecution.payment(task,record,ctx,d)}.onSuccess{v->
        Hint("예상 "+v["expected_krw"]+"원 · 기록된 지급 "+v["recorded_paid_krw"]+"원 · 차액 "+v["difference_krw"]+"원")
        Hint(if(v["amount_matches"]==true)"금액 일치 · 기관 확인 미검증" else "금액 불일치 · 수동 대사 필요")
    }
    if(notice.isNotBlank())Hint(notice)
}
