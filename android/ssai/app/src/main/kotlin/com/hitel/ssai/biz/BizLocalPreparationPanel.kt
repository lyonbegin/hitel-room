package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*

@Composable internal fun BizLocalPreparationPanel(t:BizTask,r:BizRecord,c:BizContext,enabled:Boolean,save:(BizRecord)->Boolean){
    val context=LocalContext.current
    val forms=remember(t.id){runCatching{BizLocalPreparation.readForms(context,t)}.getOrNull()}
    Section("내부 업무 준비 마침")
    Hint("공식 접수·현장 실행·납부 완료가 아닌, 사용자가 확인한 현재 자료 준비를 기록합니다.")
    if(forms==null){Hint("서식 목록을 확인할 수 없습니다.");return}
    val choices=remember(t.id){BizPortalVariants.choices(t.id)}
    val current=BizLocalPreparation.current(t,r,c,forms)
    r.localPreparation?.let{m->
        Hint(if(current)"현재 자료 기준 내부 준비 마침 기록 유효" else "자료 또는 대조 기록 변경: 이전 준비 마침 기록 재확인 필요")
        Hint(if(m.routeKey==BizLocalPreparation.internalOnly)"내부 준비만 기록 · 공식 화면 대조 포함하지 않음" else "기록된 공식 경로: "+(choices[m.routeKey]?.name?:"이전 경로 / 재확인 필요"))
        if(m.note.isNotBlank())Hint(m.note)
        Secondary("준비 마침 기록 취소",enabled){save(r.copy(localPreparation=null))}
    }
    var selected by remember(r.id){mutableStateOf(r.localPreparation?.routeKey?.takeIf{it in choices}?:BizLocalPreparation.internalOnly)}
    var note by remember(r.id){mutableStateOf(r.localPreparation?.note.orEmpty())}
    var confirm by remember(r.id){mutableStateOf(false)}
    var notice by remember(r.id){mutableStateOf("")}
    val missing=BizLocalPreparation.baseMissing(t,r,c)
    var now by remember(r.id){mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(r.draftReview){while(true){now=System.currentTimeMillis();kotlinx.coroutines.delay(1000)}}
    val review=BizReview.status(r,c,now)
    missing.forEach{Hint("미확인: "+it)}
    if(review!="local_reviewed")Hint("현재 초안의 내부 검토를 다시 확인하십시오.")
    val routeReady=selected!=BizLocalPreparation.internalOnly&&BizLocalPreparation.routeDigest(t,r,c,selected,forms)!=null
    if(choices.isNotEmpty()){
        Pill("내부 준비만 기록",selected==BizLocalPreparation.internalOnly){if(enabled)selected=BizLocalPreparation.internalOnly}
        choices.forEach{(key,route)->Pill(route.name+" 화면 대조 포함",selected==key){if(enabled)selected=key}}
        if(selected==BizLocalPreparation.internalOnly)Input("공식 화면 대조 미포함 사유",note,{note=it.take(500)},multi=true)
        else if(!routeReady)Hint("위 선택 경로의 전체 화면 대조 기록이 필요합니다.")
    }
    val ready=missing.isEmpty()&&review=="local_reviewed"&&
        (if(selected==BizLocalPreparation.internalOnly)choices.isEmpty()||note.isNotBlank() else routeReady)
    Primary("현재 내부 준비 마침 확인",enabled&&ready){confirm=true}
    if(confirm)Confirm("내부 준비 마침","현재 자료 준비와 선택 범위를 사용자 확인 기록으로 보관합니다. 공식 처리를 실행하거나 완료로 판정하지 않습니다.",{confirm=false}){
        runCatching{val mark=BizLocalPreparation.mark(t,r,c,selected,if(selected==BizLocalPreparation.internalOnly)note else "",forms,true)
            check(save(r.copy(localPreparation=mark)))}
            .onSuccess{notice="내부 준비 마침 기록을 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}
    }
    if(notice.isNotBlank())Hint(notice)
}
