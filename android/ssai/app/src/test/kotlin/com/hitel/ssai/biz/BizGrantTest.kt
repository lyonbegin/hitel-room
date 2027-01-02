package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class BizGrantTest {
    @Test fun savesDeadlinesAndReplacesChangedDatesWithoutTouchingOtherEvents(){
        val p=BizGrantProject(title="관심 공고",noticeUrl="https://www.sbiz24.kr/?menu_id=220400",closingDate="2027-01-10",closingTime="16:00",settlementDate="2027-03-30")
        val old=BizScheduleEvent(title="기존",category="세무",date="2027-01-20")
        val a=BizGrant.save(BizBusinessOps(events=listOf(old)),p,true)
        assertEquals(3,a.events.size)
        val target=a.events.single{it.id.endsWith("-apply")}
        val b=a.copy(events=a.events.map{if(it.id==target.id)BizOperations.complete(it,LocalDate.parse("2027-01-10"),true) else it})
        val c=BizGrant.save(b,p.copy(closingDate="2027-01-15"),true)
        assertEquals(listOf("2027-01-15"),c.events.filter{it.id==target.id}.map{it.date})
        assertTrue(c.events.single{it.id==target.id}.completedDates.isEmpty())
        assertEquals(listOf(old),BizGrant.remove(c,p).events)
        assertFalse(BizGrant.ready(p))
        assertTrue(BizGrant.ready(p.copy(checks=BizGrant.checklist.associateWith{"공고와 대조 완료"},documents=listOf("신청서"),prepared=listOf("신청서"))))
        assertFalse(BizGrant.safeUrl(p.provider,"https://www.sbiz24.kr.attacker.example/"))
        assertTrue(runCatching{BizGrant.save(a,p,false)}.isFailure)
    }
}
