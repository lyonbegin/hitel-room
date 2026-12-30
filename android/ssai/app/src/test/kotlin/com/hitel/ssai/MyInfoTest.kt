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
    @Test fun `everything can be said at once in any order`() {
        val full=mapOf(MyInfo.Item.NAME to "김형남",MyInfo.Item.BIRTH to "900101-1",MyInfo.Item.CARRIER to "KT",MyInfo.Item.PHONE to "01012345678",MyInfo.Item.EMAIL to "a.b@c.kr")
        for(x in listOf("김형남 900101-1 KT 010-1234-5678 a.b@c.kr","이름은 김형남이고 1990년 1월 1일 남자, 통신사는 KT, 번호는 01012345678, 메일은 a.b@c.kr 입니다","a.b@c.kr, 010 1234 5678, 케이티, 19900101 남자, 김형남입니다"))
            assertEquals(x,full,MyInfo.all(x,MyInfo.Item.NAME).toSortedMap().toMap())
        assertEquals(mapOf(MyInfo.Item.CARRIER to "KT 알뜰폰",MyInfo.Item.PHONE to "01012345678"),MyInfo.all("KT 알뜰폰이고 번호는 010-1234-5678이에요",MyInfo.Item.CARRIER).toSortedMap().toMap())
        assertEquals(mapOf(MyInfo.Item.NAME to "Anna Lee",MyInfo.Item.PHONE to "01012345678"),MyInfo.all("Anna Lee, 010-1234-5678",MyInfo.Item.NAME).toSortedMap().toMap())
        assertTrue(MyInfo.all("알바천국은 어떤 앱이야",MyInfo.Item.PHONE).isEmpty())
    }
    @Test fun `the card is filled one by one and nothing of it stays in the conversation`() {
        var info:String?=MyInfoTalk.begin(MyInfo().missing,"토스");var now=MyInfo();val said=mutableListOf<String>()
        for(a in listOf("홍길동","900101","900101-1","네","010-1234-5678","없어요")){
            val x=MyInfoTalk.answer(info!!,a,now,true){if(it==MyInfo.Item.CARRIER)"KT" else ""}!!;info=x.info;now=x.now;said+=x.said+x.reply.replace("900101-1","")
        }
        assertEquals("confirm|토스",info);assertEquals(MyInfo("홍길동","900101","1","KT","01012345678","",asked=true),now)
        for(w in listOf("홍길동","900101","1234"))assertFalse(w,said.any{w in it})
        // Before it is confirmed anything can still be corrected; a question goes to the AI.
        val fix=MyInfoTalk.answer(info!!,"번호는 010-9999-8888이야",now,true){""}!!;assertEquals("01099998888",fix.now.phone);assertEquals("confirm|토스",fix.info)
        assertEquals(info,MyInfoTalk.answer(info,"네",now,true){""}!!.info);assertFalse(MyInfoTalk.answer(info,"네",now,true){""}!!.now.confirmed)
        assertNull(MyInfoTalk.answer(info,"오늘 날씨 알려줘",now,true){""});assertNull(MyInfoTalk.answer("NAME|토스","왜 필요해?",MyInfo(),true){""})
        val once=MyInfoTalk.answer(MyInfoTalk.begin(MyInfo().missing,"토스"),"김형남 900101-1 KT 010-1234-5678 a.b@c.kr",MyInfo(),true){""}!!
        assertEquals("confirm|토스",once.info);assertTrue(once.now.missing.isEmpty())
        val two=MyInfoTalk.answer(MyInfoTalk.begin(MyInfo().missing,"토스"),"김형남이고 KT예요",MyInfo(),true){""}!!;assertEquals("BIRTH,PHONE,EMAIL|토스",two.info)
        val one=MyInfoTalk.answer(MyInfoTalk.begin(listOf(MyInfo.Item.CARRIER)),"SKT",me,true){""}!!
        assertNull(one.info);assertEquals("SKT",one.now.carrier);assertTrue(one.now.confirmed)
        val end=MyInfoTalk.answer("NAME,BIRTH|토스","그만할래",MyInfo(),true){""}!!;assertNull(end.info);assertTrue(end.now.asked)
        val out=MyInfoTool.output("됨",me);for(w in listOf("홍길동","900101","0101234","a.b@c"))assertFalse(w in out)
    }
    @Test fun `only what is certain goes into a box`() {
        // Toss: six digits, then the first of the rest.
        assertEquals(listOf("900101","1"),known(n("주민등록번호"),n("",id="a:id/rrn1",edit=true),n("",id="a:id/rrn2",edit=true,secret=true)))
        // Karrot: date and sex in two boxes; the first says so.
        assertEquals(listOf("900101","1"),known(n("생년월일/성별"),n("",edit=true,hint="생년월일 6자리"),n("",edit=true,secret=true)))
        assertEquals(listOf("900101","1","홍길동","01012345678"),known(n("생년월일/성별을 입력해 주세요"),n("",tap=true),n("",edit=true),n("",tap=true),n("",edit=true),n("이름"),n("",edit=true),n("휴대폰 번호"),n("",edit=true)))
        val done=s(n("생년월일/성별을 입력해 주세요"),n("900101",edit=true,filled=true),n("1",edit=true,filled=true),n("이름"),n("홍길동",edit=true,filled=true),n("다음",tap=true))
        assertEquals("단추 다음",StartTalk.guess(done,true,true)!!.name)
        assertEquals("900101",known(n("생년월일/성별을 입력해 주세요"),n("",edit=true),n("생년월일"),n("",edit=true)).first())
        val sheet=s(n("모두 동의\n아래의 필수 및 선택 항목에 모두 동의합니다. (선택 항목을 포함하며, 선택 항목은 동의하지 않아도 서비스 이용이 가능합니다.)",tap=true),n("(필수) 서비스 이용 약관",tap=true),n("(선택) 광고성 정보 수신 동의",tap=true),n("확인",tap=true))
        fun box(l:String)=UiNode(++no,l,cls=".CheckBox",tap=true)
        assertEquals(listOf("(필수) 서비스 이용 약관 보기"),StartTalk.required(s(n("모두 동의"),box("모두 동의 아래의 필수 및 선택 항목에 모두 동의합니다."),n("(필수) 서비스 이용 약관"),n("서비스 이용 약관 보기",tap=true),box("(필수) 서비스 이용 약관 보기"),n("(선택) 광고성 정보 수신 동의"),box("(선택) 광고성 정보 수신 동의 보기"))).map{it.label})
        assertEquals("약관",StartTalk.guess(sheet,true,false)!!.name);assertEquals("단추 확인",StartTalk.guess(sheet,true,true)!!.name)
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
        assertEquals("남자",StartTalk.sex(s(*form),me)!!.first.label);assertEquals("여자",StartTalk.sex(s(*form),me.copy(back="4"))!!.first.label);assertNull(StartTalk.sex(s(n("남자",tap=true),n("여자",tap=true)),me))
    }
    @Test fun `a closed list with the wrong company is opened before the code is asked for`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        val mine=me.copy(carrier="KT");var clock=0L;var shown="SKT";var list=false;var sent=0;var shut=false;val put=HashMap<String,String>()
        fun box(k:String,id:String)=UiNode(k.hashCode(),put[k]?:"",id,tap=true,edit=true,hint=k,filled=k in put)
        val stage=object:StartStage {
            override suspend fun screen()=if(clock>120_000)Screen("x",listOf(UiNode(1,"내 홈"))) else if(list)Screen("com.kakao.talk",MyInfo.carriers.mapIndexed{i,c->UiNode(i,c,"android:id/text1",tap=true,checked=c==shown)})
                else if(sent>0&&!shut)Screen("com.kakao.talk",listOf(UiNode(1,"사용자 정보가 일치하지 않습니다. 입력 정보를 다시 확인해 주세요. (1/5)"),UiNode(2,"확인",tap=true)))
                else Screen("com.kakao.talk",listOf(box("이름","tfName"),UiNode(5,shown,"selectNation",tap=true),box("휴대폰 번호","tfPhone"),UiNode(9,if(sent>0)"인증 요청" else "인증요청",tap=true)))
            private fun hit(n:UiNode):Boolean{if(n.id=="selectNation")list=true else if(list){shown=n.label;list=false} else if("요청" in n.label)sent++ else if(n.label=="확인")shut=true;return true}
            override suspend fun tap(node:UiNode)=hit(node);override suspend fun touch(node:UiNode)=hit(node)
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=null
            override suspend fun away(words:String,back:String){};override suspend fun move(m:SkillMove,pkg:String)=true
            override suspend fun fill(node:UiNode,text:String):Boolean{put[node.hint]=text;return true}
            override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
        }
        val r=StartGuide(stage,t,me=mine).run()
        assertEquals("KT",shown);assertEquals(r.trail.toString(),1,sent);assertTrue(r.trail.indexOf("통신사 목록 열기") in 0 until r.trail.indexOf("번호 받기"));assertTrue("본인확인 안 맞음" in r.trail)
    }
    @Test fun `once the details are confirmed nothing is asked and the last button is pressed`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        suspend fun go(pay:Boolean,who:MyInfo):Triple<List<String>,Int,StartResult>{
            var clock=0L;var page=0;var on=false;val hit=mutableListOf<String>();var asked=0
            val stage=object:StartStage {
                override suspend fun screen()=if(clock>90_000||page>1)Screen("x",listOf(UiNode(1,"내 홈"))) else if(page==0)Screen("x",listOf(UiNode(1,"모두 동의",tap=true,checked=false),UiNode(2,"[필수] 이용약관","x:id/a",tap=true,checked=on),UiNode(3,"[선택] 광고 수신","x:id/b",tap=true,checked=false),UiNode(4,"동의","x:id/ok",tap=true)))
                    else Screen("x",listOf(UiNode(1,"홍길동",edit=true,filled=true,hint="이름"),UiNode(2,"주민등록번호"),UiNode(3,"900101",edit=true,filled=true,hint="주민등록번호 앞 6자리"),UiNode(4,"1",edit=true,filled=true),UiNode(5,if(pay)"결제하기" else "안내"),UiNode(6,"가입하기","x:id/join",tap=true)))
                override suspend fun tap(node:UiNode):Boolean{hit+=node.label;if(node.n==2)on=true else page++;return true}
                override suspend fun touch(node:UiNode)=tap(node)
                override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
                override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?{asked++;return null}
                override suspend fun scroll()=false
                override suspend fun away(words:String,back:String){};override suspend fun move(m:SkillMove,pkg:String)=true
                override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
            }
            val r=StartGuide(stage,t,me=who).run();return Triple(hit,asked,r)
        }
        val a=go(false,me);assertEquals(listOf("[필수] 이용약관","동의","가입하기"),a.first);assertEquals(0,a.second)
        assertEquals(listOf("[필수] 이용약관","동의"),go(true,me).first);assertEquals(1,go(false,me.copy(confirmed=false)).second)
    }
    @Test fun `a page without the phone company is not read to the end yet`() {
        val f=arrayOf(n("이름",edit=true,hint="이름"),n("주민등록번호 앞 6자리",edit=true,hint="주민등록번호 앞 6자리"),n("휴대폰 번호",edit=true,hint="휴대폰 번호"))
        assertTrue(StartTalk.halfRead(s(*f)));assertFalse(StartTalk.halfRead(s(n("SKT",tap=true),*f)));assertEquals("selectNation",StartTalk.otherCarrier(s(n("",id="selectNation",tap=true),*f),me)!!.id)
    }
    @Test fun `a web page that stays empty is left and entered again`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        var clock=0L;var inside=false;var backs=0;var goes=0;val web=UiNode(9,"본인인증",cls=".WebView")
        val stage=object:StartStage {
            override suspend fun screen()=if(goes>1||clock>200_000)Screen("x",listOf(UiNode(1,"내 홈"))) else if(inside)Screen("com.kakao.talk",listOf(web)) else Screen("com.kakao.talk",listOf(web,UiNode(1,"추가 정보를 입력해 주세요"),UiNode(2,"계속하기",tap=true)))
            override suspend fun tap(node:UiNode)=touch(node);override suspend fun touch(node:UiNode):Boolean{goes++;inside=true;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=null
            override suspend fun wake()=true
            override suspend fun away(words:String,back:String){};override suspend fun move(m:SkillMove,pkg:String):Boolean{if(m.go=="back"){backs++;inside=false};return true}
            override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
        }
        assertEquals("됨",StartGuide(stage,t,me=me).run().status);assertEquals(1 to 2,backs to goes)
    }
    @Test fun `an address of another Kakao account leads to the mobile number`()=runBlocking {
        val k=StartKey(labels=listOf("카카오로 회원가입"))
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done"),StartScene("카카오로 시작",listOf(k),"ask",say="카카오로 시작할까요?",key=k)))
        var clock=0L;var at=0;val hit=mutableListOf<String>()
        val stage=object:StartStage {
            override suspend fun screen()=when{at==2||clock>300_000->Screen("x",listOf(UiNode(1,"내 홈")));at==1->Screen("com.kakao.talk",listOf(UiNode(1,"a.b@c.kr",edit=true,filled=true,hint="이메일 입력"),UiNode(2,"이미 카카오계정에 사용 중인 이메일입니다."),UiNode(3,"인증요청",tap=true)));else->Screen("x",listOf(UiNode(1,"카카오로 회원가입",tap=true),UiNode(2,"휴대폰번호로 회원가입",tap=true)))}
            override suspend fun tap(node:UiNode):Boolean{hit+=node.label;if(at==0)at=node.n;return true}
            override suspend fun touch(node:UiNode)=tap(node)
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=null
            override fun installed(pkg:String)=true
            override suspend fun away(words:String,back:String){};override suspend fun move(m:SkillMove,pkg:String):Boolean{if(m.go=="back"&&at==1)at=0;return true}
            override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
        }
        val r=StartGuide(stage,t,me=me).run()
        assertEquals("됨",r.status);assertEquals(r.trail.toString(),"휴대폰번호로 회원가입",hit.last());assertEquals("카카오로 회원가입",hit.first())
    }
    @Test fun `a filled page without a button goes on with the keyboard, a bare notice is closed`()=runBlocking {
        val t=StartTable("앱","x",scenes=listOf(StartScene("홈",listOf(StartKey(labels=listOf("내 홈"))),"done")))
        var clock=0L;var page=0
        val stage=object:StartStage {
            override suspend fun screen()=if(page==2)Screen("x",listOf(UiNode(1,"내 홈"))) else if(page==1)Screen("x",listOf(UiNode(1,"아이콘이 변경되었어요."),UiNode(2,"확인","x:id/ok",tap=true))) else Screen("x",listOf(UiNode(1,"닫기",tap=true),UiNode(2,"이름을 입력해주세요"),UiNode(3,"홍길동",edit=true,filled=true,tap=true)))
            override suspend fun tap(node:UiNode):Boolean{if(node.label=="확인")page=2;return true}
            override suspend fun touch(node:UiNode)=tap(node)
            override suspend fun enter():Boolean{page=1;return true}
            override suspend fun tell(words:String,at:UiNode?,loud:Boolean){}
            override suspend fun choose(words:String,no:String,yes:String,at:UiNode?):Boolean?=null
            override suspend fun away(words:String,back:String){};override suspend fun move(m:SkillMove,pkg:String)=true
            override fun blocked()="";override suspend fun pause(ms:Long){clock+=ms};override fun now()=clock
        }
        val r=StartGuide(stage,t,me=me).run();assertEquals("됨",r.status);assertEquals(listOf("글쇠로 다음","이어 가기"),r.trail)
        assertEquals("단추 가입 완료하기",StartTalk.guess(s(n("a.b@c.kr",edit=true,filled=true,hint="이메일"),n("가입 완료하기",tap=true)),true,true)!!.name)
    }
    @Test fun `the nearest place is chosen, and the AI may not press what costs`() {
        val s=s(n("지금 있는 동네"),n("발산제1동",tap=true),n("내발산동",tap=true),n("동, 읍, 면으로 검색",edit=true,hint="동, 읍, 면으로 검색"))
        assertEquals("발산제1동",StartTalk.guess(s,true,false)!!.at!!.label)
        val old=s(n("어떤 계정으로 로그인할까요?"),n("010-9999-8888\n2026.09.03 가입",tap=true),n("010-1234-5678\n2022.08.26 가입",tap=true),n("새 계정 만들기",tap=true))
        assertEquals("010-1234-5678",StartTalk.guess(old,true,false,"01012345678")!!.at!!.head)
        assertFalse(StartTalk.safe(s(n("사용했던 닉네임을 골라주세요"),n("김밍",tap=true)),"김밍"));assertFalse(StartTalk.safe(s,"위로 이동"))
        assertEquals("확인",StartTalk.guess(s(n("문자로 받은\n인증번호 6자리를 알려주세요"),n("2"),n("6"),n("0"),n("1"),n("0"),n("3"),n("문자가 안 오나요?",tap=true),n("확인",tap=true)),true,true)!!.at!!.label)
        assertNotNull(StartTalk.advert(s(n("7일간 보지 않기",tap=true),n("Close Button",tap=true))))
        assertTrue(StartTalk.safe(s,"30초 만에 인증하기"));assertFalse(StartTalk.safe(s,"결제하기"));assertFalse(StartTalk.safe(s(n("월 4,900원")),"시작하기"))
    }
    @Test fun `two tabs are not the name of the box under them`() {
        assertEquals(listOf(null),known(n("이메일"),n("",tap=true),n("휴대폰번호"),n("휴대폰번호"),n("",edit=true)))
        assertEquals(listOf("a.b@c.kr","01012345678"),known(n("이메일"),n("",edit=true),n("휴대폰번호"),n("",edit=true)))
    }
    @Test fun `the code is found in a message`() {
        assertEquals("482913",CodeTalk.code("[알바몬] 인증번호 [482913]를 입력해 주세요."));assertEquals("0417",CodeTalk.code("[Web발신] 캐치테이블 인증번호는 0417 입니다. 문의 1588-1234"))
        assertEquals("553201",CodeTalk.code("[카카오] 인증번호: 553201 타인에게 알려주지 마세요 2026"))
        assertEquals("",CodeTalk.code("[국민카드] 결제 인증번호 123456"));assertEquals("",CodeTalk.code("내일 1830에 만나"));assertEquals("",CodeTalk.code("택배가 010-1234-5678로"))
        assertTrue(CodeTalk.asks("카카오톡 본인인증 요청이 왔습니다"));assertFalse(CodeTalk.asks("(광고) 본인인증하고 쿠폰 받기"))
        assertEquals("600485",CodeTalk.code("[Web발신]\r\n캐치테이블 본인확인 인증번호: [600485]"))
        // CatchTable: the pale words are given as if they had been typed, and a clock runs beside the box.
        fun page(clock:String)=s(n("인증번호"),n("6자리 숫자",edit=true,filled=true),n(clock),n("다시 받기",tap=true),n("입력 완료",tap=true))
        assertEquals(1,StartTalk.codeBoxes(page("1:55"),6).size);assertEquals(StartTalk.still(page("1:55")),StartTalk.still(page("1:54")))
        assertEquals(0,StartTalk.codeBoxes(s(n("인증번호"),n("600485",edit=true,filled=true,hint="6자리 숫자")),6).size)
        // Albamon: the box has no name at all, only a clock and "send again".
        val mon=s(n("휴대폰 번호를"),n("인증해 주세요"),n("010-1234-5678",edit=true,filled=true),n("재전송",tap=true),n("",edit=true),n("3:35"),n("입력완료",tap=true))
        assertEquals(listOf(StartTalk.Field.PHONE,StartTalk.Field.CODE),mon.nodes.filter{it.edit}.map{StartTalk.field(mon,it)});assertEquals("",StartTalk.codeBoxes(mon,6).single().label)
        assertEquals("699574",CodeTalk.code("[Web발신]\r\n[699574] 알바몬 휴대폰 인증번호 입니다."))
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
