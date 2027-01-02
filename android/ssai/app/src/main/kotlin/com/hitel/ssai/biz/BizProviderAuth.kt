package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

internal data class BizProviderGuide(val name:String,val url:String,val auth:String,val registration:String,val location:String,val publicLookup:Boolean=false)
internal object BizProviderAuth {
    val guides=listOf(
        BizProviderGuide("홈택스","https://hometax.go.kr/websquare/websquare.html?w2xPath=%2Fui%2Fcomm%2Fa%2Fb%2FUTXPPABA01.xml","공동·금융인증서 또는 회원 유형별 간편인증","로그인 화면의 인증서 등록. 개인용/사업자용 간편인증 구분.","나의 홈택스, 세금신고, 계산서·영수증·카드"),
        BizProviderGuide("정부24","https://www.gov.kr/","개인 간편인증 또는 회원 유형에 맞는 법인 인증서","MyGOV → 나의 인증관리 → 인증등록/관리","MyGOV → 나의 신청내역 → 서비스 신청내역"),
        BizProviderGuide("위택스","https://www.wetax.go.kr/","개인 간편인증 또는 회원 유형별 인증서","회원 로그인 → 인증서 등록/인증센터","나의위택스, 납부, 발급"),
        BizProviderGuide("고용24","https://www.work24.go.kr/cm/a/a/0120/openEntrMberJoinCrfcPagePre.do","기업용 공동·금융인증서","기업회원 가입 후 마이페이지 → 회원정보 → 회원 인증서 관리","기업 회원정보, 구인신청, 지원자 현황, 외국인 고용관리"),
        BizProviderGuide("건강보험 EDI","https://edi.nhis.or.kr/homeapp/wep/o/certificateReg.do","법인은 사업장 명의 공동인증서; 개인사업장은 대표자 개인 인증서도 가능","사업장 회원가입 → 공동인증서 등록","받은문서 → 개인별 보험료 고지·산출내역"),
        BizProviderGuide("4대사회보험","https://www.4insure.or.kr/","사업장 회원 인증","사업장 회원 로그인 화면의 인증 안내","증명서 발급 → 사업장 가입자 명부"),
        BizProviderGuide("사회보험통합징수포털","https://si4n.nhis.or.kr/jpba/JpBaa00101.do","사업장 회원 및 인증서","사업장관리번호별 회원가입 및 로그인","보험료 조회·납부·제증명 발급"),
        BizProviderGuide("고용·산재보험 토탈서비스","https://total.comwel.or.kr/","사업장 계정의 지원 인증수단","공식 로그인 화면에서 사업장 유형 및 인증 등록 확인","사업장 조회·신고내역·보수총액"),
        BizProviderGuide("노동포털","https://labor.moel.go.kr/login/security.do","개인·기업 유형별 인증","회원 유형 선택 후 공식 로그인·회원가입","민원신청·조회"),
        BizProviderGuide("인터넷등기소","https://www.iros.go.kr/","업무별 지원 인증수단","공식 사이트 등록 및 인증 안내 확인","법인등기 열람·발급 및 신청"),
        BizProviderGuide("전자소송","https://ecfs.scourt.go.kr/","등록된 인증서","나의전자소송 → 나의정보관리 → 인증서등록 및 갱신","나의사건관리·나의문서함"),
        BizProviderGuide("하이코리아","https://www.hikorea.go.kr/","민원별 지원되는 사용자 인증","공식 사이트에서 회원 유형 확인","전자민원·방문예약"),
        BizProviderGuide("기업부설연구소","https://www.rnd.or.kr/","기업용 공동인증서 또는 인정번호 로그인","신고관리시스템 인증 안내","신고내역 확인 및 출력"),
        BizProviderGuide("벤처확인시스템","https://www.smes.go.kr/venturein/auth/login","기업 회원 로그인","공식 회원 등록 및 계정 인증","확인서·신청내역"),
        BizProviderGuide("네이버 스마트플레이스","https://new.smartplace.naver.com/","주인·관리 권한 계정","네이버 계정으로 로그인 및 업체 권한 확인","내 업체 → 업체정보, 통계"),
        BizProviderGuide("네이버 광고주센터","https://ads.naver.com/","광고주 계정 및 권한","공식 광고계정 관리에서 권한 확인","광고 관리·보고서"),
        BizProviderGuide("산업안전포털","https://portal.kosha.or.kr/kras/implement/","사업장 소속 권한 및 사이트 로그인","사업장 소속 권한신청","위험성평가 실시 및 결과관리"),
        BizProviderGuide("가맹점 카드매출 조회","https://www.cardsales.or.kr/","가맹점 회원 로그인","공식 가맹점 회원 등록 및 가맹점 확인","매출장부 → 매출/입금 조회"),
        BizProviderGuide("IBK 기업인터넷뱅킹","https://kiup.ibk.co.kr/","해당 기업 인터넷뱅킹 인증","은행 공식 인증센터 및 기업 계좌 권한 등록","계좌조회 → 거래내역조회"),
        BizProviderGuide("전자공탁","https://ekt.scourt.go.kr/","당사자 해당 사용자 인증","공식 사이트 사용자 등록 안내","나의공탁·공탁신청서 작성"),
        BizProviderGuide("식품안전나라","https://www.foodsafetykorea.go.kr/portal/specialinfo/searchInfoCompany.do?menu_grp=MENU_NEW04","공개 업체검색","업소명·인허가번호 등으로 검색","업체정보검색 → 영업상태·인허가기관",true),
        BizProviderGuide("전기안전여기로","https://safety.kesco.or.kr/","사이트 회원 로그인 및 고객정보","공식 로그인 및 고객안내번호 확인","고객설비찾기·정기검사"),
        BizProviderGuide("안전보건공단 MSDS","https://msds.kosha.or.kr/MSDSInfo/kcic/msdssearchMsds.do","공개 참고정보 조회","실제 제품 MSDS는 공급자에게 요청","화학물질정보검색 → MSDS검색",true),
        BizProviderGuide("Google Ads","https://ads.google.com/","Google 광고계정 및 추가인증","공식 계정 로그인 및 광고계정 권한 확인","캠페인·실적 보고서"),
        BizProviderGuide("Meta 광고 관리자","https://adsmanager.facebook.com/","Meta 계정 및 사업자 권한","공식 광고관리자 로그인","캠페인·광고세트·광고성과"),
        BizProviderGuide("소상공인24","https://www.sbiz24.kr/?menu_id=220400","공식 계정 및 서비스별 사용자 인증","회원가입·회원정보관리에서 기관/업체정보 등록 및 해당 서비스 인증 확인","지원사업 조회 및 신청 → 신청사업 진행현황"),
        BizProviderGuide("K-Startup","https://www.k-startup.go.kr/web","창업지원포털 로그인·통합회원 로그인","공식 회원가입·통합회원 로그인 후 사업신청관리의 개인·기업 권한 확인","사업공고 → 모집중 / 사업신청관리"),
        BizProviderGuide("노동위원회","https://nlrc.go.kr/nlrc/login/phoneLogin.do?page_kind=MY_EVENT_LOGIN&sear_gubn=","개인 본인확인(휴대폰 인증) 및 실제 사건 권한 확인","온라인 사건신청·조회에서 제공되는 인증과 사건 당사자 권한 확인","나의 사건 조회 → 사건 및 통지문 → 관할·기일·회신 안내 확인"),
        BizProviderGuide(BizAdministrativePortal.mediationProvider,BizAdministrativePortal.mediationApply,"비회원 본인 인증 및 당사자 권한 확인","자가진단 후 공식 본인 인증·동의 단계 확인","분쟁조정 → 조정신청 또는 조정신청 목록·추가서류 제출"),
        BizProviderGuide(BizSafetyPortal.provider,BizSafetyPortal.directory,"공개 지정기관 정보 조회","사업자 인증 등록 없이 공개 목록 검색","노동행정정보 → 고용부 지정 전문기관 현황",true),
        BizProviderGuide("토지이음","https://www.eum.go.kr/web/am/amMain.jsp","공개 소재지 검색 (사업자 인증 아님)","공개 토지이용계획 열람은 사업자 인증 등록 없이 조회","주소 검색 → 토지이용계획 → 행위제한·규제안내서",true),
        BizProviderGuide("당근비즈니스","https://business.daangn.com/ads/marketer","당근 광고계정 및 관리 권한","전문가모드 시작 후 광고계정 선택·등록 및 권한 확인","전문가모드 캠페인·광고그룹 및 성과 확인"),
        BizProviderGuide("카카오모먼트","https://moment.kakao.com/","카카오 계정·광고계정 권한","공식 가입/로그인 및 광고계정 확인","광고관리·보고서")
    )
}
@Composable internal fun BizProviderPanel(){
    val uri=LocalUriHandler.current
    var target by remember{mutableStateOf<BizProviderGuide?>(null)}
    var notice by remember{mutableStateOf("")}
    Section("공식 기관 로그인·인증서 안내")
    Hint("인증은 모두 공식 사이트나 인증 앱에서 직접 진행합니다. 간편인증 승인 후 공식 페이지로 돌아와 인증완료를 선택하십시오. SSAI는 비밀번호·인증서·인증세션을 저장하지 않으며 로그인 성공 여부를 자동 확인하지 못합니다.")
    BizProviderAuth.guides.forEach{g->
        CardBlock{Label(g.name,15f,700);Hint(g.auth);Hint("등록: "+g.registration);Hint("조회: "+g.location);Secondary("공식 사이트 열기"){target=g}}
    }
    target?.let{g->Confirm("공식 사이트 이동","공식 외부 사이트에서 필요한 조회 또는 본인 인증을 직접 진행하십시오. 필요한 자료는 공식 제공 기능을 이용하거나 직접 기록한 뒤 자료함에 가져오십시오.",{target=null}){
        target=null;runCatching{uri.openUri(g.url)}.onSuccess{notice="공식 사이트 열기를 요청했습니다. 인증 성공 여부는 사이트에서 확인하십시오."}.onFailure{notice="공식 사이트를 열 수 없습니다."}
    }}
    if(notice.isNotBlank())Hint(notice)
}
