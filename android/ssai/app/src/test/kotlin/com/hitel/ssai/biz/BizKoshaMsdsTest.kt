package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizKoshaMsdsTest{
    private val raw="""<response><header><resultCode>00</resultCode></header><body><items><item><chemId>001</chemId><chemNameKor>물</chemNameKor><casNo>7732-18-5</casNo><lastDate>2026-01-01</lastDate></item><item><chemId>002</chemId><chemNameKor>다른 물질</chemNameKor><casNo>64-17-5</casNo></item></items><pageNo>1</pageNo><totalCount>2</totalCount></body></response>"""
    @Test fun casCheckAndRequest(){
        assertTrue(BizKoshaMsds.validCas("7732-18-5"));assertFalse(BizKoshaMsds.validCas("7732-18-6"))
        val r=BizKoshaMsds.request("7732-18-5","key+value")
        assertEquals("1",r.url.queryParameter("searchCnd"));assertEquals("7732-18-5",r.url.queryParameter("searchWrd"))
        assertEquals("key+value",r.url.queryParameter("serviceKey"))
    }
    @Test fun strictMatchOnly(){
        val r=BizKoshaMsds.parse(raw,"7732-18-5")
        assertEquals(2,r.total);assertEquals("001",r.entries.single().chemId)
        assertTrue(runCatching{BizKoshaMsds.parse(raw.replace("<resultCode>00","<resultCode>99"),"7732-18-5")}.isFailure)
        assertTrue(runCatching{BizKoshaMsds.parse("<!DOCTYPE response>"+raw,"7732-18-5")}.isFailure)
    }
}
