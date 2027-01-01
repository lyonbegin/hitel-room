package com.hitel.ssai.biz
import androidx.compose.runtime.*
import com.hitel.ssai.*

@Composable internal fun BizOccupationalPanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizOccupationalData,busy:Boolean,update:(BizOccupationalData)->Unit,save:()->Boolean){
    var notice by remember{mutableStateOf("")}
    if("health_exam_plan" in task.allowed_tools||"health_work_action" in task.allowed_tools){
        val h=d.health
        Section("건강관리 계획·실시·후속조치 집계")
        Hint("기관·전문가가 확정한 계획/실적의 비식별 인원만 기록하십시오. 성명, 연락처, 질병, 증상, 진단 결과, 개인별 업무 제한은 입력하거나 첨부하지 마십시오.")
        fun change(v:BizHealthAggregate){if(!busy)update(d.copy(health=v.copy(confirmed=false)))}
        Input("집계 기준일",h.date,{change(h.copy(date=it.take(10)))},placeholder="YYYY-MM-DD")
        Input("기관 확인 대상 인원",h.planned,{change(h.copy(planned=it.take(6)))})
        Input("실시 확인 인원",h.attended,{change(h.copy(attended=it.take(6)))})
        Input("전문기관 후속 확인 대상 인원",h.followup,{change(h.copy(followup=it.take(6)))})
        Input("후속 절차 완료 기록 인원",h.followupClosed,{change(h.copy(followupClosed=it.take(6)))})
        ctx.evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,h.evidenceRef==e.id){change(h.copy(evidenceRef=e.id,evidenceHash=e.sha256))}}
        Primary("비식별 집계 확인",!busy){
            runCatching{
                val next=h.copy(confirmed=true);BizOccupationalRecords.health(next,false)
                require(ctx.evidence.any{it.caseId==record.id&&it.id==next.evidenceRef&&it.sha256==next.evidenceHash}){"비식별 집계 증빙을 선택하십시오."};next
            }.onSuccess{update(d.copy(health=it));notice=if(save())"집계를 저장했습니다." else "저장 실패."}.onFailure{notice=it.message?:"집계 확인 필요"}
        }
        if(h.confirmed)runCatching{BizOccupationalRecords.health(h,false)}.onSuccess{v->Hint("미실시 "+v["not_attended"]+"명 · 후속 절차 미완료 "+v["followup_open"]+"명")}
    }
    if("ergonomic_review" in task.allowed_tools){
        val e=d.ergo
        Section("공정별 실제 관찰시간·반복횟수·하중 대조")
        Hint("중복되지 않는 관찰 시간으로 입력하십시오. 개별 작업자·증상·건강정보 및 법정 위험 판정은 기록하지 않습니다.")
        fun change(v:BizErgoData){if(!busy)update(d.copy(ergo=v.copy(confirmed=false)))}
        Input("관찰 날짜",e.observationDate,{change(e.copy(observationDate=it.take(10)))},placeholder="YYYY-MM-DD")
        Input("관찰 기준 총 근무시간(분)",e.shiftMinutes,{change(e.copy(shiftMinutes=it.take(4)))})
        e.rows.forEachIndexed{i,row->
            fun edit(next:BizErgoRow){change(e.copy(rows=e.rows.mapIndexed{j,v->if(j==i)next else v}))}
            CardBlock{
                Input("공정명",row.operation,{edit(row.copy(operation=it.take(120)))})
                Input("관찰시간(분)",row.minutes,{edit(row.copy(minutes=it.take(4)))})
                Input("반복동작 관찰 횟수",row.repetitions,{edit(row.copy(repetitions=it.take(6)))})
                Input("확인된 최대 하중(kg, 선택)",row.loadKg,{edit(row.copy(loadKg=it.take(9)))})
                Secondary("공정 삭제",!busy){change(e.copy(rows=e.rows.filterIndexed{j,_->j!=i}))}
            }
        }
        Secondary("공정 추가",!busy&&e.rows.size<30){change(e.copy(rows=e.rows+BizErgoRow()))}
        Input("비식별 설문 대상 수 (없으면 0)",e.surveyTotal,{change(e.copy(surveyTotal=it.take(6)))})
        Input("설문 응답 수 (없으면 0)",e.surveyResponses,{change(e.copy(surveyResponses=it.take(6)))})
        Primary("관찰 수치 대조 및 저장",!busy){
            runCatching{val next=e.copy(confirmed=true);BizOccupationalRecords.ergo(next);next}
                .onSuccess{update(d.copy(ergo=it));notice=if(save())"관찰자료를 저장했습니다." else "저장 실패."}.onFailure{notice=it.message?:"관찰자료 확인 필요"}
        }
        if(e.confirmed)runCatching{BizOccupationalRecords.ergo(e)}.onSuccess{v->Hint("관찰 "+v["observation_minutes"]+"분 · 남은 기준시간 "+v["remaining_shift_minutes"]+"분 · 반복 "+v["repetitions"]+"회")}
    }
    if(notice.isNotBlank())Hint(notice)
}
