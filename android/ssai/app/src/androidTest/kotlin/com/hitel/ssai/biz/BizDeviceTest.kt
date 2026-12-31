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
        compose.onNodeWithTag("업무 검색").performTextInput("부가세 직접")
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
}
