package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.launch
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File

/** 처음 켰을 때: 소개 없이 바로 내 세계가 나온다. 교재를 고르면 쌤, 금액을 거쳐 마을이 생긴다 */
class StartTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_extra","ssam_reader","ssam_village").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}}
        override fun before()=clear()
        override fun after()=clear()
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){ui.waitForIdle();Thread.sleep(1200);val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
    @Test fun theFirstOpeningIsMyWorld(){
        val vm=ui.activity.model
        ui.onNodeWithTag("world").assertIsDisplayed();ui.waitUntil(60000){Village.ready};Thread.sleep(4000);capture("st-first")
        listOf("say","call-ssam","menu","hearts","my-mons","my-money","nav-village","nav-quests","nav-shelf","nav-friends").forEach{ui.onNodeWithTag(it).assertIsDisplayed()}
        // 빈 땅을 누르면 용돈미션 만들기가 열린다
        ui.runOnUiThread{kotlinx.coroutines.MainScope().launch{Village.call("document.querySelector('.v9').click()")}};ui.waitUntil(10000){vm.mo=="make"};capture("st-make")
        ui.onNodeWithTag("make-grade").assertIsDisplayed();ui.onNodeWithTag("grade-중2").assertIsDisplayed();ui.onNodeWithTag("ask").assertIsDisplayed();ui.onNodeWithTag("mo-close").performClick()
        // 쌤을 부르면 할 일을 먼저 말한다. 화면을 찾는 말이면 데려다준다
        ui.onNodeWithTag("call-ssam").performClick();ui.onNodeWithTag("homeroom-say").assertIsDisplayed();capture("st-ssam");ui.onNodeWithTag("homeroom-ask").performTextInput("알림 보여 줘");ui.onNodeWithTag("homeroom-send").performClick()
        ui.waitForIdle();ui.runOnIdle{assertEquals("notifications",vm.explore.pages.last());vm.navigate(Screen.Home)}
        ui.onNodeWithTag("menu").performClick();capture("st-menu");ui.onNodeWithTag("menu-학교와 반").performScrollTo().performClick()
        ui.onNodeWithTag("belong-학교").performClick();ui.onNodeWithTag("belong-school").performTextInput("한빛중학교");ui.onNodeWithText("중등").performScrollTo().performClick();ui.onNodeWithText("2").performScrollTo().performClick()
        ui.onNodeWithTag("belong-room").performScrollTo().performTextInput("3");capture("st-belong");ui.onNodeWithTag("belong-go").assertIsDisplayed();ui.onNodeWithTag("belong-go").performClick()
        ui.waitForIdle();ui.runOnIdle{assertEquals("학교|한빛중학교|중2|3",Belong.now.key);assertEquals("중2",vm.book.grade)}
        // 추천 수업을 누르면 교재부터 고른다
        ui.runOnUiThread{vm.page("new-village")};ui.onNodeWithTag("home").performScrollToNode(hasTestTag("hero"));ui.onAllNodesWithTag("hero").onFirst().performClick();ui.onNodeWithTag("wish-books").assertExists();capture("st-wish")
    }
}
