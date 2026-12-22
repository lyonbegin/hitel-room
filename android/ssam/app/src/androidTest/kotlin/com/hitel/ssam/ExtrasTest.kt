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
        sheet("대화 남기기").performClick();see("나 · 안녕")
    }
    @Test fun mission(){
        val days=(0L..6L).map{java.time.LocalDate.parse(today()).with(java.time.DayOfWeek.MONDAY).plusDays(it).toString()}
        ui.setContent{MissionBoard(listOf(MissionClass("m","수학",days)))}
        tap("수학");tap("20,000원")
        ui.onNodeWithText("후원자 이름 또는 관계").performScrollTo().performTextInput("엄마")
        tap("용돈 요청하기");see("답장을 기다려요")
        tap("부모님 페이지 열기");tap("약속 승인하기");see("지급 대기")
        tap("부모님 페이지 열기");tap("용돈 보냄 표시")
        tap("입금 확인하기");see("수령 완료")
    }

    private fun top(text:String)=ui.onNodeWithText(text,substring=true).getUnclippedBoundsInRoot().top
    private fun gone(text:String)=ui.onNodeWithText(text,substring=true).assertDoesNotExist()
    private fun sponsor(){
        tap("수학")
        ui.onNodeWithText("후원자 이름 또는 관계").performScrollTo().performTextInput("엄마")
        tap("용돈 요청하기")
    }
    private fun board()=ui.setContent{MissionBoard(listOf(MissionClass("m","수학",emptyList())))}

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
    @Test fun changedOffer(){
        board();sponsor()
        tap("부모님 페이지 열기");tap("5,000원 낮춰 제안");see("새 조건이 왔어요: 주 5,000원")
        tap("제안 수락하기");see("이번 주 약속 용돈 5,000원")
        tap("잠시 쉬기");see("약속을 쉬어 가는 중이에요")
        tap("약속 재개");see("진행 중")
        tap("약속 종료");see("주간 약속 금액 5,000원")
    }
    @Test fun rejectAndCancel(){
        board();sponsor()
        tap("부모님 페이지 열기");tap("이번에는 거절하기");see("거절됐어요")
        tap("용돈 요청하기");see("답장을 기다려요")
        tap("요청 취소");see("주간 약속 금액")
    }
    private fun lastWeek(state:String){
        val old=java.time.LocalDate.parse(today()).with(java.time.DayOfWeek.MONDAY).minusDays(7)
        app.getSharedPreferences("ssam_extra",0).edit().putString("pledge",com.google.gson.Gson().toJson(Pledge(picked=listOf("m"),state=state,week=old.toString()))).commit()
        ui.setContent{MissionBoard(listOf(MissionClass("m","수학",(0L..6L).map{old.plusDays(it).toString()})))}
    }
    @Test fun weekRollover(){lastWeek("approved");see("지난 기록");see("달성 · 10,000원")}
    @Test fun pausedSurvivesNewWeek(){lastWeek("paused");see("약속을 쉬어 가는 중이에요")}
}
