package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.math.BigDecimal

internal data class BizSafetyRecordsData(val measurements:String="",val trainingDate:String="",val start:String="",val end:String="",val language:String="ko",val topic:String="",val trainerAlias:String="",val hazardNotes:String="",val attendance:String="",val confirmedSession:Boolean=false)
internal object BizSafetyRecords {
    val handlers=setOf("measurement_review","training_prepare","training_record")
    const val measurementHeader="id\tmeasured\tunit\tlimit\tlimit_unit\tsource\tcalibration_evidence_id"
    const val attendanceHeader="id\tminutes\tstatus"
    fun enabled(t:BizTask)=t.allowed_tools.any{it in handlers}
    private fun rows(text:String,header:String):List<List<String>>{
        require(text.length<=150000){"표 크기 초과"}
        val lines=text.lineSequence().filter{it.isNotBlank()}.toList()
        require(lines.firstOrNull()?.removePrefix("\uFEFF")==header&&lines.size in 2..501){"열 이름 및 1~500행 입력을 확인하십시오."}
        val seen=mutableSetOf<String>()
        return lines.drop(1).map{line->
            val f=line.split('\t');require(f.size==header.split('\t').size&&f[0].matches(Regex("[A-Za-z0-9_.-]{1,64}"))&&seen.add(f[0])){"열 개수 또는 중복 ID 오류"};f
        }
    }
    private fun number(s:String):BigDecimal{
        require(s.matches(Regex("-?[0-9]{1,10}(\\.[0-9]{1,6})?"))){"측정값·기준값은 동일 단위의 숫자로 입력하십시오."}
        return s.toBigDecimal()
    }
    data class Measure(val id:String,val actual:BigDecimal,val limit:BigDecimal,val unit:String,val source:String,val evidenceId:String){
        val result get()=when{actual>limit->"입력기준 초과";actual.compareTo(limit)==0->"입력기준 일치";else->"입력기준 미만"}
    }
    fun measurements(r:BizRecord,c:BizContext,d:BizSafetyRecordsData):List<Measure>{
        val refs=c.evidence.filter{it.caseId==r.id}.map{it.id}.toSet()
        return rows(d.measurements,measurementHeader).map{f->
            require(f[2].isNotBlank()&&f[2]==f[4]&&f[2].length<=40){"측정값과 기준값 단위가 다릅니다."}
            require(f[5].isNotBlank()&&f[5].length<=250){"사용자가 확인한 기준 출처를 기재하십시오."}
            require(f[6].isEmpty()||f[6] in refs){"교정 증빙은 해당 업무의 첨부파일만 허용합니다."}
            Measure(f[0],number(f[1]),number(f[3]),f[2],f[5],f[6])
        }
    }
    fun measurementSummary(r:BizRecord,c:BizContext,d:BizSafetyRecordsData):Map<String,Any>{
        val m=measurements(r,c,d)
        return mapOf("count" to m.size,"over" to m.count{it.actual>it.limit},"equal" to m.count{it.actual.compareTo(it.limit)==0},"under" to m.count{it.actual<it.limit},
            "calibration_evidence_missing" to m.count{it.evidenceId.isEmpty()},"standard_verified" to false,"compliance_verified" to false)
    }
    fun duration(d:BizSafetyRecordsData):Long{
        require(d.topic.isNotBlank()&&d.topic.length<=200&&d.trainerAlias.isNotBlank()&&d.trainerAlias.length<=120&&d.hazardNotes.isNotBlank()&&d.hazardNotes.length<=10000)
        require(d.language.matches(Regex("[a-z]{2,3}(-[A-Za-z]{2,8})?"))){"교육 언어 코드를 확인하십시오."}
        val (a,b)=BizHiringHandoff.times(d.trainingDate,d.start,d.end);return (b-a)/60000
    }
    data class Attendance(val id:String,val minutes:Int,val status:String)
    fun attendance(d:BizSafetyRecordsData):List<Attendance>{
        require(d.confirmedSession){"교육이 실제로 진행되었는지 사용자가 확인해야 합니다."}
        val max=duration(d)
        return rows(d.attendance,attendanceHeader).map{f->
            require(f[1].matches(Regex("[0-9]{1,4}"))&&f[2] in setOf("참석","부분참석","불참","미확인")){"참석 시간 또는 상태 오류"}
            val m=f[1].toInt();require(m.toLong()<=max){"기록 시간이 교육 시간을 초과합니다."}
            require(when(f[2]){"참석"->m.toLong()==max;"부분참석"->m>0&&m.toLong()<max;else->m==0}){"참석 상태와 시간이 불일치합니다."}
            Attendance(f[0],m,f[2])
        }
    }
    fun trainingSummary(d:BizSafetyRecordsData,actual:Boolean):Map<String,Any>{
        val result=mapOf("date" to d.trainingDate,"duration_minutes" to duration(d),"language" to d.language,"legal_requirements_verified" to false)
        return if(!actual)result+mapOf("completion_verified" to false)
        else {val rows=attendance(d);result+mapOf("row_count" to rows.size,"user_confirmed_session" to true,
            "attendance_counts" to listOf("참석","부분참석","불참","미확인").associateWith{s->rows.count{it.status==s}},"completion_verified" to false)}
    }
    fun report(n:String,r:BizRecord,c:BizContext,d:BizSafetyRecordsData):String=buildString{
        appendLine("[사용자 확인 안전·보건 내부 기록 — 법정 적합성 및 실제 원본 진위는 미검증]")
        if(n=="measurement_review"){measurements(r,c,d).forEach{m->appendLine(m.id+"\t"+m.actual.toPlainString()+" "+m.unit+"\t"+m.limit.toPlainString()+" "+m.unit+"\t"+m.result+"\t"+m.source+"\t"+m.evidenceId)}}
        else{
            appendLine("주제: "+d.topic);appendLine("강사 표시명: "+d.trainerAlias);appendLine("일시: "+d.trainingDate+" "+d.start+"~"+d.end);appendLine("교육 내용: "+d.hazardNotes)
            if(n=="training_record")attendance(d).forEach{appendLine(it.id+"\t"+it.minutes+"\t"+it.status)}else duration(d)
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun blocked()=Triple<String,String,Any?>("blocked","현재 업무의 저장 기록과 참조만 허용합니다.",null)
        fun refs(k:String)=a.getAsJsonArray(k).map{it.asString}==listOf(r.id)
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)return blocked()
        val d=r.safetyRecords?:return Triple("needs_input","측정표 또는 교육 기록을 입력하십시오.",null)
        val ok=when(n){"measurement_review"->refs("measurement_refs")&&a.get("rule_set_ref")?.asString=="user_provided";"training_prepare"->a.get("plan_ref")?.asString==r.id&&refs("hazard_refs")&&a.get("language")?.asString==d.language;"training_record"->a.get("plan_ref")?.asString==r.id&&refs("attendance_refs")&&refs("observation_refs");else->false}
        if(!ok)return blocked()
        return runCatching{Triple<String,String,Any?>("needs_review","사용자 입력 기준의 산술 대조 또는 교육 기록 집계입니다. 법정 적합성 및 실시 사실을 인증하지 않습니다.",
            if(n=="measurement_review")measurementSummary(r,c,d) else trainingSummary(d,n=="training_record"))}
            .getOrElse{Triple("needs_input",it.message?:"자료 확인 필요",null)}
    }
}
