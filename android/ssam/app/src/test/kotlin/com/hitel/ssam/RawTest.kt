package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test

class RawTest {
    @Test fun closerAnswersGiveMore(){
        val a=(0..10).map{Raw.amount(it,Raw.ASK)};assertEquals(a.sorted(),a);assertEquals(0,a[0]);assertEquals(30,a[10])
        assertTrue(Raw.amount(8,Raw.ASK)<Raw.amount(10,Raw.ASK));assertTrue(Raw.amount(10,Raw.MISS)<Raw.WIN)
    }
    @Test fun tryingAgainOnlyAddsTheRest(){
        val first=Raw.more(0,4,Raw.ASK);assertEquals(12,first);assertEquals(0,Raw.more(first,4,Raw.ASK));assertEquals(0,Raw.more(first,2,Raw.ASK));assertEquals(18,Raw.more(first,10,Raw.ASK))
    }
    @Test fun gemmaNumberStaysBelowRight(){
        assertEquals(8,Raw.read("10"));assertEquals(1,Raw.read("0"));assertEquals(5,Raw.read(" 5."));assertNull(Raw.read("가까움"));assertNull(Raw.read("77"))
    }
    @Test fun theGraderMaySayHowNear(){
        assertEquals(7,Grader.read("{\"ok\":false,\"near\":7,\"why\":\"다시\"}")!!.near);assertEquals(-1,Grader.read("{\"ok\":false,\"why\":\"다시\"}")!!.near)
        assertEquals(10,Grader.read("{\"ok\":true,\"near\":55,\"why\":\"좋아\"}")!!.near)
    }
}
