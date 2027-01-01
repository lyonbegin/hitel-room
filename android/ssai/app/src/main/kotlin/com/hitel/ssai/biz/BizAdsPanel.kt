package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.foundation.text.selection.SelectionContainer
import com.hitel.ssai.*

@Composable internal fun BizAdsPanel(task:BizTask,data:BizAdData,enabled:Boolean,update:(BizAdData)->Unit,save:()->Unit){
    if(!BizAds.enabled(task))return
    var notice by remember{mutableStateOf("")}
    var report by remember(data){mutableStateOf("")}
    fun edit(d:BizAdData){if(enabled)update(d)}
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
        Secondary("캠페인 설정안 검토",enabled){
            runCatching{BizAds.campaign(data)}.onSuccess{report=it.entries.joinToString("\n"){(k,v)->"$k: $v"};notice="집행되지 않은 내부 설정안입니다.";save()}.onFailure{notice=it.message.orEmpty()}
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
