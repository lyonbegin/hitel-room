package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizRetirementReviewTest{
    private val data=BizRetirementReviewData("730","90","9000000","80000",true)
    @Test fun averageAndOrdinaryFloor(){
        assertEquals(6000000L,BizRetirementReview.compute(data).estimateWon)
        assertEquals(7200000L,BizRetirementReview.compute(data.copy(dailyOrdinaryPay="120000")).estimateWon)
    }
    @Test fun rationalAndInvalidInput(){
        assertEquals(986302L,BizRetirementReview.compute(data.copy(serviceDays="120",averagePeriodPay="9000001")).estimateWon)
        assertTrue(runCatching{BizRetirementReview.compute(data.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizRetirementReview.compute(data.copy(averagePeriodDays="0"))}.isFailure)
    }
}
