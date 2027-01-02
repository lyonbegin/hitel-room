package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizSafetyPortalTest {
    @Test fun safetyRoutesAreOfficialAndTaskSpecific(){
        val routes=BizSafetyPortal.ids.map{ id ->
            val route=BizPortals.route(id)!!
            assertEquals("lookup",route.mode)
            assertTrue(BizReferences.safeUrl(route.url))
            assertTrue(BizReferences.safeUrl(route.guideUrl))
            assertEquals(2,BizPortalTransfer.submission(route.mode,id).count{it.id.startsWith("safety-")&&!it.copyable})
            val provider=BizPortals.provider(route)!!
            assertEquals(id!="B142",provider.publicLookup)
            route
        }
        assertEquals(8,routes.map{it.instruction}.distinct().size)
        BizSafetyPortal.msdsIds.forEach{id->
            val r=BizPortals.route(id)!!
            assertEquals("안전보건공단 MSDS",BizPortals.provider(r)!!.name)
            assertTrue(r.instruction.contains("공급자로부터 받은 원문"))
        }
        val alt=BizPortals.relatedLookup("B142").single()
        assertEquals("registration",alt.mode)
        assertEquals(BizSafetyPortal.changeGuide,alt.guideUrl)
        assertEquals("건강보험 EDI",BizPortals.provider(alt)!!.name)
        assertEquals(2,BizPortalTransfer.submission(alt.mode,"B142").count{it.id.startsWith("safety-")})
    }
    @Test fun publicLookupDoesNotRepresentAuthentication(){
        val name=BizSafetyPortal.provider
        val check=BizProviderAccessCheck("공개 조회 확인","공개 조회","2027-01-02")
        BizProviderAccess.validate(name,check)
        assertTrue(runCatching{BizProviderAccess.validate(name,check.copy(state="직접 인증 확인",method="공동인증서"))}.isFailure)
        assertEquals("노동포털",BizPortals.provider(BizPortalRoute("기타","https://labor.moel.go.kr/inforls/dsgnInst.do.fake",""))!!.name)
        assertNull(BizPortals.provider(BizPortalRoute("위장","https://labor.moel.go.kr.example.com/inforls/dsgnInst.do","")))
    }
}
