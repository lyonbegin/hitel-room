package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*

class BizHiringHandoffTest {
    @Test fun singleRecipientOnly(){
        assertEquals("01012345678",BizHiringHandoff.phone("010-1234-5678"))
        assertTrue(runCatching{BizHiringHandoff.phone("01012345678;01087654321")}.isFailure)
        assertTrue(runCatching{BizHiringHandoff.phone("01012345678?body=foo")}.isFailure)
    }
    @Test fun strictSeoulTime(){
        val (a,b)=BizHiringHandoff.times("2027-01-02","09:00","10:30")
        assertEquals(java.time.Instant.parse("2027-01-02T00:00:00Z").toEpochMilli(),a)
        assertEquals(5400000L,b-a)
        assertTrue(runCatching{BizHiringHandoff.times("2027-02-30","09:00","10:00")}.isFailure)
        assertTrue(runCatching{BizHiringHandoff.times("2027-01-02","09:00","08:00")}.isFailure)
    }
}
