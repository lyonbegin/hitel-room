package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class BizEdiFileTest{
    private fun row():String{
        val r=MutableList(22){""};r[0]="YNNN";r[1]="시험";r[2]="0000000000000";r[4]="20270101";r[5]="03";r[6]="2";return r.joinToString("\t")
    }
    private fun book(data:String=""):ByteArray{
        val out=ByteArrayOutputStream()
        val files=mapOf("[Content_Types].xml" to "<Types/>",
            "xl/workbook.xml" to """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
            "xl/worksheets/sheet1.xml" to """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1"><c r="A1" t="inlineStr"><is><t>header</t></is></c></row>$data</sheetData></worksheet>""")
        ZipOutputStream(out).use{z->files.forEach{(p,v)->z.putNextEntry(ZipEntry(p));z.write(v.toByteArray());z.closeEntry()}}
        return out.toByteArray()
    }
    @Test fun columnCountsAndRequired(){
        assertEquals(39,BizEdiFile.acquire.size);assertEquals(22,BizEdiFile.loss.size)
        assertEquals(22,BizEdiFile.parse("B037",row()).single().size)
        assertTrue(runCatching{BizEdiFile.parse("B037",row().replace("20270101","20270230"))}.isFailure)
        assertTrue(runCatching{BizEdiFile.parse("B037",row()+"\n"+row())}.isFailure)
    }
    @Test fun fillPreservesHeaderAndLeadingZeros(){
        val out=BizEdiFile.fill("B037",book(),2,row())
        var xml=""
        ZipInputStream(out.inputStream()).use{z->while(true){val e=z.nextEntry?:break;if(e.name=="xl/worksheets/sheet1.xml")xml=z.readBytes().toString(Charsets.UTF_8);z.closeEntry()}}
        assertTrue(xml.contains("header"));assertTrue(xml.contains("0000000000000"));assertTrue(xml.contains("C2"));assertTrue(xml.contains("V2"))
        assertTrue(runCatching{BizEdiFile.fill("B037",book("<row r=\"2\"><c r=\"A2\"><v>1</v></c></row>"),2,row())}.isFailure)
    }
}
