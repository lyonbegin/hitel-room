package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizNumbersIntakePanel(task:BizTask,profile:BizBusiness?,data:BizLocalData,busy:Boolean,apply:(BizLocalData)->Boolean){
    val list=BizNumbersIntake.eligible(task,profile)
    if(profile==null)return
    val business=profile.id
    var selected by remember(business,task.id){mutableStateOf("")}
    var period by remember(business,task.id){mutableStateOf(data.period)}
    var preview by remember(business,task.id,selected,period){mutableStateOf<BizNumbersImportPreview?>(null)}
    var confirm by remember(business,task.id,selected,period,preview){mutableStateOf(false)}
    var notice by remember(business,task.id){mutableStateOf("")}
    Section("사업장 표에서 계산 자료 가져오기")
    Hint("같은 사업장의 표준 거래·급여·보험 대사표에서 월별 금액을 읽습니다. 개인 이름과 계좌번호는 계산표에 넣지 않으며, 0과 빈칸을 구분합니다.")
    if(list.isEmpty()){Hint("자료 관리에서 해당 분야의 표준 자료를 먼저 만들거나 동일한 열 이름으로 직접 입력하십시오.");return}
    list.forEach{d->Pill(d.name,d.id==selected){if(!busy)selected=d.id}}
    Input("대상 월",period,{if(!busy)period=it.take(7)},placeholder="YYYY-MM")
    Secondary("원본 대조 및 집계 미리보기",!busy&&selected.isNotBlank()){
        runCatching{BizNumbersIntake.preview(task,profile,selected,period)}.onSuccess{preview=it;notice=""}.onFailure{preview=null;notice=it.message.orEmpty()}
    }
    preview?.let{p->
        Hint("포함 "+p.included+"행 · 다른 월 제외 "+p.excluded+"행")
        p.summary.filterValues{it is Number}.forEach{(k,v)->Hint(k+": "+v)}
        Primary("검토한 계산표로 교체",!busy){confirm=true}
        if(confirm)Confirm("월별 계산표 반영","현재 계산표 및 대조표를 이 자료로 교체하고, 원본 변경 시 재검토가 필요하도록 연결하겠습니까? 실제 세액·보험료·급여 확정은 아닙니다.",{confirm=false}){
            if(BizNumbersIntake.valid(task,profile,p.data)&&apply(p.data)){preview=null;notice="계산 자료 연결 완료"}else notice="원본 변경 또는 저장 실패"
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
