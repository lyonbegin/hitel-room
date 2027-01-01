package com.hitel.ssai.biz
import com.google.gson.JsonObject

internal data class BizHireStatusData(val businessRef:String,val state:String,val checkedAt:Long,val applicationCount:Int?=null)
internal object BizHireStatus{
    val handlers=setOf("hire_post_status")
    fun valid(data:BizHireStatusData,linked:String?,now:Long=System.currentTimeMillis())=
        !linked.isNullOrBlank()&&data.businessRef==linked&&data.state in setOf("missing","open","closed")&&
            (data.applicationCount==null||data.applicationCount>=0&&data.state!="missing")&&data.checkedAt>0&&now-data.checkedAt in 0..600000L
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||"hire_post_status" !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("post_ref")?.asString!=r.id)
            return Triple("blocked","현재 업무의 자체 채용공고 상태만 허용합니다.",null)
        val d=r.hireStatusData
        if(d==null||r.businessRef!=c.profile?.id||!valid(d,r.businessRef))return Triple("needs_input","사업장을 연결하고 자체 채용 서버에서 게시 상태를 다시 조회하십시오.",null)
        return Triple("needs_review","SSAI 자체 채용 서버 응답 상태입니다. 고용24 등 다른 매체 게시·심사 여부는 확인하지 않았습니다.",
            mapOf("provider" to "ssai_direct_hire","state" to d.state,"checked_at" to d.checkedAt,
                "application_count" to d.applicationCount,"external_job_board_verified" to false))
    }
}
