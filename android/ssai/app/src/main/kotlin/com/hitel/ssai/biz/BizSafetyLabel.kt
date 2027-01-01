package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizSafetyLabelData(val title:String="",val text:String="",val sourceId:String="",val sourceHash:String="",val confirmed:Boolean=false)
internal object BizSafetyLabel{
    val handlers=setOf("safety_label")
    fun validate(t:BizTask,r:BizRecord,c:BizContext,d:BizSafetyLabelData){
        require(t.id==r.taskId&&t.id in setOf("B134","B162")&&"safety_label" in t.allowed_tools)
        require(d.confirmed&&d.title.isNotBlank()&&d.title.length<=100&&d.text.isNotBlank()&&d.text.length<=1800){"원문과 표지 내용을 대조하고 확인하십시오."}
        require(c.evidence.any{it.caseId==r.id&&it.id==d.sourceId&&it.sha256==d.sourceHash}){"연결 원문 첨부가 삭제 또는 변경되었습니다."}
    }
    fun lines(d:BizSafetyLabelData)=listOf("검토용 — 현장 부착 금지",d.title,d.text,"사용자 원문 전사 · 법정 표지 형식·크기·그림문자·적합성 미검증")
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        val d=r.safetyLabelData?:return Triple("needs_input","표지 원문을 연결하고 전사 내용을 확인하십시오.",null)
        if(t.id!=r.taskId||a.get("case_ref")?.asString!=r.id||a.get("label_kind")?.asString!=t.id||
            a.get("rule_set_ref")?.asString!=BizTools.researchRuleRef||a.getAsJsonArray("source_refs").map{it.asString}!=listOf(d.sourceId))
            return Triple("blocked","현재 업무의 연결 원문만 허용합니다.",null)
        return runCatching{
            validate(t,r,c,d)
            Triple<String,String,Any?>("needs_review","연결 원문을 바탕으로 사용자가 입력한 표지 검토 자료입니다. 인증된 법정 표지가 아닙니다.",
                mapOf("source_connected" to true,"text_length" to d.text.length,"user_confirmed" to true,"official_label_verified" to false,"ready_for_workplace_use" to false))
        }.getOrElse{Triple("needs_input",it.message?:"표지 원문 및 입력 확인 필요",null)}
    }
}
