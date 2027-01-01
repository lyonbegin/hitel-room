package com.hitel.ssai.biz
import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test

class BizTaxFormTest {
    private fun task(id:String)=BizTask(id,"신고","세무","",emptyList(),listOf("tax_return_data"),"","",emptyList(),"",emptyList(),"","","","")
    @Test fun sourceFormReadinessDoesNotClaimCalculation(){
        val t=task("B003"); val r=BizRecord("r",t.id,"업무")
        val a=JsonObject().apply{addProperty("case_ref","r");addProperty("tax_kind",t.id);addProperty("calculation_ref","none");add("record_refs",com.google.gson.JsonArray().apply{add("r")})}
        assertTrue(BizTaxForm.supports(t,"tax_return_data"))
        assertFalse(BizTaxForm.supports(task("B007"),"tax_return_data"))
        assertFalse(BizTaxForm.supports(task("B022"),"tax_return_data"))
        assertEquals("needs_input",BizTaxForm.invoke(t,r,a,BizContext()).first)
        a.addProperty("calculation_ref","r")
        assertEquals("blocked",BizTaxForm.invoke(t,r,a,BizContext()).first)
    }
}
