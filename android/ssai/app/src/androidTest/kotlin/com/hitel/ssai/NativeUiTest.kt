package com.hitel.ssai
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
class NativeUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun openUiAndCrewCatalog(){
        compose.onNodeWithContentDescription("설정").performClick()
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
