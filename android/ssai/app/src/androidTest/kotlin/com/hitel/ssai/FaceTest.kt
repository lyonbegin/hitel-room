package com.hitel.ssai

import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** The camera of the emulator, through the real engine and relay, to a Chrome outside. face/test/emulator.sh watches the other end. */
class FaceTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val inst=InstrumentationRegistry.getInstrumentation()
    private fun shot(name:String){inst.uiAutomation.takeScreenshot()?.let{b->File(compose.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}
    private fun until(what:String,ms:Long,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){assertTrue(what+" "+FaceCall.state,SystemClock.elapsedRealtime()<end);Thread.sleep(200)}}
    @Test fun faceReachesABrowser(){
        val relay=InstrumentationRegistry.getArguments().getString("relay");assumeTrue(relay!=null)
        FaceCall.relay=relay!!
        compose.runOnUiThread{requested=Destination("face")}
        compose.waitUntil(10000){compose.onAllNodesWithText("영상 상담 시작").fetchSemanticsNodes().isNotEmpty()}
        shot("face-start")
        compose.onNodeWithText("영상 상담 시작").performScrollTo().performClick()
        until("relay",30000){FaceCall.state?.relay==true}
        until("camera",30000){FaceCall.state?.live==true}
        Log.i("FaceTest","URL "+FaceCall.state!!.url)
        until("browser shows the picture",180000){FaceCall.state?.playing==true}
        Thread.sleep(4000);shot("face-live")
        // The call screen covers SSAI in a real call; the picture has to go on.
        inst.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
        Log.i("FaceTest","BEHIND");Thread.sleep(20000)
        assertTrue(FaceCall.state?.playing==true&&FaceCall.state?.live==true);shot("face-behind")
        compose.runOnUiThread{FaceCall.close()}
        Log.i("FaceTest","CLOSED");Thread.sleep(6000)
        assertNull(FaceCall.state)
    }
}
