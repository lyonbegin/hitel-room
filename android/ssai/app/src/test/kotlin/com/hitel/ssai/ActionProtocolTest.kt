package com.hitel.ssai

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class ActionProtocolTest {
    @Test fun requestPreservesHistoryPhotoAndReasoning() {
        val photo="data:image/jpeg;base64,YQ=="
        val data=JsonParser.parseString(ActionProtocol.payload("OpenUI instructions",listOf(
            Turn("user","처음 질문"),Turn("assistant","root = Col([Text(\"답변\")])"),Turn("user","사진 확인")
        ),photo,"high")).asJsonObject
        assertEquals("gpt-6-luna",data.get("model").asString)
        assertTrue(data.get("stream").asBoolean)
        assertEquals("high",data.get("reasoning_effort").asString)
        val messages=data.getAsJsonArray("messages")
        assertEquals(4,messages.size())
        assertEquals("system",messages[0].asJsonObject.get("role").asString)
        assertEquals("처음 질문",messages[1].asJsonObject.get("content").asString)
        val image=messages[3].asJsonObject.getAsJsonArray("content")[1].asJsonObject.getAsJsonObject("image_url")
        assertEquals(photo,image.get("url").asString)
        assertEquals("high",image.get("detail").asString)
        assertEquals("https://api.openai.com/v1/chat/completions",ActionProtocol.endpoint)
    }
    @Test fun readsActualOpenAiStream() {
        assertNull(ActionProtocol.frame(": heartbeat"))
        assertEquals("",ActionProtocol.frame("data: {\"choices\":[{\"delta\":{\"role\":\"assistant\"}}]}")?.delta)
        assertEquals("연결 성공",ActionProtocol.frame("data: {\"choices\":[{\"delta\":{\"content\":\"연결 성공\"}}]}")?.delta)
        assertEquals("",ActionProtocol.frame("data: {\"choices\":[{\"delta\":{\"content\":null}}]}")?.delta)
        assertTrue(ActionProtocol.frame("data: [DONE]")!!.done)
    }
    @Test fun errorsDoNotShowSecretsOrServerSetup() {
        assertFalse(ActionProtocol.statusMessage(401).contains("키"))
        assertFalse(ActionProtocol.statusMessage(429).contains("설정"))
        assertThrows(java.io.IOException::class.java){ActionProtocol.frame("data: {\"error\":{\"message\":\"private detail\"}}")}
    }
}
