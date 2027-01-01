package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizAdAccessTest{
    @Test fun accessSnapshotIsTimeAndBusinessBound(){
        val d=BizAdAccessData("business-a",1000,2)
        assertTrue(BizAdAccess.valid(d,"business-a",601000))
        assertFalse(BizAdAccess.valid(d,"business-a",601001))
        assertFalse(BizAdAccess.valid(d,"business-b",1001))
        assertFalse(BizAdAccess.valid(d.copy(campaignCount=-1),"business-a",1001))
    }
}
