package com.hitel.ssai
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
class NativeUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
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
