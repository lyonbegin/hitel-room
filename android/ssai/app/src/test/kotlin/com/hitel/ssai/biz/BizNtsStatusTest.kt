package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*
import okio.Buffer

class BizNtsStatusTest {
    @Test fun requestIsOfficialPost(){
        val r=BizNtsStatus.request("123-45-67890","abc+/=")
        assertEquals("POST",r.method)
        assertEquals("api.odcloud.kr",r.url.host)
        assertEquals("/api/nts-businessman/v1/status",r.url.encodedPath)
        assertEquals("abc+/=",r.url.queryParameter("serviceKey"))
        val b=Buffer();r.body!!.writeTo(b)
        assertEquals("{\"b_no\":[\"1234567890\"]}",b.readUtf8())
    }
    @Test fun verifiedResponse(){
        val raw="""{"status_code":"OK","request_cnt":1,"match_cnt":1,"data":[{"b_no":"1234567890","b_stt_cd":"01","tax_type":"부가가치세 일반과세자","end_dt":""}]}"""
        val result=BizNtsStatus.parse(raw,"1234567890")
        assertEquals("계속사업자",result.status)
        assertEquals("******7890",result.maskedNumber)
        assertTrue(runCatching{BizNtsStatus.parse(raw,"1234567891")}.isFailure)
        assertTrue(runCatching{BizNtsStatus.parse(raw.replace("01","99"),"1234567890")}.isFailure)
    }
    @Test fun noMatchDistinguished(){
        val raw="""{"status_code":"OK","request_cnt":1,"match_cnt":0,"data":[{"b_no":"1234567890","b_stt_cd":"","tax_type":"국세청에 등록되지 않은 사업자등록번호입니다"}]}"""
        assertTrue(BizNtsStatus.parse(raw,"1234567890").status.contains("미등록"))
        assertTrue(runCatching{BizNtsStatus.parse(raw.replace("OK","ERROR"),"1234567890")}.isFailure)
    }
}
