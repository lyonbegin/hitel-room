package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizVatTest{
    @Test fun onlyEligiblePurchaseVatDeducted(){
        val data=BizVatData("2026-H2","100000","60000","40000",true)
        val result=BizVat.compute(data)
        assertEquals(60000L,result["pre_adjustment_difference"])
        assertEquals(20000L,result["excluded_purchase_vat"])
        assertEquals(false,result["final_tax_calculated"])
        assertEquals(-30000L,BizVat.compute(data.copy(salesVat="10000"))["pre_adjustment_difference"])
    }
    @Test fun rejectsUnconfirmedAndExcessDeduction(){
        val data=BizVatData("2026-H2","100000","60000","40000",true)
        assertTrue(runCatching{BizVat.compute(data.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizVat.compute(data.copy(eligiblePurchaseVat="70000"))}.isFailure)
        assertTrue(runCatching{BizVat.compute(data.copy(period="2026-12"))}.isFailure)
    }
}
