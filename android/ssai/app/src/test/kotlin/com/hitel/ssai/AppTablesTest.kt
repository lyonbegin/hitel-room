package com.hitel.ssai

import java.io.File
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** The skill tables of the other apps, and requests that need a place. */
class AppTablesTest {
    private val all=File("src/main/assets/manuals").listFiles()!!.filter{it.name.endsWith(".json")}.map{AppManuals.read(it.readText())?:error(it.name)}
    private fun of(app:String)=all.first{it.app==app}
    private val place=mapOf("from_lat" to "35.115100","from_lng" to "129.041400","to_lat" to "35.158700","to_lng" to "129.160400")
    private fun copied(m:Manual,a:PhoneAsk,no:Int)=com.google.gson.Gson().toJson(mapOf("plan" to listOf(mapOf("skill" to no,"do" to m.skill(no)!!.moves(a.values).map{it.line(a.values)}))))

    @Test fun everyTableCanBeReadWrittenAndCompared() {
        assertTrue(all.size>=16);assertEquals(all.size,all.map{it.pkg}.distinct().size)
        all.forEach{m->
            assertEquals(m.app,m.skills.size,m.skills.map{it.no}.distinct().size)
            assertTrue(m.app,m.kinds.keys.all{k->m.skills.any{it.kind==k}})
            m.skills.forEach{s->
                val name=m.app+" "+s.name
                assertTrue(name,s.kind in m.kinds&&s.steps.isNotEmpty()&&(s.needs+s.unless).all{it in PhoneTool.fields})
                val a=PhoneAsk(m.app,s.kind,s.name,s.needs.associateWith{"값$it"}+place)
                val p=ManualPlan.read(copied(m,a,s.no),m,a);assertEquals(name,"",p.error)
                // Everything a skill fills in is asked for, or found by the phone.
                s.moves(a.values).forEach{x->(listOf(x.text)+x.labels.orEmpty()).flatMap{AppTalk.slots(it)}.forEach{k->assertTrue("$name $k",k in s.needs||k.substringBefore('_') in s.needs&&k in place)}}
                p.steps.filter{it.kind=="link"}.forEach{assertTrue(name,Regex("[a-zA-Z][a-zA-Z0-9+.-]*://.+").matches(AppTalk.fill(it.text,a.values.mapValues{v->AppRunner.encode(v.value)})))}
            }
        }
    }
    @Test fun withoutAStartTheTripBeginsHere() {
        val m=of("카카오 T")
        fun able(v:Map<String,String>)=ManualPlan.choices(m,PhoneAsk(m.app,"택시부르기","택시",v)).filter{it.fits(v)}.map{it.name}
        assertEquals(1,able(mapOf("to" to "부산역")).size);assertTrue(able(mapOf("to" to "부산역"))[0].startsWith("지금"))
        assertEquals(1,able(mapOf("to" to "부산역","from" to "해운대역")).size);assertTrue(able(mapOf("to" to "부산역","from" to "해운대역"))[0].startsWith("출발지"))
        assertEquals(listOf("도착지"),ManualPlan.missing(m,PhoneAsk(m.app,"택시부르기","택시",emptyMap())))
        assertEquals(listOf("from","to"),PlaceTalk.wanted(ManualPlan.choices(m,PhoneAsk(m.app,"택시부르기","택시",emptyMap()))))
        assertTrue(PlaceTalk.wanted(ManualPlan.choices(of("네이버"),PhoneAsk("네이버","검색","날씨",emptyMap()))).isEmpty())
    }
    @Test fun aRoomIsLookedForWhereTheOwnerSaid() {
        val m=of("다방");val s=m.skills.first{"원룸" in it.name&&"월세" in it.name};val v=mapOf("to" to "서면")+place
        val o=com.google.gson.JsonParser.parseString(java.net.URLDecoder.decode(AppTalk.fill(s.steps[0].text,v).substringAfter("data="),"UTF-8")).asJsonObject
        val at=o.getAsJsonObject("data").getAsJsonObject("map_v2");assertEquals(35.1587,at.getAsJsonObject("location").get("lat").asDouble,1e-6);assertEquals(129.1604,at.getAsJsonObject("location").get("lng").asDouble,1e-6)
        assertEquals("MONTHLY_RENT",at.getAsJsonObject("filters").getAsJsonArray("selling_type_list")[0].asString)
        // Every skill that asks for a place to look around in really uses it.
        all.forEach{t->t.skills.filter{"to" in it.needs}.forEach{k->assertTrue(t.app+" "+k.name,k.steps.any{"{to_lat}" in it.text&&"{to_lng}" in it.text})}}
    }
    @Test fun nobodyButTheOwnerCallsATaxiOrPays() {
        listOf("카카오 T" to "택시부르기","Uber" to "택시부르기","카카오 T" to "대리운전","배달의민족" to "장바구니","토스" to "송금","똑닥" to "접수예약","당근" to "채팅").forEach{(app,kind)->
            of(app).skills.filter{it.kind==kind&&Regex("부르기|앞까지|화면까지|열기|써 두기").containsMatchIn(it.name)}.also{assertTrue(app,it.isNotEmpty())}.forEach{assertEquals(it.name,"hand",it.steps.last().go)}
        }
    }
    @Test fun coordinatesAreWrittenTheSameInEveryLanguage() {
        val old=Locale.getDefault()
        try{Locale.setDefault(Locale.GERMANY);assertEquals(mapOf("to_lat" to "35.115000","to_lng" to "129.041000"),PlaceTalk.values("to",Place("","",35.115,129.041)))}finally{Locale.setDefault(old)}
        assertTrue(PlaceTalk.isHere("현재 위치")&&PlaceTalk.isHere("여기")&&!PlaceTalk.isHere("여기저기 카페"))
        val a=Place("부산역","부산 동구 중앙대로 206",35.1151,129.0414);assertEquals(1,PlaceTalk.apart(listOf(a,a.copy(lat=35.1155))).size);assertEquals(2,PlaceTalk.apart(listOf(a,a.copy(lat=37.55))).size)
        assertEquals("부산역 (부산 동구 중앙대로 206)",PlaceTalk.line(a))
    }
    /** A screen without names, as web pages and server-made lists are. */
    private class Plain(val pages:List<List<String>>):Hands {
        var at=0;var opened="";var clock=0L;var shown=false;val tapped=mutableListOf<String>()
        override suspend fun screen()=Screen("com.kakao.taxi",if(!shown)emptyList() else pages[at].mapIndexed{i,t->UiNode(i,t,tap=true)}+UiNode(99,"",cls=".ScrollView",scroll=true))
        override suspend fun open(app:String):String?{shown=true;return app}
        override suspend fun link(url:String,app:String):Boolean{opened=url;shown=true;return true}
        override suspend fun search(text:String,app:String)=false
        override suspend fun shortcut(id:String,app:String)=false
        override suspend fun tap(node:UiNode,long:Boolean):Boolean{tapped.add(node.label);return true}
        override suspend fun type(node:UiNode,text:String)=true
        override suspend fun enter()=true
        override suspend fun scroll(node:UiNode?,direction:String)=false
        override suspend fun back(){}
        override suspend fun home(){}
        override suspend fun confirm(question:String)=false
        override fun blocked()=""
        override fun progress(text:String,replay:Boolean){}
        override suspend fun pause(ms:Long){clock+=ms}
        override fun now()=clock
    }
    @Test fun aTaxiIsPreparedReadAndLeftToTheOwner()=runBlocking {
        val m=of("카카오 T");val a=PhoneAsk(m.app,"택시부르기","부산역까지 택시",mapOf("from" to "해운대역","to" to "부산역")+place);val no=m.skills.first{it.kind=="택시부르기"&&"from" in it.needs}.no
        val h=Plain(listOf(listOf("일반 호출 12,300원","블루 14,500원","벤티 19,000원","호출하기","도착까지 약 25분 걸려요")))
        val r=AppRunner(h,Brain{_,_->fail();""}).follow(a.job(m.pkg).copy(values=a.values),ManualPlan.read(copied(m,a,no),m,a),m)
        assertEquals(JobStatus.HANDOVER,r.status);assertTrue(r.text,r.text.contains("블루 14,500원")&&r.text.contains("호출하기"));assertTrue(h.tapped.isEmpty())
        assertTrue(h.opened,h.opened.contains("dest_lat=35.158700")&&h.opened.contains("dest_name=%EB%B6%80%EC%82%B0%EC%97%AD"))
    }
    @Test fun theModelDoesNotSeeCoordinatesAsValues() {
        val m=of("Uber");val a=PhoneAsk(m.app,"택시요금","부산역까지 요금",mapOf("to" to "부산역")+place)
        val q=ManualPlan.question(m,a);assertTrue(q.contains("값: 도착지=부산역\n"));assertEquals(ManualPlan.shape(m,a),ManualPlan.shape(m,a.copy(values=mapOf("to" to "부산역"))))
    }
}
