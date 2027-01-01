package com.hitel.ssai.biz

import com.google.gson.JsonObject

internal data class BizHireRow(val code:String="",val stage:String="접수",val interviewDate:String="",val onboardingDate:String="")
internal data class BizHireData(val position:String="",val duties:String="",val rows:List<BizHireRow> = emptyList())
internal object BizHiring {
    val handlers=setOf("candidate_intake","candidate_summary","interview_pack","hire_decision_record","onboarding_pack")
    val stages=listOf("접수","면접 일정 확인","면접 실시 기록","사업주 결과 기록","입사 준비","종료")
    fun supports(t:BizTask,n:String)=t.domain=="구인"&&t.id!="B110"&&n in handlers&&n in t.allowed_tools
    fun enabled(t:BizTask)=handlers.any{supports(t,it)}
    fun check(d:BizHireData){
        require(d.rows.size<=100&&d.rows.map{it.code}.distinct().size==d.rows.size){"지원자 내부 코드 중복 또는 행 제한을 확인하세요."}
        require(d.rows.all{it.code.matches(Regex("A-[0-9]{1,6}"))&&it.stage in stages&&
            (it.interviewDate.isBlank()||BizCommon.validDate(it.interviewDate))&&
            (it.onboardingDate.isBlank()||BizCommon.validDate(it.onboardingDate))}){"내부 코드(A-숫자), 상태, 날짜 형식을 확인하세요."}
    }
    fun counts(d:BizHireData):Map<String,Any>{
        check(d);return mapOf("total" to d.rows.size,"stages" to stages.associateWith{s->d.rows.count{it.stage==s}},
            "interview_dates_recorded" to d.rows.count{it.interviewDate.isNotBlank()},"onboarding_dates_recorded" to d.rows.count{it.onboardingDate.isNotBlank()})
    }
    fun interview(d:BizHireData):String{
        require(d.position.isNotBlank()&&d.duties.isNotBlank()){"직무와 실제 업무가 필요합니다."}
        return """내부 면접 진행 안내(평가·합격 결정 없음)
직무: ${d.position}
실제 업무: ${d.duties}
공통 질문:
1. 이 직무와 관련하여 실제로 수행한 업무 사례와 본인의 역할을 설명해 주세요.
2. 설명한 담당 업무를 수행할 때 필요한 절차·도구를 어떻게 익히시겠습니까?
3. 업무 수행 중 예상되는 문제를 어떻게 확인하고 해결하시겠습니까?
4. 안내한 근무조건과 실제 업무에 대해 확인할 사항이 있습니까?
면접 시작 전 동일한 업무 설명과 질문 제공, 개인의 민감정보·직무 무관 정보 요구 금지, 결과는 사업주가 직접 검토."""
    }
    fun onboarding(d:BizHireData):String{
        require(d.position.isNotBlank()){"직무를 입력해 주세요."}
        return "입사 준비 체크리스트 — 검토용\n직무: "+d.position+
            "\n근무 시작일 확인\n확정 근무조건 및 근로계약 문안·서명 확인\n업무 안내와 필요한 장비·접근권한 준비\n사업장에 적용되는 신고·교육·보험 요건 별도 확인\n서류 및 처리 증빙 보관\n계약 체결·보험 신고·교육 이수 완료를 자동 확인하지 않음"
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        fun block(s:String)=Triple<String,String,Any?>("blocked",s,null)
        fun need(s:String)=Triple<String,String,Any?>("needs_input",s,null)
        fun out(s:String,v:Any)=Triple<String,String,Any?>("needs_review",s,v)
        if(!supports(t,n)||a.get("case_ref").asString!=r.id)return block("현재 채용 업무만 허용")
        val d=r.hireData?:return need("채용 기록을 먼저 입력하십시오.")
        fun arg(k:String)=a.get(k).asString
        fun refs(k:String)=a.getAsJsonArray(k).map{it.asString}==listOf(r.id)
        return try{when(n){
            "candidate_intake"->if(arg("job_ref")!=r.id||!refs("application_refs"))block("현재 업무의 사용자 접수 기록만 허용")else
                out("사용자 입력 접수 현황입니다. 실제 지원서를 수집하거나 개인별 내용을 조회하지 않았습니다.",counts(d))
            "candidate_summary"->if(arg("job_ref")!=r.id||!refs("candidate_refs"))block("현재 업무 집계만 허용")else
                out("채용 절차 단계의 건수 집계입니다. 지원자 평가·순위·추천·개인별 요약을 제공하지 않습니다.",counts(d))
            "interview_pack"->if(arg("job_ref")!=r.id||!refs("candidate_refs"))block("현재 직무·기록만 허용")else out("모든 지원자에게 공통으로 사용하는 면접 준비 초안입니다.",interview(d))
            "hire_decision_record"->if(arg("decision_ref")!=r.id||!refs("candidate_refs"))block("사용자가 기존에 기록한 진행상태 집계만 허용")else
                out("이미 사업주가 입력한 진행상태 집계입니다. AI가 합격·불합격을 결정하거나 기록을 변경하지 않습니다.",counts(d))
            "onboarding_pack"->if(arg("job_ref")!=r.id||arg("candidate_ref")!=r.id)block("개인별 지원자 참조는 제공하지 않습니다.")else
                out("개인정보 없는 직무별 일반 준비 문서입니다.",onboarding(d))
            else->block("미연동")
        }}catch(e:IllegalArgumentException){need(e.message?:"채용 기록 입력을 확인해 주세요.")}
    }
}
