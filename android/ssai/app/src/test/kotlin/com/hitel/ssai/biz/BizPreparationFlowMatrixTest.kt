package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File

/** Simulated local user confirmations, not Android UI, external login, or actual submission. */
@RunWith(Parameterized::class)
class BizPreparationFlowMatrixTest(private val taskId:String) {
    companion object {
        private val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        private val gson=Gson()
        private val tasks=gson.fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        private val prep=gson.fromJson(File(dir,"preparation_sources.json").readText(),Array<BizPrepSource>::class.java).toList()
        private val refs=gson.fromJson(File(dir,"references.json").readText(),BizReferences::class.java)
        private val fields:Map<String,List<BizFormField>> = gson.fromJson(File(dir,"form_fields.json").readText(),
            object:TypeToken<Map<String,List<BizFormField>>>(){}.type)
        @JvmStatic @Parameterized.Parameters(name="{0}")
        fun cases():Collection<Array<String>> = tasks.map{arrayOf(it.id)}.also{require(it.size==163)}
    }
    private val task=tasks.single{it.id==taskId}
    private val profile=BizBusiness(id="flow-business",name="가상 사업장",industry="가상 업종",region="서울")
    private val e=BizEvidence("flow-evidence","flow-"+taskId,"fixture.pdf","증빙",42,"a".repeat(64))
    private val items=prep.filter{it.taskId==taskId}
    private val c=BizContext(profile,listOf(e),collectionItems=items)
    private val forms=BizLocalPreparationForms(fields.values.flatten().associate{it.id to it.label},
        BizFormDraft.eligible(taskId,refs,fields).associateWith{fields.getValue(it)})
    private val now=100000L
    private fun next(r:BizRecord,ctx:BizContext=c,at:Long=now)=BizPreparationFlow.state(task,r,ctx,forms,at)
    private fun stage(r:BizRecord,expected:BizPreparationFlow.Step,ctx:BizContext=c,at:Long=now) =
        assertEquals(taskId+" "+next(r,ctx,at).details,expected,next(r,ctx,at).next)
    @Test fun sequentialLocalPreparationAndInvalidation(){
        val s=BizPreparationFlow.Step.values().associateBy{it.name}
        var r=BizRecord(e.caseId,taskId,task.name)
        stage(r,s.getValue("BUSINESS"))
        r=r.copy(businessRef=profile.id)
        stage(r,s.getValue("INPUT"))
        assertEquals(task.inputs,next(r).missingInputs)
        r=r.copy(values=task.inputs.associateWith{"fixture 사용자 확인"})
        stage(r,s.getValue("COLLECTION"))
        assertTrue(items.isNotEmpty())
        assertEquals(items.size,next(r).missingSources.size)
        r=r.copy(collection=items.mapIndexed{index,item->item.inputId to BizCollection.mark(
            item,r,profile,c.evidence,emptyList(),if(index==0)"증빙파일" else "직접 확인",if(index==0)e.id else "","fixture 사용자 대조")}.toMap())
        if(taskId in BizAdOperationalPlan.tasks){
            stage(r,s.getValue("SPECIALIZED"))
            r=r.copy(adData=requireNotNull(bizAdCampaignFixture(taskId)))
        }
        if(taskId in BizRegistryReconcile.tasks){
            stage(r,s.getValue("REGISTRY"))
            r=r.copy(dossierData=requireNotNull(bizRegistryFixture(task,r,e)))
        }
        if(taskId in BizProcedureOps.tasks){
            stage(r,s.getValue("PROCEDURE"))
            r=r.copy(procedureData=requireNotNull(bizProcedureFixture(task,r,e)))
        }
        stage(r,s.getValue("DRAFT"))
        r=r.copy(draft=BizTools.draft(task,r))
        stage(r,s.getValue("REVIEW"))
        r=r.copy(draftReview=BizReview.acknowledge(task,r,c,now))
        val routes=BizPortalVariants.choices(taskId)
        val routeKey=if(routes.isEmpty())BizLocalPreparation.internalOnly else BizPortalVariants.primary
        if(routes.isNotEmpty()){
            stage(r,s.getValue("PORTAL"))
            // Internal-only acknowledgement must not be mistaken for official screen readiness.
            val internal=r.copy(localPreparation=BizLocalPreparation.mark(task,r,c,BizLocalPreparation.internalOnly,
                "fixture 공식 화면 대조 전",forms,true,now))
            stage(internal,s.getValue("PORTAL"))
            val route=routes.getValue(routeKey)
            var view=BizPortalVariants.view(r,routeKey)
            val prepared=BizCollection.prepare(task,view,profile,items,c.evidence,c.relatedRecords,forms.labels,routeKey)
            val groups=BizPortalTransfer.fields(task,view,c,route,forms.eligible)
            assertTrue(groups.isNotEmpty())
            groups.forEach{(id,rows)->
                var transfer=BizPortalTransfer.start(view,id,prepared,rows,true)
                rows.forEach{field->
                    val allowed=BizPortalTransfer.allowed(field)
                    val answer=when{
                        "공식 화면 확인" in allowed->"공식 화면 확인"
                        field.value.isNotBlank()->"대조 확인"
                        else->"미적용 확인"
                    }
                    transfer=BizPortalTransfer.mark(view,transfer,id,prepared,rows,field.id,answer)
                }
                view=BizPortalTransfer.remember(view,BizPortalTransfer.finish(view,transfer,id,prepared,rows,true))
            }
            view=view.copy(portalReviewPlan=BizPortalTransfer.finishPlan(view,prepared,groups,groups.keys,true))
            r=BizPortalVariants.store(r,routeKey,view)
            assertTrue(routeKey in next(r).reviewedRouteKeys)
        }
        stage(r,s.getValue("MARK"))
        r=r.copy(localPreparation=BizLocalPreparation.mark(task,r,c,routeKey,"",forms,true,now))
        val expected=if(routes.isEmpty()&&"portal_prepare" in task.allowed_tools)s.getValue("ROUTE_MISSING") else s.getValue("READY")
        stage(r,expected)
        assertTrue(next(r).internalPrepared)
        if(taskId in BizAdOperationalPlan.tasks){
            val changedPlan=r.copy(adData=r.adData?.copy(operationalPlan=null))
            stage(changedPlan,s.getValue("SPECIALIZED"))
            assertFalse(next(changedPlan).internalPrepared)
        }
        // Durable manual preparation does not become an external result, even after review expiry.
        stage(r,expected,at=now+BizReview.lifetime)
        assertEquals(0,next(r).currentReceiptCount)
        val receipt=BizReceipts.append(r,c,"접수 확인","가상 기관","fixture-ref","2027-01-02",e.id)
        assertEquals(1,next(receipt).currentReceiptCount)
        val modified=receipt.copy(draft="수정된 초안")
        stage(modified,s.getValue("REVIEW"))
        assertFalse(next(modified).internalPrepared)
        assertEquals(0,next(modified).currentReceiptCount)
        assertEquals(1,next(modified).historicalReceiptCount)
        stage(r,ctx=c.copy(evidence=emptyList()),expected=s.getValue("COLLECTION"))
        stage(r.copy(values=r.values-task.inputs.first()),s.getValue("INPUT"))
        stage(r,ctx=c.copy(profile=profile.copy(id="other")),expected=s.getValue("BUSINESS"))
    }
}
