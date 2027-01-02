package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class BizGrantDiscoveryTest {
    @Test fun onlyOfficialIdAndExplicitDateAreImported(){
        val json="""{"jsonArray":{"item":[{"pblancId":"PBLN_000000000080236","pblancNm":"사업","reqstBeginEndDe":"20270101 ~ 20270131","trgetNm":"소상공인","hashTags":"서울,경영","pblancUrl":"https://evil.example/"},{"seq":"bad","title":"invalid"},{"seq":"PBLN_000000000080237","title":"날짜 미정","reqstDt":"예산 소진시"}]}}"""
        val rows=BizGrantDiscovery.parse(json)
        assertEquals(2,rows.size);assertEquals(LocalDate.parse("2027-01-31"),rows.first().end)
        assertTrue(rows.first().url.startsWith("https://www.bizinfo.go.kr/"))
        assertTrue(BizGrantDiscovery.hints(rows.first(),"서울","소상공인",LocalDate.parse("2027-01-02")).contains("선택 지역 태그 일치"))
        val draft=BizGrantDiscovery.draft(rows.first());assertEquals("2027-01-31",draft.closingDate)
        assertFalse(BizGrant.ready(draft));assertTrue(draft.checks.isEmpty())
        assertEquals("",BizGrantDiscovery.draft(rows.last()).closingDate)
    }
}
