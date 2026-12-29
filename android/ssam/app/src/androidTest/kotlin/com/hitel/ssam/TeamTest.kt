package com.hitel.ssam

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.*
import kotlinx.coroutines.launch
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.*
import kotlin.concurrent.thread

/** 진짜 서버를 두고: 하트가 서버에 남고, 친구와 마을을 번갈아 움직이고, 앱을 꺼도 돌고, 부모님이 다른 폰에서 답한다. 친구와 부모님의 폰은 서버에 바로 말한다 */
class TeamTest {
    private val base get()=InstrumentationRegistry.getArguments().getString("server").orEmpty()
    private val app get()=InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule(order=0) val cleanup=object:ExternalResource(){
        fun clear(){listOf("ssam","ssam_village","ssam_extra","ssam_ai","ssam_secret","ssam_sync","ssam_store","ssam_account").forEach{app.getSharedPreferences(it,0).edit().clear().commit()};listOf("people","village").forEach{File(app.filesDir,it).deleteRecursively()}}
        private fun shut()=InstrumentationRegistry.getInstrumentation().runOnMainSync{Village.close()}
        override fun before(){Assume.assumeTrue("no server",base.startsWith("http://127.0.0.1"));clear();shut()}
        override fun after(){GemmaEngine.stand=null;shut();clear()}
    }
    @get:Rule(order=1) val ui=createAndroidComposeRule<MainActivity>()
    private fun capture(name:String){ui.waitForIdle();Thread.sleep(1000);val b=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot();File(app.getExternalFilesDir(null),"$name.png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}}
    private fun <T> net(go:()->T):T{val r=AtomicReference<Result<T>>();thread{r.set(runCatching(go))}.join();return r.get().getOrThrow()}
    private inner class Phone(val name:String,val login:String){
        private var token=""
        fun ask(method:String,path:String,body:Any?=null):JsonObject=net{
            val c=URL(base+path).openConnection() as HttpURLConnection
            c.requestMethod=method;c.setRequestProperty("x-ssam-device","phone-$login");c.setRequestProperty("x-ssam-app","25");if(token.isNotEmpty())c.setRequestProperty("Authorization","Bearer $token")
            if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(json.toJson(body).toByteArray())}}
            val t=(if(c.responseCode<400)c.inputStream else c.errorStream).use{it.readBytes().decodeToString()};if(c.responseCode>=400)throw AssertionError("$path ${c.responseCode} $t");JsonParser.parseString(t).asJsonObject
        }
        init{token=ask("POST","/v1/signup",mapOf("login" to "$login${System.nanoTime()%1000000}","password" to "team-test-1","name" to name)).get("token").asString}
        fun help()=ask("GET","/v1/mission").getAsJsonArray("helping")[0].asJsonObject
    }
    private fun until(ms:Long,what:String,ok:()->Boolean){try{ui.waitUntil(ms){ok()}}catch(e:Throwable){throw AssertionError("$what / 세계 '${Village.world}' 준비 ${Village.ready} 움직임 ${Team.run} '${Team.note}' 장부 '${TownCloud.problem}' 미션 '${Quests.note}' 물음 ${VillageMind.count} ${Village.problem}",e)}}

    @Test fun friendsAndParentsShareOneVillageAndOnePromise(){
        val vm=ui.activity.model;val n=AtomicInteger()
        GemmaEngine.stand={q->val k=Regex("(?m)^(\\d+)\\. ").findAll(q.text).count();"${n.incrementAndGet()%k+1}"}
        val (me,key)=net{Cloud.enter(true,"student${System.nanoTime()%1000000}","team-test-1","나학생")}
        ui.runOnUiThread{People.adopt(app,me.id);Cloud.settle(me,key);vm.injected=object:TutorBackend{override fun respond(query:Request,emit:(String)->Unit)=Output("",null)}
            vm.addClass(Enrollment(Course("math-1","중2 수학","중등",2,"수학",listOf("개념"),"일차함수",emptyList()),Plan(subject="수학",title="중2 수학",quantity=3,confirmed=true)));vm.navigate(Screen.Home)}
        until(60000,"마을 열기"){Village.ready};until(20000,"장부 올리기"){Town.book.rows.any{it.id=="gift"}&&TownCloud.problem.isEmpty()}
        ui.runOnIdle{assertEquals(1,Town.book.mons.size);assertEquals(TownBook.GIFT,Town.book.hearts);assertEquals(100,Town.book.charge)}
        until(120000,"혼자 돌기"){VillageMind.count>=2}
        // 마을을 친구에게 연다
        ui.runOnUiThread{vm.see("math-1")};ui.waitForIdle();ui.runOnUiThread{vm.teamFor="math-1";vm.teamSheet=true};capture("tm-sheet");ui.onNodeWithTag("team-open").performScrollTo().performClick()
        until(40000,"친구에게 열기"){TownCloud.shares.size==1&&Village.world.isNotEmpty()};until(60000,"함께하는 마을 움직이기"){Village.ready&&Team.run}
        capture("tm-code");val code=TownCloud.shares[0].code;val id=TownCloud.shares[0].id;ui.runOnUiThread{vm.teamSheet=false}
        val pal=Phone("친구","pal");pal.ask("POST","/v1/share/join",mapOf("code" to code));until(60000,"처음 저장"){Thread.sleep(700);pal.ask("POST","/v1/share/beat",mapOf("id" to id,"can" to false)).get("rev").asInt>=1}
        pal.ask("POST","/v1/town",mapOf("events" to listOf(mapOf("t" to "mon","eid" to "p1","id" to "pal-1","village" to "math-1","kind" to 3,"trait" to 2,"key" to "first|math-1","how" to "첫 몬"))))
        until(30000,"친구의 몬이 옴"){TownCloud.shares[0].let{it.members.size==2&&it.mons.size==2}}
        assertFalse(pal.ask("POST","/v1/share/beat",mapOf("id" to id,"can" to true)).get("run").asBoolean)
        val seen=VillageMind.count;until(120000,"둘의 몬이 움직임"){VillageMind.count>seen+1};capture("tm-world")
        // 앱을 꺼도 돌기
        ui.runOnUiThread{Village.keepOn(true);Village.sleep()};val then=VillageMind.count
        until(150000,"앱을 꺼도 돌기"){VillageKeep.on&&VillageMind.count>then};ui.runOnUiThread{Village.keepOn(false);Village.awake()};until(10000,"다시 앱으로"){!VillageKeep.on}
        // 내가 나가면 친구의 폰이 마지막 모습부터 이어받고, 나는 받아 본다
        until(30000,"다시 움직임"){Team.run};ui.runOnUiThread{Village.rest()}
        var got:JsonObject?=null;until(30000,"친구가 이어받기"){Thread.sleep(700);got=pal.ask("POST","/v1/share/beat",mapOf("id" to id,"can" to true));got!!.get("run").asBoolean}
        val rev=got!!.get("rev").asInt;val save=pal.ask("GET","/v1/share/save?id=$id").get("save").asString;assertEquals(rev+1,pal.ask("POST","/v1/share/save",mapOf("id" to id,"rev" to rev,"save" to save)).get("rev").asInt)
        ui.runOnUiThread{Village.awake()};until(30000,"친구의 폰을 보기"){!Team.run&&"친구의 폰" in Team.note};capture("tm-watch")
        val before=Town.book.coins
        pal.ask("POST","/v1/town",mapOf("events" to listOf(mapOf("t" to "tax","eid" to "p2","village" to id,"id" to "x1","n" to 2))));until(40000,"세금 나누기"){Town.book.coins==before+1}
        pal.ask("POST","/v1/share/beat",mapOf("id" to id,"can" to false));until(40000,"다시 이어받기"){Team.run};ui.runOnIdle{assertEquals("",Village.problem)}
        // 나가면 내 몬은 내 마을로 돌아온다
        ui.runOnUiThread{vm.teamSheet=true};capture("tm-friends");ui.onNodeWithTag("team-leave").performScrollTo().performClick();ui.onNodeWithTag("sure-go").performClick()
        until(40000,"나가기"){TownCloud.shares.isEmpty()&&Village.world.isEmpty()&&Village.ready};ui.runOnUiThread{vm.teamSheet=false};ui.runOnIdle{assertEquals(1,Town.book.mons.size);assertEquals("",Town.book.villages[0].share)}
        capture("tm-home")
        // 폰에서 마을 모습을 지워도 서버에 올려 둔 것에서 이어진다
        val prefs=app.getSharedPreferences("ssam_village",0);until(60000,"혼자 하는 마을 올리기"){prefs.getInt("rev|",0)>=1}
        fun clock():Double{var t="";ui.runOnUiThread{kotlinx.coroutines.MainScope().launch{t=Village.call("sim.w.simTime")}};until(20000,"마을의 시간"){t.isNotEmpty()&&t!="null"};return t.toDouble()}
        val was=clock();ui.runOnUiThread{Village.rest()};Thread.sleep(4000)
        ui.runOnUiThread{Village.close();prefs.edit().remove("rev|").commit();File(app.filesDir,"village/world.json").delete();vm.navigate(Screen.Classes)};ui.waitForIdle()
        ui.runOnUiThread{vm.navigate(Screen.Home)};until(60000,"다시 열기"){Village.ready};until(60000,"서버에서 이어짐"){prefs.getInt("rev|",0)>=1}
        assertTrue("$was",clock()>=was);assertEquals("",Village.problem)
        // 용돈미션: 엄마는 다른 폰에서 코드로 이어지고 승인한다
        ui.runOnUiThread{vm.quest("math-1",coaches[0],3,5000,"엄마")};until(30000,"초대 코드 ${Quests.note}"){Quests.live&&Quests.links.any{it.code.isNotEmpty()}};capture("tm-quest");ui.onNodeWithTag("quest-code").assertExists()
        val mom=Phone("엄마","mom");val seen9=mom.ask("POST","/v1/quest/join",mapOf("code" to Quests.links[0].code)).getAsJsonArray("helping")[0].asJsonObject;val q=seen9.getAsJsonArray("rows")[0].asJsonObject
        assertEquals("ask",q.get("state").asString);ui.runOnUiThread{Quests.soon(0)};until(20000,"이어짐"){Quests.links[0].linked};ui.runOnUiThread{Quests.here(Quests.now("math-1")!!)};ui.waitForIdle();ui.runOnIdle{assertEquals("ask",Quests.now("math-1")!!.state)}
        mom.ask("POST","/v1/quest/answer",mapOf("link" to seen9.get("id").asString,"id" to q.get("id").asString,"do" to "ok","amount" to 7000));ui.runOnUiThread{Quests.soon(0)};until(30000,"엄마의 승인"){Quests.now("math-1")?.let{it.state=="run"&&it.amount==7000}==true};capture("tm-approved")
        // 내가 부모님일 때: 코드를 넣고 승인하면 학생에게 간다
        val kid=Phone("동생","kid");val invite=kid.ask("POST","/v1/quest",mapOf("ops" to listOf(mapOf("t" to "make","id" to "q-kid0001","village" to "eng","name" to "리딩튜터","coach" to "talk","count" to 8,"amount" to 3000,"pid" to "mom","who" to "엄마")))).getAsJsonArray("links")[0].asJsonObject.get("code").asString
        ui.runOnUiThread{vm.navigate(Screen.Home);vm.mo="quests"};ui.waitForIdle();ui.onNodeWithTag("parent-code").performScrollTo().performClick()
        ui.onNodeWithTag("code-input").performTextInput(invite);ui.onNodeWithTag("code-go").performClick();until(20000,"학생과 연결"){Quests.helping.size==1}
        ui.waitForIdle();ui.onNodeWithTag("approve").performScrollTo();capture("tm-parent");ui.onNodeWithTag("approve").performClick();until(20000,"내 승인"){Quests.helping[0].rows[0].state=="run"}
        assertEquals("run",kid.ask("POST","/v1/quest",mapOf<String,Any>()).getAsJsonArray("rows")[0].asJsonObject.get("state").asString)
        File(app.getExternalFilesDir(null),"team.txt").writeText("물음 ${VillageMind.count}\n${Town.book.rows}\n")
    }
}
