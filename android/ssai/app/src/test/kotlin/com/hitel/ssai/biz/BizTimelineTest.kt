package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizTimelineTest {
    private val t=BizTask("B046","임금 분쟁","노무","검토",emptyList(),listOf("dispute_facts"),"","",emptyList(),"",emptyList(),"","","","")
    private val r=BizRecord("c",t.id,t.name,businessRef="b")
    private val e=BizEvidence("e","c","기록.pdf","증빙",1,"hash")
    private val ctx=BizContext(BizBusiness(id="b"),listOf(e))
    @Test fun ordersDatesSeparatesClaimsAndExcludesRawContentFromSummary(){
        val d=BizTimelineData("e",listOf(BizFactEvent("late","2026-12-31","상대방 주장","쟁점","PRIVATE_CLAIM"),
            BizFactEvent("early","2026-12-01","직접 관찰 기록","쟁점","PRIVATE_OBSERVATION",listOf("e"))))
        assertEquals("early",BizTimeline.checked(t,r,ctx,d).first().id)
        val s=BizTimeline.summary(t,r,ctx,d)
        assertEquals(1,s["without_evidence_count"]);assertFalse(s.toString().contains("PRIVATE"))
        assertTrue(BizTimeline.report(t,r,ctx,d).contains("PRIVATE_CLAIM"))
    }
    @Test fun rejectsForeignAttachmentAndInvalidDate(){
        val d=BizTimelineData("e",listOf(BizFactEvent("x","2026-12-31","사용자 주장","쟁점","기록",listOf("other"))))
        assertTrue(runCatching{BizTimeline.checked(t,r,ctx,d)}.isFailure)
        assertTrue(runCatching{BizTimeline.checked(t,r,ctx,d.copy(events=d.events.map{it.copy(date="2026-02-30",evidenceIds=emptyList())}))}.isFailure)
    }
}
