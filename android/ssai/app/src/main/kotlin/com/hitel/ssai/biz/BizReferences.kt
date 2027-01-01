package com.hitel.ssai.biz

import android.content.Context
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.google.gson.Gson
import com.hitel.ssai.*

internal data class BizResearchSource(
    val id:String,val title:String,val url:String,val status:String,val pages:String,val sha256:String,
    val note:String,val comparedPages:String?=null,val correction:String?=null
)
internal data class BizTaskReferences(val ids:List<String>,val unresolved:List<String>,val urls:List<String>,
    val level:String,val remaining:String)
internal data class BizReferences(val version:String,val tasks:Map<String,BizTaskReferences>,
    val sources:Map<String,BizResearchSource>){
    fun related(taskId:String):List<BizResearchSource> = tasks[taskId]?.ids.orEmpty().mapNotNull{sources[it]}
    companion object{
        fun read(context:Context):BizReferences=context.assets.open("biz/references.json").bufferedReader().use{
            Gson().fromJson(it,BizReferences::class.java)
        }
        fun safeUrl(url:String):Boolean=runCatching{
            val u=java.net.URI(url)
            u.scheme=="https"&&!u.host.isNullOrBlank()&&u.userInfo==null&&u.port in listOf(-1,443)&&url.length<=2048
        }.getOrDefault(false)
    }
}
@Composable internal fun BizReferencePanel(taskId:String){
    val context=LocalContext.current
    val uriHandler=LocalUriHandler.current
    val data=remember{runCatching{BizReferences.read(context)}.getOrNull()}
    var expanded by remember(taskId){mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    val entry=data?.tasks?.get(taskId)
    if(data==null||entry==null){Hint("조사 근거 목록을 열 수 없습니다.");return}
    Section("공식 원문 조사 자료")
    Hint("2026-12-31 조사 당시의 관련 자료입니다. 실제 적용 판본, 필수서류 및 제출 권한은 별도 확인해야 합니다.")
    Secondary(if(expanded)"조사 자료 닫기" else "조사 원문 보기 ("+entry.ids.size+"건)"){expanded=!expanded}
    if(expanded){
        Hint(entry.level)
        data.related(taskId).forEach{source->
            CardBlock{
                Label(source.id+" · "+source.title,15f,700)
                Hint(source.status)
                if(source.pages.isNotBlank())Hint("원본 전체 "+source.pages+"쪽")
                if(!source.comparedPages.isNullOrBlank())Hint("조사 당시 대조 쪽: "+source.comparedPages)
                if(source.note.isNotBlank())Hint(source.note)
                if(!source.correction.isNullOrBlank())Hint("판본 주의: "+source.correction)
                if(source.sha256.isNotBlank())SelectionContainer{Text("조사 원본 SHA-256: "+source.sha256)}
                if(BizReferences.safeUrl(source.url)){
                    SelectionContainer{Text(source.url)}
                    Secondary("원문 링크 열기"){
                        runCatching{uriHandler.openUri(source.url)}.onFailure{notice="원문 주소를 열지 못했습니다."}
                    }
                }
            }
        }
        val used=data.related(taskId).map{it.url}.toSet()
        entry.urls.filter{it !in used&&BizReferences.safeUrl(it)}.forEach{url->
            CardBlock{SelectionContainer{Text(url)};Secondary("관련 공개 안내 열기"){runCatching{uriHandler.openUri(url)}.onFailure{notice="안내 주소를 열지 못했습니다."}}}
        }
        if(entry.unresolved.isNotEmpty())Hint("찾지 못한 조사 ID: "+entry.unresolved.joinToString())
        Hint("남은 확인 사항: "+entry.remaining)
        if(notice.isNotBlank())Hint(notice)
    }
}
