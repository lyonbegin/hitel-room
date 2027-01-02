package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.text.selection.SelectionContainer
import com.hitel.ssai.*

@Composable internal fun BizNationalTaxPanel(task:BizTask,data:BizNationalTaxData,businessRef:String,enabled:Boolean,update:(BizNationalTaxData)->Unit,save:()->Unit){
    val uri=LocalUriHandler.current
    var notice by remember(task.id){mutableStateOf("")}
    var confirm by remember(task.id){mutableStateOf(false)}
    Section("2026·2027년 세액 준비 계산")
    Hint("기본 국세 산출 및 사용자 확인금액의 산술 처리입니다. 실제 과세표준 확정, 공제 자격, 가산세 및 신고액 확정은 제외합니다. 2027년 지방세는 표준세율 참고값만 표시합니다.")
    BizNationalTax.allowed(task).forEach{k->Pill(BizNationalTax.kinds.getValue(k),data.kind==k){if(enabled)update(BizNationalTaxData(kind=k,period=if(k==BizNationalTax.withholding)"" else "2026"))}}
    if(data.kind !in BizNationalTax.allowed(task))return
    val d=data
    val source=BizNationalTax.source(d.kind,d.period)
    if(source.isNotBlank())Secondary("적용 세율 공식 근거"){runCatching{uri.openUri(source)}.onFailure{notice="공식 페이지를 열지 못했습니다."}}
    fun change(x:BizNationalTaxData){if(enabled)update(x.copy(confirmed=false))}
    if(d.kind==BizNationalTax.withholding){
        Input("지급월",d.period,{change(d.copy(period=it.take(7)))},placeholder="2026-12")
        Hint("소득구분별 지급액·확인된 국세·지방세를 합산합니다. 실제 사업소득 원천징수율이나 근로소득 간이세액표를 계산하지 않습니다. 구분: 근로/일용/사업/기타/퇴직/연금/이자/배당/기타정산.")
        Secondary("빈 집계표",enabled&&d.withholdingRows.isBlank()){change(d.copy(withholdingRows=BizNationalTax.withholdingHeader+"\n"))}
        Input("탭 구분 집계표",d.withholdingRows,{change(d.copy(withholdingRows=it.take(16000)))},multi=true)
    }else{
        Hint("귀속연도. 법인은 선택 연도 1.1 개시 12개월 사업연도만. 소규모법인은 법정 해당여부를 직접 확인하십시오. 특례·청산·별도 과세는 제외.")
        listOf("2026","2027").forEach{y->Pill(y,d.period==y){change(d.copy(period=y,basisDetail=null))}}
        if(d.period=="2027")Secondary("지방소득세 표준세율 공식 근거"){runCatching{uri.openUri(BizNationalTax.localSource(d.kind))}}
        BizTaxBasisPanel(d,enabled){b->change(d.copy(basis=BizTaxBasis.compute(b).toString(),basisDetail=b))}
        if(d.basisDetail!=null)Hint("과세표준 준비 근거가 연결되었습니다.")
        Input(if(task.id=="B010")"변경 후 확인 과세표준" else "확인 과세표준",d.basis,{change(d.copy(basis=it.take(13),basisDetail=null))})
        if(task.id=="B010")Input("원신고 확인 과세표준",d.priorBasis,{change(d.copy(priorBasis=it.take(13)))})
        else{
            Hint("금액이 없는 항목은 실제로 확인한 뒤 0 입력.")
            Input("확인된 공제·감면",d.credit,{change(d.copy(credit=it.take(13)))})
            Input("확인 가산세",d.penalty,{change(d.copy(penalty=it.take(13)))})
            Input("확인 기납부세액",d.prepaid,{change(d.copy(prepaid=it.take(13)))})
            Input("별도 계산·확인한 지방세 잔액",d.localAmount,{change(d.copy(localAmount=it.take(13)))})
        }
    }
    Input("확인한 자료 출처",d.sourceNote,{change(d.copy(sourceNote=it.take(300)))},placeholder="공식 계산표·장부 등 (개인정보 제외)")
    Primary("입력값 확인 후 계산·저장",enabled&&businessRef.isNotBlank()){confirm=true}
    if(confirm)Confirm("세목 및 자료 확인","해당 연도·세목과 적용 유형, 과세표준 또는 원천세 확정금액을 직접 확인하셨습니까? 이 결과는 법정 최종 신고 세액이 아닙니다.",{confirm=false}){
        confirm=false
        val checked=d.copy(confirmed=true,businessRef=businessRef)
        runCatching{BizNationalTax.compute(task,checked)}.onSuccess{update(checked);save();notice="내부 계산 결과를 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(d.confirmed&&d.businessRef==businessRef)runCatching{BizNationalTax.compute(task,d)}.onSuccess{r->
        val labels=mapOf("taxable_base" to "과세표준","local_standard_basic_reference" to "지방소득세 표준 산출 참고액 (잔액 아님)","basic_national_tax" to "기본 국세 산출세액","confirmed_credit" to "확인 공제·감면","confirmed_penalty" to "확인 가산세","confirmed_prepaid" to "기납부세액","national_balance_estimate" to "국세 잔액 가안","user_entered_local_amount" to "별도 확인 지방세","combined_estimate" to "합계 가안","original_basic_national_tax" to "원신고 과세표준 기본세액","revised_basic_national_tax" to "변경 과세표준 기본세액","basic_tax_difference" to "변경 차액","gross_paid" to "지급 합계","confirmed_national_withheld" to "확인 국세 원천징수","confirmed_local_withheld" to "확인 지방세 원천징수","sum_confirmed_withheld" to "확인 원천세 합계")
        SelectionContainer{Label(labels.entries.filter{it.key in r}.joinToString("\n"){(k,label)->label+": "+r[k]+" 원"},14f,650)}
    }
    if(notice.isNotBlank())Hint(notice)
}
