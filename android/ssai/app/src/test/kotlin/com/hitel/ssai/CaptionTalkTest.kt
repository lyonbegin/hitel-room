package com.hitel.ssai

import org.junit.Assert.*
import org.junit.Test

class CaptionTalkTest {
    @Test fun aMixedPieceIsSplitByPerson(){
        val l=CaptionTalk.read("```json\n[{\"who\":\"owner\",\"text\":\"삼만 원입니다\",\"to\":\"It is 30,000 won.\"},{\"who\":\"customer\",\"text\":\"Can I pay by card?\",\"to\":\"카드로 낼 수 있나요?\"},{\"who\":\"x\",\"text\":\"?\"}]\n```")
        assertEquals(listOf(true,false),l.map{it.mine});assertEquals("카드로 낼 수 있나요?",l[1].shown)
        assertTrue(CaptionTalk.read("").isEmpty());assertTrue(CaptionTalk.read("죄송합니다").isEmpty());assertTrue(CaptionTalk.read("[{\"who\":").isEmpty())
    }
    @Test fun withoutATranslatorTheScriptTellsWhoSpoke(){
        assertTrue(CaptionTalk.guess("네, 가능합니다").mine);assertFalse(CaptionTalk.guess("Is it open today?").mine);assertFalse(CaptionTalk.guess("今日は開いていますか").mine)
    }
    @Test fun onlyNewWordsAreTranslated(){
        assertEquals(listOf("둘"),CaptionTalk.fresh("하나","하나\n둘"));assertEquals(listOf("하나","둘"),CaptionTalk.fresh("","하나\n둘"));assertTrue(CaptionTalk.fresh("하나","하나").isEmpty())
    }
    @Test fun recordKeepsBothLanguages(){
        assertEquals("Hello\n(안녕하세요)",CaptionTalk.turn(FaceLine(false,"Hello","안녕하세요")).text);assertEquals("네",CaptionTalk.turn(FaceLine(true,"네","네")).text)
        assertFalse(CaptionTalk.foreign("ko"));assertFalse(CaptionTalk.foreign(""));assertTrue(CaptionTalk.foreign("vi"));assertTrue(CaptionTalk.prompt("vi").contains("베트남어"))
    }
}
