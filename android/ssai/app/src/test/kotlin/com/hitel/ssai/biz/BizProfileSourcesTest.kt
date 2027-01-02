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
    @Test fun registersOnlyTrustedSourceTypeAndRejectsOtherBusiness(){
        val data=BizDataset(id="reg",name="사업자 등록",category="공통",columns=listOf("사업자등록번호","상호","업태","종목","업종코드"),
            rows=listOf(listOf("123-45-67890","시험 상호","서비스","교육","123456"),listOf("999-99-99999","다른 상호","도매","판매","999999")),origin=BizProfileSources.origin("홈택스"))
        val ops=BizBusinessOps(identity=BizIdentity(businessNumber="1234567890"),datasets=listOf(data))
        val saved=BizProfileSources.link(ops,"홈택스","reg",0,"상호","등록상호","2027-01-02")
        assertEquals("시험 상호",saved.identity.registeredName)
        assertTrue(BizProfileSources.valid(saved,"등록상호"))
        assertFalse(runCatching{BizProfileSources.link(ops,"홈택스","reg",1,"상호","등록상호","2027-01-02")}.isSuccess)
        val ad=ops.copy(datasets=listOf(data.copy(origin=BizProfileSources.origin("네이버 스마트플레이스"))))
        assertFalse(runCatching{BizProfileSources.link(ad,"네이버 스마트플레이스","reg",0,"상호","등록상호","2027-01-02")}.isSuccess)
        val edited=BizProfileSources.manual(saved,saved.identity.copy(registeredName="수정"))
        assertFalse(BizProfileSources.valid(edited,"등록상호"))
        assertFalse("등록상호" in edited.identitySources.orEmpty())
        assertFalse(BizProfileSources.valid(BizProfileSources.manual(edited,saved.identity),"등록상호"))
        assertTrue(runCatching{BizProfileSources.manual(saved,saved.identity.copy(businessNumber="9999999999"))}.isFailure)
        assertTrue(runCatching{BizProfileSources.manual(BizBusinessOps(identity=saved.identity),saved.identity.copy(businessNumber="9999999999"),true)}.isFailure)
    }
    @Test fun identitySourcesMustMatchTheInformationAndMappedSourceMustBeCurrent(){
        assertFalse(BizProfileSources.allows("네이버 스마트플레이스","대표자"))
        assertFalse(BizProfileSources.allows("홈택스","보험 사업장관리번호"))
        assertTrue(BizProfileSources.allows("건강보험 EDI","보험 사업장관리번호"))
        assertTrue(BizProfileSources.allows("인터넷등기소","법인등록번호"))
        val raw=BizDataset(id="raw",name="등록 자료",category="공통",columns=listOf("사업자번호","상호"),rows=listOf(listOf("1234567890","사업자")),origin=BizProfileSources.origin("홈택스"))
        val template=BizDatasetMapping.templates.single{it.id=="registration-identity"}
        val mapped=BizDatasetMapping.create(raw,template,BizDatasetMapping.suggest(raw,template),true)
        val ops=BizBusinessOps(datasets=listOf(raw,mapped))
        val linked=BizProfileSources.link(ops,"홈택스",mapped.id,0,"등록상호","등록상호","2027-01-02")
        assertTrue(BizProfileSources.valid(linked,"등록상호"))
        val stale=linked.copy(datasets=listOf(raw.copy(rows=listOf(listOf("1234567890","변경"))),mapped))
        assertFalse(BizProfileSources.valid(stale,"등록상호"))
        assertTrue(runCatching{BizProfileSources.link(stale,"홈택스",mapped.id,0,"등록상호","등록상호","2027-01-02")}.isFailure)
    }
    @Test fun oldIdentityJsonRemainsReadable(){
        val old=com.google.gson.Gson().fromJson("""{"businessNumber":"1234567890","representative":"시험"}""",BizIdentity::class.java)
        assertEquals("1234567890",old.businessNumber)
        assertEquals("",BizProfileSources.field(old,"등록업태"))
        BizOperations.validateIdentity(old)
    }
}
