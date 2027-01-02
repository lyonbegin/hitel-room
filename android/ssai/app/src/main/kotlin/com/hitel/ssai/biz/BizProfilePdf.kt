package com.hitel.ssai.biz

import java.security.MessageDigest
import java.time.LocalDate

/** Candidate extraction from explicit labels only, from extracted text or OCR; no authority verification. */
internal data class BizDocumentOrigin(val label:String,val sha256:String,val method:String?=null)
internal data class BizProfilePdfCandidate(val field:String,val value:String,val line:Int)
internal object BizProfilePdf{
    private val labels=linkedMapOf(
        "사업자등록번호" to listOf("사업자등록번호"),
        "법인등록번호" to listOf("법인등록번호"),
        "대표자" to listOf("대표자","대표자명","대표자성명"),
        "사업장 주소" to listOf("사업장소재지","사업장주소","사업장 소재지"),
        "개업일" to listOf("개업연월일","개업일자","개업일"),
        "과세유형" to listOf("과세유형","과세구분"),
        "보험 사업장관리번호" to listOf("사업장관리번호"),
        "등록상호" to listOf("상호(법인명)","등록상호","상호명","상호"),
        "등록업태" to listOf("등록업태","업태"),
        "등록종목" to listOf("등록종목","종목"),
        "등록업종코드" to listOf("등록업종코드","업종코드")
    )
    private fun expression(label:String)=label.filterNot{it.isWhitespace()}.map{Regex.escape(it.toString())}.joinToString("[ \\t]*")
    private val patterns=labels.flatMap{(field,aliases)->aliases.map{alias->Triple(field,alias,expression(alias))}}.sortedByDescending{it.second.length}
    private val labelPattern=Regex("(?<![가-힣A-Za-z0-9])("+patterns.joinToString("|"){it.third}+")\\s*[:：]?\\s*")
    private fun field(label:String):String?=patterns.firstOrNull{it.second.filterNot(Char::isWhitespace)==label.filterNot(Char::isWhitespace)}?.first
    private fun normalizedDate(raw:String):String?{
        val value=raw.trim()
        val parts=when{
            value.matches(Regex("[0-9]{8}"))->listOf(value.take(4),value.substring(4,6),value.takeLast(2))
            else->Regex("([0-9]{4})\\s*(?:년|[./-])\\s*([0-9]{1,2})\\s*(?:월|[./-])\\s*([0-9]{1,2})\\s*일?").matchEntire(value)?.groupValues?.drop(1)?:return null
        }
        return runCatching{LocalDate.of(parts[0].toInt(),parts[1].toInt(),parts[2].toInt()).toString().takeIf(BizCommon::validDate)}.getOrNull()
    }
    private fun parse(field:String,raw:String):String?{
        val v=raw.trim().trimStart(':','：').trim().replace(Regex("[ \\t]+")," ")
        if(v.isBlank()||v.length>200)return null
        return when(field){
            "사업자등록번호"->v.replace(Regex("[- ]"),"").takeIf{it.matches(Regex("[0-9]{10}"))}
            "법인등록번호"->v.replace(Regex("[- ]"),"").takeIf{it.matches(Regex("[0-9]{13}"))}
            "보험 사업장관리번호"->v.replace(Regex("[- ]"),"").takeIf{it.matches(Regex("[0-9]{10,11}"))}
            "개업일"->normalizedDate(v)
            "과세유형"->v.takeIf{it in listOf("일반과세자","간이과세자","면세사업자","일반과세","간이과세","면세")}
            else->v.takeIf{!it.contains(Regex("[\\p{Cntrl}]"))}
        }
    }
    fun candidates(text:String):List<BizProfilePdfCandidate>{
        require(text.length<=250000)
        return text.lineSequence().flatMapIndexed{index,line->
            val hits=labelPattern.findAll(line).toList()
            hits.mapIndexedNotNull{i,h->
                val f=field(h.groupValues[1])?:return@mapIndexedNotNull null
                val end=hits.getOrNull(i+1)?.range?.first?:line.length
                val raw=line.substring(h.range.last+1,end)
                parse(f,raw)?.let{BizProfilePdfCandidate(f,it,index+1)}
            }.asSequence()
        }.distinctBy{it.field to it.value}.take(100).toList()
    }
    fun fingerprint(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it.toInt() and 255)}
    fun save(ops:BizBusinessOps,provider:String,origin:BizDocumentOrigin,found:List<BizProfilePdfCandidate>,selected:Map<String,String>,date:String,confirmed:Boolean):BizBusinessOps{
        require(confirmed&&selected.isNotEmpty()&&provider in BizProviderAuth.guides.map{it.name})
        require(selected.all{(k,v)->BizProfileSources.allows(provider,k)&&found.any{it.field==k&&it.value==v}}){"추출 후보에서 확인한 값만 연결할 수 있습니다."}
        val docNumbers=found.filter{it.field=="사업자등록번호"}.map{it.value}.distinct()
        val currentNumber=ops.identity.businessNumber
        require(docNumbers.size<=1&&(currentNumber.isBlank()||docNumbers.all{it==currentNumber})){"문서의 사업자등록번호가 현재 사업장과 다르거나 여러 개입니다. 원본을 다시 확인하십시오."}
        val cols=BizProfileSources.fields.filter{it in selected}
        val d=BizDataset(name=("문서 확인: "+origin.label).take(160),category="공통",columns=cols,rows=listOf(cols.map{selected.getValue(it)}),
            origin=BizProfileSources.origin(provider),documentOrigin=origin)
        BizOperations.validateDataset(d)
        var next=ops.copy(datasets=ops.datasets+d)
        cols.forEach{f->next=BizProfileSources.link(next,provider,d.id,0,f,f,date)}
        BizOperations.validate(next)
        return next
    }
}
