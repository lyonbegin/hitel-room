package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*
import okio.Buffer

class BizNtsValidationTest {
    private val input=BizNtsValidation.params("123-45-67890","20260101","테스트")
    @Test fun officialRequest(){
        val r=BizNtsValidation.request(input,"key+/=")
        assertEquals("POST",r.method)
        assertEquals("/api/nts-businessman/v1/validate",r.url.encodedPath)
        val b=Buffer();r.body!!.writeTo(b)
        assertTrue(b.readUtf8().contains("\"businesses\""))
        assertTrue(runCatching{BizNtsValidation.params("1234567890","20260230","테스트")}.isFailure)
    }
    @Test fun exactEchoRequired(){
        val raw="""{"status_code":"OK","request_cnt":1,"valid_cnt":1,"data":[{"b_no":"1234567890","valid":"01","request_param":{"b_no":"1234567890","start_dt":"20260101","p_nm":"테스트"}}]}"""
        assertTrue(BizNtsValidation.parse(raw,input).matched)
        assertTrue(runCatching{BizNtsValidation.parse(raw.replace("테스트","다른값"),input)}.isFailure)
        assertFalse(BizNtsValidation.parse(raw.replace("\"valid_cnt\":1","\"valid_cnt\":0").replace("\"valid\":\"01\"","\"valid\":\"02\""),input).matched)
    }
}
