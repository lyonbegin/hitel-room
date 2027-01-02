package com.hitel.ssai.biz

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BizIndustryCatalogTest{
    private val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
    private fun industries()=BizIndustryCatalog.read{File(dir,it).readText()}
    private fun duties()=BizSectorDutyCatalog.parse(File(dir,"sector_duties.json").readText())
    @Test fun sourceCountsAndSelection(){
        val c=industries()
        assertEquals(899,c.entries.size)
        assertEquals(mapOf("크몽" to 317,"숨고" to 413,"네이버 플레이스" to 77,"당근" to 92),c.entries.groupingBy{it.platform}.eachCount())
        assertEquals(891,c.entries.count{it.selectable})
        val e=c.entries.first{it.selectable}
        val selected=BizIndustryRules.select(c,BizBusinessOps(),listOf(e.id),true)
        BizOperations.validate(selected)
        assertEquals(listOf(e),c.selected(selected.industrySourceIds.orEmpty()))
        assertTrue(runCatching{BizIndustryRules.select(c,selected,listOf(c.entries.first{!it.selectable}.id),true)}.isFailure)
        assertTrue(runCatching{BizIndustryRules.select(c,selected,listOf(e.id),false)}.isFailure)
        assertTrue(runCatching{BizIndustryRules.select(c,selected,listOf("KMG-999999"),true)}.isFailure)
        assertTrue(BizIndustryRules.suggested(emptyList()).isEmpty())
        assertTrue("세무" in BizIndustryRules.suggested(listOf(e)))
    }
    @Test fun specificPermitCoverageDistinguishesUnreviewed(){
        val c=industries();val rs=BizIndustryPermitMapping.reviews(c)
        assertEquals(899,rs.size)
        assertEquals(557,rs.count{it.candidates.isNotEmpty()})
        assertEquals(0,rs.count{it.status=="개별 인허가 조사 필요"})
        assertEquals(33,rs.count{it.scopeKind=="worker"})
        assertEquals(301,rs.count{it.scopeKind in setOf("scope","customer","unresolved")})
        assertTrue(rs.filter{it.scopeKind!=null}.all{it.scopeNote!=null&&it.scopeSource?.let({url->BizReferences.safeUrl(url)})==true})
        assertTrue(BizIndustryScopeMapping.ids().none{candidateId->rs.single{it.entry.id==candidateId}.candidates.isNotEmpty()})
        assertEquals(301,BizScopeDetailMapping.ids().size)
        assertEquals(BizIndustryScopeMapping.ids(),BizScopeDetailMapping.ids())
        BizScopeDetailMapping.ids().forEach{id->
            val detail=BizScopeDetailMapping.detail(id)!!
            val review=rs.single{it.entry.id==id}
            assertTrue(review.scopeNote!!.contains(detail.question))
            assertEquals(detail.evidence,review.scopeSource)
            assertTrue(BizReferences.safeUrl(detail.evidence))
        }
        assertEquals(8,rs.count{it.status=="영업 분류 아님"})
        assertEquals(rs.filter{it.scopeKind=="worker"}.map{it.entry.id}.toSet(),BizNonBusinessRoleMapping.workerIds())
        assertEquals(c.entries.filter{!it.selectable}.map{it.id}.toSet(),BizNonBusinessRoleMapping.reservationIds())
        assertTrue(rs.filter{it.scopeKind=="worker"||it.scopeKind=="reservation"}.all{it.candidates.isEmpty()&&it.scopeNote!!.isNotBlank()})
        assertTrue(rs.filter{it.scopeCommonSource!=null}.all{BizReferences.safeUrl(it.scopeCommonSource!!)})
        rs.flatMap{it.candidates}.forEach{assertNotNull(BizIndustryPermit.rule(it.ruleId));assertTrue(BizReferences.safeUrl(it.source));assertTrue(it.condition.isNotBlank())}
        fun candidate(id:String)=rs.single{it.entry.id==id}.candidates.map{it.ruleId}
        assertEquals(listOf("hospital"),candidate("NVR-0248"))
        assertEquals(listOf("clinic"),candidate("NVR-0249"))
        assertEquals(listOf("farmstay","hygiene"),candidate("NVR-0253"))
        assertEquals(listOf("tutor","teaching-room","academy"),candidate("SMG-0610"))
        assertEquals(listOf("freight","freight-broker"),candidate("SMG-0139"))
        assertEquals(listOf("elder-care","longterm-care"),candidate("NVR-0251"))
        assertEquals(listOf("electric"),candidate("DGN-0015"))
        assertEquals(listOf("tank-clean"),candidate("SMG-0114"))
        assertEquals(listOf("theme-permit","theme-report"),candidate("NVR-0291"))
        assertEquals(listOf("construction","demolition-permit","demolition-report"),candidate("DGN-0034"))
        assertTrue(candidate("SMG-0120").isEmpty()) // appliance cleaning is not laundry operation
        assertTrue(candidate("KMG-0159").isEmpty()) // Cafe24 is not a cafe
        assertEquals("scope",rs.single{it.entry.id=="KMG-0159"}.scopeKind)
        assertTrue(candidate("SMG-0694").isEmpty()) // worker listing is not a restaurant operator
        assertNotNull(rs.single{it.entry.id=="SMG-0694"}.scopeNote)
        assertEquals(listOf("academy"),candidate("SMG-0659")) // exam prep is not real estate agency
        assertEquals(listOf("lawyer"),candidate("KMG-0540"))
        assertEquals(listOf("insurance-sales"),candidate("SMG-0836"))
        assertEquals(listOf("game","value-telecom"),candidate("SMG-0793"))
        assertEquals(listOf("drone"),candidate("KMG-0418"))
        assertEquals(listOf("publisher","ecommerce"),candidate("KMG-0480"))
        assertEquals(listOf("sewage"),candidate("SMG-0759"))
        assertEquals(listOf("warehouse"),candidate("DGN-0003"))
        assertEquals(listOf("wildlife-capture"),candidate("SMG-0133"))
        assertEquals(listOf("water-leisure"),candidate("SMG-0835"))
        assertEquals(listOf("art-service"),candidate("SMG-0565"))
        assertEquals(listOf("van-business","card-terminal"),candidate("SMG-0821"))
        assertEquals(listOf("moto-tuning"),candidate("SMG-0149"))
        assertEquals(listOf("food-disposer-cert"),candidate("SMG-0740"))
        assertEquals(listOf("crowd-broker"),candidate("SMG-0808"))
        assertEquals(listOf("franchise-disclosure"),candidate("SMG-0810"))
        assertEquals(2,rs.count{it.scopeKind=="unresolved"})
        assertEquals(listOf("water-discharge"),candidate("SMG-0151"))
        assertEquals(listOf("card-recruit"),candidate("SMG-0843"))
    }
    @Test fun sourceReviewAndCalendarFingerprint(){
        val c=duties();assertEquals(122,c.entries.size)
        assertEquals(118,c.entries.count{it.type=="법정 의무·행정절차 검토"})
        assertEquals(4,c.entries.count{it.type.startsWith("현장 점검")})
        val e=c.entries.first();val p=BizBusiness(id="fixture",name="사업장",industry="음식")
        assertEquals("미검토",BizSectorDutyReview.status(p,e))
        assertTrue(runCatching{BizSectorDutyReview.event(p,e,"2027-01-12","근거",true)}.isFailure)
        val saved=p.copy(ops=BizSectorDutyReview.save(p,e,"사용자가 적용 확인","2027-01-02","확인 자료",true))
        BizOperations.validate(saved.ops!!)
        assertEquals("사용자가 적용 확인",BizSectorDutyReview.status(saved,e))
        val event=BizSectorDutyReview.event(saved,e,"2027-01-12","직접 확인",true)
        BizOperations.validateEvent(event)
        assertTrue(BizSectorDutyReview.eventCurrent(saved,event,c))
        assertFalse(BizSectorDutyReview.eventCurrent(saved.copy(industry="다른 업종"),event,c))
        assertEquals("자료·조건 재확인 필요",BizSectorDutyReview.status(saved,e.copy(condition="변경")))
        val reviewed=saved.copy(ops=BizSectorDutyReview.save(saved,e,"사용자가 적용 확인","2027-01-03","다시 확인",true))
        assertFalse(BizSectorDutyReview.eventCurrent(reviewed,event,c))
        val stale=reviewed.copy(ops=reviewed.ops!!.copy(events=listOf(event.copy(completedDates=listOf(event.date)))))
        val refreshed=BizSectorDutyReview.register(stale,e,event.date,"새 근거",c,true)
        assertEquals(1,refreshed.events.size)
        assertTrue(refreshed.events.single().completedDates.isEmpty())
        assertTrue(BizSectorDutyReview.eventCurrent(stale.copy(ops=refreshed),refreshed.events.single(),c))
        assertTrue(runCatching{BizSectorDutyReview.register(stale.copy(ops=refreshed),e,event.date,"중복",c,true)}.isFailure)
        assertFalse(BizSectorDutyReview.eventCurrent(saved,event,null))
        assertTrue(runCatching{BizSectorDutyReview.event(saved,e,"2027-02-30","근거",true)}.isFailure)
    }
}
