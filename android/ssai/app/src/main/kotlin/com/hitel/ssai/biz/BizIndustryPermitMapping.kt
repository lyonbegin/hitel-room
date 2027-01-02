package com.hitel.ssai.biz

/** Explicit source-entry mappings, not keyword matches or legal decisions. Each linked route
 * is a candidate conditioned on the business actually conducting the regulated activity. */
internal data class BizPermitCandidate(val ruleId:String,val condition:String,val source:String)
internal data class BizPermitIndustryReview(val entry:BizIndustryEntry,val candidates:List<BizPermitCandidate>){
    val status get()=when{
        !entry.selectable -> "영업 분류 아님"
        candidates.isEmpty() -> "개별 인허가 조사 필요"
        else -> "공식 민원 후보 연결 · 적용 조건 확인"
    }
}
internal object BizIndustryPermitMapping{
    private const val foodSource="https://www.easylaw.go.kr/CSP/csp1/lifeLawDetail/getLifeLawDetail.do?csmfldSeq=839&itrfldNo=5&itritmNo=1&itrrlNo=1"
    private const val foodTypes="https://jongno.go.kr/Health.do?menuId=401331&menuNo=401331"
    private const val hygieneSource="https://www.hsg.go.kr/health/contents.do?key=1581"
    private const val sportsSource="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000094"
    private const val academySource="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13404000081"
    private const val farmSource="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13800000313"
    private const val clinicSource="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000065"
    private const val hospitalSource="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000063"
    private fun c(id:String,condition:String,source:String)=BizPermitCandidate(id,condition,source)
    private fun food(condition:String)=c("food",condition,foodSource)
    private fun hygiene(condition:String)=c("hygiene",condition,hygieneSource)
    private fun sports(condition:String)=c("sports",condition,sportsSource)
    private fun farm()=c("farmstay","실제 주택·거주·지역이 농어촌민박 요건에 해당하는지 확인. 다른 숙박 제도와 구별.",farmSource)
    private val restaurant="직접 음식을 조리·판매하는 일반음식점 등인지 확인. 배달·매장 형태 및 시설 조건도 확인."
    private val cafe="음료·간식 조리판매가 휴게음식점인지 확인. 음주·제과·기타 영업 형태에 따라 구분."
    private val hotel="손님을 재우는 일반 숙박업인지 확인. 관광사업 및 법정 적용 제외 시설과 구별."
    private fun official(code:String)="https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD="+code
    private const val tutorLaw="https://www.law.go.kr/LSW/lsInfoP.do?lsId=000850"
    private const val tourismLaw="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1032762939"
    private fun tutor(subject:String)=listOf(
        c("tutor",subject+" 교습 중 유아·초중고 학생 또는 법정 입학·검정시험 준비생에게 개인과외를 하는 경우. 장소·대상 및 재학생 신고 예외(휴학생 제외) 확인.",tutorLaw),
        c("teaching-room",subject+" 교습시설이 법정 교습소인 경우. 학원·개인과외와 구별.",official("13404000082")),
        c("academy",subject+" 교육기관이 학원법상 학원 요건에 해당하는 경우. 성인 대상 교육도 실제 시설·기간·교육형태에 따라 별도 검토.",academySource))
    private fun freight()=listOf(
        c("freight","유상으로 화물자동차를 이용해 실제 운송사업을 하는 경우. 단순 포장·상하차는 구별.",official("15000000314")),
        c("freight-broker","운송계약 주선 등 법정 운송주선사업을 하는 경우. 직접 운송과 별도 허가 검토.",official("15000000304")))
    private fun disinfect()=c("disinfection","법정 소독을 사업으로 제공하는 경우. 단순 청소·방충자재 판매와 구별.",official("14600000012"))
    private fun tourism(condition:String)=c("tourism",condition,tourismLaw)
    private val rows=mapOf(
        "DGN-0001" to freight(),
        "DGN-0002" to freight(),
        "DGN-0010" to listOf(disinfect()),
        "DGN-0082" to listOf(hygiene("손님에게 직접 네일미용 서비스를 제공하는 영업인지 확인.")),
        "NVR-0251" to listOf(c("elder-care","노인요양시설 등 실제 노인의료복지시설 설치에 해당하는 경우.",official("14600000127")),c("longterm-care","장기요양보험 급여 제공기관으로 운영하려는 경우 별도 지정 검토.",official("13510000003"))),
        "NVR-0252" to listOf(c("vet","동물병원 개설자 및 수의사 자격, 시설 기준 해당 여부 확인.",official("13800000144"))),
        "NVR-0255" to listOf(tourism("일반야영장업 또는 자동차야영장업 실제 운영 시 등록 유형 확인.")),
        "NVR-0262" to listOf(tourism("휴양콘도미니엄 등 법정 관광숙박업 유형의 시설 운영인지 확인.")),
        "NVR-0264" to tutor("강연"),
        "NVR-0265" to tutor("강좌"),
        "NVR-0266" to tutor("클래스"),
        "NVR-0267" to tutor("중학교 진로상담"),
        "NVR-0268" to tutor("고등학교 진로상담"),
        "NVR-0269" to tutor("교육기관 학생상담"),
        "NVR-0275" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0276" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0277" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0278" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0280" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0281" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0282" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0283" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0284" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0285" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "NVR-0286" to listOf(food("실제 식품·음료를 조리·판매하는 경우에 한함. 체험·상담·시설 운영 자체에 대한 관련 제도는 별도 조사.")),
        "SMG-0093" to listOf(disinfect()),
        "SMG-0131" to listOf(disinfect()),
        "SMG-0135" to freight(),
        "SMG-0136" to freight(),
        "SMG-0137" to freight(),
        "SMG-0138" to freight(),
        "SMG-0139" to freight(),
        "SMG-0142" to listOf(c("car-rental","직접 자동차를 대여하는 경우. 금융리스 및 중개만 하는 경우 별도 검토.",official("15000000291"))),
        "SMG-0143" to listOf(c("vehicle-management","등록대상 자동차 정비사업을 하는 경우. 법정 정비업 범위·제외 작업과 지역 조례 확인.",official("15000000363"))),
        "SMG-0156" to listOf(c("vehicle-management","직접 중고차 매매업을 운영하는 경우. 개인의 일회성 처분과 구별.",official("15000000363"))),
        "SMG-0610" to tutor("영어"),
        "SMG-0613" to tutor("중국어"),
        "SMG-0615" to tutor("일본어(일어)"),
        "SMG-0617" to tutor("네덜란드어"),
        "SMG-0618" to tutor("독일어(독어)"),
        "SMG-0619" to tutor("라틴어"),
        "SMG-0620" to tutor("러시아어"),
        "SMG-0621" to tutor("베트남어"),
        "SMG-0622" to tutor("스와힐리어"),
        "SMG-0623" to tutor("스웨덴어"),
        "SMG-0624" to tutor("스페인어"),
        "SMG-0625" to tutor("아랍어"),
        "SMG-0626" to tutor("이탈리아어"),
        "SMG-0627" to tutor("인도네시아어/말레이시아어"),
        "SMG-0628" to tutor("체코어"),
        "SMG-0629" to tutor("태국어"),
        "SMG-0630" to tutor("포르투갈어"),
        "SMG-0631" to tutor("프랑스어(불어)"),
        "SMG-0632" to tutor("히브리어"),
        "SMG-0633" to tutor("TOEIC/speaking/writing"),
        "SMG-0634" to tutor("OPIc"),
        "SMG-0635" to tutor("IELTS"),
        "SMG-0636" to tutor("TOEFL"),
        "SMG-0637" to tutor("HSK"),
        "SMG-0638" to tutor("JLPT"),
        "SMG-0639" to tutor("TEPS"),
        "SMG-0640" to tutor("ACT"),
        "SMG-0641" to tutor("AP"),
        "SMG-0642" to tutor("DELE"),
        "SMG-0643" to tutor("DELF/DALF"),
        "SMG-0644" to tutor("EJU"),
        "SMG-0645" to tutor("FLEX"),
        "SMG-0646" to tutor("G-TELP"),
        "SMG-0647" to tutor("GED"),
        "SMG-0648" to tutor("GMAT"),
        "SMG-0649" to tutor("GRE"),
        "SMG-0650" to tutor("IB"),
        "SMG-0651" to tutor("JPT"),
        "SMG-0652" to tutor("LSAT"),
        "SMG-0653" to tutor("SAT"),
        "SMG-0654" to tutor("SJPT"),
        "SMG-0655" to tutor("TORFL"),
        "SMG-0656" to tutor("TSC"),
        "SMG-0657" to tutor("ZD"),
        "NVR-0235" to listOf(food(restaurant)),
        "NVR-0236" to listOf(food(restaurant)),
        "NVR-0237" to listOf(food(restaurant)),
        "NVR-0238" to listOf(food("직접 음식 조리·판매인지, 위탁급식 또는 별도 영업 형태인지 확인.")),
        "NVR-0239" to listOf(food(restaurant)),
        "NVR-0240" to listOf(c("food",cafe,foodTypes)),
        "NVR-0241" to listOf(food("직접 조리·판매하는 배달 음식점에 한함. 단순 배달대행은 이 후보만으로 판단하지 않음.")),
        "NVR-0242" to listOf(c("food","음식 제공과 부수적인 음주 형태인지 확인. 단란·유흥주점 허가 대상은 별도 확인.",foodTypes)),
        "NVR-0243" to listOf(c("food","일반음식점 형태인지 확인. 단란·유흥주점이면 이 신고가 아니라 별도 허가 검토.",foodTypes)),
        "NVR-0244" to listOf(hygiene("손님에게 직접 일반미용업 서비스를 제공하는지와 면허·시설 기준 확인.")),
        "NVR-0245" to listOf(hygiene("직접 일반미용업인지 확인. 면허와 영업소 시설을 별도 대조.")),
        "NVR-0246" to listOf(hygiene("직접 손톱·발톱 미용 서비스를 제공하는 네일미용업인지 확인.")),
        "NVR-0247" to listOf(hygiene("비의료적 피부미용업인지 확인. 의료행위는 이 신고로 허용되지 않음.")),
        "NVR-0248" to listOf(c("hospital","병원급 의료기관인지와 개설 자격·허가 및 선행 심의 대상 확인.",hospitalSource)),
        "NVR-0249" to listOf(c("clinic","의원급 의료기관 개설인지와 개설 자격·시설 확인.",clinicSource)),
        "NVR-0250" to listOf(c("clinic","한의원 개설인지와 개설 자격·시설 확인.",clinicSource)),
        "NVR-0253" to listOf(farm(),hygiene(hotel)),
        "NVR-0254" to listOf(farm(),hygiene(hotel)),
        "NVR-0256" to listOf(hygiene(hotel),tourism("관광호텔 등 관광숙박업으로 운영하는 경우 일반 숙박업과 구별하여 등록 유형·시설 기준 확인.")),
        "NVR-0257" to listOf(hygiene(hotel),tourism("관광숙박업·휴양시설 등의 실제 법정 유형과 사업계획 승인 여부 구별.")),
        "NVR-0258" to listOf(hygiene(hotel)),
        "NVR-0259" to listOf(hygiene(hotel),farm(),tourism("외국인관광 도시민박 등 실제 법정 관광사업 유형 해당 여부 확인.")),
        "NVR-0260" to listOf(hygiene(hotel),farm(),tourism("한옥체험업 등 법정 관광사업 유형에 해당하는지 실제 시설·운영 형태 확인.")),
        "NVR-0261" to listOf(hygiene(hotel)),
        "NVR-0263" to listOf(c("academy","실제 학원 설립·운영인지 확인. 교습소·개인과외 및 단발 강의는 별도 검토.",academySource)),
        "NVR-0270" to listOf(c("academy","아카데미 명칭만으로 판단하지 않고 실제 학원 운영 요건을 확인.",academySource)),
        "NVR-0273" to listOf(food("음식·음료의 직접 조리·판매가 있는 경우 식품영업 검토. 놀이시설 관련 의무 별도 확인.")),
        "NVR-0274" to listOf(sports("신고형 썰매장 운영인지와 시설 기준 확인.")),
        "NVR-0294" to listOf(sports("실제 골프연습장 시설을 운영하는지 확인.")),
        "NVR-0295" to listOf(sports("실내 골프연습장 운영인지와 해당 시설 유형 확인.")),
        "NVR-0296" to listOf(sports("실제 골프연습장 등 신고 유형에 해당하는 시설인지 관할 확인.")),
        "NVR-0297" to listOf(sports("체력단련장 운영인지와 시설 기준 확인.")),
        "SMG-0115" to listOf(hygiene("세탁 영업을 직접 운영하는 경우. 세탁기 수리·청소와 구별.")),
        "SMG-0555" to listOf(hygiene("세탁 영업을 직접 운영하는 경우. 세탁기 수리·청소와 구별."))
    )
    fun review(entry:BizIndustryEntry)=BizPermitIndustryReview(entry,if(entry.selectable)rows[entry.id].orEmpty() else emptyList())
    fun reviews(catalog:BizIndustryCatalog)=catalog.entries.map(::review)
}
