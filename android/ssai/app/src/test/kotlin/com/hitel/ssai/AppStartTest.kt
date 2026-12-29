package com.hitel.ssai

import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AppStartTest {
    private val files=File("src/main/assets/start").listFiles().orEmpty().filter{it.name.endsWith(".json")}
    private val tables=files.map{StartTables.read(it.readText())!!}
    private val kakao=tables.first{it.pkg=="com.kakao.taxi"}
    private val manuals=File("src/main/assets/manuals").listFiles().orEmpty().mapNotNull{AppManuals.read(it.readText())}
    private var keep=AppWords.reader
    @Before fun words(){keep=AppWords.reader;AppWords.reader={_,n->n.map{"w:$it"}}}
    @After fun back(){AppWords.reader=keep}
    private var no=0
    private fun n(label:String="",id:String="",tap:Boolean=false,edit:Boolean=false,checked:Boolean?=null,secret:Boolean=false,filled:Boolean=false,hint:String="",focused:Boolean=false)=
        UiNode(++no,label,id,tap=tap,edit=edit,checked=checked,secret=secret,filled=filled,hint=hint,focused=focused)
    private fun screen(pkg:String,vararg v:UiNode)=Screen(pkg,v.toList())

    /** A phone that shows the next screen when something is pressed, or after the owner has had time. */
    private inner class Fake(val screens:List<Screen>,val say:(String)->Boolean?={true}):StartStage {
        var at=0;var clock=0L;var since=0L;val told=mutableListOf<String>();val tapped=mutableListOf<String>();val asked=mutableListOf<String>();var away=0
        private fun next(){if(at<screens.lastIndex){at++;since=clock}}
        override suspend fun screen():Screen{if(clock-since>12_000)next();return screens[at]}
        override suspend fun tap(node:UiNode):Boolean{tapped+=node.label.ifEmpty{node.id};next();return true}
        override suspend fun tell(words:String,at:UiNode?,loud:Boolean){if(loud)told+=words}
        override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?{asked+=words;return say(words)}
        override suspend fun away(words:String,back:String){away++}
        override suspend fun move(m:SkillMove,pkg:String)=true
        override fun blocked()=""
        override suspend fun pause(ms:Long){clock+=ms}
        override fun now()=clock
    }

    @Test fun `every app with a skill table can also be set up`() {
        assertEquals(manuals.map{it.pkg}.sorted(),tables.map{it.pkg}.sorted())
        for(t in tables){
            assertEquals(manuals.first{it.pkg==t.pkg}.app,t.app)
            assertTrue(t.app,t.account in listOf("need","later","none")&&t.join.length in 20..260)
            assertTrue(t.app,t.scenes.any{it.go=="done"})
            for(s in t.scenes){
                assertTrue(t.app+s.name,s.go in listOf("tap","ask","wait","done")&&s.marks.isNotEmpty()&&s.marks.all{it.id.isNotEmpty()||it.words!=null||it.labels!=null})
                if(s.go!="done")assertTrue(t.app+s.name,s.say.length in 8..120&&s.en.isNotEmpty())
                if(s.go in listOf("tap","ask"))assertNotNull(t.app+s.name,s.key)
                // Agreeing or paying is never done without asking.
                if(s.go=="tap")assertFalse(t.app+s.name,Regex("동의|결제할|구매|가입할게").containsMatchIn(s.say))
            }
            assertEquals(t.app,t.scenes.map{it.name}.distinct().size,t.scenes.size)
        }
    }
    @Test fun `kakao t from the first screen to home`()=runBlocking {
        val id="com.kakao.taxi:id/"
        val f=Fake(listOf(
            screen("com.kakao.taxi",n("확인",id+"proceed",tap=true)),
            screen("com.google.android.permissioncontroller",n("카카오 T에서 이 기기의 위치 정보에 액세스하도록 허용하시겠습니까?"),n("앱 사용 중에만 허용","com.android.permissioncontroller:id/permission_allow_foreground_only_button",tap=true)),
            screen("com.kakao.taxi",n("카카오계정으로 시작하기",id+"kakao",tap=true)),
            screen("com.kakao.taxi",n("카카오톡으로 로그인",id+"talk_button",tap=true),n("카카오계정 직접 입력",id+"account_button",tap=true)),
            screen("com.kakao.taxi",n("w:onboarding_mayby_later",tap=true)),
            screen("com.kakao.taxi",n("w:home_tab_usage_notification",tap=true),n("w:home_tab_myinfo",tap=true))))
        val r=StartGuide(f,kakao).run()
        assertEquals("됨",r.status);assertEquals(listOf("확인","카카오계정으로 시작하기","카카오톡으로 로그인","w:onboarding_mayby_later"),f.tapped)
        assertTrue(f.told.any{"앱 사용 중에만 허용" in it});assertEquals(1,f.asked.size)
    }
    @Test fun `the owner fills in the form and nothing is typed or pressed for them`()=runBlocking {
        val p="com.towneers.www"
        fun form(phone:Boolean,code:Boolean)=screen(p,n("휴대폰 정보를 입력해 주세요"),n(if(phone)"01012345678" else "휴대폰 번호",edit=true,filled=phone,hint="휴대폰 번호"),n(if(code)"123456" else "",edit=true,filled=code,hint="인증번호 6자리"),n("확인",tap=true))
        val f=Fake(listOf(form(false,false),form(true,false),form(true,true),screen(p,n("w:main_tab_home",tap=true),n("w:main_tab_more",tap=true))))
        val r=StartGuide(f,tables.first{it.pkg==p}).run()
        assertEquals("됨",r.status);assertTrue(f.tapped.isEmpty())
        assertEquals(listOf(StartTalk.Field.PHONE.ko,StartTalk.Field.CODE.ko,"다 됐으면 ‘확인’을 누르세요."),f.told)
    }
    @Test fun `terms are agreed to only when the owner says yes`()=runBlocking {
        val terms=screen("com.towneers.www",n("전체 동의",checked=false,tap=true),n("(필수) 이용약관",checked=false,tap=true),n("다음",tap=true))
        val home=screen("com.towneers.www",n("w:main_tab_home",tap=true),n("w:main_tab_more",tap=true));val t=tables.first{it.pkg=="com.towneers.www"}
        val no=Fake(listOf(terms,home)){false};StartGuide(no,t).run();assertTrue(no.tapped.isEmpty());assertEquals(1,no.asked.size)
        val yes=Fake(listOf(terms,home));StartGuide(yes,t).run();assertEquals(listOf("전체 동의"),yes.tapped)
    }
    @Test fun `boxes are told apart`() {
        fun f(vararg v:UiNode)=screen("x",*v).let{s->StartTalk.field(s,s.nodes.last{it.edit})}
        assertEquals(StartTalk.Field.PASSWORD,f(n("",edit=true,secret=true)))
        assertEquals(StartTalk.Field.PASSWORD2,f(n("",edit=true,secret=true,hint="비밀번호 확인")))
        assertEquals(StartTalk.Field.CODE,f(n("인증번호를 입력해 주세요"),n("",edit=true)))
        assertEquals(StartTalk.Field.NAME,f(n("이름",edit=true,hint="이름")))
        assertEquals(StartTalk.Field.EMAIL,f(n("",id="a:id/email_input",edit=true)))
        assertEquals(StartTalk.Field.OTHER,f(n("",edit=true)))
    }
    @Test fun `what the owner typed is not sent`() {
        val s=screen("x",n("홍길동",edit=true,filled=true,hint="이름"),n("",edit=true,secret=true,filled=true),n("010-1234-5678 번호로 문자를 보냈어요"),n("a.b@c.kr"),n("다음",tap=true))
        val t=StartTalk.plain(s)
        for(x in listOf("홍길동","1234","a.b@c"))assertFalse(x,x in t)
        assertTrue("[단추] 다음" in t&&"[비밀번호 칸]" in t)
    }
    @Test fun `an unknown screen is explained once and leaving the app is noticed`()=runBlocking {
        val p="com.towneers.www";var asked=0
        val f=Fake(listOf(screen(p,n("관심사를 골라 주세요"),n("요리",tap=true)),screen("com.samsung.android.messaging",n("문자")),screen(p,n("w:main_tab_home",tap=true),n("w:main_tab_more",tap=true))))
        val r=StartGuide(f,tables.first{it.pkg==p},helper={_,_->asked++;StartHint("하나를 고르세요.","요리")}).run()
        assertEquals("됨",r.status);assertEquals(1,asked);assertEquals(1,f.away);assertTrue("하나를 고르세요." in f.told)
    }
    @Test fun `asks whether there is an account only where it matters`()=runBlocking {
        val p="com.towneers.www";val t=tables.first{it.pkg==p}
        val s=listOf(screen(p,n("w:onboarding_start",tap=true),n("w:onboarding_login",tap=true)),screen(p,n("w:main_tab_home",tap=true),n("w:main_tab_more",tap=true)))
        val a=Fake(s);StartGuide(a,t).run();assertEquals(listOf("w:onboarding_login"),a.tapped)
        val b=Fake(s);StartGuide(b,t,"new").run();assertEquals(listOf("w:onboarding_start"),b.tapped);assertTrue(b.asked.isEmpty())
    }
    @Test fun `the function names every app`() {
        val all=StartTool.intro(tables){it=="com.kakao.talk"}
        assertTrue("- 카카오톡:" in all&&"- 당근 (휴대폰에 없음):" in all)
        assertEquals(StartTool.Ask("당근","new"),StartTool.read("{\"app\":\"당근\",\"account\":\"new\"}"))
        assertNull(StartTool.read("{}"));assertTrue("\"first\":\"카카오톡\"" in StartTool.output("카카오 T",StartResult("멈춤","x","카카오톡")))
    }
}
