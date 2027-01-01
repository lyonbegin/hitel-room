package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizApplicantData(val role:String="",val experience:String="",val education:String="",val skills:String="",val projects:String="",val motivation:String="",val confirmed:Boolean=false)
internal object BizApplicant {
    fun supports(t:BizTask,n:String)=t.id=="B110"&&n in t.allowed_tools&&n in setOf("candidate_intake","candidate_summary")
    fun missing(d:BizApplicantData)=listOf("지원 직무" to d.role,"경력 또는 신입" to d.experience,"교육 또는 없음" to d.education,"직무 기술 또는 없음" to d.skills).filter{it.second.isBlank()}.map{it.first}
    fun validate(d:BizApplicantData){
        require(d.role.length<=120&&listOf(d.experience,d.education,d.skills,d.projects,d.motivation).all{it.length<=4000})
        require(missing(d).isEmpty()){"지원 직무와 경력·교육·기술을 확인하십시오."}
    }
    fun draft(d:BizApplicantData):String{
        validate(d);require(d.confirmed)
        return buildString{
            appendLine("[구직자 본인 확인 자료를 기반으로 한 지원서 검토용 초안]")
            appendLine("지원 직무: "+d.role)
            appendLine("\n경력\n"+d.experience)
            appendLine("\n교육\n"+d.education)
            appendLine("\n직무 기술\n"+d.skills)
            if(d.projects.isNotBlank())appendLine("\n수행 활동·결과\n"+d.projects)
            if(d.motivation.isNotBlank())appendLine("\n지원 동기\n"+d.motivation)
            appendLine("\n제출 전에 실제 이력, 지원처 요구 양식, 개인정보 및 첨부를 본인이 확인하십시오.")
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        val key=if(n=="candidate_intake")"application_refs" else "candidate_refs"
        if(!supports(t,n)||r.taskId!=t.id||a.get("case_ref")?.asString!=r.id||a.get("job_ref")?.asString!=r.id||a.getAsJsonArray(key).map{it.asString}!=listOf(r.id))
            return Triple("blocked","본인 지원서 준비 업무만 허용합니다.",null)
        val d=r.applicantData?:BizApplicantData()
        val missing=missing(d)
        if(!d.confirmed||missing.isNotEmpty())return Triple("needs_input","구직자 본인이 실제 자료를 확인하십시오.",mapOf("missing" to missing,"user_confirmed" to false))
        return runCatching{validate(d);Triple<String,String,Any?>("needs_review","본인 지원서의 사실 항목 작성 상태입니다. 지원서 원문·개인정보·채용 평가·합격 및 외부 접수는 반환하지 않습니다.",
            mapOf("user_confirmed" to true,"completed_sections" to listOf(d.role,d.experience,d.education,d.skills,d.projects,d.motivation).count{it.isNotBlank()},"local_draft_available" to true,"submitted" to false))}
            .getOrElse{Triple("needs_input","자료 범위를 확인하십시오.",null)}
    }
}
