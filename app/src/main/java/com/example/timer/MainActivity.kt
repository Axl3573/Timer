package com.example.timer

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.timer.ui.WindowHandler

class MainActivity : ComponentActivity() {
    private lateinit var database: MedicationDatabase

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            requestExactAlarmPermission()
        }

    private val exactAlarmPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            scheduleAllMedicationAlarms()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        stopAlertSoundFromIntent(intent)
        database = MedicationDatabase(this)
        createNotificationChannel(this)
        requestNotificationPermission()

        setContent { WindowHandler(database) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        stopAlertSoundFromIntent(intent)
    }

    private fun stopAlertSoundFromIntent(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_STOP_ALERT_SOUND, false)) {
            val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, -1)
            if (medicationId >= 0) {
                stopService(
                    Intent(this, MedicationAlertService::class.java)
                        .putExtra(EXTRA_MEDICATION_ID, medicationId)
                )
            }
            intent.removeExtra(EXTRA_STOP_ALERT_SOUND)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestExactAlarmPermission()
        }
    }

    private fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            if (!alarmManager.canScheduleExactAlarms()) {
                exactAlarmPermissionLauncher.launch(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:$packageName")
                    )
                )
                return
            }
        }
        scheduleAllMedicationAlarms()
    }

    private fun scheduleAllMedicationAlarms() {
        if (::database.isInitialized) {
            database.getAll().forEach { scheduleMedication(this, it) }
        }
    }
}
