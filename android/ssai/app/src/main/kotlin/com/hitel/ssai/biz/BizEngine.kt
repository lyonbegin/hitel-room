package com.hitel.ssai.biz

import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class BizTask(
    val id:String, val name:String, val domain:String, val variant:String,
    val steps:List<String>, val allowed_tools:List<String>, val scope:String,
    val closure_evidence:String, val restrictions:List<String>, val source_refs:String,
    val inputs:List<String>, val output:String, val workflow:String, val path:String, val guard:String
)
internal data class BizTurn(val role:String,val text:String)
internal data class BizRecord(
    val id:String, val taskId:String, val title:String, val values:Map<String,String> = emptyMap(),
    val draft:String = "", val updated:Long = System.currentTimeMillis(), val history:List<BizTurn>? = null, val localData:BizLocalData? = null,
    val businessRef:String?=null,val deadlines:List<BizDeadline>?=null,val safetyData:BizSafetyData?=null,val adData:BizAdData?=null,val hireData:BizHireData?=null,val draftReview:BizDraftReview?=null,val formInputs:Map<String,String>?=null,val receipts:List<BizReceipt>?=null,val vatData:BizVatData?=null,val reconcileData:BizReconcileData?=null,val timelineData:BizTimelineData?=null,val actionPlans:BizActionPlans?=null,val safetyRecords:BizSafetyRecordsData?=null,val settlementData:BizSettlementData?=null,val storeData:BizStoreData?=null,val msdsData:BizMsdsCaseData?=null,val dossierData:BizDossierData?=null,val calendarSlots:BizCalendarSlotsData?=null,val adAccessData:BizAdAccessData?=null,val safetyLabelData:BizSafetyLabelData?=null,val hireStatusData:BizHireStatusData?=null,val occupationalData:BizOccupationalData?=null,val translationData:BizTranslationData?=null,val mediaReviewData:BizMediaReviewData?=null,val smsStatus:BizSmsRecord?=null,val calendarCommit:BizCalendarCommitData?=null,val adExecutionStates:Map<String,Int>?=null,val paymentReconcileData:BizPaymentReconcileData?=null,val collection:Map<String,BizCollectionMark>?=null,val nationalTaxData:BizNationalTaxData?=null,val workerTable:BizWorkerTable?=null,val applicantData:BizApplicantData?=null,val deductionItems:List<BizDeductionItem>?=null,val legalPreparation:BizLegalPreparationData?=null,val humanEvents:List<BizHumanEvent>?=null,val portalTransfer:BizPortalTransferData?=null,val portalTransfers:Map<String,BizPortalTransferData>?=null,val wageReview:BizWageReviewData?=null,val portalReviewPlan:BizPortalReviewPlan?=null,val retirementReview:BizRetirementReviewData?=null,val leaveReview:BizLeaveReviewData?=null,val insuranceReview:BizInsuranceReviewData?=null,val portalVariants:Map<String,BizPortalVariantReview>?=null,val localPreparation:BizLocalPreparationMark?=null,val inputLinks:Map<String,BizCaseInputLink>?=null,val permitCaseLink:BizPermitCaseLink?=null,val permitCaseRouteReview:BizPermitCaseRouteReview?=null,val procedureData:BizProcedureData?=null
)
internal class BizCatalog(val tasks:List<BizTask>, val tools:Map<String,JsonObject>){
    init {
        require(tasks.size==163 && tasks.map{it.id}.toSet().size==163)
        require(tools.size==91)
        require(tasks.all{ t-> t.allowed_tools.containsAll(t.steps) && t.allowed_tools.all{it in tools}})
    }
    fun task(id:String)=tasks.firstOrNull{it.id==id} ?: error("Unknown Biz task")
    companion object {
        fun read(context:Context):BizCatalog{
            val gson=Gson()
            val tasks=context.assets.open("biz/catalog.json").bufferedReader().use{
                gson.fromJson(it,Array<BizTask>::class.java).toList()
            }
            val tools=context.assets.open("biz/tools.json").bufferedReader().use{
                JsonParser.parseReader(it).asJsonArray.map{e->e.asJsonObject}.associateBy{e->e.get("name").asString}
            }
            return BizCatalog(tasks,tools)
        }
    }
}

/** Local business records only; the existing customer crew tables are not changed. */
internal class BizDatabase(context:Context):SQLiteOpenHelper(context.applicationContext,"ssai_biz_v1.db",null,3) {
    private val journalContext=context.applicationContext
    private val gson=Gson()
    override fun onConfigure(db:SQLiteDatabase){super.onConfigure(db);db.setForeignKeyConstraintsEnabled(true)}
    private fun addV2(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE businesses (id TEXT PRIMARY KEY, encrypted_record TEXT NOT NULL)")
        db.execSQL("CREATE TABLE evidence (id TEXT PRIMARY KEY, case_id TEXT NOT NULL REFERENCES cases(id) ON DELETE CASCADE, encrypted_meta TEXT NOT NULL)")
        db.execSQL("CREATE INDEX evidence_case ON evidence(case_id)")
        db.execSQL("CREATE TABLE evidence_chunks (evidence_id TEXT NOT NULL REFERENCES evidence(id) ON DELETE CASCADE, seq INTEGER NOT NULL, ciphertext BLOB NOT NULL, PRIMARY KEY(evidence_id,seq))")
    }
    private fun addV3(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE external_actions (id TEXT PRIMARY KEY, case_id TEXT NOT NULL REFERENCES cases(id) ON DELETE CASCADE, encrypted_record TEXT NOT NULL)")
        db.execSQL("CREATE INDEX external_actions_case ON external_actions(case_id)")
    }
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE cases (id TEXT PRIMARY KEY, task_id TEXT NOT NULL, encrypted_record TEXT NOT NULL, updated INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX cases_updated ON cases(updated)")
        addV2(db);addV3(db)
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
        require(oldVersion in 1..2&&newVersion==3);if(oldVersion<2)addV2(db);addV3(db)
    }
    private fun hasLiveDelivery(actions:List<BizExternalAction>)=BizNaverDelivery.hasLiveDelivery(actions)
    fun save(record:BizRecord):BizRecord {
        record.wageReview?.let{require(record.taskId in BizWageReview.tasks);BizWageReview.compute(it)}
        record.retirementReview?.let{require(record.taskId==BizRetirementReview.task);BizRetirementReview.compute(it)}
        record.leaveReview?.let{require(record.taskId==BizLeaveReview.task);BizLeaveReview.compute(it)}
        record.insuranceReview?.let{require(record.taskId==BizInsuranceReview.task);BizInsuranceReview.compute(it)}
        require(record.collection.orEmpty().size<=50&&record.collection.orEmpty().all{(id,m)->
            id.startsWith(record.taskId+"-I")&&id.length<=20&&m.businessRef.length<=100&&m.kind in BizCollection.kinds&&
                m.ref.length<=100&&m.note.isNotBlank()&&m.note.length<=500&&m.fingerprint.matches(Regex("[0-9a-f]{64}"))
        }){"준비자료 확인 기록이 잘못되었습니다."}
        BizCaseInputLinks.validate(record)
        BizPermitCase.validate(record)
        BizPortalVariants.validate(record)
        record.localPreparation?.let{BizLocalPreparation.validate(record,it)}
        record.portalReviewPlan?.let{p->require(p.businessRef==record.businessRef&&p.groups.size in 1..50&&p.groups.distinct()==p.groups&&p.groups.all{it.length in 1..100}&&p.digest.matches(Regex("[0-9a-f]{64}")))}
        require(record.portalTransfers.orEmpty().size<=50&&record.portalTransfers.orEmpty().all{(key,value)->key==value.groupId})
        BizPortalTransfer.groups(record).values.forEach{p->
            require(p.businessRef==record.businessRef&&p.groupId.length in 1..100&&p.digest.matches(Regex("[0-9a-f]{64}"))&&
                p.checks.size<=500&&p.checks.keys.all{it.length in 1..160}&&p.checks.values.all{it in BizPortalTransfer.checks}){"접수 대조 기록의 사업장·형식 확인 필요"}
        }
        val saved=record.copy(updated=System.currentTimeMillis())
        val values=ContentValues().apply{
            put("id",saved.id);put("task_id",saved.taskId)
            put("encrypted_record",BizCipher.encrypt(gson.toJson(saved),saved.id))
            put("updated",saved.updated)
        }
        val db=writableDatabase;db.beginTransaction()
        try {
            val previous=db.query("cases",arrayOf("encrypted_record"),"id=?",arrayOf(saved.id),null,null,null).use{c->
                if(c.moveToFirst())gson.fromJson(BizCipher.decrypt(c.getString(0),saved.id),BizRecord::class.java) else null
            }
            BizCaseScope.validate(previous,saved)
            saved.businessRef?.let{id->
                require(db.query("businesses",arrayOf("id"),"id=?",arrayOf(id),null,null,null).use{it.moveToFirst()}){"등록된 사업장을 선택하십시오."}
            }
            val actions=externalActions(saved.id)
            require(actions.none{it.status in listOf("pending","uncertain")&&it.businessRef!=saved.businessRef}){"미확인 외부 작업의 사업장을 변경할 수 없습니다."}
            require(!hasLiveDelivery(actions.filter{it.businessRef!=saved.businessRef})){"광고가 ON으로 확인된 업무는 OFF 확인 전 사업장을 변경할 수 없습니다."}
            // REPLACE deletes the row and would cascade-delete attachments.
            if(db.update("cases",values,"id=?",arrayOf(saved.id))==0)check(db.insertOrThrow("cases",null,values)!=-1L)
            db.setTransactionSuccessful()
        }finally{db.endTransaction()}
        return saved
    }
    fun create(task:BizTask,businessRef:String?=null,draft:String="",permitCaseLink:BizPermitCaseLink?=null)=save(BizRecord(UUID.randomUUID().toString(),task.id,task.name,businessRef=businessRef,draft=draft,permitCaseLink=permitCaseLink))
    fun all():List<BizRecord> = readableDatabase.query("cases",arrayOf("id","encrypted_record"),null,null,null,null,"updated DESC").use{c->
        buildList{while(c.moveToNext())add(gson.fromJson(BizCipher.decrypt(c.getString(1),c.getString(0)),BizRecord::class.java))}
    }
    fun saveBusiness(profile:BizBusiness):BizBusiness{
        require(profile.name.isNotBlank()&&profile.fields().values.all{it.length<=200})
        profile.ops?.let(BizOperations::validate)
        require(gson.toJson(profile).toByteArray(Charsets.UTF_8).size<=480_000){"사업장 자료함 용량 한도입니다. 기존 자료를 정리하십시오."}
        val v=ContentValues().apply{put("id",profile.id);put("encrypted_record",BizCipher.encrypt(gson.toJson(profile),"business:"+profile.id))}
        check(writableDatabase.insertWithOnConflict("businesses",null,v,SQLiteDatabase.CONFLICT_REPLACE)!=-1L)
        return profile
    }
    fun businesses():List<BizBusiness> = readableDatabase.query("businesses",arrayOf("id","encrypted_record"),null,null,null,null,null).use{c->
        buildList{while(c.moveToNext())add(gson.fromJson(BizCipher.decrypt(c.getString(1),"business:"+c.getString(0)),BizBusiness::class.java))}
    }
    fun removeBusiness(id:String):Boolean{
        val db=writableDatabase;db.beginTransaction()
        try {
            if(all().any{it.businessRef==id})return false
            val removed=db.delete("businesses","id=?",arrayOf(id))==1;db.setTransactionSuccessful();return removed
        }finally{db.endTransaction()}
    }
    fun evidence(caseId:String):List<BizEvidence> = readableDatabase.query("evidence",arrayOf("id","encrypted_meta"),"case_id=?",arrayOf(caseId),null,null,null).use{c->
        buildList{while(c.moveToNext())add(gson.fromJson(BizCipher.decrypt(c.getString(1),"evidence:"+caseId+":"+c.getString(0)),BizEvidence::class.java))}
    }
    fun addEvidence(caseId:String,label:String,kind:String,input:java.io.InputStream):BizEvidence{
        require(label.isNotBlank()&&label.length<=160&&kind in BizCommon.kinds)
        val db=writableDatabase;db.beginTransaction()
        try {
            require(evidence(caseId).size<5){"업무당 첨부파일은 5개까지 허용합니다."}
            val id=UUID.randomUUID().toString()
            val record=ContentValues().apply{put("id",id);put("case_id",caseId);put("encrypted_meta","")}
            db.insertOrThrow("evidence",null,record)
            val digest=java.security.MessageDigest.getInstance("SHA-256")
            var total=0L;var seq=0;val buffer=ByteArray(128*1024)
            while(true){
                val n=input.read(buffer);if(n<0)break;if(n==0)continue
                total+=n;require(total<=8L*1024*1024){"파일은 8MiB 이하만 첨부할 수 있습니다."}
                val plain=buffer.copyOf(n);digest.update(plain)
                val row=ContentValues().apply{put("evidence_id",id);put("seq",seq);put("ciphertext",BizCipher.encryptBytes(plain,"chunk:$caseId:$id:$seq"))}
                db.insertOrThrow("evidence_chunks",null,row);seq++
            }
            require(total>0){"빈 파일은 첨부할 수 없습니다."}
            val meta=BizEvidence(id,caseId,label,kind,total,digest.digest().joinToString(""){"%02x".format(it)})
            val v=ContentValues().apply{put("encrypted_meta",BizCipher.encrypt(gson.toJson(meta),"evidence:$caseId:$id"))}
            check(db.update("evidence",v,"id=? AND case_id=?",arrayOf(id,caseId))==1)
            db.setTransactionSuccessful();return meta
        }finally{db.endTransaction()}
    }
    fun readEvidence(caseId:String,id:String):ByteArray {
        val db=readableDatabase;db.beginTransaction()
        try {
            val meta=evidence(caseId).firstOrNull{it.id==id}?:error("현재 업무에 속하지 않은 첨부파일")
            val out=java.io.ByteArrayOutputStream();var next=0
            db.query("evidence_chunks",arrayOf("seq","ciphertext"),"evidence_id=?",arrayOf(id),null,null,"seq ASC").use{c->
                while(c.moveToNext()){check(c.getInt(0)==next);val bytes=BizCipher.decryptBytes(c.getBlob(1),"chunk:$caseId:$id:$next")
                    check(out.size()+bytes.size<=8*1024*1024);out.write(bytes);next++}
            }
            val bytes=out.toByteArray();check(bytes.size.toLong()==meta.size)
            check(java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}==meta.sha256)
            db.setTransactionSuccessful();return bytes
        }finally{db.endTransaction()}
    }
    fun removeEvidence(caseId:String,id:String)=writableDatabase.delete("evidence","id=? AND case_id=?",arrayOf(id,caseId))
    fun externalActions(caseId:String):List<BizExternalAction> = readableDatabase.query("external_actions",arrayOf("id","encrypted_record"),"case_id=?",arrayOf(caseId),null,null,null).use{c->
        buildList{while(c.moveToNext())add(gson.fromJson(BizCipher.decrypt(c.getString(1),"external:$caseId:"+c.getString(0)),BizExternalAction::class.java))}.sortedByDescending{it.createdAt}
    }
    fun beginExternalAction(a:BizExternalAction){
        require(a.status=="pending"&&a.remoteId.isBlank())
        val db=writableDatabase;db.beginTransaction()
        try{
            val linked=db.query("cases",arrayOf("encrypted_record"),"id=?",arrayOf(a.caseId),null,null,null).use{c->
                if(c.moveToFirst())gson.fromJson(BizCipher.decrypt(c.getString(0),a.caseId),BizRecord::class.java).businessRef else null
            }
            require(a.businessRef.isNotBlank()&&linked==a.businessRef){"저장된 업무와 사업장 연결이 일치하지 않습니다."}
            val existing=externalActions(a.caseId)
            if(a.kind!="delivery_off")require(existing.none{it.status in listOf("pending","uncertain")}){"미확인 외부 실행 기록을 먼저 대사해 주세요."}
            if(a.kind=="delivery_on")require(a.deliveryPreview?.let{it.campaign==a.campaign&&it.group==a.template&&it.eligible(a.deliveryCap?:0)}==true)
            if(a.kind=="delivery_budget")require(a.campaignBudgetPreview?.let{it.id==a.campaign&&it.eligible(a.deliveryCap?:0)}==true&&BizNaverAdOps.validId(a.campaign))
            if(a.kind in listOf("delivery_on","delivery_off"))require(BizNaverAdOps.validId(a.campaign)&&BizNaverAdOps.validId(a.template))
            if(a.kind !in listOf("delivery_on","delivery_off","delivery_budget"))require(existing.none{it.account==a.account&&it.kind==a.kind&&it.campaign==a.campaign&&(a.kind !in listOf("keyword","creative")||it.template==a.template)&&it.name==a.name&&(a.kind!="creative"||(it.creativeDescription==a.creativeDescription&&it.creativePcUrl==a.creativePcUrl&&it.creativeMobileUrl==a.creativeMobileUrl))&&it.status in listOf("verified_locked","matched_locked")}){"이미 확인한 외부 항목입니다."}
            val v=ContentValues().apply{put("id",a.id);put("case_id",a.caseId);put("encrypted_record",BizCipher.encrypt(gson.toJson(a),"external:${a.caseId}:${a.id}"))}
            db.insertOrThrow("external_actions",null,v);db.setTransactionSuccessful()
        }finally{db.endTransaction()}
    }
    fun finishExternalAction(a:BizExternalAction,outcome:BizNaverOutcome):BizExternalAction{
        require(outcome.state in listOf("not_sent","uncertain","verified_locked","matched_locked","verified_active","verified_budget"))
        val db=writableDatabase;db.beginTransaction()
        try{
            val before=externalActions(a.caseId).singleOrNull{it.id==a.id}?:error("실행 기록 없음")
            require(before==a&&before.status in listOf("pending","uncertain"))
            val next=before.copy(status=outcome.state,remoteId=outcome.remoteId,note=outcome.note,updatedAt=System.currentTimeMillis())
            val v=ContentValues().apply{put("encrypted_record",BizCipher.encrypt(gson.toJson(next),"external:${a.caseId}:${a.id}"))}
            check(db.update("external_actions",v,"id=? AND case_id=?",arrayOf(a.id,a.caseId))==1)
            db.setTransactionSuccessful();return next
        }finally{db.endTransaction()}
    }
    fun remove(id:String):Int{
        val actions=externalActions(id)
        require(actions.none{it.status in listOf("pending","uncertain")}){"미확인 외부 실행 기록을 먼저 대사해 주세요."}
        require(!hasLiveDelivery(actions)){"광고가 ON으로 확인된 업무는 그룹 OFF 확인 후 삭제해 주세요."}
        val sms=BizSmsJournal.read(journalContext,id)
        require(sms==null||sms.sent.none{it=="pending"}){"미확인 문자 발송 기록이 남아 있습니다."}
        val calendar=BizCalendarCommit.read(journalContext,id)
        require(calendar==null||calendar.state=="verified_local"){"미확인 캘린더 등록 기록을 먼저 확인하십시오."}
        val removed=writableDatabase.delete("cases","id=?",arrayOf(id))
        if(removed>0){BizSmsJournal.clear(journalContext,id);BizCalendarCommit.clear(journalContext,id)}
        return removed
    }
}
internal object BizCipher {
    private const val alias="ssai.biz.local.aes.v1"
    @Synchronized private fun key():SecretKey{
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    fun encrypt(text:String,id:String):String=Base64.encodeToString(encryptBytes(text.toByteArray(Charsets.UTF_8),id),Base64.NO_WRAP)
    fun encryptBytes(bytes:ByteArray,id:String):ByteArray{
        val c=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key());updateAAD(id.toByteArray(Charsets.UTF_8))}
        return c.iv+c.doFinal(bytes)
    }
    fun decrypt(text:String,id:String):String=decryptBytes(Base64.decode(text,Base64.NO_WRAP),id).toString(Charsets.UTF_8)
    fun decryptBytes(bytes:ByteArray,id:String):ByteArray{
        require(bytes.size>12)
        val c=Cipher.getInstance("AES/GCM/NoPadding").apply{
            init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)));updateAAD(id.toByteArray(Charsets.UTF_8))
        }
        return c.doFinal(bytes.copyOfRange(12,bytes.size))
    }
}

/** Fail-closed planning tools. No external write, real submission, payment or approval can be triggered here. */
internal object BizTools {
    val implemented=setOf("case_open","missing_fields","rule_resolve","document_render","document_validate","authority_gate","review_gate","task_handoff","case_close","hire_plan","hire_post_prepare","approval_request")+BizNumbers.handlers+BizCommon.handlers+BizSafety.handlers+BizAds.handlers+BizHiring.handlers+BizReceiptTools.handlers+BizVat.handlers+BizReconciliation.handlers+BizEvidenceBundle.handlers+BizTimeline.handlers+BizActionPreparation.handlers+BizSafetyRecords.handlers+BizFormOperations.handlers+BizSettlement.handlers+BizStoreAudit.handlers+BizMsdsTools.handlers+BizDossier.handlers+BizCalendarSlots.handlers+BizAdAccess.handlers+BizSafetyLabel.handlers+BizHireStatus.handlers+BizOccupationalRecords.handlers+BizSafetyTranslate.handlers+BizMediaReview.handlers+BizSms.handlers+BizCalendarCommit.handlers+BizExecutionRoute.handlers+BizOfficialExecution.handlers
    fun supports(task:BizTask,name:String):Boolean = name in task.allowed_tools && name in implemented && (name !in BizFormOperations.handlers || BizFormOperations.supports(task,name) || BizWorkerRecords.supports(task,name) || BizLegalPreparation.supports(task,name)) && (name !in BizActionPreparation.handlers || BizActionPreparation.supports(task,name)) && (name !in BizVat.handlers || BizVat.supports(task) || BizTaxForm.supports(task,name) || BizNationalTax.supports(task,name) || BizDeductionReview.supports(task,name) || BizLegalPreparation.supports(task,name)) && (name !in BizNumbers.handlers || BizNumbers.supports(task,name) || BizWorkerRecords.supports(task,name)) && (name !in BizSafety.handlers || BizSafety.supports(task,name) || BizHumanEvents.supports(task,name)) && (name !in BizAds.handlers || BizAds.supports(task,name)) && (name !in BizHiring.handlers || BizHiring.supports(task,name) || BizApplicant.supports(task,name))
    fun available(task:BizTask,catalog:BizCatalog):JsonArray=JsonArray().apply{
        task.allowed_tools.filter{supports(task,it)}.forEach{add(catalog.tools.getValue(it))}
    }
    const val researchRuleRef = "local_research_20261231"
    fun missing(task:BizTask,record:BizRecord)=task.inputs.filter{record.values[it].isNullOrBlank()}
    fun draft(task:BizTask,record:BizRecord):String=buildString{
        appendLine("[검토용 업무 준비 문서 — 공식 서식/접수증 아님]")
        appendLine(task.name);appendLine("처리 유형: "+task.variant)
        appendLine("사용자 기록:")
        task.inputs.forEach{appendLine("- "+it+": "+record.values[it].orEmpty().ifBlank{"미확인"})}
        record.wageReview?.takeIf{task.id in BizWageReview.tasks}?.let{ appendLine(BizWageReview.render(it)) }
        record.retirementReview?.takeIf{task.id==BizRetirementReview.task}?.let{
            val calculation=BizRetirementReview.compute(it)
            appendLine("[퇴직금 내부 참고 산정 — 지급 또는 법적 확인 아님]")
            appendLine("계속근로일수: "+it.serviceDays+" / 산정기간 총일수: "+it.averagePeriodDays)
            appendLine("산입 임금 합계: "+it.averagePeriodPay+"원 / 1일 통상임금: "+it.dailyOrdinaryPay+"원")
            appendLine("1일 평균임금: "+calculation.averageDaily+"원 / 산정 기준: "+calculation.basisDaily+"원")
            appendLine("세전 참고액: "+calculation.estimateWon+"원 (원 미만 올림)")
        }
        record.leaveReview?.takeIf{task.id==BizLeaveReview.task}?.let{appendLine(BizLeaveReview.render(it))}
        record.insuranceReview?.takeIf{task.id==BizInsuranceReview.task}?.let{appendLine(BizInsuranceReview.render(it))}
        if(task.id in BizAdOperationalPlan.tasks){
            val d=record.adData
            if(d!=null&&BizAdOperationalPlan.ready(task,d))appendLine(BizAdOperationalPlan.render(task,d))
            else appendLine("[광고 업무별 세부 설정 미확인 — 준비 마침 기록 불가]")
        }
        appendLine("업무 절차(조사 자료): "+task.workflow)
        appendLine("예정 산출물: "+task.output)
        appendLine("종결에 필요한 증빙: "+task.closure_evidence)
        appendLine("최신 규칙과 실제 제출 권한 확인 필요. 외부 실행 없음.")
    }
    fun invoke(task:BizTask,record:BizRecord,name:String,args:JsonObject,catalog:BizCatalog,context:BizContext=BizContext()):JsonObject{
        fun result(status:String,message:String,data:Any?=null)=Gson().toJsonTree(mapOf(
            "status" to status,"case_ref" to record.id,"message" to message,"data" to data,
            "external_status" to "not_applicable","live_execution" to false)).asJsonObject
        if(task.id!=record.taskId)return result("blocked","선택된 업무 유형과 저장 기록이 불일치합니다.")
        if(!supports(task,name))return result("blocked","등록 또는 허용되지 않은 실행")
        val schema=catalog.tools.getValue(name).getAsJsonObject("parameters")
        val props=schema.getAsJsonObject("properties")
        if(args.keySet()!=props.keySet())return result("blocked","인자 필드 불일치")
        for((k,v) in args.entrySet()){
            val type=props.getAsJsonObject(k).get("type").asString
            val valid=when(type){
                "string"->v.isJsonPrimitive&&v.asJsonPrimitive.isString&&v.asString.length<=8192
                "integer"->v.isJsonPrimitive&&v.asJsonPrimitive.isNumber&&runCatching{v.asBigDecimal.intValueExact() in 1..100000}.getOrDefault(false)
                "number"->v.isJsonPrimitive&&v.asJsonPrimitive.isNumber&&runCatching{v.asBigDecimal.signum()>=0&&v.asBigDecimal<=java.math.BigDecimal("999999999999")}.getOrDefault(false)
                "array"->v.isJsonArray&&v.asJsonArray.size()<=100&&v.asJsonArray.all{it.isJsonPrimitive&&it.asJsonPrimitive.isString&&it.asString.length<=8192}
                else->false
            }
            if(!valid)return result("blocked","인자 유형 불일치")
        }
        if(args.has("case_ref") && args.get("case_ref").asString!=record.id)return result("blocked","다른 업무 접근 금지")
        if(args.get("rule_set_ref")?.takeIf{it.isJsonPrimitive}?.asString==BizPayrollReviewTools.rule){
            val (status,message,data)=BizPayrollReviewTools.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name=="review_gate"||name=="approval_request"){
            val (status,message,data)=BizReview.invoke(record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizOfficialExecution.handlers){
            val (status,message,data)=BizOfficialExecution.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizExecutionRoute.handlers){
            val (status,message,data)=BizExecutionRoute.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizCalendarCommit.handlers){
            val (status,message,data)=BizCalendarCommit.invoke(task,record,args)
            return result(status,message,data)
        }
        if(name in BizSms.handlers){
            val (status,message,data)=BizSms.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(name in BizMediaReview.handlers){
            val (status,message,data)=BizMediaReview.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizSafetyTranslate.handlers){
            val (status,message,data)=BizSafetyTranslate.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizOccupationalRecords.handlers){
            val (status,message,data)=BizOccupationalRecords.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizHireStatus.handlers){
            val (status,message,data)=BizHireStatus.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizSafetyLabel.handlers){
            val (status,message,data)=BizSafetyLabel.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizAdAccess.handlers){
            val (status,message,data)=BizAdAccess.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizCalendarSlots.handlers){
            val (status,message,data)=BizCalendarSlots.invoke(task,record,args)
            return result(status,message,data)
        }
        if(name in BizDossier.handlers){
            val (status,message,data)=BizDossier.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizMsdsTools.handlers){
            val (status,message,data)=BizMsdsTools.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizStoreAudit.handlers){
            val (status,message,data)=BizStoreAudit.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizSettlement.handlers){
            val (status,message,data)=BizSettlement.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(BizProcedureOps.supports(task,name)){
            val (status,message,data)=BizProcedureOps.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(BizLegalPreparation.supports(task,name)){
            val (status,message,data)=BizLegalPreparation.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(BizWorkerRecords.supports(task,name)){
            val (status,message,data)=BizWorkerRecords.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizFormOperations.handlers){
            val (status,message,data)=BizFormOperations.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizSafetyRecords.handlers){
            val (status,message,data)=BizSafetyRecords.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizActionPreparation.handlers){
            val (status,message,data)=BizActionPreparation.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizTimeline.handlers){
            val (status,message,data)=BizTimeline.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizEvidenceBundle.handlers){
            val (status,message,data)=BizEvidenceBundle.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizReconciliation.handlers){
            val (status,message,data)=BizReconciliation.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(BizDeductionReview.supports(task,name)){
            val (status,message,data)=BizDeductionReview.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(BizNationalTax.supports(task,name)){
            val (status,message,data)=BizNationalTax.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(BizTaxForm.supports(task,name)&&!(BizVat.supports(task)&&args.get("tax_kind")?.asString=="vat_general")){
            val (status,message,data)=BizTaxForm.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizVat.handlers){
            val (status,message,data)=BizVat.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(name in BizReceiptTools.handlers){
            val (status,message,data)=BizReceiptTools.invoke(record,name,args,context)
            return result(status,message,data)
        }
        if(BizApplicant.supports(task,name)){
            val (status,message,data)=BizApplicant.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(name in BizHiring.handlers){
            val (status,message,data)=BizHiring.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(name in BizAds.handlers){
            val (status,message,data)=BizAds.invoke(task,record,name,args)
            return result(status,message,data)
        }
        if(BizHumanEvents.supports(task,name)){
            val (status,message,data)=BizHumanEvents.invoke(task,record,args,context)
            return result(status,message,data)
        }
        if(name in BizSafety.handlers){
            val (status,message,data)=BizSafety.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizCommon.handlers){
            val (status,message,data)=BizCommon.invoke(record,name,args,context)
            return result(status,message,data)
        }
        if(name in BizNumbers.handlers){
            val (status,message,data)=BizNumbers.invoke(task,record,name,args,context)
            return result(status,message,data)
        }
        return when(name){
            "case_open"->if(args.get("task_id").asString==task.id)result("ok","현재 선택된 업무만 조회",mapOf("case_ref" to record.id,"task_id" to task.id)) else result("blocked","다른 업무 생성 금지")
            "missing_fields"->result(if(missing(task,record).isEmpty())"needs_review" else "needs_input",
                "조사 자료에서 추출한 후보 항목입니다. 법정 필수 여부는 현행화가 필요합니다.",missing(task,record))
            "rule_resolve"->result("needs_review","최신 원문·판본 미검증; 자동 적용 금지",mapOf("rule_set_ref" to researchRuleRef,"source_refs" to task.source_refs,"guard" to task.guard,"current_law_verified" to false))
            "document_render"->if(args.get("form_ref").asString=="internal_draft" && args.get("data_ref").asString==record.id && args.getAsJsonArray("attachment_refs").size()==0)
                if(task.id in BizProcedureOps.tasks)runCatching{result("ok","업무별 내부 대조표",BizProcedureOps.render(task,record,context))}.getOrElse{result("needs_input","업무별 대조 자료 확인 필요")}
                else if(task.id in BizRegistryReconcile.tasks)runCatching{val d=requireNotNull(record.dossierData);BizDossier.confirmed(task,record,context,d);result("ok","법인 변경 내부 대조표",BizRegistryReconcile.render(task,record,context,d))}.getOrElse{result("needs_input","법인 변경 대조표 확인 필요")}
                else if(record.permitCaseLink==null)result("ok","내부 준비문서만 생성; 저장은 사용자 버튼으로 수행",draft(task,record))
                else runCatching{result("ok","개별 인허가 내부 준비문서만 생성",BizPermitCase.draft(task,record,context.profile))}.getOrElse{result("needs_input","개별 인허가 원본 검토 재확인 필요")}
                else result("blocked","공식 양식·외부 참조는 연결되지 않았습니다")
            "document_validate"->{
                if(args.get("document_ref").asString!=record.id||args.get("rule_set_ref").asString!=researchRuleRef)
                    return result("blocked","현재 업무의 저장된 내부 문서와 조사 자료 참조만 허용합니다.")
                val errors=buildList{
                    if(record.draft.isBlank())add("저장된 내부 문서 없음")
                    if(record.businessRef==null||record.businessRef!=context.profile?.id)add("연결 사업장 확인 필요")
                    missing(task,record).forEach{add("준비 후보 미기재: "+it)}
                    addAll(BizPermitCase.missing(record,context.profile))
                    if(!BizRegistryReconcile.current(task,record,context))add("법인 변경 대조표 및 증빙 재확인")
                }
                val review=BizReview.status(record,context)
                val evidence=context.evidence.filter{it.caseId==record.id}
                val warnings=buildList{
                    if(review!="local_reviewed")add("현재 문서와 자료의 사용자 검토 필요")
                    if(evidence.isEmpty())add("첨부 증빙 없음; 필수 여부 별도 확인")
                    add("현행 공식 양식·법정 필수 항목 및 증빙 진위 미검증")
                }
                result(if(errors.isEmpty())"needs_review" else "needs_input",
                    "저장 문서와 입력 후보·연결 사업장·검토 상태의 내부 검증입니다.",
                    mapOf("validation_ref" to record.id,"errors" to errors,"warnings" to warnings,
                        "local_review_state" to review,"attachment_count" to evidence.size,"official_validated" to false))
            }
            "hire_plan"->{
                val count=record.values["채용 인원"]?.trim()?.toIntOrNull()
                val fields=listOf("직무","실제 담당업무","근무지","고용 형태","근무시간·휴게시간","급여·지급조건","채용기간")
                val missing=fields.filter{record.values[it].isNullOrBlank()}+(if(count==null||count<1)listOf("채용 인원")else emptyList())
                if(args.get("position_ref").asString!=record.id)return result("blocked","업무 참조 불일치")
                if(missing.isNotEmpty())result("needs_input","채용 계획의 실제 조건을 확인해 주세요.",missing)
                else if(args.get("headcount").asInt!=count)result("blocked","입력된 채용 인원과 불일치")
                else result("needs_review","기록된 조건으로 채용계획 초안을 만들었습니다. 법정 근로조건 및 정책은 검토가 필요합니다.",
                    mapOf("plan_ref" to record.id,"headcount" to count,"fields" to fields.associateWith{record.values.getValue(it)}))
            }
            "hire_post_prepare"->{
                val keys=listOf("매장 공개 명칭","직무","실제 담당업무","채용 인원","근무지","고용 형태","근무시간·휴게시간","급여·지급조건","지원 방법(공개용)","채용기간","게시 채널")
                val missing=keys.filter{record.values[it].isNullOrBlank()}
                if(args.get("job_plan_ref").asString!=record.id)return result("blocked","업무 참조 불일치")
                if(missing.isNotEmpty())result("needs_input","공고 작성 조건 누락",missing)
                else if(record.values["채용 인원"]?.toIntOrNull()?.let{it>0}!=true)result("needs_input","채용 인원을 양의 정수로 입력해 주세요.")
                else if(args.get("channel_id").asString!=record.values["게시 채널"])result("blocked","게시 채널 불일치")
                else result("needs_review","공고 초안입니다. 실제 게시하지 않았으며 법적·매체 정책 검토 필요.",
                    keys.joinToString("\n"){it+": "+record.values.getValue(it)})
            }
            "authority_gate"->result("blocked","공식 권한 또는 심사 연동 미구현")
            "task_handoff"->result("needs_review","본인 또는 적격자 확인 필요",task.guard)
            "case_close"->{
                if(args.getAsJsonArray("result_refs").map{it.asString}!=listOf(record.id))
                    return result("blocked","현재 업무의 결과 참조만 허용합니다.")
                val evidence=context.evidence.filter{it.caseId==record.id}
                val receipts=record.receipts.orEmpty().filter{row->
                    record.businessRef!=null&&row.businessRef==record.businessRef&&
                    row.draftSha256==BizReceipts.draftHash(record.draft)&&
                    evidence.any{it.id==row.evidenceId&&it.sha256==row.evidenceSha256}
                }
                val unmet=buildList{
                    if(record.businessRef==null||record.businessRef!=context.profile?.id)add("사업장 확인 필요")
                    if(record.draft.isBlank())add("내부 문서 저장 필요")
                    if(missing(task,record).isNotEmpty())add("준비 자료 후보 누락 확인 필요")
                    if(BizReview.status(record,context)!="local_reviewed")add("현재 자료의 사용자 검토 필요")
                    if(receipts.isEmpty())add("현재 문서와 연결된 처리 증빙 없음")
                    add("업무별 공식 또는 현장 종결조건 별도 검증 필요")
                }
                result("blocked","종결 준비 상태를 검사했습니다. 실제 완료 상태를 저장하지 않습니다.",
                    mapOf("case_state" to "not_closed","unmet_conditions" to unmet,
                        "matching_user_reported_receipts" to receipts.size,"closure_evidence" to task.closure_evidence,
                        "local_preparation_recorded" to (record.localPreparation!=null),"local_preparation_current_verified" to false,
                        "agency_verified" to false,"closed" to false))
            }
            else->result("blocked","미구현")
        }
    }
}

