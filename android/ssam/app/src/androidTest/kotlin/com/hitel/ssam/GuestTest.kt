package com.hitel.ssam

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource

/** 로그인하지 않은 폰에서 쌤에게 말을 걸면 시험 서버를 거쳐 답이 온다. AI는 backend/test/standin.ts의 가짜다 */
class GuestTest{
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_village","ssam_extra","ssam_ai","ssam_secret","ssam_sync","ssam_store","ssam_account").forEach{app.getSharedPreferences(it,0).edit().clear().commit()}}
        override fun before(){Assume.assumeTrue("no server",InstrumentationRegistry.getArguments().getString("server")?.startsWith("http://127.0.0.1")==true);clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    @Test fun talksWithoutSigningIn(){
        val vm=ui.activity.model
        assertFalse(Cloud.signedIn)
        fun say(t:String){ui.runOnUiThread{vm.open();vm.edit(t);vm.send()};ui.waitUntil(40000){!vm.busy}}
        say("안녕");assertEquals("",vm.session.issue);assertTrue(vm.session.turns.last().text,"로그인 없이도 답해요." in vm.session.turns.last().text)
        // 오래 생각해도 끊기지 않는다
        say("오래 생각해 줘");assertEquals("",vm.session.issue);assertEquals("assistant",vm.session.turns.last().role)
        assertFalse(Cloud.signedIn)
    }
}
