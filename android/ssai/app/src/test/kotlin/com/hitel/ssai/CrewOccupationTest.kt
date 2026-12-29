package com.hitel.ssai

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class CrewOccupationTest {
    @Test fun everyRoleCanStartWithoutDetailedConfiguration(){
        for(job in Occupations.all){
            val chat=CrewInterview.start(job,Shop(),line="second")
            assertEquals(1,chat.turns.last().text.count{it=='?'})
            val plan=requireNotNull(chat.plan)
            assertEquals("second",plan.line)
            val profile=plan.profile()
            assertEquals(job.ask,profile.ask)
            assertTrue(job.title,Crew(draft=profile).tested().publish().operational)
        }
    }

    @Test fun answersSurviveRestartAndDoNotChangeAccess(){
        val plan=CrewInterview.start(Occupations.all.first{it.title=="수리센터 직원"},Shop(name="서울센터",prices="출장비 2만원")).plan!!
        assertTrue(plan.prompt().contains("출장비 2만원"))
        val updated=plan.propose("""{"reply":"출장도 하시나요?","ask":"모델, 증상","guidance":"담당자 승인 후 방문","facts":"노트북 수리 가능","line":"other","created":"x","rights":"ALLOW"}""").first
        val restored=Gson().fromJson(Gson().toJson(updated),CrewPlan::class.java)
        assertEquals("",restored.created)
        assertEquals("",restored.line)
        val p=restored.profile()
        assertEquals(Profile().rights,p.rights)
        assertEquals("모델, 증상",p.ask)
        assertTrue(p.instruction.contains("승인 후 방문"))
        assertEquals("노트북 수리 가능",p.docs.single().parts.single().text)
    }

    @Test fun specialtyAndPersonalScope(){
        val legal=Occupations.all.first{it.title=="변호사 비서"}
        val plan=CrewInterview.start(legal,Shop(),"상속").plan!!
        assertTrue(plan.profile().work.contains("상속"))
        assertTrue(plan.profile().instruction.contains("법률 판단"))
        assertFalse(CrewInterview.start(Occupations.custom("개인 비서"),Shop(prices="private")).plan!!.prompt().contains("private"))
        assertTrue(CrewInterview.start(Occupations.custom("조경사"),Shop()).plan!!.prompt().contains("조경사"))
    }

    @Test fun legacyChat(){
        val old=Gson().fromJson("""{"name":"기존","owner":"","work":"문의","keywords":"안내","hello":"안녕하세요","kind":"기타","facts":"","line":"","created":""}""",CrewPlan::class.java)
        assertNull(old.interview)
        assertEquals("기존",old.profile().name)
    }

    @Test fun revisionDoesNotReplaceAnActiveCrewOrItsMaterials(){
        val plan=CrewInterview.start(Occupations.custom("학원 강사"),Shop()).plan!!.copy(facts="기존 안내")
        val manual=Document(title="수업 자료",parts=listOf(Part("내부 메모")))
        val p=plan.profile()
        val crew=Crew(draft=p.copy(docs=p.docs+manual)).tested().publish()
        val change=crew.reopenInterview(plan.interview).plan!!.copy(facts="새 수업 안내")
        val updated=requireNotNull(crew.revise(change))
        assertEquals(crew.live,updated.live)
        assertEquals(crew.id,updated.id)
        assertEquals("새 수업 안내",updated.shown.docs.last().parts.first().text)
        assertTrue(manual in updated.shown.docs)
        assertFalse(updated.ready())
        assertNull(updated.revise(change))
        assertNull(crew.copy(id="another").revise(change))
    }

    @Test fun directRuleCountsAsConnected(){
        val rule=SetRule(to=Way.CREW,crew="direct")
        val line=PhoneLine(rules=mapOf("BUSY" to rule))
        assertTrue(line.hasCrew("direct"))
        assertFalse(line.hasCrew("other"))
    }
}