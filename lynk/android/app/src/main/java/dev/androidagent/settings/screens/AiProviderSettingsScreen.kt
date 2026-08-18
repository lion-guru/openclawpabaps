package dev.androidagent.settings.screens

import android.app.Activity
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import dev.androidagent.AgentConfigStore
import dev.androidagent.AiProvider
import dev.androidagent.settings.SettingsButtonTone
import dev.androidagent.settings.SettingsUi
import dev.androidagent.ui.DesignTokens
import dev.androidagent.ui.ThemeTokens

object AiProviderSettingsScreen {

    interface Callbacks {
        fun onSettingsChanged()
        fun onBack()
    }

    fun build(activity: Activity, tokens: ThemeTokens, callbacks: Callbacks): View {
        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

        root.addView(SettingsUi.toolbar(activity, "AI Providers", tokens, callbacks::onBack))

        val config = AgentConfigStore.load(activity)

        val card = SettingsUi.card(activity, tokens).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.lg)
        }
        
        card.addView(SettingsUi.sectionHeader(activity, "Active Provider", "Select the main AI provider for the Master Router.", tokens))

        val radioGroup = RadioGroup(activity).apply {
            orientation = RadioGroup.VERTICAL
        }
        
        val rBtnGroq = RadioButton(activity).apply { text = "Groq (Llama-3)"; id = View.generateViewId() }
        val rBtnOpenAI = RadioButton(activity).apply { text = "OpenAI (GPT-4o)"; id = View.generateViewId() }
        val rBtnClaude = RadioButton(activity).apply { text = "Anthropic (Claude 3.5)"; id = View.generateViewId() }
        val rBtnGemini = RadioButton(activity).apply { text = "Google (Gemini 1.5)"; id = View.generateViewId() }
        val rBtnOpenRouter = RadioButton(activity).apply { text = "OpenRouter (Best Free/Any)"; id = View.generateViewId() }
        
        radioGroup.addView(rBtnGroq)
        radioGroup.addView(rBtnOpenAI)
        radioGroup.addView(rBtnClaude)
        radioGroup.addView(rBtnGemini)
        radioGroup.addView(rBtnOpenRouter)
        
        when(config.activeAiProvider) {
            AiProvider.Groq -> rBtnGroq.isChecked = true
            AiProvider.OpenAI -> rBtnOpenAI.isChecked = true
            AiProvider.Claude -> rBtnClaude.isChecked = true
            AiProvider.Gemini -> rBtnGemini.isChecked = true
            AiProvider.OpenRouter -> rBtnOpenRouter.isChecked = true
        }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            val provider = when(checkedId) {
                rBtnGroq.id -> AiProvider.Groq
                rBtnOpenAI.id -> AiProvider.OpenAI
                rBtnClaude.id -> AiProvider.Claude
                rBtnGemini.id -> AiProvider.Gemini
                rBtnOpenRouter.id -> AiProvider.OpenRouter
                else -> AiProvider.Groq
            }
            val newConfig = AgentConfigStore.load(activity).copy(activeAiProvider = provider)
            AgentConfigStore.save(activity, newConfig)
            callbacks.onSettingsChanged()
        }

        card.addView(radioGroup)
        
        // Key Inputs
        card.addView(SettingsUi.sectionHeader(activity, "API Keys", "Enter API keys for the providers.", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.xl), 0, 0)
        })

        fun createKeyInput(label: String, initialValue: String, onChange: (String) -> Unit) {
            card.addView(SettingsUi.fieldLabel(activity, label, tokens).apply {
                setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
            })
            val input = EditText(activity).apply {
                setText(initialValue)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            SettingsUi.onTextChanged(input) {
                onChange(it)
                callbacks.onSettingsChanged()
            }
            card.addView(input)
        }

        createKeyInput("Groq API Key", config.groqApiKey) {
            AgentConfigStore.save(activity, AgentConfigStore.load(activity).copy(groqApiKey = it))
        }
        createKeyInput("OpenAI API Key", config.openAiApiKey) {
            AgentConfigStore.save(activity, AgentConfigStore.load(activity).copy(openAiApiKey = it))
        }
        createKeyInput("Anthropic API Key", config.anthropicApiKey) {
            AgentConfigStore.save(activity, AgentConfigStore.load(activity).copy(anthropicApiKey = it))
        }
        createKeyInput("Gemini API Key", config.geminiApiKey) {
            AgentConfigStore.save(activity, AgentConfigStore.load(activity).copy(geminiApiKey = it))
        }
        createKeyInput("OpenRouter API Key", config.openRouterApiKey) {
            AgentConfigStore.save(activity, AgentConfigStore.load(activity).copy(openRouterApiKey = it))
        }

        root.addView(card)

        return root
    }
}
