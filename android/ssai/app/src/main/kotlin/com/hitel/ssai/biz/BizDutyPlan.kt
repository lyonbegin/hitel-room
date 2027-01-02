package com.hitel.ssai.biz

import java.time.LocalDate
import java.time.YearMonth

/** Only creates preparation reminders for matched, user-confirmed profile facts. Never creates a statutory date. */
internal object BizDutyPlan {
    const val prefix="duty-prep-"
    fun preview(ops:BizBusinessOps,year:Int,today:LocalDate,knownTasks:Set<String>):List<BizScheduleEvent>{
        val facts=ops.dutyFacts?:return emptyList()
        if(year!=BizObligationCalendar.rulesYear)return emptyList()
        val tax=(1..12).flatMap{m->BizObligationCalendar.candidates(YearMonth.of(year,m),facts.fiscalMonth)}.filter{
            BizDuty.taxStatus(facts,it.rule.id)==BizDuty.MATCH&&it.rule.taskId in knownTasks&&
                ops.events.none{e->e.id==it.id}&&!it.nominal.isBefore(today)
        }.map{c->
            val prepare=c.nominal.minusDays(c.rule.preparationDays.toLong()).let{if(it.isBefore(today))today else it}
            BizScheduleEvent(id=prefix+c.id,title=(c.rule.title+" · 실제 기한 확인·준비 ("+c.period+")").take(120),
                category=c.rule.category,date=prepare.toString(),taskId=c.rule.taskId,source="내부 준비 알림 / 일반 기준일 "+c.nominal+" / 법정기한·적용 예외 확인 필요",
                sourceUrl=c.rule.sourceUrl,preparationDays=0)
        }
        val annual=BizDuty.rules.filter{r->r.annualPreparation&&BizDuty.status(facts,r)==BizDuty.MATCH&&(r.task.isBlank()||r.task in knownTasks)}
            .filter{today.year<=year}.map{r->
                val date=maxOf(LocalDate.of(year,1,1),today)
                BizScheduleEvent(id=prefix+"annual-"+year+"-"+r.id,title=r.title+" · 연간 이행 준비",category=r.category,date=date.toString(),taskId=r.task,
                    source="사용자 조건 일치 / 연간 내부 준비일(오늘 또는 1월 1일). 법정기한 아님",sourceUrl=r.source,preparationDays=0)
            }
        return (tax+annual).sortedBy{it.date}
    }
    fun sync(ops:BizBusinessOps,year:Int,today:LocalDate,knownTasks:Set<String>,confirmed:Boolean):BizBusinessOps{
        require(confirmed&&ops.dutyFacts!=null&&year==BizObligationCalendar.rulesYear)
        val candidate=preview(ops,year,today,knownTasks)
        // Preserve completed, past, or case-linked events and all manually created schedules.
        val kept=ops.events.filter{e->!e.id.startsWith(prefix)||e.completedDates.isNotEmpty()||e.occurrenceCases.isNotEmpty()||e.caseId.isNotBlank()||LocalDate.parse(e.date).isBefore(today)}
        val existing=kept.map{it.id}.toSet()
        return ops.copy(events=kept+candidate.filter{it.id !in existing}).also(BizOperations::validate)
    }
}
