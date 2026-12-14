package com.whatsdirect.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.CallLog
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser

/* ===== تفضيلات الميزة (مشتركة مع MainActivity) ===== */
object CallFloatPrefs {
    const val FILE = "wd_callfloat"
    const val KEY_ENABLED = "enabled"
    const val KEY_DIAL = "dial_code"

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(c: Context): Boolean = prefs(c).getBoolean(KEY_ENABLED, false)

    fun setEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_ENABLED, v).apply()
    }

    fun hasPhone(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    fun hasLog(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED

    // قبل أندرويد 6 يُمنح إذن الظهور فوق التطبيقات تلقائيًا عند التثبيت
    fun canOverlay(c: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 23) Settings.canDrawOverlays(c) else true

    fun ready(c: Context): Boolean = enabled(c) && hasPhone(c) && canOverlay(c)
}

/* ===== مراقب حالة المكالمات (مسجل في المانيفست) ===== */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!CallFloatPrefs.ready(context)) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        val svc = Intent(context, CallFloatService::class.java)
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING, TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                svc.putExtra("state", state)
                if (!number.isNullOrEmpty()) svc.putExtra("number", number)
                try {
                    if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc)
                    else context.startService(svc)
                } catch (e: Exception) {
                    // النظام منع البدء من الخلفية — نتجاهل بصمت ولا يتعطل التطبيق
                }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                try { context.stopService(svc) } catch (e: Exception) {}
            }
        }
    }
}

/* ===== الخدمة: الزر العائم أثناء المكالمة فقط ===== */
class CallFloatService : Service() {

    private var wm: WindowManager? = null
    private var bubble: View? = null
    private var number: String? = null
    private val handler = Handler(Looper.getMainLooper())
    private var pollTries = 0
    private var offhookAt = 0L

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || !CallFloatPrefs.ready(this)) { stopSelf(); return START_NOT_STICKY }
        val state = intent.getStringExtra("state")
        val num = intent.getStringExtra("number")
        if (!num.isNullOrEmpty()) number = normalize(num)

        if (state == TelephonyManager.EXTRA_STATE_OFFHOOK && number == null) {
            // مكالمة صادرة: التقط الرقم من أحدث قيد في السجل
            offhookAt = System.currentTimeMillis()
            pollTries = 0
            handler.removeCallbacks(pollRunnable)
            handler.postDelayed(pollRunnable, 800)
        }
        if (number != null) showBubble()

        // إخفاء احتياطي إذا لم يصلنا حدث انتهاء المكالمة
        handler.removeCallbacks(safetyStop)
        handler.postDelayed(safetyStop, 2 * 60 * 60 * 1000L)
        return START_NOT_STICKY
    }

    private val safetyStop = Runnable { stopSelf() }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (number != null) return
            if (!CallFloatPrefs.hasLog(this@CallFloatService)) return
            val n = latestOutgoing(offhookAt - 5000)
            if (n != null) { number = n; showBubble(); return }
            if (++pollTries < 12) handler.postDelayed(this, 1000)
        }
    }

    private fun latestOutgoing(since: Long): String? {
        return try {
            contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER),
                "${CallLog.Calls.TYPE} = ${CallLog.Calls.OUTGOING_TYPE} AND ${CallLog.Calls.DATE} >= $since",
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { c -> if (c.moveToFirst()) normalize(c.getString(0)) else null }
        } catch (e: Exception) { null }
    }

    private fun normalize(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        var d = trimmed.replace(Regex("\\D"), "")
        if (d.isEmpty()) return null
        if (trimmed.startsWith("+") || trimmed.startsWith("00")) {
            d = d.removePrefix("00")
            return if (d.length >= 8) d else null
        }
        if (d.startsWith("0")) {
            val code = CallFloatPrefs.prefs(this).getString(CallFloatPrefs.KEY_DIAL, "966") ?: "966"
            d = code + d.substring(1)
        }
        return if (d.length >= 8) d else null
    }

    /* ===== الزر ===== */
    private fun showBubble() {
        if (bubble != null) return
        if (!CallFloatPrefs.canOverlay(this)) return

        val size = dp(52)
        val frame = FrameLayout(this)
        frame.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#25D366"), Color.parseColor("#128C7E"))
        ).apply { shape = GradientDrawable.OVAL }
        frame.elevation = dp(6).toFloat()

        val img = ImageView(this)
        img.setImageBitmap(waBitmap(dp(28)))
        img.scaleType = ImageView.ScaleType.FIT_CENTER
        frame.addView(img, FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER))

        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val lp = WindowManager.LayoutParams(
            size, size, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = dp(8)
        lp.y = dp(160)

        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
        var downT = 0L; var moved = false
        val longPress = Runnable { if (!moved) hideBubble() }

        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = lp.x; startY = lp.y
                    downT = System.currentTimeMillis(); moved = false
                    handler.postDelayed(longPress, 600)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                        moved = true
                        handler.removeCallbacks(longPress)
                    }
                    if (moved) {
                        lp.x = startX + dx; lp.y = startY + dy
                        try { wm?.updateViewLayout(v, lp) } catch (ex: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPress)
                    if (e.actionMasked == MotionEvent.ACTION_UP &&
                        !moved && System.currentTimeMillis() - downT < 600) openWhatsApp()
                    true
                }
                else -> false
            }
        }

        try {
            wm?.addView(frame, lp)
            bubble = frame
            frame.alpha = 0f; frame.scaleX = 0.6f; frame.scaleY = 0.6f
            frame.animate().alpha(0.9f).scaleX(1f).scaleY(1f).setDuration(180).start()
        } catch (e: Exception) { stopSelf() }
    }

    private fun hideBubble() {
        val v = bubble ?: return
        bubble = null
        try {
            v.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(150)
                .withEndAction { try { wm?.removeView(v) } catch (e: Exception) {} }
                .start()
        } catch (e: Exception) {
            try { wm?.removeView(v) } catch (e2: Exception) {}
        }
    }

    private fun openWhatsApp() {
        val n = number ?: return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=$n"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e2: Exception) {}
        }
    }

    private fun waBitmap(px: Int): Bitmap {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = PathParser.createPathFromPathData(WA_PATH)
        val m = Matrix()
        m.setScale(px / 24f, px / 24f)
        path.transform(m)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        return bmp
    }

    /* ===== إشعار صامت بالحد الأدنى (متطلب النظام للخدمة) ===== */
    private fun startForegroundCompat() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel("wd_callfloat", "زر واتساب العائم",
                NotificationManager.IMPORTANCE_MIN)
            ch.setShowBadge(false)
            nm.createNotificationChannel(ch)
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "wd_callfloat")
                else @Suppress("DEPRECATION") Notification.Builder(this)
        b.setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("واتس مباشر")
            .setContentText("زر واتساب جاهز أثناء المكالمة")
            .setOngoing(true)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(7002, b.build(),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(7002, b.build())
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        bubble?.let { try { wm?.removeView(it) } catch (e: Exception) {} }
        bubble = null
        super.onDestroy()
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(),
            resources.displayMetrics).toInt()

    companion object {
        // نفس شعار واتساب المستخدم في واجهة الويب (viewBox 24)
        const val WA_PATH = "M12.04 2c-5.46 0-9.91 4.45-9.91 9.91 0 1.75.46 3.45 1.32 4.95L2.05 22l5.25-1.38c1.45.79 3.08 1.21 4.74 1.21 5.46 0 9.91-4.45 9.91-9.91 0-2.65-1.03-5.14-2.9-7.01A9.816 9.816 0 0012.04 2m.01 1.67c2.2 0 4.26.86 5.82 2.42 1.56 1.56 2.41 3.63 2.41 5.83 0 4.54-3.7 8.23-8.24 8.23-1.48 0-2.93-.39-4.19-1.15l-.3-.17-3.12.82.83-3.04-.2-.32a8.188 8.188 0 01-1.26-4.38c.01-4.54 3.7-8.24 8.25-8.24M8.53 7.33c-.16 0-.43.06-.66.31-.22.25-.87.86-.87 2.07 0 1.21.89 2.37 1 2.53.14.17 1.76 2.67 4.25 3.73.59.27 1.05.42 1.41.53.59.19 1.13.16 1.56.1.48-.07 1.46-.6 1.67-1.18.21-.58.21-1.07.15-1.18-.07-.1-.23-.16-.48-.27-.25-.14-1.47-.74-1.69-.82-.23-.08-.37-.12-.56.12-.16.25-.64.81-.78.97-.15.17-.29.19-.53.07-.26-.13-1.06-.39-2-1.23-.74-.66-1.23-1.47-1.38-1.72-.12-.24-.01-.39.11-.5.11-.11.27-.29.37-.44.13-.14.17-.25.25-.41.08-.17.04-.31-.02-.43-.06-.11-.56-1.35-.77-1.84-.2-.48-.4-.42-.56-.43-.14 0-.3-.01-.47-.01z"
    }
}
