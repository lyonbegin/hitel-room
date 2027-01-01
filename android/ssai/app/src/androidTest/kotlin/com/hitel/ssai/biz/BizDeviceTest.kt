package com.hitel.ssai.biz
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.hitel.ssai.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class BizDeviceTest{
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun openDedicatedBizMenu(){
        compose.onNodeWithTag("biz-menu").performScrollTo().performClick()
        compose.onNodeWithText("사업 운영").assertExists()
        compose.onNodeWithTag("업무 검색").performScrollTo().performTextInput("부가세 직접")
        compose.onNodeWithText("부가세 직접 신고",substring=true).assertExists()
    }
    @Test fun encryptedDatabaseRoundTrip(){
        val c=compose.activity
        val catalog=BizCatalog.read(c)
        val store=BizDatabase(c)
        val record=store.create(catalog.task("B001"))
        val value="biz-encryption-test-value"
        try{
            store.save(record.copy(draft=value,history=listOf(BizTurn("user",value))))
            val loaded=store.all().first{it.id==record.id}
            assertEquals(value,loaded.draft)
            assertEquals(value,loaded.history?.first()?.text)
            val cursor=store.readableDatabase.rawQuery("SELECT encrypted_record FROM cases WHERE id=?",arrayOf(record.id))
            cursor.use{assertTrue(it.moveToFirst());assertFalse(it.getString(0).contains(value))}
        }finally{store.remove(record.id);store.close()}
    }
    @Test fun businessEvidenceRoundTripAndIsolation(){
        val c=compose.activity
        val task=BizCatalog.read(c).task("B001")
        val store=BizDatabase(c)
        val p=store.saveBusiness(BizBusiness(name="테스트 사업장 A"))
        val q=store.saveBusiness(BizBusiness(name="테스트 사업장 B"))
        val a=store.create(task,p.id);val b=store.create(task,q.id)
        try{
            assertEquals(3,store.readableDatabase.version)
            assertFalse(store.removeBusiness(p.id))
            val bytes=ByteArray(2200000){(it%251).toByte()}
            val e=store.addEvidence(a.id,"sample.bin","증빙",bytes.inputStream())
            assertEquals(bytes.size.toLong(),e.size)
            assertArrayEquals(bytes,store.readEvidence(a.id,e.id))
            assertTrue(store.evidence(b.id).isEmpty())
            assertTrue(runCatching{store.readEvidence(b.id,e.id)}.isFailure)
            store.save(a.copy(draft="updated"))
            assertEquals(e.id,store.evidence(a.id).single().id)
            assertEquals(p.id,store.all().first{it.id==a.id}.businessRef)
            store.remove(a.id)
            assertTrue(store.evidence(a.id).isEmpty())
            assertTrue(store.removeBusiness(p.id))
        }finally{store.remove(a.id);store.remove(b.id);store.removeBusiness(p.id);store.removeBusiness(q.id);store.close()}
    }
    @Test fun externalJournalPersistsAndBlocksAmbiguousRetry(){
        val c=compose.activity
        val task=BizCatalog.read(c).tasks.first{it.domain=="광고"}
        val store=BizDatabase(c)
        val profile=store.saveBusiness(BizBusiness(name="외부 실행 시험 사업장"))
        val a=store.create(task,profile.id)
        val action=BizExternalAction("action-test",a.id,profile.id,"1234","campaign","template","pc","mobile","test-group")
        try{
            store.beginExternalAction(action)
            assertEquals(action,store.externalActions(a.id).single())
            assertTrue(runCatching{store.beginExternalAction(action.copy(id="duplicate"))}.isFailure)
            assertTrue(runCatching{store.remove(a.id)}.isFailure)
            val uncertain=store.finishExternalAction(action,BizNaverOutcome("uncertain"))
            assertEquals("uncertain",store.externalActions(a.id).single().status)
            val done=store.finishExternalAction(uncertain,BizNaverOutcome("matched_locked","grp1"))
            assertEquals("matched_locked",done.status)
            assertEquals("grp1",store.externalActions(a.id).single().remoteId)
        }finally{
            val pending=store.externalActions(a.id).firstOrNull{it.status in listOf("pending","uncertain")}
            if(pending!=null)store.finishExternalAction(pending,BizNaverOutcome("not_sent"))
            store.remove(a.id);store.removeBusiness(profile.id);store.close()
        }
    }
    @Test fun manualReceiptEncryptedPersistence(){
        val store=BizDatabase(compose.activity)
        val task=BizCatalog.read(compose.activity).task("B016")
        val profile=store.saveBusiness(BizBusiness(name="접수 증빙 시험 사업장"))
        val r=store.create(task,profile.id)
        try{
            val e=store.addEvidence(r.id,"test.pdf","증빙","receipt".byteInputStream())
            val ctx=BizContext(profile,listOf(e))
            val saved=BizReceipts.append(r,ctx,"접수 확인","공식 서비스","receipt-test-unique","2026-12-31",e.id)
            store.save(saved)
            val loaded=store.all().first{it.id==r.id}
            assertEquals("receipt-test-unique",loaded.receipts!!.single().receiptRef)
            store.readableDatabase.rawQuery("SELECT encrypted_record FROM cases WHERE id=?",arrayOf(r.id)).use{
                assertTrue(it.moveToFirst());assertFalse(it.getString(0).contains("receipt-test-unique"))
            }
            store.removeEvidence(r.id,e.id)
            assertEquals("연결 증빙 없음",BizReceipts.integrity(loaded.receipts!!.single(),loaded,store.evidence(r.id)))
        }finally{store.remove(r.id);store.removeBusiness(profile.id);store.close()}
    }
}
