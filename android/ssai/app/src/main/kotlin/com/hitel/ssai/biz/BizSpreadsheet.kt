package com.hitel.ssai.biz

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.time.LocalDate
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource
import org.w3c.dom.Element

internal object BizSpreadsheet {
    private const val FILE_LIMIT=8*1024*1024
    private const val XML_LIMIT=12*1024*1024
    fun read(input:java.io.InputStream):ByteArray {
        val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
        while(true){val n=input.read(buffer);if(n<0)break;if(n==0)continue
            require(out.size()+n<=FILE_LIMIT){"파일은 8MiB 이하만 지원합니다."};out.write(buffer,0,n)}
        return out.toByteArray().also{require(it.isNotEmpty())}
    }
    fun parse(bytes:ByteArray,name:String,category:String):BizDataset {
        require(bytes.size in 1..FILE_LIMIT)
        val data=if(bytes.size>=4&&bytes[0]==80.toByte()&&bytes[1]==75.toByte())xlsx(bytes) else {
            require(name.endsWith(".csv",true)||name.endsWith(".tsv",true)){"XLSX, CSV, TSV만 지원합니다."}
            val encoding=runCatching{decode(bytes,Charsets.UTF_8)}.getOrElse{decode(bytes,Charset.forName("MS949"))}
            delimited(encoding.removePrefix("\uFEFF"),if(name.endsWith(".tsv",true))'\t' else ',')
        }
        require(data.size>=2){"첫 행에 열 제목, 다음 행에 자료를 넣으십시오."}
        val cols=data.first().map{it.trim()}
        require(cols.isNotEmpty()&&cols.none{it.isBlank()}){"빈 열 제목이 있습니다."}
        val rows=data.drop(1).filter{r->r.any{it.isNotBlank()}}.map{r->
            require(r.size<=cols.size){"열 개수가 제목 행과 다릅니다."};List(cols.size){i->r.getOrElse(i){""}}}
        return BizDataset(name=name.take(160),category=category,columns=cols,rows=rows,origin="사용자 파일").also(BizOperations::validateDataset)
    }
    private fun decode(bytes:ByteArray,cs:Charset)=cs.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bytes)).toString()
    fun delimited(text:String,separator:Char=','):List<List<String>> {
        val rows=mutableListOf<List<String>>();val row=mutableListOf<String>();val cell=StringBuilder()
        var quote=false;var closed=false;var i=0
        fun endCell(){require(row.size<40&&cell.length<=2000);row.add(cell.toString());cell.setLength(0);closed=false}
        fun endRow(){endCell();if(row.any{it.isNotEmpty()}){require(rows.size<501);rows.add(row.toList())};row.clear()}
        while(i<text.length){val c=text[i++]
            if(quote){if(c=='"'){if(i<text.length&&text[i]=='"'){cell.append('"');i++}else{quote=false;closed=true}}else cell.append(c)}
            else when(c){
                separator->endCell()
                '\r','\n'->{if(c=='\r'&&i<text.length&&text[i]=='\n')i++;endRow()}
                '"'->{require(cell.isEmpty()&&!closed){"CSV 따옴표 오류"};quote=true}
                else->{require(!closed){"CSV 닫힌 따옴표 뒤 값 오류"};cell.append(c)}
            }
            require(cell.length<=2000){"셀은 2,000자 이하여야 합니다."}
        }
        require(!quote){"닫히지 않은 CSV 따옴표"}
        if(row.isNotEmpty()||cell.isNotEmpty()||closed)endRow()
        return rows
    }
    private fun xml(bytes:ByteArray):Element{
        val s=decode(bytes,Charsets.UTF_8).removePrefix("\uFEFF")
        require(!s.contains("<!DOCTYPE",true)&&!s.contains("<!ENTITY",true)){"외부 엔티티 XML은 지원하지 않습니다."}
        val f=DocumentBuilderFactory.newInstance();f.isNamespaceAware=true;f.isExpandEntityReferences=false
        val builder=f.newDocumentBuilder()
        builder.setEntityResolver{_,_->InputSource(StringReader(""))}
        return builder.parse(InputSource(StringReader(s))).documentElement
    }
    private fun children(e:Element,tag:String):List<Element>{
        val nodes=e.childNodes
        return (0 until nodes.length).mapNotNull{nodes.item(it) as? Element}.filter{it.localName==tag||it.tagName==tag}
    }
    private fun strings(el:Element):String{
        val nodes=el.getElementsByTagNameNS("*","t")
        return (0 until nodes.length).joinToString(""){nodes.item(it).textContent.orEmpty()}
    }
    /** Interpret only an explicit date format. Bare numbers and timestamps are not guessed. */
    internal fun excelDate(value:String,date1904:Boolean):String?=runCatching{
        val n=value.toBigDecimal().longValueExact()
        require(n in 0L..120000L&& (date1904||n>=1&&n!=60L))
        val date=if(date1904)LocalDate.of(1904,1,1).plusDays(n)
            else LocalDate.of(1899,12,31).plusDays(if(n>60)n-1 else n)
        date.toString().takeIf{BizCommon.validDate(it)}
    }.getOrNull()
    private fun dateStyles(styles:Element?):Set<Int>{
        if(styles==null)return emptySet()
        val custom=children(styles,"numFmts").flatMap{children(it,"numFmt")}.filter{f->
            val format=f.getAttribute("formatCode").lowercase(java.util.Locale.ROOT)
            format in setOf("yyyy-mm-dd","yyyy/mm/dd","yyyy.mm.dd","yyyy-m-d","yyyy/m/d","yyyy.m.d","mm/dd/yyyy","m/d/yyyy","dd/mm/yyyy","d/m/yyyy")
        }.mapNotNull{it.getAttribute("numFmtId").toIntOrNull()}.toSet()
        // Excel built-in date-only formats, excluding time and combined date/time.
        val formats=setOf(14,15,16,17)+custom
        return children(styles,"cellXfs").singleOrNull()?.let{children(it,"xf")}.orEmpty()
            .mapIndexedNotNull{i,xf->if(xf.getAttribute("numFmtId").toIntOrNull() in formats)i else null}.toSet()
    }
    private fun xlsx(bytes:ByteArray):List<List<String>> {
        val entries=mutableMapOf<String,ByteArray>();var total=0;var count=0
        ZipInputStream(ByteArrayInputStream(bytes)).use{z->while(true){
            val entry=z.nextEntry?:break;require(++count<=250)
            val collect=entry.name in setOf("xl/workbook.xml","xl/_rels/workbook.xml.rels","xl/sharedStrings.xml","xl/styles.xml")||entry.name.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml"))
            val buffer=ByteArray(8192);val out=ByteArrayOutputStream()
            while(true){val n=z.read(buffer);if(n<0)break;if(n==0)continue;total+=n;require(total<=XML_LIMIT){"압축 해제 한도 초과"};if(collect)out.write(buffer,0,n)}
            if(collect){require(entry.name !in entries);entries[entry.name]=out.toByteArray()};z.closeEntry()
        }}
        val workbook=xml(entries["xl/workbook.xml"]?:error("XLSX 통합문서 없음"))
        val date1904=children(workbook,"workbookPr").firstOrNull()?.getAttribute("date1904") in setOf("1","true")
        val styles=dateStyles(entries["xl/styles.xml"]?.let(::xml))
        val sheets=workbook.getElementsByTagNameNS("*","sheet")
        require(sheets.length==1){"여러 시트는 각각 별도 XLSX 또는 CSV로 저장해 주세요."}
        val sheet=sheets.item(0) as Element
        val rid=sheet.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships","id")
        require(rid.isNotBlank())
        val rel=xml(entries["xl/_rels/workbook.xml.rels"]?:error("시트 연결 없음"))
        val target=children(rel,"Relationship").single{it.getAttribute("Id")==rid}.let{
            require(it.getAttribute("TargetMode")!="External");it.getAttribute("Target")}
        val path=if(target.startsWith("/"))target.removePrefix("/") else "xl/"+target
        require(path.matches(Regex("xl/worksheets/sheet[0-9]+\\.xml")))
        val shared=entries["xl/sharedStrings.xml"]?.let{children(xml(it),"si").map(::strings)}.orEmpty()
        val root=xml(entries[path]?:error("시트 없음"))
        val sheetData=children(root,"sheetData").single()
        val rows=children(sheetData,"row")
        require(rows.size<=501)
        return rows.map{r->
            val line=mutableListOf<String>()
            for(c in children(r,"c")){
                val ref=c.getAttribute("r");val letters=ref.takeWhile{it in 'A'..'Z'}
                require(letters.isNotBlank()&&letters.length<=2)
                val col=letters.fold(0){a,ch->a*26+(ch-'A')+1}-1
                require(col in 0..39&&col>=line.size)
                while(line.size<col)line.add("")
                require(children(c,"f").isEmpty()){"수식이 있는 셀은 값으로 붙여넣어 저장하십시오."}
                val v=children(c,"v").firstOrNull()?.textContent.orEmpty()
                val type=c.getAttribute("t")
                val value=when(type){"s"->shared[v.toInt()];"inlineStr"->children(c,"is").firstOrNull()?.let(::strings).orEmpty();"e"->error("오류 셀");else->{
                    if(type in setOf("","n")&& (c.getAttribute("s").toIntOrNull()?:0) in styles&&v.isNotBlank())
                        excelDate(v,date1904)?:error("날짜 셀 "+ref+"에 시간 또는 지원되지 않는 날짜가 있습니다. 날짜만 입력하십시오.")
                    else v
                }}
                require(value.length<=2000);line.add(value)
            }
            line.toList()
        }
    }
    fun csv(columns:List<String>,rows:List<List<String>> = emptyList()):ByteArray{
        fun quote(v:String):String {
            // Prevent formulas when user data is opened by an external spreadsheet app.
            val safe=if(v.trimStart().firstOrNull() in listOf('=','+','-','@','\t','\r'))"'"+v else v
            return "\""+safe.replace("\"","\"\"")+"\""
        }
        return ("\uFEFF"+(listOf(columns)+rows).joinToString("\r\n"){r->r.joinToString(","){quote(it)}}+"\r\n").toByteArray(Charsets.UTF_8)
    }
}
