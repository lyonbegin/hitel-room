package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizNumbersTest {
    private fun data(rows:String,matches:String="")=BizLocalData("2027-01",rows,matches)
    private fun taxes()=BizNumbers.taxHeader+"\nT1\t2027-01-02\t매출\t100000\t10000\nT2\t2027-01-03\t매입\t30000\t3000"
    private fun wages()=BizNumbers.payHeader+"\nW1\t1000000\t100000\t80000\nW2\t500000\t0\t50000"
    @Test fun monthlyTotals(){
        val rows=BizNumbers.trades(data(taxes()))
        val t=BizNumbers.tradeTotals(rows)
        assertEquals(100000L,t["sales_net"]);assertEquals(110000L,t["sales_gross"])
        assertEquals(33000L,t["purchase_gross"]);assertEquals(3000L,t["purchase_vat_recorded"])
    }
    @Test fun bankComparisonDoesNotTreatMissingAsMatched(){
        val rows=BizNumbers.trades(data(taxes()))
        val d=data(taxes(),BizNumbers.matchHeader+"\nT1\t109000\nT3\t1")
        val m=BizNumbers.compare(rows.associate{it.id to it.gross},d)
        assertEquals(0,m.matched);assertEquals(1,m.missing);assertEquals(1,m.extra);assertEquals(1,m.different);assertFalse(m.clean)
    }
    @Test fun salaryInputArithmetic(){
        val rows=BizNumbers.payroll(data(wages()))
        assertEquals(1020000L,rows.first().net)
        assertEquals(1470000L,BizNumbers.payTotals(rows)["net_total"])
    }
    @Test fun salaryPaymentReconciliation(){
        val rows=BizNumbers.payroll(data(wages()))
        val d=data(wages(),BizNumbers.matchHeader+"\nW1\t1020000\nW2\t450000")
        val m=BizNumbers.compare(rows.associate{it.id to it.net},d)
        assertTrue(m.clean);assertEquals(2,m.matched)
    }
    @Test fun rejectsDuplicateAndWrongPeriod(){
        assertTrue(runCatching{BizNumbers.trades(data(taxes()+"\nT1\t2027-01-05\t매입\t1\t0"))}.isFailure)
        assertTrue(runCatching{BizNumbers.trades(data(taxes().replace("2027-01-02","2027-02-02")))}.isFailure)
    }
    @Test fun rejectsInvalidMoneyAndOverDeduction(){
        assertTrue(runCatching{BizNumbers.payroll(data(wages().replace("80000","2000000")))}.isFailure)
        assertTrue(runCatching{BizNumbers.trades(data(taxes().replace("100000","100,000")))}.isFailure)
    }
    @Test fun rejectsMissingOrExtraColumns(){
        assertTrue(runCatching{BizNumbers.trades(data(taxes()+"\nT3\t2027-01-05\t매입\t1"))}.isFailure)
        assertTrue(runCatching{BizNumbers.payroll(data(wages()+"\nW3\t1\t0\t0\t1"))}.isFailure)
    }
    @Test fun insuranceRowsKeepEmployeeAndEmployerSeparate(){
        val rows=BizNumbers.insurance(data(BizNumbers.insuranceHeader+"\nA1\t국민연금\t45000\t45000\t45000\t45000\nA2\t국민연금\t40000\t40000\t41000\t39000"))
        assertTrue(rows.first().consistent)
        assertFalse(rows.last().consistent)
        val summary=BizNumbers.insuranceTotals(rows)
        assertEquals(1,summary["different"])
        val groups=summary["by_insurance"] as Map<*,*>
        val pension=groups["국민연금"] as Map<*,*>
        assertEquals(1000L,pension["employee_difference"])
        assertEquals(-1000L,pension["employer_difference"])
    }
    @Test fun insuranceRejectsInvalidInputs(){
        val head=BizNumbers.insuranceHeader
        assertTrue(runCatching{BizNumbers.insurance(data(head+"\nA1\t기타\t0\t0\t0\t0"))}.isFailure)
        assertTrue(runCatching{BizNumbers.insurance(data(head+"\nA1\t건강보험\t0\t0\t-1\t0"))}.isFailure)
        assertTrue(runCatching{BizNumbers.insurance(data(head+"\nA1\t건강보험\t0\t0\t0\t0\nA1\t고용보험\t0\t0\t0\t0"))}.isFailure)
    }
}
