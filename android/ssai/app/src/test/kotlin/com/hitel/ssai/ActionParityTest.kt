package com.hitel.ssai

import org.junit.Assert.*
import org.junit.Test
import com.google.gson.JsonParser

class ActionParityTest {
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
