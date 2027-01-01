package com.hitel.ssai.biz

import java.time.LocalDate
import java.util.UUID

internal object BizCalendarFiles{
    val columns=listOf("업무명","날짜","분야","반복","업무ID","출처")
    fun import(data:BizDataset,validTasks:Set<String>):List<BizScheduleEvent>{
        val col=columns.associateWith{data.columns.indexOf(it)}
        require(col.getValue("업무명")>=0&&col.getValue("날짜")>=0){"업무명과 날짜 열이 필요합니다."}
        return data.rows.map{row->
            fun value(name:String)=row.getOrNull(col.getValue(name)).orEmpty().trim()
            val repeat=when(value("반복")){"","한 번","none"->"none";"매주","weekly"->"weekly";"매월","monthly"->"monthly";"매년","annual"->"annual";else->error("알 수 없는 반복 유형")}
            val id=value("업무ID")
            require(id.isBlank()||id in validTasks){"등록되지 않은 업무 ID"}
            BizScheduleEvent(title=value("업무명"),category=value("분야").ifBlank{"공통"},date=value("날짜"),recurrence=repeat,taskId=id,source=value("출처").ifBlank{"사용자 일정 파일"}).also(BizOperations::validateEvent)
        }.distinctBy{listOf(it.title,it.date,it.category,it.recurrence,it.taskId)}
    }
    fun ics(events:List<BizScheduleEvent>):ByteArray{
        fun escape(s:String)=s.replace("\\","\\\\").replace("\r\n","\\n").replace("\n","\\n").replace("\r","\\n").replace(",","\\,").replace(";","\\;")
        fun date(s:String)=LocalDate.parse(s).format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
        val now=java.time.Instant.now().let{java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(java.time.ZoneOffset.UTC).format(it)}
        val lines=mutableListOf("BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//HITEL//SSAI Biz//KO","CALSCALE:GREGORIAN")
        events.forEach{e->
            BizOperations.validateEvent(e)
            lines+=listOf("BEGIN:VEVENT","UID:"+UUID.nameUUIDFromBytes(e.id.toByteArray())+"@ssai.local","DTSTAMP:"+now,"DTSTART;VALUE=DATE:"+date(e.date),"DTEND;VALUE=DATE:"+date(LocalDate.parse(e.date).plusDays(1).toString()),"SUMMARY:"+escape(e.title),"CLASS:PRIVATE")
            val anchor=LocalDate.parse(e.date)
            when(e.recurrence){
                "weekly"->lines+="RRULE:FREQ=WEEKLY"
                "monthly"->if(anchor.dayOfMonth<=28)lines+="RRULE:FREQ=MONTHLY" else {
                    // External RRULE month end may skip short months; preserve local clamping explicitly for 12 months.
                    lines+="RDATE;VALUE=DATE:"+(1L..12L).joinToString(","){date(anchor.plusMonths(it).toString())}
                }
                "annual"->if(anchor.monthValue==2&&anchor.dayOfMonth==29)lines+="RDATE;VALUE=DATE:"+(1L..5L).joinToString(","){date(anchor.plusYears(it).toString())} else lines+="RRULE:FREQ=YEARLY"
            }
            if(e.completedDates.isNotEmpty())lines+="EXDATE;VALUE=DATE:"+e.completedDates.joinToString(","){date(it)}
            lines+="END:VEVENT"
        }
        lines+="END:VCALENDAR"
        // RFC 5545 folding at UTF-8 octet boundaries, not UTF-16 positions.
        return lines.joinToString("\r\n",postfix="\r\n"){line->
            val result=StringBuilder();var n=0;var i=0
            while(i<line.length){
                val cp=line.codePointAt(i);val unit=String(Character.toChars(cp));val size=unit.toByteArray(Charsets.UTF_8).size
                if(n+size>75){result.append("\r\n ");n=1};result.append(unit);n+=size;i+=Character.charCount(cp)
            };result.toString()
        }.toByteArray(Charsets.UTF_8)
    }
}
