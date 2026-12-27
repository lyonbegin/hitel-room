package com.hitel.ssai

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AppManualTest {
    private val K="com.kakao.talk"
    private val manual=AppManuals.read(File("src/main/assets/manuals/$K.json").readText())!!
    /** The chat list and a room, as they were captured on a real phone. */
    private class Talk(val names:List<String>,val friends:List<String> = emptyList(),val opened:(String)->String={it}):Hands {
        val K="com.kakao.talk"
        var at="other";var room="";var text="";var find="";var picked="";val links=mutableListOf<String>();var newLink=true;val shared=mutableListOf<String>();val sent=mutableListOf<String>();val asked=mutableListOf<String>();var agree=true;var clock=0L
        override suspend fun screen()=Screen(if(at=="other")"launcher" else K,when(at){
            "start"->listOf(UiNode(1,"Regular Chat","$K:id/find_parent",".Button",tap=true))
            "pick"->listOf(UiNode(1,find.ifEmpty{"Name/Phone No. Search"},"$K:id/edit_text",".EditText",edit=true),UiNode(2,"OK","",".Button",tap=true))+
                friends.filter{find.isNotEmpty()&&find in it}.flatMapIndexed{i,n->listOf(UiNode(10+i*2,"Not selected, $n, Check box","",".RelativeLayout",tap=true),UiNode(11+i*2,n,"$K:id/name",".TextView",depth=1))}
            "chats"->listOf(UiNode(1,"Chats","$K:id/toolbar_main_title_text",".TextView"),UiNode(90,"Start a Chat","",".Button",tap=true),UiNode(91,"All","$K:id/tab_layout",".CheckBox",tap=true),
                UiNode(92,"Unread 2 new messages","$K:id/tab_layout",".CheckBox",tap=true),UiNode(93,"Friends tab","",".View",tap=true),UiNode(94,"Chats tab 2 new notification(s)","",".View"))+names.flatMapIndexed{i,n->listOf(
                UiNode(2+i*2,"$n, 어제 고마웠어요, 오후 1:08","",".Button","$K:id/recycler_view",i,tap=true),UiNode(3+i*2,n,"$K:id/name",".TextView","$K:id/layout_title",0,depth=1))}
            "room"->listOf(UiNode(1,room,"$K:id/toolbar_default_title_text",".TextView"),UiNode(2,text,"$K:id/message_edit_text",".EditText",edit=true,tap=true))+
                (if(text.isEmpty())emptyList() else listOf(UiNode(3,"","$K:id/send_button_layout",".Button",tap=true)))
            else->emptyList()})
        override suspend fun open(app:String):String?{at="chats";return K}
        override suspend fun link(url:String,app:String):Boolean{links.add(url);if(url.startsWith("kakaotalk://main")&&newLink)at="chats";return true}
        override suspend fun search(text:String,app:String)=false
        override suspend fun shortcut(id:String,app:String)=false
        override suspend fun tap(node:UiNode,long:Boolean):Boolean {
            if(at=="chats"&&node.id.endsWith("id/name")){room=opened(node.label);at="room"}
            else if(node.label=="Start a Chat")at="start" else if(node.label=="Regular Chat")at="pick"
            else if(at=="pick"&&node.id.endsWith("id/name"))picked=node.label else if(at=="pick"&&node.label=="OK"&&picked.isNotEmpty()){room=picked;at="room"}
            else if(node.id.endsWith("send_button_layout")){sent.add("$room:$text");text=""}
            return true
        }
        override suspend fun type(node:UiNode,text:String):Boolean{if(at=="pick")find=text else this.text=text;return true}
        override suspend fun enter()=true
        override suspend fun share(text:String,part:String,app:String):Boolean{shared.add(text);return true}
        override suspend fun scroll(node:UiNode?,direction:String)=false
        override suspend fun back(){}
        override suspend fun home(){}
        override suspend fun confirm(question:String):Boolean{asked.add(question);return agree}
        override fun blocked()=""
        override fun progress(text:String,replay:Boolean){}
        override suspend fun pause(ms:Long){clock+=ms}
        override fun now()=clock
    }
    private val silent=Brain{_,u->fail("no AI expected:\n$u");""}
    private val send=PhoneAsk("카카오톡","보내기","엄마에게 지금 출발한다고 보내기",mapOf("who" to "엄마","text" to "지금 출발해, 기다려!"))
    /** What a model answers when it copies the table's commands. */
    private fun copied(ask:PhoneAsk,no:Int)=com.google.gson.Gson().toJson(mapOf("plan" to listOf(mapOf("skill" to no,"do" to manual.skill(no)!!.moves(ask.values).map{it.line(ask.values)}))))
    private fun plan(ask:PhoneAsk,no:Int)=ManualPlan.read(copied(ask,no),manual,ask).also{assertEquals("",it.error)}
    private fun job(a:PhoneAsk)=a.job(K)

    @Test fun everySkillCanBeWrittenAndCompared() {
        assertTrue(manual.skills.size>=60);assertEquals(manual.skills.size,manual.skills.map{it.no}.distinct().size)
        manual.skills.forEach{s->
            assertTrue(s.name,s.kind in manual.kinds&&s.steps.isNotEmpty()&&s.needs.all{it in PhoneTool.fields})
            val ask=PhoneAsk("카카오톡",s.kind,s.name,PhoneTool.fields.keys.associateWith{"값$it"})
            val p=ManualPlan.read(copied(ask,s.no),manual,ask)
            assertEquals(s.name,"",p.error);assertEquals(s.name,s.moves(ask.values).size,p.steps.size)
            assertTrue(s.name,p.steps.all{it.kind in setOf("link","open","tap","hold","type","enter","check","see","read","share","hand")})
            // Every value that a skill uses is one it asks for, or may be left out.
            s.moves(ask.values.filterKeys{it in s.needs}).forEach{m->(listOf(m.text)+m.labels.orEmpty()).flatMap{AppTalk.slots(it)}.forEach{assertTrue(s.name+" "+it,it in s.needs)}}
        }
        assertTrue(manual.kinds.keys.all{k->manual.skills.any{it.kind==k}})
    }
    @Test fun theChatAiNeverSeesButtonsOrAddresses() {
        val told=PhoneTool.intro("Fold4",listOf(manual))+com.google.gson.Gson().toJson(PhoneTool.definition(listOf(manual)))
        assertTrue(told.contains("대화읽기찾기"));assertFalse(told.contains("kakaotalk://")||told.contains("message_edit_text")||told.contains("toolbar"))
    }
    @Test fun severalRequestsAreReadFromOneCall() {
        val all=PhoneTool.read("""{"requests":[{"app":"카카오톡","kind":"대화읽기찾기","want":"약속 찾기","who":"김부장","find":"만나"},{"app":"카카오톡","kind":"채팅목록","want":"안 읽은 대화 보기"}]}""")!!
        assertEquals(2,all.size);assertEquals(mapOf("who" to "김부장","find" to "만나"),all[0].values)
        assertNull(PhoneTool.read("{}"));assertNull(PhoneTool.read("no"))
        val back=com.google.gson.JsonParser.parseString(PhoneTool.output(listOf(PhoneAnswer("카카오톡","약속 찾기","됨","29일 3시")))).asJsonObject.getAsJsonArray("results")[0].asJsonObject
        assertEquals("29일 3시",back.get("result").asString)
    }
    @Test fun aMessageIsSentToTheRightRoomAfterAsking()=runBlocking{
        val phone=Talk(listOf("아빠","엄마","엄마친구"));val r=AppRunner(phone,silent).follow(job(send),plan(send,15))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("엄마:지금 출발해, 기다려!"),phone.sent)
        assertEquals(1,phone.asked.size);assertTrue(phone.asked[0].contains("엄마")&&phone.asked[0].contains("지금 출발해"))
    }
    @Test fun theOldWayIsTakenWhenTheLinkOpensAnotherScreen()=runBlocking{
        val phone=Talk(listOf("엄마")).apply{newLink=false};val r=AppRunner(phone,silent).follow(job(send),plan(send,15))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(1,phone.sent.size)
    }
    @Test fun aFriendWithoutAChatIsFoundInTheFriendList()=runBlocking{
        val phone=Talk(listOf("아빠"),listOf("엄마","엄마친구"));val r=AppRunner(phone,silent).follow(job(send),plan(send,15))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("엄마:지금 출발해, 기다려!"),phone.sent)
    }
    @Test fun theChatListIsReadOut()=runBlocking{
        val a=PhoneAsk("카카오톡","채팅목록","대화 목록 보기",emptyMap());val r=AppRunner(Talk(listOf("아빠","엄마")),silent).follow(job(a),plan(a,1))
        assertEquals("아빠\n엄마",r.text)
    }
    @Test fun nothingIsSentToSomeoneElse()=runBlocking{
        val p=plan(send,15);val j=job(send)
        val twins=Talk(listOf("엄마","엄마"));assertNotEquals(JobStatus.DONE,AppRunner(twins,silent).follow(j,p).status);assertTrue(twins.sent.isEmpty())
        val none=Talk(listOf("아빠"));assertEquals(JobStatus.FAILED,AppRunner(none,silent).follow(j,p).status);assertTrue(none.sent.isEmpty())
        val other=Talk(listOf("엄마")){"가족방"};assertEquals(JobStatus.STOPPED,AppRunner(other,silent).follow(j,p).status);assertTrue(other.sent.isEmpty())
        val no=Talk(listOf("엄마")).apply{agree=false};assertEquals(JobStatus.STOPPED,AppRunner(no,silent).follow(j,p).status);assertTrue(no.sent.isEmpty())
    }
    @Test fun aNoteToMyselfIsAskedForFirst()=runBlocking{
        val a=PhoneAsk("카카오톡","보내기","나에게 메모",mapOf("text" to "우유 사기"))
        val yes=Talk(emptyList());assertEquals(JobStatus.DONE,AppRunner(yes,silent).follow(job(a),plan(a,17)).status);assertEquals(listOf("우유 사기"),yes.shared);assertEquals(1,yes.asked.size)
        val no=Talk(emptyList()).apply{agree=false};assertEquals(JobStatus.STOPPED,AppRunner(no,silent).follow(job(a),plan(a,17)).status);assertTrue(no.shared.isEmpty())
    }
    @Test fun wrongCommandsAreSentBackWithAReason() {
        fun error(s:String,a:PhoneAsk=send)=ManualPlan.read(s,manual,a).error
        assertTrue(error("모르겠어요").isNotEmpty())
        assertTrue(error("""{"plan":[{"skill":999,"do":[]}]}""").contains("999"))
        // A skill of another kind, a step that is missing, another name.
        assertTrue(error(copied(send,3)).contains("없습니다"))
        assertTrue(error("""{"plan":[{"skill":15,"do":["열기 kakaotalk://main?tab=chats"]}]}""").contains("개"))
        assertTrue(error(copied(send,15).replace("name 엄마","name 아빠")).contains("엄마"))
        assertTrue(error(copied(send,15),send.copy(values=mapOf("who" to "엄마"))).isNotEmpty())
        assertTrue(ManualPlan.read("""{"no":true}""",manual,send).no)
    }
    @Test fun whatIsMissingIsNamed() {
        assertEquals(emptyList<String>(),ManualPlan.missing(manual,send))
        assertEquals(1,ManualPlan.missing(manual,PhoneAsk("카카오톡","오픈채팅만들기","방 만들기",emptyMap())).size)
    }
    @Test fun aRequestThatWorkedNeedsNoModelTheNextTime() {
        val again=send.copy(want="아빠에게 지금 출발한다고 보내기",values=mapOf("who" to "아빠","text" to "가요"))
        assertEquals(ManualPlan.shape(manual,send),ManualPlan.shape(manual,again))
        val p=ManualPlan.known(manual,again,listOf(15))!!;assertEquals("아빠",p.values["who"]);assertEquals(plan(send,15).steps,p.steps)
        assertNull(ManualPlan.known(manual,again.copy(values=emptyMap()),listOf(15)))
    }
    @Test fun theSkillTableFitsTheModelOnThePhone() {
        // Gemma 4 on the phone takes 8192 tokens; a request may hold two and a quarter bytes for each.
        val full=PhoneTool.fields.keys.associateWith{"열 글자쯤 되는 값"}
        manual.kinds.keys.forEach{k->
            val size=(ManualPlan.rules+ManualPlan.question(manual,PhoneAsk("카카오톡",k,"무엇을 찾아 주세요",full))).toByteArray().size
            assertTrue("$k $size",size<13000)
        }
    }
    @Test fun openAiIsToldOnlyWhatIsNew() {
        val first=listOf(Turn("user","안녕"));val m=PhoneProtocol.Memory("resp_1",1,PhoneProtocol.mark(first),7,setOf("반가워요"))
        val next=first+Turn("assistant","반가워요")+Turn("assistant","전화 결과: 됩니다")+Turn("user","엄마 카톡 봐 줘")
        assertEquals(listOf("전화 결과: 됩니다","엄마 카톡 봐 줘"),PhoneProtocol.fresh(m,next,7)!!.map{it.text})
        assertNull(PhoneProtocol.fresh(m,next,8));assertNull(PhoneProtocol.fresh(null,next,7));assertNull(PhoneProtocol.fresh(m,listOf(Turn("user","다름"),Turn("user","응")),7))
        val o=com.google.gson.JsonParser.parseString(PhoneProtocol.payload("gpt-6-luna",listOf(PhoneProtocol.turn(next.last())),"resp_1",listOf(PhoneTool.definition(listOf(manual))),"low")).asJsonObject
        assertEquals("resp_1",o.get("previous_response_id").asString);assertEquals(1,o.getAsJsonArray("input").size());assertEquals("phone_apps",o.getAsJsonArray("tools")[0].asJsonObject.get("name").asString)
    }
    @Test fun functionCallsAreReadFromTheStream() {
        assertNull(PhoneProtocol.event("event: response.created"))
        assertEquals("확인",PhoneProtocol.event("""data: {"type":"response.output_text.delta","delta":"확인"}""")!!.delta)
        val e=PhoneProtocol.event("""data: {"type":"response.completed","response":{"id":"resp_2","output":[{"type":"reasoning"},{"type":"function_call","call_id":"c1","name":"phone_apps","arguments":"{}"}]}}""")!!
        assertTrue(e.done);assertEquals("resp_2",e.response);assertEquals(PhoneProtocol.Call("c1","phone_apps","{}"),e.calls.single())
        assertThrows(java.io.IOException::class.java){PhoneProtocol.event("""data: {"type":"error","message":"private"}""")}
    }
}
