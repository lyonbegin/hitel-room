package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class QuestTest {
    private val now="2026-12-30"
    private fun back(n:Int)=LocalDate.parse(now).minusDays(n.toLong()).toString()
    private fun run(start:String)=Quest(id="q1",village="v",name="블랙라벨",count=5,amount=5000,pid="mom",who="엄마",state="run",start=start)
    private fun tick(q:List<Quest>,vararg d:String)=QuestRule.tick(q,{d.toSet()},now)
    private fun List<Quest>.show()=map{"${it.state} ${it.days} ${it.start}"}
    @Test fun sevenDaysInARowWin(){
        assertEquals(listOf("run 0 $now"),tick(listOf(run(now))).show());assertEquals(listOf("run 3 ${back(3)}"),tick(listOf(run(back(3))),back(3),back(2),back(1)).show())
        val w=tick(listOf(run(back(6))),*(0..6).map(::back).toTypedArray());assertEquals(listOf("won 7 ${back(6)}","ask 0 "),w.show());assertEquals(now,w[0].at);assertEquals(5000,w[1].amount)
        assertEquals(LocalDate.parse(now).plusDays(1).toString(),QuestRule.approve(w,w[1].id,now)[1].start)
    }
    @Test fun aMissedDayStartsAgain(){
        assertEquals(listOf("fail 2 ${back(3)}","run 0 $now"),tick(listOf(run(back(3))),back(3),back(2)).show())
        assertEquals("하루도 못 한 것은 실패로 남기지 않는다",listOf("run 1 $now"),tick(listOf(run(back(3))),now).show())
    }
    @Test fun parentsWithTheirOwnPhoneDecideThere(){
        val ask=listOf(run("").copy(state="ask",start=""));val here=mapOf("t" to "here","id" to "q1")
        assertEquals("ask",QuestRule.act(ask,here,{false},now)[0].state);assertEquals("run",QuestRule.act(ask,here,{true},now)[0].state)
        assertEquals("한 마을에는 하나씩",1,QuestRule.act(ask,mapOf("t" to "make","id" to "q2","village" to "v"),{true},now).size)
        assertEquals("승인한 뒤에는 못 고친다",5000,QuestRule.act(QuestRule.act(ask,here,{true},now),mapOf("t" to "edit","id" to "q1","count" to 1,"amount" to 9),{true},now)[0].amount)
    }
    @Test fun namesAreShort(){
        assertEquals("블랙라벨",shortName("(15개정) 블랙라벨 중학 수학 2-1"));assertEquals("한빛중 영어",shortName("한빛중학교 2학년 기말 영어 족보"));assertEquals("쎈 중등수학",shortName("쎈 중등수학 2(상)"))
        assertEquals(mapOf("a" to "블랙라벨 중2","b" to "블랙라벨 중3"),shortNames(listOf("a" to "블랙라벨 중학 수학 2","b" to "블랙라벨 중학 수학 3")))
        assertEquals("알림",roadOf("알림 보여 줘")!!.first);assertNull(roadOf("이 문제집 3번 왜 답이 2야?"));assertNull(roadOf("일차함수 설명해 줘"))
    }
}
