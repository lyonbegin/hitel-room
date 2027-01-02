package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BizCalendarIntakeTest {
    @Test fun tableDatesAreCandidatesAndExcludePersonalDetails(){
        val d=BizDataset(id="table",name="모집 자료",category="구인",columns=listOf("공고명","접수마감","면접일"),
            rows=listOf(listOf("개인 정보","2027-01-11","2027-01-12"),listOf("비공개","01/11/27","2027-02-01")),origin="CSV")
        val from=LocalDate.parse("2027-01-01");val to=from.plusDays(30)
        val events=BizCalendarIntake.candidates(d,setOf("B094","B095"),from,to)
        assertEquals(listOf("B094","B095"),events.map{it.taskId})
        assertTrue(events.none{it.title.contains("개인 정보")})
        assertEquals(events.map{it.id},BizCalendarIntake.candidates(d,setOf("B094","B095"),from,to).map{it.id})
        assertTrue(BizCalendarIntake.candidates(d,emptySet(),from,to).isEmpty())
    }
    @Test fun queueSeparatesCompletedAndPreparation(){
        val day=LocalDate.parse("2027-01-10")
        fun occurrence(offset:Long,done:Boolean=false):BizOccurrence{
            val date=day.plusDays(offset)
            return BizOccurrence(BizScheduleEvent(title="업무",category="공통",date=date.toString(),
                preparationDays=7,completedDates=if(done)listOf(date.toString()) else emptyList()),date)
        }
        val items=BizCalendarIntake.queue(listOf(occurrence(-1),occurrence(0),occurrence(7),occurrence(8),occurrence(0,true)),day)
        assertEquals(setOf("기한 경과","오늘","준비 시작","예정"),items.keys)
        assertEquals(1,items.getValue("오늘").size)
    }
}
