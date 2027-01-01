package com.hitel.ssai.biz

import com.google.gson.JsonObject

internal data class BizVatData(val period:String="",val salesVat:String="",val totalPurchaseVat:String="",val eligiblePurchaseVat:String="",val confirmed:Boolean=false)
internal object BizVat {
    const val rule="kr_vat_general_difference_20270101"
    val handlers=setOf("tax_compute")
    fun supports(t:BizTask)=t.id in setOf("B007","B016")&&"tax_compute" in t.allowed_tools
    private fun won(s:String):Long{require(s.matches(Regex("[0-9]{1,13}")));return s.toLong().also{require(it<=1000000000000L)}}
    fun compute(d:BizVatData):Map<String,Any>{
        require(d.confirmed){"일반과세자 합계 및 공제가능 매입세액 확인이 필요합니다."}
        require(d.period.matches(Regex("20[0-9]{2}-H[12]"))){"과세기간은 YYYY-H1 또는 YYYY-H2로 입력하십시오."}
        val sales=won(d.salesVat);val total=won(d.totalPurchaseVat);val eligible=won(d.eligiblePurchaseVat)
        require(eligible<=total){"공제가능 매입세액이 매입세액 총액을 초과합니다."}
        val difference=sales-eligible
        return mapOf("period" to d.period,"rule" to rule,"sales_vat" to sales,"recorded_purchase_vat" to total,
            "confirmed_deductible_purchase_vat" to eligible,"excluded_purchase_vat" to total-eligible,
            "pre_adjustment_difference" to difference,"final_tax_calculated" to false)
    }
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject):Triple<String,String,Any?>{
        if(!supports(t)||a.get("case_ref").asString!=r.id||a.get("ledger_ref").asString!=r.id||
            a.get("tax_kind").asString!="vat_general"||a.get("rule_set_ref").asString!=rule)
            return Triple("blocked","해당 업무의 일반과세자 확인 자료만 계산합니다.",null)
        val d=r.vatData?:return Triple("needs_input","일반과세자 세액 합계를 먼저 입력해야 합니다.",null)
        if(a.get("period").asString!=d.period)return Triple("blocked","확인한 과세기간과 일치하지 않습니다.",null)
        return try{Triple("needs_review","매출세액에서 사용자 확인 공제가능 매입세액을 차감한 중간 결과입니다. 신고세액·환급액 확정이 아닙니다.",compute(d)+mapOf("calculation_ref" to r.id))}
        catch(e:IllegalArgumentException){Triple("needs_input",e.message?:"세액 입력을 확인하십시오.",null)}
    }
}
