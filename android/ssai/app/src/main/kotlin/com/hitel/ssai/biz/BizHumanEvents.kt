package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

internal data class BizHumanEvent(
    val id:String=UUID.randomUUID().toString(),val businessRef:String="",val kind:String="",
    val date:String="",val actor:String="",val note:String="",val evidence:Map<String,String> = emptyMap()
)
internal object BizHumanEvents {
    private val kinds=mapOf(
        "B040" to listOf("근로계약서 작성","계약서 교부 기록","변경 계약 확인"),
        "B041" to listOf("개정안 작성","의견 청취 기록","동의 절차 기록","신고 결과 확인"),
        "B056" to listOf("발기인 회의 기록","정관 검토","설립등기 결과 확인"),
        "B057" to listOf("이전 결정 기록","이전 장소 확인","변경등기 결과 확인"),
        "B058" to listOf("선임·퇴임 의결 기록","취임 승낙서 확인","변경등기 결과 확인"),
        "B059" to listOf("변경안 검토","변경 의결 기록","변경등기 결과 확인"),
        "B060" to listOf("자본 변경 의결 기록","납입 증빙 확인","변경등기 결과 확인"),
        "B061" to listOf("지점 설치·폐지 결정","지점 운영 확인","등기 결과 확인"),
        "B062" to listOf("해산 의결 기록","청산 절차 기록","청산종결 결과 확인"),
        "B086" to listOf("안내 전달","방문·예약 사실 기록","등록 결과 확인"),
        "B092" to listOf("시설 확인","위생 관련 자료 확인","영업 신고 결과 확인"),
        "B095" to listOf("면접 일정 안내","면접 진행 기록","면접 후속 연락"),
        "B096" to listOf("사용자가 결정한 결과 안내","입사 조건 전달","입사 의사 확인"),
        "B097" to listOf("구인 요청 확인","모집 진행 기록","진행 결과 인계"),
        "B100" to listOf("근무 조건 안내","출근 여부 기록","업무 종료 기록"),
        "B101" to listOf("모집 조건 안내","후속 연락 기록","모집 종료 기록"),
        "B106" to listOf("평가표 작성 기록","사람의 검토 완료 기록","평가표 보관 확인")
    )
    fun kinds(taskId:String)=kinds[taskId].orEmpty()
    fun supports(t:BizTask,n:String)=n=="field_record"&&n in t.allowed_tools&&kinds(t.id).isNotEmpty()
    fun validate(t:BizTask,r:BizRecord,c:BizContext,e:BizHumanEvent,today:LocalDate=LocalDate.now(ZoneId.of("Asia/Seoul"))){
        require(supports(t,"field_record")&&t.id==r.taskId&&r.businessRef!=null&&r.businessRef==c.profile?.id&&e.businessRef==r.businessRef){"선택 업무·사업장 확인 필요"}
        require(e.id.matches(Regex("[0-9a-f-]{36}"))&&e.kind in kinds(t.id)){"기록 종류 확인 필요"}
        require(BizCommon.validDate(e.date)&&!LocalDate.parse(e.date).isAfter(today)){"이미 수행한 일의 실제 기록일을 입력하십시오."}
        require(e.actor.isNotBlank()&&e.actor.length<=80&&e.note.isNotBlank()&&e.note.length<=500){"기록자 표시명 및 사실 요약 확인 필요"}
        require(e.evidence.size<=10&&e.evidence.all{(id,hash)->hash.matches(Regex("[0-9a-f]{64}"))&&c.evidence.any{it.caseId==r.id&&it.id==id&&it.sha256==hash}}){"연결 증빙 변경·삭제 또는 한도 초과"}
    }
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        if(a.get("case_ref")?.asString!=r.id||a.get("actor_ref")?.asString!="user_recorded"||!supports(t,"field_record"))return Triple("blocked","현재 업무의 사용자 작성 기록만 허용합니다.",null)
        val e=r.humanEvents.orEmpty().singleOrNull{it.id==a.get("record_kind")?.asString&&it.businessRef==r.businessRef}
            ?:return Triple("needs_input","먼저 실제 수행한 일을 직접 기록하십시오.",null)
        val refs=a.getAsJsonArray("evidence_refs").map{it.asString}
        if(a.get("observed_at")?.asString!=e.date||refs.size!=e.evidence.size||refs.toSet()!=e.evidence.keys)return Triple("blocked","기록일 또는 연결 증빙 불일치",null)
        return runCatching{
            validate(t,r,c,e)
            Triple<String,String,Any?>("needs_review","사용자 기록 및 현재 연결 증빙 메타데이터입니다. 실행 사실·증빙 진위·절차 적법성은 인증하지 않습니다.",mapOf("record_ref" to e.id,"kind" to e.kind,"date" to e.date,"evidence_count" to refs.size,"user_recorded" to true,"externally_verified" to false))
        }.getOrElse{Triple("needs_input",it.message?:"기록 재확인 필요",null)}
    }
}
