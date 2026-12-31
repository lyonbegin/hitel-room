package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class SheetTest {
    private val raw="""```json
{"items":[{"no":"1","points":"4","body":[{"kind":"text","text":"1. 1이 적힌 카드가 1장, 2가 적힌 카드가 2장 있다. 확률은?"}],"choices":["① @\\frac{2}{9}@","@\\frac{5}{12}@"],"more":false},
{"no":"2","body":[{"kind":"text","text":"일차함수 @f(x)=ax+b@가 다음 <조건>을 모두 만족시킬 때"},{"kind":"box","title":"<조건>","text":"(가) @a\neq 0@\n(나) @\frac{1}{2}@이다."}],"choices":[]},
{"no":"3","body":[{"kind":"text","text":"세 변의 길이가 5, 6, 7인 삼각형"},{"kind":"fig","at":[600,850,900,980]}],"choices":["29"],"more":true}]}
```""".replace("@","\$")
    @Test fun aPageBecomesProblemsInOrder(){
        val x=Sheets.read(raw)!!
        assertEquals(listOf("1번","2번","3번"),x.map{it.name});assertEquals("4",x[0].points)
        assertEquals("1이 적힌 카드가 1장, 2가 적힌 카드가 2장 있다. 확률은?\n① 2/9\n② 5/12",x[0].text)
        assertEquals("조건",x[1].parts[1].title);assertEquals("(가) \$a\\neq 0\$\n(나) \$\\frac{1}{2}\$이다.",x[1].parts[1].text)
        assertEquals(.6f,x[2].figs[0].at[0],.001f);assertTrue(x[2].more)
    }
    @Test fun whatIsKeptReadsBackTheSame(){val x=Sheets.read(raw)!!;val y=Sheets.read(Sheets.write(x))!!;assertEquals(x.map{it.text},y.map{it.text});assertEquals(x[1].parts,y[1].parts);assertEquals(1,y[2].figs.size)}
    @Test fun anEmptyPageIsNotAnError(){assertEquals(0,Sheets.read("{\"items\":[]}")!!.size);assertNull(Sheets.read("읽지 못했어요"));assertNull(Sheets.read("{\"items\":[{\"no\":\"1\"}]}"))}
    @Test fun theRulesCarryRealSigns(){assertTrue("\$\\\\frac{2}{9}\$" in Sheets.RULE);assertFalse('¤' in Sheets.RULE)}
    @Test fun problemsFindTheirPlaceOnThePage(){
        val x=Sheets.read(raw)!!
        val rows=listOf("수 학 수험번호 성 명","1. 선택형 문제 1~7의 답을 쓰시오","1. 1이 적힌 카드가 1장, 2가","적힌 카드가 2장 있다.","2. 일차함수 f(x)=ax+b가 다음","3. 세 변의 길이가 5, 6, 7인")
        assertEquals(listOf(2..3,4..4,5..5),Sheets.spots(rows,x))
        // 한 덩어리로 뽑힌 쪽에서는 문제마다 따로 자리를 받는다
        assertEquals(listOf(1000..1000,1001..1001,1002..1002),Sheets.spots(listOf("수 학 1. 1이 적힌 2. 일차함수"),x))
    }
    @Test fun aCutFigureGrowsToTheBlankAroundIt(){
        // 그림은 40..80 칸에 있는데 AI가 43..78로 짚었다
        val (l,t,r,b)=snug(200,200,listOf(.215f,.215f,.39f,.39f)){x,y->x in 40..80&&y in 40..80}
        assertTrue(l<40&&t<40&&r>80&&b>80);assertTrue(l>=36&&r<=84)
    }
    @Test fun everyTeacherAsksFirst(){assertTrue(coaches.all{it.lead})}
}
