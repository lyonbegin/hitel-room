package com.hitel.ssam

import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class RemakeTextTest {
    private val cards:List<OriginCard> =json.fromJson(File("src/main/assets/remake/cards.json").readText(),object:TypeToken<List<OriginCard>>(){}.type)
    @Test fun readsAndEvaluatesFormulas(){
        assertEquals(0.0,Expr.of("x² + 6x − 16")!!.at(2.0),1e-9);assertEquals(-9.0,Expr.of("-x^2")!!.at(3.0),1e-9)
        assertEquals(setOf("a","b","c","x"),Expr.of("a*x^2+b*x+c")!!.names);assertNull(Expr.of("사과"));assertNull(Expr.of("3+"))
    }
    @Test fun findsWrongSumsOnly(){
        for(good in listOf("1. 16 + 9 = 25 이므로","6x = 12","3 + 4x = 7","10 / 3 = 3.33","2300 - 500 = 1,800원","(2 + 3)² = 25","1/2 + 1/3 = 5/6"))assertEquals(good,emptyList<String>(),Proof.wrongSums(good))
        assertEquals(listOf("25 - 9 = 14"),Proof.wrongSums("그래서 25 - 9 = 14예요"));assertEquals(listOf("2 × 2 × 2 = 6"),Proof.wrongSums("2 × 2 × 2 = 6"))
    }
    @Test fun putsTheAnswerBackIntoTheEquation(){
        assertEquals(true,Proof.solves("x^2 + 6x = 16","x = 2"));assertEquals(false,Proof.solves("x^2+6x=16","3"));assertEquals(true,Proof.solves("3x + 500 = 2300","600원"));assertNull(Proof.solves("f'(x) = 3x^2 - 3, f'(2) = 9","9"))
    }
    @Test fun unknownHistoryIsRemoved(){
        val s="1637년 데카르트가 썼어요. 그래서 편해졌어요. 1500년에 뉴턴이 만들었어요. 3년 걸렸어요."
        assertEquals("1637년 데카르트가 썼어요. 그래서 편해졌어요. 3년 걸렸어요.",Proof.keepKnown(s,"1637년 데카르트의 책"))
        // 카드의 글은 스스로 검사를 통과해야 한다
        for(c in cards)assertEquals(c.origin,Proof.keepKnown(c.origin,c.origin))
    }
    @Test fun splitsWorkbookPagesByProblem(){
        val rows=listOf("이차방정식 연습","1. x² = 9를 푸시오.","2. 다음 중 옳은 것은?","① 가 ② 나","3. 연필의 값을 구하시오.")
        assertEquals(listOf(1..1,2..3,4..4),RemakeText.problems(rows))
        assertEquals(emptyList<IntRange>(),RemakeText.problems(listOf("좋은 습관","1. 일찍 일어난다.","2. 물을 마신다.")))
        assertEquals(2..3,RemakeText.around(rows,3))
    }
    @Test fun readsSectionsAndDropsEchoedInstructions(){
        val t="## 이차방정식\n\n## 왜 중요할까\n넓이를 알 수 있어요. 좋지요.\n**바탕이 되는 원리**\n그림을 맞추는 것과 같아요.\n## 스스로 해 보기\n1. 비슷한 것을 스스로 해 볼 과제: x^2 + 5x = 6을 풀어 보세요.\n2. 거꾸로 문제나 예를 직접 만들어 볼 과제\n   답이 4인 문제를 만드세요."
        val s=RemakeText.sections(t)
        assertEquals(setOf(0,2,6),s.keys);assertEquals("1. x^2 + 5x = 6을 풀어 보세요.\n2. 답이 4인 문제를 만드세요.",s[6])
        assertEquals("1. so를 써 보세요.",RemakeText.sections("## 스스로 해 보기\n1. 숫자나 상황을 바꾼 새 과제 하나\n   - so를 써 보세요.")[6])
        assertNull(RemakeText.sections("## 스스로 해 보기\n1. 다른 숫자로 x를 구하는 과제를 만들어 주세요.\n2. 문제나 예를 거꾸로 직접 만들어 보는 과제를 만들어 주세요.")[6])
        assertEquals("1. x^2 + 5x = 14를 풀어 보세요.\n\n2. 답이 2인 문제를 만들어 보세요.",RemakeText.tasks("학생, 연습 과제를 내겠습니다.\n\n**연습 과제 1**\n\nx^2 + 5x = 14를 풀어 보세요.\n\n**연습 과제 2**\n\n답이 2인 문제를 만들어 보세요."))
        assertTrue(RemakeText.foreign("We ran out of milk, so we had to buy some. Nobody wanted to go."));assertFalse(RemakeText.foreign("함수 f(x)의 그래프를 그려 봅시다."));assertTrue(RemakeText.frontMatter("차 례"+" 1장".repeat(40)))
    }
    @Test fun picksTheRightOriginCard(){
        assertEquals("미분",RemakeText.card(cards,"도함수의 미분법","함수 미분","접선의 기울기는?")?.name)
        assertEquals("미분",RemakeText.card(cards,"접선의 기울기","","")?.name);assertEquals("일차함수",RemakeText.card(cards,"기울기","","")?.name)
        assertEquals("이차방정식",RemakeText.card(cards,"인수분해","이차방정식","")?.name)
        assertEquals("이차함수",RemakeText.card(cards,"","이차함수의 그래프","")?.name)
        assertNull(RemakeText.card(cards,"임대차 계약 갱신 규정","계약","세입자는 계약이 끝나기 전에"))
        for(c in cards.filter{it.figure.isNotEmpty()})assertNotNull(c.name,Figures.read(c.figure))
    }
    @Test fun onlyDrawableFiguresPass(){
        assertEquals(Fig("흐름",listOf("물 흡수","빛 이용")),Figures.read("흐름 | 물 흡수 | 빛 이용"))
        assertNull(Figures.read("접선 | x로 쓴 식 | 9"));assertNull(Figures.read("비교 | 세입자 의사, 거절 사유"));assertNull(Figures.read("풀이 | 3x + 500 = 2300 | 600"))
        assertEquals(Fig("저울",listOf("3","500","2300")),Figures.forEquation("3x + 500 = 2300","600"))
        assertEquals(Fig("넓이",listOf("2","6")),Figures.forEquation("x^2 + 6x - 16 = 0","2"))
        assertEquals("그래프",Figures.forEquation("x^2 - 5x = -6","2, 3")?.kind)
        assertEquals("접선",RemakeText.tangent("12. 함수 f(x) = x³ - 3x + 1 의 x = 2 에서의 접선의 기울기는?")?.kind)
        assertTrue(Figures.caption(Fig("저울",listOf("3","500","2300")),mapOf("x" to 600f)).contains("같아졌어요"))
    }
    @Test fun formulasBecomeReadable(){assertEquals("x² + 6x = 16, √3",Proof.pretty("**x^2 + 6*x** = 16, sqrt(3)"))}
}
