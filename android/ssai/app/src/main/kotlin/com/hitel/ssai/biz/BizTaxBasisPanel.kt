package com.hitel.ssai.biz
import androidx.compose.runtime.*
import com.hitel.ssai.*
@Composable internal fun BizTaxBasisPanel(data:BizNationalTaxData,enabled:Boolean,apply:(BizTaxBasisData)->Unit){
    var visible by remember(data.kind,data.period){mutableStateOf(false)}
    var d by remember(data.kind,data.period,data.basisDetail){mutableStateOf(data.basisDetail?:BizTaxBasisData(data.kind,data.period))}
    var confirm by remember(data.kind,data.period){mutableStateOf(false)}
    var notice by remember(data.kind,data.period){mutableStateOf("")}
    Secondary(if(visible)"과세표준 준비 닫기" else "장부 합계로 과세표준 준비",enabled){visible=!visible}
    if(!visible)return
    val individual=data.kind==BizNationalTax.personal
    Hint(if(individual)"장부상 사업 총수입·인정 필요경비·다른 종합소득금액·확정 공제액을 직접 확인하십시오. 분리과세·결손통산·공제한도는 계산하지 않습니다." else "결산상의 세전손익, 확정 익금산입·손금불산입 및 반대 조정, 확정 공제항목을 합산합니다. 세무조정 자체 및 공제한도를 판정하지 않습니다.")
    fun update(n:BizTaxBasisData){if(enabled)d=n.copy(confirmed=false)}
    Input(if(individual)"사업 총수입 합계" else "확인 세전손익 (손실은 음수)",d.starting,{update(d.copy(starting=it.take(14)))})
    Input(if(individual)"다른 종합소득 확인 금액" else "확인 익금산입·손금불산입 합계",d.additions,{update(d.copy(additions=it.take(13)))})
    Input(if(individual)"인정 필요경비 합계" else "확인 손금산입·익금불산입 합계",d.deductions,{update(d.copy(deductions=it.take(13)))})
    Input(if(individual)"확정 소득공제 합계" else "확정 이월결손금 등 과세표준 차감 합계",d.otherDeductions,{update(d.copy(otherDeductions=it.take(13)))})
    Primary("확인 과세표준 후보 적용",enabled){confirm=true}
    if(confirm)Confirm("과세표준 준비값 확인","입력 장부 합계에는 세법상 인정된 금액만 반영했으며 중복·누락·공제한도 및 예외를 별도로 확인하셨습니까?",{confirm=false}){
        confirm=false
        runCatching{val next=d.copy(confirmed=true);BizTaxBasis.compute(next);apply(next);d=next}.onSuccess{notice="과세표준 후보를 반영했습니다. 세액 계산은 별도로 저장하십시오."}.onFailure{notice=it.message?:"금액 확인 필요"}
    }
    if(notice.isNotBlank())Hint(notice)
}
