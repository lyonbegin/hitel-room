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
        BizProviderRecipe("nts-audit","홈택스","세무조사 통지·소명자료 제출 예정일","세무","실제 조사 통지 원문의 조사관서와 세목·기간·요구자료·기한·제출 방법을 확인해 날짜를 직접 기록하십시오. 홈택스 자료 조회와 관할 조사관서의 회신 경로는 구분합니다. 조사 일정이나 제출 상태를 자동 확인하지 않습니다.",BizTaxAuditPortal.entry,BizTaxAuditPortal.guide,listOf("조사 별칭","관할기관","대상 세목","대상 기간","조사예정일","소명자료제출예정일","확인일","비고"),"tax-audit-calendar","B014"),
        BizProviderRecipe("nts-invoice","홈택스","전자(세금)계산서 목록·합계표","세무","사업장 로그인 → 전자(세금)계산서 조회 → 매출·매입과 기간 선택 → 목록·합계표 확인. 화면에서 제공되는 다운로드 또는 직접 기록 사용.",
            "https://www.hometax.go.kr/",ntsInvoice,listOf("거래일","구분","공급가액","세액","합계"),"tax-ledger"),
        BizProviderRecipe("nts-report","홈택스","세금 신고내역·접수증·납부서","세무","세금신고 → 해당 세목 신고내역 조회 또는 신고서 조회·삭제·부속서류 메뉴 → 접수번호·신고서·납부서 확인.",
            "https://www.hometax.go.kr/",ntsReport,listOf("세목","귀속기간","납부기한","고지금액","접수번호"),"tax-payment","B029"),
        BizProviderRecipe("nts-registration","홈택스","사업자등록 내용 확인·정정 준비","공통","사업장 권한으로 홈택스에 접속해 현재 사업자등록 내용 또는 발급받은 사업자등록증을 확인하십시오. 내용 변경이 필요할 때 국세청 공식 정정안내에서 적용 사유와 증빙을 대조하고 현재 홈택스 사업자등록 신청·정정 메뉴를 확인합니다. 손택스는 일부 변경 항목만 지원할 수 있으며 비즈는 정정신고를 전송하지 않습니다.",
            "https://www.hometax.go.kr/","https://www.nts.go.kr/taxpayer_advocate/na/ntt/selectNttInfo.do?nttSn=1302766",listOf("사업자등록번호","등록상호","등록업태","등록종목","등록업종코드","확인일"),"registration-identity","B022"),
        BizProviderRecipe("gov-business","정부24","사업자등록증명","공통",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000016&tp_seq=01","",listOf("사업자등록번호","상호","대표자","사업장 소재지","개업일"),"identity","B022"),
        BizProviderRecipe("gov-permit-procedure","정부24","인허가 민원 접수내역 및 보완·수령 예정일","행정","정부24 신청 건은 사용자 직접 로그인 → MyGOV → 나의 신청내역 → 서비스 신청내역 → 민원명·접수번호·처리상태 대조. 보완 또는 수령 방법은 실제 기관 통지에서 확인하고 필요한 날짜를 직접 기록하십시오.",BizAdministrativePortal.gov,BizAdministrativePortal.govGuide,listOf("민원명","처리기관","접수번호","처리상태","민원보완확인기한","증서수령예정일","확인일","비고"),"permit-procedure","B079"),
        BizProviderRecipe("mediation-case",BizAdministrativePortal.mediationProvider,"상가 임대차 조정 사건·일정","법무","직접 본인 인증 및 사건 권한 확인 → 분쟁조정의 조정신청 목록 → 나의 사건 조회 → 조정 통지·추가서류 요청의 날짜 대조. 사건 별칭과 일정만 기록하십시오. 조정 신청 및 수락은 직접 수행합니다.",BizAdministrativePortal.mediationHome,BizAdministrativePortal.mediationGuide,listOf("사건 별칭","관할기관","조정기일","추가서류제출예정일","확인일","비고"),"mediation-calendar","B073"),
        BizProviderRecipe("gov-national","정부24","국세 납세증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000011","",listOf("사업자 또는 납세자 표시","증명 발급일","증명 유효기간","증명에 표시된 예외"),documentTask="B012"),
        BizProviderRecipe("gov-local","정부24","지방세 납세증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13100000056&tp_seq=01","",listOf("납세자 표시","발급일","증명 유효기간","증명에 표시된 예외"),documentTask="B012"),
        BizProviderRecipe("gov-income","정부24","소득금액증명","세무",govMenu,
            "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000021&tp_seq=01","",listOf("귀속연도","소득 구분","증명된 소득금액","발급일"),documentTask="B008"),
        BizProviderRecipe("edi-health","건강보험 EDI","개인별 건강보험 고지·산출내역","노무","사업장 로그인 → 받은문서 → 4대보험료 → 보험료 고지(산출) 내역서 → 개인별 내역 → 파일변환. 구형 XLS 등은 XLSX 또는 CSV로 변환한 뒤 가져오기.",
            "https://edi.nhis.or.kr/","https://edi.nhis.or.kr/webedi/help/html/receive/re_04.html",listOf("고지년월","보수월액","고지보험료","요양고지보험료","정산보험료","가입자 총 납부할보험료"),"health-bill","B038"),
        BizProviderRecipe("edi-health-check","건강보험 EDI","검진 대상자 및 일반검진 준비일 확인","노무","사업장 직접 인증 → 받은문서 → 건강검진 대상자 목록의 연도·지점 및 대상 구분을 확인하십시오. 직원 ID는 별칭만 사용하고 필요한 일정만 직접 기록한 뒤 자료함에 가져옵니다. 주민번호, 전체 검진명단 및 상세 결과자료를 복사하거나 가져오지 마십시오.",
            BizSafetyPortal.edi,BizSafetyPortal.healthGuide,listOf("직원 ID","검진연도","일반검진대상 확인","일반검진예정일","특수검진예정일","확인일","비고"),"health-check-plan","B142"),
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
        BizProviderRecipe("google-ads-report","Google Ads","캠페인·광고그룹 실적","광고","권한이 있는 광고계정 로그인 → 캠페인 또는 광고그룹 → 기간·표의 열 선택 → 표의 다운로드 → CSV 또는 XLSX로 저장. 전환의 정의와 표시 통화를 대조하십시오.",
            "https://ads.google.com/","https://support.google.com/google-ads/answer/2404036?hl=ko",listOf("캠페인","기간","광고비","노출","클릭","전환"),"ads"),
        BizProviderRecipe("naver-ad-report","네이버 광고주센터","검색광고 다차원 보고서","광고","광고계정 선택 → 검색 광고 → 보고서 → 다차원 보고서 → 항목 및 통계기간 선택 → 조회 결과 다운로드. 제공기간과 필드 조합을 확인하십시오.",
            "https://ads.naver.com/","https://ads.naver.com/help/faq/1241",listOf("캠페인","기간","노출","클릭","비용","전환"),"ads"),
        BizProviderRecipe("meta-ad-report","Meta 광고 관리자","광고성과·인사이트 보고서","광고","권한이 있는 광고계정 선택 → 캠페인·광고세트·광고별 결과 → 기간 및 열 맞춤설정 → 제공되는 내보내기 기능으로 저장. 귀속 설정을 확인하십시오.",
            "https://adsmanager.facebook.com/","https://ko-kr.facebook.com/business/tools/ads-manager/help",listOf("캠페인","기간","광고비","노출","클릭","전환"),"ads"),
        BizProviderRecipe("daangn-ad-report","당근비즈니스","전문가모드 광고 성과 보고서","광고","전문가모드에서 광고계정 선택 → 광고관리의 캠페인 선택 후 보고서 생성 또는 보고서 작성 화면 → 캠페인·조회기간·성과 항목 설정 → 결과 대조 및 공식 제공 저장 기능 또는 수동 기록. 광고비와 전환의 조회 기간을 통일하십시오.",
            "https://business.daangn.com/ads/marketer","https://business.daangn.com/notice/detail/81",listOf("캠페인","기간","광고비","노출","클릭","전환"),"ads","B126"),
        BizProviderRecipe("kakao-ad-report","카카오모먼트","맞춤 보고서","광고","광고계정 로그인 → 보고서 → 맞춤형 보고서 → 분석기준과 실적 항목·기간 선택 → 결과 확인 및 제공되는 저장 기능 사용. 당일 데이터는 다음날 확인하십시오.",
            "https://moment.kakao.com/","https://kakaobusiness.gitbook.io/main/ad/moment/intro/efficiency/report",listOf("캠페인","기간","광고비","노출","클릭","전환"),"ads"),
        BizProviderRecipe("naver-place-stats","네이버 스마트플레이스","업체 정보와 플레이스 통계","광고","주인 권한 계정 로그인 → 해당 업체 선택 → 통계 탭에서 조회 기간 및 유입 채널·키워드 확인. 업체 정보와 통계 원문을 필요한 범위에서 직접 기록하십시오.",
            "https://new.smartplace.naver.com/","https://help.naver.com/service/30026/contents/20520?lang=ko",listOf("업체명","조회기간","페이지 유입수","유입 채널","유입 키워드"),documentTask="B113"),
        BizProviderRecipe("labor-claim","노동포털","노동민원 및 사업장 관련 처리자료","노무","공식 로그인 → 민원신청·조회 → 민원신청 또는 본인에게 권한이 있는 사건 조회. 서식과 제출자 정보를 확인하고 실제 민원 접수는 사용자에게 맡깁니다.",
            "https://labor.moel.go.kr/","https://labor.moel.go.kr/applyGuide/portal_follow.do",listOf("민원명","접수번호","처리기관","처리상태","확인된 보완기한"),documentTask="B046"),
        BizProviderRecipe("court-case","전자소송","사건현황·송달문서·기일","법무","권한이 있는 사용자 인증 → 나의전자소송 → 나의 사건현황·나의사건관리 또는 나의문서함 → 사건과 원문 확인. 법정기한은 실제 송달문서와 별도 대조하십시오.",
            "https://ecfs.scourt.go.kr/","https://ecfs.scourt.go.kr/psp/help/ecfs_scourt_manual_v1.1.pdf",listOf("사건번호","법원","문서명","확인된 송달일","기일"),documentTask="B064"),
        BizProviderRecipe("court-deposit","전자공탁","나의공탁사건 및 처리현황","법무","직접 인증 로그인 → 나의공탁 → 나의공탁사건 → 법원·기간·사건번호 검색 → 사건 상세 확인. 납입이나 지급은 이 앱에서 실행하지 않습니다.",
            "https://ekt.scourt.go.kr/","https://ekt.scourt.go.kr/pjg/downDoc/help.pdf",listOf("사건번호","법원","공탁종류","공탁액","제출일","처리상태"),documentTask="B069"),
        BizProviderRecipe("immigration-status","하이코리아","전자민원 신청현황 및 허가서","행정","직접 로그인 → 마이페이지 → 전자민원 신청현황 → 해당 신청 선택 → 처리 결과 및 제공되는 허가서·접수증 확인. 신청인 권한과 원문을 대조하십시오.",
            "https://www.hikorea.go.kr/","",listOf("신청번호","민원명","신청일","처리기관","처리상태","확인된 체류만료일"),documentTask="B087"),
        BizProviderRecipe("immigration-calendar","하이코리아","체류·방문·근무처 변경 확인 일정","행정","공식 사이트에서 본인 또는 적격 권한으로 신청내역, 허가서, 방문예약 확인서를 열어 확인된 날짜만 기록하십시오. 체류만료일은 원문의 날짜이며 신청마감일 계산이 아닙니다. 직원은 별칭만 사용하고 여권번호·등록번호는 가져오지 마십시오.",
            "https://www.hikorea.go.kr/","https://foreigner.gov.kr/contents/foreignerContents/?htmlNo=m010102",listOf("직원 별칭","확인된 체류만료일","체류연장준비일","방문예약확인일","근무처변경준비일","확인 근거","비고"),"immigration-calendar","B087"),
        BizProviderRecipe("safety-designated",BizSafetyPortal.provider,"측정·특수건강진단 지정 전문기관","안전·보건관리","공개 전문기관 현황에서 필요한 기관 종류·지역·업무범위를 확인한 후 제공된 엑셀·PDF 또는 필요한 기관 정보를 직접 기록하십시오. 실제 전문기관에 적용 범위를 확인하고 측정·검진 의뢰는 직접 수행합니다.",
            BizSafetyPortal.directory,BizSafetyPortal.directory,listOf("기관명","기관종류","업무가능범위","소재지","연락처","확인일","비고"),"safety-provider","B139"),
        BizProviderRecipe("kosha-msds-ref","안전보건공단 MSDS","물질안전보건자료 참고 검색","안전·보건관리","화학물질정보검색 → MSDS검색 또는 제품MSDS검색 → 물질명·CAS번호 또는 제품명 검색. 공단 자료는 참고용이며 법적 사업장 비치자료는 실제 제품 공급자에게 받은 최신 MSDS를 별도 첨부하십시오.",
            "https://msds.kosha.or.kr/MSDSInfo/kcic/msdssearchMsds.do","https://msds.kosha.or.kr/MSDSInfo/kcic/hub/msdssearch.do",listOf("제품명","공급자","CAS번호","개정일","공급자원문확인상태","공정","MSDS재확인예정일","비고"),"msds-supplier","B160"),
        BizProviderRecipe("comwel-insured","고용·산재보험 토탈서비스","사업장 취득자 명부","노무","사업장 인증 로그인 → 증명원 신청/발급 → 고용산재보험 사업장취득자명부 → 보험구분·관리번호·조회기간·발급용도 선택. 현재 메뉴 명칭은 공식 화면에서 대조하십시오.",
            "https://total.comwel.or.kr/","",listOf("보험구분","사업장관리번호","조회기간","자격취득일","발급일"),documentTask="B036"),
        BizProviderRecipe("kesco-inspection","전기안전여기로","전기설비 정기검사 대상 확인","안전·보건관리","공식 사이트에서 로그인 또는 제공되는 비회원 경로 → 정기검사 신청 → 고객번호로 대상 설비 확인. 정기검사 안내문과 희망 검사일을 대조하고 신청 직전까지 준비하십시오.",
            "https://safety.kesco.or.kr/","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14500000087&HighCtgCD=A03006",listOf("고객번호","설비 소재지","검사 안내서","확인된 검사기한","희망일"),documentTask="B128"),
        BizProviderRecipe("card-sales","가맹점 카드매출 조회","승인·매입·입금내역","세무","가맹점 회원 로그인 → 해당 가맹점 선택 → 승인내역·매입내역·입금내역 별로 기간 확인. 카드번호·고객정보가 포함된 상세자료는 최소화하고 매출과 입금액 차이를 대조하십시오.",
            "https://www.cardsales.or.kr/","",listOf("가맹점","거래기간","승인금액","매입금액","입금금액","입금일"),documentTask="B020"),
        BizProviderRecipe("bank-transactions","IBK 기업인터넷뱅킹","수신 거래내역","세무","기업 계정으로 직접 인증 → 조회 업무의 수신거래내역 → 계좌·조회구분·기간 선택 → 거래내역 확인 후 인쇄 또는 PDF 인쇄. 계좌 식별정보는 필요한 범위만 남기고 이체·출금은 실행하지 않습니다.",
            "https://kiup.ibk.co.kr/","https://kiup.ibk.co.kr/uib/jsp/guest/csc/ECSC105000_i.jsp",listOf("내부 계좌 별칭","거래일","입금액","출금액","거래 적요"),documentTask="B020"),
        BizProviderRecipe("land-use","토지이음","소재지 토지이용·인허가 규제 확인","행정","주소 검색 → 토지이용계획 열람 → 지역·지구, 행위제한 내용 및 규제안내서 확인. 건축물대장과 관할의 실제 업종 요건을 별도로 대조하고 공개 조회값을 직접 기록합니다.",
            "https://www.eum.go.kr/web/am/amMain.jsp","https://www.eum.go.kr/web/am/visit.jsp",listOf("소재지","용도지역·지구","행위제한 확인","확인일","비고"),"land-use","B077"),
        BizProviderRecipe("labor-dispute","노동위원회","나의 사건 및 회신·심문 일정","노무","온라인 사건 조회 → 사용자 직접 본인확인 → 해당 사건과 통지문 대조. 사업주 답변서의 제출경로·회신기한 및 심문일은 통지 원문에서 직접 확인합니다.",
            "https://nlrc.go.kr/nlrc/login/phoneLogin.do?page_kind=MY_EVENT_LOGIN&sear_gubn=","https://nlrc.go.kr/nlrc/gyeonggi/main.do",listOf("사건 별칭","관할기관","회신예정일","심문예정일","비고"),"labor-dispute-calendar","B047"),
        BizProviderRecipe("nts-dispute","홈택스","불복청구 통지·제출 준비 일정","세무","국세청 불복청구 안내에서 절차별 신청 경로 확인 → 홈택스 본인 또는 적격 권한 로그인 → 통지 원문 및 적용 절차 확인. 제출일·보완일은 사용자가 원문과 대조한 날짜만 기록합니다.",
            "https://d.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=8298&mi=11490","https://www.nts.go.kr/taxpayer_advocate/cm/cntnts/cntntsView.do?cntntsId=8349&mi=11813",listOf("사건 별칭","관할기관","불복제출예정일","보완예정일","비고"),"tax-dispute-calendar","B015"),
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
