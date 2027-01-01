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
        override suspend fun move(m:SkillMove,pkg:String):Boolean{next();return true}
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
                if(s.go!="done")assertTrue(t.app+s.name,s.say.length in 8..140&&s.en.isNotEmpty())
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
        val yes=Fake(listOf(terms,home));StartGuide(yes,t).run();assertEquals(listOf("(필수) 이용약관"),yes.tapped)
    }
    private fun table(app:String)=tables.first{it.app==app}
    /** The whole way through Toss, for somebody who has never used it. */
    @Test fun `toss from the phone permission to home`()=runBlocking {
        val p="viva.republica.toss";val v="w:verify_impl_sms_impl_";val l="w:verify_impl_login_impl_"
        fun box(title:String,hint:String,full:String="")=screen(p,n(title),n(full.ifEmpty{hint},edit=true,filled=full.isNotEmpty(),hint=hint),n("다음",tap=true))
        val f=Fake(listOf(
            screen(p,n(l+"phone_state_permission_request_title"),n(l+"app_phone_state_permission_agree_permission",tap=true)),
            box(v+"user_info_name_title","이름"),box(v+"user_info_name_title","이름","김토스"),
            box(v+"user_info_phone_number_title","휴대폰 번호"),
            screen(p,n(v+"select_mobile_carrier"),n("SKT",tap=true)),
            box(v+"_neo_sms_verify_title","인증번호"),
            screen(p,n("w:password_impl_password_title_sign_up")),screen(p,n("w:password_impl_password_title_sign_up_recheck")),
            screen(p,n("홈",tap=true),n("전체",tap=true))))
        val r=StartGuide(f,table("토스")).run()
        assertEquals("됨",r.status);assertTrue(f.tapped.isEmpty());assertTrue(f.asked.isEmpty())
        val names=r.trail
        assertEquals(listOf("전화 허락","이름","단추 다음","전화번호","통신사","문자 번호","비밀번호 정하기","비밀번호 한 번 더"),names)
        assertFalse(f.told.any{"김토스" in it})
    }
    @Test fun `albamon with kakao`()=runBlocking {
        val p="com.albamon.app"
        fun terms(on:Boolean)=screen(p,n("모두 동의합니다.",checked=on,tap=true),n("(필수) 만 15세 이상입니다.",checked=on,tap=true),n("알바몬 시작하기",tap=true))
        val f=Fake(listOf(screen(p,n("카카오로 계속하기",tap=true),n("네이버로 계속하기",tap=true)),
            screen(p,n("이름을 입력해 주세요"),n("이력서에 표시될 이름이에요. 실명을 적어 주세요."),n("이름",edit=true,hint="이름"),n("다음",tap=true)),
            terms(false),terms(true),screen(p,n("홈",tap=true),n("마이페이지",tap=true)),screen(p,n("로그아웃",tap=true))))
        val r=StartGuide(f,table("알바몬")).run()
        assertEquals("됨",r.status);assertEquals(listOf("카카오로 계속하기","(필수) 만 15세 이상입니다."),f.tapped);assertEquals(2,f.asked.size)
        assertTrue(f.told.any{"알바몬 시작하기" in it})
    }
    @Test fun `the code is asked for before it is typed`()=runBlocking {
        val p="com.towneers.www"
        val f=Fake(listOf(screen(p,n("01012345678",edit=true,filled=true,hint="휴대폰 번호"),n("인증번호 받기",tap=true),n("",edit=true,hint="인증번호")),
            screen(p,n("01012345678",edit=true,filled=true,hint="휴대폰 번호"),n("인증번호 다시 받기",tap=true),n("",edit=true,hint="인증번호")),
            screen(p,n("w:main_tab_home",tap=true),n("w:main_tab_more",tap=true))))
        StartGuide(f,table("당근")).run()
        assertEquals(listOf("‘인증번호 받기’를 누르면 문자로 숫자가 와요.",StartTalk.Field.CODE.ko),f.told);assertTrue(f.tapped.isEmpty())
    }
    @Test fun `gov24 sends a newcomer to sign up and a member to simple authentication`()=runBlocking {
        val p="kr.go.minwon.m"
        fun s()=listOf(screen(p,n("로그인 방식을 선택해 주세요."),n("간편인증\n네이버, 카카오, 금융기관 등의 전자서명으로 로그인",tap=true),n("회원가입",tap=true)))
        assertEquals("회원가입",StartTalk.find(s()[0],table("정부24").scenes[0].key!!,p)!!.label)
        assertTrue(StartTalk.find(s()[0],table("정부24").scenes[0].old!!,p)!!.label.startsWith("간편인증"))
    }
    @Test fun `an advertisement is closed and a window that cannot be read is mentioned`()=runBlocking {
        val p="com.kakao.taxi";val home=arrayOf(n("w:home_tab_usage_notification",tap=true),n("w:home_tab_myinfo",tap=true))
        val f=Fake(listOf(screen("com.hitel.ssai"),screen(p,n("다시 보지 않기",tap=true),n("닫기",tap=true)),screen(p,*home)))
        assertEquals("됨",StartGuide(f,kakao).run().status);assertEquals(listOf("닫기"),f.tapped);assertTrue(f.told.first().startsWith("휴대폰이 허락을"))
    }
    @Test fun `an advertisement over a home screen with a search box is closed`() {
        val p="x";val back=(0..20).map{n("맛집 $it",tap=true)}.toTypedArray()
        assertEquals("닫기",StartTalk.advert(screen(p,n("검색",edit=true),*back,n("다시 보지 않기",tap=true),n("닫기",tap=true)))!!.label)
        assertNull(StartTalk.advert(screen(p,n("다시 보지 않기",tap=true),*back,n("닫기",tap=true))))
    }
    @Test fun `the way in is pressed again when nothing changed`()=runBlocking {
        val t=table("캐치테이블");val home=screen(t.pkg,n("홈",tap=true),n("저장",tap=true),n("MY",tap=true));var moves=0
        val f=object:StartStage by Fake(listOf(home)){override suspend fun move(m:SkillMove,pkg:String):Boolean{moves++;return true}}
        assertEquals("확인 안 됨",StartGuide(f,t).run().status);assertEquals(3,moves)
    }
    @Test fun `a box that only says agree is known by the words beside it`() {
        val s=screen("x",n("이용약관에 모두 동의합니다.",checked=false,tap=true),n("[필수] 만 15세 이상입니다.",id="chk0",checked=false,tap=true),n("동의",id="chk1",checked=false,tap=true),n("[필수] 서비스 이용약관 동의",tap=true),
            n("동의",id="chk3",checked=false,tap=true),n("[선택] 개인정보 수집 및 이용 동의",tap=true),n("이름",edit=true,hint="이름"))
        assertEquals(listOf("chk0","chk1"),StartTalk.required(s).map{it.id})
        assertEquals("약관",StartTalk.guess(s,true,false)!!.name);assertTrue(StartTalk.guess(s,true,true)!!.name.startsWith("칸 NAME"))
    }
    @Test fun `coming back to this app is not taken for a permission window`()=runBlocking {
        val home=screen("com.kakao.taxi",n("w:home_tab_usage_notification",tap=true),n("w:home_tab_myinfo",tap=true))
val f=Fake(listOf(home));var reads=0;var back=0
        val g=object:StartStage by f{
            override suspend fun screen()=if(reads++<1)screen("com.kakao.taxi",n("불러오는 중")) else if(back==0)screen(StartTalk.OWN) else home
            override suspend fun away(words:String,back_:String){back++}
        }
        assertEquals("됨",StartGuide(g,kakao).run().status);assertEquals(1,back);assertTrue(f.told.none{it.startsWith("휴대폰이 허락을")})
    }
    @Test fun `a click that does nothing is followed by a touch`()=runBlocking {
        var on=false;var clicks=0;var touches=0;var clock=0L
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen()=if(clock>90_000)screen("x",n("내 홈")) else screen("x",n("모두 동의합니다.",id="x:id/all",checked=false,tap=true),n("[필수] 이용약관",id="x:id/a",checked=on,tap=true),n("다음",tap=true))
            override suspend fun tap(node:UiNode):Boolean{clicks++;return true}
            override suspend fun touch(node:UiNode):Boolean{touches++;on=true;return true}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=true
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun scroll()=false
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=""
        }
        assertEquals("됨",StartGuide(f,StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))).run().status)
        assertEquals(1 to 1,clicks to touches)
    }
    @Test fun `web boxes that hide their state are pressed once`()=runBlocking {
        fun b(l:String,id:String)=UiNode(++no,l,id,cls=".CheckBox",tap=true)
        var clock=0L;val touched=mutableListOf<String>()
        val page={screen("x",b("이용약관에 모두 동의합니다.","allAgree"),b("[필수] 만 15세 이상입니다.","chk0"),b("동의","chk1"),n("[필수] 서비스 이용약관 동의"+(if(touched.size>1)" 펼침" else ""),tap=true),b("동의","chk3"),n("[선택] 광고성 정보 수신 동의",tap=true),n("이름",edit=true,hint="이름"))}
        var asked=0
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen()=if(clock>90_000)screen("x",n("내 홈")) else page()
            override suspend fun touch(node:UiNode):Boolean{touched+=node.id;return true}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?{asked++;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun scroll()=false
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=""
        }
        StartGuide(f,StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))).run()
        assertEquals(listOf("chk0","chk1"),touched);assertEquals(1,asked)
    }
    @Test fun `with KakaoTalk on the phone it is used without asking`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done"),
            StartScene("카카오로 시작",listOf(StartKey(labels=listOf("카카오로 시작하기"))),"ask",say="카카오로 시작할까요?",key=StartKey(labels=listOf("카카오로 시작하기")))))
        val pages=listOf(screen("x",n("카카오로 시작하기",tap=true),n("다른 방법",tap=true)),screen("x",n("내 홈")))
        val f=Fake(pages);val with=object:StartStage by f{override fun installed(pkg:String)=pkg=="com.kakao.talk"}
        assertEquals("됨",StartGuide(with,t).run().status);assertEquals(listOf("카카오로 시작하기"),f.tapped);assertTrue(f.asked.isEmpty())
        val g=Fake(pages);StartGuide(g,t).run();assertEquals(1,g.asked.size)
    }
    @Test fun `a box to tick is not the button to go on, and an address in use is told`() {
        val s=screen("x",UiNode(++no,"동의","chk5",cls=".CheckBox",tap=true),n("[선택] 광고성 정보 수신 동의",tap=true),n("a@b.c",edit=true,filled=true,hint="이메일"),n("이미 사용중인 이메일입니다."),n("가입하기",tap=true))
        assertEquals("가입하기",StartTalk.guess(s,true,true)!!.at!!.label);assertEquals("이미 사용중인 이메일입니다.",StartTalk.taken(s))
        assertNotNull(StartTalk.taken(screen("x",n("이미 카카오계정에 사용 중인 이메일입니다."))))
        assertNull(StartTalk.taken(screen("x",n("이미 가입하셨나요? 로그인",tap=true))))
    }
    @Test fun `an app that did not come up is opened again`()=runBlocking {
        var opened=0;val home=screen("x",n("내 홈"))
        val f=object:StartStage by Fake(listOf(home)){
            override suspend fun screen()=if(opened<2)screen(StartTalk.OWN) else home
            override suspend fun move(m:SkillMove,pkg:String):Boolean{if(m.go=="app")opened++;return true}
        }
        assertEquals("됨",StartGuide(f,StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))).run().status);assertEquals(2,opened)
    }
    @Test fun `what can wait is skipped and the code is asked for`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        val me=MyInfo("홍길동","900101","1","KT","01012345678",confirmed=true)
        val pages=listOf(screen("x",n("010-1234-5678",edit=true,filled=true,hint="휴대폰 번호"),n("인증번호 받기",id="x:id/send",tap=true)),screen("x",n("카드를 등록하세요"),n("카드 등록",tap=true),n("다음에 하기",id="x:id/later",tap=true)),screen("x",n("내 홈")))
        val f=Fake(pages);assertEquals("됨",StartGuide(f,t,me=me).run().status);assertEquals(listOf("인증번호 받기","다음에 하기"),f.tapped)
    }
    @Test fun `a nickname is replaced and the event window is closed`()=runBlocking {
        val t=table("알바몬");val me=MyInfo("홍길동","900101","1","KT","01012345678",confirmed=true);var name="카카";var ad=true;var clock=0L;val tapped=mutableListOf<String>();var next=false
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen():Screen {
                if(next)return screen(t.pkg,n("홈",tap=true),n("MY",tap=true),n("로그아웃",tap=true))
                val page=listOf(n("닫기",id="x:id/leave"),n("이름을 입력해 주세요"),n("이력서에 표시될 이름이에요. 실명을 적어 주세요."),n(name,id="x:id/name",edit=true,filled=true),n("다음",id="x:id/next",tap=true))
                return Screen(t.pkg,page+if(ad)listOf(n("",id="x:id/com_braze_inappmessage_html",tap=true),n("닫기",id="in",tap=true)) else emptyList())
            }
            override suspend fun tap(node:UiNode):Boolean{tapped+=node.id;if(node.id=="in")ad=false;if(node.id=="x:id/next")next=true;return true}
            override suspend fun touch(node:UiNode)=tap(node)
            override suspend fun fill(node:UiNode,text:String):Boolean{name=text;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=""
        }
        StartGuide(f,t,me=me).run();assertEquals("홍길동",name);assertEquals(listOf("in","x:id/next"),tapped)
    }
    private val sure=MyInfo("홍길동","900101","1","KT","01012345678",confirmed=true)
    @Test fun `on a page for logging in the way to sign up is taken`()=runBlocking {
        val c="com.android.chrome";val t=table("쿠팡")
        val login=arrayOf(n("이메일 로그인",tap=true),n("휴대폰번호 로그인",tap=true),n("쿠팡 계정에 등록된 휴대폰번호를 입력해주세요."),n("휴대폰번호",edit=true),n("간편 로그인 등록",checked=true,tap=true),n("인증번호 발송",tap=true),n("회원가입",tap=true),n("쿠팡비즈 간편가입",tap=true))
        assertEquals("회원가입",StartTalk.join(screen(c,*login))?.label)
        val f=Fake(listOf(screen(c,*login),screen(t.pkg,n("w:gnb_item_home",tap=true),n("w:gnb_item_mycoupang",tap=true),n("주문목록",tap=true))))
        StartGuide(f,t,me=sure).run();assertEquals("회원가입",f.tapped.first())
        // A form to sign up, with the way back to logging in under it.
        assertNull(StartTalk.join(screen(c,n("이메일",edit=true),n("회원가입",tap=true),n("로그인",tap=true))))
        assertNull(StartTalk.join(screen(c,n("로그인",tap=true),n("이름",edit=true,hint="이름"),n("회원가입",tap=true))))
        assertNull(StartTalk.join(screen(c,n("이메일",edit=true),n("로그인",tap=true),n("카카오로 시작하기",tap=true),n("회원가입",tap=true))))
    }
    @Test fun `an app that does not get through is given up with its own words`()=runBlocking {
        val t=table("정부24");val f=object:StartStage by Fake(emptyList()){
            var clock=0L
            override suspend fun screen()=screen(t.pkg,n("정부24"),n("정부24 서버와 통신 연결이 원활하지 않습니다. 확인 후 재시도해 주십시오."),n("확인",id="x:id/ok",tap=true))
            override suspend fun tap(node:UiNode)=true
            override suspend fun touch(node:UiNode)=true
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=""
        }
        val r=StartGuide(f,t,me=sure).run();assertEquals("멈춤",r.status);assertEquals("연결 안 됨",r.at);assertTrue("원활하지" in r.text);assertTrue(f.clock<60_000)
    }
    @Test fun `a permission that is not needed is passed by and others are left to the owner`()=runBlocking {
        for(name in listOf("네이버","토스")){
            val t=table(name);var moved=0;var clock=0L;var asked=name=="토스"
            val f=object:StartStage by Fake(emptyList()){
                // The phone does not let its permission window be read, not even whose it is.
                override suspend fun screen()=if(asked)Screen("com.hitel.ssai",emptyList()) else screen(t.pkg,n("날씨도 혜택도 필요한 순간에"),n("동의하기",id=t.pkg+":id/locationStartBtn",tap=true))
                override suspend fun tap(node:UiNode):Boolean{asked=true;return true}
                override suspend fun touch(node:UiNode)=tap(node)
                override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
                override suspend fun move(m:SkillMove,pkg:String):Boolean{if(m.go=="back")moved++;return true}
                override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=if(clock>40_000)"끝" else ""
            }
            StartGuide(f,t,me=sure).run();assertEquals(name,if(name=="네이버")3 else 0,moved)
        }
    }
    @Test fun `terms marked required only to the eye are ticked and advertising is not`()=runBlocking {
        val t=table("쿠팡");fun box(a:String)=n(a,tap=true).copy(cls=".CheckBox")
        val page=screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),box("모두 동의"),n("*선택 정보 포함"),box("만 14세 이상입니다"),box("쿠팡 이용약관 동의"),n("약관 대화상자 열기",tap=true),box("전자금융거래 이용약관 동의"),box("개인정보 제3자 제공 동의"),
            box("쿠팡페이 개인(신용)정보 제3자 제공 동의"),box("마케팅 목적의 개인정보 수집 및 이용 동의"),box("광고성 정보 수신 동의"),box("이메일"),box("SMS, SNS (카카오톡)"),box("앱 푸시"),n("다음",tap=true))
        val tapped=mutableListOf<String>();var clock=0L
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen()=if("다음" in tapped)screen(t.pkg,n("주문목록",tap=true),n("w:gnb_item_home",tap=true),n("w:gnb_item_mycoupang",tap=true)) else page
            override suspend fun tap(node:UiNode):Boolean{tapped+=node.label;return true}
            override suspend fun touch(node:UiNode)=tap(node)
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=if(clock>200_000)"끝" else ""
        }
        StartGuide(f,t,me=sure).run()
        assertEquals(t.must!!+"다음",tapped)
    }
    @Test fun `naver is entered by its menu and the way to sign up is opened`()=runBlocking {
        val t=table("네이버");val home=arrayOf(n("홈",tap=true),n("클립",tap=true));val login=arrayOf(n("접힘, 찾기가입\n찾기・가입",tap=true),n("",edit=true),n("아이디 또는 전화번호"),n("",edit=true,secret=true),n("비밀번호"),n("로그인",tap=true))
        val f=Fake(listOf(screen(t.pkg,*home),screen(t.pkg,*home,n("로그인하세요")),screen(t.pkg,*login),screen(t.pkg,*login,n("아이디 찾기",tap=true),n("비밀번호 찾기",tap=true),n("회원가입",tap=true)),screen(t.pkg,*home)))
        assertEquals(listOf("slideMenuView","profileLayout"),t.enter.map{it.id})
        StartGuide(f,t,me=sure).run();assertEquals(listOf("접힘, 찾기가입\n찾기・가입","회원가입"),f.tapped)
    }
    @Test fun `a button behind the keyboard is brought out and pressed`()=runBlocking {
        val t=table("쿠팡");val c="com.android.chrome";var board=true;var next=false;var enters=0;var clock=0L
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen()=if(next)screen(t.pkg,n("주문목록",tap=true)) else Screen(c,listOf(n("이름을 입력해주세요"),n("홍길동",edit=true,filled=true,hint="이름"))+if(board)emptyList() else listOf(n("다음",tap=true)))
            override suspend fun tap(node:UiNode):Boolean{if(node.label=="다음")next=true;return true}
            override suspend fun touch(node:UiNode)=tap(node)
            override suspend fun unboard():Boolean{val was=board;board=false;return was}
            override suspend fun enter():Boolean{enters++;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=if(clock>60_000)"끝" else ""
        }
        StartGuide(f,t,me=sure).run();assertTrue(next);assertEquals(0,enters)
    }
    @Test fun `a button the web page does not tell of is pressed in its place`()=runBlocking {
        val t=table("쿠팡");var board=true;var next=false;var clock=0L;var below=0
        val f=object:StartStage by Fake(emptyList()){
            override suspend fun screen()=if(next)screen(t.pkg,n("주문목록",tap=true)) else screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),n("이름을 입력해주세요"),n("홍길동",edit=true,filled=true,hint="이름"))
            override suspend fun tap(node:UiNode)=true
            override suspend fun touch(node:UiNode)=true
            override suspend fun unboard():Boolean{val was=board;board=false;return was}
            override suspend fun bottom():Boolean{assertFalse(board);below++;next=true;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=if(clock>60_000)"끝" else ""
        }
        StartGuide(f,t,me=sure).run();assertEquals(1,below)
    }
    /** A phone whose page depends on what was done, not on time. */
    private open inner class Pages(val page:(Pages)->Screen):StartStage by Fake(emptyList()){
        var clock=0L;val tapped=mutableListOf<String>();val typed=mutableListOf<String>();val kept=mutableListOf<String>();val told=mutableListOf<String>();var still=Long.MAX_VALUE
        override suspend fun screen()=page(this)
        override suspend fun tap(node:UiNode):Boolean{tapped+=node.label;return true}
        override suspend fun touch(node:UiNode)=tap(node)
        override suspend fun fill(node:UiNode,text:String):Boolean{typed+=text;return true}
        override suspend fun tell(words:String,at:UiNode?,loud:Boolean){told+=words}
        var looks=0;var moves=0;val again=mutableListOf<String>();var drawn=emptyList<String>();var short=""
        override suspend fun retype(node:UiNode,text:String):Boolean{again+=text;return true}
        override suspend fun sight():List<Pair<String,UiNode?>> = drawn.map{it to null}
        override fun notice(since:Long)=short
        override suspend fun move(m:SkillMove,pkg:String):Boolean{moves++;if(m.id=="slideMenuView")looks++;return true}
        override fun keepId(pkg:String,name:String,id:String){kept+=id}
        val passes=mutableListOf<String>();var safe=true
        override fun keepPass(pkg:String,name:String,id:String,pass:String):Boolean{if(safe)passes+=pass;return safe}
        override fun quiet()=still
        override suspend fun settle(least:Long,quiet:Long,most:Long)=pause(most)
        override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock;override fun blocked()=if(clock>90_000)"끝" else ""
    }
    @Test fun `a number hidden in kakaotalk is read from the chat`()=runBlocking {
        assertTrue(CodeTalk.sealed("알바천국","메시지가 도착했습니다.","알바천국"));assertFalse(CodeTalk.sealed("친구","메시지가 도착했습니다.","알바천국"))
        assertEquals("482913",CodeTalk.latest(listOf("[알바천국] 인증번호 [111222] 입니다.","오후 5:01","[알바천국] 인증번호 [482913] 입니다.","고객센터 1661-2544","오후 5:12")))
        assertEquals("482913",CodeTalk.latest(listOf("인증번호 안내","아래 숫자를 넣어 주세요","482913")))
        assertEquals("",CodeTalk.latest(listOf("결제 인증번호 482913")))
        val p="x.alba";var got:Pair<String,String>?=null;var peeks=0;var waiting=true
        fun form(filled:Boolean)=screen(p,n("휴대폰 번호"),n("01012345678",edit=true,filled=true),n("인증번호"),n(if(filled)"482913" else "",edit=true,filled=filled,hint="인증번호"))
        val f=object:Pages({form(it.typed.isNotEmpty())}){
            override fun code()=got
            override fun codeUsed(){got=null}
            override fun sealed(app:String)=waiting
            override suspend fun peek(back:String):Boolean{peeks++;waiting=false;got="482913" to "카카오톡으로";return true}
        }
        StartGuide(f,table("알바천국").copy(pkg=p),me=sure).run()
        assertEquals(1,peeks);assertEquals(listOf("482913"),f.typed)
    }
    @Test fun `the small questions of a form and the button beside the code`(){
        val own="010-1234-5678"
        assertEquals("취소",StartTalk.answer(screen("x",n("회원가입을 다음에 진행하시겠습니까?"),n("취소",tap=true),n("확인",tap=true)),own)!!.label)
        val send=screen("x",n("010-1234-5678로 인증하시겠습니까?"),n("취소",tap=true),n("확인",tap=true))
        assertEquals("확인",StartTalk.answer(send,own)!!.label);assertNull(StartTalk.answer(send,"010-9999-0000"))
        assertNull(StartTalk.answer(screen("x",n("결제하시겠습니까?"),n("취소",tap=true),n("확인",tap=true)),own))
        val form=screen("x",n("482913",edit=true,filled=true,hint="인증번호"),n("확인",tap=true),n("가입하기",tap=true))
        assertEquals("확인",StartTalk.codeDone(form,"482913")!!.label)
        assertNull(StartTalk.codeDone(screen("x",n("482913",edit=true,filled=true),n("가입하기",tap=true)),"482913"))
    }
    @Test fun `the button beside the code is pressed after a window over it is gone`()=runBlocking {
        val p="x.alba";var got:Pair<String,String>?="482913" to "카카오톡으로"
        fun form(filled:Boolean)=screen(p,n("01012345678",edit=true,filled=true,hint="휴대폰 번호"),n(if(filled)"482913" else "",edit=true,filled=filled,hint="인증번호"),n("인증번호"),n("확인",tap=true))
        val window=screen(p,n("개인정보 수집 및 이용에 동의하시겠습니까?"),n("취소",tap=true),n("동의",tap=true))
        val f=object:Pages({when{it.typed.isEmpty()->form(false);"동의" !in it.tapped->window;else->form(true)}}){
            override fun code()=got
            override fun codeUsed(){got=null}
            override suspend fun tap(node:UiNode):Boolean{tapped+=node.label;return true}
            var windows=0
            override suspend fun screen():Screen{val s=page(this);if(s===window&&++windows>3)tapped+="동의";return s}
        }
        StartGuide(f,table("알바천국").copy(pkg=p),me=sure).run()
        assertEquals(listOf("482913"),f.typed);assertTrue("확인" in f.tapped)
    }
    @Test fun `a welcome window over a resume form ends the sign up`(){
        val s=screen("x",n("",edit=true,hint="나를 표현할 한마디"),n("회원가입을 환영합니다!"),n("지금 이력서를 등록하면 바로 지원할 수 있어요."),n("나중에",tap=true),n("이력서 등록하기",tap=true))
        assertEquals("나중에",StartTalk.thanked(s)!!.label)
        assertNull(StartTalk.thanked(screen("x",n("알림을 켜시겠어요?"),n("나중에",tap=true))))
    }
    private val naver="com.nhn.android.search"
    private fun idPage(id:String,vararg more:UiNode)=screen(naver,n("네이버 : 회원가입").copy(cls=".WebView"),n("아이디를 입력해 주세요"),n("아이디(추천)"),n(id,edit=true,filled=id.isNotEmpty()),n("5~20자의 영문 소문자, 숫자와 특수기호(_),(-)만 사용 가능합니다."),*more,n("다음",tap=true))
    private fun login(filled:Boolean)=screen(naver,n("비밀번호"),n("",edit=true,secret=true,filled=filled),n("로그인",tap=true),n("다음",tap=true))
    private fun rules(filled:Boolean)=screen(naver,n("네이버 : 회원가입").copy(cls=".WebView"),n("비밀번호를 입력해 주세요"),n("비밀번호"),n("",edit=true,secret=true,filled=filled),n("영문 대/소문자, 숫자, 특수문자를 사용하여 8~16자로 설정해 주세요. 쉬운 비밀번호는 사용하지 않도록 주의해 주세요."),n("확인",tap=true))
    private fun pass(filled:Boolean)=screen(naver,n("네이버 : 회원가입").copy(cls=".WebView"),n("비밀번호를 입력해 주세요"),n("비밀번호"),n("",edit=true,secret=true,filled=filled),n("다음",tap=true))
    @Test fun `the proposed id is taken remembered and gone on with`()=runBlocking {
        val f=Pages{if("다음" in it.tapped)pass(false) else idPage("khn97111")}
        val r=StartGuide(f,table("네이버"),me=sure).run()
        assertEquals(listOf("khn97111"),f.kept);assertEquals(listOf("다음"),f.tapped);assertTrue(f.typed.isEmpty())
        // The password is the owner's, and what the ID is does not leave the phone.
        assertTrue(f.told.any{"비밀번호" in it});assertFalse(r.trail.any{"khn97111" in it});assertFalse("khn97111" in r.text)
    }
    @Test fun `an empty box gets an id and another one when it is taken`()=runBlocking {
        val f=Pages{when{"다음" in it.tapped->pass(false);it.typed.isEmpty()->idPage("");it.typed.size==1->idPage(it.typed[0],n("이미 사용 중인 아이디입니다."));else->idPage(it.typed.last())}}
        StartGuide(f,table("네이버"),me=sure).run()
        assertEquals(2,f.typed.size);assertEquals(f.typed,f.kept);assertEquals(listOf("다음"),f.tapped)
        assertTrue(f.typed.all{Regex("[a-z]{6}[0-9]{4}").matches(it)});assertNotEquals(f.typed[0],f.typed[1])
    }
    @Test fun `no id is made up for logging in`(){
        assertNull(StartTalk.newIdBox(screen(naver,n("아이디"),n("",edit=true),n("비밀번호"),n("",edit=true,secret=true),n("로그인",tap=true),n("추천 콘텐츠"))))
        assertNotNull(StartTalk.newIdBox(idPage("")))
    }
    @Test fun `after the owner has typed the password the button is pressed once the typing stops`()=runBlocking {
        val busy=Pages{pass(true)};busy.still=500;StartGuide(busy,table("네이버"),me=sure).run();assertTrue(busy.tapped.isEmpty())
        val f=Pages{if("다음" in it.tapped)screen(naver,n("홈",tap=true),n("클립",tap=true)) else pass(true)}
        StartGuide(f,table("네이버"),me=sure).run();assertEquals("다음",f.tapped.first());assertTrue(f.typed.isEmpty())
    }
    @Test fun `a password is made to the rules kept first and never told`()=runBlocking {
        val f=Pages{if("확인" in it.tapped)screen(naver,n("홈",tap=true),n("클립",tap=true)) else rules(it.typed.isNotEmpty())}
        val r=StartGuide(f,table("네이버"),me=sure).run();val p=f.passes.single()
        assertEquals(listOf(p),f.typed);assertEquals("확인",f.tapped.first())
        assertTrue(p.length==10&&p.any{it.isUpperCase()}&&p.any{it.isLowerCase()}&&p.any{it.isDigit()}&&p.any{it in PassMaker.marks})
        assertTrue(f.told.none{p in it});assertTrue(r.trail.none{p in it});assertFalse(p in r.text)
        // It could not be kept: then it is not used.
        val g=Pages{rules(false)};g.safe=false;StartGuide(g,table("네이버"),me=sure).run();assertTrue(g.typed.isEmpty())
        // Logging in, and numbers that guard money, stay with the owner.
        assertTrue(StartTalk.newPass(login(false)).isEmpty())
        assertTrue(StartTalk.newPass(screen("viva.republica.toss",n("송금할 때 쓸 비밀번호 숫자 6자리"),n("",edit=true,secret=true),n("비밀번호 확인"),n("",edit=true,secret=true))).isEmpty())
    }
    @Test fun `what a page asks of a password is understood`(){
        assertEquals(8 to 16,PassMaker.rule("영문 대/소문자, 숫자, 특수문자를 사용하여 8~16자로 설정").let{it.min to it.max})
        assertEquals(12,PassMaker.rule("12자 이상 입력").min);assertEquals("",PassMaker.rule("특수문자는 사용할 수 없습니다. 6~8자").marks)
        assertEquals("!@",PassMaker.rule("특수문자(!@&)를 포함해 10자 이상").marks)
        for(rule in listOf(PassMaker.Rule(),PassMaker.Rule(6,8,""),PassMaker.Rule(12,20)))repeat(300){val p=PassMaker.make(rule);assertTrue(p,PassMaker.fits(p,rule));assertFalse(p,Regex("(.)\\1\\1").containsMatchIn(p))}
    }
    @Test fun `the password is changed in the app and only its word counts`()=runBlocking {
        fun form(k:Int)=screen(naver,n("비밀번호 변경"),n("",edit=true,secret=true,filled=k>0,hint="현재 비밀번호"),n("",edit=true,secret=true,filled=k>1,hint="새 비밀번호"),n("",edit=true,secret=true,filled=k>2,hint="새 비밀번호 확인"),n("확인",tap=true))
        val f=Pages{if("확인" in it.tapped)screen(naver,n("비밀번호가 변경되었습니다.")) else form(it.typed.size)}
        assertEquals("됨",PassGuide(f,table("네이버"),"old1","new2").run().status);assertEquals(listOf("old1","new2","new2"),f.typed);assertTrue(f.told.none{"new2" in it||"old1" in it})
        val g=Pages{if("확인" in it.tapped)screen(naver,n("현재 비밀번호가 일치하지 않습니다."),n("",edit=true,secret=true,hint="현재 비밀번호")) else form(it.typed.size)}
        assertEquals("못 함",PassGuide(g,table("네이버"),"old1","new2").run().status)
        val h=Pages{if("확인" in it.tapped)screen(naver,n("네이버ID")) else form(it.typed.size)}
        assertEquals("확인 필요",PassGuide(h,table("네이버"),"old1","new2").run().status)
    }
    @Test fun `whether the owner is in is read from the app`()=runBlocking {
        fun run(words:String)=Pages{when{"다음" in it.tapped->if(it.looks>0)screen(naver,n(words),n("홈",tap=true),n("클립",tap=true)) else screen(naver,n("홈",tap=true),n("클립",tap=true));else->idPage("khn97111")}}
        val a=run("khn97111");assertEquals("됨",StartGuide(a,table("네이버"),me=sure).run().status)
        val b=run("로그인하세요");assertEquals("확인 안 됨",StartGuide(b,table("네이버"),me=sure).run().status)
    }
    @Test fun `the welcome page is finished and the name in the app is the proof`()=runBlocking {
        val sure=sure.copy(email="hong@example.com")
        val t=table("쿠팡");val p=t.pkg
        val form=screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),n("이메일",edit=true,hint="이메일"),n("다음",tap=true))
        val full=screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),n(sure.email,edit=true,filled=true,hint="이메일"),n("다음",tap=true))
        val hello=screen(p,n("회원가입 완료"),n("쿠팡 회원이 되신 것을 환영합니다!"),n("‘마이쿠팡 > 내정보관리’에서 비밀번호를 설정할 수 있습니다."),n("회원가입 완료",tap=true))
        val offer=screen(p,n("7일간 보지 않기",tap=true),n("고객님의 와우 가입 혜택"),n("1개월 무료"),n("7,890원"),n("멤버십 이용권"),n("가입 다음 달부터 적용 가능"),n("혜택만 받아도 이득"),n("혜택받고 시작 및 결제하기",tap=true),n("안 받고 나가기",tap=true),n("월 7,890원 결제에 동의합니다."))
        val my=screen(p,n("홍*동"),n("쿠페이 머니"),n("0원"))
        val f=Pages{when{"안 받고 나가기" in it.tapped->my;"회원가입 완료" in it.tapped->offer;"다음" in it.tapped->hello;it.typed.isEmpty()->form;else->full}}
        val r=StartGuide(f,t,me=sure).run()
        assertEquals("됨",r.status);assertEquals("로그인됨",r.at);assertEquals(listOf("다음","회원가입 완료","안 받고 나가기"),f.tapped);assertEquals(listOf(sure.email),f.kept)
        assertFalse(f.tapped.any{"결제" in it})
        // A greeting before anything was typed is no proof of an account.
        assertNull(StartTalk.welcome(screen(p,n("쿠팡에 오신 것을 환영합니다"),n("시작하기",tap=true))))
        assertFalse(StartTalk.mine(screen(p,n("홍길동",edit=true,filled=true)),sure,""))
    }
    private fun join(birth:String,phone:String,vararg more:String)=screen("kr.co.alba.webappalba.m",n("개인회원가입").copy(cls=".WebView"),n("생년월일"),n(birth,edit=true,filled=birth.isNotEmpty()),*more.map{n(it)}.toTypedArray(),n("휴대폰 ('-' 없이 입력하세요.)"),n(phone,edit=true,filled=phone.isNotEmpty()),n("인증번호전송",tap=true),n("가입하기",tap=true))
    @Test fun `a warning about what was typed is read and it is typed again`()=runBlocking {
        val t=table("알바천국");val birth=sure.birth8
        // The page did not notice what was put in: the same again, key by key, and only then the button.
        val f=Pages{when{it.typed.isEmpty()->join("","");it.again.isEmpty()->join(birth,sure.phone,"생년월일은 8자리 입니다.");else->join(birth,sure.phone)}}
        val r=StartGuide(f,t,me=sure).run()
        assertEquals(listOf(birth),f.again);assertEquals("인증번호전송",f.tapped.first());assertTrue("경고 읽고 다시 넣음" in r.trail)
        // It wants another length.
        val g=Pages{when{it.typed.isEmpty()->join("","");it.again.isEmpty()->join(birth,sure.phone,"생년월일은 6자리로 입력해 주세요.");else->join(it.again.last(),sure.phone)}}
        StartGuide(g,t,me=sure).run();assertEquals(listOf(sure.birth),g.again)
        // Only drawn: found in the picture after the button did nothing.
        val h=Pages{if(it.typed.isEmpty())join("","") else join(birth,sure.phone)};h.drawn=listOf("휴대폰번호를 입력하세요.")
        StartGuide(h,t,me=sure).run();assertTrue(h.again.isNotEmpty()&&h.again.all{it==sure.phone}&&h.again.size<=3)
        // What stood there before is a hint and no warning.
        val i=Pages{if(it.typed.isEmpty())join("","","생년월일 8자리를 입력해 주세요") else join(birth,sure.phone,"생년월일 8자리를 입력해 주세요")}
        StartGuide(i,t,me=sure).run();assertTrue(i.again.isEmpty())
    }
    @Test fun `a short message about the network ends it with its reason`()=runBlocking {
        val f=Pages{if(it.typed.isEmpty())join("","") else join(sure.birth8,sure.phone)};f.short="네트워크 설정을 확인해 주세요"
        val r=StartGuide(f,table("알바천국"),me=sure).run();assertEquals("연결 안 됨",r.at);assertTrue("네트워크" in r.text)
    }
    @Test fun `the word of the ai is not enough`()=runBlocking {
        val sure=sure.copy(email="hong@example.com")
        val t=table("쿠팡");val p=t.pkg;var went=false
        val f=Pages{when{it.typed.isEmpty()->screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),n("이메일",edit=true,hint="이메일"),n("다음",tap=true))
            "다음" !in it.tapped->screen("com.android.chrome",n("회원가입").copy(cls=".WebView"),n(sure.email,edit=true,filled=true,hint="이메일"),n("다음",tap=true))
            it.moves>0->screen(p,n("주문목록",tap=true),n("쿠페이"));else->screen(p,n("반가워요"),n("이제 쇼핑해 보세요"),n("둘러보기",tap=true))}}
        val r=StartGuide(f,t,helper={_,_->went=true;StartHint("다 됐어요.",done=true)},me=sure).run()
        assertTrue(went);assertEquals("됨",r.status);assertEquals("로그인됨",r.at);assertTrue("로그인 확인하러" in r.trail)
    }
    @Test fun `the sex is chosen on a sheet of its own`(){
        val s=screen(naver,n("성별을 선택해 주세요"),n("남성",tap=true),n("여성",tap=true),n("선택안함",tap=true))
        assertEquals("남성",StartTalk.sex(s,sure)?.first?.label)
    }
    @Test fun `a table in the folder takes the place of the one inside`() {
        val dir=java.nio.file.Files.createTempDirectory("start").toFile();val was=files.map{it.readText()}
        try{
            StartTables.load(was);File(dir,"a.json").writeText("""{"app":"쿠팡","package":"com.coupang.mobile","join":"새 표"}""");File(dir,"b.json").writeText("{")
            StartTables.over(dir);assertEquals("새 표",StartTables.of("쿠팡")!!.join);assertEquals(was.size,StartTables.all.size)
            File(dir,"a.json").delete();StartTables.over(dir);assertNotEquals("새 표",StartTables.of("쿠팡")!!.join)
        }finally{dir.deleteRecursively();StartTables.load(emptyList())}
    }
    @Test fun `only what is required`() {
        val s=screen("x",n("전체 선택하기",tap=true),n("(필수) 카카오 개인정보 제3자 제공 동의",tap=true),n("[필수] 만 14세 이상",checked=false),n("(선택) 광고성 정보 수신",tap=true),n("[필수] 이용약관",checked=true))
        assertEquals(listOf("(필수) 카카오 개인정보 제3자 제공 동의","[필수] 만 14세 이상"),StartTalk.required(s).map{it.label})
    }
    @Test fun `saving a coupang account is never pressed for the owner`() {
        assertTrue(table("쿠팡").scenes.filter{s->s.marks.any{it.id=="confirm_button"}}.all{it.go=="wait"})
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
