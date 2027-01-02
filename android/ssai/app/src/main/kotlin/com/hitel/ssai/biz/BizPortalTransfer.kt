package com.hitel.ssai.biz

/** Local handoff only. Acknowledgements are user observations, never a portal API result. */
internal data class BizTransferField(val id:String,val label:String,val value:String,val detail:String="")
internal data class BizPortalTransferData(val businessRef:String,val groupId:String,val digest:String,
    val checks:Map<String,String> = emptyMap(),val preSubmitReviewed:Boolean=false)
internal data class BizPortalReviewPlan(val businessRef:String,val groups:List<String>,val digest:String)
internal object BizPortalTransfer {
    val checks=setOf("대조 확인","현장 직접 입력 확인","미적용 확인")
    private fun secret(label:String):Boolean{
        val norm=label.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
        return listOf("비밀번호","이체암호","인증번호","인증서암호","보안카드","otp","password","pin번호").any{it in norm}
    }
    fun general(t:BizTask,r:BizRecord):List<BizTransferField> = t.inputs.distinct().mapIndexedNotNull{i,label->
        if(secret(label))null else BizTransferField("general-"+i,label,r.values[label].orEmpty(),"조사 업무 입력 후보")
    }
    fun form(fields:List<BizFormField>,r:BizRecord):List<BizTransferField> = fields.distinctBy{it.id}.mapNotNull{f->
        if(secret(f.label))null else BizTransferField(f.id,f.label,r.formInputs.orEmpty()[f.id].orEmpty(),"조사 서식 PDF "+f.page+"쪽 / "+f.group+" / "+f.condition)
    }
    fun legal(t:BizTask,r:BizRecord,c:BizContext):List<BizTransferField>{
        val d=r.legalPreparation?:return emptyList()
        return runCatching{BizLegalPreparation.verified(t,r,c,d)
            BizLegalPreparation.spec(t.id)!!.fields.mapIndexedNotNull{i,f->if(secret(f))null else BizTransferField("legal-"+i,f,d.fields.getValue(f),"사용자 확인 내부 준비값")}
        }.getOrDefault(emptyList())
    }
    /** The selected profile's local identity values never enter general AI inputs. */
    fun business(r:BizRecord,profile:BizBusiness?):List<BizTransferField>{
        if(profile==null||profile.id!=r.businessRef)return emptyList()
        val ops=profile.ops?:BizBusinessOps()
        return listOf(BizTransferField("biz-name","상호·사업장명",profile.name,"사용자 등록 사업장"))+
            BizProfileSources.fields.mapIndexed{i,f->
                val link=ops.identitySources.orEmpty()[f]
                val detail=when{
                    BizProfileSources.valid(ops,f)->"사용자 대조: "+link?.provider+" / "+link?.confirmedDate
                    link!=null->"원본 자료 변경 또는 삭제: 다시 확인 필요"
                    else->"직접 입력 또는 미입력"
                }
                BizTransferField("biz-"+i,f,BizProfileSources.field(ops.identity,f),detail)
            }
    }
    fun groups(r:BizRecord):Map<String,BizPortalTransferData> =
        r.portalTransfers.orEmpty()+listOfNotNull(r.portalTransfer).filter{it.groupId !in r.portalTransfers.orEmpty()}.associateBy{it.groupId}
    fun remember(r:BizRecord,d:BizPortalTransferData):BizRecord{
        require(d.businessRef==r.businessRef)
        return r.copy(portalTransfer=null,portalTransfers=groups(r)+(d.groupId to d),portalReviewPlan=if(d.groupId in r.portalReviewPlan?.groups.orEmpty())null else r.portalReviewPlan)
    }
    fun planDigest(r:BizRecord,prepared:String,fields:Map<String,List<BizTransferField>>,selected:Set<String>):String{
        require(r.businessRef!=null&&selected.isNotEmpty()&&selected.all{it in fields})
        return BizCollection.hash(listOf(r.id,r.businessRef,prepared,selected.sorted().map{id->id to digest(r,id,prepared,fields.getValue(id))}))
    }
    fun allReviewed(r:BizRecord,prepared:String,fields:Map<String,List<BizTransferField>>,selected:Set<String>):Boolean=
        selected.isNotEmpty()&&selected.all{id->
            val group=fields[id]?:return@all false
            val done=groups(r)[id]?:return@all false
            done.preSubmitReviewed&&current(r,done,id,prepared,group)&&done.checks.keys==group.map{it.id}.toSet()
        }
    fun finishPlan(r:BizRecord,prepared:String,fields:Map<String,List<BizTransferField>>,selected:Set<String>,confirmed:Boolean):BizPortalReviewPlan{
        require(confirmed&&allReviewed(r,prepared,fields,selected)){"선택한 모든 서식을 확인하십시오."}
        return BizPortalReviewPlan(requireNotNull(r.businessRef),selected.sorted(),planDigest(r,prepared,fields,selected))
    }
    fun planCurrent(r:BizRecord,prepared:String,fields:Map<String,List<BizTransferField>>):Boolean{
        val p=r.portalReviewPlan?:return false
        return runCatching{p.businessRef==r.businessRef&&allReviewed(r,prepared,fields,p.groups.toSet())&&p.digest==planDigest(r,prepared,fields,p.groups.toSet())}.getOrDefault(false)
    }
    fun digest(r:BizRecord,groupId:String,prepared:String,fields:List<BizTransferField>):String =
        BizCollection.hash(listOf(r.id,r.taskId,r.businessRef,groupId,prepared,fields))
    fun start(r:BizRecord,groupId:String,prepared:String,fields:List<BizTransferField>,userConfirmed:Boolean):BizPortalTransferData{
        require(userConfirmed&&r.businessRef!=null&&groupId.isNotBlank()&&groupId.length<=100&&prepared.isNotBlank())
        require(fields.isNotEmpty()&&fields.size<=500&&fields.map{it.id}.distinct().size==fields.size)
        return BizPortalTransferData(r.businessRef,groupId,digest(r,groupId,prepared,fields))
    }
    fun current(r:BizRecord,d:BizPortalTransferData,groupId:String,prepared:String,fields:List<BizTransferField>)=
        r.businessRef!=null&&r.businessRef==d.businessRef&&groupId==d.groupId&&d.digest==digest(r,groupId,prepared,fields)&&
            d.checks.keys.all{key->fields.any{it.id==key}}&&d.checks.values.all{it in checks}
    fun mark(r:BizRecord,d:BizPortalTransferData,groupId:String,prepared:String,fields:List<BizTransferField>,fieldId:String,status:String):BizPortalTransferData{
        require(current(r,d,groupId,prepared,fields)&&status in checks&&fields.any{it.id==fieldId}){"준비자료가 변경되었습니다. 현재 자료를 다시 확인하십시오."}
        val f=fields.single{it.id==fieldId}
        require(status!="대조 확인"||f.value.isNotBlank()){"빈 값은 공식 화면에서 직접 입력하거나 미적용 여부를 확인하십시오."}
        return d.copy(checks=d.checks+(fieldId to status),preSubmitReviewed=false)
    }
    fun finish(r:BizRecord,d:BizPortalTransferData,groupId:String,prepared:String,fields:List<BizTransferField>,confirmed:Boolean):BizPortalTransferData{
        require(confirmed&&current(r,d,groupId,prepared,fields)&&fields.isNotEmpty()&&d.checks.keys==fields.map{it.id}.toSet()){"현재 입력 후보를 모두 대조하십시오."}
        return d.copy(preSubmitReviewed=true)
    }
}
