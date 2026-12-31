package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BizEngineTest{
    private fun catalog():BizCatalog{
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray
            .map{it.asJsonObject}.associateBy{it.get("name").asString}
        return BizCatalog(tasks,tools)
    }
    @Test fun catalogIntegrity(){
        val c=catalog()
        assertEquals(163,c.tasks.size);assertEquals(91,c.tools.size)
        assertEquals(7,c.tasks.map{it.domain}.toSet().size)
        assertEquals(2543,c.tasks.sumOf{it.steps.size})
        assertTrue(c.tasks.all{it.inputs.isNotEmpty()})
        for(t in c.tasks){
            assertTrue(BizTools.available(t,c).all{it.asJsonObject.get("name").asString in BizTools.implemented})
            assertFalse(BizTools.available(t,c).any{it.asJsonObject.get("name").asString=="portal_execute"})
        }
    }
    @Test fun missingInputsAndDraftContainOnlyGivenFacts(){
        val c=catalog();val t=c.task("B001");val a=t.inputs.first()
        val r=BizRecord("case-a",t.id,t.name,mapOf(a to "테스트 자료"))
        assertFalse(a in BizTools.missing(t,r))
        assertTrue(BizTools.draft(t,r).contains("테스트 자료"))
        assertTrue(BizTools.draft(t,r).contains("공식 서식/접수증 아님"))
    }
    @Test fun externalActionsAndCrossCaseBlocked(){
        val c=catalog();val t=c.task("B016");val r=BizRecord("case-a",t.id,t.name)
        val bad=JsonParser.parseString("""{"case_ref":"case-b","rule_set_ref":"","record_refs":[]}""").asJsonObject
        assertEquals("blocked",BizTools.invoke(t,r,"missing_fields",bad,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"portal_execute",bad,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(t,r,"unknown",bad,c).get("status").asString)
    }
    @Test fun documentGenerationNeverCertifiesFiling(){
        val c=catalog();val t=c.task("B001");val r=BizRecord("case-a",t.id,t.name)
        val args=JsonParser.parseString("""{"case_ref":"case-a","form_ref":"internal_draft","data_ref":"case-a","attachment_refs":[]}""").asJsonObject
        val result=BizTools.invoke(t,r,"document_render",args,c)
        assertEquals("ok",result.get("status").asString)
        assertFalse(result.get("live_execution").asBoolean)
        args.addProperty("form_ref","official")
        assertEquals("blocked",BizTools.invoke(t,r,"document_render",args,c).get("status").asString)
    }
}
