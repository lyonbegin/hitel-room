package com.hitel.ssai

import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class PhoneBasicsTest {
    private val book=listOf(BasicTool.Person("김기현","010-1234-5678"),BasicTool.Person("김기현 과장","+82 10-9999-0000"),BasicTool.Person("엄마","01011112222"),BasicTool.Person("김","01000000000"))
    @Test fun aNameIsFoundWholeAndSimilarOnesAreOnlyNamed() {
        val (same,like)=BasicTool.match(book,"김 기현");assertEquals(listOf("김기현"),same.map{it.name});assertEquals(listOf("김기현 과장"),like.map{it.name})
        assertTrue(BasicTool.match(book,"박철수").let{it.first.isEmpty()&&it.second.isEmpty()});assertTrue(BasicTool.match(book," ").first.isEmpty())
        assertEquals(2,BasicTool.match(book+BasicTool.Person("김기현","01055556666")+book[0],"김기현").first.size)
    }
    @Test fun numbersAreComparedAsPhones() {
        assertTrue(BasicTool.sameNumber("+82 10-1234-5678","01012345678"));assertFalse(BasicTool.sameNumber("01012345678","01012345679"));assertFalse(BasicTool.sameNumber("112","0112"));assertFalse(BasicTool.sameNumber("",""))
    }
    @Test fun resultsAreFactsForTheChatAi() {
        val o=JsonParser.parseString(BasicTool.output("없음","why" to "없습니다","similar" to BasicTool.people(book.take(1)),"empty" to "")).asJsonObject
        assertEquals("없음",o.get("status").asString);assertEquals("010-1234-5678",o.getAsJsonArray("similar")[0].asJsonObject.get("number").asString);assertFalse(o.has("empty"))
        val t=BasicTool.texts(listOf(BasicTool.Text(0,"01011112222",false,"언제 와?",true),BasicTool.Text(0,"15881234",true,"네")),{n->if(n=="01011112222")"엄마" else ""})
        assertEquals("엄마",t[0]["from"]);assertEquals(true,t[0]["unread"]);assertTrue(t[1].containsKey("to")&&!t[1].containsKey("unread"))
        assertEquals("엄마: 언제 와?",BasicTool.told(BasicTool.READ,BasicTool.output("됨","texts" to t.take(1))))
        assertTrue(BasicTool.told(BasicTool.SEND,BasicTool.output("됨","to" to "010-1234-5678")).contains("보냈어요"))
    }
    @Test fun theChatAiGetsTheFunctionsAndNoFixedOrder() {
        assertEquals(BasicTool.names,BasicTool.definitions.map{it["name"]});assertEquals(mapOf("number" to "010","count" to "5","unread" to "true"),BasicTool.args("""{"number":"010","count":5,"unread":true}"""));assertNull(BasicTool.args("no"))
        val manual=AppManuals.read(File("src/main/assets/manuals/com.kakao.talk.json").readText())!!
        assertFalse(PhoneTool.intro("Fold4",listOf(manual)).contains("①"))
        val prompt=File("src/main/assets/action-prompt.txt").readText();assertFalse(prompt.contains("앱 조작·주문"));assertTrue(prompt.contains("연락처를 찾는 함수"))
    }
    @Test fun wordsAboutThePhoneGoToTheAi() {
        val c=Chat(title="")
        listOf("김기현한테 문자 보내줘","엄마한테 전화해줘","연락처에서 김기현 찾아줘").forEach{assertTrue(it,SsaiDialogue.forPhone(c,it))}
        assertFalse(SsaiDialogue.forPhone(c,"연락처"));assertFalse(SsaiDialogue.forPhone(c,"010-1234-5678"))
        assertTrue(SsaiDialogue.forPhone(c.copy(turns=listOf(Turn("user","김기현 추가해 줘"),Turn("assistant","번호를 알려 주세요."))),"010-1234-5678"))
        assertFalse(SsaiDialogue.forPhone(c.copy(task=ServiceTask("ai")),"전화해 줘"))
    }
}
