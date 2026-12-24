package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.io.File

// 상단 바와 하단 바의 규칙, 전체 메뉴, 설정 화면
class SettingsTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_extra","ssam_ai","ssam_remake").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}}
        override fun before(){clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1000)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun run(block:TutorModel.()->Unit){ui.runOnUiThread{ui.activity.model.block()};ui.waitForIdle()}
    private fun systemBack(){ui.runOnUiThread{ui.activity.onBackPressedDispatcher.onBackPressed()};ui.waitForIdle()}
    private fun menus(n:Int)=ui.onAllNodesWithContentDescription("전체 메뉴").assertCountEquals(n)
    private fun backs(n:Int)=ui.onAllNodesWithContentDescription("뒤로").assertCountEquals(n)

    @Test fun menuIsOnlyOnFirstScreens(){
        for((go,name) in listOf<Pair<TutorModel.()->Unit,String>>({t:TutorModel->t.navigate(Screen.Home)} to "home",{t:TutorModel->t.openClasses()} to "classes",{t:TutorModel->t.navigate(Screen.Together)} to "together",{t:TutorModel->t.openMission()} to "mission")){
            run(go);menus(1);backs(0);for(i in 0..4)ui.onNodeWithTag("nav$i").assertExists();capture("bar-$name")
        }
        for(p in listOf("academies","books","store-likes","school","my-books","notifications","settings","settings-ai")){
            run{navigate(Screen.Home);page(p)};menus(0);backs(1);ui.onNodeWithTag("nav0").assertExists();capture("bar-$p")
        }
        run{openLearning("reports")};menus(0);backs(1)
        // 들어온 자리로 돌아간다
        run{navigate(Screen.Together);page("school")};systemBack();ui.runOnIdle{assertEquals(Screen.Together,ui.activity.model.screen)}
    }
    @Test fun settingsKeepWhatWasChosen(){
        run{navigate(Screen.Home)}
        ui.onNodeWithTag("menu").performClick();capture("set-menu")
        ui.onNodeWithTag("menu-학교 시험 족보").assertExists()
        ui.onNodeWithTag("menu-설정").performScrollTo().performClick()
        for((row,name) in listOf("set-account" to "account","set-ai" to "ai","set-voice" to "voice","set-study" to "study","set-make" to "make","set-alarm" to "alarm","set-storage" to "storage","set-about" to "about")){
            ui.onNodeWithTag(row).performScrollTo().performClick();capture("set-$name");systemBack();ui.onNodeWithTag("set-account").assertExists()
        }
        ui.onNodeWithTag("set-study").performScrollTo().performClick();ui.onNodeWithTag("style2").performClick();systemBack()
        assertEquals("개념부터 천천히",loadHub(app).base?.style)
        ui.onNodeWithTag("set-voice").performScrollTo().performClick()
        for(part in listOf("stt","tts","tone")){ui.onNodeWithTag("voice-$part").performClick();capture("set-voice-$part");systemBack()}
        systemBack()
        ui.onNodeWithTag("set-ai").performScrollTo().performClick();ui.onNodeWithTag("effort3").performScrollTo().performClick()
        ui.runOnIdle{assertEquals(3,ui.activity.model.book.effort)}
        ui.onNodeWithTag("ai-claude").performScrollTo().performClick();ui.onNodeWithTag("key-input").performScrollTo().performTextInput("sk-not-claude-000000000000")
        ui.runOnUiThread{ui.activity.window.insetsController?.hide(android.view.WindowInsets.Type.ime())};ui.waitForIdle();Thread.sleep(600)
        ui.onNodeWithTag("key-save").performScrollTo().performClick();ui.waitUntil(5000){ui.onAllNodesWithTag("key-note").fetchSemanticsNodes().isNotEmpty()};ui.onNodeWithTag("key-note").performScrollTo().assertExists();capture("set-ai-claude")
        ui.runOnIdle{assertEquals(AiKind.BASE,Ai.kind)}
        assertEquals("",DeviceKey.load(app,"claude"))
    }
}
