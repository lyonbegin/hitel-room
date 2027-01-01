package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

class BizOperationsTest {
    @Test fun monthlyRecurrenceKeepsOriginalAnchorAndCompletionIsPerDate(){
        val e=BizScheduleEvent(title="급여",category="노무",date="2027-01-31",recurrence="monthly")
        val a=LocalDate.parse("2027-02-01");val b=LocalDate.parse("2027-03-31")
        val occurrences=BizOperations.occurrences(e,a,b)
        assertEquals(listOf("2027-02-28","2027-03-31"),occurrences.map{it.date.toString()})
        val done=BizOperations.complete(e,LocalDate.parse("2027-02-28"),true)
        assertTrue(BizOperations.occurrences(done,a,b).first().completed)
        assertFalse(BizOperations.occurrences(done,a,b).last().completed)
    }
    @Test fun calendarScopesBusinessAndPreservesCaseDeadline(){
        val p=BizBusiness(id="a",name="A",ops=BizBusinessOps(events=listOf(BizScheduleEvent(title="내 일정",category="공통",date="2027-01-11"))))
        val a=BizRecord("a1","B003","A",businessRef="a",deadlines=listOf(BizDeadline(title="신고",date="2027-01-10",source="확인")))
        val b=a.copy(id="b1",businessRef="b")
        val items=BizOperations.calendar(p,listOf(a,b),null,LocalDate.parse("2027-01-01"),LocalDate.parse("2027-01-31"))
        assertEquals(2,items.size);assertTrue(items.first().caseDeadline)
        assertEquals("a1",items.first().event.caseId)
        assertFalse(p.fields().containsKey("ops"))
    }
    @Test fun csvHandlesQuotingKoreanAndMultiline(){
        val text="일자,이름,내용\r\n2027-01-01,홍,\"가,나\n다\"\r\n"
        val data=BizSpreadsheet.parse(text.toByteArray(),"자료.csv","세무")
        assertEquals(listOf("일자","이름","내용"),data.columns)
        assertEquals("가,나\n다",data.rows.single()[2])
        assertTrue(String(BizSpreadsheet.csv(listOf("값"),listOf(listOf("=1+1")))).contains("'=1+1"))
        assertTrue(runCatching{BizSpreadsheet.parse("a,a\nx,y".toByteArray(),"a.csv","세무")}.isFailure)
    }
    @Test fun xlsxReadsSingleSheetInlineAndNumber(){
        val bytes=ByteArrayOutputStream()
        ZipOutputStream(bytes).use{z->
            fun write(name:String,value:String){z.putNextEntry(ZipEntry(name));z.write(value.toByteArray());z.closeEntry()}
            write("xl/workbook.xml","""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sheet1" r:id="rId1"/></sheets></workbook>""")
            write("xl/_rels/workbook.xml.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="worksheets/sheet1.xml"/></Relationships>""")
            write("xl/worksheets/sheet1.xml","""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row><c r="A1" t="inlineStr"><is><t>항목</t></is></c><c r="B1" t="inlineStr"><is><t>금액</t></is></c></row><row><c r="A2" t="inlineStr"><is><t>매출</t></is></c><c r="B2"><v>1000</v></c></row></sheetData></worksheet>""")
        }
        val result=BizSpreadsheet.parse(bytes.toByteArray(),"테스트.xlsx","세무")
        assertEquals(listOf("매출","1000"),result.rows.single())
    }
    @Test fun calendarFileRejectsUnknownTasksAndExportsRecurrence(){
        val d=BizDataset(name="일정",category="공통",columns=BizCalendarFiles.columns,rows=listOf(listOf("월 마감","2027-01-31","세무","매월","B001","사용자")),origin="CSV")
        val event=BizCalendarFiles.import(d,setOf("B001")).single()
        assertEquals("monthly",event.recurrence)
        assertTrue(String(BizCalendarFiles.ics(listOf(event))).contains("RDATE;VALUE=DATE:20270228,20270331"))
        assertTrue(runCatching{BizCalendarFiles.import(d,emptySet())}.isFailure)
    }
    @Test fun publicTaxScheduleRequiresMatchingMonth(){
        val html="""<table><tr><th>월</th><th>일</th><th>일정</th><th>비고</th></tr><tr><td>01</td><td>11</td><td>원천세 신고 납부</td><td>2026.12월분</td></tr><tr><td>02</td><td>11</td><td>다른 월</td><td></td></tr></table>"""
        val events=BizOfficialCalendar.parse(html,java.time.YearMonth.of(2027,1))
        assertEquals("B003",events.single().taskId);assertEquals("2027-01-11",events.single().date)
        assertTrue(BizOfficialCalendar.isOfficial(events.single().sourceUrl))
        assertTrue(runCatching{BizOfficialCalendar.parse(html,java.time.YearMonth.of(2027,3))}.isFailure)
    }
    @Test fun remindersAndOfficialDatesAreExplicit(){
        val today=LocalDate.parse("2027-01-04")
        val e=BizOperations.officialJanuary2027().first()
        assertEquals("2027-01-11",e.date)
        assertTrue(BizOperations.dueForReminder(BizOccurrence(e,LocalDate.parse(e.date)),today))
        assertTrue(BizProviderAuth.guides.all{BizReferences.safeUrl(it.url)})
        assertTrue(listOf("B041","B044","B078","B079","B081","B082","B083","B087","B088","B089","B092","B113","B120","B127","B132","B069").all{BizPortals.route(it)!=null})
    }
}
