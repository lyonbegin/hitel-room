package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

/** A dated, user-confirmed screening profile. No inference from free-text industry or employee count. */
internal data class BizDutyFacts(val checkedOn:String,val staff:Int?=null,val entity:String="",val vat:String="",val fiscalMonth:Int?=null,
    val answers:Map<String,String> = emptyMap())
internal data class BizDutyRule(val id:String,val title:String,val category:String,val task:String,val law:String,val source:String,val condition:String,
    val flag:String="",val minStaff:Int?=null,val annualPreparation:Boolean=false)
internal object BizDuty {
    const val MATCH="검토 대상"
    const val UNKNOWN="추가 확인 필요"
    const val NO="입력 조건 불일치"
    val choices=listOf("미확인","예","아니오")
    val questions=linkedMapOf(
        "laborScope" to "근로기준법 적용 사업장(동거친족만 사용·가사사용인 등 제외 확인)",
        "withhold" to "원천징수 대상 소득 지급",
        "halfApproved" to "원천세 반기납부 승인 확인",
        "income" to "종합소득 신고 대상",
        "faithful" to "성실신고확인서 제출 대상",
        "annualWages" to "연간 근로·퇴직·사업소득 지급명세서 대상",
        "annualOther" to "연간 이자·배당 등 지급명세서 대상",
        "dailyWages" to "일용근로소득 지급명세서 대상",
        "businessIncome" to "거주자 사업소득 간이지급명세서 대상",
        "employment" to "근로소득 간이지급명세서 대상",
        "health" to "직장 건강보험 가입자 보험료 납부 사업장",
        "healthPayroll" to "직장 건강보험 보수총액 통보 대상",
        "safety" to "산업안전보건법 위험성평가 적용 대상 확인",
        "education" to "안전보건교육 적용 대상 확인(업종별 제외 확인)",
        "medical" to "근로자 일반건강진단 대상 확인",
        "specialMedical" to "특수건강진단 대상 유해인자 업무 확인",
        "measurement" to "작업환경측정 대상 작업장 확인",
        "msds" to "물질안전보건자료 대상물질 취급 확인",
        "food" to "식품위생법 건강진단 대상 영업·종업원 확인",
        "online" to "통신판매업 신고 대상 확인(면제 기준 포함)",
        "harassment" to "직장 내 성희롱 예방교육 적용 대상 확인",
        "disability" to "직장 내 장애인 인식개선교육 적용 대상 확인",
        "foodEducation" to "식품위생교육 적용 영업자·종업원 확인",
        "privacy" to "개인정보처리자로서 직원·고객 정보를 처리하는지 확인",
        "retirement" to "퇴직급여제도 적용 대상 근로자 확인(근속기간·소정근로시간 기준)"
    )
    private const val labor="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029728399"
    private const val safety="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1033667281"
    val rules=listOf(
        BizDutyRule("contract","근로조건 서면 명시·교부","노무","B040","근로기준법 제17조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1027161549","계약 체결·변경 시 검토. 일부 적용 및 교부 예외 확인","laborScope",1),
        BizDutyRule("wages","임금대장·임금명세서 작성·교부","노무","B042","근로기준법 제48조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029728419","임금 지급 때마다 검토. 적용 범위 확인","laborScope",1),
        BizDutyRule("labor-five","5인 이상 근로기준법 적용 검토","노무","B035","근로기준법 제11조",labor,"상시근로자 산정 기준 및 개별 조항 예외 확인","laborScope",5),
        BizDutyRule("work-rules","취업규칙 작성·신고 및 변경","노무","B041","근로기준법 제93조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029728883","10명 이상 기준. 작성·변경 신고와 의견청취 절차 확인","laborScope",10),
        BizDutyRule("council","노사협의회 설치 검토","노무","","근로자참여법 제4조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1017129235","30명 이상 및 근로조건 결정권 있는 사업 단위 확인",minStaff=30),
        BizDutyRule("serious","중대산업재해 안전보건관리체계","안전·보건관리","B163","중대재해처벌법 제3·4조","https://www.law.go.kr/법령/중대재해처벌법","5명 이상 기준, 사업·사업장 단위와 실질적 지배·관리 여부 확인",minStaff=5),
        BizDutyRule("risk","위험성평가 실시·기록·공유","안전·보건관리","B150","산업안전보건법 제36조",safety,"유해위험요인 평가 및 근로자 공유. 시행령·고시와 실시 시점 확인","safety"),
        BizDutyRule("education","정기·채용·작업변경 안전보건교육","안전·보건관리","B135","산업안전보건법 제29조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029342145","업종·인원·교육 종류별 적용 제외 및 시간 확인","education"),
        BizDutyRule("medical","근로자 일반건강진단","안전·보건관리","B142","산업안전보건법 제129조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1032637399","근로 형태별 주기·대체 검진 확인","medical"),
        BizDutyRule("special-medical","특수건강진단","안전·보건관리","B143","산업안전보건법 제130조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1032637399","유해인자별 대상·시기 및 지정기관 확인","specialMedical"),
        BizDutyRule("measurement","작업환경측정","안전·보건관리","B139","산업안전보건법 제125조","https://law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1028064603","작업장·유해인자·도급 여부 및 측정 시기 확인","measurement"),
        BizDutyRule("msds","MSDS 게시·교육","안전·보건관리","B160","산업안전보건법 제114조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029199069","대상물질 확인 및 교육·자료 갱신","msds"),
        BizDutyRule("food","식품영업자 및 종업원 건강진단","행정","B092","식품위생법 제40조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1034924849","영업 종류·종업원 적용 및 검사 주기 확인","food"),
        BizDutyRule("harassment","직장 내 성희롱 예방교육·게시","노무","","남녀고용평등법 제13조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029221855","매년 교육, 규모·구성에 따른 교육 방법과 자료 게시 확인","harassment",annualPreparation=true),
        BizDutyRule("disability","직장 내 장애인 인식개선교육","노무","","장애인고용법 제5조의2","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1026964351","시행령상 연 1회 교육 및 사업장별 방식 확인","disability",annualPreparation=true),
        BizDutyRule("food-education","식품위생교육","행정","B092","식품위생법 제41조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1026748987","신규 영업 전 교육 및 매년 교육 적용·책임자 지정 예외 확인","foodEducation",annualPreparation=true),
        BizDutyRule("privacy","개인정보 안전성 확보조치","행정","","개인정보 보호법 제29조","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1035328875","개인정보처리 범위, 접근통제·기록·내부 관리계획과 예외 확인","privacy"),
        BizDutyRule("retirement","퇴직급여제도·퇴직금 산정","노무","B045","퇴직급여법 제4조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1030452635","계속근로 1년 및 주 15시간 기준, 퇴직급여제도 유형 확인","retirement"),
        BizDutyRule("online","통신판매업 신고","행정","B091","전자상거래법 제12조","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1027062931","거래 규모·횟수에 따른 신고 면제 확인","online")
    )
    fun validate(f:BizDutyFacts){
        require(BizCommon.validDate(f.checkedOn)&& (f.staff==null||f.staff in 0..100000)&& (f.fiscalMonth==null||f.fiscalMonth in 1..12))
        require(f.entity in listOf("","개인","법인","기타")&&f.vat in listOf("","일반","간이","면세","기타"))
        require(f.answers.keys.all{it in questions}&&f.answers.values.all{it in choices})
    }
    private fun flag(f:BizDutyFacts?,key:String)=when(f?.answers?.get(key)){"예"->MATCH;"아니오"->NO;else->UNKNOWN}
    private fun eq(value:String?,target:String)=if(value.isNullOrBlank()||value=="기타")UNKNOWN else if(value==target)MATCH else NO
    private fun both(a:String,b:String)=if(a==NO||b==NO)NO else if(a==MATCH&&b==MATCH)MATCH else UNKNOWN
    fun status(f:BizDutyFacts?,r:BizDutyRule):String{
        val count=if(r.minStaff==null)MATCH else if(f?.staff==null)UNKNOWN else if(f.staff>=r.minStaff)MATCH else NO
        return both(count,if(r.flag.isBlank())MATCH else flag(f,r.flag))
    }
    fun taxStatus(f:BizDutyFacts?,id:String):String=when(id){
        "withholding-month"->both(flag(f,"withhold"),when(flag(f,"halfApproved")){MATCH->NO;NO->MATCH;else->UNKNOWN})
        "withholding-half"->both(flag(f,"withhold"),flag(f,"halfApproved"))
        "vat-general"->eq(f?.vat,"일반")
        "vat-simple"->eq(f?.vat,"간이")
        "income-ordinary"->both(flag(f,"income"),when(flag(f,"faithful")){MATCH->NO;NO->MATCH;else->UNKNOWN})
        "income-faithful"->both(flag(f,"income"),flag(f,"faithful"))
        "corporate"->eq(f?.entity,"법인")
        "annual-wages"->flag(f,"annualWages")
        "annual-other"->flag(f,"annualOther")
        "daily-wages"->flag(f,"dailyWages")
        "business-income"->flag(f,"businessIncome")
        "employment-simple"->flag(f,"employment")
        "health-premium"->flag(f,"health")
        "health-payroll"->flag(f,"healthPayroll")
        else->UNKNOWN
    }
    fun source(url:String)=rules.any{it.source==url}
    fun event(rule:BizDutyRule,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        require(rule in rules&&confirmed&&BizCommon.validDate(date)&&note.isNotBlank()&&note.length<=140)
        return BizScheduleEvent(id="duty-"+UUID.nameUUIDFromBytes((rule.id+"|"+date).toByteArray(Charsets.UTF_8)),title=rule.title,category=rule.category,date=date,taskId=rule.task,
            source=rule.law+" / 사용자가 확인한 일정: "+note.trim(),sourceUrl=rule.source,preparationDays=14)
    }
}
