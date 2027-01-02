package com.hitel.ssai.biz

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class BizPdfTextDiff(val removed:List<String>,val added:List<String>,val oldLineCount:Int,val newLineCount:Int,val orderChanged:Boolean)
internal object BizSafetyPdf {
    private const val maxChars=250000
    private fun lines(text:String):List<String>{
        require(text.length<=maxChars){"추출 글자가 너무 많습니다."}
        return text.lineSequence().map{it.trim().replace(Regex("[\\t ]+")," ")}.filter{it.isNotBlank()}.toList()
    }
    fun compare(old:String,new:String):BizPdfTextDiff{
        val a=lines(old);val b=lines(new)
        require(a.isNotEmpty()&&b.isNotEmpty()){"텍스트 레이어가 없는 PDF는 대조할 수 없습니다."}
        val x=a.groupingBy{it}.eachCount();val y=b.groupingBy{it}.eachCount()
        val removed=x.flatMap{(line,n)->List((n-(y[line]?:0)).coerceAtLeast(0)){line}}
        val added=y.flatMap{(line,n)->List((n-(x[line]?:0)).coerceAtLeast(0)){line}}
        return BizPdfTextDiff(removed,added,a.size,b.size,a!=b&&removed.isEmpty()&&added.isEmpty())
    }
    internal fun extract(context:Context,bytes:ByteArray):String{
        require(bytes.size in 5..8*1024*1024&&String(bytes.copyOfRange(0,5),Charsets.US_ASCII)=="%PDF-"){"PDF 원문 파일만 지원합니다."}
        PDFBoxResourceLoader.init(context.applicationContext)
        return PDDocument.load(bytes).use{doc->
            require(!doc.isEncrypted&&doc.numberOfPages in 1..50){"암호화 또는 50쪽 초과 PDF는 처리하지 않습니다."}
            val out=StringBuilder()
            val stripper=PDFTextStripper()
            for(page in 1..doc.numberOfPages){
                stripper.startPage=page;stripper.endPage=page
                val text=stripper.getText(doc)
                require(text.isNotBlank()){"텍스트를 읽을 수 없는 페이지가 있어 대조를 중단했습니다."}
                require(out.length+text.length+1<=maxChars){"추출 글자가 너무 많습니다."}
                out.appendLine(text)
            }
            out.toString()
        }
    }
    suspend fun compareEvidence(context:Context,database:BizDatabase,caseId:String,oldId:String,newId:String):BizPdfTextDiff=withContext(Dispatchers.IO){
        require(oldId!=newId)
        compare(extract(context,database.readEvidence(caseId,oldId)),extract(context,database.readEvidence(caseId,newId)))
    }
}

