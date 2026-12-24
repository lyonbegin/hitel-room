package com.hitel.ssai

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.IOException

class SsaiStore private constructor(private val context: Context) {
    companion object {
        @Volatile private var shared:SsaiStore?=null
        /** The screens and the call service must see and change the same state. */
        fun get(context:Context)=shared?:synchronized(this){shared?:SsaiStore(context.applicationContext).also{shared=it}}
    }
    /** Reads what is on disk again; earlier updates are already visible there. */
    fun reload(){state=load()}
    private val prefs=context.getSharedPreferences("ssai-native-v1",Context.MODE_PRIVATE)
    private val gson=Gson()
    var state by mutableStateOf(load()); private set
    private fun load()= runCatching {
        val raw=prefs.getString("state",null) ?: return@runCatching null
        val tree=JsonParser.parseString(raw).asJsonObject
        tree.getAsJsonArray("chats")?.forEach { item->
            val chat=item.asJsonObject
            if(!chat.has("choice"))chat.addProperty("choice","")
            if(!chat.has("choiceStatus"))chat.addProperty("choiceStatus","")
        }
        gson.fromJson(tree,AppState::class.java)
    }
        .getOrNull()?.takeIf{it.schema==1&&it.lines.isNotEmpty()}.let{old->
            if(old==null||old.migrated>=Move.now)return@let old?:Move.up(AppState())
            // What version 0.7 wrote stays on the phone as it was.
            val next=Move.up(old)
            prefs.edit().putString("before-0.8",prefs.getString("state",null)).putString("state",gson.toJson(next)).apply()
            // Its switch for the whole line is gone: a line that was off must not begin to answer.
            if((old.lines.firstOrNull{it.id=="mobile"}?:old.lines.first()).enabled.not())CallPrefs.setLive(context,false)
            next
        }
    fun update(block:(AppState)->AppState) {
        val next=block(state)
        // apply() keeps the disk write off the main thread; readers see the new value at once.
        prefs.edit().putString("state",gson.toJson(next)).apply()
        state=next
    }
    /** Everything the app keeps about the shop, for the owner to save elsewhere. Keys are not part of it. */
    fun export():String=com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(state)
    fun reset(){CallCenter.setLive(context,false);update{Move.up(AppState())};java.io.File(context.filesDir,"ssai-photos").deleteRecursively()}
}
data class Topic(val name:String,val photo:String,val icon:String,val prompts:List<String>)
data class Task(val topic:String,val icon:String,val name:String,val prompt:String,val follow:String)
data class CrewTemplate(val name:String,val work:String,val keywords:String,val kind:String,val photo:String)
data class Sector(val name:String,val templates:List<CrewTemplate>)
class Catalog(context: Context) {
    private val data=JsonParser.parseString(context.assets.open("catalog.json").bufferedReader().use{it.readText()}).asJsonObject
    val topics=data.getAsJsonArray("examples").map{ e->val a=e.asJsonArray;Topic(a[0].asString,a[1].asString,a[2].asString,a[3].asJsonArray.map{it.asString})}
    val sectors=data.getAsJsonArray("sectors").map{ e->val a=e.asJsonArray
        Sector(a[0].asString,a[3].asJsonArray.map{row->val t=row.asJsonArray;CrewTemplate(t[0].asString,t[1].asString,t[2].asString,a[2].asString,a[1].asString)})}
    val tasks=data.getAsJsonArray("tasks").map{ e->val a=e.asJsonArray;Task(a[0].asString,a[1].asString,a[2].asString,a[3].asString,a[4].asString)}
}
val publicContacts=listOf(Contact("gangseo","서울 강서구청","02-2600-6114","https://www.gangseo.seoul.kr/index"),Contact("ewha","이대서울병원","1522-7000","https://seoul.eumc.ac.kr/guide/reservationInfo.do"))
val sampleProfiles=listOf(
    Profile(name="강남점 예약 AI",kind="매장",work="테이블 예약과 단체 방문 문의",hello="안녕하세요. 강남점 예약 AI입니다."),
    Profile(name="부산점 주문 AI",kind="매장",work="상품 주문과 배송 일정 문의"),
    Profile(name="주식 자료 AI",kind="주식",work="기업별 공시와 리서치 자료 안내"),
    Profile(name="보험 안내 AI",kind="보험",work="상품 약관과 서류 준비 안내"))
fun extractDocument(context:Context,uri:Uri,title:String):Document {
    val resolver=context.contentResolver
    val mime=resolver.getType(uri).orEmpty()
    val bytes=resolver.openInputStream(uri)?.use{val out=java.io.ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(out.size()<=10*1024*1024){val n=it.read(buffer);if(n<0)break;out.write(buffer,0,n)}
        out.toByteArray()}?:throw IOException("파일을 읽을 수 없습니다.")
    require(bytes.size<=10*1024*1024){"10MB 이하 파일만 지원합니다."}
    val isPdf=mime=="application/pdf"||bytes.take(4).toByteArray().decodeToString()=="%PDF"
    val parts=if(isPdf){
        PDFBoxResourceLoader.init(context)
        PDDocument.load(bytes).use{pdf->
            require(pdf.numberOfPages<=80){"80쪽 이하 PDF만 지원합니다."}
            val stripper=PDFTextStripper()
            (1..pdf.numberOfPages).flatMap{page->
                stripper.startPage=page;stripper.endPage=page
                val text=stripper.getText(pdf).trim()
                (if(text.isBlank())listOf("[추출 불가]")else text.lines().filter{it.isNotBlank()}).map{Part(it,page)}
            }
        }
    }else bytes.decodeToString().lines().filter{it.isNotBlank()}.map{Part(it)}
    require(parts.isNotEmpty()&&parts.any{it.text!="[추출 불가]"}){"본문을 추출하지 못했습니다. 스캔본은 OCR 후 등록해 주세요."}
    require(parts.sumOf{it.text.length}<=120000){"12만 자 이하로 나누어 등록해 주세요."}
    return Document(title=title,parts=parts,format=if(isPdf)"PDF" else "텍스트")
}
