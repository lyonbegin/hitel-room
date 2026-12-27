package com.hitel.ssai

import android.app.ActivityManager
import android.content.Context
import com.aicallagent.app.local.LocalModelRuntime
import com.aicallagent.app.local.ReplyRequest
import com.aicallagent.app.model.CallConversation
import java.io.IOException
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine

/** What a language model is used for. Each use has its own choice; a stored model can serve several. */
enum class AiUse(val key:String,val title:String,val detail:String){
    CALL("call","전화 응대","대신 받는 전화와 대신 거는 전화에서 상대방과 대화합니다."),
    CHAT("chat","액션 채팅","질문에 답하고 전화와 앱 조작을 준비합니다."),
    APPS("apps","앱 조작과 학습","다른 앱의 화면을 보고 무엇을 누를지 정합니다. 폰 안의 모델만 쓰고, 배운 스킬을 실행할 때는 쓰지 않습니다.")
}

/** A model offered for download. The list follows Google AI Edge Gallery 1.0.23. */
data class ModelOffer(val title:String,val repo:String,val file:String,val commit:String,val bytes:Long,val ram:Int,val detail:String,val apps:Boolean=false,val login:Boolean=false,val context:Int=8192) {
    val url get()="https://huggingface.co/$repo/resolve/$commit/$file?download=true"
    val page get()="https://huggingface.co/$repo"
}
object ModelCatalog {
    val offers=listOf(
        ModelOffer("Gemma 4 E2B","litert-community/gemma-4-E2B-it-litert-lm","gemma-4-E2B-it.litertlm","6e5c4f1e395deb959c494953478fa5cec4b8008f",2_588_147_712,8,"전화, 채팅, 앱 조작에 모두 쓸 수 있습니다.",apps=true),
        ModelOffer("Gemma 4 E4B","litert-community/gemma-4-E4B-it-litert-lm","gemma-4-E4B-it.litertlm","28299f30ee4d43294517a4ac93abd6163412f07f",3_659_530_240,12,"더 똑똑하지만 고급형 휴대폰에 알맞습니다.",apps=true),
        ModelOffer("Gemma 3n E2B","google/gemma-3n-E2B-it-litert-lm","gemma-3n-E2B-it-int4.litertlm","ba9ca88da013b537b6ed38108be609b8db1c3a16",3_655_827_456,8,"이전 세대의 대화 모델입니다.",login=true),
        ModelOffer("Gemma 3n E4B","google/gemma-3n-E4B-it-litert-lm","gemma-3n-E4B-it-int4.litertlm","297ed75955702dec3503e00c2c2ecbbf475300bc",4_919_541_760,12,"이전 세대의 큰 대화 모델입니다.",login=true),
        ModelOffer("Gemma 3 1B","litert-community/Gemma3-1B-IT","gemma3-1b-it-int4.litertlm","42d538a932e8d5b12e6b3b455f5572560bd60b2c",584_417_280,6,"작고 빠르지만 답이 단순합니다.",login=true,context=4096),
        ModelOffer("Qwen 2.5 1.5B","litert-community/Qwen2.5-1.5B-Instruct","Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm","5e6e7a58d03777898b31330a15d2e0a5a9107de3",1_597_922_856,6,"작은 대화 모델입니다. 한국어 품질은 직접 확인해 주세요.",context=4096),
        ModelOffer("DeepSeek R1 1.5B","litert-community/DeepSeek-R1-Distill-Qwen-1.5B","DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm","e34bb88632342d1f9640bad579a45134eb1cf988",1_833_451_520,6,"생각한 뒤 답하는 모델이라 느리고, 한국어와 전화 응대에는 알맞지 않을 수 있습니다.",context=4096))
    fun of(name:String)=offers.find{it.file==name}
    fun title(name:String)=of(name)?.title?:name.removeSuffix(".litertlm")
    /** The phone's advertised memory in GB; the system reports a little less than that. */
    fun memory(c:Context)=ActivityManager.MemoryInfo().let{c.getSystemService(ActivityManager::class.java).getMemoryInfo(it);kotlin.math.ceil(it.totalMem/1073741824.0).toInt()}
    /** Set when a model asks for more memory than this phone has. */
    fun warning(c:Context,o:ModelOffer)=memory(c).let{if(it<o.ram)"이 휴대폰 메모리("+it+"GB)로는 부족할 수 있습니다. "+o.ram+"GB 이상을 권합니다." else ""}
}

/** Routes each use to an AI on the internet or to a model on the phone. */
object Ai {
    private fun prefs(c:Context)=c.getSharedPreferences("ssai-models",Context.MODE_PRIVATE)
    private fun runtime(c:Context)=if(CallPrefs.localSupported())runCatching{LocalModelRuntime.get(c)}.getOrNull() else null
    /** The chosen model's hash, an own key as "own:…", or empty for the default AI. */
    fun choice(c:Context,use:AiUse):String {
        val hash=prefs(c).getString(use.key,"").orEmpty()
        if(use==AiUse.CALL)return if(CallPrefs.local(c))runtime(c)?.models()?.firstOrNull{it.active}?.sha256.orEmpty() else hash.takeIf{AiRoute.provider(it)!=null}.orEmpty()
        if(use==AiUse.APPS){
            // The model on the phone picks the commands. The chat AI is asked only when it gets stuck; see AppSolver.kt. Without a choice the best stored model is taken.
            val all=runtime(c)?.models().orEmpty()
            return (all.find{it.sha256==hash}?:all.filter{ModelCatalog.of(it.name)?.apps==true}.minByOrNull{it.bytes}?:all.maxByOrNull{it.bytes})?.sha256.orEmpty()
        }
        return if(CallPrefs.localSupported()||AiRoute.provider(hash)!=null)hash else ""
    }
    /** For calls the model is swapped in the engine itself. False while a call or another task holds it. */
    fun choose(c:Context,use:AiUse,hash:String):Boolean {
        if(use!=AiUse.CALL){prefs(c).edit().putString(use.key,hash).apply();return true}
        val r=runtime(c)
        if(AiRoute.cloud(hash)){prefs(c).edit().putString(use.key,hash).apply();CallPrefs.setLocal(c,false);return true}
        run{
            r?:return false
            if(r.models().none{it.active&&it.sha256==hash}&&!r.selectModel(hash))return false
        }
        CallPrefs.setLocal(c,hash.isNotEmpty())
        return true
    }
    /** Uses that lose their model go back to GPT. Returns their names, because words will now leave the phone. */
    fun forget(c:Context,hash:String,wasCall:Boolean):List<String> {
        val lost=AiUse.entries.filter{it!=AiUse.APPS}.filter{if(it==AiUse.CALL)wasCall&&CallPrefs.local(c) else prefs(c).getString(it.key,"")==hash}
        lost.forEach{if(it==AiUse.CALL)CallPrefs.setLocal(c,false) else choose(c,it,"")}
        return lost.map{it.title}
    }
    private fun entry(c:Context,use:AiUse)=choice(c,use).takeIf{!AiRoute.cloud(it)}?.let{h->runtime(c)?.models()?.find{it.sha256==h}}
    fun name(c:Context,use:AiUse)=if(AiRoute.cloud(choice(c,use)))(if(use==AiUse.APPS)"받은 모델 없음" else AiRoute.name(c,choice(c,use))) else entry(c,use)?.let{ModelCatalog.title(it.name)}?:"모델을 다시 골라 주세요"
    fun ready(c:Context,use:AiUse)=if(AiRoute.cloud(choice(c,use)))use!=AiUse.APPS&&AiRoute.ready(c,use) else entry(c,use)!=null
    /** How many UTF-8 bytes a request may hold. Bytes bound tokens from above only for Latin text; Korean takes about three per syllable. */
    fun window(c:Context,use:AiUse):Int {
        val e=entry(c,use)?:return 60000
        val tokens=ModelCatalog.of(e.name)?.context?:if(e.bytes>2_000_000_000L)8192 else 4096
        return tokens*2+tokens/4
    }
    private val worker=Executors.newCachedThreadPool()
    private suspend fun cloud(c:Context,use:AiUse,system:String,user:String):String=suspendCancellableCoroutine{k->
        var drop:(()->Unit)?=null
        k.invokeOnCancellation{worker.execute{runCatching{drop?.invoke()}}}
        worker.execute{
            val r=runCatching{CallAi.complete(c,system,listOf("user" to user),45000,use){drop=it}}
            if(k.isActive)r.fold({k.resume(it)},{k.resumeWithException(IOException(when((it as? CallAiException)?.code){"KEY"->"설정 › AI에서 쓸 AI를 확인해 주세요.";"RATE"->"AI 요청이 잠시 많아요. 잠시 후 다시 해 주세요.";else->"AI에 연결하지 못했어요. 인터넷을 확인해 주세요."}))})
        }
    }
    suspend fun local(c:Context,hash:String,system:String,lines:List<Pair<String,String>>,limit:Int,tokens:Int,seconds:Int,tools:List<String> = emptyList()):String {
        val r=runtime(c)?:throw IOException("이 휴대폰에서는 폰 안의 모델을 쓸 수 없어요.")
        val history=lines.map{CallConversation.Message(it.first,it.second)}
        val request=try{if(tools.isEmpty())ReplyRequest.roomy(system,history,limit,tokens) else ReplyRequest.withTools(system,history,limit,tokens,tools)}
            catch(e:IllegalArgumentException){throw IOException("이 모델에는 내용이 너무 길어요. 더 큰 모델이나 다른 AI를 골라 주세요.")}
        repeat(40){
            val result=suspendCancellableCoroutine<Pair<String,String>?>{k->
                k.invokeOnCancellation{r.cancelAsk()}
                val refused=r.ask(hash,request,seconds){answer,error->if(k.isActive)k.resume(answer to error)}
                if(refused=="LOCAL_BUSY"){if(k.isActive)k.resume(null)}
                else if(refused.isNotEmpty()&&k.isActive)k.resume("" to refused)
            }
            if(result!=null){
                if(result.second.isEmpty())return result.first
                throw IOException(when(result.second){
                    "HELD"->"전화 응대가 폰 안의 다른 모델을 쓰고 있어요. 같은 모델이나 다른 AI로 바꾸거나 응대를 잠시 꺼 주세요."
                    "MISSING_MODEL"->"고른 모델이 폰에 없어요. 설정 › AI에서 다시 골라 주세요.";"MEMORY"->"메모리가 부족해요. 더 작은 모델을 써 주세요."
                    "TIMEOUT"->"폰 안의 모델이 너무 오래 걸려 멈췄어요.";"CANCELLED"->"전화가 와서 폰 안의 모델을 잠시 양보했어요. 다시 해 주세요."
                    "LOAD_FAILED"->"모델을 불러오지 못했어요. 실행 방식이나 모델을 바꿔 주세요.";else->"폰 안의 모델이 답을 만들지 못했어요."})
            }
            delay(250)
        }
        throw IOException("폰 안의 모델이 다른 일을 하고 있어요. 잠시 후 다시 해 주세요.")
    }
    suspend fun think(c:Context,use:AiUse,system:String,user:String,tools:List<String> = emptyList()):String {
        val hash=choice(c,use)
        if(use==AiUse.APPS){
            if(hash.isEmpty())throw IOException("앱을 조작할 폰 안의 모델이 없어요. 설정 › AI에서 Gemma 4를 받아 주세요.")
            return local(c,hash,system,listOf("user" to user),window(c,use),if(tools.isEmpty())700 else 220,240,tools)
        }
        return if(AiRoute.cloud(hash))cloud(c,use,system,user) else local(c,hash,system,listOf("user" to user),window(c,use),400,180)
    }
}

/** The action chat's model: GPT with its drawn answers, or a model on the phone with plain ones. */
internal class ChosenChatBackend(private val context:Context):PhoneReplier {
    private val cloud=OpenAiChatBackend(context)
    /** Only OpenAI itself remembers a conversation and calls functions here; every other AI is asked as before. */
    override fun replyIn(chat:Chat,onOpen:(()->Unit)->Unit):Flow<String> =
        if(AiRoute.cloud(Ai.choice(context,AiUse.CHAT)))cloud.replyIn(chat,onOpen) else reply(chat.turns,chat.pendingPhoto,chat.pendingEffort?:"low",null,onOpen)
    override fun reply(turns:List<Turn>,photo:String?,effort:String,plan:CrewPlan?,onOpen:(()->Unit)->Unit):Flow<String> {
        val hash=Ai.choice(context,AiUse.CHAT)
        if(AiRoute.cloud(hash))return cloud.reply(turns,photo,effort,plan,onOpen)
        return flow{
            // Words the owner keeps on the phone are not sent out without asking, not even once.
            if(photo!=null||turns.lastOrNull()?.photos?.isNotEmpty()==true)throw IOException("폰 안의 AI는 사진을 볼 수 없어요. 설정 › AI에서 다른 AI를 골라 주세요.")
            if(plan!=null)throw IOException("폰 안의 AI로는 대화로 크루를 만들 수 없어요. 아래 설정 확인에서 직접 적거나 설정 › AI에서 다른 AI를 골라 주세요.")
            val lines=turns.filter{it.role in listOf("user","assistant")&&it.text.isNotBlank()}.takeLast(20).map{it.role to readable(it)}
            emit(Ai.local(context,hash,plain+AppTalk.instruction+AppManuals.index()+AppTalk.known(SkillBook.usable.filter{!AppManuals.has(it.pkg)}),lines,Ai.window(context,AiUse.CHAT),700,180))
        }
    }
    private val plain="당신은 휴대폰 안에서 일하는 한국어 비서 SSAI입니다. 존댓말로 짧고 정확하게 답하고 모르는 것은 모른다고 하세요. 꾸밈 기호는 쓰지 마세요.\n"+
        "주인이 어딘가에 대신 전화해 달라고 하면 물어볼 내용을 정리해 확인을 받고, 답변 마지막 줄에 //CALL {\"name\":\"상대방 이름\",\"number\":\"주인이 알려 준 번호\",\"goal\":\"알아볼 내용\",\"share\":\"상대방에게 말해도 되는 정보\",\"say\":\"첫 질문\"}을 붙이세요. 전화는 앱이 겁니다."
}
