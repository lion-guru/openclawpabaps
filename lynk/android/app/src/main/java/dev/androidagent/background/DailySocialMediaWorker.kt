package dev.androidagent.background

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.androidagent.AgentConfigStore
import dev.androidagent.api.AiClient
import dev.androidagent.AiProvider
import dev.androidagent.database.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DailySocialMediaWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val TAG = "DailySocialMediaWorker"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Log.d(TAG, "Waking up for Daily Social Media Posting...")
        val config = AgentConfigStore.load(appContext)
        val provider = config.activeAiProvider ?: AiProvider.Groq
        
        val apiKey = when(provider) {
            AiProvider.Groq -> config.groqApiKey
            AiProvider.OpenAI -> config.openAiApiKey
            AiProvider.Claude -> config.anthropicApiKey
            AiProvider.Gemini -> config.geminiApiKey
            AiProvider.OpenRouter -> config.openRouterApiKey
        }

        if (apiKey.isBlank()) {
            Log.e(TAG, "API Key is blank. Cannot generate post.")
            return@withContext Result.failure()
        }

        val modeContext = if (config.socialMediaMode == "business") {
            "You are a professional social media manager for APS Dream Home (a real estate company). Write an engaging, sales-focused Instagram caption about a new luxury plot. Do not use quotes."
        } else {
            "You are my personal AI assistant. Write a fun, casual Instagram caption about having a great productive day. Keep it friendly. Do not use quotes."
        }

        val prompt = "$modeContext\nRespond ONLY with the caption text."

        try {
            // Generate Caption
            val decision = AiClient.getDecision(provider, apiKey, prompt, emptyList())
            val caption = decision.optString("reply_text", "Having a great day! #OpenClaw")
            
            Log.d(TAG, "Generated Caption: $caption")

            // Real Image Generation via DALL-E
            val openAiKey = config.openAiApiKey
            if (openAiKey.isNotBlank()) {
                Log.d(TAG, "Generating Image via DALL-E...")
                val imagePrompt = if (config.socialMediaMode == "business") {
                    "A photorealistic, highly detailed real estate poster showing a modern luxury villa at sunset. Professional architecture photography."
                } else {
                    "A vibrant, positive abstract art piece representing a productive and successful day."
                }
                
                val imageUrl = AiClient.generateImage(openAiKey, imagePrompt)
                Log.d(TAG, "Generated Image URL: $imageUrl")
                
                val fileName = "openclaw_post_\${System.currentTimeMillis()}"
                val saved = ImageDownloader.downloadAndSaveToGallery(appContext, imageUrl, fileName)
                
                if (saved) {
                    Log.d(TAG, "Image saved successfully. Dispatching post intent.")
                }
            } else {
                Log.e(TAG, "No OpenAI API Key. Skipping image generation.")
            }

            // Broadcast to Accessibility Service to Post
            val intent = Intent("dev.androidagent.ACTION_AUTO_POST")
            intent.putExtra("package_name", "com.instagram.android")
            intent.putExtra("caption_text", caption)
            appContext.sendBroadcast(intent)

            Log.d(TAG, "Dispatched broadcast to PhoneAccessibilityService to execute Post.")
            
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error generating social media post", e)
            Result.retry()
        }
    }
}
