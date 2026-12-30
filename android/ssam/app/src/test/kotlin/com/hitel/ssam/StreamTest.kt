package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class StreamTest {
    private val content="root = Col([Text(\"수학\"),Button(\"힌트\")])\nSSAM_RESULT "+json.toJson(Receipt("met",3,true,true,"설명 확인"))
    private val stream=content.chunked(4).joinToString(""){chunk->
        "data: "+json.toJson(mapOf("choices" to listOf(mapOf("delta" to mapOf("content" to chunk)))))+"\n\n"
    }
    @Test fun incompleteNeverProducesCredit(){
        assertThrows(TutorError::class.java){TutorStream.read(stream.reader().buffered()){}}
    }
    @Test fun receiptNeverAppearsInChat(){
        val out=TutorStream.read((stream+"data: [DONE]\n\n").reader().buffered()){assertFalse(it.contains("SSAM_"))}
        assertEquals(3,out.receipt?.progress)
        assertEquals(content.substringBefore('\n'),out.source)
    }
    /** 화면에 그릴 글 안에 기록을 적어도 보이지 않고, 기록은 읽는다 */
    @Test fun receiptInsideTheDrawnTextIsReadNotShown(){
        val note="SSAM_RESULT {\"status\":\"waiting\",\"understood\":false,\"required\":false,\"progress\":0,\"feedback\":\"공을 셌어\",\"question\":\"몇 개?\",\"next\":\"확률\",\"answer\":\"5\"}"
        val raw="root = Col([a,b])\na = Text(\"몇 개일까?\")\nb = Text("+json.toJson(note)+")"
        val out=TutorStream.finish(raw,true);assertFalse(out.source,"SSAM" in out.source||"status" in out.source);assertTrue("몇 개일까?" in out.source);assertTrue(out.source.endsWith("b = Text(\"\")"))
        assertEquals("공을 셌어",out.receipt?.feedback);assertEquals("5",out.receipt?.answer)
        for(n in raw.indices)assertFalse("status" in TutorStream.visible(raw.take(n)))
    }
    private fun claude(vararg rows:String)=rows.joinToString(""){"event: x\ndata: $it\n\n"}.reader().buffered()
    private val piece=content.chunked(5).map{json.toJson(mapOf("type" to "content_block_delta","index" to 1,"delta" to mapOf("type" to "text_delta","text" to it)))}
    @Test fun claudeStreamIsReadTheSameWay(){
        val quiet="""{"type":"content_block_delta","index":0,"delta":{"type":"signature_delta","signature":"abc"}}"""
        val end="""{"type":"message_delta","delta":{"stop_reason":"end_turn"}}"""
        val out=TutorStream.readClaude(claude(quiet,*piece.toTypedArray(),end,"""{"type":"message_stop"}""")){assertFalse(it.contains("SSAM_"))}
        assertEquals(3,out.receipt?.progress);assertEquals(content.substringBefore('\n'),out.source)
        assertThrows(TutorError::class.java){TutorStream.readClaude(claude(*piece.toTypedArray())){}}
        assertThrows(TutorError::class.java){TutorStream.readClaude(claude(*piece.toTypedArray(),"""{"type":"message_delta","delta":{"stop_reason":"max_tokens"}}""")){}}
    }
    @Test fun keysAndModelsStayWithTheirMaker(){
        assertTrue(aiKeyFits(AiKind.OPENAI,"sk-proj-000000000000000000"));assertFalse(aiKeyFits(AiKind.OPENAI,"sk-ant-000000000000000000"))
        assertTrue(aiKeyFits(AiKind.CLAUDE,"sk-ant-000000000000000000"));assertFalse(aiKeyFits(AiKind.CLAUDE,"sk-proj-000000000000000000"));assertFalse(aiKeyFits(AiKind.GEMINI,"short"))
        assertEquals(listOf("gpt-6-luna","gpt-5"),aiModels(AiKind.OPENAI,"""{"data":[{"id":"gpt-5"},{"id":"gpt-6-luna"},{"id":"gpt-4o"},{"id":"gpt-5-image"},{"id":"whisper-1"}]}"""))
        assertEquals(listOf("gemini-3.8-flash"),aiModels(AiKind.GEMINI,"""{"models":[{"name":"models/gemini-3.8-flash","supportedGenerationMethods":["generateContent"]},{"name":"models/gemini-embedding","supportedGenerationMethods":["embedContent"]}]}"""))
    }
    @Test fun eachMakerGetsItsOwnRequest(){
        val q=Request("지시",listOf(Turn("assistant","먼저 온 말"),Turn("user","질문")),5)
        val c=ClaudeTutor(java.io.File("."),"","claude-sonnet-5-6").payload(q)
        assertTrue(c.contains("\"system\":\"지시\""));assertTrue(c.contains("\"effort\":\"max\""));assertFalse(c.contains("먼저 온 말"))
        val g=OpenAiTutor(java.io.File("."),"",AiKind.GEMINI).payload(q)
        assertTrue(g.contains("\"model\":\"gemini-3.8-flash\""));assertTrue(g.contains("\"reasoning_effort\":\"high\""));assertFalse(g.contains("max_completion_tokens"))
    }
}
