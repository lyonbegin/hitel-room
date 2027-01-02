package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth

class BizObligationCalendarTest {
    @Test fun nominalDatesAndPeriodsAreBoundTo2027(){
        val jan=BizObligationCalendar.candidates(YearMonth.of(2027,1))
        assertEquals("2026-12",jan.first{it.rule.id=="withholding-month"}.period)
        assertEquals("2026-H2",jan.first{it.rule.id=="withholding-half"}.period)
        assertTrue(jan.first{it.rule.id=="withholding-month"}.weekend)
        assertEquals("2026-H2",jan.first{it.rule.id=="employment-simple"}.period)
        val feb=BizObligationCalendar.candidates(YearMonth.of(2027,2))
        assertEquals("2027-01",feb.first{it.rule.id=="employment-simple"}.period)
        assertEquals("2027-02-28",feb.first{it.rule.id=="employment-simple"}.nominal.toString())
        assertTrue(BizObligationCalendar.candidates(YearMonth.of(2028,1)).isEmpty())
    }
    @Test fun fiscalYearClosingMonthIsNotGuessed(){
        val m=YearMonth.of(2027,3)
        assertTrue(BizObligationCalendar.candidates(m).none{it.rule.id=="corporate"})
        val c=BizObligationCalendar.candidates(m,12).first{it.rule.id=="corporate"}
        assertEquals("2026-12",c.period)
        assertEquals("2027-03-31",c.nominal.toString())
    }
    @Test fun actualDateAndApplicabilityMustBeUserConfirmed(){
        val c=BizObligationCalendar.candidates(YearMonth.of(2027,1)).first{it.rule.id=="withholding-month"}
        assertTrue(runCatching{BizObligationCalendar.register(c,"2027-01-11","공식 일정 확인",false)}.isFailure)
        assertTrue(runCatching{BizObligationCalendar.register(c,"2027-01-11","",true)}.isFailure)
        val event=BizObligationCalendar.register(c,"2027-01-11","공식 일정 확인",true)
        assertEquals("2027-01-11",event.date)
        assertEquals("none",event.recurrence)
        assertEquals(c.id,event.id)
        assertTrue(event.source.contains("2027-01-10"))
        assertTrue(BizObligationCalendar.officialSource(event.sourceUrl))
        assertFalse(BizObligationCalendar.officialSource("https://example.com"))
    }
}
