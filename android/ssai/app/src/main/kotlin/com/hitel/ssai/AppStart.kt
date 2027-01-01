package com.hitel.ssai

import java.io.File
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

/*
 * From a freshly installed app to the first screen where it can be used: permissions, terms, signing up or logging in.
 * Each app has a table of the screens it shows on the way. A screen is known by ids or by the app's own names for its words.
 * The phone looks at the screen, says in one plain sentence what to do, frames the place to press, and waits for the owner.
 * Numbers, codes and passwords are put in by the owner; they are neither read out nor kept.
 * A screen that is in no table is understood from its fields and buttons, and only then is the chat AI asked for a sentence.
 * No Android classes here, so it can be tested without a phone.
 */

/** Something to press or look for: an id, the app's own names for the words on it, or the words themselves. */
data class StartKey(val id:String="",val words:List<String>?=null,val labels:List<String>?=null)
/** One screen on the way. [go]: tap (nothing is decided by it), ask (the owner says yes first), wait (the owner does it) or done. */
data class StartScene(val name:String="",val marks:List<StartKey> = emptyList(),val go:String="wait",val say:String="",val en:String="",
    /** What to press; [old] instead when the owner already has an account. */
    val key:StartKey?=null,val old:StartKey?=null,
    /** For ask: what to say when the owner would rather choose. */
    val other:String="",@SerializedName("other_en") val otherEn:String="",
    /** All the marks have to be there, not just one. */
    val all:Boolean=false)
data class StartTable(val app:String="",@SerializedName("package") val pkg:String="",
    /** need: nothing works without an account. later: the app opens without one. none: there is no account. */
    val account:String="need",
    /** For the chat AI: what joining takes, in a sentence or two. */
    val join:String="",
    /** An app whose account can be used here, so that nothing has to be typed. */
    val with:String="",
    /** From the first screen to the place where one logs in. */
    val enter:List<SkillMove> = emptyList(),
    /** Seen on the screen after [enter] when the owner is logged in. */
    /** The page puts its hidden round buttons on top of each other: the last one takes the touch, the first is pressed on its word to the right. */
    val stacked:Boolean=false,
    /** The permissions this app asks for at the start are not needed to sign up: its windows are left without an answer. */
    val refuse:Boolean=false,
    /** Terms that are marked required on the screen, where the app leaves that mark out of what can be read. */
    val must:List<String>?=null,
    /** From the first screen to the page for changing the password. */
    val change:List<SkillMove> = emptyList(),
    /** Opens the place where the ID of whoever is logged in can be read. */
    val look:List<SkillMove> = emptyList(),
    @SerializedName("in") val inside:List<StartKey> = emptyList(),
    val scenes:List<StartScene> = emptyList())

object StartTables {
    @Volatile var all:List<StartTable> = emptyList();private set
    private var own=emptyList<StartTable>()
    fun load(files:List<String>){own=files.mapNotNull(::read);all=own}
    /** Tables put into this app's own folder take the place of the ones it came with, so that they can be tried without a new build. */
    fun over(dir:File){
        val new=runCatching{dir.listFiles().orEmpty().filter{it.name.endsWith(".json")}.mapNotNull{read(it.readText())}}.getOrDefault(emptyList())
        all=own.filter{o->new.none{it.pkg==o.pkg}}+new
    }
    fun read(json:String):StartTable? = runCatching{Gson().fromJson(json,StartTable::class.java)}.getOrNull()?.takeIf{it.pkg.isNotBlank()&&it.app.isNotBlank()}
    fun of(app:String)=all.find{it.app==app||it.pkg==app||AppTalk.squash(it.app)==AppTalk.squash(app)}
}

/** The function the chat AI can call to get somebody into an app. */
object StartTool {
    const val name="app_setup"
    data class Ask(val app:String,val account:String="")
    fun intro(all:List<StartTable>,has:(String)->Boolean)=if(all.isEmpty())"" else "\n\n"+name+" 함수는 앱을 설치하고, 권한·약관·회원 가입·로그인 화면을 주인 옆에서 한 단계씩 큰 글씨와 말로 안내합니다. 아래 앱을 쓸 수 있습니다.\n"+
        all.joinToString("\n"){"- "+it.app+(if(has(it.pkg))"" else " (휴대폰에 없음)")+": "+it.join}+
        "\n- 앱을 깔아 달라, 가입해 달라, 로그인이 어렵다는 말이나, 부탁한 일의 결과가 로그인이 필요하다는 것이면 이 함수를 부릅니다. 부탁한 일에 필요한 앱이 휴대폰에 없으면 설치부터 도울지 한 번 물어보고 부릅니다.\n"+
        "- 전에 가입한 적이 있는지 주인이 말했으면 account에 넣고, 모르면 비웁니다. 안내하면서 화면에서 물어봅니다.\n"+
        "- 이름, 생년월일, 통신사, 전화번호, 이메일은 앱이 처음 한 번 직접 묻고 가입할 때 채워 넣습니다. 문자나 카카오톡으로 온 인증번호도 휴대폰이 받아 넣습니다. 아이디와 비밀번호도 앱 조건에 맞춰 휴대폰이 만들어 넣고 설정 › 개인 인증 정보에 보관합니다. 결제나 송금 비밀번호만 주인이 정합니다. 이런 것을 대화에서 묻지 마세요.\n- 결과가 '먼저 필요함'이면 그 앱부터 할지 주인에게 물어보세요. '됨'이면 이제 무엇을 할 수 있는지 한 가지 권하세요."
    fun definition(all:List<StartTable>)=mapOf("type" to "function","name" to name,"strict" to false,"description" to "앱을 설치하고 회원 가입이나 로그인이 끝날 때까지 화면마다 안내합니다. 끝나면 결과가 돌아옵니다.",
        "parameters" to mapOf("type" to "object","required" to listOf("app"),"properties" to mapOf("app" to mapOf("type" to "string","enum" to all.map{it.app}),
            "account" to mapOf("type" to "string","enum" to listOf("new","old"),"description" to "new=처음 가입, old=전에 가입했음. 모르면 비움"))))
    fun read(arguments:String):Ask? = BasicTool.args(arguments)?.let{a->a["app"]?.takeIf{it.isNotBlank()}?.let{Ask(it.take(60),a["account"].orEmpty().takeIf{x->x in listOf("new","old")}.orEmpty())}}
    fun output(app:String,r:StartResult)=Gson().toJson(mapOf("app" to app,"status" to r.status,"result" to r.text,"first" to r.first,"stopped_at" to r.at).filterValues{it.isNotBlank()})
}
data class StartResult(val status:String,val text:String,
    /** Another app that is needed before this one. */
    val first:String="",val at:String="",val trail:List<String> = emptyList())

/** What the phone does for the guide. */
interface StartStage {
    suspend fun screen():Screen
    suspend fun tap(node:UiNode):Boolean
    /** Touches the place itself, with nothing of SSAI over it. */
    suspend fun touch(node:UiNode):Boolean = tap(node)
    /** Touches just to the right of it, where its word is. */
    suspend fun beside(node:UiNode):Boolean = touch(node)
    /** Whether two things are in the very same place, so that a touch cannot tell them apart. */
    fun same(a:UiNode,b:UiNode):Boolean = false
    /** Says and shows [words], with a frame around [at]. [loud] is false when only the frame moves. */
    suspend fun tell(words:String,at:UiNode?=null,loud:Boolean=true)
    /** Null when nothing was chosen. */
    suspend fun choose(words:String,no:String,yes:String,at:UiNode?=null):Boolean?
    /** Shows a button that brings the app back; the owner has gone to look at a message. */
    suspend fun away(words:String,back:String)
    suspend fun move(m:SkillMove,pkg:String):Boolean
    /** Shows more of a list. False when there is no more. */
    suspend fun scroll():Boolean = false
    /** Puts [text] into a box. False when the box does not take it. */
    suspend fun fill(node:UiNode,text:String):Boolean = false
    /** The code that has just come, and by what ("문자로"). It stays until [codeUsed]. */
    fun code():Pair<String,String>? = null
    fun codeUsed(){}
    /** A message for [app] has come to KakaoTalk with its words hidden. */
    fun sealed(app:String):Boolean = false
    /** Opens that chat, reads the code off it and comes back to [back]. The code then shows in [code]. */
    suspend fun peek(back:String):Boolean = false
    /** Makes a web page that has not described itself do so. False when there is none on the screen. */
    suspend fun wake():Boolean = false
    /** The key at the bottom right of the keyboard, for the box the cursor is in. */
    suspend fun enter():Boolean = false
    /** Puts the keyboard away. False when it was not there. */
    suspend fun unboard():Boolean = false
    /** Touches the wide button at the bottom of a web page. */
    suspend fun bottom():Boolean = false
    /** Whether an app is on this phone. */
    fun installed(pkg:String):Boolean = false
    /** KakaoTalk has just asked the owner to agree to something. */
    fun knocked():Boolean = false
    fun blocked():String
    suspend fun pause(ms:Long)
    /** Waits until the screen has changed and come to rest: [quiet] without a change, [most] at the longest. */
    suspend fun settle(least:Long,quiet:Long,most:Long)=pause(most)
    /** Types into a box key by key, for a page that did not notice what was put there. */
    suspend fun retype(node:UiNode,text:String):Boolean = fill(node,text)
    /** What the app said since then in a message that goes away by itself. */
    fun notice(since:Long):String = ""
    /** What can be seen on the screen, line by line with the box above it: for warnings an app only draws. */
    suspend fun sight():List<Pair<String,UiNode?>> = emptyList()
    /** How long nothing has changed on the screen. */
    fun quiet():Long = Long.MAX_VALUE
    /** Remembers the ID chosen for an app, on this phone only. */
    fun keepId(pkg:String,name:String,id:String){}
    /** Keeps the password for an app, before it is typed. False when it could not be kept; then it is not typed either. */
    fun keepPass(pkg:String,name:String,id:String,pass:String):Boolean = false
    /** The password kept for an app; empty when there is none. */
    fun pass(pkg:String):String = ""
    fun now():Long
}
/** A sentence for a screen nobody described. */
fun interface StartHelper{suspend fun explain(app:String,screen:String):StartHint?}
data class StartHint(val say:String,val press:String="",val done:Boolean=false)

/** What a screen is and what to say about it. */
object StartTalk {
    /** The owner has come back to this app in the middle of it, as opposed to a window that cannot be read. */
    const val OWN="ssai:front"
    enum class Field(val ko:String,val en:String){
        CODE("인증번호가 오면 제가 넣을게요. 조금 기다려도 안 들어가면 문자로 온 숫자를 넣어 주세요.","I will fill in the code when it comes. If nothing happens, type it from the text message."),
        PASSWORD("비밀번호를 직접 넣어 주세요. 저는 보지 않아요.","Type the password yourself. I do not look at it."),
        PASSWORD2("방금 넣은 비밀번호를 똑같이 한 번 더 넣어 주세요.","Type the same password once more."),
        PHONE("내 휴대전화 번호를 숫자만 넣어 주세요.","Type your own mobile number, digits only."),
        RRN("주민등록번호 칸이에요. 직접 넣어 주세요. 저는 보지 않아요.","This is for your ID number. Type it yourself. I do not look at it."),
        BIRTH("생년월일을 숫자로 넣어 주세요.","Type your date of birth in digits."),
        EMAIL("이메일 주소를 넣어 주세요.","Type your email address."),
        ID("아이디를 넣어 주세요.","Type your ID."),
        NICK("앱에서 보일 이름을 넣어 주세요. 별명도 괜찮아요.","Type the name others will see. A nickname is fine."),
        NAME("이름을 신분증에 있는 그대로 넣어 주세요.","Type your name as it is on your ID."),
        ADDRESS("사는 동네나 주소를 넣어 주세요.","Type your area or address."),
        SEARCH("",""),OTHER("이 칸을 채워 주세요.","Fill in this box.")}
    private val kinds=listOf(
        Field.CODE to Regex("인증번호|인증 ?코드|확인 ?코드|otp|passcode|verif|auth_?num|cert_?num|sms_?code|(^|[^a-z])code|(?<!생년월일 )(?<!생년월일)(?<!번호 )(?<!앞 )(?<!앞)6자리",RegexOption.IGNORE_CASE),
        Field.PASSWORD2 to Regex("비밀번호 ?(재|확인|다시|한 ?번)|(confirm|re-?enter|repeat).{0,8}password|password.{0,3}(confirm|check|again|2$)",RegexOption.IGNORE_CASE),
        Field.PASSWORD to Regex("비밀번호|password|passwd|(^|[^a-z])pw([^a-z]|$)",RegexOption.IGNORE_CASE),
        Field.RRN to Regex("주민등록|주민번호|외국인등록|registration_number|resident",RegexOption.IGNORE_CASE),
        Field.BIRTH to Regex("생년월일|생일|birth",RegexOption.IGNORE_CASE),
        Field.EMAIL to Regex("이메일|e-?mail|메일 ?주소",RegexOption.IGNORE_CASE),
        Field.PHONE to Regex("전화 ?번호|휴대폰|휴대전화|핸드폰|phone|mobile|(^|[^a-z])tel([^a-z]|$)",RegexOption.IGNORE_CASE),
        Field.NICK to Regex("닉네임|별명|nick|프로필 이름|profile.?name",RegexOption.IGNORE_CASE),
        Field.ID to Regex("아이디|login_?id|user_?id|(^|[^a-z])id([^a-z]|$)",RegexOption.IGNORE_CASE),
        Field.SEARCH to Regex("검색|search",RegexOption.IGNORE_CASE),
        Field.NAME to Regex("이름|성명|성함|name",RegexOption.IGNORE_CASE),
        Field.ADDRESS to Regex("주소|동네|address",RegexOption.IGNORE_CASE))
    private fun words(r:String)=Regex("^($r)$",RegexOption.IGNORE_CASE)
    private val all=Regex("(전체|모두|전부) ?(에 ?)?(동의|선택)|약관 ?전체|agree to all|accept all|agree all|select all",RegexOption.IGNORE_CASE)
    private val later=words("건너뛰기|안 ?하기|안 ?할래요|나중에|나중에 ?하기|나중에 ?할게요|다음에|다음에 ?하기|다음에 ?할게요|지금은 ?안 ?할래요|skip|not now|later|maybe later")
    private val next=words("다음|다음으로|확인|계속|계속하기|동의|동의하기|동의하고 ?(계속하기|시작하기|가입하기|진행하기)|인증하기|인증 ?확인|인증번호 ?(받기|요청|전송|발송)|인증 ?요청|완료|입력 ?완료|인증 ?완료|본인 ?인증하기|가입|가입하기|가입 ?완료(하기)?|회원 ?가입|로그인|로그인하기|시작|(.{1,8} )?시작하기|저장|next|continue|confirm|ok|done|verify|sign ?up|log ?in|sign ?in|submit|agree|agree and continue|get started|start|send code|save")

    private val send=words("인증번호 ?(받기|요청|요청하기|전송|발송)|인증 ?요청|인증 ?문자 ?받기|인증|get (verification )?code|send (verification )?code")
    private val asks=Regex(".*(permissioncontroller|packageinstaller)$")
    fun permission(s:Screen)=asks.matches(s.app)
    private val why=listOf(Regex("알림|notification",RegexOption.IGNORE_CASE) to ("알림을 보내도 되는지 묻는 창이에요. 새 소식을 받으려면 ‘허용’을 누르세요." to "It asks to send notifications. Press Allow to get news."),
        Regex("위치|location",RegexOption.IGNORE_CASE) to ("지금 있는 곳을 써도 되는지 묻는 창이에요. ‘앱 사용 중에만 허용’을 누르면 돼요." to "It asks for your location. Press While using the app."),
        Regex("연락처|contacts",RegexOption.IGNORE_CASE) to ("연락처를 봐도 되는지 묻는 창이에요. 친구를 찾는 데 써요. 원하면 ‘허용’, 싫으면 ‘허용 안함’을 누르세요." to "It asks to see your contacts, to find friends. Allow it if you like."),
        Regex("전화를|통화|phone calls",RegexOption.IGNORE_CASE) to ("전화 기능을 써도 되는지 묻는 창이에요. 내 번호를 확인하는 데 써요. ‘허용’을 누르세요." to "It asks to use the phone, to check your number. Press Allow."),
        Regex("SMS|문자",RegexOption.IGNORE_CASE) to ("문자를 봐도 되는지 묻는 창이에요. 인증번호를 스스로 읽는 데 써요. 원하면 ‘허용’을 누르세요." to "It asks to read text messages, to fill in the code. Allow it if you like."),
        Regex("카메라|사진을 촬영|take pictures",RegexOption.IGNORE_CASE) to ("카메라를 써도 되는지 묻는 창이에요. 사진을 찍으려면 ‘허용’을 누르세요." to "It asks to use the camera. Press Allow to take pictures."),
        Regex("사진|미디어|동영상|음악|photos|media|files",RegexOption.IGNORE_CASE) to ("휴대폰의 사진을 봐도 되는지 묻는 창이에요. 원하면 ‘허용’을 누르세요." to "It asks to see your photos. Allow it if you like."),
        Regex("오디오|녹음|마이크|audio",RegexOption.IGNORE_CASE) to ("마이크를 써도 되는지 묻는 창이에요. 목소리를 쓰려면 ‘허용’을 누르세요." to "It asks to use the microphone. Allow it if you want to speak."),
        Regex("주변|기기|nearby|bluetooth",RegexOption.IGNORE_CASE) to ("가까이 있는 기기를 찾아도 되는지 묻는 창이에요. 안 해도 괜찮아요. ‘허용’이나 ‘허용 안함’을 누르세요." to "It asks to find devices nearby. You may refuse."))

    /** What to do now. [name] stays the same as long as it is the same step. */
    data class Step(val name:String,val go:String,val say:String,val at:UiNode?=null,val other:String="",val key:UiNode?=null)

    private fun squash(s:String)=AppTalk.squash(s)
    fun find(s:Screen,k:StartKey,pkg:String):UiNode? {
        val id=k.id.let{if(it.isEmpty()||':' in it)it else "$pkg:id/$it"}
        val texts=(k.words?.let{AppWords.reader(pkg,it)}.orEmpty()+k.labels.orEmpty()).map(::squash).filter{it.isNotEmpty()}
        if(id.isNotEmpty()){
            // A web page has the id without the name of the app.
            val hit=s.nodes.filter{it.id==id||it.id==k.id}
            hit.firstOrNull{n->texts.isEmpty()||squash(n.label) in texts}?.let{return it}
            if(texts.isEmpty()||hit.isNotEmpty())return hit.firstOrNull()
        }
        if(texts.isEmpty())return null
        val same=s.nodes.filter{!it.edit&&(squash(it.label) in texts||squash(it.head) in texts)}
        return same.firstOrNull{it.tap}?:same.firstOrNull()?:s.nodes.firstOrNull{n->!n.edit&&texts.any{it.length>5&&squash(n.label).contains(it)}}
    }
    fun scene(s:Screen,t:StartTable)=t.scenes.firstOrNull{x->x.marks.isNotEmpty()&&(if(x.all)x.marks.all{find(s,it,t.pkg)!=null} else x.marks.any{find(s,it,t.pkg)!=null})}

    /** Puts the words that are really on the button into the sentence. */
    fun named(say:String,at:UiNode?,ko:Boolean):String {
        val name=at?.head?.take(24).orEmpty()
        return if("{key}" !in say)say else if(name.isEmpty())say.replace(Regex("[‘“]\\{key\\}[’”]"),if(ko)"알맞은 단추" else "the right button") else say.replace("{key}",name)
    }
    /** What kind of thing goes into a box: from its hint and id, or from the words just before it. */
    fun field(s:Screen,n:UiNode):Field {
        val f=named(s,n)
        if(f!=Field.BIRTH)return f
        // Right behind the box for the date, with a dash at most between: that is the one digit after it.
        val i=s.nodes.indexOf(n);val k=s.nodes.subList(0,maxOf(i,0)).indexOfLast{it.edit}
        val next=k>=0&&named(s,s.nodes[k]) in listOf(Field.BIRTH,Field.RRN)&&s.nodes.subList(k+1,i).none{it.label.any(Char::isLetterOrDigit)&&!Regex("생년월일|주민등록번호").matches(it.label.trim())}
        return if(next)Field.RRN else f
    }
    private fun named(s:Screen,n:UiNode):Field {
        val i=s.nodes.indexOf(n);val own=(if(n.filled)"" else n.label)+" "+n.hint+" "+n.id.substringAfterLast('/')
        kinds.firstOrNull{it.second.containsMatchIn(own)}?.let{return if(n.secret&&it.first !in listOf(Field.PASSWORD2,Field.RRN,Field.CODE,Field.BIRTH))Field.PASSWORD else it.first}
        if(n.secret)return Field.PASSWORD
        val before=s.nodes.subList(maxOf(0,i-6),i).asReversed().filter{it.label.isNotBlank()&&!it.edit}
        // Two tabs over one box ("email", "mobile number"): neither of them is its name.
        val tabs=s.nodes.subList(maxOf(0,i-8),i).takeLastWhile{!it.edit}.filter{it.label.isNotBlank()&&it.label.length<12}.mapNotNull{b->kinds.firstOrNull{it.second.containsMatchIn(b.label)}?.first}
        if(Field.EMAIL in tabs&&Field.PHONE in tabs)return Field.OTHER
        before.take(2).firstNotNullOfOrNull{b->kinds.firstOrNull{it.second.containsMatchIn(b.label)}}?.let{return it.first}
        // Some apps draw the name of the box after it, over the box.
        s.nodes.drop(i+1).take(2).takeWhile{!it.edit&&!it.tap}.firstNotNullOfOrNull{b->kinds.firstOrNull{it.second.containsMatchIn(b.label)}}?.let{return it.first}
        // Nothing gives its name, but a clock running down beside it, or "send again" before it, can only be for a code.
        val clock=s.nodes.drop(i+1).take(3).takeWhile{!it.edit}.any{Regex("0?\\d ?[:분] ?\\d{2}초?").matches(it.label.trim())}
        if(clock||s.nodes.subList(maxOf(0,i-2),i).any{Regex("재전송|재요청|재발송|다시 ?(받기|보내기)|resend",RegexOption.IGNORE_CASE).matches(it.head.trim())})return Field.CODE
        return Field.OTHER
    }
    /** Whether a box holds enough to go on. */
    internal fun full(n:UiNode,f:Field):Boolean {
        if(!n.filled||n.hint.isNotEmpty()&&n.label==n.hint)return false
        val digits=n.label.count{it.isDigit()}
        return when(f){Field.PHONE->digits>=8;Field.CODE->n.secret||digits>=4;Field.BIRTH->n.secret||digits>=6;Field.EMAIL->true;else->true}
    }
    private val others=Regex("받는|보호자|추천|대표|회사|상호|영문|동명|friend|company|referr",RegexOption.IGNORE_CASE)
    /** What goes into a box, from the owner's confirmed details. Null when it is something else, or not certain enough. */
    fun known(s:Screen,n:UiNode,me:MyInfo):String? {
        val boxes=s.nodes.filter{it.edit};val i=boxes.indexOf(n);val f=field(s,n)
        val at=s.nodes.indexOf(n);val near=n.label.takeUnless{n.filled}.orEmpty()+" "+n.hint+" "+n.id.substringAfterLast('/')+" "+s.nodes.subList(maxOf(0,at-3),at).filter{!it.edit}.joinToString(" "){it.label.take(60)}
        // The box for one more digit stands right behind it, with nothing but a dash between: so there are six digits here.
        val pair=boxes.getOrNull(i+1)?.let{b->field(s,b) in listOf(Field.OTHER,Field.RRN,Field.BIRTH)&&s.nodes.subList(at+1,s.nodes.indexOf(b)).none{it.label.any(Char::isLetterOrDigit)&&!Regex("생년월일|주민등록번호").matches(it.label.trim())}}==true||s.nodes.any{Regex("생년월일 ?[/·,] ?성별").containsMatchIn(it.label)}
        fun kind(b:UiNode?)=b?.let{field(s,it)}
        val before=boxes.getOrNull(i-1);val after=boxes.getOrNull(i+1)
        val number=listOf(Field.RRN,Field.BIRTH)
        // The one digit after the dash: its box follows the one for the date.
        val digit=kind(before) in number&&(f==Field.RRN||n.secret||f==Field.OTHER||f==Field.BIRTH&&s.nodes.subList(s.nodes.indexOf(before)+1,at).none{it.label.any(Char::isLetterOrDigit)})&&f!=Field.PASSWORD2&&(f!=Field.PASSWORD||!Regex("비밀번호|password",RegexOption.IGNORE_CASE).containsMatchIn(near))
        return when{
            others.containsMatchIn(n.hint+n.label)->null
            digit->if(Regex("뒤? ?(7|일곱) ?자리|나머지").containsMatchIn(near))null else me.back
            f==Field.RRN->when{
                Regex("13 ?자리|뒤 ?(7|일곱)").containsMatchIn(near)->null
                after!=null&&(kind(after)==Field.RRN||after.secret)||Regex("앞 ?(6|여섯|자리)|6 ?자리").containsMatchIn(near)->me.birth
                Regex("7 ?자리").containsMatchIn(near)->me.birth+me.back
                else->null}
            f==Field.BIRTH->if(pair||after!=null&&(kind(after)==Field.RRN||after.secret&&kind(after)!=Field.PASSWORD2&&"성별" in near)||Regex("6 ?자리|yymmdd(?!\\w)|(^|[^y])yy[./-]?mm",RegexOption.IGNORE_CASE).containsMatchIn(near)&&!Regex("yyyy",RegexOption.IGNORE_CASE).containsMatchIn(near))me.birth else me.birth8
            n.secret->null
            f==Field.NAME->me.name;f==Field.PHONE->me.phone;f==Field.EMAIL->me.email
            else->null
        }?.takeIf{it.isNotEmpty()}
    }
    /** The owner's phone company in a list of companies. */
    fun carrier(s:Screen,me:MyInfo):UiNode? {
        if(me.carrier.isEmpty())return null
        val all=s.nodes.filter{!it.edit&&(it.tap||it.checked!=null)&&it.head.length<24}.mapNotNull{n->MyInfo.carrier(n.head)?.let{it to n}}
        if(all.map{it.first}.distinct().size<3)return null
        return (all.firstOrNull{it.first==me.carrier}?.second?:s.nodes.firstOrNull{"알뜰폰" in me.carrier&&it.tap&&Regex("알뜰폰( ?\\(?MVNO\\)?)?").matches(it.head)})?.takeIf{it.checked!=true}
    }
    /** A closed list on a form that shows another company, or none yet. Left alone, the check fails: the first company is there from the start. */
    fun otherCarrier(s:Screen,me:MyInfo):UiNode? {
        if(me.carrier.isEmpty()||s.nodes.none{it.edit&&field(s,it) in listOf(Field.PHONE,Field.NAME)})return null
        val open=s.nodes.filter{!it.edit&&it.tap&&it.checked==null&&it.head.length<16}
        val shown=open.filter{n->MyInfo.carriers.any{squash(it)==squash(n.head)}}
        if(shown.size>1)return null
        // A list that has not said yet what is chosen in it is known by its id.
        if(shown.isEmpty())open.firstOrNull{it.label.isBlank()&&Regex("carrier|telecom|selectNation|mobile_?co",RegexOption.IGNORE_CASE).containsMatchIn(it.id)}?.let{return it}
        return shown.singleOrNull()?.takeIf{MyInfo.carrier(it.head)!=me.carrier}?:if(shown.isEmpty())open.firstOrNull{company.matches(it.head.trim())} else null
    }
    /** A check of who the owner is wants the phone company too. If it is nowhere on the page, the page has not told everything yet. */
    fun halfRead(s:Screen):Boolean {
        val f=s.nodes.filter{it.edit}.map{field(s,it)}
        return Field.PHONE in f&&(Field.RRN in f||Field.BIRTH in f)&&s.nodes.none{n->!n.edit&&(MyInfo.carriers.any{squash(it)==squash(n.head)}||company.matches(n.head.trim())||"통신사" in n.label)}
    }
    fun sameNumber(shown:String,phone:String)=shown.filter(Char::isDigit).let{d->phone.isNotEmpty()&&(d==phone||d=="82$phone"||d=="82"+phone.drop(1)||d==phone.drop(1))}
    /** The way in with nothing but the mobile number, where KakaoTalk does not get through. */
    fun byPhone(s:Screen)=s.nodes.firstOrNull{it.tap&&!it.edit&&it.head.length<24&&Regex("(휴대폰|휴대전화|핸드폰|전화)( ?번호)?(로|으로) .*(가입|시작|계속)|(sign ?up|continue|start) with (phone|mobile).*",RegexOption.IGNORE_CASE).matches(it.head.trim())}
    private val signIn=words("(이메일|아이디|휴대폰 ?번호|휴대전화 ?번호|전화번호)?(로|으로)? ?로그인(하기)?|log ?in|sign ?in")
    /** The way to sign up on a page for logging in. There the button to log in, or its tab, stands before it; on a form to sign up it is the other way round. */
    fun join(s:Screen):UiNode? {
        val f=s.nodes.filter{it.edit}.map{field(s,it)}
        if(f.isEmpty()||f.any{it in listOf(Field.NAME,Field.BIRTH,Field.RRN,Field.PASSWORD2,Field.CODE)}||required(s).isNotEmpty()||s.nodes.any{it.tap&&"카카오" in it.label})return null
        val b=button(s,words("(이메일로 )?회원 ?가입(하기)?|sign ?up|create (an )?account")).singleOrNull()?:return null
        return b.takeIf{s.nodes.subList(0,s.nodes.indexOf(b)).any{it.tap&&!it.edit&&signIn.matches(it.head.trim())}}
    }
    private val cut=Regex("(통신|네트워크|인터넷|서버).{0,16}(원활하지 ?않|불안정|연결되지 ?않|연결할 ?수 ?없|끊|오류|설정.{0,4}확인)|(network|connection) (error|failed|unavailable)|check your (network|internet)",RegexOption.IGNORE_CASE)
    fun lost(said:String)=said.length in 3..120&&cut.containsMatchIn(said)
    /** A window in which the app says that it does not get through to its own server. */
    fun cutOff(s:Screen):String? = if(s.nodes.any{it.edit}||s.nodes.count{it.label.isNotBlank()}>7)null else s.nodes.firstOrNull{it.label.length<120&&cut.containsMatchIn(it.label)}?.label
    private val company=words("(이동)?통신사( ?(를|을))?( ?선택(하기|해 ?주세요|하세요)?)?")
    private val refused=Regex("(정보|이름|명의|번호|생년월일).{0,12}(일치하지 ?않|다릅니다|맞지 ?않)|do(es)? not match",RegexOption.IGNORE_CASE)
    /** The check of who the owner is did not go through. */
    fun refused(s:Screen):String? = s.nodes.firstOrNull{!it.edit&&it.label.length<120&&refused.containsMatchIn(it.label)&&"비밀번호" !in it.label}?.label
    /** Terms among which there may be some that are not needed. */
    fun extra(s:Screen)=s.nodes.any{Regex("선택|광고|마케팅|혜택|optional|marketing|advert",RegexOption.IGNORE_CASE).containsMatchIn(it.label)}
    /** Something here costs money. */
    fun pays(s:Screen)=s.nodes.any{it.label.length<60&&Regex("결제하기|결제 ?금액|정기 ?결제|유료|구매하기|주문하기|월 ?[\\d,]+ ?원|pay now|purchase|subscribe",RegexOption.IGNORE_CASE).containsMatchIn(it.label)}
    /** Whether a button may be pressed on the word of the AI. */
    fun safe(s:Screen,name:String)=!pays(s)&&
        // Something only the owner can know, and the way back.
        s.nodes.none{Regex("(사용했던|쓰던|예전|이전).{0,12}(골라|선택|고르)").containsMatchIn(it.label)}&&!Regex("위로 이동|뒤로|이전|닫기|취소|back|close|cancel|navigate up",RegexOption.IGNORE_CASE).containsMatchIn(name)&&!Regex("결제|구매|주문|구독|충전|송금|이체|탈퇴|삭제|해지|차단|신고|로그아웃|광고|마케팅|비밀번호|카드|계좌|모두|전체|pay|buy|order|subscri|delete|remove|log ?out|card|bank",RegexOption.IGNORE_CASE).containsMatchIn(name)
    private val man=words("남|남자|남성|male|man");private val woman=words("여|여자|여성|female|woman")
    /** What to press, and the other one. */
    fun sex(s:Screen,me:MyInfo):Pair<UiNode,UiNode>? {
        if(me.back.isEmpty()||s.nodes.none{it.edit&&field(s,it) in listOf(Field.BIRTH,Field.NAME)}&&s.nodes.none{!it.edit&&it.label.length<20&&"성별" in it.label})return null
        // On a sheet with nothing else to choose, the line and the words in it may both be there.
        val sheet=s.nodes.any{words("선택 ?안 ?함|선택하지 ?않음").matches(it.head)}
        fun one(r:Regex)=s.nodes.filter{!it.edit&&(it.tap||it.checked!=null)&&r.matches(it.head)}.let{l->l.singleOrNull()?:if(sheet)l.lastOrNull()?:s.nodes.lastOrNull{!it.edit&&r.matches(it.head)} else null}
        val m=one(man)?:return null;val w=one(woman)?:return null
        return if(m.checked==true||w.checked==true)null else if(me.man)m to w else w to m
    }
    /** Where a code goes: one box, or a box for every digit. */
    fun codeBoxes(s:Screen,size:Int):List<UiNode> {
        // A web page passes off the pale words in an empty box as what is written there.
        val open=s.nodes.filter{it.edit&&(!it.filled||it.label==it.hint||field(s,it)==Field.CODE&&!full(it,Field.CODE)||field(s,it)==Field.OTHER&&Regex("자리|입력|숫자|enter|digit",RegexOption.IGNORE_CASE).containsMatchIn(it.label))}
        val own=open.filter{field(s,it)==Field.CODE}
        val loose=open.filter{field(s,it) in listOf(Field.CODE,Field.OTHER)}
        val about=s.nodes.any{Regex("인증 ?번호|인증 ?코드|verification|code",RegexOption.IGNORE_CASE).containsMatchIn(it.label)}
        return when{about&&loose.size==size&&size>1->loose;own.isNotEmpty()->own.take(1);about&&loose.size==1->loose;else->emptyList()}
    }
    private val taken=Regex("이미 ?[가-힣A-Za-z ]{0,16}?(사용 ?중|사용되|가입된|가입되어|등록된|등록되어|존재)|already (in use|registered|exists|taken)",RegexOption.IGNORE_CASE)
    /** What the app says when an address or a number belongs to an account already. */
    fun taken(s:Screen):String? = s.nodes.firstOrNull{!it.edit&&it.label.length<80&&'?' !in it.label&&taken.containsMatchIn(it.label)}?.label
    private val rules=Regex("추천|영문 ?(대|소|,|과|와|및|\\+)|영문자|중복 ?확인|아이디를? ?(만들|정)|suggested|choose an? (user ?name|id)",RegexOption.IGNORE_CASE)
    private val spent=Regex("(사용할 ?수 ?없는|중복된|이미 ?(사용|있는|등록|가입)[가-힣 ]{0,8}) ?아이디|아이디.{0,8}(중복|이미 ?(사용|있)|사용할 ?수 ?없)|(id|user ?name).{0,12}(taken|not available|already)",RegexOption.IGNORE_CASE)
    val idForm=Regex("[A-Za-z][A-Za-z0-9_.-]{3,29}")
    /** The box in which a new ID is chosen, as opposed to the one for logging in. */
    fun newIdBox(s:Screen):UiNode? {
        val box=s.nodes.filter{it.edit&&!it.secret&&field(s,it)==Field.ID}.singleOrNull()?:return null
        if(s.nodes.any{it.tap&&!it.edit&&signIn.matches(it.head.trim())&&s.nodes.none{p->p.edit&&field(s,p)==Field.PASSWORD2}})return null
        return box.takeIf{s.nodes.any{rules.containsMatchIn((if(it.edit&&it.filled)"" else it.label)+" "+it.hint)}||s.nodes.any{it.edit&&field(s,it)==Field.PASSWORD2}}
    }
    private val asksFor=Regex("영문|특수 ?(문자|기호)|대/?소문자|대문자|\\d ?(자|글자)? ?(이상|~|∼|-) ?|characters",RegexOption.IGNORE_CASE)
    private val money=Regex("\\bPIN\\b|핀 ?번호|숫자 ?\\d ?자리|\\d ?자리 ?숫자|(결제|간편|송금|계좌|카드|출금).{0,6}비밀번호|송금|출금")
    /** The boxes for a password that is being chosen: not one for logging in, and not a number that guards money. */
    fun newPass(s:Screen):List<UiNode> {
        val b=s.nodes.filter{it.edit&&it.secret&&field(s,it) in listOf(Field.PASSWORD,Field.PASSWORD2)}
        if(b.isEmpty()||b.size>2||s.nodes.any{it.label.length<80&&money.containsMatchIn(it.label)})return emptyList()
        val twice=b.any{field(s,it)==Field.PASSWORD2}
        if(!twice&&s.nodes.any{it.tap&&!it.edit&&signIn.matches(it.head.trim())}||s.nodes.any{Regex("(현재|기존).{0,4}비밀번호").containsMatchIn(it.label+it.hint)})return emptyList()
        return if(twice||s.nodes.any{!it.edit&&it.label.length<200&&asksFor.containsMatchIn(it.label)&&(Regex("비밀번호|영문|특수|문자|password",RegexOption.IGNORE_CASE).containsMatchIn(it.label))})b else emptyList()
    }
    val passSpent=Regex("사용할 ?수 ?없는 ?비밀번호|안전도 ?:? ?(위험|낮음)|password.{0,10}(too weak|not allowed)",RegexOption.IGNORE_CASE)
    private val complains=Regex("\\d ?(자리|글자|자).{0,8}(입니다|이상|이하|이어야|여야|맞)|(입력|확인|선택) ?(하세요|해 ?주세요|하십시오|바랍니다)|올바르|잘못|형식|유효하지|invalid|please (enter|check)|must be|is required",RegexOption.IGNORE_CASE)
    data class Complaint(val text:String,val box:UiNode)
    /** Warnings that were not there before something was typed, each with the box it is about: the one it names, or the one above it. */
    fun complaints(s:Screen,before:Set<String>,seen:List<Pair<String,UiNode?>> = emptyList()):List<Complaint> {
        val boxes=s.nodes.filter{it.edit}
        fun about(text:String,above:UiNode?):UiNode? {
            // "Six digits" alone may be about a date as well as about a code.
            val f=kinds.firstOrNull{it.first!=Field.SEARCH&&(it.first!=Field.CODE||Regex("인증|코드|code",RegexOption.IGNORE_CASE).containsMatchIn(text))&&it.second.containsMatchIn(text)}?.first
            return boxes.firstOrNull{f!=null&&field(s,it)==f}?:above.takeIf{f==null}
        }
        val told=s.nodes.withIndex().filter{(_,n)->!n.edit&&!n.tap}.map{(i,n)->n.label.trim() to s.nodes.subList(0,i).lastOrNull{it.edit}}
        val known=before.map(::squash)
        return (told+seen.map{(t,b)->t.trim() to boxes.firstOrNull{it.n==b?.n}}).filter{(t,_)->t.length in 4..60&&complains.containsMatchIn(t)&&"인증" !in t&&squash(t) !in known}
            .mapNotNull{(t,b)->about(t,b)?.let{Complaint(t,it)}}.distinctBy{it.box.n}
    }
    /** What a warning wants to have in the box instead; the same again when it is right already. */
    fun corrected(text:String,f:Field,me:MyInfo):String? {
        val size=Regex("(\\d{1,2}) ?(자리|글자|자)").find(text)?.groupValues?.get(1)?.toIntOrNull()
        fun day(c:String)=me.birth8.let{if(it.length==8)it.take(4)+c+it.substring(4,6)+c+it.takeLast(2) else it}
        return when(f){
            Field.BIRTH->when{Regex("(yyyy|\\d{4})-(mm|\\d{2})",RegexOption.IGNORE_CASE).containsMatchIn(text)->day("-");Regex("(yyyy|\\d{4})\\.(mm|\\d{2})",RegexOption.IGNORE_CASE).containsMatchIn(text)->day(".");size==6->me.birth;else->me.birth8}
            Field.PHONE->if(Regex("(하이픈|[‘'\"]?-[’'\"]?)( ?기호)?(을|를)? ?(포함|넣)|\\d{3}-\\d{3,4}-\\d{4}").containsMatchIn(text))me.shown(MyInfo.Item.PHONE) else me.phone
            Field.NAME->me.name;Field.EMAIL->me.email
            else->null
        }?.takeIf{it.isNotEmpty()}
    }
    private val joined=Regex("회원이? ?되신|회원 ?가입(이|을)? ?(완료|축하|환영|되었|됐)|가입(이|을)? ?(완료되|완료했|축하|환영)|account (has been |was )?created|welcome aboard",RegexOption.IGNORE_CASE)
    private val finish=words("(회원 ?)?가입 ?완료|완료|확인|닫기|시작하기|.{1,8} ?시작하기|(홈|메인)(으로)?.{0,6}|done|ok|start|get started")
    private val notNow=words("나중에( ?(하기|할게요))?|다음에( ?(하기|할게요))?")
    /** A window that says welcome and offers more work, such as writing a resume: the button that leaves it for later. */
    fun thanked(s:Screen):UiNode? {
        if(terms(s)||pays(s)||s.nodes.none{it.label.length<80&&joined.containsMatchIn(it.label)&&!it.tap})return null
        return s.nodes.firstOrNull{it.tap&&!it.edit&&notNow.matches(it.head.trim())}
    }
    /** The page that says the account is there, and its last button. */
    fun welcome(s:Screen):UiNode? {
        if(s.nodes.any{it.edit}||terms(s)||pays(s)||s.nodes.none{it.label.length<80&&joined.containsMatchIn(it.label)&&!it.tap})return null
        return s.nodes.lastOrNull{it.tap&&!it.edit&&it.checked==null&&finish.matches(it.head.trim())}
    }
    fun ends(n:UiNode)=finish.matches(n.head.trim())
    /** The owner's own name, ID or address on the app's pages: whoever sees that is logged in. */
    fun mine(s:Screen,me:MyInfo?,id:String):Boolean {
        val n=me?.name.orEmpty();val hidden=if(n.length>1&&n.all{it in '가'..'힣'})Regex(Regex.escape(n.take(1))+"[*○]{1,3}"+(if(n.length>2)Regex.escape(n.takeLast(1)) else "")) else null
        val known=listOf(n,id,me?.email.orEmpty()).filter{it.length>1}
        return s.nodes.none{it.edit}&&s.nodes.any{b->b.label.length<80&&(known.any{it in b.label}||hidden?.containsMatchIn(b.label)==true)}
    }
    fun idSpent(s:Screen)=s.nodes.any{!it.edit&&it.label.length<80&&spent.containsMatchIn(it.label)}
    /** Easy to read out, and hardly ever taken: three syllables and four digits. Nothing of the owner is in it. */
    fun newId(r:java.util.Random=java.security.SecureRandom()):String=(1..3).joinToString(""){"bdghjkmnprst"[r.nextInt(12)].toString()+"aeiou"[r.nextInt(5)]}+(1000+r.nextInt(9000))
    // A box to tick is never the button to go on with, whatever it says.
    private fun button(s:Screen,r:Regex)=s.nodes.filter{it.tap&&!it.edit&&it.checked==null&&it.cls!=".CheckBox"&&it.cls!=".RadioButton"&&r.matches(it.head.trim(' ','.','!'))}
    /** A screen that is in no table, from what is on it. Null when that is not enough. */
    fun guess(s:Screen,ko:Boolean,agreed:Boolean,mine:String=""):Step? {
        fun t(a:String,b:String)=if(ko)a else b
        if(permission(s)){
            val text=s.nodes.joinToString(" "){it.label}
            val said=why.firstOrNull{it.first.containsMatchIn(text)}?.second?:("휴대폰이 허락을 묻는 창이에요. 앱을 쓰는 데 필요하면 ‘허용’을 누르세요." to "Your phone asks for permission. Press Allow if the app needs it.")
            val at=listOf("permission_allow_foreground_only_button","permission_allow_button","permission_allow_all_button").firstNotNullOfOrNull{b->s.nodes.firstOrNull{it.id.endsWith(b)}}
            return Step("허락 "+said.second.hashCode(),"wait",t(said.first,said.second),at)
        }
        // Accounts made before: the one with the number of this phone.
        if(mine.isNotEmpty()&&s.nodes.none{it.edit}&&s.nodes.any{Regex("(어떤|어느) 계정|계정을 (선택|골라)|choose.{0,6}account",RegexOption.IGNORE_CASE).containsMatchIn(it.label)})
            s.nodes.firstOrNull{it.tap&&it.head.filter(Char::isDigit)==mine}?.let{return Step("이어 가기","wait",t("전에 이 번호로 만든 계정이 있어요. 그것을 누르세요.","There is an account with this number. Press it."),it)}
        // The places near by, the nearest one first.
        s.nodes.indexOfFirst{!it.tap&&Regex("(지금|현재) 있는 (동네|위치|곳)|(근처|가까운|주변) 동네").matches(it.head.trim())}.takeIf{it>=0}?.let{i->
            s.nodes.drop(i+1).take(2).firstOrNull{it.tap&&!it.edit&&it.label.isNotBlank()}?.let{return Step("이어 가기","wait",t("지금 있는 곳은 ‘"+it.head+"’이에요. 누르세요.","You are in “"+it.head+"”. Press it."),it)}}
        val boxes=s.nodes.filter{it.edit}.map{it to field(s,it)}.filter{it.second!=Field.SEARCH}
        val left=boxes.firstOrNull{!full(it.first,it.second)}
        val agree=s.nodes.firstOrNull{!it.edit&&it.checked!=true&&it.head.length<60&&it.label.length<200&&all.containsMatchIn(it.head)&&(it.tap||it.checked!=null)}
            // Some lists have no line for all of them, or it cannot be pressed.
            ?:required(s).firstOrNull()
        // Terms at the top of a form are dealt with before its boxes.
        if(left!=null&&agree!=null&&!agreed&&s.nodes.indexOf(agree)<s.nodes.indexOf(left.first)&&required(s).isNotEmpty())
            return Step("약관","ask",t("약관이 나왔어요. 모두 동의할까요?","These are the terms. Agree to all?"),agree,t("‘필수’라고 적힌 것을 하나씩 누르세요.","Press each one marked required."),agree)
        if(left!=null){
            // A code can only be typed once it has been asked for.
            if(left.second==Field.CODE)button(s,send).firstOrNull()?.let{return Step("번호 받기","wait",t("‘"+it.head+"’를 누르면 문자로 숫자가 와요.","Press “"+it.head+"” to get the code by text."),it)}
            // The box the owner is in comes first.
            val mine=boxes.firstOrNull{it.first.focused&&!full(it.first,it.second)}?:left
            return Step("칸 "+mine.second+" "+boxes.indexOf(mine),"wait",t(mine.second.ko,mine.second.en).let{x->if(mine.second==Field.OTHER&&mine.first.hint.isNotBlank())t("‘"+mine.first.hint.take(40)+"’ 칸을 채워 주세요.","Fill in “"+mine.first.hint.take(40)+"”.") else x},mine.first)
        }
        if(agree!=null&&!agreed)return Step("약관","ask",t("약관이 나왔어요. ‘필수’라고 적힌 것만 동의하면 쓸 수 있어요. 모두 동의하면 빠르지만 광고 소식도 올 수 있어요. 모두 동의할까요?","These are the terms. Only the ones marked required are needed. Agreeing to all is quicker but may bring advertising. Agree to all?"),agree,
            t("‘필수’라고 적힌 것을 하나씩 누른 뒤, 아래 단추를 누르세요.","Press each one marked required, then the button below."),agree)
        val go=button(s,next).lastOrNull()
        if(boxes.any{it.second==Field.PHONE||it.second==Field.EMAIL}&&boxes.none{it.second==Field.CODE})button(s,send).firstOrNull()?.let{return Step("번호 받기","wait",t("‘"+it.head+"’을(를) 누르면 문자로 숫자가 와요.","Press “"+it.head+"” to get the code by text."),it)}
        if(boxes.isNotEmpty()||agree!=null||s.nodes.any{it.checked!=null&&all.containsMatchIn(it.label)})
            return if(go!=null)Step("단추 "+go.head,"wait",t("다 됐으면 ‘"+go.head+"’을 누르세요.","When it is all filled in, press “"+go.head+"”."),go) else null
        // Kakao says first what the app wants to know; the consent comes on the page after it.
        if(s.app=="com.kakao.talk"&&s.nodes.none{it.checked!=null}&&s.nodes.any{Regex("추가 ?정보|본인 ?(확인|인증)").containsMatchIn(it.label)})
            button(s,words("계속하기|계속")).singleOrNull()?.let{return Step("이어 가기","wait",t("‘"+it.head+"’를 누르면 다음으로 가요.","Press “"+it.head+"” to go on."),it)}
        // The code stands in boxes of the app's own making, one digit in each: only the button is left.
        if(s.nodes.none{it.edit}&&s.nodes.count{Regex("\\d").matches(it.label.trim())&&!it.tap}>=4&&s.nodes.any{"인증번호" in it.label.replace(" ","")})
            button(s,words("확인|다음|인증하기|완료")).lastOrNull()?.let{return Step("이어 가기","wait",t("‘"+it.head+"’을 누르세요.","Press “"+it.head+"”."),it)}
        // A window with nothing in it but a sentence and one button.
        s.nodes.filter{it.tap&&!it.edit}.singleOrNull()?.takeIf{n->s.nodes.none{it.cls==".WebView"||it.checked!=null}&&words("확인|닫기|알겠어요|ok|close|got it").matches(n.head.trim())&&s.nodes.count{it.label.isNotBlank()}<6&&!pays(s)}?.let{return Step("이어 가기","wait",t("‘"+it.head+"’을 누르면 닫혀요.","Press “"+it.head+"” to close it."),it)}
        button(s,later).firstOrNull()?.let{return Step("건너뛰기 "+it.head,"wait",t("지금 안 해도 되는 화면이에요. ‘"+it.head+"’를 누르면 넘어가요.","This can be left for later. Press “"+it.head+"”."),it)}
        return null
    }
    private val must=Regex("[(\\[（]? ?(필수|required) ?[)\\]）]",RegexOption.IGNORE_CASE)
    private val may=Regex("선택[)\\]）]|optional",RegexOption.IGNORE_CASE)
    /** The consents an app cannot do without, one line each. */
    fun required(s:Screen):List<UiNode> {
        // Some web pages do not tell whether a box is ticked, only that it is one.
        fun box(n:UiNode)=!n.edit&&(n.checked!=null||n.cls==".CheckBox")
        // Some have a box that only says "agree", and the words next to it, which open the text of the terms.
        fun named(n:UiNode)=must.containsMatchIn(n.label)||may.containsMatchIn(n.label)
        // A box with a name of its own ("agree to all ...") is judged by that, not by the line after it.
        fun beside(i:Int)=if(named(s.nodes[i])||s.nodes[i].label.trim().length>8)s.nodes[i].label else s.nodes.drop(i+1).take(2).takeWhile{!box(it)&&!it.edit}.joinToString(" "){it.label}
        s.nodes.filter{it.must}.takeIf{it.isNotEmpty()}?.let{own->return own.filter{it.checked!=true}}
        fun needed(w:String)=!all.containsMatchIn(w.trim().take(16))&&must.containsMatchIn(w)&&!may.containsMatchIn(w)
        val apart=s.nodes.indices.any{box(s.nodes[it])&&!named(s.nodes[it])&&beside(it).let{w->must.containsMatchIn(w)||may.containsMatchIn(w)}}
        return s.nodes.withIndex().filter{(i,n)->if(box(n))n.checked!=true&&n.label.length<90&&needed(beside(i))
            else !apart&&!n.edit&&n.tap&&n.label.length<90&&needed(n.label)}.map{it.value}
    }
    /** A page of terms, whatever has been ticked on it. */
    fun terms(s:Screen)=s.nodes.any{it.must||!it.edit&&must.containsMatchIn(it.label)&&(it.tap||it.checked!=null)}
    /** Marks the terms that the table knows to be required. */
    fun marked(s:Screen,t:StartTable):Screen {
        val names=t.must?.map(::squash)?:return s
        return if(s.nodes.none{squash(it.label) in names})s else s.copy(nodes=s.nodes.map{if((it.cls==".CheckBox"||it.checked!=null)&&squash(it.label) in names)it.copy(must=true) else it})
    }
    /** Whether a button agrees to everything at once. */
    fun whole(n:UiNode?)=n!=null&&(all.containsMatchIn(n.label)||n.label.isBlank()&&n.checked!=null)
    private val hush=Regex("(다시|그만|안) ?보(지|기)|보지 ?않(기|음)|오늘 ?(하루|은) ?|\\d+ ?일(간| ?동안)|don.t show again",RegexOption.IGNORE_CASE)
    private val shut=words("닫기( ?버튼)?|close( button)?")
    private val refuse=words("안 ?받고 나가기|(혜택 ?)?받지 ?않(기|을게요)|관심 ?없(음|어요)|괜찮아요|no,? thanks")
    /** The button that closes an advertisement: only where the same window also offers not to show it again. */
    private val leaving=Regex("다음에 ?(진행|하)|(가입|인증|작성|입력).{0,14}(취소|중단|그만)|나가시겠|종료하시겠")
    private val stay=Regex("취소|아니[오요]|계속( ?(하기|진행))?")
    private val yes=Regex("확인|예|네|인증( ?하기)?")
    /** A small question of the app that needs no asking: whether to give up the form (no), or to send the code to the owner's own number (yes). */
    fun answer(s:Screen,phone:String):UiNode? {
        if(s.nodes.any{it.edit}||s.nodes.count{it.label.isNotBlank()}>7)return null
        val text=s.nodes.filter{!it.tap}.joinToString(" "){it.label}
        fun button(r:Regex)=s.nodes.firstOrNull{it.tap&&r.matches(it.head.trim())}
        if(leaving.containsMatchIn(text))return button(stay)
        if(Regex("인증.{0,6}(완료|되었|성공)").containsMatchIn(text)&&s.nodes.count{it.tap}==1)return button(yes)
        val own=phone.filter(Char::isDigit)
        return if(own.length>=10&&"인증하시겠" in text&&own in text.filter(Char::isDigit))button(yes) else null
    }
    private val check=Regex("(인증 ?번호 ?)?확인|인증( ?(하기|확인|완료))?")
    /** The button that belongs to the box the code was put into. */
    fun codeDone(s:Screen,code:String):UiNode? {
        val i=s.nodes.indexOfFirst{it.edit&&it.label.filter(Char::isDigit)==code}
        return if(i<0)null else s.nodes.drop(i+1).take(3).takeWhile{!it.edit}.firstOrNull{it.tap&&check.matches(it.head.trim())}
    }
    fun advert(s:Screen):UiNode? {
        // A window laid over the app by its message service: the button to close is the one inside it.
        val over=s.nodes.indexOfFirst{Regex("in_?app_?message",RegexOption.IGNORE_CASE).containsMatchIn(it.id)}
        if(over>=0)s.nodes.drop(over+1).firstOrNull{it.tap&&!it.edit&&shut.matches(it.head.trim())}?.let{return it}
        // A search box may still be there behind the window, so only the place next to the "not again" text counts.
        val at=s.nodes.indices.filter{hush.containsMatchIn(s.nodes[it].label)&&s.nodes[it].label.length<24}
        // An offer that costs money has a line for turning it down, further away from the "not again" text.
        if(at.isNotEmpty())s.nodes.firstOrNull{it.tap&&!it.edit&&refuse.matches(it.head.trim())}?.let{return it}
        return s.nodes.withIndex().lastOrNull{(i,n)->n.tap&&!n.edit&&shut.matches(n.head.trim())&&at.any{kotlin.math.abs(it-i)<=6}}?.value
    }
    /** The boxes on a screen that still need something; null when there are no boxes. */
    fun missing(s:Screen):List<UiNode>? = s.nodes.filter{it.edit}.map{it to field(s,it)}.filter{it.second!=Field.SEARCH}.takeIf{it.isNotEmpty()}?.filter{!full(it.first,it.second)}?.map{it.first}
    /** What has to stand still before a screen is judged: a clock that counts down does not matter, what is being typed does. */
    fun still(s:Screen)=shape(s)*31+s.nodes.filter{it.edit}.joinToString("|"){it.label}.hashCode()
    /** The shape of a screen, without what is typed or counted in it. */
    fun shape(s:Screen)=(s.app+s.nodes.filter{it.own||it.tap||it.edit}.joinToString("|"){it.id+(if(it.edit)"" else it.label.filterNot{c->c.isDigit()}.take(24))}).hashCode()
    /** For the chat AI: the words on the screen, never what the owner typed. */
    fun plain(s:Screen)=s.nodes.filter{it.label.isNotBlank()||it.edit}.filter{it.own||it.tap}.take(120).joinToString("\n"){n->
        when{n.secret->"[비밀번호 칸]";n.edit->"[입력칸] "+n.hint.take(60)+(if(n.filled)" (채워짐)" else " (비어 있음)");else->(if(n.tap)"[단추] " else "")+hide(n.label.replace('\n',' ').take(120))+(n.checked?.let{if(it)" (선택됨)" else " (선택 안 됨)"}?:"")}}.take(6000)
    /** Long numbers and addresses on a screen are the owner's own. */
    internal fun hide(s:String)=s.replace(Regex("[\\w.+-]+@[\\w.-]+"),"(이메일)").replace(Regex("\\+?\\d[\\d -]{6,}\\d"),"(번호)")
}

/** Leads the owner through. It does not follow a fixed order: whatever screen comes up is looked up and dealt with. */
class StartGuide(phone:StartStage,private val table:StartTable,private var account:String="",private val ko:Boolean=true,private val helper:StartHelper?=null,
    private val limitMs:Long=40*60_000L,private val quietMs:Long=8*60_000L,private val me:MyInfo?=null) {
    private val stage=object:StartStage by phone{override suspend fun screen()=StartTalk.marked(phone.screen(),table)}
    private val trail=mutableListOf<String>()
    private fun t(a:String,b:String)=if(ko||b.isBlank())a else b
    private fun end(status:String,text:String,at:String="")=StartResult(status,text,at=at,trail=trail.toList())
    /** Apps that take part in signing up: the phone's own windows, browsers, and the apps whose account is used. */
    private fun ours(p:String)=p==table.pkg||StartTalk.permission(Screen(p,emptyList()))||p in setOf("com.google.android.gms","com.android.chrome","com.sec.android.app.sbrowser","com.kakao.talk","com.nhn.android.search","android",
        "com.sktelecom.tauth","com.kt.ktauth","com.lguplus.smartotp","com.android.settings","com.google.android.webview","com.samsung.android.samsungpassautofill")

    /** Presses something that is to be chosen, and looks whether it is. A web page answers a click with yes and often does nothing; there a touch is needed. */
    private suspend fun press(n:UiNode):Boolean {
        suspend fun on():Boolean? {stage.pause(450);return stage.screen().nodes.firstOrNull{it.id==n.id&&it.label==n.label&&it.checked!=null}?.checked}
        val web=n.checked==null||':' !in n.id
        for(finger in listOf(web,!web)){
            if(!(if(finger)stage.touch(n) else stage.tap(n)))continue
            // Without a mark to look at, one press has to do. Nothing is read then: a web page that is read while it loads stays empty (WebView 134).
            if(n.checked==null)return true
            if(on()!=false)return true
        }
        return false
    }
    /** Presses only the consents that are needed, further down the list as well. */
    private suspend fun required():Int {
        var count=0;val done=HashSet<String>()
        for(page in 0..4){
            for(k in 0..14){
                val n=StartTalk.required(stage.screen()).firstOrNull{val k=it.id+AppTalk.squash(it.label);k !in done&&(it.checked!=null||k !in ticked)}?:break
                val k=n.id+AppTalk.squash(n.label);done+=k;ticked+=k;count++
                press(n)
            }
            if(!stage.scroll())break
            stage.pause(500)
        }
        return count
    }
    /** Asks once, then agrees for the owner. Null when nothing was chosen. */
    private suspend fun consent(s:Screen,whole:UiNode,say:String):Boolean? {
        // The owner has confirmed the details once and wants the rest done without questions: the required ones, never advertising.
        if(auto){
            if(StartTalk.required(s).isNotEmpty()){stage.tell(t("꼭 필요한 약관만 동의할게요. 광고는 빼 놓을게요.","I will agree to the required terms only, not to advertising."));trail+="필수 "+required()+"개";return true}
            if(!StartTalk.extra(s)){stage.tell(t("약관에 동의할게요.","I will agree to the terms."),whole);press(whole);return true}
        }
        if(StartTalk.required(s).isEmpty())return stage.choose(say,t("직접 고를게요","I will choose"),t("모두 동의","Agree to all"),whole)?.also{if(it)stage.tap(whole)}
        return stage.choose(t("약관이에요. 꼭 필요한 ‘필수’만 제가 골라 누를까요? 광고 동의는 빼 놓을게요.","These are the terms. Shall I press only the required ones and leave out advertising?"),
            t("직접 고를게요","I will choose"),t("필수만 동의","Only the required"),null)?.also{if(it)trail+="필수 "+required()+"개"}
    }

    private val tried=HashSet<String>()
    /** Boxes pressed that do not tell their state: a second press would take it back. */
    private val ticked=HashSet<String>()
    /** "Agree to all" buttons that have been dealt with, also when the page around them changes. */
    private val settled=HashSet<String>()
    private val warned=HashSet<String>()
    /** The check failed with what is on the form: it is not sent again until something is different. Five failures lock it. */
    private var failed=false
    private var halves=0
    /** A page of nothing but terms was left with its button. If it comes back its boxes are empty again. */
    private var leftTerms=false
    /** KakaoTalk did not get through, so the mobile number is used. */
    private var phone=false
    /** The button that led to the page now open, when that page is a web page. */
    private var led=""
    private var redone=0
    /** A code that is in its box and whose button has not been pressed yet. */
    private var unsent=""
    private suspend fun confirmCode(s:Screen):Boolean {
        val b=StartTalk.codeDone(s,unsent)?:return false
        unsent="";trail+="인증번호 확인 누름";press(b)
        // What was pressed in vain before can be pressed again now.
        pressed.keys.removeAll{it.startsWith("단추")||it.startsWith("바닥")}
        stage.settle(500,700,3000);return true
    }
    /** The new ID on this form, and how many were made up. */
    private var chosen="";private var made=0
    /** The password on the form is the one SSAI put there, how many were made, and what is logged in with. */
    private var typed=false;private var passes=0;private var login=""
    private var looked=0
    /** What stood on the page before anything was typed, what was typed, and what a warning wanted instead. */
    private val before=HashSet<String>();private val wrote=HashSet<String>();private val fixed=HashMap<StartTalk.Field,String>();private val mended=HashMap<StartTalk.Field,Int>()
    private var pressAt=0L;private var pressBoxes=-1;private var sightedAt=0L
    private fun digits(v:String)=v.filter(Char::isDigit)
    private fun wanted(s:Screen,n:UiNode,m:MyInfo)=StartTalk.known(s,n,m)?.let{fixed[StartTalk.field(s,n)]?:it}
    /** Looks at what the page says to what was typed and puts it right. */
    private suspend fun mend(s:Screen,seen:List<Pair<String,UiNode?>> = emptyList()):Boolean {
        val m=me?:return false
        if(!auto||wrote.isEmpty())return false
        for(c in StartTalk.complaints(s,before,seen)){
            val f=StartTalk.field(s,c.box);val k=mended[f]?:0
            // Only what SSAI typed itself, and an address in use is another matter.
            if(c.box.secret||!c.box.filled||c.box.label.trim() !in wrote||Regex("이미|사용 ?중|중복").containsMatchIn(c.text))continue
            val v=StartTalk.corrected(c.text,f,m)?:continue
            if(k>=3){if(warned.add(c.text)){trail+="경고 남음";stage.tell(t("‘"+c.text.take(40)+"’라고 나오는데 고쳐지지 않아요. 이 칸을 봐 주세요.","It says “"+c.text.take(40)+"”. Please look at this box."),c.box);stage.pause(4000)};continue}
            mended[f]=k+1;fixed[f]=v;wrote+=v;trail+="경고 읽고 다시 넣음"
            stage.tell(t("‘"+c.text.take(40)+"’라고 나와서 다시 넣을게요.","It says “"+c.text.take(40)+"”, so I will type it again."),c.box);beat(1200)
            stage.retype(c.box,v);stage.settle(400,600,2000)
            pressed.keys.removeAll{it.startsWith("번호 받기")||it.startsWith("단추")};return true
        }
        return false
    }
    /** The app has said that the account is there. */
    private var welcomed=0;private var again=false
    private fun joining()=trail.any{it.startsWith("채움")||"만듦" in it||"씀" in it||it.startsWith("필수")||"카카오" in it}
    private fun inApp():StartResult {
        // An account without an ID of its own is known by what was typed to get it.
        if(chosen.isEmpty()&&login.isNotEmpty()&&trail.any{it=="가입 완료 화면"})stage.keepId(table.pkg,table.app,login)
        return end("됨",t(table.app+"에 가입하고 로그인된 것까지 확인했어요.","You have signed up for "+table.app+" and are logged in."),"로그인됨")
    }
    /** Time for a sentence to be seen. Whoever wants it done without questions does not wait for it. */
    private suspend fun beat(ms:Long)=stage.pause(if(auto)minOf(ms,350) else ms)
    /** After a button on a web page the next page is left alone until it is there. */
    private suspend fun load(s:Screen,name:String){if(s.nodes.any{it.cls==".WebView"}){led=if("가입" in name.take(16))"" else name
        // Once a page has stayed empty because it was read too early, the next ones get the full time.
        if(redone>0)stage.pause(7500) else stage.settle(1200,900,7500)} else led=""}
    /** Buttons that lead on, up to the one that signs up. Paying and passwords stay with the owner. */
    private val goOn=Regex("단추 (다음|다음으로|확인|완료|(입력|인증|가입) ?완료|인증 ?확인|(본인 ?)?인증하기|계속|계속하기|동의|동의하기|동의하고 ?.{2,6}|(회원 ?)?가입|가입하기|가입 ?완료하기|(.{1,8} )?시작하기|next|continue|agree|sign ?up)",RegexOption.IGNORE_CASE)
    private val auto=me?.confirmed==true
    /** Everything typed on this screen is what the owner has confirmed, or the code that came. */
    private fun own(s:Screen):Boolean {
        val m=me?:return false
        if(StartTalk.pays(s))return false
        val boxes=s.nodes.filter{it.edit&&StartTalk.field(s,it)!=StartTalk.Field.SEARCH}
        // A page with nothing but terms: every one that is required has been ticked.
        if(boxes.isEmpty())return auto&&StartTalk.required(s).all{it.id+AppTalk.squash(it.label) in ticked}
        return boxes.all{n->when(StartTalk.field(s,n)){
            StartTalk.Field.NAME->n.label.trim()==m.name
            // One box may take either, and the number may stand behind that of the country.
            StartTalk.Field.PHONE,StartTalk.Field.EMAIL->n.label.trim()==m.email||StartTalk.sameNumber(n.label,m.phone)
            StartTalk.Field.CODE->n.label.count(Char::isDigit)>=4
            // The owner has typed it, and has stopped typing. What it is stays unread.
            StartTalk.Field.PASSWORD,StartTalk.Field.PASSWORD2->auto&&account!="old"&&n.filled&&(typed||stage.quiet()>4000)
            StartTalk.Field.ID->chosen.isNotEmpty()&&n.label.trim()==chosen
            // The app has put a name for others to see there itself.
            StartTalk.Field.NICK->auto&&n.filled
            else->wanted(s,n,m)?.let{n.secret||digits(n.label)==digits(it)}==true
        }}
    }
    /** Does what needs no asking: a code that has come, and the details the owner has confirmed. True when something was done. */
    private suspend fun help(s:Screen,agreed:Boolean):Boolean {
        stage.code()?.let{(digits,from)->
            val to=StartTalk.codeBoxes(s,digits.length)
            if(to.isNotEmpty()){
                stage.codeUsed()
                val ok=if(to.size==1)stage.fill(to[0],digits) else to.withIndex().all{(i,n)->stage.fill(n,digits[i].toString())}
                trail+=if(ok)"인증번호 넣음" else "인증번호 못 넣음"
                stage.pause(500)
                stage.tell(if(ok)t("$from 온 인증번호를 넣었어요.","I filled in the code that came.") else t("인증번호는 "+digits.toList().joinToString(" ")+"예요. 직접 넣어 주세요.","The code is "+digits.toList().joinToString(" ")+". Please type it."),if(ok)null else to[0])
                if(ok){
                    stage.settle(300,500,1800)
                    // Without this the number does not count, however right it is. A window may be over it just now.
                    if(auto&&to.size==1){unsent=digits;confirmCode(stage.screen())}
                } else stage.pause(9000);return true
            }
        }
        if(stage.code()==null&&StartTalk.codeBoxes(s,6).isNotEmpty()&&stage.sealed(table.app)){
            stage.tell(t("인증번호가 카카오톡에 왔어요. 열어서 보고 올게요.","The code came to KakaoTalk. I will look there."))
            trail+=if(stage.peek(table.pkg))"카카오톡에서 번호 읽음" else "카카오톡에서 번호 못 찾음"
            return true
        }
        if(me==null||StartTalk.permission(s))return false
        // The terms come first where they are at the top: once something is typed they are out of sight.
        if(StartTalk.guess(s,ko,agreed)?.let{it.go=="ask"&&it.key!=null}==true)return false
        if(auto&&account!="old"&&stage.now()-since>700)StartTalk.newIdBox(s)?.let{b->
            val now=b.label.trim();val spent=StartTalk.idSpent(s)
            if(b.filled&&!spent&&now!=chosen&&StartTalk.idForm.matches(now)){
                // The one the app proposes is free for certain.
                chosen=now;stage.keepId(table.pkg,table.app,now);trail+="추천 아이디 씀"
                stage.tell(t("아이디는 ‘$now’로 할게요. 제가 기억해 둘게요.","The ID will be “$now”. I will remember it."),b);beat(1500);return true
            }
            if((!b.filled||spent)&&made<4){
                made++;val id=StartTalk.newId()
                if(stage.fill(b,id)){
                    chosen=id;stage.keepId(table.pkg,table.app,id);trail+="아이디 만듦"
                    stage.tell(t("아이디를 ‘$id’로 만들었어요. 제가 기억해 둘게요.","I made the ID “$id” and will remember it."),b);stage.settle(500,600,2000);return true
                }
            }
        }
        if(auto&&account!="old"&&stage.now()-since>700)StartTalk.newPass(s).takeIf{it.isNotEmpty()}?.let{b->
            val bad=typed&&s.nodes.any{!it.edit&&it.label.length<60&&StartTalk.passSpent.containsMatchIn(it.label)}
            if((b.any{!it.filled}||bad)&&passes<4){
                passes++
                val rule=PassMaker.rule(s.nodes.filter{!it.edit&&it.label.length<300}.joinToString(" "){it.label}.replace('\n',' '))
                val v=stage.pass(table.pkg).takeIf{!bad&&PassMaker.fits(it,rule)}?:PassMaker.make(if(bad)rule.copy(min=minOf(rule.max,maxOf(rule.min,10)+2)) else rule)
                // Kept first: a password nobody knows would lock the owner out.
                if(stage.keepPass(table.pkg,table.app,chosen.ifEmpty{login},v)&&b.all{n->stage.fill(n,v).also{stage.pause(250)}}){
                    typed=true;trail+="비밀번호 만듦"
                    stage.tell(t("앱 조건에 맞춰 비밀번호를 만들어 넣었어요. 설정의 ‘개인 인증 정보’에서 볼 수 있어요.","I made a password that fits and filled it in. You can see it in Settings."));stage.settle(500,600,2000);return true
                }
            }
        }
        val form=StartTalk.shape(s);val done=mutableListOf<String>()
        var open=""
        if(me.carrier.isNotEmpty()&&StartTalk.halfRead(s)&&halves<(if(s.nodes.any{it.edit&&StartTalk.field(s,it)==StartTalk.Field.RRN})4 else 1)){halves++;trail+="덜 읽힌 화면";stage.wake();stage.pause(1800);return true}
        // Before anything is typed: the keyboard moves everything about.
        StartTalk.carrier(s,me)?.let{if(tried.add("$form carrier")||tried.add("$form carrier again")){if(press(it)){failed=false;done+=t("통신사","phone company")} else open=it.head}}
        if(done.isEmpty())StartTalk.otherCarrier(s,me)?.let{if(tried.count{k->k.endsWith(" company")}<4&&tried.add("$form company")){
            trail+="통신사 목록 열기";stage.tell(t("통신사를 ‘"+me.carrier+"’(으)로 바꿀게요.","I will change the phone company to "+me.carrier+"."),it);stage.pause(700);press(it);stage.pause(900);return true}}
        StartTalk.sex(s,me)?.let{(it,other)->if(tried.add("sex "+it.id+it.head)){
            val ok=if(!stage.same(it,other))press(it) else if(!table.stacked)false else if(it.n<other.n)stage.beside(it) else stage.touch(it)
            if(ok){done+=t("성별","sex")+" ‘"+it.head+"’";stage.pause(400)} else open=it.head
        }}
        if(open.isNotEmpty()){stage.tell(t("‘$open’은(는) 직접 눌러 주세요.","Please press “$open” yourself."));stage.pause(5000);return true}
        // Something was pressed: the boxes are looked up again on the next round.
        if(done.isEmpty())for((i,n) in s.nodes.filter{it.edit}.withIndex()){
            val f=StartTalk.field(s,n)
            // A nickname from the account used is no name for a contract or a resume: the confirmed one goes there.
            val nick=f==StartTalk.Field.NAME&&n.filled&&me.name.isNotEmpty()&&n.label.trim()!=me.name
            // Half a date, or digits from another time.
            val odd=n.filled&&!n.secret&&f in listOf(StartTalk.Field.BIRTH,StartTalk.Field.RRN)&&wanted(s,n,me)?.let{digits(it)!=digits(n.label)}==true
            if(StartTalk.full(n,f)&&!nick&&!odd||!tried.add("$form $i"))continue
            val v=wanted(s,n,me)?:continue
            // It is there already, as the one digit after a date: typing it again sets some forms off once more.
            if(n.filled&&(n.label.trim()==v||v.all(Char::isDigit)&&n.label.filter(Char::isDigit)==v))continue
            if(wrote.isEmpty()||done.isEmpty())before+=s.nodes.filter{!it.edit}.map{it.label.trim()}
            if(stage.fill(n,v)){wrote+=v;if(f==StartTalk.Field.EMAIL||f==StartTalk.Field.PHONE&&'@' !in login)login=v
                done+=when(f){StartTalk.Field.NAME->t("이름","name");StartTalk.Field.PHONE->t("전화번호","number");StartTalk.Field.EMAIL->t("이메일","email");else->t("생년월일","date of birth")};stage.pause(250)}
        }
        if(done.isEmpty())return false
        trail+="채움 "+done.distinct().joinToString(","){it.substringBefore(" ‘")}
        stage.tell(t(done.distinct().joinToString(", ")+" 칸을 채웠어요. 맞는지 보세요.","I filled in: "+done.distinct().joinToString(", ")+". Please check."));stage.settle(250,400,if(auto)900 else 1500)
        return true
    }

    private var start=0L;private var step="";private var shape=0;private var calm=0;private var said=0L;private var changed=0L;private var since=0L
    private var entered=false;private var enteredAt=0L;private var entries=0;private var went=false;private var lost=0L;private val woken=HashMap<Int,Int>();private var stirred=0L;private var seen=false;private var acted=-60_000L;private var reopened=0;private var agreed=setOf<Int>();private var own=setOf<String>();private val pressed=HashMap<String,Int>()
    private var hint:StartHint?=null;private var printed=0;private var hinted=0;private var frame:Int?=null
    // Nothing is sent off while the wrong company is chosen, or after it was turned down.
    private fun ready(s:Screen)=!failed&&(me==null||StartTalk.otherCarrier(s,me)==null)
    private suspend fun tell(name:String,words:String,at:UiNode?){
        val now=stage.now()
        if(name!=step){step=name;said=now;trail+=name;stage.tell(words,at);frame=at?.n}
        // Said again now and then, for somebody who has lost the thread.
        else if(now-said>45_000&&now-changed>20_000){said=now;stage.tell(words,at)}
        else if(at?.n!=frame){frame=at?.n;stage.tell(words,at,false)}
    }
    /** The app is on its own pages. Null while there is more to do. */
    private suspend fun finished(s:Screen,scene:StartScene,now:Long):StartResult? {
        if(table.account!="later"||table.enter.isEmpty())return end("됨",t("이제 "+table.app+"을(를) 쓸 수 있어요.",table.app+" is ready."),scene.name)
        val inside=entered&&table.inside.any{StartTalk.find(s,it,table.pkg)!=null}
        if(inside&&joining())return inApp()
        // After the welcome the place for the account is opened once more, to see whose it is.
        if(welcomed>0&&!again&&entered){again=true;entered=false;went=false;entries=0;lost=0L}
        // Pressed too early or under another window: it is still the first screen, so once more.
        if(!entered||(!inside&&!went&&entries<3&&now-enteredAt>4000&&now-since>700)){
            entered=true;entries++;trail+="로그인 화면으로";step="";stage.tell(t("로그인하는 화면을 열어 볼게요.","I will open the place to log in."),null,entries==1);stage.pause(600)
            for(m in table.enter){acted=stage.now();if(!stage.move(m,table.pkg))break;stage.pause(1200)}
            acted=stage.now()
            stage.pause(1500);enteredAt=stage.now();return null
        }
        if(inside)return end("됨",t(table.app+"에 로그인되어 있어요.","You are logged in to "+table.app+"."),"로그인됨")
        // The way in is not where it was: the words on the screen are looked at once.
        if(!went&&now-enteredAt>4000&&helper!=null&&lost==0L){
            lost=now
            val h=runCatching{helper!!.explain(table.app,StartTalk.plain(s)+"\n(이 화면에서 로그인이나 회원가입으로 들어가는 단추를 찾는 중)")}.onFailure{if(it is kotlinx.coroutines.CancellationException)throw it}.getOrNull()
            if(h!=null&&!h.done){trail+="AI 도움";tell("로그인 찾기",h.say,h.press.takeIf{it.isNotBlank()}?.let{p->s.nodes.firstOrNull{it.tap&&AppTalk.squash(it.label).startsWith(AppTalk.squash(p))}})} else lost=now-200_000
        }
        if(!went&&lost!=0L&&now-lost<180_000){stage.pause(500);return null}
        // The way in was taken and the app is back on its own screens.
        if(now-enteredAt>6000&&now-since>700&&table.look.isNotEmpty()&&looked<2){
            looked++
            for(m in table.look){if(!stage.move(m,table.pkg))break;stage.settle(500,600,2500)}
            val a=stage.screen();val out=a.nodes.any{Regex("로그인( ?해 ?주세요|하세요|하기)?").matches(it.head.trim())}
            if(StartTalk.mine(a,me,chosen))return inApp()
            if(out)return end("확인 안 됨",t(table.app+"에 아직 로그인되지 않았어요.","You are not logged in to "+table.app+" yet."),"로그인 안 됨")
        }
        if(now-enteredAt>6000&&now-since>700)return end(if(table.inside.isEmpty())"됨" else "확인 안 됨",t(table.app+"을(를) 쓸 수 있어요. 로그인이 됐는지는 앱에서 보이는 내 이름으로 확인해 주세요.",table.app+" can be used. Check for your name in the app to see that you are logged in."),step)
        stage.pause(500);return null
        return null
    }
    /** A screen from the table. */
    private suspend fun described(s:Screen,scene:StartScene,now:Long) {
        if(scene.old!=null&&scene.key!=null&&account.isEmpty()){
            // Without asking: if there is an account already, the app will say so.
            if(auto){account="new";return}
            val a=stage.choose(t(table.app+"에 전에 가입한 적이 있나요?","Have you signed up for "+table.app+" before?"),t("처음이에요","First time"),t("가입했어요","I have"))
            account=if(a==true)"old" else "new";trail+="가입한 적 "+(if(a==true)"있음" else "없음");return
        }
        val at=(if(account=="old"&&scene.old!=null)scene.old else scene.key)?.let{StartTalk.find(s,it,table.pkg)}
        val say=StartTalk.named(t(scene.say,scene.en),at,ko);val tries=pressed[scene.name]?:0
        val left=StartTalk.missing(s)
        // What the screen asked for has been done: only the button to go on is left.
        val on=if((scene.go=="wait"&&left?.isEmpty()==true)||(scene.go=="ask"&&tries>0))StartTalk.guess(s,ko,true)?.takeIf{it.name.startsWith("단추")||it.name.startsWith("칸")} else null
        when{
            scene.go=="tap"&&at!=null&&tries<2->{
                pressed[scene.name]=tries+1;trail+=scene.name;step=scene.name;said=now;frame=null
                stage.tell(say,at,true);beat(900);stage.tap(at);stage.settle(300,500,1200)
            }
            // Asked once only: pressing "agree to all" a second time would take it back.
            scene.go=="ask"&&at!=null&&(tries==0||auto&&tries<3&&!StartTalk.whole(at)&&now-since>5000)&&scene.name !in own->{
                trail+=scene.name
                val terms=StartTalk.whole(at)
                // Whoever has KakaoTalk signs up with it: that is not a question.
                val kakao=!terms&&"카카오" in scene.say&&stage.installed("com.kakao.talk")
                val yes=if(terms)consent(s,at,say) else if(kakao){stage.tell(t("카카오톡으로 진행할게요.","I will go on with KakaoTalk."),at,true);stage.pause(1200);true} else if(auto&&!terms){stage.tell(t("제가 누를게요.","I will press it."),at,true);stage.pause(1200);true} else stage.choose(say,t("직접 고를게요","I will choose"),t("네","Yes"),at)
                if(yes==true){pressed[scene.name]=tries+1;if(!terms)stage.tap(at);stage.pause(1200);step=""} else own=own+scene.name
                changed=stage.now()
            }
            on?.at!=null&&goOn.matches(on.name)&&own(s)&&ready(s)&&StartTalk.taken(s)==null&&(pressed[scene.name+" 다음"]?:0)<1&&now-since>900->{
                pressed[scene.name+" 다음"]=1;trail+=scene.name+" 다음";step="";frame=null
                stage.tell(t("맞게 적혀 있어서 다음으로 갈게요.","It is all right, so I will go on."),on.at,true);beat(1100);press(on.at!!);load(s,scene.name+" 다음");acted=stage.now();stage.settle(150,400,900);changed=stage.now()
            }
            on!=null&&on.name.startsWith("단추")&&scene.name !in trail&&step!=scene.name->if(now-since>900)tell(scene.name,t("미리 적힌 것이 맞는지 먼저 보세요. 다르면 고치고, 맞으면 ‘"+on.at?.head.orEmpty()+"’을 누르세요.","Something is filled in already. Check it, change it if wrong, then press “"+on.at?.head.orEmpty()+"”."),on.at)
            auto&&scene.go=="wait"&&(pressed[scene.name+" 끝"]?:0)<1&&now-since>900&&s.nodes.none{it.edit}&&StartTalk.guess(s,ko,true)?.let{it.name=="이어 가기"&&it.at!=null}==true->{
                pressed[scene.name+" 끝"]=1;trail+=scene.name+" 끝";val b=StartTalk.guess(s,ko,true)!!.at!!;stage.pause(700);press(b);acted=stage.now();stage.settle(150,400,900);changed=stage.now()
            }
            // The button the table points at is pressed too, unless something is still to be filled in or it costs something.
            auto&&scene.go=="wait"&&at!=null&&!at.edit&&at.checked==null&&left.isNullOrEmpty()&&(left==null||own(s)&&ready(s))&&StartTalk.safe(s,at.head)&&(pressed[scene.name+" 스스로"]?:0)<2&&now-since>(if((pressed[scene.name+" 스스로"]?:0)==0)900 else 6000)->{
                pressed[scene.name+" 스스로"]=(pressed[scene.name+" 스스로"]?:0)+1;trail+=scene.name+" 스스로";step="";frame=null
                stage.tell(t("‘"+at.head.take(20)+"’을(를) 누를게요.","I will press “"+at.head.take(20)+"”."),at);beat(1000);stage.tap(at);load(s,scene.name);acted=stage.now();stage.settle(150,400,900);changed=stage.now()
            }
            on!=null->if(step==scene.name&&said>changed-1&&now-changed<20_000){} else if(on.name==step||now-since>(if(on.name.startsWith("단추"))2500 else 900))tell(on.name,on.say,on.at)
            scene.go=="ask"&&scene.name in own&&scene.other.isNotEmpty()->tell(scene.name,t(scene.other,scene.otherEn),null)
            scene.go=="ask"&&tries>0->if(now-since>4000)tell(scene.name+" 다시",t("화면이 그대로면 표시한 곳을 직접 눌러 주세요.","If nothing changed, press the framed place yourself."),at)
            else->tell(scene.name,say,at?:left?.firstOrNull())
        }
        stage.pause(400);return
    }
    /** A screen that can be told from what is on it. False when it cannot. */
    private suspend fun judged(s:Screen,form:Int,dealt:Boolean,now:Long):Boolean {
        StartTalk.refused(s)?.takeIf{it !in warned&&now-since>900}?.let{
            warned+=it;failed=true;trail+="본인확인 안 맞음"
            stage.tell(t("적은 내용이 통신사에 있는 것과 다르대요. 이름, 생년월일, 통신사, 번호를 봐 주세요. 틀린 것을 고친 다음 직접 눌러 주세요.","What is written is not what the phone company has. Check the name, date of birth, company and number, correct it, then press the button yourself."),s.nodes.lastOrNull{it.tap&&it.head.trim()=="확인"})
            stage.pause(if(auto)2500 else 9000)
            // The window is closed, so that what is wrong can be put right.
            if(auto)s.nodes.lastOrNull{it.tap&&it.head.trim()=="확인"}?.let{press(it);stage.pause(900)}
            ;step="";changed=stage.now()
        }
        // The address belongs to another Kakao account. The app itself often takes a mobile number as well.
        if(auto&&!phone&&s.app=="com.kakao.talk"&&StartTalk.taken(s)!=null&&now-since>900){
            phone=true;trail+="카카오 대신 번호로";stage.tell(t("이 이메일은 다른 카카오계정에서 쓰고 있어요. 휴대폰 번호로 가입할게요.","That address belongs to another Kakao account. I will use the mobile number."));stage.pause(1500)
            for(k in 0..6){if(stage.screen().app==table.pkg)break;stage.move(SkillMove("back"),table.pkg);stage.pause(1500)}
            step="";changed=stage.now();return true
        }
        StartTalk.taken(s)?.takeIf{it !in warned&&now-since>900}?.let{
            warned+=it;trail+="이미 가입됨";if(auto)account="old"
            stage.tell(t("‘"+it.take(40)+"’라고 나왔어요. 전에 가입하셨을 수 있어요. 전에 만든 계정으로 로그인하거나, 그 칸을 다른 것으로 바꿔 주세요.","The app says “"+it.take(40)+"”. You may have an account already: log in with it, or change that box."))
            stage.pause(9000);step="";changed=stage.now()
        }
        val g=StartTalk.guess(s,ko,dealt,me?.phone.orEmpty())
        // Everything is filled in and there is no button: such a page goes on with the key on the keyboard.
        if(g==null&&auto&&ready(s)&&now-since>900&&own(s)&&StartTalk.taken(s)==null)s.nodes.lastOrNull{it.edit&&it.filled}?.let{b->
            // The button may only be hidden behind the keyboard.
            if((pressed["자판 $form"]?:0)<1){pressed["자판 $form"]=1;if(stage.unboard()){trail+="자판 닫기";stage.pause(900);changed=stage.now();return true}}
            // It is there to the eye, but the web page does not tell of it.
            if(s.nodes.any{it.cls==".WebView"}&&s.nodes.any{!it.edit&&it.label.length<24&&Regex("성별.{0,6}선택").containsMatchIn(it.label)}&&(pressed["성별 $form"]?:0)<3){
                // A sheet to choose from lies over the page and has not been read yet: what is at the bottom of it is not a button to go on.
                pressed["성별 $form"]=(pressed["성별 $form"]?:0)+1;trail+="성별 창 다시 읽기";println("SSAI_SCREEN "+s.app+"\n"+StartTalk.plain(s).take(3500));stage.settle(800,700,2500);if((pressed["성별 $form"]?:0)==2)stage.wake();changed=stage.now();return true}
            if(s.nodes.any{it.cls==".WebView"}&&(pressed["바닥 단추 $form"]?:0)<1){
                pressed["바닥 단추 $form"]=1;trail+="맨 아래 단추";stage.tell(t("맞게 적혀 있어서 아래 단추를 누를게요.","It is all right, so I will press the button below."));stage.pause(1000);stage.unboard();stage.bottom();acted=stage.now();stage.settle(700,800,3500);changed=stage.now();return true}
            if((pressed["글쇠 $form"]?:0)<1){
            pressed["글쇠 $form"]=1;trail+="글쇠로 다음";stage.touch(b);stage.settle(300,400,900);stage.enter();stage.settle(500,700,2500);changed=stage.now();return true}}
        if(g!=null){
            if(g.go=="ask"&&g.key!=null){
                trail+=g.name
                val yes=consent(s,g.key,g.say)
                settled+=g.key.id+g.key.label
                agreed=agreed+form;changed=stage.now()
                if(yes==true){stage.pause(700);step="";agreed=agreed+StartTalk.shape(stage.screen())} else tell("약관 직접",g.other,null)
            }
            // Nothing is decided here: something that can be left for later, or a code sent to the owner's own confirmed number.
            else if(g.at!=null&&now-since>900&&(pressed[g.name+form]?:0)<(if(goOn.matches(g.name)&&now-acted>8000)2 else 1)&&(g.name.startsWith("건너뛰기")||g.name=="이어 가기"||goOn.matches(g.name)&&own(s)&&ready(s)&&StartTalk.taken(s)==null&&!StartTalk.idSpent(s)||g.name=="번호 받기"&&ready(s)&&me!=null&&me.phone.isNotEmpty()&&
                    s.nodes.any{it.edit&&(StartTalk.field(s,it)==StartTalk.Field.PHONE&&StartTalk.sameNumber(it.label,me.phone)||StartTalk.field(s,it)==StartTalk.Field.EMAIL&&me.email.isNotEmpty()&&it.label.trim()==me.email)})){
                pressed[g.name+form]=(pressed[g.name+form]?:0)+1;trail+=g.name;step="";frame=null
                stage.tell(if(g.name=="번호 받기")t("인증번호를 받을게요. 문자가 오면 제가 넣을게요.","I will ask for the code and fill it in when it comes.") else if(g.name=="이어 가기")t("다음으로 갈게요.","I will go on.") else if(g.name.startsWith("단추"))t("맞게 적혀 있어서 다음으로 갈게요.","It is all right, so I will go on.") else t("지금 안 해도 되는 것이라 넘길게요.","This can wait, so I will skip it."),g.at,true)
                beat(1100);pressAt=stage.now();pressBoxes=s.nodes.count{it.edit};press(g.at);if(StartTalk.terms(s)&&s.nodes.none{it.edit})leftTerms=true;load(s,g.name+form);acted=stage.now();stage.settle(150,400,900);changed=stage.now()
            }
            // It was pressed and the same page is still there: that is said, not that the owner should press.
            else if(auto&&g.name.startsWith("단추")&&(pressed[g.name+form]?:0)>0){if(now-acted>12_000)tell("그대로임 $form",t("‘"+g.at?.head.orEmpty()+"’을 눌렀는데 화면이 그대로예요. 앱이 아무 말도 하지 않아서 이유를 알 수 없어요.","I pressed “"+g.at?.head.orEmpty()+"” but the page is still here, and the app does not say why."),g.at)}
            // Typed by the owner just now: it is pressed as soon as the typing stops.
            else if(auto&&account!="old"&&goOn.matches(g.name)&&s.nodes.any{it.edit&&it.secret&&it.filled}&&stage.quiet()<=4000&&ready(s)){}
            // Somebody is still typing: the next thing is said when the hands are still.
            else if(g.name==step||now-since>(if(g.name.startsWith("단추"))2500 else 900))tell(g.name,g.say,g.at)
            stage.pause(400);return true
        }
        // All the required terms are ticked, but the page does not tell of the button that has come up under them.
        if(auto&&now-since>1500&&StartTalk.terms(s)&&s.nodes.none{it.edit}&&s.nodes.any{it.cls==".WebView"}&&own(s)&&(pressed["바닥 $form"]?:0)<3){
            val k=(pressed["바닥 $form"]?:0)+1;pressed["바닥 $form"]=k
            if(k==1)stage.wake() else{trail+="맨 아래 단추";stage.tell(t("필수 약관에 동의했으니 아래 단추를 누를게요.","The required terms are ticked, so I will press the button below."));stage.pause(1200);stage.bottom();leftTerms=true;acted=stage.now();changed=stage.now();stage.pause(4000)}
            stage.pause(1500);return true
        }
        return false
    }
    private suspend fun unknown(s:Screen,form:Int,now:Long):StartResult? {
        // Nothing is known about this screen. It may be on its way to another one.
        if(now-since<3000){stage.pause(400);return null}
        // It stays empty when it was read too early: back to the page before, and in again.
        if(auto&&redone<4&&(woken[form]?:0)>=(if(led.isNotEmpty())1 else 2)&&s.nodes.count{it.label.isNotBlank()}<6&&s.nodes.any{it.cls==".WebView"}){
            redone++;trail+="다시 들어가기";pressed.keys.removeAll{it==led||it.startsWith("단추")};led="";stage.tell(t("화면이 덜 떠서 다시 열게요.","The page did not load properly. I will open it again."))
            stage.move(SkillMove("back"),table.pkg);stage.pause(4000);step="";changed=stage.now();return null
        }
        // A web page sometimes says nothing about itself until it is stirred.
        if(s.nodes.count{it.label.isNotBlank()}<6&&(woken[form]?:0)<4&&now-stirred>2500){stirred=now;woken[form]=(woken[form]?:0)+1;if(stage.wake()){trail+="화면 깨우기";stage.pause(1500);return null}}
        if(printed!=form)println("SSAI_SCREEN "+s.app+"\n"+StartTalk.plain(s).take(3500));printed=form
        if(helper!=null&&hinted!=form&&s.nodes.count{it.label.isNotBlank()&&(it.own||it.tap)}>=2&&trail.count{it.startsWith("AI")}<25){
            hinted=form;hint=runCatching{helper!!.explain(table.app,StartTalk.plain(s))}.onFailure{if(it is kotlinx.coroutines.CancellationException)throw it}.getOrNull()
            // The AI only sees words. As long as the way to the account has not been looked at, its "done" is no proof.
            if(hint?.done==true&&auto&&joining()&&!again&&table.enter.isNotEmpty()){again=true;welcomed++;entered=true;enteredAt=stage.now();trail+="로그인 확인하러"
                s.nodes.lastOrNull{it.tap&&!it.edit&&it.checked==null&&StartTalk.ends(it)&&!StartTalk.pays(s)}?.let{press(it);stage.settle(500,700,4000)}
                for(m in table.enter){if(!stage.move(m,table.pkg))break;stage.settle(500,700,3000)}
                hint=null;step="";changed=stage.now();return null}
            if(hint?.done==true&&(entered||table.account!="later"))return end("확인 안 됨",hint!!.say,"AI가 끝났다고 봄")
            if(hint!=null)trail+="AI 도움"
            changed=stage.now()
        }
        val h=hint.takeIf{hinted==form}
        // The button the AI points at is pressed as well, once, as long as it costs nothing and takes nothing away.
        if(auto&&h!=null&&h.press.isNotBlank()&&(pressed["AI $form"]?:0)<1&&StartTalk.safe(s,h.press)&&(s.nodes.none{it.edit&&StartTalk.field(s,it)!=StartTalk.Field.SEARCH}||own(s)&&ready(s)))s.nodes.firstOrNull{it.tap&&!it.edit&&it.checked==null&&AppTalk.squash(it.label).startsWith(AppTalk.squash(h.press))}?.let{b->
            pressed["AI $form"]=1;trail+="AI가 고른 단추 "+StartTalk.hide(b.head.take(16));stage.tell(t("‘"+b.head.take(20)+"’을(를) 누를게요.","I will press “"+b.head.take(20)+"”."),b);beat(1100);press(b);load(s,"AI $form");acted=stage.now();stage.settle(150,400,900);changed=stage.now();return null}
        tell("모르는 화면 $form",h?.say?:t("화면에 나온 말을 읽고 하나를 골라 누르세요. 어려우면 ‘그만하기’를 눌러도 돼요.","Read what the screen says and choose one. You can also stop here."),
            h?.press?.takeIf{it.isNotBlank()}?.let{p->s.nodes.firstOrNull{it.tap&&AppTalk.squash(it.label).startsWith(AppTalk.squash(p))}})
        stage.pause(500)
        return null
    }
    suspend fun run():StartResult {
        start=stage.now();changed=start;since=start
        while(true){
            stage.blocked().takeIf{it.isNotEmpty()}?.let{return end("멈춤",it,step)}
            val now=stage.now()
            if(now-start>limitMs||now-changed>quietMs)return end("멈춤",t("오래 움직임이 없어 안내를 멈췄어요. 다시 부르면 이어서 할게요.","Nothing happened for a long time, so I stopped. Call me again and I will go on."),step)
            val s=stage.screen()
            val sig=s.signature
            if(sig!=shape){shape=sig;changed=now}
            StartTalk.still(s).let{if(it!=calm){calm=it;since=now}}
            if(s.app==table.pkg)seen=true
            if(s.app==StartTalk.OWN){
                // It has not come up at all yet: it is opened again before the owner is bothered.
                // Or it fell over just after something was pressed for the owner.
                if((!seen||now-acted<9000||now-start<25_000)&&reopened<3&&now-since>1500){reopened++;trail+="다시 열기";stage.move(SkillMove("app",text=table.pkg),table.pkg);stage.pause(4000);since=stage.now();continue}
                if(now-since>1500&&step!="SSAI로 나옴"){step="SSAI로 나옴";trail+=step;stage.away(t(table.app+" 가입이 아직 끝나지 않았어요. 이어서 하려면 ‘돌아가기’를 누르세요.",table.app+" is not finished yet. Press Go back to go on."),table.pkg)}
                stage.pause(600);continue
            }
            if(s.nodes.isEmpty()){
                // Going back gives no permission; the app goes on without it. Only right after the page that brings these windows up: what they are cannot be read.
                if(auto&&table.refuse&&s.app!=table.pkg&&now-since>1600&&(pressed["허락"]?:0)<3&&trail.any{it.startsWith("알림 안내")}){
                    pressed["허락"]=(pressed["허락"]?:0)+1;trail+="허락 창 넘김";step="";stage.tell(t("이 허락은 가입에 필요 없어서 넘길게요.","This permission is not needed to sign up, so I will pass it by."));stage.pause(900)
                    stage.move(SkillMove("back"),table.pkg);stage.pause(1500);changed=stage.now();since=changed;continue
                }
                // The phone keeps its own permission window from being read, so what it is can only be told in general.
                if(now-since>1600&&s.app!=table.pkg)tell("허락 창",t("휴대폰이 허락을 묻는 창이 떴어요. 쓰는 데 필요하면 ‘허용’이나 ‘앱 사용 중에만 허용’을 누르세요. 알림은 싫으면 ‘허용 안함’을 눌러도 돼요.","Your phone is asking for permission. Press Allow, or While using the app. You may refuse notifications."),null)
                stage.pause(400);continue
            }
            if(s.app!="com.kakao.talk"&&stage.knocked()){
                trail+="카카오톡 알림"
                if(auto||stage.choose(t("카카오톡에 확인할 알림이 왔어요. 열어 볼까요?","KakaoTalk has something to confirm. Open it?"),t("아니요","No"),t("네","Yes"))==true)stage.move(SkillMove("app",text="com.kakao.talk"),table.pkg)
                step="";changed=stage.now();continue
            }
            if(!ours(s.app)){
                if(now-since>1500&&step!="다른 앱"){step="다른 앱";trail+=step;stage.away(t("다른 화면으로 나왔어요. 인증번호를 확인했으면 아래 단추로 돌아가세요.","You are in another app. When you have seen the code, go back with the button below."),table.pkg)}
                stage.pause(600);continue
            }
            // A screen that is still being drawn is not judged yet.
            if(now-since<700){stage.pause(250);continue}
            val form0=StartTalk.shape(s)
            val ad=if(s.app==table.pkg)StartTalk.advert(s) else null
            if(ad!=null&&(pressed["광고"]?:0)<6){
                pressed["광고"]=(pressed["광고"]?:0)+1;trail+="광고 닫기";step="광고";frame=null
                stage.tell(t("광고 창이에요. 제가 닫을게요.","This is an advertisement. I will close it."),ad);stage.pause(700)
                // Drawn by a web page it wants a finger; if one way does nothing the other is tried.
                if((':' !in ad.id)==(pressed["광고"]!!%2==1))stage.touch(ad) else stage.tap(ad)
                acted=stage.now();stage.pause(1000);continue
            }
            if(auto&&s.app==table.pkg&&now-since>700&&(pressed["물음 $form0"]?:0)<3)StartTalk.answer(s,me?.phone.orEmpty())?.let{b->
                pressed["물음 $form0"]=(pressed["물음 $form0"]?:0)+1;trail+="물음에 ‘"+b.head.take(8)+"’";step="";frame=null
                stage.tell(t("‘"+b.head+"’을(를) 누를게요.","I will press “"+b.head+"”."),b);beat(700);press(b);acted=stage.now();stage.settle(400,600,3000);changed=stage.now();continue}
            if(auto&&unsent.isNotEmpty()&&s.app==table.pkg&&now-since>700&&confirmCode(s)){step="";frame=null;changed=stage.now();continue}
            if(auto&&joining()&&s.app==table.pkg&&now-since>700)StartTalk.thanked(s)?.let{b->
                trail+="가입 완료 화면";step="";frame=null
                stage.tell(t("가입이 됐어요. 나머지는 나중에 할게요.","You have joined. The rest can wait."),b);beat(700);press(b);acted=stage.now();stage.settle(500,700,3000);return inApp()}
            if(auto&&joining()&&now-since>700)StartTalk.welcome(s)?.takeIf{welcomed<3}?.let{b->
                welcomed++;trail+="가입 완료 화면";step="";frame=null
                stage.tell(t("가입이 됐어요. ‘"+b.head.take(20)+"’을(를) 누르고 확인할게요.","You have joined. I will press “"+b.head.take(20)+"” and check."),b);beat(900);press(b);acted=stage.now();stage.settle(600,800,5000);changed=stage.now();continue}
            if(welcomed>0&&s.app==table.pkg&&now-since>700&&StartTalk.welcome(s)==null&&StartTalk.mine(s,me,chosen))return inApp()
            if(leftTerms&&s.nodes.any{it.edit}&&!StartTalk.terms(s)){leftTerms=false;ticked.clear();settled.clear();agreed=emptySet();pressed.keys.removeAll{it.startsWith("단추")||it.startsWith("바닥")}}
            val form=StartTalk.shape(s);val dealt=form in agreed||s.nodes.any{it.id+it.label in settled}
            // The button to close the window has had its turn by then, and the window is still there or has come back.
            StartTalk.cutOff(s)?.takeIf{now-since>6000}?.let{return end("멈춤",t("앱에 ‘"+it.replace('\n',' ').take(60)+"’라고 나와요. 앱이 서버에 연결하지 못해서 더 갈 수 없어요.","The app says “"+it.replace('\n',' ').take(60)+"”. It does not get through to its server."),"연결 안 됨")}
            if(auto&&account!="old"&&now-since>900&&s.app!="com.kakao.talk"&&(pressed["회원가입 $form"]?:0)<2&&(s.app!=table.pkg||StartTalk.scene(s,table)==null))StartTalk.join(s)?.let{b->
                pressed["회원가입 $form"]=(pressed["회원가입 $form"]?:0)+1;trail+="회원가입으로";step="";frame=null
                stage.tell(t("‘"+b.head+"’을 누를게요.","I will press “"+b.head+"”."),b);beat(900);press(b);load(s,"");acted=stage.now();stage.settle(150,400,900);changed=stage.now();continue}
            // Something was pressed and the same boxes are still there: what the app said to it is looked for, also where it is only drawn.
            if(auto&&pressAt>0&&pressAt!=sightedAt&&now-pressAt in 1800..40_000&&now-since>600&&s.nodes.count{it.edit}==pressBoxes&&pressBoxes>0){
                sightedAt=pressAt;val said=stage.notice(pressAt-200)
                if(StartTalk.lost(said)){return end("멈춤",t("앱에 ‘"+said.take(60)+"’라고 나와요. 앱이 서버에 연결하지 못해서 더 갈 수 없어요.","The app says “"+said.take(60)+"”. It does not get through to its server."),"연결 안 됨")}
                if(mend(s)||mend(s,stage.sight()+listOf(said to null))){step="";frame=null;changed=stage.now();continue}
                if(said.isNotBlank()&&warned.add(said)){trail+="앱 알림";stage.tell(t("앱에 ‘"+said.take(60)+"’라고 나왔어요.","The app says “"+said.take(60)+"”."));stage.pause(2500)}
            }
            if(now-since>700&&mend(s)){step="";frame=null;changed=stage.now();continue}
            if(help(s,dealt)){step="";frame=null;changed=stage.now();continue}
            val scene=if(s.app==table.pkg||table.scenes.any{x->x.marks.any{':' in it.id&&it.id.startsWith(s.app)}})StartTalk.scene(s,table) else null
            // Something other than the first screen came up after the way in was taken.
            if(entered&&scene?.go!="done"&&s.app==table.pkg&&now-enteredAt>2500&&now-since>1200)went=true
            if(entered&&s.app!=table.pkg)went=true
            if(scene?.go=="done"){finished(s,scene,now)?.let{return it};continue}
            if(entered&&table.inside.any{StartTalk.find(s,it,table.pkg)!=null}&&now-since>700)return if(joining())inApp() else end("됨",t(table.app+"에 로그인되어 있어요.","You are logged in to "+table.app+"."),"로그인됨")
            if(phone&&s.app==table.pkg)StartTalk.byPhone(s)?.let{b->
                if((pressed["번호로 "+form]?:0)<2&&now-since>900){pressed["번호로 "+form]=(pressed["번호로 "+form]?:0)+1;trail+="번호로 가입";stage.tell(t("휴대폰 번호로 가입할게요.","I will sign up with the mobile number."),b);stage.pause(900);press(b);load(s,"");stage.pause(6000);changed=stage.now();continue}}
            if(scene!=null){described(s,scene,now);continue}
            if(judged(s,form,dealt,now))continue
            unknown(s,form,now)?.let{return it}
        }
    }
}
