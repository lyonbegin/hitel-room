package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.io.File

// 알림·인쇄와 '체험 예시' 화면들. ex-* 캡처는 웹 화면과 비교한다
class ExampleTest {
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){
            val app=InstrumentationRegistry.getInstrumentation().targetContext
            app.getSharedPreferences("ssam",0).edit().clear().commit()
            app.getSharedPreferences("ssam_extra",0).edit().clear().commit()
            app.getSharedPreferences("ssam_village",0).edit().clear().commit()
        }
        override fun before(){clear()}
        override fun after(){clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1200)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun model()=ui.activity.model
    private fun run(block:TutorModel.()->Unit){ui.runOnUiThread{model().block()};ui.waitForIdle()}
    private fun open(page:String)=run{explore.modal=null;navigate(Screen.Home);page(page)}
    private fun scroll(tag:String,list:String="page")=ui.onNodeWithTag(list).performScrollToNode(hasTestTag(tag))
    private fun first(tag:String){ui.onAllNodesWithTag(tag).onFirst().performClick();ui.waitForIdle()}
    private fun tag(tag:String){ui.onNodeWithTag(tag).performClick();ui.waitForIdle()}
    private fun tap(text:String){ui.onAllNodesWithText(text).onFirst().performClick();ui.waitForIdle()}
    private fun close(){ui.onNodeWithContentDescription("닫기").performClick();ui.waitForIdle()}

    @Test fun alertsAndPrint(){
        run{page("notifications")};capture("ex-real-notifications")
        tap("알림 설정");capture("ex-real-settings")
        scroll("preview-note");tag("preview-note");capture("ex-real-note")
        assertEquals(1,model().unread)
        first("open-note")
        assertEquals(Screen.Classes,model().screen)
        open("print-search");capture("ex-print-search")
        first("print-open");capture("ex-print-lesson")
        tag("print-study");capture("ex-print-material")
        close()
    }

    @Test fun exampleHomeAndClasses(){
        run{page("new-village")};ui.onNodeWithTag("home").performScrollToNode(hasTestTag("load-samples"))
        tag("load-samples")
        capture("ex-home")
        listOf("rail-book","resume","pick-특강","season4","resume-card","new-0,0","compare-goal","compare-book","paper","summary").forEachIndexed{i,t->
            ui.onNodeWithTag("example-home").performScrollToNode(hasTestTag(t));capture("ex-home-$i")
        }
        ui.onNodeWithTag("example-home").performScrollToNode(hasTestTag("wrong-origin"));tag("wrong-origin");capture("ex-wrong-sheet")
        close()
        ui.onNodeWithTag("example-home").performScrollToIndex(0)
        ui.onNodeWithContentDescription("전체 메뉴").performClick();capture("ex-menu")
        close()
        open("my-class");capture("ex-class")
        scroll("go-math-powers");capture("ex-class-card")
        scroll("detail-math-powers");tag("detail-math-powers");capture("ex-detail");close()
        scroll("go-math-powers");tag("go-math-powers");capture("ex-study")
        tag("choice2");tag("check");capture("ex-feedback")
        assertEquals(3,model().state("math-powers").answers.size)
        tag("next");capture("ex-study-next");close()
        scroll("reset");capture("ex-class-bottom")
        tag("reset");tag("confirm")
        assertEquals(2,model().state("math-powers").answers.size)
        open("my-study");capture("ex-mystudy")
        tap("오늘 요약");capture("ex-summary")
        open("my-dialogues");capture("ex-dialogues")
        open("my-wrongs");capture("ex-wrongs")
        first("review");capture("ex-review")
        scroll("check");tag("choice0");tag("check");capture("ex-review-checked")
        open("my-wrongs");scroll("source");first("source");capture("ex-fallback")
        open("weekly-plan");capture("ex-weekly")
        tag("check0");ui.onNodeWithText("계획 확인 완료",substring=true).assertExists()
        run{tick()};open("notifications");capture("ex-notifications")
        assertTrue(model().demo.inbox.any{it.kind=="review"})
        open("reminder-settings");capture("ex-settings")
        run{endExample()}
        capture("ex-ended")
        ui.onNodeWithTag("world").assertExists()
    }

    @Test fun timedAndPersonal(){
        run{startExample()}
        open("timed");capture("ex-timed")
        scroll("track-exam");tag("track-exam");capture("ex-timed-detail")
        first("week0");capture("ex-lesson")
        tag("choice0");scroll("check");tag("check");capture("ex-lesson-checked")
        scroll("result");tag("result");capture("ex-result")
        assertTrue(model().answers().containsKey("0"))
        open("personal");capture("ex-personal")
        scroll("unit");first("unit");capture("ex-unit")
        tag("related");capture("ex-related");close()
        tag("help");tag("choice0");scroll("check");tag("check");capture("ex-help")
        scroll("return");tag("return");capture("ex-original")
        open("personal-map");capture("ex-map")
    }

    @Test fun exampleLibrary(){
        run{startExample()}
        open("books");scroll("rank");capture("ex-books-popular")
        tag("rank");capture("ex-rank")
        first("sample-row");capture("ex-sample-preview")
        ui.onNodeWithText("1:1 쌤 시작",substring=true).assertExists()
        run{explore.browse=explore.browse.copy(query="수학",type="전체");navigate(Screen.Home);page("results")}
        capture("ex-results")
        ui.onNodeWithText("수업").performClick();capture("ex-results-lessons")
        ui.onAllNodesWithTag("sample-row").onFirst().assertExists()
        open("books");run{explore.browse=explore.browse.copy(book="0,1");page("book-detail")}
        scroll("pick-add");tag("pick-add");capture("ex-added")
        assertTrue("0,1" in model().demo.added)
    }
}
