package dev.androidagent.settings.screens

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import dev.androidagent.AgentConfig
import dev.androidagent.AgentConfigStore
import dev.androidagent.AgentPersona
import dev.androidagent.R
import dev.androidagent.settings.SettingsButtonTone
import dev.androidagent.settings.SettingsComponents
import dev.androidagent.settings.SettingsComponents.BadgeTone
import dev.androidagent.settings.SettingsUi
import dev.androidagent.ui.DesignTokens
import dev.androidagent.ui.ThemeTokens
import java.util.UUID

object PersonasSettingsScreen {

    interface Callbacks {
        fun onSettingsChanged()
    }

    fun build(activity: Activity, tokens: ThemeTokens, callbacks: Callbacks): View {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        
        // Header
        root.addView(SettingsUi.sectionHeader(
            context = activity,
            titleText = "AI Agents",
            subtitle = "Manage your different AI Personas and Business Rules.",
            tokens = tokens
        ))

        val config = AgentConfigStore.load(activity)
        val personasListContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.lg), 0, 0)
        }

        val renderPersonasList = {
            personasListContainer.removeAllViews()
            val currentConfig = AgentConfigStore.load(activity)
            if (currentConfig.personas.isEmpty()) {
                personasListContainer.addView(SettingsUi.body(activity, "No AI Agents created yet.", tokens))
            } else {
                currentConfig.personas.forEach { persona ->
                    val row = SettingsComponents.categoryRow(
                        context = activity,
                        tokens = tokens,
                        iconRes = R.drawable.ic_dog,
                        tone = BadgeTone.Green,
                        titleText = persona.name,
                        subtitleText = persona.id,
                        onClick = {
                            showEditPersonaDialog(activity, tokens, persona) { updatedPersona ->
                                val newPersonas = currentConfig.personas.map { if (it.id == persona.id) updatedPersona else it }
                                savePersonas(activity, currentConfig, newPersonas, callbacks)
                            }
                        }
                    )
                    personasListContainer.addView(row)
                    // Add a tiny margin between rows
                    (row.layoutParams as LinearLayout.LayoutParams).topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.sm)
                }
            }
        }

        renderPersonasList()
        root.addView(personasListContainer)

        // Add Persona Button
        val addButton = SettingsUi.actionButton(
            context = activity,
            text = "Create New AI Agent",
            tone = SettingsButtonTone.Primary,
            tokens = tokens,
            onClick = {
                showEditPersonaDialog(activity, tokens, null) { newPersona ->
                    val currentConfig = AgentConfigStore.load(activity)
                    val newPersonas = currentConfig.personas + newPersona
                    savePersonas(activity, currentConfig, newPersonas, callbacks)
                    renderPersonasList()
                }
            }
        )
        
        val buttonContainer = LinearLayout(activity).apply {
            setPadding(0, SettingsUi.dp(activity, DesignTokens.Spacing.xl), 0, 0)
            addView(addButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        root.addView(buttonContainer)

        return root
    }

    private fun savePersonas(activity: Activity, currentConfig: AgentConfig, newPersonas: List<AgentPersona>, callbacks: Callbacks) {
        val newConfig = currentConfig.copy(personas = newPersonas)
        AgentConfigStore.save(activity, newConfig)
        callbacks.onSettingsChanged()
    }

    private fun showEditPersonaDialog(activity: Activity, tokens: ThemeTokens, existingPersona: AgentPersona?, onSave: (AgentPersona) -> Unit) {
        val layout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                SettingsUi.dp(activity, DesignTokens.Spacing.lg),
                SettingsUi.dp(activity, DesignTokens.Spacing.lg),
                SettingsUi.dp(activity, DesignTokens.Spacing.lg),
                SettingsUi.dp(activity, DesignTokens.Spacing.lg)
            )
        }

        val nameInput = EditText(activity).apply {
            hint = "Agent Name (e.g. Real Estate Agent)"
            setText(existingPersona?.name)
        }
        val promptInput = EditText(activity).apply {
            hint = "Business Rules / Prompt"
            setText(existingPersona?.contextPrompt)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 3
        }

        layout.addView(nameInput)
        layout.addView(promptInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = SettingsUi.dp(activity, DesignTokens.Spacing.md)
        })

        AlertDialog.Builder(activity)
            .setTitle(if (existingPersona == null) "New AI Agent" else "Edit Agent")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val id = existingPersona?.id ?: UUID.randomUUID().toString()
                val newPersona = AgentPersona(
                    id = id,
                    name = nameInput.text.toString().takeIf { it.isNotBlank() } ?: "Unnamed Agent",
                    contextPrompt = promptInput.text.toString()
                )
                onSave(newPersona)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
