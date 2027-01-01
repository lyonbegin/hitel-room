package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class BizFormDraftTest{
    @Test fun fieldRegistryIsTraceableAndDraftUsesGivenValues(){
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val gson=Gson()
        val fields:Map<String,List<BizFormField>> = gson.fromJson(File(dir,"form_fields.json").readText(),object:TypeToken<Map<String,List<BizFormField>>>(){}.type)
        val refs=gson.fromJson(File(dir,"references.json").readText(),BizReferences::class.java)
        val tasks=gson.fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        assertEquals(49,fields.size);assertEquals(1587,fields.values.flatten().size)
        assertEquals(1587,fields.values.flatten().map{it.id}.toSet().size)
        assertTrue(fields.keys.all{it in refs.sources})
        val task=tasks.first{it.id=="B016"}
        assertTrue("F006" in BizFormDraft.eligible(task.id,refs,fields))
        val f=fields.getValue("F006")
        val doc=BizFormDraft.render(task,refs.sources.getValue("F006"),f,mapOf(f.first().id to "확인 사실","other-case-key" to "NEVER"))
        assertTrue(doc.contains("확인 사실"));assertTrue(doc.contains("미기재"));assertFalse(doc.contains("NEVER"))
        assertTrue(doc.contains("공식 서식·접수증 아님"))
    }
}
