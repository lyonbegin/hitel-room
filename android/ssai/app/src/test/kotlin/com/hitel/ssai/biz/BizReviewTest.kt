package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BizReviewTest {
    private fun catalog():BizCatalog{
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray.map{it.asJsonObject}.associateBy{it.get("name").asString}
        return BizCatalog(tasks,tools)
    }
    @Test fun reviewExpiresAndAnyMaterialChangeInvalidates(){
        val task=catalog().task("B016")
        val profile=BizBusiness(id="shop-a",name="테스트")
        val evidence=BizEvidence("ev-a","case-a","sample","증빙",12,"digest")
        val ctx=BizContext(profile,listOf(evidence))
        val base=BizRecord("case-a",task.id,task.name,task.inputs.associateWith{"사용자 확인"},draft="내부 초안",businessRef=profile.id)
        val t=1_000_000L
        val r=base.copy(draftReview=BizReview.acknowledge(task,base,ctx,t))
        assertEquals("local_reviewed",BizReview.status(r,ctx,t+1))
        assertEquals("expired",BizReview.status(r,ctx,t+BizReview.lifetime))
        assertEquals("expired",BizReview.status(r,ctx,t-1))
        assertEquals("changed",BizReview.status(r.copy(draft="changed"),ctx,t+1))
        assertEquals("changed",BizReview.status(r.copy(values=r.values+("추가" to "자료")),ctx,t+1))
        assertEquals("changed",BizReview.status(r,ctx.copy(evidence=emptyList()),t+1))
        assertEquals("changed",BizReview.status(r,ctx.copy(profile=profile.copy(name="변경")),t+1))
        assertEquals("local_reviewed",BizReview.status(r.copy(updated=123,history=listOf(BizTurn("user","질문"))),ctx,t+1))
        val restored=Gson().fromJson(Gson().toJson(r),BizRecord::class.java)
        assertEquals("local_reviewed",BizReview.status(restored,ctx,t+1))
        assertTrue(runCatching{BizReview.acknowledge(task,base.copy(draft=""),ctx,t)}.isFailure)
        assertTrue(runCatching{BizReview.acknowledge(task,base.copy(values=emptyMap()),ctx,t)}.isFailure)
        assertTrue(runCatching{BizReview.acknowledge(task,base,ctx.copy(profile=null),t)}.isFailure)
    }
    @Test fun approvalToolNeverAuthorizesExternalAction(){
        val c=catalog()
        val task=c.tasks.first{"approval_request" in it.allowed_tools}
        val r=BizRecord("case-a",task.id,task.name)
        val args=JsonParser.parseString("""{"case_ref":"case-a","action_ref":"internal_draft_review","artifact_refs":["case-a"]}""").asJsonObject
        val q=BizTools.invoke(task,r,"approval_request",args,c)
        assertEquals("needs_review",q.get("status").asString)
        assertEquals("not_reviewed",q.getAsJsonObject("data").get("local_review_state").asString)
        assertFalse(q.getAsJsonObject("data").get("external_approval").asBoolean)
        assertFalse(q.get("live_execution").asBoolean)
        args.addProperty("action_ref","portal_execute")
        assertEquals("blocked",BizTools.invoke(task,r,"approval_request",args,c).get("status").asString)
        assertEquals("blocked",BizTools.invoke(task,r,"portal_execute",args,c).get("status").asString)
        args.addProperty("action_ref","internal_draft_review")
        args.addProperty("case_ref","case-b")
        assertEquals("blocked",BizTools.invoke(task,r,"approval_request",args,c).get("status").asString)
    }
}
