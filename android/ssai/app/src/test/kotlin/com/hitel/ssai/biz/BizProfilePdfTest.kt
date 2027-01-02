package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizProfilePdfTest{
    @Test fun extractsOnlyExplicitLabelsAndRejectsInvalidDates(){
        val fields=BizProfilePdf.candidates("사 업 자 등 록 번 호 : 123-45-67890\n대표자명: 홍길동 법인등록번호: 123456-1234567\n개업일: 2020년 2월 29일\n개업일: 2021-02-29\n임의 번호 9876543210\n과세유형: 일반과세자")
        assertEquals("1234567890",fields.single{it.field=="사업자등록번호"}.value)
        assertEquals("홍길동",fields.single{it.field=="대표자"}.value)
        assertEquals("2020-02-29",fields.single{it.field=="개업일"}.value)
        assertFalse(fields.any{it.value=="9876543210"})
    }
    @Test fun selectedValuesHaveDocumentHashAndLocalSource(){
        val found=BizProfilePdf.candidates("사업자등록번호: 123-45-67890")
        val origin=BizDocumentOrigin("사업자등록증명.jpg","a".repeat(64),"image-ocr")
        val p=BizProfilePdf.save(BizBusinessOps(),"정부24",origin,found,mapOf("사업자등록번호" to "1234567890"),"2027-01-02",true)
        assertEquals("1234567890",p.identity.businessNumber)
        assertEquals(origin,p.datasets.single().documentOrigin)
        assertTrue(BizProfileSources.valid(p,"사업자등록번호"))
        assertTrue(runCatching{BizProfilePdf.save(BizBusinessOps(),"정부24",origin,found,mapOf("사업자등록번호" to "0000000000"),"2027-01-02",true)}.isFailure)
    }
}
