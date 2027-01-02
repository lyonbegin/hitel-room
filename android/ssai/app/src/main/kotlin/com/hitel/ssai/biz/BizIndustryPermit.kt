package com.hitel.ssai.biz

import java.util.UUID

/** Publicly documented permit-preparation routes; actual activity and authority decide applicability. */
internal data class BizIndustryPermitRule(val id:String,val title:String,val activity:String,val authority:String,val serviceCode:String,
    val taskId:String,val fields:List<String>,val route:String){
    val url get()="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD="+serviceCode
}
internal data class BizIndustryPermitCheck(val activity:String="미확인",val checks:Map<String,String> = emptyMap(),
    val checkedOn:String="",val notes:String="")
internal object BizIndustryPermit{
    val activityStates=listOf("미확인","실제 영업 해당","해당 없음 확인")
    val fieldStates=listOf("미확인","자료 확인","해당 없음 확인","기관 공동이용 확인")
    val rules=listOf(
        BizIndustryPermitRule("food","식품 영업신고","신고대상 음식점·제과점 등 식품영업","시·군·구","14600000021","B092",
            listOf("영업 형태와 소재지","식품위생 교육 및 건강진단 대상 확인","건축물 용도·토지이용","가스·소방·지하수·이동판매 등 조건 확인"),"정부24 민원에서 실제 영업 형태 및 구비자료 선택 → 본인 인증 → 작성 화면 확인. 허가·등록 대상과 구별."),
        BizIndustryPermitRule("hygiene","공중위생영업 신고","미용·이용·숙박·목욕 등 해당 공중위생 영업","시·군·구","14600000292","B078",
            listOf("영업 유형·영업소","시설과 설비 현황","건물 용도 및 사용권","미용·이용 면허 또는 안전점검 등 조건 확인"),"해당 영업 유형 선택 → 신청자 및 관할 확인 → 신고서·자료 준비. 관광숙박 등 다른 허가와 구별."),
        BizIndustryPermitRule("academy","학원 설립·운영 등록","학원 운영 (교습소·개인과외는 별도 제도)","교육지원청","13404000081","B078",
            listOf("교육 분야 및 설립 주체","학원 시설·설비 및 위치","건축물대장·사용권","법인·개인 확인 및 해당 전기안전 자료"),"정부24 민원 안내 → 관할 교육지원청 확인 → 방문·우편 경로 확인. 온라인 접수 자동화 대상으로 표시하지 않음."),
        BizIndustryPermitRule("construction","건설업 등록","등록 대상 건설 공사업","관할 등록기관","15000000230","B078",
            listOf("건설업 세부 업종·등록 대상","재무·자본금 자료","보증 가능 금액 자료","사무실·시설·장비 확인","기술인력 자료"),"건설업 종류별 관할과 자본·기술·시설 기준 확인 → 민원 신청 경로 확인."),
        BizIndustryPermitRule("sports","체육시설업 신고","신고형 체육시설(체력단련장·수영장 등)","시·군·구","13700000094","B078",
            listOf("시설 유형 및 소재지","시설·설비·사용권 확인","신고 또는 변경 여부","법인 여부 및 시설별 추가 자료"),"신고형과 등록형 시설 구분 → 공식 민원에서 구비자료 및 관할 확인."),
        BizIndustryPermitRule("sports-reg","체육시설업 등록","등록형 체육시설(골프장·스키장 등)","관할 시·도","13700000092","B078",
            listOf("등록 대상 시설과 사업계획","시설 및 부동산 사용권","사업계획 승인·변경 여부 확인","시설별 법정 첨부자료"),"등록 대상 및 선행 승인 확인 → 공식 등록 절차 확인."),
        BizIndustryPermitRule("tourism","관광사업 등록","여행업·관광숙박 등 등록 대상 관광사업","시·군·구 등","13700000163","B078",
            listOf("관광사업 세부 유형","사업계획과 시설 유형","부동산 소유 또는 사용 관계","시설 도면 및 부대영업 인허가 조건","보증보험 등 유형별 요건"),"세부 관광사업 유형과 등록·사업계획 승인 구별 → 신청 안내 및 관할 확인."),
        BizIndustryPermitRule("health-food","건강기능식품 판매업 신고","건강기능식품 일반·유통전문 판매업","시·군·구","14700000484","B078",
            listOf("판매업 유형·소재지","영업자 법정 교육·결격 확인","유통전문 등 유형별 계약·시설 확인"),"판매업 또는 한시적 유형 확인 → 공식 민원에서 신청서와 증빙 선택."),
        BizIndustryPermitRule("ecommerce","통신판매업 신고","소비자 대상 통신판매 (신고 면제 별도 확인)","시·군·구 등","11300000006","B091",
            listOf("실제 판매 방식 및 신고 면제 검토","사업자등록·법인 여부","사이트 주소·호스트 정보","선지급식 구매안전서비스 대상 여부"),"신고 대상·면제와 관할 확인 → 공식 신고 페이지 직접 인증 → 입력 대조."),
        BizIndustryPermitRule("hospital","의료기관 개설허가 또는 변경허가","병원급 의료기관 개설","관할 시·도 등","14600000063","B078",
            listOf("개설 주체 및 의료기관 종류","시설·인력·장비 기준","사업계획 및 법인 해당 자료","선행 심의 대상 및 관할 확인"),"병원급 여부 및 선행 심의 대상 확인 → 공식 허가 안내에서 관할과 접수 방법 확인."),
        BizIndustryPermitRule("clinic","의료기관 개설신고 또는 변경신고","의원·치과의원·한의원·조산원 개설","시·군·구","14600000065","B078",
            listOf("개설 자격·기관 유형","시설 및 인력 현황","면허·자격 자료","법인 해당 서류 및 공동이용 확인"),"의원급 신고인지 확인 → 관할 보건소 및 공식 신고 안내 확인."),
        BizIndustryPermitRule("farmstay","농어촌 민박사업자 신고","농어촌민박 요건에 해당하는 숙박 영업","시·군·구","13800000313","B078",
            listOf("소재지의 농어촌·준농어촌 해당 여부","거주·주택 유형·소유 또는 임차 예외","시설 및 안전 기준","신고자 자격 및 증빙"),"농어촌민박 요건 및 예외 확인 → 정부24 신고 안내에서 관할과 접수 방법 확인."),
        BizIndustryPermitRule("waste","폐기물처리업 허가","폐기물 수집·운반·처분·재활용업 허가 대상","시·도 또는 환경청","14800000196","B078",
            listOf("처리업 세부 유형 및 변경 여부","시설·장비·처리 또는 운반계획","기술능력 및 자격 자료","보관용량·공정도·환경 관련 조건","변경허가의 기존 허가 및 변경 자료"),"폐기물 유형·관할 확인 → 선행 사업계획 검토 → 정부24가 안내하는 공식 접수 경로 확인.")
    )
    fun rule(id:String)=rules.firstOrNull{it.id==id}
    fun validate(id:String,c:BizIndustryPermitCheck){
        val r=requireNotNull(rule(id))
        require(c.activity in activityStates&&BizCommon.validDate(c.checkedOn)&&c.notes.length<=300)
        require(c.checks.keys.all{it in r.fields}&&c.checks.values.all{it in fieldStates})
        require(c.activity=="실제 영업 해당"||c.checks.isEmpty()){"해당 영업인지 먼저 확인하십시오."}
        require(c.activity!="해당 없음 확인"||c.notes.isNotBlank()){"해당 없음 확인 근거를 기록하십시오."}
    }
    fun update(ops:BizBusinessOps,id:String,c:BizIndustryPermitCheck,confirmed:Boolean):BizBusinessOps{
        require(confirmed);validate(id,c)
        return ops.copy(permitChecks=ops.permitChecks.orEmpty()+(id to c))
    }
    fun status(r:BizIndustryPermitRule,c:BizIndustryPermitCheck?):String{
        if(c==null||c.activity=="미확인")return "활동 확인 필요"
        if(c.activity=="해당 없음 확인")return "사용자 해당 없음 확인"
        return if(r.fields.all{c.checks[it] in fieldStates.drop(1)})"자료 항목 대조 기록" else "추가 자료 확인 필요"
    }
    fun draft(r:BizIndustryPermitRule,c:BizIndustryPermitCheck):String{
        validate(r.id,c);require(c.activity=="실제 영업 해당")
        return buildString{
            appendLine("[인허가 준비 검토 문서 — 공식 신청서·허가증 아님]")
            appendLine(r.title+" / 확인일 "+c.checkedOn)
            appendLine("관할 후보: "+r.authority+" / "+r.activity)
            appendLine("공식 경로: "+r.url)
            r.fields.forEach{appendLine(it+": "+(c.checks[it]?:"미확인"))}
            appendLine("사용자 확인 메모: "+c.notes)
            appendLine("실제 의무·공동이용·구비서류 및 신청 가능 여부는 공식 기관에서 재확인하십시오. 자동 접수 없음.")
        }
    }
    fun event(r:BizIndustryPermitRule,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        require(r in rules&&confirmed&&BizCommon.validDate(date)&&note.isNotBlank()&&note.length<=140)
        return BizScheduleEvent(id="permit-"+UUID.nameUUIDFromBytes((r.id+"|"+date).toByteArray(Charsets.UTF_8)),title=r.title+" 준비",category="행정",date=date,taskId=r.taskId,
            source="사용자가 확인한 인허가 준비 일정: "+note,sourceUrl=r.url,preparationDays=14)
    }
    fun source(url:String)=rules.any{it.url==url}
}
