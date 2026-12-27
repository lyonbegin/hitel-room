package com.hitel.ssai

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * The words an app shows on its buttons, by the names they have inside that app.
 * A name such as message_for_add_friend is the same in every language; what it says is read from the app on this phone.
 * "part:name" is a name in another part of the app, "android:name" one of Android's own.
 */
object AppWords {
    /** What the names say now. Set to the phone's own reader when the app starts. */
    @Volatile var reader:(String,List<String>)->List<String> = {_,_->emptyList()}
    /** The names of what is written on a button, so that a skill learned in one language works in the others. */
    @Volatile var namer:(String,String)->List<String> = {_,_->emptyList()}

    /** The names of [labels] for a step that will be kept. */
    fun named(pkg:String,s:SkillMove):SkillMove = s.copy(other=s.other?.map{named(pkg,it)},words=s.words?:s.labels?.takeIf{l->s.go in listOf("tap","hold")&&l.isNotEmpty()&&l.none{AppTalk.slots(it).isNotEmpty()}}?.flatMap{namer(pkg,it)}?.distinct()?.take(6)?.ifEmpty{null})

    fun open(c:Context){val a=Phone(c.applicationContext);reader=a::read;namer=a::names}

    private class Phone(private val app:Context) {
        private val said=ConcurrentHashMap<String,List<String>>()
        private val back=ConcurrentHashMap<String,Map<String,List<String>>>()
        private fun key(pkg:String)=pkg+" "+runCatching{app.packageManager.getPackageInfo(pkg,0).let{"${it.longVersionCode} ${it.lastUpdateTime}"}}.getOrDefault("")+" "+Resources.getSystem().configuration.locales.toLanguageTags()
        private val kept=ConcurrentHashMap<String,List<Resources>>()
        private fun tables(pkg:String)=kept.getOrPut(key(pkg)){make(pkg)}
        /** The phone's languages first. An app may be set to another one than the phone. */
        private fun make(pkg:String):List<Resources> {
            val c=if(pkg=="android")app else app.createPackageContext(pkg,0)
            val mine=Resources.getSystem().configuration.locales
            val all=((0 until mine.size()).map{mine[it]}+listOf(Locale.KOREAN,Locale.ENGLISH,Locale.JAPANESE)).distinctBy{it.language}
            return all.map{l->c.createConfigurationContext(Configuration(c.resources.configuration).apply{setLocales(LocaleList(l))}).resources}
        }
        @SuppressLint("DiscouragedApi")
        fun read(pkg:String,names:List<String>):List<String>{
            val k=key(pkg)
            return names.flatMap{n->said.getOrPut("$k|$n"){runCatching{
                val part=n.substringBefore(':',pkg);val name=n.substringAfter(':')
                tables(if(part=="android")part else pkg).mapNotNull{r->r.getIdentifier(name,"string",part).takeIf{it!=0}?.let{r.getString(it).trim()}}.filter{it.isNotEmpty()}.distinct()
            }.getOrElse{android.util.Log.w("AppWords","READ $n",it);emptyList()}}}.distinct()
        }
        fun names(pkg:String,text:String):List<String> = back.getOrPut(key(pkg)){runCatching{
            val r=tables(pkg).first();val start=(r.getIdentifier("OK","string",pkg).takeIf{it!=0}?:r.getIdentifier("app_name","string",pkg)) and 0xFFFF0000.toInt()
            val found=HashMap<String,MutableList<String>>();var gone=0;var i=0
            while(start!=0&&i<=0xFFFF&&gone<200){
                try{val s=r.getString(start or i).trim();gone=0;if(s.length in 1..60)found.getOrPut(AppTalk.squash(s)){mutableListOf()}.add(r.getResourceEntryName(start or i))}catch(_:Resources.NotFoundException){gone++}
                i++
            }
            found as Map<String,List<String>>
        }.getOrDefault(emptyMap())}[AppTalk.squash(text)].orEmpty()
    }
}
