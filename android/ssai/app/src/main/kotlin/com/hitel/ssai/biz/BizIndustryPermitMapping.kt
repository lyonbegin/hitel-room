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
    private val rows=mapOf(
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
        "NVR-0256" to listOf(hygiene(hotel)),
        "NVR-0257" to listOf(hygiene(hotel)),
        "NVR-0258" to listOf(hygiene(hotel)),
        "NVR-0259" to listOf(hygiene(hotel),farm()),
        "NVR-0260" to listOf(hygiene(hotel),farm()),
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
