package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizIndustryPermitTest{
    @Test fun distinctRulesAndScopedChecks(){
        assertEquals(82,BizIndustryPermit.rules.size)
        assertEquals(82,BizIndustryPermit.rules.map{it.id}.distinct().size)
        BizIndustryPermit.rules.forEach{assertTrue(BizReferences.safeUrl(it.url));assertTrue(it.fields.isNotEmpty())}
        val r=BizIndustryPermit.rule("academy")!!
        val c=BizIndustryPermitCheck("실제 영업 해당",mapOf(r.fields.first() to "자료 확인"),"2027-01-02","시설 대조 필요")
        assertEquals("활동 확인 필요",BizIndustryPermit.status(r,null))
        assertEquals("추가 자료 확인 필요",BizIndustryPermit.status(r,c))
        val saved=BizIndustryPermit.update(BizBusinessOps(),r.id,c,true)
        BizOperations.validate(saved)
        assertTrue(BizIndustryPermit.draft(r,c).contains("자동 접수 없음"))
        assertEquals("자료 항목 대조 기록",BizIndustryPermit.status(r,c.copy(checks=r.fields.associateWith{"자료 확인"},documentChecks=BizPermitDocuments.guide(r.id)!!.documents.associate{it.id to "자료 확인"})))
        assertTrue(runCatching{BizIndustryPermit.update(saved,"food",c,true)}.isFailure)
        assertTrue(runCatching{BizIndustryPermit.update(saved,r.id,c,false)}.isFailure)
        val e=BizIndustryPermit.event(r,"2027-02-01","관할 확인",true)
        BizOperations.validateEvent(e)
        assertTrue(BizIndustryPermit.source(e.sourceUrl))
    }
}
