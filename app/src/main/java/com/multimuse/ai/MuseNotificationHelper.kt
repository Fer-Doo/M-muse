package com.multimuse.ai

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat

object MuseNotificationHelper {
    const val EXTRA_ACCOUNT_ID = "extra_account_id"
    const val EXTRA_GROUP_ID = "extra_group_id"
    private const val CHANNEL_MESSAGES = "muse_incoming_messages"
    private const val CHANNEL_APPROVALS = "muse_approvals"
    private const val MAX_RELAY_HISTORY = 7

    private data class RelayTurn(val sender: String, val text: String, val timeMs: Long)

    /** Riwayat giliran per grup (di memori) untuk gaya percakapan notifikasi. */
    private val relayHistories = mutableMapOf<String, MutableList<RelayTurn>>()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Pesan Masuk Muse",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi balasan atau pesan baru dari akun Muse AI"
        }

        val approvalChannel = NotificationChannel(
            CHANNEL_APPROVALS,
            "Persetujuan Muse",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi permintaan persetujuan (Approvals) yang menunggu tindakan"
        }

        manager.createNotificationChannel(msgChannel)
        manager.createNotificationChannel(approvalChannel)
    }


    fun showBroadcast(
        context: Context,
        sender: String,
        text: String,
        broadcastId: String,
        groupName: String = ""
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        // v1.9.154: broadcast dari grup tertentu membuka ruangan grup itu.
        val groupId = if (groupName.isBlank()) null else runCatching {
            GroupRepository(context).loadGroups()
                .firstOrNull { it.name.equals(groupName, ignoreCase = true) }?.id
        }.getOrNull()
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            .apply {
                if (groupId != null) {
                    data = Uri.parse("musemulti://group/$groupId")
                    putExtra(EXTRA_GROUP_ID, groupId)
                }
            }
        val pending = PendingIntent.getActivity(
            context, ("bc_$broadcastId").hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Broadcast • $sender")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("bc_$broadcastId").hashCode(), notification)
        }
    }

    fun showIncomingMessage(
        context: Context,
        accountId: String,
        accountLabel: String,
        preview: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val contentText = preview.trim().ifEmpty { "Ada pesan baru di akun $accountLabel" }
        val pendingIntent = buildAccountPendingIntent(context, accountId, requestCodeOffset = 100)

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$accountLabel • Pesan Baru")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("msg_$accountId").hashCode(), notification)
        }
    }

    /**
     * Notifikasi satu giliran rotasi (v1.9.0): muncul seperti notifikasi chat
     * (MessagingStyle) — satu notifikasi per grup, diperbarui tiap giliran,
     * terlihat di lock screen (VISIBILITY_PUBLIC, channel HIGH). Ketuk untuk
     * membuka grup; tombol Berhenti menghentikan rotasi/otomatis.
     */
    fun showRelayTurn(
        context: Context,
        groupId: String,
        groupName: String,
        senderLabel: String,
        replyText: String
    ) = showGroupMessages(
        context = context,
        groupId = groupId,
        groupName = groupName,
        messages = listOf(senderLabel to replyText),
        showStopAction = true
    )

    /** Notifikasi chat Bridge baru di grup (v1.9.94), tanpa tombol Berhenti. */
    fun showBridgeMessages(
        context: Context,
        groupId: String,
        groupName: String,
        messages: List<Pair<String, String>>
    ) = showGroupMessages(
        context = context,
        groupId = groupId,
        groupName = groupName,
        messages = messages,
        showStopAction = false
    )

    private fun showGroupMessages(
        context: Context,
        groupId: String,
        groupName: String,
        messages: List<Pair<String, String>>,
        showStopAction: Boolean
    ) {
        if (messages.isEmpty() || !canPostNotifications(context)) return
        ensureChannels(context)

        val history = relayHistories.getOrPut(groupId) { mutableListOf() }
        messages.forEach { (senderLabel, replyText) ->
            val text = replyText.trim().take(800).ifEmpty { "mengirim chat di grup $groupName" }
            history.add(RelayTurn(senderLabel, text, System.currentTimeMillis()))
        }
        while (history.size > MAX_RELAY_HISTORY) history.removeAt(0)

        // JANGAN pakai .apply { } di sini: NotificationCompat.Style punya
        // metode Java apply(NotificationBuilderWithBuilderAccessor) yang
        // menabrak scope function apply() Kotlin (build 1.9.0 gagal karena ini).
        val style = NotificationCompat.MessagingStyle(
            Person.Builder().setName("Kamu").build()
        )
        style.setConversationTitle("$groupName")
        style.setGroupConversation(true)
        history.forEach { turn ->
            style.addMessage(
                NotificationCompat.MessagingStyle.Message(
                    turn.text,
                    turn.timeMs,
                    Person.Builder().setName(turn.sender).build()
                )
            )
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Data unik per grup: PendingIntent tidak tertukar antar grup
            // (extras tidak ikut membedakan identitas PendingIntent).
            data = Uri.parse("musemulti://group/$groupId")
            putExtra(EXTRA_GROUP_ID, groupId)
        }
        val openPending = PendingIntent.getActivity(
            context, groupId.hashCode(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getBroadcast(
            context, ("stop_all_$groupId").hashCode(),
            Intent(AutoRelayService.ACTION_STOP_ALL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .apply {
                if (showStopAction) addAction(0, "Berhenti", stopPending)
            }
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("relay_$groupId").hashCode(), notification)
        }
    }

    /** Hapus notifikasi obrolan grup saat rotasi/otomatis berakhir. */
    fun cancelRelayNotification(context: Context, groupId: String) {
        relayHistories.remove(groupId)
        runCatching {
            NotificationManagerCompat.from(context).cancel(("relay_$groupId").hashCode())
        }
    }

    fun showApprovalAlert(
        context: Context,
        accountId: String,
        accountLabel: String,
        count: Int
    ) {
        if (count <= 0 || !canPostNotifications(context)) return
        ensureChannels(context)

        val contentText = "$count permintaan persetujuan menunggu di $accountLabel"
        val pendingIntent = buildAccountPendingIntent(context, accountId, requestCodeOffset = 200)

        val notification = NotificationCompat.Builder(context, CHANNEL_APPROVALS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$accountLabel • Approval Dibutuhkan")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(("appr_$accountId").hashCode(), notification)
        }
    }

    private fun buildAccountPendingIntent(
        context: Context,
        accountId: String,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ACCOUNT_ID, accountId)
        }
        return PendingIntent.getActivity(
            context,
            accountId.hashCode() + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
