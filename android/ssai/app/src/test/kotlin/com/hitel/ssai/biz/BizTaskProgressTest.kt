package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BizTaskProgressTest{
    private val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
    private val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
    private val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray.map{it.asJsonObject}.associateBy{it.get("name").asString}
    private val prep=Gson().fromJson(File(dir,"preparation_sources.json").readText(),Array<BizPrepSource>::class.java).toList()
    @Test fun allTasksAndPreparationItemsAreRepresentedWithoutExternalCompletionClaims(){
        val c=BizCatalog(tasks,tools);val profile=BizBusiness(id="own")
        val t=tasks.first()
        val records=listOf(BizRecord("old",t.id,"작업1",businessRef="own",updated=1),BizRecord("new",t.id,"작업2",businessRef="own",draft="초안",updated=2),
            BizRecord("foreign",tasks[1].id,"다른 사업장",businessRef="other",draft="다른 자료"))
        val rows=BizTaskProgress.rows(profile,c,records,prep)
        assertEquals(163,rows.size)
        assertEquals(538,rows.sumOf{it.preparationItems})
        assertEquals(2477,rows.sumOf{it.localToolRoutes})
        assertEquals(2,rows.sumOf{it.ownCases.size})
        assertEquals("초안 있음",rows.first().state)
        assertEquals("new",rows.first().newest!!.id)
        assertEquals("미시작",rows[1].state)
        assertEquals(162,BizTaskProgress.filter(rows,"전체","미시작","","전체").size)
        assertEquals(1,BizTaskProgress.filter(rows,t.domain,"초안 있음",t.id,"전체").size)
        val manual=BizTaskProgress.filter(rows,"전체","전체","","공식 경로 있음")
        assertTrue(manual.any{it.task.id=="B126"})
        assertTrue(manual.any{it.task.id=="B087"})
        assertEquals(rows.size-manual.size,BizTaskProgress.filter(rows,"전체","전체","","공식 경로 별도 확인").size)
        val byScope=rows.associateBy{it.task.id}
        assertEquals("내부 자료·작성",byScope.getValue("B001").handling)
        assertEquals("현장 관찰·기록",byScope.getValue("B128").handling)
        assertEquals("사용자 확인·실행 준비",byScope.getValue("B054").handling)
        assertEquals("본인·적격자 확인",byScope.getValue("B137").handling)
        assertEquals("공식 공개 조회",byScope.getValue("B160").handling)
        assertEquals("공식 인증·절차 준비",byScope.getValue("B014").handling)
        assertEquals(163,BizTaskProgress.handlingKinds.sumOf{k->BizTaskProgress.filter(rows,"전체","전체","",k).size})
        assertTrue(rows.none{it.handling=="별도 경로 조사 필요"})
        assertEquals(96,manual.size)
    }
}
