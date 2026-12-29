package com.hitel.ssai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MyInfoTest {
    private val I=MyInfo.Item.entries
    private val me=MyInfo("홍길동","900101","1","KT 알뜰폰","01012345678","a.b@c.kr",confirmed=true,asked=true)
    private var no=0
    private fun n(label:String="",id:String="",tap:Boolean=false,edit:Boolean=false,checked:Boolean?=null,secret:Boolean=false,filled:Boolean=false,hint:String="")=
        UiNode(++no,label,id,tap=tap,edit=edit,checked=checked,secret=secret,filled=filled,hint=hint)
    private fun s(vararg v:UiNode)=Screen("x",v.toList())
    private fun known(vararg v:UiNode)=s(*v).let{x->x.nodes.filter{it.edit}.map{StartTalk.known(x,it,me)}}

    @Test fun `answers are read the way people write them`() {
        fun r(i:MyInfo.Item,t:String)=MyInfo.read(i,t)
        assertEquals("홍길동",r(MyInfo.Item.NAME,"제 이름은 홍길동입니다."));assertEquals("Anna Lee",r(MyInfo.Item.NAME,"Anna Lee"));assertNull(r(MyInfo.Item.NAME,"010-1234"))
        for(t in listOf("900101-1","9001011","19900101 남자","1990년 1월 1일 남자예요","900101 남","900101-1234567"))assertEquals(t,"900101-1",r(MyInfo.Item.BIRTH,t))
        assertEquals("051231-4",r(MyInfo.Item.BIRTH,"2005년 12월 31일 여자"));assertEquals("880203-6",r(MyInfo.Item.BIRTH,"880203-6"))
        for(t in listOf("900101","991301-1","19900101"))assertNull(t,r(MyInfo.Item.BIRTH,t))
        assertEquals(listOf("SKT","KT","LG U+","SKT 알뜰폰","KT 알뜰폰","LG U+ 알뜰폰",null),listOf("SK텔레콤","kt","엘지유플러스","SKT 알뜰폰","케이티 알뜰폰이요","LG U+ 알뜰폰","모토로라").map{r(MyInfo.Item.CARRIER,it)})
        assertEquals("01042829463",r(MyInfo.Item.PHONE,"+82 10-4282-9463"));assertNull(r(MyInfo.Item.PHONE,"02-123-4567"))
        assertEquals("a.b@c.co.kr",r(MyInfo.Item.EMAIL,"제 메일은 a.b@c.co.kr 이에요"))
        assertEquals("1990년 1월 1일 · 남자 (900101-1)",me.shown(MyInfo.Item.BIRTH));assertEquals("19900101",me.birth8)
        for(c in MyInfo.carriers)assertEquals(c,MyInfo.carrier(c))
    }
    @Test fun `everything is asked once and nothing of it stays in the conversation`() {
        var info:String?=MyInfoTalk.begin(MyInfo().missing,"토스");var now=MyInfo();val said=mutableListOf<String>()
        for(a in listOf("홍길동","900101","900101-1","네","010-1234-5678","없어요")){
            val x=MyInfoTalk.answer(info!!,a,now,true){if(it==MyInfo.Item.CARRIER)"KT" else ""};info=x.info;now=x.now;said+=x.said
        }
        assertEquals("confirm|토스",info);assertEquals(MyInfo("홍길동","900101","1","KT","01012345678","",asked=true),now)
        for(w in listOf("홍길동","900101","1234"))assertFalse(w,said.any{w in it})
        val one=MyInfoTalk.answer(MyInfoTalk.begin(listOf(MyInfo.Item.CARRIER)),"SKT",me,true){""}
        assertNull(one.info);assertEquals("SKT",one.now.carrier);assertTrue(one.now.confirmed)
        val end=MyInfoTalk.answer("NAME,BIRTH|토스","그만할래",MyInfo(),true){""};assertNull(end.info);assertTrue(end.now.asked)
        val out=MyInfoTool.output("됨",me);for(w in listOf("홍길동","900101","0101234","a.b@c"))assertFalse(w in out)
    }
    @Test fun `only what is certain goes into a box`() {
        // Toss: six digits, then the first of the rest.
        assertEquals(listOf("900101","1"),known(n("주민등록번호"),n("",id="a:id/rrn1",edit=true),n("",id="a:id/rrn2",edit=true,secret=true)))
        // Karrot: date and sex in two boxes; the first says so.
        assertEquals(listOf("900101","1"),known(n("생년월일/성별"),n("",edit=true,hint="생년월일 6자리"),n("",edit=true,secret=true)))
        assertEquals(listOf("홍길동","19900101","a.b@c.kr","01012345678"),known(n("이름",edit=true,hint="이름"),n("생년월일",edit=true,hint="생년월일"),n("이메일",edit=true,hint="이메일"),n("휴대폰",edit=true,hint="휴대폰 ('-' 없이 입력하세요.)")))
        // A date and then a password: the password is the owner's.
        assertEquals(listOf("19900101",null),known(n("생년월일",edit=true,hint="생년월일"),n("비밀번호"),n("",edit=true,secret=true,hint="비밀번호")))
        assertEquals(listOf(null),known(n("주민번호 뒤 7자리",edit=true,secret=true,hint="주민번호 뒤 7자리")))
        assertEquals(listOf(null),known(n("받는 분 이름",edit=true,hint="받는 분 이름")));assertEquals(listOf(null),known(n("추천인 아이디",edit=true,hint="추천인 아이디")))
    }
    @Test fun `the phone company and the sex are chosen`() {
        val all=MyInfo.carriers.map{n(it,tap=true)}.toTypedArray()
        assertEquals("KT 알뜰폰",StartTalk.carrier(s(*all),me)!!.label);assertEquals("LG U+",StartTalk.carrier(s(*all),me.copy(carrier="LG U+"))!!.label)
        assertEquals("알뜰폰",StartTalk.carrier(s(n("SKT",tap=true),n("KT",tap=true),n("LG U+",tap=true),n("알뜰폰",tap=true)),me)!!.label)
        assertNull(StartTalk.carrier(s(n("KT",tap=true),n("kt 요금제",tap=true)),me))
        val form=arrayOf(n("이름",edit=true,hint="이름"),n("남자",tap=true),n("여자",tap=true))
        assertEquals("남자",StartTalk.sex(s(*form),me)!!.label);assertEquals("여자",StartTalk.sex(s(*form),me.copy(back="4"))!!.label);assertNull(StartTalk.sex(s(n("남자",tap=true),n("여자",tap=true)),me))
    }
    @Test fun `the code is found in a message`() {
        assertEquals("482913",CodeTalk.code("[알바몬] 인증번호 [482913]를 입력해 주세요."));assertEquals("0417",CodeTalk.code("[Web발신] 캐치테이블 인증번호는 0417 입니다. 문의 1588-1234"))
        assertEquals("553201",CodeTalk.code("[카카오] 인증번호: 553201 타인에게 알려주지 마세요 2026"))
        assertEquals("",CodeTalk.code("[국민카드] 결제 인증번호 123456"));assertEquals("",CodeTalk.code("내일 1830에 만나"));assertEquals("",CodeTalk.code("택배가 010-1234-5678로"))
        assertTrue(CodeTalk.asks("카카오톡 본인인증 요청이 왔습니다"));assertFalse(CodeTalk.asks("(광고) 본인인증하고 쿠폰 받기"))
        val six=(1..6).map{n("",edit=true)}.toTypedArray()
        assertEquals(6,StartTalk.codeBoxes(s(n("인증번호를 입력해 주세요"),*six),6).size)
    }
    @Test fun `the guide fills in what it knows and the code when it comes`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        val put=linkedMapOf<Int,String>();val told=mutableListOf<String>();var clock=0L;var used=false
        val stage=object:StartStage {
            override suspend fun screen()=if(clock>60_000)Screen("x",listOf(UiNode(1,"내 홈"))) else Screen("x",listOf(
                UiNode(1,"이름",edit=true,hint="이름",filled=1 in put),UiNode(2,"휴대폰 번호",edit=true,hint="휴대폰 번호",filled=2 in put).let{if(2 in put)it.copy(label=put[2]!!) else it},
                UiNode(3,"인증번호",edit=true,hint="인증번호",filled=3 in put).let{if(3 in put)it.copy(label=put[3]!!) else it},UiNode(4,"확인",tap=true)))
            override suspend fun tap(node:UiNode)=true
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){told+=words}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=null
            override suspend fun away(words:String,back:String){}
            override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun fill(node:UiNode,text:String):Boolean{put[node.n]=text;return true}
            override fun code()=if(clock>20_000&&!used)"482913" to "문자로" else null
            override fun codeUsed(){used=true}
            override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
        }
        val r=StartGuide(stage,t,me=me).run()
        assertEquals("됨",r.status);assertEquals(mapOf(1 to "홍길동",2 to "01012345678",3 to "482913"),put.toMap())
        assertTrue(told.toString(),"문자로 온 인증번호를 넣었어요." in told);assertTrue(told.none{"홍길동" in it||"482913" in it});assertTrue(r.trail.none{"482913" in it||"홍길동" in it})
    }
}
