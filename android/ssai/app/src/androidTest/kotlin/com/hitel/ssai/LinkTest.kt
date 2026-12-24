package com.hitel.ssai

import android.app.Activity
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Calls through the owner's link. relay/emulator.sh plays the customer in a real Chrome. */
class LinkTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val c get()=inst.targetContext
    private val store get()=SsaiStore.get(c)
    private fun shot(name:String){compose.waitForIdle();SystemClock.sleep(700);compose.waitForIdle();inst.uiAutomation.takeScreenshot()?.let{b->File(c.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,90,it)}}}
    private fun until(what:String,ms:Long=20000,test:()->Boolean){val end=SystemClock.elapsedRealtime()+ms;while(!test()){compose.waitForIdle();assertTrue(what+" "+LinkCall.state+" "+LinkCenter.trouble,SystemClock.elapsedRealtime()<end);SystemClock.sleep(150)}}
    private fun ringing():Activity? {var a:Activity?=null;inst.runOnMainSync{a=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull{it is RingActivity}};return a}
    private fun allow(){listOf("CAMERA","RECORD_AUDIO","POST_NOTIFICATIONS").forEach{inst.uiAutomation.grantRuntimePermission(c.packageName,"android.permission.$it")}}
    /** What the phone looks like, without a relay. */
    @Test fun screens(){
        allow();LinkCenter.relay="http://127.0.0.1:9"
        val links=listOf(MyLink("abcdefgh","인스타그램","face",calls=12),MyLink("bcdefghj","카카오톡 프로필","mask",hours=LinkHours(listOf(1,2,3),"10:00","20:00")),MyLink("cdefghjk","매장 QR","back",on=false))
        compose.runOnUiThread{store.update{it.copy(links=links,shop=Shop(name="하늘미용실",edited=1))}}
        compose.onNodeWithTag("nav-receive").performClick();compose.onNodeWithText("인스타그램").performScrollTo().assertIsDisplayed();shot("receive-links")
        compose.onNodeWithText("관리").performScrollTo().performClick();shot("links")
        compose.onAllNodesWithText("QR")[0].performScrollTo().performClick();compose.onNodeWithTag("qr").assertIsDisplayed();shot("link-qr")
        compose.onNodeWithContentDescription("닫기").performClick()
        compose.onNodeWithText("카카오톡 프로필").performScrollTo().performClick();shot("link-edit")
        // A rehearsal rings with the same screen and the same bell.
        LinkCall.incoming(c,mapOf("type" to "test","call" to "test-1","title" to "연습","lang" to "ko"))
        until("ring screen"){ringing()!=null};shot("link-ring-practice")
        assertTrue(c.getSystemService(android.app.NotificationManager::class.java).activeNotifications.any{it.notification.channelId=="link-ring"&&it.notification.flags and android.app.Notification.FLAG_INSISTENT!=0})
        compose.runOnUiThread{LinkCall.accept()}
        until("over"){LinkCall.state?.stage==LinkStage.OVER};shot("link-practice-done")
        until("closed"){LinkCall.state==null&&ringing()==null}
        // A real one that the customer gives up.
        compose.runOnUiThread{LinkCall.preview(c,LinkState("p1","인스타그램","en",camera="face"));c.startActivity(android.content.Intent(c,RingActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}
        until("ring"){ringing()!=null};shot("link-ring")
        compose.runOnUiThread{LinkCall.preview(c,LinkState("p1","인스타그램","en",stage=LinkStage.LIVE,camera="back",captions=true,joined=System.currentTimeMillis()-75000,lines=listOf(FaceLine(false,"How much is a haircut?","커트는 얼마예요?"))))};shot("link-live")
        compose.runOnUiThread{LinkCall.preview(c,null)};until("gone"){ringing()==null}
        LinkCall.gone(c,mapOf("call" to "zz","title" to "인스타그램","lang" to "ko"));until("missed is said"){store.state.notices.any{it.id=="link-zz"}}
    }
    @Test fun aCustomerCalls(){
        val relay=InstrumentationRegistry.getArguments().getString("link");assumeTrue(relay!=null)
        LinkCenter.relay=relay!!;allow()
        compose.runOnUiThread{store.update{it.copy(shop=Shop(name="하늘미용실",edited=1))}}
        compose.onNodeWithTag("nav-receive").performClick();compose.onNodeWithText("내 링크 만들기").performScrollTo().performClick()
        compose.onNodeWithTag("링크 이름 (나만 봐요)").performTextInput("인스타그램");compose.onNodeWithText("링크 만들기").performScrollTo().performClick()
        until("link is made"){store.state.links.size==1}
        val code=store.state.links.single().code
        LinkCenter.api(c,"POST","/ssai/owner",mapOf("name" to "하늘미용실","token" to "emulator"))
        Log.i("LinkTest","CODE $code");shot("link-made")
        // The push itself needs Google's servers; everything after it is real.
        fun ring():String{var id="";until("a call comes",180000){SystemClock.sleep(400);val o=LinkCenter.api(c,"GET","/ssai/calls?since=0").getAsJsonArray("calls").map{it.asJsonObject}.firstOrNull{it.get("state").asString=="ringing"};id=o?.get("id")?.asString.orEmpty();if(o!=null)LinkCall.incoming(c,mapOf("type" to "call","call" to id,"title" to "인스타그램","lang" to o.get("lang").asString,"camera" to "face"));o!=null};return id}
        val id=ring()
        until("ring screen"){ringing()!=null};shot("call-ring")
        // The bell must still be there after the screen has come up.
        assertTrue(c.getSystemService(android.app.NotificationManager::class.java).activeNotifications.any{it.notification.channelId=="link-ring"})
        compose.runOnUiThread{LinkCall.accept()}
        until("connected",60000){LinkCall.state?.joined!=0L&&LinkCall.state?.stage==LinkStage.LIVE};until("camera",30000){LinkCall.state?.live==true}
        shot("call-live");Log.i("LinkTest","LIVE")
        until("customer's face",90000){LinkCall.state?.theirs==true&&LinkCall.picture!=null};SystemClock.sleep(2500);shot("call-both")
        until("customer hides",60000){LinkCall.state?.theirs==false}
        inst.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);Log.i("LinkTest","BEHIND");SystemClock.sleep(12000)
        assertEquals(LinkStage.LIVE,LinkCall.state?.stage);assertTrue(LinkCall.state?.live==true)
        compose.runOnUiThread{LinkCall.hang()};Log.i("LinkTest","HUNG")
        until("record",20000){store.state.records.any{it.id=="link-$id"&&it.status=="상담 완료"}}
        // The second time nobody answers, and the customer leaves a note.
        until("closed",20000){LinkCall.state==null}
        val second=ring();until("rings again"){LinkCall.state?.stage==LinkStage.RING};compose.runOnUiThread{LinkCall.decline()}
        Log.i("LinkTest","DECLINED")
        until("note",60000){LinkCenter.fetch(c);SystemClock.sleep(800);store.state.cards.any{it.id=="link-$second"&&it.number=="01012345678"}}
        Log.i("LinkTest","DONE")
    }
}
