package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class ReaderTextTest {
    private fun row(text:String,y:Float)=text.mapIndexed{i,c->PdfGlyph(c.toString(),.1f+i*.01f,y,.11f+i*.01f,y+.02f)}
    @Test fun splitsSentencesAndItems(){
        val out=phrases(listOf(row("We went to the store. We ran",.1f),row("out of milk.",.13f),row("3. We ___ out of milk.",.16f),row("Mr. Kim is here.",.19f)))
        assertEquals(listOf("We went to the store.","We ran out of milk.","3. We ___ out of milk.","Mr. Kim is here."),out.map{it.text})
        assertEquals(2,out[1].boxes.size)
        assertEquals(.1f,out[1].boxes[1][0],.001f)
    }
    @Test fun joinsHyphenAndSplitsParagraph(){
        val out=phrases(listOf(row("An exam-",.1f),row("ple line",.13f),row("다음 문단입니다",.3f)))
        assertEquals(listOf("An example line","다음 문단입니다"),out.map{it.text})
    }
    @Test fun marksOnlyMissedWords(){
        assertEquals(listOf("We" to true,"ran" to false,"out" to true,"of" to true,"milk." to true),compareWords("We ran out of milk.","we run out of milk"))
        assertTrue(compareWords("I am here","").none{it.second})
    }
    @Test fun castKeepsOnlyValidLines(){
        val out=parseCast("안내\n[1] 쌤: 안녕하세요.\n[9] 친구: 없는 문장\n[2] 친구: 왜요?",3)
        assertEquals(listOf(CastLine("쌤",0,"안녕하세요."),CastLine("친구",1,"왜요?")),out)
    }
    @Test fun spokenReadsTextOnly(){
        assertEquals("다 떨어졌다는 뜻이에요.",spoken("root = Col([a], \"md\")\na = Text(\"다 떨어졌다는 뜻이에요.\")"))
        assertEquals("다 떨어",spoken("root = Col([Text(\"다 떨어"))
    }
    @Test fun bookAndReceiptLinesStayHidden(){
        val body="root = Col([Text(\"24쪽을 펴요\")])\nSSAM_BOOK "+json.toJson(BookCard("b1",24,"We ran","read","3번"))+"\nSSAM_RESULT "+json.toJson(Receipt("waiting",1,false,false,"확인"))
        val sse=body.chunked(5).joinToString(""){"data: "+json.toJson(mapOf("choices" to listOf(mapOf("delta" to mapOf("content" to it)))))+"\n\n"}+"data: [DONE]\n\n"
        val out=TutorStream.read(sse.reader().buffered()){assertFalse(it.contains("SSAM_"))}
        assertEquals(BookCard("b1",24,"We ran","read","3번"),out.card)
        assertEquals(1,out.receipt?.progress)
        assertEquals("root = Col([Text(\"24쪽을 펴요\")])",out.source)
    }
}
