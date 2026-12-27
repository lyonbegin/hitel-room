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
        var at="other";var room="";var text="";var find="";var picked="";val links=mutableListOf<String>();var newLink=true;val shared=mutableListOf<String>();val sent=mutableListOf<String>();val asked=mutableListOf<String>();var agree=true;var clock=0L;var deaf=0;var pressed=0;var tab="Unread 2 new messages";var note=""
        override suspend fun screen()=Screen(if(at=="other")"launcher" else K,when(at){
            "start"->listOf(UiNode(1,"Regular Chat","$K:id/find_parent",".Button",tap=true))
            "pick"->listOf(UiNode(1,find.ifEmpty{"Name/Phone No. Search"},"$K:id/edit_text",".EditText",edit=true),UiNode(2,"OK","",".Button",tap=true))+
                friends.filter{find.isNotEmpty()&&find in it}.flatMapIndexed{i,n->listOf(UiNode(10+i*2,"Not selected, $n, Check box","",".RelativeLayout",tap=true),UiNode(11+i*2,n,"$K:id/name",".TextView",depth=1))}
            "chats"->listOf(UiNode(1,"Chats","$K:id/toolbar_main_title_text",".TextView"),UiNode(90,"Start a Chat","",".Button",tap=true),UiNode(91,"All","$K:id/tab_layout",".CheckBox",tap=true),
                UiNode(92,tab,"$K:id/tab_layout",".CheckBox",tap=true),UiNode(93,"Friends tab","",".View",tap=true),UiNode(94,"Chats tab 2 new notification(s)","",".View"))+names.flatMapIndexed{i,n->listOf(
                UiNode(2+i*2,"$n, 어제 고마웠어요, 오후 1:08","",".Button","$K:id/recycler_view",i,tap=true),UiNode(3+i*2,n,"$K:id/name",".TextView","$K:id/layout_title",0,depth=1))}+(if(note.isEmpty())emptyList() else listOf(UiNode(80,note,"$K:id/title",".TextView")))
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
            else if(node.id.endsWith("send_button_layout")){pressed++;if(deaf>0){deaf--;return true};sent.add("$room:$text");text=""}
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
            assertTrue(s.name,p.steps.all{it.kind in setOf("link","open","tap","hold","type","enter","check","see","read","share","hand","stop","has")})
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
    @Test fun aMessageThatWasAskedForIsSentWithoutAskingAgain()=runBlocking{
        val phone=Talk(listOf("아빠","엄마","엄마친구"));val r=AppRunner(phone,silent).follow(job(send),plan(send,15))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("엄마:지금 출발해, 기다려!"),phone.sent)
        assertTrue(phone.asked.isEmpty())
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
        val none=Talk(listOf("아빠"));assertEquals(JobStatus.STOPPED,AppRunner(none,silent).follow(j,p).status);assertTrue(none.sent.isEmpty())
        val other=Talk(listOf("엄마")){"가족방"};assertEquals(JobStatus.STOPPED,AppRunner(other,silent).follow(j,p).status);assertTrue(other.sent.isEmpty())
    }
    @Test fun aNoteToMyselfIsSentAtOnce()=runBlocking{
        val a=PhoneAsk("카카오톡","보내기","나에게 메모",mapOf("text" to "우유 사기"))
        val t=Talk(emptyList());assertEquals(JobStatus.DONE,AppRunner(t,silent).follow(job(a),plan(a,17)).status);assertEquals(listOf("우유 사기"),t.shared);assertTrue(t.asked.isEmpty())
    }
    @Test fun onlyWordsThatWereAskedForGoWithoutAQuestion() {
        assertEquals(setOf(15,17,18,22,23,90,91,92,93),manual.skills.filter{s->s.steps.any{it.ask==false}}.map{it.no}.toSet())
        assertTrue(manual.skill(89)!!.steps.last().ask==true)
    }
    @Test fun wrongCommandsAreSentBackWithAReason() {
        fun error(s:String,a:PhoneAsk=send)=ManualPlan.read(s,manual,a).error
        assertTrue(error("모르겠어요").isNotEmpty())
        assertTrue(error("""{"plan":[{"skill":999,"do":[]}]}""").contains("999"))
        // A skill of another kind.
        assertTrue(error(copied(send,3)).contains("없습니다"))
        assertTrue(error(copied(send,15),send.copy(values=mapOf("who" to "엄마"))).isNotEmpty())
        assertTrue(ManualPlan.read("""{"no":true}""",manual,send).no)
    }
    @Test fun aLineThatWasLeftOutOrMisspeltIsPutRightFromTheTable() {
        val whole=plan(send,15);assertEquals("",whole.fixed)
        val short=ManualPlan.read("""{"plan":[{"skill":15,"do":["열기 kakaotalk://main?tab=chats"]}]}""",manual,send)
        assertEquals("",short.error);assertEquals(whole.steps,short.steps);assertTrue(short.fixed.contains("빠진 줄"))
        val other=ManualPlan.read(copied(send,15).replace("name 엄마","name 아빠"),manual,send)
        assertEquals(whole.steps,other.steps);assertTrue(other.fixed.contains("아빠"));assertEquals("엄마",other.values["who"])
        assertEquals("15번 1줄",whole.steps[0].src)
    }
    private val unread=PhoneAsk("카카오톡","채팅목록","안 읽은 대화 확인",emptyMap())
    @Test fun nothingUnreadIsAnAnswerAndNotAFailure()=runBlocking{
        for(t in listOf(Talk(emptyList()).apply{tab="Unread"},Talk(emptyList()).apply{note="You're all caught up!"})){
            val r=AppRunner(t,silent).follow(job(unread),plan(unread,2));assertEquals(r.text,JobStatus.DONE,r.status);assertEquals("안 읽은 대화가 없습니다.",r.text)
        }
        // The app counts unread messages but no row could be read: that is a fault, not "nothing".
        assertEquals(JobStatus.FAILED,AppRunner(Talk(emptyList()),silent).follow(job(unread),plan(unread,2)).status)
    }
    @Test fun aMessageStillInTheFieldIsSentOnceMoreAndNeverTwice()=runBlocking{
        val slow=Talk(listOf("엄마")).apply{deaf=1};assertEquals(JobStatus.DONE,AppRunner(slow,silent).follow(job(send),plan(send,15)).status)
        assertEquals(1,slow.sent.size);assertEquals(2,slow.pressed)
        val stuck=Talk(listOf("엄마")).apply{deaf=9};assertEquals(JobStatus.HANDOVER,AppRunner(stuck,silent).follow(job(send),plan(send,15)).status)
        assertEquals(0,stuck.sent.size);assertEquals(2,stuck.pressed)
    }
    @Test fun aFailureLeavesAFileThatSaysWhatToRepair()=runBlocking{
        var file="";val log=RunLog("t.json"){file=it};log.put("주인이 한 말","엄마에게 보내 줘")
        val r=AppRunner(Talk(listOf("엄마")){"가족방"},silent,log=log).follow(job(send),plan(send,15));log.end("못 함",r.stage,r.text,r.fix);log.end("됨")
        val o=com.google.gson.JsonParser.parseString(file).asJsonObject
        assertEquals("못 함",o.get("결과").asString);assertEquals("맞는 대화방인지 확인",o.get("어디서").asString)
        assertTrue(file,o.get("왜").asString.contains("엄마")&&o.get("고칠 곳").asString.contains("15번"))
        assertTrue(o.getAsJsonArray("순서").size()>1&&o.getAsJsonArray("멈춘 화면").size()>1)
        assertTrue(r.screen.isNotEmpty()&&RunLog.plain(file).any{it.first=="한 일"})
        println(file)
    }
    @Test fun aButtonThatIsGoneIsNamedWithWhatIsThere() {
        val s=Screen(K,listOf(UiNode(1,"All","$K:id/tab_layout",tap=true),UiNode(2,"Family","$K:id/tab_layout",tap=true)))
        val f=RunLog.fix(plan(unread,2).steps[1],s,emptyMap())
        assertTrue(f,f.contains("2번 2줄")&&f.contains("tab_layout: 화면에 2개")&&f.contains("Family")&&f.contains("안읽음"))
    }
    @Test fun theChatAiHearsWhyItFailed() {
        val o=PhoneTool.output(listOf(PhoneAnswer("카카오톡","찾기","못 함","없음",why="버튼 찾아 누르기",screen="아빠"),PhoneAnswer("카카오톡","찾기","됨","네")))
        assertTrue(o.contains("버튼 찾아 누르기")&&o.contains("아빠"));assertEquals(1,Regex("\"why\"").findAll(o).count())
    }
    /** The screens for adding a friend, as they are in the app's own code. */
    private class Friends(val known:Map<String,String>,val already:Boolean=false,val button:String="Add Friend",val menu:List<String> = emptyList(),
        /** What the buttons say in another language. */
        val say:Map<String,String> = emptyMap()):Hands {
        val K="com.kakao.talk";val F="com.kakao.talk.friend"
        var at="out";var phone="";var name="";var added=mutableListOf<String>();var text="";val sent=mutableListOf<String>();var clock=0L;val pressed=mutableListOf<String>();var friend=already
        override suspend fun screen()=plain().let{s->s.copy(nodes=s.nodes.map{it.copy(label=say[it.label]?:it.label)})}
        private fun plain()=Screen(if(at=="out")"launcher" else K,when(at){
            "chats"->listOf(UiNode(1,"Friends tab","",".View",tap=true),UiNode(2,"Chats tab","",".View"))
            "friends"->listOf(UiNode(1,button,"",".Button",tap=true),UiNode(2,"Search","",".Button",tap=true))+menu.mapIndexed{i,m->UiNode(10+i,m,"",".Button",tap=true)}
            // The window itself closes when it is pressed, and it says the same as the button that opened it.
            "sheet"->listOf(UiNode(1,"Add Friend","$K:id/container",".LinearLayout",tap=true),UiNode(2,"Add Friend","$K:id/title",".TextView",depth=1),UiNode(3,"QR Code","$K:id/find_parent",".Button",tap=true,depth=1))+
                (if(slow>0)emptyList() else listOf(UiNode(4,"Contacts","$K:id/find_parent",".Button",tap=true,depth=1)))+UiNode(5,"KakaTalk ID","$K:id/find_parent",".Button",tap=true,depth=1)
            "form"->listOf(UiNode(1,"","$K:id/phone_number_text_field",depth=0),UiNode(2,phone,"$K:id/edit_text",".EditText",edit=true,depth=1),UiNode(3,"","$K:id/name_text_field",depth=0),UiNode(4,name,"$K:id/edit_text",".EditText",edit=true,depth=1),UiNode(5,"OK","",".Button",tap=true))
            "found"->listOf(UiNode(1,name,"$K:id/nickname"))+(if(friend)listOf(UiNode(2,"1:1 Chat","$K:id/btn_normal_chat",tap=true)) else listOf(UiNode(3,"Add","$K:id/btn_add_friend",tap=true)))
            "none"->listOf(UiNode(1,"No results found.","$K:id/no_result"))
            "room"->listOf(UiNode(1,name,"$K:id/toolbar_default_title_text"),UiNode(2,text,"$K:id/message_edit_text",".EditText",edit=true))+(if(text.isEmpty())emptyList() else listOf(UiNode(3,"","$K:id/send_button_layout",tap=true)))
            "hidden"->listOf(UiNode(1,"Hidden Friends","$K:id/title"),UiNode(2,"박철수","$K:id/name"))
            else->emptyList()})
        override suspend fun open(app:String):String?{at="chats";return K}
        override suspend fun link(url:String,app:String)=false
        override suspend fun search(text:String,app:String)=false
        override suspend fun shortcut(id:String,app:String)=false
        /** How many looks it takes until the button in the window is there. */
        var slow=0
        override suspend fun tap(shown:UiNode,long:Boolean):Boolean {
            val node=shown.copy(label=say.entries.find{it.value==shown.label}?.key?:shown.label)
            pressed.add(node.label.ifEmpty{node.id.substringAfterLast('/')})
            when{
                node.label=="Friends tab"->at="friends";node.label==button&&at=="friends"->at="sheet";node.id.endsWith("id/container")->at="friends";node.label=="Contacts"->at="form"
                node.label=="OK"->at=if(phone in known){"found"}else"none";node.id.endsWith("btn_add_friend")->{added.add(name+phone);friend=true}
                node.id.endsWith("btn_normal_chat")->at="room";node.id.endsWith("send_button_layout")->{sent.add("$name:$text");text=""}
                node.label=="Hidden Friends"->at="hidden"
            }
            return true
        }
        override suspend fun type(node:UiNode,text:String):Boolean{if(at=="room")this.text=text else if(node.n==2)phone=text else name=text;return true}
        override suspend fun enter()=true
        override suspend fun scroll(node:UiNode?,direction:String)=false
        override suspend fun back(){}
        override suspend fun home(){}
        override suspend fun confirm(question:String)=true
        override fun blocked()=""
        override fun progress(text:String,replay:Boolean){}
        override suspend fun pause(ms:Long){clock+=ms;if(at=="sheet"&&slow>0)slow--}
        override fun now()=clock
    }
    private val add=PhoneAsk("카카오톡","친구","김기현 친구 추가하고 안부 보내기",mapOf("who" to "김기현","phone" to "01012345678","text" to "안녕하세요"))
    @Test fun aFriendIsAddedByNumberAndWrittenTo()=runBlocking{
        val f=Friends(mapOf("01012345678" to "김기현"));val r=AppRunner(f,silent).follow(job(add),plan(add,91))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("김기현01012345678"),f.added);assertEquals(listOf("김기현:안녕하세요"),f.sent)
        // Someone who is a friend already is not added again, only written to.
        val old=Friends(mapOf("01012345678" to "김기현"),already=true);assertEquals(JobStatus.DONE,AppRunner(old,silent).follow(job(add),plan(add,91)).status);assertTrue(old.added.isEmpty());assertEquals(1,old.sent.size)
        val none=Friends(emptyMap());val n=AppRunner(none,silent).follow(job(add),plan(add,91),manual,Way{fail("an unknown number is final");Remedy()})
        assertEquals(JobStatus.FAILED,n.status);assertTrue(n.text.contains("전화번호"));assertTrue(none.sent.isEmpty())
    }
    @Test fun buttonsAreFoundInAnyLanguage()=runBlocking{
        val spanish=mapOf("text_for_friends_tab" to "Pestaña de amigos","message_for_add_friend" to "Añadir amigo","label_for_add_by_contact" to "Contactos","OK" to "Aceptar")
        val say=mapOf("Friends tab" to "Pestaña de amigos","Add Friend" to "Añadir amigo","Contacts" to "Contactos","OK" to "Aceptar","QR Code" to "Código QR")
        AppWords.reader={_,n->n.mapNotNull(spanish::get)}
        try{
            val f=Friends(mapOf("01012345678" to "김기현"),button="Add Friend",say=say);val r=AppRunner(f,silent).follow(job(add),plan(add,91))
            assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(1,f.sent.size)
        }finally{AppWords.reader={_,_->emptyList()}}
        // Every button in the table that says something fixed has a name that does not depend on the language.
        fun all(s:List<SkillMove>):List<SkillMove> = s.flatMap{listOf(it)+all(it.other.orEmpty())}
        val bare=manual.skills.flatMap{k->all(k.steps).filter{m->!m.labels.isNullOrEmpty()&&m.labels.all{AppTalk.slots(it).isEmpty()}&&m.words.isNullOrEmpty()}.map{"${k.no} ${it.labels}"}}
        assertEquals(emptyList<String>(),bare)
        AppWords.namer={_,t->if(t=="Contactos")listOf("label_for_add_by_contact") else emptyList()}
        try{assertEquals(listOf("label_for_add_by_contact"),AppWords.named(K,SkillMove("tap",labels=listOf("Contactos"))).words);assertNull(AppWords.named(K,SkillMove("tap",labels=listOf("{who}"))).words)}finally{AppWords.namer={_,_->emptyList()}}
    }
    /** 22:33 on 27 December: the window was open, its button was not found, and pressing "Add Friend" again closed it. */
    @Test fun aWindowThatOpenedIsNotClosedAndNoStepIsLost()=runBlocking{
        val f=Friends(mapOf("01012345678" to "김기현")).apply{slow=90};val r=AppRunner(f,silent).follow(job(add),plan(add,91),manual,Way{remedy("""{"why":"다시 열기","action":"run","replace":true,"steps":[{"go":"tap","labels":["Add Friend"]}]}""")})
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("김기현01012345678"),f.added);assertEquals(1,f.sent.size)
        val late=Friends(mapOf("01012345678" to "김기현")).apply{slow=75};AppRunner(late,silent).follow(job(add),plan(add,91),manual,Way{assertTrue(it.screen.any{s->s.contains("container")});Remedy(steps=listOf(SkillMove("wait")))})
        assertEquals(1,late.pressed.count{it=="Add Friend"});assertEquals(1,late.sent.size)
    }
    @Test fun someoneWhoIsNotAFriendIsReportedAndNotTreatedAsAFault()=runBlocking{
        val never=Way{fail("there is nothing to repair");Remedy()};val a=PhoneAsk("카카오톡","보내기","김기현에게 보내기",mapOf("who" to "김기현","text" to "안녕하세요"))
        val t=Talk(listOf("엄마"),listOf("엄마"));val r=AppRunner(t,silent).follow(job(a),plan(a,15),manual,never)
        assertEquals(r.text,JobStatus.STOPPED,r.status);assertEquals(Remedies.ABSENT,r.stage);assertTrue(r.text.contains("김기현")&&r.text.contains("없어요"));assertTrue(t.sent.isEmpty())
        val like=AppRunner(Talk(emptyList(),listOf("김기현 과장")),silent).follow(job(a),plan(a,15),manual,never);assertEquals(Remedies.ABSENT,like.stage);assertTrue(like.text,like.text.contains("비슷한 이름: 김기현 과장"))
        val two=Talk(emptyList(),listOf("김기현","김기현"));val b=AppRunner(two,silent).follow(job(a),plan(a,15),manual,never);assertEquals(Remedies.ASKED,b.stage);assertTrue(b.text,b.text.contains("2명"));assertTrue(two.sent.isEmpty())
        val ask=PhoneAsk("카카오톡","친구확인","김기현이 친구인지 보기",mapOf("who" to "김기현"))
        assertEquals(Remedies.ABSENT,AppRunner(Talk(emptyList()),silent).follow(job(ask),plan(ask,102),manual,never).stage)
        val yes=AppRunner(Talk(emptyList(),listOf("김기현")),silent).follow(job(ask),plan(ask,102),manual,never);assertEquals(JobStatus.DONE,yes.status);assertTrue(yes.text.contains("이미 친구"))
    }
    @Test fun aFriendCannotBeAddedByNameAlone() {
        val a=add.copy(values=mapOf("who" to "김기현"));val q=ManualPlan.question(manual,a);assertTrue(q,q.contains("90. 전화번호로 친구 추가 (전화번호 필요)"))
        assertTrue(ManualPlan.read("""{"need":90}""",manual,a).ask.contains("전화번호"));assertTrue(ManualPlan.read("""{"need":90}""",manual,add).error.isNotEmpty())
        assertEquals("01012345678",PhoneTool.read("""{"requests":[{"app":"카카오톡","kind":"친구","want":"추가","phone":"+82 10-1234-5678","then":true}]}""")!![0].let{assertTrue(it.then);it.values["phone"]})
        assertTrue(PhoneTool.intro("Fold4",listOf(manual)).contains(Remedies.OTHER))
    }
    private class Way(val say:(Trouble)->Remedy):Solver{val heard=mutableListOf<Trouble>();override suspend fun solve(t:Trouble):Remedy{heard.add(t);return say(t)}}
    private fun remedy(json:String,values:Map<String,String> = emptyMap())=Remedies.read(json,values)!!
    @Test fun aButtonWithANewNameIsFoundAndTheSkillIsPutRight()=runBlocking{
        val f=Friends(mapOf("01012345678" to "김기현"),button="New Friend")
        val w=Way{remedy("""{"why":"이름이 바뀜","action":"run","replace":true,"steps":[{"go":"tap","labels":["New Friend"]}]}""")}
        val r=AppRunner(f,silent).follow(job(add),plan(add,91),manual,w);assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(1,f.sent.size)
        assertEquals(1,w.heard.size);assertTrue(w.heard[0].step.contains("Add Friend")&&w.heard[0].screen.any{it.contains("New Friend")})
        val s=Remedies.skill(91,"고침","친구",r.learned)!!;assertEquals(manual.skill(91)!!.steps.size,s.steps.size);assertTrue(s.steps.any{it.labels==listOf("New Friend")}&&s.steps.none{it.labels.orEmpty().contains("Add Friend")})
        assertEquals(setOf("who","phone","text"),s.needs.toSet());assertEquals(false,s.steps.last().ask)
        // The next time nothing is asked.
        val next=manual.copy(skills=manual.skills.filterNot{it.no==91}+s);val again=Friends(mapOf("01012345678" to "김기현"),button="New Friend")
        assertEquals(JobStatus.DONE,AppRunner(again,silent).follow(job(add),ManualPlan.known(next,add,listOf(91))!!,next,Way{fail("asked again");Remedy()}).status)
    }
    @Test fun somethingWithoutASkillIsWorkedOutAndKept()=runBlocking{
        val a=PhoneAsk("카카오톡",Remedies.OTHER,"숨긴 친구 보기",emptyMap());val f=Friends(emptyMap(),menu=listOf("Hidden Friends"));var n=0
        val w=Way{when(n++){0->remedy("""{"why":"친구 탭부터","action":"run","steps":[{"go":"open"},{"go":"tap","labels":["Friends tab"]}]}""")
            1->remedy("""{"why":"메뉴가 보임","action":"run","steps":[{"go":"tap","labels":["Hidden Friends"]},{"go":"read","id":"com.kakao.talk:id/name","note":"숨긴 친구"}]}""")
            else->remedy("""{"why":"읽음","action":"done","result":"숨긴 친구는 박철수입니다.","name":"숨긴 친구 보기"}""")}}
        val r=AppRunner(f,silent).follow(job(a),ManualPlan(values=a.values),manual,w)
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals("박철수",r.text);assertTrue(w.heard[0].skills.any{it.contains("90.")}&&w.heard[1].skills.isEmpty())
        val s=Remedies.skill(1001,r.name,Remedies.OTHER,r.learned)!!;assertEquals(4,s.steps.size)
        val next=manual.copy(skills=manual.skills+s);val f2=Friends(emptyMap(),menu=listOf("Hidden Friends"))
        assertEquals("박철수",AppRunner(f2,silent).follow(job(a),ManualPlan.known(next,a,listOf(1001))!!,next).text)
    }
    @Test fun aSkillThatIsThereIsUsedAndQuestionsReachTheOwner()=runBlocking{
        val f=Friends(mapOf("01012345678" to "김기현"));val r=AppRunner(f,silent).follow(job(add),ManualPlan(values=add.values),manual,Way{Remedy(use=91)})
        assertEquals(JobStatus.DONE,r.status);assertEquals(listOf(91),r.skills);assertTrue(r.learned.isEmpty());assertEquals(1,f.sent.size)
        val q=AppRunner(Friends(emptyMap(),button="New Friend"),silent).follow(job(add),plan(add,91),manual,Way{Remedy(ask="어느 계정으로 할까요?")})
        assertEquals(JobStatus.STOPPED,q.status);assertEquals(Remedies.ASKED,q.stage);assertEquals("어느 계정으로 할까요?",q.text)
        val heart=Talk(listOf("엄마♥"));val h=AppRunner(heart,silent).follow(job(send),plan(send,15),manual,Way{fail("not a fault");Remedy()})
        assertEquals(Remedies.ABSENT,h.stage);assertTrue(h.text,h.text.contains("비슷한 이름: 엄마♥"));assertTrue(heart.sent.isEmpty())
    }
    @Test fun aWayFoundByTheAiNeverSkipsTheCheckOfWhoItIs()=runBlocking{
        val other=Talk(listOf("엄마")){"가족방"};val r=AppRunner(other,silent).follow(job(send),plan(send,15),manual,Way{if(it.step.contains("check"))Remedy(steps=listOf(SkillMove("wait")),replace=true) else Remedy(done=true)})
        assertNotEquals(JobStatus.DONE,r.status);assertTrue(other.sent.isEmpty())
    }
    @Test fun answersThatCouldPressAnythingAreRefused() {
        val v=mapOf("who" to "김기현")
        assertEquals("{who}",Remedies.read("""{"action":"run","steps":[{"go":"tap","labels":["김기현"]}]}""",v)!!.steps[0].labels!![0])
        listOf("""{"action":"run","steps":[]}""","""{"action":"run","steps":[{"go":"tap"}]}""","""{"action":"run","steps":[{"go":"link","text":"https://x.y"}]}""","""{"action":"run","steps":[{"go":"shell","text":"x"}]}""","""{"action":"use"}""","no").forEach{assertNull(it,Remedies.read(it,v))}
        assertNull(Remedies.skill(1,"x","y",listOf(SkillMove("tap","a"))))
        assertTrue(PhoneProtocol.payload("m",emptyList(),"",listOf(Remedies.definition),"low",Remedies.name).contains("tool_choice"))
        assertTrue(File("src/main/assets/maps/$K.txt").readText().contains("phone_number_text_field"))
    }
    @Test fun whatWasLearnedLiesOverTheTableUntilItFailsTwice() {
        val dir=java.nio.file.Files.createTempDirectory("learned").toFile();Learned.open(dir)
        val s=manual.skill(15)!!.copy(steps=listOf(SkillMove("open")));Learned.keep(manual,s);Learned.open(dir)
        assertEquals(1,Learned.over(manual).skill(15)!!.steps.size);assertEquals(manual.skills.size,Learned.over(manual).skills.size)
        // A newer table with other steps wins.
        assertEquals(2,Learned.over(manual.copy(skills=listOf(manual.skill(15)!!.copy(steps=listOf(SkillMove("open"),SkillMove("back")))))).skill(15)!!.steps.size)
        Learned.failed(K,15);assertEquals(1,Learned.over(manual).skill(15)!!.steps.size);Learned.failed(K,15);assertEquals(manual.skill(15),Learned.over(manual).skill(15))
        assertEquals(1001,Learned.next(K));dir.deleteRecursively()
    }
    @Test fun aChannelMessageIsReadToo()=runBlocking{
        val a=PhoneAsk("카카오톡","대화읽기찾기","카카오 T 읽기",mapOf("who" to "카카오 T"));val step=ManualPlan.known(manual,a,listOf(35))!!.steps.last()
        assertTrue(step.text.contains("$K:id/leverage_item_ti_title")&&step.text.startsWith("$K:id/message,"))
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
