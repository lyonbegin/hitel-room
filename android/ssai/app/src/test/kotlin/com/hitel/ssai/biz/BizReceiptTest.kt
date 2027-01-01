package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*
import com.google.gson.Gson

class BizReceiptTest {
    private val business=BizBusiness(id="b1",name="사업장")
    private val ev=BizEvidence("e1","c1","receipt.pdf","증빙",10,"a".repeat(64))
    private val ctx=BizContext(business,listOf(ev))
    private val record=BizRecord("c1","B016","업무",draft="초안",businessRef="b1")
    @Test fun receiptIsLocalAndLinked(){
        val saved=BizReceipts.append(record,ctx,"접수 확인","공식 서비스","R-123","2026-12-31","e1")
        val restored=Gson().fromJson(Gson().toJson(saved),BizRecord::class.java)
        val row=restored.receipts!!.single()
        assertEquals("R-123",row.receiptRef)
        assertEquals(ev.sha256,row.evidenceSha256)
        assertTrue(BizReceipts.integrity(row,restored,ctx.evidence).contains("사용자가 확인"))
        assertEquals("연결 증빙 없음",BizReceipts.integrity(row,restored,emptyList()))
        assertEquals("다른 사업장 기록",BizReceipts.integrity(row,restored.copy(businessRef="b2"),ctx.evidence))
        assertTrue(BizReceipts.integrity(row,restored.copy(draft="수정"),ctx.evidence).contains("초안 다름"))
        assertEquals(BizReview.digest(record,ctx),BizReview.digest(saved,ctx))
        assertTrue(runCatching{BizReceipts.append(saved,ctx,"접수 확인","공식 서비스","R-123","2026-12-31","e1")}.isFailure)
    }
    @Test fun otherCaseIsRejected(){
        assertTrue(runCatching{BizReceipts.append(record,ctx.copy(evidence=listOf(ev.copy(caseId="c2"))),"접수 확인","기관","R","2026-12-31","e1")}.isFailure)
        assertTrue(runCatching{BizReceipts.append(record,ctx,"접수 확인","기관","R","2026-02-30","e1")}.isFailure)
    }
}
