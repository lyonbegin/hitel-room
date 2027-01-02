package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

/** Schedule suggestions from user-provided tables; never interpret a date as a statutory deadline. */
internal object BizCalendarIntake {
    private data class Column(val name:String,val title:String,val task:String,val prep:Int)
    private val definitions=mapOf(
        "법무" to listOf(Column("만료일","계약 만료 자료 확인","B075",30)),
        "행정" to listOf(Column("유효기간","인허가 유효기간 확인","B081",30)),
        "구인" to listOf(Column("접수마감","모집 접수마감 확인","B094",3),Column("면접일","면접 일정 확인","B095",3)),
        "안전·보건관리" to listOf(Column("점검일","점검 일정 확인","B128",7))
    )
    fun candidates(dataset:BizDataset,knownTasks:Set<String>,from:LocalDate,to:LocalDate):List<BizScheduleEvent>{
        BizOperations.validateDataset(dataset)
        require(!to.isBefore(from))
        return definitions[dataset.category].orEmpty().flatMap{def->
            val index=dataset.columns.indexOf(def.name)
            if(index<0||def.task !in knownTasks)return@flatMap emptyList()
            dataset.rows.mapIndexedNotNull{rowIndex,row->
                val value=row[index].trim()
                // No inference from Excel serials, ambiguous formats, or date ranges.
                if(!BizCommon.validDate(value))return@mapIndexedNotNull null
                val date=LocalDate.parse(value)
                if(date.isBefore(from)||date.isAfter(to))return@mapIndexedNotNull null
                val id=UUID.nameUUIDFromBytes((dataset.id+"|"+rowIndex+"|"+def.name+"|"+value).toByteArray(Charsets.UTF_8))
                BizScheduleEvent(id="dataset-"+id,title=def.title+" (행 "+(rowIndex+1)+")",category=dataset.category,
                    date=value,taskId=def.task,source="사용자 자료: "+dataset.name.take(140)+" / "+def.name+" / "+(rowIndex+1)+"행 / 기한 적용 미검증",preparationDays=def.prep)
            }
        }.sortedWith(compareBy<BizScheduleEvent>{it.date}.thenBy{it.title})
    }

    fun queue(items:List<BizOccurrence>,today:LocalDate):Map<String,List<BizOccurrence>> =
        items.filterNot{it.completed}.groupBy{
            if(it.date.isBefore(today))"기한 경과"
            else if(it.date==today)"오늘"
            else if(!it.date.minusDays(it.event.preparationDays.toLong()).isAfter(today))"준비 시작"
            else "예정"
        }.mapValues{(_,rows)->rows.sortedWith(compareBy<BizOccurrence>{it.date}.thenBy{it.event.title})}
}
