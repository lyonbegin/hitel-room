package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId
import com.google.gson.JsonParser

class BizNaverStatsTest{
    private val m=YearMonth.now(ZoneId.of("Asia/Seoul")).minusMonths(1)
    private val period=m.toString();private val since=m.atDay(1).toString();private val until=m.atEndOfMonth().toString()
    private fun payload(extra:String=",\"convAmt\":10000")="""{"dateStart":"$since","dateEnd":"$until","impCnt":1000,"clkCnt":50,"salesAmt":2000,"ccnt":2$extra}"""
    @Test fun queryEncodesPeriodAndFieldsAndUsesGet(){
        val q=BizNaverStats.request("1234","license","secret","cmp-test",period,1700000000000)
        assertEquals("GET",q.method);assertEquals("/stats",q.url.encodedPath)
        assertEquals("cmp-test",q.url.queryParameter("id"));assertNull(q.body)
        val dates=JsonParser.parseString(q.url.queryParameter("timeRange")).asJsonObject
        assertEquals(since,dates.get("since").asString);assertEquals(until,dates.get("until").asString)
        assertEquals(BizNaverStats.fields,JsonParser.parseString(q.url.queryParameter("fields")).asJsonArray.map{it.asString})
        assertEquals(BizNaverStats.sig(1700000000000,"secret"),q.header("X-Signature"))
    }
    @Test fun verifiedPeriodImportsWithoutChangingCampaignDraft(){
        val r=BizNaverStats.parse(payload(),"cmp-test",period)
        assertTrue(BizNaverStats.importable(r))
        val d=BizNaverStats.applyTo(r,BizAdData(goal="기존 목표",budget="10000",creative="문구"))
        assertEquals("기존 목표",d.goal);assertEquals("10000",d.budget)
        assertEquals("1000",d.impressions);assertEquals("2000",d.spend);assertEquals("2",d.conversions)
        assertEquals("500.00",BizAds.metrics(d)["roas_percent"])
    }
    @Test fun missingRevenueNotZeroAndWrongPeriodRejected(){
        val noRevenue=BizNaverStats.parse(payload(""),"cmp-test",period)
        assertNull(noRevenue.amounts["convAmt"]);assertEquals("",BizNaverStats.applyTo(noRevenue,BizAdData()).revenue)
        assertTrue(runCatching{BizNaverStats.parse(payload().replace(until,"2000-01-31"),"cmp-test",period)}.isFailure)
        val partial=BizNaverStats.parse("""{"dateStart":"$since","dateEnd":"$until","impCnt":0}""","cmp-test",period)
        assertFalse(BizNaverStats.importable(partial))
        assertTrue(runCatching{BizNaverStats.parse("""{"data":[]}""","cmp-test",period)}.isFailure)
    }
}
