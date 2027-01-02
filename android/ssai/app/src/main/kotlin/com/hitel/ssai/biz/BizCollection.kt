package com.hitel.ssai.biz

import com.google.gson.Gson

/** Local provenance only: a user review is not an institution's authentication result. */
internal data class BizCollectionMark(
    val businessRef:String,val kind:String,val ref:String,val fingerprint:String,val note:String,
    val reviewedAt:Long=System.currentTimeMillis()
)
internal object BizCollection {
    val kinds=listOf("직접 확인","증빙파일","사업장 자료표","관련 업무","해당 없음")
    fun hash(value:Any)=BizReceipts.draftHash(Gson().toJson(value))
    fun related(item:BizPrepSource,record:BizRecord,other:BizRecord)=
        record.businessRef!=null&&other.businessRef==record.businessRef&&other.id!=record.id&&
        other.taskId in item.relatedTaskIds.orEmpty()&&other.draft.isNotBlank()
    fun fingerprint(item:BizPrepSource,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>,kind:String,ref:String):String? {
        if(profile==null||record.businessRef!=profile.id)return null
        val source=when(kind){
            "직접 확인","해당 없음"->if(ref.isEmpty())hash(listOf(profile.id,item.inputId,kind)) else null
            "증빙파일"->evidence.singleOrNull{it.id==ref&&it.caseId==record.id}?.sha256
            "사업장 자료표"->profile.ops?.datasets.orEmpty().let{all->all.singleOrNull{it.id==ref}?.takeIf{BizDatasetMapping.valid(it,all)}?.let{hash(it)}}
            "관련 업무"->records.singleOrNull{it.id==ref&&related(item,record,it)}?.let{hash(it)}
            else->null
        }?:return null
        return hash(listOf(profile.id,profile.fields(),profile.ops?.identity,source))
    }
    fun mark(item:BizPrepSource,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>,kind:String,ref:String,note:String):BizCollectionMark{
        require(item.taskId==record.taskId&&kind in kinds&&note.isNotBlank()&&note.length<=500)
        val fp=fingerprint(item,record,profile,evidence,records,kind,ref)?:error("현재 사업장의 유효한 자료를 선택하십시오.")
        return BizCollectionMark(profile!!.id,kind,ref,fp,note.trim())
    }
    fun valid(item:BizPrepSource,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>):Boolean{
        val m=record.collection?.get(item.inputId)?:return false
        return item.taskId==record.taskId&&m.businessRef==profile?.id&&m.note.isNotBlank()&&
            m.fingerprint==fingerprint(item,record,profile,evidence,records,m.kind,m.ref)
    }
    fun missing(items:List<BizPrepSource>,record:BizRecord,profile:BizBusiness?,evidence:List<BizEvidence>,records:List<BizRecord>)=
        items.filterNot{valid(it,record,profile,evidence,records)}
    fun prepare(task:BizTask,record:BizRecord,profile:BizBusiness?,items:List<BizPrepSource>,evidence:List<BizEvidence>,records:List<BizRecord>,formLabels:Map<String,String>,routeKey:String=BizPortalVariants.primary):String{
        require(profile!=null&&profile.id==record.businessRef&&task.id==record.taskId&&items.isNotEmpty())
        require(BizCaseInputLinks.stale(record,task,profile).isEmpty()){"업무 입력값의 연결 원본을 다시 확인하십시오."}
        require(missing(items,record,profile,evidence,records).isEmpty()){"미확인 또는 변경된 준비자료가 있습니다."}
        require(record.draft.isNotBlank()||record.values.values.any{it.isNotBlank()}||record.formInputs.orEmpty().values.any{it.isNotBlank()}){"입력자료 또는 초안을 먼저 작성하십시오."}
        val route=BizPortalVariants.select(task.id,routeKey)
        require(BizReferences.safeUrl(route.url)&&BizPortals.provider(route)!=null)
        return buildString{
            appendLine("[내부 접수 준비표 — 공식 서식·접수증 아님]")
            appendLine(task.name+" / "+profile.name+" / "+route.actionLabel)
            appendLine("공식 처리 경로 후보: "+route.name+" "+route.url)
            appendLine(route.instruction)
            appendLine(if(BizPortals.provider(route)?.publicLookup==true)"공개 조회 조건·자료를 사용자 본인이 직접 확인합니다. 사업자 인증 내역이 아닙니다." else "사용자 본인이 공식 사이트 인증·조회 조건 및 양식·첨부를 확인하고 필요한 공식 처리를 직접 결정합니다.")
            appendLine("준비자료 확인은 사용자 기록이며 법적 충족·자료 진위·인증 성공을 보장하지 않습니다.")
            appendLine("\n[자료 확인 기록]")
            items.forEach{i->val m=record.collection!!.getValue(i.inputId)
                appendLine(i.name+" / "+m.kind+" / "+m.note)
                appendLine("수집처: "+i.provider+" / "+i.menu)
                appendLine("기록 참조: "+m.fingerprint+" / "+m.reviewedAt)
            }
            appendLine("\n[업무 입력값]")
            task.inputs.filterNot(BizPortalTransfer::secret).forEach{f->appendLine(f+": "+record.values[f].orEmpty().ifBlank{"미입력"})}
            if(record.formInputs.orEmpty().isNotEmpty()){
                appendLine("\n[조사 서식 입력값 — 공식 화면과 대조 필요]")
                record.formInputs.orEmpty().toSortedMap().forEach{(id,value)->formLabels[id]?.takeUnless(BizPortalTransfer::secret)?.let{label->appendLine(label+" ("+id+"): "+value)}}
            }
            if(record.draft.isNotBlank()){appendLine("\n[검토용 초안]");appendLine(record.draft)}
            appendLine("\n[첨부 목록 — 파일 자체는 포함되지 않음]")
            evidence.filter{it.caseId==record.id}.forEach{appendLine(it.label+" / "+it.sha256)}
            appendLine("\n최종 단계: 공식 입력값·첨부·신청권한 및 실제 접수 조건을 직접 대조. 이 파일은 자동 제출되지 않습니다.")
        }
    }
}
