package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.util.UUID

internal data class BizSafetyItem(
    val id:String=UUID.randomUUID().toString(),val area:String="",val question:String="",
    val status:String="미확인",val action:String="",val owner:String="",val due:String="",
    val severity:String="",val likelihood:String="",val verification:String="",val evidenceRef:String=""
)
internal data class BizSafetyData(val date:String="",val site:String="",val entries:List<BizSafetyItem> = emptyList())

/** Internal human observation register. Never declares statutory compliance or a safe workplace. */
internal object BizSafety {
    val handlers=setOf("site_plan","inspection_review","corrective_plan","corrective_verify","risk_assess","safety_metrics","field_record")
    val statuses=listOf("미확인","이상 없음 기록","개선필요","조치확인 기록")
    fun supports(task:BizTask,name:String)=task.domain=="안전·보건관리"&&name in handlers&&name in task.allowed_tools
    fun enabled(task:BizTask)=handlers.any{supports(task,it)}
    fun check(data:BizSafetyData,evidence:List<BizEvidence>,caseId:String){
        require(BizCommon.validDate(data.date)&&data.site.isNotBlank()){"현장과 날짜를 입력해 주세요."}
        require(data.entries.size in 1..100&&data.entries.map{it.id}.distinct().size==data.entries.size){"점검 항목은 1~100개까지 기록할 수 있습니다."}
        val refs=evidence.filter{it.caseId==caseId}.map{it.id}.toSet()
        for(e in data.entries){
            require(e.area.isNotBlank()&&e.question.isNotBlank()&&e.status in statuses){"위치·점검 항목·관찰 상태를 확인해 주세요."}
            require(e.due.isBlank()||BizCommon.validDate(e.due)){"조치 기한은 올바른 날짜이어야 합니다."}
            require(e.evidenceRef.isBlank()||e.evidenceRef in refs){"다른 업무 또는 삭제된 증빙 참조가 있습니다."}
            require(listOf(e.severity,e.likelihood).all{it.isBlank()||it in listOf("1","2","3","4","5")}){"위험도 입력은 1~5의 정수만 허용합니다."}
            if(e.status=="조치확인 기록")require(e.action.isNotBlank()&&e.verification.isNotBlank()&&e.evidenceRef.isNotBlank()){"조치확인에는 조치내용, 실제 확인 내용, 업무 증빙이 필요합니다."}
        }
    }
    private fun score(e:BizSafetyItem):Int?{
        val s=e.severity.toIntOrNull()?:return null;val l=e.likelihood.toIntOrNull()?:return null
        return if(s in 1..5&&l in 1..5)s*l else null
    }
    fun metrics(data:BizSafetyData):Map<String,Any>{
        val es=data.entries
        return mapOf("items" to es.size,"unobserved" to es.count{it.status=="미확인"},
            "no_issue_reported" to es.count{it.status=="이상 없음 기록"},"needs_action" to es.count{it.status=="개선필요"},
            "user_verification_recorded" to es.count{it.status=="조치확인 기록"},
            "action_details_missing" to es.count{it.status=="개선필요"&&(it.action.isBlank()||it.owner.isBlank()||it.due.isBlank())},
            "manual_scores_entered" to es.count{score(it)!=null})
    }
    fun report(data:BizSafetyData,context:BizContext,caseId:String):String{
        check(data,context.evidence,caseId)
        return buildString{
            appendLine("[사업장 내부 관찰·시정조치 기록 — 법정 점검 증명서 아님]")
            appendLine("현장: "+data.site+" / 기록일: "+data.date)
            data.entries.forEachIndexed{i,e->
                appendLine("${i+1}. ${e.area} / ${e.question}")
                appendLine("관찰 상태: "+e.status)
                if(e.action.isNotBlank())appendLine("조치: "+e.action)
                if(e.owner.isNotBlank()||e.due.isNotBlank())appendLine("담당 내부 코드: ${e.owner} / 기한: ${e.due}")
                score(e)?.let{appendLine("사용자 입력 심각도 ${e.severity} × 가능성 ${e.likelihood} = $it (내부 참고 산술값)")}
                if(e.verification.isNotBlank())appendLine("사용자 확인기록: "+e.verification)
                if(e.evidenceRef.isNotBlank())appendLine("첨부 ID: "+e.evidenceRef)
            }
            metrics(data).forEach{(k,v)->appendLine("$k: $v")}
            appendLine("현장 실측, 증빙 내용 진위, 법적 적합성, 전문검사, 위험 제거 및 교육 이수는 자동 확인하지 않았습니다.")
        }
    }
    fun invoke(task:BizTask,record:BizRecord,name:String,args:JsonObject,context:BizContext):Triple<String,String,Any?>{
        fun blocked(s:String)=Triple<String,String,Any?>("blocked",s,null)
        fun needs(s:String)=Triple<String,String,Any?>("needs_input",s,null)
        val data=record.safetyData?:return needs("현장 기록을 먼저 입력해 주세요.")
        fun arg(k:String)=args.get(k).asString
        fun ids(k:String)=args.getAsJsonArray(k).map{it.asString}
        fun refs(k:String)=ids(k)==listOf(record.id)
        if(!supports(task,name)||arg("case_ref")!=record.id)return blocked("현재 안전보건 업무의 기록만 허용")
        val valid=when(name){
            "site_plan"->arg("site_ref")==record.id&&arg("rule_set_ref")=="user_provided"&&arg("activity_kind")=="internal_observation"
            "inspection_review"->arg("plan_ref")==record.id&&refs("observation_refs")
            "corrective_plan"->refs("finding_refs")&&arg("assessment_ref")==record.id
            "corrective_verify"->arg("corrective_ref")==record.id&&refs("observation_refs")
            "risk_assess"->refs("hazard_refs")&&arg("rule_set_ref")=="user_provided"&&arg("method_ref")=="user_matrix_5x5"
            "safety_metrics"->arg("site_ref")==record.id&&arg("period")==data.date&&refs("record_refs")
            "field_record"->arg("record_kind")=="internal_observation"&&arg("actor_ref")=="user_recorded"&&arg("observed_at")==data.date&&
                ids("evidence_refs").distinct().size==ids("evidence_refs").size&&ids("evidence_refs").all{ref->context.evidence.any{it.caseId==record.id&&it.id==ref}}
            else->false
        }
        if(!valid)return blocked("선택 업무의 사용자 관찰기록·참조·내부 방식만 허용합니다.")
        return try {
            check(data,context.evidence,record.id)
            if(name=="risk_assess"&&data.entries.any{score(it)==null})return needs("각 항목의 사용자 확인 심각도와 가능성을 입력해 주세요.")
            Triple("needs_review","사용자 관찰기록의 내부 집계입니다. 법적 적합성, 안전 상태, 현장 조치 완료를 자동 인증하지 않습니다.",
                metrics(data)+mapOf("date" to data.date,"record_ref" to record.id))
        }catch(e:IllegalArgumentException){needs(e.message?:"현장 입력값을 확인해 주세요.")}
    }
}
