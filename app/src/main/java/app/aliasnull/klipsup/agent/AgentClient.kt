package app.aliasnull.klipsup.agent

import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.ProviderProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AgentMessage(
    val role: String,
    val text: String,
    val appliedCode: String? = null
)

data class ConnectionTestResult(
    val ok: Boolean,
    val latencyMs: Long,
    val message: String
)

class KlipsupAgentClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchModels(provider: AiProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        if (provider.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Enter API Key first to fetch models."))
        }
        runCatching {
            val base = provider.baseUrl.trimEnd('/')
            when (provider.protocol) {
                ProviderProtocol.GEMINI_NATIVE -> {
                    val url = "$base/models?key=${provider.apiKey.trim()}"
                    val req = Request.Builder().url(url).get().build()
                    http.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${body.take(200)}")
                        val arr = JSONObject(body).optJSONArray("models") ?: JSONArray()
                        (0 until arr.length()).mapNotNull { i ->
                            arr.getJSONObject(i).optString("name").removePrefix("models/").takeIf { it.isNotBlank() }
                        }.distinct().sorted()
                    }
                }
                ProviderProtocol.OPENAI_COMPATIBLE -> {
                    val cleanBase = base.removeSuffix("/chat/completions")
                    val url = "$cleanBase/models"
                    val req = Request.Builder()
                        .url(url)
                        .addHeader("Authorization", "Bearer ${provider.apiKey.trim()}")
                        .get()
                        .build()
                    http.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${body.take(200)}")
                        val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
                        (0 until arr.length()).mapNotNull { i ->
                            arr.getJSONObject(i).optString("id").takeIf { it.isNotBlank() }
                        }.distinct().sorted()
                    }
                }
            }
        }
    }

    suspend fun testConnection(provider: AiProviderConfig): ConnectionTestResult = withContext(Dispatchers.IO) {
        if (provider.apiKey.isBlank()) {
            return@withContext ConnectionTestResult(false, 0, "API key is empty")
        }
        if (provider.modelId.isBlank()) {
            return@withContext ConnectionTestResult(false, 0, "Model ID is empty")
        }
        val start = System.currentTimeMillis()
        val res = runCatching {
            when (provider.protocol) {
                ProviderProtocol.GEMINI_NATIVE -> callGemini(provider, "Reply with OK.", emptyList(), "ping")
                ProviderProtocol.OPENAI_COMPATIBLE -> callOpenAiCompatible(provider, "Reply with OK.", emptyList(), "ping")
            }
        }
        val elapsed = System.currentTimeMillis() - start
        res.fold(
            onSuccess = { reply ->
                ConnectionTestResult(true, elapsed, "Connected (${elapsed}ms) · ${reply.take(40).replace("\n", " ")}")
            },
            onFailure = { err ->
                ConnectionTestResult(false, elapsed, err.message ?: "Connection failed")
            }
        )
    }

    suspend fun sendPrompt(
        provider: AiProviderConfig,
        project: KlipsupProject,
        history: List<AgentMessage>,
        userPrompt: String
    ): Result<AgentMessage> = withContext(Dispatchers.IO) {
        if (provider.apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API key missing for ${provider.name}. Open Settings → AI Providers (BYOK) to configure.")
            )
        }

        val systemPrompt = """
            You are KLIPSUP Agent, an integrated AI video director & coding agent inside an Android WebGL2 video editor.
            Active Project: "${project.title}" (${project.settings.summaryLabel}, ${project.settings.aspectRatio.label}, ${project.durationSec}s).
            Current Clips: ${project.clips.joinToString { "${it.trackType.label}:${it.name}[${it.startSec}s-${it.endSec}s]" }}.
            Current Scene JS Code:
            ```javascript
            ${project.sceneCode}
            ```
            If the user asks to change visuals, animations, shaders, or code, include ONE complete updated ```javascript ... ``` block defining `function render({ gl, canvas, time, width, height, caption, renderDefault })`.
            Keep responses concise and clear.
        """.trimIndent()

        runCatching {
            val replyText = when (provider.protocol) {
                ProviderProtocol.GEMINI_NATIVE -> callGemini(provider, systemPrompt, history, userPrompt)
                ProviderProtocol.OPENAI_COMPATIBLE -> callOpenAiCompatible(provider, systemPrompt, history, userPrompt)
            }
            val extractedCode = extractJsCodeBlock(replyText)
            AgentMessage(role = "assistant", text = replyText, appliedCode = extractedCode)
        }
    }

    private fun callOpenAiCompatible(
        provider: AiProviderConfig,
        systemPrompt: String,
        history: List<AgentMessage>,
        userPrompt: String
    ): String {
        val base = provider.baseUrl.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(8).forEach { msg ->
                put(JSONObject().put("role", msg.role).put("content", msg.text))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject().apply {
            put("model", provider.modelId)
            put("messages", messages)
            put("temperature", 0.4)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${provider.apiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${body.take(260)}")
            }
            val root = JSONObject(body)
            return root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    private fun callGemini(
        provider: AiProviderConfig,
        systemPrompt: String,
        history: List<AgentMessage>,
        userPrompt: String
    ): String {
        val base = provider.baseUrl.trimEnd('/')
        val url = "$base/models/${provider.modelId}:generateContent?key=${provider.apiKey.trim()}"

        val contents = JSONArray().apply {
            history.takeLast(8).forEach { msg ->
                val geminiRole = if (msg.role == "assistant") "model" else "user"
                put(
                    JSONObject()
                        .put("role", geminiRole)
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
            }
            put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            )
        }

        val payload = JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
            put("contents", contents)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: ${body.take(260)}")
            }
            val root = JSONObject(body)
            return root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }
    }

    private fun extractJsCodeBlock(text: String): String? {
        val regex = Regex("```(?:javascript|js)?\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        return regex.find(text)?.groupValues?.getOrNull(1)?.trim()
    }
}
