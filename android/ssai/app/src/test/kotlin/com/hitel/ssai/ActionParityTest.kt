package com.hitel.ssai

import org.junit.Assert.*
import org.junit.Test
import com.google.gson.JsonParser

class ActionParityTest {
    private val state=AppState()
    private fun say(c:Chat,q:String,a:String="",v:String="")=requireNotNull(SsaiDialogue.answer(c.copy(turns=c.turns+Turn("user",q)),state,q,a,v))
    private fun start(q:String)=say(Chat(title=q),q)
    @Test fun nothingIsMadeUp(){
        // Prices, jobs and rooms are for the real apps; the app itself answers none of them.
        listOf("강서구에서 오전 3시간 일할 곳 찾아줘","무선 헤드폰","금요일 저녁 6명 단체석 식당","치킨 배달 주문","택시 호출").forEach{q->assertNull(q,SsaiDialogue.answer(Chat(title=q,turns=listOf(Turn("user",q))),state,q))}
        assertEquals("이대서울병원",start("이대서울병원 예약 문의").task!!.first)
        assertNull(SsaiDialogue.answer(Chat(title="테스트"),state,"파란 하늘은 왜 파래?"))
    }
    @Test fun crewProposalIsData(){
        val plan=CrewPlan("수학","","과외","수학","안녕하세요",line="mobile")
        val p=plan.propose("""{"reply":"확인해 주세요","owner":"선생님","line":"wrong","created":"bad","facts":"평일"}""").first
        assertEquals("mobile",p.line);assertEquals("",p.created);assertEquals("선생님",p.owner)
        assertEquals(Scope.QUOTE,p.profile().docs.first().parts.first().scope)
    }
    @Test fun chatImagesAndReadAloud(){
        val turn=Turn("user","사진",photos=listOf("a","b","c"))
        val payload=JsonParser.parseString(ActionProtocol.payload("prompt",listOf(turn),null,"xhigh")).asJsonObject
        assertEquals(4,payload.getAsJsonArray("messages")[1].asJsonObject.getAsJsonArray("content").size())
        assertEquals("xhigh",payload.get("reasoning_effort").asString)
        assertEquals("반가워요",readable(Turn("assistant","root = Col([Text(\"반가워요\")])",true)))
    }
    @Test fun allPoses(){
        fun pose(voice:String="",busy:Boolean=false,answer:Boolean=false,error:Boolean=false,pulse:Int=0,welcome:Boolean=false)=reaction(voice,busy,answer,error,false,pulse,"",false,false,welcome)
        assertEquals((0..7).toList(),listOf(pose(),pose(welcome=true),pose(busy=true),pose(busy=true,answer=true),pose(pulse=4),pose(pulse=5),pose(error=true),pose("mic")))
    }
}
