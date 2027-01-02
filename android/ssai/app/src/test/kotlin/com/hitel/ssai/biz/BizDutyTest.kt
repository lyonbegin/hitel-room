package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizDutyTest {
    @Test fun staffThresholdsAndMissingFactsAreNotGuessed(){
        fun f(n:Int)=BizDutyFacts("2027-01-02",staff=n,answers=mapOf("laborScope" to "예"))
        fun status(id:String,facts:BizDutyFacts?)=BizDuty.status(facts,BizDuty.rules.single{it.id==id})
        assertEquals(BizDuty.UNKNOWN,status("work-rules",null))
        assertEquals(BizDuty.NO,status("work-rules",f(9)))
        assertEquals(BizDuty.MATCH,status("work-rules",f(10)))
        assertEquals(BizDuty.NO,status("serious",f(4)))
        assertEquals(BizDuty.MATCH,status("serious",f(5)))
        assertEquals(BizDuty.NO,status("council",f(29)))
        assertEquals(BizDuty.MATCH,status("council",f(30)))
        assertEquals(BizDuty.UNKNOWN,status("education",f(100)))
    }
    @Test fun taxBranchesExcludeConflictingCandidatesAndKeepUnknown(){
        val f=BizDutyFacts("2027-01-02",entity="법인",vat="일반",answers=mapOf("withhold" to "예","halfApproved" to "예"))
        assertEquals(BizDuty.NO,BizDuty.taxStatus(f,"withholding-month"))
        assertEquals(BizDuty.MATCH,BizDuty.taxStatus(f,"withholding-half"))
        assertEquals(BizDuty.MATCH,BizDuty.taxStatus(f,"vat-general"))
        assertEquals(BizDuty.NO,BizDuty.taxStatus(f,"vat-simple"))
        assertEquals(BizDuty.UNKNOWN,BizDuty.taxStatus(f,"health-premium"))
        val r=BizDuty.rules.first()
        assertTrue(runCatching{BizDuty.event(r,"2027-02-01","확인",false)}.isFailure)
        val e=BizDuty.event(r,"2027-02-01","확인",true)
        assertEquals(r.task,e.taskId);assertTrue(BizDuty.source(e.sourceUrl))
    }
}
