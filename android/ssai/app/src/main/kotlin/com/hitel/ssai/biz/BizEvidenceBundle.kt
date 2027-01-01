package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonObject
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Only selected, same-case attachments are exported. No network writes. */
internal object BizEvidenceBundle {
    val handlers=setOf("tax_audit_pack")
    private const val maxFile=8L*1024*1024
    private const val maxTotal=5*maxFile
    data class Entry(val id:String,val archivePath:String,val originalName:String,val kind:String,val size:Long,val sha256:String)
    data class Plan(val schema:Int=1,val taskId:String,val taskName:String,val caseId:String,val entries:List<Entry>,
        val officialSubmission:Boolean=false,val originalAuthenticityVerified:Boolean=false)
    private fun safeName(name:String)=name.replace(Regex("[^\\p{L}\\p{N}._-]"),"_").take(100).trim('.').ifBlank{"attachment"}
    fun plan(task:BizTask,record:BizRecord,context:BizContext,selected:List<String>):Plan{
        require(task.id==record.taskId){"업무 유형이 다릅니다."}
        require(record.businessRef!=null&&record.businessRef==context.profile?.id){"연결된 사업장을 확인하십시오."}
        require(selected.size in 1..5&&selected.distinct().size==selected.size){"1~5개 증빙을 중복 없이 선택하십시오."}
        val entries=selected.mapIndexed{i,id->
            val e=context.evidence.singleOrNull{it.caseId==record.id&&it.id==id}?:error("현재 업무의 첨부파일이 아닙니다.")
            require(e.size in 1..maxFile&&e.sha256.matches(Regex("[a-f0-9]{64}"))){"증빙 메타데이터가 올바르지 않습니다."}
            Entry(e.id,"evidence/"+(i+1).toString().padStart(2,'0')+"_"+safeName(e.label),e.label,e.kind,e.size,e.sha256)
        }
        require(entries.sumOf{it.size}<=maxTotal){"증빙 묶음 크기 초과"}
        return Plan(taskId=task.id,taskName=task.name,caseId=record.id,entries=entries)
    }
    private fun hash(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
    private fun checked(e:Entry,read:(String)->ByteArray):ByteArray=read(e.id).also{
        require(it.size.toLong()==e.size&&hash(it)==e.sha256){"증빙 해시 또는 크기 불일치"}
    }
    /** Preflight all originals before opening the supplied output; each write is also rechecked. */
    fun write(plan:Plan,read:(String)->ByteArray,open:()->OutputStream){
        require(plan.entries.size in 1..5)
        require(plan.entries.map{it.archivePath}.distinct().size==plan.entries.size)
        require(plan.entries.all{it.archivePath.matches(Regex("evidence/[0-9]{2}_[\\p{L}\\p{N}._-]{1,100}"))&&it.size in 1..maxFile})
        require(plan.entries.sumOf{it.size}<=maxTotal)
        plan.entries.forEach{checked(it,read)}
        ZipOutputStream(open()).use{zip->
            fun entry(name:String,b:ByteArray){zip.putNextEntry(ZipEntry(name));zip.write(b);zip.closeEntry()}
            entry("manifest.json",Gson().toJson(plan).toByteArray(Charsets.UTF_8))
            entry("README.txt",("업무 제출 준비용 증빙 묶음입니다.\nSHA-256은 저장된 첨부 원본과 내보낸 바이트의 일치 확인이며 문서의 발행기관 또는 진위를 인증하지 않습니다.\n공식 접수 및 전송은 하지 않았습니다.\n").toByteArray(Charsets.UTF_8))
            plan.entries.forEach{entry(it.archivePath,checked(it,read))}
        }
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject,ctx:BizContext):Triple<String,String,Any?>{
        fun blocked(msg:String)=Triple<String,String,Any?>("blocked",msg,null)
        if(n!="tax_audit_pack"||n !in t.allowed_tools||t.id!=r.taskId||a.get("case_ref")?.asString!=r.id)return blocked("현재 업무만 허용합니다.")
        val notice=a.get("notice_ref")?.asString.orEmpty()
        val ids=a.getAsJsonArray("record_refs").map{it.asString}
        if(notice !in ids)return blocked("고지·요청 문서가 선택된 증빙 목록에 포함되어야 합니다.")
        if(!ctx.evidence.any{it.caseId==r.id&&it.id==notice&&it.kind in setOf("고지·영수증","신고서","증빙")})return blocked("현재 업무의 고지 또는 요청 증빙 참조가 필요합니다.")
        return runCatching{
            val p=plan(t,r,ctx,ids)
            Triple<String,String,Any?>("needs_review","선택한 증빙의 메타데이터 묶음입니다. 실제 ZIP 파일은 기기에서 본인이 선택 및 저장해야 합니다.",
                mapOf("attachment_count" to p.entries.size,"total_bytes" to p.entries.sumOf{it.size},
                    "notice_included" to true,"original_bytes_checked" to false,"exported" to false,"submitted" to false))
        }.getOrElse{blocked(it.message?:"증빙 목록 확인 필요")}
    }
}
