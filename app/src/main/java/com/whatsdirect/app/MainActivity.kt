package com.whatsdirect.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private val PERM_REQ = 7001
    private val PERM_FLOAT = 7003

    // الرابط العام للتطبيق — يُستخدم عند المشاركة من داخل APK
    private val PUBLIC_URL = "https://abdul3ziz95.github.io/whatsdirect/"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#075E54")

        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(r.url)

            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val url = r.url.toString()
                return if (url.startsWith("https://appassets.androidplatform.net/")) false
                else { openExternal(url); true }
            }
        }

        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.__onBack ? window.__onBack() : false") { res ->
                    if (res != "true") finish()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        // تحديث حالة مفتاح الميزة بعد العودة من شاشة إعدادات الظهور فوق التطبيقات
        if (::web.isInitialized)
            web.evaluateJavascript("window.onAppResume && window.onAppResume()", null)
    }

    private fun hasPerm(): Boolean =
        ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED

    fun openExternal(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "لا يوجد تطبيق قادر على فتح الرابط", Toast.LENGTH_SHORT).show()
        }
    }

    private fun readCallLog(limit: Int): String {
        if (!hasPerm()) return "{\"error\":\"denied\"}"
        return try {
            val arr = JSONArray()
            val cols = arrayOf(
                CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION
            )
            // بدون LIMIT في الترتيب — بعض الأجهزة (هواوي وغيرها) ترفضه وترمي استثناءً
            contentResolver.query(
                CallLog.Calls.CONTENT_URI, cols, null, null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { c ->
                val iN = c.getColumnIndex(CallLog.Calls.NUMBER)
                val iName = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val iT = c.getColumnIndex(CallLog.Calls.TYPE)
                val iD = c.getColumnIndex(CallLog.Calls.DATE)
                val iDur = c.getColumnIndex(CallLog.Calls.DURATION)
                var count = 0
                while (c.moveToNext() && count < limit) {
                    arr.put(JSONObject().apply {
                        put("n", c.getString(iN) ?: "")
                        put("name", c.getString(iName) ?: "")
                        put("t", c.getInt(iT))
                        put("d", c.getLong(iD))
                        put("dur", c.getLong(iDur))
                    })
                    count++
                }
            }
            arr.toString()
        } catch (e: SecurityException) {
            "{\"error\":\"denied\"}"
        } catch (e: Exception) {
            "{\"error\":\"read\"}"
        }
    }

    private fun notifyCallFloatPerms() {
        val json = JSONObject()
            .put("phone", CallFloatPrefs.hasPhone(this))
            .put("log", CallFloatPrefs.hasLog(this))
            .put("overlay", CallFloatPrefs.canOverlay(this))
        web.evaluateJavascript(
            "window.onCallFloatPermissionResult && window.onCallFloatPermissionResult($json)", null
        )
    }

    inner class Bridge {
        @JavascriptInterface
        fun hasCallLogPermission(): Boolean = hasPerm()

        @JavascriptInterface
        fun getCallLog(limit: Int): String = readCallLog(limit.coerceIn(1, 1000))

        @JavascriptInterface
        fun requestCallLogPermission() {
            runOnUiThread {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(android.Manifest.permission.READ_CALL_LOG),
                    PERM_REQ
                )
            }
        }

        @JavascriptInterface
        fun openExternal(url: String) {
            runOnUiThread { this@MainActivity.openExternal(url) }
        }

        @JavascriptInterface
        fun openAppSettings() {
            runOnUiThread {
                startActivity(Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")
                ))
            }
        }

        // مشاركة التطبيق عبر نافذة المشاركة النظامية — تعمل على كل الشركات
        @JavascriptInterface
        fun shareApp(link: String?) {
            val url = if (link.isNullOrBlank()) PUBLIC_URL else link
            runOnUiThread {
                try {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, url)
                    }
                    // عنوان null = تستخدم النظام عنوانه المترجم حسب لغة الجهاز
                    startActivity(Intent.createChooser(send, null))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(this@MainActivity, "لا يوجد تطبيق للمشاركة", Toast.LENGTH_SHORT).show()
                }
            }
        }

        /* ===== زر واتساب العائم ===== */
        @JavascriptInterface
        fun getCallFloatStatus(): String = JSONObject()
            .put("enabled", CallFloatPrefs.enabled(this@MainActivity))
            .put("phone", CallFloatPrefs.hasPhone(this@MainActivity))
            .put("log", CallFloatPrefs.hasLog(this@MainActivity))
            .put("overlay", CallFloatPrefs.canOverlay(this@MainActivity))
            .toString()

        @JavascriptInterface
        fun setCallFloatEnabled(v: Boolean) {
            CallFloatPrefs.setEnabled(this@MainActivity, v)
        }

        @JavascriptInterface
        fun requestCallFloatPermissions() {
            runOnUiThread {
                val need = mutableListOf<String>()
                if (!CallFloatPrefs.hasPhone(this@MainActivity))
                    need.add(android.Manifest.permission.READ_PHONE_STATE)
                if (!CallFloatPrefs.hasLog(this@MainActivity))
                    need.add(android.Manifest.permission.READ_CALL_LOG)
                if (need.isEmpty()) { notifyCallFloatPerms(); return@runOnUiThread }
                ActivityCompat.requestPermissions(
                    this@MainActivity, need.toTypedArray(), PERM_FLOAT
                )
            }
        }

        @JavascriptInterface
        fun requestOverlayPermission() {
            if (Build.VERSION.SDK_INT < 23) return // ممنوح تلقائيًا قبل أندرويد 6
            runOnUiThread {
                try {
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ))
                } catch (e: Exception) {
                    try {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                    } catch (e2: Exception) {}
                }
            }
        }

        // حفظ مفتاح الدولة لاستخدامه في تطبيع أرقام المكالمات المحلية
        @JavascriptInterface
        fun setDialCode(code: String?) {
            val d = (code ?: "").replace(Regex("\\D"), "")
            if (d.isNotEmpty())
                CallFloatPrefs.prefs(this@MainActivity)
                    .edit().putString(CallFloatPrefs.KEY_DIAL, d).apply()
        }
    }

    override fun onRequestPermissionsResult(rc: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(rc, perms, results)
        if (rc == PERM_REQ) {
            val ok = results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED
            web.evaluateJavascript(
                "window.onCallLogPermissionResult && window.onCallLogPermissionResult($ok)", null
            )
        } else if (rc == PERM_FLOAT) {
            notifyCallFloatPerms()
        }
    }
}
