package com.kelas.alarm

import android.app.Activity
import android.media.*
import android.os.*
import android.view.Gravity
import android.view.WindowManager
import android.widget.*

class AlarmActivity : Activity() {
    private var player: MediaPlayer? = null
    private var vib: Vibrator? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val text = intent.getStringExtra("text") ?: ""
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        col.addView(TextView(this).apply { this.text = "🚨 معلم پیام داد"; textSize = 28f; gravity = Gravity.CENTER })
        col.addView(TextView(this).apply { this.text = text; textSize = 20f; gravity = Gravity.CENTER; setPadding(0, 40, 0, 60) })
        col.addView(Button(this).apply {
            this.text = "بیدار شدم"
            textSize = 22f
            setOnClickListener { stopAlarm(); finish() }
        })
        setContentView(col)
        startAlarm()
    }

    private fun startAlarm() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            setDataSource(this@AlarmActivity, uri)
            isLooping = true
            prepare()
            start()
        }
        vib = getSystemService(Vibrator::class.java)
        vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 500), 0))
    }

    private fun stopAlarm() {
        player?.stop(); player?.release(); player = null
        vib?.cancel()
    }

    override fun onDestroy() { stopAlarm(); super.onDestroy() }
}
