package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizDeductionReviewTest{
    @Test fun evidenceRemovalInvalidatesAndCategoriesRemainSeparate(){
        val t=BizTask("B008","세무","세무","",emptyList(),listOf("tax_deduction"),"","",emptyList(),"",emptyList(),"","","","")
        val e=BizEvidence("e","c","증빙","증빙",20,"a".repeat(64))
        val x=BizDeductionItem(businessRef="b",kind="소득공제 후보",label="자료",amount="5000",disposition="사용자 적용 확인",basis="공식 자료 대조",evidenceId=e.id,evidenceHash=e.sha256)
        val r=BizRecord("c",t.id,"업무",businessRef="b",deductionItems=listOf(x))
        val c=BizContext(BizBusiness(id="b"),listOf(e))
        assertTrue(BizDeductionReview.current(r,x,c.evidence))
        assertFalse(BizDeductionReview.current(r,x,emptyList()))
        assertFalse(BizDeductionReview.current(r.copy(businessRef="other"),x,c.evidence))
        assertEquals(false,BizDeductionReview.summary(t,r,c)["deduction_legality_verified"])
        assertTrue(runCatching{BizDeductionReview.validate(t,r,x.copy(evidenceHash=""))}.isFailure)
    }
}
