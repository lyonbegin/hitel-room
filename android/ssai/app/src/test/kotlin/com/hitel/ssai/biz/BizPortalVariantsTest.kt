package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizPortalVariantsTest{
    @Test fun primaryAndSecondaryReviewsAreIndependentAndBusinessScoped(){
        val r=BizRecord("case","B142","업무",businessRef="biz")
        val choices=BizPortalVariants.choices(r.taskId)
        assertEquals(2,choices.size)
        val secondary=choices.keys.single{it!=BizPortalVariants.primary}
        assertEquals("lookup",choices.getValue(BizPortalVariants.primary).mode)
        assertEquals("registration",choices.getValue(secondary).mode)
        assertTrue(runCatching{BizPortalVariants.view(r,"unknown")}.isFailure)
        assertTrue(runCatching{BizPortalVariants.view(r.copy(taskId="B001"),secondary)}.isFailure)
        val group="submission"
        fun reviewed(record:BizRecord,mode:String,prepared:String):BizRecord{
            val fields=BizPortalTransfer.submission(mode,record.taskId)
            var p=BizPortalTransfer.start(record,group,prepared,fields,true)
            fields.forEach{field->p=BizPortalTransfer.mark(record,p,group,prepared,fields,field.id,"공식 화면 확인")}
            val done=BizPortalTransfer.remember(record,BizPortalTransfer.finish(record,p,group,prepared,fields,true))
            return done.copy(portalReviewPlan=BizPortalTransfer.finishPlan(done,prepared,mapOf(group to fields),setOf(group),true))
        }
        val primary=reviewed(r,"lookup","검진 조회")
        val alt=BizPortalVariants.view(primary,secondary)
        assertTrue(BizPortalTransfer.groups(alt).isEmpty())
        val both=BizPortalVariants.store(primary,secondary,reviewed(alt,"registration","대상 변경"))
        assertEquals(primary.portalReviewPlan,both.portalReviewPlan)
        assertEquals(primary.portalTransfers,both.portalTransfers)
        val reopened=BizPortalVariants.view(both,secondary)
        val groups=mapOf(group to BizPortalTransfer.submission("registration",r.taskId))
        assertTrue(BizPortalTransfer.planCurrent(reopened,"대상 변경",groups))
        assertFalse(BizPortalTransfer.planCurrent(reopened,"변경된 준비값",groups))
        assertFalse(BizPortalTransfer.planCurrent(both,"대상 변경",groups))
        assertTrue(runCatching{BizPortalVariants.store(both,secondary,reopened.copy(businessRef="other"))}.isFailure)
        BizPortalVariants.validate(both)
    }
    @Test fun alternativeInsuranceRoutesRetainDistinctProvider(){
        listOf("B038","B039").forEach{id->
            val choices=BizPortalVariants.choices(id)
            assertEquals(2,choices.size)
            val second=choices.filterKeys{it!=BizPortalVariants.primary}.values.single()
            assertEquals("사회보험통합징수포털",BizPortals.provider(second)!!.name)
        }
    }
}
