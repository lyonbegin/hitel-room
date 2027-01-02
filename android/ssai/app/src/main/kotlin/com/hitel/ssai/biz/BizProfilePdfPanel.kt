package com.hitel.ssai.biz

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizProfilePdfPanel(profile:BizBusiness,provider:String,onSave:(BizBusinessOps)->Boolean){
    if(provider !in setOf("홈택스","정부24","건강보험 EDI","4대사회보험","사회보험통합징수포털","고용·산재보험 토탈서비스","인터넷등기소"))return
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val ops=profile.ops?:BizBusinessOps()
    var origin by remember(profile.id,provider){mutableStateOf<BizDocumentOrigin?>(null)}
    var found by remember(profile.id,provider){mutableStateOf(emptyList<BizProfilePdfCandidate>())}
    var selected by remember(profile.id,provider){mutableStateOf(emptyMap<String,String>())}
    var busy by remember(profile.id,provider){mutableStateOf(false)}
    var confirm by remember(profile.id,provider){mutableStateOf(false)}
    var notice by remember(profile.id,provider){mutableStateOf("")}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){file->
        if(file!=null){
            busy=true;origin=null;found=emptyList();selected=emptyMap()
            scope.launch{
                try{
                    val result=withContext(Dispatchers.IO){
                        val name=context.contentResolver.query(file,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else null}.orEmpty().replace(Regex("[\\p{Cntrl}]")," ").take(160).ifBlank{"기관 자료.pdf"}
                        val bytes=context.contentResolver.openInputStream(file)?.use(BizSpreadsheet::read)?:error("파일 열기 실패")
                        val text=BizSafetyPdf.extract(context,bytes)
                        BizDocumentOrigin(name,BizProfilePdf.fingerprint(bytes)) to BizProfilePdf.candidates(text)
                    }
                    origin=result.first;found=result.second
                    notice=if(found.isEmpty())"명확한 기재항목을 찾지 못했습니다. 직접 입력하거나 텍스트가 있는 PDF를 사용하십시오." else "원본과 후보값을 직접 대조하십시오."
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){notice="PDF 텍스트 읽기 실패. 암호화·스캔본·형식·크기를 확인하십시오."}
                finally{busy=false}
            }
        }
    }
    Section("기관 PDF에서 기본정보 확인")
    Hint("텍스트가 있는 PDF에서 명확한 항목명과 같은 줄의 값을 기기 내부에서 읽습니다. 이미지 스캔·OCR·문서 진위 확인은 지원하지 않습니다. 원본은 별도 업무에 증빙 첨부할 수 있으며 여기서는 선택한 값과 원본 해시만 저장합니다.")
    Secondary(if(busy)"PDF 읽는 중…" else "기관 PDF 선택",!busy){picker.launch(arrayOf("application/pdf"))}
    origin?.let{doc->
        Hint(doc.label+" / SHA-256 "+doc.sha256)
        found.groupBy{it.field}.forEach{(f,candidates)->
            Label(f,14f,700)
            Hint("기존 값: "+BizProfileSources.field(ops.identity,f).ifBlank{"미입력"})
            candidates.forEach{c->Pill(c.value+" (추출 "+c.line+"번째 줄)",selected[f]==c.value){if(!busy)selected=selected+(f to c.value)}}
            if(f in selected)Secondary("이 항목 연결 취소",!busy){selected=selected-f}
        }
        Primary("선택 항목을 사업장 기본정보에 저장 ("+selected.size+")",!busy&&selected.isNotEmpty()&&ops.datasets.size<30){confirm=true}
        if(confirm)Confirm("PDF 기재값 대조","공식 기관 자료의 사업장과 선택한 값이 정확한지 직접 확인하셨습니까? 기존 값 중 선택한 항목을 교체합니다. 인증·진위·발급 상태를 자동 확인하지 않습니다.",{confirm=false}){
            runCatching{check(onSave(BizProfilePdf.save(ops,provider,doc,found,selected,LocalDate.now(ZoneId.of("Asia/Seoul")).toString(),true))){"저장 실패"}}
                .onSuccess{origin=null;selected=emptyMap();found=emptyList();notice="선택한 값과 PDF 출처 해시를 저장했습니다."}
                .onFailure{notice=it.message?:"저장 실패"}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
