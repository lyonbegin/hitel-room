package com.hitel.ssai.biz

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BizScopeReviewTest{
    @Test fun scopeRecordsAndCalendarAreNotLegalDecisions(){
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val catalog=BizIndustryCatalog.read{File(dir,it).readText()}
        val id="KMG-0159"
        val entry=catalog.entries.single{it.id==id}
        val p=BizBusiness(id="scope",name="사업장",industry="웹",ops=BizBusinessOps(industrySourceIds=listOf(id)))
        assertTrue(BizScopeReview.eligible(id))
        assertTrue(BizScopeReview.eligible("SMG-0694"))
        assertFalse(BizScopeReview.eligible("NVR-0227"))
        assertFalse(BizScopeReview.eligible("NVR-0248"))
        assertEquals("업무범위 확인 기록 없음",BizScopeReview.status(p,id))
        assertTrue(runCatching{BizScopeReview.save(p,id,"현재 업무범위만 확인","제작", "계약 확인","2027-01-02",false)}.isFailure)
        assertTrue(runCatching{BizScopeReview.save(p,id,"면제", "제작","근거","2027-01-02",true)}.isFailure)
        val saved=p.copy(ops=BizScopeReview.save(p,id,"현재 업무범위만 확인","쇼핑몰 디자인 납품","고객 계약 확인","2027-01-02",true))
        BizOperations.validate(saved.ops!!)
        assertEquals("현재 업무범위만 확인",BizScopeReview.status(saved,id))
        val event=BizScopeReview.event(saved,entry,"2027-01-20","사업 범위 재확인",true)
        BizOperations.validateEvent(event)
        assertTrue(BizScopeReview.source(event))
        assertTrue(event.taskId.isBlank())
        assertTrue(BizScopedPermit.eventCurrent(saved,event))
        assertFalse(BizScopedPermit.eventCurrent(saved.copy(region="변경"),event))
        assertFalse(BizScopedPermit.eventCurrent(saved.copy(ops=saved.ops!!.copy(industrySourceIds=emptyList())),event))
        val changed=saved.copy(ops=BizScopeReview.save(saved,id,"별도 영업 확인 필요","온라인 판매","새 계약 확인","2027-01-03",true))
        assertFalse(BizScopedPermit.eventCurrent(changed,event))
    }
}
