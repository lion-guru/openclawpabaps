package dev.androidagent.localmodel

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import dev.androidagent.database.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

object GeminiNanoClient {
    private const val TAG = "GeminiNanoClient"
    private var llmInference: LlmInference? = null

    suspend fun initialize(context: Context, modelPath: String) = withContext(Dispatchers.IO) {
        if (llmInference == null) {
            try {
                if (!File(modelPath).exists()) {
                    Log.e(TAG, "Gemini Nano model not found at $modelPath")
                    return@withContext
                }
                
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelPath)
                    .setMaxTokens(1024)
                    .build()
                    
                llmInference = LlmInference.createFromOptions(context, options)
                Log.d(TAG, "Gemini Nano Initialized successfully.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize Gemini Nano", e)
            }
        }
    }

    suspend fun getDecision(
        systemContext: String,
        history: List<ChatMessage>
    ): JSONObject = withContext(Dispatchers.IO) {
        val llm = llmInference ?: throw Exception("Gemini Nano not initialized")
        
        val promptBuilder = StringBuilder()
        promptBuilder.append(systemContext).append("\n")
        
        for (msg in history) {
            promptBuilder.append("\${msg.role}: \${msg.content}\n")
        }
        promptBuilder.append("assistant: ")
        
        val responseText = llm.generateResponse(promptBuilder.toString())
        
        Log.d(TAG, "Gemini Nano Output: $responseText")
        
        // Attempt to parse as JSON since prompt asks for JSON
        try {
            JSONObject(responseText)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse Gemini Nano response as JSON", e)
            JSONObject().put("should_reply", true).put("reply_text", responseText)
        }
    }
}
