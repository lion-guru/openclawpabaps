package dev.androidagent.settings.screens

import android.app.Activity
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import dev.androidagent.AgentConfigStore
import dev.androidagent.api.GenericCrmClient
import dev.androidagent.settings.SettingsButtonTone
import dev.androidagent.settings.SettingsComponents
import dev.androidagent.settings.SettingsUi
import dev.androidagent.ui.DesignTokens
import dev.androidagent.ui.ThemeTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object BusinessApiSettingsScreen {

    interface Callbacks {
        fun onSettingsChanged()
    }

    fun build(activity: Activity, tokens: ThemeTokens, callbacks: Callbacks): View {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(SettingsUi.sectionHeader(
            context = activity,
            titleText = "Business API",
            subtitle = "Connect Aps Aapka Sathi directly to your APS Dream Home CRM/Backend.",
            tokens = tokens
        ))

        val config = AgentConfigStore.load(activity)

        val card = SettingsUi.card(activity, tokens).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.lg)
        }

        // URL Field
        card.addView(SettingsUi.fieldLabel(activity, "API URL (ngrok or domain)", tokens))
        val urlInput = EditText(activity).apply {
            setText(config.businessApiUrl)
            hint = "e.g., https://the CRM.ngrok-free.app"
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        card.addView(urlInput)

        // Email Field for Login
        card.addView(SettingsUi.fieldLabel(activity, "Admin Email", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
        })
        val emailInput = EditText(activity).apply {
            hint = "admin@the CRM.com"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        card.addView(emailInput)

        // Password Field
        card.addView(SettingsUi.fieldLabel(activity, "Admin Password", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
        })
        val passInput = EditText(activity).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        card.addView(passInput)

        root.addView(card)

        // Status Text
        val statusText = SettingsUi.body(activity, "Token: " + if (config.businessApiToken.isNotBlank()) "Saved" else "Not authenticated", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
        }
        root.addView(statusText)

        // Login & Save Button
        val saveButton = SettingsUi.actionButton(
            context = activity,
            text = "Login & Connect",
            tone = SettingsButtonTone.Primary,
            tokens = tokens,
            onClick = {
                statusText.text = "Logging in..."
                val url = urlInput.text.toString()
                CoroutineScope(Dispatchers.IO).launch {
                    val token = GenericCrmClient.login(url, emailInput.text.toString(), passInput.text.toString())
                    withContext(Dispatchers.Main) {
                        if (token.isNotBlank()) {
                            statusText.text = "Login successful! Token saved."
                            val newConfig = AgentConfigStore.load(activity).copy(
                                businessApiUrl = url,
                                businessApiToken = token
                            )
                            AgentConfigStore.save(activity, newConfig)
                            callbacks.onSettingsChanged()
                        } else {
                            statusText.text = "Login failed. Check credentials."
                        }
                    }
                }
            }
        )

        root.addView(LinearLayout(activity).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.xl), 0, 0)
            addView(saveButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })

        // WhatsApp Admin Number Field
        val adminCard = SettingsUi.card(activity, tokens).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.xl)
        }
        adminCard.addView(SettingsUi.fieldLabel(activity, "Admin WhatsApp Number", tokens))
        val waInput = EditText(activity).apply {
            setText(config.adminWhatsAppNumber)
            hint = "e.g., +919876543210"
            inputType = InputType.TYPE_CLASS_PHONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        SettingsUi.onTextChanged(waInput) {
            val newConfig = AgentConfigStore.load(activity).copy(adminWhatsAppNumber = it)
            AgentConfigStore.save(activity, newConfig)
            callbacks.onSettingsChanged()
        }
        adminCard.addView(waInput)
        adminCard.addView(SettingsUi.body(activity, "Used for the Daily 9 PM CEO Report and system alerts.", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.sm), 0, 0)
        })

        root.addView(adminCard)

        // Social Media Mode Field
        val socialCard = SettingsUi.card(activity, tokens).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.xl)
        }
        socialCard.addView(SettingsUi.fieldLabel(activity, "Social Media Personality", tokens))
        val smToggle = android.widget.Switch(activity).apply {
            text = if (config.socialMediaMode == "business") "Business Mode (Sales & Marketing)" else "Personal Mode (Friendly Assistant)"
            isChecked = config.socialMediaMode == "business"
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
        }
        smToggle.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) "business" else "personal"
            smToggle.text = if (isChecked) "Business Mode (Sales & Marketing)" else "Personal Mode (Friendly Assistant)"
            val newConfig = AgentConfigStore.load(activity).copy(socialMediaMode = mode)
            AgentConfigStore.save(activity, newConfig)
            callbacks.onSettingsChanged()
        }
        socialCard.addView(smToggle)
        socialCard.addView(SettingsUi.body(activity, "Determines how Aps Aapka Sathi interacts on Instagram & Facebook.", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.sm), 0, 0)
        })

        root.addView(socialCard)

        // AI Model Settings
        val aiCard = SettingsUi.card(activity, tokens).apply {
            (layoutParams as? LinearLayout.LayoutParams)?.topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.xl)
        }
        
        aiCard.addView(SettingsUi.fieldLabel(activity, "Custom Cloud Model Name", tokens))
        val modelInput = EditText(activity).apply {
            setText(config.cloudAiModelName)
            hint = "e.g., claude-3-5-sonnet-20240620"
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        SettingsUi.onTextChanged(modelInput) {
            val newConfig = AgentConfigStore.load(activity).copy(cloudAiModelName = it)
            AgentConfigStore.save(activity, newConfig)
            callbacks.onSettingsChanged()
        }
        aiCard.addView(modelInput)
        
        val geminiToggle = android.widget.Switch(activity).apply {
            text = "Use On-Device Gemini Nano"
            isChecked = config.useLocalGeminiNano
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.md), 0, 0)
        }
        geminiToggle.setOnCheckedChangeListener { _, isChecked ->
            val newConfig = AgentConfigStore.load(activity).copy(useLocalGeminiNano = isChecked)
            AgentConfigStore.save(activity, newConfig)
            callbacks.onSettingsChanged()
        }
        aiCard.addView(geminiToggle)
        aiCard.addView(SettingsUi.body(activity, "Gemini Nano runs offline and directly on your device. Requires model download.", tokens).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.sm), 0, 0)
        })

        root.addView(aiCard)

        return root
    }
}
