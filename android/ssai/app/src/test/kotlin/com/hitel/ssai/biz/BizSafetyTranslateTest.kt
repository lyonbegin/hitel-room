package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizSafetyTranslateTest{
    @Test fun preservesOrderAndRejectsMissingOrDuplicateRows(){
        val good="""[{"index":1,"text":"A"},{"index":2,"text":"B"}]"""
        assertEquals("A\nB",BizSafetyTranslate.parse(good,2))
        assertFalse(runCatching{BizSafetyTranslate.parse(good,3)}.isSuccess)
        assertFalse(runCatching{BizSafetyTranslate.parse("""[{"index":1,"text":"A"},{"index":1,"text":"B"}]""",2)}.isSuccess)
    }
}
