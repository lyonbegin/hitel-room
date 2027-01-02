package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizScopeReviewPanel(profile:BizBusiness,entry:BizIndustryEntry,onSave:(BizBusinessOps)->Boolean){
    val saved=BizScopeReview.saved(profile,entry.id)
    val current=saved?.let{BizScopeReview.current(profile,it)}==true
    var expanded by remember(profile.id,entry.id){mutableStateOf(false)}
    var state by remember(profile.id,entry.id,saved,current){mutableStateOf(if(current)saved!!.state else BizScopeReview.states.first())}
    var actual by remember(profile.id,entry.id,saved,current){mutableStateOf(saved?.actualActivity.orEmpty())}
    var note by remember(profile.id,entry.id,saved,current){mutableStateOf(if(current)saved!!.note else "")}
    var date by remember(profile.id,entry.id){mutableStateOf("")}
    var dateNote by remember(profile.id,entry.id){mutableStateOf("")}
    var confirm by remember(profile.id,entry.id){mutableStateOf(false)}
    var calConfirm by remember(profile.id,entry.id){mutableStateOf(false)}
    var notice by remember(profile.id,entry.id){mutableStateOf("")}
    Hint(BizScopeReview.status(profile,entry.id))
    Secondary(if(expanded)"업무범위 확인 접기" else "실제 업무 확인·기록"){expanded=!expanded}
    if(expanded){
        Hint("실제로 제공하는 서비스·대상·시설·제품·계약 주체를 입력하십시오. 법정 인허가 면제 판정이 아닙니다.")
        Input("실제 업무 내용",actual,{actual=it.take(300)},multi=true)
        BizScopeReview.states.forEach{s->Pill(s,state==s){state=s}}
        Input("공식 근거·관할 확인 메모",note,{note=it.take(500)},multi=true)
        Primary("업무범위 확인 기록 저장",actual.isNotBlank()&&note.isNotBlank()){confirm=true}
        if(confirm)Confirm("업무범위 확인","실제 사업 내용과 사용자 확인 근거를 저장합니다. 허가·면제·접수 완료는 아닙니다.",{confirm=false}){
            confirm=false
            runCatching{kotlin.check(onSave(BizScopeReview.save(profile,entry.id,state,actual,note,LocalDate.now(ZoneId.of("Asia/Seoul")).toString(),true)))}
                .onSuccess{notice="업무범위 확인 기록 저장 완료"}.onFailure{notice=it.message?:"저장 실패"}
        }
        if(current){
            if(saved!!.state=="별도 영업 확인 필요")Hint("실제 추가 영업에 해당하는 업종을 사업장 설정에서 선택한 다음 공식 민원 후보를 확인하십시오.")
            Input("다음 확인 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
            Input("재확인 일정 근거",dateNote,{dateNote=it.take(140)})
            Secondary("업무범위 재확인 일정 등록",BizCommon.validDate(date)&&dateNote.isNotBlank()){calConfirm=true}
            if(calConfirm)Confirm("업무범위 재확인 일정","직접 확인할 날짜를 등록합니다. 법정 신청기한이 아닙니다.",{calConfirm=false}){
                calConfirm=false
                runCatching{
                    val e=BizScopeReview.event(profile,entry,date,dateNote,true)
                    val ops=profile.ops?:BizBusinessOps()
                    val old=ops.events.firstOrNull{it.id==e.id}
                    require(old==null||(!BizScopeReview.eventCurrent(profile,old)&&old.source!="사용자 수정 일정")){"동일 일정이 있습니다."}
                    kotlin.check(onSave(ops.copy(events=ops.events.filterNot{it.id==e.id}+e)))
                }.onSuccess{notice="재확인 일정 등록 완료"}.onFailure{notice=it.message?:"일정 등록 실패"}
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
