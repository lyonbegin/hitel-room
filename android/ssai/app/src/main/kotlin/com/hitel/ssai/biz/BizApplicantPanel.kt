package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.foundation.text.selection.SelectionContainer
import com.hitel.ssai.*

@Composable internal fun BizApplicantPanel(data:BizApplicantData,enabled:Boolean,update:(BizApplicantData)->Unit,save:()->Unit,useDraft:(String)->Unit){
    var confirm by remember{mutableStateOf(false)}
    var replace by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    Section("구직자 본인 지원서 준비")
    Hint("본인의 실제 경험만 입력하십시오. 이름·주소·전화·주민번호·계좌 등은 여기서 입력하지 마십시오. 사업주의 지원자 평가와 별도이며 자동 지원·선발은 하지 않습니다.")
    fun edit(d:BizApplicantData){if(enabled)update(d.copy(confirmed=false))}
    Input("지원 직무",data.role,{edit(data.copy(role=it.take(120)))})
    Input("실제 경력",data.experience,{edit(data.copy(experience=it.take(4000)))},multi=true,placeholder="업무·기간·수행 내용 / 신입")
    Input("교육·자격",data.education,{edit(data.copy(education=it.take(4000)))},multi=true,placeholder="교육·자격 / 없음")
    Input("직무 기술",data.skills,{edit(data.copy(skills=it.take(4000)))},multi=true)
    Input("프로젝트·실제 수행 결과",data.projects,{edit(data.copy(projects=it.take(4000)))},multi=true)
    Input("지원 동기",data.motivation,{edit(data.copy(motivation=it.take(4000)))},multi=true)
    val missing=BizApplicant.missing(data)
    if(missing.isNotEmpty())Hint("미작성: "+missing.joinToString())
    Primary("본인 사실 확인·저장",enabled&&missing.isEmpty()){confirm=true}
    if(confirm)Confirm("사실 자료 확인","직접 확인한 실제 본인 기록만 포함되어 있습니까?",{confirm=false}){
        runCatching{val d=data.copy(confirmed=true);BizApplicant.validate(d);update(d);save()}.onSuccess{notice="본인 확인 기록을 저장했습니다."}.onFailure{notice=it.message?:"입력 확인 필요"}
    }
    if(data.confirmed){
        val draft=runCatching{BizApplicant.draft(data)}.getOrNull()
        if(draft!=null){
            SelectionContainer{Hint(draft)}
            Secondary("지원서 검토용 초안에 반영",enabled){replace=true}
            if(replace)Confirm("지원서 초안 반영","현재 업무의 검토용 문서를 본인 확인 자료로 바꿉니다. 외부 사이트에 전송하지 않습니다.",{replace=false}){useDraft(draft)}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
