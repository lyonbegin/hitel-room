package com.hitel.ssam

// 계정의 기록을 서버와 맞춘다. 바뀐 것만 올리고, 다른 폰에서 바뀐 것만 받는다. 책 파일과 사진은 폰에만 둔다
import androidx.compose.runtime.*
import com.google.gson.*
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import java.io.IOException
import java.security.MessageDigest

object Sync {
    var busy by mutableStateOf(false)
        private set
    var last by mutableLongStateOf(0L)
        private set
    var problem by mutableStateOf("")
        private set
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var wait:Job?=null
    private var again=false
    private fun prefs(vm:TutorModel)=vm.getApplication<android.app.Application>().getSharedPreferences("ssam_sync",0)
    fun load(vm:TutorModel){last=prefs(vm).getLong("last",0);problem=""}
    private fun hash(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).take(10).joinToString(""){"%02x".format(it)}

    /** 기록이 바뀔 때마다 부른다. 잠깐 모았다가 한 번에 보낸다 */
    fun soon(vm:TutorModel){
        if(!Cloud.signedIn||vm.gone)return
        wait?.cancel();wait=scope.launch{delay(4000);if(!vm.gone)now(vm)}
    }
    fun now(vm:TutorModel,done:(Boolean)->Unit={}){
        if(!Cloud.signedIn||vm.gone){done(false);return}
        if(busy){again=true;done(false);return}
        busy=true;wait?.cancel()
        scope.launch{
            val ok=try{run(vm);problem="";true}
                catch(e:CancellationException){throw e}
                catch(e:CloudError){problem=e.message.orEmpty();false}
                catch(e:IOException){problem="인터넷 연결을 확인해 주세요.";false}
                catch(e:Exception){android.util.Log.w("SSAM","sync",e);problem="기록을 맞추지 못했어요.";false}
                finally{busy=false}
            if(again){again=false;soon(vm)}
            done(ok)
        }
    }

    private fun gather(vm:TutorModel):Map<String,String>{
        val out=linkedMapOf<String,String>();val b=vm.book;val x=vm.explore
        for(s in b.sessions)if(s.turns.isNotEmpty()||s.plan!=null)out["session\n"+s.id]=json.toJson(s.copy(photos=emptyList(),partial="",issue="",retry=null,turns=s.turns.map{it.copy(photos=emptyList(),text=it.text.ifEmpty{if(it.photos.isEmpty())"" else "(사진 질문)"})}))
        for(c in b.classes)out["class\n"+c.course.id]=json.toJson(c)
        if(b.school.isNotEmpty()||b.grade.isNotEmpty()||b.effort!=1)out["profile\nme"]=json.toJson(mapOf("school" to b.school,"grade" to b.grade,"effort" to b.effort))
        val extra=vm.getApplication<android.app.Application>().getSharedPreferences("ssam_extra",0)
        extra.getString("hub",null)?.let{out["hub\nme"]=it}
        if(x.kept!=Kept())out["kept\nme"]=json.toJson(x.kept)
        if(x.storeOpen&&x.store.likes.isNotEmpty())out["likes\nme"]=json.toJson(x.store.likes.sorted())
        return out
    }
    private suspend fun run(vm:TutorModel){
        val p=prefs(vm)
        val before=gather(vm)
        val known:Map<String,String> =runCatching{json.fromJson<Map<String,String>>(p.getString("known","{}"),object:TypeToken<Map<String,String>>(){}.type)}.getOrNull().orEmpty()
        val since=p.getLong("rev",0)
        val (o,hashes)=withContext(Dispatchers.IO){
            val hashes=before.mapValues{hash(it.value)}
            val rows=JsonArray()
            fun row(key:String,data:JsonElement?)=JsonObject().apply{addProperty("kind",key.substringBefore('\n'));addProperty("id",key.substringAfter('\n'));if(data==null)addProperty("deleted",true) else add("data",data)}
            for((k,v) in before)if(known[k]!=hashes[k])rows.add(row(k,JsonParser.parseString(v)))
            for(k in known.keys)if(k !in before&&!(k=="likes\nme"&&!vm.explore.storeOpen))rows.add(row(k,null))
            Cloud.ask("POST","/v1/sync",JsonObject().apply{addProperty("since",since);add("items",rows)}) to hashes
        }
        if(vm.gone)return
        // 보내는 사이에 이 폰에서 또 고친 것은 건드리지 않는다. 다음번에 올라간다
        val now=gather(vm)
        val fresh=o.getAsJsonArray("items").map{it.asJsonObject}.filter{i->val k=i.get("kind").asString+"\n"+i.get("id").asString;now[k]==before[k]}
        if(fresh.isNotEmpty())apply(vm,fresh)
        val after=gather(vm);val next=hashes.toMutableMap()
        if(!vm.explore.storeOpen)known["likes\nme"]?.let{next["likes\nme"]=it}
        for(i in fresh){val k=i.get("kind").asString+"\n"+i.get("id").asString;val v=after[k];if(v==null)next.remove(k) else next[k]=hash(v)}
        last=System.currentTimeMillis()
        p.edit().putString("known",json.toJson(next)).putLong("rev",o.get("rev").asLong).putLong("last",last).apply()
    }
    private fun apply(vm:TutorModel,rows:List<JsonObject>){
        fun gone(i:JsonObject)=i.get("deleted").asBoolean
        fun <T> read(i:JsonObject,type:Class<T>):T?=runCatching{json.fromJson(i.get("data"),type)}.getOrNull()
        val kinds=rows.groupBy{it.get("kind").asString}
        vm.take{b->
            var sessions=b.sessions;var classes=b.classes;var next=b
            for(i in kinds["session"].orEmpty()){
                val id=i.get("id").asString;val old=sessions.find{it.id==id}
                if(gone(i)){if(id!=b.current)sessions=sessions.filterNot{it.id==id};continue}
                val s=read(i,Session::class.java)?.takeIf{it.id==id}?:continue
                val shots=old?.turns.orEmpty().associate{it.id to it.photos}
                val whole=s.copy(photos=old?.photos.orEmpty(),turns=s.turns.map{it.copy(photos=shots[it.id].orEmpty())})
                sessions=if(old==null)sessions+whole else sessions.map{if(it.id==id)whole else it}
            }
            for(i in kinds["class"].orEmpty()){
                val id=i.get("id").asString
                if(gone(i)){classes=classes.filterNot{it.course.id==id};continue}
                val c=read(i,Enrollment::class.java)?.takeIf{it.course.id==id}?:continue
                classes=if(classes.none{it.course.id==id})classes+c else classes.map{if(it.course.id==id)c else it}
            }
            kinds["profile"]?.firstOrNull{!gone(it)}?.getAsJsonObject("data")?.let{d->next=next.copy(school=d.get("school")?.asString.orEmpty(),grade=d.get("grade")?.asString.orEmpty(),effort=(d.get("effort")?.asInt?:1).coerceIn(0,efforts.lastIndex))}
            next.copy(sessions=sessions,classes=classes)
        }
        kinds["hub"]?.firstOrNull{!gone(it)}?.let{i->read(i,Hub::class.java)?.let{saveHub(vm.getApplication(),it)}}
        kinds["kept"]?.firstOrNull{!gone(it)}?.let{i->read(i,Kept::class.java)?.let{vm.explore.kept=it}}
        kinds["likes"]?.firstOrNull{!gone(it)}?.let{i->runCatching{i.getAsJsonArray("data").map{it.asString}.toSet()}.getOrNull()?.let{vm.explore.store.takeLikes(it)}}
    }
}
