package com.hitel.ssai

import org.junit.Assert.*
import org.junit.Test
import com.google.gson.JsonParser

class ActionParityTest {
    private val state=AppState()
    private fun say(c:Chat,q:String,a:String="",v:String="")=requireNotNull(SsaiDialogue.answer(c.copy(turns=c.turns+Turn("user",q)),state,q,a,v))
    private fun start(q:String)=say(Chat(title=q),q)
    @Test fun work(){
        val c=start("강서구에서 오전 3시간 일할 곳 찾아줘")
        val r=SsaiDiscovery.results(c.task!!)
        assertEquals(5,r.rows.size);assertEquals(1,r.removed);assertEquals(1,r.closed)
        assertEquals("가양 물류센터",r.rows.first().name)
        val near=say(c,"가까운 순")
        assertEquals("화곡 꽃집",SsaiDiscovery.results(near.task!!).rows.first().name)
        val picked=say(near,"첫 번째")
        assertTrue(picked.choice.startsWith("화곡 꽃집"))
        assertEquals("승인 대기",say(picked,"승인").choiceStatus)
        assertEquals("",say(picked,"취소").choice)
        assertEquals("체험 완료",say(picked,"승인 체험","approve").choiceStatus)
        assertEquals(1,SsaiDiscovery.results(say(c,"잡코리아만").task!!).rows.size)
        assertEquals(2,SsaiDiscovery.results(say(c,"14,500원 이상").task!!).rows.size)
    }
    @Test fun dialog(){
        val taxi=start("택시 호출")
        assertEquals("어디에서 출발하시나요?",taxi.task!!.missing)
        assertEquals("",say(say(taxi,"마곡역"),"김포공항").task!!.missing)
        assertEquals("이대서울병원",start("이대서울병원 예약 문의").task!!.first)
        assertEquals("치킨 한 마리",say(start("배달 주문"),"치킨").task!!.second)
        assertEquals(89500,SsaiDiscovery.results(start("무선 헤드폰").task!!).rows.first().price)
        assertEquals(2,SsaiDiscovery.results(start("금요일 저녁 6명 단체석 식당").task!!).rows.size)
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
