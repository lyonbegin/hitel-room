package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.foundation.text.selection.SelectionContainer
import com.hitel.ssai.*

@Composable internal fun BizAdsPanel(task:BizTask,data:BizAdData,enabled:Boolean,update:(BizAdData)->Unit,save:()->Unit){
    if(!BizAds.enabled(task))return
    var notice by remember{mutableStateOf("")}
    var report by remember(data){mutableStateOf("")}
    fun edit(d:BizAdData){
        if(enabled){
            val updated=if(d.budget!=data.budget||d.channel!=data.channel||d.start!=data.start||d.end!=data.end||d.targeting!=data.targeting||d.change!=data.change||d.goal!=data.goal||d.creative!=data.creative||d.product!=data.product||d.landing!=data.landing||d.offer!=data.offer||d.format!=data.format||d.rights!=data.rights)
                d.copy(operationalPlan=d.operationalPlan?.copy(confirmed=false)) else d
            update(updated)
        }
    }
    Section("광고 소재와 캠페인")
    Hint("확인된 상품 정보와 매체 설정을 기록합니다. 실제 광고를 게시하거나 비용을 결제하지 않습니다.")
    Input("광고 매체",data.channel,{edit(data.copy(channel=it.take(100)))})
    Input("상품·서비스",data.product,{edit(data.copy(product=it.take(300)))})
    Input("실제 가격·혜택",data.offer,{edit(data.copy(offer=it.take(1000)))},multi=true)
    Input("랜딩 페이지",data.landing,{edit(data.copy(landing=it.take(500)))})
    Input("소재 형식",data.format,{edit(data.copy(format=it.take(100)))})
    Input("권리 확인 내용",data.rights,{edit(data.copy(rights=it.take(500)))})
    Secondary("기초 광고 문구 만들기",enabled){
        runCatching{BizAds.creative(data)}.onSuccess{edit(data.copy(creative=it));notice="검토용 문구만 작성했습니다."}.onFailure{notice=it.message.orEmpty()}
    }
    Input("소재 문구",data.creative,{edit(data.copy(creative=it.take(4000)))},multi=true)
    if("campaign_prepare" in task.allowed_tools){
        Input("광고 목적",data.goal,{edit(data.copy(goal=it.take(200)))})
        Input("설정·변경 내용",data.change,{edit(data.copy(change=it.take(500)))})
        Input("노출 지역·시간·조건",data.targeting,{edit(data.copy(targeting=it.take(400)))},multi=true)
        Input("시작일",data.start,{edit(data.copy(start=it.take(10)))},placeholder="YYYY-MM-DD")
        Input("종료일",data.end,{edit(data.copy(end=it.take(10)))},placeholder="YYYY-MM-DD")
        Input("사용자가 확인한 총 예산 상한(원)",data.budget,{edit(data.copy(budget=it.take(12)))})
        BizAdOperationalPlan.spec(task.id)?.let{spec->
            val p=data.operationalPlan?:BizAdPlanData()
            fun plan(next:BizAdPlanData){edit(data.copy(operationalPlan=next.copy(confirmed=false)))}
            Section("업무별 세부 설정")
            Input("광고 캠페인·그룹 식별자 (인증정보 제외)",p.targetRef,{plan(p.copy(targetRef=it.take(160)))})
            Input(spec.rowsLabel,p.rows,{plan(p.copy(rows=it.take(30000)))},multi=true,placeholder=spec.rowsHint)
            if(spec.allowedLabel.isNotBlank())Input(spec.allowedLabel,p.allowedRows,{plan(p.copy(allowedRows=it.take(30000)))},multi=true,placeholder=spec.allowedHint)
            if(spec.cpa)Input("비교 목표 CPA(원)",p.targetCpa,{plan(p.copy(targetCpa=it.take(12)))})
            Input("입력 자료 출처·기간",p.source,{plan(p.copy(source=it.take(300)))})
            var confirmPlan by remember(data){mutableStateOf(false)}
            Primary(if(p.confirmed)"세부 입력 확인됨 · 다시 확인" else "세부 입력 직접 확인",enabled){confirmPlan=true}
            if(confirmPlan)Confirm("세부 광고 자료 확인","대상과 수치, 기간, 서비스 범위 및 설정을 직접 확인하셨습니까? 플랫폼의 허용 규격이나 집행 결과를 인증하지 않습니다.",{confirmPlan=false}){
                val checked=data.copy(operationalPlan=p.copy(confirmed=true))
                runCatching{BizAdOperationalPlan.evaluate(task.id,checked)}.onSuccess{edit(checked);notice="내부 설정 입력을 확인했습니다. 저장 버튼으로 보관하십시오."}.onFailure{notice=it.message.orEmpty()}
            }
            if(spec.cpa)Hint("목표 CPA와 과거 실적의 비교입니다. 예산÷목표 CPA는 단순 산술값으로 예상 전환 수가 아닙니다.")
        }
        Secondary("캠페인 설정안 검토",enabled){
            runCatching{BizAds.campaign(task,data)}.onSuccess{report=if(task.id in BizAdOperationalPlan.tasks)BizAdOperationalPlan.render(task,data) else it.entries.joinToString("\n"){(k,v)->"$k: $v"};notice="집행되지 않은 내부 설정안입니다.";save()}.onFailure{notice=it.message.orEmpty()}
        }
    }
    if(task.allowed_tools.any{it in setOf("campaign_status","conversion_check")}){
        Section("광고 성과 집계")
        Hint("같은 매체·기간의 총계만 직접 입력합니다. 전환 추적 설치나 광고 플랫폼 실시간 조회는 아닙니다.")
        Input("집계월",data.period,{edit(data.copy(period=it.take(7)))},placeholder="YYYY-MM")
        Input("노출",data.impressions,{edit(data.copy(impressions=it.take(12)))})
        Input("클릭",data.clicks,{edit(data.copy(clicks=it.take(12)))})
        Input("전환",data.conversions,{edit(data.copy(conversions=it.take(12)))})
        Input("실제 광고비(원)",data.spend,{edit(data.copy(spend=it.take(12)))})
        Input("귀속 매출(원, 선택)",data.revenue,{edit(data.copy(revenue=it.take(12)))})
        Input("수치 출처",data.source,{edit(data.copy(source=it.take(300)))})
        Secondary("성과 집계",enabled){
            runCatching{BizAds.metrics(data)}.onSuccess{report=it.entries.joinToString("\n"){(k,v)->"$k: ${v?:"계산 불가"}"};notice="사용자 입력으로 계산한 값입니다.";save()}.onFailure{notice=it.message.orEmpty()}
        }
    }
    Primary("광고 자료 저장",enabled){save()}
    if(report.isNotBlank())CardBlock{SelectionContainer{Text(report)}}
    if(notice.isNotBlank())Hint(notice)
}
