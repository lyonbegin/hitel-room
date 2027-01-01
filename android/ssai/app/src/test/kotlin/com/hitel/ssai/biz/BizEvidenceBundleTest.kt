package com.hitel.ssai.biz

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

class BizEvidenceBundleTest {
    private fun task()=BizTask("B012","세무 대응","세무","검토",emptyList(),listOf("tax_audit_pack"),"","",emptyList(),"",emptyList(),"","","","")
    private fun hash(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
    @Test fun archiveHasManifestAndByteIdenticalEvidence(){
        val b="자료".toByteArray();val t=task();val r=BizRecord("case-a",t.id,t.name,businessRef="b")
        val e=BizEvidence("e",r.id,"../notice.pdf","증빙",b.size.toLong(),hash(b))
        val ctx=BizContext(BizBusiness(id="b"),listOf(e))
        val p=BizEvidenceBundle.plan(t,r,ctx,listOf("e"))
        assertFalse(p.entries.single().archivePath.contains("../"))
        val out=ByteArrayOutputStream();BizEvidenceBundle.write(p,{b},{out})
        val files=mutableMapOf<String,ByteArray>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use{z->while(true){val entry=z.nextEntry?:break;files[entry.name]=z.readBytes();z.closeEntry()}}
        assertArrayEquals(b,files[p.entries.single().archivePath])
        assertTrue(files.getValue("manifest.json").toString(Charsets.UTF_8).contains(hash(b)))
        assertTrue(files.containsKey("README.txt"))
    }
    @Test fun rejectsOtherCaseAndCorruptOriginalBeforeOpening(){
        val b=byteArrayOf(1,2);val t=task();val r=BizRecord("case-a",t.id,t.name,businessRef="b")
        val e=BizEvidence("e",r.id,"a.pdf","증빙",b.size.toLong(),hash(b))
        val ctx=BizContext(BizBusiness(id="b"),listOf(e))
        assertTrue(runCatching{BizEvidenceBundle.plan(t,r,ctx,listOf("foreign"))}.isFailure)
        assertTrue(runCatching{BizEvidenceBundle.plan(t,r,ctx,listOf("e","e"))}.isFailure)
        val p=BizEvidenceBundle.plan(t,r,ctx,listOf("e"));var opened=false
        assertTrue(runCatching{BizEvidenceBundle.write(p,{byteArrayOf(2,1)},{opened=true;ByteArrayOutputStream()})}.isFailure)
        assertFalse(opened)
    }
}
