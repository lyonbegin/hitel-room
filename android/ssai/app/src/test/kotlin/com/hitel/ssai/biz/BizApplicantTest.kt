package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizApplicantTest{
    @Test fun draftingUsesOnlyConfirmedApplicantFacts(){
        val d=BizApplicantData("회계","신입","교육 없음","엑셀","장부 정리 실습","",true)
        val text=BizApplicant.draft(d)
        assertTrue(text.contains("장부 정리 실습"));assertTrue(text.contains("신입"));assertFalse(text.contains("지원 동기"))
        assertTrue(runCatching{BizApplicant.draft(d.copy(confirmed=false))}.isFailure)
        assertTrue(runCatching{BizApplicant.draft(d.copy(education=""))}.isFailure)
    }
}
