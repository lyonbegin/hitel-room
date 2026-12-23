package com.hitel.ssai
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
    @Test fun openUiAndCrewCatalog(){
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("기기 연결 상태"))
        compose.onNodeWithText("기기 연결 상태").performClick()
        compose.onNodeWithText("설정 열기").performScrollTo().performClick()
        compose.onNodeWithText("AI 서버 HTTPS SSE 주소").assertDoesNotExist()
        compose.onNodeWithText("서버 연결 설정 저장").assertDoesNotExist()
        compose.onNodeWithText("OpenUI 화면 시험").performScrollTo().performClick()
        compose.waitUntil(10000){compose.onAllNodesWithText("SSAI OpenUI 네이티브 렌더러").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("SSAI OpenUI 네이티브 렌더러").assertExists()
        compose.onNodeWithContentDescription("뒤로").performClick()
        compose.onNodeWithTag("nav-crews").performClick()
        compose.onNodeWithText("어떤 문의를 대신 받을까요?").assertExists()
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
    @Test fun mainNavigationAndReceivePreview(){
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithText("전화 수신 테스트").performScrollTo().performClick()
        compose.onNodeWithText("수신 시험 시작").performScrollTo().performClick()
        compose.onNodeWithText("본인 연결 요청").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithTag("남길 용건").performScrollTo().performTextInput("네이티브 UI 시험")
        compose.onNodeWithText("입력한 내용을 이 기기의 응대 기록에 저장합니다.").performScrollTo().performClick()
        compose.onNodeWithText("연결 요청 남기기").performScrollTo().performClick()
        compose.onNodeWithText("이 기기의 응대 기록에 저장했습니다.").assertExists()
        capture("sub-trial-done")
    }

    @Test fun keyTypedOnThePhoneIsStoredEncrypted(){
        val context=compose.activity
        DeviceKey.clear(context)
        val typed="sk-test-"+"0".repeat(24)
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithContentDescription("설정").performClick()
        compose.onNodeWithText("AI 모델").performScrollTo().performClick()
        compose.onNodeWithText("AI 연결 키").performScrollTo().performClick()
        compose.onNodeWithTag("OpenAI API 키").performTextInput("  $typed ")
        compose.onNodeWithText("이 휴대폰에 저장").performScrollTo().performClick()
        compose.onNodeWithText("저장된 키 ····0000").assertExists()
        org.junit.Assert.assertEquals(typed,DeviceKey.load(context))
        assertTrue(context.getSharedPreferences("ssai-secret",Context.MODE_PRIVATE).all.values.none{it.toString().contains("sk-test")})
        DeviceKey.clear(context)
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
    @Test fun webParityScreens(){
        capture("web-home-top")
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("여러 앱을 한 번에"))
        capture("web-home-daily")
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("AI 상담사 만나기"))
        capture("web-home-call")
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("사진 한 장으로 물어보세요"))
        capture("web-home-near")
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("나를 대신하는 AI"))
        capture("web-home-travel")
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("기기 연결 상태"))
        capture("web-home-end")
        compose.onNodeWithTag("nav-receive").performClick()
        capture("web-receive")
        compose.onNodeWithTag("nav-crews").performClick()
        capture("web-crews")
        compose.onNodeWithText("내 크루").performClick()
        capture("web-crews-mine")
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithText("전화 설정").performScrollTo().performClick()
        capture("sub-line")
        compose.onNodeWithContentDescription("닫기").performClick()
        compose.onNodeWithText("전화번호 예외 추가").performScrollTo().performClick()
        capture("sub-exception")
        compose.onNodeWithContentDescription("닫기").performClick()
        compose.onNodeWithText("전화 수신 테스트").performScrollTo().performClick()
        capture("sub-trial-setup")
        compose.onNodeWithText("수신 시험 시작").performScrollTo().performClick()
        capture("sub-trial-menu")
        compose.onNodeWithText("시험 종료").performClick()
        compose.onNodeWithContentDescription("설정").performClick()
        capture("sub-settings")
        compose.onNodeWithText("계정과 역할").performScrollTo().performClick()
        capture("sub-setting")
        compose.onNodeWithContentDescription("뒤로").performClick()
        compose.onNodeWithText("AI 모델").performScrollTo().performClick()
        compose.onNodeWithText("AI 연결 키").performScrollTo().performClick()
        capture("sub-key")
    }

    private fun tap(text:String){compose.onAllNodesWithText(text).onFirst().performScrollTo().performClick()}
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
        compose.onNodeWithText("교육과 적용").assertExists()
        capture("crew-manage")
        tap("말로 가르치기")
        compose.onNodeWithText("배운 내용 검토").assertExists()
        capture("crew-teach")
        tap("금요일 단체석 예시로 시작")
        tap("배운 내용 검토")
        compose.onNodeWithText("AI가 배운 내용").assertExists()
        capture("crew-teach-rule")
        tap("자료")
        compose.onNodeWithText("교육 자료").assertExists()
        capture("crew-materials")
        tap("단체석 운영 기준")
        capture("crew-document")
        compose.onNodeWithContentDescription("닫기").performClick()
        tap("시험")
        compose.onNodeWithText("가상 고객의 질문").assertExists()
        capture("crew-exam")
        tap("전체 시험 실행")
        compose.onNodeWithText("전체 다시 시험").assertExists()
        capture("crew-exam-run")
        // The message at the bottom would otherwise take a tap meant for the button under it.
        compose.waitUntil(20000){compose.onAllNodesWithText("전체 시험 통과").fetchSemanticsNodes().isEmpty()}
        tap("적용")
        compose.onNodeWithText("적용할 변경 사항").assertExists()
        capture("crew-review")
        back()
        tap("프로필 · 질문 · 권한 편집")
        compose.onNodeWithText("초안 저장하고 가르치기").assertExists()
        capture("crew-edit")
        back()
        tap("방문자 미리보기")
        capture("crew-visitor")
        tap("새 상담 시작")
        compose.onNodeWithText("보내기").assertExists()
        capture("crew-talk")
        back()
        back()
        compose.onNodeWithText("응대 기록").performClick()
        capture("crew-records")
        tap("답변을 보완할 질문")
        compose.onNodeWithText("근거 부족 1건").assertExists()
        capture("crew-improve")
        back()
        tap("금요일 저녁 여섯 명 예약할게요")
        compose.onNodeWithText("상담 상세").assertExists()
        capture("crew-record")
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithContentDescription("설정").performClick()
        tap("나의 앱")
        compose.onNodeWithText("AI 사용 차단").assertExists()
        capture("page-apps")
        compose.onNodeWithTag("nav-home").performClick()
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("저장한 연락처"))
        tap("저장한 연락처")
        capture("page-contacts")
        back()
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("AI 상담"))
        compose.onNodeWithText("AI 상담").performClick()
        compose.onNodeWithText("AI 상담사").assertExists()
        capture("page-advisors")
        back()
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("이어서 대화하기"))
        compose.onAllNodesWithText("전체 보기").onFirst().performClick()
        compose.onNodeWithText("맡긴 일과 대화").assertExists()
        capture("page-chats")
        back()
        compose.onNodeWithTag("home-list").performScrollToNode(hasText("기기 연결 상태"))
        compose.onNodeWithText("기기 연결 상태").performClick()
        compose.onNodeWithText("전체 업무").performScrollTo().performClick()
        compose.onNodeWithText("모든 분야").assertExists()
        capture("page-tasks")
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
        compose.onNodeWithText("실제 전화 응대 켜기").performScrollTo().performClick()
        compose.onNodeWithText("접근성에서 SSAI 켜기").assertExists()
        capture("call-setup")
        compose.onNodeWithText("실제 전화 응대 켜기").assertDoesNotExist()
        compose.runOnUiThread{requested=Destination("models")}
        compose.waitUntil(10000){compose.onAllNodesWithText("용도별 모델").fetchSemanticsNodes().isNotEmpty()}
        capture("call-models")
        compose.onNodeWithText("Gemma 4 E2B 받기").performScrollTo().assertIsDisplayed()
        capture("call-models-local")
        org.junit.Assert.assertFalse(CallPrefs.local(compose.activity))
        compose.runOnUiThread{requested=Destination("appControl")}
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
        compose.onNodeWithTag("nav-receive").performClick()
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
        capture("action-reaction")
        compose.onNodeWithContentDescription("사진 첨부").performClick()
        compose.onNodeWithText("사진 앨범").assertExists()
        compose.onNodeWithContentDescription("닫기").performClick()
        compose.onNodeWithTag("effort").performClick()
        compose.onNodeWithText("자세히").performClick()
        compose.onNodeWithText("적용").performClick()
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
        compose.onNodeWithContentDescription("새 대화").performClick()
        compose.onNodeWithTag("thread-list").performClick()
        compose.onNodeWithText("강서구에서 오전 3시간 일할 곳 찾아줘").performClick()
        compose.onNodeWithText("체험 완료").performScrollTo().assertExists()
    }

    @Test fun createFromReceive(){
        compose.onNodeWithTag("nav-receive").performClick()
        compose.onNodeWithText("내 크루 만들기").performScrollTo().performClick()
        compose.onNodeWithTag("crew-template-0-0").performScrollTo().performClick()
        compose.onNodeWithTag("chat-input").assertExists()
        compose.onNodeWithText("수학 과외 크루 설정 확인").performScrollTo().performClick()
        compose.onNodeWithText("크루 만들고 번호 설정").performScrollTo().performClick()
        compose.onNodeWithText("ARS 번호에 크루 연결").assertExists()
        compose.onAllNodesWithText("수학 과외 크루").onFirst().assertExists()
        capture("crew-assignment")
    }
}
