package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.io.File

// 자료탐색, 학교 시험 족보, 쌤 찾기 화면. xp-* 캡처는 웹 화면과 비교한다
class ExploreTest {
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
    private fun open(page:String){ui.runOnUiThread{model().navigate(Screen.Home);model().page(page)};ui.waitForIdle()}
    private fun scroll(tag:String)=ui.onNodeWithTag("page").performScrollToNode(hasTestTag(tag))
    private fun scrollText(text:String)=ui.onNodeWithTag("page").performScrollToNode(hasText(text,substring=true))
    private fun tap(text:String){ui.onAllNodesWithText(text).onFirst().performClick();ui.waitForIdle()}

    @Test fun booksAndSchool(){
        open("materials");capture("xp-books")
        ui.onNodeWithTag("page").performScrollToIndex(3);capture("xp-books-2")
        open("shelf");capture("xp-shelf")
        ui.onAllNodesWithTag("book").onFirst().performClick();capture("xp-bookdetail")
        open("my-books");capture("xp-mybooks")
        // 지어낸 시험지는 체험 예시에서만 보인다
        ui.runOnUiThread{model().explore.example=true}
        open("school");capture("xp-school")
        open("school-papers");capture("xp-papers")
        scroll("paper");ui.onAllNodesWithTag("paper").onFirst().performClick();capture("xp-exam")
        scroll("all");ui.onNodeWithTag("all").performClick()
        scroll("compose");ui.onNodeWithTag("compose").performClick();capture("xp-compose")
        open("exam-detail");ui.onNodeWithText("통합 PDF 원문 열기",substring=true).performClick();capture("xp-pdf")
        ui.onNodeWithContentDescription("닫기").performClick()
        open("scope");capture("xp-scope")
        scrollText("전체 선택");tap("전체 선택");scroll("merge");ui.onNodeWithTag("merge").performClick()
        ui.onNodeWithText("수업 자료 조합").assertExists()
        ui.runOnUiThread{model().explore.example=false};open("school");ui.onNodeWithText("창작 예시",substring=true).assertDoesNotExist()
    }

    @Test fun teachersMenuAndProfile(){
        open("academies");capture("xp-academies")
        tap("교재로 찾기");capture("xp-docs")
        scroll("doc");ui.onAllNodesWithTag("doc").onFirst().performClick();capture("xp-docsheet")
        ui.onNodeWithContentDescription("닫기").performClick()
        open("academies");ui.runOnUiThread{model().explore.filter=Filter(mode="academy-groups")};ui.waitForIdle();capture("xp-groups")
        scroll("academy");ui.onAllNodesWithTag("academy").onFirst().performClick();capture("xp-group-open")
        ui.runOnUiThread{model().explore.filter=Filter()};ui.waitForIdle()
        scroll("card");ui.onAllNodesWithTag("card").onFirst().performClick();capture("xp-detail")
        scroll("enroll");capture("xp-detail-2")
        open("materials");ui.onNodeWithTag("query").performTextInput("수학");ui.onNodeWithTag("search").performClick();capture("xp-results")
        ui.runOnUiThread{model().navigate(Screen.Home)}
        ui.onNodeWithContentDescription("전체 메뉴").performClick();capture("xp-menu")
        ui.onNodeWithTag("menu-설정").performScrollTo().performClick();capture("set-main")
        ui.onNodeWithTag("set-account").performScrollTo().performClick();ui.onNodeWithTag("account-school").performClick();capture("xp-profile")
        ui.onNodeWithTag("school-search").performTextInput("강서")
        ui.onNodeWithText("목록에 없는 학교 입력").performScrollTo().performClick()
        ui.onNodeWithTag("custom-name").performScrollTo().performTextInput("한빛고등학교")
        ui.onNodeWithTag("custom-region").performScrollTo().performTextInput("서울 강서구")
        ui.onNodeWithText("이 학교 선택").performScrollTo().performClick()
        ui.onNodeWithTag("save-profile").performScrollTo().performClick()
        ui.waitForIdle();assert(model().book.school=="한빛고등학교")
        open("school");capture("xp-school-set")
    }
}
