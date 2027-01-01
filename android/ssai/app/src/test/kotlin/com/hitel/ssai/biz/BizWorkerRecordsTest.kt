package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizWorkerRecordsTest{
    private fun task(id:String,tool:String)=BizTask(id,"근로자","노무","",emptyList(),listOf(tool),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun employeeRecordsRejectMissingAndDuplicate(){
        val row=listOf("E1","2026-01-01","2000000","2400","정규","건강보험")
        val x=BizWorkerTable(BizWorkerRecords.columns("B036"),listOf(row),"자료","b",true)
        BizWorkerRecords.validate("B036",x)
        assertTrue(runCatching{BizWorkerRecords.validate("B036",x.copy(rows=listOf(row,row)))}.isFailure)
        assertTrue(runCatching{BizWorkerRecords.validate("B036",x.copy(rows=listOf(row.toMutableList().also{it[1]="2026-02-30"})))}.isFailure)
        assertFalse(BizWorkerRecords.summary(task("B036","worker_record"),x).toString().contains("E1"))
    }
    @Test fun insuranceMismatchReturnsCountsNotIndividualAmounts(){
        val row=listOf("E1","2026-01-01","100","200","300","300","없음")
        val x=BizWorkerTable(BizWorkerRecords.columns("B038"),listOf(row),"자료","b",true)
        val s=BizWorkerRecords.summary(task("B038","insurance_data"),x)
        assertEquals(1,s["employee_amount_mismatch_rows"]);assertEquals(0,s["employer_amount_mismatch_rows"])
        assertFalse(s.toString().contains("E1"))
    }
    @Test fun dateAndImportValidation(){
        val cols=BizWorkerRecords.columns("B037")
        val r=listOf("E1","2026-01-01","2025-12-31","자진퇴사","0","고용보험")
        val d=BizDataset(name="표",category="노무",columns=cols,rows=listOf(r),origin="직접")
        assertTrue(runCatching{BizWorkerRecords.fromDataset("B037",d,"b")}.isFailure)
        val valid=d.copy(rows=listOf(r.toMutableList().also{it[2]="2026-12-31"}))
        assertEquals("b",BizWorkerRecords.fromDataset("B037",valid,"b").businessRef)
    }
}
