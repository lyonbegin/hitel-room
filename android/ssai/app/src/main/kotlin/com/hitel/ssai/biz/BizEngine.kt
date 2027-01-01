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
    val draft:String = "", val updated:Long = System.currentTimeMillis(), val history:List<BizTurn>? = null, val localData:BizLocalData? = null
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

/** Local business records only; no customer crew or underlying action-agent tables are changed. */
internal class BizDatabase(context:Context):SQLiteOpenHelper(context.applicationContext,"ssai_biz_v1.db",null,1) {
    private val gson=Gson()
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE cases (id TEXT PRIMARY KEY, task_id TEXT NOT NULL, encrypted_record TEXT NOT NULL, updated INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX cases_updated ON cases(updated)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) { error("Biz migration required") }
    fun save(record:BizRecord):BizRecord {
        val saved=record.copy(updated=System.currentTimeMillis())
        val values=ContentValues().apply{
            put("id",saved.id);put("task_id",saved.taskId)
            put("encrypted_record",BizCipher.encrypt(gson.toJson(saved),saved.id))
            put("updated",saved.updated)
        }
        check(writableDatabase.insertWithOnConflict("cases",null,values,SQLiteDatabase.CONFLICT_REPLACE)!=-1L)
        return saved
    }
    fun create(task:BizTask)=save(BizRecord(UUID.randomUUID().toString(),task.id,task.name))
    fun all():List<BizRecord> = readableDatabase.query("cases",arrayOf("id","encrypted_record"),null,null,null,null,"updated DESC").use{c->
        buildList{while(c.moveToNext())add(gson.fromJson(BizCipher.decrypt(c.getString(1),c.getString(0)),BizRecord::class.java))}
    }
    fun remove(id:String)=writableDatabase.delete("cases","id=?",arrayOf(id))
}
private object BizCipher {
    private const val alias="ssai.biz.local.aes.v1"
    @Synchronized private fun key():SecretKey{
        val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (store.getKey(alias,null) as? SecretKey)?.let{return it}
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
    fun encrypt(text:String,id:String):String{
        val c=Cipher.getInstance("AES/GCM/NoPadding").apply{init(Cipher.ENCRYPT_MODE,key());updateAAD(id.toByteArray(Charsets.UTF_8))}
        return Base64.encodeToString(c.iv+c.doFinal(text.toByteArray(Charsets.UTF_8)),Base64.NO_WRAP)
    }
    fun decrypt(text:String,id:String):String{
        val bytes=Base64.decode(text,Base64.NO_WRAP)
        require(bytes.size>12)
        val c=Cipher.getInstance("AES/GCM/NoPadding").apply{
            init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes.copyOfRange(0,12)));updateAAD(id.toByteArray(Charsets.UTF_8))
        }
        return c.doFinal(bytes.copyOfRange(12,bytes.size)).toString(Charsets.UTF_8)
    }
}

/** Fail-closed planning tools. No external write, real submission, payment or approval can be triggered here. */
internal object BizTools {
    val implemented=setOf("case_open","missing_fields","rule_resolve","document_render","document_validate","authority_gate","review_gate","task_handoff","case_close","hire_plan","hire_post_prepare")+BizNumbers.handlers
    fun available(task:BizTask,catalog:BizCatalog):JsonArray=JsonArray().apply{
        task.allowed_tools.filter{it in implemented && (it !in BizNumbers.handlers || BizNumbers.supports(task,it))}.forEach{add(catalog.tools.getValue(it))}
    }
    fun missing(task:BizTask,record:BizRecord)=task.inputs.filter{record.values[it].isNullOrBlank()}
    fun draft(task:BizTask,record:BizRecord):String=buildString{
        appendLine("[검토용 업무 준비 문서 — 공식 서식/접수증 아님]")
        appendLine(task.name);appendLine("처리 유형: "+task.variant)
        appendLine("사용자 기록:")
        task.inputs.forEach{appendLine("- "+it+": "+record.values[it].orEmpty().ifBlank{"미확인"})}
        appendLine("업무 절차(조사 자료): "+task.workflow)
        appendLine("예정 산출물: "+task.output)
        appendLine("종결에 필요한 증빙: "+task.closure_evidence)
        appendLine("최신 규칙과 실제 제출 권한 확인 필요. 외부 실행 없음.")
    }
    fun invoke(task:BizTask,record:BizRecord,name:String,args:JsonObject,catalog:BizCatalog):JsonObject{
        fun result(status:String,message:String,data:Any?=null)=Gson().toJsonTree(mapOf(
            "status" to status,"case_ref" to record.id,"message" to message,"data" to data,
            "external_status" to "not_applicable","live_execution" to false)).asJsonObject
        if(name !in task.allowed_tools || name !in implemented)return result("blocked","등록 또는 허용되지 않은 실행")
        val schema=catalog.tools.getValue(name).getAsJsonObject("parameters")
        val props=schema.getAsJsonObject("properties")
        if(args.keySet()!=props.keySet())return result("blocked","인자 필드 불일치")
        for((k,v) in args.entrySet()){
            val type=props.getAsJsonObject(k).get("type").asString
            val valid=when(type){
                "string"->v.isJsonPrimitive&&v.asJsonPrimitive.isString&&v.asString.length<=8192
                "integer"->v.isJsonPrimitive&&v.asJsonPrimitive.isNumber&&runCatching{v.asBigDecimal.intValueExact() in 1..100000}.getOrDefault(false)
                "array"->v.isJsonArray&&v.asJsonArray.size()<=100&&v.asJsonArray.all{it.isJsonPrimitive&&it.asJsonPrimitive.isString&&it.asString.length<=8192}
                else->false
            }
            if(!valid)return result("blocked","인자 유형 불일치")
        }
        if(args.has("case_ref") && args.get("case_ref").asString!=record.id)return result("blocked","다른 업무 접근 금지")
        if(name in BizNumbers.handlers){
            val (status,message,data)=BizNumbers.invoke(task,record,name,args)
            return result(status,message,data)
        }
        return when(name){
            "case_open"->if(args.get("task_id").asString==task.id)result("ok","현재 선택된 업무만 조회",mapOf("case_ref" to record.id,"task_id" to task.id)) else result("blocked","다른 업무 생성 금지")
            "missing_fields"->result(if(missing(task,record).isEmpty())"needs_review" else "needs_input",
                "조사 자료에서 추출한 후보 항목입니다. 법정 필수 여부는 현행화가 필요합니다.",missing(task,record))
            "rule_resolve"->result("needs_review","최신 원문·판본 미검증; 자동 적용 금지",mapOf("source_refs" to task.source_refs,"guard" to task.guard))
            "document_render"->if(args.get("form_ref").asString=="internal_draft" && args.get("data_ref").asString==record.id && args.getAsJsonArray("attachment_refs").size()==0)
                result("ok","내부 준비문서만 생성; 저장은 사용자 버튼으로 수행",draft(task,record))
                else result("blocked","공식 양식·외부 참조는 연결되지 않았습니다")
            "document_validate"->result("needs_review","누락 후보만 확인; 법적·공식 유효성은 확인되지 않음",missing(task,record))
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
            "authority_gate","review_gate"->result("blocked","공식 권한 또는 심사 연동 미구현")
            "task_handoff"->result("needs_review","본인 또는 적격자 확인 필요",task.guard)
            "case_close"->result("blocked","외부/현장 종결 확인 미구현",task.closure_evidence)
            else->result("blocked","미구현")
        }
    }
}
