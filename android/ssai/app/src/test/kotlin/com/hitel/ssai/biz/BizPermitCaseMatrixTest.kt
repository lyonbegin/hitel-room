package com.hitel.ssai.biz

import com.google.gson.Gson
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** All platform IDs; candidate linkage is not a legal determination. */
@RunWith(Parameterized::class)
class BizPermitCaseMatrixTest(private val industryId:String){
    companion object{
        private val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        private val catalog=BizIndustryCatalog.read{File(dir,it).readText()}
        private val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).associateBy{it.id}
        @JvmStatic @Parameterized.Parameters(name="{0}")
        fun cases():Collection<Array<String>> = catalog.entries.map{arrayOf(it.id)}.also{require(it.size==899)}
    }
    @Test fun candidateIdentityAndScopedReadiness(){
        val entry=catalog.entries.single{it.id==industryId}
        val item=BizIndustryPermitMapping.review(entry)
        val initial=BizBusiness(id="fixture-"+industryId,ops=BizBusinessOps(industrySourceIds=listOf(industryId)))
        if(item.candidates.isEmpty()){
            assertTrue(BizIndustryPermit.rules.none{BizIndustryPermitMapping.candidate(industryId,it.id)!=null})
            assertTrue(runCatching{BizScopedPermit.update(initial,industryId,"academy",
                BizIndustryPermitCheck("실제 영업 해당",checkedOn="2027-01-02"),true)}.isFailure)
            return
        }
        item.candidates.forEach{candidate->
            val rule=requireNotNull(BizIndustryPermit.rule(candidate.ruleId))
            val task=tasks.getValue(rule.taskId)
            val incomplete=BizIndustryPermitCheck("실제 영업 해당",checkedOn="2027-01-02")
            val p0=initial.copy(ops=BizScopedPermit.update(initial,industryId,rule.id,incomplete,true))
            val s0=requireNotNull(BizScopedPermit.saved(p0,industryId,rule.id))
            val r0=BizRecord("case",task.id,task.name,businessRef=p0.id,draft=BizScopedPermit.draft(p0,entry,rule,s0),
                permitCaseLink=BizPermitCase.bind(p0,s0,task.id))
            assertEquals(s0,BizPermitCase.resolve(r0,p0))
            assertTrue(BizPermitCase.missing(r0,p0).isNotEmpty())
            assertEquals(BizPreparationFlow.Step.PERMIT,BizPreparationFlow.state(task,r0,BizContext(p0),null).next)
            val checked=incomplete.copy(checks=rule.fields.associateWith{"자료 확인"},
                documentChecks=BizPermitDocuments.guide(rule.id)?.documents.orEmpty().associate{it.id to "자료 확인"})
            val p=initial.copy(ops=BizScopedPermit.update(initial,industryId,rule.id,checked,true))
            val s=requireNotNull(BizScopedPermit.saved(p,industryId,rule.id))
            val link=BizPermitCase.bind(p,s,task.id)
            val r=r0.copy(draft=BizScopedPermit.draft(p,entry,rule,s),permitCaseLink=link)
            BizPermitCase.validate(r)
            assertEquals(link,Gson().fromJson(Gson().toJson(r),BizRecord::class.java).permitCaseLink)
            assertEquals(s,BizPermitCase.resolve(r,p))
            assertTrue(BizPermitCase.draft(task,r,p).contains(rule.title))
            assertTrue(BizPermitCase.draft(task,r,p).contains(industryId))
            assertTrue(runCatching{BizPermitCase.draft(task,r,p0)}.isFailure)
            assertTrue(BizPermitCase.missing(r,p).isEmpty())
            assertNull(BizPermitCase.resolve(r,p.copy(id="other")))
            assertNull(BizPermitCase.resolve(r,p.copy(region="다른 지역")))
            assertNull(BizPermitCase.resolve(r,p.copy(ops=p.ops!!.copy(industrySourceIds=emptyList()))))
            assertNull(BizPermitCase.resolve(r,p0))
            assertTrue(runCatching{BizCaseScope.validate(r,r.copy(permitCaseLink=null))}.isFailure)
            assertTrue(runCatching{BizPermitCase.bind(p,s,"B000")}.isFailure)
            val event=BizScopedPermit.event(p,entry,rule,s,"2027-02-01","fixture",true)
            assertEquals(link.scopeHash,event.permitScopeFingerprint)
            assertTrue(BizScopedPermit.eventCurrent(p,event))
            val routes=BizPermitCase.routes(r)
            assertEquals(BizPermitRoutes.options(rule.id).toSet(),routes.values.toSet())
            assertNull(BizPermitCase.routeDigest(r,BizContext(p),BizPortalVariants.primary))
            routes.keys.forEach{key->
                assertTrue(runCatching{BizPermitCase.review(r,BizContext(p),key,"",true)}.isFailure)
                assertTrue(runCatching{BizPermitCase.review(r,BizContext(p),key,"fixture",false)}.isFailure)
                val mark=BizPermitCase.review(r,BizContext(p),key,"fixture 사용자 직접 대조",true)
                val reviewed=r.copy(permitCaseRouteReview=mark)
                assertEquals(mark.digest,BizPermitCase.routeDigest(reviewed,BizContext(p),key))
                assertNull(BizPermitCase.routeDigest(reviewed.copy(draft="바뀐 문서"),BizContext(p),key))
                assertNull(BizPermitCase.routeDigest(reviewed,BizContext(p0),key))
                assertNull(BizPermitCase.routeDigest(reviewed,BizContext(p),"other"))
            }
        }
    }
}
