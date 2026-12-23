package com.hitel.ssam

import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File

// 쌤 책방: 홈 → 순위 → 책 상세 → 찜 → 분야 → 검색 → 내 PDF 잇기 → 나만의 책
class StoreTest {
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_extra","ssam_reader","ssam_remake","ssam_store").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};File(app.filesDir,"books").deleteRecursively()}
        override fun before(){clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1000)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun at()=ui.activity.model.explore.pages.last()
    @Test fun browseTheStoreAndMakeMyBook(){
        val vm=ui.activity.model
        ui.onNodeWithText("쌤 책방").performClick();ui.onNodeWithTag("store").assertExists();capture("st-home1")
        val page=ui.onNodeWithTag("store-page")
        page.performScrollToIndex(2);capture("st-home2")
        page.performScrollToIndex(4);capture("st-home3")
        page.performScrollToIndex(6);capture("st-home4")
        page.performScrollToIndex(8);ui.onNodeWithTag("rank-39").performClick();capture("st-home5")
        page.performScrollToIndex(10);capture("st-home6")
        // 순위에서 책을 열고 찜한다
        ui.onNodeWithTag("menu-best").performClick();assertEquals("store-best",at());capture("st-best")
        ui.onNodeWithTag("best-27").performClick();ui.onAllNodesWithTag("srow").onFirst().performClick()
        assertTrue(at().startsWith("store-book:"));val b=vm.explore.store.data.books[at().substringAfter(':').toInt()]
        assertEquals("외국어",vm.explore.store.data.group(b)?.name);capture("st-detail")
        ui.onAllNodesWithTag("like${b.id}").onFirst().performClick();assertTrue(b.key in vm.explore.store.likes)
        ui.onNodeWithTag("store-page").performScrollToNode(hasTestTag("detail-mine"));ui.onNodeWithTag("detail-mine").performClick();capture("st-steps")
        ui.onNodeWithTag("detail-same").performClick();ui.waitForIdle()
        ui.onNodeWithTag("store-bag").performClick();ui.onAllNodesWithTag("srow").assertCountEquals(1);capture("st-likes")
        // 뒤로 가면 보던 화면이 그대로 있다
        ui.onNodeWithTag("store-back").performClick();ui.onNodeWithTag("store-detail").assertExists();ui.onNodeWithTag("store-back").performClick();assertEquals("store-best",at());ui.onNodeWithTag("store-back").performClick();assertEquals("books",at())
        // 분야
        ui.onNodeWithTag("menu-all").performClick();capture("st-all");ui.onNodeWithTag("cat-2515").performClick();assertEquals("store-cat:2515",at());capture("st-cat")
        ui.onNodeWithTag("subs").performScrollToNode(hasTestTag("sub-2527"));ui.onNodeWithTag("sub-2527").performClick();assertEquals("store-cat:2527",at());ui.onNodeWithTag("store-page").performScrollToNode(hasTestTag("grid"));ui.onNodeWithTag("sub-2527").assertIsDisplayed();ui.onNodeWithTag("grid").performClick();capture("st-grid")
        ui.onNodeWithTag("store-back").performClick();assertEquals("store-all",at());ui.onNodeWithTag("store-back").performClick()
        // 검색
        ui.onNodeWithTag("store-query").performTextInput("고등 수학");ui.onNodeWithTag("store-search").performClick()
        ui.onNodeWithTag("found").assertTextContains("고등 수학",substring=true);assertTrue(ui.onAllNodesWithTag("srow").fetchSemanticsNodes().isNotEmpty());capture("st-search")
        ui.onNodeWithTag("store-page").performScrollToNode(hasTestTag("wide-search"));ui.onNodeWithTag("wide-search").performClick();assertEquals("results",at());ui.runOnUiThread{vm.back()}
        // 내 PDF를 이으면 단추가 바뀌고, 누르면 그 책에서 만들기가 열린다
        ui.onAllNodesWithTag("srow").onFirst().performClick();val own=vm.explore.store.data.books[at().substringAfter(':').toInt()]
        ui.onNodeWithTag("make-mine").performClick();ui.onNodeWithTag("link-pick").assertExists();capture("st-link");ui.onNodeWithText("나중에").performClick()
        val f=File(app.cacheDir,"내 문제집.pdf").also{f->val doc=PdfDocument();val p=doc.startPage(PdfDocument.PageInfo.Builder(420,594,1).create());p.canvas.drawText("1. x + 3 = 5를 풀어라.",40f,80f,Paint().apply{textSize=15f});doc.finishPage(p);f.outputStream().use(doc::writeTo);doc.close()}
        var row:MyBook?=null;ui.runOnUiThread{vm.reader.import(Uri.fromFile(f)){row=it;vm.explore.store.link(own,it.id)}};ui.waitUntil(20000){row!=null}
        ui.onNodeWithText("나만의 책 열기").assertExists();ui.onNodeWithTag("make-mine").performClick()
        ui.waitUntil(5000){vm.screen==Screen.Reader};assertEquals("made",vm.reader.view);ui.onNodeWithTag("make-go").assertExists();capture("st-make")
        ui.runOnUiThread{vm.makeSheet=false;vm.leaveBook()};ui.onNodeWithTag("store-detail").assertExists()
        // 책 파일을 지우면 연결도 없는 것으로 본다
        ui.runOnUiThread{vm.reader.remove(row!!.id)};ui.onNodeWithText("나만의 책 만들기").assertExists()
    }
    @Test fun everyMenuOpens(){
        val vm=ui.activity.model;ui.runOnUiThread{vm.page("books")}
        for((k,to) in listOf("new" to "store-new","pick" to "store-pick","mine" to "my-books")){ui.onNodeWithTag("menu-$k").performClick();assertEquals(to,at());capture("st-$k");ui.runOnUiThread{vm.back()}}
        ui.runOnUiThread{vm.storeGo("make")};capture("st-how");ui.onNodeWithTag("how-pick").assertExists()
        ui.runOnUiThread{vm.page("store-book:99999")};ui.onNodeWithTag("store").assertExists()
        assertTrue(vm.explore.store.shopUrl(StoreBook(0,"책","","","9791141691370","S000221505184","")).endsWith("/detail/S000221505184"))
        assertTrue(vm.explore.store.shopUrl(StoreBook(0,"책 이름","","","","X1","")).contains("keyword="))
    }
}
