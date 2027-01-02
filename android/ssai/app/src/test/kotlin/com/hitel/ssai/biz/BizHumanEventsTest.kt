package com.hitel.ssai.biz
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BizHumanEventsTest {
    private val t=BizTask("B040","업무","노무","",emptyList(),listOf("field_record"),"","",emptyList(),"",emptyList(),"","","","")
    private val base=BizRecord("c",t.id,"자료",businessRef="b")
    private val evidence=BizEvidence("e","c","계약서","증빙",12,"a".repeat(64))
    private val context=BizContext(BizBusiness(id="b"),listOf(evidence))
    private val e=BizHumanEvent(businessRef="b",kind=BizHumanEvents.kinds(t.id).first(),date="2026-01-01",actor="담당",note="교부 기록",evidence=mapOf(evidence.id to evidence.sha256))
    @Test fun validatesCurrentBusinessAndEvidence(){
        BizHumanEvents.validate(t,base,context,e,LocalDate.parse("2026-01-01"))
        assertTrue(runCatching{BizHumanEvents.validate(t,base,context.copy(evidence=emptyList()),e)}.isFailure)
        assertTrue(runCatching{BizHumanEvents.validate(t,base,context,e.copy(businessRef="other"))}.isFailure)
        assertTrue(runCatching{BizHumanEvents.validate(t,base,context,e,LocalDate.parse("2025-12-31"))}.isFailure)
    }
    @Test fun readsMetadataWithoutCertifyingAction(){
        val a=JsonParser.parseString("""{"case_ref":"c","record_kind":"${e.id}","actor_ref":"user_recorded","observed_at":"2026-01-01","evidence_refs":["e"]}""").asJsonObject
        val r=base.copy(humanEvents=listOf(e))
        val result=BizHumanEvents.invoke(t,r,a,context)
        assertEquals("needs_review",result.first)
        assertEquals(false,(result.third as Map<*,*>)["externally_verified"])
        assertFalse(result.third.toString().contains(e.note))
        assertEquals("needs_input",BizHumanEvents.invoke(t,r,JsonParser.parseString(a.toString()).asJsonObject,context.copy(evidence=emptyList())).first)
        a.addProperty("observed_at","2026-01-02")
        assertEquals("blocked",BizHumanEvents.invoke(t,r,a,context).first)
    }
}
