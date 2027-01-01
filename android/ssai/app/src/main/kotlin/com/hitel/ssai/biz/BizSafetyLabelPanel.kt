package com.hitel.ssai.biz
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.io.ByteArrayOutputStream

/** A review sheet, not a certified workplace label. Never silently truncate source text. */
internal object BizSafetyLabelPdf{
    fun render(d:BizSafetyLabelData):ByteArray{
        val pageWidth=595;val pageHeight=842;val margin=42
        val doc=PdfDocument()
        try{
            val page=doc.startPage(PdfDocument.PageInfo.Builder(pageWidth,pageHeight,1).create())
            val canvas=page.canvas
            var y=margin.toFloat()
            BizSafetyLabel.lines(d).forEachIndexed{i,text->
                val paint=TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
                    color=if(i==0||i==3)Color.rgb(160,24,24) else Color.BLACK
                    textSize=when(i){0->20f;1->23f;2->14f;else->12f}
                    typeface=if(i<2)Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                }
                val layout=StaticLayout.Builder.obtain(text,0,text.length,paint,pageWidth-2*margin)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true).setLineSpacing(3f,1f).build()
                if(y+layout.height>pageHeight-margin){doc.finishPage(page);error("내용이 한 페이지에 들어가지 않습니다. 원문을 나누어 별도 검토 자료를 만드십시오.")}
                canvas.save();canvas.translate(margin.toFloat(),y);layout.draw(canvas);canvas.restore()
                y+=layout.height+20
            }
            doc.finishPage(page)
            return ByteArrayOutputStream().use{out->doc.writeTo(out);out.toByteArray()}
        }finally{doc.close()}
    }
}
@Composable internal fun BizSafetyLabelPanel(task:BizTask,record:BizRecord,ctx:BizContext,d:BizSafetyLabelData,busy:Boolean,update:(BizSafetyLabelData)->Unit,save:()->Boolean){
    val app=LocalContext.current
    var notice by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var pending by remember{mutableStateOf<ByteArray?>(null)}
    val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        val bytes=pending;pending=null
        if(uri!=null&&bytes!=null)runCatching{app.contentResolver.openOutputStream(uri,"w")?.use{it.write(bytes)}?:error("출력 없음")}
            .onSuccess{notice="검토용 PDF를 저장했습니다. 인증된 안전표지로 사용하지 마십시오."}.onFailure{notice="저장 실패. 불완전한 파일은 사용하지 마십시오."}
    }
    Section("안전표지 원문 대조·검토본")
    Hint("공식 표지 또는 공급자 MSDS의 확정 문구를 그대로 입력하십시오. AI는 위험 문구나 그림문자를 임의 생성하지 않습니다. PDF는 검토용이며 현장 부착용이 아닙니다.")
    ctx.evidence.filter{it.caseId==record.id}.forEach{e->Pill(e.label,d.sourceId==e.id){if(!busy)update(d.copy(sourceId=e.id,sourceHash=e.sha256,confirmed=false))}}
    Input("표지 제목",d.title,{if(!busy)update(d.copy(title=it.take(100),confirmed=false))})
    Input("원문 그대로 전사한 내용",d.text,{if(!busy)update(d.copy(text=it.take(1800),confirmed=false))},multi=true)
    Primary("원문과 전사 내용 확인",!busy){
        runCatching{val next=d.copy(confirmed=true);BizSafetyLabel.validate(task,record,ctx,next);next}
            .onSuccess{update(it);notice=if(save())"원문 대조 기록을 저장했습니다." else "저장 실패."}.onFailure{notice=it.message?:"원문 대조 필요"}
    }
    val ready=runCatching{BizSafetyLabel.validate(task,record,ctx,d)}.isSuccess
    Secondary("검토용 PDF 내보내기",enabled=ready&&!busy){confirm=true}
    if(confirm)Confirm("검토본 PDF 저장","이 파일은 현장 부착용 인증 표지가 아닙니다. 원문·형식·현행 요건을 담당자에게 확인하십시오.",{confirm=false}){
        runCatching{BizSafetyLabel.validate(task,record,ctx,d);BizSafetyLabelPdf.render(d)}
            .onSuccess{pending=it;exporter.launch(task.id+"_표지검토용.pdf")}.onFailure{notice=it.message?:"PDF 생성 실패"}
    }
    if(notice.isNotBlank())Hint(notice)
}
