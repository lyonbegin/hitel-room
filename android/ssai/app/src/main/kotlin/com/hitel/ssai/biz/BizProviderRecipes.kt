package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

/** Publicly documented routes. Authentication, available export formats and actual data remain user-controlled. */
internal data class BizProviderRecipe(val id:String,val provider:String,val title:String,val category:String,val menu:String,
    val entryUrl:String,val guideUrl:String,val fields:List<String>,val templateId:String="",val documentTask:String="")
internal object BizProviderRecipes{
    private const val ntsReport="https://www.nts.go.kr/nts/na/ntt/selectNttList.do?bbsId=50701&mi=40324"
    private const val ntsInvoice="https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7788&mi=2356"
    private const val govMenu="해당 민원 발급 화면에서 인증·신청 내용 확인 → 발급 후 MyGOV 신청내역에서 수령물 확인"
    private const val workGuide="https://www.work24.go.kr/cm/c/g/0100/customerSearch.do?keyword=%EA%B3%A0%EC%9A%A9"
    val all=listOf(
        BizProviderRecipe("nts-invoice","홈택스","전자(세금)계산서 목록·합계표","세무","사업장 로그인 → 전자(세금)계산서 조회 → 매출·매입과 기간 선택 → 목록·합계표 확인. 화면에서 제공되는 다운로드 또는 직접 기록 사용.",
            "https://www.hometax.go.kr/",ntsInvoice,listOf("거래일","구분","공급가액","세액","합계"),"tax-ledger"),
        BizProviderRecipe("nts-report","홈택스","세금 신고내역·접수증·납부서","세무","세금신고 → 해당 세목 신고내역 조회 또는 신고서 조회·삭제·부속서류 메뉴 → 접수번호·신고서·납부서 확인.",
            "https://www.hometax.go.kr/",ntsReport,listOf("세목","귀속기간","납부기한","고지금액","접수번호"),"tax-payment","B029"),
        BizProviderRecipe("gov-business","정부24","사업자등록증명","공통",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000016&tp_seq=01","",listOf("사업자등록번호","상호","대표자","사업장 소재지","개업일"),"identity","B022"),
        BizProviderRecipe("gov-national","정부24","국세 납세증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000011","",listOf("사업자 또는 납세자 표시","증명 발급일","증명 유효기간","증명에 표시된 예외"),documentTask="B012"),
        BizProviderRecipe("gov-local","정부24","지방세 납세증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13100000056&tp_seq=01","",listOf("납세자 표시","발급일","증명 유효기간","증명에 표시된 예외"),documentTask="B012"),
        BizProviderRecipe("gov-income","정부24","소득금액증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000021&tp_seq=01","",listOf("귀속연도","소득 구분","증명된 소득금액","발급일"),documentTask="B008"),
        BizProviderRecipe("edi-health","건강보험 EDI","개인별 건강보험 고지·산출내역","노무","사업장 로그인 → 받은문서 → 4대보험료 → 보험료 고지(산출) 내역서 → 개인별 내역 → 파일변환. 구형 XLS 등은 XLSX 또는 CSV로 변환한 뒤 가져오기.",
            "https://edi.nhis.or.kr/","https://edi.nhis.or.kr/webedi/help/html/receive/re_04.html",listOf("고지년월","보수월액","고지보험료","요양고지보험료","정산보험료","가입자 총 납부할보험료"),"health-bill","B038"),
        BizProviderRecipe("edi-total","건강보험 EDI","4대보험 사업장 고지내역","노무","받은문서 → 4대보험료 → 4대보험 고지(산출)내역서. 개인별 내역은 통합징수포털에서 확인 가능한 화면으로 이동.",
            "https://edi.nhis.or.kr/","https://edi.nhis.or.kr/webedi/help/html/receive/re_07.html",listOf("고지년월","보험 종류","사업장 고지액","근로자·사업주 부담액 확인 상태"),documentTask="B038"),
        BizProviderRecipe("si4n-proof","사회보험통합징수포털","보험료 납부확인·완납증명","노무","사업장 인증 → 제증명 발급 → 보험 종류 선택 → 납부확인서 또는 완납증명서와 발급용도 확인. 발급사실 확인은 별도 메뉴.",
            "https://si4n.nhis.or.kr/jpca/JpCab00105.do","",listOf("사업장관리번호","보험 종류","확인 기간","납부 또는 완납 증명","발급일"),documentTask="B039"),
        BizProviderRecipe("work-hire","고용24","구인공고 및 구인관리 상태","구인","기업 인증서 로그인 → 채용지원의 구인신청/구인관리 → 해당 공고 선택. 기업 마이페이지에서도 구인관리 확인. 다운로드가 없으면 필요한 공고 정보를 직접 기록.",
            "https://www.work24.go.kr/cm/c/f/1100/selecSystInfo.do?systClId=SC00000109&systId=SI00000585",workGuide,listOf("공고명","직무","모집인원","접수마감","공고 진행 상태"),"hire","B094"),
        BizProviderRecipe("sbiz-grant","소상공인24","지원사업 공고 및 신청 진행현황","행정","지원사업 조회 및 신청에서 공고 선택 → 대상 및 기간·필수서류 확인 → 직접 로그인 → 회사·기관 정보와 신청사업 진행현황 확인. 접수 전까지 직접 확인.",
            "https://www.sbiz24.kr/?menu_id=220400","https://www.sbiz24.kr/",listOf("지원사업명","기관","신청마감일","보완마감일","정산마감일","공고주소"),"support-calendar"),
        BizProviderRecipe("startup-grant","K-Startup","창업지원 공고 및 사업신청관리","행정","사업공고 → 모집중 → 해당 공고·첨부파일 확인 → 공식 로그인 → 사업신청관리. 공고별 자격 및 신청서·증빙은 원문 기준으로 직접 확인.",
            "https://www.k-startup.go.kr/web","",listOf("지원사업명","기관","신청마감일","보완마감일","정산마감일","공고주소"),"support-calendar"),
        BizProviderRecipe("wetax-payment","위택스","지방세 납부확인서","세무","발급 → 발급문서 안내 → 지방세 납부확인서 → 신청자·납세자 확인 → 납부내역 조회 → 세목·과세대상·금액·관할 대조. 번호 뒷자리 비표출 등 필요한 범위만 발급하십시오.",
            "https://www.wetax.go.kr/","https://cdn.wetax.go.kr/static/guide/06%20%EB%B0%9C%EA%B8%89/01_%EC%82%AC%EC%9A%A9%EC%9E%90%EB%A7%A4%EB%89%B4%EC%96%BC_%EB%B0%9C%EA%B8%89.pdf",listOf("세목","납부금액","납부일","관할자치단체"),documentTask="B029"),
        BizProviderRecipe("registry-corp","인터넷등기소","법인 등기사항증명서","법무","법인 열람·발급 선택 → 해당 법인을 정확히 검색 → 증명서 유형 및 수수료 확인 → 발급 또는 열람 → 상호·법인등록번호·본점·대표자·임원 기록 대조. 공시 문서의 임원 선임일과 실제 임기만료일은 구별하십시오.",
            "https://www.iros.go.kr/index.jsp","",listOf("법인명","법인등록번호","본점 주소","대표자","등기 목적","발급일"),"corp-registry","B057"),
        BizProviderRecipe("gov-building","정부24","건축물대장 등본·초본","행정","민원 안내에서 일반·집합 및 대장 유형 선택 → 소재지 확인 → 발급·열람 → MyGOV 신청내역에서 수령물 확인. 도면·현황도는 세움터 경로를 별도 확인하고 시설 인허가는 용도·층·면적을 대조하십시오.",
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000098&HighCtgCD=A09002","",listOf("건축물 주소","용도","대장구분","층","면적","발급일"),"building-register","B077"),
        BizProviderRecipe("four-insurance-list","4대사회보험","사업장 가입자 명부","노무","사업장 회원으로 로그인 → 증명서 발급 → 증명서 신청/발급 → 사업장 가입자 명부 선택 → 발급 결과를 확인. 개인 식별번호 등 불필요한 항목은 비표시로 발급하고 내부 직원 ID로 대조하십시오.",
            "https://www.4insure.or.kr/","",listOf("사업장관리번호","증명 발급일","가입 보험 종류","확인된 자격취득일"),documentTask="B036"),
        BizProviderRecipe("rnd-cert","기업부설연구소","연구소·전담부서 인정서","행정","직접 기업 인증 로그인 → 마이페이지 → 보유연구소 조회 → 해당 연구소 또는 전담부서 인정서 출력. 기업명·소재지 등이 변경되면 공식 변경신고 필요 여부도 확인하십시오.",
            "https://www.rnd.or.kr/user/management/reissuance.do","https://www.rnd.or.kr/user/customer/view.do",listOf("기업명","연구소명","인정번호","소재지","인정일","출력일"),documentTask="B083"),
        BizProviderRecipe("venture-cert","벤처확인시스템","벤처기업확인서","행정","기업 회원 로그인 → 마이페이지 → MY벤처현황 → 해당 확인서 및 심의 결과 조회 → 출력 가능하면 확인서 원문 보관. 유효기간은 확인서에서 직접 대조하십시오.",
            "https://www.smes.go.kr/venturein/auth/login","",listOf("기업명","확인번호","확인 유형","유효기간","발급일"),documentTask="B082"),
        BizProviderRecipe("kosha-risk","산업안전포털","사업장 위험성평가 실시 내역","안전·보건관리","공식 로그인 및 사업장 소속 권한신청 → 위험성평가 실시 → 연도·사업장 선택 → 평가명·구분·방법·진행상태 확인. 실제 평가의 근로자 참여 및 감소대책 자료를 별도 대조하십시오.",
            "https://portal.kosha.or.kr/kras/implement/","https://portal.kosha.or.kr/business-apply-search/biz-support/risk-approve/",listOf("등록일","사업장명","위험성평가명","평가구분","평가방법","진행상태"),documentTask="B150"),
        BizProviderRecipe("food-info","식품안전나라","업체 인허가 및 영업상태 검색","행정","업체검색 → 업소명 또는 인허가번호·소재지로 대상 선택 → 인허가기관·업종·영업상태 직접 대조. 공개 검색은 본인 업체 소유권 인증이 아닙니다.",
            "https://www.foodsafetykorea.go.kr/portal/specialinfo/searchInfoCompany.do?menu_grp=MENU_NEW04","",listOf("인허가번호","업체명","업종","소재지","인허가기관","영업상태"),documentTask="B092")
    )
    fun forProvider(provider:String)=all.filter{it.provider==provider}
}

@Composable internal fun BizProviderRecipePanel(provider:String,openData:(String,String)->Unit,openTask:(String)->Unit){
    val uri=LocalUriHandler.current
    val recipes=BizProviderRecipes.forProvider(provider)
    if(recipes.isEmpty())return
    var open by remember(provider){mutableStateOf(false)}
    var notice by remember(provider){mutableStateOf("")}
    Section("자료별 확인 경로")
    Secondary(if(open)"자료 확인 경로 닫기" else "자료별 메뉴 보기 ("+recipes.size+"건)"){open=!open}
    if(!open)return
    recipes.forEach{r->CardBlock{
        Label(r.title,15f,700)
        Hint(r.menu)
        Hint("가져올 값: "+r.fields.joinToString(" · "))
        Secondary("공식 서비스 열기"){runCatching{uri.openUri(r.entryUrl)}.onFailure{notice="서비스 열기 실패"}}
        if(r.guideUrl.isNotBlank())Secondary("기관의 절차 안내"){runCatching{uri.openUri(r.guideUrl)}.onFailure{notice="안내 열기 실패"}}
        if(r.templateId.isNotBlank()){
            Hint("업무용 표준 자료: "+BizDatasetMapping.templates.first{it.id==r.templateId}.name)
            Secondary("이 분야 자료 가져오기·입력"){openData(r.category,r.templateId)}
        }else Hint("원문 증명은 업무에 첨부하고 필요한 값만 직접 기록하십시오.")
        if(r.documentTask.isNotBlank())Secondary("관련 업무에서 원문 보관·대조"){openTask(r.documentTask)}
    }}
    if(notice.isNotBlank())Hint(notice)
}
