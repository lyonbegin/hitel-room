package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizInsuranceReviewPanel(task:BizTask,record:BizRecord,enabled:Boolean,save:(BizRecord)->Boolean){
    if(task.id!=BizInsuranceReview.task)return
    val uri=LocalUriHandler.current
    var d by remember(record.id,record.insuranceReview){mutableStateOf(record.insuranceReview?:BizInsuranceReviewData())}
    var visible by remember(record.id){mutableStateOf(false)}
    var confirm by remember(record.id){mutableStateOf(false)}
    var notice by remember(record.id){mutableStateOf("")}
    Section("2027년 4대보험 근로자·사업주 부담 참고 계산")
    Secondary(if(visible)"보험료 계산 닫기" else "보험료 계산 열기",enabled){visible=!visible}
    if(!visible)return
    Hint("일반 사업장 근로자 기준입니다. 가입 예외, 지원금, 정산, 상·하한 및 공단 고지 기준은 사용자가 먼저 확인합니다. 보험마다 실제 산정 기준이 다를 수 있으므로 동일 급여를 자동 복사하지 않습니다.")
    listOf("국민연금 공식 요율" to BizInsuranceReview.pensionSource,"건강·장기요양 공식 요율" to BizInsuranceReview.healthSource,"고용보험 시행령" to BizInsuranceReview.employmentSource,"사업장별 확인 산재율" to BizInsuranceReview.accidentSource).forEach{(label,url)->Secondary(label){runCatching{uri.openUri(url)}}}
    fun update(n:BizInsuranceReviewData){if(enabled)d=n.copy(confirmed=false)}
    Input("귀속월 (2027-MM)",d.month,{update(d.copy(month=it.take(7)))})
    Input("국민연금 확인 기준소득월액",d.pensionBase,{update(d.copy(pensionBase=it.take(10)))})
    Input("건강보험 확인 보수월액",d.healthBase,{update(d.copy(healthBase=it.take(10)))})
    Hint("장기요양 적용 여부");listOf("적용","미적용").forEach{s->Pill(s,d.careApplies==s){update(d.copy(careApplies=s))}}
    Input("고용보험 실업급여 확인 산정기준액",d.unemploymentBase,{update(d.copy(unemploymentBase=it.take(10)))})
    Input("고용안정·직업능력개발 확인 산정기준액",d.stabilityBase,{update(d.copy(stabilityBase=it.take(10)))})
    Hint("확인한 사업주 고용안정·직업능력개발율 (%)")
    BizInsuranceReview.stabilityRates.forEach{s->Pill(s,d.stabilityRate==s){update(d.copy(stabilityRate=s))}}
    Input("산재보험 확인 산정기준액",d.accidentBase,{update(d.copy(accidentBase=it.take(10)))})
    Input("사업장 확인 산재보험 적용 총요율 (%)",d.accidentRate,{update(d.copy(accidentRate=it.take(8)))})
    Hint("해당 없음으로 확인된 항목은 기준액 0, 요율을 직접 선택하는 항목은 0으로 입력하십시오.")
    Primary("확인 자료로 계산",enabled){confirm=true}
    if(confirm)Confirm("보험료 산정 확인","해당 근로자의 일반 보험료율 적용 여부, 각 보험의 기준액, 회사별 고용안정 및 산재율, 장기요양 적용 여부를 직접 확인하셨습니까?",{confirm=false}){
        confirm=false
        runCatching{val n=d.copy(confirmed=true);BizInsuranceReview.compute(n);check(save(record.copy(insuranceReview=n)));d=n}
            .onSuccess{notice="참고 계산을 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(d.confirmed)runCatching{BizInsuranceReview.compute(d)}.getOrNull()?.let{r->
        r.rows.forEach{Hint(it.label+" / 근로자 "+it.employee+"원 · 사업주 "+it.employer+"원")}
        Hint("근로자 합계 "+r.employeeTotal+"원 · 사업주 합계 "+r.employerTotal+"원")
        Hint("공단 고지액이 아닌 원 단위 반올림 참고값입니다.")
    }
    if(notice.isNotBlank())Hint(notice)
}
