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
    @Test fun employeeScheduleOnlyExplicitDatesAndStaleSource(){
        val day=LocalDate.parse("2027-01-02")
        val d=BizDataset(id="staff-table",name="직원 일정",category="노무",columns=listOf("직원 ID","입사일","계약종료예정일","연차정산예정일","특수검진예정일"),
            rows=listOf(listOf("A001","2027-01-02","2027-01-10","2027-01-12","미확인")),origin="CSV")
        val tasks=setOf("B040","B035","B143")
        val result=BizCalendarIntake.candidates(d,tasks,day,day.plusDays(30))
        assertEquals(listOf("B040","B035"),result.map{it.taskId})
        assertTrue(result.none{it.title.contains("A001")})
        val e=result.first()
        assertTrue(BizCalendarIntake.sourceCurrent(e,listOf(d),tasks))
        assertFalse(BizCalendarIntake.sourceCurrent(e,emptyList(),tasks))
        assertFalse(BizCalendarIntake.sourceCurrent(e.copy(datasetFingerprint=null),listOf(d),tasks))
        assertFalse(BizCalendarIntake.sourceCurrent(e,listOf(d.copy(rows=listOf(d.rows.first().toMutableList().apply{set(0,"A002")}))),tasks))
        assertFalse(BizCalendarIntake.sourceCurrent(e,listOf(d.copy(rows=listOf(d.rows.first().toMutableList().apply{set(2,"2027-01-11")}))),tasks))
        assertTrue(BizCalendarIntake.sourceCurrent(e.copy(source="사용자 수정 일정"),emptyList(),tasks))
    }
    @Test fun immigrationDatesMustBeExplicitAndNeverExposeWorkerAlias(){
        val day=LocalDate.parse("2027-01-02")
        val d=BizDataset(id="immigration",name="체류 일정",category="행정",
            columns=listOf("직원 별칭","확인된 체류만료일","체류연장준비일","방문예약확인일","근무처변경준비일","확인 근거"),
            rows=listOf(listOf("비공개 직원","2027-01-31","2027-01-15","2027-01-18","미정","공식 원문 대조")),origin="직접 입력")
        val e=BizCalendarIntake.candidates(d,setOf("B087","B090","B089"),day,day.plusDays(30))
        assertEquals(listOf("B087","B090","B087"),e.map{it.taskId})
        assertTrue(e.none{it.title.contains("비공개 직원")||it.source.contains("비공개 직원")})
        assertTrue(e.all{BizCalendarIntake.sourceCurrent(it,listOf(d),setOf("B087","B090","B089"))})
        assertTrue(BizCalendarIntake.candidates(d,emptySet(),day,day.plusDays(30)).isEmpty())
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
    @Test fun disputeCalendarOnlyUsesExplicitPlannedDates(){
        val day=LocalDate.parse("2027-01-02")
        val labor=BizDataset(id="labor-case",name="사건 일정",category="노무",
            columns=listOf("사건 별칭","회신예정일","심문예정일","접수일"),
            rows=listOf(listOf("개별 사건 식별자료","2027-01-10","2027-01-20","2027-01-03")),origin="직접 입력")
        val events=BizCalendarIntake.candidates(labor,emptySet(),day,day.plusDays(30))
        assertEquals(2,events.size)
        assertTrue(events.all{it.taskId.isBlank()&&!it.title.contains("개별 사건")})
        val tax=BizDataset(id="tax-case",name="세무 일정",category="세무",
            columns=listOf("불복제출예정일","보완예정일"),rows=listOf(listOf("2027-01-11","2027-01-12")),origin="직접 입력")
        assertEquals(listOf("B015","B015"),BizCalendarIntake.candidates(tax,setOf("B015"),day,day.plusDays(30)).map{it.taskId})
    }
}
