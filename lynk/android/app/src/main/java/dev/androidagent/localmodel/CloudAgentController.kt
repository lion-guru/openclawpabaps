package dev.androidagent.localmodel

import android.content.Context
import android.util.Log
import dev.androidagent.AgentConfig
import dev.androidagent.accessibility.AccessibilityCommandExecutor
import dev.androidagent.agentchat.AgentChatClient
import dev.androidagent.agentchat.ChatSendDelivery
import dev.androidagent.agentchat.LocalTurnRequest
import dev.androidagent.chat.StoredChatAttachment
import dev.androidagent.voice.RealtimeToolRouting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class CloudAgentController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val commandExecutor: AccessibilityCommandExecutor,
    private val configProvider: () -> AgentConfig,
    private val onStatus: (String, String) -> Unit,
    private val onChatMessage: (JSONObject) -> Unit,
    private val engineManager: LocalModelEngineManager
) : AgentChatClient {

    private val tools = LocalToolRegistry(context, commandExecutor, configProvider)

    // Using the keys provided by the user in E:\coding-assistant\all_keys.txt
    private val FALLBACK_GROQ_API_KEY = ""

    override fun open(sessionKey: String?): Boolean {
        onStatus("Cloud Model connected natively", "Ready")
        return true
    }

    override fun send(
        text: String,
        sessionKey: String?,
        model: String?,
        reasoningEffort: String?,
        delivery: ChatSendDelivery,
        attachments: List<StoredChatAttachment>
    ): Boolean {
        scope.launch {
            runTurn(text)
        }
        return true
    }

    private suspend fun runTurn(prompt: String) {
        val config = configProvider()
        val apiKey = config.openAiApiKey.takeIf { it.isNotBlank() } ?: FALLBACK_GROQ_API_KEY
        
        try {
            val responseText = withContext(Dispatchers.IO) {
                callGroqApi(prompt, apiKey)
            }
            
            // 1. Send the text response back to the chat bubble UI
            emitFinalText(responseText)

            // 2. Map the cloud model's response to an Android Local Tool
            if (responseText.contains("whatsapp", ignoreCase = true)) {
                val call = LocalToolCall("phone_open_app", JSONObject().put("appName", "whatsapp"))
                tools.execute(call, "cloud_agent")
            }
            
        } catch (e: Exception) {
            Log.e("CloudAgent", "API Error", e)
            emitFinalText("Cloud API Error: ${e.message}")
        }
    }

    private fun callGroqApi(prompt: String, apiKey: String): String {
        val url = URL("https://api.groq.com/openai/v1/chat/completions")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Authorization", "Bearer $apiKey")
        connection.doOutput = true

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", "You are OpenClaw, a helpful system-wide AI assistant inside the Lynk Android App. Reply in hinglish."))
            put(JSONObject().put("role", "user").put("content", prompt))
        }

        val body = JSONObject().apply {
            put("model", "llama3-70b-8192")
            put("messages", messages)
        }

        OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

        return if (connection.responseCode == 200) {
            val response = connection.inputStream.bufferedReader().readText()
            val json = JSONObject(response)
            json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        } else {
            throw Exception("HTTP ${connection.responseCode}")
        }
    }

    private fun emitFinalText(text: String) {
        onChatMessage(JSONObject().apply {
            put("type", "chat.final")
            put("text", text)
        })
    }

    override fun stop(sessionKey: String?, runId: String?, reason: String) {}
    override fun selectSession(sessionKey: String) {}
    override fun newSession(label: String?, model: String?, workspacePath: String?, createWorkspaceIfMissing: Boolean) {}
    override fun setModel(sessionKey: String?, model: String) {}
    override fun setReasoning(sessionKey: String?, reasoningEffort: String) {}
    override fun controlCommand(command: String, args: JSONObject) {}
    override fun close() {}
}
