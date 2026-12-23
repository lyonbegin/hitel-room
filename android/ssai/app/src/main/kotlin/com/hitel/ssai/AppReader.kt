package com.hitel.ssai

import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.net.Uri
import android.os.SystemClock
import org.xmlpull.v1.XmlPullParser

/** Reads what an installed app declares about itself: its manifest, shortcuts and layout files. Nothing is opened or changed. */
internal object AppReader {
    private const val A="http://schemas.android.com/apk/res/android"
    private data class Start(val id:String,val label:String,val intent:Intent)
    private fun other(c:Context,pkg:String):Context=c.createPackageContext(pkg,0)
    private fun manifest(assets:AssetManager,pkg:String):XmlResourceParser? {
        // An app's own manifest is one of several that its asset list can see, so the package name decides.
        for(cookie in 1..40){
            val x=runCatching{assets.openXmlResourceParser(cookie,"AndroidManifest.xml")}.getOrNull()?:continue
            while(x.eventType!=XmlPullParser.START_TAG&&x.eventType!=XmlPullParser.END_DOCUMENT)x.next()
            if(x.name=="manifest"&&x.getAttributeValue(null,"package")==pkg)return x
            x.close()
        }
        return null
    }
    private fun text(r:Resources,x:XmlResourceParser,name:String,space:String?=A):String {
        val id=x.getAttributeResourceValue(space,name,0)
        return (if(id!=0)runCatching{r.getString(id)}.getOrNull() else null)?:x.getAttributeValue(space,name).orEmpty()
    }
    fun read(c:Context,pkg:String,app:String):AppFacts {
        val info=runCatching{c.packageManager.getPackageInfo(pkg,PackageManager.GET_ACTIVITIES or PackageManager.GET_META_DATA)}.getOrNull()?:return AppFacts(app,pkg)
        val their=runCatching{other(c,pkg)}.getOrNull()?:return AppFacts(app,pkg,info.versionName.orEmpty())
        val links=LinkedHashSet<String>()
        runCatching{manifest(their.assets,pkg)?.use{x->
            var open=false;var view=false;var web=false;val data=mutableListOf<Triple<String,String,String>>()
            while(x.next()!=XmlPullParser.END_DOCUMENT){
                if(x.eventType==XmlPullParser.START_TAG)when(x.name){
                    "activity","activity-alias"->{open=x.getAttributeBooleanValue(A,"exported",false)}
                    "intent-filter"->{view=false;web=false;data.clear()}
                    "action"->if(x.getAttributeValue(A,"name")==Intent.ACTION_VIEW)view=true
                    "category"->if(x.getAttributeValue(A,"name")==Intent.CATEGORY_BROWSABLE)web=true
                    "data"->data.add(Triple(text(their.resources,x,"scheme"),text(their.resources,x,"host"),listOf("path","pathPrefix","pathPattern").firstNotNullOfOrNull{k->text(their.resources,x,k).ifBlank{null}}.orEmpty()))
                }else if(x.eventType==XmlPullParser.END_TAG&&x.name=="intent-filter"&&open&&view&&web&&links.size<60){
                    val schemes=data.map{it.first}.filter{it.isNotEmpty()}.distinct().sortedBy{if(it=="http")1 else 0}.take(3)
                    val hosts=data.map{it.second}.filter{it.isNotEmpty()}.distinct().take(4).ifEmpty{listOf("")}
                    val paths=data.map{it.third}.filter{it.isNotEmpty()}.distinct().take(8).ifEmpty{listOf("")}
                    for(s in schemes)for(h in hosts)for(p in paths)links.add("$s://$h$p")
                }
            }
        }}
        val (words,layouts)=runCatching{layouts(their.resources)}.getOrDefault(emptyList<String>() to 0)
        return AppFacts(app,pkg,info.versionName.orEmpty(),links.take(60),searchIntent(c,pkg,"")!=null,shortcuts(c,pkg).map{AppShortcut(it.id,it.label)},words,layouts)
    }
    /** Button words from layout files. Many apps draw without layouts or hide their names; then this stays empty. */
    private fun layouts(r:Resources):Pair<List<String>,Int> {
        val until=SystemClock.elapsedRealtime()+4000
        val words=LinkedHashMap<String,Int>();var seen=0
        val type=(1..40).firstOrNull{t->runCatching{r.getResourceTypeName(0x7f000000 or (t shl 16))}.getOrNull()=="layout"}?:return emptyList<String>() to 0
        var i=0
        while(i<1500&&SystemClock.elapsedRealtime()<until){
            val x=runCatching{r.getLayout(0x7f000000 or (type shl 16) or i++)}.getOrNull()?:if(i>30&&seen==0)break else continue
            seen++
            runCatching{x.use{while(x.next()!=XmlPullParser.END_DOCUMENT)if(x.eventType==XmlPullParser.START_TAG){
                val button=x.name.contains("Button")||x.getAttributeBooleanValue(A,"clickable",false)||x.getAttributeValue(A,"onClick")!=null
                if(button)listOf("text","contentDescription").map{k->text(r,x,k).trim()}.filter{it.length in 2..20&&!it.startsWith("@")&&!it.startsWith("?")}.forEach{words[it]=(words[it]?:0)+1}
            }}}
        }
        return words.keys.take(80) to seen
    }
    private fun shortcuts(c:Context,pkg:String):List<Start> = runCatching{
        val pm=c.packageManager
        val main=pm.getLaunchIntentForPackage(pkg)?.component?:return emptyList()
        val list=pm.getActivityInfo(main,PackageManager.GET_META_DATA)
        val r=pm.getResourcesForApplication(pkg)
        val out=mutableListOf<Start>()
        list.loadXmlMetaData(pm,"android.app.shortcuts")?.use{x->
            var id="";var label="";var on=true
            while(x.next()!=XmlPullParser.END_DOCUMENT)if(x.eventType==XmlPullParser.START_TAG)when(x.name){
                "shortcut"->{id=text(r,x,"shortcutId");label=text(r,x,"shortcutLongLabel").ifBlank{text(r,x,"shortcutShortLabel")};on=x.getAttributeBooleanValue(A,"enabled",true)}
                "intent"->{
                    val i=Intent(x.getAttributeValue(A,"action")?:Intent.ACTION_VIEW)
                    text(r,x,"data").takeIf{it.isNotBlank()}?.let{i.data=Uri.parse(it)}
                    val target=x.getAttributeValue(A,"targetClass")
                    if(target!=null)i.component=ComponentName(x.getAttributeValue(A,"targetPackage")?:pkg,target) else i.setPackage(pkg)
                    val found=pm.resolveActivity(i,0)?.activityInfo
                    // Only screens the app leaves open to others can be started from here.
                    if(on&&id.isNotBlank()&&label.isNotBlank()&&found?.packageName==pkg&&found.exported&&out.none{it.id==id})out.add(Start(id,label,i))
                }
            }
        }
        out
    }.getOrDefault(emptyList())
    fun shortcut(c:Context,pkg:String,id:String)=shortcuts(c,pkg).find{it.id==id}?.intent
    fun searchIntent(c:Context,pkg:String,text:String):Intent? {
        val i=Intent(Intent.ACTION_SEARCH).setPackage(pkg).putExtra(SearchManager.QUERY,text)
        return i.takeIf{c.packageManager.resolveActivity(i,0)?.activityInfo?.exported==true}
    }
}
