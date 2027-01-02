package com.hitel.ssai.biz

/** Public procedure guides; actual competent office, eligibility and forms remain user-confirmed. */
internal object BizAdministrativePortal {
    const val mediationProvider="임대차분쟁조정위원회"
    const val mediationHome="https://adrhome.reb.or.kr/adrhome/reb/main.do"
    const val mediationApply="https://adrhome.reb.or.kr/adrhome/reb/dispute/dispute.do?Key=10302000000002022101715"
    const val mediationGuide="https://adrhome.reb.or.kr/adrhome/reb/LO010100/03/10301000000002022101316"
    const val gov="https://www.gov.kr/"
    const val govGuide="https://foreigner.gov.kr/foreignerService/for_guide/kor/UserGuideForeigners_ko.pdf"
    val mediationIds=setOf("B071","B072","B073","B074")
    val adminIds=setOf("B078","B079","B080","B081","B085")
    val ids=mediationIds+adminIds
    private fun mediation(topic:String)=BizPortalRoute("상가 임대차 분쟁조정 (선택)",mediationApply,
        "당사자가 조정을 원하는 경우에만 이용하는 별도 경로입니다. "+topic+
        " 분쟁조정 → 조정신청 → 자가진단에서 계약 당사자·소재지 관할·중복 사건 등을 직접 확인 → 본인 인증 및 동의 → 상가건물 신청 유형·신청취지·이유와 증빙을 확인하십시오. 접수 전 멈추며 조정 신청이 계약 통지·소송·법정 기한 준수를 대신하지 않습니다.",mediationGuide)
    private fun government(topic:String,mode:String="submission")=BizPortalRoute("정부24 민원 안내·처리 경로",gov,topic,govGuide,mode)
    fun route(id:String):BizPortalRoute?=when(id){
        "B071"->mediation("차임 납입·연체 주장과 계약·통지 자료를 대조하십시오.")
        "B072"->mediation("갱신 요구·거절 일자와 기존 통지 자료를 대조하십시오.")
        "B073"->mediation("권리금 제안·신규 임차인 관련 사실과 주장·증빙을 대조하십시오.")
        "B074"->mediation("원상복구 약정·입퇴거 사진·시설 변경·견적을 대조하십시오.")
        "B078"->government("민원서비스에서 정확한 허가·인가·등록·신고 명칭을 찾아 신청방법·처리기관·구비서류·수수료를 확인하십시오. 온라인 신청이 가능한 실제 민원만 선택하고, 다른 기관 또는 방문만 가능한 절차는 안내된 창구를 확인합니다. 해당 기관의 실제 신청서와 준비자료를 대조한 후 최종 제출 직전에서 멈춥니다.")
        "B079"->government("정부24로 신청한 민원이라면 같은 신청인으로 로그인 → MyGOV → 나의 신청내역 → 서비스 신청내역에서 기존 접수번호 및 기관을 확인하십시오. 보완 요청 원문·기한·제출 방법을 대조하고 관할 기관이 지정한 보완 경로만 사용합니다. 별도 시스템이나 방문 제출이 지정되어 있을 수 있으므로 새 신청으로 대체하지 마십시오.","response")
        "B080"->government("정부24로 접수한 민원이라면 로그인 → MyGOV → 나의 신청내역 → 서비스 신청내역 → 신청일·접수번호·처리상태를 대조하십시오. 공식 결과 및 선택한 수령방법에 따라 출력·수령 가능 여부를 확인합니다. 다른 기관 접수 건은 실제 기관에서 대조하며 등록증 수령을 자동 확인하지 않습니다.","lookup")
        "B081"->government("기존 허가증·등록증 원문에서 유효기간 또는 갱신 조건을 확인하십시오. 정확한 업종과 인허가 명칭으로 민원서비스를 검색해 갱신·연장 제도가 실제 존재하는지, 처리기관·기간·신청방법·서류를 대조합니다. 갱신 없는 인허가 또는 별도 창구는 실제 기관 안내에 따르십시오.")
        "B085"->government("민원서비스에서 사용자가 지정한 정확한 민원명을 검색 → 현재 안내의 신청자격·제출방법·구비서류·최신 서식을 확인하십시오. 공식 서식 다운로드 또는 입력 화면을 직접 대조한 뒤 준비값을 입력합니다. 준비표는 원본 공식 서식이 아니며 온라인 신청 불가 민원은 관할 제출 방식만 확인합니다.")
        else->null
    }
    fun extraChecks(id:String):List<BizTransferField>{
        fun check(k:String,l:String,d:String)=BizTransferField("admin-"+k,l,"",d,setOf("공식 화면 확인"),false)
        if(id in mediationIds)return listOf(
            check("eligibility","조정 선택 및 자가진단","당사자가 실제 조정을 원하는지, 중복 사건과 관할 및 공식 자가진단을 확인합니다. 별도의 계약 통지·법적 기한은 그대로 확인합니다."),
            check("claim","신청 취지·이유 및 증빙","상가건물의 실제 분쟁 유형과 사실·주장·청구 내용을 증빙에 대조합니다. 조정 성립을 보장하지 않습니다.")
        )
        return when(id){
            "B078","B085"->listOf(check("service","실제 민원과 관할","정확한 민원 명칭·처리기관·인터넷 신청 가능 여부를 공식 안내에서 확인합니다."))
            "B079"->listOf(check("notice","보완 통지의 원문과 방법","기존 접수 건에 대한 보완 요청 원문·기한·제출 방식 및 담당 기관을 확인합니다. 재신청을 대신 사용하지 않습니다."))
            "B080"->listOf(check("delivery","실제 수령 방법·등록증 상태","공식 처리결과와 수령 방식을 확인합니다. 내부 기록은 증서 발급·수령 증명이 아닙니다."))
            "B081"->listOf(check("renewal","갱신 제도 및 기존 증서","기존 증서와 관할 기관이 공개한 실제 갱신 또는 연장 요건·기한을 직접 확인합니다."))
            else->emptyList()
        }
    }
}
