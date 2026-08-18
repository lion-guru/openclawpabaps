package dev.androidagent.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class PhoneAccessibilityService : AccessibilityService() {
    var lastActivityClassName: String? = null
        private set
    var lastPackageName: String? = null
        private set

    private val autoReplyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == "dev.androidagent.ACTION_AUTO_REPLY") {
                val pkg = intent.getStringExtra("package_name") ?: return
                val sender = intent.getStringExtra("sender") ?: return
                val reply = intent.getStringExtra("reply_text") ?: return
                android.util.Log.d("PhoneAccessibility", "Executing Auto-Reply for $pkg to $sender: $reply")
                executeAutoReply(pkg, reply)
            } else if (intent?.action == "dev.androidagent.ACTION_AUTO_POST") {
                val pkg = intent.getStringExtra("package_name") ?: return
                val caption = intent.getStringExtra("caption_text") ?: return
                android.util.Log.d("PhoneAccessibility", "Executing Auto-Post for $pkg: $caption")
                executeAutoPost(pkg, caption)
            }
        }
    }

    override fun onServiceConnected() {
        instance = this
        val filter = android.content.IntentFilter().apply {
            addAction("dev.androidagent.ACTION_AUTO_REPLY")
            addAction("dev.androidagent.ACTION_AUTO_POST")
        }
        registerReceiver(autoReplyReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
    }

    private fun executeAutoReply(packageName: String, replyText: String) {
        val rootNode = rootInActiveWindow ?: return
        
        // Find input node by trying multiple possible IDs (DM vs Comment)
        val inputIds = when (packageName) {
            "com.instagram.android" -> listOf("com.instagram.android:id/row_thread_composer_edittext", "com.instagram.android:id/layout_comment_thread_edittext")
            "com.facebook.orca" -> listOf("com.facebook.orca:id/message_edit_text")
            "com.facebook.katana" -> listOf("com.facebook.katana:id/comment_composer_edit_text")
            else -> listOf("$packageName:id/entry")
        }
        
        val sendIds = when (packageName) {
            "com.instagram.android" -> listOf("com.instagram.android:id/row_thread_composer_button_send", "com.instagram.android:id/layout_comment_thread_button_post")
            "com.facebook.orca" -> listOf("com.facebook.orca:id/send_message_button")
            "com.facebook.katana" -> listOf("com.facebook.katana:id/comment_composer_post_button")
            else -> listOf("$packageName:id/send")
        }

        var inputNode: android.view.accessibility.AccessibilityNodeInfo? = null
        for (id in inputIds) {
            val nodes = rootNode.findAccessibilityNodeInfosByViewId(id)
            if (nodes.isNotEmpty()) {
                inputNode = nodes[0]
                break
            }
        }

        if (inputNode != null) {
            val arguments = android.os.Bundle()
            arguments.putCharSequence(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, replyText)
            inputNode.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
            
            // Wait slightly for send button to become active
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                val rootNow = rootInActiveWindow ?: return@postDelayed
                for (sendId in sendIds) {
                    val sendNodes = rootNow.findAccessibilityNodeInfosByViewId(sendId)
                    if (sendNodes.isNotEmpty()) {
                        sendNodes[0].performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
                        break
                    }
                }
            }, 500)
        }
    }

    private fun executeAutoPost(packageName: String, captionText: String) {
        // Placeholder for complex UI automation to post on Instagram/FB
        // A full implementation would involve:
        // 1. Finding and clicking the '+' button
        // 2. Finding the gallery picker and selecting the first image
        // 3. Finding the 'Next' button
        // 4. Finding the caption text box and pasting `captionText`
        // 5. Finding the 'Share' button
        android.util.Log.d("PhoneAccessibility", "Simulating complex post for $packageName with caption: $captionText")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val className = event?.className?.toString()
        if (!className.isNullOrBlank()) {
            lastActivityClassName = className
        }
        val packageName = event?.packageName?.toString()
        if (!packageName.isNullOrBlank()) {
            lastPackageName = packageName
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        unregisterReceiver(autoReplyReceiver)
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: PhoneAccessibilityService? = null
            private set
    }
}
