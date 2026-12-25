package com.hitel.ssai

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class DeskPackTest {
    private val s=AppState(shop=Shop(name="하늘미용실"),crews=listOf(Crew(draft=Profile(name="예약 크루"))),contacts=listOf(Contact(name="단골",number="010-1234-5678")),
        lines=listOf(PhoneLine(id="mobile",exceptions=listOf(NumberException(number="010-9999-8888",action=Action.HUMAN)))),chats=listOf(Chat(title="비밀 대화")))
    @Test fun onlyTheShopLeavesThePhone(){
        val raw=Gson().toJson(Desk.pack(s))
        listOf("010-1234-5678","010-9999-8888","비밀 대화","단골").forEach{assertFalse(it,raw.contains(it))}
        val back=Desk.unpack(AppState(contacts=s.contacts,lines=s.lines),Gson().fromJson(raw,Desk.Packed::class.java))
        assertEquals("하늘미용실",back.shop.name);assertEquals("예약 크루",back.crews.single().draft!!.name);assertEquals("010-9999-8888",back.lines.single().exceptions.single().number);assertEquals(1,back.contacts.size)
    }
    @Test fun aSharedSkillHoldsNoSentenceThatWasSaid(){
        val k=Skill(app="카카오 T",pkg="com.kakao.taxi",goal="{도착지}까지 택시 부르기",slots=listOf("도착지"),phrases=listOf("우리 집까지 택시 불러 줘","{도착지}까지 택시 불러 줘"),steps=listOf(SkillStep("open",text="카카오 T"),SkillStep("enter")))
        val f=Desk.clean(k);assertFalse(f.contains("우리 집"));assertEquals(k.goal,SkillFile.read(f)!!.goal)
    }
    @Test fun aFallIsToldWithoutItsWords(){
        val e=RuntimeException("김하늘 010-1234-5678",IllegalStateException("비밀"))
        assertEquals("java.lang.IllegalStateException",Desk.fault(e));assertFalse(Desk.trace(e).contains("김하늘"));assertFalse(Desk.trace(e).contains("비밀"))
    }
    @Test fun whyGoogleDidNotAnswer(){assertEquals("",GoogleSign.why(12501));assertTrue(GoogleSign.why(10).contains("10"));assertTrue(GoogleSign.why(8).contains("8"))}
    @Test fun theServersTradesAreRead(){
        val d=HomeDoc.read("""{"sections":[],"sectors":[["교육","study","교육",[["수학 과외","안내","과외"]]],["깨짐"]]}""")
        assertEquals("수학 과외",d.sectors.single().templates.single().name)
    }
    @Test fun theGoogleClientIsFoundWhenItIsThere(){
        fun raw(o:String)="""{"client":[{"client_info":{"android_client_info":{"package_name":"other"}},"oauth_client":[]},{"client_info":{"android_client_info":{"package_name":"com.hitel.ssai"}},"oauth_client":[$o]}]}"""
        assertEquals("",GoogleSign.client(raw(""),"com.hitel.ssai"));assertEquals("",GoogleSign.client("x","com.hitel.ssai"))
        assertEquals("852479918652-w",GoogleSign.client(raw("""{"client_id":"852479918652-a","client_type":1},{"client_id":"852479918652-w","client_type":3}"""),"com.hitel.ssai"))
    }
}
