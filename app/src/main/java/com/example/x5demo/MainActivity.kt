package com.example.x5demo

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.tencent.smtt.export.external.interfaces.JsResult
import com.tencent.smtt.sdk.QbSdk
import com.tencent.smtt.sdk.WebChromeClient
import com.tencent.smtt.sdk.WebView
import com.tencent.smtt.sdk.WebViewClient

class MainActivity : AppCompatActivity() {
    private var webView: WebView? = null
    private val TAG = "MainActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 初始化 X5 内核
        TbsHelper(this, this@MainActivity) {
            // 初始化成功后的回调，创建并加载 WebView
            Log.e(TAG, "初始化成功后的回调，创建并加载 WebView")
            initWebView()
        }.initPublicTBS()
    }

    private fun initWebView() {
        // X5 已经初始化完成后，动态创建 WebView
        // （不能直接写到activity_main里，然后 webView = findViewById<WebView>(R.id.webview)
        // 因为这样会被提前自动提前加载(则会启用系统自带的)，必须在这里显式手动加载）
        webView = WebView(this)
        val container = findViewById<FrameLayout>(R.id.webview_container)
        container.addView(webView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))


        // 设置webView
        webView?.let { web ->
            val settings = web.settings
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.setSupportZoom(true)
            settings.databaseEnabled = true
            settings.domStorageEnabled = true
            WebView.setWebContentsDebuggingEnabled(true)

            val tbsVersion = QbSdk.getTbsVersion(this)
            val isX5Core = web.isX5Core

            Log.e(TAG, "=== X5内核状态 ===")
            Log.e(TAG, "TBS版本: $tbsVersion")
            Log.e(TAG, "是否X5内核: $isX5Core")

            web.loadUrl("file:///android_asset/index.html")

            web.webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(
                    webView: WebView,
                    url: String,
                    message: String,
                    result: JsResult
                ): Boolean {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("JS弹窗")
                        .setMessage(message)
                        .setPositiveButton("OK") { _: DialogInterface?, _: Int ->
                            result.confirm()
                        }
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