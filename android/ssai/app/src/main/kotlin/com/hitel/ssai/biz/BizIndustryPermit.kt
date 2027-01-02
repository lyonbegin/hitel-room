package com.hitel.ssai.biz

import java.util.UUID

/** Publicly documented permit-preparation routes; actual activity and authority decide applicability. */
internal data class BizIndustryPermitRule(val id:String,val title:String,val activity:String,val authority:String,val serviceCode:String,
    val taskId:String,val fields:List<String>,val route:String,val officialUrl:String?=null){
    val url get()=officialUrl?:"https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD="+serviceCode
}
internal data class BizIndustryPermitCheck(val activity:String="미확인",val checks:Map<String,String> = emptyMap(),
    val checkedOn:String="",val notes:String="")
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
            listOf("건축물 관리자 및 해체 범위","해체계획서와 검토·감리 대상","건축물 규모·입지 및 신고 가능 여부","착공 전 선행 조건"),"건축물 소유·관리자 기준의 행위별 민원. 세움터 또는 공식 관할 경로 확인 → 실제 허가 전 해체 금지."),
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
        BizIndustryPermitRule("waste","폐기물처리업 허가","폐기물 수집·운반·처분·재활용업 허가 대상","시·도 또는 환경청","14800000196","B078",
            listOf("처리업 세부 유형 및 변경 여부","시설·장비·처리 또는 운반계획","기술능력 및 자격 자료","보관용량·공정도·환경 관련 조건","변경허가의 기존 허가 및 변경 자료"),"폐기물 유형·관할 확인 → 선행 사업계획 검토 → 정부24가 안내하는 공식 접수 경로 확인.")
    )
    fun rule(id:String)=rules.firstOrNull{it.id==id}
    fun validate(id:String,c:BizIndustryPermitCheck){
        val r=requireNotNull(rule(id))
        require(c.activity in activityStates&&BizCommon.validDate(c.checkedOn)&&c.notes.length<=300)
        require(c.checks.keys.all{it in r.fields}&&c.checks.values.all{it in fieldStates})
        require(c.activity=="실제 영업 해당"||c.checks.isEmpty()){"해당 영업인지 먼저 확인하십시오."}
        require(c.activity!="해당 없음 확인"||c.notes.isNotBlank()){"해당 없음 확인 근거를 기록하십시오."}
    }
    fun update(ops:BizBusinessOps,id:String,c:BizIndustryPermitCheck,confirmed:Boolean):BizBusinessOps{
        require(confirmed);validate(id,c)
        return ops.copy(permitChecks=ops.permitChecks.orEmpty()+(id to c))
    }
    fun status(r:BizIndustryPermitRule,c:BizIndustryPermitCheck?):String{
        if(c==null||c.activity=="미확인")return "활동 확인 필요"
        if(c.activity=="해당 없음 확인")return "사용자 해당 없음 확인"
        return if(r.fields.all{c.checks[it] in fieldStates.drop(1)})"자료 항목 대조 기록" else "추가 자료 확인 필요"
    }
    fun draft(r:BizIndustryPermitRule,c:BizIndustryPermitCheck):String{
        validate(r.id,c);require(c.activity=="실제 영업 해당")
        return buildString{
            appendLine("[인허가 준비 검토 문서 — 공식 신청서·허가증 아님]")
            appendLine(r.title+" / 확인일 "+c.checkedOn)
            appendLine("관할 후보: "+r.authority+" / "+r.activity)
            appendLine("공식 경로: "+r.url)
            r.fields.forEach{appendLine(it+": "+(c.checks[it]?:"미확인"))}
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
