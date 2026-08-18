package dev.androidagent.api

import dev.androidagent.AiProvider
import dev.androidagent.database.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object AiClient {

    suspend fun getDecision(
        provider: AiProvider,
        apiKey: String,
        systemContext: String,
        history: List<ChatMessage>,
        customModelName: String? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        
        when (provider) {
            AiProvider.Groq, AiProvider.OpenAI, AiProvider.OpenRouter -> {
                val urlString = when (provider) {
                    AiProvider.Groq -> "https://api.groq.com/openai/v1/chat/completions"
                    AiProvider.OpenRouter -> "https://openrouter.ai/api/v1/chat/completions"
                    else -> "https://api.openai.com/v1/chat/completions"
                }
                val defaultModel = when (provider) {
                    AiProvider.Groq -> "llama3-70b-8192"
                    AiProvider.OpenRouter -> "meta-llama/llama-3.1-8b-instruct:free"
                    else -> "gpt-4o"
                }
                val model = if (!customModelName.isNullOrBlank()) customModelName else defaultModel

                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
                if (provider == AiProvider.OpenRouter) {
                    connection.setRequestProperty("HTTP-Referer", "https://the CRM.com")
                    connection.setRequestProperty("X-Title", "OpenClaw Agent")
                }
                connection.doOutput = true

                val messages = JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemContext))
                    for (msg in history) {
                        put(JSONObject().put("role", msg.role).put("content", msg.content))
                    }
                }

                val body = JSONObject().apply {
                    put("model", model)
                    put("messages", messages)
                    put("response_format", JSONObject().put("type", "json_object"))
                }

                OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

                if (connection.responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val json = JSONObject(response)
                    val content = json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
                    JSONObject(content)
                } else {
                    throw Exception("\${provider.name} HTTP \${connection.responseCode}")
                }
            }
            AiProvider.Gemini -> {
                // Gemini API
                val model = if (!customModelName.isNullOrBlank()) customModelName else "gemini-1.5-flash"
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true

                val contentsArray = JSONArray()
                for (msg in history) {
                    val role = if (msg.role == "assistant") "model" else "user"
                    val parts = JSONArray().put(JSONObject().put("text", msg.content))
                    contentsArray.put(JSONObject().put("role", role).put("parts", parts))
                }

                val systemInstruction = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemContext)))

                val body = JSONObject().apply {
                    put("contents", contentsArray)
                    put("systemInstruction", systemInstruction)
                    put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
                }

                OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

                if (connection.responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val json = JSONObject(response)
                    val content = json.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    JSONObject(content)
                } else {
                    throw Exception("Gemini HTTP \${connection.responseCode}")
                }
            }
            AiProvider.Claude -> {
                // Anthropic API
                val url = URL("https://api.anthropic.com/v1/messages")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("x-api-key", apiKey)
                connection.setRequestProperty("anthropic-version", "2023-06-01")
                connection.doOutput = true

                val messagesArray = JSONArray()
                for (msg in history) {
                    messagesArray.put(JSONObject().put("role", msg.role).put("content", msg.content))
                }
                
                // Claude json instruction needs to be in system prompt
                val systemPrompt = "$systemContext\n\nYou MUST respond ONLY with valid JSON."

                val model = if (!customModelName.isNullOrBlank()) customModelName else "claude-3-5-sonnet-20240620"
                val body = JSONObject().apply {
                    put("model", model)
                    put("system", systemPrompt)
                    put("messages", messagesArray)
                    put("max_tokens", 1024)
                }

                OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

                if (connection.responseCode == 200) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val json = JSONObject(response)
                    val content = json.getJSONArray("content").getJSONObject(0).getString("text")
                    JSONObject(content)
                } else {
                    throw Exception("Claude HTTP \${connection.responseCode}")
                }
            }
        }
    }

    suspend fun generateImage(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
        val url = URL("https://api.openai.com/v1/images/generations")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $apiKey")
        connection.doOutput = true

        val body = JSONObject().apply {
            put("model", "dall-e-3")
            put("prompt", prompt)
            put("n", 1)
            put("size", "1024x1024")
        }

        OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

        if (connection.responseCode == 200) {
            val response = connection.inputStream.bufferedReader().readText()
            val json = JSONObject(response)
            json.getJSONArray("data").getJSONObject(0).getString("url")
        } else {
            val errorResponse = connection.errorStream?.bufferedReader()?.readText() ?: "Unknown error"
            throw Exception("DALL-E 3 HTTP \${connection.responseCode}: $errorResponse")
        }
    }
}
