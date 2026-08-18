package dev.androidagent.background

import android.content.Context
import android.content.Intent
import android.util.Log
import dev.androidagent.AgentConfigStore
import dev.androidagent.AiProvider
import dev.androidagent.api.AiClient
import dev.androidagent.api.GenericCrmClient
import dev.androidagent.database.AppDatabase
import dev.androidagent.database.ChatEntity
import dev.androidagent.database.ChatMessage
import dev.androidagent.localmodel.GeminiNanoClient
import dev.androidagent.calendar.CalendarManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AutonomousCoordinator private constructor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val FALLBACK_GROQ_API_KEY = ""

    companion object {
        const val TAG = "AutonomousCoordinator"
        @Volatile
        private var INSTANCE: AutonomousCoordinator? = null

        fun getInstance(context: Context): AutonomousCoordinator {
            return INSTANCE ?: synchronized(this) {
                val instance = AutonomousCoordinator(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    fun handleIncomingMessage(packageName: String, sender: String, messageText: String) {
        scope.launch {
            try {
                Log.d(TAG, "Master Router analyzing message from $sender...")
                val config = AgentConfigStore.load(context)
                val provider = config.activeAiProvider
                val apiKey = when(provider) {
                    AiProvider.Groq -> config.groqApiKey.takeIf { it.isNotBlank() } ?: FALLBACK_GROQ_API_KEY
                    AiProvider.OpenAI -> config.openAiApiKey
                    AiProvider.Claude -> config.anthropicApiKey
                    AiProvider.Gemini -> config.geminiApiKey
                    AiProvider.OpenRouter -> config.openRouterApiKey
                }
                
                if (apiKey.isBlank()) {
                    Log.e(TAG, "API Key for ${provider.name} is not set!")
                    return@launch
                }

                val personas = config.personas.ifEmpty {
                    Log.d(TAG, "No personas found. AI Auto-Reply disabled.")
                    return@launch
                }

                val db = AppDatabase.getDatabase(context).chatDao()
                db.insert(ChatEntity(phoneNumber = sender, role = "user", messageText = messageText))

                // Step 1: Master Router Agent decides which persona to use
                val routerPrompt = buildRouterPrompt(personas)
                
                // For router, we don't pass history, just the single prompt
                val routerHistory = listOf(ChatMessage(sender = sender, role = "user", content = "Incoming message. Sender: '$sender'. Message: '$messageText'.", timestamp = System.currentTimeMillis()))
                val routerDecision = AiClient.getDecision(provider, apiKey, routerPrompt, routerHistory, config.cloudAiModelName)
                val targetPersonaId = routerDecision.getString("target_id")

                val activePersona = personas.find { it.id == targetPersonaId }
                if (activePersona == null) {
                    Log.d(TAG, "Master Router ignored the message or failed to find a matching persona.")
                    return@launch
                }

                Log.d(TAG, "Delegating message to: \${activePersona.name}")

                // Step 2: Fetch Live Data if API is configured
                var liveDataContext = ""
                if (config.businessApiUrl.isNotBlank() && config.businessApiToken.isNotBlank()) {
                    Log.d(TAG, "Fetching live API data...")
                    val liveData = GenericCrmClient.getLivePropertiesData(config.businessApiUrl, config.businessApiToken)
                    liveDataContext = "\n\nLIVE SYSTEM DATA:\n$liveData\n\nUse this live data to answer the user accurately."
                }

                // Step 3: Chosen Persona generates the reply
                val historyEntities = db.getHistoryForNumber(sender).takeLast(20) // Get more history for RAG context
                val history = historyEntities.map { ChatMessage(sender = it.phoneNumber, role = it.role, content = it.messageText, timestamp = it.timestamp) }
                
                var fullContext = activePersona.contextPrompt + liveDataContext
                if (config.businessApiUrl.isNotBlank() && config.businessApiToken.isNotBlank()) {
                    fullContext += "\n\nCRM ACTIONS:\nYou can create a lead in the CRM if the user provides their name. To do this, include a 'create_lead' object in your JSON response like this: {\"should_reply\": true, \"reply_text\": \"...\", \"create_lead\": {\"name\": \"User Name\", \"phone\": \"$sender\"}}"
                    
                    fullContext += "\n\nWEBVIEW AUTOMATION:\nYou can command a hidden web browser to perform tasks natively on the the CRM website as a specific role. Include a 'webview_task' object in your JSON response like this: {\"webview_task\": {\"role\": \"admin\", \"url_path\": \"/dashboard/leads\", \"js_command\": \"document.querySelector('.approve-btn').click();\"}}"
                }
                
                fullContext += "\n\nCALENDAR SCHEDULING:\nIf the user wants to schedule a meeting, you can add it to their Google Calendar. Include a 'create_meeting' object in your JSON: {\"create_meeting\": {\"title\": \"Meeting with $sender\", \"start_time_epoch\": 1700000000000}}. Use your best guess for the epoch timestamp based on today's date if they say 'tomorrow'."

                fullContext += "\n\nCRITICAL RULE:\nYou must always respond in JSON. The JSON must contain 'should_reply' (boolean) and 'reply_text' (string)."

                Log.d(TAG, "Requesting AI decision for message...")
                
                var decisionJson: org.json.JSONObject? = null
                
                try {
                    decisionJson = AiClient.getDecision(provider, apiKey, fullContext, history, config.cloudAiModelName)
                } catch (e: Exception) {
                    Log.e(TAG, "Cloud AI Failed. Checking local fallback...", e)
                    if (config.useLocalGeminiNano) {
                        Log.d(TAG, "Attempting fallback to Gemini Nano...")
                        // Normally we'd call GeminiNanoClient.initialize() on startup or somewhere else
                        // For this implementation, we attempt direct call.
                        try {
                            decisionJson = GeminiNanoClient.getDecision(fullContext, history)
                        } catch (nanoEx: Exception) {
                            Log.e(TAG, "Gemini Nano fallback failed", nanoEx)
                        }
                    }
                }
                
                if (decisionJson == null) {
                    Log.e(TAG, "Both Cloud and Local AI failed to respond.")
                    return@launch
                }

                // Handle CRM Action
                if (decisionJson.has("create_lead")) {
                    val leadObj = decisionJson.getJSONObject("create_lead")
                    val leadName = leadObj.optString("name", "Unknown Lead")
                    val leadPhone = leadObj.optString("phone", sender)
                    Log.d(TAG, "AI decided to create a lead: $leadName - $leadPhone")
                    val result = GenericCrmClient.createLead(config.businessApiUrl, config.businessApiToken, leadName, leadPhone)
                    Log.d(TAG, "CRM Create Lead Result: $result")
                }

                // Handle WebView Action
                if (decisionJson.has("webview_task")) {
                    val webTaskObj = decisionJson.getJSONObject("webview_task")
                    val role = webTaskObj.optString("role", "admin")
                    val urlPath = webTaskObj.optString("url_path", "/")
                    val jsCommand = webTaskObj.optString("js_command", "")
                    Log.d(TAG, "AI decided to execute WebView Task as $role on: $urlPath")
                    
                    val webController = dev.androidagent.webview.WebViewAutomationController(context, config.businessApiUrl)
                    webController.autoLoginAndDoTask(role, urlPath, jsCommand)
                }

                // Handle Calendar Action
                if (decisionJson.has("create_meeting")) {
                    val meetingObj = decisionJson.getJSONObject("create_meeting")
                    val title = meetingObj.optString("title", "Meeting with $sender")
                    val startEpoch = meetingObj.optLong("start_time_epoch", System.currentTimeMillis() + 86400000) // Default to tomorrow if not found
                    
                    Log.d(TAG, "AI decided to create calendar meeting: $title at $startEpoch")
                    CalendarManager.insertEvent(context, title, startEpoch)
                }

                if (decisionJson.optBoolean("should_reply", false)) {
                    val replyText = decisionJson.getString("reply_text")
                    Log.d(TAG, "${activePersona.name} decided to reply: $replyText")
                    db.insert(ChatEntity(phoneNumber = sender, role = "assistant", messageText = replyText)) // Save agent's reply
                    executeAutoReply(packageName, sender, replyText)
                } else {
                    Log.d(TAG, "${activePersona.name} ignored the message.")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error handling incoming message", e)
            }
        }
    }

    private fun buildRouterPrompt(personas: List<dev.androidagent.AgentPersona>): String {
        val sb = java.lang.StringBuilder()
        sb.append("You are a Master Dispatcher AI managing multiple businesses. Your job is to read an incoming message and decide which business agent should handle it.\n\n")
        sb.append("Available Agents:\n")
        personas.forEach { 
            sb.append("- ID: \${it.id} | Name: \${it.name}\n")
        }
        sb.append("\nRespond ONLY with a valid JSON object in this exact format:\n")
        sb.append("{\n  \"target_id\": \"<insert ID here or 'IGNORE' if personal/spam>\"\n}")
        return sb.toString()
    }

    private fun executeAutoReply(packageName: String, sender: String, replyText: String) {
        // Send broadcast to PhoneAccessibilityService to execute the physical clicks
        val intent = Intent("dev.androidagent.ACTION_AUTO_REPLY")
        intent.putExtra("package_name", packageName)
        intent.putExtra("sender", sender)
        intent.putExtra("reply_text", replyText)
        context.sendBroadcast(intent)
    }
}
