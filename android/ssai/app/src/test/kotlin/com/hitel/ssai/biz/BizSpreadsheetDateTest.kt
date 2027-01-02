package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BizSpreadsheetDateTest{
    @Test fun excelDateSystemsAndLeapAnomaly(){
        assertEquals("2011-07-05",BizSpreadsheet.excelDate("40729",false))
        assertEquals("2011-07-05",BizSpreadsheet.excelDate("39267",true))
        assertNull(BizSpreadsheet.excelDate("60",false))
        assertNull(BizSpreadsheet.excelDate("40729.5",false))
    }
    @Test fun explicitStyleChangesDateButNotOrdinaryNumericValue(){
        fun sheet(date1904:Boolean):ByteArray{
            val bytes=ByteArrayOutputStream()
            ZipOutputStream(bytes).use{z->
                fun add(path:String,value:String){z.putNextEntry(ZipEntry(path));z.write(value.toByteArray());z.closeEntry()}
                add("xl/workbook.xml","""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><workbookPr date1904="${if(date1904)1 else 0}"/><sheets><sheet name="자료" r:id="rId1"/></sheets></workbook>""")
                add("xl/_rels/workbook.xml.rels","""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Target="worksheets/sheet1.xml"/></Relationships>""")
                add("xl/styles.xml","""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="yyyy-mm-dd"/></numFmts><cellXfs count="2"><xf numFmtId="0"/><xf numFmtId="164"/></cellXfs></styleSheet>""")
                val serial=if(date1904)39267 else 40729
                add("xl/worksheets/sheet1.xml","""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row><c r="A1" t="inlineStr"><is><t>날짜</t></is></c><c r="B1" t="inlineStr"><is><t>금액</t></is></c></row><row><c r="A2" s="1"><v>$serial</v></c><c r="B2"><v>$serial</v></c></row></sheetData></worksheet>""")
            }
            return bytes.toByteArray()
        }
        assertEquals(listOf("2011-07-05","40729"),BizSpreadsheet.parse(sheet(false),"자료.xlsx","공통").rows.single())
        assertEquals(listOf("2011-07-05","39267"),BizSpreadsheet.parse(sheet(true),"자료.xlsx","공통").rows.single())
    }
}
