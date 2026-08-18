package dev.androidagent.webview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient

class WebViewAutomationController(private val context: Context, private val baseUrl: String) {
    
    companion object {
        const val TAG = "WebViewAutomation"
    }

    private var webView: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun initWebView() {
        mainHandler.post {
            webView = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                addJavascriptInterface(WebAppInterface(), "AndroidAgent")
                
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        Log.d(TAG, "Page loaded: $url")
                        // Wait for any framework rendering
                        mainHandler.postDelayed({
                            injectAutomationScript(view)
                        }, 1000)
                    }
                }
            }
            Log.d(TAG, "Hidden WebView Initialized.")
        }
    }

    fun executeTask(url: String, jsCommand: String) {
        mainHandler.post {
            if (webView == null) {
                initWebView()
            }
            webView?.loadUrl(url)
            // Once loaded, we can execute the specific jsCommand via onPageFinished or evaluateJavascript
        }
    }

    fun autoLoginAndDoTask(role: String, urlPath: String, jsCommand: String) {
        mainHandler.post {
            // Determine the correct login URL based on the requested role
            // Ensure baseUrl does not end with a slash
            val normalizedBaseUrl = baseUrl.removeSuffix("/")
            val loginUrl = when (role.lowercase()) {
                "admin" -> "$normalizedBaseUrl/admin/login"
                "associate" -> "$normalizedBaseUrl/associate/login"
                "agent" -> "$normalizedBaseUrl/agent/login"
                else -> "$normalizedBaseUrl/login" // Default user login
            }
            
            // First load the login URL
            webView?.loadUrl(loginUrl)
            webView?.evaluateJavascript(
                """
                (function() {
                    // Try to find email and password fields
                    var emailField = document.querySelector('input[type="email"], input[name="email"]');
                    var passField = document.querySelector('input[type="password"], input[name="password"]');
                    var submitBtn = document.querySelector('button[type="submit"]');
                    
                    if (emailField && passField && submitBtn) {
                        // In a real app, these credentials would be fetched securely from AgentConfig
                        emailField.value = 'admin@the CRM.com'; 
                        passField.value = 'password';
                        submitBtn.click();
                        
                        setTimeout(() => {
                            // After login, navigate to the actual target URL
                            window.location.href = '$baseUrl' + '$urlPath';
                            setTimeout(() => {
                                $jsCommand
                            }, 2000);
                        }, 2000);
                    } else {
                        // Already logged in or fields not found, navigate to target URL directly
                        if (window.location.href.indexOf('$urlPath') === -1) {
                             window.location.href = '$baseUrl' + '$urlPath';
                             setTimeout(() => { $jsCommand }, 2000);
                        } else {
                             $jsCommand
                        }
                    }
                })();
                """.trimIndent()
            ) { result ->
                Log.d(TAG, "JS Injection Result: $result")
            }
        }
    }

    private fun injectAutomationScript(view: WebView?) {
        // Extract page text or state and send to Agent
        val script = """
            (function() {
                return document.body.innerText;
            })();
        """.trimIndent()

        view?.evaluateJavascript(script) { result ->
            Log.d(TAG, "Page Content Snippet: \${result?.take(100)}")
        }
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun reportTaskResult(result: String) {
            Log.d(TAG, "Task Result from Web: $result")
            // Here we could notify the Master Router that the web task is done
        }
    }
}
