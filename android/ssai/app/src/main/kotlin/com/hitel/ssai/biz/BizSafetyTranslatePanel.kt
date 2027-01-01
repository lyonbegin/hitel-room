package com.hitel.ssai.biz
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@Composable internal fun BizSafetyTranslatePanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizTranslationData,model:String,busy:Boolean,update:(BizTranslationData)->Unit,save:()->Boolean){
    val app=LocalContext.current
    val scope=rememberCoroutineScope()
    var working by remember{mutableStateOf(false)}
    var notice by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var review by remember{mutableStateOf(false)}
    var ttsReady by remember{mutableStateOf(false)}
    var engine by remember{mutableStateOf<TextToSpeech?>(null)}
    DisposableEffect(app){
        val tts=TextToSpeech(app){status->ttsReady=status==TextToSpeech.SUCCESS}
        engine=tts
        onDispose{tts.stop();tts.shutdown();engine=null;ttsReady=false}
    }
    val enabled=!busy&&!working
    fun change(next:BizTranslationData){if(enabled){engine?.stop();update(next.copy(reviewed=false))}}
    Section("작업수칙 다국어 번역 및 음성 확인")
    Hint("원문을 정확히 전사하십시오. 외부 AI 요청은 별도 승인한 문구만 전송합니다. 개인 식별정보를 넣지 마십시오. 번역 초안은 안전교육 담당자의 언어 검토를 거쳐야 합니다.")
    ctx.evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,d.sourceId==e.id){change(d.copy(sourceId=e.id,sourceHash=e.sha256,translated=""))}}
    BizSafetyTranslate.languages.forEach{(code,label)->Pill(label,d.language==code){change(d.copy(language=code,translated=""))}}
    Input("확정 원문 (한 행에 한 문장)",d.source,{change(d.copy(source=it.take(6000),translated=""))},multi=true)
    Primary(if(working)"번역 중…" else "AI 번역 초안 작성",enabled){runCatching{BizSafetyTranslate.verify(d,record,ctx)}.onSuccess{confirm=true}.onFailure{notice=it.message?:"원문 확인 필요"}}
    if(confirm)Confirm("번역 API 요청","전사한 원문과 선택한 언어를 AI 서버로 전송합니다. 첨부파일 자체는 전송하지 않습니다.",{confirm=false}){
        val input=d
        working=true
        scope.launch{
            try{val translated=BizSafetyTranslate.translate(app,model,input);update(input.copy(translated=translated,reviewed=false));notice=if(save())"번역 초안을 저장했습니다. 원문과 대조하십시오." else "저장 실패"}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){notice=e.message?.takeIf{it.startsWith("번역 API 요청 실패")}?: "번역 요청 또는 행 대조에 실패했습니다."}
            finally{working=false}
        }
    }
    Input("번역 검토·수정 (원문과 동일한 행 수)",d.translated,{change(d.copy(translated=it.take(12000)))},multi=true)
    Secondary("언어 검토 완료 기록",enabled&&d.translated.isNotBlank()){review=true}
    if(review)Confirm("번역 검토 확인","담당자가 원문과 모든 행, 수치, 단위 및 부정 표현을 대조하였습니까? AI 작성만으로 검토 완료를 누르지 마십시오.",{review=false}){
        runCatching{val next=d.copy(reviewed=true);BizSafetyTranslate.reviewed(next,record,ctx);next}
            .onSuccess{update(it);notice=if(save())"담당자 검토 기록을 저장했습니다." else "저장 실패."}.onFailure{notice=it.message?:"검토 기록 확인 필요"}
    }
    val ready=runCatching{BizSafetyTranslate.reviewed(d,record,ctx)}.isSuccess
    Primary("검토한 번역 음성으로 확인",enabled&&ready&&ttsReady){
        runCatching{
            val tts=engine?:error("음성 엔진 없음")
            val locale=Locale.forLanguageTag(d.language)
            val voice=tts.voices.orEmpty().filter{!it.isNetworkConnectionRequired&&it.locale.language==locale.language}
                .sortedByDescending{it.locale.toLanguageTag()==locale.toLanguageTag()}.firstOrNull()?:error("해당 언어의 오프라인 음성을 설치하십시오.")
            require(tts.setVoice(voice)==TextToSpeech.SUCCESS){"음성 설정 실패"}
            val lines=d.translated.lines();require(lines.all{it.length<=TextToSpeech.getMaxSpeechInputLength()})
            tts.stop()
            lines.forEachIndexed{i,line->require(tts.speak(line,if(i==0)TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,null,UUID.randomUUID().toString())==TextToSpeech.SUCCESS){"음성 요청 실패"}}
        }.onSuccess{notice="기기 음성 재생을 요청했습니다. 교육 전달·이수 여부는 확인되지 않습니다."}.onFailure{engine?.stop();notice=it.message?:"음성 재생 실패"}
    }
    Secondary("음성 중지",ttsReady){engine?.stop()}
    if(notice.isNotBlank())Hint(notice)
}
