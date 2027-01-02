package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizLocalPreparationTest{
    private val profile=BizBusiness(id="biz",name="사업장")
    private val forms=BizLocalPreparationForms(emptyMap(),emptyMap())
    private val time=100000L
    private fun setup(id:String):Triple<BizTask,BizRecord,BizContext>{
        val t=BizTask(id,"업무","노무","",emptyList(),emptyList(),"","",emptyList(),"",listOf("자료"),"","","","")
        val item=BizPrepSource(id,id+"-I01","자료","직접 입력","사업장","자료함","","확인")
        val r=BizRecord("case",id,"업무",businessRef=profile.id,draft="자료 준비 검토안",values=mapOf("자료" to "확인"))
        val ctx=BizContext(profile,collectionItems=listOf(item))
        val populated=r.copy(collection=mapOf(item.inputId to BizCollection.mark(item,r,profile,emptyList(),emptyList(),"직접 확인","","사용자 대조")))
        return Triple(t,populated.copy(draftReview=BizReview.acknowledge(t,populated,ctx,time)),ctx)
    }
    @Test fun localReadinessRequiresEvidenceChecksAndSurvivesReviewExpiryAsHistoricalSnapshot(){
        val(t,r,c)=setup("B001")
        assertTrue(runCatching{BizLocalPreparation.mark(t,r,c,BizLocalPreparation.internalOnly,"",forms,false,time)}.isFailure)
        assertTrue(runCatching{BizLocalPreparation.mark(t,r.copy(collection=null),c,BizLocalPreparation.internalOnly,"",forms,true,time)}.isFailure)
        val m=BizLocalPreparation.mark(t,r,c,BizLocalPreparation.internalOnly,"",forms,true,time)
        val saved=r.copy(localPreparation=m)
        assertTrue(BizLocalPreparation.current(t,saved,c,forms))
        assertEquals(BizReview.digest(r,c),BizReview.digest(saved,c))
        assertEquals("expired",BizReview.status(saved,c,time+BizReview.lifetime))
        assertTrue(BizLocalPreparation.current(t,saved,c,forms))
        assertFalse(BizLocalPreparation.current(t,saved.copy(draft="다른 초안"),c,forms))
        assertFalse(BizLocalPreparation.current(t,saved,c.copy(profile=profile.copy(name="변경")),forms))
        assertFalse(BizLocalPreparation.current(t,saved,c.copy(collectionItems=emptyList()),forms))
    }
    @Test fun officialRouteNeedsCurrentReviewAndSecondaryDoesNotInvalidateDraftReview(){
        val(t,r,c)=setup("B142")
        val options=BizPortalVariants.choices(t.id)
        val key=options.keys.single{it!=BizPortalVariants.primary}
        assertTrue(runCatching{BizLocalPreparation.mark(t,r,c,BizLocalPreparation.internalOnly,"",forms,true,time)}.isFailure)
        assertTrue(runCatching{BizLocalPreparation.mark(t,r,c,key,"",forms,true,time)}.isFailure)
        val internal=BizLocalPreparation.mark(t,r,c,BizLocalPreparation.internalOnly,"공식 대조 별도 예정",forms,true,time)
        assertEquals(BizLocalPreparation.internalOnly,internal.routeKey)
        var view=BizPortalVariants.view(r,key)
        val prepared=BizCollection.prepare(t,view,profile,c.collectionItems,c.evidence,c.relatedRecords,forms.labels,key)
        val fields=BizPortalTransfer.fields(t,view,c,options.getValue(key),forms.eligible)
        fields.forEach{(id,items)->
            var d=BizPortalTransfer.start(view,id,prepared,items,true)
            items.forEach{field->
                val allowed=BizPortalTransfer.allowed(field)
                val status=when{
                    "공식 화면 확인" in allowed->"공식 화면 확인"
                    field.value.isNotBlank()->"대조 확인"
                    else->"미적용 확인"
                }
                d=BizPortalTransfer.mark(view,d,id,prepared,items,field.id,status)
            }
            view=BizPortalTransfer.remember(view,BizPortalTransfer.finish(view,d,id,prepared,items,true))
        }
        view=view.copy(portalReviewPlan=BizPortalTransfer.finishPlan(view,prepared,fields,fields.keys,true))
        val reviewed=BizPortalVariants.store(r,key,view)
        assertEquals("local_reviewed",BizReview.status(reviewed,c,time))
        val saved=reviewed.copy(localPreparation=BizLocalPreparation.mark(t,reviewed,c,key,"",forms,true,time))
        assertTrue(BizLocalPreparation.current(t,saved,c,forms))
        assertFalse(BizLocalPreparation.current(t,saved.copy(portalVariants=null),c,forms))
    }
}
