package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.security.MessageDigest

internal data class BizDossierData(val fields:Map<String,String> = emptyMap(),val evidence:Map<String,String> = emptyMap(),val confirmedDigest:String="",val registryPlan:BizRegistryPlan?=null)
internal object BizDossier {
    val handlers=setOf("registry_data","ad_partner_pack")
    private val registryIds=setOf("B056","B057","B058","B059","B060","B061","B062")
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}&&(t.id in registryIds||t.id=="B119")
    fun fields(t:BizTask):List<String> = if(t.id=="B119")listOf("상품 및 캠페인 목표","협찬 상대 표시명","합의한 제공물 및 게시 일정","합의 금액·지급 조건","사용권·기간·매체 범위","광고 표시 문안과 위치","게시 전 검토·변경·취소 조건") else t.inputs
    fun digest(data:BizDossierData):String{
        val canonical=Gson().toJson(if(data.registryPlan==null)listOf(data.fields.toSortedMap(),data.evidence.toSortedMap()) else listOf(data.fields.toSortedMap(),data.evidence.toSortedMap(),data.registryPlan))
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}
    }
    fun validate(t:BizTask,r:BizRecord,c:BizContext,d:BizDossierData):List<BizEvidence>{
        require(enabled(t)&&t.id==r.taskId){"업무 유형을 확인하십시오."}
        require(r.businessRef!=null&&r.businessRef==c.profile?.id){"연결 사업장을 확인하십시오."}
        require(d.fields.keys==fields(t).toSet()&&d.fields.values.all{it.isNotBlank()&&it.length<=4000}){"모든 자료 항목을 입력하십시오. 미확정 항목은 미확정 사유를 기재하십시오."}
        require(d.evidence.size in 1..5&&d.evidence.values.all{it.matches(Regex("[a-f0-9]{64}"))}){"검토할 증빙을 선택하십시오."}
        if(t.id in BizRegistryReconcile.tasks)BizRegistryReconcile.compute(t,r,c,requireNotNull(d.registryPlan){"업무별 변경 대조표를 입력하십시오."})
        return d.evidence.toSortedMap().map{(id,hash)->c.evidence.singleOrNull{it.caseId==r.id&&it.id==id&&it.sha256==hash}?:error("선택한 증빙이 삭제 또는 변경되었습니다.")}
    }
    fun confirmed(t:BizTask,r:BizRecord,c:BizContext,d:BizDossierData):List<BizEvidence>{
        val selected=validate(t,r,c,d)
        require(d.confirmedDigest==digest(d)){"입력 또는 증빙이 변경되어 재확인이 필요합니다."}
        return selected
    }
    fun export(t:BizTask,r:BizRecord,c:BizContext,d:BizDossierData):String{
        val selected=confirmed(t,r,c,d)
        return Gson().toJson(mapOf("schema" to "ssai-dossier-review-v1","task_id" to t.id,"task_name" to t.name,
            "case_id" to r.id,"business_ref" to r.businessRef,"user_recorded_fields" to d.fields,
            "attachments" to selected.map{mapOf("ref" to it.id,"label" to it.label,"sha256" to it.sha256)},
            "registry_plan" to d.registryPlan,"registry_reconciliation" to d.registryPlan?.let{BizRegistryReconcile.compute(t,r,c,it)},
            "user_confirmed_input_digest" to d.confirmedDigest,"official_submission" to false,
            "legal_requirements_verified" to false,"contract_execution_verified" to false))
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무의 기록·선택한 증빙만 허용합니다.",null)
        if(!enabled(t)||t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return blocked()
        val d=r.dossierData?:return Triple("needs_input","검토 자료를 먼저 작성하고 확인하십시오.",null)
        return runCatching{
            val selected=confirmed(t,r,c,d)
            val valid=when(n){
                "registry_data"->a.get("corporation_ref").asString==r.businessRef&&a.get("change_kind").asString==t.id&&a.get("rule_set_ref").asString==BizTools.researchRuleRef&&
                    a.getAsJsonArray("evidence_refs").map{it.asString}.let{it.size==selected.size&&it.toSet()==selected.map{e->e.id}.toSet()}
                "ad_partner_pack"->a.get("partner_ref").asString==r.id&&a.get("brief_ref").asString==r.id&&a.get("contract_ref").asString in selected.map{it.id}
                else->false
            }
            if(!valid)return blocked()
            Triple<String,String,Any?>("needs_review","사용자가 확인한 내부 검토 자료입니다. 신청·계약 체결·광고 표시 적합성을 확인한 것은 아닙니다.",
                mapOf("field_count" to d.fields.size,"attachment_count" to selected.size,"input_confirmed" to true,"submitted" to false,"legal_requirements_verified" to false) + (if(n=="registry_data")BizRegistryReconcile.compute(t,r,c,requireNotNull(d.registryPlan)).filterKeys{it !in setOf("added_keys","removed_keys","changed_keys")} else emptyMap()))
        }.getOrElse{Triple("needs_input",it.message?:"검토 자료를 확인하십시오.",null)}
    }
}
