package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizSafetyLabelTest{
    @Test fun reviewTextPreservesUserSourceAndWarnsAgainstUse(){
        val d=BizSafetyLabelData(title="원문",text="문장 1\n문장 2")
        val lines=BizSafetyLabel.lines(d)
        assertEquals(d.title,lines[1]);assertEquals(d.text,lines[2]);assertTrue(lines.first().contains("현장 부착 금지"))
    }
}
