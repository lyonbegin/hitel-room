package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizWageReviewTest{
    @Test fun additivePremiumsAndNightOverlapAreComputed(){
        val d=BizWageReviewData("12000","480","120","480","60","120","480","0","1000",true)
        val r=BizWageReview.compute(d)
        assertEquals(228000L,r["기본 근로금액"])
        assertEquals(96000L,r["유급휴일 등 확인액"])
        assertEquals(12000L,r["연장 가산액"])
        assertEquals(60000L,r["휴일 가산액"])
        assertEquals(12000L,r["야간 가산액"])
        assertEquals(407000L,r["차인지급 예정액"])
        assertTrue(runCatching{BizWageReview.compute(d.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizWageReview.compute(d.copy(nightMinutes="2000"))}.isFailure)
        assertTrue(runCatching{BizWageReview.compute(d.copy(holidayFirstMinutes="0"))}.isFailure)
    }
}
