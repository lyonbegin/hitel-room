package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizProviderAccessPanel(profile:BizBusiness,provider:String,onSave:(BizBusinessOps)->Boolean){
    val ops=profile.ops?:BizBusinessOps()
    val stored=ops.providerAccess.orEmpty()[provider]
    val today=LocalDate.now(ZoneId.of("Asia/Seoul"))
    var current by remember(profile.id,provider,stored){mutableStateOf(stored?:BizProviderAccessCheck("미등록","미선택",today.toString()))}
    var edit by remember(profile.id,provider){mutableStateOf(false)}
    var confirm by remember(profile.id,provider){mutableStateOf(false)}
    var notice by remember(profile.id,provider){mutableStateOf("")}
    Section("이 사업장의 기관 이용 준비")
    Hint("현재: "+BizProviderAccess.summary(stored,today)+(stored?.let{" / "+it.method+" / "+it.checkedOn}.orEmpty()))
    Hint("공식 사이트에서 사업장 선택·로그인·권한을 직접 확인한 기록입니다. 앱에서 인증을 대신하거나 연결 유지 여부를 검사하지 않습니다.")
    Secondary(if(edit)"준비 상태 편집 닫기" else "준비 상태 기록"){edit=!edit}
    if(edit){
        if(BizProviderAccess.publicOnly(provider))Hint("공개 자료를 직접 조회한 기록입니다. 사업자 본인인증이나 소유 권한 확인으로 표시하지 않습니다.") else Hint("1. 공식 페이지에서 회원 유형과 사업장 권한을 확인하십시오. 2. 사이트에서 제공하는 인증 방법을 선택하고 공식 인증 앱에서 승인하십시오. 3. 원래 공식 화면에서 로그인과 사업장 정보를 확인하십시오.")
        BizProviderAccess.statesFor(provider).forEach{s->Pill(s,current.state==s){current=current.copy(state=s)}}
        BizProviderAccess.methodsFor(provider).forEach{m->Pill(m,current.method==m){current=current.copy(method=m)}}
        Input("직접 확인일",current.checkedOn,{current=current.copy(checkedOn=it.take(10))},placeholder="YYYY-MM-DD")
        Input("캘린더 재확인 날짜 (선택)",current.reviewOn,{current=current.copy(reviewOn=it.take(10))},placeholder="YYYY-MM-DD")
        Primary("상태 저장"){confirm=true}
        if(confirm)Confirm("사용자 확인 기록","공식 사이트에서 확인하신 상태만 기록합니다. 인증서·비밀번호·인증번호·세션은 입력하거나 저장하지 않습니다.",{confirm=false}){
            confirm=false
            runCatching{check(onSave(BizProviderAccess.update(ops,provider,current,true,today)))}
                .onSuccess{edit=false;notice="사업장별 이용 준비 상태와 선택한 재확인 일정을 저장했습니다."}.onFailure{notice=it.message?:"상태 저장 실패"}
        }
    }
    if(stored!=null)Secondary("확인 기록 지우기"){if(onSave(BizProviderAccess.remove(ops,provider)))notice="확인 기록을 지웠습니다."}
    if(notice.isNotBlank())Hint(notice)
}
