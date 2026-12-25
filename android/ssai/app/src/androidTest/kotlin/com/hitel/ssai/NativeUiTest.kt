package com.hitel.ssai
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.content.Context
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
class NativeUiTest {
    @org.junit.After fun isolatePreview(){compose.activity.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).edit().clear().commit();DeviceKey.clear(compose.activity)}
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @get:Rule val failed=object:org.junit.rules.TestWatcher(){override fun failed(e:Throwable,d:org.junit.runner.Description){runCatching{
        val i=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();i.uiAutomation.takeScreenshot()?.let{b->java.io.File(i.targetContext.getExternalFilesDir(null),"failed-"+d.methodName+".png").outputStream().use{o->b.compress(android.graphics.Bitmap.CompressFormat.PNG,90,o)}}
    }}}
    @Test fun openUiAndCrewCatalog(){
        compose.onNodeWithTag("nav-crews").performClick()
        compose.onNodeWithText("채용").performClick()
        compose.onNodeWithText("어떤 문의를 대신 받을까요?").assertExists()
        compose.onNodeWithText("SSAI 추천 크루").assertExists()
        capture("crews-hire")
        compose.onNodeWithTag("crew-template-0-0").performScrollTo().performClick()
        compose.onNodeWithText("고객에게 어떤 이름으로 인사할까요? 가게 이름이나 선생님 이름을 알려 주세요.").assertExists()
    }

    @Test fun automaticLiveChatFromHomeAndComposer(){
        fun replyReceived(prompt:String,expected:String):Boolean {
            val raw=compose.activity.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).getString("state",null)?:return false
            val chats=JsonParser.parseString(raw).asJsonObject.getAsJsonArray("chats")?:return false
            return chats.any{e->
                val c=e.asJsonObject;val turns=c.getAsJsonArray("turns")?:return@any false
                val last=turns.lastOrNull()?.asJsonObject?:return@any false
                last.get("role")?.asString=="assistant"&&last.get("text").asString.contains(expected)&&
                    turns.any{t->t.asJsonObject.get("role").asString=="user"&&t.asJsonObject.get("text").asString==prompt}&&
                    c.get("awaitingReply")?.asBoolean==false
            }
        }
        val first="연결 시험입니다. SSAI-AUTO-OK 라고만 답해 주세요."
        compose.onNodeWithTag("home-input").performTextInput(first)
        compose.onNodeWithContentDescription("액션 보내기").performClick()
        compose.waitUntil(150000){replyReceived(first,"SSAI-AUTO-OK")}
        val second="다음 응답에는 SSAI-NATIVE-OK 라고만 답해 주세요."
        compose.onNodeWithTag("chat-input").performTextInput(second)
        compose.onNodeWithContentDescription("전송").performClick()
        compose.waitUntil(150000){replyReceived(second,"SSAI-NATIVE-OK")}
        compose.onNodeWithText("다시 시도").assertDoesNotExist()
        assertTrue(replyReceived(second,"SSAI-NATIVE-OK"))
    }
    private val store get()=androidx.lifecycle.ViewModelProvider(compose.activity)[SsaiViewModel::class.java].store
    /** The menu button is in the same place on every tab and inner tab, and nowhere below them. */
    @Test fun mainNavigationAndReceivePreview(){
        val menu={compose.onNodeWithContentDescription("메뉴").assertIsDisplayed()}
        menu();capture("home")
        compose.onNodeWithTag("nav-chatList").performClick();menu();capture("action-chat")
        compose.onNodeWithText("부탁").performClick();menu();capture("action-favors")
        compose.onNodeWithText("스킬").performClick();menu();capture("action-skills")
        compose.onNodeWithTag("nav-receive").performClick();menu();compose.onNodeWithText("전화번호로 오면").assertIsDisplayed();compose.onNodeWithText("내 링크로 오면").performScrollTo().assertIsDisplayed();capture("receive-now")
        compose.onNodeWithText("전화 설정").performScrollTo().performClick();tap("첫인사와 자세한 설정");compose.onNodeWithText("다른 응대 세트 보기").performScrollTo().performClick();capture("receive-sets")
        compose.onNodeWithTag("nav-receive").performClick();compose.onNodeWithText("내 링크 만들기").performScrollTo().performClick();capture("link-new")
        compose.onNodeWithTag("nav-crews").performClick();menu();capture("crews-team")
        compose.onNodeWithText("채용").performClick();menu()
        compose.onNodeWithContentDescription("메뉴").performClick()
        compose.onNodeWithText("도움말과 문의").assertExists();compose.onNodeWithTag("nav-home").assertDoesNotExist()
        listOf("마켓","내 보관함","사용량","계정").forEach{compose.onNodeWithText(it).assertDoesNotExist()}
        capture("menu")
        compose.onNodeWithText("설정").performClick();compose.onNodeWithContentDescription("메뉴").assertDoesNotExist();capture("settings")
    }
    /** From nothing to a set that has been tried, the way a new owner goes. */
    @Test fun aShopIsSetUpFromATrade(){
        compose.onNodeWithContentDescription("메뉴").performClick();tap("가게 한 벌로 시작하기")
        capture("start-trade")
        compose.onNodeWithText("미용·뷰티").performScrollTo().performClick()
        compose.onNodeWithTag("가게 이름").performTextInput("하늘미용실")
        capture("start-shop")
        tap("다음");capture("start-work")
        tap("이대로 준비하기");capture("start-permissions")
        org.junit.Assert.assertEquals(1,store.state.lines.size);org.junit.Assert.assertTrue(store.state.crews.single().operational)
        tap("나중에 할게요, 먼저 시험해 보기");tap("시험 전화 하기")
        capture("trial-setup")
        tap("영업 중");tap("전화 걸기")
        compose.onNodeWithText("하늘미용실",substring=true).assertExists()
        compose.onNodeWithTag("손님이 할 말").performScrollTo().performTextInput("내일 오후 3시에 커트 예약하고 싶어요")
        tap("말하기")
        compose.waitUntil(60000){compose.onAllNodesWithText("답하는 중입니다.").fetchSemanticsNodes().isEmpty()}
        compose.onNodeWithText("통화가 끝나면 이런 업무 카드가 생겨요").performScrollTo().assertExists()
        capture("trial-talk")
        tap("잘 받네요, 시험 마치기")
        assertTrue(store.state.line().tested);org.junit.Assert.assertEquals("하늘미용실",store.state.shop.name)
        tap("다음");capture("start-on")
        tap("나중에 켤게요")
        capture("home-ready")
        compose.onNodeWithTag("nav-receive").performClick();capture("receive-ready");tap("전화 설정");capture("flow")
        tap("첫인사와 자세한 설정");capture("set-detail");tap("쉬는 시간");capture("set-rule")
        compose.onNodeWithTag("nav-crews").performClick();tap("시술 예약 크루");capture("crew-detail")
    }
    /** Every way a call can go, chosen on the pictures and then tried on the two phones. */
    @Test fun aCallIsArrangedOnPictures(){
        compose.runOnUiThread{store.update{s->Packs.apply(s.copy(shop=Shop(name="하늘미용실",open="00:00",close="00:00",days=listOf(0,1,2,3,4,5,6),edited=1),start=Start.DONE),Packs.of("식당·카페")!!)}}
        compose.onNodeWithTag("nav-receive").performClick();capture("pic-1-receive")
        tap("전화 설정");tap("영업 중");capture("pic-2-flow")
        fun rule()=store.state.line().rule(Situation.OPEN)
        tap("바로 넘겨요");tap("영상 상담");org.junit.Assert.assertEquals(Way.VIDEO,rule().way);org.junit.Assert.assertFalse(rule().meFirst);capture("pic-3-flow-video")
        tap("내 폰이 먼저 울려요");compose.onNodeWithContentDescription("길게").performScrollTo().performClick();org.junit.Assert.assertEquals(20,rule().seconds)
        tap("링크와 내 모습 정하기");capture("pic-4-video");back()
        tap("번호 안내");tap("번호마다 연결할 곳 정하기")
        compose.onNodeWithTag("key-2").performScrollTo().performClick();tap("영상 상담")
        compose.onNodeWithTag("key-0").performScrollTo().performClick();tap("나에게 연결")
        compose.onNodeWithTag("key-3").performScrollTo().performClick();tap("정한 말 안내")
        compose.onNodeWithTag("읽어 줄 말").performTextInput("구청역 3번 출구에서 5분입니다.");tap("저장")
        compose.waitUntil(5000){store.state.line().assignments.map{it.digit}==listOf(0,1,2,3)}
        compose.onNodeWithTag("key-1").performScrollTo();capture("pic-5-keypad")
        back();compose.onNodeWithText("사람마다 다르게").performScrollTo().performClick();capture("pic-6-people")
        tap("단골");tap("바로 영상 상담");org.junit.Assert.assertEquals(PersonWay.VIDEO,store.state.line().way(Groups.REGULAR));back()
        tap("영업 중");tap("이대로 전화 걸어 보기");capture("pic-7-try-ring")
        tap("안 받기");capture("pic-8-try-menu")
        compose.onNodeWithTag("key-2").performScrollTo().performClick();capture("pic-9-try-link")
        tap("얼굴 보이며 받기");capture("pic-10-try-face")
        tap("통화 끝");tap("이대로 좋아요");compose.waitUntil(5000){store.state.line().tested}
    }
    /** The home as it was ported from the web, from top to bottom, and what its cards lead to. */
    @Test fun theHomeIsTheWebHome(){
        capture("web-home-1")
        val list=compose.onNodeWithTag("home-list")
        listOf("여러 앱을 한 번에","AI 상담사 만나기","사진 한 장으로 물어보세요","나를 대신하는 AI","기기 연결 상태").forEachIndexed{i,t->list.performScrollToNode(hasText(t));capture("web-home-"+(i+2))}
        list.performScrollToNode(hasText("대신 전화"));compose.onAllNodesWithText("배달").onLast().performClick()
        compose.waitUntil(10000){store.state.chats.any{it.task?.key=="meal"}};capture("web-home-meal");compose.onNodeWithTag("nav-home").performClick()
        // A heading can come to rest at the bottom edge; lift it so that the cards under it can be touched.
        fun reveal(heading:String){
            list.performScrollToNode(hasText("대신 전화"));list.performScrollToNode(hasText(heading))
            list.performTouchInput{swipe(Offset(width/2f,height*.75f),Offset(width/2f,height*.4f),1000)};compose.waitForIdle()
        }
        reveal("여러 앱을 한 번에");compose.onNodeWithText("무선 헤드폰 최저가").performClick()
        compose.waitUntil(10000){store.state.chats.any{it.task?.key=="shop"}};capture("web-home-shop")
        compose.onNodeWithText("빠른 순").performScrollTo().performClick();compose.waitUntil(5000){store.state.chats.any{it.task?.key=="shop"&&it.task!!.other}}
        compose.onNodeWithTag("nav-home").performClick()
        reveal("AI 상담사 만나기");compose.onAllNodesWithText("강남점 예약 AI").onFirst().performClick()
        compose.waitUntil(10000){store.state.chats.any{it.task?.key=="ai"}};capture("web-home-advisor");compose.onNodeWithTag("nav-home").performClick()
        list.performScrollToNode(hasText("대신 전화"));list.performScrollToNode(hasText("이어서 대화하기"));compose.onAllNodesWithText("전체 보기").onFirst().performClick()
        compose.onNodeWithText("맡긴 일과 대화").assertExists();capture("web-home-chats")
    }
    /** What a call leaves behind: a card, a question the crew learns from, and the record under it. */
    @Test fun aCallBecomesWork(){
        val turns=listOf(Turn("assistant","안녕하세요. 하늘미용실입니다."),Turn("user","내일 오후 3시에 커트 예약하고 싶은데 강아지 데려가도 되나요?"),Turn("assistant","담당자가 확인하고 연락드리겠습니다."))
        val r=Record(channel=Record.INCOMING,caller="김하늘 · 010-1234-5678",turns=turns,pending=true,summary="내일 오후 3시 커트 예약을 원합니다.",crewName="시술 예약 크루")
        compose.runOnUiThread{store.update{s->Packs.apply(s.copy(shop=Shop(name="하늘미용실",edited=1),start=Start.DONE),Packs.of("미용·뷰티")!!).let{n->
            n.putRecord(r.copy(crewId=n.crews[0].id)).putCard(WorkCard(kind="시술 예약",title="시술 예약 커트 내일 15:00",who="김하늘",number="01012345678",fields=mapOf("시술" to "커트","날짜" to "내일","시각" to "15:00"),questions=listOf("강아지 데려가도 되나요?"),record=r.id,crew=n.crews[0].id,note=r.summary))}}}
        compose.onNodeWithContentDescription("메뉴").performClick();compose.onNodeWithText("확인할 일 1개").assertExists();capture("menu-work");tap("내가 확인할 일")
        tap("시술 예약 커트 내일 15:00");capture("work-card")
        compose.onNodeWithTag("손님에게 할 답").performScrollTo().performTextInput("작은 강아지는 괜찮아요.")
        tap("크루에게 알려 주기")
        compose.waitUntil(5000){store.state.cards.single().questions.isEmpty()}
        assertTrue(store.state.crews.single().live!!.profile.docs.any{d->d.parts.any{"작은 강아지" in it.text}})
        capture("work-card-actions")
        quiet("배웠습니다. 다음 전화부터 이렇게 답합니다.");tap("처리했어요")
        org.junit.Assert.assertEquals(WorkState.DONE,store.state.cards.single().state);org.junit.Assert.assertFalse(store.state.records.single().pending)
        compose.runOnUiThread{requested=Destination("record",r.id)}
        compose.waitUntil(5000){compose.onAllNodesWithText("나눈 말").fetchSemanticsNodes().isNotEmpty()}
        capture("record")
    }
    @Test fun aFavorIsWrittenAndPlanned(){
        compose.onNodeWithTag("nav-chatList").performClick();compose.onNodeWithText("부탁").performClick()
        tap("부탁 만들기")
        compose.onNodeWithTag("이름").performTextInput("길 찾기");compose.onNodeWithTag("시킬 일").performScrollTo().performTextInput("{도착지}까지 가는 길 알려 줘")
        tap("저장")
        compose.waitUntil(5000){store.state.favors.singleOrNull()?.slots==listOf("도착지")}
        capture("favor");quiet("저장했습니다.");tap("계획만 보기")
        compose.onNodeWithTag("도착지").performTextInput("서울역");capture("favor-run")
        compose.onAllNodesWithText("계획만 보기").onLast().performClick()
        compose.waitUntil(10000){store.state.chats.any{it.dry&&it.turns.first().text=="서울역까지 가는 길 알려 줘"}}
        org.junit.Assert.assertEquals(0,store.state.favors.single().runs)
    }

    @Test fun keyTypedOnThePhoneIsStoredEncrypted(){
        val context=compose.activity
        DeviceKey.clear(context)
        val typed="sk-test-"+"0".repeat(24)
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithContentDescription("메뉴").performClick()
        compose.onNodeWithText("설정").performClick()
        compose.onNodeWithText("AI").performScrollTo().performClick()
        compose.onNodeWithText("OpenAI").performScrollTo().performClick()
        compose.onNodeWithTag("OpenAI API 키").performTextInput("  $typed ")
        compose.onNodeWithText("이 휴대폰에 저장").performScrollTo().performClick()
        compose.onNodeWithText("저장된 키 ····0000").assertExists()
        org.junit.Assert.assertEquals(typed,DeviceKey.load(context))
        assertTrue(context.getSharedPreferences("ssai-secret",Context.MODE_PRIVATE).all.values.none{it.toString().contains("sk-test")})
        // A stored key is used only once its AI has been chosen, and then nothing else is.
        assertTrue(AiRoute.of(context,AiUse.CHAT)?.key!=typed)
        Ai.choose(context,AiUse.CHAT,AiRoute.OWN+"openai");org.junit.Assert.assertEquals(typed,AiRoute.of(context,AiUse.CHAT)?.key)
        DeviceKey.clear(context)
        org.junit.Assert.assertNull(AiRoute.of(context,AiUse.CHAT));Ai.choose(context,AiUse.CHAT,"")
        org.junit.Assert.assertEquals("",DeviceKey.load(context))
    }

    private fun capture(name:String){
        compose.waitForIdle()
        Thread.sleep(850)
        val automation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        val shot=automation.takeScreenshot()?:return
        val dir=compose.activity.getExternalFilesDir(null)
        java.io.File(dir,name+".png").outputStream().use{shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
    }
    @Test fun menuScreens(){
        fun open(page:String,shows:String,shot:String){compose.runOnUiThread{requested=Destination(page)};compose.waitUntil(10000){compose.onAllNodesWithText(shows).fetchSemanticsNodes().isNotEmpty()};capture(shot)}
        open("shop","영업시간","menu-shop");open("people","가까운 사람","menu-people");open("notices","지난 알림이 없습니다.","menu-notices");open("help","문제 알리기","menu-help")
        open("models","전체에 쓸 AI","settings-ai");open("appSettings","앱 조작 켜기","settings-apps");open("noticeSettings","모든 전화","settings-notices")
        open("permissions","전화 응대에 꼭 필요","settings-permissions");open("data","파일로 내려받기","settings-data")
    }

    private fun tap(text:String){compose.onAllNodesWithText(text).onFirst().performScrollTo().performClick()}
    /** The message at the bottom would otherwise take a tap meant for the button under it. */
    private fun quiet(text:String)=compose.waitUntil(20000){compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()}
    private fun back(){compose.onNodeWithContentDescription("뒤로").performClick()}
    @Test fun crewAndRecordScreens(){
        val rule=Academy.interpret("금요일 저녁 17시부터 여섯 명 이상이면 꼭 제게 물어보고 예약을 확정해 주세요.")
        val profile=Profile(name="강남점 예약 AI",work="강남점 예약을 받고 단체석은 제 확인을 거쳐 안내해 주세요.",owner="강남점",kind="매장",
            hello="안녕하세요. 무엇을 도와드릴까요?",rules=listOf(rule),
            docs=listOf(Document(title="단체석 운영 기준",parts=listOf(Part("단체석 예약은 하루 전까지 받습니다.",scope=Scope.QUOTE)))))
        val crew=Crew(draft=profile.copy(hello="안녕하세요. 강남점입니다."),live=Version(1,profile),active=true)
        val record=Record(crewId=crew.id,crewName=profile.name,profile=profile,version=1,channel="전용 주소 시험",pending=true,status="확인 필요",lastAction="승인 요청",
            turns=listOf(Turn("assistant",profile.hello),Turn("user","금요일 저녁 여섯 명 예약할게요"),Turn("assistant","담당자 확인 후 안내해 드릴게요.")))
        val unsure=Record(crewId=crew.id,crewName=profile.name,profile=profile,version=1,channel="전용 주소 시험",pending=true,status="확인 필요",lastAction="확인 필요",
            time=record.time-60000,turns=listOf(Turn("user","주차할 수 있나요"),Turn("assistant","담당자 확인이 필요합니다.")))
        compose.runOnUiThread{
            androidx.lifecycle.ViewModelProvider(compose.activity)[SsaiViewModel::class.java].store.update{it.putCrew(crew).putRecord(record).putRecord(unsure).putChat(Chat(title="강남점 예약 문의",turns=listOf(Turn("user","강남점 예약 문의"),Turn("assistant","언제 방문하시나요?"))))}
        }
        compose.onNodeWithTag("nav-crews").performClick()
        capture("crew-list")
        tap(profile.name)
        compose.onNodeWithText("수습 · 접수만",substring=true).assertExists()
        capture("crew-manage")
        tap("가르치기")
        compose.onNodeWithText("배운 내용 검토").assertExists()
        capture("crew-teach")
        tap("금요일 단체석 예시로 시작")
        tap("배운 내용 검토")
        compose.onNodeWithText("AI가 배운 내용").assertExists()
        tap("자료")
        compose.onNodeWithText("교육 자료").assertExists()
        capture("crew-materials")
        tap("시험")
        compose.onNodeWithText("가상 고객의 질문").assertExists()
        tap("전체 시험 실행")
        compose.onNodeWithText("전체 다시 시험").assertExists()
        capture("crew-exam-run")
        // The message at the bottom would otherwise take a tap meant for the button under it.
        compose.waitUntil(20000){compose.onAllNodesWithText("전체 시험 통과").fetchSemanticsNodes().isEmpty()}
        tap("적용")
        compose.onNodeWithText("적용할 변경 사항").assertExists()
        capture("crew-review")
        back()
        tap("소개와 첫인사")
        compose.onNodeWithText("저장하고 가르치기").assertExists()
        capture("crew-edit")
        back()
        tap("통화 기록")
        compose.onNodeWithText("강남점 예약 AI 기록").assertExists()
        tap("시험")
        compose.onNodeWithText("금요일 저녁 여섯 명 예약할게요",substring=true).performScrollTo().performClick()
        compose.onNodeWithText("나눈 말").assertExists()
        capture("crew-record")
        compose.onNodeWithTag("nav-chatList").performClick()
        compose.onNodeWithTag("thread-list").performClick()
        compose.onNodeWithText("강남점 예약 문의").assertExists()
        capture("action-past")
    }
    @Test fun callScreens(){
        val said=listOf(Turn("assistant","안녕하세요. 고객님을 대신해 전화드린 AI 비서입니다. 토요일 저녁 자리가 있나요?"),Turn("user","몇 분이세요?"),Turn("assistant","여섯 명입니다."),Turn("user","네, 일곱 시에 가능합니다."))
        val offer=CallOffer(name="강남식당",number="025551234",goal="토요일 저녁 7시 6명 자리가 있는지",turn=1)
        val asked=Chat(title="강남식당 전화",turns=listOf(Turn("user","강남식당에 전화해서 자리 물어봐 줘"),Turn("assistant","강남식당에 전화해서 토요일 저녁 7시 6명 자리가 있는지 물어볼까요?")),call=offer)
        val done=Chat(title="끝난 전화",turns=asked.turns+Turn("user","응")+Turn("assistant","토요일 저녁 7시에 6명 자리가 있다고 합니다. 예약한다고 다시 걸까요?"),call=offer.copy(status=CallStatus.DONE,lines=said))
        val real=Record(lineId="mobile",caller="010-1234-5678",channel=Record.INCOMING,status="직접 연락 요청",pending=true,summary="배관 공사 일정을 문의했고 오늘 안에 연락을 원합니다.",turns=said)
        val store=androidx.lifecycle.ViewModelProvider(compose.activity)[SsaiViewModel::class.java].store
        compose.runOnUiThread{store.update{it.putChat(asked).putChat(done).putRecord(real)};requested=Destination("chat",asked.id)}
        compose.waitUntil(10000){compose.onAllNodesWithTag("call-card").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("전화해 줘").performScrollTo().assertIsDisplayed()
        capture("call-proposal")
        // The emulator has no Samsung phone: agreeing must explain what is missing and keep the proposal open.
        compose.onNodeWithText("전화해 줘").performClick()
        compose.waitUntil(10000){store.state.chats.first{it.id==asked.id}.turns.last().text.contains("준비가 필요")}
        store.state.chats.first{it.id==asked.id}.let{assertTrue(it.call!!.open(it))}
        compose.runOnUiThread{requested=Destination("chat",done.id)}
        compose.waitUntil(10000){compose.onAllNodesWithText("통화 내용 보기").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("통화 내용 보기").performScrollTo().performClick()
        capture("call-result")
        compose.onNodeWithTag("nav-receive").performClick()
        compose.runOnUiThread{CallCenter.preview(LiveCall(true,"010-1234-5678",CallStatus.TALKING,said))}
        compose.onNodeWithText("내가 이어받기").performScrollTo().assertIsDisplayed()
        capture("call-live")
        compose.runOnUiThread{CallCenter.preview(null)}
        compose.onNodeWithTag("전화 대신 받기").performScrollTo().performClick()
        compose.onNodeWithText("확인").performClick()
        compose.waitUntil(10000){compose.onAllNodesWithText("접근성에서 SSAI 켜기").fetchSemanticsNodes().isNotEmpty()}
        capture("call-setup")
        org.junit.Assert.assertFalse(CallPrefs.live(compose.activity))
        compose.runOnUiThread{requested=Destination("models")}
        compose.waitUntil(10000){compose.onAllNodesWithText("전체에 쓸 AI").fetchSemanticsNodes().isNotEmpty()}
        capture("call-models")
        compose.onNodeWithText("Gemma 4 E2B 받기").performScrollTo().assertIsDisplayed()
        capture("call-models-local")
        org.junit.Assert.assertFalse(CallPrefs.local(compose.activity))
        compose.runOnUiThread{requested=Destination("appSettings")}
        compose.waitUntil(10000){compose.onAllNodesWithText("앱 조작 켜기").fetchSemanticsNodes().isNotEmpty()}
        capture("app-control")
        compose.runOnUiThread{requested=Destination("learn")}
        compose.waitUntil(15000){compose.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty()}
        capture("learn-apps")
        compose.onNodeWithText("Settings").performScrollTo().performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("앱에서 읽은 정보").fetchSemanticsNodes().isNotEmpty()}
        capture("learn-app")
        compose.runOnUiThread{requested=Destination("recording")}
        compose.waitUntil(10000){compose.onAllNodesWithText("음성 인식 모델").fetchSemanticsNodes().isNotEmpty()}
        capture("call-recording")
        compose.onNodeWithText("내 통화 글로 남기기 켜기").assertDoesNotExist()
        compose.runOnUiThread{requested=Destination("receive")}
        compose.runOnUiThread{OwnCalls.preview(OwnCalls.Session("010-1234-5678",0,true,text="네 여보세요\n내일 오후 두 시에 뵙기로 했죠",caption="장소는 지난번이랑",button="녹음 중"))}
        compose.onNodeWithText("장소는 지난번이랑").performScrollTo().assertIsDisplayed()
        capture("call-own-live")
        compose.runOnUiThread{OwnCalls.preview(null)}
        compose.runOnUiThread{requested=Destination("record",real.id)}
        compose.waitUntil(10000){compose.onAllNodesWithText("요약").fetchSemanticsNodes().isNotEmpty()}
        capture("call-record")
    }
    @Test fun actionParity(){
        compose.onNodeWithTag("nav-chatList").performClick()
        compose.onNodeWithText("무엇이든 물어보세요").assertExists()
        compose.onNodeWithTag("buddy-1").assertExists()
        capture("action-welcome")
        compose.onNodeWithContentDescription("사진 첨부").performClick()
        compose.onNodeWithText("사진 앨범").assertExists()
        compose.onNodeWithContentDescription("닫기").performClick()
        compose.onNodeWithTag("effort").performClick()
        compose.onNodeWithText("자세히").performClick()
        compose.onNodeWithText("적용").performClick()
        compose.onNodeWithTag("chat-input").performTextInput("010-1234-5678")
        compose.onNodeWithContentDescription("전송").performClick()
        compose.onNodeWithText("무엇을 물어볼까요?",substring=true).assertExists()
        compose.onNodeWithText("직접 전화하기",substring=true).performScrollTo().assertExists()
        compose.onNodeWithContentDescription("새 대화").performClick()
        compose.onNodeWithTag("thread-list").performClick()
        compose.onNodeWithText("010-1234-5678").performClick()
        compose.onNodeWithText("무엇을 물어볼까요?",substring=true).assertExists()
    }

    /** Looking for work the way the home asks for it: compare, sort, choose, undo, choose again, try the approval. */
    @Test fun jobsAreComparedAndChosen(){
        compose.onNodeWithTag("nav-chatList").performClick()
        compose.onNodeWithTag("chat-input").performTextInput("강서구에서 오전 3시간 일할 곳 찾아줘")
        compose.onNodeWithContentDescription("전송").performClick()
        compose.activity.runOnUiThread {
            val imm=compose.activity.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(compose.activity.window.decorView.windowToken,0)
        }
        capture("action-jobs")
        compose.onNodeWithText("가까운 순").performScrollTo().performClick()
        compose.onNodeWithText("화곡 꽃집").performScrollTo()
        capture("action-work")
        compose.onNodeWithText("화곡 꽃집").performClick()
        compose.onNodeWithText("선택 취소").performScrollTo().performClick()
        compose.onNodeWithText("화곡 꽃집").performScrollTo().performClick()
        compose.onNodeWithText("승인 체험").performScrollTo().performClick()
        compose.onNodeWithText("체험 완료").performScrollTo().assertExists()
        capture("action-approved")
        compose.onNodeWithContentDescription("새 대화").performClick()
        compose.onNodeWithTag("thread-list").performClick()
        compose.onNodeWithText("강서구에서 오전 3시간 일할 곳 찾아줘").performClick()
        compose.onNodeWithText("체험 완료").performScrollTo().assertExists()
    }

    @Test fun createFromReceive(){
        compose.onNodeWithTag("nav-receive").performClick()
        tap("전화 설정");tap("첫인사와 자세한 설정")
        tap("번호 추가")
        compose.onNodeWithText("크루 채용하기").performScrollTo().performClick()
        compose.onNodeWithTag("crew-template-0-0").performScrollTo().performClick()
        compose.onNodeWithTag("chat-input").assertExists()
        compose.onNodeWithText("수학 과외 크루 설정 확인").performScrollTo().performClick()
        compose.onNodeWithText("크루 만들고 용건에 연결").performScrollTo().performClick()
        compose.onNodeWithText("용건 추가").assertExists()
        compose.onAllNodesWithText("수학 과외 크루").onFirst().assertExists()
        capture("crew-assignment")
    }
}
