package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import com.hitel.ssai.*

@Composable internal fun BizHiringPanel(task:BizTask,data:BizHireData,enabled:Boolean,update:(BizHireData)->Unit,save:()->Unit){
    if(!BizHiring.enabled(task))return
    var report by remember(data){mutableStateOf("")}
    var notice by remember{mutableStateOf("")}
    fun edit(d:BizHireData){if(enabled)update(d)}
    Section("채용 절차 기록 및 면접 준비")
    Hint("지원자의 실명·연락처·지원서 원문·건강 등 개인 정보를 입력하지 마세요. 사업주가 확인한 상태를 직접 기록하고 AI에는 건수만 제공합니다. AI가 채용 결정을 내리지 않습니다.")
    Input("직무",data.position,{edit(data.copy(position=it.take(200)))})
    Input("실제 담당 업무",data.duties,{edit(data.copy(duties=it.take(1000)))},multi=true)
    data.rows.forEachIndexed{i,r->
        CardBlock{
            Label(r.code,14f,700)
            BizHiring.stages.chunked(2).forEach{row->Row{row.forEach{s->Pill(s,r.stage==s){edit(data.copy(rows=data.rows.mapIndexed{j,v->if(i==j)v.copy(stage=s)else v}))}}}}
            Input("확인된 면접 날짜",r.interviewDate,{v->edit(data.copy(rows=data.rows.mapIndexed{j,a->if(i==j)a.copy(interviewDate=v.take(10))else a}))},placeholder="YYYY-MM-DD")
            Input("확인된 입사 준비 날짜",r.onboardingDate,{v->edit(data.copy(rows=data.rows.mapIndexed{j,a->if(i==j)a.copy(onboardingDate=v.take(10))else a}))},placeholder="YYYY-MM-DD")
            Secondary("내부 행 삭제",enabled){edit(data.copy(rows=data.rows.filterIndexed{j,_->j!=i}))}
        }
    }
    Secondary("익명 지원자 행 추가",enabled&&data.rows.size<100){
        val next=(1..1000000).firstOrNull{n->data.rows.none{it.code=="A-$n"}}?:return@Secondary
        edit(data.copy(rows=data.rows+BizHireRow(code="A-$next")))
    }
    Primary("채용 기록 저장",enabled){
        runCatching{BizHiring.check(data)}.onSuccess{save();notice="내부 기록을 저장했습니다."}.onFailure{notice=it.message.orEmpty()}
    }
    Secondary("지원 절차 현황 집계",enabled){
        runCatching{BizHiring.counts(data)}.onSuccess{report=it.entries.joinToString("\n"){(k,v)->"$k: $v"}}.onFailure{notice=it.message.orEmpty()}
    }
    if("interview_pack" in task.allowed_tools)Secondary("공통 면접 질문 만들기",enabled){
        runCatching{BizHiring.interview(data)}.onSuccess{report=it}.onFailure{notice=it.message.orEmpty()}
    }
    if("onboarding_pack" in task.allowed_tools)Secondary("입사 준비 목록 만들기",enabled){
        runCatching{BizHiring.onboarding(data)}.onSuccess{report=it}.onFailure{notice=it.message.orEmpty()}
    }
    if(report.isNotBlank())CardBlock{SelectionContainer{Text(report)}}
    if(notice.isNotBlank())Hint(notice)
}
