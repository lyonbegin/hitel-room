package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class SheetTest {
    private val raw="""```json
{"items":[{"no":"1","start":"1. 1이 적힌 카드, 2가 적힌 카드","more":false},{"no":"2","start":"일차함수 f(x)=ax+b가 다음"},{"no":"3번","start":"세 변의 길이가 5, 6, 7인","more":true}]}
```"""
    private val drawn="""[글]
세 변의 길이가 5, 6, 7인 삼각형 [그림: 변 5, 6, 7]
[화면]
root = Col([q, f])
q = Text("**3.** 세 변의 길이가 5, 6, 7인", "md")
f = Svg([Polygon("10,90 190,90 150,20", null, "ink", 1.5)], "0 0 200 100", "삼각형")"""
    @Test fun aPageGivesItsProblemsInOrder(){
        val x=Sheets.read(raw)!!
        assertEquals(listOf("1번","2번","3번"),x.map{it.name});assertEquals("1이 적힌 카드, 2가 적힌 카드",x[0].start);assertTrue(x[2].more)
    }
    @Test fun anEmptyPageIsNotAnError(){assertEquals(0,Sheets.read("{\"items\":[]}")!!.size);assertNull(Sheets.read("읽지 못했어요"))}
    @Test fun theScreenIsKeptExactlyAsSent(){
        val (said,screen)=Sheets.screen(drawn)!!
        assertEquals("세 변의 길이가 5, 6, 7인 삼각형 [그림: 변 5, 6, 7]",said);assertEquals(drawn.substringAfter("[화면]\n"),screen);assertEquals(screen,mathView(screen))
        val x=Sheets.read(raw)!!.map{it.copy(text=said,screen=screen)};assertEquals(x,Sheets.read(Sheets.write(x)))
        assertNull(Sheets.screen("[글]\n글만 왔다"))
    }
    @Test fun theScreenIsReadInAnyOrder(){
        val code=drawn.substringAfter("[화면]\n")
        assertEquals("세 변 삼각형" to code,Sheets.screen("$code\n[글]\n세 변 삼각형"))
        assertEquals("세 변 삼각형" to code,Sheets.screen("```\n$code\n```\n**[글]**\n세 변 삼각형\n"))
        // 글을 빠뜨리면 화면에 적힌 글을 모은다
        val (said,screen)=Sheets.screen(code)!!;assertEquals(code,screen);assertTrue("세 변의 길이가" in said&&"삼각형" in said&&"0 0 200" !in said)
        // 목록으로 끝나는 화면도 버리지 않는다
        assertNotNull(Sheets.screen("root = Col(rows)\nrows = [Text(\"① 2/9\")]"))
    }
    @Test fun problemsFindTheirPlaceOnThePage(){
        val x=Sheets.read(raw)!!
        val rows=listOf("수 학 수험번호 성 명","1. 선택형 문제 1~7의 답을 쓰시오","1. 1이 적힌 카드, 2가 적힌","카드가 있다.","2. 일차함수 f(x)=ax+b가 다음","3. 세 변의 길이가 5, 6, 7인")
        assertEquals(listOf(2..3,4..4,5..5),Sheets.spots(rows,x))
        // 한 덩어리로 뽑힌 쪽에서는 문제마다 따로 자리를 받는다
        assertEquals(listOf(1000..1000,1001..1001,1002..1002),Sheets.spots(listOf("수 학 1. 1이 적힌 2. 일차함수"),x))
    }
    @Test fun gemmaSaysWhetherAPageHasProblems(){
        assertEquals(true,Sheets.yes("1"));assertEquals(true,Sheets.yes(" 1입니다"));assertEquals(false,Sheets.yes("0\n"));assertNull(Sheets.yes("모르겠어요"))
    }
    @Test fun transcriptInsideTheScreenIsDropped(){
        val (_,drawn)=Sheets.screen("root = Col([a, b, transcript])\na = Text(\"**1.** 정리하시오.\", \"md\")\nb = Text(\"(1) 내림차순\", \"md\")\ntranscript = Text(\"[글]\\n1. 정리하시오.\", \"md\")")!!
        assertEquals("root = Col([a, b])\na = Text(\"**1.** 정리하시오.\", \"md\")\nb = Text(\"(1) 내림차순\", \"md\")",drawn)
    }
    @Test fun everyTeacherAsksFirst(){assertTrue(coaches.all{it.lead})}
}
