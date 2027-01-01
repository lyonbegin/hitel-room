package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizCalendarSlotsTest{
    @Test fun adjacentDoesNotConflictButOverlapDoes(){
        val m=60000L
        val slots=BizCalendarSlots.free(0,120*m,30,listOf(BizCalendarSlot(30*m,61*m)))
        assertEquals(listOf(BizCalendarSlot(0,30*m),BizCalendarSlot(90*m,120*m)),slots)
    }
    @Test fun staleResultsRejected(){
        val d=BizCalendarSlotsData(checkedAt=1000)
        assertTrue(BizCalendarSlots.fresh(d,601000))
        assertFalse(BizCalendarSlots.fresh(d,601001))
        assertFalse(BizCalendarSlots.fresh(d,999))
    }
}
