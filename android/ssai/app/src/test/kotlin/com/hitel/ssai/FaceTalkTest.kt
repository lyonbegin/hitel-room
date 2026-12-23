package com.hitel.ssai

import org.junit.Assert.*
import org.junit.Test

class FaceTalkTest {
    /** The relay and the engine compute the address on their own; all three must agree. */
    @Test fun addressMatchesTheRelay()=assertEquals("2cnzcwqqtpj4",FaceTalk.code("0123456789abcdef0123456789abcdef0123"))
    @Test fun onlyMobileNumbersGetALink(){
        assertEquals("01012345678",FaceTalk.textable("010-1234-5678"));assertEquals("01012345678",FaceTalk.textable("+82 10-1234-5678"))
        listOf("02-123-4567","1522-7000","","번호 없음").forEach{assertNull(it,FaceTalk.textable(it))}
        assertTrue(FaceTalk.message("하이텔","https://a/s/b").contains("https://a/s/b"))
    }
    @Test fun mailAddressIsChecked(){
        assertEquals("a.b+c@mail.example.co.kr",FaceTalk.mail(" a.b+c@mail.example.co.kr "))
        listOf("","abc","a@b","a b@c.com","a@c.com?cc=x@y.com","a@c.com,b@d.com").forEach{assertNull(it,FaceTalk.mail(it))}
    }
    private val sales=Profile(name="예약 AI",work="예약",keywords="예약",hello="안녕하세요. 예약 담당입니다.")
    private val state=AppState(crews=listOf(Crew(id="c",draft=null,live=Version(1,sales),active=true)))
    private val video=Assignment(digit=7,crewId="",method=Method.PHONE,title="영상 상담",video=true)
    private val crew=Assignment(digit=1,crewId="c",method=Method.PHONE,title="예약")
    @Test fun aNumberCanLeadToVideoWithoutACrew(){
        val line=Switchboard.assign(state,Switchboard.assign(state,PhoneLine(),crew),video)
        assertEquals(Action.VIDEO,Switchboard.choose(state,line,7).action);assertEquals(Action.CREW,Switchboard.choose(state,line,1).action)
        assertThrows(IllegalArgumentException::class.java){Switchboard.assign(state,line,Assignment(digit=3,crewId="",method=Method.PHONE,title="x"))}
        assertEquals(TrialStep.VIDEO,Switchboard.step(Switchboard.choose(state,line,7)))
        // Without its crew the number still leads to a person.
        val left=state.copy(lines=listOf(PhoneLine(id="m",assignments=listOf(crew,video.copy(crewId="c"))))).deleteCrew("c").lines.first().assignments
        assertEquals(listOf(7),left.map{it.digit});assertEquals("",left[0].crewId)
    }
    @Test fun videoIsChosenByVoice(){
        val line=PhoneLine(id="mobile",assignments=listOf(crew,video))
        fun desk()=CallDesk(state,line,Decision(Action.MENU))
        listOf("칠번이요","7번","영상 상담이요","얼굴 보고 얘기하고 싶어요").forEach{said->val d=desk();d.route(said);assertTrue(said,d.video)}
        val d=desk();d.route("예약하려고요");assertFalse(d.video);assertEquals("c",d.crewId)
        assertTrue(desk().opening().text.contains("영상 상담"))
    }
    @Test fun aLoneVideoNumberIsNotForcedOnTheCaller(){
        val d=CallDesk(state,PhoneLine(id="mobile",assignments=listOf(video)),Decision(Action.MENU))
        assertFalse(d.video);d.route("배달 되나요?");assertFalse(d.video)
    }
    @Test fun callerIsToldTheTruthAboutTheLink(){
        val d=CallDesk(state,PhoneLine(id="mobile",assignments=listOf(crew,video)),Decision(Action.MENU));d.route("7번")
        d.link=LinkSent.SENDING;assertTrue(d.prompt("네").contains("문자로 보냈습니다"))
        d.link=LinkSent.FAILED;assertTrue(d.prompt("네").contains("문자를 보낼 수 없었습니다"))
    }
}
