package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class SheetTest {
    private val raw="""```json
{"items":[{"no":"1","text":"1. 1이 적힌 카드가 1장, 2가 적힌 카드가 2장 있다. 확률은?","choices":["① 2/9","② 5/12"],"fig":null},
{"no":"2","text":"일차함수 f(x)=ax+b가 다음 <조건>을 모두 만족시킬 때 a²+b²의 값은?\n(가) 그래프가 만난다.","choices":[],"fig":null},
{"no":"3","text":"세 변의 길이가 5, 6, 7인 삼각형","choices":["① 29"],"fig":[600,850,900,980]}]}
```"""
    @Test fun aPageBecomesProblemsInOrder(){
        val x=Sheets.read(raw)!!
        assertEquals(listOf("1번","2번","3번"),x.map{it.name})
        assertEquals("1이 적힌 카드가 1장, 2가 적힌 카드가 2장 있다. 확률은?\n① 2/9\n② 5/12",x[0].text)
        assertNull(x[0].fig);assertEquals(.6f,x[2].fig!![0],.001f)
    }
    @Test fun anEmptyPageIsNotAnError(){assertEquals(0,Sheets.read("{\"items\":[]}")!!.size);assertNull(Sheets.read("읽지 못했어요"))}
    @Test fun problemsFindTheirPlaceOnThePage(){
        val x=Sheets.read(raw)!!
        val rows=listOf("수 학 수험번호 성 명","1. 선택형 문제 1~7의 답을 쓰시오","1. 1이 적힌 카드가 1장, 2가","적힌 카드가 2장 있다.","2. 일차함수 f(x)=ax+b가 다음","3. 세 변의 길이가 5, 6, 7인")
        assertEquals(listOf(2..3,4..4,5..5),Sheets.spots(rows,x))
        // 한 덩어리로 뽑힌 쪽에서는 문제마다 따로 자리를 받는다
        assertEquals(listOf(1000..1000,1001..1001,1002..1002),Sheets.spots(listOf("수 학 1. 1이 적힌 2. 일차함수"),x))
    }
    @Test fun everyTeacherAsksFirst(){assertTrue(coaches.all{it.lead})}
}
