package com.kelas.alarm

import android.content.*

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (c.getSharedPreferences("cfg", Context.MODE_PRIVATE).getBoolean("on", false)) {
            c.startForegroundService(Intent(c, PollService::class.java))
        }
    }
}
