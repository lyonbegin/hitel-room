package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizSmsTest{
    @Test fun distinguishesPartialAndUncertain(){
        val r=BizSmsRecord("c","b","a",1000,listOf("accepted","pending"),listOf(false,false))
        assertEquals("pending",BizSmsJournal.state(r))
        assertEquals("dispatch_uncertain",BizSmsJournal.state(r.copy(uncertain=true)))
        assertEquals("partial_failure",BizSmsJournal.state(r.copy(sent=listOf("accepted","failed"))))
        assertEquals("send_callback_success",BizSmsJournal.state(r.copy(sent=listOf("accepted","accepted"))))
    }
}
