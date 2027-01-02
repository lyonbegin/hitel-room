package com.hitel.ssai.biz

/** Local handoff only. Acknowledgements are user observations, never a portal API result. */
internal data class BizTransferField(val id:String,val label:String,val value:String,val detail:String="",val allowedChecks:Set<String>?=null,val copyable:Boolean=true)
internal data class BizPortalTransferData(val businessRef:String,val groupId:String,val digest:String,
    val checks:Map<String,String> = emptyMap(),val preSubmitReviewed:Boolean=false)
internal data class BizPortalReviewPlan(val businessRef:String,val groups:List<String>,val digest:String)
internal object BizPortalTransfer {
    val checks=setOf("대조 확인","현장 직접 입력 확인","미적용 확인","공식 화면 확인","첨부 확인")
    private val standardChecks=setOf("대조 확인","현장 직접 입력 확인","미적용 확인")
    fun allowed(f:BizTransferField)=f.allowedChecks?:standardChecks
    const val submissionGroup="submission"
    const val attachmentGroup="attachments"
    fun requiredGroups(fields:Map<String,List<BizTransferField>>)=fields.keys.intersect(setOf(submissionGroup,attachmentGroup,"business"))
    fun submission(mode:String="submission",taskId:String=""):List<BizTransferField>{
        fun item(id:String,label:String,detail:String,optional:Boolean=false)=BizTransferField(id,label,"",detail,
            if(optional)setOf("공식 화면 확인","미적용 확인") else setOf("공식 화면 확인"),false)
        require(mode in setOf("submission","lookup","response","registration"))
        if(mode=="lookup")return listOf(
            item("authority","조회·발급 권한","공개 조회가 아닌 경우 공식 사용자 및 사업장 권한을 확인합니다."),
            item("target","조회 대상·기간","사업장 또는 사건, 기간·주소·자료 종류를 대조합니다."),
            item("edition","공식 조회 메뉴 및 결과 유형","공식 조회·발급 기능과 현재 표시 기준을 확인합니다."),
            item("fee","발급비 또는 납부 안내","수수료나 납부 안내만 대조합니다. 결제·이체는 직접 수행합니다.",true),
            item("review","최종 조회 화면 대조","조회 조건과 제공 서류 또는 결과를 직접 확인합니다. 실제 발급·납부를 인증하지 않습니다.")
        )+BizSafetyPortal.extraChecks(taskId)+BizAdministrativePortal.extraChecks(taskId)
        if(mode=="response")return listOf(
            item("authority","사건 대응 권한","통지상 당사자·대리 권한을 직접 확인합니다."),
            item("target","사건·관할 및 회신기한","받은 공식 통지와 사건번호, 담당 기관, 기한을 대조합니다."),
            item("edition","기관이 지정한 회신 경로","답변·보완·자료제출 등 실제 요구와 서식 유형을 확인합니다."),
            item("required-evidence","요구자료·증거목록","통지에 요구된 자료와 첨부 여부를 확인합니다."),
            item("review","회신 직전 대조","실제 제출 전 내용을 대조합니다. 회신을 실행하지 않습니다.")
        )+BizAdministrativePortal.extraChecks(taskId)+BizTaxAuditPortal.extraChecks(taskId)
        if(mode=="registration")return listOf(
            item("authority","시스템 관리 권한","공식 시스템의 현재 사업장·관리 계정 권한을 확인합니다."),
            item("target","등록·수정 대상","실제 사업장과 변경할 기록 및 기간을 대조합니다."),
            item("edition","현재 등록 화면","등록 유형·필수 입력·자료 조건을 확인합니다."),
            item("required-evidence","등록에 필요한 자료","현장 확인 자료와 해당 시스템에서 요구하는 증빙을 대조합니다."),
            item("review","등록·변경 직전 대조","저장·등록 버튼을 누르기 전에 전체 내용을 확인합니다.")
        )+BizAdPortal.extraChecks(taskId)+BizSafetyPortal.extraChecks(taskId)+BizAdministrativePortal.extraChecks(taskId)
        return listOf(
            item("authority","신청인·대리 권한","공식 화면에서 본인/사업자/법인 회원 및 대리 권한을 대조합니다."),
            item("target","신청 대상 사업장 및 기간","공식 화면의 사업장·관할·대상 기간 또는 해당 사건을 확인합니다."),
            item("edition","현재 공식 서식 및 신청 유형","최신 공식 화면, 접수 유형과 적용 조건을 확인합니다."),
            item("required-evidence","공식 필수·조건부 첨부 목록","공식 화면에서 요구하는 모든 자료의 첨부 여부 및 해당 없는 조건을 대조합니다."),
            item("fee","수수료·납부 조건","공식 화면에 표시된 금액 및 납부 조건을 직접 확인합니다. 없으면 미적용을 확인합니다.",true),
            item("review","최종 제출 직전 화면","제출·전자서명·결제 버튼을 누르기 전 전체 내용을 확인합니다. 완료는 사용자 확인 기록일 뿐입니다.")
        )+BizForeignPortal.extraChecks(taskId)+BizAdministrativePortal.extraChecks(taskId)
    }
    fun attachments(r:BizRecord,c:BizContext):List<BizTransferField>{
        if(r.businessRef==null||c.profile?.id!=r.businessRef)return emptyList()
        return c.evidence.filter{it.caseId==r.id}.distinctBy{it.id}.sortedBy{it.id}.map{e->
            BizTransferField("evidence-"+e.id,e.label,"",e.kind+" / "+e.size+" bytes / SHA-256 "+e.sha256,
                setOf("첨부 확인","미적용 확인"),false)
        }
    }
    fun secret(label:String):Boolean{
        val norm=label.lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
        return listOf("비밀번호","이체암호","인증번호","인증서암호","보안카드","otp","password","pin번호","비밀키","액세스라이선스","엑세스라이선스","accesslicense","secretkey","apikey","api키","accesstoken","refreshtoken","액세스토큰","인증토큰","주민등록번호","외국인등록번호","여권번호","passportnumber").any{it in norm}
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
    fun fields(t:BizTask,r:BizRecord,c:BizContext,route:BizPortalRoute,eligibleForms:Map<String,List<BizFormField>>):Map<String,List<BizTransferField>>{
        require(route in BizPortalVariants.choices(t.id).values&&t.id==r.taskId)
        val fields=linkedMapOf("general" to general(t,r))
        val identity=business(r,c.profile)
        if(identity.isNotEmpty())fields["business"]=identity
        val checkedLegal=legal(t,r,c)
        if(checkedLegal.isNotEmpty())fields["legal"]=checkedLegal
        eligibleForms.forEach{(id,items)->fields[id]=form(items,r)}
        fields[submissionGroup]=submission(route.mode,t.id)
        val attach=attachments(r,c)
        if(attach.isNotEmpty())fields[attachmentGroup]=attach
        return fields.filterValues{it.isNotEmpty()}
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
        selected.isNotEmpty()&&selected.containsAll(requiredGroups(fields))&&
            (fields.keys.all{it in requiredGroups(fields)}||selected.any{it !in requiredGroups(fields)})&&selected.all{id->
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
            d.checks.all{(key,status)->fields.any{it.id==key&&status in allowed(it)&&(status!="대조 확인"||it.value.isNotBlank())}}
    fun mark(r:BizRecord,d:BizPortalTransferData,groupId:String,prepared:String,fields:List<BizTransferField>,fieldId:String,status:String):BizPortalTransferData{
        require(current(r,d,groupId,prepared,fields)&&status in checks&&fields.any{it.id==fieldId}){"준비자료가 변경되었습니다. 현재 자료를 다시 확인하십시오."}
        val f=fields.single{it.id==fieldId}
        require(status in allowed(f)){"이 항목에 허용된 확인 방식만 선택하십시오."}
        require(status!="대조 확인"||f.value.isNotBlank()){"빈 값은 공식 화면에서 직접 입력하거나 미적용 여부를 확인하십시오."}
        return d.copy(checks=d.checks+(fieldId to status),preSubmitReviewed=false)
    }
    fun finish(r:BizRecord,d:BizPortalTransferData,groupId:String,prepared:String,fields:List<BizTransferField>,confirmed:Boolean):BizPortalTransferData{
        require(confirmed&&current(r,d,groupId,prepared,fields)&&fields.isNotEmpty()&&d.checks.keys==fields.map{it.id}.toSet()){"현재 입력 후보를 모두 대조하십시오."}
        return d.copy(preSubmitReviewed=true)
    }
}
