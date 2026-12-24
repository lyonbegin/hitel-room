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
    private fun until(what:String,ms:Long,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){assertTrue(what+" "+FaceCall.state,SystemClock.elapsedRealtime()<end);compose.waitForIdle();Thread.sleep(200)}}
    private fun rest(ms:Long){val end=SystemClock.elapsedRealtime()+ms;until("",ms+5000){SystemClock.elapsedRealtime()>end}}
    @Test fun aNumberIsSetToVideo(){
        val store=androidx.lifecycle.ViewModelProvider(compose.activity)[SsaiViewModel::class.java].store
        val crew=Crew(id="c",draft=null,live=Version(1,Profile(name="강남점 예약 AI",work="예약")),active=true)
        compose.runOnUiThread{store.update{it.putCrew(crew).putLine(it.line().copy(assignments=listOf(Assignment(digit=1,crewId="c",method=Method.PHONE,title="예약 문의"))))}}
        compose.runOnUiThread{requested=Destination("set",store.state.line().id)};compose.waitUntil(5000){compose.onAllNodesWithText("번호 추가").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("번호 추가").performScrollTo().performClick()
        rest(700);shot("number-ai")
        compose.onNodeWithText("영상 상담").performClick()
        compose.onAllNodesWithText("선택해 주세요")[0].performClick();compose.onNodeWithText("7번").performClick()
        rest(500);shot("number-video")
        compose.onNodeWithText("번호 연결 저장").performScrollTo().performClick()
        compose.waitUntil(5000){store.state.line().assignments.any{it.digit==7&&it.video}}
        compose.onNodeWithText("7번 · 영상 상담").performScrollTo().assertIsDisplayed();rest(500);shot("number-list")
        compose.runOnUiThread{CallCenter.preview(LiveCall(true,"010-1234-5678",CallStatus.TALKING,listOf(Turn("assistant","안녕하세요."),Turn("user","7번 영상 상담이요"))));FaceCall.preview(FaceState("010-1234-5678","01012345678","https://example/s/abc",fromMenu=true,relay=true,sent=LinkSent.YES))}
        compose.onNodeWithTag("nav-receive").performClick();compose.onNodeWithText("얼굴 보이며 이어받기").performScrollTo().assertIsDisplayed();rest(500);shot("call-waiting")
        compose.runOnUiThread{CallCenter.preview(CallCenter.live!!.copy(owner=true));FaceCall.preview(FaceCall.state!!.copy(voice="FAILED",viewer=true,playing=true));requested=Destination("face")
            FaceCaptions.preview(listOf(FaceLine(false,"How much is it for two nights?","이틀 묵으면 얼마예요?"),FaceLine(true,"이틀에 십팔만 원입니다.","It is 180,000 won for two nights."),FaceLine(false,"Can I pay by card?","카드로 낼 수 있나요?",true)),"en")}
        compose.waitUntil(5000){compose.onAllNodesWithText("끊고 다시 걸기").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("끊고 다시 걸기").performScrollTo();rest(500);shot("voice-failed")
        compose.onNodeWithTag("손님 화면에 글로 보내기").performScrollTo();rest(500);shot("translated-talk")
        compose.runOnUiThread{CallCenter.preview(null);FaceCall.preview(null);FaceCaptions.preview(emptyList(),"")}
    }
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
        rest(3000);shot("face-live")
        // The customer picks English and writes; without a key the words arrive untranslated.
        until("written words",60000){FaceCaptions.lines.any{it.typed&&!it.mine&&it.text=="Is it open today?"}}
        assertEquals("en",FaceCaptions.language)
        compose.onNodeWithTag("손님 화면에 글로 보내기").performScrollTo().performTextInput("네, 밤 열 시까지 합니다")
        compose.onNodeWithText("보내기").performScrollTo().performClick()
        until("answer",20000){FaceCaptions.lines.any{it.mine&&it.typed}};rest(800);shot("face-talk")
        compose.onNodeWithText("상대방이 보고 있어요").assertExists();compose.onNodeWithTag("face-preview").assertExists()
        compose.onNodeWithText("영상 끝내기").performScrollTo();rest(500);shot("face-live-below")
        compose.onNodeWithTag("메일 주소").performScrollTo().performTextInput("name@example.com")
        compose.onNodeWithText("주소를 메일로 보내기").performScrollTo().assertIsDisplayed();rest(500);shot("face-mail")
        compose.onNodeWithText("가면").performScrollTo().performClick();rest(1500);shot("face-mask")
        assertTrue(FaceCall.state?.live==true)
        // The call screen covers SSAI in a real call; the picture has to go on.
        inst.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
        Log.i("FaceTest","BEHIND");Thread.sleep(20000)
        assertTrue(FaceCall.state?.playing==true&&FaceCall.state?.live==true);shot("face-behind")
        compose.runOnUiThread{FaceCall.close()}
        Log.i("FaceTest","CLOSED");Thread.sleep(6000)
        assertNull(FaceCall.state)
        val kept=SsaiStore.get(compose.activity).state.records.last{it.channel==Record.VIDEO}
        assertTrue(kept.turns.any{it.role=="user"&&it.text.contains("Is it open today?")})
    }
}
