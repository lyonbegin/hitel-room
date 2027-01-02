package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
import java.net.URI

class BizAdPortalTest{
    @Test fun distinctManualRoutesAndRequiredChecks(){
        assertEquals(11,BizAdPortal.ids.size)
        val routes=BizAdPortal.ids.map{id->
            val r=BizPortals.route(id)!!
            assertEquals("registration",r.mode)
            assertNotNull(BizPortals.provider(r))
            assertTrue(BizReferences.safeUrl(r.url))
            assertTrue(BizReferences.safeUrl(r.guideUrl))
            assertTrue(URI(r.guideUrl).host in setOf("ads.naver.com","business.daangn.com"))
            val fields=BizPortalTransfer.submission(r.mode,id)
            assertEquals(7,fields.size)
            assertEquals(fields.size,fields.distinctBy{it.id}.size)
            assertTrue(fields.filter{it.id.startsWith("ad-")}.all{!it.copyable&&it.value.isEmpty()&&BizPortalTransfer.allowed(it)==setOf("공식 화면 확인")})
            if(id!="B127")assertTrue(fields.any{it.id=="ad-budget"})
            else assertTrue(fields.none{it.id=="ad-budget"})
            r
        }
        assertEquals(11,routes.map{it.instruction}.distinct().size)
        assertEquals("https://ads.naver.com/help/faq/1374",BizPortals.route("B124")!!.guideUrl)
        assertEquals("https://business.daangn.com/notice/detail/277",BizPortals.route("B126")!!.guideUrl)
        assertNull(BizAdPortal.route("B119"))
        assertEquals(5,BizPortalTransfer.submission("registration","B150").size)
    }
}
