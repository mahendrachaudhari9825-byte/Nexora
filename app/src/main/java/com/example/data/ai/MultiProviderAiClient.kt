package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import com.example.domain.model.AiProvider
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MultiProviderAiClient"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

data class ExternalProviderResult(
    val text: String,
    val modelId: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val totalTokens: Int,
    val latencyMs: Long
)

@Singleton
class MultiProviderAiClient @Inject constructor() {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun resolveEffectiveApiKey(
        provider: AiProvider,
        inAppKey: String?
    ): String {
        if (!provider.requiresKey) return ""
        val trimmedInApp = inAppKey?.trim().orEmpty()
        if (trimmedInApp.isNotBlank()) return trimmedInApp

        val fieldName = provider.envKeyName
        val rawKey = if (fieldName.isNotBlank()) {
            try {
                BuildConfig::class.java.getField(fieldName).get(null) as? String ?: ""
            } catch (_: Exception) {
                ""
            }
        } else ""

        val cleaned = rawKey.trim()
        if (cleaned.contains("PLACEHOLDER", ignoreCase = true)) return ""
        return cleaned
    }

    /**
     * Executes streaming chat completion from OpenRouter or Groq.
     * Invokes [onChunk] as text increments arrive.
     */
    suspend fun streamChatCompletion(
        modelOption: StudioModelOption,
        apiKey: String,
        messages: List<StudioMessage>,
        systemInstruction: String,
        settings: StudioRunSettings,
        attachments: List<StudioAttachment> = emptyList(),
        onChunk: suspend (accumulatedText: String, delta: String) -> Unit
    ): ExternalProviderResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val provider = modelOption.provider
        val endpoint = provider.defaultEndpoint

        if (!endpoint.startsWith("https://")) {
            throw IllegalStateException("Insecure endpoint rejected for ${provider.displayName}.")
        }
        if (apiKey.isBlank()) {
            val keyName = provider.envKeyName
            throw IllegalStateException(
                "Missing API key for ${provider.displayName}. Please configure your $keyName in AI Keys & Providers or AI Studio Secrets."
            )
        }

        val requestJson = buildChatPayload(
            modelOption = modelOption,
            messages = messages,
            systemInstruction = systemInstruction,
            settings = settings,
            attachments = attachments,
            stream = true
        )

        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(requestJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")

        if (provider == AiProvider.OPENROUTER) {
            requestBuilder.addHeader("HTTP-Referer", "https://nexora.aistudio.app")
            requestBuilder.addHeader("X-Title", "NEXORA Studio")
        }

        val request = requestBuilder.build()
        val accumulated = StringBuilder()

        try {
            var promptTokens = 0
            var completionTokens = 0
            var totalTokens = 0

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string().orEmpty()
                    val friendly = parseApiError(response.code, errorBody, provider)
                    throw IOException(friendly)
                }

                val source = response.body?.source() ?: throw IOException("Empty response body from ${provider.displayName}")

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val rawLine = source.readUtf8Line() ?: break
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith(":")) continue // SSE comment/keepalive

                    if (line.startsWith("data:")) {
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break

                        try {
                            val chunkObj = JSONObject(data)
                            val choices = chunkObj.optJSONArray("choices")
                            if (choices != null && choices.length() > 0) {
                                val firstChoice = choices.getJSONObject(0)
                                val delta = firstChoice.optJSONObject("delta")
                                val content = delta?.optString("content")
                                if (!content.isNullOrEmpty()) {
                                    accumulated.append(content)
                                    onChunk(accumulated.toString(), content)
                                }
                            }
                            val usage = chunkObj.optJSONObject("usage")
                            if (usage != null) {
                                promptTokens = usage.optInt("prompt_tokens", promptTokens)
                                completionTokens = usage.optInt("completion_tokens", completionTokens)
                                totalTokens = usage.optInt("total_tokens", totalTokens)
                            }
                        } catch (e: Exception) {
                            Log.d(TAG, "SSE parse skip: ${e.message}")
                        }
                    }
                }
            }

            val elapsed = System.currentTimeMillis() - startTime
            if (totalTokens == 0) {
                // Approximate token count: ~4 chars per token
                completionTokens = (accumulated.length / 4).coerceAtLeast(1)
                totalTokens = promptTokens + completionTokens
            }

            ExternalProviderResult(
                text = accumulated.toString(),
                modelId = modelOption.modelId,
                promptTokens = promptTokens,
                completionTokens = completionTokens,
                totalTokens = totalTokens,
                latencyMs = elapsed
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Request to ${provider.displayName} failed", e)
            throw e
        }
    }

    /**
     * Executes non-streaming single-shot chat completion from OpenRouter or Groq.
     */
    suspend fun executeChatCompletion(
        modelOption: StudioModelOption,
        apiKey: String,
        messages: List<StudioMessage>,
        systemInstruction: String,
        settings: StudioRunSettings,
        attachments: List<StudioAttachment> = emptyList()
    ): ExternalProviderResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val provider = modelOption.provider
        val endpoint = provider.defaultEndpoint

        if (!endpoint.startsWith("https://")) {
            throw IllegalStateException("Insecure endpoint rejected for ${provider.displayName}.")
        }
        if (apiKey.isBlank()) {
            throw IllegalStateException(
                "Missing API key for ${provider.displayName}. Please configure your ${provider.envKeyName} in AI Keys & Providers."
            )
        }

        val requestJson = buildChatPayload(
            modelOption = modelOption,
            messages = messages,
            systemInstruction = systemInstruction,
            settings = settings,
            attachments = attachments,
            stream = false
        )

        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(requestJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")

        if (provider == AiProvider.OPENROUTER) {
            requestBuilder.addHeader("HTTP-Referer", "https://nexora.aistudio.app")
            requestBuilder.addHeader("X-Title", "NEXORA Studio")
        }

        val bodyString = httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string().orEmpty()
                val friendly = parseApiError(response.code, errorBody, provider)
                throw IOException(friendly)
            }
            response.body?.string() ?: throw IOException("Empty response from ${provider.displayName}")
        }
        val jsonObj = JSONObject(bodyString)
        val choices = jsonObj.getJSONArray("choices")
        val message = choices.getJSONObject(0).getJSONObject("message")
        val text = message.optString("content", "")

        val usage = jsonObj.optJSONObject("usage")
        val promptTokens = usage?.optInt("prompt_tokens") ?: 0
        val completionTokens = usage?.optInt("completion_tokens") ?: (text.length / 4).coerceAtLeast(1)
        val totalTokens = usage?.optInt("total_tokens") ?: (promptTokens + completionTokens)

        val elapsed = System.currentTimeMillis() - startTime
        ExternalProviderResult(
            text = text,
            modelId = modelOption.modelId,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
            totalTokens = totalTokens,
            latencyMs = elapsed
        )
    }

    private fun buildChatPayload(
        modelOption: StudioModelOption,
        messages: List<StudioMessage>,
        systemInstruction: String,
        settings: StudioRunSettings,
        attachments: List<StudioAttachment>,
        stream: Boolean
    ): JSONObject {
        val root = JSONObject()
        root.put("model", modelOption.modelId)
        root.put("stream", stream)
        root.put("temperature", settings.temperature.toDouble())
        root.put("top_p", settings.topP.toDouble())
        root.put("max_tokens", settings.maxOutputTokens)

        val messagesArray = JSONArray()

        // System prompt
        if (systemInstruction.isNotBlank()) {
            val sysObj = JSONObject()
            sysObj.put("role", "system")
            sysObj.put("content", systemInstruction.trim())
            messagesArray.put(sysObj)
        }

        // History messages
        messages.forEach { msg ->
            if (msg.role != "system") {
                val msgObj = JSONObject()
                msgObj.put("role", if (msg.role == "model" || msg.role == "assistant") "assistant" else "user")
                msgObj.put("content", msg.text)
                messagesArray.put(msgObj)
            }
        }

        // Include attachment snippets on the last user message so external providers receive them
        if (attachments.isNotEmpty()) {
            val notes = attachments.joinToString("\n\n") { att ->
                "[Attachment: ${att.displayName} (${att.kind.label})]\n${att.textSnippet ?: "Binary attachment (${att.formattedSize()})"}"
            }
            var appendedToExisting = false
            for (idx in messagesArray.length() - 1 downTo 0) {
                val existing = messagesArray.getJSONObject(idx)
                if (existing.optString("role") == "user") {
                    existing.put("content", "${existing.optString("content")}\n\n$notes".trim())
                    appendedToExisting = true
                    break
                }
            }
            if (!appendedToExisting) {
                val attObj = JSONObject()
                attObj.put("role", "user")
                attObj.put("content", notes)
                messagesArray.put(attObj)
            }
        }

        root.put("messages", messagesArray)
        return root
    }

    private fun parseApiError(code: Int, body: String, provider: AiProvider): String {
        val errorMsg = try {
            val obj = JSONObject(body)
            val err = obj.optJSONObject("error")
            err?.optString("message") ?: body
        } catch (_: Exception) {
            body
        }

        return when (code) {
            401, 403 -> "Authentication failed for ${provider.displayName} (HTTP $code). Please verify your API key in AI Keys & Providers."
            429 -> "Rate limit reached on ${provider.displayName} (HTTP 429). Please wait a moment or switch to Gemini."
            503, 504 -> "${provider.displayName} is temporarily unavailable (HTTP $code). Trying fallback model."
            else -> "${provider.displayName} error ($code): ${errorMsg.take(180)}"
        }
    }
}
