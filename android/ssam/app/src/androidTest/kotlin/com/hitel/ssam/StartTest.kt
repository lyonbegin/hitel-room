package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File

/** 처음 켰을 때: 소개 세 장, 공부하는 곳, 첫 마을 만들기 화면까지 */
class StartTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(done:Boolean){listOf("ssam","ssam_extra","ssam_reader","ssam_village").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};app.getSharedPreferences("ssam_start",0).edit().putBoolean("done",done).commit()}
        override fun before()=clear(false)
        override fun after()=clear(true)
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){ui.waitForIdle();Thread.sleep(1200);val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
    @Test fun theFirstOpeningLeadsToATextbook(){
        assertFalse(Start.done)
        for(n in 1..3){capture("st-$n");ui.onNodeWithTag("start-next").assertIsDisplayed();ui.onNodeWithTag("start-next").performClick();ui.waitForIdle();Thread.sleep(800)}
        ui.onNodeWithTag("belong-학교").performClick();ui.onNodeWithTag("belong-school").performTextInput("한빛중학교");ui.onNodeWithText("중등").performScrollTo().performClick();ui.onNodeWithText("2").performScrollTo().performClick()
        ui.onNodeWithTag("belong-room").performScrollTo().performTextInput("3");capture("st-belong");ui.onNodeWithTag("belong-go").assertIsDisplayed();ui.onNodeWithTag("belong-go").performClick()
        ui.waitForIdle();ui.runOnIdle{assertTrue(Start.done);assertEquals("학교|한빛중학교|중2|3",Belong.now.key);assertEquals("중2",ui.activity.model.book.grade)}
        ui.onNodeWithTag("from-books").assertExists();ui.onNodeWithTag("from-school").assertIsDisplayed();capture("st-home")
        // 추천 수업을 누르면 교재부터 고른다
        ui.onNodeWithTag("home").performScrollToNode(hasTestTag("hero"));ui.onAllNodesWithTag("hero").onFirst().performClick();ui.onNodeWithTag("wish-books").assertExists();capture("st-wish")
    }
}
