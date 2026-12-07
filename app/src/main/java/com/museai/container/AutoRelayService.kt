package com.museai.container

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Layanan latar untuk Mode Otomatis: menjaga proses tetap hidup selama akun
 * anggota saling membalas, menampilkan notifikasi status (nama grup + giliran
 * terpakai) dengan tombol "Berhenti".
 *
 * Loop estafetnya sendiri tetap berjalan di coroutine MainActivity (bukan di
 * service): bila pengguna menggeser aplikasi dari recent-apps, proses mati dan
 * Mode Otomatis ikut berhenti. Service ini hanya penanda status + pengingat
 * hidup, bukan mesin estafet yang mandiri penuh.
 */
class AutoRelayService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, ACTION_UPDATE -> {
                val groupName = intent.getStringExtra(EXTRA_GROUP_NAME) ?: "Grup"
                val turns = intent.getIntExtra(EXTRA_TURNS, 0)
                val maxTurns = intent.getIntExtra(EXTRA_MAX_TURNS, 50)
                val notification = buildNotification(groupName, turns, maxTurns)
                if (intent.action == ACTION_START) {
                    startForeground(NOTIF_ID, notification)
                } else {
                    val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
                    manager?.notify(NOTIF_ID, notification)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mode Otomatis",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Status Mode Otomatis: akun anggota grup saling membalas di latar belakang"
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(groupName: String, turns: Int, maxTurns: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getBroadcast(
            this, 0, Intent(ACTION_STOP_AUTO),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🤖 Mode Otomatis • $groupName")
            .setContentText("Giliran $turns dari maks $maxTurns • akun anggota saling membalas")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(0, "Berhenti", stopPending)
            .build()
    }

    companion object {
        /** Broadcast yang dikirim tombol "Berhenti" di notifikasi; ditangkap MainActivity. */
        const val ACTION_STOP_AUTO = "com.museai.container.ACTION_STOP_AUTO"

        private const val ACTION_START = "com.museai.container.AUTO_START"
        private const val ACTION_UPDATE = "com.museai.container.AUTO_UPDATE"
        private const val CHANNEL_ID = "auto_relay"
        private const val NOTIF_ID = 9101
        private const val EXTRA_GROUP_NAME = "group_name"
        private const val EXTRA_TURNS = "turns"
        private const val EXTRA_MAX_TURNS = "max_turns"

        fun start(context: Context, groupName: String, turns: Int, maxTurns: Int) {
            val intent = Intent(context, AutoRelayService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_GROUP_NAME, groupName)
                putExtra(EXTRA_TURNS, turns)
                putExtra(EXTRA_MAX_TURNS, maxTurns)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateProgress(context: Context, groupName: String, turns: Int, maxTurns: Int) {
            val intent = Intent(context, AutoRelayService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_GROUP_NAME, groupName)
                putExtra(EXTRA_TURNS, turns)
                putExtra(EXTRA_MAX_TURNS, maxTurns)
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AutoRelayService::class.java))
            }
        }
    }
}
