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
    @Test fun readsColumnsInOrder(){
        fun at(text:String,x:Float,y:Float)=text.mapIndexed{i,c->PdfGlyph(c.toString(),x+i*.01f,y,x+.009f+i*.01f,y+.012f)}
        val lines=listOf(at("A full width heading that crosses the whole page here",.1f,.05f))+(0 until 7).map{at("left line $it.",.1f,.1f+it*.02f)+at("right line $it.",.55f,.1f+it*.02f)}
        val out=phrases(columns(lines)).map{it.text}
        assertEquals(listOf("A full width heading that crosses the whole page here")+(0 until 7).map{"left line $it."}+(0 until 7).map{"right line $it."},out)
        val single=listOf(row("We went to the store. We ran out.",.1f))
        assertEquals(single,columns(single))
    }
    @Test fun findsBrokenText(){
        assertTrue(readable(listOf(row("우리는 우유를 사러 다시 가게에 갔습니다",.1f))))
        assertFalse(readable(listOf(row("12",.1f))))
        assertFalse(readable(listOf(row("abcdefghijklm\uE001\uE002\uE003\uE004\uE005\uE006\uE007",.1f))))
    }
    @Test fun epubPathsAndProtection(){
        assertEquals("OEBPS/img/a b.png",joinPath("OEBPS/text/c1.xhtml","../img/a%20b.png#x"))
        assertEquals("c1.xhtml",joinPath("content.opf","c1.xhtml"))
        fun enc(a:String)="<encryption xmlns:enc=\"x\"><enc:EncryptedData><enc:EncryptionMethod Algorithm=\"$a\"/></enc:EncryptedData></encryption>"
        assertFalse(protectedEpub(enc("http://www.idpf.org/2008/embedding")))
        assertTrue(protectedEpub(enc("http://www.w3.org/2001/04/xmlenc#aes256-cbc")))
    }
    @Test fun speechIsSplitAndCleaned(){
        assertEquals(listOf("첫 문장이에요. 둘째 문장이에요."),speechPieces("첫 문장이에요. 둘째 문장이에요."))
        val long=(1..12).joinToString(" "){"이것은 $it 번째로 조금 긴 문장입니다."}
        assertTrue(speechPieces(long).size>1);assertTrue(speechPieces(long).all{it.length<=140})
        assertEquals(long,speechPieces(long).joinToString(" "))
        assertTrue(speechPieces("가".repeat(400)).all{it.length<=140})
        assertEquals("We blank out of milk.",speechText("We ___ out of milk."))
        assertEquals("좋아요!",speechText("**좋아요!** 😊"))
        assertEquals(listOf("en","ko","na"),listOf("Hello","안녕","ran을 써요").map(::speechLanguage))
    }
    @Test fun speechGateStopsAfterWords(){
        fun run(levels:List<Float>):Int{val g=SpeechGate(1500);levels.forEachIndexed{i,v->if(g.done(v,32f))return i};return -1}
        val hush=List(400){.002f};val talk=List(40){.08f}
        assertEquals(281,run(hush))
        val end=run(hush.take(30)+talk+hush);assertTrue("$end",end in 110..125)
        assertEquals(-1,run(hush.take(20)+talk+hush.take(20)+talk))
        val noisy=run(List(60){.02f}+talk+List(200){.02f});assertTrue("$noisy",noisy in 140..165)
    }
}
