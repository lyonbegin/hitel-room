package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizNationalTaxTest {
    private fun task(id:String)=BizTask(id,"세무","세무","",emptyList(),listOf("tax_compute"),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun residentTaxBracketsAndBoundary(){
        val k=BizNationalTax.personal
        assertEquals(840000L,BizNationalTax.basic(k,14000000))
        assertEquals(3240000L,BizNationalTax.basic(k,30000000))
        assertEquals(6240000L,BizNationalTax.basic(k,50000000))
        assertEquals(384060000L,BizNationalTax.basic(k,1000000000))
        assertEquals(384060450L,BizNationalTax.basic(k,1000001000))
    }
    @Test fun corporate2026AndSpecialSmallAreDifferent(){
        assertEquals(20000000L,BizNationalTax.basic(BizNationalTax.corporate,200000000))
        assertEquals(40000000L,BizNationalTax.basic(BizNationalTax.smallCorp,200000000))
        assertEquals(40000000L,BizNationalTax.basic(BizNationalTax.corporate,300000000))
    }
    @Test fun annualCalculationWithExplicitAdjustmentsAndScope(){
        val d=BizNationalTaxData(BizNationalTax.personal,"2026","30000000",credit="200000",penalty="10000",prepaid="500000",localAmount="100000",confirmed=true,sourceNote="확인 자료")
        val r=BizNationalTax.compute(task("B008"),d)
        assertEquals(2550000L,r["national_balance_estimate"]);assertEquals(2650000L,r["combined_estimate"])
        assertEquals(false,r["final_tax_calculated"])
        val next=BizNationalTax.compute(task("B008"),d.copy(period="2027"))
        assertEquals(324000L,next["local_standard_basic_reference"])
        assertEquals(2650000L,next["combined_estimate"])
        assertEquals(BizNationalTax.rule2027,next["rule"])
        assertTrue(runCatching{BizNationalTax.compute(task("B008"),d.copy(period="2028"))}.isFailure)
        assertTrue(runCatching{BizNationalTax.compute(task("B009"),d)}.isFailure)
        assertTrue(runCatching{BizNationalTax.compute(task("B008"),d.copy(confirmed=false))}.isFailure)
    }
    @Test fun withholdingAggregatesConfirmedAndRejectsDuplicate(){
        val h=BizNationalTax.withholdingHeader
        val r=BizNationalTax.withholdingTotals(h+"\n사업\t1000000\t30000\t3000\n근로\t2000000\t15000\t1500")
        assertEquals(49500L,r["sum_confirmed_withheld"])
        assertTrue(runCatching{BizNationalTax.withholdingTotals(h+"\n사업\t1000\t30\t3\n사업\t1000\t30\t3")}.isFailure)
    }
}
