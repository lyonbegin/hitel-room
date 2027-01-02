package com.hitel.ssai.biz

/** The official notice determines the actual response channel, not the generic portal entry. */
internal object BizTaxAuditPortal {
    const val guide="https://www.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=8283&mi=11429"
    const val rights="https://www.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=239039&mi=40654"
    const val entry="https://www.hometax.go.kr/"
    fun route()=BizPortalRoute("세무조사 통지 기반 소명자료 준비",entry,"실제 조사 통지 원문에서 관할 조사관서·대상 세목·기간·요구자료와 제출 방법을 대조하십시오. 홈택스 로그인은 사업자 자료 조회용이며 소명자료 회신은 통지 원문에서 지정한 방법으로만 준비합니다. 국세청 안내에서 조사 절차 및 납세자 권리보호 안내를 읽고 필요한 경우 관할 담당자에게 해당 제도 이용방법을 직접 확인하십시오. 대리·출석·제출·기한 연장은 실행하지 않습니다.",guide,"response")
    fun extraChecks(id:String)=if(id=="B014")listOf(
        BizTransferField("audit-notice","조사 통지 원문·관할 확인","","실제 통지의 요구자료·기한·제출 방법과 조사관서를 확인합니다.",setOf("공식 화면 확인"),false),
        BizTransferField("audit-evidence","실제 소명자료 목록 대조","","장부·거래 증빙과 실제 요구자료를 대조합니다. 조사 수감·권리 신청·회신은 직접 또는 적격자에게 맡깁니다.",setOf("공식 화면 확인"),false)
    )else emptyList()
}
