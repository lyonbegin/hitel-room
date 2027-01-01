package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizMediaReviewTest{
    @Test fun boundsVideoFrameSampling(){
        assertEquals(listOf(1000L,3000L,5000L),BizMediaReview.sampleTimes(6000))
        assertFalse(runCatching{BizMediaReview.sampleTimes(0)}.isSuccess)
        assertFalse(runCatching{BizMediaReview.sampleTimes(900001)}.isSuccess)
    }
}
