package com.example.batteryalert

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var isMonitoring = false

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) startMonitorService()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("BatteryPrefs", Context.MODE_PRIVATE)
        val tvThreshold = findViewById<TextView>(R.id.tvThreshold)
        val seekBar = findViewById<SeekBar>(R.id.seekBar)
        val switchMode = findViewById<Switch>(R.id.switchMode)
        val btnToggle = findViewById<Button>(R.id.btnToggleService)

        val savedPct = prefs.getInt("threshold", 80)
        seekBar.progress = savedPct
        tvThreshold.text = "Notify at: $savedPct%"
        switchMode.isChecked = prefs.getBoolean("notify_above", true)

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val safeProgress = progress.coerceAtLeast(1)
                tvThreshold.text = "Notify at: $safeProgress%"
                prefs.edit().putInt("threshold", safeProgress).apply()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        switchMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notify_above", isChecked).apply()
        }

        btnToggle.setOnClickListener {
            if (!isMonitoring) {
                checkPermissionAndStart()
                btnToggle.text = "Stop Monitoring"
                isMonitoring = true
            } else {
                stopService(Intent(this, BatteryMonitorService::class.java))
                btnToggle.text = "Start Monitoring"
                isMonitoring = false
            }
        }
    }

    private fun checkPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                startMonitorService()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            startMonitorService()
        }
    }

    private fun startMonitorService() {
        val intent = Intent(this, BatteryMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
