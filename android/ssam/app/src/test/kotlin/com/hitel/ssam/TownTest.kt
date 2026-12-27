package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test

class TownTest {
    private val base=TownBook().settle(listOf("a" to "수학","b" to "영어"))
    @Test fun everyClassGetsOneVillage(){
        assertEquals(2,base.villages.size);assertEquals(2,base.mons.size);assertEquals(TownBook.GIFT,base.hearts)
        assertSame(base,base.settle(listOf("a" to "수학","b" to "영어")))
        val more=base.settle(listOf("c" to "과학","a" to "수학 심화","b" to "영어"))
        assertEquals(3,more.villages.size);assertEquals(TownBook.GIFT,more.hearts);assertEquals("수학 심화",more.villages.first{it.id=="a"}.name)
    }
    @Test fun oneProblemBringsOneMon(){
        val m=Mon(village="a",key="책|0|3",lesson="t");val b=base.sit(listOf("책|0|3"));val seat=b.seat("책|0|3")
        val c=b.meet(m);assertEquals(seat,c.mons.last().kind);assertSame(c,c.meet(m))
        assertEquals(TownBook.PER_LESSON-1,c.left("t"));assertEquals(c,json.fromJson(json.toJson(c),TownBook::class.java))
    }
    @Test fun kindsNeverRepeatAndRunOutGently(){
        var b=base;for(i in 0 until 400)b=b.meet(Mon(village="a",key="k$i"))
        assertEquals(TownBook.KINDS,b.mons.size);assertEquals(b.mons.size,b.mons.map{it.kind}.distinct().size)
        assertEquals("토리봉",monName(0));assertEquals("퐁이 3",monName(49))
    }
    @Test fun aLessonCostsOneHeart(){
        assertTrue(base.canAsk("t"))
        val open=base.paid("t","수학");assertEquals(TownBook.GIFT-1,open.hearts);assertSame(open,open.paid("t","수학"))
        val poor=TownBook(hearts=0,opened=listOf("t"),free=0);assertTrue(poor.canAsk("t"));assertFalse(poor.canAsk("u"));assertFalse(poor.canAsk(""))
        var f=TownBook(hearts=1);repeat(TownBook.FREE){f=f.paid("","")};assertEquals(1,f.hearts);assertEquals(0,f.free);f=f.paid("","");assertEquals(0,f.hearts);assertEquals(TownBook.FREE-1,f.free)
    }
    @Test fun theSameTaxIsCountedOnce(){
        val a=base.heart(2,"세금","tax|1");assertSame(a,a.heart(2,"세금","tax|1"));assertSame(a,a.heart(-99,"빚"))
    }
    @Test fun gradesAreReadStrictly(){
        assertEquals(Verdict(true,"좋아요"),Grader.read("생각 중\n{\"ok\":true,\"why\":\"좋아요\"}"))
        assertEquals(false,Grader.read("root = Col([a])\n{\"ok\": false, \"why\": \"다시\"}")!!.ok)
        assertNull(Grader.read("맞았어요"));assertNull(Grader.read("{\"ok\":\"yes\"}"))
    }
    @Test fun theServerHearsEachChangeOnce(){
        fun kinds(a:TownBook,b:TownBook)=TownCloud.events(a,b).map{it["t"]}
        assertEquals(listOf("village","village","mon","mon"),kinds(TownBook(),base))
        assertEquals(emptyList<String>(),kinds(base,base.sit(listOf("x"))))
        assertEquals(listOf("open"),kinds(base,base.paid("t","수학")))
        assertEquals(listOf("free"),kinds(base,base.paid("","")))
        val low=base.copy(free=0);assertEquals(listOf("free"),kinds(low,low.paid("","")))
        val won=base.pass("k").meet(Mon(village="a",key="k",lesson="t")).land("t","a");assertEquals(listOf("mon","land","pass"),kinds(base,won))
        assertEquals(listOf("fail"),kinds(base,base.fail(Missed("k","a"))));assertEquals(listOf("spend"),kinds(base,base.heart(-1,"빌려주기","spend|1")))
        assertEquals("ABCD-2345",shown("ABCD2345"))
    }
    @Test fun aForgivenDayFinishesTheWeek(){
        val m=MissionState(phase="lost",day=6,plan=Agreement(ids=listOf(6),source="learning"),people=mutableListOf(Person("엄마",9000,status="ok",id="person-1")))
        for(d in 0..5)m.progress["6-$d"]=Prog(1,true)
        m.history.add(Report(m.week,false));m.issues.add(Issue("record",6,"6-6","x"))
        Week.recheck(m);assertEquals("lost",m.phase)
        m.issues[0].answer="승인";m.moves["6-6"]=-1;Week.recheck(m);assertEquals("won",m.phase);assertEquals("person-1",m.history[0].pay[0].pid);assertEquals(1,m.history.size)
    }
    @Test fun gemmaNumbersMustBeOnTheList(){
        assertEquals(2,VillageMind.number(" 3.",5));assertEquals(-1,VillageMind.number("9",5));assertEquals(-1,VillageMind.number("build",5));assertEquals("이",josa("토리봉"));assertEquals("가",josa("책갈피"))
    }
    @Test fun oldClassesStillOpen(){
        val e=json.fromJson("{\"course\":{\"id\":\"x\",\"name\":\"n\",\"level\":\"\",\"grade\":0,\"subject\":\"수학\",\"goals\":[],\"focus\":\"f\",\"books\":[]},\"plan\":{},\"days\":[]}",Enrollment::class.java)
        assertNull(e.bookId);assertEquals(0,e.bookPage);assertEquals(0,e.copy(bookPage=0).days.size)
    }
}
