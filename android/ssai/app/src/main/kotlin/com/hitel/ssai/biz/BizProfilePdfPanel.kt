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
    fun readDocument(file:android.net.Uri?,scanPdf:Boolean){
        if(file!=null){
            busy=true;origin=null;found=emptyList();selected=emptyMap()
            scope.launch{
                try{
                    val result=withContext(Dispatchers.IO){
                        val name=context.contentResolver.query(file,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else null}.orEmpty().replace(Regex("[\\p{Cntrl}]")," ").take(160).ifBlank{"기관 자료.pdf"}
                        if(scanPdf){
                            val (bytes,text)=BizProfileOcr.recognizePdf(context,file)
                            BizDocumentOrigin(name,BizProfilePdf.fingerprint(bytes),"pdf-ocr") to BizProfilePdf.candidates(text)
                        }else{
                            val bytes=context.contentResolver.openInputStream(file)?.use(BizSpreadsheet::read)?:error("파일 열기 실패")
                            val pdf=bytes.size>=5&&String(bytes.copyOfRange(0,5),Charsets.US_ASCII)=="%PDF-"
                            val text=if(pdf)BizSafetyPdf.extract(context,bytes) else BizProfileOcr.recognize(bytes)
                            BizDocumentOrigin(name,BizProfilePdf.fingerprint(bytes),if(pdf)"pdf-text" else "image-ocr") to BizProfilePdf.candidates(text)
                        }
                    }
                    origin=result.first;found=result.second
                    notice=if(found.isEmpty())"명확한 기재항목을 찾지 못했습니다. 직접 입력하거나 선명한 사진·텍스트 PDF를 사용하십시오." else "원본과 후보값을 직접 대조하십시오."
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){notice="문서 인식 실패. 암호화·크기·페이지 수·선명도 또는 Google Play OCR 모델 다운로드 상태를 확인하십시오. 스캔 PDF는 로컬 파일을 선택하십시오."}
                finally{busy=false}
            }
        }
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){file->readDocument(file,false)}
    val scanPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){file->readDocument(file,true)}
    Section("기관 PDF·사진에서 기본정보 확인")
    Hint("텍스트 PDF 또는 JPEG·PNG 사진에서 명확한 항목명과 같은 줄의 값을 기기 내부에서 읽습니다. 사진 OCR은 Google Play 서비스의 한국어 모델 다운로드가 필요할 수 있습니다. 스캔 PDF는 5쪽·8MiB 이하에서 별도 OCR 선택으로 처리합니다. 원본 진위 확인은 하지 않으며 선택한 값과 해시만 저장합니다.")
    Secondary(if(busy)"문서 읽는 중…" else "기관 PDF 선택",!busy){picker.launch(arrayOf("application/pdf"))}
    Secondary("스캔 PDF OCR 선택",!busy){scanPicker.launch(arrayOf("application/pdf"))}
    Secondary("사업자등록증 등 사진 선택",!busy){picker.launch(arrayOf("image/jpeg","image/png"))}
    origin?.let{doc->
        Hint(doc.label+" / "+(when(doc.method){"image-ocr"->"사진 OCR 후보";"pdf-ocr"->"스캔 PDF OCR 후보";else->"PDF 텍스트 후보"})+" / SHA-256 "+doc.sha256)
        found.filter{BizProfileSources.allows(provider,it.field)}.groupBy{it.field}.forEach{(f,candidates)->
            Label(f,14f,700)
            Hint("기존 값: "+BizProfileSources.field(ops.identity,f).ifBlank{"미입력"})
            candidates.forEach{c->Pill(c.value+" (추출 "+c.line+"번째 줄)",selected[f]==c.value){if(!busy)selected=selected+(f to c.value)}}
            if(f in selected)Secondary("이 항목 연결 취소",!busy){selected=selected-f}
        }
        Primary("선택 항목을 사업장 기본정보에 저장 ("+selected.size+")",!busy&&selected.isNotEmpty()&&ops.datasets.size<30){confirm=true}
        if(confirm)Confirm("문서 기재값 대조","공식 기관 자료의 사업장과 선택한 값이 정확한지 직접 확인하셨습니까? 기존 값 중 선택한 항목을 교체합니다. 인증·진위·발급 상태를 자동 확인하지 않습니다.",{confirm=false}){
            runCatching{check(onSave(BizProfilePdf.save(ops,provider,doc,found,selected,LocalDate.now(ZoneId.of("Asia/Seoul")).toString(),true))){"저장 실패"}}
                .onSuccess{origin=null;selected=emptyMap();found=emptyList();notice="선택한 값과 문서 출처 해시를 저장했습니다."}
                .onFailure{notice=it.message?:"저장 실패"}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
