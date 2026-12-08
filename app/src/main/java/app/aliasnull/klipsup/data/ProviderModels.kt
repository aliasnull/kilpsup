package app.aliasnull.klipsup.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ProviderProtocol(val label: String) {
    OPENAI_COMPATIBLE("OpenAI-Compatible"),
    GEMINI_NATIVE("Google Gemini")
}

data class AiProviderConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseUrl: String,
    val modelId: String,
    val apiKey: String = "",
    val protocol: ProviderProtocol = ProviderProtocol.OPENAI_COMPATIBLE,
    val isBuiltIn: Boolean = false
)

class ProviderStore(context: Context) {
    private val prefs = context.getSharedPreferences("klipsup_providers", Context.MODE_PRIVATE)

    fun loadProviders(): List<AiProviderConfig> {
        val raw = prefs.getString("providers_json", null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultBuiltInProviders()
            saveProviders(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AiProviderConfig(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name", "Custom Provider"),
                    baseUrl = o.optString("baseUrl", ""),
                    modelId = o.optString("modelId", ""),
                    apiKey = o.optString("apiKey", ""),
                    protocol = runCatching { ProviderProtocol.valueOf(o.getString("protocol")) }
                        .getOrDefault(ProviderProtocol.OPENAI_COMPATIBLE),
                    isBuiltIn = o.optBoolean("isBuiltIn", false)
                )
            }
        }.getOrElse { defaultBuiltInProviders() }
    }

    fun saveProviders(list: List<AiProviderConfig>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("baseUrl", p.baseUrl)
                    put("modelId", p.modelId)
                    put("apiKey", p.apiKey)
                    put("protocol", p.protocol.name)
                    put("isBuiltIn", p.isBuiltIn)
                }
            )
        }
        prefs.edit().putString("providers_json", arr.toString()).apply()
    }

    fun getActiveProviderId(): String =
        prefs.getString("active_provider_id", "builtin_gemini") ?: "builtin_gemini"

    fun setActiveProviderId(id: String) {
        prefs.edit().putString("active_provider_id", id).apply()
    }

    companion object {
        fun defaultBuiltInProviders(): List<AiProviderConfig> = listOf(
            AiProviderConfig(
                id = "builtin_gemini",
                name = "Google Gemini",
                baseUrl = "https://generativelanguage.googleapis.com/v1beta",
                modelId = "gemini-2.5-flash",
                protocol = ProviderProtocol.GEMINI_NATIVE,
                isBuiltIn = true
            ),
            AiProviderConfig(
                id = "builtin_openrouter",
                name = "OpenRouter (Free & Paid)",
                baseUrl = "https://openrouter.ai/api/v1",
                modelId = "google/gemini-2.0-flash-exp:free",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                isBuiltIn = true
            ),
            AiProviderConfig(
                id = "builtin_groq",
                name = "Groq (Fast Free Tier)",
                baseUrl = "https://api.groq.com/openai/v1",
                modelId = "llama-3.3-70b-versatile",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                isBuiltIn = true
            ),
            AiProviderConfig(
                id = "builtin_openai",
                name = "OpenAI",
                baseUrl = "https://api.openai.com/v1",
                modelId = "gpt-4o-mini",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                isBuiltIn = true
            ),
            AiProviderConfig(
                id = "builtin_deepseek",
                name = "DeepSeek",
                baseUrl = "https://api.deepseek.com/v1",
                modelId = "deepseek-chat",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                isBuiltIn = true
            )
        )
    }
}
