package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** 말로 고르기: 금액, 학년, 상태를 알아듣는지 */
class MakingTest{
    private val d=StoreData.read(File("src/androidTest/assets/sample-shelf.json").readText())
    @Test fun money(){for((t,n) in listOf("만 원으로 할래" to 10000,"오천원" to 5000,"7,000원" to 7000,"2만5천원" to 25000,"5천" to 5000,"삼만 원" to 30000,"99만원" to 100000,"안녕" to null))assertEquals(t,n,wonIn(t))}
    @Test fun grade(){for((t,c) in listOf("고1 2학기" to "hm2","중2 1학기 쎈" to "m21","초등학교 5학년" to "e5","공통수학1 책" to "hm1","고등학생 2학년" to "halg","그냥 아무거나" to null))assertEquals(t,c,courseIn(t,d,4)?.code);assertEquals("m32",courseIn("중3이야",d,10)?.code);assertEquals("m31",courseIn("중3이야",d,5)?.code)}
    @Test fun mood(){assertEquals("school",moodIn("시험이 얼마 안 남았어"));assertEquals("type",moodIn("알았는데 자꾸 틀려"));assertEquals("concept",moodIn("개념이 기억 안 나"));assertNull(moodIn("안녕"))}
    @Test fun everyCoachHasAFace(){coaches.forEach{assertTrue(it.id,whoOf(it).name.isNotEmpty())}}
    @Test fun gradeWord(){assertEquals("중" to 2,gradeOf("중2"));assertEquals("초" to 6,gradeOf("초6"));assertNull(gradeOf("고5"));assertNull(gradeOf(""))}
    @Test fun courses(){assertEquals("m21",coursesOf("중2","math",4)[0]);assertEquals("m22",coursesOf("중2","math",10)[0]);assertEquals("hm1",coursesOf("고1","math",4)[0]);assertTrue("heng" in coursesOf("고2","eng",4));assertTrue(coursesOf("","math",4).isEmpty())}
    @Test fun subjects(){val m=subjectsOf(d,"중2");assertTrue(m.containsAll(listOf("kor","math","eng","soc","sci")));assertEquals("math6",artOf("math","중2"));assertEquals("math0",artOf("math","초1"));assertEquals("sci10",artOf("sci","고3"))
        for(g in listOf("초1","초4","중2","고1","고3"))subjectsOf(d,g).forEach{s->assertTrue("$g $s",File("src/main/assets/sub/${artOf(s,g)}.webp").exists())}}
    @Test fun hints(){hintsIn("한빛중 2학년",d).let{assertEquals("중2",it["grade"]);assertEquals("한빛중",it["school"])};assertEquals("eng",hintsIn("영어 할래",d)["subject"]);assertEquals("school",hintsIn("시험이 코앞이야",d)["mood"]);assertTrue(hintsIn("안녕",d).isEmpty())}
    @Test fun guide(){assertEquals("math",Guide.read("네. {\"subject\":\"math\",\"say\":\"수학이지?\"}")!!["subject"]);assertNull(Guide.read("그냥 글"));assertTrue(Guide.system(d).startsWith("SSAM_GUIDE"))}
    @Test fun problemNumber(){assertEquals("3",numberOf("3. 넓이가 25인"));assertEquals("12",numberOf("012. 다음"));assertEquals("29",numberIn(listOf("(2020년) 29. 숫자 3, 3, 4","30. 숫자 1"),0));assertEquals("",numberIn(listOf("3. 숫자","30. 숫자"),0));assertEquals("5",answerIn("답은 5예요"));assertEquals("③",answerIn("③"));assertNull(answerIn("2개"));assertNull(answerIn("답을 모르겠어"));assertEquals("확률과 통계",shortName("확 - 통 기출문제.pdf"));assertEquals("",numberOf("다음을 구하시오"))}
    @Test fun choices(){assertEquals("3번",answerIn("3번"));assertEquals("② 10",answerIn("② 10"));assertNull(answerIn("12개"));assertNull(answerIn("3번 다시 볼래?"))
        val src="root = Col([q,r])\nq = Text(\"몇 개?\")\n\$a = null\nr = RadioGroup(\$a, [\"2개\", \"3개\"])"
        assertEquals(listOf("3개"),pickedIn(src,"{\"values\":{\"\$a\":\"3개\"}}"));assertTrue(pickedIn(src,null).isEmpty());assertTrue(pickedIn(src+"\nb = Button(\"보내기\")","{\"a\":\"3개\"}").isEmpty())}
}
