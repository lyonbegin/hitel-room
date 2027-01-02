package com.hitel.ssai.biz

/** Role and booking categories are not independent trade-license classifications. */
internal object BizNonBusinessRoleMapping {
    const val labor="https://www.law.go.kr/lsLinkProc.do?jono=002700&lsNm=%EA%B7%BC%EB%A1%9C%EA%B8%B0%EC%A4%80%EB%B2%95&mode=10"
    private const val food="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lspttninfSeq=115927"
    private const val safety="https://www.law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1028648389"
    private const val privacy="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1034265371"
    private const val cargo="https://www.law.go.kr/LSW/lsLawLinkInfo.do?chrClsCd=010202&lsId=001748&lsJoLnkSeq=900783821&print=print"
    private const val booking="https://new.smartplace.naver.com/introduction/solution-market/booking"
    private fun d(question:String,evidence:String)=BizScopeDetail(question,evidence)
    private val workers=mapOf(
        "SMG-0694" to d("음식점에서 서빙·조리 근로를 하는지 실제 음식점 운영자인지 구별. 식품 직접 취급 종사자의 건강진단과 예외 확인.",food),
        "SMG-0695" to d("레스토랑 근로계약과 음식점 사업주 역할을 구별. 직접 조리·저장·판매에 종사하면 건강진단 적용 확인.",food),
        "SMG-0696" to d("패스트푸드·치킨·피자 매장 조리·판매 종사자인지 직접 영업자인지 확인. 식품 건강진단과 안전보건교육 검토.",food),
        "SMG-0697" to d("커피·디저트 조리·제공 종사 역할인지 실제 카페 운영인지 확인. 직접 식품취급자의 건강진단 조건 확인.",food),
        "SMG-0698" to d("제빵·떡 제조·판매 종사자인지 제과점·식품제조업 실제 운영자인지 확인. 식품 건강진단 적용 확인.",food),
        "SMG-0699" to d("결혼·연회·장례 행사 보조 근로인지 행사시설 운영·직업소개·인력공급업인지 구별. 식품 취급 여부 별도.",safety),
        "SMG-0700" to d("급식·푸드코트 조리·배식 보조인지 집단급식소·음식점 운영인지 확인. 직접 취급 건강진단과 예외 검토.",food),
        "SMG-0701" to d("기타 서빙·주방 근무의 실제 업무와 직접 식품 취급 여부 확인. 주방 운영자·급식 위탁업자와 구별.",food),
        "SMG-0702" to d("편의점 판매 근로자와 점포 운영자 구별. 포장식품만 취급하는지 직접 조리·판매하는지 확인.",food),
        "SMG-0703" to d("백화점·면세점·아울렛 판매 종사자와 점포·면세사업 운영자 구별. 실제 채용주체·근로조건 확인.",labor),
        "SMG-0704" to d("의류·잡화 판매 근로자와 제조·유통·매장사업자를 구별. 근로계약 명시사항 확인.",labor),
        "SMG-0705" to d("뷰티·헬스스토어 판매 보조인지 직접 미용 시술·약품 판매 등 자격 제한 업무를 수행하는지 확인.",labor),
        "SMG-0706" to d("노래방·멀티방·만화카페 종사자와 실제 게임·노래연습장 등 사업자 구별. 근무 및 시설 안전교육 확인.",safety),
        "SMG-0707" to d("스터디룸·독서실·고시원 관리 근로인지 시설 설립·운영자인지 구별. 시설별 의무는 운영자 확인.",labor),
        "SMG-0708" to d("가구·침구 매장 판매 근로자인지 제품 제조·판매 사업자인지 구별. 작업 시 운반·조립 안전교육 검토.",safety),
        "SMG-0709" to d("기타 매장관리·판매의 실제 업종과 고용 형태 확인. 본인 명의 계약·판매 여부 재분류.",labor),
        "SMG-0710" to d("안내데스크·매표 보조 근로와 공연장·체험시설 운영자 및 판매 계약 주체를 구별.",labor),
        "SMG-0711" to d("피팅·부분 모델 출연 근로인지 독립 출연 계약인지 확인. 초상·촬영물 이용 범위 및 인력소개업 구별.",privacy),
        "SMG-0712" to d("이벤트 현장 스태프 근로와 행사대행·인력공급 운영을 구별. 설치·전기·무대 위험작업 교육 확인.",safety),
        "SMG-0713" to d("기타 행사·서비스 근로의 역할·고용주체·작업 위험성을 확인. 행사시설 사업자와 구별.",safety),
        "SMG-0714" to d("영화·공연·전시장 현장 근로인지 매체 제작·배급, 공연장·미술전시시설 운영인지 확인.",safety),
        "SMG-0715" to d("기타 문화·여가·생활 분야 실제 근무처·역할 확인. 직접 체험시설·여가사업 운영과 구별.",labor),
        "SMG-0716" to d("방송사·프로덕션의 근무 역할인지 직접 방송·영상 제작·배급 사업의 운영자인지 구별.",labor),
        "SMG-0717" to d("보조출연·방청의 근로 또는 출연 계약인지 사람을 모집·공급하는 사업인지 확인. 촬영물 사용 범위 별도.",privacy),
        "SMG-0718" to d("기타 방송·미디어의 근무 및 계약형태와 실제 콘텐츠 발행·배급 사업 여부 확인.",labor),
        "SMG-0719" to d("사무보조·문서 작성의 근로자와 행정사·법률업무를 본인 명의로 수임하는 사업자 구별.",labor),
        "SMG-0720" to d("자료조사·리서치 종사자의 데이터 수집·위탁 범위와 실제 정보 판매·조사사업 운영을 구별.",privacy),
        "SMG-0721" to d("학교·도서관·교육기관 보조 근로인지 학원·교육기관 실제 설립·운영인지 확인. 자격 직무는 개별 검토.",labor),
        "SMG-0722" to d("기타 사무직의 실제 고용주·업무·근로계약 확인. 독립 전문서비스 수임 여부 구별.",labor),
        "SMG-0723" to d("포장·조립 근로와 제품 제조사업자 구별. 실제 사용하는 기계·위험작업에 대한 안전보건교육 확인.",safety),
        "SMG-0724" to d("기사의 차량·운송 유형과 운전자 자격 확인. 화물 운수사업 운전업무의 자격은 사업주 운송 허가와 별개이며 여객 등은 별도.",cargo),
        "SMG-0725" to d("운전·배달·유통 실제 계약과 차량 유형 확인. 화물 운전자 자격과 유상 운송사업 허가는 별도; 이륜차 등은 따로 확인.",cargo),
        "SMG-0726" to d("기타 알바의 구체적 근무 역할·고용주체·근로계약 또는 독립사업 형태를 확인 후 재분류.",labor)
    )
    private val reservations=mapOf(
        "NVR-0227" to d("숙박 일정을 예약하는 형식. 실제 펜션·민박·캠핑장 업종을 선택한 후 숙박·관광 등 규제 별도 확인.",booking),
        "NVR-0228" to d("날짜 선택 예약 형식. 실제 공연·전시·체험 운영 사업인지 확인하고 시설·미술서비스 등 업종을 별도 선택.",booking),
        "NVR-0229" to d("일반 예약 형식. 실제 공방·학원·상담 서비스 등을 선택해 사업별 자격·시설 의무를 확인.",booking),
        "NVR-0230" to d("식당 좌석·방문 예약 형식. 실제 식당·카페 등 식품영업의 허가·등록·신고 유형을 별도 선택.",booking),
        "NVR-0231" to d("뷰티 예약 형식. 실제 헤어·피부·네일 등의 영업과 면허·시설 신고 여부를 따로 확인.",booking),
        "NVR-0232" to d("병의원 방문 예약 형식. 실제 병원·의원·한의원 등 의료기관의 개설·자격 조건을 별도 선택.",booking),
        "NVR-0233" to d("회차 선택 예약 형식. 실제 공연장·테마파크·놀이시설 등의 영업 종류를 별도 선택.",booking),
        "NVR-0234" to d("시작·종료 시간 선택 예약 형식. 실제 대여 물품·차량·시설 범위에 따른 규제 영업을 별도 선택.",booking)
    )
    fun worker(id:String)=workers[id]
    fun reservation(id:String)=reservations[id]
    fun workerIds()=workers.keys
    fun reservationIds()=reservations.keys
}
