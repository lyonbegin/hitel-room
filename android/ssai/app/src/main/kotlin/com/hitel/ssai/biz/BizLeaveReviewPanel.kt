package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizLeaveReviewPanel(task:BizTask,record:BizRecord,enabled:Boolean,save:(BizRecord)->Boolean){
    if(task.id!=BizLeaveReview.task)return
    val uri=LocalUriHandler.current
    var d by remember(record.id,record.leaveReview){mutableStateOf(record.leaveReview?:BizLeaveReviewData())}
    var visible by remember(record.id){mutableStateOf(false)}
    var confirm by remember(record.id){mutableStateOf(false)}
    var notice by remember(record.id){mutableStateOf("")}
    Section("연차 발생·미사용 수당 검토")
    Secondary(if(visible)"연차 계산 닫기" else "연차 계산 열기",enabled){visible=!visible}
    if(!visible)return
    Hint("근로기준법 제60조 일반 기준의 단일 발생분 참고 계산입니다. 상시근로자·주 소정근로시간·출근율·발생 시점의 재직 여부·출근 간주·사용촉진·이월·소멸·단시간 비례 및 사업장 추가 휴가는 별도로 확인하십시오. 서로 다른 발생분은 합산 입력하지 않습니다.")
    Secondary("법령 원문 확인"){runCatching{uri.openUri(BizLeaveReview.source)}}
    fun update(next:BizLeaveReviewData){if(enabled)d=next.copy(confirmed=false)}
    BizLeaveReview.modes.forEach{m->Secondary((if(d.mode==m)"선택: " else "")+m,enabled){update(d.copy(mode=m))}}
    Input("확인 정산월 (YYYY-MM)",d.period,{update(d.copy(period=it.take(7)))})
    Input("확인된 최초 입사 이후 완성 근속연수",d.completedYears,{update(d.copy(completedYears=it.take(3)))})
    Input("해당 발생분의 확인 개근월수 (연간 유형 0)",d.completeMonths,{update(d.copy(completeMonths=it.take(2)))})
    Input("해당 발생분에서 사용한 일수",d.usedDays,{update(d.copy(usedDays=it.take(5)))})
    Input("실제 수당 정산 대상으로 확인한 일수",d.payableDays,{update(d.copy(payableDays=it.take(5)))})
    Input("확인한 1일 수당 계산 임금 (원)",d.dailyPay,{update(d.copy(dailyPay=it.take(10)))})
    Hint("미사용 일수 전부가 곧바로 지급 대상인 것은 아닙니다. 지급 사유·사용촉진·소멸 및 임금 산정 기준을 확인한 일수만 입력하십시오.")
    Primary("확인 자료로 계산",enabled&&d.period.matches(Regex("20[0-9]{2}-(0[1-9]|1[0-2])"))){confirm=true}
    if(confirm)Confirm("연차 산정 조건 확인","현재 발생분의 법 적용, 발생 시점, 개근 또는 출근율, 사용 및 실제 정산대상 일수, 임금 기준을 직접 확인하셨습니까?",{confirm=false}){
        confirm=false
        runCatching{val next=d.copy(confirmed=true);BizLeaveReview.compute(next);check(save(record.copy(leaveReview=next)));d=next}
            .onSuccess{notice="기기 안에 검토 근거를 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(d.confirmed)runCatching{BizLeaveReview.compute(d)}.getOrNull()?.let{
        Hint("발생 참고일수 "+it.granted+"일 / 미사용 "+it.unused.toPlainString()+"일")
        Hint("확인 정산 대상 "+it.payable.toPlainString()+"일 / 나머지 미정산 "+it.remainingNotSettled.toPlainString()+"일")
        Hint("세전 수당 참고액 "+it.grossWon+"원")
    }
    if(notice.isNotBlank())Hint(notice)
}
