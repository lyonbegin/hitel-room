package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId

@Composable internal fun BizDutyPanel(profile:BizBusiness,catalog:BizCatalog,onSave:(BizBusinessOps)->Boolean){
    val ops=profile.ops?:BizBusinessOps();val stored=ops.dutyFacts
    val today=LocalDate.now(ZoneId.of("Asia/Seoul"))
    val uri=LocalUriHandler.current
    var facts by remember(profile.id,stored){mutableStateOf(stored?:BizDutyFacts(today.toString()))}
    var edit by remember(profile.id){mutableStateOf(stored==null)}
    var showNo by remember(profile.id){mutableStateOf(false)}
    var confirmed by remember(profile.id){mutableStateOf(false)}
    var choice by remember(profile.id){mutableStateOf<BizDutyRule?>(null)}
    var date by remember(profile.id,choice){mutableStateOf("")}
    var note by remember(profile.id,choice){mutableStateOf("")}
    var notice by remember(profile.id){mutableStateOf("")}
    var planConfirm by remember(profile.id){mutableStateOf(false)}
    Section("사업장 법정 의무 검토")
    Hint("등록 업종: "+profile.industry+" · 직원 규모: "+profile.staffBand+" · 사업형태: "+profile.entityKind)
    Hint("아래 직접 확인한 조건으로 후보를 분류합니다. 법적 적용을 확정하지 않으며 업종별 예외·근로자 수 산정·개별 기한은 공식 근거와 대조하십시오.")
    Hint("확인일: "+(stored?.checkedOn?:"미확인"))
    Secondary(if(edit)"조건 입력 닫기" else "사업장 조건 입력·갱신"){edit=!edit}
    if(edit){
        Input("법령상 확인한 상시근로자 수 (미확인 시 공란)",facts.staff?.toString().orEmpty(),{v->facts=facts.copy(staff=v.filter(Char::isDigit).take(6).toIntOrNull())})
        Hint("사업형태");listOf("","개인","법인","기타").forEach{v->Pill(v.ifBlank{"미확인"},facts.entity==v){facts=facts.copy(entity=v)}}
        Hint("과세유형");listOf("","일반","간이","면세","기타").forEach{v->Pill(v.ifBlank{"미확인"},facts.vat==v){facts=facts.copy(vat=v)}}
        Input("사업연도 종료월 (법인)",facts.fiscalMonth?.toString().orEmpty(),{v->facts=facts.copy(fiscalMonth=v.filter(Char::isDigit).take(2).toIntOrNull())})
        BizDuty.questions.forEach{(key,label)->
            Label(label,14f,600)
            BizDuty.choices.forEach{v->Pill(v,(facts.answers[key]?:"미확인")==v){facts=facts.copy(answers=facts.answers+(key to v))}}
        }
        Primary("확인한 조건 저장"){
            runCatching{val next=facts.copy(checkedOn=today.toString());BizDuty.validate(next);check(onSave(ops.copy(dutyFacts=next)))}
                .onSuccess{edit=false;notice="조건을 저장했습니다. 일정은 확인 후 등록하십시오."}.onFailure{notice=it.message?:"저장 실패"}
        }
    }
    if(stored!=null){
        val tasks=catalog.tasks.map{it.id}.toSet()
        val plan=BizDutyPlan.preview(ops,2027,today,tasks)
        Section("사업장 맞춤 자동 준비 캘린더")
        Hint("확인 조건과 일치하는 2027년 신고·연간교육의 내부 준비 알림 "+plan.size+"건. 공식 기한은 캘린더에서 별도 확인·등록합니다.")
        plan.take(5).forEach{e->Hint(e.date+" · "+e.title)}
        Primary("연간 준비 일정 구성·갱신"){planConfirm=true}
        if(planConfirm)Confirm("준비 일정 구성","향후 미완료 자동 준비 알림만 갱신합니다. 수동 일정, 지난 일정, 완료·연결 업무 일정은 유지하며 실제 법정기한은 자동 등록하지 않습니다.",{planConfirm=false}){
            planConfirm=false
            runCatching{check(onSave(BizDutyPlan.sync(ops,2027,today,tasks,true)))}
                .onSuccess{notice="사업장 캘린더에 준비 알림을 구성했습니다."}.onFailure{notice=it.message?:"일정 구성 실패"}
        }
    }
    val results=BizDuty.rules.map{it to BizDuty.status(stored,it)}
    Hint("검토 대상 "+results.count{it.second==BizDuty.MATCH}+" · 추가 확인 "+results.count{it.second==BizDuty.UNKNOWN}+" · 입력 조건 불일치 "+results.count{it.second==BizDuty.NO})
    Secondary(if(showNo)"조건 불일치 숨기기" else "조건 불일치도 보기"){showNo=!showNo}
    results.filter{showNo||it.second!=BizDuty.NO}.forEach{(rule,status)->
        CardBlock{
            Label(rule.title,15f,700);Hint(status+" / "+rule.law);Hint(rule.condition)
            Secondary("법령 원문 열기"){runCatching{uri.openUri(rule.source)}.onFailure{notice="원문 열기 실패"}}
            Secondary("직접 확인한 일정 등록",status!=BizDuty.NO){choice=rule}
        }
    }
    choice?.let{rule->
        Label(rule.title,15f,700)
        Input("실제 의무 이행 또는 준비 날짜",date,{date=it.take(10)},placeholder="YYYY-MM-DD")
        Input("근거 및 적용 예외 확인",note,{note=it.take(140)})
        Primary("캘린더 등록",BizCommon.validDate(date)&&note.isNotBlank()){confirmed=true}
        Secondary("취소"){choice=null;confirmed=false}
        if(confirmed)Confirm("의무와 일정 확인","공식 법령 또는 기관 안내에서 실제 적용 여부 및 날짜를 확인하셨습니까?",{confirmed=false}){
            confirmed=false
            runCatching{val e=BizDuty.event(rule,date,note,true);require(ops.events.none{it.id==e.id}){"동일 일정이 등록되어 있습니다."};check(onSave(ops.copy(events=ops.events+e)))}
                .onSuccess{choice=null;notice="캘린더에 등록했습니다."}.onFailure{notice=it.message?:"등록 실패"}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
