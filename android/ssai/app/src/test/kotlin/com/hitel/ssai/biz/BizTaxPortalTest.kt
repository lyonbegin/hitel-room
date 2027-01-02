package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizTaxPortalTest{
    @Test fun taxRoutesAreTaskSpecific(){
        val ids=listOf("B003","B004","B005","B007","B008","B009","B010","B011","B012","B016","B017","B019","B021","B022","B025","B026","B028","B029","B030","B031")
        val routes=ids.map{BizPortals.route(it)!!}
        assertTrue(routes.all{BizReferences.safeUrl(it.url)})
        assertTrue(routes.filter{it.guideUrl.isNotBlank()}.all{BizReferences.safeUrl(it.guideUrl)})
        assertTrue(routes.map{it.instruction}.distinct().size>=13)
        assertTrue(BizPortals.route("B022")!!.url.contains("12100000016"))
        assertTrue(BizPortals.route("B028")!!.instruction.contains("전송하지 않습니다"))
    }
    @Test fun officialRoutesDistinguishLookupResponseRegistrationAndApplication(){
        val types=mapOf("B015" to "submission","B014" to "response","B027" to "lookup","B046" to "response","B047" to "response",
            "B048" to "response","B049" to "response","B050" to "response","B077" to "lookup","B084" to "lookup",
            "B150" to "registration","B029" to "lookup")
        types.forEach{(id,mode)->
            val route=BizPortals.route(id)!!
            assertEquals(id,mode,route.mode)
            assertTrue(BizReferences.safeUrl(route.url))
            assertTrue(route.guideUrl.isBlank()||BizReferences.safeUrl(route.guideUrl))
            val items=BizPortalTransfer.submission(mode)
            assertTrue(items.all{!it.copyable})
            assertTrue(items.any{it.id=="review"})
        }
        assertTrue(BizPortals.route("B046")!!.instruction.contains("근로자용 진정 신청 화면"))
        assertTrue(BizPortals.route("B150")!!.instruction.contains("인정 신청"))
        assertFalse(BizPortalTransfer.submission("lookup").any{it.id=="required-evidence"})
        assertTrue(BizPortalTransfer.submission("response").any{it.detail.contains("통지")})
        assertNull(BizPortals.route("B001"))
    }
    @Test fun routeAuthenticationUsesKnownProvidersNotLookalikes(){
        val ids=(1..163).map{"B%03d".format(java.util.Locale.ROOT,it)}
        val routes=ids.mapNotNull(BizPortals::route)
        assertEquals(96,routes.size)
        assertTrue(routes.all{BizPortals.provider(it)!=null})
        assertEquals("홈택스",BizPortals.provider(BizPortals.route("B015")!!)!!.name)
        assertEquals("노동위원회",BizPortals.provider(BizPortals.route("B047")!!)!!.name)
        assertTrue(BizPortals.provider(BizPortals.route("B077")!!)!!.publicLookup)
        assertNull(BizPortals.provider(BizPortalRoute("위장","https://hometax.go.kr.example.com/","")))
    }
    @Test fun insuranceRegistryAndCourtUseSpecificOfficialWorkflows(){
        assertTrue(BizPortals.route("B036")!!.guideUrl.endsWith("ap_02.html"))
        assertTrue(BizPortals.route("B037")!!.guideUrl.endsWith("ap_03.html"))
        assertTrue(BizPortals.route("B043")!!.guideUrl.endsWith("ap_11.html"))
        val clearance=BizPortals.relatedLookup("B039").single()
        assertEquals("사회보험통합징수포털",BizPortals.provider(clearance)!!.name)
        assertEquals("lookup",clearance.mode)
        assertEquals(7,(56..62).map{BizPortals.route("B%03d".format(java.util.Locale.ROOT,it))!!.instruction}.distinct().size)
        assertTrue(BizPortals.route("B068")!!.url.contains("PSPA18M01"))
        assertTrue(BizPortals.route("B067")!!.instruction.contains("채권압류"))
    }
}
