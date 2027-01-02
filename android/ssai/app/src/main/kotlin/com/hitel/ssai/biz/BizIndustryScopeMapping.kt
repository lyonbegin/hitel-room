package com.hitel.ssai.biz

/** Source ID crosswalk for reviewed service boundaries, not declarations of exemption.
 * The cited statutes/guides support scope checks, not a universal absence of sector permits. */
internal data class BizPermitScope(val kind:String,val note:String,val source:String)
internal object BizIndustryScopeMapping{
    private val records:Map<String,BizPermitScope> = buildMap {
        fun add(ids:String,scope:BizPermitScope){
            ids.split(" ").filter{it.isNotBlank()}.forEach{require(put(it,scope)==null){"Duplicate scope ID: "+it}}
        }
        add("KMG-0158 KMG-0159 KMG-0160 KMG-0161 KMG-0162 KMG-0163 KMG-0164 KMG-0166 KMG-0167 KMG-0169 KMG-0182 KMG-0183 KMG-0204 KMG-0205 KMG-0206 KMG-0207 KMG-0209 KMG-0210 SMG-0791 SMG-0797 SMG-0798 SMG-0799 SMG-0800 SMG-0801",
            BizPermitScope("scope","고객사 웹·앱의 기획·구축·수정·납품인지, 자신의 온라인 서비스 운영인지 먼저 확인. 후자라면 부가통신·통신판매·위치정보 서비스 해당 여부를 별도 검토. 사업자등록과 인허가는 별개.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
        add("KMG-0173 KMG-0174 KMG-0176 KMG-0177 KMG-0179 KMG-0200 KMG-0211 KMG-0212 KMG-0213 KMG-0214 SMG-0790 SMG-0792 SMG-0794 SMG-0796",
            BizPermitScope("scope","소프트웨어·기기 지원 용역과 자체 제품 제조·서비스 운영을 구별. 직접 온라인 판매·정보통신공사·규제대상 기기 제조라면 해당 인허가·제품 인증을 별도 검토.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
        add("KMG-0171 KMG-0175 KMG-0195 KMG-0196 KMG-0197 KMG-0198 KMG-0199 KMG-0208 SMG-0795",
            BizPermitScope("scope","자료 처리·보안·분석 수탁인지, 개인정보를 직접 수집·판매·제공하는 사업자인지 확인. 개인정보 처리·업무위탁의 근거 및 제한을 검토. 자체 규제서비스 운영 시 인허가 재조사.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1034265371"))
        add("KMG-0186 KMG-0187 KMG-0188 KMG-0189 KMG-0190 KMG-0192 KMG-0193 KMG-0194 KMG-0346 KMG-0359 KMG-0403 KMG-0434 KMG-0460 KMG-0465",
            BizPermitScope("scope","AI 개발·컨설팅·생성 결과물 용역인지 자체 AI 서비스를 제공하는지 구별. 생성형·고영향 AI 등 해당 법정 의무, 개인정보·권리 및 의료·금융 등 규제업무 결합 여부 확인.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1031810715"))
        add("KMG-0304 KMG-0305 KMG-0306 KMG-0307 KMG-0309 KMG-0311 KMG-0312 KMG-0315 KMG-0316 KMG-0317 KMG-0318 KMG-0319 KMG-0322 KMG-0323 KMG-0325 KMG-0326 KMG-0327 KMG-0328 KMG-0329 KMG-0330 KMG-0331 KMG-0332 KMG-0333 KMG-0334 KMG-0335 KMG-0336 KMG-0337 KMG-0338 KMG-0350 KMG-0351 KMG-0352 KMG-0353 KMG-0354 KMG-0355 KMG-0356 KMG-0360 KMG-0361 KMG-0422 KMG-0423 KMG-0424 KMG-0425 KMG-0426 KMG-0427 KMG-0428 KMG-0432 KMG-0450 SMG-0766 SMG-0768 SMG-0771 SMG-0772 SMG-0774 SMG-0775 SMG-0777 SMG-0778 SMG-0779 SMG-0782 SMG-0784 SMG-0785 SMG-0788 SMG-0789",
            BizPermitScope("scope","그래픽·영상·문서 결과물 제작 또는 편집 용역 범위인지 확인. 제3자 저작물·폰트 등 이용 권리를 확보하고 직접 인쇄·출판·게임 배급·옥외광고·제품 제조 등으로 확장하면 해당 영업을 별도 검토.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1035513297"))
        add("KMG-0170 KMG-0320 KMG-0321 KMG-0324 KMG-0362 KMG-0363 KMG-0364 KMG-0365 KMG-0366 KMG-0367 KMG-0368 KMG-0369 KMG-0370 KMG-0371 KMG-0372 KMG-0377 KMG-0378 KMG-0379 KMG-0380 KMG-0382 KMG-0386 KMG-0387 KMG-0388 KMG-0389 KMG-0390 KMG-0391 KMG-0392 KMG-0394 KMG-0395 KMG-0396 KMG-0397 KMG-0398 KMG-0399 KMG-0400 KMG-0401 KMG-0402 KMG-0405 KMG-0406 KMG-0407 KMG-0409 SMG-0770 SMG-0773 SMG-0780",
            BizPermitScope("scope","광고 디자인·대행·홍보 컨설팅인지 실제 판매자 또는 광고매체 운영자인지 확인. 광고 내용·협찬 표기·업종별 광고 제한 검토. 직접 옥외광고 또는 소비자 판매를 하면 그 영업의 신고를 별도로 검토.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1026818965"))
        add("KMG-0384 KMG-0385",
            BizPermitScope("scope","광고성 메시지 발송·고객 DB 확보 및 관리에서 개인정보 처리 근거, 수신 동의·거부 등 전송 요건 확인. 광고주 대행인지 직접 데이터 판매·플랫폼 운영인지 구별.","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1029563507"))
        add("KMG-0339 KMG-0340 KMG-0341 KMG-0467 KMG-0468 KMG-0469 KMG-0470 KMG-0471 KMG-0472 KMG-0473 SMG-0783 SMG-0786 SMG-0787 SMG-0552",
            BizPermitScope("scope","설계·시제품 납품인지 실제 제품의 제조·수입·유통인지 확인. 제품 품목·전기/생활/어린이제품 여부에 따라 안전인증·확인 등 제품별 규제를 조사. 일반적인 제조업 면제로 단정하지 않음.","https://www.kats.go.kr/content.do?cmsid=50"))
        add("KMG-0343 KMG-0344 SMG-0564 SMG-0586 SMG-0599 SMG-0600 SMG-0601 SMG-0602 SMG-0604 SMG-0581 SMG-0757 SMG-0763 DGN-0022 DGN-0023 DGN-0024",
            BizPermitScope("scope","단순 자문·이동식 조립·설치·보수인지 실제 건설공사 수급·시공인지 확인. 구조·용도·전기 등 별도 규제 작업과 경미한 공사 기준을 구별.","https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1035729103"))
        add("KMG-0218 KMG-0219 KMG-0220 KMG-0221 KMG-0223 KMG-0224 KMG-0419 KMG-0420 KMG-0436 KMG-0437 KMG-0438 KMG-0439 KMG-0440 KMG-0444 KMG-0445 KMG-0446 KMG-0447 KMG-0448 KMG-0453",
            BizPermitScope("scope","촬영·출연·진행·편집 등 용역의 실제 역할을 확인. 공연장 운영, 음반/비디오 제작·배급업, 직접 식품 제공이나 드론 촬영 등은 각각 별도 인허가 검토. 초상권·콘텐츠 이용권도 확인.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1035513297"))
        add("KMG-0454 KMG-0455 KMG-0456 KMG-0457 KMG-0458 KMG-0461 KMG-0462 KMG-0463 KMG-0464",
            BizPermitScope("scope","일반 번역·통역·감수 용역과 법정 행정사 업무, 공증 및 다른 전문직 업무를 구별. 행정기관 업무 관련 번역·대행에 해당하면 행정사 자격·업무신고 조건 별도 검토.","https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=13110000052"))
        add("KMG-0505 KMG-0506 KMG-0507 KMG-0508 KMG-0509 KMG-0510 KMG-0511 KMG-0512 KMG-0513 KMG-0514 KMG-0515",
            BizPermitScope("scope","운세·작명·상담 정보 서비스인지 실제 의료·금융투자·법률 등 규제 전문업무를 제공하는지 확인. 직접 유료 온라인 판매를 운영하면 통신판매업 및 면제 조건 별도 검토.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
        add("KMG-0517 KMG-0518 KMG-0519 KMG-0520 KMG-0521 NVR-0271",
            BizPermitScope("scope","비의료적 상담·코칭과 의료적 진단·치료 등 의료행위, 법정 자격이 필요한 상담업무를 구별. 실제 프로그램·대상과 의료기관 운영 여부를 확인. 이 분류로 의료행위가 허용되지 않음.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1031169459"))
        add("SMG-0094 SMG-0095 SMG-0096 SMG-0097 SMG-0098 SMG-0099 SMG-0100 SMG-0101 SMG-0102 SMG-0103 SMG-0116 SMG-0117 SMG-0118 SMG-0119 SMG-0120 SMG-0121 SMG-0122 SMG-0123 SMG-0124 SMG-0125 SMG-0126 SMG-0127 DGN-0004 DGN-0005 DGN-0006 DGN-0007 DGN-0008 DGN-0009 DGN-0013",
            BizPermitScope("scope","개별 가정·제품 청소 및 점검인지, 공중이 이용하는 건축물의 위생관리 대행 또는 법정 소독업·저수조청소업인지 확인. 시공·폐기물 운반 포함 시 관련 등록을 별도 검토. 제품 청소는 세탁업으로 자동 분류하지 않음.","https://www.easylaw.go.kr/CSP/csp1/lifeLawDetail/getLifeLawDetail.do?csmfldSeq=1451&itrfldNo=2&itritmNo=1&itrrlNo=1"))
        add("SMG-0729 SMG-0730 SMG-0731 SMG-0732 SMG-0734 SMG-0740 SMG-0745 SMG-0746 SMG-0749 SMG-0752 DGN-0016 DGN-0018",
            BizPermitScope("scope","제품 설치·수리와 등록이 필요한 전기설비·정보통신·건설공사를 구별. 경미한 전기공사 예외 및 실제 설비 시공 범위 확인. 제품 제조·수입을 하는 경우 안전인증도 검토.","https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1033916399"))
        add("SMG-0565 SMG-0566 SMG-0821 SMG-0822 SMG-0824 SMG-0825 SMG-0826 SMG-0827 SMG-0828 SMG-0830 SMG-0831 SMG-0832 SMG-0833 SMG-0834 SMG-0835",
            BizPermitScope("scope","일반 물품·장비의 임대인지, 직접 제조·수입·판매 또는 규제되는 운송·건설기계·시설 운영 영업을 수행하는지 확인. 품목별 안전기준 및 실제 온라인 판매의 통신판매 조건을 검토.","https://www.kats.go.kr/content.do?cmsid=50"))
        add("SMG-0733 SMG-0736 SMG-0747",
            BizPermitScope("customer","상품 구매를 원하는 고객의 활동인지 구입 대행·직접 판매를 영업하는 사업자인지 확인. 고객 요청만으로 판매업 신고를 부여하지 않고 사업자 역할과 품목에 따른 규제 여부를 별도 확인.","https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7778&mi=2444"))
        add("SMG-0148 SMG-0149",
            BizPermitScope("scope","이륜자동차 정비·튜닝의 실제 작업과 해당 차량 분류를 확인. 자동차관리법상 자동차정비업과 이륜자동차 튜닝 승인 관련 요건의 적용 범위를 관할에 추가 확인해야 하며, 자동차정비 등록을 일괄 적용하지 않음.","https://www.law.go.kr/LSW/lsInfoP.do?ancYnChk=0&chrClsCd=010202&efYd=20261002&lsiSeq=290737&urlMode=lsInfoP"))
        add("SMG-0133",
            BizPermitScope("unresolved","조류 차단·시설 설치인지 실제 포획·방제 영업인지 확인. 야생동물 관련 법정 허가와 건축·설치 조건은 대상 종과 방법에 따라 별도 조사. 단순 소독업으로 판정하지 않음.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
        add("SMG-0743 SMG-0804 SMG-0805 SMG-0806 SMG-0807 SMG-0808 SMG-0809 SMG-0810",
            BizPermitScope("scope","일반 자문·상담인지 실제 인허가 대상 직역 업무, 투자중개·유료직업소개·가맹본부 운영·통신사업 등을 영위하는지 확인. 실제 대상 사업의 자격·등록 요건을 추가 조사.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
        add("KMG-0225 KMG-0516",
            BizPermitScope("unresolved","항목의 명칭만으로 실제 영업을 알 수 없음. 제공하는 구체적 서비스·상품·시설 및 법정 업종을 직접 확인한 뒤 인허가 조사. 인허가 불필요로 처리하지 않음.","https://m.easylaw.go.kr/MOB/CsmInfoRetrieve.laf?ccfNo=5&cciNo=1&cnpClsNo=1&csmSeq=736"))
    }
    fun scope(entry:BizIndustryEntry):BizPermitScope?=if(entry.selectable)records[entry.id] else null
    fun ids()=records.keys
}
