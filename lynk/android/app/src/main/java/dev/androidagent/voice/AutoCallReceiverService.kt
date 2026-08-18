package dev.androidagent.voice

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.VideoProfile
import android.util.Log
import dev.androidagent.AgentConfigStore
import dev.androidagent.AiProvider
import dev.androidagent.api.AiClient
import dev.androidagent.database.ChatMessage
import dev.androidagent.database.ConversationDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

class AutoCallReceiverService : InCallService(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var currentCall: Call? = null
    private var currentCallerNumber: String = "Unknown"
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var db: ConversationDatabase

    companion object {
        const val TAG = "AutoCallReceiverService"
        const val TTS_UTTERANCE_ID = "VOICE_AGENT_UTTERANCE"
    }

    override fun onCreate() {
        super.onCreate()
        db = ConversationDatabase(this)
        tts = TextToSpeech(this, this)
        
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (utteranceId == TTS_UTTERANCE_ID && currentCall?.state == Call.STATE_ACTIVE) {
                    // Start listening when TTS finishes
                    startListening()
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })

        initSpeechRecognizer()
    }

    private fun initSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { Log.d(TAG, "Listening...") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { Log.d(TAG, "Processing speech...") }
                
                override fun onError(error: Int) {
                    Log.e(TAG, "SpeechRecognizer Error: $error")
                    // If no match or timeout, listen again
                    if (currentCall?.state == Call.STATE_ACTIVE) {
                        startListening()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val userSpokenText = matches[0]
                        Log.d(TAG, "User said: $userSpokenText")
                        processUserSpeech(userSpokenText)
                    } else {
                        if (currentCall?.state == Call.STATE_ACTIVE) {
                            startListening()
                        }
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN") // Hindi/English mix
        }
    }

    override fun onCallAdded(call: Call?) {
        super.onCallAdded(call)
        if (call == null) return

        if (call.state == Call.STATE_RINGING) {
            currentCall = call
            currentCallerNumber = call.details.handle?.schemeSpecificPart ?: "Unknown"
            Log.d(TAG, "Incoming call detected from: $currentCallerNumber")

            // Answer the call automatically
            call.answer(VideoProfile.STATE_AUDIO_ONLY)
            
            // Speak a greeting using Voice AI
            val greeting = "Namaste! Main APS Dream Home ka AI Assistant hoon. Main aapki kya madad kar sakta hoon?"
            speak(greeting)
        }
    }

    private fun speak(text: String) {
        // Save the AI's response to memory as well
        if (currentCallerNumber != "Unknown") {
            db.addMessage(currentCallerNumber, "assistant", text)
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, TTS_UTTERANCE_ID)
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN") // Support Hindi & English mixed
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        // Must be called on Main thread
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            speechRecognizer?.startListening(intent)
        }
    }

    private fun processUserSpeech(userText: String) {
        db.addMessage(currentCallerNumber, "user", userText)

        serviceScope.launch {
            try {
                val config = AgentConfigStore.load(this@AutoCallReceiverService)
                val provider = config.activeAiProvider
                val apiKey = when(provider) {
                    AiProvider.Groq -> config.groqApiKey
                    AiProvider.OpenAI -> config.openAiApiKey
                    AiProvider.Claude -> config.anthropicApiKey
                    AiProvider.Gemini -> config.geminiApiKey
                    AiProvider.OpenRouter -> config.openRouterApiKey
                }

                if (apiKey.isBlank()) {
                    speak("Sorry, the AI system is not configured.")
                    return@launch
                }

                val history = db.getRecentMessages(currentCallerNumber, 10)
                
                // Construct a Voice-specific context
                val voiceContext = """
                    You are a friendly receptionist for APS Dream Home, a real estate company.
                    You are talking to a customer on a phone call.
                    Keep your answers short, conversational, and helpful.
                    Respond in Hindi (written in English script - Hinglish) or English depending on the user.
                    
                    Respond ONLY in JSON format:
                    {
                      "reply_text": "Aapki response yahan likhein"
                    }
                """.trimIndent()

                val decisionJson = AiClient.getDecision(provider, apiKey, voiceContext, history)
                val aiReply = decisionJson.optString("reply_text", "Sorry, mujhe samajh nahi aaya.")
                
                speak(aiReply)

            } catch (e: Exception) {
                Log.e(TAG, "Error processing voice AI", e)
                speak("Network error. Please try again.")
            }
        }
    }

    override fun onCallRemoved(call: Call?) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call disconnected.")
        if (currentCall == call) {
            currentCall = null
        }
        speechRecognizer?.stopListening()
        tts?.stop()
    }
    
    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.shutdown()
        db.close()
        super.onDestroy()
    }
}
