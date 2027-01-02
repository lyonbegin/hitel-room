package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizCaseInputLinksTest{
    private val t=BizTask("B001","업무","세무","",emptyList(),emptyList(),"","",emptyList(),"",listOf("거래금액","인증번호"),"","","","")
    private val raw=BizDataset(id="raw",name="거래표",category="세무",columns=listOf("금액","고객명","계좌번호"),rows=listOf(listOf("1000","비공개","비공개")),origin="CSV")
    private val p=BizBusiness(id="biz",ops=BizBusinessOps(datasets=listOf(raw)))
    private val r=BizRecord("case",t.id,"업무",businessRef=p.id)
    @Test fun userCellLinkIsScopedAndInvalidatesOnChange(){
        assertTrue(runCatching{BizCaseInputLinks.bind(t,r,p,"raw",0,"금액","거래금액",false)}.isFailure)
        assertTrue(runCatching{BizCaseInputLinks.bind(t,r,p.copy(id="other"),"raw",0,"금액","거래금액",true)}.isFailure)
        val linked=BizCaseInputLinks.bind(t,r,p,"raw",0,"금액","거래금액",true)
        assertEquals("1000",linked.values["거래금액"])
        BizCaseInputLinks.validate(linked)
        assertTrue(BizCaseInputLinks.valid(linked,t,p,"거래금액"))
        val changed=p.copy(ops=BizBusinessOps(datasets=listOf(raw.copy(rows=listOf(listOf("2000","비공개","비공개"))))))
        assertEquals(listOf("거래금액"),BizCaseInputLinks.stale(linked,t,changed))
        assertEquals(listOf("거래금액"),BizCaseInputLinks.stale(linked,t,p.copy(ops=BizBusinessOps())))
        assertNull(BizCaseInputLinks.retained(linked,mapOf("거래금액" to "3000")))
        assertNull(BizCaseInputLinks.detach(linked,"거래금액").inputLinks)
        assertTrue(runCatching{BizCaseInputLinks.validate(linked.copy(businessRef="other"))}.isFailure)
    }
    @Test fun explicitSensitiveLabelsCannotBeImported(){
        listOf("고객명","계좌번호","사업자등록번호","API 키","직원 성명","인증번호","여권번호").forEach{assertTrue(it,BizCaseInputLinks.restricted(it))}
        assertFalse(BizCaseInputLinks.restricted("거래금액"))
        assertTrue(runCatching{BizCaseInputLinks.bind(t,r,p,"raw",0,"고객명","거래금액",true)}.isFailure)
        assertTrue(runCatching{BizCaseInputLinks.bind(t,r,p,"raw",0,"금액","인증번호",true)}.isFailure)
    }
}
