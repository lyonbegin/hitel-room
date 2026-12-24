package com.hitel.ssai

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class ShopTest {
    private val shop=Shop(name="하늘미용실",open="10:00",close="20:00",days=listOf(2,3,4,5,6),restFrom="14:00",restTo="15:00",off=listOf("2026-12-25"),parking="지하에 두 시간 무료",edited=1)
    private fun at(d:Int,h:Int,m:Int=0)=LocalDateTime.of(2026,12,d,h,m)
    private val set=PhoneLine(rules=Situation.entries.associate{it.name to SetRule(when(it){Situation.OPEN->AnswerBy.AFTER_RING;Situation.REST->AnswerBy.TAKE;Situation.CLOSED->AnswerBy.TAKE;Situation.HOLIDAY->AnswerBy.TELL;else->AnswerBy.NOW},if(it==Situation.CLOSED)"영업이 끝났습니다. {다음 영업}에 열어요." else "")},busyFrom="17:00",busyTo="18:00")
    private val state=AppState(shop=shop,lines=listOf(set),migrated=1)
    @Test fun theDayIsDividedIntoSituations(){
        assertEquals(Situation.OPEN,shop.situation(set,at(24,11)));assertEquals(Situation.REST,shop.situation(set,at(24,14,30)))
        assertEquals(Situation.BUSY,shop.situation(set,at(24,17,30)));assertEquals(Situation.CLOSED,shop.situation(set,at(24,21)))
        assertEquals(Situation.HOLIDAY,shop.situation(set,at(25,11)));assertEquals(Situation.HOLIDAY,shop.situation(set,at(28,11)))
        val bar=shop.copy(open="18:00",close="02:00",restFrom="",restTo="",off=emptyList())
        // Saturday night goes on after midnight, although Sunday is a day off.
        assertEquals(Situation.OPEN,bar.situation(PhoneLine(),at(27,1)));assertEquals(Situation.HOLIDAY,bar.situation(PhoneLine(),at(27,3)))
        assertEquals(Situation.OPEN,shop.copy(open="00:00",close="00:00",restFrom="").situation(PhoneLine(),at(24,3)))
    }
    @Test fun eachSituationIsAnsweredInItsOwnWay(){
        fun ask(t:LocalDateTime,missed:Boolean,n:String="",s:AppState=state)=Switchboard.incoming(s,s.line(),n,t,missed)
        assertEquals(Action.SKIP,ask(at(24,11),false).action);assertEquals(Action.MENU,ask(at(24,11),true).action)
        assertEquals(Action.MENU,ask(at(24,17,30),false).action)
        ask(at(24,21),false).let{assertEquals(Action.MESSAGE,it.action);assertEquals("영업이 끝났습니다. 12월 26일 토요일 오전 10시에 열어요.",it.text)}
        ask(at(25,11),false).let{assertEquals(Action.ANSWER,it.action);assertTrue(it.text,it.text.contains("내일 오전 10시 이후"))}
        val held=state.copy(holdUntil=at(24,12).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli())
        assertEquals(Action.MENU,ask(at(24,11),false,"",held).action);assertEquals(Action.SKIP,ask(at(24,12,1),false,"",held).action)
    }
    @Test fun peopleComeBeforeTheClock(){
        val s=state.copy(contacts=listOf(Contact(name="엄마",number="010-1111-2222",group=Groups.FAMILY),Contact(name="광고",number="01033334444",group=Groups.BLOCK)))
        assertEquals(Action.SKIP,Switchboard.incoming(s,s.line(),"+82 10-1111-2222",at(24,17,30),true).action)
        assertEquals(Action.ANSWER,Switchboard.incoming(s,s.line(),"010-3333-4444",at(24,17,30),true).action)
        assertEquals(Action.MENU,Switchboard.incoming(s,s.line(),"010-9999-0000",at(24,17,30),true).action)
    }
    @Test fun aSituationLeadsWhereTheOwnerPointed(){
        val crew=Crew(id="c",draft=null,live=Version(1,Profile(name="예약 크루",work="예약")),active=true)
        fun with(r:SetRule)=state.copy(crews=listOf(crew),lines=listOf(set.copy(rules=set.rules!!+(Situation.OPEN.name to r))))
        fun ask(s:AppState,missed:Boolean)=Switchboard.incoming(s,s.line(),"",at(24,11),missed)
        val after=with(SetRule(AnswerBy.AFTER_RING,to=Way.VIDEO,seconds=20))
        assertEquals(Action.SKIP,ask(after,false).action);assertEquals(Action.VIDEO,ask(after,true).action);assertEquals(20,after.line().seconds(Situation.OPEN));assertEquals(15,after.line().seconds(Situation.BUSY))
        val direct=CallDesk(after,after.line(),ask(with(SetRule(AnswerBy.NOW,to=Way.VIDEO,crew="c")),false))
        direct.link=LinkSent.YES;assertTrue(direct.video);assertTrue(direct.opening().text.contains("문자의 주소"));direct.link=LinkSent.FAILED;assertTrue(direct.opening().text.contains("보내지 못해"))
        assertEquals("c",ask(with(SetRule(AnswerBy.NOW,to=Way.CREW,crew="c")),false).crewId);assertEquals(Action.MESSAGE,ask(with(SetRule(AnswerBy.NOW,to=Way.CREW,crew="gone")),false).action)
        assertEquals(Action.MESSAGE,ask(with(SetRule(AnswerBy.AFTER_RING,to=Way.NOTE)),true).action)
        // The older way of writing it reads the same and can be changed.
        val old=SetRule(AnswerBy.TAKE);assertEquals(Way.NOTE,old.way);assertEquals(SetRule(AnswerBy.AFTER_RING,to=Way.NOTE),old.first(true));assertEquals(Way.MENU,old.go(Way.MENU).way)
        val read=com.google.gson.Gson().fromJson("{\"by\":\"NOW\",\"say\":\"\"}",SetRule::class.java);assertEquals(Way.MENU,read.way);assertEquals("",read.crew)
    }
    @Test fun peopleCanBeSentElsewhere(){
        val s=state.copy(contacts=listOf(Contact(name="단골",number="01055556666",group=Groups.REGULAR),Contact(name="엄마",number="01011112222",group=Groups.FAMILY)))
        val l=set.copy(groups=mapOf(Groups.REGULAR to PersonWay.VIDEO,Groups.FAMILY to PersonWay.FLOW));val n=s.copy(lines=listOf(l))
        assertEquals(Action.VIDEO,Switchboard.incoming(n,l,"01055556666",at(24,11),false).action)
        assertEquals(Action.SKIP,Switchboard.incoming(n,l,"01011112222",at(24,11),false).action);assertEquals(Action.MENU,Switchboard.incoming(n,l,"01011112222",at(24,11),true).action)
    }
    @Test fun everyPackCanStartWork(){
        Packs.all.forEach{p->
            val s=Packs.apply(Move.up(AppState()).copy(shop=shop),p)
            assertEquals(1,s.lines.size);assertEquals(p.set.name,s.line().name);assertEquals(p.crews.size,s.line().assignments.size)
            s.crews.forEach{assertTrue(p.sector,it.operational);assertEquals(Origin.PACK,it.origin)}
            assertFalse(s.line().tested);assertTrue(s.favors.isNotEmpty())
            val desk=CallDesk(s,s.line(),Switchboard.incoming(s,s.line(),"",at(24,11),true))
            val hello=desk.opening().text
            assertTrue(hello,"AI" in hello);assertFalse(hello,"{" in hello);if(!p.personal)assertTrue(hello,"하늘미용실" in hello)
            // A second pack is added beside the one in use.
            val two=Packs.apply(s,p);assertEquals(2,two.lines.size);assertEquals(s.line().id,two.line().id);assertEquals(s.crews.size,two.crews.size);assertEquals(s.favors.size,two.favors.size)
        }
    }
    @Test fun aCrewKnowsTheShopAndAsksOnlyWhatItsTradeNeeds(){
        val s=Packs.apply(Move.up(AppState()).copy(shop=shop),Packs.of("미용·뷰티")!!)
        val desk=CallDesk(s,s.line(),Decision(Action.MENU))
        assertTrue(desk.prompt("주차 되나요").contains("두 시간 무료"))
        val p=desk.prompt("금요일 오후 3시에 커트 예약이요")
        assertFalse(p,"인원 정보를" in p);assertTrue(desk.pending)
        assertFalse(CallDesk(s,s.line(),Decision(Action.MENU)).prompt("예약 취소하고 싶어요").contains("정중히 거절"))
    }
    @Test fun aCallEndsInWork(){
        val turns=listOf(Turn("assistant","안녕하세요."),Turn("user","내일 저녁 7시에 네 명 예약하려고요"))
        val c=Work.card(Record(caller="010-1234-5678",channel=Record.INCOMING,turns=turns,pending=true,time=at(24,9).atZone(java.time.ZoneId.of("Asia/Seoul")).toInstant().toEpochMilli()),"01012345678","예약")!!
        assertEquals("예약",c.kind);assertEquals("19:00",c.fields["시각"]);assertEquals("4명",c.fields["인원"]);assertEquals(WorkState.ASK,c.state)
        assertNull(Work.card(Record(turns=listOf(Turn("assistant","안녕하세요."))),"",""))
        val r=Work.read("""네. {"summary":"예약을 원했습니다.","kind":"예약","name":"김하늘","fields":{"날짜":"2026-12-26","시각":"19:00","인원":"4명","엉뚱":"x"},"urgent":false,"questions":["주차 되나요?"]}""")!!
        val b=Work.better(c.copy(crew="c"),r)
        assertEquals("김하늘",b.who);assertEquals(listOf("날짜","시각","인원"),b.fields.keys.toList());assertEquals(listOf("요청 사항"),b.missing)
        assertEquals("[하늘미용실] 12월 26일(토) 19:00 4명 예약이 확정되었습니다. 변경이 필요하시면 이 번호로 연락해 주세요.",Work.message(b,shop))
        assertEquals(3_600_000L,Work.slot(b)!!.let{it.to-it.from});assertNull(Work.slot(b.copy(fields=emptyMap())))
        assertNull(Work.read("모르겠습니다"))
        // What the owner corrected is not written over by a summary that comes later.
        assertEquals("7명",Work.better(c.copy(fields=mapOf("인원" to "7명"),edited=c.time+5),r).fields["인원"])
    }
    @Test fun daysAreCountedFromTheCall(){
        val thursday=LocalDate.of(2026,12,24)
        assertEquals(LocalDate.of(2026,12,25),Work.day("금요일이요",thursday));assertEquals(LocalDate.of(2026,12,30),Work.day("다음 주 수요일",thursday))
        assertEquals(LocalDate.of(2027,1,3),Work.day("1월 3일",thursday));assertEquals(LocalDate.of(2026,12,24),Work.day("목요일",thursday));assertNull(Work.day("아무 때나",thursday))
    }
    @Test fun anAnswerTeachesTheCrew(){
        val s=Packs.apply(Move.up(AppState()).copy(shop=shop.copy(parking="")),Packs.of("식당·카페")!!);val crew=s.crews[0]
        val card=WorkCard(crew=crew.id,questions=listOf("반려견 동반 되나요?"),state=WorkState.DONE)
        val t=s.putCard(card).answer(card,"반려견 동반 되나요?","테라스 자리만 됩니다.")
        assertFalse(t.cards[0].open);assertEquals(2,t.crews[0].live!!.number)
        assertTrue(CallDesk(t,t.line(),Decision(Action.CREW,crew.id,Method.PHONE)).prompt("반려견 동반 가능해요?").contains("테라스 자리만"))
    }
    @Test fun oldSettingsKeepTheirMeaning(){
        val old=AppState(lines=listOf(PhoneLine(id="shop2",name="둘째"),PhoneLine(id="mobile",name="내 휴대전화",receiveWhen=ReceiveWhen.OUTSIDE,start="09:00",end="18:00",days=listOf(1,2,3,4,5),greeting="안녕하세요. AI가 대신 전화를 받고 있습니다. 원하시는 번호를 선택해 주세요.")),selectedLineId="shop2",
            records=listOf(Record(channel=Record.INCOMING,caller="엄마 · 010-1111-2222",pending=true,turns=listOf(Turn("user","전화 주세요")))))
        val s=Move.up(old)
        assertEquals("mobile",s.selectedLineId);assertEquals("기본 응대",s.line().name);assertEquals(1,s.cards.size);assertEquals("01011112222",s.cards[0].number)
        for(t in listOf(at(24,11),at(24,21),at(26,11),at(26,23)))assertEquals(t.toString(),Switchboard.allowed(old.lines[1],t,true),Switchboard.incoming(s,s.line(),"",t,true).action!=Action.SKIP)
        assertSame(s,Move.up(s));assertEquals(2,s.lines.size)
        val missed=Move.up(AppState());assertEquals(Action.SKIP,Switchboard.incoming(missed,missed.line(),"",at(24,3),false).action);assertEquals(Action.MENU,Switchboard.incoming(missed,missed.line(),"",at(24,3),true).action)
    }
    @Test fun aFavorKeepsItsBlanksAndItsPast(){
        val f=Favor(name="길",text="{도착지}까지 {방법}으로 가는 길 알려 줘")
        assertEquals(listOf("도착지","방법"),f.slots);assertEquals("서울역까지 버스으로 가는 길 알려 줘",f.fill(mapOf("도착지" to "서울역","방법" to "버스")))
        val g=f.change("길","{도착지} 가는 길");assertEquals(2,g.version);assertEquals(listOf(f.text),g.past)
    }
    @Test fun aLinkCallBecomesARecordAndItsNoteBecomesWork(){
        val base=LinkLog("c1","l","인스타그램","vi","ringing",began=5)
        assertTrue(LinkTalk.keep(AppState(),base).records.isEmpty())
        val missed=LinkTalk.keep(AppState(),base.copy(state="missed"))
        assertEquals("받지 못함",missed.records.single().status);assertTrue(missed.records.single().realCall);assertTrue(missed.cards.isEmpty())
        val note=base.copy(state="missed",contact="카톡 abc, 010-1234-5678",message="Tôi muốn đặt lịch")
        val left=LinkTalk.keep(missed,note,"예약하고 싶어요")
        assertEquals(1,left.records.size);assertEquals("예약하고 싶어요",left.cards.single().title);assertEquals("01012345678",left.cards.single().number)
        assertTrue(left.records.single().turns.single().text.contains("Tôi"))
        // The same news twice changes nothing, also after the card was dealt with.
        val done=left.copy(cards=listOf(left.cards.single().with(WorkState.DONE,"끝")))
        assertEquals(done,LinkTalk.keep(done,note,"예약하고 싶어요"))
        assertEquals("손님(베트남어) · 인스타그램",LinkTalk.who(note));assertEquals("",LinkTalk.number("mail@example.com"))
        assertEquals(LinkHours(listOf(1,2),"09:00","18:00"),LinkTalk.hours(Shop(days=listOf(2,1))))
    }
}
