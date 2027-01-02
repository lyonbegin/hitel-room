package com.hitel.ssai.biz

import com.google.gson.JsonObject

/** Task-specific internal preparation, not a court filing or issued certificate. */
internal data class BizLegalPreparationData(
    val businessRef:String="",val fields:Map<String,String> = emptyMap(),
    val evidence:Map<String,String> = emptyMap(),val confirmedDigest:String=""
)
internal data class BizLegalPrepSpec(val title:String,val fields:List<String>,val source:String,val evidenceRequired:Boolean=true)
internal object BizLegalPreparation {
    private val specs=mapOf(
        "B046" to BizLegalPrepSpec("임금 관련 진정·의견 검토안",listOf("작성자 지위(근로자/사업주)","근로기간 및 계약 조건","지급 기일 및 임금 항목","확인 지급액·미지급 주장액","당사자 주장 및 다툼","통지·조사 일정","요청 또는 의견"),"https://labor.moel.go.kr/minwonApply/minwonFormat.do?searchVal=SN001"),
        "B066" to BizLegalPrepSpec("지급명령 신청 검토안",listOf("채권자·채무자 구분 및 주소 확보 상태","관할 후보 및 확인 근거","청구 취지(요청 내용)","청구 원인(계약·이행·불이행 사실)","확인 원금·이자 산출 및 기준일","송달 주소 확인 상태","첨부 및 추가 검토 사항"),"https://www.easylaw.go.kr/CSA/template/hwp/csm/568/3-3-2-8/parsed/content.view.html"),
        "B068" to BizLegalPrepSpec("부동산 강제경매 신청 검토안",listOf("채권자·채무자 및 관할 후보","부동산 표시 확보 상태","집행권원 종류·정본 확보 상태","송달·집행문·조건 성취 확인 상태","채권 원금·이자·비용 잔액 기준일","등기사항증명서 확인","예납·첨부·추가 검토 사항"),"https://ecfs.scourt.go.kr/psp/index.on?m=PSPA18M01"),
        "B070" to BizLegalPrepSpec("개인회생·파산 자료 검토안",listOf("희망 절차(회생/파산/미결정)","채권자 목록 확보 상태 및 합계","재산 목록 및 확인 기준일","월 수입·지출 목록","부양·생활비 관련 증빙 확보 상태","기존 거래·처분·신청 이력","첨부 및 미확인 자료"),"https://slb.scourt.go.kr/rel/information/qna/practice_rule.pdf?v=20260407#page=228"),
        "B071" to BizLegalPrepSpec("상가 차임 연체 관련 통지 검토안",listOf("계약 당사자 구분·목적물 확인 상태","임대차 기간 및 차임 약정","기별 납입·연체 내역 및 기준일","입금·보증금·정산 관련 다툼","이전 통지와 도달 기록","요청 사항 및 희망 통지 문안","법적 요건 별도 검토 사항"),"https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1033113827"),
        "B072" to BizLegalPrepSpec("상가 임대차 갱신 관련 통지 검토안",listOf("계약 종류·당사자 및 목적물 확인 상태","최초 계약·현재 계약의 기간","갱신 이력 및 요구 접수일","거절 주장 사실 및 근거 자료","통지·도달 기록 및 예정일","요청 사항 및 희망 통지 문안","법적 요건 별도 검토 사항"),"https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1031458337"),
        "B073" to BizLegalPrepSpec("상가 권리금 회수 관련 사실 검토안",listOf("계약 당사자 및 목적물 확인 상태","기존 임대차 기간과 종료 예정일","권리금 제안·계약 및 산정 자료","신규 임차인 제안·협의 사실","임대인 응답과 거절 주장·근거","증거 목록 및 날짜","요청 사항 및 별도 검토 사항"),BizAdministrativePortal.mediationGuide),
        "B074" to BizLegalPrepSpec("상가 원상복구 범위 관련 사실 검토안",listOf("계약 당사자 및 목적물 확인 상태","약정 내용과 원상복구 특약","입점 당시 상태 및 사진","시설 변경 내역과 합의 기록","퇴거 상태·사진·견적","당사자 주장·협의 이력","요청 사항 및 별도 검토 사항"),BizAdministrativePortal.mediationGuide),
        "B022" to BizLegalPrepSpec("사업자등록증명 발급 준비표",listOf("사업자등록번호 보유·대조 상태","발급 언어","발급 용도","제출처","수령 방법","본인 인증 가능 여부"),"https://www.gov.kr/mw/AA020InfoCappView.do?CappBizCD=12100000016&tp_seq=01",false),
        "B039" to BizLegalPrepSpec("사업장 보험 증명 발급 준비표",listOf("사업장관리번호 보유·대조 상태","요청한 증명 종류(가입/납부/완납 등)","보험 종류 및 해당 기간","발급 용도·제출처","수령 방법","사업장 인증·발급기관 확인 상태"),"https://si4n.nhis.or.kr/jpca/JpCab00105.do",false)
    )
    fun spec(id:String)=specs[id]
    fun supports(t:BizTask,n:String)=n in t.allowed_tools&&when(n){
        "legal_document_data"->t.id in specs&&t.id !in setOf("B022","B039")
        "tax_return_data"->t.id=="B022"
        "insurance_data"->t.id=="B039"
        else->false
    }
    fun digest(r:BizRecord,d:BizLegalPreparationData)=BizCollection.hash(listOf(r.id,r.taskId,d.businessRef,d.fields.toSortedMap(),d.evidence.toSortedMap()))
    fun missing(t:BizTask,d:BizLegalPreparationData)=spec(t.id)?.fields.orEmpty().filter{d.fields[it].isNullOrBlank()}
    fun validate(t:BizTask,r:BizRecord,c:BizContext,d:BizLegalPreparationData){
        val s=spec(t.id)?:error("지원 업무 아님")
        require(t.id==r.taskId&&r.businessRef!=null&&r.businessRef==c.profile?.id&&d.businessRef==r.businessRef){"사업장 및 업무 확인 필요"}
        require(d.fields.keys==s.fields.toSet()&&missing(t,d).isEmpty()&&d.fields.values.all{it.length<=3000}){"검토 후보 항목을 채우십시오."}
        require(d.evidence.size<=5&&(!s.evidenceRequired||d.evidence.isNotEmpty())){"현재 업무의 증빙을 선택하십시오."}
        require(d.evidence.all{(id,hash)->hash.matches(Regex("[0-9a-f]{64}"))&&c.evidence.any{it.caseId==r.id&&it.id==id&&it.sha256==hash}}){"연결 증빙이 삭제 또는 변경되었습니다."}
    }
    fun acknowledge(t:BizTask,r:BizRecord,c:BizContext,d:BizLegalPreparationData):BizLegalPreparationData{
        validate(t,r,c,d);return d.copy(confirmedDigest=digest(r,d))
    }
    fun verified(t:BizTask,r:BizRecord,c:BizContext,d:BizLegalPreparationData){
        validate(t,r,c,d);require(d.confirmedDigest==digest(r,d)){"현재 입력값을 다시 확인하십시오."}
    }
    fun draft(t:BizTask,r:BizRecord,c:BizContext,d:BizLegalPreparationData):String{
        verified(t,r,c,d);val s=spec(t.id)!!
        return buildString{
            appendLine("[내부 검토안 — 공식 신청서·증명서·접수증이 아님]")
            appendLine(s.title);appendLine("공식 안내: "+s.source)
            s.fields.forEach{f->appendLine("\n"+f);appendLine(d.fields.getValue(f))}
            appendLine("\n첨부 목록")
            d.evidence.toSortedMap().forEach{(id,hash)->val e=c.evidence.first{it.id==id&&it.caseId==r.id};appendLine(e.label+" / SHA-256 "+hash)}
            appendLine("\n실제 당사자 표시, 제출 관할·권한, 신청 자격, 기간, 금액, 증빙 진위 및 제출 형식은 공식 경로에서 별도 확인하십시오.")
            if(t.id=="B070")appendLine("회생과 파산은 절차가 다릅니다. 이 검토안은 어느 절차가 적합한지 결정하지 않습니다.")
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||!supports(t,n)||a.get("case_ref")?.asString!=r.id)return Triple("blocked","현재 업무만 허용합니다.",null)
        val valid=when(n){
            "legal_document_data"->a.get("facts_ref")?.asString==r.id&&a.get("document_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            "insurance_data"->a.get("worker_data_ref")?.asString==r.id&&a.get("event_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            "tax_return_data"->a.get("tax_kind")?.asString==t.id&&a.get("calculation_ref")?.asString=="none"&&a.getAsJsonArray("record_refs").map{it.asString}==listOf(r.id)
            else->false
        }
        if(!valid)return Triple("blocked","현재 업무의 사용자 확인 자료만 허용합니다.",null)
        val d=r.legalPreparation?:return Triple("needs_input","검토안을 기기에서 먼저 작성하십시오.",null)
        return runCatching{
            verified(t,r,c,d)
            Triple<String,String,Any?>("needs_review","사용자 확인된 내부 문서 입력안입니다. 원문·개인정보·법적 결론을 반환하지 않습니다.",mapOf("task_id" to t.id,"reviewed_fields" to d.fields.size,"attachment_count" to d.evidence.size,"official_submission_format" to false,"issued" to false,"submitted" to false,"legal_requirements_verified" to false))
        }.getOrElse{Triple("needs_input",it.message?:"확인 자료 필요",null)}
    }
}
