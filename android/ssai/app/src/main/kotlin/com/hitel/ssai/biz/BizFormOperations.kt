package com.hitel.ssai.biz

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject

/** Existing source-derived form field IDs are preserved, never represented as live agency schemas. */
internal data class BizFormSpec(val source:BizResearchSource,val fields:List<BizFormField>)
internal object BizFormOperations {
    private val scope=mapOf(
        "insurance_data" to setOf("B036","B037","B043","B044"),
        "employment_docs" to setOf("B041","B048","B049"),
        "legal_document_data" to setOf("B015","B047","B063","B064","B065","B067","B069"),
        "permit_check" to setOf("B077","B078","B081","B082","B083","B084","B090","B091","B092"),
        "permit_data" to setOf("B078","B079","B081","B082","B083","B085","B091","B092"),
        "immigration_data" to setOf("B086","B087","B088","B089")
    )
    val handlers=scope.keys
    fun supports(t:BizTask,n:String)=n in t.allowed_tools&&t.id in scope[n].orEmpty()
    fun specs(context:Context,t:BizTask):List<BizFormSpec>{
        val refs=BizReferences.read(context)
        val fields=BizFormDraft.read(context)
        return BizFormDraft.eligible(t.id,refs,fields).mapNotNull{id->
            val source=refs.sources[id]?:return@mapNotNull null
            BizFormSpec(source,fields.getValue(id))
        }
    }
    fun fieldSummary(spec:BizFormSpec,values:Map<String,String>):Map<String,Any>{
        val fields=spec.fields
        require(fields.isNotEmpty()&&fields.map{it.id}.distinct().size==fields.size)
        return mapOf("form_source_id" to spec.source.id,"candidate_fields" to fields.size,
            "populated_fields" to fields.count{!values[it.id].isNullOrBlank()},
            "unfilled_field_ids" to fields.filter{values[it.id].isNullOrBlank()}.map{it.id},
            "official_requiredness_verified" to false)
    }
    fun exportJson(t:BizTask,spec:BizFormSpec,values:Map<String,String>):String{
        val fields=spec.fields
        require(fields.isNotEmpty()&&fields.map{it.id}.distinct().size==fields.size)
        val data=mapOf("schema" to "ssai-form-review-v1","task_id" to t.id,"task_name" to t.name,
            "source_id" to spec.source.id,"source_title" to spec.source.title,"source_url" to spec.source.url,
            "source_sha256" to spec.source.sha256,"source_correction" to spec.source.correction,
            "official_submission_format" to false,"official_requiredness_verified" to false,
            "research_example_only" to BizFormDraft.exampleOnly(t.id),
            "fields" to fields.map{f->mapOf("field_id" to f.id,"source_page" to f.page,"group" to f.group,
                "label" to f.label,"kind" to f.kind,"condition" to f.condition,"basis" to f.basis,
                "value" to values[f.id].orEmpty(),"populated" to !values[f.id].isNullOrBlank())})
        return Gson().toJson(data)
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked(msg:String)=Triple<String,String,Any?>("blocked",msg,null)
        fun ref(k:String)=a.get(k)?.asString==r.id
        fun kind(k:String)=a.get(k)?.asString==t.id
        fun rule()=a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
        fun evidence():Boolean{
            val refs=a.getAsJsonArray("evidence_refs").map{it.asString}
            return refs.distinct().size==refs.size&&refs.all{id->c.evidence.any{it.caseId==r.id&&it.id==id}}
        }
        if(t.id!=r.taskId||!supports(t,n)||!ref("case_ref"))return blocked("업무 범위에 해당하지 않습니다.")
        val valid=when(n){
            "insurance_data"->ref("worker_data_ref")&&kind("event_kind")&&rule()
            "employment_docs"->ref("worker_data_ref")&&kind("document_kind")&&rule()
            "legal_document_data"->ref("facts_ref")&&kind("document_kind")&&rule()
            "permit_check"->r.businessRef!=null&&r.businessRef==c.profile?.id&&a.get("profile_ref")?.asString==r.businessRef&&kind("permit_kind")&&rule()
            "permit_data"->a.get("requirements_ref")?.asString==BizTools.researchRuleRef&&a.getAsJsonArray("record_refs").map{it.asString}==listOf(r.id)&&kind("permit_kind")
            "immigration_data"->ref("subject_ref")&&kind("event_kind")&&rule()&&evidence()
            else->false
        }
        if(!valid)return blocked("현재 업무·조사자료 참조만 허용합니다.")
        if(r.permitCaseLink!=null&&n in setOf("permit_check","permit_data")){
            val scope=BizPermitCase.resolve(r,c.profile)?:return blocked("개별 업종 인허가 원본 검토를 재확인하십시오.")
            val rule=requireNotNull(BizIndustryPermit.rule(scope.ruleId))
            return Triple("needs_review","개별 업종 인허가의 공개 조사 자료입니다. 공식 양식 생성 또는 기관 확인은 아닙니다.",
                mapOf("industry_id" to scope.industryId,"permit_rule_id" to rule.id,"permit_title" to rule.title,
                    "authority_candidate" to rule.authority,"missing_permit_items" to BizPermitCase.missing(r,c.profile),
                    "public_routes" to BizPermitCase.routes(r).values,"document_guide" to BizPermitDocuments.guide(rule.id),
                    "official_payload_generated" to false,"agency_verified" to false))
        }
        val forms=c.formSpecs
        if(forms.isEmpty())return Triple("needs_input","현재 업무의 검증 가능한 조사 서식 목록이 없습니다.",null)
        val missing=BizTools.missing(t,r)
        val values=r.formInputs.orEmpty()
        return runCatching{
            val summary=forms.map{fieldSummary(it,values)}
            Triple<String,String,Any?>("needs_review","조사 원문과 연결된 서식 입력 자료의 작성 상태입니다. 실제 기관 신고양식·법정 요건 또는 접수 검증이 아닙니다.",
                mapOf("task_id" to t.id,"missing_task_input_candidates" to missing,"related_forms" to summary,
                    "related_forms_are_examples_only" to BizFormDraft.exampleOnly(t.id),
                    "official_payload_generated" to false,"agency_verified" to false))
        }.getOrElse{blocked("서식 필드 기록을 확인하지 못했습니다.")}
    }
}
