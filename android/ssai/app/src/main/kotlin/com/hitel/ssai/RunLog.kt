package com.hitel.ssai

import android.content.Context
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * What happened to one request, written to a file while it happens: what was asked, what the model on the phone answered,
 * every step with its result, and, when it did not work, where, why, what the screen showed then and which line of the skill table to repair.
 * The file is written after every entry, so it is there even when the app is closed in the middle.
 */
class RunLog(val name:String="",private val save:(String)->Unit={}) {
    private val all=linkedMapOf<String,Any?>("결과" to "진행 중","어디서" to null,"왜" to null,"고칠 곳" to null)
    private val lists=mutableMapOf<String,MutableList<Any?>>()
    @Synchronized fun put(key:String,value:Any?){all[key]=value;save(text())}
    @Synchronized fun add(list:String,vararg entry:Pair<String,Any?>) {
        lists.getOrPut(list){mutableListOf<Any?>().also{all[list]=it}}.add(entry.toMap().filterValues{it!=null&&it!=""});save(text())
    }
    /** The first ending counts. */
    @Synchronized fun end(result:String,stage:String="",why:String="",fix:String="") {
        if(ended)return
        ended=true;all["결과"]=result
        listOf("어디서" to stage,"왜" to why,"고칠 곳" to fix).forEach{(k,v)->all[k]=v.ifBlank{null}}
        all["끝난 시각"]=clock(System.currentTimeMillis());save(text())
    }
    private var ended=false
    /** GPU or CPU, as it was chosen when this began. */
    var backend=""
    @Synchronized fun text():String=gson.toJson(all.filterValues{it!=null})
    companion object {
        private val gson=GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
        internal fun clock(ms:Long):String=SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(Date(ms))
        fun stage(kind:String)=when(kind){"link","open","search","shortcut"->"앱 화면 열기";"tap","hold"->"버튼 찾아 누르기";"type","enter"->"글 쓰기";"check"->"맞는 대화방인지 확인";"see"->"선택됐는지 확인";"read"->"화면 내용 읽기";"share"->"보내기";"hand"->"주인이 마무리";"stop"->"찾은 결과 확인";else->kind}
        private fun short(id:String)=id.substringAfterLast('/')
        /** Everything on the screen, one line each, with the names a skill table uses. */
        fun screen(s:Screen)=listOf("앱: "+s.app)+s.nodes.filter{it.label.isNotBlank()||it.id.isNotBlank()}.take(160).map{v->
            "id="+short(v.id).ifEmpty{"-"}+" | "+v.label.replace('\n',' ').take(80)+(if(v.secret)" | 비밀번호 칸" else "")+(if(v.tap)" | 누름" else "")+(if(v.edit)" | 입력칸" else "")+(v.checked?.let{if(it)" | 켜짐" else " | 꺼짐"}?:"")}
        /** Which line of the table did not fit this screen, and what is there instead. */
        fun fix(step:SkillStep,s:Screen,values:Map<String,String>):String {
            val ids=if(step.kind=="read")step.text.split(',').filter{it.isNotBlank()} else listOfNotNull(step.mark?.id?.takeIf{it.isNotEmpty()})
            val words=if(step.kind in listOf("tap","hold"))(listOf(step.mark?.label.orEmpty())+step.mark?.also.orEmpty()).filter{it.isNotBlank()}.map{AppTalk.fill(it,values)} else listOf(AppTalk.fill(if(step.kind=="read")step.mark?.label.orEmpty() else step.text,values)).filter{it.isNotBlank()}
            return buildString{
                append("스킬표 ").append(step.src?:"").append(" (").append(AppRunner.label(step,values)).append(")")
                if(words.isNotEmpty())append(" · 찾은 글자: ").append(words.joinToString(" / "){it.take(60)})
                ids.forEach{id->
                    val here=s.nodes.filter{Skills.sameId(it.id,id)}
                    append("\n- id ").append(short(id)).append(if(here.isEmpty())": 지금 화면에 없음" else ": 화면에 ${here.size}개, 글자는 "+here.take(8).joinToString(", "){"‘"+it.label.replace('\n',' ').take(40)+"’"})
                }
                if(step.kind in listOf("tap","hold","type"))append("\n- 지금 화면에서 ").append(if(step.kind=="type")"쓸 수 있는 칸: " else "누를 수 있는 것: ")
                    .append(s.nodes.filter{if(step.kind=="type")it.edit else it.tap}.take(14).joinToString(", "){short(it.id).ifEmpty{"-"}+"‘"+it.head.take(24)+"’"}.ifEmpty{"없음"})
                if(step.kind in listOf("link","open"))append("\n- 지금 열려 있는 앱: ").append(s.app.ifBlank{"모름"})
            }
        }
        /** The file as short lines for the owner. */
        fun plain(json:String):List<Pair<String,String>> = runCatching{
            val o=JsonParser.parseString(json).asJsonObject
            fun word(k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
            fun rows(k:String)=o.get(k)?.takeIf{it.isJsonArray}?.asJsonArray?.mapNotNull{it.takeIf{v->v.isJsonObject}?.asJsonObject}.orEmpty()
            fun JsonObject.w(k:String)=get(k)?.takeIf{it.isJsonPrimitive}?.asString.orEmpty()
            (listOf("결과","어디서","왜","고칠 곳").map{it to word(it)}+
                ("한 일" to rows("순서").mapIndexed{i,r->"${i+1}. "+r.w("한 일")+" → "+r.w("결과")+" ("+r.w("ms")+"ms)"}.joinToString("\n"))+
                ("AI가 준 해결책" to rows("해결책").joinToString("\n"){it.w("왜")+" → "+it.w("OpenAI의 판단").ifEmpty{it.w("오류")}})+
                ("새로 배운 스킬" to word("배운 스킬"))+("Gemma가 쓴 명령" to rows("Gemma").joinToString("\n"){it.w("답")})+("코드가 고친 명령" to word("고친 명령"))+("오류" to word("오류").lineSequence().firstOrNull().orEmpty())).filter{it.second.isNotBlank()}
        }.getOrDefault(emptyList())
    }
}

/** The files, newest sixty. On a computer: Android/data/com.hitel.ssai/files/runs. */
object RunLogs {
    private const val keep=60
    fun folder(c:Context)=File(c.getExternalFilesDir(null)?:c.filesDir,"runs").apply{mkdirs()}
    fun file(c:Context,name:String)=File(folder(c),File(name).name)
    fun read(c:Context,name:String)=runCatching{file(c,name).readText()}.getOrDefault("")
    @Synchronized fun open(c:Context,app:String):RunLog {
        val dir=folder(c);val base=SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(Date())+"_"+app.replace(Regex("[^\\p{L}\\p{N}]"),"").take(20)
        var name="$base.json";var n=2
        while(File(dir,name).exists())name=base+"-"+(n++)+".json"
        runCatching{dir.listFiles().orEmpty().filter{it.name.endsWith(".json")}.sortedByDescending{it.name}.drop(keep-1).forEach{it.delete()}}
        val f=File(dir,name)
        runCatching{f.writeText("{}")}
        return RunLog(name){t->runCatching{f.writeText(t)}.onFailure{android.util.Log.w("AppCenter","RUN_LOG",it)}}
    }
}
