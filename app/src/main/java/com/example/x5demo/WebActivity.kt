package com.example.x5demo

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.tencent.smtt.export.external.interfaces.JsResult
import com.tencent.smtt.sdk.QbSdk
import com.tencent.smtt.sdk.WebChromeClient
import com.tencent.smtt.sdk.WebView
import com.tencent.smtt.sdk.WebViewClient

class WebActivity : AppCompatActivity() {
    private var webView: WebView? = null
    private val TAG = "WebActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_web)
        webView = findViewById<WebView>(R.id.webview)

        webView?.let { web ->
            val settings = web.settings
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.setSupportZoom(true)
            settings.databaseEnabled = true
            settings.allowFileAccess = true
            settings.domStorageEnabled = true
            WebView.setWebContentsDebuggingEnabled(true)

            web.loadUrl(TBSEnv.LOAD_URL)

            val tbsVersion = QbSdk.getTbsVersion(this)
            Log.e("webActivity", "QbSdk.getTbsVersion: $tbsVersion")
            Toast.makeText(
                this@WebActivity,
                "内核版本：" + tbsVersion + web.isX5Core,
                Toast.LENGTH_LONG
            ).show()

            web.webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    webView: WebView,
                    url: String,
                    message: String,
                    result: JsResult
                ): Boolean {
                    AlertDialog.Builder(this@WebActivity).setTitle("JS弹窗Override")
                        .setMessage(message)
                        .setPositiveButton(
                            "OK"
                        ) { _: DialogInterface?, _: Int -> result.confirm() }
                        .setCancelable(false)
                        .show()
                    return true
                }
            }

            web.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(webView: WebView, url: String): Boolean {
                    Log.e(TAG, "overrideUrlLoading: $url")
                    return !url.startsWith("http")
                }
            }
        }
    }

    override fun onDestroy() {
        webView?.destroy()
        super.onDestroy()
    }
}