package com.hitel.space.mind

import android.util.Log
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.OpenApiTool
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.google.ai.edge.litertlm.ToolCall
import com.google.ai.edge.litertlm.tool
import org.json.JSONArray
import org.json.JSONObject

/**
 * The one way the village asks Gemma. Python hands over a whole conversation; what Gemma has already read is not read again
 * when the new question only continues the last conversation. Nothing here answers in Gemma's place.
 */
@OptIn(ExperimentalApi::class)
object Think {
    private const val TAG = "SpaceThink"
    private class Held(val key: String, val said: MutableList<String>, val talk: Conversation)

    private val lock = Any()
    private var engine: Engine? = null
    private var held: Held? = null
    @Volatile private var active: Conversation? = null
    @Volatile private var village: Village? = null

    @JvmStatic fun attach(v: Village?) { village = v }
    @JvmStatic fun use(e: Engine?) = synchronized(lock) { drop(); engine = e }
    @JvmStatic fun cancel() { runCatching { active?.cancelProcess() } }
    private fun drop() { held?.let { runCatching { it.talk.close() } }; held = null }

    @JvmStatic fun state(): String = MainActivity.gemma(null)?.state() ?: """{"model":0,"ai":"none","err":""}"""
    @JvmStatic fun awake(on: Boolean) { village?.awake(on) }
    @JvmStatic fun partial(): String = ""

    private fun turn(m: JSONObject): String = m.getString("role") + "\u0000" + m.optString("content") + "\u0000" +
        (m.optJSONArray("calls")?.let { a -> (0 until a.length()).joinToString("|") { a.getJSONObject(it).let { c -> c.getString("name") + JSONObject(c.getString("arguments").ifBlank { "{}" }) } } } ?: "")

    private fun map(o: JSONObject): Map<String, Any?> = o.keys().asSequence().associateWith { plain(o.get(it)) }
    private fun plain(v: Any?): Any? = when (v) {
        is JSONObject -> map(v)
        is JSONArray -> (0 until v.length()).map { plain(v.get(it)) }
        JSONObject.NULL -> null
        else -> v
    }

    private fun message(group: List<JSONObject>): Message {
        val text = group.joinToString("\n\n") { it.optString("content") }
        return when (group[0].getString("role")) {
            "tool" -> Message.tool(Contents.of(group.map { Content.ToolResponse(it.optString("name"), it.optString("content")) }))
            "assistant" -> {
                val calls = group.flatMap { m -> m.optJSONArray("calls")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList() }
                    .map { ToolCall(it.getString("name"), map(JSONObject(it.getString("arguments").ifBlank { "{}" }))) }
                if (calls.isEmpty()) Message.model(text) else Message.model(Contents.of(text), calls)
            }
            else -> Message.user(text)
        }
    }

    /** Turns one after another by the same speaker are one turn to Gemma. */
    private fun groups(a: List<JSONObject>): List<List<JSONObject>> {
        val out = mutableListOf<MutableList<JSONObject>>()
        for (m in a) if (out.isNotEmpty() && out.last()[0].getString("role") == m.getString("role")) out.last() += m else out += mutableListOf(m)
        return out
    }

    @JvmStatic fun chat(request: String): String = synchronized(lock) {
        val began = System.currentTimeMillis()
        try {
            val e = engine ?: return@synchronized JSONObject().put("error", "Gemma가 아직 깨어 있지 않아요").toString()
            val q = JSONObject(request)
            var all = q.getJSONArray("messages").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            // A tool's answer must say which tool it was; the original keeps only the call's number.
            val names = HashMap<String, String>()
            for (m in all) m.optJSONArray("calls")?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { names[it.optString("id")] = it.getString("name") } }
            for (m in all) if (m.getString("role") == "tool" && m.optString("name").isEmpty()) m.put("name", names[m.optString("id")] ?: "tool")
            var system: String? = null
            if (all.size > 1 && all[0].getString("role") == "system") { system = all[0].optString("content"); all = all.drop(1) }
            if (all.size == 1 && all[0].getString("role") == "system") all[0].put("role", "user")
            val tools = q.getJSONArray("tools").let { a -> (0 until a.length()).map { a.getString(it) } }
            val max = q.getInt("max"); val think = q.optBoolean("think")
            val key = listOf(system, tools, max, think, q.getDouble("temperature")).toString()
            val said = all.map(::turn)
            var h = held?.takeIf { it.key == key && said.size > it.said.size && said.subList(0, it.said.size) == it.said }
            val fresh: List<JSONObject>
            if (h != null) fresh = all.drop(h.said.size)
            else {
                drop()
                val g = groups(all)
                fresh = g.last()
                val made = e.createConversation(ConversationConfig(system?.let { Contents.of(it) }, g.dropLast(1).map(::message),
                    tools.map { json -> tool(object : OpenApiTool {
                        override fun getToolDescriptionJsonString() = json
                        override fun execute(paramsJsonString: String) = "{}"
                    }) }, SamplerConfig(topK = 64, topP = 0.95, temperature = q.getDouble("temperature")), false, null, emptyMap(), null, false, max, ThinkingConfig(think, 0)))
                h = Held(key, said.dropLast(fresh.size).toMutableList(), made); held = h
            }
            val reused = h.said.isNotEmpty() && fresh.size < all.size
            active = h.talk
            val reply: Message = try { h.talk.sendMessage(message(fresh)) } finally { active = null }
            val text = reply.contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
            val calls = JSONArray()
            for (c in reply.toolCalls) calls.put(JSONObject().put("name", c.name).put("arguments", JSONObject(c.arguments as Map<*, *>)))
            val b = runCatching { h.talk.getBenchmarkInfo() }.getOrNull()
            val out = b?.lastDecodeTokenCount ?: 0; val read = b?.lastPrefillTokenCount ?: 0
            val answer = JSONObject().put("role", "assistant").put("content", text).put("calls", JSONArray().also { a -> for (i in 0 until calls.length()) calls.getJSONObject(i).let { a.put(JSONObject().put("name", it.getString("name")).put("arguments", it.getJSONObject("arguments").toString())) } })
            h.said.clear(); h.said += said; h.said += turn(answer)
            Log.i(TAG, "answer ${System.currentTimeMillis() - began}ms read=$read wrote=$out turns=${all.size} kept=$reused calls=${calls.length()} [${text.take(160).replace('\n', ' ')}]")
            JSONObject().put("content", text).put("thinking", reply.channels["thought"] ?: JSONObject.NULL).put("finish", if (out >= max) "length" else if (calls.length() > 0) "tool_calls" else "stop")
                .put("tool_calls", calls).put("in", read).put("out", out).toString()
        } catch (t: Throwable) {
            Log.w(TAG, "ask", t); drop()
            JSONObject().put("error", (t.message ?: t.javaClass.simpleName).take(300)).toString()
        }
    }
}
