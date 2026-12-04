package com.example.timer

import android.app.AlarmManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

const val MEDICATION_CHANNEL_ID = "medication_reminders_v2"
const val MEDICATION_FALLBACK_CHANNEL_ID = "medication_reminders_fallback"
const val ALERT_SERVICE_CHANNEL_ID = "medication_alert_audio_v2"
const val ACTION_MEDICATION_TAKEN = "com.example.timer.ACTION_MEDICATION_TAKEN"
const val ACTION_DISMISS_MEDICATION = "com.example.timer.ACTION_DISMISS_MEDICATION"
const val EXTRA_MEDICATION_ID = "medication_id"
const val EXTRA_STOP_ALERT_SOUND = "stop_alert_sound"
private const val FOREGROUND_NOTIFICATION_BASE = 1_000_000

fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                MEDICATION_CHANNEL_ID,
                "Recordatorios de medicamentos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifica cuando es tiempo de tomar un medicamento"
                setSound(null, null)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                MEDICATION_FALLBACK_CHANNEL_ID,
                "Recordatorios de medicamentos (sonido de respaldo)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reproduce el aviso si Android no permite el sonido continuo"
                setSound(
                    Uri.parse("android.resource://${context.packageName}/${R.raw.sound}"),
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                ALERT_SERVICE_CHANNEL_ID,
                "Sonido de recordatorios",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene activo el sonido del recordatorio"
                setSound(null, null)
            }
        )
    }
}

fun scheduleMedication(context: Context, medication: Medication) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
        putExtra(EXTRA_MEDICATION_ID, medication.id)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        medication.id.toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !alarmManager.canScheduleExactAlarms()
    ) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            medication.nextMillis,
            pendingIntent
        )
    } else {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            medication.nextMillis,
            pendingIntent
        )
    }
}

fun cancelMedication(context: Context, medicationId: Long) {
    val intent = Intent(context, MedicationAlarmReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        medicationId.toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
}

private fun alarmSoundServiceIntent(context: Context, medicationId: Long) =
    Intent(context, MedicationAlertService::class.java).apply {
        putExtra(EXTRA_MEDICATION_ID, medicationId)
    }

private fun startAlarmSound(context: Context, medicationId: Long): Boolean {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !alarmManager.canScheduleExactAlarms()
    ) {
        Log.w(
            "MedicationAlarm",
            "Exact alarm access is disabled; using the notification sound instead of looping audio."
        )
        return false
    }

    return try {
        ContextCompat.startForegroundService(
            context,
            alarmSoundServiceIntent(context, medicationId)
        )
        true
    } catch (exception: ForegroundServiceStartNotAllowedException) {
        Log.w(
            "MedicationAlarm",
            "Android denied the background audio service; using the notification sound.",
            exception
        )
        false
    }
}

private fun stopAlarmSound(context: Context, medicationId: Long) {
    context.stopService(alarmSoundServiceIntent(context, medicationId))
}

private fun createDismissPendingIntent(context: Context, medicationId: Long): PendingIntent {
    val intent = Intent(context, MedicationDismissReceiver::class.java).apply {
        action = ACTION_DISMISS_MEDICATION
        putExtra(EXTRA_MEDICATION_ID, medicationId)
    }
    return PendingIntent.getBroadcast(
        context,
        (medicationId + 200_000).toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

class MedicationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, -1)
        if (medicationId < 0) return

        val medication = MedicationDatabase(context).findById(medicationId) ?: return
        val userName = MedicationDatabase(context).getPreferences()?.name

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_STOP_ALERT_SOUND, true)
            putExtra(EXTRA_MEDICATION_ID, medicationId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            medicationId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val takenIntent = Intent(context, MedicationTakenReceiver::class.java).apply {
            action = ACTION_MEDICATION_TAKEN
            putExtra(EXTRA_MEDICATION_ID, medicationId)
        }
        val takenPendingIntent = PendingIntent.getBroadcast(
            context,
            (medicationId + 100_000).toInt(),
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val loopStarted = startAlarmSound(context, medicationId)
        val notificationChannel =
            if (loopStarted) MEDICATION_CHANNEL_ID else MEDICATION_FALLBACK_CHANNEL_ID
        val notification = NotificationCompat.Builder(context, notificationChannel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(
                if (userName.isNullOrBlank()) {
                    "Es hora de tomar su medicamento"
                } else {
                    "$userName, es hora de tomar su medicamento"
                }
            )
            .setContentText("${medication.name} - Dosis: ${medication.dose}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openPendingIntent)
            .setFullScreenIntent(openPendingIntent, true)
            .setDeleteIntent(createDismissPendingIntent(context, medicationId))
            .addAction(
                android.R.drawable.ic_menu_revert,
                "Ya lo tomé",
                takenPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Descartar",
                createDismissPendingIntent(context, medicationId)
            )
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(medicationId.toInt(), notification)
    }
}

class MedicationAlertService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var medicationId: Long = -1

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        medicationId = intent?.getLongExtra(EXTRA_MEDICATION_ID, -1) ?: -1
        if (medicationId < 0) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val foregroundId = FOREGROUND_NOTIFICATION_BASE + medicationId.toInt()
        val serviceNotification = NotificationCompat.Builder(this, ALERT_SERVICE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Recordatorio de medicamento activo")
            .setContentText("El sonido se repetirá hasta que respondas.")
            .setOngoing(true)
            .build()
        startForeground(foregroundId, serviceNotification)

        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer.create(this, R.raw.sound).apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                start()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mediaPlayer?.run {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        if (medicationId >= 0) {
            NotificationManagerCompat.from(this)
                .cancel(FOREGROUND_NOTIFICATION_BASE + medicationId.toInt())
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class MedicationDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, -1)
        if (medicationId < 0) return
        stopAlarmSound(context, medicationId)
        NotificationManagerCompat.from(context).cancel(medicationId.toInt())
    }
}

class MedicationTakenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MEDICATION_TAKEN) return
        val medicationId = intent.getLongExtra(EXTRA_MEDICATION_ID, -1)
        if (medicationId < 0) return

        val database = MedicationDatabase(context)
        val medication = database.findById(medicationId) ?: return
        val nextMillis = if (medication.daily) {
            val timeParts = medication.timeText?.split(":")
            val hour = timeParts?.getOrNull(0)?.toIntOrNull()
            val minute = timeParts?.getOrNull(1)?.toIntOrNull()
            if (hour == null || minute == null) {
                System.currentTimeMillis() + 24 * 60 * 60 * 1000L
            } else {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        } else {
            System.currentTimeMillis() +
                (medication.frequencyHours ?: 24) * 60 * 60 * 1000L
        }

        database.updateNextMillis(medicationId, nextMillis)
        scheduleMedication(context, medication.copy(nextMillis = nextMillis))
        stopAlarmSound(context, medicationId)
        NotificationManagerCompat.from(context).cancel(medicationId.toInt())
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        createNotificationChannel(context)
        val database = MedicationDatabase(context)
        database.getAll().forEach { medication ->
            val nextMillis = if (medication.nextMillis > System.currentTimeMillis()) {
                medication.nextMillis
            } else if (medication.daily) {
                val timeParts = medication.timeText?.split(":")
                val hour = timeParts?.getOrNull(0)?.toIntOrNull()
                val minute = timeParts?.getOrNull(1)?.toIntOrNull()
                if (hour == null || minute == null) {
                    System.currentTimeMillis() + 24 * 60 * 60 * 1000L
                } else {
                    Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
            } else {
                System.currentTimeMillis() +
                    (medication.frequencyHours ?: 24) * 60 * 60 * 1000L
            }
            database.updateNextMillis(medication.id, nextMillis)
            scheduleMedication(context, medication.copy(nextMillis = nextMillis))
        }
    }
}
