package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.google.gson.Gson
import com.hitel.ssai.*

internal data class BizPrepSource(val taskId:String,val inputId:String,val name:String,val mode:String,
    val provider:String,val menu:String,val url:String,val note:String,val relatedTaskIds:List<String>?=null)
internal object BizPrepSources {
    fun read(context:android.content.Context):List<BizPrepSource> =
        context.assets.open("biz/preparation_sources.json").bufferedReader().use{
            Gson().fromJson(it,Array<BizPrepSource>::class.java).toList()
        }
}
@Composable internal fun BizPreparationSourcePanel(task:BizTask){
    val context=LocalContext.current;val uri=LocalUriHandler.current
    var expanded by remember(task.id){mutableStateOf(false)}
    var message by remember(task.id){mutableStateOf("")}
    val all=remember{runCatching{BizPrepSources.read(context)}.getOrDefault(emptyList())}
    val items=all.filter{it.taskId==task.id}
    Section("준비자료 수집처")
    if(items.isEmpty()){Hint("준비자료 수집처 목록을 확인할 수 없습니다.");return}
    Secondary(if(expanded)"수집처 닫기" else "자료별 수집 방법 ("+items.size+"건)"){expanded=!expanded}
    if(expanded){
        Hint("기존 조사자료 538건의 수집 경로 분류입니다. 공식 조회 후보와 직접 입력을 구분합니다. 로그인 이후 실제 화면·권한·파일 규격 검증은 별도 필요합니다.")
        items.forEach{r->CardBlock{
            Label(r.name,15f,700);Hint(r.mode+" · "+r.provider);Hint(r.menu);Hint(r.note)
            r.relatedTaskIds.orEmpty().forEach{ref->
                Hint(ref+" 준비자료")
                all.filter{it.taskId==ref}.forEach{child->
                    Hint("• "+child.name+" / "+child.provider+" / "+child.menu)
                    if(child.url.isNotBlank()&&BizReferences.safeUrl(child.url))Secondary(child.provider+" 열기"){runCatching{uri.openUri(child.url)}.onFailure{message="공식 사이트를 열지 못했습니다."}}
                }
            }
            if(r.url.isNotBlank()&&BizReferences.safeUrl(r.url))Secondary("공식 사이트 열기"){runCatching{uri.openUri(r.url)}.onFailure{message="공식 사이트를 열지 못했습니다."}}
        }}
        if(message.isNotBlank())Hint(message)
    }
}
