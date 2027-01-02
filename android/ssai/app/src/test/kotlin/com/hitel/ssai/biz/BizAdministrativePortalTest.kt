package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BizAdministrativePortalTest {
    @Test fun mediationIsOptionalAndSeparatelyAuthenticated(){
        val routes=BizAdministrativePortal.mediationIds.map{ id ->
            val r=BizPortals.route(id)!!
            assertEquals("submission",r.mode)
            assertEquals(BizAdministrativePortal.mediationProvider,BizPortals.provider(r)!!.name)
            assertFalse(BizPortals.provider(r)!!.publicLookup)
            assertTrue(r.instruction.contains("경우에만"))
            assertTrue(r.instruction.contains("통지·소송·법정 기한"))
            assertEquals(2,BizPortalTransfer.submission(r.mode,id).count{it.id.startsWith("admin-")&&!it.copyable})
            assertNotNull(BizLegalPreparation.spec(id))
            r
        }
        assertEquals(4,routes.map{it.instruction}.distinct().size)
        assertNull(BizPortals.provider(BizPortalRoute("위장","https://adrhome.reb.or.kr.example.com/","")))
    }
    @Test fun governmentRoutesRespectTheDifferentTaskModes(){
        val expected=mapOf("B078" to "submission","B079" to "response","B080" to "lookup","B081" to "submission","B085" to "submission")
        expected.forEach{(id,mode)->
            val r=BizPortals.route(id)!!
            assertEquals(mode,r.mode)
            assertEquals("정부24",BizPortals.provider(r)!!.name)
            assertTrue(BizReferences.safeUrl(r.guideUrl))
            assertEquals(1,BizPortalTransfer.submission(mode,id).count{it.id.startsWith("admin-")})
        }
        assertEquals(5,expected.keys.map{BizPortals.route(it)!!.instruction}.distinct().size)
        assertTrue(BizPortals.route("B079")!!.instruction.contains("새 신청으로 대체하지"))
    }
    @Test fun userDatesSuggestReviewEventsNotStatutoryDeadlines(){
        val day=LocalDate.parse("2027-01-02")
        val legal=BizDataset(id="legal",name="조정 확인표",category="법무",columns=listOf("조정기일","추가서류제출예정일"),rows=listOf(listOf(day.toString(),"미확인")),origin="직접 입력")
        val admin=BizDataset(id="admin",name="민원 확인표",category="행정",columns=listOf("민원보완확인기한","증서수령예정일"),rows=listOf(listOf(day.toString(),day.toString())),origin="직접 입력")
        val ids=setOf("B079","B080")
        val legalEvents=BizCalendarIntake.candidates(legal,ids,day,day)
        assertEquals(1,legalEvents.size)
        assertTrue(legalEvents.single().source.contains("기한 적용 미검증"))
        assertEquals(ids,BizCalendarIntake.candidates(admin,ids,day,day).map{it.taskId}.toSet())
    }
}
