package com.hitel.ssai

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson

/*
 * What apps ask again and again when somebody signs up: name, date of birth, phone company, number, email.
 * It is asked for once, in the conversation, and shown once to be confirmed. After that the guide fills it in.
 * The answers are taken on the phone. The chat AI is told only which of them are there.
 */
data class MyInfo(val name:String="",
    /** Six digits, and the first digit after the dash, which tells the century and the sex. */
    val birth:String="",val back:String="",
    val carrier:String="",val phone:String="",val email:String="",
    /** The owner has seen it on the screen and said that it is right. Asked for once. */
    val confirmed:Boolean=false,
    /** The questions have been asked, so signing up does not start with them again. */
    val asked:Boolean=false) {
    enum class Item(val ko:String,val en:String){NAME("이름","Name"),BIRTH("생년월일과 성별","Date of birth and sex"),CARRIER("통신사","Phone company"),PHONE("휴대폰 번호","Mobile number"),EMAIL("이메일","Email")}
    fun of(i:Item)=when(i){Item.NAME->name;Item.BIRTH->if(birth.isEmpty())"" else "$birth-$back";Item.CARRIER->carrier;Item.PHONE->phone;Item.EMAIL->email}
    fun with(i:Item,v:String)=when(i){Item.NAME->copy(name=v);Item.BIRTH->copy(birth=v.substringBefore('-'),back=v.substringAfter('-',""));Item.CARRIER->copy(carrier=v);Item.PHONE->copy(phone=v);Item.EMAIL->copy(email=v)}
    val missing get()=Item.entries.filter{of(it).isEmpty()}
    val empty get()=missing.size==Item.entries.size
    val century get()=if(back in listOf("3","4","7","8"))"20" else "19"
    val birth8 get()=if(birth.isEmpty())"" else century+birth
    val man get()=back in listOf("1","3","5","7")
    /** For the eyes: what is stored, written the usual way. */
    fun shown(i:Item)=when(i){
        Item.PHONE->phone.replace(Regex("^(\\d{3})(\\d{3,4})(\\d{4})$"),"$1-$2-$3")
        Item.BIRTH->if(birth.isEmpty())"" else "${century}${birth.take(2)}년 ${birth.substring(2,4).toInt()}월 ${birth.takeLast(2).toInt()}일 · "+(if(man)"남자" else "여자")+" ($birth-$back)"
        else->of(i)
    }
    companion object {
        val carriers=listOf("SKT","KT","LG U+","SKT 알뜰폰","KT 알뜰폰","LG U+ 알뜰폰")
        /** What somebody wrote or said, as it is stored; null when it is not that kind of thing. */
        fun read(i:Item,raw:String):String? {
            val s=raw.trim().trim('.','!',' ')
            return when(i){
                Item.NAME->s.replace(Regex("^(제|내|저의)? ?(이름은|성명은) ?|^(저는|나는) ?"),"").replace(Regex("(입니다|이에요|예요|이야|이요|라고 (해|합니다|해요))$"),"").trim()
                    .takeIf{it.length in 2..40&&it.all{c->c.isLetter()||c in " .-'"}}
                Item.BIRTH->birthday(s)
                Item.CARRIER->carrier(s)
                Item.PHONE->s.filter{it.isDigit()}.let{if(it.startsWith("82"))"0"+it.drop(2).trimStart('0') else it}.takeIf{Regex("01[016789]\\d{7,8}").matches(it)}
                Item.EMAIL->Regex("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+").find(s)?.value
            }
        }
        private val ends=Regex("(입니다|이에요|예요|이라고 ?해요|라고 ?해요|이고요?|이구요|이요|이야)$")
        private val notNames=listOf("이름","성명","생년","생일","통신","알뜰","휴대","핸드","전화","번호","이메일","메일","남자","여자","남성","여성","외국","내국","그리고","주민","제","저는","나는","네","맞아","확인","없","모르","몰라","나중","건너","패스","그만","취소","입니다","이에요","예요","바꿔","고쳐","수정","가입")
        private fun nameIn(s:String):String? {
            Regex("(?:이름은|이름이|이름|성명은|성명|name is|name)\\s*[:：]?\\s*([가-힣]{2,12}|[A-Za-z][A-Za-z .'-]{1,38})",RegexOption.IGNORE_CASE).find(s)?.groupValues?.get(1)?.trim()?.replace(ends,"")
                ?.takeIf{n->n.length>=2&&notNames.none{n.startsWith(it)}}?.let{return it}
            s.split(Regex("[,\\n/·]")).map{it.trim()}.firstOrNull{Regex("[A-Za-z][A-Za-z .'-]{1,38}").matches(it)&&it.lowercase() !in listOf("yes","ok","okay","no","skip","none","male","female","later")}?.let{return it}
            return s.split(Regex("[\\s,/·]+")).map{it.trim('.','!').replace(ends,"")}.firstOrNull{w->Regex("[가-힣]{2,5}").matches(w)&&notNames.none{w.startsWith(it)}}
        }
        /** Everything that is in one sentence, in any order: "김형남 900101-1 KT 010-…". A name only counts when it was asked for, called one, or came with other things. */
        fun all(raw:String,asked:Item?):Map<Item,String> {
            val out=linkedMapOf<Item,String>();var s=raw
            fun take(i:Item,r:String,more:String=""){
                if(i in out)return
                val m=Regex(r,RegexOption.IGNORE_CASE).find(s)?:return
                read(i,m.value+more)?.let{out[i]=it;s=s.replaceRange(m.range," , ")}
            }
            take(Item.EMAIL,"[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")
            take(Item.PHONE,"(?<!\\d)(\\+?82[- ]?0?|0)1[016789][- .]?\\d{3,4}[- .]?\\d{4}(?!\\d)")
            val sex=if(Regex("여자|여성|female|woman",RegexOption.IGNORE_CASE).containsMatchIn(s))" 여자" else if(Regex("남자|남성|(^|[^a-z])(male|man)",RegexOption.IGNORE_CASE).containsMatchIn(s))" 남자" else ""
            take(Item.BIRTH,"(?<!\\d)\\d{6} ?-? ?[1-8]([\\d*]{6})?(?!\\d)")
            take(Item.BIRTH,"((19|20)?\\d{2}) ?[년./-] ?\\d{1,2} ?[월./-] ?\\d{1,2} ?일?[ ,]*([남여](?![가-힣]))?",sex)
            take(Item.BIRTH,"(?<!\\d)((19|20)\\d{6}|\\d{6})(?!\\d)[ ,]*([남여](?![가-힣]))?",sex)
            take(Item.CARRIER,"(?<![a-z가-힣])((SKT|SK ?텔레콤|에스케이티|KT|케이티|LG ?U\\+?|LG ?유플러스|엘지 ?유플러스|유플러스|엘지|LG|U\\+)( ?알뜰폰?)?|알뜰폰? ?(SKT|KT|LG ?U\\+?))")
            if(asked==Item.CARRIER&&Item.CARRIER !in out)carrier(raw)?.let{out[Item.CARRIER]=it}
            if(asked==Item.NAME||out.isNotEmpty()||Regex("이름|성명|name",RegexOption.IGNORE_CASE).containsMatchIn(s))nameIn(s)?.let{out[Item.NAME]=it}
            return out
        }
        private fun day(six:String)=six.length==6&&six.substring(2,4).toInt() in 1..12&&six.takeLast(2).toInt() in 1..31
        private fun birthday(s:String):String? {
            val written=Regex("((?:19|20)?\\d{2}) ?[년./-] ?(\\d{1,2}) ?[월./-] ?(\\d{1,2})").find(s)
            val d=written?.let{it.groupValues[1]+it.groupValues[2].padStart(2,'0')+it.groupValues[3].padStart(2,'0')}?:s.filter{it.isDigit()}
            val man=Regex("남자|남성|(^|[\\s,(\\d일])남($|[\\s,).])|(^|[^a-z])(male|man|m)([^a-z]|$)",RegexOption.IGNORE_CASE).containsMatchIn(s);val woman=Regex("여자|여성|(^|[\\s,(\\d일])여($|[\\s,).])|female|woman|(^|[^a-z])f([^a-z]|$)",RegexOption.IGNORE_CASE).containsMatchIn(s)
            fun digit(old:Boolean)=if(man==woman)null else (if(old)(if(man)"1" else "2") else if(man)"3" else "4")
            // 900101-1; whatever follows the first digit is dropped at once.
            if(d.length in listOf(7,13)&&day(d.take(6))&&d[6] in '1'..'8')return d.take(6)+"-"+d[6]
            if(d.length==8&&d.take(2) in listOf("19","20")&&day(d.drop(2)))return digit(d.startsWith("19"))?.let{d.drop(2)+"-"+it}
            if(d.length==6&&day(d))return digit(d.take(2).toInt()>java.time.LocalDate.now().year%100)?.let{d+"-"+it}
            return null
        }
        /** The company a word stands for. Budget lines are a group of their own in every app. */
        fun carrier(s:String):String? {
            val t=s.uppercase().replace(Regex("[\\s()·,/_-]"),"").replace("유플러스","U+").replace("SK텔레콤","SKT").replace("에스케이티","SKT").replace("케이티","KT").replace("엘지","LG")
            val base=when{"SKT" in t||Regex("^SK(알뜰|MVNO|입니다|이에요|$)").containsMatchIn(t)->"SKT";"LG" in t||"U+" in t->"LG U+";Regex("(^|[^S])KT").containsMatchIn(t)->"KT";else->return null}
            return base+if("알뜰" in t||"MVNO" in t)" 알뜰폰" else ""
        }
    }
}

/** The questions. [Chat.info] keeps what is still to be asked: "NAME,BIRTH|app"; "confirm|app" once the card is full. */
object MyInfoTalk {
    /** The AI is still speaking; the first question follows. */
    const val SOON="s:";const val CONFIRM="confirm";const val SHOW="show"
    data class Step(val said:String,val reply:String,val info:String?,val now:MyInfo)
    fun app(info:String)=info.substringAfter('|',"")
    fun items(info:String)=info.removePrefix(SOON).substringBefore('|').split(',').mapNotNull{n->MyInfo.Item.entries.find{it.name==n}}
    fun begin(items:List<MyInfo.Item>,app:String="",soon:Boolean=false)=(if(soon)SOON else "")+items.joinToString(","){it.name}.ifEmpty{CONFIRM}+"|"+app
    /** The card is on the screen: something is still asked, or it waits to be confirmed. */
    fun open(info:String?)=!info.isNullOrEmpty()&&!info.startsWith(SHOW)
    fun full(info:String?)=info.orEmpty().removePrefix(SOON).startsWith(CONFIRM)
    fun question(i:MyInfo.Item,ko:Boolean,guess:String=""):String {
        val ok=if(guess.isEmpty())"" else if(ko)"\n카드에 보이는 것이 맞으면 ‘네’라고만 해 주세요." else "\nIf the one on the card is right, just say yes."
        return if(ko)when(i){
            MyInfo.Item.NAME->"신분증에 있는 이름을 알려 주세요."
            MyInfo.Item.BIRTH->"생년월일 여섯 자리와 주민등록번호 뒤 첫 숫자를 알려 주세요. 예: 900101-1\n외국인등록번호도 똑같이 적으면 돼요. 나머지 숫자는 적지 마세요."
            MyInfo.Item.CARRIER->"통신사는 어디인가요? 알뜰폰이면 ‘KT 알뜰폰’처럼 알려 주세요."
            MyInfo.Item.PHONE->"휴대폰 번호를 알려 주세요."
            MyInfo.Item.EMAIL->"이메일 주소를 알려 주세요. 없으면 ‘없어요’라고 해 주세요."
        }+ok else when(i){
            MyInfo.Item.NAME->"What is your name, as it is on your ID?"
            MyInfo.Item.BIRTH->"Your date of birth in six digits and the first digit after the dash of your registration number, like 900101-5. Leave out the rest of the number."
            MyInfo.Item.CARRIER->"Which phone company? SKT, KT or LG U+. For a budget line say, for example, “KT MVNO”."
            MyInfo.Item.PHONE->"What is your mobile number?"
            MyInfo.Item.EMAIL->"What is your email address? If you have none, say skip."
        }+ok
    }
    /** What is said when the card first appears. */
    fun first(i:MyInfo.Item?,ko:Boolean,guess:String="")=if(i==null)(if(ko)"카드에 적힌 것이 맞으면 ‘확인’을 눌러 주세요. 틀린 것은 말씀해 주시면 고칠게요." else "If the card is right, press Confirm. Tell me what is wrong and I will change it.")
        else (if(ko)"아래 카드를 함께 채울게요. 한꺼번에 말씀하셔도 되고 하나씩 하셔도 돼요.\n" else "Let us fill in the card below, all at once or one by one.\n")+question(i,ko,guess)
    private val yes=Regex("^(네+|예+|응+|어+|맞(아|아요|습니다|음)|그래요?|yes|yeah|yep|ok|okay|right)[.! ]*$",RegexOption.IGNORE_CASE)
    private val skip=Regex("건너|나중|몰라|모르|없어|없음|없습니다|안 ?할|안 ?알려|패스|skip|later|none",RegexOption.IGNORE_CASE)
    private val stop=Regex("^(그만|취소|중단|멈춰|stop|cancel).{0,8}$",RegexOption.IGNORE_CASE)
    /** Something for the AI rather than for the card. */
    private val other=Regex("[?？]|왜|뭐|무엇|어디에 ?(써|쓰)|안전|why|what",RegexOption.IGNORE_CASE)
    private fun names(all:Collection<MyInfo.Item>,ko:Boolean)=all.sorted().joinToString(", "){if(ko)it.ko else it.en}
    /** Takes what somebody said. What stays in the conversation, which the AI can read later, is only what kind of thing it was. Null when it is not about the card. */
    fun answer(info:String,text:String,now:MyInfo,ko:Boolean,guess:(MyInfo.Item)->String):Step? {
        val left=items(info);val app=app(info);val i=left.firstOrNull()
        if(stop.matches(text.trim()))return Step(text,if(ko)"알겠어요. 남은 것은 설정 › 개인 인증 정보에서 언제든 채울 수 있어요." else "All right. You can fill in the rest in Settings.",null,now.copy(asked=true))
        val hint=i?.let(guess).orEmpty()
        val passed=i!=null&&text.length<16&&skip.containsMatchIn(text)
        val got=if(passed)emptyMap() else if(i!=null&&hint.isNotEmpty()&&yes.matches(text.trim()))MyInfo.read(i,hint)?.let{mapOf(i to it)}.orEmpty() else MyInfo.all(text,i)
        if(got.isEmpty()&&!passed){
            if(i==null)return if(yes.matches(text.trim())||Regex("확인|맞").containsMatchIn(text))Step(text,if(ko)"카드 아래의 ‘확인’ 단추를 눌러 주세요." else "Please press Confirm on the card.",info,now) else null
            if(other.containsMatchIn(text)&&text.none{it.isDigit()})return null
            return Step(if(text.any{it.isDigit()}||'@' in text)"("+(if(ko)i.ko+" 다시 적음" else i.en+" given")+")" else text.take(200),(if(ko)"잘 알아듣지 못했어요. " else "I did not get that. ")+
                (if(i==MyInfo.Item.BIRTH&&ko)"숫자 여섯 자리와 뒤 첫 숫자가 모두 필요해요. " else "")+question(i,ko,hint),info,now)
        }
        val next=got.entries.fold(now){m,(k,v)->m.with(k,v)}.copy(asked=true)
        val rest=left.filter{it !in got&&!(passed&&it==i)}
        val said=if(passed)text.take(40) else if(ko)"("+names(got.keys,true)+" 적음)" else "("+names(got.keys,false)+" given)"
        val did=if(passed)"" else if(ko)names(got.keys,true)+" 칸을 채웠어요. " else "Filled in: "+names(got.keys,false)+". "
        if(rest.isNotEmpty())return Step(said,did+question(rest.first(),ko,guess(rest.first())),begin(rest,app),next)
        if(next.empty)return Step(said,if(ko)"알겠어요. 나중에 설정 › 개인 인증 정보에서 채울 수 있어요." else "All right. You can fill it in later in Settings.",null,next)
        return if(!next.confirmed)Step(said,did+(if(ko)"다 됐어요. 카드를 보고 맞으면 ‘확인’을 눌러 주세요. 틀린 것은 말씀해 주시면 고칠게요." else "That is everything. Look at the card and press Confirm. Tell me if something is wrong."),"$CONFIRM|$app",next)
            else Step(said,did+(if(ko)"설정 › 개인 인증 정보에서 볼 수 있어요." else "You can see it in Settings."),null,next)
    }
}

/** For the chat AI: it can start the questions or open the screen, and it hears only which entries are there. */
object MyInfoTool {
    const val name="my_info"
    val intro="\n\n"+name+" 함수는 주인의 개인 인증 정보(이름, 생년월일과 성별, 통신사, 휴대폰 번호, 이메일)를 다룹니다. 앱 가입과 본인인증 칸을 채우는 데 씁니다.\n"+
        "- 이 정보는 앱이 휴대폰 안에서 직접 묻고 저장합니다. 값을 대화에서 묻거나 되풀이하지 마세요. 채우거나 바꾸려면 action=fill, 보거나 직접 고치려면 action=show로 부릅니다.\n"+
        "- 부른 뒤에는 ‘몇 가지 여쭤볼게요’처럼 한 문장만 말합니다. 첫 질문은 앱이 바로 이어서 합니다. 주인은 대화창의 카드를 보며 답하고 확인을 누릅니다. 왜 필요한지 물으면 가입 칸을 대신 채우려는 것이고 휴대폰 안에만 저장한다고 답하세요."
    val definition:Map<String,Any> = mapOf("type" to "function","name" to name,"strict" to false,"description" to "주인의 개인 인증 정보를 묻기 시작하거나 그 화면을 엽니다. 값은 돌려주지 않고 어떤 항목이 채워졌는지만 알려 줍니다.",
        "parameters" to mapOf("type" to "object","required" to listOf("action"),"properties" to mapOf(
            "action" to mapOf("type" to "string","enum" to listOf("fill","show")),
            "item" to mapOf("type" to "string","enum" to MyInfo.Item.entries.map{it.name.lowercase()},"description" to "하나만 바꿀 때. 비우면 빈 것을 모두 묻습니다."))))
    fun item(a:Map<String,String>)=MyInfo.Item.entries.find{it.name.equals(a["item"].orEmpty(),true)}
    fun output(status:String,now:MyInfo)=Gson().toJson(mapOf("status" to status,"filled" to MyInfo.Item.entries.filter{it !in now.missing}.map{it.ko},"missing" to now.missing.map{it.ko},"confirmed" to now.confirmed))
}

/** Kept on this phone only, encrypted, apart from the conversations and the backup. */
internal object MyInfoBox {
    private const val slot="my-info"
    private var read=false
    var value by mutableStateOf(MyInfo());private set
    fun now(c:Context):MyInfo {
        if(!read){value=runCatching{Gson().fromJson(DeviceKey.load(c,slot),MyInfo::class.java)}.getOrNull()?:MyInfo();read=true}
        return value
    }
    fun save(c:Context,v:MyInfo):Boolean=DeviceKey.save(c,Gson().toJson(v),slot).also{if(it){value=v;read=true}}
    fun clear(c:Context){DeviceKey.clear(c,slot);value=MyInfo();read=true}
    /** What the SIM card says. Only a suggestion: the owner still answers. */
    @android.annotation.SuppressLint("MissingPermission","HardwareIds")
    fun guess(c:Context,i:MyInfo.Item):String=runCatching{
        val t=c.getSystemService(android.telephony.TelephonyManager::class.java)
        when(i){
            MyInfo.Item.CARRIER->MyInfo.carrier(t.simOperatorName.orEmpty())?:MyInfo.carrier(t.networkOperatorName.orEmpty()).orEmpty()
            MyInfo.Item.PHONE->@Suppress("DEPRECATION") MyInfo.read(i,t.line1Number.orEmpty())?.let{MyInfo(phone=it).shown(i)}.orEmpty()
            MyInfo.Item.EMAIL->MyInfo.read(i,Desk.account?.login.orEmpty()).orEmpty()
            else->""
        }
    }.getOrDefault("")
}

/** The accounts SSAI made or was told of, by app. Encrypted and on this phone only, like the details above; the chat AI is not told. */
data class SignId(val app:String="",val id:String="",val done:Boolean=false,val pass:String="",
    /** Typed into the app as the new one, but the app did not say that it took it. */
    val next:String="",
    /** Ones used before, in case a change did not go through. */
    val past:List<String>?=null)
internal object SignIds {
    private const val slot="my-ids"
    private var read=false
    var all by mutableStateOf<Map<String,SignId>>(emptyMap());private set
    fun now(c:Context):Map<String,SignId> {
        if(!read){all=runCatching{Gson().fromJson<Map<String,SignId>>(DeviceKey.load(c,slot),object:com.google.gson.reflect.TypeToken<Map<String,SignId>>(){}.type)}.getOrNull().orEmpty();read=true}
        return all
    }
    private fun save(c:Context,v:Map<String,SignId>):Boolean=DeviceKey.save(c,Gson().toJson(v),slot).also{if(it){all=v;read=true}}
    fun put(c:Context,pkg:String,v:SignId)=save(c,now(c)+(pkg to v))
    fun keep(c:Context,pkg:String,app:String,id:String)=put(c,pkg,(now(c)[pkg]?:SignId()).copy(app=app,id=id,done=false))
    fun pass(c:Context,pkg:String,app:String,id:String,pass:String):Boolean {
        val was=now(c)[pkg]?:SignId()
        return put(c,pkg,was.copy(app=app,id=id.ifEmpty{was.id},done=false,pass=pass,next="",past=(listOf(was.pass)+was.past.orEmpty()).filter{it.isNotEmpty()&&it!=pass}.take(3)))
    }
    /** The app let the owner in: the account is in use. */
    fun done(c:Context,pkg:String){now(c)[pkg]?.let{put(c,pkg,it.copy(done=true))}}
    fun drop(c:Context,pkg:String)=save(c,now(c)-pkg)
}
