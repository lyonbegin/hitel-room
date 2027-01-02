package com.hitel.ssai.biz

import java.util.UUID

/** Publicly documented permit-preparation routes; actual activity and authority decide applicability. */
internal data class BizIndustryPermitRule(val id:String,val title:String,val activity:String,val authority:String,val serviceCode:String,
    val taskId:String,val fields:List<String>,val route:String,val officialUrl:String?=null,val authorizationKind:String="영업"){
    val url get()=officialUrl?:"https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD="+serviceCode
}
internal data class BizIndustryPermitCheck(val activity:String="미확인",val checks:Map<String,String> = emptyMap(),
    val checkedOn:String="",val notes:String="",val documentChecks:Map<String,String>?=null)
internal object BizIndustryPermit{
    val activityStates=listOf("미확인","실제 영업 해당","해당 없음 확인")
    val fieldStates=listOf("미확인","자료 확인","해당 없음 확인","기관 공동이용 확인")
    val rules=listOf(
        BizIndustryPermitRule("food","식품 영업신고","신고대상 음식점·제과점 등 식품영업","시·군·구","14600000021","B092",
            listOf("영업 형태와 소재지","식품위생 교육 및 건강진단 대상 확인","건축물 용도·토지이용","가스·소방·지하수·이동판매 등 조건 확인"),"정부24 민원에서 실제 영업 형태 및 구비자료 선택 → 본인 인증 → 작성 화면 확인. 허가·등록 대상과 구별."),
        BizIndustryPermitRule("hygiene","공중위생영업 신고","미용·이용·숙박·목욕 등 해당 공중위생 영업","시·군·구","14600000292","B078",
            listOf("영업 유형·영업소","시설과 설비 현황","건물 용도 및 사용권","미용·이용 면허 또는 안전점검 등 조건 확인"),"해당 영업 유형 선택 → 신청자 및 관할 확인 → 신고서·자료 준비. 관광숙박 등 다른 허가와 구별."),
        BizIndustryPermitRule("academy","학원 설립·운영 등록","학원 운영 (교습소·개인과외는 별도 제도)","교육지원청","13404000081","B078",
            listOf("교육 분야 및 설립 주체","학원 시설·설비 및 위치","건축물대장·사용권","법인·개인 확인 및 해당 전기안전 자료"),"정부24 민원 안내 → 관할 교육지원청 확인 → 방문·우편 경로 확인. 온라인 접수 자동화 대상으로 표시하지 않음."),
        BizIndustryPermitRule("construction","건설업 등록","등록 대상 건설 공사업","관할 등록기관","15000000230","B078",
            listOf("건설업 세부 업종·등록 대상","경미한 공사 여부·공사예정금액 및 예외","재무·자본금 자료","보증 가능 금액 자료","사무실·시설·장비 확인","기술인력 자료"),"건설업 종류별 관할과 자본·기술·시설 기준 확인 → 민원 신청 경로 확인."),
        BizIndustryPermitRule("sports","체육시설업 신고","신고형 체육시설(체력단련장·수영장 등)","시·군·구","13700000094","B078",
            listOf("시설 유형 및 소재지","시설·설비·사용권 확인","신고 또는 변경 여부","법인 여부 및 시설별 추가 자료"),"신고형과 등록형 시설 구분 → 공식 민원에서 구비자료 및 관할 확인."),
        BizIndustryPermitRule("sports-reg","체육시설업 등록","등록형 체육시설(골프장·스키장 등)","관할 시·도","13700000092","B078",
            listOf("등록 대상 시설과 사업계획","시설 및 부동산 사용권","사업계획 승인·변경 여부 확인","시설별 법정 첨부자료"),"등록 대상 및 선행 승인 확인 → 공식 등록 절차 확인."),
        BizIndustryPermitRule("tourism","관광사업 등록","여행업·관광숙박 등 등록 대상 관광사업","시·군·구 등","13700000163","B078",
            listOf("관광사업 세부 유형","사업계획과 시설 유형","부동산 소유 또는 사용 관계","시설 도면 및 부대영업 인허가 조건","보증보험 등 유형별 요건"),"세부 관광사업 유형과 등록·사업계획 승인 구별 → 신청 안내 및 관할 확인."),
        BizIndustryPermitRule("health-food","건강기능식품 판매업 신고","건강기능식품 일반·유통전문 판매업","시·군·구","14700000484","B078",
            listOf("판매업 유형·소재지","영업자 법정 교육·결격 확인","유통전문 등 유형별 계약·시설 확인"),"판매업 또는 한시적 유형 확인 → 공식 민원에서 신청서와 증빙 선택."),
        BizIndustryPermitRule("ecommerce","통신판매업 신고","소비자 대상 통신판매 (신고 면제 별도 확인)","시·군·구 등","11300000006","B091",
            listOf("실제 판매 방식 및 신고 면제 검토","사업자등록·법인 여부","사이트 주소·호스트 정보","선지급식 구매안전서비스 대상 여부"),"신고 대상·면제와 관할 확인 → 공식 신고 페이지 직접 인증 → 입력 대조."),
        BizIndustryPermitRule("hospital","의료기관 개설허가 또는 변경허가","병원급 의료기관 개설","관할 시·도 등","14600000063","B078",
            listOf("개설 주체 및 의료기관 종류","시설·인력·장비 기준","사업계획 및 법인 해당 자료","선행 심의 대상 및 관할 확인"),"병원급 여부 및 선행 심의 대상 확인 → 공식 허가 안내에서 관할과 접수 방법 확인."),
        BizIndustryPermitRule("clinic","의료기관 개설신고 또는 변경신고","의원·치과의원·한의원·조산원 개설","시·군·구","14600000065","B078",
            listOf("개설 자격·기관 유형","시설 및 인력 현황","면허·자격 자료","법인 해당 서류 및 공동이용 확인"),"의원급 신고인지 확인 → 관할 보건소 및 공식 신고 안내 확인."),
        BizIndustryPermitRule("farmstay","농어촌 민박사업자 신고","농어촌민박 요건에 해당하는 숙박 영업","시·군·구","13800000313","B078",
            listOf("소재지의 농어촌·준농어촌 해당 여부","거주·주택 유형·소유 또는 임차 예외","시설 및 안전 기준","신고자 자격 및 증빙"),"농어촌민박 요건 및 예외 확인 → 정부24 신고 안내에서 관할과 접수 방법 확인."),
        BizIndustryPermitRule("tutor","개인과외교습자 신고","학원법상 개인과외교습","주소지 관할 교육지원청","13404000006","B078",
            listOf("교습 대상·교습 장소·교습 과목·교습비","학력 및 해당 자격 증빙","사진 및 공동이용 대상 자료","대학 재학생 신고 예외와 휴학생 여부"),"방문·우편 민원. 학원법 제2조 및 제14조의2 대상·예외 확인 후 공식 신고서 준비 → 교육지원청 확인."),
        BizIndustryPermitRule("teaching-room","교습소 신고","학원과 구별되는 법정 교습소 운영","교육지원청","13404000082","B078",
            listOf("교습자 자격·신원자료","시설 평면도 및 사용권 증빙","교습과목·교습비","사진·건축물대장 등 공동이용 대상"),"정부24에 표시된 관할 교육지원청의 접수 방법 확인 → 서식과 첨부자료 준비."),
        BizIndustryPermitRule("disinfection","소독업 신고 및 변경신고","감염병 예방 관련 소독을 업으로 하는 경우","시·군·구","14600000012","B078",
            listOf("시설·장비·인력 명세","영업소 소재 및 시설기준","신규 또는 변경 여부 및 변경 증빙","공동이용 서류 확인"),"인터넷·방문·우편. 공식 민원에서 관할 및 구비자료 확인 → 온라인 가능 시 사용자 직접 인증 후 작성 화면."),
        BizIndustryPermitRule("freight","화물자동차 운송사업허가","사업용 화물자동차를 이용한 운송사업","시·도 또는 위임 관할기관","15000000314","B078",
            listOf("사업 종류 및 차량 대수","차량 보유·확보 자료","차고지 설치확인서","허가기준 및 공급기준·예외 검토"),"관할별 신규 허가 가능 여부부터 확인 → 공식 허가 서식 및 접수 경로 대조."),
        BizIndustryPermitRule("freight-broker","화물자동차 운송주선사업 허가","법정 화물자동차 운송주선사업","시·도 또는 위임 관할기관","15000000304","B078",
            listOf("주선사업 유형·영업소","납입자본금 및 사용명세 자료","사업계획 및 허가기준","신규 허가 가능 여부 확인"),"공식 운송주선사업 허가 안내 → 관할에 신규 허가 가능 여부 확인 → 신청서 준비."),
        BizIndustryPermitRule("vehicle-management","자동차관리사업 등록(변경)","자동차 정비·매매·폐차 사업","시·군·구","15000000363","B078",
            listOf("정비·매매·폐차 세부 유형","사업장 위치 및 사용권","시설 목록·예정 배치도(해당 유형)","자금 및 종사원 확보계획","지역별 등록 기준"),"방문·우편. 지역 조례와 실제 사업 유형 확인 → 등록 서식 및 구비자료 준비."),
        BizIndustryPermitRule("car-rental","자동차대여사업 등록","법정 자동차대여사업","등록 관할기관","15000000291","B078",
            listOf("사업계획서","보유 차량 명세 또는 자동차 매매계약 자료","차고지 토지 사용권","예약소 해당 여부 및 등록기준"),"인터넷·방문·우편. 금융리스·단순 중개와 구별 → 관할 및 등록요건 확인 → 온라인 가능 시 직접 인증."),
        BizIndustryPermitRule("vet","동물병원 개설신고","수의사법상 동물병원 개설","시·군·구","13800000144","B078",
            listOf("개설 자격 및 진료 수의사 면허","병원 구조 평면도","장비·시설 명세","법인 등 해당 서류"),"인터넷·방문·우편. 개설 자격과 관할 확인 → 공식 신고서 및 서류 준비."),
        BizIndustryPermitRule("elder-care","노인의료복지시설 설치신고","노인요양시설 등 노인의료복지시설","시·군·구","14600000127","B078",
            listOf("설치 시설의 유형 및 인력","사업계획·서비스·의료기관 연계","토지·건물 소유권 및 사용권 예외","시설 기준 및 비용 자료"),"인터넷·방문·우편. 시설 설치신고와 장기요양기관 지정을 구별 → 공식 민원 확인."),
        BizIndustryPermitRule("longterm-care","장기요양기관 지정","노인장기요양보험 급여 제공 기관 지정 대상","시·군·구","13510000003","B078",
            listOf("시설 설치 및 지정 자격","사업계획 및 운영규정","일반현황·인력현황·시설현황","지정심사 및 관할 일정"),"방문 신청 안내. 설치신고와 별도로 지정요건 및 심사 일정 확인 → 공식 서식 준비."),
        BizIndustryPermitRule("electric","전기공사업 등록","전기공사업법상 등록대상 전기공사","한국전기공사협회 접수·시도 처리","14100000137","B078",
            listOf("공사 내용 및 경미한 공사 예외","전기공사기술자 현황","자본금·보증 관련 증빙","사무실 및 신청인 자료"),"인터넷·방문·우편 안내. 협회 접수 및 시도 처리 경로와 등록조건 확인 → 서식·증빙 준비."),
        BizIndustryPermitRule("fire-facility","소방시설업 등록(변경)신고","소방시설 설계·공사·감리·방염 등 해당 등록업","시·도 및 한국소방시설협회","16600000062","B078",
            listOf("전문·일반 및 설계·공사·감리 등 종류","기술인력 자료","기업진단·출자·예치 등 해당 자본 증빙","신규·변경 및 결격 확인"),"인터넷·방문·우편 안내. 등록 종류를 먼저 확인하고 관할 및 협회 접수 경로 대조."),
        BizIndustryPermitRule("telecom","정보통신공사업 등록","등록대상 정보통신 공사","한국정보통신공사협회 접수·시도 처리","14400000026","B078",
            listOf("공사 범위 및 경미한 공사 예외","기술능력·자본금 증빙","사무실 사용권","신청자·법인 임원 자료"),"방문 안내. 한국정보통신공사협회 접수 및 시도 처리 확인 → 등록서류 준비."),
        BizIndustryPermitRule("tank-clean","저수조청소업 개설(변경)신고","저수조 위생관리 청소업","시·군·구","14800000151","B078",
            listOf("인력·시설·장비 기준","사업장 소재지","신규 또는 변경신고 증빙","수도법상 결격 및 관할 확인"),"방문·FAX·우편 안내. 시설·장비·인력 명세와 공식 신고서 준비."),
        BizIndustryPermitRule("estate-broker","부동산중개사무소 개설등록","등록대상 부동산 중개업","시·군·구","15000000032","B078",
            listOf("공인중개사 또는 법인 등록자격","실무교육 이수 및 해당 기간","중개사무소 사용권","인장 및 법인 해당 자료","손해배상 보장 관련 후속 절차 확인"),"인터넷·방문 안내. 개설등록·인장등록·분사무소 구분 → 온라인 가능 시 본인 직접 인증."),
        BizIndustryPermitRule("performance","공연장 (변경)등록","공연법상 공연장 설치·운영","시·군·구","13700000040","B078",
            listOf("시설의 공연장 해당 여부","공연장 시설·안전 기준","시설 설치 현황 및 도면","변경의 경우 기존 등록 자료"),"방문·우편 안내. 개인 공연 제공과 시설 운영 구별 → 공식 등록서식 및 관할 확인."),
        BizIndustryPermitRule("theme-permit","테마파크업 (조건부영업)허가","종합·일반테마파크업 등 허가대상","시·군·구","13700000165","B078",
            listOf("기구 종류·시설 규모 및 법정 유형","시설·설비 및 사업장 입지","안전성 검사와 안전관리자 해당 여부","조건부 허가 여부 및 구비자료"),"인터넷·방문·우편. 허가와 기타테마파크업 신고 구분 → 공식 민원서류 준비."),
        BizIndustryPermitRule("theme-report","기타테마파크업 신고","기타테마파크업 신고대상","시·군·구","13700000169","B078",
            listOf("시설·기구 종류 및 신고대상 여부","시설·설비와 사업장 입지","안전기준 및 검사 대상 확인","신고 구비자료"),"공식 민원의 접수 방법을 관할별 확인 → 실제 기구와 시설 기준 대조 → 신청 직전 준비."),
        BizIndustryPermitRule("outdoor-ad","옥외광고업 신규등록","옥외광고물 제작·표시·설치 또는 대행 영업","시·군·구","13100000156","B078",
            listOf("광고업의 실제 옥외광고 해당 여부","기술자격 또는 기술능력","사무실 및 시설 자료","교육·보험 등 해당 의무 확인"),"방문 안내. 옥외광고업 등록과 개별 광고물 허가·신고를 별도로 확인."),
        BizIndustryPermitRule("demolition-permit","건축물 해체 허가","건축물관리법상 해체 허가대상 행위","관할 건축 허가권자","16130000108","B078",
            listOf("건축물 관리자 및 해체 범위","해체계획서와 검토·감리 대상","건축물 규모·입지 및 신고 가능 여부","착공 전 선행 조건"),"건축물 소유·관리자 기준의 행위별 민원. 건축물 생애이력 관리시스템 또는 관할 경로 확인 → 실제 허가 전 해체 금지."),
        BizIndustryPermitRule("demolition-report","건축물 해체 신고","건축물관리법상 해체 신고대상 행위","관할 건축 허가권자","16130000109","B078",
            listOf("건축물 관리자 및 해체 규모·범위","신고대상 및 허가 전환 조건","해체계획서 등 법정 자료","관할 및 수리 여부 확인"),"건축물 소유·관리자 기준의 행위별 민원. 신고와 허가를 구별하고 관할 경로 확인."),
        BizIndustryPermitRule("lawyer","변호사 자격등록·개업신고","변호사법상 변호사 직무를 개업하여 수행","지방변호사회·대한변호사협회","","B078",
            listOf("변호사 자격 및 등록 상태","지방변호사회 가입·등록신청","법률사무소 소재지와 개업신고","변호사법상 결격·업무 제한 확인"),"대한변협 등록·개업 서식 안내에서 해당 절차 선택 → 신청자 본인 자료 준비. 온라인 인증·실제 접수 가능 여부는 직접 확인.","https://www.koreanbar.or.kr/pages/board/document1.asp"),
        BizIndustryPermitRule("tax-agent","세무사 등록·세무대리 직무","세무사법상 세무대리業 종사","재정경제부 및 위임 등록기관","","B078",
            listOf("세무대리 자격·실무교육 대상","세무사 등록부 기재사항","사무소 명칭·소재지","직역별 법정 등록 및 업무 범위"),"세무사법 제6조·시행령 제12조 및 관할 등록기관에서 최신 등록서식 확인. 직접 접수 페이지 및 로그인 미확인.","https://www.law.go.kr/lsInfoP.do?lsId=003940"),
        BizIndustryPermitRule("labor-agent","공인노무사 직무개시 등록","공인노무사법상 직무개시","한국공인노무사회","","B078",
            listOf("공인노무사 자격 및 연수","직무개시 등록 신청서","사무소 등 등록사항","회원 등록 및 첨부자료 확인"),"공인노무사회 직무개시 등록 안내 → 자격·연수 및 회원정보 확인 → 신청 준비.","https://www.kcplaa.or.kr/labor/apply"),
        BizIndustryPermitRule("patent-agent","변리사 등록","변리사법상 변리사 직무 수행","공식 민원 관할기관","14300000038","B078",
            listOf("변리사 자격·실무수습","신청서 및 해당 첨부증빙","사무소 소재 및 등록 구분","개업 및 갱신 관련 요건 확인"),"정부24 변리사 등록 안내에서 관할과 신청 방법 확인 → 등록서류 준비."),
        BizIndustryPermitRule("customs-agent","관세사 개업신고","관세사법상 관세사 통관업 개업","관할세관 및 한국관세사회","12200000032","B078",
            listOf("관세사 자격 및 등록 선행 여부","개업신고서·사무소 정보","관할세관과 신고 조건","해당 첨부증빙 확인"),"관세사 등록과 개업신고를 구별 → 정부24 관할세관 및 관세사회 공식 신고 경로 확인."),
        BizIndustryPermitRule("appraiser","감정평가사 등록 및 사무소 개설","감정평가법상 감정평가업 수행","국토교통부 및 한국감정평가사협회","","B078",
            listOf("감정평가사 자격 및 실무수습","등록 신청·갱신 상태","사무소 개설 및 업무범위","협회 등록서식·증빙 확인"),"한국감정평가사협회 등록 안내에서 신청 유형 선택 → 공식 자료 준비.","https://www.kapanet.or.kr/member-registration?tab=certificate"),
        BizIndustryPermitRule("insurance-sales","보험설계사 모집인 등록","보험업법상 보험모집인 소속 등록","소속 보험회사 등 및 위탁 협회","","B078",
            listOf("실제 모집·계약 중개 여부","보험 종목 및 소속 보험회사 등","시험·교육·결격 여부","소속기관을 통한 등록 및 확인"),"보험업법 제84조에 따라 소속 보험회사 등이 등록 주체. 손해보험협회 자격·등록 안내 참고, 생명·제3보험은 해당 협회 및 소속기관 확인. 개인 자동 접수 없음.","https://misi.knia.or.kr/task02/work02.knia"),
        BizIndustryPermitRule("massage","안마시술소·안마원 개설신고","의료법상 안마업무를 하는 시설 개설","관할 시·군·구 보건소","","B078",
            listOf("안마사 자격과 개설자 적격 확인","시설 기준 및 평면도","건물 사용권 및 관할","의료법상 업무한계와 실제 신고 방식"),"관할 보건소 신고 안내에서 서식 준비. 연결된 강북구 페이지는 구비자료 참고 예시이며 실제 사업장 관할구청을 확인.","https://child.gangbuk.seoul.kr/health/main/contents.do?menuNo=400025"),
        BizIndustryPermitRule("driving-school","자동차운전학원 등록","도로교통법상 등록 대상 운전교육 영업","관할 시·도경찰청","","B078",
            listOf("유상 운전교육의 실제 형태","학원 시설·차량·인력 기준","등록 자격 및 결격","법정 등록서식 및 관할 확인"),"국가법령정보센터 공식 등록 서식 확인 → 관할 경찰청 접수 경로 확인. 직접 온라인 접수 페이지 미확인.","https://www.law.go.kr/LSW/flDownload.do?flSeq=172205813#page=1"),
        BizIndustryPermitRule("job-agency","국내·국외 유료직업소개사업 등록","직업안정법상 유료직업소개사업","국내 관할 시·군·구·국외 관할 고용노동관서","14900000005","B078",
            listOf("직업소개·취업 컨설팅·채용대행 구분","국내·국외 및 유료 여부","사업자 자격·시설·보증 관련 자료","신청서 및 관할 요건 확인"),"유료 소개사업에 해당하는 경우만 공식 민원 안내 확인 → 신청자료 준비."),
        BizIndustryPermitRule("job-info","직업정보제공사업 신고","직업안정법상 직업정보제공사업","관할 고용노동관서","14900000009","B078",
            listOf("직업정보제공 서비스 실제 운영 방식","사업자 및 사업장 자료","제공 방식과 사업계획","신고 제외 여부 및 관할 확인"),"구인·구직 정보제공사업을 운영하는지 확인 → 정부24 공식 신고 안내 → 관할 접수 방식 대조."),
        BizIndustryPermitRule("value-telecom","부가통신사업 신고","전기통신사업법상 실제 부가통신역무 제공","과학기술정보통신부","14400000012","B078",
            listOf("서비스 운영 주체·제공 역무","사업계획 및 사업자 자료","자본금·소규모 신고 면제 여부","특수 유형 등록 대상 및 예외"),"공식 민원과 과기정통부 전자민원센터에서 신고·특수 유형 등록 구분 → 등록 여부·면제 확인 후 준비."),
        BizIndustryPermitRule("location-service","위치기반서비스사업 신고","위치정보법상 위치기반서비스 제공사업","관할 위치정보 담당 기관","15701000085","B078",
            listOf("서비스 제공 형태와 개인위치정보","위치정보 보호 및 관리 체계","소상공인 특례·신고 시점","개인위치정보사업 등록과 구별"),"공식 민원에서 일반·소상공인 신고 구분 → 자료 준비. 실제 위치정보 처리 유형에 따라 별도 등록 확인."),
        BizIndustryPermitRule("game","게임제작(배급)업 등록","게임산업법상 게임 제작·배급 영업","시·군·구","13700000177","B078",
            listOf("제작업·배급업 유형","사업장 및 시설 관련 자료","등록 제외 조건·사업 운영 형태","게임물 등급분류 절차 별도 확인"),"공식 등록 안내 및 관할 확인 → 구비자료 준비. 등록과 개별 게임의 등급분류는 구별."),
        BizIndustryPermitRule("video","비디오물 제작(배급)업 신고","영화비디오법상 해당 비디오물 제작·배급업","시·군·구","13700000209","B078",
            listOf("실제 비디오물 법정 범위","신고 대상·제외 대상","사업장·신청자 확인","영화업·등급분류 별도 확인"),"공식 민원에서 신고 대상 여부 확인 → 자료 준비. 온라인 영상 제작 용역만으로 신고 확정하지 않음."),
        BizIndustryPermitRule("publisher","출판사 (변경)신고","출판문화산업진흥법상 출판사 경영","시·군·구","13700000045","B078",
            listOf("출판사 운영 주체","출판물 발행 방식 및 종류","사업장 소재지","신고서 및 변경 사항"),"공식 출판사 신고 안내 → 실제 발행 주체·관할 확인 → 구비자료 준비."),
        BizIndustryPermitRule("printer","인쇄사 (변경)신고","인쇄문화산업진흥법상 인쇄사 경영","시·군·구","13700000046","B078",
            listOf("인쇄사 운영 주체","사업장 소재지 및 인쇄시설","실제 인쇄업 범위","신고서 및 변경 사항"),"공식 인쇄사 신고 안내 → 디자인 대행·직접 인쇄를 구분하고 관할 확인."),
        BizIndustryPermitRule("music-production","음반·음악영상물제작업 신고","음악산업법상 음반 등 제작 영업","시·군·구","13700000201","B078",
            listOf("제작업 실제 운영 형태","음반·음악영상물 법정 유형 및 제외 조건","사업장 소재지","신고서 및 해당 자료"),"공식 신고 안내에서 제작업과 단순 연주·녹음 용역 구분 → 구비자료 준비."),
        BizIndustryPermitRule("drone","초경량비행장치사용사업 등록신청","항공사업법상 등록대상 드론사용사업","한국교통안전공단 접수·처리","16130000144","B078",
            listOf("유상 사용사업 유형 및 등록대상","기체·인력·보험 등 등록요건","사업계획서 및 신청자 자료","개별 기체 신고·비행승인·촬영 신청 별도 확인"),"공식 등록 안내 및 드론원스톱에서 사업등록과 개별 비행·촬영 민원 구별 → 접수 직전 준비."),
        BizIndustryPermitRule("architect","건축사사무소 개설 신고","건축사법상 건축사 업무·건축사사무소 개설","관할 등록기관","15000000082","B078",
            listOf("건축사 자격 및 등록","사무소 소재지·개설 형태","법정 설계·감리 범위","신고서·구비자료"),"정부24 개설 신고 안내 → 건축사 자격 등록, 관할 및 개업 신고 자료 대조."),
        BizIndustryPermitRule("admin-agent","행정사 업무신고","행정사법상 법정 행정사 업무 영업","시·군·구","13110000052","B078",
            listOf("행정사 자격·업무 분야","실무교육 및 사무소 자료","법정 번역·서류작성·제출대행 범위","신고서 및 해당 증빙"),"공식 업무신고 안내에서 행정사 유형·자격 확인 → 관할 및 접수방법 대조."),
        BizIndustryPermitRule("machine-rental","건설기계대여업 등록","건설기계관리법상 건설기계대여업","관할 등록기관","15000000375","B078",
            listOf("건설기계 종류 및 보유·대여 형태","사무실·주기장 요건","일반·개별 대여업 구분","등록 신청서·해당 첨부자료"),"공식 건설기계대여업 등록에서 기계 종류·등록유형 및 관할 확인."),
        BizIndustryPermitRule("bus","여객자동차운송사업 등록","등록대상 여객자동차 운송사업","관할 시·도 등","15000000298","B078",
            listOf("여객자동차 운송사업 유형","사업계획·운행 차량·차고지","면허형·등록형 구별","관할 등록 가능 여부 및 첨부자료"),"전세버스 등 실제 운송사업 유형 및 관할 확인 → 공식 등록 안내 자료 준비."),
        BizIndustryPermitRule("sewage","개인하수처리시설 설계·시공업 등록","하수도법상 개인하수처리시설 설계시공 영업","시·군·구","14800000135","B078",
            listOf("설계·시공 대상 시설 종류","시설·장비·기술인력","등록 대상과 법정 제외","사업장 및 신청자료"),"공식 등록 안내에서 시공업 등록과 개별 정화조 설치신고를 구별 → 자료 준비."),
        BizIndustryPermitRule("measurement","측정대행업 등록","환경분야 시험 검사법상 측정대행업","관할 등록기관","14800000006","B078",
            listOf("대기·수질 등 측정대행 분야","기술인력·시설·장비","등록 유형·정도관리 요건","등록신청서 및 해당 증빙"),"공식 등록 안내에서 실제 법정 측정대행 여부와 관할 확인."),
        BizIndustryPermitRule("pet-care","동물위탁관리업 등록","동물보호법상 동물위탁관리 영업","시·군·구","15430000204","B078",
            listOf("반려동물 위탁관리의 실제 영업 형태","시설·인력 및 안전 위생 요건","신청서 및 사업장 자료","미용·판매 등 별도 영업 유형"),"공식 동물위탁관리업 등록 안내에서 사업장 관할 확인 → 서류 준비."),
        BizIndustryPermitRule("pet-groom","동물미용업 등록","동물보호법상 동물미용 영업","시·군·구","15430000206","B078",
            listOf("일반·기타 실제 영업 유형","시설·인력 및 위생 기준","사업장 및 영업자료","등록 서식과 장비 현황"),"공식 동물미용업 등록 안내에서 세부 영업 유형·관할 확인."),
        BizIndustryPermitRule("virtual-asset","가상자산사업자 신고","특정금융정보법상 가상자산사업자 영업","금융정보분석원","","B078",
            listOf("매매·교환·이전·보관·중개 등 실제 수행 업무","신고 대상 또는 제외 해당 여부","ISMS·실명계좌 등 유형별 요건","자금세탁방지 체계 및 신청서"),"금융정보분석원 공지의 최신 신고절차 안내 및 서식 확인. 단순 블록체인 개발과 구별. 직접 접수 화면 미확인.","https://kofiu.go.kr/kor/notification/notice.do"),
        BizIndustryPermitRule("carrier","기간통신사업 등록","등록대상 기간통신사업 및 재판매","과학기술정보통신부","","B078",
            listOf("기간통신사업 실제 제공 형태","재정·기술 능력 및 이용자 보호계획","사업계획서와 등록·신고 구분","판매점·가입대행과 구별"),"과기정통부 전자민원센터 공식 기간통신사업 등록 안내에서 접수기관 및 구비자료 확인.","https://www.emsit.go.kr/cp/cv/Cp1440000_0011_01Reg.do"),
        BizIndustryPermitRule("quasi-invest","유사투자자문업 신고","자본시장법상 유료·개별성 없는 투자판단 조언 영업","금융위원회 신고 및 관할 담당기관","","B078",
            listOf("금융투자상품 관련 조언의 실제 형식","유료 여부·개별성·양방향 소통 여부","결격 및 교육·신고 요건","투자자문업 등록과 구별"),"자본시장법 제101조 및 금융위 최신 신고서식 확인. 직접 접수 화면 미확인.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1032045923"),
        BizIndustryPermitRule("warehouse","물류창고업 등록(변경등록)","물류시설법상 등록대상 물류창고업","시·도·시군구 또는 지방해양수산청","16110000050","B078",
            listOf("창고 보관서비스 운영 형태","창고·보관장소 규모와 소유·임차권","법정 등록대상 및 제외 기준","사업계획과 건축물 관련 자료"),"공식 등록 민원 및 관할 확인 → 창고업 규모·구역·등록제외 검토 후 서류 준비."),
        BizIndustryPermitRule("water-discharge","폐수배출시설 설치허가·신고","물환경보전법상 폐수배출시설 설치","시·도 등 관할기관","14800000112","B078",
            listOf("실제 시설 종류 및 폐수 발생량","시설 설치 예정지·배출수 성상","방지시설 및 처리계획","설치허가 또는 신고 구분"),"공식 설치허가·신고 민원에서 시설 분류 및 관할 확인 → 사업장별 자료 준비."),
        BizIndustryPermitRule("building-use","건축물 용도변경 허가(신고)","건축법상 용도변경 대상 행위","관할 건축 허가권자","15000000076","B078",
            listOf("기존 건축물의 건축물대장 용도","실제 변경 예정 용도·면적","허가·신고·기재변경 등 해당 유형","소방·주차·용도지역 등 관련 조건"),"정부24 또는 관할 건축허가 경로 확인 → 용도변경 대상·서류 대조. 단순 임대 자체의 허가와 구별."),
        BizIndustryPermitRule("water-purifier","정수기 제조업·수입판매업 신고","먹는물관리법상 정수기 제조·수입판매업","관할 환경 행정기관","14800000176","B078",
            listOf("제조·수입판매 여부","제품 및 제조·수입시설 관련 사항","품질검사·기준 및 해당 자료","신규·변경 신고 구분"),"공식 신고 안내에서 제조·수입판매와 단순 렌탈·관리 구별 → 관할 확인."),
        BizIndustryPermitRule("loss-adjust","손해사정사·손해사정업 등록","보험업법상 실제 손해사정 업무·영업","금융위원회 및 위탁 등록기관","","B078",
            listOf("손해사정사 자격·등록 여부","실제 손해사정업 수행 형태","업무 유형 및 등록요건","신청서류 및 등록기관 확인"),"보험업법상 손해사정사 등록과 손해사정업 등록 구분. 실제 접수 화면 미확인.","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1027078185"),
        BizIndustryPermitRule("investment-advisory","투자자문업 등록","자본시장법상 금융투자상품 관련 투자자문업","금융위원회","","B078",
            listOf("실제 자문 내용 및 개별성","등록 업무 단위·법인 등 요건","인력·자기자본 및 이해상충 방지체계","금융투자업규정 신청서와 첨부자료"),"금융투자업규정 공식 신청서·금융위 등록 안내 확인. 직접 접수 화면 미확인.","https://www.law.go.kr/LSW/admRulInfoP.do?admRulSeq=2100000275618"),
        BizIndustryPermitRule("card-recruit","신용카드 모집인 등록","여신전문금융업법상 신용카드회원 모집","소속 신용카드업자 및 위탁기관","","B078",
            listOf("신용카드회원 모집 실제 수행 여부","소속 신용카드업자","등록·교육·결격 요건","소속기관 등록 처리 확인"),"법정 등록 주체인 신용카드업자와 등록 절차 확인. 직접 접수 화면 미확인.","https://www.law.go.kr/LSW/lsSideInfoP.do?docCls=jo&joBrNo=03&joNo=0014&lsiSeq=277267&urlMode=lsScJoRltInfoR"),
        BizIndustryPermitRule("loan","대부업·대부중개업 등록","대부업법상 대부 또는 대부중개 영업","관할 지자체 또는 금융위원회","11900000051","B078",
            listOf("대부·중개 등 실제 영업 유형","등록 관할 구분","법정 자본·교육 및 사무실 등 요건","등록신청 및 해당 자료"),"공식 등록 민원에서 관할 및 등록 유형 확인 → 신청 준비."),
        BizIndustryPermitRule("debt","채권추심업 허가","신용정보법상 채권추심업","금융위원회","","B078",
            listOf("타인의 채권추심을 법정 영업으로 하는지","법인·자본·인력 등 허가요건","사업계획과 신용정보보호 체계","허가 절차 및 구비자료 확인"),"신용정보법 제4조 허가 대상 확인 → 금융위의 허가절차 및 실제 공식 접수 경로 확인.","https://www.law.go.kr/lsLinkProc.do?chrClsCd=010202&joNo=00040000&lsNm=%EC%8B%A0%EC%9A%A9%EC%A0%95%EB%B3%B4%EC%9D%98+%EC%9D%B4%EC%9A%A9+%EB%B0%8F+%EB%B3%B4%ED%98%B8%EC%97%90+%EA%B4%80%ED%95%9C+%EB%B2%95%EB%A5%A0&mode=2"),
        BizIndustryPermitRule("wildlife-capture","유해야생동물 포획허가","법정 유해야생동물을 실제 포획하려는 행위","피해 발생지 관할 시·군·구","14800000046","B078",
            listOf("포획 대상 종 및 법정 유해야생동물 해당 여부","피해 현황 및 피해 사진 등 법령상 첨부자료 확인","별지 제32호 신청서","신청인·대행자 자격 및 관할 확인"),"정부24 공개 민원상 인터넷·방문·우편 신청 안내. 관할별 실제 접수 가능 여부 확인. 온라인 신청 지원 시 사용자가 직접 인증하고 작성 화면에서 제출 자료를 대조. 포획허가와 단순 차단시설 설치는 별개.", "https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=14800000046&tp_seq=01"),
        BizIndustryPermitRule("waste","폐기물처리업 허가","폐기물 수집·운반·처분·재활용업 허가 대상","시·도 또는 환경청","14800000196","B078",
            listOf("처리업 세부 유형 및 변경 여부","시설·장비·처리 또는 운반계획","기술능력 및 자격 자료","보관용량·공정도·환경 관련 조건","변경허가의 기존 허가 및 변경 자료"),"폐기물 유형·관할 확인 → 선행 사업계획 검토 → 정부24가 안내하는 공식 접수 경로 확인."),
        BizIndustryPermitRule("water-leisure","수상레저사업 등록","수상레저기구 대여·탑승 등 법정 수상레저사업","해상 관할 해양경찰서·내수면 관할 시군구","15300000035","B078",
            listOf("사업자·수상레저기구 종류 및 수량","영업구역·시설·안전장비 현황","보험 및 인력·시설 기준","육상 보관 후 이용자가 운반하는 기구의 특례 구비자료","신규·갱신 구분"),"관할 해역 또는 내수면 구분 후 신규·갱신 등록 방문 안내 확인. 육상 보관형 대여의 특례가 등록 면제를 의미하지 않음.",authorizationKind="영업"),
        BizIndustryPermitRule("franchise-disclosure","가맹본부 정보공개서 등록","가맹사업을 운영하는 가맹본부의 정보공개서 등록","한국공정거래조정원 또는 해당 광역지자체","11300000028","B078",
            listOf("가맹본부 해당 여부·본점 소재지","정보공개서 및 가맹계약서","재무자료·가맹점 현황과 해당 증빙","신규·변경 등 등록 유형"),"가맹사업거래 홈페이지에서 관할 및 등록 유형 확인. 가맹점주·일반 컨설턴트의 영업허가와 구별.",authorizationKind="가맹본부 정보공개"),
        BizIndustryPermitRule("crowd-broker","온라인소액투자중개업 등록","온라인을 통한 증권 모집·매출의 법정 소액투자중개","금융위원회","11601000069","B078",
            listOf("증권형 중개 실제 영업 여부","법인·자기자본 및 인력·전산설비 요건","사업계획 및 투자자 보호체계","금융투자업규정 별지 제3호의4 및 첨부자료"),"금융위 등록 안내 및 방문 접수 확인. 기부·후원·보상형 프로젝트나 자문 용역과 구별.",authorizationKind="영업"),
        BizIndustryPermitRule("art-service","미술서비스업 신고","미술진흥법상 신고 대상 미술서비스업","사업장 소재지 시·군·구","","B078",
            listOf("미술품 판매·대여·전시 등 실제 법정 사업 유형","공공기관 운영 등 적용 제외 조건","상호·대표자·영업장 소재지 및 업종","임차 등 사업장 사용권 및 해당 첨부자료"),"2026년 7월 26일 시행 신고 규정과 관할을 확인. 일반 전시장 설치·디자인·작가 개인 활동과 구별. 강남구 방문 안내 확인; 관할별 온라인 접수 미확인.","https://www.law.go.kr/lsLinkCommonInfo.do?lsJoLnkSeq=1034129883",authorizationKind="영업"),
        BizIndustryPermitRule("van-business","신용카드 등 부가통신업 등록","신용카드 거래 승인·중계 등 법정 부가통신업","금융위원회·금융감독원","","B078",
            listOf("실제 거래 승인·중계 수행 여부","법인·자본금 기준 및 소규모 예외 조건","전산시설·업무계획·보안요건","등록신청서 및 해당 첨부자료"),"여신전문금융업법 제27조의2 및 시행령 확인. 단순 단말기 임대·설치와 구별. 접수 방식 관할 확인.","https://www.law.go.kr/LSW/lsInfoP.do?ancYnChk=0&chrClsCd=010202&efYd=20251001&lsiSeq=277267&urlMode=lsInfoP",authorizationKind="영업"),
        BizIndustryPermitRule("card-terminal","신용카드 단말기 등록","법정 신용카드 단말기의 모델 등록","등록 위탁기관·여신금융협회","","B078",
            listOf("등록 주체(VAN 또는 해당 직접 가맹점)","단말기 모델·보안기준 및 등록 목록","신규 또는 변경 여부","제조·공급자와 등록 주체의 구분"),"등록 단말기 목록 확인. 최초 등록 경로는 기관 문의, 단순변경 공개 화면은 해당 변경에만 사용.","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?lsJoLnkSeq=1010161553",authorizationKind="제품·단말기"),
        BizIndustryPermitRule("moto-tuning","이륜자동차 튜닝 승인","승인 대상 이륜자동차 구조·장치 변경 행위","한국교통안전공단","","B078",
            listOf("차량 분류·차대번호 및 소유자","일상 수리인지 승인대상 구조·장치 변경인지","변경 전후 제원·도면 및 해당 증빙","현행 승인·검사 필요 여부와 신청 주체"),"공단 안내에 따라 사이버검사소에서 해당 차량 튜닝 승인 경로 확인. PC 이용 안내 기준이며 모바일 로그인·접수 미확인.","https://www.law.go.kr/flDownload.do?bylClsCd=110202&flSeq=158744071&gubun=#page=1",authorizationKind="개별 행위"),
        BizIndustryPermitRule("food-disposer-cert","주방용 오물분쇄기 제품 인증","고시상 허용되는 주방용 오물분쇄기 제품 인증","한국물기술인증원 등 지정 인증기관","","B078",
            listOf("제조·수입 또는 설치·수리 역할","제품 모델의 인증 및 전기안전인증 확인","일반 가정용 허용 조건 및 설치·사용 방법","인증 신청 주체·시험자료·최신 서식 확인"),"인증제품 목록과 현행 판매·사용금지 고시 확인. 일반 설치·수리업체에 인증 신청을 일괄 부여하지 않음.","https://www.law.go.kr/admRulLsInfoP.do?admRulSeq=2100000265840",authorizationKind="제품 인증")
    )
    fun rule(id:String)=rules.firstOrNull{it.id==id}
    fun validate(id:String,c:BizIndustryPermitCheck){
        val r=requireNotNull(rule(id))
        require(c.activity in activityStates&&BizCommon.validDate(c.checkedOn)&&c.notes.length<=300)
        require(c.checks.keys.all{it in r.fields}&&c.checks.values.all{it in fieldStates})
        val docs=BizPermitDocuments.guide(id)?.documents.orEmpty().associateBy{it.id}
        require(c.documentChecks.orEmpty().size<=100)
        require(c.documentChecks.orEmpty().all{(key,state)->key.matches(Regex("[a-zA-Z0-9_-]{1,50}"))&&state in fieldStates&&(docs[key]?.states?.contains(state)?:true)})
        require(c.activity=="실제 영업 해당"||(c.checks.isEmpty()&&c.documentChecks.orEmpty().isEmpty())){"해당 영업인지 먼저 확인하십시오."}
        require(c.activity!="해당 없음 확인"||c.notes.isNotBlank()){"해당 없음 확인 근거를 기록하십시오."}
    }
    fun validateNew(id:String,c:BizIndustryPermitCheck){
        validate(id,c)
        val keys=BizPermitDocuments.guide(id)?.documents.orEmpty().map{it.id}.toSet()
        require(c.documentChecks.orEmpty().keys.all{it in keys}){"현재 공식 첨부자료 목록과 일치하지 않습니다."}
    }
    fun update(ops:BizBusinessOps,id:String,c:BizIndustryPermitCheck,confirmed:Boolean):BizBusinessOps{
        require(confirmed);validateNew(id,c)
        return ops.copy(permitChecks=ops.permitChecks.orEmpty()+(id to c))
    }
    fun status(r:BizIndustryPermitRule,c:BizIndustryPermitCheck?):String{
        if(c==null||c.activity=="미확인")return "활동 확인 필요"
        if(c.activity=="해당 없음 확인")return "사용자 해당 없음 확인"
        val guide=BizPermitDocuments.guide(r.id)
        if(guide==null)return "공식 구비자료 세부 확인 필요"
        val docs=guide.documents
        if(guide.openQuestions!=null)return "공식 구비자료 일부 추가 확인 필요"
        return if(r.fields.all{c.checks[it] in fieldStates.drop(1)}&&docs.all{c.documentChecks.orEmpty()[it.id] in it.states.drop(1)})"자료 항목 대조 기록" else "추가 자료 확인 필요"
    }
    fun draft(r:BizIndustryPermitRule,c:BizIndustryPermitCheck):String{
        validate(r.id,c);require(c.activity=="실제 영업 해당")
        return buildString{
            appendLine("[인허가 준비 검토 문서 — 공식 신청서·허가증 아님]")
            appendLine(r.title+" / 확인일 "+c.checkedOn)
            appendLine("업무 구분: "+r.authorizationKind)
            appendLine("관할 후보: "+r.authority+" / "+r.activity)
            appendLine("공식 경로: "+r.url)
            appendLine(BizPermitRoutes.summary(r.id))
            r.fields.forEach{appendLine(it+": "+(c.checks[it]?:"미확인"))}
            val guide=BizPermitDocuments.guide(r.id)
            if(guide==null)appendLine("개별 공식 첨부자료 목록: 추가 조사 필요")
            else{
                appendLine("공식 첨부자료 공개 근거: "+guide.source+" / "+guide.asOf)
                appendLine(guide.note)
                guide.openQuestions?.let{appendLine("미확인 세부자료: "+it)}
                guide.additionalSources.forEach{appendLine("추가 공식 근거: "+it)}
                guide.documents.forEach{d->appendLine(d.label+" / "+d.title+" ("+d.condition+"): "+(c.documentChecks.orEmpty()[d.id]?:"미확인"))}
            }
            appendLine("사용자 확인 메모: "+c.notes)
            appendLine("실제 의무·공동이용·구비서류 및 신청 가능 여부는 공식 기관에서 재확인하십시오. 자동 접수 없음.")
        }
    }
    fun event(r:BizIndustryPermitRule,date:String,note:String,confirmed:Boolean):BizScheduleEvent{
        require(r in rules&&confirmed&&BizCommon.validDate(date)&&note.isNotBlank()&&note.length<=140)
        return BizScheduleEvent(id="permit-"+UUID.nameUUIDFromBytes((r.id+"|"+date).toByteArray(Charsets.UTF_8)),title=r.title+" 준비",category="행정",date=date,taskId=r.taskId,
            source="사용자가 확인한 인허가 준비 일정: "+note,sourceUrl=r.url,preparationDays=14)
    }
    fun source(url:String)=rules.any{it.url==url}
}
