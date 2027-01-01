package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizStoreAuditTest{
    @Test fun officialHubRequestAndResponseAreBounded(){
        val r=BizStoreAudit.request("서울 카페","TEST_ID","TEST_SECRET")
        assertEquals("naverapihub.apigw.ntruss.com",r.url.host)
        assertEquals("/search/v1/local",r.url.encodedPath)
        assertEquals("서울 카페",r.url.queryParameter("query"))
        assertEquals("5",r.url.queryParameter("display"))
        assertEquals("TEST_ID",r.header("X-NCP-APIGW-API-KEY-ID"))
        assertEquals("TEST_SECRET",r.header("X-NCP-APIGW-API-KEY"))
        val list=BizStoreAudit.parse("""{"items":[{"title":"<b>카페</b>","roadAddress":"서울 도로 1","category":"카페"}]}""")
        assertEquals("카페",list.single().name)
        assertTrue(runCatching{BizStoreAudit.parse("""{"errorCode":"SE01"}""")}.isFailure)
    }
    @Test fun compareDistinguishesMissingAndChangedAndDoesNotRetainPublicResult(){
        val expected=BizStoreExpected("카페","서울 도로 1","")
        val m=BizStoreAudit.compare(expected,BizPublicStore("카페","서울 도로 2","카페"),"b",123)
        assertEquals("same",m.states["name"]);assertEquals("different",m.states["road_address"]);assertEquals("unknown",m.states["category"])
        val r=BizRecord("c","B113","매장",businessRef="b")
        val ctx=BizContext(BizBusiness(id="b"))
        val s=BizStoreAudit.summary(r,ctx,BizStoreData(expected,m))
        assertFalse(s.toString().contains("서울 도로 2"));assertEquals(false,s["updated"])
        assertTrue(runCatching{BizStoreAudit.summary(r.copy(businessRef="other"),ctx,BizStoreData(expected,m))}.isFailure)
    }
}
