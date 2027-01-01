package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizCalendarCommitTest{
    @Test fun verifiedRequiresMatchingReadBackEventAndCase(){
        val d=BizCalendarCommitData("c","b","a","verified_local",1000,2)
        assertTrue(BizCalendarCommit.verified(d,"c","b"))
        assertFalse(BizCalendarCommit.verified(d,"c","another"))
        assertFalse(BizCalendarCommit.verified(d.copy(eventId=null),"c","b"))
        assertFalse(BizCalendarCommit.verified(d.copy(state="uncertain"),"c","b"))
    }
}
