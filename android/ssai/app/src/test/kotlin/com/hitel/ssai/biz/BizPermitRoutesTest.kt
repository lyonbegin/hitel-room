package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizPermitRoutesTest{
    @Test fun routeCoverageAndExplicitOfflineBoundaries(){
        assertEquals(BizIndustryPermit.rules.map{it.id}.toSet(),BizPermitRoutes.ids())
        assertEquals(60,BizPermitRoutes.governmentIds().size)
        assertEquals(42,BizPermitRoutes.governmentIds().count{BizPermitRoutes.options(it).single().onlineListed})
        BizPermitRoutes.ids().forEach{id->
            val options=BizPermitRoutes.options(id)
            assertTrue(options.isNotEmpty())
            options.forEach{o->
                assertTrue(o.channels.isNotEmpty()&&o.applicant.isNotBlank()&&o.form.isNotBlank()&&o.evidenceLevel.isNotBlank())
                assertTrue(BizReferences.safeUrl(o.source))
                assertTrue(o.onlineUrl==null||BizReferences.safeUrl(o.onlineUrl!!))
                assertTrue(o.extraSource==null||BizReferences.safeUrl(o.extraSource!!))
                assertEquals(o.onlineListed,o.onlineUrl!=null)
            }
            assertTrue(BizPermitRoutes.summary(id).contains("실제 신청 화면 및 제출 결과 미검증"))
        }
        listOf("academy","tutor","teaching-room","freight","warehouse","water-discharge","admin-agent","loan","investment-advisory").forEach{id->
            assertTrue(BizPermitRoutes.options(id).all{!it.onlineListed})
        }
        assertEquals(listOf("소속기관"),BizPermitRoutes.options("card-recruit").single().channels)
        assertEquals(2,BizPermitRoutes.options("loss-adjust").size)
        assertTrue(BizPermitRoutes.options("drone").single().onlineUrl!!.contains("drone.onestop.go.kr"))
        assertTrue(BizPermitRoutes.options("demolition-report").single().onlineUrl!!.contains("blcm.go.kr"))
        assertTrue(BizPermitRoutes.options("location-service").single().onlineUrl!!.contains("emsit.go.kr"))
        assertTrue(BizPermitRoutes.options("quasi-invest").single().evidenceLevel.contains("미확인"))
    }
}
