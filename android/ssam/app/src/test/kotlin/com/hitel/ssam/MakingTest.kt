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
}
