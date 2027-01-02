package com.hitel.ssai.biz
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Availability is separate from legal applicability and external execution. */
class BizCoverageTest {
    @Test fun everyDeclaredTaskToolHasAnAvailableLocalRoute(){
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray
            .map{it.asJsonObject}.associateBy{it.get("name").asString}
        val catalog=BizCatalog(tasks,tools)
        assertEquals(163,catalog.tasks.size)
        assertEquals(91,catalog.tools.size)
        assertEquals(2477,tasks.sumOf{it.allowed_tools.size})
        val missing=tasks.flatMap{t->
            val actual=BizTools.available(t,catalog).map{it.asJsonObject.get("name").asString}.toSet()
            (t.allowed_tools.toSet()-actual).map{t.id+":"+it}
        }
        assertTrue("업무·도구 연결 누락: "+missing.joinToString(),missing.isEmpty())
    }
}
