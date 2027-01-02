package com.hitel.ssai.biz

import org.junit.Test
import org.junit.Assert.*
import java.net.URI

class BizPortalTest {
    @Test fun exactTaskRoutesAndOfficialHosts(){
        assertEquals("www.hometax.go.kr",URI(BizPortals.route("B016")!!.url).host)
        assertEquals("www.work24.go.kr",URI(BizPortals.route("B094")!!.url).host)
        assertEquals("www.gov.kr",URI(BizPortals.route("B091")!!.url).host)
        assertEquals("ecfs.scourt.go.kr",URI(BizPortals.route("B063")!!.url).host)
        assertEquals("edi.nhis.or.kr",URI(BizPortals.route("B036")!!.url).host)
        assertEquals("edi.nhis.or.kr",URI(BizPortals.route("B037")!!.url).host)
        assertEquals("www.4insure.or.kr",URI(BizPortals.route("B039")!!.url).host)
        assertEquals("edi.nhis.or.kr",URI(BizPortals.route("B043")!!.url).host)
        assertTrue(BizPortals.route("B036")!!.guideUrl.endsWith("ap_02.html"))
        assertTrue(BizPortals.route("B037")!!.guideUrl.endsWith("ap_03.html"))
        assertNull(BizPortals.route("B110"))
        assertNull(BizPortals.route("B001"))
        assertNull(BizPortals.route("B999"))
        (1..163).map{"B%03d".format(java.util.Locale.ROOT,it)}.mapNotNull{BizPortals.route(it)}.forEach{
            assertTrue(BizReferences.safeUrl(it.url))
            assertNull(URI(it.url).userInfo)
        }
    }
}
