package com.hitel.ssai.biz

import java.util.UUID

/** User-reviewed local table mapping. Never guesses a data value or converts two ambiguous headers. */
internal data class BizDatasetMappingProof(val sourceId:String,val sourceHash:String,val templateId:String,val columns:Map<String,String>)
internal data class BizDatasetColumn(val name:String,val required:Boolean=false,val aliases:List<String> = emptyList())
internal data class BizDatasetTemplate(val id:String,val name:String,val category:String,val fields:List<BizDatasetColumn>,
    val taskIds:List<String>,val guideUrl:String="")
internal object BizDatasetMapping{
    private fun f(name:String,required:Boolean=false,vararg aliases:String)=BizDatasetColumn(name,required,aliases.toList())
    val templates=listOf(
        BizDatasetTemplate("tax-ledger","매출·매입 거래표","세무",listOf(f("거래일",true,"작성일자","작성일","거래일자"),f("구분",true,"매출매입","매출·매입"),f("거래처",false,"상호","거래처명"),f("공급가액",true,"공급금액"),f("세액",true,"부가세","부가가치세"),f("합계",false,"합계금액","공급대가"),f("증빙",false,"승인번호","증빙번호")),listOf("B001","B006","B007","B013","B020")),
        BizDatasetTemplate("tax-payment","세금 고지·납부 대사표","세무",listOf(f("세목",true,"세금종류"),f("귀속기간",false,"과세기간","귀속연도"),f("납부기한",true,"납기일","납부일한"),f("고지금액",true,"납부할세액","고지세액"),f("납부금액",false,"납부세액"),f("납부일",false,"납부일자"),f("접수번호",false,"신고접수번호")),listOf("B019","B021","B029")),
        BizDatasetTemplate("worker","근로자 현황표","노무",listOf(f("직원 ID",true,"사번","직원번호","근로자ID"),f("성명",false,"근로자명","이름"),f("입사일",true,"입사일자","취득일"),f("직무",false,"직종","담당업무"),f("보수월액",false,"월보수액","보수월액금액"),f("비고")),listOf("B036","B037","B040","B043","B044","B045")),
        BizDatasetTemplate("payroll","급여 대사표","노무",listOf(f("직원 ID",true,"사번","직원번호"),f("귀속월",true,"급여월","급여년월"),f("지급일",false,"급여지급일"),f("기본급",true,"기본임금"),f("수당",false,"수당합계","제수당"),f("공제액",false,"공제합계","총공제액"),f("실지급액",false,"차인지급액","실수령액")),listOf("B032","B033","B042","B051","B052","B055")),
        BizDatasetTemplate("health-bill","건강보험 EDI 개인별 고지 대조표","노무",listOf(f("고지년월",true,"고지연월","고지월"),f("직원 ID",false,"사번","직원번호"),f("성명",false,"가입자명"),f("보수월액",true),f("고지보험료",true,"건강고지보험료"),f("요양고지보험료",false),f("정산보험료",false,"건강정산보험료"),f("고지보험료계(건강+요양)",false,"고지보험료계"),f("가입자 총 납부할보험료",false,"가입자총납부할보험료")),listOf("B038","B043","B044"),"https://edi.nhis.or.kr/webedi/file_sy/goji_sanchul.html"),
        BizDatasetTemplate("insurance-reconcile","보험료 급여·고지 대사표","노무",listOf(f("직원 ID",true,"사번","직원번호"),f("고지년월",true,"고지연월","고지월"),f("보험 종류",true,"보험"),f("급여 근로자부담액",true,"급여공제보험료"),f("장부 사업주부담액",true),f("고지 근로자부담액",true),f("고지 사업주부담액",true)),listOf("B038")),
        BizDatasetTemplate("contracts","계약·만료 관리표","법무",listOf(f("문서 종류",true,"계약종류","계약명"),f("상대방",false,"계약상대방","거래처"),f("체결일",false,"계약일","시작일"),f("만료일",true,"계약종료일","계약만료일","종료일"),f("비고")),listOf("B071","B072","B075")),
        BizDatasetTemplate("permits","인허가·유효기간표","행정",listOf(f("인허가명",true,"허가명","신고명","증명명"),f("기관",false,"발급기관","관할기관"),f("허가번호",false,"인허가번호","신고번호"),f("발급일",false,"등록일","허가일"),f("유효기간",true,"유효기간만료일","유효기간종료일","만료일"),f("비고")),listOf("B077","B078","B081","B092")),
        BizDatasetTemplate("hire","채용 일정표","구인",listOf(f("공고명",true,"채용공고명","모집명"),f("직무",false,"모집직종"),f("모집인원",false,"채용인원"),f("접수마감",true,"접수마감일","모집마감일","마감일"),f("면접일",false,"면접일자","면접예정일")),listOf("B094","B095","B100","B101")),
        BizDatasetTemplate("ads","광고 성과표","광고",listOf(f("플랫폼",true,"매체","광고매체"),f("캠페인",true,"캠페인명"),f("기간",false,"보고기간","조회기간"),f("광고비",true,"총비용","비용","소진액"),f("노출",false,"노출수"),f("클릭",false,"클릭수"),f("전환",false,"전환수")),listOf("B121","B125")),
        BizDatasetTemplate("safety","현장 점검·조치표","안전·보건관리",listOf(f("시설·공정",true,"시설명","공정명","작업장"),f("점검일",true,"점검일자","예정점검일"),f("위험요인",false,"유해위험요인","지적사항"),f("조치",false,"개선조치","조치내용"),f("담당자",false,"조치담당자")),listOf("B128","B129","B131","B153")),
        BizDatasetTemplate("shop","매장 운영 수입·지출표","매장 운영",listOf(f("항목",true,"거래항목","내역"),f("거래일",true,"일자","거래일자"),f("금액",true,"거래금액"),f("내용",false,"비고")),emptyList()),
        BizDatasetTemplate("payroll-calendar","급여 예정 일정표","노무",listOf(f("급여구분",true,"급여명"),f("급여예정일",true,"급여지급예정일"),f("보험납부기한",false,"보험료납부기한"),f("비고")),listOf("B033","B038")),
        BizDatasetTemplate("employee-calendar","직원별 확인 일정표","노무",listOf(f("직원 ID",true,"사번","직원번호"),f("계약종료예정일",false,"근로계약종료일"),f("연차정산예정일",false,"연차정산일"),f("퇴직정산예정일",false,"퇴직정산일"),f("일반검진예정일",false,"일반건강진단예정일"),f("특수검진예정일",false,"특수건강진단예정일"),f("안전교육예정일",false,"안전보건교육예정일")),listOf("B040","B035","B045","B142","B143","B135")),
        BizDatasetTemplate("support-calendar","지원사업 신청·정산 일정표","행정",listOf(f("지원사업명",true,"공고명","사업명"),f("기관",false,"주관기관"),f("신청마감일",true,"접수마감일"),f("보완마감일",false,"보완제출기한"),f("정산마감일",false,"정산기한"),f("공고주소",false,"공고URL"),f("비고")),emptyList()),
        BizDatasetTemplate("immigration-calendar","외국인 체류·민원 확인 일정표","행정",listOf(f("직원 별칭",true,"직원 ID","사번"),f("확인된 체류만료일",false,"체류만료일"),f("체류연장준비일"),f("방문예약확인일"),f("근무처변경준비일"),f("확인 근거",true,"근거"),f("비고")),listOf("B087","B089","B090")),
        BizDatasetTemplate("ad-calendar","광고 운영 일정표","광고",listOf(f("캠페인",true,"캠페인명"),f("광고종료예정일",true,"캠페인종료일"),f("성과검토예정일",false,"보고예정일"),f("비고")),emptyList()),
        BizDatasetTemplate("health-check-plan","직원 별칭 검진 준비표","노무",listOf(f("직원 ID",true,"직원 별칭","사번"),f("검진연도",true),f("일반검진대상 확인"),f("일반검진예정일"),f("특수검진예정일"),f("확인일",true,"조회일"),f("비고")),listOf("B142","B143"),BizSafetyPortal.healthGuide),
        BizDatasetTemplate("safety-provider","지정 전문기관 확인표","안전·보건관리",listOf(f("기관명",true),f("기관종류",true),f("업무가능범위"),f("소재지"),f("연락처"),f("확인일",true,"조회일"),f("비고")),listOf("B139","B140","B143"),BizSafetyPortal.directory),
        BizDatasetTemplate("safety-calendar","안전 개선·교육 일정표","안전·보건관리",listOf(f("시설·공정",true,"시설명","공정명"),f("개선조치기한",true,"개선완료예정일","조치기한"),f("교육예정일",false,"교육일정"),f("비고")),listOf("B131","B135")),
        BizDatasetTemplate("corp-registry","법인 등기사항 확인표","법무",listOf(f("법인명",true,"상호"),f("법인등록번호",true,"법인번호"),f("본점 주소",false,"본점"),f("대표자",false,"대표자명"),f("등기 목적",false,"목적"),f("임원임기만료일",false,"임기만료일"),f("발급일",false,"발급일자")),listOf("B057","B058","B059")),
        BizDatasetTemplate("building-register","건축물대장·인허가 대조표","행정",listOf(f("건축물 주소",true,"소재지","대지위치"),f("용도",true,"주용도","건축물용도"),f("대장구분",false,"건축물대장구분"),f("층",false,"해당층"),f("면적",false,"전유면적","연면적"),f("발급일",false,"발급일자")),listOf("B077","B078","B092")),
        BizDatasetTemplate("land-use","소재지 토지이용 규제 확인표","행정",listOf(f("소재지",true,"주소","지번"),f("용도지역·지구",false,"지역지구"),f("행위제한 확인",false,"행위제한"),f("확인일",true,"조회일"),f("비고")),listOf("B077","B084"),"https://www.eum.go.kr/web/am/visit.jsp"),
        BizDatasetTemplate("labor-dispute-calendar","노동분쟁 회신·심문 일정표","노무",listOf(f("사건 별칭",true,"사건관리명"),f("관할기관"),f("회신예정일"),f("심문예정일"),f("비고")),listOf("B046","B047","B048","B049","B050")),
        BizDatasetTemplate("tax-dispute-calendar","세무 불복 제출·보완 일정표","세무",listOf(f("사건 별칭",true,"사건관리명"),f("관할기관"),f("불복제출예정일",false,"제출예정일"),f("보완예정일"),f("비고")),listOf("B015")),
        BizDatasetTemplate("tax-audit-calendar","세무조사 통지·자료 준비 일정표","세무",listOf(f("조사 별칭",true),f("관할기관"),f("대상 세목"),f("대상 기간"),f("조사예정일"),f("소명자료제출예정일"),f("확인일",true,"조회일"),f("비고")),listOf("B014"),BizTaxAuditPortal.guide),
        BizDatasetTemplate("msds-supplier","공급자 MSDS 원문 대조표","안전·보건관리",listOf(f("제품명",true,"제품"),f("공급자",true,"제조사"),f("CAS번호"),f("개정일"),f("공급자원문확인상태",true),f("공정"),f("MSDS재확인예정일"),f("비고")),BizSafetyPortal.msdsIds.sorted(),BizSafetyPortal.msds),
        BizDatasetTemplate("mediation-calendar","임대차 분쟁조정 일정표","법무",listOf(f("사건 별칭",true),f("관할기관"),f("조정기일"),f("추가서류제출예정일"),f("확인일",true,"조회일"),f("비고")),BizAdministrativePortal.mediationIds.sorted(),BizAdministrativePortal.mediationGuide),
        BizDatasetTemplate("permit-procedure","민원 처리·보완 일정표","행정",listOf(f("민원명",true),f("처리기관"),f("접수번호"),f("처리상태"),f("민원보완확인기한"),f("증서수령예정일"),f("확인일",true,"조회일"),f("비고")),BizAdministrativePortal.adminIds.sorted(),BizAdministrativePortal.govGuide),
        BizDatasetTemplate("industry-supplement","추가 업종 분류표","공통",listOf(f("업종명",true,"서비스명"),f("분류그룹",false,"통합분류"),f("세부 영업",false,"세부업무"),f("출처 메모",false,"출처")),emptyList()),
        BizDatasetTemplate("registration-identity","사업자등록 내용 대조표","공통",listOf(f("사업자등록번호",true,"사업자번호"),f("등록상호",false,"상호","상호명","상호(법인명)"),f("등록업태",false,"업태"),f("등록종목",false,"종목"),f("등록업종코드",false,"업종코드"),f("확인일",false,"발급일","조회일")),listOf("B022"),"https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7779&mi=2443"),
        BizDatasetTemplate("identity","사업자 기본정보표","공통",listOf(f("사업자등록번호",true,"사업자번호"),f("법인등록번호",false,"법인번호"),f("대표자",false,"대표자명"),f("사업장 주소",false,"사업장소재지","소재지"),f("개업일",false,"개업연월일"),f("과세유형",false,"과세구분"),f("보험 사업장관리번호",false,"사업장관리번호")),listOf("B022","B039"))
    )
    private fun normalize(s:String)=s.trim().lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
    fun suggest(source:BizDataset,template:BizDatasetTemplate):Map<String,String>{
        val proposed=template.fields.mapNotNull{target->
            val aliases=(target.aliases+target.name).map(::normalize).toSet()
            val matches=source.columns.filter{normalize(it) in aliases}
            if(matches.size==1)target.name to matches.single() else null
        }
        val collisions=proposed.groupingBy{it.second}.eachCount()
        return proposed.filter{collisions[it.second]==1}.toMap()
    }
    fun validateSelection(source:BizDataset,template:BizDatasetTemplate,columns:Map<String,String>){
        require(source.mapping==null&&source.category==template.category&&template in templates){"원본 자료와 동일한 분야의 표준 양식을 선택하십시오."}
        require(columns.keys.all{key->template.fields.any{it.name==key}}&&columns.values.all{it in source.columns}){"연결 열이 잘못되었습니다."}
        require(columns.values.distinct().size==columns.size){"한 원본 열을 여러 항목에 연결하지 마십시오."}
        require(template.fields.filter{it.required}.all{it.name in columns}){"필수 연결 항목을 확인하십시오."}
    }
    fun mappedRows(source:BizDataset,template:BizDatasetTemplate,columns:Map<String,String>):List<List<String>>{
        validateSelection(source,template,columns)
        return source.rows.map{row->template.fields.map{field->columns[field.name]?.let{row[source.columns.indexOf(it)]}.orEmpty()}}
    }
    fun create(source:BizDataset,template:BizDatasetTemplate,columns:Map<String,String>,confirmed:Boolean):BizDataset{
        require(confirmed){"원본과 항목의 연결을 직접 확인하십시오."}
        val rows=mappedRows(source,template,columns)
        require(rows.any{row->row.any{it.isNotBlank()}}){"유효한 값이 없습니다."}
        val proof=BizDatasetMappingProof(source.id,BizCollection.hash(source),template.id,columns.toSortedMap())
        val id="mapped-"+UUID.nameUUIDFromBytes(BizCollection.hash(proof).toByteArray(Charsets.UTF_8))
        return BizDataset(id=id,name=(template.name+" / "+source.name).take(160),category=source.category,columns=template.fields.map{it.name},
            rows=rows,origin=source.origin,mapping=proof,documentOrigin=source.documentOrigin).also(BizOperations::validateDataset)
    }
    fun valid(mapped:BizDataset,all:List<BizDataset>):Boolean{
        val p=mapped.mapping?:return true
        val s=all.singleOrNull{it.id==p.sourceId&&it.mapping==null}?:return false
        val t=templates.singleOrNull{it.id==p.templateId}?:return false
        return runCatching{
            p.sourceHash==BizCollection.hash(s)&&mapped.columns==t.fields.map{it.name}&&mapped.category==s.category&&mapped.origin==s.origin&&
                mapped.documentOrigin==s.documentOrigin&&mapped.rows==mappedRows(s,t,p.columns)&&mapped.id=="mapped-"+UUID.nameUUIDFromBytes(BizCollection.hash(p).toByteArray(Charsets.UTF_8))
        }.getOrDefault(false)
    }
}
