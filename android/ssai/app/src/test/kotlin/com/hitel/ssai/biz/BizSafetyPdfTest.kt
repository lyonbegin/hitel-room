package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizSafetyPdfTest{
    @Test fun detectsRepeatedLinesAndChanges(){
        val d=BizSafetyPdf.compare("A\nB\nB"," A \nC\nB")
        assertEquals(listOf("B"),d.removed);assertEquals(listOf("C"),d.added)
        assertFalse(d.orderChanged)
    }
    @Test fun orderAndEmpty(){
        assertTrue(BizSafetyPdf.compare("A\nB","B\nA").orderChanged)
        assertTrue(runCatching{BizSafetyPdf.compare("","A")}.isFailure)
    }
}
