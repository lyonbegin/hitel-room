package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import java.io.File

class HomeTest {
    // 이 테스트에서 고른 쌤·강좌가 다음 테스트에 남지 않게, 화면이 닫힌 뒤 지운다
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        override fun after(){
            val app=InstrumentationRegistry.getInstrumentation().targetContext
            app.getSharedPreferences("ssam",0).edit().clear().commit()
            app.getSharedPreferences("ssam_extra",0).edit().clear().commit()
        }
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle();Thread.sleep(1200)
        val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
    private fun scroll(text:String)=ui.onNodeWithTag("home").performScrollToNode(hasText(text))
    @Test fun homeMatchesWebSections(){
        ui.runOnUiThread{ui.activity.model.navigate(Screen.Home)}
        listOf("홈","나의 수업","1:1 쌤","함께","용돈미션").forEachIndexed{i,label->ui.onNodeWithTag("nav$i").assertTextEquals(label)}
        capture("web-home-1")
        listOf("지금 내게 필요한 공부","내 문제집 그대로","새 학기를 한발 먼저").forEach{scroll(it)}
        capture("web-home-2")
        listOf("친구와 함께 수강하기","수능까지 한 걸음씩","이번 주 용돈미션").forEach{scroll(it)}
        capture("web-home-3")
        scroll("공부 목적별로 찾기");scroll("체험 예시 불러오기")
        capture("web-home-4")
        ui.activity.getSharedPreferences("ssam_extra",0).edit().clear().commit()
        // 함께 탭은 이어지는 공간 AI 앱을 연다. 없으면 안내만 하고 보던 화면에 머문다. 보관한 공부방은 화면으로만 확인한다
        ui.onNodeWithTag("nav3").performClick();ui.runOnIdle{org.junit.Assert.assertEquals(Screen.Home,ui.activity.model.screen)}
        ui.runOnUiThread{ui.activity.model.navigate(Screen.Together)};ui.onNodeWithText("방 찾기").assertExists();capture("nav-together")
        ui.onNodeWithText("공부방 초기화").performScrollTo();capture("nav-together-end")
        ui.onNodeWithText("공부방 만들기").performScrollTo().performClick();capture("tg-create");ui.onNodeWithContentDescription("닫기").performClick()
        ui.onNodeWithText("초대 코드 입력").performScrollTo().performClick();capture("tg-code")
        ui.onNodeWithText("예시 코드 넣기").performClick();ui.onNodeWithText("초대장 확인").performClick();capture("tg-preview")
        ui.onNodeWithText("참여하기").performClick();capture("tg-inside");ui.onNodeWithContentDescription("닫기").performClick()
        capture("tg-mine")
        ui.onNodeWithContentDescription("공동 수강 안내").performClick();capture("tg-help");ui.onNodeWithContentDescription("닫기").performClick()
        ui.onNodeWithTag("tab0").performScrollTo().performClick()
        ui.onNodeWithText("파이썬 알고리즘").performScrollTo()
        ui.activity.getSharedPreferences("ssam_extra",0).edit().clear().commit()
        ui.onNodeWithTag("nav4").performClick();ui.onNodeWithText("부모님 페이지",substring=true).assertExists()
        capture("wm-new")
        fun help()=ui.onNodeWithContentDescription("도움말과 목업 안내").performClick()
        fun demo(n:Int){help();ui.onNodeWithText("상황별 보기").performScrollTo().performClick();ui.onNodeWithText(Week.labels[n-1]).performScrollTo().performClick()}
        fun go(text:String)=ui.onAllNodesWithText(text,substring=true).onFirst().performScrollTo().performClick()
        demo(1);capture("wm-d1")
        ui.onNodeWithTag("primary").performClick();capture("wm-invite")
        go("＋ 추가");capture("wm-person");ui.onNodeWithContentDescription("닫기").performClick()
        ui.onNodeWithContentDescription("뒤로").performClick()
        demo(8);capture("wm-d8");go("부모님 페이지 열기");capture("wm-family");go("학생 용돈미션으로 돌아가기")
        demo(4);capture("wm-d4");go("부모님 승인 페이지 열기");capture("wm-support");go("학생 용돈미션으로 돌아가기")
        demo(13);capture("wm-d13")
        go("이번 주 학습 결과");capture("wm-report");ui.onNodeWithContentDescription("뒤로").performClick()
        ui.onNodeWithTag("tab1").performClick();capture("wm-promise")
        ui.onNodeWithTag("tab2").performClick();capture("wm-records");help();capture("wm-help");ui.onNodeWithText("상황별 보기").performScrollTo().performClick();capture("wm-lab")
        ui.onNodeWithText("내 목업으로 돌아가기").performClick()
        demo(13);go("부모님 페이지 열기");go(Week.fmt(Week.monday())+" 주");capture("wm-pay");go("학생 용돈미션으로 돌아가기")
        help();ui.onNodeWithText("내 목업으로 돌아가기").performScrollTo().performClick()
        // 나의 수업: 체험 예시 8은 웹 #learning/8 과 비교
        demo(8);ui.onNodeWithText("나의 수업에서 남은 목표 확인하기").performClick();capture("lh-d8")
        ui.onNodeWithTag("lh1").performClick();capture("lh-teachers")
        go("수업 상세 보기");capture("lh-teacher")
        ui.onNodeWithTag("lh2").performScrollTo().performClick();capture("lh-plan")
        ui.onNodeWithTag("lh3").performScrollTo().performClick();capture("lh-records")
        go("대화 및 메모");capture("lh-notes")
        go("부모 일일 보고");capture("lh-reports")
        // 내 수업: 쌤 선택 → 오늘의 수업
        ui.onNodeWithTag("nav1").performClick();capture("lh-new")
        ui.onNodeWithTag("add0").performScrollTo().performClick();capture("lh-added")
        ui.onNodeWithTag("lh0").performScrollTo().performClick();capture("lh-today")
        ui.onNodeWithTag("lh4").performScrollTo().performClick();ui.onNodeWithTag("library-add").assertExists();capture("lh-library")
        ui.onNodeWithTag("lh2").performScrollTo().performClick();capture("lh-myplan")
        ui.onNodeWithTag("nav1").performClick();ui.onNodeWithTag("nav0").performClick()
        scroll("추천 기준");ui.onNodeWithText("수학").performClick();scroll("수학 수업 예시");capture("web-home-math")
    }
}
