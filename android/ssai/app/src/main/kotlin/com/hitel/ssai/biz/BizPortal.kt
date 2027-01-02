package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

internal data class BizPortalRoute(val name:String,val url:String,val instruction:String,val guideUrl:String="",val mode:String="submission"){
    val actionLabel get()=when(mode){"lookup"->"공식 조회·발급";"response"->"기관 대응";"registration"->"공식 시스템 등록";else->"공식 신청"}
    val reviewLabel get()=when(mode){"lookup"->"조회·발급 화면 확인";"response"->"회신·서류 제출 직전 확인";"registration"->"등록·수정 직전 확인";else->"제출 직전 확인"}
}
internal object BizPortals {
    private const val incomeGuide="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=238910"
    private const val vatGuide="https://www.nts.go.kr/nts/na/ntt/selectNttInfo.do?mi=2163&nttSn=1352987"
    private const val incomeDataGuide="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=239045"
    private const val reportGuide="https://www.nts.go.kr/nts/na/ntt/selectNttList.do?bbsId=50701&mi=40324"
    private const val corpGuide="https://www.nts.go.kr/upload/contents/cntnts/1627607248581_13513913529835896.pdf"
    private fun tax(instruction:String,guide:String="")=BizPortalRoute("국세청 홈택스","https://www.hometax.go.kr/",instruction,guide)
    private fun taxRoute(id:String)=when(id){
        "B003"->tax("사업장 인증 → 세금신고 → 원천세 신고 → 신고 종류 선택 → 귀속·지급연월 및 입력 자료 대조 → 제출 직전 검토. 손택스에서도 원천세 신고 메뉴를 확인할 수 있습니다.")
        "B004"->tax("회원 로그인 → 지급명세 관련 자료 제출 메뉴 → 소득 종류와 제출 주기 선택 → 작성 또는 지원 파일 변환 → 제출 직전 검토.",incomeDataGuide)
        "B005"->tax("회원 로그인 → 지급명세·자료·공익법인 → 일용·간이지급명세서 제출 → 일용근로소득 종류 → 직접작성 자료 대조. 기간 및 지급내역 확인 후 최종 전송은 사용자만 수행합니다.",incomeDataGuide)
        "B007","B016","B026"->tax("사업장 인증 → 세금신고 → 부가가치세 신고 → 신고 유형 선택 → 기간·매출·매입 자료 대조 → 미리보기까지 확인. 대리 신고 권한은 별도 확인하십시오.",vatGuide)
        "B008","B017","B025"->tax("본인 인증 → 세금신고 → 종합소득세 신고 → 해당 신고서 및 정기·기한후 등 유형 선택 → 신고서 입력·검토. 세무대리 권한 확인 및 제출·지방소득세 신고는 별도입니다.",incomeGuide)
        "B009"->tax("법인 권한 인증 → 세금신고 → 법인세 → 해당 정기신고·중간예납 등 선택 → 작성·변환 및 부속서류 준비 → 최종 검토. 공개 안내 자료의 메뉴 명칭은 현재 화면과 다를 수 있습니다.",corpGuide)
        "B010"->tax("세금신고에서 대상 세목과 원 신고내역을 확인하십시오. 경정청구 가능 여부 및 기간을 검토한 뒤 해당 세목의 경정청구 메뉴가 지원되는지 확인합니다.")
        "B015"->BizPortalRoute("국세청 불복청구 안내","https://d.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=8298&mi=11490","통지서와 처분을 확인 → 과세전적부심사·이의신청·심사청구 중 해당 절차 선택 → 공식 안내의 홈택스 로그인 연결 → 요청사항·이유·증빙과 권한 대조. 심판청구 등 별도 절차는 관할 확인 후 진행.","https://www.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=8349&mi=11813")
        "B027"->tax("작성 중인 해당 세목 신고서를 공식 화면에서 열어 미리보기로 확인하십시오. 제출·전자서명은 하지 않습니다.",reportGuide)
        "B011"->tax("대상 세목의 신고내역과 환급 발생 여부를 확인하고 환급금·환급계좌 관련 메뉴를 검색하십시오. 환급 종류에 따라 별도 신청 여부가 다릅니다.")
        "B012"->tax("통지 원문에서 요청기관·세목·기한·문서번호를 확인하십시오. 해당 통지의 온라인 회신 경로가 안내된 경우 그 경로에서 자료를 대조하십시오.")
        "B019","B021"->tax("대상 세목 신고내역에서 접수증·납부서를 열어 과세기간·금액·납부기한·계좌를 대조하십시오. 납부·이체 및 계좌 확인은 공식 화면에서 사용자가 직접 수행합니다.",reportGuide)
        "B022"->BizPortalRoute("정부24 사업자등록증명 발급","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000016&tp_seq=01","증명 발급 안내 → 본인 인증 → 사업자·용도·수령 방식 확인 → 신청 직전 검토. 온라인 대리 신청은 지원되지 않습니다. 발급 후 MyGOV 신청내역에서 수령물을 확인하십시오.")
        "B028"->tax("세금신고 → 해당 세목 및 신고 유형 → 작성된 신고서 미리보기 → 제출 직전 최종 확인. 비즈는 전송하지 않습니다.",reportGuide)
        "B029"->tax("세금신고 → 신고서 조회·삭제·부속서류 → 전자신고 결과조회 또는 해당 세목 신고내역에서 접수증·납부서를 확인하십시오.",reportGuide)
        "B030"->tax("세금신고 → 해당 세목 → 신고 부속·증빙서류 제출 화면 → 원 신고와 첨부 서류 대조. 최종 제출은 사용자가 공식 사이트에서 확인합니다.",reportGuide)
        "B031"->tax("사업자등록 관련 메뉴에서 휴·폐업 신고를 찾으십시오. 폐업일·사업장·인허가 폐업 여부·미처리 세금신고를 확인하고 최종 접수는 직접 수행합니다.","https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7779&mi=2447")
        else->error("미등록 세무 경로")
    }
    private fun edi(instruction:String,guide:String)=BizPortalRoute("건강보험 EDI","https://edi.nhis.or.kr/",instruction,guide)
    private fun registry(id:String):BizPortalRoute{
        val detail=when(id){
            "B056"->"설립 유형·발기인/설립자·정관·출자·임원 자료"
            "B057"->"본점 이전 전후 소재지·결의·관할 변경 여부"
            "B058"->"임원 취임·중임·퇴임 구분 및 결의·임기·승낙 자료"
            "B059"->"변경 전후 상호·목적, 정관 및 결의 자료"
            "B060"->"자본 변경 유형·주식/출자·결의·납입/감자 관련 자료"
            "B061"->"설치·이전·폐지 유형과 지점 소재지·결의 자료"
            "B062"->"해산·청산인·청산종결 중 실제 단계와 결의·정리 자료"
            else->error("미등록 법인 등기")
        }
        return BizPortalRoute("대법원 인터넷등기소","https://www.iros.go.kr/index.jsp","법인등기 신청 → 실제 법인·등기 유형에 맞는 신청서 작성/제출 메뉴 → "+detail+" 대조 → 관할·권한·첨부 및 수수료를 확인하십시오. 전자신청 가능 여부는 공식 화면에서 확인하며 전자서명·제출은 직접 수행합니다.")
    }
    private fun court(id:String):BizPortalRoute{
        val detail=when(id){
            "B063"->"민사서류 → 민사본안 → 소장; 사건명·관할·당사자·청구취지·원인 및 증거 대조"
            "B064"->"민사서류에서 답변서 검색; 기존 사건번호·송달 원문·답변 취지와 증거 대조"
            "B065"->"민사서류에서 준비서면 검색; 해당 사건·쟁점·주장·증거 대조"
            "B066"->"민사서류 → 지급명령(독촉)신청; 채권 내용·당사자·관할·소명자료 대조"
            "B067"->"민사집행서류 → 채권압류 등; 집행권원·채무자·제3채무자 및 채권 특정 자료 대조"
            "B068"->"민사집행서류 → 부동산 등 집행 → 부동산강제경매신청서; 집행권원·부동산·첨부자료 대조"
            "B070"->"회생파산서류에서 개인회생 또는 파산 유형 선택; 실제 관할·당사자·재산/채무 자료 대조"
            else->error("미등록 소송 유형")
        }
        return BizPortalRoute("대한민국 법원 전자소송포털",if(id=="B068")"https://ecfs.scourt.go.kr/psp/index.on?m=PSPA18M01" else "https://ecfs.scourt.go.kr/psp/index.on?m=PSPJ02M10",
            "전자소송 사용자 등록 및 해당 사건의 권한 확인 → 서류제출 → "+detail+". 온라인 작성 지원 여부·서류 및 전자서명은 공식 화면에서 확인하십시오.",
            "https://ecfs.scourt.go.kr/psp/help/ecfs_scourt_manual_v1.1.pdf")
    }
    private val work=BizPortalRoute("고용24 구인신청 안내","https://www.work24.go.kr/cm/c/f/1100/selecSystInfo.do?currentPageNo=1&recordCountPerPage=9&systClId=SC00000109&systId=SI00000336&upprSystClId=","기업회원 로그인 후 채용지원 → 구인신청 → 구인신청 등록 메뉴를 확인하십시오.")
    private val commerce=BizPortalRoute("정부24 통신판매업 신고","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11300000006&HighCtgCD=-","민원 신청 안내에서 신청 자격과 첨부서류를 확인하십시오.")
    private val taxIds=setOf("B003","B004","B005","B007","B008","B009","B010","B011","B012","B016","B017","B019","B021","B022","B025","B026","B028","B029","B030","B031","B015","B027")
    private fun mode(id:String)=when(id){
        in BizSafetyPortal.ids->"lookup"
        in BizAdPortal.ids->"registration"
        "B019","B021","B027","B029","B038","B039","B077","B080","B084"->"lookup"
        "B012","B014","B046","B047","B048","B049","B050","B064","B065","B079"->"response"
        "B113","B120","B150"->"registration"
        else->"submission"
    }
    /** Use only known official host boundaries, never unverified redirects or a task's free text. */
    private val providerHosts=linkedMapOf(
        "si4n.nhis.or.kr" to "사회보험통합징수포털","hometax.go.kr" to "홈택스","nts.go.kr" to "홈택스","gov.kr" to "정부24",
        "4insure.or.kr" to "4대사회보험","edi.nhis.or.kr" to "건강보험 EDI",
        "iros.go.kr" to "인터넷등기소","ecfs.scourt.go.kr" to "전자소송","ekt.scourt.go.kr" to "전자공탁",
        "work24.go.kr" to "고용24","labor.moel.go.kr" to "노동포털","total.comwel.or.kr" to "고용·산재보험 토탈서비스",
        "nlrc.go.kr" to "노동위원회","msds.kosha.or.kr" to "안전보건공단 MSDS","adrhome.reb.or.kr" to BizAdministrativePortal.mediationProvider,"eum.go.kr" to "토지이음","portal.kosha.or.kr" to "산업안전포털",
        "smes.go.kr" to "벤처확인시스템","rnd.or.kr" to "기업부설연구소","hikorea.go.kr" to "하이코리아",
        "new.smartplace.naver.com" to "네이버 스마트플레이스","ads.naver.com" to "네이버 광고주센터","business.daangn.com" to "당근비즈니스"
    )
    fun provider(route:BizPortalRoute):BizProviderGuide?{
        if(!BizReferences.safeUrl(route.url))return null
        val host=runCatching{java.net.URI(route.url).host.lowercase(java.util.Locale.ROOT)}.getOrNull()?:return null
        if(host=="labor.moel.go.kr"&&runCatching{java.net.URI(route.url).path=="/inforls/dsgnInst.do"}.getOrDefault(false))return BizProviderAuth.guides.singleOrNull{it.name==BizSafetyPortal.provider}
        val name=providerHosts.entries.firstOrNull{host==it.key||host.endsWith("."+it.key)}?.value?:return null
        return BizProviderAuth.guides.singleOrNull{it.name==name}
    }
    fun relatedLookup(id:String):List<BizPortalRoute> = when(id){
        "B039"->listOf(BizPortalRoute("사회보험통합징수포털 완납증명 발급","https://si4n.nhis.or.kr/jpba/JpBaa00101.do",
            "사업장 로그인 → 제증명 발급 → 완납증명서에서 해당 보험 탭·발급용도·사업장관리번호 확인. 최근 납부는 즉시 반영되지 않을 수 있으므로 발급 결과를 대조하십시오.",
            "https://si4n.nhis.or.kr/jpca/JpCab00105.do","lookup"))
        "B038"->listOf(BizPortalRoute("사회보험통합징수포털 고지·산출내역","https://si4n.nhis.or.kr/jpba/JpBaa00101.do",
            "사업장 로그인 → 보험료 산출내역 및 납부 결과 조회 → 보험 종류·고지월·금액을 대조하십시오.",
            "https://si4n.nhis.or.kr/jpca/JpCab00101.do","lookup"))
        else->BizSafetyPortal.alternatives(id)
    }
    fun route(id:String):BizPortalRoute?=rawRoute(id)?.copy(mode=mode(id))
    private fun rawRoute(id:String):BizPortalRoute?=when{
        id in taxIds->taxRoute(id)
        id=="B014"->BizTaxAuditPortal.route()
        id=="B036"->edi("사업장 인증 → 전체서식 → 신고/신청 → 4대 공통 신고 → 직장가입자 자격취득 신고서 → 대상 공단·취득일·보수 및 해당 조건을 대조. 개인 식별정보는 공식 화면에서만 직접 입력하십시오.","https://edi.nhis.or.kr/webedi/help/html/appli/ap_02.html")
        id=="B037"->edi("사업장 인증 → 전체서식 → 신고/신청 → 4대 공통 신고 → 직장가입자 자격상실 신고서 → 대상 공단·상실일·사유 및 정산 자료 대조. 최종 전송은 직접 확인하십시오.","https://edi.nhis.or.kr/webedi/help/html/appli/ap_03.html")
        id=="B039"->BizPortalRoute("4대사회보험 정보연계센터","https://www.4insure.or.kr/","사업장 회원 인증 → 증명서 발급 → 가입내역 확인 또는 사업장 가입자 명부 유형 선택. 완납증명은 아래 사회보험통합징수포털의 별도 발급 경로를 사용하십시오.")
        id=="B038"->edi("사업장 인증 → 받은문서 → 개인별 고지·산출내역 → 해당 고지년월과 보험료·정산 자료 확인. 다른 보험 고지 금액은 통합징수포털 또는 해당 기관 자료와 대조하십시오.","https://edi.nhis.or.kr/webedi/file_sy/goji_sanchul.html")
        id=="B043"->edi("사업장 인증 → 신고/신청 → 4대보험 공통신고 → 가입자 → 보수(소득)월액 변경신청서 → 대상 공단·변경 월·금액 및 지원 파일을 대조하십시오.","https://edi.nhis.or.kr/webedi/help/html/appli/ap_11.html")
        id in (56..62).map{"B%03d".format(java.util.Locale.ROOT,it)}->registry(id)
        id in listOf("B063","B064","B065","B066","B067","B068","B070")->court(id)
        id in listOf("B094","B100","B101")->work
        id=="B041"->BizPortalRoute("노동포털 취업규칙 신고","https://labor.moel.go.kr/minwonApply/minwonFormat.do?searchVal=SN004","기업회원 인증 후 신고서 작성 및 최종 제출은 직접 확인하십시오.")
        id=="B044"->BizPortalRoute("고용·산재보험 토탈서비스","https://total.comwel.or.kr/","사업장 로그인 후 보수총액 신고 메뉴를 확인하십시오.")
        id=="B046"->BizPortalRoute("고용노동부 노동포털","https://labor.moel.go.kr/portalGuide/portal_guide.do","사업주는 받은 출석·자료제출 요구 원문에서 관할과 회신 방법을 확인하십시오. 노동포털의 사업주 지원·감독 시정 관련 기능은 권한별로 확인합니다. 근로자용 진정 신청 화면을 사업주 회신으로 사용하지 마십시오.","https://labor.moel.go.kr/minwonSysInfo/wagesolway.do")
        id in listOf("B047","B048","B049")->BizPortalRoute("노동위원회 온라인 사건신청·조회","https://nlrc.go.kr/nlrc/login/phoneLogin.do?page_kind=MY_EVENT_LOGIN&sear_gubn=","사용자 역할과 사건번호·관할 노동위원회·통지상의 회신 기한 확인 → 온라인 사건 조회 또는 통지에 명시된 제출 경로 확인 → 답변서·증거자료를 대조. 근로자의 구제신청과 사업주의 답변은 구별하십시오.","https://nlrc.go.kr/nlrc/gyeonggi/main.do")
        id=="B050"->BizPortalRoute("고용노동부 노동포털","https://labor.moel.go.kr/minwonApply/minwonApply.do?searchGubun=2","받은 조사·출석 요청과 실제 당사자 역할을 확인 → 관할 지방고용노동관서가 지정한 회신 경로에서 사실자료를 대조. 파견 관련 민원 목록은 참고용이며 사업주 답변을 근로자 진정서로 제출하지 마십시오.","https://labor.moel.go.kr/portalGuide/portal_guide.do")
        id in listOf("B077","B084")->BizPortalRoute("토지이음 토지이용·인허가 규제 조회","https://www.eum.go.kr/web/am/amMain.jsp","소재지 검색 → 토지이용계획 열람 → 용도지역·행위제한·규제안내서 확인. 건축물 용도 및 해당 업종의 관할 기관 요건은 별도 대조하십시오. 공개 조회는 허가 가능 여부 확정이 아닙니다.","https://www.eum.go.kr/web/am/visit.jsp")
        id=="B150"->BizPortalRoute("산업안전포털 KRAS 위험성평가","https://portal.kosha.or.kr/kras/implement/","사업장 소속 권한 확인 → 위험성평가 실시 → 연도·사업장·평가구분·방법 확인 → 평가 등록 화면 확인. 현장 근로자 참여·개선조치·공유 자료를 대조하며 위험성평가 인정 신청과 구별합니다.","https://portal.kosha.or.kr/kras/evaluation/outline")
        id in BizAdministrativePortal.ids->BizAdministrativePortal.route(id)
        id=="B082"->BizPortalRoute("벤처확인시스템","https://www.smes.go.kr/venturein/auth/login","회원 로그인 후 해당 확인 유형과 신청내역을 확인하십시오.")
        id=="B083"->BizPortalRoute("기업부설연구소 신고관리시스템","https://www.rnd.or.kr/","기업 인증 후 신고내역 또는 신규·변경신고를 선택하십시오.")
        id in BizForeignPortal.ids->BizForeignPortal.route(id)
        id=="B092"->BizPortalRoute("정부24 식품관련 영업신고","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000021&tp_seq=09","업종 및 관할 기관의 인터넷 신청 가능 여부를 확인하십시오.")
        id in listOf("B113","B120")->BizPortalRoute("네이버 스마트플레이스","https://new.smartplace.naver.com/","업체 관리권한을 확인하고 내 업체의 정보 수정 화면으로 이동하십시오.")
        id in BizAdPortal.ids->BizAdPortal.route(id)
        id in BizSafetyPortal.ids->BizSafetyPortal.route(id)
        id=="B132"->BizPortalRoute("노동포털 산업재해조사표","https://labor.moel.go.kr/minwonApply/minwonFormat.do?searchGubun=&searchRlm=2&searchVal=AH038","공식 제출 대상 및 사업장별 자료를 확인하십시오.")
        id=="B069"->BizPortalRoute("대한민국 법원 전자공탁","https://ekt.scourt.go.kr/","당사자 권한 및 공탁신청 유형을 확인하십시오.")
        id=="B091"->commerce
        else->null
    }
}
@Composable internal fun BizPortalPanel(task:BizTask,enabled:Boolean,profile:BizBusiness?=null){
    val route=BizPortals.route(task.id)?:return
    val uri=LocalUriHandler.current
    var confirm by remember(task.id){mutableStateOf(false)}
    var error by remember(task.id){mutableStateOf("")}
    var authConfirm by remember(task.id){mutableStateOf(false)}
    Section("공식 처리 사이트")
    Hint(route.actionLabel+" · "+route.instruction)
    BizPortals.provider(route)?.let{guide->
        CardBlock{
            Label(guide.name+" 이용 안내",14f,700)
            Hint(guide.auth)
            Hint("등록 방법: "+guide.registration)
            Hint("조회 위치: "+guide.location)
            val check=profile?.ops?.providerAccess.orEmpty()[guide.name]
            if(profile!=null)Hint("이 사업장의 사용자 확인 기록: "+BizProviderAccess.summary(check,java.time.LocalDate.now(java.time.ZoneId.of("Asia/Seoul"))))
            Hint(if(guide.publicLookup)"공개 조회는 사업자 인증이나 소유권 확인이 아닙니다." else "공식 화면에서 현재 회원 유형·권한·지원 인증을 직접 확인하십시오. 인증정보는 비즈에 입력하지 않습니다.")
            Secondary(if(guide.publicLookup)"공개 조회 시작" else "기관 로그인·인증 안내 열기",enabled){authConfirm=true}
            if(authConfirm)Confirm("공식 기관 페이지 이동","공식 외부 화면을 엽니다. 로그인 및 인증은 사용자가 직접 진행하며 자료와 인증정보를 자동 전송하지 않습니다.",{authConfirm=false}){
                runCatching{uri.openUri(guide.url)}.onFailure{error="기관 안내를 열지 못했습니다."}
            }
        }
    }
    if(route.guideUrl.isNotBlank()&&BizReferences.safeUrl(route.guideUrl)){
        Secondary("공식 업무 안내 보기",enabled){runCatching{uri.openUri(route.guideUrl)}.onFailure{error="안내 페이지를 열지 못했습니다."}}
    }
    BizPortals.relatedLookup(task.id).forEach{alt->CardBlock{
        Label(alt.name,14f,700);Hint(alt.instruction)
        BizPortals.provider(alt)?.let{Hint(it.auth+" / "+it.registration)}
        Secondary("별도 "+alt.actionLabel+" 경로 열기",enabled){runCatching{uri.openUri(alt.url)}.onFailure{error="공식 조회 경로 열기 실패"}}
        Secondary("기관별 발급 안내",enabled){runCatching{uri.openUri(alt.guideUrl)}.onFailure{error="발급 안내 열기 실패"}}
    }}
    Secondary(route.name+" 열기",enabled){confirm=true}
    if(confirm)Confirm("공식 사이트 열기","외부 브라우저에서 해당 사이트를 엽니다. 비즈의 업무 자료, 인증정보, 첨부파일은 자동 전송하지 않습니다. 본인이 공식 사이트에서 확인하고 처리해 주세요.",{confirm=false}){
        runCatching{uri.openUri(route.url)}.onFailure{error="공식 사이트를 열지 못했습니다."}
    }
    if(error.isNotBlank())Hint(error)
}

