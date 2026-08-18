package dev.androidagent.background

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class AgentNotificationListener : NotificationListenerService() {

    companion object {
        const val TAG = "AgentNotificationListener"
        // Target specific messaging apps
        val TARGET_PACKAGES = listOf(
            "com.whatsapp",
            "com.instagram.android",
            "com.facebook.orca" // Messenger
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName
        if (!TARGET_PACKAGES.contains(packageName)) return

        val extras = sbn.notification.extras
        val title = extras.getString(Notification.EXTRA_TITLE) ?: return
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return

        // Ignore summary/grouping notifications
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        Log.d(TAG, "Incoming Message from $packageName - Sender: $title, Msg: $text")

        // Pass to Autonomous Coordinator for decision making
        AutonomousCoordinator.getInstance(applicationContext)
            .handleIncomingMessage(packageName, title, text)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        // Handle if needed
    }
}
