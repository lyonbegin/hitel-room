package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class BizDutyPlanTest{
    @Test fun onlyMatchedFuturePreparationsAreCreatedAndManualEventsAreKept(){
        val now=LocalDate.parse("2027-01-02")
        val own=BizScheduleEvent(title="내 일정",category="공통",date="2027-02-01")
        val facts=BizDutyFacts("2027-01-02",vat="간이",answers=mapOf("withhold" to "예","halfApproved" to "아니오"))
        val ops=BizBusinessOps(dutyFacts=facts,events=listOf(own))
        val tasks=setOf("B003","B007")
        val a=BizDutyPlan.sync(ops,2027,now,tasks,true)
        assertEquals(14,a.events.size)
        assertTrue(a.events.filter{it.id!=own.id}.all{it.id.startsWith(BizDutyPlan.prefix)&&it.source.contains("법정기한")})
        assertEquals(a.events,BizDutyPlan.sync(a,2027,now,tasks,true).events)
        val switched=a.copy(dutyFacts=facts.copy(vat="면세",answers=emptyMap()))
        assertEquals(listOf(own),BizDutyPlan.sync(switched,2027,now,tasks,true).events)
        assertTrue(runCatching{BizDutyPlan.sync(ops,2027,now,tasks,false)}.isFailure)
        val annual=BizDutyPlan.preview(ops.copy(dutyFacts=facts.copy(answers=mapOf("harassment" to "예","disability" to "예"))),2027,now,tasks)
        assertEquals(2,annual.count{it.id.contains("annual-2027")})
        assertTrue(annual.filter{it.id.contains("annual-2027")}.all{it.date=="2027-01-02"&&it.source.contains("법정기한 아님")})
    }
}
