package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizRetirementReviewPanel(task:BizTask,record:BizRecord,enabled:Boolean,save:(BizRecord)->Boolean){
    if(task.id!=BizRetirementReview.task)return
    val uri=LocalUriHandler.current
    var d by remember(record.id,record.retirementReview){mutableStateOf(record.retirementReview?:BizRetirementReviewData())}
    var visible by remember(record.id){mutableStateOf(false)}
    var confirm by remember(record.id){mutableStateOf(false)}
    var notice by remember(record.id){mutableStateOf("")}
    Section("퇴직금 내부 산정 검토")
    Secondary(if(visible)"퇴직금 계산 닫기" else "퇴직금 계산 열기",enabled){visible=!visible}
    if(!visible)return
    Hint("퇴직금 제도가 적용되는 것으로 확인한 경우에만 사용하십시오. 퇴직연금·중간정산·근속 제외기간·평균임금 특례 및 세금은 별도 확인합니다.")
    Secondary("고용노동부 퇴직금 계산기"){runCatching{uri.openUri(BizRetirementReview.source)}}
    fun update(next:BizRetirementReviewData){if(enabled)d=next.copy(confirmed=false)}
    Input("확인한 계속근로일수",d.serviceDays,{update(d.copy(serviceDays=it.take(5)))})
    Input("확인한 평균임금 산정기간 총일수",d.averagePeriodDays,{update(d.copy(averagePeriodDays=it.take(2)))})
    Input("산정기간 임금 및 산입액 합계 (원)",d.averagePeriodPay,{update(d.copy(averagePeriodPay=it.take(12)))})
    Input("확인한 1일 통상임금 (원)",d.dailyOrdinaryPay,{update(d.copy(dailyOrdinaryPay=it.take(9)))})
    Primary("확인 자료로 계산",enabled){confirm=true}
    if(confirm)Confirm("퇴직금 산정 조건 확인","퇴직금 제도 적용, 산정 제외기간, 계속근로일수, 산입 임금 및 1일 통상임금을 직접 확인하셨습니까?",{confirm=false}){
        confirm=false
        runCatching{val next=d.copy(confirmed=true);BizRetirementReview.compute(next);check(save(record.copy(retirementReview=next)));d=next}
            .onSuccess{notice="기기 안에 계산 근거를 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(d.confirmed)runCatching{BizRetirementReview.compute(d)}.getOrNull()?.let{
        Hint("1일 평균임금: "+it.averageDaily+"원")
        Hint("적용한 1일 산정 기준: "+it.basisDaily+"원")
        Hint("세전 퇴직금 참고액: "+it.estimateWon+"원 (원 미만 올림)")
    }
    if(notice.isNotBlank())Hint(notice)
}
