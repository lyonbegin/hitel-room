package com.hitel.ssam

// 용돈미션을 서버에 두고 학생과 부모님이 서로 다른 폰에서 함께 본다. 누가 어느 칸을 고칠 수 있는지는 서버가 지킨다
import android.content.Context
import androidx.compose.runtime.*
import com.google.gson.*
import kotlinx.coroutines.*

data class Link(val pid:String="",val code:String="",val linked:Boolean=false,val name:String="")
/** 내가 응원하는 학생의 약속. pid는 그 약속 안의 내 번호 */
class Help(val id:String,val rev:Int,val pid:String,val student:String,val state:MissionState)

object MissionCloud {
    var links by mutableStateOf<List<Link>>(emptyList())
        private set
    var helping by mutableStateOf<List<Help>>(emptyList())
        private set
    var id by mutableStateOf("")
        private set
    var rev by mutableIntStateOf(0)
        private set
    /** 서버에 있는 내 약속 */
    var mine by mutableStateOf<MissionState?>(null)
        private set
    var note by mutableStateOf("")
    private var who=""
    private fun take(o:JsonObject){
        val m=o.get("mine")?.takeIf{it.isJsonObject}?.asJsonObject
        id=m?.get("id")?.asString.orEmpty();mine=m?.let{json.fromJson(it.get("state"),MissionState::class.java)};rev=m?.get("rev")?.asInt?:0
        links=m?.getAsJsonArray("people")?.map{json.fromJson(it,Link::class.java)}.orEmpty()
        helping=o.getAsJsonArray("helping").map{it.asJsonObject}.map{Help(it.get("id").asString,it.get("rev").asInt,it.get("pid").asString,it.get("student").asString,json.fromJson(it.get("state"),MissionState::class.java))}
    }
    /** 계정이 바뀌면 앞사람의 것을 비운다 */
    private fun fresh(){val now=Cloud.person?.id.orEmpty();if(now!=who){who=now;links=emptyList();helping=emptyList();id="";rev=0;mine=null;note=""}}
    private suspend fun ask(method:String,path:String,body:Any?=null):Boolean=withContext(Dispatchers.Main.immediate){
        fresh();val me=who
        if(!Cloud.signedIn)false else try{val o=withContext(Dispatchers.IO){Cloud.ask(method,path,body)};if(me!=Cloud.person?.id)false else{take(o);note="";true}}
            catch(e:CancellationException){throw e}catch(e:Exception){note=netWhy(e);if(e is CloudError&&e.code==409)again=true;false}
    }
    private var again=false
    suspend fun pull()=ask("GET","/v1/mission")
    /** 내 약속을 올린다. 그 사이에 부모님이 답했으면 서버의 것을 받는다 */
    suspend fun push(s:MissionState,vm:TutorModel?):Boolean{
        again=false
        if(ask("POST","/v1/mission",mapOf("rev" to rev,"state" to s)))return true
        if(again){val why=note;if("공부 기록" in why)vm?.let{Sync.now(it)} else{pull()};note=why}
        return false
    }
    suspend fun reply(h:Help,s:MissionState):Boolean{again=false;if(ask("POST","/v1/mission",mapOf("id" to h.id,"rev" to h.rev,"state" to s)))return true;if(again){val why=note;pull();note=why};return false}
    suspend fun join(code:String)=ask("POST","/v1/mission/join",mapOf("code" to code))
    suspend fun unlink(id:String,pid:String)=ask("POST","/v1/mission/unlink",mapOf("id" to id,"pid" to pid))
}

/** 이번 주에 걸린 용돈 한 줄. 약속이 없으면 비어 있다 */
internal fun weekPay(c:Context):String{
    val m=runCatching{json.fromJson(c.getSharedPreferences("ssam_extra",0).getString("mission-0",null),MissionState::class.java)}.getOrNull()?:return ""
    if(m.phase!="active"&&m.phase!="won")return ""
    val money="%,d원".format(Week.total(Week.approved(m)))
    return if(m.phase=="won")"이번 주 용돈 $money 달성" else "이번 주 용돈 $money · ${Week.daysDone(m)}/${Week.roll(m).map{it.due}.toSet().size}일"
}
