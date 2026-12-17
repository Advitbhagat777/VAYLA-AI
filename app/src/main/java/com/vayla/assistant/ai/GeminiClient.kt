package com.vayla.assistant.ai

import com.vayla.assistant.data.AiConfig
import com.vayla.assistant.data.AppLanguage
import com.vayla.assistant.data.ChatMessage
import com.vayla.assistant.data.MessageRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

sealed class AiResult {
    data class TextSuccess(val text: String) : AiResult()
    data class Error(val message: String, val isConfigurationIssue: Boolean = false) : AiResult()
}

class GeminiClient {

    suspend fun sendMessage(
        config: AiConfig,
        language: AppLanguage,
        history: List<ChatMessage>,
        userPrompt: String,
        imageBase64: String? = null,
        imageMimeType: String? = null
    ): AiResult = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext AiResult.Error(
                message = "AI service is not configured yet. Open Settings -> AI Configuration to connect your VAYLA Companion Server URL or enter your personal Gemini API key.",
                isConfigurationIssue = true
            )
        }

        val systemInstruction = buildSystemPrompt(language, config.codingAssistantMode)

        return@withContext if (config.backendProxyUrl.isNotBlank()) {
            callCompanionProxy(
                proxyBaseUrl = config.backendProxyUrl,
                systemInstruction = systemInstruction,
                language = language,
                history = history,
                userPrompt = userPrompt,
                imageBase64 = imageBase64,
                imageMimeType = imageMimeType,
                codingMode = config.codingAssistantMode
            )
        } else {
            callDirectGeminiApi(
                apiKey = config.personalApiKey,
                model = config.defaultModel,
                systemInstruction = systemInstruction,
                history = history,
                userPrompt = userPrompt,
                imageBase64 = imageBase64,
                imageMimeType = imageMimeType
            )
        }
    }

    private fun buildSystemPrompt(language: AppLanguage, codingMode: Boolean): String {
        val base = StringBuilder()
        base.append("You are VAYLA, a friendly, accurate, and capable AI assistant on Android. ")
        base.append("Always respond in ${language.displayName} (${language.nativeName}) unless the user explicitly asks to translate or use another language. ")
        base.append("Format code in fenced markdown blocks with language identifiers (such as ```kotlin, ```python, ```cpp, ```arduino, ```html, ```css, ```javascript). ")
        if (codingMode) {
            base.append("Coding Assistant mode is active: prioritize clean, runnable code, clear debugging root-cause explanations, edge-case checks, and ESP32/Arduino hardware accuracy when relevant. ")
        }
        return base.toString()
    }

    private fun callCompanionProxy(
        proxyBaseUrl: String,
        systemInstruction: String,
        language: AppLanguage,
        history: List<ChatMessage>,
        userPrompt: String,
        imageBase64: String?,
        imageMimeType: String?,
        codingMode: Boolean
    ): AiResult {
        return runCatching {
            val cleanBase = proxyBaseUrl.trimEnd('/')
            val url = URL("$cleanBase/api/chat")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }

            val historyJson = JSONArray()
            history.takeLast(12).forEach { msg ->
                if (msg.role != MessageRole.ERROR) {
                    historyJson.put(JSONObject().apply {
                        put("role", if (msg.role == MessageRole.USER) "user" else "assistant")
                        put("text", msg.text)
                    })
                }
            }

            val payload = JSONObject().apply {
                put("prompt", userPrompt)
                put("language", language.displayName)
                put("codingMode", codingMode)
                put("systemInstruction", systemInstruction)
                put("history", historyJson)
                if (imageBase64 != null && imageMimeType != null) {
                    put("imageBase64", imageBase64)
                    put("imageMimeType", imageMimeType)
                }
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream ?: conn.inputStream, Charsets.UTF_8)).readText()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(body).optString("error") }.getOrNull()
                return AiResult.Error("Server error ($code): ${errMsg?.ifBlank { body } ?: body}")
            }
            val json = JSONObject(body)
            val reply = json.optString("text")
            if (reply.isBlank()) {
                AiResult.Error("Empty response received from VAYLA server.")
            } else {
                AiResult.TextSuccess(reply)
            }
        }.getOrElse { ex ->
            AiResult.Error("Network error connecting to VAYLA server: ${ex.localizedMessage ?: "Check your internet connection."}")
        }
    }

    private fun callDirectGeminiApi(
        apiKey: String,
        model: String,
        systemInstruction: String,
        history: List<ChatMessage>,
        userPrompt: String,
        imageBase64: String?,
        imageMimeType: String?
    ): AiResult {
        return runCatching {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }

            val contents = JSONArray()
            history.takeLast(10).forEach { msg ->
                if (msg.role != MessageRole.ERROR && msg.text.isNotBlank()) {
                    contents.put(JSONObject().apply {
                        put("role", if (msg.role == MessageRole.USER) "user" else "model")
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    })
                }
            }

            val userParts = JSONArray()
            if (imageBase64 != null && imageMimeType != null) {
                userParts.put(JSONObject().apply {
                    put("inline_data", JSONObject().apply {
                        put("mime_type", imageMimeType)
                        put("data", imageBase64)
                    })
                })
            }
            userParts.put(JSONObject().put("text", userPrompt))
            contents.put(JSONObject().apply {
                put("role", "user")
                put("parts", userParts)
            })

            val bodyJson = JSONObject().apply {
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                })
                put("contents", contents)
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson.toString())
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream ?: conn.inputStream, Charsets.UTF_8)).readText()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                return AiResult.Error("Gemini API error ($code): ${errMsg ?: body}")
            }

            val responseJson = JSONObject(body)
            val candidates = responseJson.optJSONArray("candidates")
            val first = candidates?.optJSONObject(0)
            val parts = first?.optJSONObject("content")?.optJSONArray("parts")
            val textBuilder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val t = parts.optJSONObject(i)?.optString("text")
                    if (!t.isNullOrBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(t)
                    }
                }
            }
            val resultText = textBuilder.toString().trim()
            if (resultText.isEmpty()) {
                AiResult.Error("No text response was returned by the model.")
            } else {
                AiResult.TextSuccess(resultText)
            }
        }.getOrElse { ex ->
            AiResult.Error("Connection failed: ${ex.localizedMessage ?: "Ensure internet is active."}")
        }
    }
}
