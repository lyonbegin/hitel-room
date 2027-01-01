package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

internal data class BizPortalRoute(val name:String,val url:String,val instruction:String)
internal object BizPortals {
    private val tax=BizPortalRoute("국세청 홈택스","https://www.hometax.go.kr/","로그인 후 해당 신고·납부·신청 메뉴와 제출 권한을 확인하십시오.")
    private val insurance=BizPortalRoute("4대사회보험 정보연계센터","https://www.4insure.or.kr/","사업장 인증 후 자격 취득·상실 또는 가입내역 확인 업무를 선택하십시오.")
    private val edi=BizPortalRoute("건강보험 EDI","https://edi.nhis.or.kr/","사업장 인증 후 보험료 고지내역 조회 또는 보수월액 변경 서식을 확인하십시오.")
    private val registry=BizPortalRoute("대법원 인터넷등기소","https://www.iros.go.kr/index.jsp","해당 등기 유형과 전자신청 가능 여부를 확인하십시오.")
    private val court=BizPortalRoute("대한민국 법원 전자소송포털","https://ecfs.scourt.go.kr/psp/index.on?m=PSPJ02M10","전자소송 안내에서 사건 및 제출 서류 종류를 확인하십시오.")
    private val work=BizPortalRoute("고용24 구인신청 안내","https://www.work24.go.kr/cm/c/f/1100/selecSystInfo.do?currentPageNo=1&recordCountPerPage=9&systClId=SC00000109&systId=SI00000336&upprSystClId=","기업회원 로그인 후 채용지원 → 구인신청 → 구인신청 등록 메뉴를 확인하십시오.")
    private val commerce=BizPortalRoute("정부24 통신판매업 신고","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11300000006&HighCtgCD=-","민원 신청 안내에서 신청 자격과 첨부서류를 확인하십시오.")
    private val taxIds=setOf("B003","B004","B005","B007","B008","B009","B010","B011","B012","B016","B017","B019","B021","B022","B025","B026","B028","B029","B030","B031")
    fun route(id:String):BizPortalRoute?=when{
        id in taxIds->tax
        id in listOf("B036","B037","B039")->insurance
        id in listOf("B038","B043")->edi
        id in (56..62).map{"B%03d".format(java.util.Locale.ROOT,it)}->registry
        id in listOf("B063","B064","B065","B066","B067","B068","B070")->court
        id in listOf("B094","B100","B101")->work
        id=="B041"->BizPortalRoute("노동포털 취업규칙 신고","https://labor.moel.go.kr/minwonApply/minwonFormat.do?searchVal=SN004","기업회원 인증 후 신고서 작성 및 최종 제출은 직접 확인하십시오.")
        id=="B044"->BizPortalRoute("고용·산재보험 토탈서비스","https://total.comwel.or.kr/","사업장 로그인 후 보수총액 신고 메뉴를 확인하십시오.")
        id in listOf("B078","B079","B080","B081")->BizPortalRoute("정부24","https://www.gov.kr/","실제 인허가 기관 및 기존 접수번호를 확인하십시오. 기관별 세부 메뉴는 다릅니다.")
        id=="B082"->BizPortalRoute("벤처확인시스템","https://www.smes.go.kr/venturein/auth/login","회원 로그인 후 해당 확인 유형과 신청내역을 확인하십시오.")
        id=="B083"->BizPortalRoute("기업부설연구소 신고관리시스템","https://www.rnd.or.kr/","기업 인증 후 신고내역 또는 신규·변경신고를 선택하십시오.")
        id in listOf("B086","B087","B088","B089","B090")->BizPortalRoute("하이코리아","https://www.hikorea.go.kr/","본인 또는 적격 권한으로 전자민원·방문예약 가능 유형을 확인하십시오.")
        id=="B092"->BizPortalRoute("정부24 식품관련 영업신고","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000021&tp_seq=09","업종 및 관할 기관의 인터넷 신청 가능 여부를 확인하십시오.")
        id in listOf("B113","B120")->BizPortalRoute("네이버 스마트플레이스","https://new.smartplace.naver.com/","업체 관리권한을 확인하고 내 업체의 정보 수정 화면으로 이동하십시오.")
        id=="B127"->BizPortalRoute("네이버 광고주센터","https://ads.naver.com/help/faq/991","광고계정 인증 후 공식 API 사용 신청 안내를 확인하십시오.")
        id=="B132"->BizPortalRoute("노동포털 산업재해조사표","https://labor.moel.go.kr/minwonApply/minwonFormat.do?searchGubun=&searchRlm=2&searchVal=AH038","공식 제출 대상 및 사업장별 자료를 확인하십시오.")
        id=="B069"->BizPortalRoute("대한민국 법원 전자공탁","https://ekt.scourt.go.kr/","당사자 권한 및 공탁신청 유형을 확인하십시오.")
        id=="B091"->commerce
        else->null
    }
}
@Composable internal fun BizPortalPanel(task:BizTask,enabled:Boolean){
    val route=BizPortals.route(task.id)?:return
    val uri=LocalUriHandler.current
    var confirm by remember(task.id){mutableStateOf(false)}
    var error by remember(task.id){mutableStateOf("")}
    Section("공식 처리 사이트")
    Hint(route.instruction)
    Secondary(route.name+" 열기",enabled){confirm=true}
    if(confirm)Confirm("공식 사이트 열기","외부 브라우저에서 해당 사이트를 엽니다. 비즈의 업무 자료, 인증정보, 첨부파일은 자동 전송하지 않습니다. 본인이 공식 사이트에서 확인하고 처리해 주세요.",{confirm=false}){
        runCatching{uri.openUri(route.url)}.onFailure{error="공식 사이트를 열지 못했습니다."}
    }
    if(error.isNotBlank())Hint(error)
}

