package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizLegalPreparationTest {
    private fun task(id:String,n:String)=BizTask(id,"업무","법무","",emptyList(),listOf(n),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun legalDraftRequiresCurrentEvidenceAndConfirmation(){
        val t=task("B066","legal_document_data")
        val r=BizRecord("c",t.id,"자료",businessRef="b")
        val e=BizEvidence("e","c","계약서","증빙",12,"a".repeat(64))
        val c=BizContext(BizBusiness(id="b"),listOf(e))
        val d=BizLegalPreparationData("b",BizLegalPreparation.spec(t.id)!!.fields.associateWith{"사용자 사실 기록"},mapOf(e.id to e.sha256))
        assertTrue(runCatching{BizLegalPreparation.draft(t,r,c,d)}.isFailure)
        val verified=BizLegalPreparation.acknowledge(t,r,c,d)
        assertTrue(BizLegalPreparation.draft(t,r,c,verified).contains("지급명령 신청 검토안"))
        assertTrue(runCatching{BizLegalPreparation.draft(t,r,c.copy(evidence=emptyList()),verified)}.isFailure)
        assertTrue(runCatching{BizLegalPreparation.draft(t,r.copy(id="other"),c,verified)}.isFailure)
    }
    @Test fun certificateCanBePreparedWithoutInventingIssuance(){
        val t=task("B022","tax_return_data")
        val r=BizRecord("c",t.id,"자료",businessRef="b")
        val c=BizContext(BizBusiness(id="b"))
        val d=BizLegalPreparationData("b",BizLegalPreparation.spec(t.id)!!.fields.associateWith{"확인"})
        val checked=BizLegalPreparation.acknowledge(t,r,c,d)
        assertTrue(BizLegalPreparation.draft(t,r,c,checked).contains("공식 신청서·증명서·접수증이 아님"))
    }
}
