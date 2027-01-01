package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizActionPreparationTest{
    private fun task(id:String,name:String,domain:String,tool:String)=BizTask(id,name,domain,"검토",emptyList(),listOf(tool),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun paymentRequiresConfirmationAndSameCaseEvidence(){
        val t=task("B019","납부","세무","payment_prepare")
        val r=BizRecord("c",t.id,t.name,businessRef="b")
        val e=BizEvidence("e","c","고지","고지·영수증",1,"hash")
        val ctx=BizContext(BizBusiness(id="b"),listOf(e))
        val p=BizPaymentPlan("e","수취처","10000","2027-01-10",true)
        val result=BizActionPreparation.payment(t,r,ctx,p)
        assertEquals(10000L,result["amount_krw"]);assertEquals(false,result["paid"])
        assertFalse(result.toString().contains("수취처"))
        assertTrue(runCatching{BizActionPreparation.payment(t,r,ctx,p.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizActionPreparation.payment(t,r,ctx,p.copy(evidenceId="other"))}.isFailure)
    }
    @Test fun appointmentPreparationRequiresValidTimes(){
        val t=task("B095","면접","구인","appointment_prepare")
        val p=BizAppointmentPlan("일정","2027-01-10","09:00","10:30","장소",2,true)
        val m=BizActionPreparation.appointment(t,p)
        assertEquals(90L,m["duration_minutes"]);assertEquals(false,m["booked"])
        assertTrue(runCatching{BizActionPreparation.appointment(t,p.copy(end="08:00"))}.isFailure)
    }
    @Test fun messageDoesNotReturnPrivateContentOrSentStatus(){
        val t=task("B104","문자","구인","message_prepare")
        val p=BizMessagePlan("sms","일대일","안내","PRIVATE_BODY",true)
        val m=BizActionPreparation.message(t,p)
        assertFalse(m.toString().contains("PRIVATE_BODY"));assertEquals(false,m["sent"])
        assertTrue(runCatching{BizActionPreparation.message(t,p.copy(confirmed=false))}.isFailure)
    }
}
