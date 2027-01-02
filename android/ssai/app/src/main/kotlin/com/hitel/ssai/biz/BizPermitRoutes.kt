package com.hitel.ssai.biz

/** Public-guide evidence only; no login session, actual application, or submission has been tested. */
internal data class BizPermitRouteOption(val label:String,val channels:List<String>,val applicant:String,val processing:String,
    val form:String,val source:String,val evidenceLevel:String,val onlineUrl:String?=null,val path:String="",val extraSource:String?=null,
    val auth:String="공식 기관에서 표시하는 인증수단을 직접 확인"){
    val onlineListed get()="인터넷" in channels
}
internal object BizPermitRoutes {
    const val asOf="2027-01-02"
    const val govAuth="https://foreigner.gov.kr/foreignerService/for_guide/kor/UserGuideForeigners_ko.pdf"
    const val govCorporateAuth="https://www.gov.kr/portal/ntcItm/102128"
    const val offline="관할 기관의 접수 가능 여부·방문 예약·우편 주소·서식 최신본을 직접 확인. 온라인 인증을 강제하지 않음."
    const val governmentAuth="정부24에서 신청 주체(개인·법인)를 선택하고 화면에서 지원하는 간편인증·공동인증서·금융인증서 등으로 직접 인증. 서비스별 추가 본인확인 및 대리 제한 확인."
    private fun gov(id:String,source:String,methods:String,applicant:String,processing:String,form:String,
        portal:String?=null,path:String="",extra:String?=null):Pair<String,List<BizPermitRouteOption>>{
        val channels=methods.split(",").map{it.trim()}
        val online="인터넷" in channels
        return id to listOf(BizPermitRouteOption("공식 공개 민원 안내",channels,applicant,processing,form,source,"공개 민원 신청방식 확인",
            if(online)portal?:source else null,
            if(path.isNotBlank())path else if(online)"공식 민원 안내에서 해당 유형과 관할을 선택 → 신청 기능이 제공되는 경우 직접 로그인 → 작성 및 첨부 대조 → 최종 제출 전 중단." else offline,
            extra,if(!online)offline else if(portal!=null)"해당 기관에서 지원하는 인증 방식 직접 확인. 정부24 인증과 동일하다고 가정하지 않음." else governmentAuth))
    }
    private val government=mapOf(
        gov("water-leisure","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15300000035&HighCtgCD=A07003&tp_seq=01","방문","본인 또는 대리인","신규 14일 / 갱신 5일","수상레저안전법 시행규칙 별지 24호",path="해상·내수면 관할 구별 → 대여·탑승 형태 및 육상 보관형 특례 확인 → 관할 방문 안내 재확인.",extra="https://www.law.go.kr/lsInfoP.do?efYd=20261111&lsiSeq=291899"),
        gov("franchise-disclosure","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11300000028","인터넷, 방문, 우편","가맹본부 등록 신청인","총 30일","정보공개서 등록신청서(별지 1호)","https://franchise.ftc.go.kr","가맹사업거래 홈페이지에서 정보공개서 등록 유형과 관할 확인. 가맹점주가 아닌 가맹본부가 대상. 로그인 뒤 실제 신청화면은 미검증.","https://news.seoul.go.kr/economy/archives/501229"),
        gov("crowd-broker","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11601000069&HighCtgCD=A09004&tp_seq=","방문","본인 또는 대리인","총 2개월","금융투자업규정 별지 3호의4"),
        gov("food","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000021&tp_seq=09","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","즉시(근무시간 내 3시간)","식품 영업 신고서 (식품위생법 시행규칙: 별지 서식 37호)"),
        gov("hygiene","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000292&HighCtgCD=A09006","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","즉시(근무시간 내 3시간)","영업신고서 (공중위생관리법 시행규칙: 별지 서식 1호)"),
        gov("academy","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13404000081&HighCtgCD=A04002","방문, 우편","본인 또는 대리인","총 10일","학원설립운영등록신청서 (학원의 설립ㆍ운영 및 과외교습에 관한 법률 시행규칙: 별지 서식 1호)"),
        gov("construction","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000230&HighCtgCD=A09006&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","종합·전문 각 20일 (공개 안내)","건설업등록신청서 (건설산업기본법 시행규칙: 별지 서식 1호)"),
        gov("sports","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000094","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","최초신고 7일 / 변경 5일","체육시설업 신고(변경신고)서 (체육시설의 설치ㆍ이용에 관한 법률 시행규칙: 별지 서식 13호)"),
        gov("sports-reg","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000092&HighCtgCD=A07003","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 30일","체육시설업 등록신청서 (체육시설의 설치ㆍ이용에 관한 법률 시행규칙: 별지 서식 9호)"),
        gov("tourism","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000163","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","유형에 따라 다름( 하단 참조 )","관광사업 등록신청서 (관광진흥법 시행규칙: 별지 서식 1호)"),
        gov("health-food","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14700000484","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","일반·한시적 각 3일","건강기능식품 영업 신고서 (건강기능식품에 관한 법률 시행규칙: 별지 서식 6호)"),
        gov("ecommerce","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11300000006&HighCtgCD=-","인터넷, 방문","본인 또는 대리인; 온라인 대리 신청 불가","국내·국외 소재 유형 각 3일","통신판매업 신고서 (전자상거래 등에서의 소비자보호에 관한 법률 시행규칙: 별지 서식 1호)"),
        gov("hospital","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000063","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","의료기관 개설 허가신청서(허가사항 변경신청서) (의료법 시행규칙: 별지 서식 16호)"),
        gov("clinic","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000065&HighCtgCD=A06004","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","신규·변경 각 10일","의료기관 개설 신고서(신고사항 변경신고서) (의료법 시행규칙)"),
        gov("farmstay","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13800000313&HighCtgCD=-","인터넷, 방문, 우편","법령상 적격 신청인","총 10일","농어촌민박사업자신고서 (농어촌정비법 시행규칙: 별지 서식 75호)"),
        gov("tutor","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13404000006&HighCtgCD=A04002","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 5일","개인과외교습자신고서 (학원의 설립ㆍ운영 및 과외교습에 관한 법률 시행규칙: 별지 서식 22호)"),
        gov("teaching-room","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13404000082","방문, 우편, 전화","본인 또는 대리인","총 8일","교습소설립·운영신고서 (학원의 설립ㆍ운영 및 과외교습에 관한 법률 시행규칙: 별지 서식 16호)"),
        gov("disinfection","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000012&HighCtgCD=A05007&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 7일","소독업 신고서, 소독업 신고사항 변경신고서 (감염병의 예방 및 관리에 관한 법률 시행규칙: 별지 서식 24, 26호)"),
        gov("freight","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000314","방문","본인 또는 대리인; 온라인 대리 신청 불가","총 20일","화물자동차 운송사업허가 (화물자동차 운수사업법 시행규칙: 별지 서식 3호)"),
        gov("freight-broker","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000304&HighCtgCD=A03007&tp_seq=","방문","본인 또는 대리인","총 20일","화물자동차운송주선사업허가 (화물자동차 운수사업법 시행규칙: 별지 서식 25호)"),
        gov("vehicle-management","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000363&HighCtgCD=A03007","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","신규 15일 / 변경 5일","자동차관리사업 (변경)등록신청서 (자동차관리법 시행규칙: 별지 서식 77, 79호)"),
        gov("car-rental","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000291","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 20일","공개 민원 페이지에 서식 미제공 — 관할에서 서식 확인"),
        gov("vet","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13800000144&HighCtgCD=A06005&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","총 7일","동물병원개설신고서 (수의사법 시행규칙: 별지 서식 12호)"),
        gov("elder-care","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14600000127&HighCtgCD=A04002","인터넷, 방문, 우편, 민원우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 7일","노인의료복지시설설치신고서 (노인복지법 시행규칙)"),
        gov("longterm-care","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13510000003&HighCtgCD=A05002","방문","법령상 적격 신청인","총 30일","장기요양기관지정신청서 (노인장기요양보험법 시행규칙: 별지 서식 19호)"),
        gov("electric","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14100000137&HighCtgCD=A03006&tp_seq=","인터넷, 방문, 우편","본인 또는 대리인","총 14일","전기공사업 등록신청서 (전기공사업법 시행규칙: 별지 서식 8호)"),
        gov("fire-facility","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16600000062&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인","유형에 따라 다름( 하단 참조 )","소방시설업 등록신청서, 소방시설업 등록사항 변경신고서 (소방시설공사업법 시행규칙: 별지 서식 1호, 7호)"),
        gov("telecom","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14400000026&HighCtgCD=A09006","방문","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","정보통신공사업 등록신청서"),
        gov("tank-clean","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000151&HighCtgCD=A03001","방문, FAX, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 7일","저수조청소업 개설(변경) 신고서 (수도법 시행규칙: 별지 서식 13호)"),
        gov("estate-broker","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000032","인터넷, 방문","본인 또는 대리인; 온라인 대리 신청 불가","개설·분사무소·인장등록 각각 7일","부동산중개사무소 개설등록(인장등록)신청서,분사무소설치신고서 (공인중개사법 시행규칙: 별지 서식 5,9호)"),
        gov("performance","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000040&HighCtgCD=A07002","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","유형에 따라 다름( 하단 참조 )","공연장(등록,변경등록)신청서 (공연법 시행규칙: 별지 서식 10호)"),
        gov("theme-permit","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000165&HighCtgCD=A07003&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","총 3일","공개 민원 페이지에 서식 미제공 — 관할에서 서식 확인"),
        gov("theme-report","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000169&HighCtgCD=A09006","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","총 3일","기타테마파크업 신고서 (관광진흥법 시행규칙: 별지 서식 17호)"),
        gov("outdoor-ad","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13100000156&HighCtgCD=A09006&tp_seq=","방문","본인 또는 대리인","총 7일","옥외광고업(신규, 변경, 휴업, 폐업, 재개업) 등록 신청서(신고서) (옥외광고물 등의 관리와 옥외광고산업 진흥에 관한 법률 시행령: 별지 서식 7호)"),
        gov("demolition-permit","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16130000108&HighCtgCD=A03005&tp_seq=","인터넷, 방문, 우편","본인 또는 대리인","총 7일","건축물 해체 허가 신청서 (건축물관리법: 별지 서식 5호)","https://blcm.go.kr/blcm/civil/com/reqstdoc/selectPbsvcInfoList.do","건축물 생애이력 관리시스템의 해체 민원에서 허가를 선택. 관할과 구체적 접수 가능 여부를 재확인.","https://blcm.go.kr/mos/bbs/selectBoardArticle.do?bbsId=BBSMSTR_AAAAAAAAAAAA&nttId=888"),
        gov("demolition-report","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16130000109&HighCtgCD=A03005&tp_seq=","인터넷, 방문, 우편","본인 또는 대리인","총 7일","건축물 해체신고서 (건축물관리법: 별지 서식 5호)","https://blcm.go.kr/blcm/civil/com/reqstdoc/selectPbsvcInfoList.do","건축물 생애이력 관리시스템의 해체 민원에서 신고를 선택. 허가대상과 구별.","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16130000109"),
        gov("patent-agent","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14300000038","인터넷, 방문, 우편","본인 또는 대리인","총 7일","변리사 등록신청서 (변리사법 시행규칙: 별지 서식 5호)"),
        gov("customs-agent","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12200000032&HighCtgCD=&tp_seq=","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 2일","공개 민원 페이지에 서식 미제공 — 관할에서 서식 확인"),
        gov("job-agency","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14900000005&HighCtgCD=A05003&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","국내·국외 각 15일","국내, 국외 유료직업소개사업 등록신청서 (직업안정법 시행규칙: 별지 서식 14호)",null,"국내·국외 등록은 관할과 전자신청 허용 범위가 다를 수 있으므로 해당 유형을 먼저 선택하고 확인.","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14900000005&HighCtgCD=A05003&tp_seq=01"),
        gov("job-info","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14900000009","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 7일","직업정보제공사업신고신고서"),
        gov("value-telecom","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14400000012","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","즉시(근무시간 내 3시간)","공개 민원 페이지에 서식 미제공 — 관할에서 서식 확인","https://www.emsit.go.kr","과기정통부 전자민원센터에서 부가통신사업 신고를 선택. 관할 전파관리소 확인. 처리기간은 기관 안내와 정부24가 다르므로 최신 민원에서 재확인.","https://www.emsit.go.kr/cp/cg/ViewSvcProc.do?cvaOfwClfNo=1440000001201&gb=index&ofwNm=%EC%82%AC"),
        gov("location-service","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15701000085&HighCtgCD=A09001","인터넷","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","보완요청 등 처리상황에 따라 변동가능","위치기반서비스사업(신고서, 변경신고서) (위치정보의 보호 및 이용 등에 관한 법률 시행에 관한 방송통신위원회 규정: 별지 서식 6호)","https://www.emsit.go.kr","전자민원센터에서 위치기반서비스사업 신고 또는 변경신고를 선택. 소상공인 특례와 신고할 기관을 확인.","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15701000085"),
        gov("game","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000177","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 3일","게임제작(배급)업 등록신청서 (게임산업진흥에 관한 법률 시행규칙: 별지 서식 4,5호)"),
        gov("video","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000209&HighCtgCD=A09006&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 5일","비디오물제작업 신고서 (별지 20호) / 비디오물배급업 신고서 (별지 21호)",extra="https://www.law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1033107389"),
        gov("publisher","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000045&HighCtgCD=A07002&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","유형에 따라 다름( 하단 참조 )","출판사(신규,변경)신고서 (출판문화산업 진흥법 시행규칙: 별지 서식 1호)"),
        gov("printer","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000046&HighCtgCD=A07006&tp_seq=01","인터넷, 방문, 우편","본인 또는 대리인; 온라인 대리 신청 불가","신규·변경 각 3일","인쇄사(신규·변경) 신고서 (인쇄문화산업 진흥법 시행령: 별지 서식 1호)"),
        gov("music-production","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13700000201","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 3일","음반음악영상물제작업신고서 (음악산업진흥에 관한 법률 시행규칙: 별지 서식 1호)"),
        gov("drone","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16130000144&HighCtgCD=A08004","인터넷","본인 또는 대리인","총 14일","초경량비행장치사용사업 등록신청서 (항공사업법 시행규칙: 별지 서식 26호)","https://drone.onestop.go.kr","드론원스톱에서 사용사업 등록 민원을 선택. 신규 등록 준비서류와 개인·법인 구분은 한국교통안전공단 공지를 먼저 확인.","https://drone.onestop.go.kr/board/notice/read?id=122"),
        gov("architect","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000082","인터넷, 방문, 우편","본인 또는 대리인","총 5일","건축사사무소 개설신고서 (건축사법 시행규칙: 별지 서식 34호)"),
        gov("admin-agent","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13110000052&HighCtgCD=A01009&tp_seq=","방문","본인 또는 대리인; 온라인 대리 신청 불가","총 10일","행정사 업무 신고서 (행정사법 시행규칙: 별지 서식 8호)"),
        gov("machine-rental","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000375&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","건설기계대여업 등록 신청서 (건설기계관리법 시행규칙: 별지 서식 28호)"),
        gov("bus","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000298&HighCtgCD=A03007&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 20일","여객자동차운송사업 등록 신청서 (여객자동차 운수사업법 시행규칙: 별지 서식 9호)",extra="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1026181331"),
        gov("sewage","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000135&HighCtgCD=A02002&tp_seq=02","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","개인하수처리시설설계·시공업 등록신청서(변경신고서) (하수도법 시행규칙: 별지 서식 29호)"),
        gov("measurement","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000006&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","측정대행업 등록신청서 (환경분야 시험ㆍ검사 등에 관한 법률 시행규칙: 별지 서식 16호)"),
        gov("pet-care","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15430000204","인터넷, 방문, 우편","본인 또는 대리인","총 15일","영업등록신청서 (동물보호법 시행규칙: 별지 서식 24호)"),
        gov("pet-groom","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15430000206&HighCtgCD=A06005&tp_seq=","인터넷, 방문, 우편","본인 또는 대리인","총 15일","영업등록신청서 (동물보호법 시행규칙: 별지 서식 24호)"),
        gov("warehouse","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=16110000050&HighCtgCD=A03007&tp_seq=","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 14일","물류창고업 등록(변경등록)신청서 (물류창고업 등록에 관한 규칙: 별지 서식 1호)"),
        gov("water-discharge","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000112","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","폐수배출시설 설치 허가신청서(신고서) (물환경보전법 시행규칙: 별지 서식 12호)"),
        gov("building-use","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=15000000076&HighCtgCD=A09005","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","유형에 따라 다름( 하단 참조 )","건축.대수선.용도변경 허가(신고) 신청서 (건축법 시행규칙: 별지 서식 6호)","https://www.eais.go.kr/","세움터에서 건축·대수선·용도변경의 허가 또는 신고를 선택하고 관할을 확인.","https://www.eais.go.kr/"),
        gov("water-purifier","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000176&HighCtgCD=A03001&tp_seq=","방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 7일","정수기 제조업, 수입판매업, 신고서, 변경신고서 (먹는물관리법 시행규칙: 별지 서식 10호)"),
        gov("loan","https://m.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11900000051&HighCtgCD=A09004","방문, 우편","본인 또는 대리인","총 14일","대부업·대부중개업 등록 신청서"),
        gov("wildlife-capture","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000046&tp_seq=01","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 3일","유해야생동물 포획허가신청서 (야생생물 보호 및 관리에 관한 법률 시행규칙: 별지 서식 32호)",path="정부24와 2026-12-10 개정 제30조의 첨부자료 안내가 다름. 시행일·최신 서식·관할을 확인한 후 사용자 직접 신청.",extra="https://www.law.go.kr/%EB%B2%95%EB%A0%B9/%EC%95%BC%EC%83%9D%EC%83%9D%EB%AC%BC%EB%B3%B4%ED%98%B8%EB%B0%8F%EA%B4%80%EB%A6%AC%EC%97%90%EA%B4%80%ED%95%9C%EB%B2%95%EB%A5%A0%EC%8B%9C%ED%96%89%EA%B7%9C%EC%B9%99"),
        gov("waste","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000196","인터넷, 방문, 우편","공개 안내상 신청 가능 — 실제 법정 자격은 별도 확인","총 10일","폐기물처리업 허가(변경허가) 신청서 (폐기물관리법 시행규칙: 별지 서식 18호)")
    )
    private fun option(label:String,channels:String,applicant:String,processing:String,form:String,source:String,level:String,
        onlineUrl:String?=null,path:String,extraSource:String?=null,auth:String="공식 기관에서 표시하는 인증수단을 직접 확인")=
        BizPermitRouteOption(label,channels.split(",").map{it.trim()},applicant,processing,form,source,level,onlineUrl,path,extraSource,auth)
    private val specialized=mapOf(
        "art-service" to listOf(option("미술서비스업 신규·변경 신고","방문","신고대상 사업자 또는 위임받은 대리인","총 3일(강남구 안내)","미술진흥법 시행규칙 별지 1호","https://www.gangnam.go.kr/board/B_000060/1071356/view.do?mid=ID03_01","지자체 방문·처리 절차 및 공식 서식 확인(강남구 사례)",path="주된 영업장 관할 문화예술 담당 부서 확인 → 신규·변경·승계·폐업 유형 선택 → 신고서와 사용권 증빙 대조. 강남구는 방문 안내이며 다른 지역 온라인 접수 여부는 미확인. 안내된 2027-07-25 계도기간 종료는 개별 법정 기한으로 자동 등록하지 않음.",extraSource="https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lspttninfSeq=189379")),
        "van-business" to listOf(option("신용카드 등 부가통신업 등록","기관 확인","실제 VAN 운영 법인","등록요건 충족 시 지체 없이(감독규정)","신용카드등부가통신업 등록신청서(별지 1호)","https://www.law.go.kr/LSW/admRulInfoR.do?admRulSeq=2100000279156","금감원 제출기관 및 서식 확인·접수 방식 미확인",path="금융감독원장에게 별지 1호 및 증빙 제출. 법정 자본금 원칙 20억원, 시행령상 3만개 이하 가맹점 계약 대상 특례 10억원의 요건 확인. 실제 전자·방문 접수 방식은 금융감독원 문의.",extraSource="https://www.law.go.kr/LSW/flDownload.do?bylClsCd=200203&flSeq=148940577#page=1")),
        "card-terminal" to listOf(option("신용카드 단말기 신규 등록","기관 확인","VAN 또는 해당 직접 가맹점","미확인","신용카드 단말기 등록신청서(별지 4호)","https://www.law.go.kr/LSW/flDownload.do?bylClsCd=200203&flSeq=160826457#page=1","법정 등록 주체·서식·협회 제출 확인·신규 접수 방식 미확인",path="여신금융협회 등록 모델 목록을 대조 → 사업자등록증·시험성적서 및 최초등록 또는 정보갱신 신청서 준비 → 협회 실제 접수 경로 확인.",extraSource="https://www.crefia.or.kr/portal/store/cardTerminal/cardTerminalList.xx"),
            option("등록 단말기 단순변경","인터넷","단순변경 대상 등록 주체","미확인","단말기 등록 단순변경 양식","https://www.crefia.or.kr/portal/store/ct/ctRegistSimpleView.xx","단순변경 공개 양식 확인·인증 및 제출 미검증","https://www.crefia.or.kr/portal/store/ct/ctRegistSimpleView.xx","단순변경 신청 대상인지 확인. 초기 모델 등록 경로로 사용하지 않음.")),
        "moto-tuning" to listOf(option("이륜자동차 튜닝 승인","인터넷","소유자 또는 적법한 대리인","공식 서식상 10일(최신 확인)","이륜자동차 튜닝 승인 신청서","https://main.kotsa.or.kr/portal/bbs/faq_list.do?cateCode=C03&menuCode=04010100","공단 PC 경로 안내 확인·실제 신청 화면 미확인","https://www.cyberts.kr","공단 안내에 따라 PC 사이버검사소에서 해당 승인 민원 확인. 모바일 가능 여부는 재확인. 단순 수리와 구별.",extraSource="https://www.law.go.kr/flDownload.do?bylClsCd=110202&flSeq=158744071&gubun=#page=1")),
        "food-disposer-cert" to listOf(option("주방용 오물분쇄기 제품 인증","기관 확인","제조·수입 등 인증 신청 주체","공개 인증정보 120일(최신 확인)","제품 인증 신청서(최신 서식 기관 확인)","https://www.kwtc.or.kr/kwhc/kwhc0013new.do","인증기관 심사 절차 확인·실제 인증 접수 미확인",path="한국물기술인증원 상담 → 신청자료 준비 → 실제 접수 방법 문의. 이후 서류검토·공장심사·제품시험·인증심의 절차. 설치·수리업체는 인증제품 및 허용 장소 확인. 인증 유효기간은 공개 정보상 3년으로 표시되며 실제 인증서 만료일을 확인.",extraSource="https://portal.kiwatec.or.kr/kwdMain.do")),
        "lawyer" to listOf(
            option("자격등록 및 신규 개업","기관 확인","변호사 자격·소속지방회 확인","미확인","등록·개업 서식","https://koreanbar.or.kr/pages/board/document1.asp","공식 협회 서식 확인",path="자격등록은 별개. 지방변호사회 및 대한변협에서 현재 등록 경로를 확인."),
            option("등록 후 미개업 중 개업·이전·휴업","인터넷","등록된 회원","유형별 확인","회원 개업·변경·휴업 신고","https://koreanbar.or.kr/pages/board/document1.asp","협회 온라인 안내 확인","https://koreanbar.or.kr/pages/board/document1.asp","서식 목록에서 해당 온라인 유형을 선택. 회원 로그인과 법인 소속 여부 확인."),
            option("법인 소속 회원 개업·휴업","기관 확인","법인 소속 회원","미확인","개업·휴업 신고서","https://koreanbar.or.kr/pages/board/document1.asp","협회 오프라인 안내 확인",path="신고서 원본 2부 준비 → 지방변호사회 경유 → 협회 제출 전 확인.")),
        "tax-agent" to listOf(option("세무사·세무대리 등록","기관 확인","법정 등록 자격자","요건 충족 시 지체 없이(세무사법 시행령)","세무사 등록신청서(별지 10호) 또는 해당 세무대리 등록서식","https://www.law.go.kr/%EB%B2%95%EB%A0%B9/%EC%84%B8%EB%AC%B4%EC%82%AC%EB%B2%95%EC%8B%9C%ED%96%89%EA%B7%9C%EC%B9%99","한국세무사회 제출기관·일반 세무사 서류 확인·접수 방식 미확인",path="일반 세무사는 한국세무사회에 등록신청서·이력서·해당 실무교육 증명·사진 준비. 공인회계사·변호사 등 다른 등록 유형은 별도 확인. 실제 접수 방식과 개업·갱신 신고 경로를 확인.",extraSource="https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1030819021")),
        "labor-agent" to listOf(option("2026년 연수 수료자 입회·직무개시","인터넷","실무수습 승인 및 입회요건 충족자","공휴일 제외 약 7일(협회 발급 안내)","입회 및 직무개시등록신청서","https://www.kcplaa.or.kr/labor/apply","협회 온라인 절차 확인","https://www.kcplaa.or.kr/labor/apply","협회 입회 신청 → 개업회원 선택 → 회원정보 및 서류 대조 → 직무개시 사이트 이동. 결제 및 접수는 사용자 직접 처리.",auth="직무개시 단계의 간편인증 또는 공동인증서 안내 확인.")),
        "appraiser" to listOf(option("감정평가사 신규·갱신 등록","인터넷","감정평가사 자격자","미확인","감정평가사 등록·등록갱신 신청서","https://www.kapanet.or.kr/member-registration?tab=certificate","협회 온라인 등록 안내 확인","https://www.kapanet.or.kr/member-registration?tab=certificate","신규 또는 갱신 선택 → 자격증·실무수습 자료·사진 등 해당 증빙 확인. 등록갱신 주기는 5년 안내; 개인별 날짜는 직접 확인."),
            option("사무소 개설 신고","기관 확인","법정 신고 대상","미확인","사무소 개설 신고","https://www.kapanet.or.kr/member-registration?tab=guideOffi","협회 안내 확인·접수 세부 미확인",path="등록과 사무소 개설을 구분하고 협회에 최신 서식과 관할 확인.")),
        "insurance-sales" to listOf(option("보험설계사 소속 등록","소속기관","소속 보험회사 등이 등록 주체","미확인","소속기관 등록 자료","https://misi.knia.or.kr/task02/work02.knia","협회 등록요건 안내 확인",path="보험 종류·소속을 선택 → 자격 및 교육·시험 확인 → 소속기관 등록 담당자에게 자료 전달 전 확인. 개인 직접 접수로 표시하지 않음.")),
        "massage" to listOf(option("안마원·안마시술소 개설","방문","안마사 자격 및 개설요건 확인","지역별 확인","안마시술소 개설 신고서","https://www.goyang.go.kr/dygu/user/bbs/BD_selectBbs.do?q_bbsCode=1080&q_bbscttSn=20181217094705139&q_clCode=3&q_pClCode=0","지자체 방문 안내 확인(고양시 사례)",path="사업장 소재지 보건소에 관할·서식·시설요건과 실제 접수방법을 확인. 고양시 안내는 예시.")),
        "driving-school" to listOf(option("자동차운전학원 등록","기관 확인","도로교통법상 등록요건 충족자","공식 등록서식상 15일","도로교통법 시행규칙 별지 92호","https://www.law.go.kr/flDownload.do?bylClsCd=110202&flSeq=161795639&gubun=#page=1","법정 구비자료·시도경찰청 제출 확인·접수방법 미확인",path="일반 학원 신규 등록의 시설·차량·강사 및 전산시스템 첨부자료를 대조하고 시도경찰청에 방문·전자 등 실제 접수 여부 문의. 전문학원 지정과 별개."),
            option("자동차운전전문학원 지정","방문","본인 또는 대리인·지정요건 확인","총 7개월(경찰 민원 안내)","전문학원 지정 신청자료","https://minwon24.police.go.kr/cvlcpt/cvlcptGdInfo.do?cvlcptId=MW-004","경찰 민원 안내 확인",path="기존 학원 등록과 별도 지정 요건을 확인한 후 시도경찰청에 제출 전 점검.")),
        "virtual-asset" to listOf(option("가상자산사업자 신고","방문","신고 대상 사업자","최신 심사 안내 확인","가상자산사업자 신고서","https://kofiu.go.kr/kor/etc/VAPopup.do","FIU 접수 안내 확인",path="금융정보분석원 최신 신고 공지·서식을 대조 → 신고서 제출 전 방문 접수 안내 및 예약 확인. 2026년 변경된 심사조건도 확인.",extraSource="https://www.kofiu.go.kr/kor/notification/report_view.do?ntcnYardOrdrNo=429&seCd=0001")),
        "carrier" to listOf(option("기간통신사업 등록","인터넷","법인사업자","총 30일(기관 안내)","등록 신청 및 사업계획서","https://www.emsit.go.kr/cp/cv/Cp1440000_0011_01Reg.do","기관 전자민원 공개 화면 확인","https://www.emsit.go.kr/cp/cv/Cp1440000_0011_01Reg.do","전자민원에서 법인 신청인 등록 유형 선택 → 사업계획서·시설·약관 등 대조."),
            option("회선설비 보유 등록","인터넷","법인사업자","총 30일(기관 안내)","기간통신사업 등록 신청서","https://www.emsit.go.kr/cp/cv/Cp1440000_0021_01Reg.do","기관 전자민원 공개 화면 확인","https://www.emsit.go.kr/cp/cv/Cp1440000_0021_01Reg.do","회선설비 보유 유형의 별도 신청."),
            option("부수적 기간통신역무 신고","인터넷","법정 신고대상","기관 확인","기간통신사업 신고","https://www.emsit.go.kr/cp/cv/Cp1721000_0011_01Reg.do","기관 전자민원 공개 화면 확인","https://www.emsit.go.kr/cp/cv/Cp1721000_0011_01Reg.do","본업 상품·용역에 부수적 역무 제공인지 확인하고 신고 유형 선택.")),
        "quasi-invest" to listOf(option("유사투자자문업 신고","기관 확인","신고 및 교육 대상 사업자","미확인","최신 유사투자자문업 신고서","https://www.fsc.go.kr/po010104/82887?curPage=&srchBeginDt=&srchCtgry=&srchEndDt=&srchKey=&srchText=","금융위 제도 안내 확인·접수경로 미확인",path="금융위원회·금융감독원에서 현행 신고서·교육 증빙과 실제 접수 방법 확인. 온라인 신청 가능으로 분류하지 않음.")),
        "loss-adjust" to listOf(option("손해사정사 자격 등록","방문,우편","시험·수습 완료자 본인 또는 대리인","총 30일","보험계리사·손해사정사 등록신청서(별지 15호)","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11600000005","공개 민원 신청방식 확인",path="금융감독원에 자격 등록자료와 접수 경로 확인."),
            option("손해사정업 사업 등록","방문,우편","본인 또는 대리인","총 30일","손해사정업 등록신청서","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11600000007","공개 민원 신청방식 확인",path="금융감독원에 영업용 자산·유자격자 및 손해배상보장 자료 확인.")),
        "investment-advisory" to listOf(option("투자자문업·투자일임업 등록","방문","본인 또는 대리인","총 2개월","금융투자업규정 별지 3호","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11600000029&HighCtgCD=A09004","공개 민원 신청방식 확인",path="금융위원회 관할 등록 유형 및 사업계획서 등 자료 확인. 등록 업무별 요건 구분.")),
        "card-recruit" to listOf(option("신용카드 모집인 등록","소속기관","신용카드업자가 등록 주체","미확인","소속 카드사 등록자료","https://www.crefia.or.kr/common/forward.xx?url=%2Fportal%2Fcompany%2Fmembership%2FjoinInfo","협회 위탁업무 안내 확인",path="소속 카드사 모집인 담당부서에서 등록을 진행. 대출모집인 등록과 구별. 개인 전자민원으로 표시하지 않음.")),
        "debt" to listOf(option("채권추심업 허가","인터넷,방문,우편","본인 또는 대리인·법정 허가 요건","공개 민원 90일(예비허가 여부별 확인)","신용정보업·채권추심업 허가 신청서","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11600000043&HighCtgCD=A09004&tp_seq=","공개 민원 신청방식 확인","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=11600000043","금융감독원 접수·금융위원회 처리 안내. 채권추심업 유형 및 예비허가 필요 여부 확인. 공개 안내의 법령 표기가 오래되었을 수 있으므로 최신 감독규정 대조.",extraSource="https://www.law.go.kr/LSW/admRulInfoR.do?admRulSeq=2100000287192"))
    )
    fun options(id:String)=government[id].orEmpty()+specialized[id].orEmpty()
    fun ids()=government.keys+specialized.keys
    fun governmentIds()=government.keys
    fun summary(id:String)=options(id).joinToString("\n"){o->
        listOf(o.label+" / "+o.evidenceLevel+" / 조사일 "+asOf,"접수 방식: "+o.channels.joinToString("·"),
            "신청인: "+o.applicant,"공개 처리기간(법정 신청기한 아님): "+o.processing,"신청서: "+o.form,
            "공개 안내: "+o.source,"준비 경로: "+o.path,if(o.onlineListed)"직접 인증: "+o.auth else offline,
            "로그인 후 실제 신청 화면 및 제출 결과 미검증. 자동 접수 없음.").joinToString("\n")
    }
}

