package com.hitel.ssai.biz

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Element
import org.w3c.dom.Document
import org.xml.sax.SAXException

/** User-selected official workbook; no external submission or retention of personal data. */
internal object BizEdiFile {
    internal data class Field(val name:String,val length:Int,val numeric:Boolean=false)
    private fun n(name:String,len:Int)=Field(name,len,true)
    private fun s(name:String,len:Int)=Field(name,len)
    private val common=listOf(s("공단구분",4),s("성명",40),n("주민등록번호",13))
    private fun acquirePart(prefix:String)=listOf(n("$prefix 자격취득일",8),n("$prefix 직종",3),n("$prefix 주 소정근로시간",2),n("$prefix 계약직 여부",1),n("$prefix 계약직 종료년월",6),n("$prefix 월평균보수",10),n("$prefix 비고",2),n("$prefix 보험료부과 구분부호",2),n("$prefix 보험료부과 구분사유",2))
    val acquire=common+listOf(n("국적",3),s("체류자격",2),n("대표자 여부",1),
        n("연금 소득월액",10),n("연금 취득월 납부여부",1),n("연금 취득부호",2),n("연금 자격취득일",8),n("연금 특수직종",1),n("연금 직역연금부호",1),
        n("건강 단위사업장기호",3),s("건강 단위사업장명칭",40),n("건강 보수월액",10),n("건강 취득부호",2),n("건강 자격취득일",8),n("건강 감면",2),n("건강 보험증 사업장발송 여부",1),n("건강 회계",2),n("건강 직종",2))+acquirePart("고용")+acquirePart("산재")
    val loss=common+listOf(s("전화번호",14),n("연금 상실일",8),n("연금 상실부호",2),n("연금 초일취득·당월상실자 납부여부",1),
        n("건강 상실일",8),n("건강 상실부호",2),n("건강 당해년도 보수총액",9),n("건강 당해년도 산정월수",2),n("건강 전년도 정산구분",1),n("건강 전년도 보수총액",9),n("건강 전년도 산정월수",2),
        n("고용 상실사유",2),s("고용 구체적 상실사유",40),n("고용 상실일",8),n("고용 해당연도 보수총액",10),n("고용 전년도 보수총액",10),n("산재 상실일",8),n("산재 해당연도 보수총액",10),n("산재 전년도 보수총액",10))
    fun fields(taskId:String)=when(taskId){"B036"->acquire;"B037"->loss;else->error("unsupported")}
    private fun date(v:String)=runCatching{v.matches(Regex("[0-9]{8}"))&&LocalDate.parse(v,DateTimeFormatter.BASIC_ISO_DATE).year in 1900..2200}.getOrDefault(false)
    fun parse(taskId:String,tsv:String):List<List<String>>{
        val cols=fields(taskId)
        require(tsv.length<=500000){"자료는 500,000자 이내입니다."}
        val rows=tsv.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.map{it.split('\t')}.toList()
        require(rows.size in 1..500){"신고 자료는 1~500행입니다."}
        val ids=mutableSetOf<String>()
        for((i,row) in rows.withIndex()){
            fun check(ok:Boolean,field:String){require(ok){"${i+1}행: $field 형식 또는 필수값 확인"}}
            check(row.size==cols.size,"열 개수 ${cols.size}개")
            cols.forEachIndexed{j,f->val v=row[j];check(v.length<=f.length&&v.none{it.isISOControl()}&&(!f.numeric||v.isEmpty()||v.all{it in '0'..'9'}),f.name)}
            check(row[0].matches(Regex("[YN]{4}"))&&row[0].contains('Y'),"공단구분")
            check(row[1].isNotBlank(),"성명")
            check(row[2].matches(Regex("[0-9]{13}"))&&ids.add(row[2]),"주민등록번호 13자리 및 중복")
            fun required(vararg indexes:Int){indexes.forEach{check(row[it].isNotBlank(),cols[it].name)}}
            fun dates(vararg indexes:Int){indexes.forEach{check(date(row[it]),cols[it].name)}}
            val mask=row[0]
            if(taskId=="B036"){
                required(5);check(row[5] in listOf("1","2"),cols[5].name)
                if(mask[0]=='Y'){required(6,7,8,9,10,11);dates(9);check(row[7] in listOf("1","2"),cols[7].name)}
                if(mask[1]=='Y'){required(12,14,15,16);dates(16)}
                if(mask[2]=='Y'){required(21,22,23,24,26);dates(21);check(row[24] in listOf("1","2"),cols[24].name)}
                if(mask[3]=='Y'){required(30,31,32,33,35);dates(30);check(row[33] in listOf("1","2"),cols[33].name)}
            }else{
                if(mask[0]=='Y'){required(4,5,6);dates(4);check(row[6] in listOf("1","2"),cols[6].name)}
                if(mask[1]=='Y'){required(7,8,9,10,11);dates(7);check(row[10].toIntOrNull()?.let{it in 0..12}==true,cols[10].name)}
                if(mask[2]=='Y'){required(14,15,16,17,18);dates(16)}
                if(mask[3]=='Y'){required(19,20,21);dates(19)}
            }
        }
        return rows
    }
    private const val ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private fun doc(data:ByteArray):Document{
        val b=DocumentBuilderFactory.newInstance().apply{isNamespaceAware=true;isExpandEntityReferences=false}.newDocumentBuilder()
        b.setEntityResolver{_,_->throw SAXException("external entity")}
        val raw=data.toString(Charsets.UTF_8);require(!raw.contains("<!DOCTYPE",true)&&!raw.contains("<!ENTITY",true))
        return b.parse(ByteArrayInputStream(data))
    }
    private fun elements(e:Element,tag:String):List<Element>{
        val list=e.getElementsByTagNameNS("*",tag)
        return (0 until list.length).map{list.item(it) as Element}
    }
    private fun column(n:Int):String{
        var x=n+1;var r="";while(x>0){x--;r=('A'+(x%26))+r;x/=26};return r
    }
    fun fill(taskId:String,template:ByteArray,start:Int,tsv:String):ByteArray{
        val rows=parse(taskId,tsv);require(start in 1..30&&template.size in 1..8*1024*1024){"서식 또는 데이터 시작행 확인"}
        val entries=linkedMapOf<String,ByteArray>();var total=0L
        ZipInputStream(ByteArrayInputStream(template)).use{z->
            while(true){val entry=z.nextEntry?:break
                require(entries.size<200&&entry.name.length<=200&&!entry.name.startsWith("/")&&!entry.name.split('/').contains(".."))
                if(entry.isDirectory){z.closeEntry();continue}
                val name=entry.name;require(name !in entries&&!name.contains("externalLinks",true)&&!name.contains("vbaProject",true)&&!name.contains("embeddings",true))
                val stream=ByteArrayOutputStream();val buf=ByteArray(8192)
                while(true){val n=z.read(buf);if(n<0)break;total+=n;require(total<=20L*1024*1024){"서식 압축해제 한도 초과"};stream.write(buf,0,n)}
                entries[name]=stream.toByteArray();z.closeEntry()
            }
        }
        require("[Content_Types].xml" in entries&&"xl/workbook.xml" in entries&&"xl/_rels/workbook.xml.rels" in entries)
        val wb=doc(entries.getValue("xl/workbook.xml"));val sheets=elements(wb.documentElement,"sheet")
        require(sheets.size==1){"단일 시트로 저장한 공식 XLSX 서식만 지원합니다."}
        val rid=sheets.single().getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships","id")
        val rel=doc(entries.getValue("xl/_rels/workbook.xml.rels"))
        val target=elements(rel.documentElement,"Relationship").singleOrNull{it.getAttribute("Id")==rid}?:error("sheet link")
        require(target.getAttribute("Type").endsWith("/worksheet")&&target.getAttribute("TargetMode").isEmpty())
        val t=target.getAttribute("Target")
        val path=if(t.startsWith("/xl/"))t.removePrefix("/") else "xl/"+t
        require(path.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml"))&&path in entries)
        val sheet=doc(entries.getValue(path));val root=sheet.documentElement
        require(root.namespaceURI==ns&&elements(root,"tablePart").isEmpty()&&elements(root,"mergeCell").none{m->Regex("[0-9]+").findAll(m.getAttribute("ref")).any{it.value.toInt()>=start}}){"입력 영역에 병합 또는 표가 있습니다."}
        val data=elements(root,"sheetData").single()
        val existing=elements(data,"row")
        val seen=mutableSetOf<Int>()
        existing.forEach{r->val i=r.getAttribute("r").toInt();require(seen.add(i))
            if(i>=start){
                require(elements(r,"c").all{c->elements(c,"v").isEmpty()&&elements(c,"f").isEmpty()&&elements(c,"is").isEmpty()}){"${i}행에 기존 데이터가 있습니다. 빈 공식 서식을 선택하십시오."}
                data.removeChild(r)
            }
        }
        rows.forEachIndexed{i,row->
            val idx=start+i;val r=sheet.createElementNS(ns,"row");r.setAttribute("r",idx.toString())
            row.forEachIndexed{j,value->
                val c=sheet.createElementNS(ns,"c");c.setAttribute("r",column(j)+idx);c.setAttribute("t","inlineStr")
                val inline=sheet.createElementNS(ns,"is");val text=sheet.createElementNS(ns,"t");text.setAttributeNS("http://www.w3.org/XML/1998/namespace","xml:space","preserve");text.textContent=value
                inline.appendChild(text);c.appendChild(inline);r.appendChild(c)
            };data.appendChild(r)
        }
        elements(root,"dimension").forEach{root.removeChild(it)}
        val xml=ByteArrayOutputStream();TransformerFactory.newInstance().newTransformer().transform(DOMSource(sheet),StreamResult(xml));entries[path]=xml.toByteArray()
        val out=ByteArrayOutputStream();ZipOutputStream(out).use{z->entries.forEach{(name,bytes)->z.putNextEntry(ZipEntry(name));z.write(bytes);z.closeEntry()}}
        return out.toByteArray()
    }
}
