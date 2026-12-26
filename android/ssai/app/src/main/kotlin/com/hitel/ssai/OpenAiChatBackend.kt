package com.hitel.ssai

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

internal object ActionProtocol {
    const val endpoint = "https://api.openai.com/v1/chat/completions"
    const val model = "gpt-6-luna"
    private val efforts = setOf("none", "low", "medium", "high", "xhigh", "max")
    private val gson = Gson()

    fun payload(prompt: String, turns: List<Turn>, photo: String?, effort: String): String {
        require(turns.lastOrNull()?.role == "user") { "질문을 입력해 주세요." }
        val history = turns.filter { it.role in listOf("user","assistant") && it.text.isNotBlank() }.takeLast(60)
        val messages = mutableListOf<Map<String,Any>>(mapOf("role" to "system", "content" to prompt))
        history.forEachIndexed { i, t ->
            // Like the web transport, earlier photos stay in the conversation so follow-ups can refer to them.
            val photos=if(t.role!="user")emptyList() else t.photos.orEmpty()
                .ifEmpty{if(i==history.lastIndex)listOfNotNull(photo) else emptyList()}
            val content: Any = if(photos.isNotEmpty()) {
                listOf(mapOf("type" to "text","text" to t.text)) + photos.take(3).map{url->
                    mapOf("type" to "image_url", "image_url" to mapOf("url" to url,"detail" to "high"))
                }
            } else t.text
            messages.add(mapOf("role" to t.role, "content" to content))
        }
        return gson.toJson(mapOf(
            "model" to model, "stream" to true, "messages" to messages,
            "reasoning_effort" to (if(effort in efforts)effort else "low"),
            "max_completion_tokens" to 16000
        ))
    }

    data class Frame(val delta: String="", val done: Boolean=false)

    fun frame(line: String): Frame? {
        if(!line.startsWith("data:"))return null
        val raw=line.removePrefix("data:").trim()
        if(raw=="[DONE]")return Frame(done=true)
        val data=runCatching{JsonParser.parseString(raw).asJsonObject}.getOrNull()?:return null
        if(data.has("error")&&!data.get("error").isJsonNull)throw IOException("AI 응답 오류가 발생했어요.")
        if(data.get("done")?.let{it.isJsonPrimitive&&it.asBoolean}==true)return Frame(done=true)
        val delta=runCatching{
            val choices=data.getAsJsonArray("choices")
            val token=choices?.firstOrNull()?.asJsonObject?.getAsJsonObject("delta")?.get("content")
            if(token!=null&&token.isJsonPrimitive&&token.asJsonPrimitive.isString)token.asString else ""
        }.getOrDefault("")
        return Frame(delta)
    }

    fun statusMessage(status: Int) = when(status) {
        401,403 -> "AI 인증을 완료하지 못했어요. (HTTP $status)"
        429 -> "AI 요청이 잠시 많아요. 잠시 후 다시 시도해 주세요."
        else -> "AI 응답을 받지 못했어요. (HTTP $status)"
    }
}

/** Calls OpenAI directly with the key saved on this phone, or else the one bundled at build time. */
internal class OpenAiChatBackend(context: Context):ChatReplier {
    private val assets = context.assets
    private val app = context.applicationContext
    override fun reply(turns: List<Turn>, photo: String?, effort: String, plan:CrewPlan?, onOpen:(()->Unit)->Unit): Flow<String> = flow {
        // The default is the key bundled as ssai-api-key.txt; see [AiRoute].
        val route=AiRoute.of(app,AiUse.CHAT)?:throw IOException("고른 AI를 쓸 수 없어요. 설정 › AI에서 확인해 주세요.")
        val prompt=plan?.prompt()?:(assets.open("action-prompt.txt").bufferedReader().use{it.readText()}+AppTalk.instruction+AppManuals.index()+HomeFeed.known()+AppTalk.known(SkillBook.usable.filter{!AppManuals.has(it.pkg)}))
        // A photo that was removed from the device is left out instead of failing the whole conversation.
        val withImages=turns.map{t->if(t.photos.isNullOrEmpty())t else t.copy(photos=t.photos.mapNotNull{runCatching{photoData(app,it)}.getOrNull()})}
        val body=route.fit(ActionProtocol.payload(prompt,withImages,photo,effort)).toByteArray(Charsets.UTF_8)
        val connection=URL(route.url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects=false
        onOpen{connection.disconnect()}
        try {
            connection.requestMethod="POST"
            connection.doOutput=true
            connection.connectTimeout=15000
            connection.readTimeout=120000
            connection.setRequestProperty("Content-Type","application/json")
            connection.setRequestProperty("Accept","text/event-stream")
            connection.setRequestProperty("Authorization","Bearer "+route.key)
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use{it.write(body)}
            val status=connection.responseCode
            if(status !in 200..299)throw IOException(ActionProtocol.statusMessage(status))
            if(!connection.contentType.orEmpty().contains("text/event-stream"))throw IOException("AI 응답 형식이 올바르지 않아요.")
            var done=false
            connection.inputStream.bufferedReader(Charsets.UTF_8).useLines{lines->
                for(line in lines){
                    val frame=ActionProtocol.frame(line)?:continue
                    if(frame.done){done=true;break}
                    if(frame.delta.isNotEmpty())emit(frame.delta)
                }
            }
            if(!done)throw IOException("응답이 중단됐어요. 다시 시도해 주세요.")
        }finally{connection.disconnect()}
    }.flowOn(Dispatchers.IO)
}
