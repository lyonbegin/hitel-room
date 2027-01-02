package com.hitel.ssai.biz

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BizIndustrySupplementTest{
    private val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
    private fun catalog()=BizIndustryCatalog.read{File(dir,it).readText()}
    private fun dataset()=BizDataset(id="extra",name="추가 원본",category="공통",columns=BizIndustrySupplement.columns,
        rows=listOf(listOf("특수 장비 정비","수리·설치·인테리어","전기설비 정비","사용자 조사"),listOf("동물 관련 서비스","기타·미분류","반려동물 관리","별도 원본")),origin="CSV")
    @Test fun dataImportIsSeparateAndSourceChangesInvalidate(){
        val d=dataset();val catalog=catalog();val ops=BizBusinessOps(datasets=listOf(d))
        val imported=BizIndustrySupplement.import(ops,d.id,BizCollection.hash(d),true)
        assertEquals(2,imported.industrySupplements.orEmpty().size)
        assertEquals(899,catalog.entries.size)
        assertTrue(BizIndustryRules.actual(catalog,imported).isEmpty())
        val first=imported.industrySupplements!!.first()
        val selected=BizIndustrySupplement.select(imported,first.id,true)
        BizOperations.validate(selected)
        assertTrue("전기" in BizIndustryRules.suggested(BizIndustryRules.actual(catalog,selected)))
        val p=BizBusiness(id="p",ops=selected)
        val changed=d.copy(rows=d.rows.mapIndexed{i,r->if(i==0)r.toMutableList().apply{set(0,"변경된 업종")} else r})
        val stale=selected.copy(datasets=listOf(changed))
        assertFalse(BizIndustrySupplement.current(first,stale))
        assertTrue(BizIndustryRules.actual(catalog,stale).isEmpty())
        assertNotEquals(BizSectorDutyReview.profileHash(p),BizSectorDutyReview.profileHash(p.copy(ops=stale)))
        assertTrue(runCatching{BizIndustrySupplement.import(stale,d.id,BizCollection.hash(d),true)}.isFailure)
        val refreshed=BizIndustrySupplement.import(stale,d.id,BizCollection.hash(changed),true)
        assertFalse(refreshed.industrySupplements!!.first().selected)
        assertTrue(BizIndustrySupplement.current(refreshed.industrySupplements.first(),refreshed))
        assertTrue(runCatching{BizIndustrySupplement.select(stale,first.id,true)}.isFailure)
    }
    @Test fun manualAndOriginalSelectionShareLimit(){
        val catalog=catalog();val ops=BizIndustrySupplement.manual(BizBusinessOps(),"반려동물 돌봄","기타·미분류","","직접",true)
        val e=ops.industrySupplements!!.single()
        val p=BizBusiness(id="p",ops=ops)
        val selected=BizIndustrySupplement.select(ops,e.id,true)
        assertNotEquals(BizSectorDutyReview.profileHash(p),BizSectorDutyReview.profileHash(p.copy(ops=selected)))
        assertTrue("동물" in BizIndustryRules.suggested(BizIndustryRules.actual(catalog,selected)))
        val ids=catalog.entries.filter{it.selectable}.take(20).map{it.id}
        assertTrue(runCatching{BizIndustryRules.select(catalog,selected,ids,true)}.isFailure)
        val full=BizIndustryRules.select(catalog,ops,ids,true)
        assertTrue(runCatching{BizIndustrySupplement.select(full,e.id,true)}.isFailure)
        val removed=BizIndustrySupplement.remove(selected,e.id,true)
        assertTrue(BizIndustryRules.actual(catalog,removed).isEmpty())
    }
}
