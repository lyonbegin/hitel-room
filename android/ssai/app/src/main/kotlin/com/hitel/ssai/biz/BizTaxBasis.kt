package com.hitel.ssai.biz
/** Explicit, verified aggregates only; no revenue classification, deduction entitlement or loss inference. */
internal data class BizTaxBasisData(val kind:String="",val period:String="",val starting:String="",val additions:String="",
    val deductions:String="",val otherDeductions:String="",val confirmed:Boolean=false)
internal object BizTaxBasis{
    private fun number(s:String,signed:Boolean=false):Long{
        require(s.matches(if(signed)Regex("-?[0-9]{1,13}") else Regex("[0-9]{1,13}"))){"확인한 금액을 정수 원 단위로 입력하십시오."}
        return s.toLong().also{require(it in (if(signed)-1_000_000_000_000L else 0L)..1_000_000_000_000L){"금액 범위 초과"}}
    }
    fun compute(d:BizTaxBasisData):Long{
        require(d.confirmed&&d.period in listOf("2026","2027")&&d.kind in listOf(BizNationalTax.personal,BizNationalTax.corporate,BizNationalTax.smallCorp))
        val corporate=d.kind!=BizNationalTax.personal
        val start=number(d.starting,corporate)
        val add=number(d.additions);val minus=number(d.deductions);val further=number(d.otherDeductions)
        val net=start+add-minus
        require(net>=0){"결손·소득간 손익통산은 개별 규칙 검토가 필요합니다."}
        val taxable=net-further
        require(taxable in 0..1_000_000_000_000L){"공제한도·결손 및 과세표준을 다시 확인하십시오."}
        return taxable
    }
}
