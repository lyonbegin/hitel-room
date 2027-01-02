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

@Composable internal fun BizPortalTransferPanel(t:BizTask,r:BizRecord,c:BizContext,prepared:String,enabled:Boolean,save:(BizRecord)->Boolean){
    val context=LocalContext.current
    val uri=LocalUriHandler.current
    val route=BizPortals.route(t.id)?:return
    val refs=remember{runCatching{BizReferences.read(context)}.getOrNull()}
    val forms=remember{runCatching{BizFormDraft.read(context)}.getOrDefault(emptyMap())}
    val eligible=refs?.let{BizFormDraft.eligible(t.id,it,forms)}.orEmpty()
    val legal=BizPortalTransfer.legal(t,r,c)
    val groups=linkedMapOf("general" to BizPortalTransfer.general(t,r))
    if(legal.isNotEmpty())groups["legal"]=legal
    eligible.forEach{id->groups[id]=BizPortalTransfer.form(forms.getValue(id),r)}
    val available=groups.filterValues{it.isNotEmpty()}
    if(available.isEmpty())return
    var group by remember(r.id){mutableStateOf(r.portalTransfer?.groupId?.takeIf{it in available}?:available.keys.first())}
    if(group !in available)group=available.keys.first()
    val fields=available.getValue(group)
    var page by remember(r.id,group){mutableIntStateOf(0)}
    var start by remember(r.id,group){mutableStateOf(false)}
    var finish by remember(r.id,group){mutableStateOf(false)}
    var copy by remember(r.id,group){mutableStateOf<BizTransferField?>(null)}
    var notice by remember(r.id){mutableStateOf("")}
    val current=r.portalTransfer?.takeIf{BizPortalTransfer.current(r,it,group,prepared,fields)}
    Section("공식 화면 입력 대조")
    Hint("공식 사이트에서 직접 인증하고 실제 화면과 준비 항목을 비교하십시오. 화면을 자동 제어하거나 접수하지 않습니다. 비밀번호·인증번호는 입력 대상에서 제외합니다. 한 번에 선택한 서식의 대조 기록을 유지합니다.")
    available.keys.forEach{id->Pill(when(id){"general"->"업무 입력 후보";"legal"->"확인된 내부 서류";else->refs?.sources?.get(id)?.title?:id},group==id){if(enabled){group=id;page=0}}}
    Secondary("공식 처리 사이트 다시 열기",enabled){runCatching{uri.openUri(route.url)}.onFailure{notice="공식 사이트 열기 실패"}}
    if(current==null){
        if(r.portalTransfer!=null)Hint("자료 또는 선택 서식 변경: 기존 대조 기록은 현재 자료에 적용되지 않습니다.")
        Primary("공식 로그인·입력 화면 직접 확인 후 시작",enabled){start=true}
        if(start)Confirm("공식 화면 확인","해당 기관에서 본인 또는 정당한 권한으로 로그인하고, 실제 작성 화면 및 대상 서식을 직접 확인하셨습니까? 인증정보를 수집하거나 성공 여부를 자동 확인하지 않습니다.",{start=false}){
            runCatching{check(save(r.copy(portalTransfer=BizPortalTransfer.start(r,group,prepared,fields,true))))}
                .onFailure{notice=it.message?:"대조 기록 저장 실패"}
        }
    }else{
        val pages=(fields.size+7)/8
        val n=page.coerceIn(0,pages-1)
        Hint("확인 "+current.checks.size+"/"+fields.size+"개 · "+(n+1)+"/"+pages+"화면")
        fields.drop(n*8).take(8).forEach{f->
            CardBlock{
                Label(f.label,14f,700);Hint(f.detail)
                SelectionContainer{Hint(f.value.ifBlank{"준비값 없음 — 공식 화면에서 직접 확인"})}
                val status=current.checks[f.id]
                Hint(status?:"미대조")
                if(f.value.isNotBlank())Secondary("이 값만 복사",enabled){copy=f}
                BizPortalTransfer.checks.forEach{s->Pill(s,status==s){
                    if(enabled&&(s!="대조 확인"||f.value.isNotBlank()))runCatching{
                        check(save(r.copy(portalTransfer=BizPortalTransfer.mark(r,current,group,prepared,fields,f.id,s))))
                    }.onFailure{notice=it.message?:"대조 기록 저장 실패"}
                }}
            }
        }
        Secondary("이전 항목",enabled&&n>0){page=n-1};Secondary("다음 항목",enabled&&n+1<pages){page=n+1}
        if(current.preSubmitReviewed)Hint("사용자 제출 직전 대조 기록 완료 — 실제 접수·전자서명·제출 여부 미확인")
        else Primary("사용자 제출 직전 최종 대조 기록",enabled&&current.checks.size==fields.size){finish=true}
        if(finish)Confirm("최종 제출 직전 대조","실제 공식 화면에 입력한 값, 사업장, 대상 기간, 필수 첨부와 신청 권한을 직접 확인하셨습니까? 이 확인은 제출 버튼을 누르지 않으며 접수 기록도 아닙니다.",{finish=false}){
            runCatching{check(save(r.copy(portalTransfer=BizPortalTransfer.finish(r,current,group,prepared,fields,true))))}
                .onFailure{notice=it.message?:"최종 확인 기록 저장 실패"}
        }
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
