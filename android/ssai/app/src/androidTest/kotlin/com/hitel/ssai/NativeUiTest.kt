package com.hitel.ssai
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.content.Context
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
class NativeUiTest {
    @org.junit.After fun isolatePreview(){compose.activity.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).edit().clear().commit()}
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
        compose.onNodeWithText("0번 · 본인 연결 요청").assertIsDisplayed().performClick()
        compose.onNodeWithTag("용건 및 회신 요청").performScrollTo().performTextInput("네이티브 UI 시험")
        compose.onNodeWithText("요청 기록 접수").performScrollTo().performClick()
        compose.onNodeWithText("시험 기록 저장 완료").assertExists()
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
        compose.onNodeWithText("수학 과외 크루").assertExists()
        capture("crew-assignment")
    }
}
