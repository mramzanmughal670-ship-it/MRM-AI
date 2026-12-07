
package com.mrm.ai

import android.app.Activity
import android.os.Bundle
import android.webkit.*
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private val cloudflareUrl =
        "https://mrmaiserver.mughalmuhammadramzan47.workers.dev"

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
                var answer = "Cloudflare AI سرور سے رابطہ نہیں ہو سکا۔"

                var conn: HttpURLConnection? = null

                try {
                    conn = (URL(cloudflareUrl).openConnection()
                        as HttpURLConnection)

                    conn.requestMethod = "POST"
                    conn.connectTimeout = 20000
                    conn.readTimeout = 120000
                    conn.doOutput = true

                    conn.setRequestProperty(
                        "Content-Type", "application/json"
                    )

                    val body = JSONObject()
                        .put("message", message)

                    conn.outputStream.use {
                        it.write(body.toString().toByteArray(Charsets.UTF_8))
                    }

                    val status = conn.responseCode

                    val stream = if (status in 200..299) {
                        conn.inputStream
                    } else {
                        conn.errorStream
                    }

                    val response = stream?.bufferedReader(
                        Charsets.UTF_8
                    )?.use { it.readText() } ?: ""

                    val json = JSONObject(response)

                    answer = if (status in 200..299) {
                        json.optString(
                            "response",
                            "AI کا جواب موصول نہیں ہوا۔"
                        )
                    } else {
                        json.optString(
                            "error",
                            "Cloudflare Error: $status"
                        )
                    }

                } catch (e: Exception) {
                    answer = "Connection Error: ${e.message}"
                } finally {
                    conn?.disconnect()
                }

                val safe = JSONObject.quote(answer)

                main.post {
                    web.evaluateJavascript(
                        "showAnswer($safe)", null
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
