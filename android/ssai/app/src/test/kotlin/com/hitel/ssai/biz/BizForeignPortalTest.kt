package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizForeignPortalTest{
    @Test fun eachImmigrationTaskHasDistinctRouteAndChecks(){
        val routes=BizForeignPortal.ids.map{id->
            val route=BizPortals.route(id)!!
            assertEquals("submission",route.mode)
            assertEquals("하이코리아",BizPortals.provider(route)?.name)
            assertTrue(BizReferences.safeUrl(route.guideUrl))
            val fields=BizPortalTransfer.submission(route.mode,id)
            val specific=fields.filter{it.id.startsWith("foreign-")}
            assertEquals(2,specific.size)
            assertTrue(specific.all{!it.copyable&&BizPortalTransfer.allowed(it)==setOf("공식 화면 확인")})
            assertTrue(specific.any{it.id=="foreign-applicant"})
            route
        }
        assertEquals(5,routes.map{it.instruction}.distinct().size)
        assertEquals(5,routes.map{it.name}.distinct().size)
        assertTrue(BizPortals.route("B089")!!.instruction.contains("허가와 신고"))
        assertTrue(BizPortals.route("B090")!!.instruction.contains("예약 확정 버튼 직전"))
    }
}
