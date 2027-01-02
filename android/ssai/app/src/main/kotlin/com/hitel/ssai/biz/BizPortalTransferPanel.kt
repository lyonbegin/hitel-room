package com.hitel.ssai.biz

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.hitel.ssai.*

@Composable internal fun BizPortalTransferPanel(t:BizTask,r:BizRecord,c:BizContext,prepared:String,route:BizPortalRoute,enabled:Boolean,save:(BizRecord)->Boolean){
    val context=LocalContext.current
    val uri=LocalUriHandler.current
    if(route !in BizPortalVariants.choices(t.id).values)return
    val publicLookup=BizPortals.provider(route)?.publicLookup==true
    val refs=remember{runCatching{BizReferences.read(context)}.getOrNull()}
    val forms=remember{runCatching{BizFormDraft.read(context)}.getOrDefault(emptyMap())}
    val eligible=refs?.let{BizFormDraft.eligible(t.id,it,forms)}.orEmpty()
    val legal=BizPortalTransfer.legal(t,r,c)
    val groups=linkedMapOf("general" to BizPortalTransfer.general(t,r))
    val identity=BizPortalTransfer.business(r,c.profile)
    if(identity.isNotEmpty())groups["business"]=identity
    if(legal.isNotEmpty())groups["legal"]=legal
    eligible.forEach{id->groups[id]=BizPortalTransfer.form(forms.getValue(id),r)}
    groups[BizPortalTransfer.submissionGroup]=BizPortalTransfer.submission(route.mode,t.id)
    val attachments=BizPortalTransfer.attachments(r,c)
    if(attachments.isNotEmpty())groups[BizPortalTransfer.attachmentGroup]=attachments
    val available=groups.filterValues{it.isNotEmpty()}
    val mandatory=BizPortalTransfer.requiredGroups(available)
    if(available.isEmpty())return
    var group by remember(r.id){mutableStateOf(BizPortalTransfer.groups(r).keys.firstOrNull{it in available}?:available.keys.first())}
    if(group !in available)group=available.keys.first()
    val fields=available.getValue(group)
    var page by remember(r.id,group){mutableIntStateOf(0)}
    var start by remember(r.id,group){mutableStateOf(false)}
    var finish by remember(r.id,group){mutableStateOf(false)}
    var copy by remember(r.id,group){mutableStateOf<BizTransferField?>(null)}
    var notice by remember(r.id){mutableStateOf("")}
    var selectedGroups by remember(r.id){mutableStateOf(r.portalReviewPlan?.groups.orEmpty().toSet()+mandatory)}
    var planConfirm by remember(r.id){mutableStateOf(false)}
    val current=BizPortalTransfer.groups(r)[group]?.takeIf{BizPortalTransfer.current(r,it,group,prepared,fields)}
    Section(route.name+" · 공식 화면 입력 대조")
    Hint("공식 사이트에서 직접 인증하고 실제 화면과 준비 항목을 비교하십시오. 화면을 자동 제어하거나 접수하지 않습니다. 비밀번호·인증번호는 입력 대상에서 제외합니다. 서식별 기록을 개별 보관합니다. 사업자 기본정보는 공식 화면 대조용이며 AI 입력에 자동 전송되지 않습니다.")
    available.keys.forEach{id->
        val verified=BizPortalTransfer.groups(r)[id]?.let{it.preSubmitReviewed&&BizPortalTransfer.current(r,it,id,prepared,available.getValue(id))}==true
        val label=when(id){"general"->"업무 입력 후보";"legal"->"확인된 내부 서류";"business"->"사업자 기본정보 (기기 확인)";BizPortalTransfer.submissionGroup->"필수 "+route.reviewLabel;BizPortalTransfer.attachmentGroup->"현재 업무 첨부 확인";else->refs?.sources?.get(id)?.title?:id}
        Pill(label+(if(verified)" · 대조 완료" else ""),group==id){if(enabled){group=id;page=0}}
    }
    Secondary("공식 처리 사이트 다시 열기",enabled){runCatching{uri.openUri(route.url)}.onFailure{notice="공식 사이트 열기 실패"}}
    if(current==null){
        if(group in BizPortalTransfer.groups(r))Hint("자료 변경: 해당 서식의 기존 대조 기록을 다시 확인해야 합니다.")
        Primary(if(publicLookup)"공개 조회 화면 직접 확인 후 시작" else "공식 로그인·입력 화면 직접 확인 후 시작",enabled){start=true}
        if(start)Confirm("공식 화면 확인",if(publicLookup)"공식 공개 조회 화면에서 실제 조회 대상과 기관 정보를 직접 확인하셨습니까? 사업자 인증을 확인한 것이 아닙니다." else "해당 기관에서 본인 또는 정당한 권한으로 로그인하고, 실제 작성 화면 및 대상 서식을 직접 확인하셨습니까? 인증정보를 수집하거나 성공 여부를 자동 확인하지 않습니다.",{start=false}){
            runCatching{check(save(BizPortalTransfer.remember(r,BizPortalTransfer.start(r,group,prepared,fields,true))))}
                .onFailure{notice=it.message?:"대조 기록 저장 실패"}
        }
    }else{
        val pages=(fields.size+7)/8
        val n=page.coerceIn(0,pages-1)
        Hint("확인 "+current.checks.size+"/"+fields.size+"개 · "+(n+1)+"/"+pages+"화면")
        fields.drop(n*8).take(8).forEach{f->
            CardBlock{
                Label(f.label,14f,700);Hint(f.detail)
                if(f.copyable)SelectionContainer{Hint(f.value.ifBlank{"준비값 없음 — 공식 화면에서 직접 확인"})}
                val status=current.checks[f.id]
                Hint(status?:"미대조")
                if(f.copyable&&f.value.isNotBlank())Secondary("이 값만 복사",enabled){copy=f}
                BizPortalTransfer.allowed(f).forEach{s->Pill(s,status==s){
                    if(enabled&&(s!="대조 확인"||f.value.isNotBlank()))runCatching{
                        check(save(BizPortalTransfer.remember(r,BizPortalTransfer.mark(r,current,group,prepared,fields,f.id,s))))
                    }.onFailure{notice=it.message?:"대조 기록 저장 실패"}
                }}
            }
        }
        Secondary("이전 항목",enabled&&n>0){page=n-1};Secondary("다음 항목",enabled&&n+1<pages){page=n+1}
        if(current.preSubmitReviewed)Hint("선택 항목의 "+route.reviewLabel+" 기록 완료 — 공식 처리 여부 미확인")
        else Primary("선택 항목 "+route.reviewLabel+" 기록",enabled&&current.checks.size==fields.size){finish=true}
        if(finish)Confirm(route.reviewLabel,"실제 공식 화면의 입력·조회 조건, 사업장, 기간과 해당 권한 및 자료를 직접 확인하셨습니까? 이 확인은 공식 처리를 실행하지 않으며 기관의 완료 기록도 아닙니다.",{finish=false}){
            runCatching{check(save(BizPortalTransfer.remember(r,BizPortalTransfer.finish(r,current,group,prepared,fields,true))))}
                .onFailure{notice=it.message?:"최종 확인 기록 저장 실패"}
        }
    }
    Section("전체 "+route.reviewLabel)
    Hint("사업장 기본정보, 필수 제출 직전 점검, 현재 업무 첨부는 필수 대조합니다. 대안 서식은 실제 적용되는 것만 선택하십시오. 첨부 확인은 사용자 기록이며 실제 전송 여부를 검증하지 않습니다.")
    available.keys.forEach{id->
        val label=when(id){"general"->"업무 입력 후보";"legal"->"내부 준비서류";"business"->"사업자 기본정보";BizPortalTransfer.submissionGroup->"필수 "+route.reviewLabel;BizPortalTransfer.attachmentGroup->"현재 업무 첨부 확인";else->refs?.sources?.get(id)?.title?:id}
        Pill(label+if(id in mandatory)" (필수)" else "",id in selectedGroups||id in mandatory){if(enabled&&id !in mandatory)selectedGroups=if(id in selectedGroups)selectedGroups-id else selectedGroups+id}
    }
    val validSelection=(selectedGroups+mandatory).intersect(available.keys)
    val ready=BizPortalTransfer.allReviewed(r,prepared,available,validSelection)
    Hint("선택 "+validSelection.size+"개 그룹 / "+if(ready)"모두 현재 대조 완료" else "미대조 그룹 있음")
    if(BizPortalTransfer.planCurrent(r,prepared,available)&&validSelection==r.portalReviewPlan?.groups.orEmpty().toSet())Hint("현재 선택 서식 전체의 사용자 최종 대조 기록 완료. 제출·접수·납부는 수행하지 않았습니다.")
    else Primary("선택 서식 전체 최종 대조 기록",enabled&&ready){planConfirm=true}
    if(planConfirm)Confirm("전체 "+route.reviewLabel,"실제 필요한 입력·조회 조건, 사용자 권한, 사업장·기간·관련 자료를 확인하셨습니까? 공식 처리는 해당 사이트에서만 직접 하십시오.",{planConfirm=false}){
        planConfirm=false
        runCatching{check(save(r.copy(portalReviewPlan=BizPortalTransfer.finishPlan(r,prepared,available,validSelection,true))))}
            .onSuccess{notice="선택 서식 전체의 대조 기록을 저장했습니다."}.onFailure{notice=it.message?:"최종 대조 기록 실패"}
    }
    copy?.let{f->Confirm("클립보드 복사","이 값 하나를 기기 클립보드에 복사합니다. 다른 앱에 노출될 수 있으므로 공식 사이트에서만 사용하고 필요 후 지우십시오.",{copy=null}){
        runCatching{
            val clip=ClipData.newPlainText("업무 입력값",f.value)
            clip.description.extras=PersistableBundle().apply{putBoolean("android.content.extra.IS_SENSITIVE",true)}
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        }.onSuccess{notice="선택값을 클립보드에 복사했습니다."}.onFailure{notice="복사 실패"}
    }}
    if(notice.isNotBlank())Hint(notice)
}
