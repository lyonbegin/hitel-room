package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

// 실제 API를 부른다. -e live 1 일 때만 실행
class LiveTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun dir()=ui.activity.getExternalFilesDir(null)!!
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(2500)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(dir(),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    @Test fun realAnswer(){
        assumeTrue(InstrumentationRegistry.getArguments().getString("live")=="1")
        val vm=ui.activity.model
        ui.runOnUiThread{vm.open();vm.send(Turn("user","3 곱하기 4는 얼마예요? 짧게 알려 주세요."))}
        ui.waitUntil(180000){!vm.busy&&(vm.session.issue.isNotEmpty()||vm.session.turns.lastOrNull()?.role=="assistant")}
        File(dir(),"answer.txt").writeText("issue="+vm.session.issue+"\n"+(vm.session.turns.lastOrNull()?.text?:""))
        capture("1-answer")
        ui.runOnUiThread{vm.navigate(Screen.Home)};capture("2-home")
        ui.runOnUiThread{vm.navigate(Screen.Together)};capture("3-together")
        ui.runOnUiThread{vm.navigate(Screen.Missions)};capture("4-missions")
        assertEquals("",vm.session.issue)
        assertEquals("assistant",vm.session.turns.lastOrNull()?.role)
    }
}
