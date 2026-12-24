package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test

class ExamsTest {
    @Test fun sameSchoolByEitherName(){assertEquals(schoolKey("한빛고"),schoolKey("한빛고등학교"));assertEquals(schoolKey("한빛중"),schoolKey("한빛 중학교"));assertNotEquals(schoolKey("한빛고"),schoolKey("한빛중"))}
    @Test fun namesReadWell(){
        val p=ExamPaper(no="1",school="한빛고",grade="2",term="1",kind="중간",subject="수학",year=2025,questions=25)
        assertEquals("2025년 1학기 중간",p.time);assertEquals("2학년 · 수학 · 25문항",p.about);assertEquals("이름",ExamPaper(title="이름").time);assertEquals("고2",ExamPaper(grade="고2").about)
    }
}
