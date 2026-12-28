package com.hitel.ssai

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentProviderOperation
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/*
 * Contacts, text messages and calls: what every Android phone can do by itself. The chat AI calls these as functions.
 * No screen is opened, nothing is pressed and no model on the phone is needed. They only say what they found or did;
 * where to look and what to do next is for the chat AI to decide.
 */

/** What the functions are called, how the answers look and how names are compared. No phone is needed to test it. */
object BasicTool {
    const val FIND="contacts_find";const val ADD="contacts_add";const val SEND="sms_send";const val READ="sms_read";const val CALL="phone_call";const val PLACE="place_find"
    val names=listOf(FIND,ADD,SEND,READ,CALL,PLACE)
    data class Person(val name:String,val number:String,val from:String="연락처")
    data class Text(val at:Long,val number:String,val mine:Boolean,val body:String,val unread:Boolean=false)
    private fun tool(name:String,what:String,need:List<String>,vararg args:Pair<String,Map<String,Any>>):Map<String,Any> =mapOf("type" to "function","name" to name,"strict" to false,"description" to what,
        "parameters" to mapOf("type" to "object","required" to need,"properties" to mapOf(*args)))
    private fun s(what:String)=mapOf<String,Any>("type" to "string","description" to what)
    val definitions=listOf(
        tool(FIND,"휴대폰 연락처에서 이름이나 전화번호로 사람을 찾습니다. 비슷한 이름도 함께 돌려줍니다.",emptyList(),"name" to s("찾을 이름"),"number" to s("누구 번호인지 알고 싶은 전화번호")),
        tool(ADD,"휴대폰 연락처에 사람을 저장합니다.",listOf("name","number"),"name" to s("이름"),"number" to s("전화번호")),
        tool(SEND,"문자메시지(SMS)를 바로 보냅니다. 카카오톡이 아닙니다.",listOf("number","text"),"number" to s("받는 전화번호"),"text" to s("보낼 글"),"name" to s("받는 사람 이름")),
        tool(READ,"주고받은 문자메시지를 최근 것부터 읽습니다.",emptyList(),"name" to s("이 사람과 주고받은 것만"),"number" to s("이 번호와 주고받은 것만"),"unread" to mapOf("type" to "boolean","description" to "안 읽은 것만"),"count" to mapOf("type" to "integer","description" to "몇 개까지. 기본 10, 최대 30")),
        tool(CALL,"주인이 직접 통화하도록 바로 전화를 겁니다.",listOf("number"),"number" to s("전화번호"),"name" to s("상대 이름")),
        tool(PLACE,"장소 이름이나 주소가 어디인지 찾습니다. 이름을 비우면 지금 있는 곳의 주소를 알려 줍니다.",emptyList(),"name" to s("장소 이름이나 주소. 지금 있는 곳이면 비움")))
    val intro="\n\n이 휴대폰의 연락처, 문자, 전화, 위치는 "+names.joinToString(", ")+" 함수로 바로 씁니다.\n"+
        "- 주인에게 묻기 전에 휴대폰에서 알아낼 수 있는 것인지 먼저 생각하세요. 카카오톡, 연락처, 문자 가운데 어디를 어떤 순서로 볼지, 결과를 보고 다음에 무엇을 할지는 스스로 정합니다. 함수는 여러 번 이어서 불러도 됩니다.\n"+
        "- 부탁받은 일은 되묻지 말고 하세요. 부탁하지 않은 일이 새로 필요해지면(예: 친구 추가, 연락처 저장, 다른 방법으로 보내기) 알아낸 것을 말하고 할지 한 번 물어보세요. 이미 들은 이름, 번호, 글은 다시 묻지 않습니다.\n"+
        "- 같은 이름이 여럿이거나 비슷한 이름뿐이면 누구인지 물어보세요. 번호를 지어내지 마세요.\n"+
        "- 주인이 직접 통화할 전화는 "+CALL+"입니다. 대신 전화해서 물어봐 달라는 부탁은 //CALL 줄로 제안합니다.\n"+
        "- status가 '허락 필요'면 휴대폰에서 허용을 눌러야 한다고 말합니다. 문자가 '확인 안 됨'이면 두 번 갈 수 있으니 다시 보내지 말고 그대로 말합니다."
    fun args(raw:String):Map<String,String>? = runCatching{JsonParser.parseString(raw.ifBlank{"{}"}).asJsonObject.entrySet().filter{it.value.isJsonPrimitive}.associate{it.key to it.value.asString.trim()}}.getOrNull()
    /** Those with exactly this name first; when there is none, those that look like it. */
    fun match(all:List<Person>,name:String):Pair<List<Person>,List<Person>> {
        val q=AppTalk.squash(name)
        if(q.isEmpty())return emptyList<Person>() to emptyList()
        val same=all.filter{AppTalk.squash(it.name)==q}.distinctBy{it.name to PhoneTool.number(it.number)}
        val like=all.filter{val n=AppTalk.squash(it.name);n!=q&&n.length>1&&(q in n||n in q)}.distinctBy{it.name to PhoneTool.number(it.number)}
        return same.take(10) to like.take(8)
    }
    /** The last eight digits: 010-1234-5678 and +82 10 1234 5678 are the same phone. Short numbers have to be equal. */
    fun sameNumber(a:String,b:String):Boolean{val x=PhoneTool.number(a);val y=PhoneTool.number(b);return x.isNotEmpty()&&(x==y||x.length>=9&&y.length>=9&&x.takeLast(8)==y.takeLast(8))}
    fun pretty(n:String)=CallTalk.pretty(PhoneTool.number(n).ifEmpty{n})
    fun output(status:String,vararg more:Pair<String,Any?>):String=Gson().toJson(linkedMapOf<String,Any?>("status" to status)+more.filter{it.second!=null&&it.second!=""&&it.second!=emptyList<Any>()})
    fun people(all:List<Person>)=all.map{mapOf("name" to it.name,"number" to pretty(it.number))+(if(it.from=="연락처")emptyMap() else mapOf("from" to it.from))}
    fun texts(all:List<Text>,who:(String)->String)=all.map{t->mapOf("at" to SimpleDateFormat("M월 d일 HH:mm",Locale.KOREAN).format(Date(t.at)),(if(t.mine)"to" else "from") to who(t.number).ifEmpty{pretty(t.number)},"text" to t.body.take(500))+(if(t.unread)mapOf("unread" to true) else emptyMap())}
    fun status(out:String)=runCatching{JsonParser.parseString(out).asJsonObject.get("status").asString}.getOrDefault("")
    /** In plain words, for when the chat AI could not be reached any more to say it itself. */
    fun told(name:String,out:String):String {
        val o=runCatching{JsonParser.parseString(out).asJsonObject}.getOrNull()?:return "결과를 읽지 못했어요."
        fun w(k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
        fun rows(k:String)=o.getAsJsonArray(k)?.map{it.asJsonObject}.orEmpty()
        val done=w("status")=="됨"
        return when{
            !done->w("why").ifEmpty{w("how")}.ifEmpty{w("status")}
            name==SEND->w("to")+"에 문자를 보냈어요.";name==CALL->w("to")+"에 전화를 걸었어요."
            name==READ->rows("texts").joinToString("\n"){x->(x.get("from")?:x.get("to"))?.asString.orEmpty()+": "+x.get("text")?.asString.orEmpty()}
            name==PLACE->rows("places").joinToString("\n"){x->listOfNotNull(x.get("name")?.asString,x.get("address")?.asString).joinToString(" · ")}
            else->rows("people").joinToString("\n"){x->x.get("name").asString+" "+x.get("number").asString}
        }
    }
}

object PhoneBasics {
    /** Set while the app is on the screen: only then can Android ask the owner. */
    @Volatile var asker:((Array<String>)->Unit)?=null
    @Volatile private var waiting:CompletableDeferred<Unit>?=null
    fun answered(){waiting?.complete(Unit)}
    private fun has(c:Context,p:String)=ContextCompat.checkSelfPermission(c,p)==PackageManager.PERMISSION_GRANTED
    private suspend fun allowed(c:Context,vararg p:String):Boolean {
        val left=p.filterNot{has(c,it)}
        if(left.isEmpty())return true
        val ask=asker?:return false
        val d=CompletableDeferred<Unit>();waiting=d
        withContext(Dispatchers.Main){runCatching{ask(left.toTypedArray())}.onFailure{d.complete(Unit)}}
        withTimeoutOrNull(90_000){d.await()}
        return p.all{has(c,it)}
    }
    /** Android lets the owner give only the rough position. That is enough to go on. */
    internal suspend fun allowedAny(c:Context,vararg p:String):Boolean{if(p.none{has(c,it)})allowed(c,*p);return p.any{has(c,it)}}
    private suspend fun place(c:Context,name:String):String=try{
        val all=if(name.isBlank()||PlaceTalk.isHere(name))listOf(Places.here(c)) else PlaceTalk.apart(Places.search(c,name))
        if(all.isEmpty())BasicTool.output("없음","why" to "‘$name’을(를) 찾지 못했습니다. 주소나 더 정확한 이름이 필요합니다.") else BasicTool.output("됨","places" to all.take(5).map{mapOf("name" to it.name,"address" to it.address).filterValues{v->v.isNotBlank()}})
    }catch(e:Places.Problem){if(e.permission)refused("위치") else BasicTool.output("못 함","why" to e.say)}
    private fun refused(what:String)=BasicTool.output("허락 필요","need" to what,"how" to "휴대폰 설정 › 애플리케이션 › SSAI › 권한에서 $what 허용")
    /** Numbers that were found here may be called for the owner, just like the ones they said themselves. */
    private val found=LinkedHashMap<String,Contact>()
    @Synchronized fun known():List<Contact> =found.values.toList()
    @Synchronized private fun remember(all:List<BasicTool.Person>){all.forEach{found[PhoneTool.number(it.number)]=Contact(name=it.name,number=it.number)};while(found.size>200)found.remove(found.keys.first())}

    suspend fun run(c:Context,name:String,arguments:String):String {
        val log=runCatching{RunLogs.open(c,"폰기능")}.getOrNull();val began=System.currentTimeMillis()
        log?.put("시작 시각",RunLog.clock(began));log?.put("OpenAI의 요청",mapOf("함수" to name,"값" to arguments.take(3000)))
        val a=BasicTool.args(arguments)
        val out=try{
            if(a==null)BasicTool.output("못 함","why" to "값을 읽지 못했습니다.") else withContext(Dispatchers.IO){when(name){
                BasicTool.FIND->find(c,a["name"].orEmpty(),a["number"].orEmpty());BasicTool.ADD->add(c,a["name"].orEmpty(),a["number"].orEmpty())
                BasicTool.SEND->send(c,a["number"].orEmpty(),a["text"].orEmpty());BasicTool.READ->read(c,a["name"].orEmpty(),a["number"].orEmpty(),a["unread"]=="true",(a["count"]?.toIntOrNull()?:10).coerceIn(1,30))
                BasicTool.CALL->call(c,a["number"].orEmpty());BasicTool.PLACE->place(c,a["name"].orEmpty());else->BasicTool.output("못 함","why" to "없는 함수입니다.")}}
        }catch(e:CancellationException){log?.end("취소됨",name,"끝나기 전에 새 말을 하거나 대화를 닫았어요.");throw e}
        catch(e:Exception){Log.w("PhoneBasics",name,e);log?.put("오류",e.stackTraceToString().take(4000));BasicTool.output("못 함","why" to (e.message?:e.javaClass.simpleName).take(300))}
        val status=BasicTool.status(out)
        log?.put("OpenAI에 돌려준 값",out.take(4000));log?.put("ms",System.currentTimeMillis()-began)
        log?.end(status,if(status in listOf("됨","없음"))"" else name,if(status in listOf("됨","없음"))"" else out.take(400))
        return out
    }
    private fun people(c:Context):List<BasicTool.Person> {
        val out=mutableListOf<BasicTool.Person>()
        val p=ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        c.contentResolver.query(p,arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER),null,null,null)?.use{q->while(q.moveToNext())out.add(BasicTool.Person(q.getString(0).orEmpty(),q.getString(1).orEmpty()))}
        return out.filter{it.number.isNotBlank()}
    }
    /** The contacts kept in SSAI itself, and the public offices it knows. */
    private fun kept(c:Context)=SsaiDialogue.contacts(SsaiStore.get(c).state).map{BasicTool.Person(it.name,it.number,"SSAI에 저장된 곳")}
    private suspend fun find(c:Context,name:String,number:String):String {
        if(name.isBlank()&&number.isBlank())return BasicTool.output("못 함","why" to "이름이나 전화번호가 필요합니다.")
        val may=allowed(c,Manifest.permission.READ_CONTACTS)
        val mine=if(may)people(c) else emptyList();val all=mine+kept(c)
        if(name.isBlank()){
            val who=all.filter{BasicTool.sameNumber(it.number,number)}.distinctBy{it.name}
            return if(who.isNotEmpty())BasicTool.output("됨","people" to BasicTool.people(who)) else if(!may)refused("연락처") else BasicTool.output("없음","why" to "연락처에 없는 번호입니다.")
        }
        val (same,like)=BasicTool.match(all,name);remember(same+like)
        return when{
            same.isNotEmpty()->BasicTool.output("됨","people" to BasicTool.people(same),"similar" to BasicTool.people(like))
            !may->refused("연락처")
            else->BasicTool.output("없음","why" to "연락처 ${mine.distinctBy{it.name}.size}명 가운데 ‘$name’이(가) 없습니다.","similar" to BasicTool.people(like))
        }
    }
    private suspend fun add(c:Context,name:String,number:String):String {
        val n=PhoneTool.number(number)
        if(name.isBlank()||n.length<3)return BasicTool.output("못 함","why" to "이름과 전화번호가 모두 필요합니다.")
        if(!allowed(c,Manifest.permission.READ_CONTACTS,Manifest.permission.WRITE_CONTACTS))return refused("연락처")
        people(c).firstOrNull{BasicTool.sameNumber(it.number,n)}?.let{return BasicTool.output("됨","note" to "이미 저장된 번호입니다.","people" to BasicTool.people(listOf(it)))}
        val raw=ContactsContract.RawContacts.CONTENT_URI;val data=ContactsContract.Data.CONTENT_URI
        val ops=arrayListOf(ContentProviderOperation.newInsert(raw).withValue(ContactsContract.RawContacts.ACCOUNT_TYPE,null).withValue(ContactsContract.RawContacts.ACCOUNT_NAME,null).build(),
            ContentProviderOperation.newInsert(data).withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID,0).withValue(ContactsContract.Data.MIMETYPE,ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,name).build(),
            ContentProviderOperation.newInsert(data).withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID,0).withValue(ContactsContract.Data.MIMETYPE,ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER,n).withValue(ContactsContract.CommonDataKinds.Phone.TYPE,ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE).build())
        c.contentResolver.applyBatch(ContactsContract.AUTHORITY,ops)
        // Read back: only what is really there counts.
        val now=people(c).filter{BasicTool.sameNumber(it.number,n)};remember(now)
        return if(now.isEmpty())BasicTool.output("못 함","why" to "저장했지만 연락처에서 보이지 않습니다.") else BasicTool.output("됨","people" to BasicTool.people(now))
    }
    private fun noSim(c:Context)=c.getSystemService(android.telephony.TelephonyManager::class.java)?.simState==android.telephony.TelephonyManager.SIM_STATE_ABSENT
    private suspend fun send(c:Context,number:String,text:String):String {
        val n=PhoneTool.number(number)
        if(n.length<3||text.isBlank())return BasicTool.output("못 함","why" to "전화번호와 보낼 글이 모두 필요합니다.")
        if(noSim(c))return BasicTool.output("못 함","why" to "이 휴대폰에 유심이 없어 문자를 보낼 수 없습니다.")
        if(!allowed(c,Manifest.permission.SEND_SMS))return refused("SMS")
        val action="com.hitel.ssai.TEXT_SENT."+System.nanoTime();val d=CompletableDeferred<Int>()
        val heard=object:BroadcastReceiver(){override fun onReceive(x:Context,i:Intent){d.complete(resultCode)}}
        ContextCompat.registerReceiver(c,heard,IntentFilter(action),ContextCompat.RECEIVER_NOT_EXPORTED)
        try{
            @Suppress("DEPRECATION") val sms=if(Build.VERSION.SDK_INT>=31)c.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            val parts=sms.divideMessage(text)
            val last=PendingIntent.getBroadcast(c,82,Intent(action).setPackage(c.packageName),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
            sms.sendMultipartTextMessage(n,null,parts,ArrayList<PendingIntent?>(parts.size).apply{repeat(parts.size){add(if(it==parts.size-1)last else null)}},null)
            return when(val r=withTimeoutOrNull(40_000){d.await()}){
                Activity.RESULT_OK->BasicTool.output("됨","to" to BasicTool.pretty(n),"text" to text)
                null->BasicTool.output("확인 안 됨","why" to "보냈지만 통신사의 확인을 받지 못했습니다.","to" to BasicTool.pretty(n))
                else->BasicTool.output("못 함","why" to when(r){SmsManager.RESULT_ERROR_NO_SERVICE->"통신이 되지 않는 곳입니다.";SmsManager.RESULT_ERROR_RADIO_OFF->"비행기 모드이거나 통신이 꺼져 있습니다.";else->"문자를 보내지 못했습니다. (코드 $r)"})
            }
        }finally{runCatching{c.unregisterReceiver(heard)}}
    }
    private suspend fun read(c:Context,name:String,number:String,unread:Boolean,count:Int):String {
        if(!allowed(c,Manifest.permission.READ_SMS))return refused("SMS")
        val book=if(allowed(c,Manifest.permission.READ_CONTACTS))people(c) else emptyList()
        var only=listOf(number).filter{it.isNotBlank()}
        if(only.isEmpty()&&name.isNotBlank()){
            val (same,like)=BasicTool.match(book+kept(c),name)
            if(same.isEmpty())return BasicTool.output("없음","why" to "연락처에서 ‘$name’의 번호를 찾지 못했습니다.","similar" to BasicTool.people(like))
            only=same.map{it.number}
        }
        val out=mutableListOf<BasicTool.Text>()
        c.contentResolver.query(Uri.parse("content://sms"),arrayOf("date","address","type","body","read"),if(unread)"type=1 AND read=0" else "type IN (1,2)",null,"date DESC")?.use{q->
            while(q.moveToNext()&&out.size<count){
                val who=q.getString(1).orEmpty()
                if(only.isEmpty()||only.any{BasicTool.sameNumber(it,who)})out.add(BasicTool.Text(q.getLong(0),who,q.getInt(2)==2,q.getString(3).orEmpty(),q.getInt(2)==1&&q.getInt(4)==0))
            }
        }
        return if(out.isEmpty())BasicTool.output("없음","why" to (if(unread)"안 읽은 문자가 없습니다." else "문자가 없습니다."))
            else BasicTool.output("됨","texts" to BasicTool.texts(out){n->book.firstOrNull{BasicTool.sameNumber(it.number,n)}?.name.orEmpty()})
    }
    private suspend fun call(c:Context,number:String):String {
        val n=PhoneTool.number(number)
        if(n.length<3)return BasicTool.output("못 함","why" to "전화번호가 필요합니다.")
        if(noSim(c))return BasicTool.output("못 함","why" to "이 휴대폰에 유심이 없어 전화를 걸 수 없습니다.")
        if(!allowed(c,Manifest.permission.CALL_PHONE))return refused("전화")
        val t=c.getSystemService(TelecomManager::class.java)?:return BasicTool.output("못 함","why" to "이 기기는 전화를 걸 수 없습니다.")
        withContext(Dispatchers.Main){t.placeCall(Uri.fromParts("tel",n,null),Bundle())}
        return BasicTool.output("됨","note" to "전화를 걸기 시작했습니다. 상대가 받았는지는 모릅니다.","to" to BasicTool.pretty(n))
    }
}
