package com.novapad.agent

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var bridge: SystemBridge

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchNativeVoice()
        } else {
            notifyWeb("请授予麦克风权限以使用语音指令")
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableTrueFullscreen()

        bridge = SystemBridge(this)
        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#030712"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(NovaJsBridge(), "NovaBridge")
            loadUrl("file:///android_asset/index.html")
        }
        setContentView(webView)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableTrueFullscreen()
    }

    private fun enableTrueFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun notifyWeb(msg: String) {
        val escaped = msg.replace("'", "\\'")
        runOnUiThread {
            webView.evaluateJavascript("window.onNativeStatus && window.onNativeStatus('$escaped')", null)
        }
    }

    private fun launchNativeVoice() {
        runOnUiThread {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        val escaped = spoken.replace("'", "\\'")
                        webView.evaluateJavascript("window.onNativeSpeechResult && window.onNativeSpeechResult('$escaped')", null)
                    }
                    recognizer.destroy()
                }
                override fun onError(error: Int) {
                    notifyWeb("语音识别结束 (code=$error)")
                    recognizer.destroy()
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer.startListening(intent)
        }
    }

    inner class NovaJsBridge {
        @JavascriptInterface
        fun getAppsJson(): String = bridge.getAppsJson()

        @JavascriptInterface
        fun launchApp(pkg: String): Boolean = bridge.launchApp(pkg)

        @JavascriptInterface
        fun setDnd(enabled: Boolean): String = bridge.setDoNotDisturb(enabled)

        @JavascriptInterface
        fun triggerSplitScreen(): String = bridge.triggerSplitScreen()

        @JavascriptInterface
        fun executeCommand(cmd: String): String = bridge.executeNaturalLanguage(cmd)

        @JavascriptInterface
        fun startVoice() {
            val granted = ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) launchNativeVoice()
            else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}
