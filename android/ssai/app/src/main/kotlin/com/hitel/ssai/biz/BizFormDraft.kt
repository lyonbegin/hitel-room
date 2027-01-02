package com.hitel.ssai.biz

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalContext
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.hitel.ssai.*

internal data class BizFormField(val id:String,val page:String,val group:String,val label:String,val kind:String,
    val condition:String,val basis:String)
internal object BizFormDraft {
    // Generic permit and petition cases have research examples, not an automatically applicable form.
    val exampleOnlyTasks=setOf("B077","B078","B079","B080","B081","B085")
    fun exampleOnly(taskId:String)=taskId in exampleOnlyTasks
    fun read(context:Context):Map<String,List<BizFormField>> =
        context.assets.open("biz/form_fields.json").bufferedReader().use{
            Gson().fromJson(it,object:TypeToken<Map<String,List<BizFormField>>>(){}.type)
        }
    fun eligible(taskId:String,refs:BizReferences,fields:Map<String,List<BizFormField>>):List<String> =
        refs.tasks[taskId]?.ids.orEmpty().filter{!fields[it].isNullOrEmpty()}
    fun render(task:BizTask,source:BizResearchSource,fields:List<BizFormField>,values:Map<String,String>):String{
        require(fields.isNotEmpty())
        return buildString{
            appendLine("[조사 원문 기반 내부 입력 준비표 — 공식 서식·접수증 아님]")
            appendLine(task.name+" / "+source.id+" "+source.title)
            if(exampleOnly(task.id))appendLine("선택한 조사 예시 서식입니다. 해당 실제 민원 적용 여부를 직접 확인하십시오.")
            appendLine("대조 자료: 2026-12-31 조사. 적용 판본·법정 필수 여부·전자 필드 확인 필요.")
            appendLine("입력 기록 건수: "+fields.count{!values[it.id].isNullOrBlank()}+" / "+fields.size+" (항목·선택그룹 수)")
            if(!source.correction.isNullOrBlank())appendLine("판본 주의: "+source.correction)
            fields.forEach{f->
                appendLine("["+f.id+" / PDF "+f.page+"쪽] "+f.label)
                appendLine("  "+values[f.id].orEmpty().ifBlank{"미기재"})
            }
        }
    }
}
@Composable internal fun BizFormPanel(task:BizTask,values:Map<String,String>,enabled:Boolean,update:(Map<String,String>)->Unit,save:()->Unit,useDraft:(String)->Unit){
    val context=LocalContext.current
    val refs=remember{runCatching{BizReferences.read(context)}.getOrNull()}
    val fields=remember{runCatching{BizFormDraft.read(context)}.getOrNull()}
    if(refs==null||fields==null){Hint("조사 서식 항목을 불러오지 못했습니다.");return}
    val forms=BizFormDraft.eligible(task.id,refs,fields)
    if(forms.isEmpty())return
    var selected by remember(task.id){mutableStateOf(if(BizFormDraft.exampleOnly(task.id))"" else forms.first())}
    var page by remember(selected){mutableIntStateOf(0)}
    var expanded by remember(task.id){mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var exportJson by remember{mutableStateOf("")}
    var exportNotice by remember{mutableStateOf("")}
    val output=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null&&exportJson.isNotBlank())runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(exportJson.toByteArray(Charsets.UTF_8))}?:error("출력 실패")}.onSuccess{exportNotice="구조화된 입력 준비표를 저장했습니다."}.onFailure{exportNotice="파일 저장 실패"}
        exportJson=""
    }
    Section("조사 서식 기재항목")
    Hint("실제 입력 준비표입니다. 선택그룹과 중복 항목이 포함될 수 있으며 현행 공식 전자 양식이 아닙니다. 민감정보·개인 식별정보·계좌 및 인증정보는 입력하지 마세요. 이 입력은 비즈 AI에 자동 전송되지 않습니다.")
    Secondary(if(expanded)"기재항목 닫기" else "관련 서식 기재항목 보기 ("+forms.size+"종)",enabled){expanded=!expanded}
    if(!expanded)return
    if(BizFormDraft.exampleOnly(task.id))Hint("아래는 일부 민원 조사 예시입니다. 선택 업종·실제 민원에 모두 적용되지 않습니다. 원문이 해당 민원에 맞는 경우에만 직접 선택하십시오.")
    forms.forEach{id->Pill(refs.sources.getValue(id).title,selected==id){if(enabled){selected=id;page=0}}}
    if(selected !in forms){Hint("실제 민원에 맞는 조사 예시를 선택하거나 공식 민원에서 실제 서식을 확인하십시오.");return}
    val list=fields.getValue(selected)
    val chunks=list.chunked(12)
    val current=page.coerceIn(0,chunks.lastIndex)
    Label("기록 "+list.count{!values[it.id].isNullOrBlank()}+"/"+list.size+" · "+(current+1)+"/"+chunks.size+" 화면",13f,650)
    chunks[current].forEach{f->
        CardBlock{
            Label(f.label,15f,700)
            Hint("PDF "+f.page+"쪽 · "+f.group+" · "+f.kind)
            if(f.condition.isNotBlank())Hint("조사 조건: "+f.condition)
            if(f.basis.isNotBlank())Hint("조사 자료: "+f.basis)
            Input("입력 준비값 "+f.id,values[f.id].orEmpty(),{v->if(enabled)update(if(v.isBlank())values-f.id else values+(f.id to v.take(1000)))},multi=true,placeholder="비식별 확인 값 또는 미확인 사유")
        }
    }
    Row{
        Secondary("이전",enabled&&current>0){page=current-1}
        Secondary("다음",enabled&&current<chunks.lastIndex){page=current+1}
    }
    Primary("기재항목 기록 저장",enabled){save()}
    val written=list.any{!values[it.id].isNullOrBlank()}
    Secondary("구조화 서식 자료 JSON 저장",enabled&&written){
        runCatching{BizFormOperations.exportJson(task,BizFormSpec(refs.sources.getValue(selected),list),values)}.onSuccess{exportJson=it;output.launch(task.id+"_"+selected+"_입력검토.json")}.onFailure{exportNotice="서식 데이터 확인 필요"}
    }
    if(exportNotice.isNotBlank())Hint(exportNotice)
    Secondary("입력 준비표를 검토용 문서로 사용",enabled&&written){confirm=true}
    if(confirm)Confirm("검토용 문서 바꾸기","현재 검토용 문서를 선택한 서식의 입력 준비표로 바꿉니다. 입력 기록 자체는 유지되고 실제 접수는 수행하지 않습니다.",{confirm=false}){
        useDraft(BizFormDraft.render(task,refs.sources.getValue(selected),list,values))
    }
}
