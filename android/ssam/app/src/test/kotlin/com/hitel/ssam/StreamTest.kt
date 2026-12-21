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
}
