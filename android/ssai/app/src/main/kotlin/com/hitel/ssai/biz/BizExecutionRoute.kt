package com.hitel.ssai.biz
import com.google.gson.JsonObject

/** AI can request a case-scoped route; actual provider writes remain behind the native confirmation. */
internal object BizExecutionRoute{
    val handlers=setOf("hire_post_apply","campaign_apply")
    val allowedRoutes=setOf("hire_provider","ad_provider","message_device","calendar_device","official_portal","payment_review")
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("action_ref")?.asString!=r.id||
            a.get("approval_ref")?.asString!="device_user_confirmation")return Triple("blocked","현재 업무의 사용자 확인 화면만 연결할 수 있습니다.",null)
        if(r.businessRef==null||r.businessRef!=c.profile?.id)return Triple("needs_input","사업장을 연결하십시오.",null)
        return when(n){
            "hire_post_apply"->{
                val previous=r.hireStatusData?.takeIf{BizHireStatus.valid(it,r.businessRef)}
                Triple("needs_review","실제 자체 채용서버 게시·마감 화면으로 이동해 운영 서버 인증 및 내용을 확인하십시오. AI 호출 자체로는 게시하지 않습니다.",
                    mapOf("route" to "hire_provider","latest_server_state" to (previous?.state?:"not_checked"),"executed_by_this_call" to false))
            }
            "campaign_apply"->Triple("needs_review","네이버 검색광고의 실제 등록·집행·중지 화면으로 이동해 계정, 대상, 예산과 최종 확인을 수행하십시오. AI 호출 자체로는 변경하지 않습니다.",
                mapOf("route" to "ad_provider","journal_state_counts" to r.adExecutionStates.orEmpty(),"executed_by_this_call" to false))
            else->Triple("blocked","미지원",null)
        }
    }
    fun route(result:JsonObject):String?{
        if(result.get("status")?.asString!="needs_review")return null
        return result.get("data")?.takeIf{it.isJsonObject}?.asJsonObject?.get("route")?.takeIf{it.isJsonPrimitive&&it.asJsonPrimitive.isString}?.asString?.takeIf{it in allowedRoutes}
    }
}
