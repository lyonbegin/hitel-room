package com.hitel.ssai.biz

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.util.UUID

internal data class BizSmsRecord(val caseId:String,val businessRef:String,val actionId:String,val createdAt:Long,val sent:List<String>,val reports:List<Boolean>,val uncertain:Boolean=false)
internal object BizSmsJournal{
    private val gson=Gson()
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("ssai_biz_sms_journal",Context.MODE_PRIVATE)
    private fun aad(id:String)="biz-sms:"+id
    @Synchronized fun read(c:Context,id:String):BizSmsRecord?=prefs(c).getString(id,null)?.let{gson.fromJson(BizCipher.decrypt(it,aad(id)),BizSmsRecord::class.java)}
    private fun write(c:Context,r:BizSmsRecord){
        check(prefs(c).edit().putString(r.caseId,BizCipher.encrypt(gson.toJson(r),aad(r.caseId))).commit()){"발송 기록 저장 실패"}
    }
    @Synchronized fun begin(c:Context,caseId:String,businessRef:String,parts:Int):BizSmsRecord{
        require(caseId.isNotBlank()&&businessRef.isNotBlank()&&parts in 1..30)
        require(read(c,caseId)==null){"이 업무에 이미 발송 시도 기록이 있습니다. 결과를 확인하십시오. 자동 재전송하지 않습니다."}
        return BizSmsRecord(caseId,businessRef,UUID.randomUUID().toString(),System.currentTimeMillis(),List(parts){"pending"},List(parts){false}).also{write(c,it)}
    }
    @Synchronized fun uncertain(c:Context,r:BizSmsRecord){
        val old=read(c,r.caseId)?.takeIf{it.actionId==r.actionId}?:return
        write(c,old.copy(uncertain=true))
    }
    @Synchronized fun callback(c:Context,caseId:String,actionId:String,part:Int,kind:String,ok:Boolean){
        val old=read(c,caseId)?.takeIf{it.actionId==actionId}?:return
        if(part !in old.sent.indices)return
        val next=when(kind){
            "sent"->if(old.sent[part]!="pending")old else old.copy(sent=old.sent.mapIndexed{i,v->if(i==part)if(ok)"accepted" else "failed" else v})
            "delivery"->if(!ok)old else old.copy(reports=old.reports.mapIndexed{i,v->if(i==part)true else v})
            else->return
        }
        write(c,next)
    }
    @Synchronized fun clear(c:Context,id:String){check(prefs(c).edit().remove(id).commit())}
    fun state(r:BizSmsRecord)=when{
        r.sent.all{it=="accepted"}->"send_callback_success"
        r.sent.any{it=="pending"}->if(r.uncertain)"dispatch_uncertain" else "pending"
        r.sent.all{it=="failed"}->"send_callback_failed"
        else->"partial_failure"
    }
}
class BizSmsResultReceiver:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        val data=intent.data?:return
        if(data.scheme!="ssai-biz-sms"||data.host!="result")return
        val path=data.pathSegments
        if(path.size!=4)return
        runCatching{BizSmsJournal.callback(context,path[0],path[1],path[2].toInt(),path[3],resultCode==Activity.RESULT_OK)}
    }
}
internal object BizSms{
    val handlers=setOf("message_send","message_status")
    private fun pending(c:Context,r:BizSmsRecord,i:Int,kind:String):PendingIntent{
        val uri=Uri.Builder().scheme("ssai-biz-sms").authority("result").appendPath(r.caseId).appendPath(r.actionId).appendPath(i.toString()).appendPath(kind).build()
        return PendingIntent.getBroadcast(c,0,Intent(c,BizSmsResultReceiver::class.java).setData(uri),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
    }
    @Suppress("DEPRECATION")
    fun send(c:Context,t:BizTask,r:BizRecord,p:BizMessagePlan,number:String):BizSmsRecord{
        require(t.id==r.taskId&&"message_send" in t.allowed_tools&&p.channel=="sms"&&p.confirmed)
        BizActionPreparation.message(t,p)
        require(c.checkSelfPermission(Manifest.permission.SEND_SMS)==PackageManager.PERMISSION_GRANTED){"문자 발송 권한이 필요합니다."}
        val phone=BizHiringHandoff.phone(number)
        val sub=SubscriptionManager.getDefaultSmsSubscriptionId();require(sub>=0&&sub!=Int.MAX_VALUE){"기기의 기본 문자 SIM을 먼저 지정하십시오."}
        val manager=SmsManager.getSmsManagerForSubscriptionId(sub)
        val parts=manager.divideMessage(p.content);require(parts.size in 1..30)
        val action=BizSmsJournal.begin(c,r.id,r.businessRef?:error("사업장 연결 필요"),parts.size)
        try{
            val sent=ArrayList(parts.indices.map{pending(c,action,it,"sent")});val delivered=ArrayList(parts.indices.map{pending(c,action,it,"delivery")})
            if(parts.size==1)manager.sendTextMessage(phone,null,parts[0],sent[0],delivered[0])
            else manager.sendMultipartTextMessage(phone,null,parts,sent,delivered)
        }catch(e:Exception){BizSmsJournal.uncertain(c,action);error("발송 요청 결과가 불확실합니다. 자동 재전송하지 않습니다.")}
        return action
    }
    fun invoke(t:BizTask,r:BizRecord,n:String,a:JsonObject):Triple<String,String,Any?>{
        if(t.id!=r.taskId||n !in handlers||n !in t.allowed_tools||a.get("case_ref")?.asString!=r.id)
            return Triple("blocked","현재 업무의 문자 발송 기록만 허용합니다.",null)
        if(n=="message_send"){
            if(a.get("action_ref")?.asString!=r.id||a.get("approval_ref")?.asString!="device_user_confirmation")return Triple("blocked","실제 발송은 기기에서 별도 승인해야 합니다.",null)
            return Triple("needs_review","AI 호출만으로 발송하지 않습니다. 확정 문구·수신번호를 확인한 뒤 기기 발송 버튼에서 실제 승인을 수행하십시오.",mapOf("route" to "message_device","sent_by_this_call" to false))
        }
        if(a.get("message_ref")?.asString!=r.id)return Triple("blocked","현재 업무 참조만 허용합니다.",null)
        val d=r.smsStatus?.takeIf{it.caseId==r.id&&it.businessRef==r.businessRef}?:return Triple("needs_input","현재 업무에 실제 SMS 발송 기록이 없습니다.",null)
        return Triple("needs_review","기기 문자 발송 콜백 및 통신망 보고 수신 기록입니다. 상대방 수신·열람은 인증하지 않습니다.",
            mapOf("state" to BizSmsJournal.state(d),"parts" to d.sent.size,"send_success_parts" to d.sent.count{it=="accepted"},
                "send_failed_parts" to d.sent.count{it=="failed"},"delivery_reports_received" to d.reports.count{it},"recipient_read_verified" to false))
    }
}
