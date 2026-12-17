package com.example.batteryalert

import android.app.*
import android.content.*
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class BatteryMonitorService : Service() {

    private var hasNotified = false
    private val alertChannelId = "battery_alert_channel"
    private val monitorChannelId = "battery_monitor_channel"

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val batteryPct = (level * 100) / scale.toFloat()

            val prefs = getSharedPreferences("BatteryPrefs", Context.MODE_PRIVATE)
            val targetPct = prefs.getInt("threshold", 80)
            val notifyAbove = prefs.getBoolean("notify_above", true)

            val shouldTrigger = if (notifyAbove) {
                batteryPct >= targetPct
            } else {
                batteryPct <= targetPct
            }

            if (shouldTrigger && !hasNotified) {
                sendThresholdNotification(batteryPct.toInt(), targetPct, notifyAbove)
                hasNotified = true
            } else if (!shouldTrigger) {
                hasNotified = false // Reset once battery moves away from threshold
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        startForeground(1, createMonitorNotification())
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(monitorChannelId, "Background Monitor", NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel(alertChannelId, "Battery Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    private fun createMonitorNotification(): Notification {
        return NotificationCompat.Builder(this, monitorChannelId)
            .setContentTitle("Battery Alert Active")
            .setContentText("Monitoring battery percentage...")
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .build()
    }

    private fun sendThresholdNotification(current: Int, target: Int, isAbove: Boolean) {
        val direction = if (isAbove) "reached or exceeded" else "dropped to or below"
        val notification = NotificationCompat.Builder(this, alertChannelId)
            .setContentTitle("Battery Threshold Hit!")
            .setContentText("Battery is at $current% ($direction $target%).")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(2, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(batteryReceiver)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
