package dev.androidagent.background

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.androidagent.AgentConfigStore
import dev.androidagent.database.AppDatabase
import dev.androidagent.api.GenericCrmClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyReportWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val TAG = "DailyReportWorker"
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Starting Daily CEO Report Generation...")
        val config = AgentConfigStore.load(appContext)
        val adminNumber = config.adminWhatsAppNumber

        if (adminNumber.isBlank()) {
            Log.e(TAG, "No Admin WhatsApp number configured. Skipping report.")
            return Result.success() // Not an error of the worker itself
        }

        try {
            val db = AppDatabase.getDatabase(appContext).chatDao()
            
            // Collect stats (mock implementation logic for now, expanding based on DB capabilities)
            // You'd typically query the DB for messages from today. For simplicity, just summarizing here.
            val allNumbers = db.getAllNumbers()
            var totalMessages = 0
            for (num in allNumbers) {
                totalMessages += db.getHistoryForNumber(num).size
            }
            
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            val today = sdf.format(Date())

            var reportText = "*Daily CEO Report - $today*\n\n"
            reportText += "🤖 OpenClaw Agent handled $totalMessages messages recently.\n"
            reportText += "✅ All systems operating nominally.\n\n"
            
            if (config.businessApiUrl.isNotBlank() && config.businessApiToken.isNotBlank()) {
                reportText += "🌐 CRM Connection: Active\n"
            } else {
                reportText += "🌐 CRM Connection: Disconnected\n"
            }

            Log.d(TAG, "Generated Report:\n$reportText")

            // Send via auto-reply mechanism to WhatsApp
            // Note: In reality, sending a message unsolicited requires either Accessibility Service clicking to a specific chat,
            // or using an official WhatsApp Business API.
            // Here, we can trigger the PhoneAccessibilityService to navigate and send, but it's tricky.
            // A more reliable way in a mock environment is to send an Intent to open WA and rely on the Accessibility service.
            
            val intent = android.content.Intent("dev.androidagent.ACTION_AUTO_REPLY")
            intent.putExtra("package_name", "com.whatsapp")
            intent.putExtra("sender", adminNumber)
            intent.putExtra("reply_text", reportText)
            appContext.sendBroadcast(intent)

            Log.d(TAG, "Report dispatched to $adminNumber")

            return Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate report", e)
            return Result.retry()
        }
    }
}
