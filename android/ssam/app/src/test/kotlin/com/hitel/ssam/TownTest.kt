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
    @Test fun aSolvedProblemLetsMeChooseOneOfThree(){
        val p=TownBook.picks("책|0|3");assertEquals(p,TownBook.picks("책|0|3"));assertEquals(3,p.map{it.kind}.distinct().size);assertEquals(3,p.map{kinOf(it.kind).tribe}.distinct().size);assertEquals(3,p.map{it.kind%12}.distinct().size)
        val many=(0 until 800).map{TownBook.picks("k$it")};assertTrue(many.all{q->q.map{kinOf(it.kind).tribe}.distinct().size==3&&q.map{it.kind%12}.distinct().size==3});assertTrue(many.count{q->q.any{kinOf(it.kind).tribe==TownBook.ALL}} in 140..260);assertEquals((0 until 24).toSet(),many.flatten().map{it.kind}.toSet())
        val won=base.win(MonOffer(key="책|0|3",village="a",lesson="t"));assertEquals(p,won.offers[0].picks);assertSame(won,won.win(MonOffer(key="책|0|3",village="a")))
        val c=won.take("책|0|3",2,"b");assertEquals(p[2].trait,c.mons.last().trait);assertEquals(p[2].kind,c.mons.last().kind%24);assertEquals("b",c.mons.last().village);assertTrue(c.offers.isEmpty())
        assertSame(c,c.win(MonOffer(key="책|0|3",village="a")));assertSame(c,c.take("책|0|3",0));assertEquals(c,json.fromJson(json.toJson(c),TownBook::class.java))
    }
    @Test fun theSameKindCanComeAgain(){
        var b=base;for(i in 0 until 1200)b=b.meet(Mon(village="a",key="k$i",kind=i%24))
        assertEquals(b.mons.size,b.mons.map{it.kind}.distinct().size);assertTrue(b.mons.size>900);assertTrue(b.mons.count{it.kind%24==0}>=39)
        assertEquals("토리봉",monName(0));assertEquals("퐁이 3",monName(49))
        assertEquals(monNames,kins.map{it.name});assertTrue(kins.all{it.score.sum()==9&&it.score.all{s->s in 1..5}})
    }
    @Test fun everyQuestionUsesTheBattery(){
        assertEquals(100,base.charge);var b=base;repeat(TownBook.FREE){b=b.use()};assertEquals(0,b.charge);assertEquals(TownBook.GIFT,b.hearts);assertTrue(b.canAsk())
        b=b.use();assertEquals(TownBook.GIFT-1,b.hearts);assertEquals(TownBook.FREE-1,b.free);while(b.canAsk())b=b.use();assertSame(b,b.use())
    }
    @Test fun taxBecomesABatteryPack(){
        val a=base.coin(TownBook.PACK-50,"세금","tax|1");assertSame(a,a.coin(TownBook.PACK-50,"세금","tax|1"));assertSame(a,a.swap());assertSame(a,a.coin(-TownBook.PACK,"빚"))
        val full=a.coin(60,"세금","tax|2").swap("s");assertEquals(10,full.coins);assertEquals(TownBook.GIFT+1,full.hearts)
    }
    @Test fun everyVillageHasSomeoneWhoDoesAll(){
        assertTrue(base.mons.all{kinOf(it.kind).tribe==TownBook.ALL});assertEquals(listOf(0,1,2,3),base.missing("a"))
        val old=TownBook(villages=listOf(TownHouse("v","옛 마을")),mons=listOf(Mon(village="v",kind=1)));val now=old.settle(emptyList())
        assertEquals(2,now.mons.size);assertEquals(TownBook.ALL,kinOf(now.mons.last().kind).tribe);assertSame(now,now.settle(emptyList()));assertEquals(listOf(0,1,3),now.missing("v"))
    }
    @Test fun gradesAreReadStrictly(){
        assertEquals(Verdict(true,"좋아요"),Grader.read("생각 중\n{\"ok\":true,\"why\":\"좋아요\"}"))
        assertEquals(false,Grader.read("root = Col([a])\n{\"ok\": false, \"why\": \"다시\"}")!!.ok)
        assertNull(Grader.read("맞았어요"));assertNull(Grader.read("{\"ok\":\"yes\"}"))
    }
    @Test fun theServerHearsEachChangeOnce(){
        fun kinds(a:TownBook,b:TownBook)=TownCloud.events(a,b).map{it["t"]}
        assertEquals(listOf("village","village","mon","mon"),kinds(TownBook(),base))
        assertEquals(emptyList<String>(),kinds(base,base.win(MonOffer(key="x",village="a"))))
        assertEquals(listOf("free"),kinds(base,base.use()))
        val low=base.copy(free=0);assertEquals(listOf("free"),kinds(low,low.use()))
        val rich=base.coin(TownBook.PACK,"세금","tax|a");assertEquals(emptyList<String>(),kinds(base,rich));val sent=TownCloud.events(rich,rich.swap());assertEquals("swap",sent.last()["t"]);assertEquals(TownBook.PACK-TownBook.SERVER_PACK,sent.dropLast(1).sumOf{it["n"] as Int});assertTrue(sent.dropLast(1).all{(it["n"] as Int)<=1000})
        val won=base.pass("k").meet(Mon(village="a",key="k",lesson="t")).land("t","a");assertEquals(listOf("mon","land","pass"),kinds(base,won))
        assertEquals(listOf("fail"),kinds(base,base.fail(Missed("k","a"))));assertEquals(listOf("spend"),kinds(rich,rich.coin(-100,"빌려주기","spend|1")))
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
        assertNull(e.bookId);assertNull(e.coach);assertNull(e.guide);assertEquals("solve",e.copy(coach="solve").guide?.id);assertEquals(0,e.bookPage);assertEquals(0,e.copy(bookPage=0).days.size)
    }
}
