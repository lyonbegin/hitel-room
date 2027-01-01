package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizVatPanel(data:BizVatData,enabled:Boolean,update:(BizVatData)->Unit,save:()->Unit){
    var confirm by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Section("일반과세자 부가가치세 차액 계산")
    Hint("국세청 안내에 따른 매출세액−공제가능 매입세액의 중간 계산입니다. 간이과세, 공제 적격성, 가산세, 기타 공제·예정납부 등 최종 신고액 계산은 제외합니다.")
    Input("과세기간",data.period,{if(enabled)update(data.copy(period=it.take(7),confirmed=false))},placeholder="2026-H2")
    Input("확인된 매출세액 (원)",data.salesVat,{if(enabled)update(data.copy(salesVat=it.take(13),confirmed=false))})
    Input("기록된 매입세액 총액 (원)",data.totalPurchaseVat,{if(enabled)update(data.copy(totalPurchaseVat=it.take(13),confirmed=false))})
    Input("확인된 공제가능 매입세액 (원)",data.eligiblePurchaseVat,{if(enabled)update(data.copy(eligiblePurchaseVat=it.take(13),confirmed=false))})
    Primary("일반과세자 세액 확인 후 계산",enabled){confirm=true}
    if(confirm)Confirm("과세유형 및 세액 확인","일반과세자이며 입력 기간의 매출세액과 매입세액 합계, 공제가능 금액을 직접 확인하셨습니까? 최종 법정 신고세액이 아닙니다.",{confirm=false}){
        val checked=data.copy(confirmed=true)
        runCatching{BizVat.compute(checked)}.onSuccess{update(checked);save();notice="산술 차액 계산 완료."}.onFailure{notice=it.message?:"입력값 오류"}
    }
    if(data.confirmed)runCatching{BizVat.compute(data)}.getOrNull()?.let{r->
        CardBlock{Label("조정 전 세액 차액: "+r["pre_adjustment_difference"]+"원",18f,700);Hint("음수는 중간 계산상 매입세액 초과입니다. 실제 환급 확정이 아닙니다.")}
    }
    if(notice.isNotBlank())Hint(notice)
}
