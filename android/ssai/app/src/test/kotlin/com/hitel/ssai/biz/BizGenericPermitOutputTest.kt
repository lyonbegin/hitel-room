package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BizGenericPermitOutputTest {
    @Test fun genericPermitOutputsAreDistinctAndResearchFormsAreExplicitExamples(){
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val gson=Gson()
        val tasks=gson.fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val refs=gson.fromJson(File(dir,"references.json").readText(),BizReferences::class.java)
        val fields:Map<String,List<BizFormField>> = gson.fromJson(File(dir,"form_fields.json").readText(),object:TypeToken<Map<String,List<BizFormField>>>(){}.type)
        val expected=mapOf("B077" to "적용 후보","B078" to "신청 입력 준비표","B079" to "보완 요구사항",
            "B080" to "증서 수령","B081" to "갱신 제도","B085" to "실제 민원")
        assertEquals(expected.keys,BizFormDraft.exampleOnlyTasks)
        val generic=tasks.filter{it.id in expected}
        assertEquals(6,generic.map{it.output}.distinct().size)
        generic.forEach{t->
            assertTrue(t.id,t.output.contains(expected.getValue(t.id)))
            assertFalse(t.output.contains("옥외광고물"))
            val examples=BizFormDraft.eligible(t.id,refs,fields)
            assertTrue(examples.isNotEmpty())
            examples.forEach{id->
                val source=refs.sources.getValue(id)
                val spec=BizFormSpec(source,fields.getValue(id))
                val export=JsonParser.parseString(BizFormOperations.exportJson(t,spec,emptyMap())).asJsonObject
                assertTrue(export.get("research_example_only").asBoolean)
                assertFalse(export.get("official_submission_format").asBoolean)
                assertTrue(BizFormDraft.render(t,source,spec.fields,emptyMap()).contains("조사 예시 서식"))
            }
        }
        assertFalse(BizFormDraft.exampleOnly("B092"))
    }
}
