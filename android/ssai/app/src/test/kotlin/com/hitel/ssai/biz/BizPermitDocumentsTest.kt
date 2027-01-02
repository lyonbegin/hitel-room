package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizPermitDocumentsTest{
    @Test fun officialDocumentsHaveExplicitConditionsAndStates(){
        assertEquals(69,BizPermitDocuments.ids().size)
        BizPermitDocuments.ids().forEach{id->
            assertNotNull(BizIndustryPermit.rule(id))
            val g=BizPermitDocuments.guide(id)!!
            assertTrue(BizReferences.safeUrl(g.source))
            assertEquals(g.documents.size,g.documents.map{it.id}.distinct().size)
            g.documents.forEach{d->
                assertTrue(d.title.isNotBlank()&&d.condition.isNotBlank())
                assertEquals(d.conditional,"해당 없음 확인" in d.states)
                assertEquals(d.shared,"기관 공동이용 확인" in d.states)
            }
        }
        val r=BizIndustryPermit.rule("food")!!
        val c=BizIndustryPermitCheck("실제 영업 해당",r.fields.associateWith{"자료 확인"},"2027-01-02","공식 자료 확인")
        assertEquals("추가 자료 확인 필요",BizIndustryPermit.status(r,c))
        assertTrue(runCatching{BizIndustryPermit.validate(r.id,c.copy(documentChecks=mapOf("form" to "해당 없음 확인")))}.isFailure)
        assertTrue(runCatching{BizIndustryPermit.validate(r.id,c.copy(documentChecks=mapOf("form" to "기관 공동이용 확인")))}.isFailure)
        val ready=c.copy(documentChecks=BizPermitDocuments.guide(r.id)!!.documents.associate{it.id to if(it.conditional)"해당 없음 확인" else "자료 확인"})
        BizIndustryPermit.validate(r.id,ready)
        assertEquals("자료 항목 대조 기록",BizIndustryPermit.status(r,ready))
        assertTrue(BizIndustryPermit.draft(r,ready).contains("공식 첨부자료 공개 근거"))
    }
}
