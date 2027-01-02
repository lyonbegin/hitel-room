package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizPortalTransferTest{
    private val t=BizTask("B022","업무","세무","",emptyList(),emptyList(),"","",emptyList(),"",listOf("용도","수령 방법","인증번호"),"","","","")
    private val r=BizRecord("case",t.id,"업무",values=mapOf("용도" to "제출","인증번호" to "1234"),businessRef="biz")
    private val f=BizPortalTransfer.general(t,r)
    @Test fun transferRequiresCurrentSnapshotAndEveryField(){
        assertEquals(2,f.size)
        assertFalse(f.any{it.label=="인증번호"})
        val s=BizPortalTransfer.start(r,"general","준비표",f,true)
        assertTrue(runCatching{BizPortalTransfer.finish(r,s,"general","준비표",f,true)}.isFailure)
        val d=BizPortalTransfer.mark(r,s,"general","준비표",f,f[0].id,"대조 확인")
        assertTrue(runCatching{BizPortalTransfer.mark(r,d,"general","준비표",f,f[1].id,"대조 확인")}.isFailure)
        val all=BizPortalTransfer.mark(r,d,"general","준비표",f,f[1].id,"현장 직접 입력 확인")
        assertTrue(BizPortalTransfer.finish(r,all,"general","준비표",f,true).preSubmitReviewed)
        assertFalse(BizPortalTransfer.current(r.copy(businessRef="other"),all,"general","준비표",f))
        assertFalse(BizPortalTransfer.current(r,all,"general","변경",f))
        assertFalse(BizPortalTransfer.current(r,all,"general","준비표",f.map{it.copy(value="다른값")}))
    }
    @Test fun businessIdentityIsLocalAndGroupsSurviveSwitch(){
        val profile=BizBusiness(id="biz",name="업체",ops=BizBusinessOps(identity=BizIdentity(businessNumber="1234567890")))
        val fields=BizPortalTransfer.business(r,profile)
        assertTrue(fields.any{it.value=="1234567890"})
        assertTrue(BizPortalTransfer.business(r,profile.copy(id="other")).isEmpty())
        assertFalse(BizPortalTransfer.general(t,r).any{it.value=="1234567890"})
        val initial=BizPortalTransfer.start(r,"general","준비표",f,true)
        val a=BizPortalTransfer.remember(r,initial)
        val b=BizPortalTransfer.remember(a,BizPortalTransfer.start(a,"business","준비표",fields,true))
        assertEquals(setOf("general","business"),BizPortalTransfer.groups(b).keys)
        assertEquals(initial,BizPortalTransfer.groups(b)["general"])
        assertFalse(BizPortalTransfer.current(b,BizPortalTransfer.groups(b).getValue("business"),"business","준비표",
            BizPortalTransfer.business(b,profile.copy(name="변경"))))
    }
}
