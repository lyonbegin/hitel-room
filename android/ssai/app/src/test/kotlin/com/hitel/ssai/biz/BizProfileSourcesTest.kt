package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizProfileSourcesTest {
    @Test fun userSelectedOfficialDataCanBeMappedButChangesInvalidate(){
        val data=BizDataset(id="d",name="사업자 정보",category="세무",columns=listOf("사업자번호"),rows=listOf(listOf("123-45-67890")),origin=BizProfileSources.origin("홈택스"))
        val ops=BizBusinessOps(datasets=listOf(data))
        val linked=BizProfileSources.link(ops,"홈택스","d",0,"사업자번호","사업자등록번호","2027-01-02")
        assertEquals("1234567890",linked.identity.businessNumber)
        assertTrue(BizProfileSources.valid(linked,"사업자등록번호"))
        assertFalse(BizProfileSources.valid(linked.copy(identity=BizIdentity(businessNumber="9876543210")),"사업자등록번호"))
        assertFalse(BizProfileSources.valid(linked.copy(datasets=emptyList()),"사업자등록번호"))
        assertTrue(runCatching{BizProfileSources.link(ops,"정부24","d",0,"사업자번호","사업자등록번호","2027-01-02")}.isFailure)
    }
}
