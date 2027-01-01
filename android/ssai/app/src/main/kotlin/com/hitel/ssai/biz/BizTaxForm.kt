package com.hitel.ssai.biz

import com.google.gson.JsonObject

/** Non-VAT calculation is not implemented here. Only source-derived local form preparation. */
internal object BizTaxForm {
    val taskIds=setOf("B003","B004","B005","B008","B009","B010","B011","B017","B025","B026","B027","B031")
    fun supports(t:BizTask,n:String)=n=="tax_return_data"&&t.id in taskIds&&n in t.allowed_tools
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||!supports(t,"tax_return_data")||a.get("case_ref")?.asString!=r.id||
            a.get("tax_kind")?.asString!=t.id||a.get("calculation_ref")?.asString!="none"||
            a.getAsJsonArray("record_refs").map{it.asString}!=listOf(r.id))
            return Triple("blocked","현재 업무의 조사 서식과 사용자 입력 기록만 허용합니다. 세액 계산 결과는 아직 지원하지 않습니다.",null)
        val forms=c.formSpecs
        if(forms.isEmpty())return Triple("needs_input","연결된 조사 서식이 없거나 읽지 못했습니다.",null)
        return runCatching{
            val summaries=forms.map{BizFormOperations.fieldSummary(it,r.formInputs.orEmpty())}
            Triple<String,String,Any?>("needs_review","조사 서식의 입력 준비 상태입니다. 계산 완료·공제 적격·현행 신고서 형식이나 접수 가능 여부를 검증하지 않았습니다.",
                mapOf("task_id" to t.id,"related_forms" to summaries,"missing_candidate_fields" to BizTools.missing(t,r),
                    "calculation_verified" to false,"official_payload_generated" to false,"submitted" to false))
        }.getOrElse{Triple("blocked","서식 기록을 확인할 수 없습니다.",null)}
    }
}
