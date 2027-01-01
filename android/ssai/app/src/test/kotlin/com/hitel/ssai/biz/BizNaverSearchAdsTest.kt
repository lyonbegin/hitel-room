package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
class BizNaverSearchAdsTest{
    @Test fun signedReadOnlyRequestMatchesIndependentHmacVector(){
        val time=1700000000000L
        assertEquals("WDW/QBk75EdFlR2RJhytgA7TfJetjQbOA4EHBL+Vz7c=",BizNaverSearchAds.signature(time,"local-test-key"))
        val request=BizNaverSearchAds.request("1234","fake-license","local-test-key",time)
        assertEquals("GET",request.method)
        assertEquals("https://api.searchad.naver.com/ncc/campaigns",request.url.toString())
        assertEquals("1234",request.header("X-Customer"))
        assertEquals(time.toString(),request.header("X-Timestamp"))
        assertEquals("fake-license",request.header("X-API-KEY"))
        assertEquals(BizNaverSearchAds.signature(time,"local-test-key"),request.header("X-Signature"))
        assertNull(request.body)
        assertTrue(runCatching{BizNaverSearchAds.request("abc","fake","fake")}.isFailure)
        assertTrue(runCatching{BizNaverSearchAds.request("123","fake\nInjected","fake")}.isFailure)
    }
    @Test fun responseDoesNotLeakUnexpectedFields(){
        val rows=BizNaverSearchAds.parse("""[{"nccCampaignId":"test-1","name":"캠페인","status":"PAUSED","campaignTp":"WEB_SITE","unknown":"secret-value"}]""")
        assertEquals(1,rows.size)
        assertEquals("test-1",rows.single().id);assertEquals("PAUSED",rows.single().status)
        assertFalse(rows.toString().contains("secret-value"))
        assertTrue(BizNaverSearchAds.parse("[]").isEmpty())
        assertTrue(runCatching{BizNaverSearchAds.parse("""[{"name":"missing"}]""")}.isFailure)
    }
}
