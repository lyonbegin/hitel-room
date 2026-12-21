package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class StudyTest {
    @Test fun completionRequiresAllEvidence(){
        val day=Day(goal="지수법칙",quantity=3)
        val result=Receipt("met",3,true,true,"설명 확인")
        assertFalse(day.accept(result.copy(progress=2)).done)
        assertFalse(day.accept(result.copy(required=false)).done)
        assertFalse(day.accept(result.copy(understood=false)).done)
        assertFalse(day.accept(result.copy(progress=4)).done)
        assertTrue(day.accept(result).done)
    }
    @Test fun revisionClearsSelection(){
        val p=Plan(subject="영어",choice="first",confirmed=true).revise("고1 수학 10분씩 3문제", listOf("영어","수학"))
        assertEquals(10,p.minutes)
        assertEquals(3,p.quantity)
        assertEquals("수학",p.subject)
        assertFalse(p.confirmed)
        assertTrue(p.choice.isEmpty())
    }
}
