package com.hitel.ssai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** A pretend taxi app: a menu, a destination search, car types and a button that must never be pressed while learning. */
class AppLearnTest {
    private class Taxi:Hands {
        var at="other";var clock=0L;val pressed=mutableListOf<String>();val asked=mutableListOf<String>();var typed="";var first="home";private val back=ArrayDeque<String>()
        private fun menu(n:Int,l:String)=UiNode(n,l,"t:id/menu",".LinearLayout","t:id/grid",n,tap=true)
        override suspend fun screen()=if(at=="other")Screen("launcher",emptyList()) else Screen("com.taxi",when(at){
            "home"->listOf(UiNode(1,"이동","t:id/title",".TextView"),menu(2,"택시"),menu(3,"주차"),menu(4,"내 정보"),UiNode(5,"광고 지금 쿠폰 받기","t:id/ad",".ImageView","t:id/root",5,tap=true),UiNode(6,"알림 받기","t:id/alarm",".Switch","t:id/root",6,tap=true,checked=false))
            "map"->listOf(UiNode(1,"택시","t:id/title",".TextView"),UiNode(2,"어디로 갈까요?","t:id/dest",".EditText","t:id/box",0,edit=true,focused=true))+(if(typed.isEmpty())emptyList() else listOf(typed,typed+" 1번 출구",typed+" 주차장").mapIndexed{i,l->UiNode(3+i,l,"t:id/place",".ViewGroup","t:id/list",i,tap=true)})
            "cars"->listOf(UiNode(1,"차량 선택","t:id/title",".TextView"),UiNode(2,"일반 택시 4분 후 도착 예상 요금 17,000원","t:id/car",".ViewGroup","t:id/cars",0,tap=true),UiNode(3,"블루 파트너스 2분 후 도착 예상 요금 20,000원","t:id/car",".ViewGroup","t:id/cars",1,tap=true),UiNode(4,"호출하기","t:id/go",".Button","t:id/root",2,tap=true),UiNode(5,"확인","t:id/ok",".Button","t:id/root",3,tap=true))
            "long"->part()
            in entries->listOf(UiNode(1,at,"t:id/title",".TextView"),UiNode(2,"내용 $at","t:id/x$at",".TextView"))
            "parking"->listOf(UiNode(1,"주차","t:id/title",".TextView"),UiNode(2,"내 주변 주차장","t:id/near",".TextView"))
            else->listOf(UiNode(1,"내 정보","t:id/title",".TextView"),UiNode(2,"로그아웃","t:id/out",".Button","t:id/root",0,tap=true))})
        /** A long menu: only four entries fit on the screen. */
        var top=0
        private val entries=listOf("소리","화면","배터리","저장공간","Display","보안","계정","시스템")
        private fun part()=listOf(UiNode(1,"설정","t:id/title",".TextView"),UiNode(2,"","t:id/list",".RecyclerView","t:id/root",0,scroll=true))+entries.drop(top).take(4).mapIndexed{i,l->UiNode(3+i,l,"t:id/entry",".LinearLayout","t:id/list",i,tap=true,depth=1)}
        private fun go(to:String){back.addLast(at);at=to}
        override suspend fun open(app:String):String?{back.clear();typed="";top=0;at=first;return "com.taxi"}
        override suspend fun link(url:String,app:String)=false
        override suspend fun search(text:String,app:String)=false
        override suspend fun shortcut(id:String,app:String)=false
        override suspend fun tap(node:UiNode,long:Boolean):Boolean{pressed.add(node.label);when{at=="long"&&node.label in entries->go(node.label);node.label=="택시"->go("map");node.label=="주차"->go("parking");node.label=="내 정보"->go("me");node.id=="t:id/place"->go("cars")};return true}
        override suspend fun type(node:UiNode,text:String):Boolean{typed=text;return true}
        override suspend fun enter()=true
        override suspend fun scroll(node:UiNode?,direction:String):Boolean{if(at=="long")top=(top+if(direction=="up")-3 else 3).coerceIn(0,4);return true}
        override suspend fun back(){at=back.removeLastOrNull()?:"other";if(at=="home")typed=""}
        override suspend fun home(){at="other"}
        override suspend fun confirm(question:String):Boolean{asked.add(question);return true}
        override fun blocked()=""
        override fun progress(text:String,replay:Boolean){}
        override suspend fun pause(ms:Long){clock+=ms}
        override fun now()=clock
    }
    private val facts=AppFacts("모의 택시","com.taxi")
    private val nobody=Brain{_,u->throw AssertionError("no AI expected\n$u")}

    @Test fun theMapReachesTheCallButtonAndNeverPressesIt()=runBlocking{
        val phone=Taxi();val map=Explorer(phone,facts).run()
        println(map.outline())
        assertTrue(map.outline(),map.pages.any{p->p.finals.any{it.first=="호출하기"}})
        for(l in listOf("호출하기","확인","로그아웃","알림 받기","광고 지금 쿠폰 받기"))assertFalse(l,l in phone.pressed)
        assertTrue(phone.asked.isEmpty());assertTrue(map.pages.size in 5..8)
    }
    @Test fun aTaxiSkillIsLearnedPractisedAndRunWithAnotherPlace()=runBlocking{
        val map=Explorer(Taxi(),facts).run()
        val all=Candidates.from(map)
        val call=all.first{it.kind=="final"&&it.ends.contains("호출하기")}
        assertEquals(setOf("도착지"),call.values.keys)
        val names=Candidates.read("""{"n":${all.indexOf(call)+1},"goal":"{도착지}까지 택시 부르기","say":"{도착지}까지 택시 불러 줘"}""",facts.app,all)
        val skill=Candidates.skill(facts,call,names[call.n]!!)
        val job=AppJob(app=facts.app,pkg=facts.pkg,goal=skill.goal,values=call.values,said=AppTalk.fill(skill.phrases[0],call.values))
        val practice=Taxi();val tried=AppRunner(practice,nobody,practice=true).run(job,skill)
        assertEquals(tried.text,JobStatus.DONE,tried.status);assertFalse("호출하기" in practice.pressed)
        // The owner asks for another place, in their own words, after the file has been written and read again.
        val file=SkillFile.write(tried.skill!!);println(file)
        val back=SkillFile.read(file)!!
        assertEquals(tried.skill!!.steps,back.steps);assertEquals(tried.skill!!.phrases,back.phrases)
        assertTrue(file.startsWith("---\nname: taxi-"));assertTrue(file.contains("(누르기 전에 주인에게 묻기)"))
        val asked=AppTalk.recall("수원역까지 택시 불러 줘",listOf(back))!!
        val real=Taxi();val r=AppRunner(real,nobody).run(asked,back)
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals("수원역",real.typed);assertEquals(listOf("택시","수원역","호출하기"),real.pressed)
        assertEquals(1,real.asked.size);assertTrue(real.asked[0].contains("호출하기")&&real.asked[0].contains("수원역"))
    }
    @Test fun badNamesFallBackToPlainOnes(){
        val c=Candidate(1,listOf(SkillStep("search",text="{검색어}")),mapOf("검색어" to "음악"),"","검색 결과","search")
        assertTrue(Candidates.read("""{"n":1,"goal":"{가수} 찾기","say":"x"}""","유튜브",listOf(c)).isEmpty())
        assertTrue(Candidates.read("모르겠어요","유튜브",listOf(c)).isEmpty())
        assertEquals(mapOf(1 to null),Candidates.read("""[{"n":1,"skip":true}]""","유튜브",listOf(c)))
        assertEquals("유튜브에서 {검색어} 검색해 줘",Candidates.plain("유튜브",c).phrases.single())
        assertEquals(listOf("유튜브에서 {검색어} 찾아 줘"),Candidates.read("""{"n":1,"goal":"{검색어} 검색","say":"{검색어} 찾아 줘"}""","유튜브",listOf(c))[1]!!.phrases)
    }
    @Test fun koreanNamesStayWithTheirOwnScreen(){
        fun page(n:Int,t:String)=Candidate(n,listOf(SkillStep("open",text="Clock")),emptyMap(),"",t,"page")
        val some=listOf(page(3,"Timer"),page(4,"Bedtime"),page(5,"Alarm sound"))
        // One line is missing, one is not Korean: only the right one is used.
        val got=Candidates.words("""{"name":"Bedtime","ko":"취침 시간"}
{"name":"Alarm sound","ko":"Alarm sound"}""","Clock",some)
        assertEquals(setOf(4),got.keys);assertEquals("취침 시간 열기",got[4]!!.goal)
        assertEquals(listOf("Clock에서 취침 시간 열어 줘","Clock에서 Bedtime 열어 줘"),got[4]!!.phrases)
        assertTrue(Candidates.clear("{도착지}까지 택시 불러 줘"));assertFalse(Candidates.clear("{검색어} 찾아 줘"));assertFalse(Candidates.clear("설정 열어 줘"))
    }
    @Test fun aLongMenuIsReadToTheEndAndItsLastEntryFoundAgain()=runBlocking{
        val phone=Taxi().apply{first="long"};val map=Explorer(phone,facts).run()
        println(map.outline());assertEquals(9,map.pages.size)
        val c=Candidates.from(map).first{it.ends=="시스템"};val s=Candidates.skill(facts,c,Candidates.plain(facts.app,c))
        val again=Taxi().apply{first="long"};val r=AppRunner(again,nobody).run(AppJob(app=facts.app,pkg=facts.pkg,goal=s.goal),s)
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals("시스템",again.at)
    }
    @Test fun aButtonWithoutEffectIsNotOfferedTwice()=runBlocking{
        val seen=mutableListOf<String>();val said=ArrayDeque(listOf("open_app","tap n5","tap n5","tap n1","tap n3"))
        val r=AppRunner(Taxi(),{_,u->seen.add(u);said.removeFirst()}).run(AppJob(app=facts.app,pkg=facts.pkg,goal="주차 열기"))
        assertEquals(r.text,JobStatus.DONE,r.status);assertTrue(seen[1].contains("[n5]"));assertFalse(seen[2].contains("[n5]"));assertFalse(seen[1].contains("[n1]"));assertTrue(seen[1].contains("- \"이동\""))
    }
    @Test fun openingAScreenEndsWhenItIsOpen()=runBlocking{
        // The model never says that it is finished, and calls the wrong tool in between.
        val said=ArrayDeque(listOf("open_app{}<tool_call|>","open_app{}<tool_call|>","{\"action\":\"tap\",\"node\":\"n3\"}"))
        val r=AppRunner(Taxi(),{_,_->said.removeFirst()}).run(AppJob(app=facts.app,pkg=facts.pkg,goal="주차 열기"))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(2,r.skill!!.steps.size);assertTrue(said.isEmpty())
    }
    @Test fun foreignSkillFilesAreCheckedNotTrusted(){
        assertNull(SkillFile.read("---\nname: qr-code\ndescription: Generates a QR code\n---\n# Instructions\nYou MUST use the `run_js` tool"))
        assertNull(SkillFile.read("---\nname: x\n---\n```ssai-steps\n{\"app\":\"a\",\"goal\":\"b\",\"phrases\":[],\"slots\":[],\"steps\":[{\"kind\":\"shell\",\"text\":\"rm\"}]}\n```"))
        assertNull(SkillFile.read("---\nname: x\n---\n```ssai-steps\n{깨짐\n```"))
    }
}
