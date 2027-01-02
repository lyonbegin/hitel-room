package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizBusinessOverviewTest{
    @Test fun dataAndCasesAreScopedToSelectedBusiness(){
        val t=BizTask("B001","업무","세무","",emptyList(),emptyList(),"","",emptyList(),"",emptyList(),"","","","")
        val d=BizDataset(name="자료",category="세무",columns=listOf("금액"),rows=listOf(listOf("100")),origin="CSV",importedAt=10)
        val p=BizBusiness(id="a",ops=BizBusinessOps(datasets=listOf(d)))
        val own=BizRecord("a1",t.id,"업무",businessRef="a")
        val other=own.copy(id="b1",businessRef="b")
        val r=BizBusinessOverview.rows(p,listOf(t),listOf(own,other)).first{it.domain=="세무"}
        assertEquals(1,r.registeredTasks);assertEquals(1,r.ownCases);assertEquals(1,r.dataTables);assertEquals(1,r.dataRows);assertEquals(10L,r.latestImport)
    }
}
