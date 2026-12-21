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
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject

class SsaiStore(context: Context) {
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
        .getOrNull()?.takeIf{it.schema==1&&it.lines.isNotEmpty()}?:AppState()
    fun update(block:(AppState)->AppState) {
        val next=block(state)
        check(prefs.edit().putString("state",gson.toJson(next)).commit()){"저장 공간을 확인해 주세요."}
        state=next
    }
    fun reset()=update{AppState()}
}
data class Topic(val name:String,val photo:String,val icon:String,val prompts:List<String>)
data class Task(val topic:String,val icon:String,val name:String,val prompt:String,val follow:String)
data class SettingSection(val name:String,val description:String,val details:List<SettingDetail>)
data class CrewTemplate(val name:String,val work:String,val keywords:String,val kind:String,val photo:String)
data class Sector(val name:String,val templates:List<CrewTemplate>)
data class SettingDetail(val name:String,val items:List<String>,val description:String)
class Catalog(context: Context) {
    private val data=JsonParser.parseString(context.assets.open("catalog.json").bufferedReader().use{it.readText()}).asJsonObject
    val topics=data.getAsJsonArray("examples").map{ e->val a=e.asJsonArray;Topic(a[0].asString,a[1].asString,a[2].asString,a[3].asJsonArray.map{it.asString})}
    val sectors=data.getAsJsonArray("sectors").map{ e->val a=e.asJsonArray
        Sector(a[0].asString,a[3].asJsonArray.map{row->val t=row.asJsonArray;CrewTemplate(t[0].asString,t[1].asString,t[2].asString,a[2].asString,a[1].asString)})}
    val tasks=data.getAsJsonArray("tasks").map{ e->val a=e.asJsonArray;Task(a[0].asString,a[1].asString,a[2].asString,a[3].asString,a[4].asString)}
    val settings=data.getAsJsonArray("settings").map{ e->val a=e.asJsonArray;SettingSection(a[0].asString,a[1].asString,a[2].asJsonArray.map{r->val b=r.asJsonArray;SettingDetail(b[0].asString,b[1].asJsonArray.map{it.asString},b[2].asString)})}
}
val publicContacts=listOf(Contact("gangseo","서울 강서구청","02-2600-6114","https://www.gangseo.seoul.kr/index"),Contact("ewha","이대서울병원","1522-7000","https://seoul.eumc.ac.kr/guide/reservationInfo.do"))
val sampleProfiles=listOf(
    Profile(name="강남점 예약 AI",kind="매장",work="테이블 예약과 단체 방문 문의",hello="안녕하세요. 강남점 예약 AI입니다."),
    Profile(name="부산점 주문 AI",kind="매장",work="상품 주문과 배송 일정 문의"),
    Profile(name="주식 자료 AI",kind="주식",work="기업별 공시와 리서치 자료 안내"),
    Profile(name="보험 안내 AI",kind="보험",work="상품 약관과 서류 준비 안내"))
data class Quote(val name:String,val detail:String,val price:Int,val other:Double)
object Discovery {
    val sources=listOf("잡코리아","사람인","알바몬","알바천국","당근","고용24")
    private val jobs=listOf(
        Quote("마곡 문구점","강서구 · 09~12시 · 1.2km",14500,1.2),
        Quote("발산 베이커리","강서구 · 08~11시 · 0.6km",13500,.6),
        Quote("가양 물류센터","강서구 · 09~12시 · 2.8km",15500,2.8),
        Quote("화곡 꽃집","강서구 · 08~11시 · 0.4km",12000,.4),
        Quote("등촌 자료실","강서구 · 09~12시 · 1.7km",14000,1.7),
        Quote("공항동 마트","강서구 · 14~17시 · 1.1km",14200,1.1),
        Quote("상암 스튜디오","마포구 · 09~12시 · 3.2km",16000,3.2),
        Quote("마곡 카페","강서구 · 07~11시 · 1.8km",13000,1.8))
    fun rows(q:String):List<Quote>{
        return when {
            Regex("일할|구직|일자리|알바|채용|근무|취업|공고").containsMatchIn(q)->{
                val area=Regex("[가-힣]+구(?=에서|에|의|\\s|$)").find(q)?.value
                val wage=Regex("([\\d,]+)\\s*원").find(q)?.groupValues?.get(1)?.replace(",","")?.toIntOrNull()?:0
                jobs.filter{ (area==null||it.detail.contains(area))&&it.price>=wage&&(!q.contains("오전")||!it.detail.contains("14~"))&&(!q.contains("오후")||it.detail.contains("14~"))&&(!q.contains("3시간")||!it.detail.contains("07~")) }.sortedByDescending{it.price}
            }
            q.contains("헤드폰")->listOf(Quote("쿠팡","배송비 포함 · 1일",92000,1.0),Quote("네이버쇼핑","배송비 3,000원 포함 · 3일",90000,3.0),Quote("11번가","배송비 포함 · 2일",89500,2.0)).sortedBy{it.price}
            q.contains("원룸")->listOf(Quote("직방","보증금 1천만 원 · 도보 5분",700000,5.0),Quote("다방","보증금 1천만 원 · 도보 8분",670000,8.0),Quote("네이버 부동산","보증금 1천만 원 · 도보 3분",750000,3.0)).sortedBy{it.price}
            Regex("택시|공항까지").containsMatchIn(q)->listOf(Quote("카카오 T","4분 후 예상",17300,4.0),Quote("일반 콜택시","8분 후 예상",16500,8.0),Quote("택시 승강장","6분 후 예상",17000,6.0)).sortedBy{it.price}
            Regex("치킨|배달|피자").containsMatchIn(q)->listOf(Quote("배달의민족","배달비 및 할인 포함 · 30분",19000,30.0),Quote("요기요","배달비 및 할인 포함 · 42분",17900,42.0),Quote("쿠팡이츠","배달비 포함 · 26분",20200,26.0)).sortedBy{it.price}
            Regex("식당|단체석|맛집|회식|저녁 예약|식사|레스토랑").containsMatchIn(q)->{
                val count=Academy.parse(q).count
                listOf(Quote("강남점 · 한식","8인석 · 룸",24000,8.0),Quote("푸른정원 · 양식","4인석 · 일반석",19000,4.0),Quote("가온채 · 한정식","12인석 · 단체석",28000,12.0)).filter{it.other>=count}.sortedBy{it.price}
            }
            else->emptyList()
        }
    }
    fun localReply(q:String):String {
        val c=publicContacts.firstOrNull{q.contains(it.name)||q.contains(it.name.removePrefix("서울 "))}
        if(c!=null)return "${c.name}의 공개 안내 전화번호는 ${c.number}입니다. 공식 사이트에서 다시 확인하실 수 있습니다."
        if(rows(q).isNotEmpty())return "아래에는 원본 SSAI의 오프라인 비교 예시가 있습니다. 실시간 조회 결과가 아니며, 실제 요청은 실행되지 않습니다."
        return "요청을 저장했습니다. 실제 AI 답변은 설정에서 AI 서버를 연결한 후 이용할 수 있습니다. 지금은 기기 내 체험 모드입니다."
    }
}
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

/** Configurable HTTPS backend. No bundled key, no automatic sending on page open. */
class SseChatBackend(private val endpoint:String) {
    fun reply(turns:List<Turn>,photoData:String?=null):Flow<String> = flow {
        require(URL(endpoint).protocol=="https"){"HTTPS 서버 주소를 입력해 주세요."}
        val connection=URL(endpoint).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects=false
        try {
            connection.requestMethod="POST";connection.doOutput=true;connection.connectTimeout=15000;connection.readTimeout=45000
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Accept","text/event-stream")
            val messages=JSONArray()
            turns.forEachIndexed{idx,turn->
                val content:Any=if(photoData!=null&&idx==turns.lastIndex&&turn.role=="user") JSONArray().put(JSONObject().put("type","text").put("text",turn.text)).put(JSONObject().put("type","image_url").put("image_url",JSONObject().put("url",photoData))) else turn.text
                messages.put(JSONObject().put("role",turn.role).put("content",content))
            }
            connection.outputStream.use{it.write(JSONObject().put("messages",messages).toString().toByteArray())}
            if(connection.responseCode !in 200..299)throw IOException("서버 요청 실패 (HTTP ${connection.responseCode})")
            var done=false
            connection.inputStream.bufferedReader().useLines{lines->
                for(line in lines){
                    if(!line.startsWith("data:"))continue
                    val raw=line.removePrefix("data:").trim()
                    if(raw=="[DONE]"){done=true;break}
                    val frame=runCatching{JSONObject(raw)}.getOrNull()?:continue
                    if(frame.has("error"))throw IOException("AI 서버에서 응답 오류가 발생했습니다.")
                    if(frame.optBoolean("done")){done=true;break}
                    val delta=frame.optString("delta").ifEmpty { frame.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.optString("content").orEmpty() }
                    if(delta.isNotEmpty())emit(delta)
                }
            }
            if(!done)throw IOException("응답 스트림이 완료되지 않았습니다.")
        }finally{connection.disconnect()}
    }.flowOn(Dispatchers.IO)
}
