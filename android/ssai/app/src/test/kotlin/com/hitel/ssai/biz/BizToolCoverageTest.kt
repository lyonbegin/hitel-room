package com.hitel.ssai.biz

import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BizToolCoverageTest {
    @Test fun allCatalogToolDefinitionsHaveRegisteredHandlers(){
        val file=listOf(File("src/main/assets/biz/tools.json"),File("app/src/main/assets/biz/tools.json"),File("android/ssai/app/src/main/assets/biz/tools.json")).firstOrNull{it.isFile}?:error("Biz tools asset missing")
        val names=JsonParser.parseString(file.readText()).asJsonArray.map{it.asJsonObject.get("name").asString}.toSet()
        assertEquals(91,names.size)
        assertEquals("Missing handlers: "+(names-BizTools.implemented)+"; extra handlers: "+(BizTools.implemented-names),names,BizTools.implemented)
    }
}
