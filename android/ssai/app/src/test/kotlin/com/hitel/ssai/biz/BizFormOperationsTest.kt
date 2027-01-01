package com.hitel.ssai.biz

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class BizFormOperationsTest{
    @Test fun exportOnlySelectedSourceFieldsAndPreservesProvenance(){
        val t=BizTask("B036","취득","노무","검토",emptyList(),listOf("insurance_data"),"","",emptyList(),"",emptyList(),"","","","")
        val source=BizResearchSource("F1","서식","https://example.org/form","조사","1","hash","")
        val f=BizFormField("F1-G1","1","기본","입력","기입","조건","근거")
        val spec=BizFormSpec(source,listOf(f))
        val values=mapOf(f.id to "VALUE","OTHER_FORM" to "PRIVATE")
        val s=BizFormOperations.fieldSummary(spec,values)
        assertEquals(1,s["populated_fields"])
        assertFalse(s.toString().contains("VALUE"))
        val json=JsonParser.parseString(BizFormOperations.exportJson(t,spec,values)).asJsonObject
        assertFalse(json.get("official_submission_format").asBoolean)
        assertEquals("VALUE",json.getAsJsonArray("fields")[0].asJsonObject.get("value").asString)
        assertFalse(json.toString().contains("PRIVATE"))
    }
}
