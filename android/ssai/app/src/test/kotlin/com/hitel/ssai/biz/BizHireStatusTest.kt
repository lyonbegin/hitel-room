package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizHireStatusTest{
    @Test fun rejectsOldForeignOrInconsistentStatus(){
        val d=BizHireStatusData("a","open",1000,0)
        assertTrue(BizHireStatus.valid(d,"a",1001))
        assertFalse(BizHireStatus.valid(d,"b",1001))
        assertFalse(BizHireStatus.valid(d,"a",601001))
        assertFalse(BizHireStatus.valid(d.copy(state="missing"),"a",1001))
    }
}
