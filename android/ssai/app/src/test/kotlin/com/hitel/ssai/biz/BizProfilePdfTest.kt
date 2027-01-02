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
    @Test fun registrationFieldsAreExplicitAndDocumentBusinessMustMatch(){
        val found=BizProfilePdf.candidates("사업자등록번호: 123-45-67890\n상호(법인명): 시험 업체\n업태: 서비스 종목: 교육\n업종코드: 123456")
        assertEquals("시험 업체",found.single{it.field=="등록상호"}.value)
        assertEquals("서비스",found.single{it.field=="등록업태"}.value)
        assertEquals("교육",found.single{it.field=="등록종목"}.value)
        val origin=BizDocumentOrigin("fixture.pdf","b".repeat(64))
        val p=BizBusinessOps(identity=BizIdentity(businessNumber="1234567890"))
        val linked=BizProfilePdf.save(p,"홈택스",origin,found,mapOf("등록업종코드" to "123456"),"2027-01-02",true)
        assertEquals("123456",linked.identity.registeredCode)
        assertTrue(BizProfileSources.valid(linked,"등록업종코드"))
        assertTrue(runCatching{BizProfilePdf.save(p.copy(identity=BizIdentity(businessNumber="9999999999")),"홈택스",origin,found,mapOf("등록상호" to "시험 업체"),"2027-01-02",true)}.isFailure)
        assertTrue(runCatching{BizProfilePdf.save(p,"건강보험 EDI",origin,found,mapOf("등록상호" to "시험 업체"),"2027-01-02",true)}.isFailure)
    }
}
