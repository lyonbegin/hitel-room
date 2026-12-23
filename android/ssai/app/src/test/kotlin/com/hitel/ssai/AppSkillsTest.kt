package com.hitel.ssai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AppSkillsTest {
    /** A pretend phone: screens that lead to one another, a clock that only moves when somebody waits. */
    private class Phone(val app:String,val screens:Map<String,List<UiNode>>,val moves:(String,String,String)->String?):Hands {
        var at="other";var clock=0L;val pressed=mutableListOf<String>();val typed=mutableListOf<String>();var agree=true;val asked=mutableListOf<String>();var stop=""
        override suspend fun screen()=Screen(if(at=="other")"launcher" else app,screens[at].orEmpty().map{if(it.edit)it.copy(label=typed.lastOrNull()?:it.label) else it})
        private fun go(kind:String,what:String){moves(at,kind,what)?.let{at=it}}
        override suspend fun open(app:String):String?{at="home";return this.app}
        override suspend fun link(url:String,app:String):Boolean{go("link",url);return true}
        override suspend fun search(text:String,app:String):Boolean{typed.add(text);go("search",text);return true}
        override suspend fun shortcut(id:String,app:String):Boolean{go("shortcut",id);return true}
        override suspend fun tap(node:UiNode,long:Boolean):Boolean{pressed.add(node.label);go("tap",node.label.ifBlank{node.id});return true}
        override suspend fun type(node:UiNode,text:String):Boolean{typed.add(text);return true}
        override suspend fun enter():Boolean{go("enter",typed.last());return true}
        override suspend fun scroll(node:UiNode?,direction:String)=true
        override suspend fun back(){go("back","")}
        override suspend fun home(){at="other"}
        override suspend fun confirm(question:String):Boolean{asked.add(question);return agree}
        override fun blocked()=stop
        override fun progress(text:String,replay:Boolean){}
        override suspend fun pause(ms:Long){clock+=ms}
        override fun now()=clock
    }
    private class Script(vararg val lines:String):Brain{var at=0;override suspend fun think(system:String,user:String):String{assertTrue("asked more than expected:\n$user",at<lines.size);return lines[at++]}}
    private val silent=Brain{_,u->fail("no AI expected:\n$u");""}

    // ---- A video app ----
    private fun video(n:Int,title:String)=UiNode(n,title,"",".ViewGroup","v:id/results",n,tap=true)
    private fun youtube(vararg titles:String)=Phone("v",mapOf(
        "home" to listOf(UiNode(1,"검색","v:id/search_btn",".ImageView","v:id/bar",2,tap=true),UiNode(2,"추천 영상 하나","",".ViewGroup","v:id/feed",0,tap=true),UiNode(3,"다른 추천 영상","",".ViewGroup","v:id/feed",1,tap=true)),
        "search" to listOf(UiNode(1,"YouTube 검색","v:id/search_box",".EditText","v:id/bar",1,edit=true,focused=true)),
        "results" to titles.mapIndexed{i,t->video(i+1,t)},"play" to listOf(UiNode(1,"일시중지","v:id/pause",".ImageView","v:id/player",0,tap=true)))){at,kind,what->when{
            at=="home"&&kind=="tap"&&what=="검색"->"search";at=="search"&&kind=="enter"->"results";at=="results"&&kind=="tap"->"play";else->null}}
    private val job=AppJob(app="유튜브",goal="{검색어} 검색해서 첫 영상 재생",values=mapOf("검색어" to "아이유"),said="유튜브에서 아이유 틀어 줘")
    private val searching=arrayOf("""{"action":"open"}""","""{"action":"tap","node":"n1"}""","""{"action":"type","node":"n1","text":"아이유"}""","""{"action":"enter"}""","""{"action":"tap","node":"n1","first":true}""","""{"action":"done","result":"재생했어요."}""")
    private fun learned()=runBlocking{AppRunner(youtube("아이유 - 좋은 날","아이유 - 밤편지"),Script(*searching)).run(job).skill!!}

    @Test fun firstRunIsLearnedAndRepeatedWithoutAi()=runBlocking{
        val first=AppRunner(youtube("아이유 - 좋은 날","아이유 - 밤편지"),Script(*searching)).run(job)
        assertEquals(JobStatus.DONE,first.status);assertEquals(6,first.thinks)
        val skill=first.skill!!
        assertEquals(listOf("open","tap","type","enter","tap"),skill.steps.map{it.kind})
        assertEquals("{검색어}",skill.steps[2].text);assertEquals("유튜브에서 {검색어} 틀어 줘",skill.phrases.single())
        // Another singer, other titles: same steps, new value, no model.
        val next=AppTalk.recall("유튜브에서 뉴진스 틀어줘",listOf(skill))!!
        val phone=youtube("뉴진스 - 하입보이","뉴진스 - 디토")
        val second=AppRunner(phone,silent).run(next,skill)
        assertEquals(JobStatus.DONE,second.status);assertTrue(second.replay);assertEquals(0,second.thinks)
        assertEquals("뉴진스",phone.typed.single());assertEquals("뉴진스 - 하입보이",phone.pressed.last());assertEquals("play",phone.at)
        assertTrue("replay ${second.ms} vs ${first.ms}",second.ms<first.ms)
    }
    @Test fun aLinkKeepsItsValueAsASlot()=runBlocking{
        val phone=youtube("a","b");val go=Phone("v",phone.screens){_,k,w->if(k=="link"&&"search_query=" in w)"results" else if(k=="tap")"play" else null}
        val r=AppRunner(go,Script("""{"action":"link","url":"https://www.youtube.com/results?search_query=%EC%95%84%EC%9D%B4%EC%9C%A0"}""","""{"action":"tap","node":"n1","first":true}""","""{"action":"done"}""")).run(job)
        assertEquals("https://www.youtube.com/results?search_query={검색어}",r.skill!!.steps[0].text)
    }
    @Test fun onlyTheMissingStepIsAskedAgain()=runBlocking{
        val skill=learned()
        // The search button lost its name and id in an update.
        val old=youtube("뉴진스 1","뉴진스 2")
        val changed=Phone("v",old.screens+("home" to listOf(UiNode(1,"돋보기","v:id/lens",".ImageView","v:id/top",0,tap=true)))){at,kind,what->
            when{at=="home"&&what=="돋보기"->"search";at=="search"&&kind=="enter"->"results";at=="results"&&kind=="tap"->"play";else->null}}
        val script=Script("""{"action":"tap","node":"n1"}""")
        val r=AppRunner(changed,script).run(job.copy(values=mapOf("검색어" to "뉴진스")),skill)
        assertEquals(JobStatus.DONE,r.status);assertEquals(1,r.thinks);assertFalse(r.replay);assertEquals("play",changed.at)
        assertEquals("v:id/lens",r.skill!!.steps[1].mark!!.id);assertEquals(2,r.skill!!.version);assertEquals(skill.id,r.skill!!.id)
    }
    @Test fun detoursAreNotLearned()=runBlocking{
        val y=youtube("a","b")
        val phone=Phone("v",y.screens+("wrong" to listOf(UiNode(1,"알림 없음","v:id/none")))){at,kind,what->when{at=="home"&&what=="추천 영상 하나"->"wrong";at=="wrong"&&kind=="back"->"home";else->y.moves(at,kind,what)}}
        val r=AppRunner(phone,Script(searching[0],"""{"action":"tap","node":"n2"}""","""{"action":"back"}""",*searching.drop(1).toTypedArray())).run(job)
        assertEquals(listOf("open","tap","type","enter","tap"),r.skill!!.steps.map{it.kind})
    }

    // ---- A messenger ----
    private fun talk(vararg names:String)=Phone("k",mapOf("home" to names.mapIndexed{i,n->UiNode(i+1,n,"k:id/chat_row",".RelativeLayout","k:id/list",i,tap=true)},
        "room" to listOf(UiNode(1,"메시지 입력","k:id/message_edit",".EditText","k:id/bar",0,edit=true,focused=true),UiNode(2,"전송","k:id/send_btn",".ImageButton","k:id/bar",1,tap=true)),
        "sent" to listOf(UiNode(1,"보냄","k:id/bubble")))){at,kind,what->when{at=="home"&&kind=="tap"->"room";at=="room"&&what=="전송"->"sent";else->null}}
    private val message=AppJob(app="카카오톡",goal="{받는 사람}에게 {내용} 보내기",values=mapOf("받는 사람" to "엄마","내용" to "지금 출발해"),said="카톡으로 엄마에게 지금 출발해 라고 보내 줘")
    private val sending=arrayOf("""{"action":"open"}""","""{"action":"tap","node":"n1"}""","""{"action":"type","node":"n1","text":"지금 출발해"}""","""{"action":"tap","node":"n2"}""","""{"action":"done"}""")
    @Test fun aMessageNeverGoesToSomeoneElse()=runBlocking{
        val first=talk("엄마","아빠");val skill=AppRunner(first,Script(*sending)).run(message).skill!!
        assertEquals(1,first.asked.size);assertTrue(first.asked[0].contains("엄마")&&first.asked[0].contains("지금 출발해"))
        val dad=AppTalk.recall("카톡으로 아빠에게 늦어요 라고 보내줘",listOf(skill))!!
        assertEquals(mapOf("받는 사람" to "아빠","내용" to "늦어요"),dad.values)
        val phone=talk("엄마","아빠")
        assertEquals(JobStatus.DONE,AppRunner(phone,silent).run(dad,skill).status)
        assertEquals(listOf("아빠","전송"),phone.pressed)
        // Repeating is still not permission to send.
        assertEquals(1,phone.asked.size);assertTrue(phone.asked[0].contains("아빠")&&phone.asked[0].contains("늦어요"))
        // Nobody by that name: the model is asked instead of taking the first row.
        val nobody=talk("엄마","아빠")
        val r=AppRunner(nobody,Script("""{"action":"ask","text":"동생을 찾지 못했어요."}""")).run(dad.copy(values=mapOf("받는 사람" to "동생","내용" to "늦어요")),skill)
        assertEquals(JobStatus.STOPPED,r.status);assertTrue(nobody.pressed.isEmpty())
    }
    @Test fun aNameIsFoundAmongLookAlikesWhateverStandsNextToIt()=runBlocking{
        val skill=AppRunner(talk("엄마 오후 3:12 어디야"),Script(*sending)).run(message).skill!!
        assertEquals("{받는 사람}",skill.steps[1].mark!!.label)
        val rows=Screen("k",listOf("아빠친구 어제","아빠 방금 응").flatMapIndexed{i,n->listOf(UiNode(i*2+1,n,"k:id/chat_row",".RelativeLayout","k:id/list",i,tap=true),UiNode(i*2+2,n.substringBefore(' '),"k:id/name",".TextView","k:id/chat_row",0,own=false))})
        assertEquals("아빠",Skills.find(rows,skill.steps[1].mark!!,mapOf("받는 사람" to "아빠"))!!.label)
        // Without a separate name line it is not clear which one is meant.
        assertNull(Skills.find(rows.copy(nodes=rows.nodes.filter{it.tap}),skill.steps[1].mark!!,mapOf("받는 사람" to "아빠")))
    }
    @Test fun refusingStopsBeforeThePress()=runBlocking{
        val phone=talk("엄마").apply{agree=false}
        val r=AppRunner(phone,Script(*sending)).run(message)
        assertEquals(JobStatus.STOPPED,r.status);assertEquals(listOf("엄마"),phone.pressed);assertNull(r.skill)
    }
    @Test fun moneyAndPasswordsAreLeftToTheOwner()=runBlocking{
        val shop=Phone("s",mapOf("home" to listOf(UiNode(1,"결제하기","s:id/go",".Button","s:id/bar",0,tap=true)),"pw" to listOf(UiNode(1,"","s:id/pw",".EditText","",0,edit=true,secret=true)))){_,_,_->null}
        val buy=AppJob(app="가게",goal="주문",said="가게에서 주문해 줘")
        val r=AppRunner(shop,Script("""{"action":"open"}""","""{"action":"tap","node":"n1"}""")).run(buy)
        assertEquals(JobStatus.HANDOVER,r.status);assertTrue(shop.pressed.isEmpty())
        // The next time it goes straight to the same point and stops there again.
        val again=AppRunner(shop,silent).run(buy,r.skill)
        assertEquals(JobStatus.HANDOVER,again.status);assertTrue(shop.pressed.isEmpty())
        shop.at="pw"
        assertEquals(JobStatus.HANDOVER,AppRunner(shop,Script("""{"action":"type","node":"n1","text":"1234"}""")).run(buy).status)
        assertTrue(shop.typed.isEmpty());assertFalse(Screen("s",shop.screens["pw"]!!.map{it.copy(label="secret!")}).listing().contains("secret!"))
    }
    @Test fun aCallStopsTheWork()=runBlocking{
        val phone=youtube("a").apply{stop="전화가 와서 멈췄어요."}
        val r=AppRunner(phone,silent).run(job,learned())
        assertEquals(JobStatus.STOPPED,r.status);assertTrue(phone.pressed.isEmpty())
    }
    @Test fun nonsenseAndDeadEndsEnd()=runBlocking{
        assertEquals(JobStatus.FAILED,AppRunner(youtube("a"),{_,_->"모르겠습니다"}).run(job).status)
        assertEquals(JobStatus.FAILED,AppRunner(youtube("a"),{_,_->"""{"action":"tap","node":"n99"}"""}).run(job).status)
        val still=Phone("v",mapOf("other" to listOf(UiNode(1,"a","i",tap=true)))){_,_,_->null}
        assertEquals(JobStatus.FAILED,AppRunner(still,{_,_->"""{"action":"tap","node":"n1"}"""}).run(job).status)
    }
    @Test fun informationIsReadFreshEveryTime()=runBlocking{
        val weather=Phone("w",mapOf("home" to listOf(UiNode(1,"서울 3도 맑음","w:id/now")))){_,_,_->null}
        val ask=AppJob(app="날씨",goal="오늘 날씨 확인",answer=true,said="날씨 앱에서 오늘 날씨 알려 줘")
        val s=AppRunner(weather,Script("""{"action":"open"}""","""{"action":"done","result":"3도예요."}""")).run(ask).skill!!
        val r=AppRunner(weather,Script("""{"action":"done","result":"서울은 3도이고 맑아요."}""")).run(ask,s)
        assertEquals("서울은 3도이고 맑아요.",r.text);assertEquals(1,r.thinks)
    }

    // ---- Reading requests ----
    @Test fun sentencesThatAskForMoreAreNotRecalled(){
        val s=listOf(learned())
        assertEquals("뉴진스 신곡",AppTalk.recall(" 유튜브에서  뉴진스 신곡 틀어 줘! ",s)!!.values["검색어"])
        for(q in listOf("유튜브에서 뉴진스 검색하고 구독 취소해서 틀어 줘","유튜브에서 뉴진스 말고 아이유 틀어 줘","유튜브에서 틀어 줘","유튜브에서 뉴진스 틀어 줄 수 있어?","넷플릭스에서 뉴진스 틀어 줘"))assertNull(q,AppTalk.recall(q,s))
    }
    @Test fun appLineIsTakenOffTheAnswer(){
        val (text,j)=AppTalk.split("유튜브에서 틀게요.\n//APP {\"app\":\"유튜브\",\"goal\":\"{검색어} 재생\",\"values\":{\"검색어\":\"아이유\"}}")
        assertEquals("유튜브에서 틀게요.",text);assertEquals("아이유 재생",j.single().text)
        assertTrue(AppTalk.split("하나\n//AP").second.isEmpty());assertEquals("하나",AppTalk.split("하나\n//AP").first)
        assertTrue(AppTalk.split("하나\n//APP {깨짐").second.isEmpty());assertEquals("그대로",AppTalk.split("그대로").first)
    }
    @Test fun cautionKnowsButtonsFromContent(){
        val none=Screen("",emptyList())
        fun of(label:String,id:String="")=Caution.of(UiNode(1,label,id,tap=true),none)
        for(l in listOf("전송","보내기","주문하기","삭제","전화 걸기","동의하고 계속","Send","강제 종료","Force stop","Clear storage","호출하기","택시 호출","일반 택시 호출하기","호출 취소"))assertEquals(l,Caution.Kind.ASK,of(l))
        for(l in listOf("결제하기","12,000원 결제","송금","이체하기"))assertEquals(l,Caution.Kind.OWNER,of(l))
        for(l in listOf("검색","주문 내역","결제 수단","아이유 - 좋은 날","택시","호출 내역","전화번호 삭제하는 방법을 자세히 알아보는 긴 영상 제목입니다"))assertEquals(l,Caution.Kind.FREE,of(l))
        assertEquals(Caution.Kind.ASK,of("","k:id/send_btn"))
        assertEquals(Caution.Kind.ASK,Caution.of(UiNode(1,"확인"),Screen("",listOf(UiNode(2,"사진을 삭제하시겠습니까?")))))
        assertEquals(Caution.Kind.FREE,Caution.enter(UiNode(1,"검색","v:id/search_box",edit=true)));assertEquals(Caution.Kind.ASK,Caution.enter(UiNode(1,"메시지","k:id/message_edit",edit=true)))
    }
    @Test fun severalAppsAreSeveralJobs(){
        val (text,jobs)=AppTalk.split("카카오맵으로 길을 보고 카카오 T로 택시를 부를게요.\n//APP {\"app\":\"카카오맵\",\"package\":\"net.daum.android.map\",\"goal\":\"{도착지} 길찾기\",\"values\":{\"도착지\":\"수원역\"},\"answer\":true}\n//APP {\"app\":\"카카오 T\",\"package\":\"아무거나\",\"goal\":\"{도착지}까지 택시 부르기\",\"values\":{\"도착지\":\"수원역\"}}")
        assertEquals("카카오맵으로 길을 보고 카카오 T로 택시를 부를게요.",text);assertEquals(listOf("카카오맵","카카오 T"),jobs.map{it.app})
        assertTrue(jobs[0].answer);assertEquals("net.daum.android.map",jobs[0].target);assertEquals("카카오 T",jobs[1].target)
    }
    @Test fun gemmaToolCallsAreUnderstood(){
        assertEquals(AppAction("tap",3,first=true),AppAction.parse("""{"name":"tap","arguments":{"node":3.0,"first":"true"}}"""))
        assertEquals(AppAction("done",-1,"끝"),AppAction.parse("""{"name":"finish","arguments":{"result":"끝"}}"""))
        assertEquals(AppAction("open"),AppAction.parse("""{"name":"open_app","arguments":{}}"""))
        assertEquals(9,AppAction.tools.size)
        assertEquals(AppAction("tap",3),AppAction.parse("open_app\ntap\nn3"))
        assertEquals(AppAction("type",4,"서울역"),AppAction.parse("type_text(n4, \"서울역\")"));assertEquals(AppAction("enter"),AppAction.parse("press_enter"))
        assertEquals(AppAction("open"),AppAction.parse("open_app{}<tool_call|>"));assertFalse(AppAction.offer(true).any{it.contains("open_app")})
        assertNull(AppAction.parse("tap"));assertNull(AppAction.parse("모르겠어요"))
    }
    @Test fun practiceStopsBeforeTheButtonAndStillLearnsIt()=runBlocking{
        val phone=talk("엄마")
        val r=AppRunner(phone,Script(*sending),practice=true).run(message)
        assertEquals(JobStatus.DONE,r.status);assertEquals(listOf("엄마"),phone.pressed);assertTrue(phone.asked.isEmpty())
        assertEquals(listOf("open","tap","type","tap"),r.skill!!.steps.map{it.kind})
        val real=talk("엄마");AppRunner(real,silent).run(message,r.skill)
        assertEquals(1,real.asked.size);assertEquals("전송",real.pressed.last())
    }
}
