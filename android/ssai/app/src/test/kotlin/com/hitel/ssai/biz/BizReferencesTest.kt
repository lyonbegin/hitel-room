package com.hitel.ssai.biz
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BizReferencesTest {
    @Test fun allTasksHaveHistoricalSourceLinks() {
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val r=Gson().fromJson(File(dir,"references.json").readText(),BizReferences::class.java)
        assertEquals(tasks.map{it.id}.toSet(),r.tasks.keys)
        assertEquals(109,r.sources.size)
        r.tasks.values.forEach{entry->
            assertTrue(entry.ids.isNotEmpty()||entry.urls.isNotEmpty())
            assertTrue(entry.ids.all{it in r.sources});assertTrue(entry.unresolved.isEmpty())
            assertTrue(entry.remaining.isNotBlank())
            assertTrue(entry.urls.all{BizReferences.safeUrl(it)})
        }
        assertTrue(r.related("B016").any{it.id=="F006"})
        assertTrue(r.sources.values.all{it.sha256.isEmpty()||it.sha256.matches(Regex("[0-9a-f]{64}"))})
        assertFalse(BizReferences.safeUrl("javascript:alert(1)"))
        assertFalse(BizReferences.safeUrl("https://trusted.example@unrelated.example"))
    }
}
