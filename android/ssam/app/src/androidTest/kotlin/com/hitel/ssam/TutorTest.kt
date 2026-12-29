package com.hitel.ssam

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class TutorTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){
        ui.waitForIdle()
        Thread.sleep(if(name=="free")3200L else 1300L)
        val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(ui.activity.getExternalFilesDir(null),"$name.png").outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
        if(name=="free"||name=="lesson"){
            val real=ui.onAllNodesWithTag("riveFrame").fetchSemanticsNodes().isNotEmpty()
            File(ui.activity.getExternalFilesDir(null),"renderer.txt").appendText(name+" riveFrame="+real+"\n")
            var purple=0
            for(y in 90 until bitmap.height-80 step 2)for(x in 0 until bitmap.width step 2){
                val v=bitmap.getPixel(x,y)
                val r=android.graphics.Color.red(v)
                val g=android.graphics.Color.green(v)
                if(r in 55..125&&g in 45..110&&r>=g-6&&android.graphics.Color.blue(v)>r+50)purple++
            }
            assertTrue("Missing star in $name ($purple)",purple>40)
        }
    }
    @Test fun journey(){
        val vm=ui.activity.model
        val count=AtomicInteger()
        ui.runOnIdle{
            vm.injected=object:TutorBackend{
                override fun respond(query:Request,emit:(String)->Unit):Output {
                    val no=count.incrementAndGet()
                    val body="root = Col([Text(\"함수 연습\"), Button(\"힌트\")])\nSSAM_RESULT "+json.toJson(Receipt("met",3,true,true,"설명 확인"))
                    val sse=body.chunked(7).joinToString(""){"data: "+json.toJson(mapOf("choices" to listOf(mapOf("delta" to mapOf("content" to it)))))+"\n\n"}
                    return TutorStream.read((sse+if(no==2)"" else "data: [DONE]\n\n").reader().buffered(),emit)
                }
            }
            assertEquals(1476,vm.data.catalog.size)
            assertEquals(21,vm.data.subjects.size)
        }
        capture("home")
        // 쌤을 부르면 지금 할 일을 먼저 말하고, 그냥 물어볼 수도 있다
        ui.onNodeWithTag("call-ssam").performClick();ui.onNodeWithTag("homeroom-say").assertIsDisplayed();ui.onNodeWithTag("homeroom-ask").assertIsDisplayed();capture("homeroom");ui.runOnUiThread{vm.mo="";vm.open()}
        ui.onNodeWithText("무엇이든 물어보세요").assertExists()
        capture("free")
        ui.onNodeWithContentDescription("뒤로").performClick();ui.runOnUiThread{vm.page("new-village")}
        ui.onNodeWithTag("home").performScrollToNode(hasText("수학"));ui.onNodeWithText("수학").performClick()
        ui.onNodeWithTag("home").performScrollToNode(hasTestTag("example0"));ui.onNodeWithTag("example0").performClick();ui.onNodeWithTag("consult").performScrollTo().performClick()
        ui.waitUntil(10000){!vm.busy}
        capture("plan")
        ui.onNodeWithTag("course0").performScrollTo().performClick()
        ui.runOnIdle{assertTrue(vm.book.classes.isEmpty())}
        ui.onNodeWithTag("confirm").performScrollTo().performClick()
        capture("class")
        ui.onNodeWithTag("lesson").performClick()
        ui.onNodeWithTag("draft").performTextInput("풀이 확인")
        ui.onNodeWithTag("send").performClick()
        ui.waitUntil(10000){!vm.busy}
        ui.runOnIdle{assertFalse(vm.book.classes.single().day().done);assertEquals("풀이 확인",vm.session.draft)}
        capture("retry")
        ui.onNodeWithTag("retry").performClick()
        ui.waitUntil(10000){!vm.busy}
        ui.runOnIdle{assertTrue(vm.book.classes.single().day().done);assertEquals(2,vm.session.turns.size)}
        // 수업을 마치면 결과 한 장이 뜨고 마을 땅이 넓어진다
        ui.runOnIdle{assertEquals(1,Town.book.lands.size);vm.finished=""}
        capture("lesson")
        ui.onNodeWithText("힌트").performClick()
        ui.waitUntil(10000){count.get()==4&&!vm.busy}
        ui.runOnIdle{assertEquals(4,vm.session.turns.size)}
        ui.onNodeWithTag("back").performClick();ui.runOnIdle{assertEquals(Screen.Home,vm.screen)}
        capture("done")
        val enrolled=vm.book.classes.single().course.name
        ui.activity.getSharedPreferences("ssam_extra",0).edit().clear().commit()
        ui.runOnUiThread{vm.openPromise()}
        ui.onNodeWithText(enrolled).assertExists()
        capture("mission-enrolled")
    }
}
