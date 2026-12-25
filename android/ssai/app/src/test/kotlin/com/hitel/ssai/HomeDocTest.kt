package com.hitel.ssai

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class HomeDocTest {
    private val raw=File("src/main/assets/home.json").readText()
    private val doc=HomeDoc.read(raw)
    @Test fun theWholeHomeIsRead(){
        assertEquals(20,doc.sections.size);assertEquals(17,doc.topics.size);assertEquals(102,doc.topics.sumOf{it.items.size})
        assertEquals(12,doc.sections.first{it.kind=="topics"}.deck.size);assertEquals(3,doc.sections.first{it.kind=="watch"}.asks.size);assertEquals(5,doc.sections.first{it.kind=="near"}.words.size)
        assertEquals("Read this menu in my language.",doc.sections.first{it.id=="tiles"}.items[2].act.say[1])
        // No card names a skill that is missing or leaves one of its blanks open.
        doc.acts.forEach{d->assertEquals(d.say[0],d.use.size,doc.uses(d).size)}
    }
    @Test fun aCardLeadsToItsApps(){
        val jobs=doc.uses(doc.act("치킨 한 마리 배달비까지 비교해서 주문해 줘")!!).map{(s,v)->s.job(v)}
        assertEquals(listOf("배달의민족","요기요"),jobs.map{it.app});assertTrue(jobs[0].text.startsWith("치킨 검색"));assertTrue(jobs.all{it.answer})
        val taxi=doc.uses(doc.act("마곡역에서 김포공항까지 택시 잡아줘")!!).single().let{(s,v)->s.job(v)}
        assertEquals("com.kakao.taxi",taxi.pkg);assertEquals("마곡역에서 김포공항까지 택시 부르기",taxi.text)
        assertTrue(doc.act("강서구 오전 3시간 일자리 새 공고를 계속 확인해 줘")!!.watch);assertNull(doc.act("아무 말"))
    }
    @Test fun aSlipOnTheServerDoesNotEmptyTheHome(){
        val d=HomeDoc.read("""{"apps":[{"id":"a","name":"앱","package":"not a package"}],"skills":[{"id":"s","app":"a","goal":"{값} 찾기","shared":"stopped"},{"id":"t","app":"a","goal":"{값} 찾기"},{"id":"u","app":"none","goal":"x"}],
            "sections":[{"id":"1","kind":"heading","title":"가"},{"id":"2","kind":"later-kind"},{"id":"3","kind":"photos","hours":["x"]},{"id":"4","kind":"rows","items":[{"say":"멈춘 것","use":[{"skill":"s","values":{"값":"1"}}]},{"say":"빈칸","use":[{"skill":"t","values":{}}]},{"say":"됨","use":[{"skill":"t","values":{"값":"1"}}]}]}]}""")
        assertEquals(listOf("1","4"),d.sections.map{it.id});assertEquals("",d.skills[0].pkg)
        assertEquals(listOf(0,0,1),d.sections[1].asks.map{d.uses(it).size})
    }
    @Test fun someCardsHaveTheirHours(){
        val night=doc.sections.first{it.id=="night"};val day=doc.sections.first{it.id=="day"}
        (0..23).forEach{h->assertTrue("$h",night.on(0,h)!=day.on(0,h))};assertTrue(night.on(0,23)&&night.on(0,2)&&day.on(0,6))
        assertFalse(day.on(1,10));assertTrue(doc.sections.first{it.id=="air"}.on(1,10))
    }
}
