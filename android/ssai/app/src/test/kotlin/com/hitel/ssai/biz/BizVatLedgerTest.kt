package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizVatLedgerTest{
    private val raw=BizVatLedger.header+"\na\t2026-07-01\t매출\t10000\t1000\t0\nb\t2026-12-31\t매입\t5000\t500\t300"
    @Test fun semesterReconciliationAndDraft(){
        val s=BizVatLedger.summarize("2026-H2",raw)
        assertEquals(2,s.count);assertEquals(1000L,s.salesVat);assertEquals(500L,s.purchaseVat);assertEquals(300L,s.deductibleVat)
        val d=BizVatLedger.apply(s);assertEquals(700L,BizVat.compute(d)["pre_adjustment_difference"])
        assertEquals(false,BizVatLedger.draft(d)["official_electronic_return"])
        assertFalse(BizVatLedger.json(d).contains("2026-07-01"))
        assertTrue(runCatching{BizVatLedger.draft(d.copy(salesVat="1100"))}.isFailure)
    }
    @Test fun rejectsDuplicateOutOfPeriodAndBadDeduction(){
        assertTrue(runCatching{BizVatLedger.summarize("2026-H1",raw)}.isFailure)
        assertTrue(runCatching{BizVatLedger.summarize("2026-H2",raw.replace("b\t","a\t"))}.isFailure)
        assertTrue(runCatching{BizVatLedger.summarize("2026-H2",raw.replace("500\t300","500\t600"))}.isFailure)
        assertTrue(runCatching{BizVatLedger.summarize("2026-H2",raw.replace("1000\t0","1000\t1"))}.isFailure)
    }
}
