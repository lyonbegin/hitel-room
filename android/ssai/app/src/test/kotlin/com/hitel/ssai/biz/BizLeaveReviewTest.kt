package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizLeaveReviewTest{
    private val annual=BizLeaveReviewData(BizLeaveReview.modes[2],"3","0","4.5","2.5","100001",true)
    @Test fun annualCapAndPartialSettlement(){
        val r=BizLeaveReview.compute(annual)
        assertEquals(16,r.granted)
        assertEquals("11.5",r.unused.toPlainString())
        assertEquals("9.0",r.remainingNotSettled.toPlainString())
        assertEquals(250003L,r.grossWon)
        assertEquals(25,BizLeaveReview.compute(annual.copy(completedYears="40")).granted)
    }
    @Test fun monthAndMissingOrImpossibleInputs(){
        val monthly=annual.copy(mode=BizLeaveReview.modes[0],completedYears="0",completeMonths="11")
        assertEquals(11,BizLeaveReview.compute(monthly).granted)
        assertEquals(12,BizLeaveReview.compute(monthly.copy(mode=BizLeaveReview.modes[1],completedYears="2",completeMonths="12")).granted)
        for(d in listOf(monthly.copy(completeMonths="12"),annual.copy(confirmed=false),annual.copy(payableDays="12"),annual.copy(dailyPay="0"),annual.copy(usedDays="17"))){
            assertTrue(runCatching{BizLeaveReview.compute(d)}.isFailure)
        }
    }
}
