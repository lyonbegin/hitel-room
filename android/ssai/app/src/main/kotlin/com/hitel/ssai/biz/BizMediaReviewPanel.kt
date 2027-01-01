package com.hitel.ssai.biz
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizMediaReviewPanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizMediaReviewData,model:String,database:BizDatabase,busy:Boolean,update:(BizMediaReviewData)->Unit,save:()->Boolean){
    val app=LocalContext.current;val scope=rememberCoroutineScope()
    var working by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var review by remember{mutableStateOf(false)}
    val enabled=!busy&&!working
    fun change(next:BizMediaReviewData){if(enabled)update(next.copy(reviewed=false))}
    Section(if(task.id=="B151")"TBM 녹음 전사·확인" else "현장 사진·영상 표본 분석")
    Hint("촬영·녹음 및 외부 API 전송 권한을 확인하십시오. 불필요한 개인 식별정보가 포함된 원본은 사용하지 마십시오. 영상은 최대 3개의 표본 프레임만 분석하며 전체 현장을 확인하는 것이 아닙니다.")
    val modes=if(task.id=="B151")listOf("audio" to "녹음")else listOf("photo" to "사진","video_frames" to "영상 표본")
    modes.forEach{(kind,label)->Pill(label,d.kind==kind){change(d.copy(kind=kind,output="",apiGenerated=false))}}
    ctx.evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,d.sourceId==e.id){change(d.copy(sourceId=e.id,sourceHash=e.sha256,output="",apiGenerated=false))}}
    if(d.kind=="audio")BizMediaReview.audioTypes.keys.forEach{ext->Pill(ext,d.audioExtension==ext){change(d.copy(audioExtension=ext,output="",apiGenerated=false))}}
    Primary(if(working)"분석 중…" else "선택 원본 분석",enabled){runCatching{BizMediaReview.verify(task,record,ctx,d)}.onSuccess{confirm=true}.onFailure{notice=it.message?:"원본 및 종류 확인 필요"}}
    if(confirm)Confirm("선택 원본 API 전송","사진은 축소 이미지, 영상은 표본 프레임, 녹음은 원본 음성을 AI API로 전송합니다. 권한 및 개인정보 포함 여부를 확인하셨습니까?",{confirm=false}){
        val input=d;working=true
        scope.launch{
            try{
                val bytes=withContext(Dispatchers.IO){database.readEvidence(record.id,input.sourceId)}
                val output=BizMediaReview.analyze(app,model,input,bytes)
                update(input.copy(output=output,reviewed=false,apiGenerated=true))
                notice=if(save())"원본 분석 초안을 저장했습니다. 현장 담당자의 검토가 필요합니다." else "저장 실패"
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?.takeIf{it.startsWith("미디어 API 요청 실패")}?: "원본 분석 또는 전사 실패. 파일 형식과 API를 확인하십시오."}
            finally{working=false}
        }
    }
    Input("분석·전사 초안 (담당자 확인 및 수정)",d.output,{change(d.copy(output=it.take(24000)))},multi=true)
    Secondary("담당자 대조 확인 기록",enabled&&d.output.isNotBlank()){review=true}
    if(review)Confirm("원본 대조 확인","담당자가 원본 내용을 직접 대조하였습니까? 현장 안전 확인이나 교육 이수 인증은 아닙니다.",{review=false}){
        runCatching{BizMediaReview.verify(task,record,ctx,d);require(d.output.isNotBlank())}
            .onSuccess{update(d.copy(reviewed=true));notice=if(save())"대조 기록을 저장했습니다." else "저장 실패."}.onFailure{notice=it.message?:"원본 확인 필요"}
    }
    if(notice.isNotBlank())Hint(notice)
}
