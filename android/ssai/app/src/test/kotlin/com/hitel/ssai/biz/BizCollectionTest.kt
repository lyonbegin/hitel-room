package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test

class BizCollectionTest {
    private val item=BizPrepSource("B003","B003-I01","급여대장","직접 입력/파일","사업장","자료함","","확인")
    private val data=BizDataset(id="d",name="자료",category="노무",columns=listOf("금액"),rows=listOf(listOf("1000")),origin="CSV")
    private val p=BizBusiness(id="p",name="사업장",ops=BizBusinessOps(datasets=listOf(data)))
    private val r=BizRecord("r","B003","업무",businessRef="p",draft="검토 초안")
    private val e=BizEvidence("e","r","급여.pdf","증빙",20,"a".repeat(64))
    private fun marked(kind:String,ref:String,item:BizPrepSource=this.item,records:List<BizRecord> = emptyList()):BizRecord{
        val mark=BizCollection.mark(item,r,p,listOf(e),records,kind,ref,"원문 확인")
        return r.copy(collection=mapOf(item.inputId to mark))
    }
    @Test fun datasetMutationAndBusinessChangeInvalidate(){
        val row=marked("사업장 자료표","d")
        assertTrue(BizCollection.valid(item,row,p,listOf(e),emptyList()))
        assertFalse(BizCollection.valid(item,row,p.copy(ops=p.ops!!.copy(datasets=listOf(data.copy(rows=listOf(listOf("2000")))))),listOf(e),emptyList()))
        assertFalse(BizCollection.valid(item,row.copy(businessRef="q"),p.copy(id="q"),listOf(e),emptyList()))
        assertFalse(BizCollection.valid(item,row,p.copy(ops=p.ops!!.copy(identity=BizIdentity(businessNumber="1234567890"))),listOf(e),emptyList()))
    }
    @Test fun attachmentsMustBelongToCaseAndStillExist(){
        val row=marked("증빙파일","e")
        assertTrue(BizCollection.valid(item,row,p,listOf(e),emptyList()))
        assertFalse(BizCollection.valid(item,row,p,emptyList(),emptyList()))
        assertFalse(BizCollection.valid(item,row,p,listOf(e.copy(caseId="other")),emptyList()))
    }
    @Test fun relatedCaseRequiresSameBusinessAndExistingDraft(){
        val input=item.copy(relatedTaskIds=listOf("B002"))
        val other=BizRecord("q","B002","급여",draft="결과",businessRef="p")
        val row=marked("관련 업무","q",input,listOf(other))
        assertTrue(BizCollection.valid(input,row,p,listOf(e),listOf(other)))
        assertFalse(BizCollection.valid(input,row,p,listOf(e),listOf(other.copy(draft="변경"))))
        assertFalse(BizCollection.related(input,r,other.copy(businessRef="x")))
    }
    @Test fun portalToolDoesNotExposeNotesAndFailsClosedWithoutCollection(){
        val task=BizTask("B003","업무","세무","",emptyList(),listOf("portal_prepare"),"","",emptyList(),"",emptyList(),"","","","")
        val row=marked("직접 확인","")
        val context=BizContext(p,listOf(e),collectionItems=listOf(item))
        val prepared=BizActionPreparation.portal(task,row,context)
        assertEquals(1,prepared["collection_user_confirmed"])
        assertEquals("submission",prepared["portal_mode"])
        assertEquals(true,prepared["official_screen_review_required"])
        assertEquals(false,prepared["official_screen_review_verified"])
        assertFalse(prepared.toString().contains("원문 확인"))
        val unmapped=BizActionPreparation.portal(task,row,context.copy(collectionItems=emptyList()))
        assertEquals(false,unmapped["manual_preparation_ready"])
        assertEquals(false,unmapped["collection_mapping_loaded"])
    }
    @Test fun handoffBlocksMissingAndIncludesActualFormValues(){
        val task=BizTask("B003","업무","세무","",emptyList(),emptyList(),"","",emptyList(),"",listOf("금액"),"","","","")
        val items=listOf(item)
        assertTrue(runCatching{BizCollection.prepare(task,r,p,items,listOf(e),emptyList(),emptyMap())}.isFailure)
        val row=marked("직접 확인","").copy(values=mapOf("금액" to "1000"),formInputs=mapOf("F01" to "500"))
        val text=BizCollection.prepare(task,row,p,items,listOf(e),emptyList(),mapOf("F01" to "신고세액"))
        assertTrue(text.contains("공식 서식·접수증 아님"));assertTrue(text.contains("금액: 1000"))
        assertTrue(text.contains("신고세액 (F01): 500"));assertTrue(text.contains("첨부 목록"))
        assertTrue(runCatching{BizCollection.mark(item,r,p,listOf(e),emptyList(),"해당 없음","","")}.isFailure)
    }
}
