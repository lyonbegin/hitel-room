package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizWageReviewPanel(task:BizTask,record:BizRecord,enabled:Boolean,save:(BizRecord)->Boolean){
    if(task.id !in BizWageReview.tasks)return
    val uri=LocalUriHandler.current
    var d by remember(record.id,record.wageReview){mutableStateOf(record.wageReview?:BizWageReviewData())}
    var expanded by remember(record.id){mutableStateOf(false)}
    var notice by remember(record.id){mutableStateOf("")}
    var confirm by remember(record.id){mutableStateOf(false)}
    Section("시급제 근로시간·가산수당 검토")
    Secondary(if(expanded)"수당 계산 닫기" else "수당 계산 열기",enabled){expanded=!expanded}
    if(!expanded)return
    Hint("근로기준법 제56조의 일반 가산 기준을 적용하는 시급제 참고 계산입니다. 5인 미만 등 법 적용 제외, 통상임금, 휴일 및 유급시간 인정 여부를 먼저 확인하십시오. 월급 기지급분은 이 계산에 적합하지 않습니다.")
    Secondary("법령 원문 확인"){runCatching{uri.openUri(BizWageReview.source)}}
    fun update(next:BizWageReviewData){if(enabled)d=next.copy(confirmed=false)}
    Input("확인 정산월 (YYYY-MM)",d.period,{update(d.copy(period=it.take(7)))})
    Input("확인한 시간당 통상임금 (원)",d.ordinaryHourly,{update(d.copy(ordinaryHourly=it.take(12)))})
    Input("일반 실근로 (분)",d.regularMinutes,{update(d.copy(regularMinutes=it.take(12)))})
    Input("연장 실근로 (분, 휴일 제외)",d.overtimeMinutes,{update(d.copy(overtimeMinutes=it.take(12)))})
    Input("휴일별 8시간 이내 실근로 합계 (분)",d.holidayFirstMinutes,{update(d.copy(holidayFirstMinutes=it.take(12)))})
    Input("휴일별 8시간 초과 실근로 합계 (분)",d.holidayExtraMinutes,{update(d.copy(holidayExtraMinutes=it.take(12)))})
    Input("위 근로시간 중 야간에 해당하는 합계 (분)",d.nightMinutes,{update(d.copy(nightMinutes=it.take(12)))})
    Input("별도로 인정된 유급휴일 등 (분)",d.paidRestMinutes,{update(d.copy(paidRestMinutes=it.take(12)))})
    Input("기타 확인 지급액 (원)",d.otherPay,{update(d.copy(otherPay=it.take(12)))})
    Input("확인 공제액 (원)",d.deduction,{update(d.copy(deduction=it.take(12)))})
    Hint("원과 분 단위 정수로 입력하십시오. 해당 없음은 0. 일반·연장·휴일 실근로는 중복되지 않아야 하고 야간은 별도 가산 시간입니다.")
    Primary("확인한 자료로 내부 계산",enabled&&d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2])"))){confirm=true}
    if(confirm)Confirm("가산수당 기준 확인","현재 업무에 법정 일반 가산 기준을 적용하고 통상시급 및 근로시간 구분을 직접 확인하셨습니까?",{confirm=false}){
        confirm=false
        runCatching{val next=d.copy(confirmed=true);BizWageReview.compute(next);check(save(record.copy(wageReview=next)));d=next}
            .onSuccess{notice="기기 안에 검토표를 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(d.confirmed)runCatching{BizWageReview.compute(d)}.getOrNull()?.forEach{(k,v)->Hint(k+": "+v+"원")}
    if(notice.isNotBlank())Hint(notice)
}
