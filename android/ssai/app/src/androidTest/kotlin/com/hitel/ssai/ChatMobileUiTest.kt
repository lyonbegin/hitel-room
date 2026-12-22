package com.hitel.ssai

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.content.Context
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

/** Mobile behaviour of the action chat, with a stand-in model so no request leaves the device. */
class ChatMobileUiTest {
    private val received=CopyOnWriteArrayList<List<Turn>>()
    private val gate=CompletableDeferred<Unit>()
    private val compose=createAndroidComposeRule<MainActivity>()

    private val standIn=object:ExternalResource(){
        private val real=SsaiBackends.create
        override fun before(){
            SsaiBackends.create={_->ChatReplier{turns,_,_,_,_->flow{
                received.add(turns)
                val q=turns.last().text
                when{
                    q.startsWith("느린")->{emit("root = Col([Text(\"기다린 ");gate.await();emit("답변입니다\")])")}
                    q.startsWith("양식")->emit("root = Col([Form([Input(\$date, \"희망 날짜\", \"text\"), Button(\"확인\", @ToAssistant(\"선택한 날짜로 계속\"))])])\n\$date = \"\"")
                    q.startsWith("멈춤")->awaitCancellation()
                    q.startsWith("02-555-1234")->emit("root = Col([Text(\"강남식당에 전화할까요?\")])\n//CALL {\"name\":\"강남식당\",\"number\":\"02-555-1234\",\"goal\":\"토요일 자리 확인\",\"share\":\"\",\"say\":\"\"}")
                    else->emit("root = Col([Text(\"받았어요\")])")
                }
            }}}
        }
        override fun after(){
            SsaiBackends.create=real
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
                .getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE).edit().clear().commit()
        }
    }
    @get:Rule val rules:RuleChain=RuleChain.outerRule(standIn).around(compose)

    @Test fun sayingYesInTheChatIsTheSameAsTheButton(){
        send("02-555-1234 강남식당에 전화해서 토요일 자리 있는지 물어봐 줘")
        await("용건  토요일 자리 확인")
        compose.onNodeWithText("//CALL",substring=true).assertDoesNotExist()
        val asked=received.size
        // Another subject is not consent: it goes to the model, and the proposal is no longer open.
        compose.onNodeWithTag("chat-input").performTextInput("주차는 되는지 궁금해")
        compose.onNodeWithContentDescription("전송").performClick()
        await("받았어요")
        compose.waitUntil(10000){compose.onAllNodesWithTag("call-card").fetchSemanticsNodes().isEmpty()}
        assertTrue(received.size==asked+1)
        send("02-555-1234 강남식당에 다시 전화해서 토요일 자리 있는지 물어봐 줘")
        await("용건  토요일 자리 확인")
        val before=received.size
        compose.onNodeWithTag("chat-input").performTextInput("응 걸어 줘")
        compose.onNodeWithContentDescription("전송").performClick()
        await("전화를 걸려면 준비가 필요해요. 삼성 전화를 기본 전화 앱으로 사용부터 확인해 주세요.")
        assertTrue(received.size==before)
    }
    private fun send(text:String){
        compose.onNodeWithTag("nav-chatList").performClick()
        compose.onNodeWithTag("chat-input").performTextInput(text)
        compose.onNodeWithContentDescription("전송").performClick()
    }
    private fun await(text:String){
        // With the keyboard's space reserved the transcript can be a few lines tall, and a lazy list
        // does not compose what is below that: scroll to the message instead of expecting it on screen.
        try{compose.waitUntil(10000){compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()||
            runCatching{compose.onNodeWithTag("transcript").performScrollToNode(hasText(text))}.isSuccess}}
        catch(e:ComposeTimeoutException){
            // Keep what was on screen and what reached the model, so a failure explains itself.
            val instrumentation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.takeScreenshot()?.let{shot->
                java.io.File(instrumentation.targetContext.getExternalFilesDir(null),"failed-wait.png").outputStream().use{shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
            }
            val sent=received.map{it.last().text}
            throw AssertionError("'$text' did not appear. requests=$sent\n"+compose.onAllNodes(isRoot()).printToString(),e)
        }
    }

    @Test fun replyContinuesWhileAnotherTabIsOpen(){
        send("느린 질문")
        compose.onNodeWithTag("nav-receive").performClick()
        gate.complete(Unit)
        compose.waitForIdle()
        compose.onNodeWithTag("nav-chatList").performClick()
        compose.onNodeWithTag("thread-list").performClick()
        compose.onNodeWithText("느린 질문").performClick()
        await("기다린 답변입니다")
    }

    @Test fun replyContinuesAfterTheScreenIsRebuilt(){
        send("느린 질문")
        compose.activityRule.scenario.recreate()
        gate.complete(Unit)
        await("기다린 답변입니다")
        assertTrue(received.size==1)
    }

    @Test fun stopFreesTheChatAtOnce(){
        send("멈춤 시험")
        compose.onNodeWithContentDescription("응답 중지").performClick()
        compose.onNodeWithText("응답을 중지했어요.").assertExists()
        compose.onNodeWithText("재시도").assertExists()
    }

    @Test fun formButtonShowsItsWordsAndSendsTheValues(){
        send("양식 보여줘")
        await("확인")
        compose.onNode(hasSetTextAction() and !hasTestTag("chat-input")).performTextInput("12월 30일")
        compose.onNodeWithText("확인").performScrollTo().performClick()
        await("받았어요")
        await("선택한 날짜로 계속")
        compose.onNodeWithText("Form state",substring=true).assertDoesNotExist()
        val sent=received.last().last().text
        assertTrue(sent,sent.contains("Form state")&&sent.contains("12월 30일"))
    }
}
