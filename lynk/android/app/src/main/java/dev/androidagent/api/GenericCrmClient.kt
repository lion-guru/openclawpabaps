package dev.androidagent.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GenericCrmClient {

    suspend fun getLivePropertiesData(apiUrl: String, token: String): String = withContext(Dispatchers.IO) {
        if (apiUrl.isBlank() || token.isBlank()) {
            return@withContext "Error: API URL or Token is missing in settings."
        }

        try {
            // Using the colonies endpoint as a sample of fetching live data
            val baseUrl = if (apiUrl.endsWith("/")) apiUrl.dropLast(1) else apiUrl
            val url = URL("$baseUrl/api/v2/mobile/colonies")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("ngrok-skip-browser-warning", "true") // Bypass ngrok warning
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            if (connection.responseCode == 200) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown error"
                "API Error: \${connection.responseCode} - $errorMsg"
            }
        } catch (e: Exception) {
            "API Request failed: \${e.message}"
        }
    }

    suspend fun login(apiUrl: String, email: String, pass: String): String = withContext(Dispatchers.IO) {
         try {
            val baseUrl = if (apiUrl.endsWith("/")) apiUrl.dropLast(1) else apiUrl
            val url = URL("$baseUrl/api/v2/mobile/auth/login")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("ngrok-skip-browser-warning", "true") // Bypass ngrok warning
            connection.doOutput = true

            val body = JSONObject().apply {
                put("email", email)
                put("password", pass)
            }

            OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                // Assuming standard Laravel Sanctum response
                json.optString("token", json.optJSONObject("data")?.optString("token") ?: "")
            } else {
                ""
            }
        } catch (e: Exception) {
             ""
        }
    }
    suspend fun createLead(apiUrl: String, token: String, name: String, phone: String, source: String = "AI_Agent"): String = withContext(Dispatchers.IO) {
        if (apiUrl.isBlank() || token.isBlank()) {
            return@withContext "Error: API URL or Token is missing."
        }
        try {
            val baseUrl = if (apiUrl.endsWith("/")) apiUrl.dropLast(1) else apiUrl
            val url = URL("$baseUrl/api/v2/mobile/leads") // Assuming standard REST endpoint
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("ngrok-skip-browser-warning", "true")
            connection.doOutput = true

            val body = JSONObject().apply {
                put("name", name)
                put("phone", phone)
                put("source", source)
            }

            OutputStreamWriter(connection.outputStream).use { it.write(body.toString()) }

            if (connection.responseCode in 200..201) {
                "Lead created successfully."
            } else {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown error"
                "Failed to create lead: \${connection.responseCode} - $errorMsg"
            }
        } catch (e: Exception) {
            "API Request failed: \${e.message}"
        }
    }
}
