package com.hitel.ssai.biz
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
class BizExecutionRouteTest{
    @Test fun routesAreAllowlistedAndRequireReview(){
        fun parse(s:String)=JsonParser.parseString(s).asJsonObject
        assertEquals("ad_provider",BizExecutionRoute.route(parse("""{"status":"needs_review","data":{"route":"ad_provider"}}""")))
        assertNull(BizExecutionRoute.route(parse("""{"status":"blocked","data":{"route":"ad_provider"}}""")))
        assertNull(BizExecutionRoute.route(parse("""{"status":"needs_review","data":{"route":"https://untrusted"}}""")))
    }
}
