package com.hitel.ssai

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.aicallagent.app.CallAccessibilityService

/** What a message is about, for the guide. No phone is needed to test it. */
object CodeTalk {
    private val about=Regex("인증|확인 ?(번호|코드)|승인 ?번호|verif|passcode|otp|(^|[^a-z])code",RegexOption.IGNORE_CASE)
    private val money=Regex("결제|출금|이체|송금|카드 ?승인|대출|payment|transfer",RegexOption.IGNORE_CASE)
    private val number=Regex("(?<![\\d,.*-])\\d{4,8}(?![\\d,*-]|\\.\\d|원|년|개|명|분|시)")
    /** The code in a message, or empty. A message about paying is left to the owner. */
    fun code(text:String):String {
        if(!about.containsMatchIn(text)||money.containsMatchIn(text))return ""
        val at=about.findAll(text).map{it.range.first}.toList()
        return number.findAll(text).minByOrNull{m->(if(m.value.length==6)0 else 40)+at.minOf{kotlin.math.abs(it-m.range.first)}}?.value.orEmpty()
    }
    /** A notification that only says a message has come, from the app being joined: the number is inside the chat. */
    fun sealed(title:String,text:String,app:String):Boolean {
        fun flat(s:String)=s.replace(" ","").lowercase()
        val t=flat(title);val a=flat(app)
        return "메시지가 도착" in text&&a.isNotEmpty()&&t.isNotEmpty()&&(a in t||t in a||t=="카카오톡")
    }
    /** The newest code in a chat, whose lines are given from top to bottom. */
    fun latest(lines:List<String>):String {
        for(i in lines.indices.reversed()){
            code(lines[i]).takeIf{it.isNotEmpty()}?.let{return it}
            // The words and the number may stand on lines of their own.
            if(Regex("\\d{4,8}").containsMatchIn(lines[i]))code(lines.subList(maxOf(0,i-2),i+1).joinToString("\n")).takeIf{it.isNotEmpty()}?.let{return it}
        }
        return ""
    }
    /** Something to agree to in KakaoTalk itself, without a number. */
    fun asks(text:String)=code(text).isEmpty()&&!money.containsMatchIn(text)&&"광고" !in text&&Regex("본인 ?인증|본인 ?확인|인증 ?요청|로그인 ?(요청|승인|확인)|전자 ?서명").containsMatchIn(text)
}

/** Listens while somebody is being led through signing up: text messages, and notifications of KakaoTalk, mail and message apps. */
internal class CodeInbox(private val app:Context):AutoCloseable {
    data class Code(val digits:String,val from:String)
    private val main=Handler(Looper.getMainLooper())
    private val began=System.currentTimeMillis()
    private val seen=HashSet<String>()
    @Volatile private var code:Code?=null
    @Volatile private var knock=false
    private class Sealed(val title:String,val open:android.app.PendingIntent,val at:Long)
    @Volatile private var closed:Sealed?=null
    private val watch=object:ContentObserver(main){override fun onChange(self:Boolean){Thread{look()}.start()}}
    private val apps=mapOf("com.kakao.talk" to "카카오톡으로","com.samsung.android.messaging" to "문자로","com.google.android.apps.messaging" to "문자로",
        "com.google.android.gm" to "메일로","com.samsung.android.email.provider" to "메일로","com.nhn.android.mail" to "메일로","net.daum.android.mail" to "메일로","com.microsoft.office.outlook" to "메일로")
    init{
        if(may())runCatching{app.contentResolver.registerContentObserver(Uri.parse("content://sms"),true,watch)}
        CallAccessibilityService.noticeSink=CallAccessibilityService.NoticeSink{pkg,n->heard(pkg,n)}
    }
    private fun may()=ContextCompat.checkSelfPermission(app,Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED
    @Synchronized private fun take(text:String,from:String,key:String){
        if(!seen.add(key))return
        CodeTalk.code(text).takeIf{it.isNotEmpty()&&seen.add("code:$it")}?.let{code=Code(it,from)}
    }
    /** The messages themselves: complete, and there even when the notification is hidden. */
    private fun look()=runCatching{
        app.contentResolver.query(Uri.parse("content://sms/inbox"),arrayOf("_id","date","body"),"date>?",arrayOf((began-5_000).toString()),"date ASC")?.use{q->
            while(q.moveToNext())take(q.getString(2).orEmpty(),"문자로","sms:"+q.getString(0))
        }
    }
    private fun heard(pkg:String,n:Notification){
        val from=apps[pkg]?:return
        val x=n.extras
        val text=listOf(Notification.EXTRA_TITLE,Notification.EXTRA_TEXT,Notification.EXTRA_BIG_TEXT).mapNotNull{x.getCharSequence(it)?.toString()}.distinct().joinToString("\n")
        if(text.isBlank())return
        if(pkg=="com.kakao.talk")n.contentIntent?.let{open->
            val title=x.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            if("메시지가 도착" in text&&CodeTalk.code(text).isEmpty())closed=Sealed(title,open,System.currentTimeMillis())
        }
        take(text,from,pkg+text.hashCode())
        if(pkg=="com.kakao.talk"&&CodeTalk.asks(text))knock=true
    }
    @Volatile private var asked=0L
    /** Looks for itself as well now and then: a message may be stored a moment after the phone has told of it. */
    fun code():Code? {
        val now=System.currentTimeMillis()
        if(code==null&&now-asked>2_000&&may()){asked=now;Thread{look()}.start()}
        return code
    }
    fun used(){code=null}
    /** Whether such a chat for this app is waiting to be opened. */
    fun sealed(name:String):Boolean=closed?.let{it.at>=began&&CodeTalk.sealed(it.title,"메시지가 도착",name)}==true
    /** The way into that chat. Given once. */
    fun unseal():android.app.PendingIntent?=closed?.open.also{closed=null}
    /** A code that was read off an opened chat. */
    fun read(digits:String){code=Code(digits,"카카오톡으로")}
    /** KakaoTalk wants the owner to agree to something. True once. */
    fun knocked():Boolean=knock.also{knock=false}
    override fun close(){runCatching{app.contentResolver.unregisterContentObserver(watch)};CallAccessibilityService.noticeSink=null}
}
