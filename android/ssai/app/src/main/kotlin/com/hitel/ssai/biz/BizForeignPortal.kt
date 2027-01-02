package com.hitel.ssai.biz

/** Public guidance, not a determination of immigration eligibility or online availability. */
internal object BizForeignPortal{
    private const val home="https://www.hikorea.go.kr/"
    private const val manual="https://www.immigration.go.kr/bbs/immigration/47/465762/download.do"
    private const val serviceGuide="https://www.moj.go.kr/bbs/immigration/47/448128/download.do"
    private const val extension="https://foreigner.gov.kr/contents/foreignerContents/?htmlNo=m010102"
    val ids=setOf("B086","B087","B088","B089","B090")
    fun route(id:String):BizPortalRoute?{
        fun r(name:String,guide:String,instruction:String)=BizPortalRoute("하이코리아 "+name,home,instruction,guide)
        return when(id){
            "B086"->r("외국인등록 준비",manual,"외국인 본인 또는 적격 신청권자 확인 → 정보광장의 체류자격별 안내와 관할 관서에서 외국인등록 절차 확인 → 지원되는 방문예약 방식 확인 → 통합신청서, 여권, 체류지 및 자격별 자료 대조. 등록번호·여권번호는 공식 화면에서만 직접 입력하십시오. 방문예약은 등록 신청 자체가 아닙니다.")
            "B087"->r("체류기간 연장",extension,"본인 또는 적격 권한으로 로그인 → 민원신청 → 전자민원에서 실제 체류자격의 연장 유형 선택 및 온라인 지원 여부 확인. 만료일·신청 시기를 원문과 대조하고, 현재 요구되는 첨부·수수료 화면까지 확인하십시오. 방문만 가능한 경우 관할 및 예약 절차를 확인하십시오.")
            "B088"->r("체류자격 변경",manual,"체류자격별 안내에서 현재 자격과 변경 희망 자격, 실제 활동, 필요 자료 및 관할 확인 → 민원신청에서 해당 변경 유형의 온라인 지원 여부 확인 → 지원되지 않으면 방문예약 경로 확인. 자격 변경 허가를 받았다고 간주하지 않습니다.")
            "B089"->r("근무처 변경·추가",manual,"체류자격과 기존·신규 근무처 및 실제 업무를 대조하십시오. 체류자격에 따라 허가와 신고가 다르므로 관할 안내에서 유형·신청권자·처리 시기를 확인 → 민원신청의 전자민원 또는 방문예약 경로 확인 → 변경 전후 업무·계약·사업장 자료를 대조합니다. 사업주 로그인만으로 근로자의 신청 권한이 생기지 않습니다.")
            "B090"->r("방문예약",serviceGuide,"공식 사이트의 방문예약에서 신청인 유형, 실제 민원 종류, 관할 관서 및 예약 가능 날짜를 확인하십시오. 방문 목적·관서·예약일·필요 자료를 대조하고 예약 확정 버튼 직전에 멈춥니다. 대행을 원하면 공식 등록 대행기관 목록과 권한을 별도 확인하십시오. 예약이나 대행은 비즈가 실행하지 않습니다.")
            else->null
        }
    }
    fun extraChecks(id:String):List<BizTransferField>{
        if(id !in ids)return emptyList()
        fun item(key:String,label:String,detail:String)=BizTransferField("foreign-"+key,label,"",detail,setOf("공식 화면 확인"),false)
        val role=item("applicant","실제 외국인·신청권자 확인","본인 또는 적법한 신청권자·대행 권한을 공식 화면 또는 관할 안내에서 확인합니다. 사업주 여부만으로 신청권을 확정하지 않습니다.")
        val kind=when(id){
            "B086"->item("registration","외국인등록 관할 및 준비자료","등록 신청 유형·방문 및 본인확인 요구와 현재 자격별 준비자료를 확인합니다.")
            "B087"->item("extension","현재 자격·만료일 및 온라인 연장 대상","현재 체류기간과 관할·연장 유형·신청 가능 시기를 원문에서 확인합니다.")
            "B088"->item("status","현재·변경 희망 체류자격","현재 자격, 변경 대상, 실제 활동의 허용 여부 및 필요 서류를 공식 안내와 대조합니다.")
            "B089"->item("workplace","변경·추가 허가 또는 신고 유형","현재 체류자격과 근무처 변경내용을 대조하여 관할 안내에서 허가·신고 구분과 신청 시점을 확인합니다.")
            "B090"->item("reservation","방문 목적·관할·예약 가능 여부","공식 화면에서 실제 민원 종류, 신청인, 관서 및 방문 희망 시간을 비교합니다. 예약 확정을 의미하지 않습니다.")
            else->error("외국인 민원 유형 누락")
        }
        return listOf(role,kind)
    }
}
