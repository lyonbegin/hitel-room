package com.hitel.ssai.biz

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BizReconciliationTest {
    private fun d(compare:String="",bill:String="",old:String="",new:String="")=
        BizReconcileData("2026-H2",compare,bill,old,new)
    @Test fun comparesSignedAmountsAndDoesNotClaimRefund(){
        val s=BizReconciliation.comparisonSummary(d(compare=BizReconciliation.compareHeader+"\nprivate_a\t1000\t800\nprivate_b\t-200\t-500"))
        assertEquals(-500L,s["net_difference"])
        assertEquals(2,s["decrease_rows"])
        assertFalse(s.toString().contains("private_a"))
        assertEquals(false,s["tax_legality_verified"])
    }
    @Test fun distinguishesUnconfirmedPaymentFromZero(){
        val data=d(bill=BizReconciliation.billHeader+"\na\t100\t100\t100\nb\t200\t250\t\nc\t300\t300\t0")
        val rows=BizReconciliation.bills(data);assertNull(rows[1].paid);assertEquals(0L,rows[2].paid)
        val s=BizReconciliation.billSummary(data)
        assertEquals(1,s["matched_rows"]);assertEquals(1,s["unknown_payment_rows"])
        assertEquals(1,s["filing_mismatch_rows"]);assertEquals(1,s["payment_mismatch_rows"])
        assertEquals(false,s["all_match"])
    }
    @Test fun clauseDiffKeepsExactTextAndDuplicateCheck(){
        val h=BizReconciliation.clauseHeader+"\n"
        val data=d(old=h+"A\told term\nB\tremoved\nD\tunchanged",new=h+"A\tnew term\nC\tadded\nD\tunchanged")
        val s=BizReconciliation.clauseSummary(data)
        assertEquals(1,s["changed"]);assertEquals(1,s["added"]);assertEquals(1,s["removed"]);assertEquals(1,s["unchanged"])
        assertFalse(s.toString().contains("new term"))
        assertTrue(BizReconciliation.report("contract_compare",data).contains("new term"))
        assertTrue(runCatching{BizReconciliation.clauses(data.copy(oldClauses=h+"A\tone\nA\ttwo"))}.isFailure)
    }
    @Test fun invalidTableAndAmountAreRejected(){
        val h=BizReconciliation.compareHeader+"\n"
        assertTrue(runCatching{BizReconciliation.compare(d(compare=h+"a\t1,000\t100"))}.isFailure)
        assertTrue(runCatching{BizReconciliation.compare(d(compare=h+"a\t1000000000001\t0"))}.isFailure)
        assertTrue(runCatching{BizReconciliation.compare(d(compare=h+"a\t100\t200").copy(period="2026-13"))}.isFailure)
    }
}
