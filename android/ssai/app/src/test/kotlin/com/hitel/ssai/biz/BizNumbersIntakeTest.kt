package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizNumbersIntakeTest{
    private fun t(id:String,n:String,domain:String)=BizTask(id,"업무",domain,"",emptyList(),listOf(n),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun importsSelectedMonthAndChecksSourceIntegrity(){
        val task=t("B001","tax_import","세무")
        val d=BizDataset(id="d",name="거래표",category="세무",columns=listOf("거래일","구분","공급가액","세액"),rows=listOf(listOf("2027-01-01","매출","1,000","100"),listOf("2027-02-01","매입","100","10")),origin="사용자")
        val profile=BizBusiness(id="b",ops=BizBusinessOps(datasets=listOf(d)))
        val p=BizNumbersIntake.preview(task,profile,d.id,"2027-01")
        assertEquals(1,p.included);assertEquals(1,p.excluded);assertEquals(1100L,p.summary["sales_gross"])
        assertTrue(BizNumbersIntake.valid(task,profile,p.data))
        assertFalse(BizNumbersIntake.valid(task,profile.copy(id="other"),p.data))
        assertFalse(BizNumbersIntake.valid(task,profile,p.data.copy(rows=p.data.rows.replace("1000","2000"))))
        assertFalse(BizNumbersIntake.valid(task,profile.copy(ops=BizBusinessOps()),p.data))
    }
    @Test fun payrollRequiresExplicitAmountsAndReconcilesReportedNet(){
        val task=t("B033","payroll_compute","노무")
        val d=BizDataset(id="d",name="급여",category="노무",columns=listOf("직원 ID","귀속월","기본급","수당","공제액","실지급액"),rows=listOf(listOf("직원A","202701","1000","0","100","900")),origin="사용자")
        val profile=BizBusiness(id="b",ops=BizBusinessOps(datasets=listOf(d)))
        val p=BizNumbersIntake.preview(task,profile,d.id,"2027-01")
        assertEquals(900L,p.summary["net_total"]);assertFalse(p.data.rows.contains("직원A"))
        val invalid=profile.copy(ops=BizBusinessOps(datasets=listOf(d.copy(rows=listOf(listOf("직원A","202701","1000","","100","900"))))))
        assertTrue(runCatching{BizNumbersIntake.preview(task,invalid,d.id,"2027-01")}.isFailure)
        val mismatch=profile.copy(ops=BizBusinessOps(datasets=listOf(d.copy(rows=listOf(listOf("직원A","202701","1000","0","100","800"))))))
        assertTrue(runCatching{BizNumbersIntake.preview(task,mismatch,d.id,"2027-01")}.isFailure)
    }
}
