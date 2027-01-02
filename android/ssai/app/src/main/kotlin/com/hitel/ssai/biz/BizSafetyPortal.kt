package com.hitel.ssai.biz

/** Official directory and EDI guide checked publicly; never a health decision or service booking. */
internal object BizSafetyPortal{
    const val directory="https://labor.moel.go.kr/inforls/dsgnInst.do"
    const val provider="노동부 지정전문기관 조회"
    const val edi="https://edi.nhis.or.kr/"
    const val healthGuide="https://edi.nhis.or.kr/webedi/help/html/receive/re_03.html"
    const val changeGuide="https://edi.nhis.or.kr/webedi/help/html/appli/ap_15.html"
    const val msds="https://msds.kosha.or.kr/MSDSInfo/kcic/msdssearchMsds.do"
    val msdsIds=setOf("B160","B161","B162")
    val ids=setOf("B129","B139","B140","B142","B143")+msdsIds
    private fun msdsRoute(topic:String)=BizPortalRoute("안전보건공단 MSDS 참고자료 공개 조회",msds,
        "화학물질정보검색 → MSDS검색에서 물질명·CAS번호로 참고자료를 확인하십시오. "+topic+" 실제 유통 제품의 최신 MSDS는 제조·수입·판매 공급자로부터 받은 원문을 사용합니다. 공단 공개 자료는 참고용이며 실제 제품의 위험성·법적 적합성·경고표지의 적합성을 확정하지 않습니다.",msds,"lookup")
    private fun publicRoute(title:String,instruction:String)=BizPortalRoute(title,directory,instruction,directory,"lookup")
    fun route(id:String):BizPortalRoute?=when(id){
        "B129"->publicRoute("시설·공정 관련 전문기관 공개 조회","시설·기계의 실제 종류 및 법정 검사·진단 필요 여부를 확인한 뒤 노동포털 지정기관 현황에서 업무 범위가 맞는 기관을 검색하십시오. 다른 법정 검사기관이 담당하는 경우 해당 관할 경로를 확인합니다. 실제 현장 점검이나 검사 성적서는 적격 기관에 의뢰하며 앱은 대신 발급하지 않습니다.")
        "B160"->msdsRoute("실제 제품 목록·공정 및 공급자 최신 개정본을 대조합니다.")
        "B161"->msdsRoute("구본·신본의 공급자·제품 식별과 개정일을 확인하고 내부 텍스트 비교 결과를 원문과 대조합니다.")
        "B162"->msdsRoute("실제 용기 제품에 해당하는 공급자 원문을 대조하고 표지의 현행 형식·그림문자·규격은 적격 검토를 받으십시오. 내부 출력 검토안을 현장용 법정 표지로 사용하지 않습니다.")
        "B139"->publicRoute("작업환경측정 지정기관 공개 조회","고용노동부 노동행정정보의 지정 전문기관 현황에서 작업환경측정기관 종류·지역·업무 범위를 확인하십시오. 사업장 공정, 실제 유해인자와 기존 측정자료를 적격 기관에 대조하여 계획을 준비합니다. 측정 대상 확정이나 현장 측정을 실행하지 않습니다.")
        "B140"->publicRoute("시료 채취·분석 전문기관 조회","지정기관 현황에서 작업환경측정기관의 현재 지정 종류, 세부 업무범위 및 연락처를 확인하십시오. 시료 채취·분석은 실제 적격 기관의 업무이며 비즈의 등록 자료는 의뢰 준비용입니다.")
        "B142"->BizPortalRoute("건강보험 EDI 건강검진 대상자 조회",edi,"사업장 권한으로 EDI 로그인 → 전체서식의 받은문서 → 건강보험료/건강검진에서 건강검진 대상자 문서 선택 → 검진연도·지점·대상 자료를 대조하십시오. 대상 변경 필요 여부는 공식 명단 및 안내에서 확인합니다. 직원 별칭과 필요한 일정만 비즈에 기록하고 상세 건강정보·전체 명단은 가져오지 마십시오.",healthGuide,"lookup")
        "B143"->publicRoute("특수건강진단 지정기관 조회","노동부 지정 전문기관 현황에서 특수건강진단기관의 지정 종류와 업무 가능 범위를 확인하고 실제 근로자의 업무·유해인자 및 관할 기준을 적격 기관과 대조하십시오. 검진 자격·주기 확정이나 검진·예약 실행은 하지 않습니다.")
        else->null
    }
    fun alternatives(id:String):List<BizPortalRoute> = if(id=="B142")listOf(
        BizPortalRoute("건강검진 대상자 변경 준비",edi,"EDI 신고/신청의 건강검진·환급금 영역에서 대상자 변경(추가·제외) 신청서의 현재 항목을 확인하십시오. 명단의 추가·제외·근무 구분 수정이 실제 필요한지 대조한 후 화면의 확인 및 최종 신고 직전에서 멈춥니다. 주민번호나 상세 검진정보는 공식 화면에서만 직접 처리하십시오.",changeGuide,"registration")
    ) else emptyList()
    fun extraChecks(id:String):List<BizTransferField>{
        if(id !in ids)return emptyList()
        fun item(k:String,l:String,d:String)=BizTransferField("safety-"+k,l,"",d,setOf("공식 화면 확인"),false)
        return when(id){
            in msdsIds->listOf(item("reference","공개 자료와 공급자 MSDS 구분","공개 검색 결과는 참고용이며 실제 제품 공급자 최신 원문과 구별하여 확인합니다."),item("product","실제 제품·원본 개정 상태","제품 식별·공급자·개정일·실제 첨부 원문을 확인합니다. 위험성 또는 현장 표지 적합성을 인증하지 않습니다."))
            "B129"->listOf(item("provider","실제 시설과 적격 전문기관","시설·업무 종류에 맞는 법정 기관과 업무 범위를 확인합니다."),item("scope","검사·현장 점검 범위","적격 기관에 요구되는 검사의 종류 및 실제 의뢰 범위를 확인합니다."))
            "B142"->listOf(item("roster","검진연도 및 사업장 대상 문서","실제 해당 사업장·검진연도·지점·공단 명단을 확인합니다."),item("privacy","직원 정보 최소화","별칭 및 일정 외 상세 개인 검진정보를 비즈로 가져오지 않고 공식 화면에서 직접 확인합니다."))
            else->listOf(item("provider","실제 지정기관과 업무범위","현재 공식 지정 종류 및 기관의 업무 범위를 확인합니다."),item("scope","실제 전문기관 확인 사항","공정 및 유해인자·검진이나 측정 의뢰 범위를 실제 적격 기관에 확인합니다. 앱이 대상 또는 검사 결과를 확정하지 않습니다."))
        }
    }
}
