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
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/* ===== تفضيلات الميزة (مشتركة مع MainActivity) ===== */
object CallFloatPrefs {
    const val FILE = "wd_callfloat"
    const val KEY_ENABLED = "enabled"
    const val KEY_DIAL = "dial_code"
    const val KEY_LANG = "app_lang"
    const val KEY_PENDING = "pending_number"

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

/* ===== إشعار المراسلة السريعة + نقطة أيقونة التطبيق ===== */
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
            ch.setShowBadge(true) // نقطة/علامة على أيقونة التطبيق في المشغّلات الداعمة
            nm(c).createNotificationChannel(ch)
        }
    }

    fun post(c: Context, number: String) {
        if (!CallFloatPrefs.ready(c)) return
        ensureChannel(c)
        val en = CallFloatPrefs.lang(c) == "en"

        val tap = Intent(c, QuickMsgActivity::class.java)
            .putExtra("n", number)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val mut = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        val tapPi = PendingIntent.getActivity(c, number.hashCode(), tap,
            PendingIntent.FLAG_UPDATE_CURRENT or mut)

        val open = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openPi = PendingIntent.getActivity(c, 7011, open,
            PendingIntent.FLAG_UPDATE_CURRENT or mut)

        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, CHANNEL)
                else @Suppress("DEPRECATION") Notification.Builder(c)
        b.setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(if (en) "Quick message" else "مراسلة سريعة")
            .setContentText(number + (if (en) " — tap to open WhatsApp" else " — اضغط لفتح واتساب"))
            .setAutoCancel(true) // الضغط على الإشعار يُلغيه ويُلغي علامة الأيقونة
            .setContentIntent(tapPi)
            .setOngoing(false)
            .setSound(null)
            .addAction(android.R.drawable.ic_menu_send,
                if (en) "Open app" else "فتح التطبيق", openPi)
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

/* ===== مراقب حالة المكالمات ===== */
class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!CallFloatPrefs.ready(context)) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        val p = CallFloatPrefs.prefs(context)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                if (!number.isNullOrEmpty()) {
                    val n = normalize(context, number)
                    if (n != null) {
                        p.edit().putString(CallFloatPrefs.KEY_PENDING, n).apply()
                        QuickMsg.post(context, n)
                    }
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                val pending = p.getString(CallFloatPrefs.KEY_PENDING, null)
                if (!pending.isNullOrEmpty()) { QuickMsg.post(context, pending); return }
                // مكالمة صادرة: التقط الرقم من أحدث قيد في السجل خلال ثوانٍ
                val pr = goAsync()
                val start = System.currentTimeMillis()
                Thread {
                    var tries = 0
                    var found: String? = null
                    while (tries < 8 && found == null) {
                        try { Thread.sleep(900) } catch (e: InterruptedException) {}
                        found = latestOutgoing(context, start - 5000)
                        tries++
                    }
                    if (found != null) QuickMsg.post(context, found)
                    pr.finish()
                }.start()
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                p.edit().remove(CallFloatPrefs.KEY_PENDING).apply()
                // الإشعار يبقى بعد انتهاء المكالمة حتى تراسل الرقم أو تفتح التطبيق
            }
        }
    }

    private fun latestOutgoing(c: Context, since: Long): String? {
        return try {
            c.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER),
                "${CallLog.Calls.TYPE} = ${CallLog.Calls.OUTGOING_TYPE} AND ${CallLog.Calls.DATE} >= $since",
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cur -> if (cur.moveToFirst()) normalize(c, cur.getString(0)) else null }
        } catch (e: Exception) { null }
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
