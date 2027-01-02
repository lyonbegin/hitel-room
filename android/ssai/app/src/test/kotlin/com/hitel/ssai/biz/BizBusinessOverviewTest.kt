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
    @Test fun readinessCountsOnlyCanonicalOrVerifiedMappedRows(){
        val t=BizDatasetMapping.templates.first{it.id=="land-use"}
        val cols=t.fields.map{it.name}
        val d=BizDataset(id="land",name="표준 필지",category=t.category,columns=cols,
            rows=listOf(listOf("주소","지역","제한","2027-01-02",""),listOf("주소2","","","","")),origin="직접 입력")
        val raw=d.copy(id="raw",columns=listOf("소재지"),rows=listOf(listOf("주소")))
        val p=BizBusiness(id="a",ops=BizBusinessOps(datasets=listOf(d,raw)))
        val status=BizBusinessOverview.templates(p,"행정").single{it.id==t.id}
        assertEquals(1,status.tables);assertEquals(1,status.completeRows);assertEquals(1,status.incompleteRows)
        val source=BizDataset(id="source",name="원본",category=t.category,columns=listOf("주소","조회일"),
            rows=listOf(listOf("필지","2027-01-02")),origin="CSV")
        val mapped=BizDatasetMapping.create(source,t,BizDatasetMapping.suggest(source,t),true)
        val changed=source.copy(rows=listOf(listOf("필지","2027-01-03")))
        val stale=BizBusinessOverview.templates(p.copy(ops=BizBusinessOps(datasets=listOf(changed,mapped))),"행정").single{it.id==t.id}
        assertEquals(0,stale.tables);assertEquals(1,stale.staleTables)
    }
}
