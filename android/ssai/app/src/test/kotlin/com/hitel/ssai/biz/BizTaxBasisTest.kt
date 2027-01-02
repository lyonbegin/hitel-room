package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizTaxBasisTest{
    @Test fun checkedBusinessAndCorporateAdjustments(){
        val d=BizTaxBasisData(BizNationalTax.personal,"2027","100000000","10000000","60000000","5000000",true)
        assertEquals(45000000L,BizTaxBasis.compute(d))
        assertEquals(50000000L,BizTaxBasis.compute(d.copy(kind=BizNationalTax.corporate,starting="50000000",additions="10000000",deductions="5000000")))
        assertTrue(runCatching{BizTaxBasis.compute(d.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizTaxBasis.compute(d.copy(deductions="150000000"))}.isFailure)
    }
}
