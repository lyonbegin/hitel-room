package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizScopedPermitTest{
    private fun entry(id:String)=BizIndustryEntry(id,"네이버","교육","","학원","업종","교육·레슨·시험","","","","")
    @Test fun independentIndustryRecordsAndSchedules(){
        val a=entry("NVR-0263");val b=entry("NVR-0270");val r=BizIndustryPermit.rule("academy")!!
        val c=BizIndustryPermitCheck("실제 영업 해당",mapOf(r.fields.first() to "자료 확인"),"2027-01-02","관할 확인")
        val ops=BizIndustryPermit.update(BizBusinessOps(industrySourceIds=listOf(a.id,b.id)),r.id,c,true)
        val p=BizBusiness(id="biz",ops=ops)
        assertNull(BizScopedPermit.saved(p,a.id,r.id))
        val p1=p.copy(ops=BizScopedPermit.update(p,a.id,r.id,c,true))
        assertNull(BizScopedPermit.saved(p1,b.id,r.id))
        val p2=p1.copy(ops=BizScopedPermit.update(p1,b.id,r.id,c.copy(notes="별도 확인"),true))
        BizOperations.validate(p2.ops!!)
        val ac=BizScopedPermit.saved(p2,a.id,r.id)!!;val bc=BizScopedPermit.saved(p2,b.id,r.id)!!
        assertTrue(BizScopedPermit.current(p2,ac));assertTrue(BizScopedPermit.current(p2,bc))
        assertNotEquals(ac.check.notes,bc.check.notes)
        val e1=BizScopedPermit.event(p2,a,r,ac,"2027-02-01","확인",true)
        val e2=BizScopedPermit.event(p2,b,r,bc,"2027-02-01","확인",true)
        assertNotEquals(e1.id,e2.id)
        BizOperations.validateEvent(e1)
        assertTrue(BizScopedPermit.eventCurrent(p2,e1))
        assertFalse(BizScopedPermit.eventCurrent(p2.copy(region="다른 지역"),e1))
        assertFalse(BizScopedPermit.eventCurrent(p2.copy(ops=p2.ops!!.copy(industrySourceIds=listOf(b.id))),e1))
        assertTrue(BizScopedPermit.draft(p2,a,r,ac).contains(a.id))
        assertTrue(runCatching{BizScopedPermit.update(p2,a.id,"food",c,true)}.isFailure)
        assertTrue(runCatching{BizScopedPermit.update(p2,a.id,r.id,c,false)}.isFailure)
    }
}
