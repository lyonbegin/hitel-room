package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizOfficialExecutionTest{
    @Test fun neverConfusesPaymentAmountMatchWithBankVerification(){
        val d=BizOfficialExecution.reconcile("120000","120000")
        assertEquals(true,d["amount_matches"]);assertEquals(false,d["bank_verified"])
        assertEquals(-20000L,BizOfficialExecution.reconcile("120000","100000")["difference_krw"])
        assertFalse(runCatching{BizOfficialExecution.reconcile("100","-10")}.isSuccess)
    }
}
