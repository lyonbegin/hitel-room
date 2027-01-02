package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import java.time.YearMonth

@Composable internal fun BizObligationCalendarPanel(profile:BizBusiness,month:YearMonth,catalog:BizCatalog,put:(BizScheduleEvent)->Boolean){
    val ops=profile.ops?:BizBusinessOps()
    val uri=LocalUriHandler.current
    var expanded by remember(profile.id){mutableStateOf(false)}
    var closing by remember(profile.id,ops.dutyFacts?.fiscalMonth){mutableStateOf(ops.dutyFacts?.fiscalMonth?.toString().orEmpty())}
    var showNo by remember(profile.id){mutableStateOf(false)}
    var selected by remember(profile.id,month){mutableStateOf<BizObligationCandidate?>(null)}
    var actual by remember(profile.id,month,selected){mutableStateOf("")}
    var note by remember(profile.id,month,selected){mutableStateOf("")}
    var confirm by remember(profile.id,month,selected){mutableStateOf(false)}
    var notice by remember(profile.id,month){mutableStateOf("")}
    Section("사업장 신고·보험 일정 후보")
    Hint("2027년 일반 기준일을 계산합니다. 사업장 적용 여부와 공휴일·토요일·개별 연장·실제 고지일은 자동 판정하지 않습니다.")
    Secondary(if(expanded)"신고 일정 후보 닫기" else "신고 일정 후보 확인"){expanded=!expanded}
    if(!expanded)return
    if(month.year!=BizObligationCalendar.rulesYear){Hint("현재 확인된 기준은 2027년입니다. 다른 연도는 공식 월별 일정을 조회하십시오.");return}
    Hint("등록된 과세유형: "+ops.identity.taxType.ifBlank{"미입력"}+" / 사업자 구분: "+profile.entityKind.ifBlank{"미입력"}+" / 직원 규모: "+profile.staffBand.ifBlank{"미입력"})
    Hint("법정 의무 메뉴의 직접 확인 조건에 따라 분류합니다. 적용되지 않는 후보는 등록하지 마십시오.")
    Input("법인의 사업연도 종료월 (선택)",closing,{closing=it.filter(Char::isDigit).take(2)},placeholder="예: 12")
    val candidates=BizObligationCalendar.candidates(month,closing.toIntOrNull()).filter{c->catalog.tasks.any{it.id==c.rule.taskId}}
    Secondary(if(showNo)"조건 불일치 숨기기" else "조건 불일치 후보 보기"){showNo=!showNo}
    candidates.filter{showNo||BizDuty.taxStatus(ops.dutyFacts,it.rule.id)!=BizDuty.NO}.forEach{c->
        CardBlock{
            val existing=ops.events.firstOrNull{it.id==c.id}
            Label(c.rule.title,14f,700)
            Hint("대상 기간 "+c.period+" · 일반 기준일 "+c.nominal+(if(c.weekend)" · 주말, 실제 기한 확인" else ""))
            Hint(BizDuty.taxStatus(ops.dutyFacts,c.rule.id)+" / "+c.rule.condition)
            if(existing!=null)Hint("등록됨: "+existing.date)
            else Secondary("적용 여부 및 날짜 확인",BizDuty.taxStatus(ops.dutyFacts,c.rule.id)!=BizDuty.NO){selected=c}
        }
    }
    selected?.let{c->
        CardBlock{
            Label(c.rule.title+" / "+c.period,16f,700)
            Secondary("공식 근거 열기"){runCatching{uri.openUri(c.rule.sourceUrl)}.onFailure{notice="공식 근거 페이지를 열지 못했습니다."}}
            Secondary("국세청 선택 월 세무일정 열기"){runCatching{uri.openUri(BizOfficialCalendar.url(month))}.onFailure{notice="공식 월별 일정을 열지 못했습니다."}}
            Input("공식 화면에서 확인한 실제 날짜",actual,{actual=it.take(10)},placeholder="YYYY-MM-DD")
            Input("확인 근거·예외 여부",note,{note=it.take(140)},multi=true,placeholder="공식 일정, 사업장 고지서 등 확인 근거")
            Primary("확인한 일정 등록",BizCommon.validDate(actual)&&note.isNotBlank()){confirm=true}
            Secondary("취소"){selected=null}
            if(confirm)Confirm("사업장 적용 일정 확인","해당 사업장의 대상 기간, 실제 기한과 적용 예외를 공식 자료에서 직접 확인하셨습니까? 이 기록은 법정 의무 판단이나 신고 증명이 아닙니다.",{confirm=false}){
                runCatching{val event=BizObligationCalendar.register(c,actual,note,true);require(ops.events.none{it.id==event.id}){"이미 등록한 일정입니다."};check(put(event)){"일정 저장 실패"}}
                    .onSuccess{selected=null;notice="확인된 날짜를 사업장 일정에 등록했습니다."}.onFailure{notice=it.message.orEmpty()}
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
