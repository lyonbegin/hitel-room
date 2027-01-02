package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizInsuranceReviewTest{
    private val normal=BizInsuranceReviewData("2027-01","2000000","2000000","적용","2000000","2000000","0.25","2000000","0.7",true)
    @Test fun ordinaryRatesAndEmployerOnly(){
        val r=BizInsuranceReview.compute(normal)
        assertEquals(listOf(100000L,71900L,9994L,20000L,0L,0L),r.rows.map{it.employee})
        assertEquals(201894L,r.employeeTotal)
        assertEquals(220894L,r.employerTotal)
        val exempt=BizInsuranceReview.compute(normal.copy(unemploymentBase="0",careApplies="미적용"))
        assertEquals(171900L,exempt.employeeTotal)
    }
    @Test fun refusesUnconfirmedOrWrongPeriodAndRates(){
        for(d in listOf(normal.copy(month="2026-12"),normal.copy(confirmed=false),normal.copy(stabilityRate="0"),normal.copy(accidentBase="0"),normal.copy(accidentRate="-1"))){
            assertTrue(runCatching{BizInsuranceReview.compute(d)}.isFailure)
        }
    }
}
