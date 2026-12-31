package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test

class GuideTest {
    private fun scene(n:Int)="[장면 $n]\n{\"ask\":\"질문$n\",\"see\":\"그림\",\"ways\":[{\"kind\":\"맞음\",\"when\":\"2점\",\"button\":\"2점\",\"say\":\"좋아\"},{\"kind\":\"틀림\",\"when\":\"3점\",\"button\":\"\",\"say\":\"다시 봐\"},{\"kind\":\"모름\",\"when\":\"몰라\",\"say\":\"세어 봐\"}]}\n[화면]\nroot = Col([a])\na = Text(\"장면$n\")\nSSAM_RESULT {}"
    private val scenes=LessonGuide.read("```\n"+listOf(1,2,3).joinToString("\n",transform=::scene))!!
    @Test fun readsScenes(){
        assertEquals(3,scenes.size);assertFalse("SSAM_" in scenes[0].screen)
        assertNull(LessonGuide.read(scene(1)));assertNull(LessonGuide.read("root = Col([])"))
    }
    @Test fun movesByWay(){
        assertEquals(0,LessonGuide.pressed(scenes[0]," 2점 "));assertEquals(-1,LessonGuide.pressed(scenes[0],"이점"))
        assertEquals(1,LessonGuide.picked(" 2",scenes[0]));assertNull(LessonGuide.picked("9",scenes[0]));assertNull(LessonGuide.picked("모름",scenes[0]))
        val next=LessonGuide.move(scenes,"b|0|0",0,0,"2점");assertTrue(next.source.startsWith("root = Col([Text(\"좋아\""));assertTrue("장면2" in next.source)
        assertEquals(1,LessonGuide.at(listOf(Turn("assistant",next.source,hidden=next.hidden)),"b|0|0"));assertNull(LessonGuide.at(emptyList(),"b|0|0"))
        val stay=LessonGuide.move(scenes,"b|0|0",1,1,"3");assertTrue("다시 봐" in stay.source);assertTrue(stay.hidden.endsWith(" 1"))
        assertEquals("2점",LessonGuide.move(scenes,"b|0|0",2,0,"2점").receipt?.answer)
        assertNull(LessonGuide.move(scenes,"b|0|0",2,2,"몰라").receipt)
    }
}
