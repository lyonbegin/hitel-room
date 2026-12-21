package com.hitel.ssai
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.content.Context
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
class NativeUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun openUiAndCrewCatalog(){
        compose.onNodeWithContentDescription("설정").performClick()
        compose.onNodeWithText("AI 서버 HTTPS SSE 주소").assertDoesNotExist()
        compose.onNodeWithText("서버 연결 설정 저장").assertDoesNotExist()
        compose.onNodeWithText("OpenUI 화면 시험").performScrollTo().performClick()
        compose.waitUntil(10000){compose.onAllNodesWithText("SSAI OpenUI 네이티브 렌더러").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("SSAI OpenUI 네이티브 렌더러").assertExists()
        compose.onNodeWithContentDescription("뒤로").performClick()
        compose.onNodeWithTag("nav-crews").performClick()
        compose.onNodeWithText("내 크루 만들기").performScrollTo().performClick()
        compose.onNodeWithText("어떤 문의를 대신 받을까요?").assertExists()
        compose.onNodeWithText("수학 과외 크루 만들기").performScrollTo().performClick()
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
}
