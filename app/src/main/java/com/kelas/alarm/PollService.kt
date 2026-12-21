package com.kelas.alarm

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class PollService : Service() {
    @Volatile private var running = false
    private var thread: Thread? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels()
        val n = Notification.Builder(this, "status")
            .setContentTitle("هشدار کلاس فعال است")
            .setContentText("در حال گوش دادن به پیام‌های گروه")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(PendingIntent.getActivity(this, 0,
                Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        startForeground(1, n)
        if (!running) {
            running = true
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kelas:poll").apply { acquire() }
            thread = Thread { loop() }.also { it.start() }
        }
        return START_STICKY
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("status", "وضعیت", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("alarm", "هشدار معلم", NotificationManager.IMPORTANCE_HIGH).apply {
            setBypassDnd(true)
        })
    }

    private fun loop() {
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        var offset = p.getLong("offset", 0)
        while (running) {
            try {
                val base = p.getString("base", "https://eitaayar.ir/api")!!.trimEnd('/')
                val token = p.getString("token", "")!!
                val url = URL("$base/$token/getUpdates?offset=$offset&timeout=25")
                val c = url.openConnection() as HttpURLConnection
                c.connectTimeout = 15000
                c.readTimeout = 40000
                val body = c.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONObject(body).optJSONArray("result")
                if (arr != null) for (i in 0 until arr.length()) {
                    val u = arr.getJSONObject(i)
                    offset = u.getLong("update_id") + 1
                    p.edit().putLong("offset", offset).apply()
                    val m = u.optJSONObject("message") ?: continue
                    val from = m.optJSONObject("from")?.optLong("id") ?: 0L
                    val text = m.optString("text", m.optString("caption", ""))
                    if (matches(p.getString("teachers", "")!!, p.getString("keywords", "")!!, from, text)) {
                        fireAlarm(text)
                    }
                }
            } catch (e: Exception) {
                try { Thread.sleep(5000) } catch (_: InterruptedException) {}
            }
        }
    }

    private fun matches(teachers: String, keywords: String, from: Long, text: String): Boolean {
        val ids = teachers.split(",", "،", " ").mapNotNull { it.trim().toLongOrNull() }
        val kws = keywords.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }
        val okTeacher = ids.isEmpty() || from in ids
        val okKey = kws.isEmpty() || kws.any { text.contains(it) }
        return okTeacher && okKey
    }

    private fun fireAlarm(text: String) {
        val i = Intent(this, AlarmActivity::class.java)
            .putExtra("text", text)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pi = PendingIntent.getActivity(this, 2, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(this, "alarm")
            .setContentTitle("معلم پیام داد!")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(System.currentTimeMillis().toInt(), n)
        try { startActivity(i) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        running = false
        wakeLock?.release()
        super.onDestroy()
    }
}
