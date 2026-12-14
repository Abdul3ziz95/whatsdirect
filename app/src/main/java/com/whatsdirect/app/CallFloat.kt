package com.whatsdirect.app

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser

/* ===== تفضيلات الميزة (مشتركة مع MainActivity) ===== */
object CallFloatPrefs {
    const val FILE = "wd_callfloat"
    const val KEY_ENABLED = "enabled"
    const val KEY_DIAL = "dial_code"
    const val KEY_LANG = "app_lang"

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(c: Context): Boolean = prefs(c).getBoolean(KEY_ENABLED, false)

    fun setEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_ENABLED, v).apply()
    }

    fun lang(c: Context): String = prefs(c).getString(KEY_LANG, "ar") ?: "ar"

    fun hasPhone(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    fun hasLog(c: Context): Boolean =
        ContextCompat.checkSelfPermission(c, android.Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED

    fun hasNotif(c: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 33)
            ContextCompat.checkSelfPermission(c, android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        else true

    fun ready(c: Context): Boolean = enabled(c) && hasPhone(c) && hasLog(c) && hasNotif(c)
}

/* ===== إشعار المراسلة السريعة + علامة أيقونة التطبيق ===== */
object QuickMsg {
    const val CHANNEL = "wd_quickmsg"
    const val ID = 7010

    private fun nm(c: Context) =
        c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL,
                if (CallFloatPrefs.lang(c) == "en") "Quick message" else "مراسلة سريعة",
                NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(null, null)
            ch.enableVibration(false)
            ch.setShowBadge(true)
            nm(c).createNotificationChannel(ch)
        }
    }

    /* أيقونة التطبيق الملونة داخل بطاقة الإشعار */
    private fun brandIcon(c: Context): Bitmap? {
        try {
            val src = BitmapFactory.decodeResource(c.resources, R.drawable.ic_launcher)
            if (src != null) return Bitmap.createScaledBitmap(src, 128, 128, true)
        } catch (e: Exception) {}
        return try {
            val s = 128
            val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val cv = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(),
                Color.parseColor("#43C94F"), Color.parseColor("#0A6A56"), Shader.TileMode.CLAMP)
            cv.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), s * 0.225f, s * 0.225f, p)
            p.shader = null
            p.color = Color.WHITE
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.055f
            cv.drawCircle(s / 2f, s / 2f, s * 0.36f, p)
            p.style = Paint.Style.FILL
            val path = PathParser.createPathFromPathData("M80,20 L16,44 L46,56 L42,82 L58,62 Z")
            val k = s / 100f * 0.72f
            val m = Matrix()
            m.setScale(k, k)
            m.postTranslate(s / 2f - 50 * k, s / 2f - 50 * k)
            path.transform(m)
            cv.drawPath(path, p)
            b
        } catch (e: Exception) { null }
    }

    fun post(c: Context, number: String) {
        if (!CallFloatPrefs.ready(c)) return
        ensureChannel(c)
        val en = CallFloatPrefs.lang(c) == "en"
        val title = if (en) "Quick message" else "مراسلة سريعة"
        val phrase = if (en) "Unsaved number — message via WhatsApp"
                   else "رقم غير محفوظ — راسله عبر واتساب"

        val tap = Intent(c, QuickMsgActivity::class.java)
            .putExtra("n", number)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val mut = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        val tapPi = PendingIntent.getActivity(c, number.hashCode(), tap,
            PendingIntent.FLAG_UPDATE_CURRENT or mut)

        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL)
                else @Suppress("DEPRECATION") Notification.Builder(c)
        b.setSmallIcon(R.drawable.ic_stat_plane)
            .setContentTitle(title)
            .setContentText(phrase)
            .setStyle(Notification.BigTextStyle().bigText(number + "\n" + phrase))
            .setAutoCancel(true)
            .setContentIntent(tapPi)
            .setOngoing(false)
            .setSound(null)
        brandIcon(c)?.let { b.setLargeIcon(it) }
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH)
        try { nm(c).notify(ID, b.build()) } catch (e: Exception) {}
    }

    fun cancel(c: Context) {
        try { nm(c).cancel(ID) } catch (e: Exception) {}
    }
}

/* ===== نشاط خفي: يفتح واتساب بالرقم ويُلغي الإشعار ===== */
class QuickMsgActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        QuickMsg.cancel(this)
        val d = (intent.getStringExtra("n") ?: "").replace(Regex("\\D"), "")
        if (d.isNotEmpty()) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=$d"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$d"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e2: Exception) {}
            }
        }
        finish()
    }
}

/* ===== مراقب حالة المكالمات: الإشعار عند انتهاء المكالمة لغير المحفوظين فقط ===== */
class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!CallFloatPrefs.ready(context)) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (state != TelephonyManager.EXTRA_STATE_IDLE) return

        val pr = goAsync()
        val idleAt = System.currentTimeMillis()
        Thread {
            var tries = 0
            var result: String? = null
            while (tries < 8 && result == null) {
                try { Thread.sleep(700) } catch (e: InterruptedException) {}
                result = unsavedRecent(context, idleAt)
                tries++
            }
            if (!result.isNullOrEmpty()) QuickMsg.post(context, result)
            pr.finish()
        }.start()
    }

    /* null = لم يُكتب القيد بعد (أعد المحاولة)
       ""   = القيد موجود لكن الرقم محفوظ أو غير صالح (لا إشعار)
       غير ذلك = الرقم غير المحفوظ الجاهز للمراسلة */
    private fun unsavedRecent(c: Context, idleAt: Long): String? {
        return try {
            c.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DATE),
                "${CallLog.Calls.DATE} >= ${idleAt - 120000}",
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cur ->
                if (!cur.moveToFirst()) return null
                val digits = normalize(c, cur.getString(0)) ?: return ""
                val name = cur.getString(1)
                val saved = !name.isNullOrBlank() &&
                    name.replace(Regex("\\D"), "") != digits
                if (saved) "" else digits
            }
        } catch (e: Exception) { "" }
    }

    private fun normalize(c: Context, raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        var d = trimmed.replace(Regex("\\D"), "")
        if (d.isEmpty()) return null
        if (trimmed.startsWith("+") || trimmed.startsWith("00")) {
            d = d.removePrefix("00")
            return if (d.length >= 8) d else null
        }
        if (d.startsWith("0")) {
            val code = CallFloatPrefs.prefs(c).getString(CallFloatPrefs.KEY_DIAL, "966") ?: "966"
            d = code + d.substring(1)
        }
        return if (d.length >= 8) d else null
    }
}
