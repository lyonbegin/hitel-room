package com.hitel.ssai

/** A starting point for one whole profession. The owner never has to choose individual tasks. */
internal data class Occupation(
    val sector:String, val title:String, val work:String, val ask:String,
    val question:String, val kind:String="기타", val caution:String=""
)

internal object Occupations {
    val fields=listOf("종합","민사","형사","이혼·가사","상속","부동산","기업법무","개인회생·파산")
    val all=buildList<Occupation> {
        fun group(sector:String, titles:String, work:String, ask:String, question:String, kind:String="기타", caution:String=""){
            titles.split("|").forEach { add(Occupation(sector,it,work,ask,question,kind,caution)) }
        }
        group("개인","개인 비서|프리랜서 비서","용건 파악, 연락 전달, 일정 안내와 약속 조율","용건, 희망 시간, 회신 방법","어떤 연락을 가장 먼저 알려 드릴까요?","개인","개인 일정과 위치는 동의 없이 공개하지 마세요.")
        group("교육·학원","학원 강사|학원 원장|개인 과외 선생님|학원 상담실장","수업과 교재 설명, 학부모 상담, 수강료 안내, 체험 예약과 보강 접수","학년, 과목, 궁금한 점, 희망 시간","어떤 과목을 가르치시나요?","교육","성적과 출결 등 학생 개인 정보는 안내하지 마세요.")
        group("수리·설치","수리센터 직원|가전 수리기사|컴퓨터 수리기사|설치 기사","증상 확인, 비용 안내, 출장과 입고 예약, 진행 문의","제품과 모델, 증상, 방문 방식, 희망 시간","주로 어떤 제품을 수리하거나 설치하시나요?","기술","점검 전 원인과 최종 비용을 단정하지 마세요.")
        group("병원·의료","병원 코디네이터|병원 접수 직원|치과 코디네이터","진료과와 의료진 소개, 비용 안내, 진료 예약 및 변경 접수","진료과, 초진 여부, 희망 시간","주로 어떤 진료과를 안내해 드릴까요?",caution="진단, 처방과 치료 판단은 의료진에게 넘기세요.")
        group("법률·법무","법률사무소 직원|법률사무장|변호사 비서|법무사사무소 직원|특허사무소 직원|노무사사무소 직원","상담 분야 파악, 준비 서류와 절차 안내, 상담 예약과 연락 전달","상담 분야, 긴급한 기한, 상담 희망 시간","주로 어떤 사건을 맡으시나요?",caution="법률 판단과 결과 예측은 전문가에게 넘기고 사건 정보는 공개하지 마세요.")
        group("음식·외식","음식점 직원|카페 매니저|제과점 직원","메뉴와 가격 안내, 주문 접수, 좌석 예약과 단체 문의","방문 또는 포장, 날짜, 시간, 인원, 요청 사항","대표 메뉴가 무엇인가요?","매장")
        group("미용·뷰티","미용사|네일 아티스트|피부관리사","시술 소개, 가격과 소요 시간 안내, 예약 및 변경 접수","시술 종류, 담당자, 희망 시간","주로 어떤 시술을 하시나요?","매장")
        group("부동산","부동산 중개사무소 직원|임대관리 직원","매물 조건 파악, 등록 매물 설명, 방문 예약과 관리 문의","지역, 거래 유형, 예산, 입주 시기","주로 어느 지역을 담당하시나요?","부동산")
        group("자동차","정비소 직원|자동차 판매 직원","차량과 요청 사항 확인, 비용 안내, 방문 예약과 후속 문의","차종, 요청 사항, 방문 희망일","주로 어떤 차종을 다루시나요?","기술")
        group("쇼핑·판매","온라인 쇼핑몰 직원|매장 직원|플로리스트","상품 설명, 주문과 배송 문의, 교환 및 반품 접수","상품, 옵션, 희망 수령일","어떤 상품을 판매하시나요?","매장")
        group("운동·레슨","트레이너|필라테스 강사|음악 강사","레슨 소개, 비용 안내, 체험 예약, 일정 변경","관심 수업, 경험, 희망 시간","어떤 레슨을 진행하시나요?","교육")
        group("숙박·여행","숙소 매니저|여행사 직원","시설과 상품 안내, 일정과 요금 문의, 예약 접수","날짜, 인원, 요청 사항","어떤 숙소나 여행 상품을 안내할까요?")
        group("건설·인테리어","인테리어 실장|시공사 직원","공사 범위 확인, 견적 문의와 현장 방문 예약","지역, 공간, 면적, 희망 일정","어떤 공사를 맡으시나요?")
        group("세무·회계","세무사무소 직원|회계사 비서","기장과 신고 문의, 준비 자료 안내와 상담 예약","업종, 신청 업무, 희망 일정","어떤 고객층을 주로 담당하시나요?",caution="개별 세무 판단은 담당 전문가에게 넘기세요.")
        group("제조·유통","제조사 영업 직원|물류센터 직원","제품 설명, 견적과 발주 문의, 납품 일정 조율","품목, 규격, 수량, 납기","어떤 품목을 취급하시나요?")
        group("IT·디자인","개발자|디자이너","서비스 소개, 요구 사항 확인, 견적과 미팅 접수","프로젝트, 예산, 기한","어떤 프로젝트를 주로 맡으시나요?","기술")
    }
    fun custom(text:String):Occupation {
        val value=text.trim().take(160)
        require(value.isNotBlank())
        return all.firstOrNull{it.title==value} ?: Occupation("직접 입력",value,
            "직업 전반의 문의 응대, 설명, 요청 접수와 일정 조율","용건, 필요한 조건, 회신 방법","주로 어떤 고객이나 의뢰인을 만나시나요?")
    }
    fun template(t:CrewTemplate,sector:String):Occupation {
        val base=when {
            "수학" in t.name -> all.first{it.title=="개인 과외 선생님"}.copy(question="어느 학년 학생에게 수학을 가르치시나요?")
            "법률" in t.name -> all.first{it.title=="법률사무소 직원"}
            "병원" in t.name||"치과" in t.name -> all.first{it.title=="병원 코디네이터"}
            "수리" in t.name -> all.first{it.title=="수리센터 직원"}
            else -> all.firstOrNull{it.sector==sector} ?: custom(t.name)
        }
        return base.copy(title=t.name,sector=sector,kind=t.kind,work=t.work+" · "+base.work)
    }
}
