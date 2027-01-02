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
    @Test fun explicitDatesFromNewBusinessDomainsAndSupportWithoutTask(){
        val day=LocalDate.parse("2027-01-02")
        fun dates(cat:String,columns:List<String>,row:List<String>,tasks:Set<String>)=
            BizCalendarIntake.candidates(BizDataset(name="일정",category=cat,columns=columns,rows=listOf(row),origin="직접 입력"),tasks,day,day.plusDays(30))
        assertEquals("B019",dates("세무",listOf("납부기한"),listOf("2027-01-15"),setOf("B019")).single().taskId)
        assertEquals(listOf("B033","B038"),dates("노무",listOf("급여예정일","보험납부기한"),listOf("2027-01-10","2027-01-15"),setOf("B033","B038")).map{it.taskId})
        assertEquals(3,dates("행정",listOf("신청마감일","보완마감일","정산마감일"),listOf("2027-01-03","2027-01-05","2027-01-20"),emptySet()).size)
        assertEquals("",dates("광고",listOf("광고종료예정일"),listOf("2027-01-15"),emptySet()).single().taskId)
        assertTrue(dates("노무",listOf("지급일"),listOf("2027-01-10"),setOf("B033")).isEmpty())
        assertEquals("B131",dates("안전·보건관리",listOf("개선조치기한"),listOf("2027-01-20"),setOf("B131")).single().taskId)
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
