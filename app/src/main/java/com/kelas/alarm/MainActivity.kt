package com.kelas.alarm

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        val p = getSharedPreferences("cfg", MODE_PRIVATE)

        fun field(hint: String, key: String, def: String = "") = EditText(this).apply {
            this.hint = hint
            setText(p.getString(key, def))
        }
        val base = field("آدرس API (پیش‌فرض ایتایار)", "base", "https://eitaayar.ir/api")
        val token = field("توکن ربات", "token")
        val teachers = field("آیدی عددی معلم (چند تا با کاما؛ خالی = همه)", "teachers")
        val keywords = field("کلمات کلیدی با کاما", "keywords", "حاضری,حضور غیاب,تکلیف,امتحان")

        fun save() = p.edit()
            .putString("base", base.text.toString().trim())
            .putString("token", token.text.toString().trim())
            .putString("teachers", teachers.text.toString())
            .putString("keywords", keywords.text.toString())
            .apply()

        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 40, 40, 40) }
        listOf(base, token, teachers, keywords).forEach { col.addView(it) }
        col.addView(btn("ذخیره و شروع") {
            save(); p.edit().putBoolean("on", true).apply()
            startForegroundService(Intent(this, PollService::class.java))
            Toast.makeText(this, "فعال شد", Toast.LENGTH_SHORT).show()
        })
        col.addView(btn("توقف") {
            p.edit().putBoolean("on", false).apply()
            stopService(Intent(this, PollService::class.java))
        })
        col.addView(btn("تست آلارم") {
            startActivity(Intent(this, AlarmActivity::class.java).putExtra("text", "تست: حاضری بزنید"))
        })
        col.addView(btn("۱) اجازه‌ی عبور از حالت مزاحم نشو") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        })
        col.addView(btn("۲) خارج کردن از بهینه‌سازی باتری") {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName")))
        })
        col.addView(btn("۳) اجازه‌ی نمایش تمام‌صفحه (اندروید ۱۴)") {
            if (android.os.Build.VERSION.SDK_INT >= 34)
                startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
        })
        setContentView(ScrollView(this).apply { addView(col) })
    }
}
