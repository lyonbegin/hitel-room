package com.hitel.ssai

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class ChatMobileTest {
    @Test fun earlierPhotosStayInTheConversation() {
        val first="data:image/jpeg;base64,YQ=="
        val data=JsonParser.parseString(ActionProtocol.payload("p",listOf(
            Turn("user","이 사진 봐 줘",photos=listOf(first)),Turn("assistant","봤어요"),Turn("user","아까 사진에서 가격은?")
        ),null,"low")).asJsonObject
        val messages=data.getAsJsonArray("messages")
        val earlier=messages[1].asJsonObject.getAsJsonArray("content")
        assertEquals(first,earlier[1].asJsonObject.getAsJsonObject("image_url").get("url").asString)
        assertEquals("아까 사진에서 가격은?",messages[3].asJsonObject.get("content").asString)
    }
    @Test fun readAloudIncludesTablesAndListsButNotCode() {
        val program="""root = Col([Title("비교", "lg"), Table(["항목", "요금"], [["카카오 T", 17300]]), List(["첫째 안내", ListItem("둘째", "설명")]), t, b])
t = Text("확인해 주세요", "sm", "neutral")
b = Button("조건 추가", @ToAssistant("숨은 요청 문장"), "solid")
l = Link("공식 안내", "https://example.com/a b")"""
        val spoken=readableProgram(program)
        for(word in listOf("비교","항목","요금","카카오 T","17300","첫째 안내","둘째","설명","확인해 주세요","조건 추가","공식 안내"))
            assertTrue(word,word in spoken)
        for(word in listOf("lg","sm","neutral","solid","숨은 요청 문장","https"))
            assertFalse(word,word in spoken)
    }
    @Test fun readAloudSurvivesAHalfWrittenProgram() {
        assertEquals("안녕하세요",readableProgram("root = Col([Text(\"안녕하세요\"), Text(\"잘리"))
    }
}
