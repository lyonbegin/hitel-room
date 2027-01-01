package com.hitel.ssai.biz

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable internal fun BizDirectHirePanel(caseRef:String,business:BizBusiness?,hireData:BizHireData,enabled:Boolean,onStatus:(BizHireStatusData?)->Unit = {}){
    val scope=rememberCoroutineScope();val ctx=LocalContext.current;val uri=LocalUriHandler.current
    var endpoint by remember(caseRef){mutableStateOf("")}
    var token by remember(caseRef){mutableStateOf("")}
    var title by remember(caseRef){mutableStateOf(hireData.position)}
    var conditions by remember(caseRef){mutableStateOf(hireData.duties)}
    var email by remember(caseRef){mutableStateOf("")}
    var deadline by remember(caseRef){mutableStateOf("")}
    var job by remember(caseRef,endpoint){mutableStateOf<DirectJob?>(null)}
    var applications by remember(caseRef,endpoint){mutableStateOf<DirectApplications?>(null)}
    var busy by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var checked by remember(caseRef,endpoint){mutableStateOf(false)}
    var confirm by remember{mutableStateOf("")}
    var deleteId by remember{mutableStateOf("")}
    var reviewTarget by remember(caseRef,endpoint){mutableStateOf<DirectApplication?>(null)}
    var noticeTarget by remember(caseRef,endpoint){mutableStateOf<DirectApplication?>(null)}
    var reviewStatus by remember{mutableStateOf("received")}
    var interviewAt by remember{mutableStateOf("")}
    fun emit(job:DirectJob?,count:Int?=null){
        onStatus(business?.let{BizHireStatusData(it.id,if(job==null)"missing" else if(job.open)"open" else "closed",System.currentTimeMillis(),count)})
    }
    val ready=enabled&&!busy&&runCatching{BizDirectHire.origin(endpoint)}.isSuccess&&token.length>=32
    val payload=runCatching{BizDirectHire.publishPayload(caseRef,business?.name.orEmpty(),title,conditions,email,deadline)}.getOrNull()
    Section("SSAI 자체 채용공고·지원서 접수")
    Hint("사업주 전용으로 배포한 SSAI 채용 서버에 연결합니다. 고용24 게시가 아닙니다. 지원서 성명·연락처는 AI 대화나 기기 업무 DB에 보내지 않습니다.")
    Input("채용 서버 HTTPS 주소",endpoint,{if(!busy){endpoint=it.take(500);token="";notice="";onStatus(null)}},placeholder="https://채용서버")
    Input("사업주 API 토큰",token,{if(!busy){token=it.take(512);job=null;applications=null;reviewTarget=null;noticeTarget=null;checked=false;onStatus(null)}},secret=true)
    Primary("이 업무의 게시 상태 조회",ready){
        val base=endpoint;val key=token;busy=true;notice=""
        scope.launch{try{job=BizDirectHire.lookup(base,key,caseRef);applications=null;reviewTarget=null;noticeTarget=null;checked=true;emit(job);notice=if(job==null)"게시 기록 없음" else "공식 서버 조회 완료"}
            catch(e:CancellationException){throw e}catch(e:Exception){checked=false;onStatus(null);notice="조회 실패. 서버 주소와 인증값을 확인하십시오."}finally{busy=false}}
    }
    if(job==null){
        Hint("연결 사업장: "+(business?.name?:"미지정"))
        Input("공고 제목",title,{if(!busy)title=it.take(120)})
        Input("업무·근무 장소·기간·시간·급여 등 공개 조건",conditions,{if(!busy)conditions=it.take(4000)},multi=true)
        Input("지원자 개인정보 문의 이메일 (공개)",email,{if(!busy)email=it.take(200)})
        Input("접수 마감일",deadline,{if(!busy)deadline=it.take(10)},placeholder="YYYY-MM-DD")
        Primary("실제 채용 공고 게시",ready&&checked&&payload!=null){confirm="publish"}
    }
    job?.let{j->
        CardBlock{
            Label(j.title,16f,700);Hint(if(j.open)"공개 접수 중" else "접수 마감")
            Hint(j.url)
            Secondary("공개 채용 페이지 열기",!busy){runCatching{uri.openUri(j.url)}.onFailure{notice="페이지를 열 수 없습니다."}}
            Secondary("공고 링크 복사",!busy){(ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("채용공고",j.url))}
            Primary("지원서 실제 조회",ready){confirm="list"}
            Secondary("공고 마감",ready&&j.open){confirm="close"}
        }
        applications?.let{a->
            Hint("접수 지원서 "+a.total+"건 · "+(a.offset+1)+"번째부터 최대 50건 · 개인정보는 화면 메모리에만 표시")
            a.rows.forEach{x->CardBlock{Label(x.name,15f,650);Hint(x.email);Hint(x.experience);Hint("진행: "+(BizDirectHire.reviewStatuses[x.review.status]?:x.review.status)+(if(x.review.interviewAt.isNotBlank())" · "+x.review.interviewAt.replace("T"," ")+" (한국시간)" else ""));Secondary("진행 상태·면접일 관리",ready){reviewTarget=x;reviewStatus=x.review.status;interviewAt=x.review.interviewAt};if(x.review.status=="interview"){
                Hint("면접 이메일: "+when(x.noticeStatus){"accepted"->"SMTP 접수 확인 (수신 확인 아님)";"pending"->"전송 결과 미확인";"uncertain"->"전송 결과 미확인";else->"미발송"})
                if(a.mailConfigured&&x.noticeStatus=="none")Secondary("면접 안내 이메일 실제 발송",ready){noticeTarget=x;confirm="notify"}
                if(!a.mailConfigured)Hint("채용 서버 SMTP 설정 필요")
            };Secondary("이 지원서 삭제",ready){deleteId=x.id;confirm="delete"}}}
            if(a.offset+50<a.total)Secondary("다음 50건",ready){confirm="next"}
            if(a.offset>0)Secondary("이전 50건",ready){confirm="prev"}
            Secondary("개인정보 화면 지우기",!busy){applications=null;reviewTarget=null}
        }
    }
    reviewTarget?.let{target->
        CardBlock{
            Label(target.name+" · 사업주 직접 결정",16f,650)
            BizDirectHire.reviewStatuses.forEach{(key,label)->Pill(label,reviewStatus==key){if(!busy){reviewStatus=key;if(key!="interview")interviewAt=""}}}
            if(reviewStatus=="interview")Input("면접 예정일시 (한국시간)",interviewAt,{if(!busy)interviewAt=it.take(16)},placeholder="YYYY-MM-DDTHH:MM")
            Hint("사업주가 직접 선택한 상태와 면접 일시만 저장합니다. 이메일 발송은 별도 승인하며 AI 심사·자동 선발은 수행하지 않습니다.")
            Primary("진행 상태 저장",ready&&runCatching{BizDirectHire.reviewPayload(reviewStatus,interviewAt,target.review.version)}.isSuccess){confirm="review"}
            Secondary("편집 닫기",!busy){reviewTarget=null}
        }
    }
    if(confirm.isNotBlank()){
        val action=confirm
        val message=when(action){
            "publish"->"사업장명, 제목, 근무 조건 및 문의 이메일을 연결된 서버의 공개 채용공고로 게시합니다. 내용과 채용 권한을 확인하셨습니까?"
            "close"->"이 공개 공고의 신규 지원서 접수를 마감합니다."
            "delete"->"선택한 지원서의 성명·연락처와 작성 내용을 서버에서 삭제합니다."
            "notify"->"지원자 "+noticeTarget?.name+" ("+noticeTarget?.email+")에게 저장된 면접 일시 "+noticeTarget?.review?.interviewAt+" (한국시간)를 실제 이메일로 발송합니다. 장소와 참석 관련 문의는 공고의 문의 이메일로 안내합니다."
            "review"->"선택한 지원자의 진행 상태를 "+BizDirectHire.reviewStatuses[reviewStatus]+(if(interviewAt.isNotBlank())" ("+interviewAt+" 한국시간)" else "")+"로 변경합니다. 지원자에게 자동 연락하지 않습니다."
            else->"사업주만 열람할 수 있는 지원자 개인정보를 이 화면에 조회합니다."
        }
        Confirm("실제 채용 업무 확인",message,{confirm=""}){
            val base=endpoint;val key=token;val current=job;val offset=applications?.offset?:0;val target=deleteId;val review=reviewTarget;val status=reviewStatus;val date=interviewAt;val mailTarget=noticeTarget
            busy=true;notice=""
            scope.launch{
                try{
                    when(action){
                        "publish"->{job=BizDirectHire.publish(base,key,caseRef,payload?:error("invalid"));emit(job);notice="공개 공고 게시 응답 확인"}
                        "close"->{job=BizDirectHire.close(base,key,caseRef,current?:error("missing"));emit(job);notice="공고 마감 확인"}
                        "delete"->{BizDirectHire.delete(base,key,caseRef,current?:error("missing"),target);applications=null;reviewTarget=null;onStatus(null);notice="삭제 응답 확인. 다시 조회하십시오."}
                         "notify"->{val a=mailTarget?:error("missing");val status=BizDirectHire.notifyInterview(base,key,caseRef,current?:error("missing"),a);applications=applications?.let{page->page.copy(rows=page.rows.map{if(it.id==a.id)it.copy(noticeStatus=status) else it})};noticeTarget=null;notice=if(status=="accepted")"SMTP 접수 확인. 실제 수신 여부는 미확인입니다." else "전송 결과 미확인. 다시 발송하지 마세요."}
                        "review"->{val selected=review?:error("missing");val r=BizDirectHire.review(base,key,caseRef,current?:error("missing"),selected.id,status,date,selected.review.version);applications=applications?.let{page->page.copy(rows=page.rows.map{if(it.id==selected.id)it.copy(review=r,noticeStatus=if(r.version==it.review.version)it.noticeStatus else "none") else it})};reviewTarget=null;notice="사업주 결정 저장 확인"}
                        else->{applications=BizDirectHire.list(base,key,caseRef,current?:error("missing"),when(action){"next"->offset+50;"prev"->(offset-50).coerceAtLeast(0);else->0});emit(job,applications?.total);reviewTarget=null}
                    }
                }catch(e:CancellationException){throw e}catch(e:Exception){notice="처리 결과를 확인하지 못했습니다. 게시 상태를 다시 조회하십시오.";checked=false;applications=null;reviewTarget=null;noticeTarget=null;onStatus(null)}finally{busy=false}
            }
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
