package com.hitel.ssam

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ExtrasTest {
    @get:Rule val ui=createComposeRule()
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Before fun clear(){app.getSharedPreferences("ssam_extra",0).edit().clear().commit()}
    private fun tap(text:String)=ui.onNodeWithText(text).performScrollTo().performClick()
    private fun see(text:String)=ui.onAllNodesWithText(text,substring=true).onFirst().assertExists()

    private fun sheet(text:String)=ui.onNodeWithText(text).performScrollTo()
    private fun act()=ui.onNodeWithTag("action").performClick()
    @Test fun together(){
        ui.setContent{Together(androidx.lifecycle.viewmodel.compose.viewModel())}
        tap("초대 코드 입력")
        act();see("초대 코드를 확인해 주세요.")
        sheet("예시 코드 넣기").performClick();act()
        see("현재 인원으로 마감하면");see("12,500원")
        act();see("4/5명")
        sheet("친구 초대").performClick();see("SSAM25");act()
        ui.onNodeWithTag("message").performScrollTo().performTextInput("안녕")
        ui.waitForIdle();Thread.sleep(1000) // 키보드가 다 올라온 뒤에 누른다
        sheet("대화 남기기").performClick();see("나 · 안녕")
    }

    private fun course()=MCourse("m","수학","수리","수학 수업")
    private fun board()=ui.setContent{MissionBoard(listOf(course()))}
    private fun go(text:String)=ui.onAllNodesWithText(text).onFirst().performScrollTo().performClick()
    private fun button(text:String)=ui.onAllNodesWithText(text).onLast().performClick()
    private fun primary()=ui.onNodeWithTag("primary").performClick()
    private fun ask(){
        see("약속에 포함할 수업");see("수학 수업")
        primary();primary()
        see("답장을 기다려요")
    }
    @Test fun missionApproveAndPay(){
        board();ask()
        go("부모님 승인 페이지 열기");see("엄마에게 온 요청")
        ui.onNodeWithTag("approve").performClick()
        go("학생 용돈미션으로 돌아가기")
        // 월요일에 승인하면 기다리지 않고 바로 시작한다
        if(Week.dow(today())==0)ui.onAllNodesWithText("월요일에 시작해요",substring=true).assertCountEquals(0) else see("월요일에 시작해요")
    }
    @Test fun missionCounterAndAccept(){
        board();ask()
        go("부모님 승인 페이지 열기");button("조건 바꾸기")
        ui.onNodeWithTag("cash").performTextReplacement("15000")
        ui.onNodeWithTag("action").performClick()
        go("학생 용돈미션으로 돌아가기")
        see("새 조건이 왔어요");button("변경 조건 확인하기")
        ui.onNodeWithText("제안 수락하기").performScrollTo().performClick()
        see("15,000원")
    }
    @Test fun missionExamples(){
        board()
        for(n in listOf(13,15)){
            ui.onNodeWithContentDescription("도움말과 목업 안내").performClick()
            ui.onNodeWithText("상황별 보기").performScrollTo().performClick()
            go(Week.labels[n-1])
            see(if(n==13)"약속을 지켰어요!" else "지금까지 받은 용돈")
        }
    }
    private fun top(text:String)=ui.onNodeWithText(text,substring=true).getUnclippedBoundsInRoot().top
    private fun gone(text:String)=ui.onNodeWithText(text,substring=true).assertDoesNotExist()
    private fun order(to:String){ui.onNodeWithTag("sort").performScrollTo().performClick();ui.onNodeWithTag("sort:$to").performClick()}
    @Test fun roomSortFilterCreate(){
        lateinit var model:TutorModel
        ui.setContent{model=androidx.lifecycle.viewmodel.compose.viewModel();Together(model)}
        ui.runOnUiThread{model.configure("","")}
        order("낮은 가격순");assert(top("현대시 표현법과 감상")<top("수열 기출 집중 분석"))
        order("참여 많은 순");assert(top("행성의 운동")<top("현대시 표현법과 감상"))
        tap("한 자리 남음");see("수열 기출 집중 분석");see("행성의 운동");gone("파이썬 알고리즘")
        tap("우리 학교");see("조건에 맞는 모집 중인 공부방이 없어요")
        ui.runOnUiThread{model.configure("등촌고","고1")}
        see("현대시 표현법과 감상");see("등촌고 1학년");gone("행성의 운동")
        ui.runOnUiThread{model.configure("","")}
        tap("공부방 만들기")
        ui.onAllNodesWithText("파이썬 알고리즘").onLast().performScrollTo().performClick()
        sheet("초대 전용").performClick();act()
        see("9,000원");act()
        see("초대 전용 · 3일");see("1/5명")
    }
}
