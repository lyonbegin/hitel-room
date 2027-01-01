package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
class BizMsdsToolsTest{
    @Test fun indexRequiresCurrentSupplierAttachmentHash(){
        val record=BizRecord("c","B160","MSDS",businessRef="b")
        val e=BizEvidence("a","c","supplier.pdf","증빙",15,"sha")
        val c=BizContext(evidence=listOf(e))
        val d=BizMsdsIndex("제품","64-17-5","공급자","2026-12-01","a","sha",confirmed=true)
        assertEquals(false,BizMsdsTools.index(record,c,d)["supplier_authenticity_verified"])
        assertTrue(runCatching{BizMsdsTools.index(record,c,d.copy(evidenceHash="other"))}.isFailure)
    }
    @Test fun diffOnlyReturnsCountsAndRejectsChangedSource(){
        val record=BizRecord("c","B162","개정")
        val a=BizEvidence("a","c","old.pdf","증빙",10,"old")
        val b=BizEvidence("b","c","new.pdf","증빙",20,"new")
        val ctx=BizContext(evidence=listOf(a,b))
        val d=BizMsdsTools.recordDiff(record,ctx,"a","b",BizPdfTextDiff(listOf("PRIVATE"),emptyList(),2,1,false))
        val m=BizMsdsTools.summary(record,ctx,d)
        assertEquals(1,m["removed_candidates"]);assertFalse(m.toString().contains("PRIVATE"))
        assertTrue(runCatching{BizMsdsTools.summary(record,ctx.copy(evidence=listOf(a,b.copy(sha256="changed"))),d)}.isFailure)
    }
}
