package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate
import java.util.UUID

internal data class BizBusiness(
    val id:String=UUID.randomUUID().toString(),val name:String="",val industry:String="",
    val region:String="",val entityKind:String="",val staffBand:String="",val ops:BizBusinessOps?=null
){
    fun fields()=mapOf("name" to name,"industry" to industry,"region" to region,
        "entity_kind" to entityKind,"staff_band" to staffBand)
}
internal data class BizEvidence(val id:String,val caseId:String,val label:String,val kind:String,
    val size:Long,val sha256:String,val importedAt:Long=System.currentTimeMillis())
internal data class BizDeadline(val id:String=UUID.randomUUID().toString(),val title:String,
    val date:String,val source:String)
internal data class BizContext(val profile:BizBusiness?=null,val evidence:List<BizEvidence> = emptyList(),val formSpecs:List<BizFormSpec> = emptyList(),
    val collectionItems:List<BizPrepSource> = emptyList(),val relatedRecords:List<BizRecord> = emptyList())

/** Read user-entered information only. The selected case is the access boundary. */
internal object BizCommon {
    val handlers=setOf("profile_read","evidence_ingest","record_link","deadline_plan")
    val kinds=listOf("증빙","계약","신고서","고지·영수증","현장기록","기타")
    fun validDate(value:String):Boolean=runCatching{
        value.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))&&LocalDate.parse(value).year in 1900..2200
    }.getOrDefault(false)
    fun invoke(record:BizRecord,name:String,args:JsonObject,context:BizContext):Triple<String,String,Any?>{
        fun blocked(s:String)=Triple<String,String,Any?>("blocked",s,null)
        fun need(s:String)=Triple<String,String,Any?>("needs_input",s,null)
        fun out(s:String,data:Any)=Triple<String,String,Any?>("needs_review",s,data)
        fun arg(k:String)=args.get(k).asString
        fun refs(k:String)=args.getAsJsonArray(k).map{it.asString}
        val evidence=context.evidence.filter{it.caseId==record.id}.associateBy{it.id}
        fun metadata(rows:List<BizEvidence>)=rows.map{mapOf("evidence_ref" to it.id,"kind" to it.kind,"bytes" to it.size)}
        return when(name){
            "profile_read"->{
                val p=context.profile?:return need("사용자가 사업장 정보를 먼저 선택해야 합니다.")
                if(p.id!=record.businessRef || arg("business_ref")!=p.id)return blocked("선택된 사업장 이외의 자료 접근 금지")
                val fieldNames=refs("requested_fields")
                if(fieldNames.isEmpty()||fieldNames.any{it !in p.fields()})return blocked("정해진 사업장 필드만 읽을 수 있습니다.")
                out("사업주가 입력한 정보이며 등록신고 또는 자격 확인 결과가 아닙니다.",p.fields().filterKeys{it in fieldNames})
            }
            "evidence_ingest"->{
                if(arg("case_ref")!=record.id)return blocked("업무 참조 불일치")
                val ids=refs("file_refs")
                if(ids.isEmpty())return need("업무에 직접 파일을 첨부해 주세요.")
                if(ids.distinct().size!=ids.size||ids.any{it !in evidence})return blocked("업무에 첨부된 파일만 확인할 수 있습니다.")
                val rows=ids.map{evidence.getValue(it)}
                if(rows.any{it.kind!=arg("evidence_kind")})return blocked("사용자가 지정한 증빙 종류와 불일치")
                out("암호화 보관된 첨부파일의 메타데이터입니다. 내용·진위는 검증하지 않았습니다.",metadata(rows))
            }
            "record_link"->{
                if(arg("case_ref")!=record.id||arg("link_kind")!="evidence")return blocked("업무 증빙 연결만 조회할 수 있습니다.")
                val ids=refs("record_refs")
                if(ids.isEmpty()||ids.distinct().size!=ids.size||ids.any{it !in evidence})return blocked("현재 업무에 연결된 증빙만 허용")
                out("이미 사용자가 연결한 자료입니다. AI가 새 연결을 추가하지 않습니다.",metadata(ids.map{evidence.getValue(it)}))
            }
            "deadline_plan"->{
                if(arg("case_ref")!=record.id||arg("rule_set_ref")!="user_provided")return blocked("법정 기한 자동 산정은 미연동")
                val d=record.deadlines.orEmpty().firstOrNull{it.id==arg("event_ref")}?:return need("사용자가 확인한 일정이 필요합니다.")
                if(!validDate(d.date))return blocked("유효하지 않은 날짜")
                out("사용자 기록 일정; 법정기한 확인·캘린더 알림 설정 아님",mapOf("event_ref" to d.id,"date" to d.date))
            }
            else->blocked("미구현")
        }
    }
}

