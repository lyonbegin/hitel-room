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
        var at="other";var room="";var text="";var find="";var picked="";val sent=mutableListOf<String>();val asked=mutableListOf<String>();var agree=true;var clock=0L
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
        override suspend fun link(url:String,app:String):Boolean{if(url=="kakaotalk://chats")at="chats";return true}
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
    private val job=AppJob(app="카카오톡",pkg="com.kakao.talk",goal="엄마에게 메시지 보내기")
    private val answer="""{"steps":[{"go":"대화방","values":{"받는 사람":"엄마"}},{"input":"메시지","text":"지금 출발해"},{"do":"전송"}],"done":"엄마에게 보냈어요."}"""

    @Test fun everyScreenOfTheManualCanBePlanned() {
        assertEquals(K,manual.pkg);assertTrue(manual.screens.size>=10)
        manual.screens.forEach{(name,s)->
            assertTrue(name,s.about.isNotBlank()&&s.go.isNotEmpty())
            val values=com.google.gson.Gson().toJson(s.needs.associateWith{"값"})
            val more=s.inputs.keys.joinToString(""){""",{"input":"$it","text":"글"}"""}+s.actions.keys.joinToString(""){(if(s.inputs.isEmpty())"" else s.inputs.keys.first().let{i->""",{"input":"$i","text":"글"}"""})+""",{"do":"$it"}"""}+s.reads.keys.joinToString(""){""",{"read":"$it"}"""}
            val p=ManualPlan.read("""{"steps":[{"go":"$name","values":$values}$more]}""",manual)
            assertEquals(name,"",p.error);assertTrue(name,p.steps.isNotEmpty())
        }
        // The AI never sees addresses or ids, so it cannot make any up.
        assertFalse(manual.outline().contains("kakaotalk://")||manual.outline().contains("message_edit_text"))
    }
    @Test fun aPlanSendsAMessageWithoutAnotherQuestionToAnAi()=runBlocking{
        val p=ManualPlan.read("```json\n$answer\n```",manual);assertEquals("",p.error)
        val phone=Talk(listOf("아빠","엄마","엄마친구"))
        val r=AppRunner(phone,silent).follow(job,p)
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals("엄마에게 보냈어요.",r.text);assertEquals(listOf("엄마:지금 출발해"),phone.sent)
        assertEquals(1,phone.asked.size);assertTrue(phone.asked[0].contains("엄마")&&phone.asked[0].contains("지금 출발해"))
    }
    @Test fun aFriendWithoutAChatIsFoundInTheFriendList()=runBlocking{
        val phone=Talk(listOf("아빠"),listOf("엄마","엄마친구"))
        val r=AppRunner(phone,silent).follow(job,ManualPlan.read(answer,manual))
        assertEquals(r.text,JobStatus.DONE,r.status);assertEquals(listOf("엄마:지금 출발해"),phone.sent)
    }
    @Test fun theChatListIsReadOut()=runBlocking{
        val r=AppRunner(Talk(listOf("아빠","엄마")),silent).follow(job,ManualPlan.read("""{"steps":[{"go":"채팅목록"},{"read":"대화목록"}]}""",manual))
        assertEquals("아빠\n엄마",r.text)
    }
    @Test fun nothingIsSentToSomeoneElse()=runBlocking{
        val p=ManualPlan.read(answer,manual)
        val twins=Talk(listOf("엄마","엄마"));assertEquals(JobStatus.FAILED,AppRunner(twins,silent).follow(job,p).status);assertTrue(twins.sent.isEmpty())
        val none=Talk(listOf("아빠"));assertEquals(JobStatus.FAILED,AppRunner(none,silent).follow(job,p).status);assertTrue(none.sent.isEmpty())
        val other=Talk(listOf("엄마")){"가족방"};assertEquals(JobStatus.STOPPED,AppRunner(other,silent).follow(job,p).status);assertTrue(other.sent.isEmpty())
        val no=Talk(listOf("엄마")).apply{agree=false};assertEquals(JobStatus.STOPPED,AppRunner(no,silent).follow(job,p).status);assertTrue(no.sent.isEmpty())
    }
    @Test fun wrongPlansAreSentBackWithAReason() {
        fun error(s:String)=ManualPlan.read(s,manual).error
        assertTrue(error("모르겠어요").isNotEmpty())
        assertTrue(error("""{"steps":[{"go":"없는 화면"}]}""").contains("없는 화면"))
        assertTrue(error("""{"steps":[{"go":"대화방"}]}""").contains("받는 사람"))
        assertTrue(error("""{"steps":[{"go":"대화방","values":{"받는 사람":"엄마"}},{"do":"전송"}]}""").isNotEmpty())
        assertTrue(error("""{"steps":[{"input":"메시지","text":"안녕"}]}""").isNotEmpty())
        assertEquals("누구에게 보낼까요?",ManualPlan.read("""{"ask":"누구에게 보낼까요?"}""",manual).ask)
        assertTrue(ManualPlan.read("""{"no":true}""",manual).no)
    }
    @Test fun twoMessagesKeepTheirOwnWords() {
        val p=ManualPlan.read("""{"steps":[{"go":"대화방","values":{"받는 사람":"엄마"}},{"input":"메시지","text":"하나"},{"do":"전송"},{"input":"메시지","text":"둘"},{"do":"전송"}]}""",manual)
        assertEquals(listOf("하나","둘"),p.steps.filter{it.kind=="type"}.map{AppTalk.fill(it.text,p.values)})
    }
}
