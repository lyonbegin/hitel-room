package com.hitel.ssai

import java.security.SecureRandom
import java.util.Random

/*
 * Passwords for the accounts SSAI signs up for. They are made on the phone from what the page asks for, kept encrypted
 * before they are typed, and never told to the chat AI, spoken, or written into a record.
 */
object PassMaker {
    const val marks="!@#$%*"
    data class Rule(val min:Int=8,val max:Int=20,val marks:String=PassMaker.marks)
    private val range=Regex("(\\d{1,2}) ?(?:자리?|글자)? ?(?:~|∼|〜|-|–|에서|이상) ?(\\d{1,2}) ?(?:자|글자|characters)",RegexOption.IGNORE_CASE)
    private val least=Regex("(\\d{1,2}) ?(?:자리?|글자)? ?이상|at least (\\d{1,2})|(\\d{1,2})\\+? (?:or more )?characters",RegexOption.IGNORE_CASE)
    private val most=Regex("(\\d{1,2}) ?(?:자리?|글자)? ?이하|up to (\\d{1,2})",RegexOption.IGNORE_CASE)
    private val none=Regex("특수 ?(문자|기호).{0,14}(불가|제외|사용할 ?수 ?없|쓸 ?수 ?없|안 ?됩)|no special",RegexOption.IGNORE_CASE)
    private val listed=Regex("특수 ?(?:문자|기호) ?[(（:]([^)）가-힣]{2,48})")
    /** What the words on the page ask for. */
    fun rule(text:String):Rule {
        fun Regex.number()=find(text)?.groupValues?.drop(1)?.firstOrNull{it.isNotEmpty()}?.toIntOrNull()
        val both=range.find(text)?.let{it.groupValues[1].toInt() to it.groupValues[2].toInt()}?.takeIf{it.first in 4..it.second&&it.second<=64}
        val min=both?.first?:least.number()?.takeIf{it in 4..32}?:8;val max=both?.second?:most.number()?.takeIf{it in min..64}?:maxOf(20,min)
        val some=listed.find(text)?.groupValues?.get(1)?.let{l->"!@#$%^*-_=+?~.".filter{it in l}}.orEmpty()
        return Rule(min,max,if(none.containsMatchIn(text))"" else some.ifEmpty{marks})
    }
    /** Capitals, small letters, digits and signs, ten in all unless the page wants another length. Letters that look alike are left out. */
    fun make(rule:Rule=Rule(),r:Random=SecureRandom()):String {
        val sets=listOf("ABCDEFGHJKLMNPQRSTUVWXYZ","abcdefghijkmnpqrstuvwxyz","23456789",rule.marks).filter{it.isNotEmpty()};val size=10.coerceIn(rule.min,rule.max)
        while(true){
            val s=(sets.take(size).map{it[r.nextInt(it.length)]}+List(maxOf(0,size-sets.size)){sets.take(3).joinToString("").let{all->all[r.nextInt(all.length)]}}).toMutableList().also{java.util.Collections.shuffle(it,r)}.joinToString("")
            // Many pages turn down three in a row, the same or counting.
            if((0..s.length-3).none{val a=s[it].code;val b=s[it+1].code-a;b in -1..1&&s[it+2].code-s[it+1].code==b}&&s[0].isLetter())return s
        }
    }
    fun fits(s:String,rule:Rule)=s.length in rule.min..rule.max&&s.all{it.isLetterOrDigit()||it in rule.marks}&&s.any{it.isUpperCase()}&&s.any{it.isLowerCase()}&&s.any{it.isDigit()}&&(rule.marks.isEmpty()||s.any{it in rule.marks})
}

/** What is done to change a password in an app: [status] is 됨, 멈춤 or 못 함. */
data class PassResult(val status:String,val text:String)
/** Goes to the page for changing the password, fills it in and looks whether the app took it. */
class PassGuide(private val stage:StartStage,private val table:StartTable,private val old:String,private val new:String,private val limitMs:Long=6*60_000L) {
    private enum class Box{OLD,NEW,AGAIN}
    private val was=Regex("(현재|기존|이전|사용 ?중인|지금).{0,8}비밀번호|(old|current).{0,6}pass",RegexOption.IGNORE_CASE)
    private val again=Regex("비밀번호.{0,6}(확인|재입력|다시|한 ?번)|(confirm|repeat|re-?enter|again|check)",RegexOption.IGNORE_CASE)
    private val fresh=Regex("(새|신규|변경할|바꿀).{0,6}비밀번호|new.{0,6}pass",RegexOption.IGNORE_CASE)
    private val go=Regex("(비밀번호 ?)?(확인|변경|변경하기|저장|완료|수정|다음|변경 ?완료)|confirm|change|save|next|ok",RegexOption.IGNORE_CASE)
    private val done=Regex("(비밀번호.{0,16}(변경|수정|재설정).{0,4}(되었|됐|완료)|변경 ?완료되|password.{0,12}(changed|updated))",RegexOption.IGNORE_CASE)
    private val wrong=Regex("비밀번호.{0,24}(일치하지|틀|올바르지|잘못|맞지 ?않|다릅니다)|(최근|이전에|현재).{0,12}사용.{0,14}(없|불가)|사용할 ?수 ?없는 ?비밀번호|incorrect|wrong password",RegexOption.IGNORE_CASE)
    private fun words(s:Screen,n:UiNode):String {
        val own=n.hint+" "+n.id.substringAfterLast('/')
        if(Regex("비밀번호|pass|pw|pswd",RegexOption.IGNORE_CASE).containsMatchIn(own))return own
        val i=s.nodes.indexOf(n);return own+" "+s.nodes.subList(maxOf(0,i-4),i).asReversed().firstOrNull{!it.edit&&"비밀번호" in it.label}?.label.orEmpty()
    }
    private fun kinds(s:Screen):List<Pair<UiNode,Box>> {
        val b=s.nodes.filter{it.edit&&it.secret}
        // One box alone is the check before the page; three are the old one and the new one twice.
        if(b.size==1)return listOf(b[0] to if(fresh.containsMatchIn(words(s,b[0])))Box.NEW else Box.OLD)
        if(b.size==3)return b.zip(Box.entries)
        return b.mapIndexed{i,n->val w=words(s,n);n to if(was.containsMatchIn(w))Box.OLD else if(i>0&&(again.containsMatchIn(w)||b.size==2&&!was.containsMatchIn(words(s,b[0]))))Box.AGAIN else Box.NEW}
    }
    suspend fun run():PassResult {
        val start=stage.now()
        for(m in table.change){
            stage.blocked().takeIf{it.isNotEmpty()}?.let{return PassResult("멈춤",it)}
            if(!stage.move(m,table.pkg))return PassResult("못 함","비밀번호를 바꾸는 화면을 찾지 못했어요. 비밀번호는 그대로예요.")
            stage.settle(800,700,5000)
        }
        val filled=HashSet<String>();var sent=false;var presses=0;var step="";var since=stage.now();var seen=0
        while(stage.now()-start<limitMs){
            stage.blocked().takeIf{it.isNotEmpty()}?.let{return PassResult(if(sent)"확인 필요" else "멈춤",it)}
            val s=stage.screen();val now=stage.now();val look=StartTalk.still(s)
            if(look!=seen){seen=look;since=now}
            if(sent&&s.nodes.any{!it.edit&&it.label.length<120&&done.containsMatchIn(it.label)})return PassResult("됨",table.app+" 비밀번호를 바꿨어요.")
            if(presses>0)s.nodes.firstOrNull{!it.edit&&it.label.length<120&&wrong.containsMatchIn(it.label)}?.let{return PassResult("못 함","앱에 ‘"+it.label.replace('\n',' ').take(60)+"’라고 나왔어요. 비밀번호는 바뀌지 않았어요.")}
            val boxes=kinds(s)
            if(boxes.isEmpty()){
                if(sent&&now-since>2500)return PassResult("확인 필요",table.app+"에 새 비밀번호를 넣고 눌렀는데 바뀌었다는 말이 나오지 않았어요. 앱에서 한 번 확인해 주세요.")
                stage.pause(400);continue
            }
            if(now-since<700){stage.pause(250);continue}
            // The keyboard may move the page: one box, then a fresh look.
            val next=boxes.withIndex().firstOrNull{(i,b)->"${boxes.size} $i" !in filled&&!(b.second==Box.OLD&&old.isEmpty())}
            if(next!=null){
                filled+="${boxes.size} ${next.index}"
                if(!stage.fill(next.value.first,if(next.value.second==Box.OLD)old else new))return PassResult("못 함","비밀번호 칸에 글자를 넣지 못했어요. 비밀번호는 그대로예요.")
                stage.settle(250,400,900);continue
            }
            // What only the owner can fill in: the old password when it is not kept here, or the letters in a picture.
            val open=s.nodes.firstOrNull{it.edit&&!it.filled&&StartTalk.field(s,it)!=StartTalk.Field.SEARCH}
            if(open!=null){if(step!="open"){step="open";stage.tell(if(open.secret)"지금 쓰는 비밀번호를 넣어 주세요. 나머지는 제가 할게요." else "이 칸은 직접 넣어 주세요. 나머지는 제가 할게요.",open)};stage.pause(400);continue}
            if(step=="open"&&stage.quiet()<=4000){stage.pause(400);continue}
            val b=s.nodes.lastOrNull{it.tap&&!it.edit&&it.checked==null&&go.matches(it.head.trim())}
            if(b!=null&&presses<4){
                presses++;if(boxes.any{it.second!=Box.OLD})sent=true
                step="";stage.tell("‘"+b.head.take(20)+"’을(를) 누를게요.",b);stage.pause(350);stage.touch(b);stage.settle(800,900,7500);since=stage.now();continue
            }
            if(step!="stuck"){step="stuck";stage.tell("화면을 보고 바꾸는 단추를 눌러 주세요.",null);sent=true}
            stage.pause(500)
        }
        return PassResult(if(sent)"확인 필요" else "멈춤",if(sent)"바뀌었는지 확인하지 못했어요. 앱에서 한 번 확인해 주세요." else "오래 걸려서 멈췄어요. 비밀번호는 그대로예요.")
    }
}
