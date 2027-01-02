package com.hitel.ssai.biz

/** Per-source-ID activity boundary questions. These are not exemptions or application routes. */
internal data class BizScopeDetail(val question:String,val evidence:String)
internal object BizScopeDetailMapping {
    private const val telecom="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1033207259"
    private const val privacy="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1034265371"
    private const val ai="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1031810715"
    private const val genPrivacy="https://pipc.go.kr/np/cop/bbs/selectBoardArticle.do?bbsId=BS217&mCode=G010030040&nttId=11439"
    private const val copyright="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1035513297"
    private const val product="https://www.kats.go.kr/content.do?cmsid=50"
    private const val commerce="https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"
    private fun d(question:String,evidence:String)=BizScopeDetail(question,evidence)
    private val rows=mapOf(
        "KMG-0158" to d("워드프레스 사이트 구축·납품인지 직접 회원제 호스팅 서비스를 운영하는지 확인. 후자는 부가통신역무 및 신고 예외 검토.",telecom),
        "KMG-0159" to d("카페24 쇼핑몰 디자인·설정 대행인지 자신이 판매자 명의로 주문·결제를 받는지 확인. 후자는 통신판매 신고·면제 검토.",commerce),
        "KMG-0160" to d("아임웹 사이트 제작인지 자신의 상품 판매·예약 서비스를 운영하는지 확인. 결제·계약 주체를 구별.",commerce),
        "KMG-0161" to d("노션 페이지·템플릿 구성 용역인지 직접 온라인 템플릿 판매·회원 서비스 운영인지 확인.",commerce),
        "KMG-0162" to d("쇼피파이 해외 쇼핑몰 구축인지 실제 상품 수출입·소비자 판매를 수행하는지 확인. 품목별 규제와 판매자 소재지 별도 검토.",commerce),
        "KMG-0163" to d("윅스 사이트 디자인 납품인지 직접 유료 웹서비스·회원 플랫폼 운영인지 확인.",telecom),
        "KMG-0164" to d("홈페이지 제작 결과물의 고객 인도인지 자기 명의 인터넷 서비스를 지속 제공하는지 확인.",telecom),
        "KMG-0166" to d("광고 랜딩페이지 제작인지 방문자의 연락처·계약·결제를 자기 사업으로 수집하는지 확인.",privacy),
        "KMG-0167" to d("홈페이지 오류수정·업데이트 계약인지 고객 데이터를 상시 처리하거나 자체 서비스를 운영하는지 확인.",privacy),
        "KMG-0169" to d("HTML·CSS 화면 구현 납품인지 직접 콘텐츠·회원 서비스를 제공하는 운영자 역할인지 확인.",telecom),
        "KMG-0182" to d("앱 포장·배포 기술 납품인지 스토어에서 직접 사업자 명의로 유료 서비스를 제공하는지 확인.",telecom),
        "KMG-0183" to d("앱 버그수정과 이용자 계정·개인정보 수탁 유지보수의 범위를 확인. 직접 앱 운영은 별도 검토.",privacy),
        "KMG-0204" to d("UI·UX 설계 문서인지 실제 사용자 인터뷰·행동정보를 수집하는지 확인. 개인정보 처리 범위와 운영 주체 구별.",privacy),
        "KMG-0205" to d("프론트엔드 개발 납품인지 사용자와 계약하는 온라인 서비스 제공자인지 확인.",telecom),
        "KMG-0206" to d("서버 코드 납품인지 외부 이용자에게 직접 데이터 처리·통신 서비스를 운영하는지 확인.",telecom),
        "KMG-0207" to d("전체 시스템의 개발 수탁인지 자체 서비스의 약관·결제·회원 운영까지 영위하는지 확인.",telecom),
        "KMG-0209" to d("고객사 배포·서버관리 대행인지 자체 호스팅·클라우드 서비스를 유상 제공하는지 확인. 정보통신공사 별도.",telecom),
        "KMG-0210" to d("MVP 시제품 제작인지 실고객을 대상으로 유료 플랫폼 운영 단계로 전환했는지 확인.",telecom),
        "SMG-0791" to d("iOS 앱 개발 대행과 앱스토어의 실제 서비스 제공자·판매자 명의를 구별.",telecom),
        "SMG-0797" to d("안드로이드 앱 개발 납품인지 직접 앱의 결제·위치·회원 기능을 운영하는지 확인.",telecom),
        "SMG-0798" to d("앱·웹 기획서 제작인지 직접 플랫폼 운영과 가입자 데이터 수집까지 수행하는지 확인.",telecom),
        "SMG-0799" to d("워드프레스 테마·플러그인 구축 용역인지 호스팅·회원제 서비스 자체 운영인지 확인.",telecom),
        "SMG-0800" to d("웹 개발 계약의 납품 범위와 자체 웹서비스 제공·판매 운영의 계약 주체를 확인.",telecom),
        "SMG-0801" to d("웹·앱 유지보수의 시스템 접근권한·개인정보 위탁 범위와 직접 운영 여부를 확인.",privacy),
        "KMG-0173" to d("수익 자동화 도구 납품인지 실제 유료 투자자문·중개·온라인 판매를 직접 운영하는지 확인. 수익 명칭만으로 금융업 확정 금지.",commerce),
        "KMG-0174" to d("사내 업무 자동화 납품인지 직원·고객 개인정보를 직접 처리해 외부 서비스로 제공하는지 확인.",privacy),
        "KMG-0176" to d("일반 프로그램 제작인지 자기 명의 소프트웨어 유료 제공·서비스 운영인지 확인.",telecom),
        "KMG-0177" to d("프로그램 수리·패치 계약과 지속적 개인정보 처리 위탁 여부를 구별.",privacy),
        "KMG-0179" to d("스프레드시트 작성·함수 개발인지 급여·고객정보 등 실제 개인정보 처리 수탁인지 확인.",privacy),
        "KMG-0200" to d("테스트용 합성자료 사용인지 실제 사용자 계정·운영 DB를 제공받는지 확인.",privacy),
        "KMG-0211" to d("PC 소프트웨어 지원인지 건물 내 전기·통신설비의 등록대상 시공 또는 기기 제조인지 확인.",product),
        "KMG-0212" to d("회로·펌웨어 설계 시제품인지 판매할 전기·전자기기를 실제 제조·수입하는지 확인. 제품별 안전 및 전파 규제 별도.",product),
        "KMG-0213" to d("파일 형식 변환인지 타인의 저작물 복제·배포까지 수행하는지 확인.",copyright),
        "KMG-0214" to d("기타 프로그래밍의 실제 납품물·서비스 운영자·규제 분야 결합 여부를 먼저 특정. 분류명만으로 면제 판단 금지.",telecom),
        "SMG-0790" to d("ERP 개발 수탁인지 고객사 인사·급여·거래 데이터의 상시 처리 서비스를 제공하는지 확인.",privacy),
        "SMG-0792" to d("QA 테스트 서비스의 운영 데이터 접근, 개인정보 위탁 및 자체 서비스 운영 여부 확인.",privacy),
        "SMG-0794" to d("매크로·VBA 작성 용역인지 실제 개인정보 일괄 수집·전송·처리를 수행하는지 확인.",privacy),
        "SMG-0796" to d("소프트웨어 납품과 자체 유료 SaaS 운영·부가통신 서비스 제공을 구별.",telecom),
        "KMG-0171" to d("애널리틱스 집계 자문인지 식별 가능한 행동·광고 정보를 직접 수집하거나 제공하는지 확인.",privacy),
        "KMG-0175" to d("크롤링 대상이 공개 비개인정보인지 식별 가능한 정보인지, 수집·처리의 법적 근거와 데이터 이용권 확인.",privacy),
        "KMG-0195" to d("구축 대상 데이터의 개인 식별 가능성, 구매·제공 경로, 판매자 및 이용 목적을 확인.",privacy),
        "KMG-0196" to d("라벨링 작업의 이미지·음성·텍스트에 개인 식별정보가 있는지 및 위탁 처리 범위 확인.",privacy),
        "KMG-0197" to d("집계·가명처리·원본 데이터의 구분과 분석 보고서 공개 시 재식별 가능성 확인.",privacy),
        "KMG-0198" to d("DB 스키마 설계인지 실제 인물정보 호스팅·처리·외부 제공 사업인지 확인.",privacy),
        "KMG-0199" to d("보안 진단 자문인지 정보시스템·로그에 접근하는 관리 용역인지 확인. 법정 지정·평가 업무는 별도 조사.",privacy),
        "KMG-0208" to d("ML·DL 연구 개발인지 식별정보로 학습·분석 서비스를 직접 운영하는지 확인.",genPrivacy),
        "SMG-0795" to d("보안 관제의 로그 수탁 처리 범위와 실제 전문 보안업무 지정·인증 대상 여부를 구별.",privacy),
        "KMG-0186" to d("AI 자동화 코드 납품인지 자동화 기능을 직접 제공하는 AI사업자인지 확인. 처리정보와 고영향 용도 별도.",ai),
        "KMG-0187" to d("프롬프트 설계 자문인지 생성형 AI 기능을 직접 이용자에게 제공하는지 확인. 모델 제공자·서비스 운영자 구별.",ai),
        "KMG-0188" to d("모델 학습·최적화 수탁인지 AI 시스템을 직접 제공하는지, 실제 고영향 분야 사용인지 확인.",ai),
        "KMG-0189" to d("이미지·음성 인식 모듈 개발인지 생체·식별정보를 직접 수집·처리하는지 확인. 의료 등 사용 분야 별도.",genPrivacy),
        "KMG-0190" to d("외부 AI API 연동 개발인지 자신의 명의로 생성형·고영향 AI 서비스를 제공하는지 확인.",ai),
        "KMG-0192" to d("AI 분석 모델 납품과 인물정보를 활용한 실제 의사결정 서비스 제공을 구별.",genPrivacy),
        "KMG-0193" to d("AI 도입 자문에 한정되는지 실제 시스템 운영·의료·금융 등 규제업무를 수행하는지 확인.",ai),
        "KMG-0194" to d("NLP 모델 개발인지 개인 대화·문서가 학습 데이터로 처리되는지 확인. 서비스 제공 주체 구별.",genPrivacy),
        "KMG-0346" to d("AI 디자인 결과물 제작인지 생성형 AI 기능을 직접 제공하는 서비스인지 확인. 원본 이미지 이용권 별도.",ai),
        "KMG-0359" to d("AI 프롬프트 납품인지 프롬프트 상품 직접 판매·생성형 기능 운영인지 확인.",ai),
        "KMG-0403" to d("AI 마케팅 소재 제작인지 이용자 데이터 기반 타기팅·자동 의사결정을 직접 수행하는지 확인.",genPrivacy),
        "KMG-0434" to d("AI 이미지 제작 의뢰인지 생성형 AI 서비스 자체 운영인지 확인. 이미지 원본·인물 권리 구별.",ai),
        "KMG-0460" to d("AI 번역문 검수·편집인지 고객 문서의 개인정보를 생성형 AI에 입력하는 수탁 처리인지 확인. 법정 행정번역 별도.",genPrivacy),
        "KMG-0465" to d("AI 통역 용역인지 음성·대화를 수집하는 통역 서비스 자체 운영인지 확인. 식별정보 처리 및 법정 업무 구별.",genPrivacy)
    )
    fun detail(id:String)=rows[id]
    fun ids()=rows.keys
}
