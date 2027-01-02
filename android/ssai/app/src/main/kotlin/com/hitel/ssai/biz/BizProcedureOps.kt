package com.hitel.ssai.biz

import com.google.gson.JsonObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Verifies user-entered working data and local evidence, never an agency filing or legal ruling. */
internal data class BizProcedureData(val reference:String="",val date:String="",val asOf:String="",val rows:String="",
    val comparison:String="",val evidence:Map<String,String> = emptyMap(),val digest:String="")
internal object BizProcedureOps{
    val tools=mapOf("B027" to "tax_return_data","B028" to "document_validate","B030" to "document_validate","B031" to "tax_return_data","B041" to "employment_docs","B079" to "permit_data","B081" to "permit_data","B085" to "permit_data","B087" to "immigration_data","B088" to "immigration_data","B089" to "immigration_data")
    val tasks=tools.keys
    data class Spec(val title:String,val reference:String,val date:String="",val asOf:String="",val rows:String,val comparison:String="")
    fun spec(id:String)=when(id){
        "B027"->Spec("신고서 금액 대조","신고 종류·대상 기간",rows="항목|원자료 금액(원)|신고서 금액(원)")
        "B028"->Spec("최종 전송 준비 파일 대조","신고 종류·대상 기간",rows="최종신고서|첨부 표시명 또는 첨부 항목명|첨부 표시명")
        "B030"->Spec("부속서류 제출 준비 대조","대상 신고의 내부 참조","직접 확인한 제출기한","확인 기준일","요구 첨부 항목|첨부 표시명")
        "B031"->Spec("폐업 후속 업무 일정 대조","폐업 대상 내부 표시명","폐업 예정·확인일","확인 기준일","후속 업무|직접 확인한 기한|상태(미완료/완료)")
        "B041"->Spec("취업규칙 변경 조항 대조","비교 대상 규칙 버전",rows="기존 조항 ID|내용",comparison="변경 후 조항 ID|내용")
        "B079"->Spec("관청 보완 요청·답변 대조","대상 접수의 내부 참조","직접 확인한 보완기한","확인 기준일","보완 항목|답변 내용|첨부 표시명")
        "B081"->Spec("인허가 갱신 변경·일정 대조","인허가 유형·증서 내부 참조","직접 확인한 기존 유효기간 종료일","확인 기준일","변경 항목|기존|현재")
        "B085"->Spec("민원 서식 입력 매핑","민원명·직접 확인한 서식 판본",rows="서식 항목명|필수/선택",comparison="서식 항목명|확인한 입력값")
        "B087"->Spec("체류기간 연장 준비","현재 체류자격·내부 표시명","직접 확인한 체류기간 만료일","확인 기준일","요구 첨부 항목|첨부 표시명")
        "B088"->Spec("체류자격 변경 준비","직접 확인한 변경 민원",rows="체류자격|현재|변경 희망",comparison="요구 첨부 항목|첨부 표시명")
        "B089"->Spec("근무처 변경 준비","직접 확인한 변경 민원","변경 예정일","확인 기준일","근무처|기존 내부 표시명|새 내부 표시명",comparison="요구 첨부 항목|첨부 표시명")
        else->error("지원 업무 아님")
    }
    fun supports(t:BizTask,n:String)=tools[t.id]==n&&n in t.allowed_tools
    private fun lines(s:String,n:Int):List<List<String>>{
        require(s.length<=30000)
        val r=s.lines().filter{it.isNotBlank()}.map{line->(if('\t' in line)line.split('\t') else line.split('|')).map{it.trim()}}
        require(r.size in 1..100&&r.all{it.size==n&&it.all{v->v.isNotBlank()&&v.length<=1000}}){"한 줄씩 | 로 항목을 구분하십시오."}
        require(r.map{it[0]}.distinct().size==r.size){"항목 ID가 중복됩니다."}
        return r
    }
    private fun won(s:String):Long{
        require(s.matches(Regex("-?[0-9]{1,14}"))){"금액은 원 단위 정수로 입력하십시오."}
        return s.toLong()
    }
    fun digest(t:BizTask,r:BizRecord,d:BizProcedureData)=BizCollection.hash(listOf(t.id,r.id,r.businessRef,d.copy(evidence=d.evidence.toSortedMap(),digest="")))
    private fun attachments(r:BizRecord,c:BizContext,d:BizProcedureData):List<BizEvidence>{
        require(d.evidence.size in 1..30){"현재 업무의 증빙을 선택하십시오."}
        return d.evidence.toSortedMap().map{(id,hash)->
            require(hash.matches(Regex("[a-f0-9]{64}")))
            c.evidence.singleOrNull{it.caseId==r.id&&it.id==id&&it.sha256==hash}?:error("증빙 파일이 삭제되었거나 변경되었습니다.")
        }
    }
    fun evaluate(t:BizTask,r:BizRecord,c:BizContext,d:BizProcedureData):Map<String,Any>{
        require(t.id in tasks&&t.id==r.taskId&&r.businessRef!=null&&c.profile?.id==r.businessRef)
        require(d.reference.isNotBlank()&&d.reference.length<=300&&d.date.length<=10&&d.asOf.length<=10)
        val e=attachments(r,c,d)
        val base=linkedMapOf<String,Any>("task_id" to t.id,"attachment_count" to e.size,"submitted" to false,
            "official_verified" to false,"legal_requirements_verified" to false)
        fun packet(expected:List<List<String>>):Map<String,Any>{
            require(expected.map{it[1]}.distinct().size==expected.size){"첨부 중복 연결을 확인하십시오."}
            require(e.map{it.label}.distinct().size==e.size){"첨부 표시명이 중복됩니다."}
            val byLabel=e.associateBy{it.label}
            val matched=expected.mapNotNull{row->byLabel[row[1]]?.let{f->mapOf("item" to row[0],"attachment_id" to f.id,"sha256" to f.sha256,"bytes" to f.size)}}
            val extra=e.count{f->expected.none{it[1]==f.label}}
            return mapOf("expected_count" to expected.size,"matched_count" to matched.size,"missing_count" to expected.size-matched.size,
                "unmapped_count" to extra,"packet_matches" to (expected.size==matched.size&&extra==0),"manifest_digest" to BizCollection.hash(matched),"manifest" to matched)
        }
        fun dateDifference():Long{
            require(BizCommon.validDate(d.date)&&BizCommon.validDate(d.asOf))
            return ChronoUnit.DAYS.between(LocalDate.parse(d.asOf),LocalDate.parse(d.date))
        }
        when(t.id){
            "B079"->{
                val requests=lines(d.rows,3)
                base.putAll(packet(requests.map{listOf(it[0],it[2])}))
                base.putAll(mapOf("response_count" to requests.size,"responses" to requests.map{mapOf("request" to it[0],"response" to it[1])},
                    "days_until_user_deadline" to dateDifference(),"statutory_deadline_verified" to false,"agency_response_accepted" to false))
            }
            "B081"->{
                val changes=lines(d.rows,3).filter{it[1]!=it[2]}
                val days=dateDifference()
                base.putAll(mapOf("changed_count" to changes.size,"changes" to changes.map{mapOf("item" to it[0],"before" to it[1],"after" to it[2])},
                    "days_until_recorded_expiry" to days,"expiry_passed" to (days<0),"renewed" to false,"statutory_deadline_verified" to false))
            }
            "B085"->{
                val schema=lines(d.rows,2).associate{it[0] to it[1]}
                require(schema.values.all{it in setOf("필수","선택")}){"필수/선택을 직접 확인해서 표시하십시오."}
                val values=lines(d.comparison,2).associate{it[0] to it[1]}
                val missing=schema.filter{it.value=="필수"&&it.key !in values}.keys
                val unknown=values.keys-schema.keys
                base.putAll(mapOf("schema_count" to schema.size,"filled_count" to values.keys.count{it in schema},"missing_count" to missing.size,
                    "unknown_count" to unknown.size,"fields_match" to (missing.isEmpty()&&unknown.isEmpty()),"form_fields" to values.filterKeys{it in schema},
                    "official_schema_verified" to false,"official_payload_generated" to false))
            }
            "B087"->{
                base.putAll(packet(lines(d.rows,2)))
                val days=dateDifference()
                base.putAll(mapOf("days_until_recorded_expiry" to days,"expiry_passed" to (days<0),"extension_approved" to false,"statutory_deadline_verified" to false))
            }
            "B088","B089"->{
                val changes=lines(d.rows,3)
                val key=if(t.id=="B088")"체류자격" else "근무처"
                require(changes.any{it[0]==key&&it[1]!=it[2]}){"현재와 변경 희망 내용을 구분하십시오."}
                base.putAll(packet(lines(d.comparison,2)))
                base.putAll(mapOf("changed_count" to changes.count{it[1]!=it[2]},"changes" to changes.filter{it[1]!=it[2]}.map{mapOf("item" to it[0],"before" to it[1],"after" to it[2])},
                    "change_approved" to false,"eligibility_verified" to false))
                if(t.id=="B089")base["days_until_planned_change"]=dateDifference()
            }
            "B027"->{
                val items=lines(d.rows,3).map{row->
                    val source=won(row[1]);val form=won(row[2])
                    mapOf("item" to row[0],"source_won" to source,"form_won" to form,"difference_won" to form-source)
                }
                val mismatches=items.count{it["difference_won"]!=0L}
                base.putAll(mapOf("line_count" to items.size,"mismatch_count" to mismatches,"amounts_match" to (mismatches==0),"comparisons" to items))
            }
            "B028","B030"->{
                val expected=lines(d.rows,2)
                if(t.id=="B028")require(expected.count{it[0]=="최종신고서"}==1){"최종신고서 항목 1개를 명시하십시오."}
                base.putAll(packet(expected))
                if(t.id=="B030"){
                    require(BizCommon.validDate(d.date)&&BizCommon.validDate(d.asOf))
                    val remaining=ChronoUnit.DAYS.between(LocalDate.parse(d.asOf),LocalDate.parse(d.date))
                    base.putAll(mapOf("days_until_user_deadline" to remaining,"user_deadline_passed" to (remaining<0),"statutory_deadline_verified" to false))
                }
            }
            "B031"->{
                require(BizCommon.validDate(d.date)&&BizCommon.validDate(d.asOf))
                val now=LocalDate.parse(d.asOf)
                val follow=lines(d.rows,3).map{v->
                    require(BizCommon.validDate(v[1])&&v[2] in setOf("완료","미완료"))
                    val rem=ChronoUnit.DAYS.between(now,LocalDate.parse(v[1]))
                    mapOf("item" to v[0],"date" to v[1],"remaining_days" to rem,"status" to v[2],"overdue" to (rem<0&&v[2]=="미완료"))
                }.sortedBy{it["date"].toString()}
                base.putAll(mapOf("followup_count" to follow.size,"open_count" to follow.count{it["status"]=="미완료"},"overdue_count" to follow.count{it["overdue"]==true},
                    "followups" to follow,"closure_verified" to false,"statutory_deadline_verified" to false))
            }
            "B041"->{
                val a=lines(d.rows,2).associate{it[0] to it[1]}
                val b=lines(d.comparison,2).associate{it[0] to it[1]}
                val added=(b.keys-a.keys).sorted();val removed=(a.keys-b.keys).sorted()
                val changed=a.keys.intersect(b.keys).filter{a[it]!=b[it]}.sorted()
                require(added.isNotEmpty()||removed.isNotEmpty()||changed.isNotEmpty()){"변경사항이 없습니다."}
                base.putAll(mapOf("added_count" to added.size,"removed_count" to removed.size,"changed_count" to changed.size,
                    "added" to added.map{mapOf("clause" to it,"after" to b.getValue(it))},
                    "removed" to removed.map{mapOf("clause" to it,"before" to a.getValue(it))},
                    "changed" to changed.map{mapOf("clause" to it,"before" to a.getValue(it),"after" to b.getValue(it))},"worker_consent_verified" to false))
            }
        }
        return base
    }
    fun confirmed(t:BizTask,r:BizRecord,c:BizContext,d:BizProcedureData):Map<String,Any>{
        require(d.digest==digest(t,r,d)){"자료 수정 후 다시 확인하십시오."}
        return evaluate(t,r,c,d)
    }
    fun current(t:BizTask,r:BizRecord,c:BizContext):Boolean=t.id !in tasks||runCatching{
        val o=confirmed(t,r,c,requireNotNull(r.procedureData))
        when(t.id){"B027"->o["amounts_match"]==true;"B028","B030","B079","B087","B088","B089"->o["packet_matches"]==true;"B085"->o["fields_match"]==true;else->true}
    }.getOrDefault(false)
    fun render(t:BizTask,r:BizRecord,c:BizContext):String{
        val d=requireNotNull(r.procedureData)
        val result=confirmed(t,r,c,d)
        return buildString{
            appendLine("[내부 검토용 대조 결과 — 공식 신청서·접수증 아님]")
            appendLine(spec(t.id).title);appendLine("대상: "+d.reference)
            if(d.date.isNotBlank())appendLine("사용자 확인 날짜: "+d.date)
            if(d.asOf.isNotBlank())appendLine("확인 기준: "+d.asOf)
            result.forEach{(k,v)->appendLine(k+": "+v)}
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,c:BizContext):Triple<String,String,Any?>{
        fun ref(k:String)=a.get(k)?.asString==r.id
        val allowed=when(n){
            "tax_return_data"->a.get("tax_kind")?.asString==t.id&&a.get("calculation_ref")?.asString=="none"&&a.getAsJsonArray("record_refs").map{it.asString}==listOf(r.id)
            "document_validate"->ref("document_ref")&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            "permit_data"->a.get("requirements_ref")?.asString==BizTools.researchRuleRef&&a.getAsJsonArray("record_refs").map{it.asString}==listOf(r.id)&&a.get("permit_kind")?.asString==t.id
            "immigration_data"->ref("subject_ref")&&a.get("event_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            "employment_docs"->ref("worker_data_ref")&&a.get("document_kind")?.asString==t.id&&a.get("rule_set_ref")?.asString==BizTools.researchRuleRef
            else->false
        }
        if(!supports(t,n)||t.id!=r.taskId||!ref("case_ref")||!allowed)return Triple("blocked","현재 업무·기록 참조만 허용합니다.",null)
        return runCatching{
            if(n=="document_validate")require(r.draft.isNotBlank()&&BizTools.missing(t,r).isEmpty()&&BizCaseInputLinks.stale(r,t,c.profile).isEmpty()){"현재 문서 및 업무 입력 자료를 확인하십시오."}
            val stored=requireNotNull(r.procedureData)
            if(n=="immigration_data"&&!a.getAsJsonArray("evidence_refs").map{it.asString}.let{it.distinct().size==it.size&&it.toSet()==stored.evidence.keys})return Triple("blocked","선택한 증빙 참조가 일치하지 않습니다.",null)
            val result=confirmed(t,r,c,stored)
            // Only counts/differences; never return sensitive entered lines or raw attachment IDs to the model.
            Triple<String,String,Any?>("needs_review","사용자 확인된 내부 대조 결과입니다. 기관 확인이나 접수 완료가 아닙니다.",
                result.filterKeys{it !in setOf("manifest","comparisons","followups","added","removed","changed","responses","changes","form_fields")})
        }.getOrElse{Triple("needs_input",it.message?:"현재 대조 자료 확인 필요",null)}
    }
}
