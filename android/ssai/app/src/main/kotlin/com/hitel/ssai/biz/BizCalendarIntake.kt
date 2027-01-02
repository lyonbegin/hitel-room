package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

/** Schedule suggestions from user-provided tables; never interpret a date as a statutory deadline. */
internal object BizCalendarIntake {
    private data class Column(val name:String,val title:String,val task:String,val prep:Int)
    private val definitions=mapOf(
        "세무" to listOf(Column("납부기한","고지서 납부기한 확인","B019",7),Column("불복제출예정일","세무 불복 제출 예정 확인","B015",14),Column("보완예정일","세무 불복 보완 일정 확인","B015",7),Column("조사예정일","세무조사 통지 확인","B014",14),Column("소명자료제출예정일","세무조사 요구자료 준비","B014",7)),
        "노무" to listOf(Column("급여예정일","급여 지급 준비","B033",7),Column("보험납부기한","보험료 고지·납부 확인","B038",7),
            Column("계약종료예정일","직원 계약 종료·갱신 확인","B040",30),Column("연차정산예정일","직원 연차 정산 확인","B035",14),
            Column("퇴직정산예정일","직원 퇴직 정산 확인","B045",7),Column("일반검진예정일","직원 일반건강진단 준비","B142",14),
            Column("특수검진예정일","직원 특수건강진단 준비","B143",14),Column("안전교육예정일","직원 안전교육 준비","B135",7),Column("회신예정일","노동분쟁 회신 준비","",7),Column("심문예정일","노동분쟁 심문 준비","",14)),
        "광고" to listOf(Column("광고종료예정일","광고 종료 여부 확인","",3),Column("성과검토예정일","광고 성과 검토","",3)),
        "법무" to listOf(Column("만료일","계약 만료 자료 확인","B075",30),Column("임원임기만료일","임원 임기 만료 및 등기 확인","B058",30),Column("조정기일","임대차 분쟁조정 일정 확인","",7),Column("추가서류제출예정일","임대차 조정 자료제출 준비","",7)),
        "행정" to listOf(Column("유효기간","인허가 유효기간 확인","B081",30),Column("신청마감일","지원사업 신청마감 확인","",14),Column("보완마감일","지원사업 보완마감 확인","",7),Column("정산마감일","지원사업 정산마감 확인","",14),
            Column("민원보완확인기한","민원 보완 통지 확인","B079",7),Column("증서수령예정일","인허가 증서 수령 확인","B080",3),Column("확인된 체류만료일","체류기간 원문 재확인","B087",30),Column("체류연장준비일","체류기간 연장 준비","B087",14),Column("방문예약확인일","출입국 방문예약 확인","B090",3),Column("근무처변경준비일","근무처 변경 준비","B089",14)),
        "구인" to listOf(Column("접수마감","모집 접수마감 확인","B094",3),Column("면접일","면접 일정 확인","B095",3)),
        "안전·보건관리" to listOf(Column("점검일","점검 일정 확인","B128",7),Column("개선조치기한","안전 개선조치 기한 확인","B131",7),Column("교육예정일","교육 일정 확인","B135",7),Column("MSDS재확인예정일","실제 공급자 MSDS 개정 여부 확인","B161",7))
    )
    val eligibleCategories get()=definitions.keys
    fun candidates(dataset:BizDataset,knownTasks:Set<String>,from:LocalDate,to:LocalDate):List<BizScheduleEvent>{
        BizOperations.validateDataset(dataset)
        require(!to.isBefore(from))
        return definitions[dataset.category].orEmpty().flatMap{def->
            val index=dataset.columns.indexOf(def.name)
            if(index<0||(def.task.isNotBlank()&&def.task !in knownTasks))return@flatMap emptyList()
            dataset.rows.mapIndexedNotNull{rowIndex,row->
                val value=row[index].trim()
                // No inference from Excel serials, ambiguous formats, or date ranges.
                if(!BizCommon.validDate(value))return@mapIndexedNotNull null
                val date=LocalDate.parse(value)
                if(date.isBefore(from)||date.isAfter(to))return@mapIndexedNotNull null
                val id=UUID.nameUUIDFromBytes((dataset.id+"|"+rowIndex+"|"+def.name+"|"+value).toByteArray(Charsets.UTF_8))
                BizScheduleEvent(id="dataset-"+id,title=def.title+" (행 "+(rowIndex+1)+")",category=dataset.category,
                    date=value,taskId=def.task,source="사용자 자료: "+dataset.name.take(140)+" / "+def.name+" / "+(rowIndex+1)+"행 / 기한 적용 미검증",preparationDays=def.prep,datasetFingerprint=BizCollection.hash(listOf(dataset.id,dataset.columns,row)))
            }
        }.sortedWith(compareBy<BizScheduleEvent>{it.date}.thenBy{it.title})
    }

    fun isDatasetEvent(e:BizScheduleEvent)=e.id.startsWith("dataset-")&&e.source.startsWith("사용자 자료:")
    fun sourceCurrent(e:BizScheduleEvent,datasets:List<BizDataset>,knownTasks:Set<String>):Boolean=
        e.id !in staleIds(listOf(e),datasets,knownTasks)

    /** Generate candidates once per dataset even when hundreds of events are visible. */
    fun staleIds(events:List<BizScheduleEvent>,datasets:List<BizDataset>,knownTasks:Set<String>):Set<String>{
        val tracked=events.filter(::isDatasetEvent)
        if(tracked.isEmpty())return emptySet()
        val dates=tracked.mapNotNull{runCatching{LocalDate.parse(it.date)}.getOrNull()}
        if(dates.isEmpty())return tracked.map{it.id}.toSet()
        val from=dates.minOrNull()!!;val to=dates.maxOrNull()!!
        val index=datasets.flatMap{d->runCatching{candidates(d,knownTasks,from,to)}.getOrDefault(emptyList())}.associateBy{it.id}
        return tracked.filter{e->
            val c=index[e.id]
            e.datasetFingerprint==null||c==null||c.date!=e.date||c.taskId!=e.taskId||c.source!=e.source||c.datasetFingerprint!=e.datasetFingerprint
        }.map{it.id}.toSet()
    }

    fun queue(items:List<BizOccurrence>,today:LocalDate):Map<String,List<BizOccurrence>> =
        items.filterNot{it.completed}.groupBy{
            if(it.date.isBefore(today))"기한 경과"
            else if(it.date==today)"오늘"
            else if(!it.date.minusDays(it.event.preparationDays.toLong()).isAfter(today))"준비 시작"
            else "예정"
        }.mapValues{(_,rows)->rows.sortedWith(compareBy<BizOccurrence>{it.date}.thenBy{it.event.title})}
}
