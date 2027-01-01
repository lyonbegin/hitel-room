package com.hitel.ssai.biz

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.delay
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizActionPreparationPanel(task:BizTask,record:BizRecord,ctx:BizContext,data:BizActionPlans,busy:Boolean,update:(BizActionPlans)->Unit,save:()->Unit){
    if(!BizActionPreparation.enabled(task))return
    val app=LocalContext.current
    var number by remember(record.id){mutableStateOf("")}
    var confirm by remember{mutableStateOf("")}
    var notice by remember{mutableStateOf("")}
    var smsState by remember(record.id){mutableStateOf<BizSmsRecord?>(null)}
    var smsReadable by remember(record.id){mutableStateOf(false)}
    var permissionGranted by remember{mutableStateOf(app.checkSelfPermission(Manifest.permission.SEND_SMS)==PackageManager.PERMISSION_GRANTED)}
    val requestSms=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->permissionGranted=granted;notice=if(granted)"권한이 허용되었습니다. 실제 발송은 별도로 확인하십시오." else "문자 발송 권한이 허용되지 않았습니다."}
    if("message_send" in task.allowed_tools)LaunchedEffect(record.id){
        while(true){
            runCatching{BizSmsJournal.read(app,record.id)}.onSuccess{smsState=it;smsReadable=true}.onFailure{smsReadable=false}
            delay(1500)
        }
    }
    Section("업무 실행 준비")
    if(BizActionPreparation.supports(task,"payment_prepare")){
        val p=data.payment
        Label("납부·지급 준비안",16f,700)
        Hint("사용자가 고지서나 확정 지급내역에서 확인한 금액과 수취처 표시명만 기록하십시오. 계좌번호 및 인증정보는 입력하지 마십시오.")
        ctx.evidence.filter{it.caseId==record.id&&it.kind in setOf("고지·영수증","신고서","증빙")}.forEach{e->
            Pill(e.label,p.evidenceId==e.id){if(!busy)update(data.copy(payment=p.copy(evidenceId=e.id,confirmed=false)))}
        }
        Input("수취처 표시명",p.payeeAlias,{if(!busy)update(data.copy(payment=p.copy(payeeAlias=it.take(120),confirmed=false)))})
        Input("확인된 지급 금액(원)",p.amount,{if(!busy)update(data.copy(payment=p.copy(amount=it.take(13),confirmed=false)))})
        Input("확인된 납부·지급 기한",p.due,{if(!busy)update(data.copy(payment=p.copy(due=it.take(10),confirmed=false)))},placeholder="YYYY-MM-DD")
        Secondary("납부안 확인",!busy){runCatching{
            val next=p.copy(confirmed=true);BizActionPreparation.payment(task,record,ctx,next);next
        }.onSuccess{update(data.copy(payment=it));save();notice="납부 준비안을 확인했습니다. 이체·납부는 하지 않았습니다."}.onFailure{notice=it.message?:"납부 자료 확인 필요"}}
        if(p.confirmed)Hint("사용자 확인 금액: "+p.amount+"원 · 기한 "+p.due+" · 실제 납부 미확인")
    }
    if(BizActionPreparation.supports(task,"message_prepare")){
        val p=data.message
        Label("연락 발송안",16f,700)
        listOf("sms","email").forEach{channel->Pill(if(channel=="sms")"문자" else "이메일",p.channel==channel){if(!busy){number="";update(data.copy(message=p.copy(channel=channel,confirmed=false)))}}}
        Input("수신 대상 표시명(실제 주소 제외)",p.recipientAlias,{if(!busy)update(data.copy(message=p.copy(recipientAlias=it.take(120),confirmed=false)))})
        Input("발송 목적 / 제목",p.purpose,{if(!busy)update(data.copy(message=p.copy(purpose=it.take(120),confirmed=false)))})
        Input("확정할 안내 문구",p.content,{if(!busy)update(data.copy(message=p.copy(content=it.take(if(p.channel=="sms")1200 else 8000),confirmed=false)))},multi=true)
        Secondary("발송안 확인",!busy){runCatching{val next=p.copy(confirmed=true);BizActionPreparation.message(task,next);next}
            .onSuccess{update(data.copy(message=it));save();notice="발송안을 저장했습니다."}.onFailure{notice=it.message?:"문구 및 목적 확인 필요"}}
        Input(if(p.channel=="sms")"실제 수신번호(저장하지 않음)" else "실제 수신 이메일(저장하지 않음)",number,{if(!busy)number=it.take(254)})
        fun addressValid()=if(p.channel=="sms")runCatching{BizHiringHandoff.phone(number)}.isSuccess else android.util.Patterns.EMAIL_ADDRESS.matcher(number).matches()&&!number.any{it.isWhitespace()||it in ",;?&#"}
        Primary("확인된 발송안으로 앱 열기",!busy&&p.confirmed&&addressValid()){confirm="message"}
        if("message_send" in task.allowed_tools&&p.channel=="sms"){
            Hint("기기 직접 SMS 발송은 업무당 한 번만 시도합니다. 통신 요금 및 발송 실패 가능성이 있습니다.")
            if(!permissionGranted)Secondary("직접 발송 권한 요청",!busy){requestSms.launch(Manifest.permission.SEND_SMS)}
            Primary("실제 SMS 발송 확인",!busy&&permissionGranted&&smsReadable&&smsState==null&&p.confirmed&&addressValid()&&record.businessRef!=null){confirm="sms_direct"}
            if(confirm=="sms_direct")Confirm("실제 SMS 발송","수신 번호: "+number+"\n\n"+p.content+"\n\n위 문구를 실제 문자로 발송합니다.",{confirm=""}){
                runCatching{require(addressValid());BizSms.send(app,task,record,p,number)}
                    .onSuccess{smsState=it;number="";notice="문자 발송을 요청했습니다. 콜백 결과를 기다리십시오."}
                    .onFailure{notice=it.message?:"발송 요청 실패. 자동 재전송하지 않습니다."}
            }
            smsState?.let{state->Hint("문자 결과: "+BizSmsJournal.state(state)+" · 발송 콜백 성공 "+state.sent.count{it=="accepted"}+"/"+state.sent.size+" · 전달 보고 "+state.reports.count{it}+"건")}
        }
        if(confirm=="message")Confirm("작성 앱 열기","현재 입력한 수신 주소와 확정 문구를 작성 앱에 전달합니다. 실제 발송은 해당 앱에서 직접 확인하십시오.",{confirm=""}){
            runCatching{
                BizActionPreparation.message(task,p);require(addressValid())
                val intent=if(p.channel=="sms")BizHiringHandoff.sms(number,p.content) else
                    Intent(Intent.ACTION_SENDTO,Uri.fromParts("mailto",number,null)).putExtra(Intent.EXTRA_SUBJECT,p.purpose).putExtra(Intent.EXTRA_TEXT,p.content)
                app.startActivity(intent)
            }.onSuccess{number="";notice="작성 앱 열기를 요청했습니다. 발송 성공은 확인되지 않았습니다."}.onFailure{notice="작성 앱을 열지 못했습니다."}
        }
    }
    if(BizActionPreparation.supports(task,"appointment_prepare")){
        val p=data.appointment
        Label("방문·면접·업무 일정 준비",16f,700)
        Input("일정 제목",p.title,{if(!busy)update(data.copy(appointment=p.copy(title=it.take(120),confirmed=false)))})
        Input("날짜",p.date,{if(!busy)update(data.copy(appointment=p.copy(date=it.take(10),confirmed=false)))},placeholder="YYYY-MM-DD")
        Input("시작",p.start,{if(!busy)update(data.copy(appointment=p.copy(start=it.take(5),confirmed=false)))},placeholder="HH:mm")
        Input("종료",p.end,{if(!busy)update(data.copy(appointment=p.copy(end=it.take(5),confirmed=false)))},placeholder="HH:mm")
        Input("장소",p.location,{if(!busy)update(data.copy(appointment=p.copy(location=it.take(200),confirmed=false)))})
        Input("참가 인원",p.participants.toString(),{if(!busy)update(data.copy(appointment=p.copy(participants=it.toIntOrNull()?.coerceIn(0,100)?:0,confirmed=false)))})
        Secondary("일정안 확인",!busy){runCatching{val next=p.copy(confirmed=true);BizActionPreparation.appointment(task,next);next}
            .onSuccess{update(data.copy(appointment=it));save();notice="일정안을 확인했습니다. 기관 예약은 하지 않았습니다."}.onFailure{notice=it.message?:"날짜·시간·인원 확인 필요"}}
        Primary("캘린더 등록 화면 열기",!busy&&p.confirmed){confirm="appointment"}
        if("appointment_commit" in task.allowed_tools)BizCalendarCommitPanel(task,record,p,busy)
        if(confirm=="appointment")Confirm("일정 앱 열기","확정한 일정안을 기기의 캘린더로 전달합니다. 일정 저장 및 실제 기관·면접 예약 여부는 별도로 확인하십시오.",{confirm=""}){
            runCatching{BizActionPreparation.appointment(task,p);app.startActivity(BizHiringHandoff.calendar(p.title,p.date,p.start,p.end,p.location))}
                .onSuccess{notice="일정 등록 화면 열기를 요청했습니다."}.onFailure{notice="일정 앱을 열지 못했습니다."}
        }
    }
    if(BizActionPreparation.supports(task,"portal_prepare")){
        val info=BizActionPreparation.portal(task,record,ctx)
        Label("공식 제출 준비상태",16f,700)
        Hint("준비 자료 후보 누락 "+(info["missing_candidate_fields"] as List<*>).size+"건 · 첨부 "+info["attachment_count"]+"건")
        Hint(if(info["manual_preparation_ready"]==true)"내부 검토 완료; 공식 사이트에서 제출 여부를 확인하십시오." else "내부 자료·사업장·초안 검토를 완료해야 합니다.")
    }
    if(notice.isNotBlank())Hint(notice)
}
