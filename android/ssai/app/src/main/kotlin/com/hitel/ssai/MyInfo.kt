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
        private fun day(six:String)=six.length==6&&six.substring(2,4).toInt() in 1..12&&six.takeLast(2).toInt() in 1..31
        private fun birthday(s:String):String? {
            val written=Regex("((?:19|20)?\\d{2}) ?[년./-] ?(\\d{1,2}) ?[월./-] ?(\\d{1,2})").find(s)
            val d=written?.let{it.groupValues[1]+it.groupValues[2].padStart(2,'0')+it.groupValues[3].padStart(2,'0')}?:s.filter{it.isDigit()}
            val man=Regex("남|(^|[^a-z])(male|man|m)([^a-z]|$)",RegexOption.IGNORE_CASE).containsMatchIn(s);val woman=Regex("여|female|woman|(^|[^a-z])f([^a-z]|$)",RegexOption.IGNORE_CASE).containsMatchIn(s)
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

/** The questions, one at a time. [Chat.info] keeps what is still to be asked: "NAME,BIRTH|app". */
object MyInfoTalk {
    /** The AI is still speaking; the first question follows. */
    const val SOON="s:";const val CONFIRM="confirm";const val SHOW="show";const val REVIEW="review"
    data class Step(val said:String,val reply:String,val info:String?,val now:MyInfo)
    fun app(info:String)=info.substringAfter('|',"")
    private fun items(info:String)=info.removePrefix(SOON).substringBefore('|').split(',').mapNotNull{n->MyInfo.Item.entries.find{it.name==n}}
    fun begin(items:List<MyInfo.Item>,app:String="",soon:Boolean=false)=if(items.isEmpty())"$CONFIRM|$app" else (if(soon)SOON else "")+items.joinToString(","){it.name}+"|"+app
    fun asking(info:String?)=!info.isNullOrEmpty()&&items(info).isNotEmpty()
    fun question(i:MyInfo.Item,ko:Boolean,guess:String=""):String {
        val ok=if(guess.isEmpty())"" else if(ko)"\n이 휴대폰에서는 ‘"+guess+"’(으)로 보여요. 맞으면 ‘네’라고만 해 주세요." else "\nThis phone says “"+guess+"”. If that is right, just say yes."
        return if(ko)when(i){
            MyInfo.Item.NAME->"신분증에 있는 이름을 알려 주세요."
            MyInfo.Item.BIRTH->"생년월일 여섯 자리와 주민등록번호 뒤 첫 숫자 하나를 알려 주세요. 예: 900101-1\n외국인은 외국인등록번호로 똑같이 적으면 돼요. 뒤의 나머지 숫자는 적지 마세요."
            MyInfo.Item.CARRIER->"통신사는 어디인가요? SKT, KT, LG U+ 가운데 하나예요. 알뜰폰이면 ‘KT 알뜰폰’처럼 알려 주세요."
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
    private val yes=Regex("^(네+|예+|응+|어+|맞(아|아요|습니다|음)|그래요?|yes|yeah|yep|ok|okay|right)[.! ]*$",RegexOption.IGNORE_CASE)
    private val skip=Regex("건너|나중|몰라|모르|없어|없음|없습니다|안 ?할|안 ?알려|패스|skip|later|none",RegexOption.IGNORE_CASE)
    private val stop=Regex("^(그만|취소|중단|멈춰|stop|cancel).{0,8}$",RegexOption.IGNORE_CASE)
    /** What stays in the conversation, which the chat AI can read later, instead of the answer itself. */
    fun masked(i:MyInfo.Item,ko:Boolean)=if(ko)"("+i.ko+" 적음)" else "("+i.en+" given)"
    fun answer(info:String,text:String,now:MyInfo,ko:Boolean,guess:(MyInfo.Item)->String):Step {
        val all=items(info);val app=app(info);val i=all.first()
        if(stop.matches(text.trim()))return Step(text,if(ko)"알겠어요. 남은 것은 설정 › 개인 인증 정보에서 언제든 채울 수 있어요." else "All right. You can fill in the rest in Settings.",null,now.copy(asked=true))
        val hint=guess(i)
        val v=if(hint.isNotEmpty()&&yes.matches(text.trim()))MyInfo.read(i,hint) else MyInfo.read(i,text)
        val passed=v==null&&skip.containsMatchIn(text)
        if(v==null&&!passed)return Step(if(text.any{it.isDigit()}||'@' in text)masked(i,ko) else text.take(200),(if(ko)"잘 알아듣지 못했어요. " else "I did not get that. ")+
            (if(i==MyInfo.Item.BIRTH&&ko)"숫자 여섯 자리와 뒤 첫 숫자가 모두 필요해요. " else "")+question(i,ko,hint),info,now)
        val next=(if(v!=null)now.with(i,v) else now).copy(asked=true)
        val left=all.drop(1)
        val said=if(v==null)text.take(40) else masked(i,ko)
        if(left.isNotEmpty())return Step(said,question(left.first(),ko,guess(left.first())),begin(left,app),next)
        if(next.empty)return Step(said,if(ko)"알겠어요. 나중에 설정 › 개인 인증 정보에서 채울 수 있어요." else "All right. You can fill it in later in Settings.",null,next)
        return if(!next.confirmed)Step(said,if(ko)"다 적었어요. 맞는지 화면을 보여 드릴게요. 확인은 처음 한 번만 하면 돼요." else "That is everything. I will show it to you to confirm. You do this only once.","$CONFIRM|$app",next)
            else Step(said,if(ko)"바꿨어요. 설정 › 개인 인증 정보에서 볼 수 있어요." else "Changed. You can see it in Settings.",null,next)
    }
}

/** For the chat AI: it can start the questions or open the screen, and it hears only which entries are there. */
object MyInfoTool {
    const val name="my_info"
    val intro="\n\n"+name+" 함수는 주인의 개인 인증 정보(이름, 생년월일과 성별, 통신사, 휴대폰 번호, 이메일)를 다룹니다. 앱 가입과 본인인증 칸을 채우는 데 씁니다.\n"+
        "- 이 정보는 앱이 휴대폰 안에서 직접 묻고 저장합니다. 값을 대화에서 묻거나 되풀이하지 마세요. 채우거나 바꾸려면 action=fill, 보거나 직접 고치려면 action=show로 부릅니다.\n"+
        "- 부른 뒤에는 ‘몇 가지 여쭤볼게요’처럼 한 문장만 말합니다. 첫 질문은 앱이 바로 이어서 합니다."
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
