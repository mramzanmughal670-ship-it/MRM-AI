package com.mrm.ai

import android.app.Activity
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.OutputStreamWriter
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.addJavascriptInterface(AIBridge(), "MRM")
        web.webViewClient = WebViewClient()
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class AIBridge {
        @JavascriptInterface
        fun ask(message: String) {
            worker.execute {
                var answer = "AI سرور سے رابطہ نہیں ہو سکا۔ پہلے Termux میں Qwen سرور پورٹ 8080 پر چلائیں۔"
                try {
                    val conn = (URL("http://127.0.0.1:8080/v1/chat/completions").openConnection() as HttpURLConnection)
                    conn.requestMethod = "POST"
                    conn.connectTimeout = 15000
                    conn.readTimeout = 120000
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    val body = JSONObject()
                        .put("messages", org.json.JSONArray()
                            .put(JSONObject().put("role", "system").put("content", "آپ MRM AI ہیں۔ ہمیشہ آسان اور صاف پاکستانی اردو میں جواب دیں۔"))
                            .put(JSONObject().put("role", "user").put("content", message)))
                        .put("temperature", 0.7)
                        .put("max_tokens", 500)
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    answer = JSONObject(response).getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content")
                    conn.disconnect()
                } catch (_: Exception) { }
                val safe = JSONObject.quote(answer)
                main.post { web.evaluateJavascript("showAnswer($safe)", null) }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
