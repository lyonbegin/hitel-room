package com.hitel.ssam
import org.junit.Test
import org.junit.Assert.*
class MathTextTest {
    @Test fun formulasBecomeReadable(){
        assertEquals("그럼 aₙ bₙ의 첫째항",plainMath("그럼 \\(a_n b_n\\)의 첫째항"))
        assertEquals("x²+y¹⁰, 90°, 1/2",plainMath("\\(x^2+y^{10}\\), \\(90^\\circ\\), \\(\\frac{1}{2}\\)"))
        assertEquals("√ab ≥ 3",plainMath("$\\sqrt{ab} \\geq 3$"))
    }
    @Test fun moneyAndPlainWordsStay(){
        for(t in listOf("\$5와 \$10를 냈다","snake_case 그대로","공비는 1/2예요."))assertEquals(t,plainMath(t))
    }
    @Test fun onlyTheWordsInsideTheDrawnSourceChange(){
        val source="root = Col([a,b])\na = Text(\"\\\\(x^2\\\\) \\\"보기\\\"\")\nb = Button(\"\\(2 \\times 3\\)\")"
        assertEquals("root = Col([a,b])\na = Text(\"x² \\\"보기\\\"\")\nb = Button(\"2 × 3\")",mathView(source))
    }
}
