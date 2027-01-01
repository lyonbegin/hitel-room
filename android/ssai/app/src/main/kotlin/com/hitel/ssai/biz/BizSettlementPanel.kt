package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizSettlementPanel(task:BizTask,d:BizSettlementData,busy:Boolean,update:(BizSettlementData)->Unit,save:()->Unit){
    if(!BizSettlement.enabled(task))return
    val app=LocalContext.current
    var notice by remember{mutableStateOf("")}
    var report by remember(d){mutableStateOf("")}
    var outgoing by remember{mutableStateOf("")}
    val output=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")){uri->
        if(uri!=null&&outgoing.isNotBlank())runCatching{app.contentResolver.openOutputStream(uri)?.use{it.write(outgoing.toByteArray(Charsets.UTF_8))}?:error("출력 실패")}.onSuccess{notice="정산표를 저장했습니다."}.onFailure{notice="정산표 저장 실패"}
        outgoing=""
    }
    val n=task.allowed_tools.first{it in BizSettlement.handlers}
    Section("확인된 전제의 정산 계산")
    Hint("법령 적용 여부를 직접 확인한 값만 입력하십시오. 이 기능은 법정 지급액·채권액 자동 확정이 아닌 산술 계산입니다.")
    when(n){
        "leave_compute"->{
            Input("정산기간",d.period,{if(!busy)update(d.copy(period=it.take(7),confirmed=false))})
            Input("확인된 발생 일수",d.earned,{if(!busy)update(d.copy(earned=it.take(20),confirmed=false))})
            Input("이월 일수",d.carry,{if(!busy)update(d.copy(carry=it.take(20),confirmed=false))})
            Input("사용 일수",d.used,{if(!busy)update(d.copy(used=it.take(20),confirmed=false))})
            Input("확인된 소멸 일수",d.expired,{if(!busy)update(d.copy(expired=it.take(20),confirmed=false))})
            Input("확인된 보상 대상 일수",d.compensated,{if(!busy)update(d.copy(compensated=it.take(20),confirmed=false))})
            Input("확인된 1일 보상액(원)",d.dailyAmount,{if(!busy)update(d.copy(dailyAmount=it.take(20),confirmed=false))})
        }
        "severance_compute"->{
            Hint("입력된 1일 임금 × 확인된 계속근로 일수 × 확인된 연간 지급일수 ÷ 기준일수")
            Input("확인된 1일 임금(원)",d.dailyAverage,{if(!busy)update(d.copy(dailyAverage=it.take(20),confirmed=false))})
            Input("확인된 계속근로 일수",d.serviceDays,{if(!busy)update(d.copy(serviceDays=it.take(20),confirmed=false))})
            Input("확인된 연간 지급일수",d.multiplierDays,{if(!busy)update(d.copy(multiplierDays=it.take(20),confirmed=false))})
            Input("확인된 연 기준일수",d.yearBasis,{if(!busy)update(d.copy(yearBasis=it.take(3),confirmed=false))})
        }
        else->{
            Hint("한 구간의 단리 산술만 처리합니다. 변제충당·변동이율·복리·구간 중 변제는 별도 검토하십시오.")
            Input("확인된 원채권(원)",d.principal,{if(!busy)update(d.copy(principal=it.take(20),confirmed=false))})
            Input("확인된 원금 변제액(원)",d.repaid,{if(!busy)update(d.copy(repaid=it.take(20),confirmed=false))})
            Input("확인된 해당 기간 이자 원금(원)",d.interestBase,{if(!busy)update(d.copy(interestBase=it.take(20),confirmed=false))})
            Input("확인된 연 이율(%)",d.ratePercent,{if(!busy)update(d.copy(ratePercent=it.take(20),confirmed=false))})
            Input("확인된 이자 일수",d.interestDays,{if(!busy)update(d.copy(interestDays=it.take(20),confirmed=false))})
            Input("확인된 연 기준일수",d.interestYearBasis,{if(!busy)update(d.copy(interestYearBasis=it.take(3),confirmed=false))})
        }
    }
    Input("확인한 입력·산식 출처",d.source,{if(!busy)update(d.copy(source=it.take(250),confirmed=false))})
    Pill(if(d.confirmed)"입력 확인됨" else "입력값·산식 직접 확인",d.confirmed){if(!busy)update(d.copy(confirmed=!d.confirmed))}
    Primary("산술 정산 및 저장",!busy&&d.confirmed){
        runCatching{BizSettlement.report(n,d)}.onSuccess{report=it;save();notice="입력 전제의 산술 정산 완료."}.onFailure{report="";notice=it.message?:"자료 확인 필요"}
    }
    if(report.isNotBlank()){CardBlock{SelectionContainer{Text(report)}}
        Secondary("내부 정산표 저장",!busy){outgoing=report;output.launch(task.id+"_정산검토.txt")}}
    if(notice.isNotBlank())Hint(notice)
}
