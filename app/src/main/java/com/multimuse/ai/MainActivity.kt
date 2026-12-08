package com.multimuse.ai

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.Display
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.multimuse.ai.ui.MuseColors
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.multimuse.ai.ui.AccountFilter
import com.multimuse.ai.ui.AccountStatus
import com.multimuse.ai.ui.AccountSwitcherScreen
import com.multimuse.ai.ui.AddAccountSheet
import com.multimuse.ai.ui.DailyActivityPoint
import com.multimuse.ai.ui.GroupAttachment
import com.multimuse.ai.ui.HomeTab
import com.multimuse.ai.ui.LocalGroup
import com.multimuse.ai.ui.LocalGroupMessage
import com.multimuse.ai.ui.HomeTelemetry
import com.multimuse.ai.ui.MuseAccount
import com.multimuse.ai.ui.MuseUsageQuota
import com.multimuse.ai.ui.MuseVaultTheme
import com.multimuse.ai.ui.PillState
import com.multimuse.ai.ui.ThemeState
import com.multimuse.ai.ui.WebViewWorkspaceScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val FILE_PROVIDER_AUTHORITY = "com.multimuse.ai.fileprovider"
private const val MAX_ATTACHMENT_BYTES = 50L * 1024L * 1024L

class MainActivity : ComponentActivity() {
    private lateinit var accountRepository: AccountRepository
    private lateinit var groupRepository: GroupRepository
    private lateinit var telemetryCollector: TelemetryCollector
    private val webViewManager = MuseWebViewManager()

    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@registerForActivityResult

        val data = result.data
        val uris = parseFileChooserResult(result.resultCode, data)
        callback.onReceiveValue(uris)
    }

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { handlePickedAttachment(it) } }

    private val videoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { handlePickedAttachment(it) } }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { handlePickedAttachment(it) } }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(this, "Izin kamera dibutuhkan untuk foto.", Toast.LENGTH_SHORT).show()
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (ok && file != null && file.exists()) {
            pendingGroupAttachment = GroupAttachment(
                uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, file),
                name = file.name.substringAfter("_", file.name),
                mime = "image/jpeg",
                size = file.length()
            )
        }
    }

    private var accounts by mutableStateOf<List<MuseAccount>>(emptyList())
    private var groups by mutableStateOf<List<LocalGroup>>(emptyList())
    private var groupMessages by mutableStateOf<List<LocalGroupMessage>>(emptyList())
    private var selectedHomeTab by mutableStateOf(HomeTab.ACCOUNTS)
    private var selectedFilter by mutableStateOf(AccountFilter.ALL)
    private var activeAccountId by mutableStateOf<String?>(null)
    private var showAddSheet by mutableStateOf(false)
    private var telemetry by mutableStateOf(HomeTelemetry())
    private var dailyActivity by mutableStateOf<List<DailyActivityPoint>>(emptyList())
    private var cookieAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var warmAccountIds by mutableStateOf<Set<String>>(emptySet())
    private var webViewRenderEpoch by mutableIntStateOf(0)
    private var sessionStartElapsedMs: Long = 0L

    // --- Rotasi grup (akun saling membalas lewat sesi muse.ai masing-masing) ---
    private var relayJob: Job? = null
    private var relayStopRequested = false
    private var relayRunningGroupId by mutableStateOf<String?>(null)
    private var relayStatusText by mutableStateOf("")
    private var relayStageAccountId by mutableStateOf<String?>(null)

    // --- Mode Otomatis (akun anggota terus saling membalas sendiri, riset) ---
    private var autoJob: Job? = null
    private var autoRunningGroupId by mutableStateOf<String?>(null)
    private var autoTurnsUsed: Int = 0
    private var autoMaxTurns: Int = 50
    private val stopAutoReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AutoRelayService.ACTION_STOP_AUTO -> stopAutoMode()
                AutoRelayService.ACTION_STOP_RELAY -> stopRelay()
                AutoRelayService.ACTION_STOP_ALL -> {
                    stopRelay()
                    stopAutoMode()
                }
            }
        }
    }

    // --- Lampiran grup (foto/video/file, dua arah) ---
    private var pendingGroupAttachment by mutableStateOf<GroupAttachment?>(null)
    private var relayPendingAttachmentUri: Uri? = null
    @Volatile
    private var relayAttachmentDelivered = false
    private var pendingCameraFile: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // v1.9.52: terapkan tema tersimpan sebelum UI pertama digambar.
        ThemeState.loadAndApply(this)
        // v1.9.65: terapkan warna pil tersimpan (ikut tema / pilihan Yagi).
        PillState.loadAndApply(this)

        enableHighRefreshRate()
        configureSystemBars(isHome = true)

        accountRepository = AccountRepository(this)
        groupRepository = GroupRepository(this)
        RelayLog.init(this)
        groups = groupRepository.loadGroups()
        groupMessages = groupRepository.loadMessages()
        // v1.9.36: hapus gelembung info "Grup dibuat/diubah" yang
        // sudah tersimpan (Yagi: "Ini APUS") — gelembung sistem lain
        // (Rotasi dimulai/selesai, Mode Otomatis) tetap dipertahankan.
        val purgedMessages = groupMessages.filterNot {
            it.senderId == "system" &&
                (it.text.startsWith("Grup dibuat") || it.text.startsWith("Grup diubah"))
        }
        if (purgedMessages.size != groupMessages.size) {
            groupMessages = purgedMessages
            groupRepository.saveMessages(purgedMessages)
            groups.forEach { saveTranscriptFile(it) }
        }
        telemetryCollector = TelemetryCollector(this)
        accounts = accountRepository.loadAccounts()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        MuseNotificationHelper.ensureChannels(this)
        requestNotificationPermissionIfNeeded()
        handleNotificationIntent(intent)
        ContextCompat.registerReceiver(
            this,
            stopAutoReceiver,
            IntentFilter().apply {
                addAction(AutoRelayService.ACTION_STOP_AUTO)
                addAction(AutoRelayService.ACTION_STOP_RELAY)
                addAction(AutoRelayService.ACTION_STOP_ALL)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        if (!webViewManager.isMultiProfileSupported) {
            Toast.makeText(
                this,
                "WebView perangkat tidak mendukung Multi-Profile terisolasi.",
                Toast.LENGTH_LONG
            ).show()
        }

        setContent {
            MuseVaultTheme {
                val activeAccount = accounts.firstOrNull { it.id == activeAccountId }

                // v1.9.77: warna bar sistem ikut tema — CanvasBg
                // berubah tiap ganti tema, jadi terapkan ulang.
                LaunchedEffect(MuseColors.CanvasBg) {
                    configureSystemBars(isHome = activeAccountId == null)
                }

                LaunchedEffect(activeAccountId, selectedHomeTab) {
                    configureSystemBars(isHome = activeAccountId == null)
                    if (activeAccountId == null) {
                        val isTelemetryTab = selectedHomeTab != HomeTab.ACCOUNTS
                        refreshTelemetry(probeNetwork = telemetry.museOnline == null, checkCookies = true)
                        if (isTelemetryTab) {
                            while (activeAccountId == null && selectedHomeTab != HomeTab.ACCOUNTS) {
                                delay(5000L)
                                refreshTelemetry(probeNetwork = false, checkCookies = false)
                            }
                        }
                    }
                }

                if (activeAccount == null) {
                    AccountSwitcherScreen(
                        accounts = accounts,
                        groups = groups,
                        groupMessages = groupMessages,
                        selectedHomeTab = selectedHomeTab,
                        selectedFilter = selectedFilter,
                        telemetry = telemetry,
                        dailyActivity = dailyActivity,
                        warmAccountIds = warmAccountIds,
                        cookieAccountIds = cookieAccountIds,
                        onHomeTabSelected = { selectedHomeTab = it },
                        onFilterSelected = { selectedFilter = it },
                        onRefreshTelemetry = { refreshTelemetry(probeNetwork = true, checkCookies = true) },
                        onOpenAccount = { target -> openAccount(target) },
                        onAddAccountClick = { showAddSheet = true },
                        onRenameAccount = { target, newLabel -> renameAccount(target, newLabel) },
                        onResetSession = { target -> resetAccountSession(target) },
                        onDeleteAccount = { target -> deleteAccount(target) },
                        onReorderAccounts = { ordered -> reorderAccounts(ordered) },
                        onCloseWarmTab = { target -> closeWarmTab(target) },
                        onCloseAllWarmTabs = { closeAllWarmTabs() },
                        onCreateGroup = { name, memberIds -> createGroup(name, memberIds) },
                        onDeleteGroup = { target -> deleteGroup(target) },
                        onToggleGroupPin = { target -> toggleGroupPin(target) },
                        onUpdateGroup = { target, name, memberIds ->
                            updateGroup(target, name, memberIds)
                        },
                        onSendGroupMessage = { target, text, attachment, replyTo ->
                            sendGroupMessage(target, text, attachment, replyTo)
                        },
                        pendingGroupAttachment = pendingGroupAttachment,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickVideo = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onPickFile = { filePickerLauncher.launch("*/*") },
                        onTakePhoto = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onClearPendingAttachment = { pendingGroupAttachment = null },
                        onOpenAttachment = { uriString -> openAttachment(uriString) },
                        relayRunningGroupId = relayRunningGroupId,
                        relayStatusText = relayStatusText,
                        relayStageAccountId = relayStageAccountId,
                        onToggleGroupRelay = { target, enabled, rounds ->
                            setGroupRelay(target, enabled, rounds)
                        },
                        onSetQaMode = { target, enabled ->
                            setGroupQaMode(target, enabled)
                        },
                        onStopRelay = { stopRelay() },
                        autoRunningGroupId = autoRunningGroupId,
                        onSetAutoSettings = { target, maxTurns, delaySec ->
                            setAutoSettings(target, maxTurns, delaySec)
                        },
                        onStartAutoMode = { target -> startAutoMode(target) },
                        onStopAutoMode = { stopAutoMode() },
                        onWakeAllMembers = { target -> wakeAllMembers(target) },
                        onDownloadGroupTranscript = { target -> downloadGroupTranscript(target) },
                        onShareGroupTranscript = { target ->
                            shareText("Log percakapan grup ${target.name}", buildTranscript(target))
                        },
                        onDownloadTechLog = { downloadTechLog() },
                        onShareTechLog = {
                            shareText(
                                "Log rotasi Muse Multi",
                                RelayLog.fullText().ifBlank { "(log rotasi masih kosong)" }
                            )
                        }
                    )

                    if (showAddSheet) {
                        AddAccountSheet(
                            suggestedLabel = accountRepository.nextSuggestedLabel(accounts),
                            onDismiss = { showAddSheet = false },
                            onCreateAndOpen = { label, accentId ->
                                showAddSheet = false
                                createAndOpenAccount(label, accentId)
                            }
                        )
                    }
                } else {
                    WebViewWorkspaceScreen(
                        activeAccount = activeAccount,
                        allAccounts = accounts,
                        renderEpoch = webViewRenderEpoch,
                        webViewFactory = { context, account, onProgressChanged ->
                            registerAccountEventCallbacks(account)
                            webViewManager.getOrCreateWebView(
                                context = context,
                                account = account,
                                onProgressChanged = onProgressChanged,
                                onUsageCaptured = { captured, isManual ->
                                    handleUsageCaptured(account.id, captured, showToast = isManual)
                                },
                                onUsageSyncFailed = {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Pastikan akun sudah login di muse.ai untuk sync kuota.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onRendererGone = {
                                    warmAccountIds = webViewManager.warmAccountIds
                                    if (activeAccountId == account.id) {
                                        webViewRenderEpoch++
                                    }
                                },
                                onShowFileChooser = ::launchFileChooser
                            ).also {
                                warmAccountIds = webViewManager.warmAccountIds
                            }
                        },
                        onBackToAccounts = { returnToHome() },
                        onSwitchAccount = { nextAccount -> openAccount(nextAccount) },
                        onSyncUsage = { webView ->
                            webViewManager.scanUsageNow(webView)
                        },
                        onWebAction = { testId ->
                            webViewManager.triggerWebAction(activeAccount.id, testId)
                        }
                    )
                }

                // Panggung rotasi permanen (v1.7.0) — hidup selama Activity,
                // di luar pergantian tab/layar, supaya giliran tidak mati
                // saat layar grup ditinggal.
                RelayStageHost(
                    stageAccountId = relayStageAccountId,
                    accounts = accounts
                )
            }
        }

        // v1.6.7: panaskan sesi anggota grup di latar supaya rotasi tidak
        // mulai dari nol tiap giliran (lihat warmGroupSessions).
        warmGroupSessions()
    }

    override fun onResume() {
        super.onResume()
        GroupChatNavigation.appInForeground = true
        val currentId = activeAccountId
        if (currentId != null) {
            if (sessionStartElapsedMs == 0L) {
                sessionStartElapsedMs = SystemClock.elapsedRealtime()
            }
            webViewManager.resumeActiveWebView(currentId)
        } else {
            refreshTelemetry(probeNetwork = false, checkCookies = true)
        }
    }

    override fun onPause() {
        GroupChatNavigation.appInForeground = false
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        // v1.9.45: saat rotasi/otomatis berjalan, JANGAN pause WebView sama
        // sekali — Yagi: lari tidak jalan di latar belakang. v1.7.0 hanya
        // mengecualikan giliran yang sedang jalan, tapi WebView anggota
        // berikutnya ikut ter-pause; begitu gilirannya tiba halamannya beku
        // dan balasan tidak mengalir. Saat tidak ada lari, pause seperti
        // biasa (hemat baterai).
        if (relayJob?.isActive != true && autoJob?.isActive != true) {
            webViewManager.pauseAllWebViews()
        }
        super.onPause()
    }

    private fun refreshTelemetry(probeNetwork: Boolean, checkCookies: Boolean = true) {
        lifecycleScope.launch {
            warmAccountIds = webViewManager.warmAccountIds
            val detectedCookies = if (checkCookies) {
                webViewManager.accountsWithCookies(accounts.map { it.id }).also {
                    cookieAccountIds = it
                }
            } else {
                cookieAccountIds
            }
            if (checkCookies) {
                dailyActivity = accountRepository.loadRecentDailyActivity()
            }

            val snapshot = withContext(Dispatchers.IO) {
                telemetryCollector.collectLocalSnapshot(
                    multiProfileSupported = webViewManager.isMultiProfileSupported,
                    warmWebViewCount = webViewManager.warmCount,
                    cookieProfileCount = detectedCookies.size,
                    previous = telemetry
                )
            }
            telemetry = if (probeNetwork) snapshot.copy(isProbing = true) else snapshot

            if (probeNetwork) {
                telemetry = telemetryCollector.probeMuseEndpoint(telemetry)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun enableHighRefreshRate() {
        runCatching {
            val currentDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: windowManager.defaultDisplay
            } else {
                windowManager.defaultDisplay
            } ?: return

            val currentMode = currentDisplay.mode ?: return
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            if (bestMode.modeId != currentMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars(isHome: Boolean) {
        if (isHome) {
            // v1.9.81: bar sistem transparan + edge-to-edge — background
            // (canvas + motif) mengalir sampai tepi layar, jadi bar atas/
            // bawah tidak lagi keliatan seperti strip terpotong. Semua
            // tab home sudah pakai statusBarsPadding/navigationBarsPadding,
            // jadi konten tetap di bawah bar sistem.
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = true
            }
        } else {
            WindowCompat.setDecorFitsSystemWindows(window, true)
            val obsidian = 0xFF060A07.toInt()
            window.statusBarColor = obsidian
            window.navigationBarColor = obsidian
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    private fun createGroup(name: String, memberIds: List<String>) {
        val group = LocalGroup(
            id = groupRepository.newGroupId(),
            name = name.trim(),
            memberIds = memberIds,
            createdAtEpochMs = System.currentTimeMillis()
        )
        groups = groups + group
        groupRepository.saveGroups(groups)
        // v1.9.36: gelembung info "Grup dibuat • Anggota: ..." +
        // penjelasan rotasi dihapus (Yagi: "Ini APUS") — tidak lagi
        // dibuat saat grup baru dibuat.
    }

    private fun toggleGroupPin(group: LocalGroup) {
        groups = groups.map {
            if (it.id == group.id) it.copy(pinned = !it.pinned) else it
        }
        groupRepository.saveGroups(groups)
    }

    private fun updateGroup(group: LocalGroup, name: String, memberIds: List<String>) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || memberIds.isEmpty()) return
        groups = groups.map {
            if (it.id == group.id) it.copy(name = trimmed, memberIds = memberIds) else it
        }
        groupRepository.saveGroups(groups)
        // v1.9.36: gelembung info "Grup diubah • Nama: ... • Anggota: ..."
        // dihapus (Yagi: "Ini APUS") — tidak lagi dibuat saat grup diedit.
    }

    private fun deleteGroup(group: LocalGroup) {
        if (autoRunningGroupId == group.id) {
            relayStopRequested = true
            autoJob?.cancel()
            autoRunningGroupId = null
            if (relayJob?.isActive != true) {
                AutoRelayService.stop(this)
            }
        }
        groups = groups.filterNot { it.id == group.id }
        groupRepository.saveGroups(groups)
        groupMessages = groupMessages.filterNot { it.groupId == group.id }
        groupRepository.saveMessages(groupMessages)
    }

    private fun sendGroupMessage(
        group: LocalGroup,
        text: String,
        attachment: GroupAttachment? = null,
        replyTo: LocalGroupMessage? = null
    ) {
        val clean = text.trim()
        if (clean.isBlank() && attachment == null) return
        appendGroupMessage(
            group, "Kamu", clean, attachment = attachment,
            replyToLabel = replyTo?.senderLabel, replyToText = replyTo?.text
        )
        pendingGroupAttachment = null
        if (group.relayEnabled && relayJob?.isActive != true) {
            val quotePrefix = replyTo?.let {
                "[membalas ${it.senderLabel}: ${it.text.take(200)}] "
            } ?: ""
            val triggerText = if (attachment != null) {
                (if (clean.isEmpty()) "" else "$clean\n") + "[lampiran: ${attachment.name}]"
            } else clean
            startRelay(group, quotePrefix + triggerText, attachment?.uri)
        }
    }

    private fun appendGroupMessage(
        group: LocalGroup,
        senderLabel: String,
        text: String,
        senderId: String = when (senderLabel) {
            "Kamu" -> "user"
            "Sistem" -> "system"
            else -> "user"
        },
        attachment: GroupAttachment? = null,
        replyToLabel: String? = null,
        replyToText: String? = null
    ) {
        if (text.isBlank() && attachment == null) return
        val message = LocalGroupMessage(
            id = groupRepository.newMessageId(),
            groupId = group.id,
            senderLabel = senderLabel,
            text = text,
            epochMs = System.currentTimeMillis(),
            senderId = senderId,
            attachmentUri = attachment?.uri?.toString(),
            attachmentName = attachment?.name,
            attachmentMime = attachment?.mime,
            attachmentSize = attachment?.size ?: 0L,
            replyToLabel = replyToLabel,
            replyToText = replyToText
        )
        groupMessages = groupMessages + message
        groupRepository.saveMessages(groupMessages)
        saveTranscriptFile(group)
    }

    // ------------------------------------------------------------------
    // log.txt: transkrip percakapan grup yang selalu terbarui otomatis.
    // ------------------------------------------------------------------

    private fun buildTranscript(group: LocalGroup): String {
        val msgs = groupMessages.filter { it.groupId == group.id }
        val memberNames = accounts.filter { it.id in group.memberIds }
            .joinToString(", ") { it.label }
            .ifBlank { "-" }
        val timeFmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale("id", "ID"))
        val dateFmt = java.text.SimpleDateFormat(
            "dd MMM yyyy, HH:mm", java.util.Locale("id", "ID")
        )
        return buildString {
            appendLine("Log Percakapan Grup \"${group.name}\"")
            appendLine("Muse Multi • diperbarui ${dateFmt.format(java.util.Date())}")
            appendLine("Anggota: $memberNames")
            appendLine("============================================================")
            appendLine()
            msgs.forEach { msg ->
                appendLine("[${timeFmt.format(java.util.Date(msg.epochMs))}] ${msg.senderLabel}:")
                if (msg.replyToLabel != null && msg.replyToText != null) {
                    appendLine("(membalas ${msg.replyToLabel}: ${msg.replyToText.take(200)})")
                }
                appendLine(msg.text)
                if (msg.attachmentName != null) {
                    appendLine("[lampiran: ${msg.attachmentName}]")
                }
                appendLine()
            }
            appendLine("============================================================")
            appendLine("Akhir log • ${msgs.size} pesan")
        }
    }

    private fun saveTranscriptFile(group: LocalGroup) {
        runCatching {
            val dir = File(filesDir, "transcripts").apply { mkdirs() }
            File(dir, "${group.id}.txt").writeText(buildTranscript(group))
        }
    }

    private fun transcriptFileName(group: LocalGroup): String {
        val safe = group.name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "grup" }
        return "log-$safe.txt"
    }

    private fun saveTextToDownloads(fileName: String, text: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                ) ?: error("URI unduhan null")
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray())
                } ?: error("stream unduhan null")
            } else {
                @Suppress("DEPRECATION")
                val dir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                File(dir, fileName).writeText(text)
            }
            true
        }.getOrDefault(false)
    }

    private fun shareText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, subject))
    }

    private fun downloadGroupTranscript(group: LocalGroup) {
        val fileName = transcriptFileName(group)
        val ok = saveTextToDownloads(fileName, buildTranscript(group))
        Toast.makeText(
            this,
            if (ok) "Log tersimpan: Unduhan/$fileName" else "Gagal menyimpan log",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun downloadTechLog() {
        val fileName = "log-teknis-rotasi.txt"
        val text = RelayLog.fullText().ifBlank { "(log rotasi masih kosong)" }
        val ok = saveTextToDownloads(fileName, text)
        Toast.makeText(
            this,
            if (ok) "Log rotasi tersimpan: Unduhan/$fileName" else "Gagal menyimpan log rotasi",
            Toast.LENGTH_LONG
        ).show()
    }

    // ------------------------------------------------------------------
    // Lampiran grup: pilih, salin ke penyimpanan aplikasi, dan buka.
    // ------------------------------------------------------------------

    private fun queryAttachmentInfo(uri: Uri): Triple<String, String?, Long> {
        var name: String? = null
        var size = 0L
        runCatching {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "lampiran"
        return Triple(
            name?.ifBlank { fallback } ?: fallback,
            contentResolver.getType(uri),
            size
        )
    }

    private fun copyAttachmentToStorage(sourceUri: Uri, displayName: String): File? {
        return runCatching {
            val dir = File(filesDir, "group_attachments").apply { mkdirs() }
            val safe = displayName.replace(Regex("[^a-zA-Z0-9._-]+"), "_").take(100)
            val dest = File(dir, UUID.randomUUID().toString().take(8) + "_$safe")
            contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    var copied = 0L
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > MAX_ATTACHMENT_BYTES) {
                            dest.delete()
                            return@runCatching null
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@runCatching null
            dest
        }.getOrNull()
    }

    private fun handlePickedAttachment(sourceUri: Uri) {
        val (name, mime, _) = queryAttachmentInfo(sourceUri)
        val copied = copyAttachmentToStorage(sourceUri, name)
        if (copied == null) {
            Toast.makeText(
                this,
                "Lampiran gagal dibaca atau terlalu besar (maks 50 MB).",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        pendingGroupAttachment = GroupAttachment(
            uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, copied),
            name = name,
            mime = mime,
            size = copied.length()
        )
    }

    private fun launchCamera() {
        val dir = File(filesDir, "group_attachments").apply { mkdirs() }
        val file = File(dir, UUID.randomUUID().toString().take(8) + "_foto.jpg")
        pendingCameraFile = file
        val uri = FileProvider.getUriForFile(this, FILE_PROVIDER_AUTHORITY, file)
        takePictureLauncher.launch(uri)
    }

    private fun openAttachment(uriString: String) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }.onFailure {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka file ini.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun registerAccountEventCallbacks(account: MuseAccount) {
        webViewManager.setAccountEventCallbacks(
            accountId = account.id,
            onIdentityDetected = { name ->
                updateAccountField(account.id) { it.copy(detectedName = name) }
            },
            onSessionStatus = { vmState, vmName, expired ->
                updateAccountField(account.id) {
                    it.copy(
                        vmState = vmState ?: it.vmState,
                        vmName = vmName ?: it.vmName,
                        sessionExpired = expired
                    )
                }
            },
            onIncomingMessage = { preview ->
                val isForegroundAccount = activeAccountId == account.id
                if (!isForegroundAccount) {
                    updateAccountField(account.id) { it.copy(unreadCount = it.unreadCount + 1) }
                    val label = accounts.firstOrNull { it.id == account.id }?.label ?: account.label
                    MuseNotificationHelper.showIncomingMessage(this@MainActivity, account.id, label, preview)
                }
            },
            onApprovalsUpdated = { count ->
                updateAccountField(account.id) { it.copy(pendingApprovalsCount = count) }
            },
            onScheduledTasksUpdated = { tasks ->
                updateAccountField(account.id) { it.copy(scheduledTasks = tasks) }
            }
        )
    }

    // ------------------------------------------------------------------
    // Rotasi grup: pesan diteruskan bergiliran ke sesi muse.ai tiap akun.
    // ------------------------------------------------------------------

    private open class RelayException(message: String) : Exception(message)

    /** v1.9.3: giliran dilewati karena akun tidak konek di muse.ai
     *  ("Tidak ada aktivitas"). Berbeda dari RelayException biasa — lari
     *  rotasi LANJUT ke anggota berikutnya, bukan berhenti total. */
    private class MemberOfflineException(message: String) : RelayException(message)

    private data class RelayTurnResult(val reply: String, val attachment: GroupAttachment? = null)

    private fun setGroupRelay(group: LocalGroup, enabled: Boolean, rounds: Int) {
        RelayLog.add("ROTASI", "mode ${if (enabled) "AKTIF" else "MATI"} untuk grup \"${group.name}\" • $rounds putaran")
        val updated = groups.map { item ->
            if (item.id == group.id) {
                item.copy(relayEnabled = enabled, relayRounds = rounds.coerceIn(1, 10))
            } else {
                item
            }
        }
        groups = updated
        groupRepository.saveGroups(updated)
        val fresh = updated.firstOrNull { it.id == group.id } ?: return
        if (enabled) {
            appendGroupMessage(fresh, "Sistem", "Rotasi aktif • ${fresh.relayRounds} putaran.")
        } else {
            appendGroupMessage(fresh, "Sistem", "Rotasi dimatikan.")
        }
    }

    /** Mode Tanya Jawab per grup (v1.8.0): disimpan, tanpa gelembung sistem
     *  — statusnya terlihat di panel pengaturan grup. */
    private fun setGroupQaMode(group: LocalGroup, enabled: Boolean) {
        RelayLog.add("ROTASI", "mode TANYA JAWAB ${if (enabled) "AKTIF" else "MATI"} untuk grup \"${group.name}\"")
        val updated = groups.map { item ->
            if (item.id == group.id) item.copy(qaMode = enabled) else item
        }
        groups = updated
        groupRepository.saveGroups(updated)
    }

    private fun stopRelay() {
        if (relayJob?.isActive == true) {
            relayStopRequested = true
            relayStatusText = "Menghentikan rotasi…"
        }
    }

    private sealed interface RelayOutcome {
        data object Completed : RelayOutcome
        data object Stopped : RelayOutcome
        data class Failed(val reason: String) : RelayOutcome
    }

    private fun startRelay(group: LocalGroup, triggerText: String, triggerAttachmentUri: Uri? = null) {
        val members = group.memberIds.mapNotNull { id -> accounts.firstOrNull { it.id == id } }
        if (members.size < 2) {
            appendGroupMessage(group, "Sistem", "Rotasi butuh minimal 2 akun anggota di grup ini.")
            return
        }
        if (autoJob?.isActive == true || autoRunningGroupId != null) {
            appendGroupMessage(group, "Sistem", "Rotasi tidak bisa dimulai saat Mode Otomatis sedang berjalan.")
            return
        }
        relayStopRequested = false
        // v1.7.0: layanan latar menjaga proses tetap hidup selama lari —
        // tanpa ini, aplikasi yang diminimize bisa dibekukan/dimatikan
        // sistem di tengah giliran (log 09:44: jeda 4,5 menit tanpa log,
        // lalu aplikasi mulai ulang 09:53).
        AutoRelayService.startRelay(this, group.name, group.relayRounds.coerceIn(1, 10))
        relayJob = lifecycleScope.launch {
            try {
                appendGroupMessage(
                    group, "Sistem",
                    "Rotasi dimulai • ${group.relayRounds.coerceIn(1, 10)} putaran • ${members.size} akun" +
                        if (group.qaMode) " • Tanya Jawab" else ""
                )
                when (val outcome = runRelayLoop(group, triggerText, triggerAttachmentUri, qaMode = group.qaMode)) {
                    RelayOutcome.Completed -> appendGroupMessage(
                        group, "Sistem",
                        "Rotasi selesai • ${group.relayRounds.coerceIn(1, 10)} putaran."
                    )
                    RelayOutcome.Stopped -> appendGroupMessage(group, "Sistem", "Rotasi dihentikan.")
                    // v1.9.17: bubble "Rotasi berhenti" dihapus atas permintaan
                    // Yagi — kegagalan tetap tercatat di log teknis, tapi tidak
                    // lagi muncul sebagai bubble di chat grup.
                    is RelayOutcome.Failed -> Unit
                }
            } finally {
                MuseNotificationHelper.cancelRelayNotification(this@MainActivity, group.id)
                if (autoJob?.isActive != true && autoRunningGroupId == null) {
                    AutoRelayService.stop(this@MainActivity)
                }
            }
        }
    }

    /**
     * Satu lari rotasi (relayRounds putaran): tiap anggota membalas bergiliran
     * lewat sesi muse.ai-nya. Dipakai rotasi manual maupun Mode Otomatis.
     * [onMemberTurn] dipanggil setiap satu giliran anggota selesai (untuk
     * menghitung cap Mode Otomatis); [statusTextFor] boleh mengganti teks
     * status tiap giliran (progres Mode Otomatis).
     */
    private suspend fun runRelayLoop(
        group: LocalGroup,
        triggerText: String,
        triggerAttachmentUri: Uri? = null,
        onMemberTurn: ((MuseAccount) -> Unit)? = null,
        statusTextFor: ((MuseAccount, Int, Int) -> String)? = null,
        /** Mode Tanya Jawab (v1.8.0): satu putaran, tiap anggota menjawab
         *  pertanyaan pemicu secara langsung. Mode Otomatis selalu false. */
        qaMode: Boolean = false
    ): RelayOutcome {
        val members = group.memberIds.mapNotNull { id -> accounts.firstOrNull { it.id == id } }
        if (members.size < 2) return RelayOutcome.Failed("butuh minimal 2 akun anggota di grup ini.")
        relayRunningGroupId = group.id
        val rounds = if (qaMode) 1 else group.relayRounds.coerceIn(1, 10)
        val transcript = mutableListOf<Pair<String, String>>()
        transcript.add("Kamu" to triggerText)
        val seenCount = HashMap<String, Int>()
        try {
            RelayLog.add(
                "ROTASI",
                "MULAI grup \"${group.name}\" • $rounds putaran" +
                    (if (qaMode) " • Tanya Jawab" else "") +
                    " • anggota: " +
                    members.joinToString(", ") { it.label } +
                    " • pemicu: \"$triggerText\""
            )
            var stopped = false
            for (round in 1..rounds) {
                if (stopped) break
                for (member in members) {
                    if (relayStopRequested) {
                        stopped = true
                        break
                    }
                    val fromIndex = seenCount[member.id] ?: 0
                    val newEntries = transcript
                        .subList(fromIndex, transcript.size)
                        .filter { it.first != member.label }
                    if (!qaMode && newEntries.isEmpty()) continue
                    relayStageAccountId = member.id
                    relayStatusText = statusTextFor?.invoke(member, round, rounds)
                        ?: "Giliran ${member.label} • putaran $round/$rounds…"
                    val prompt = if (qaMode) {
                        GroupRelay.buildQaPrompt(member.label, group.name, triggerText)
                    } else {
                        GroupRelay.buildPrompt(
                            groupName = group.name,
                            memberLabel = member.label,
                            memberNames = members.map { it.label },
                            entries = newEntries
                        )
                    }
                    val attachmentForTurn =
                        if (round == 1 && member == members.first()) triggerAttachmentUri else null
                    // v1.9.3: anggota yang akunnya tidak konek dilewati saja,
                    // lari lanjut ke anggota berikutnya (bukan berhenti total).
                    val result = try {
                        runRelayTurn(member, prompt, attachmentForTurn)
                    } catch (e: MemberOfflineException) {
                        RelayLog.add("ROTASI", "LEWATI ${member.label}: ${e.message}")
                        appendGroupMessage(
                            group,
                            "Sistem",
                            "⚠ ${member.label} dilewati — akunnya tidak konek (Tidak ada aktivitas di muse.ai). Buka akun itu di tab Akun, pastikan hijaunya nyala."
                        )
                        continue
                    }
                    appendGroupMessage(
                        group, member.label, result.reply,
                        senderId = member.id, attachment = result.attachment
                    )
                    transcript.add(member.label to result.reply)
                    seenCount[member.id] = transcript.size
                    onMemberTurn?.invoke(member)
                    // v1.9.0: notifikasi obrolan di lock screen — kecuali pengguna
                    // sedang melihat grup ini di foreground.
                    if (!(GroupChatNavigation.appInForeground && GroupChatNavigation.openGroupId == group.id)) {
                        MuseNotificationHelper.showRelayTurn(
                            this@MainActivity, group.id, group.name, member.label, result.reply
                        )
                    }
                }
            }
            RelayLog.add("ROTASI", "SELESAI grup \"${group.name}\"${if (stopped) " (dihentikan pengguna)" else ""}")
            return if (stopped) RelayOutcome.Stopped else RelayOutcome.Completed
        } catch (e: RelayException) {
            RelayLog.add("ROTASI", "BERHENTI: ${e.message}")
            return RelayOutcome.Failed(e.message ?: "gangguan tak terduga")
        } catch (e: CancellationException) {
            RelayLog.add("ROTASI", "TERPUTUS: proses rotasi dibatalkan sistem (aplikasi menyegarkan tampilannya)")
            appendGroupMessage(
                group,
                "Sistem",
                "Rotasi terputus di tengah jalan (aplikasi menyegarkan tampilannya). Kirim pesan lagi untuk mengulang."
            )
            throw e
        } catch (e: Exception) {
            RelayLog.add("ROTASI", "BERHENTI (error): ${e.message}")
            return RelayOutcome.Failed(e.message ?: "gangguan tak terduga")
        } finally {
            relayRunningGroupId = null
            relayStageAccountId = null
            relayStatusText = ""
            relayPendingAttachmentUri = null
            webViewManager.pauseAllWebViews()
        }
    }

    // ------------------------------------------------------------------
    // Mode Otomatis: akun anggota terus saling membalas sendiri di latar
    // belakang (untuk riset). Satu lari = satu rotasi penuh; antar lari
    // ada jeda; tiap giliran anggota yang selesai dihitung ke cap.
    // Berhenti bila: cap tercapai, tombol Berhenti, atau error (kuota/auth/
    // timeout). Loop berjalan di coroutine MainActivity — bila aplikasi
    // digeser dari recent-apps, proses mati dan Mode Otomatis ikut berhenti.
    // ------------------------------------------------------------------

    private fun setAutoSettings(group: LocalGroup, maxTurns: Int, delaySec: Int) {
        val updated = groups.map { item ->
            if (item.id == group.id) {
                item.copy(
                    autoMaxTurns = maxTurns.coerceIn(1, 100),
                    autoDelaySec = delaySec.coerceIn(5, 60)
                )
            } else {
                item
            }
        }
        groups = updated
        groupRepository.saveGroups(updated)
    }

    /** Entri transkrip terbaru (tanpa pesan sistem) sebagai benih lari berikutnya. */
    private fun latestTranscriptEntries(group: LocalGroup, maxEntries: Int = 8): List<Pair<String, String>> {
        return groupMessages
            .filter { it.groupId == group.id && it.senderId != "system" && it.text.isNotBlank() }
            .takeLast(maxEntries)
            .map { it.senderLabel to it.text }
    }

    private fun startAutoMode(group: LocalGroup) {
        val members = group.memberIds.mapNotNull { id -> accounts.firstOrNull { it.id == id } }
        if (members.size < 2) {
            appendGroupMessage(group, "Sistem", "Mode Otomatis butuh minimal 2 akun anggota di grup ini.")
            return
        }
        if (autoJob?.isActive == true || autoRunningGroupId != null) return
        if (relayJob?.isActive == true) {
            appendGroupMessage(group, "Sistem", "Mode Otomatis tidak bisa dimulai saat rotasi sedang berjalan.")
            return
        }
        if (latestTranscriptEntries(group).isEmpty()) {
            appendGroupMessage(
                group, "Sistem",
                "Mode Otomatis butuh setidaknya satu pesan di grup dulu. " +
                    "Kirim pesan (atau jalankan rotasi sekali), lalu mulai Mode Otomatis."
            )
            return
        }
        val maxTurns = group.autoMaxTurns.coerceIn(1, 100)
        val delaySec = group.autoDelaySec.coerceIn(5, 60)
        autoMaxTurns = maxTurns
        autoTurnsUsed = 0
        autoRunningGroupId = group.id
        relayStopRequested = false
        AutoRelayService.start(this, group.name, 0, maxTurns)
        RelayLog.add(
            "OTOMATIS",
            "MULAI grup \"${group.name}\" • maks $maxTurns giliran • jeda ${delaySec}dtk • anggota: " +
                members.joinToString(", ") { it.label }
        )
        appendGroupMessage(
            group, "Sistem",
            // v1.9.24: gelembung jadi satu baris pendek sesuai permintaan
            // Yagi ("Otomatis rotasi 10 jeda 5detik anggota saling
            // membalas", teks tengah); angka tetap dinamis dari setelan.
            "Otomatis rotasi $maxTurns jeda ${delaySec}detik anggota saling membalas"
        )
        autoJob = lifecycleScope.launch {
            try {
                var runNo = 0
                while (autoTurnsUsed < maxTurns) {
                    if (relayStopRequested) {
                        appendGroupMessage(group, "Sistem", "Mode Otomatis dihentikan.")
                        RelayLog.add("OTOMATIS", "BERHENTI grup \"${group.name}\" • $autoTurnsUsed giliran")
                        break
                    }
                    if (latestTranscriptEntries(group).isEmpty()) {
                        appendGroupMessage(group, "Sistem", "Mode Otomatis berhenti: tidak ada pesan untuk dilanjutkan.")
                        break
                    }
                    runNo++
                    RelayLog.add("OTOMATIS", "lari ke-$runNo grup \"${group.name}\" • giliran $autoTurnsUsed/$maxTurns")
                    val turnsBeforeRun = autoTurnsUsed
                    val outcome = runRelayLoop(
                        group,
                        "Lanjutkan diskusi.",
                        null,
                        onMemberTurn = {
                            autoTurnsUsed++
                            AutoRelayService.updateProgress(
                                this@MainActivity, group.name, autoTurnsUsed, maxTurns
                            )
                        },
                        statusTextFor = { member, _, _ ->
                            "Giliran ke-${autoTurnsUsed + 1} dari maks $maxTurns • ${member.label}…"
                        }
                    )
                    when (outcome) {
                        is RelayOutcome.Failed -> {
                            appendGroupMessage(group, "Sistem", "Mode Otomatis berhenti: ${outcome.reason}")
                            RelayLog.add("OTOMATIS", "BERHENTI (error) grup \"${group.name}\": ${outcome.reason}")
                            break
                        }
                        RelayOutcome.Stopped -> {
                            appendGroupMessage(group, "Sistem", "Mode Otomatis dihentikan.")
                            RelayLog.add("OTOMATIS", "BERHENTI grup \"${group.name}\" • $autoTurnsUsed giliran")
                            break
                        }
                        RelayOutcome.Completed -> {
                            // Lanjut ke lari berikut, atau selesai bila cap tercapai.
                            // Pengaman: bila satu lari tidak menghasilkan giliran
                            // sama sekali, berhenti daripada berputar tanpa henti.
                            if (autoTurnsUsed == turnsBeforeRun) {
                                appendGroupMessage(
                                    group, "Sistem",
                                    "Mode Otomatis berhenti: tidak ada giliran baru yang terjadi."
                                )
                                RelayLog.add("OTOMATIS", "BERHENTI grup \"${group.name}\": lari tanpa giliran")
                                break
                            }
                        }
                    }
                    if (autoTurnsUsed >= maxTurns) {
                        appendGroupMessage(group, "Sistem", "Mode Otomatis selesai • $autoTurnsUsed giliran.")
                        RelayLog.add("OTOMATIS", "SELESAI grup \"${group.name}\" • $autoTurnsUsed giliran")
                        break
                    }
                    // Jeda antar lari — bisa dipotong tombol Berhenti.
                    var waited = 0
                    while (waited < delaySec) {
                        if (relayStopRequested) break
                        relayStatusText = "Mode Otomatis • jeda ${delaySec - waited} detik sebelum lari berikutnya…"
                        delay(1_000L)
                        waited++
                    }
                    if (relayStopRequested) {
                        appendGroupMessage(group, "Sistem", "Mode Otomatis dihentikan.")
                        RelayLog.add("OTOMATIS", "BERHENTI grup \"${group.name}\" • $autoTurnsUsed giliran")
                        break
                    }
                }
            } finally {
                autoRunningGroupId = null
                relayStatusText = ""
                MuseNotificationHelper.cancelRelayNotification(this@MainActivity, group.id)
                // Layanan dipakai bersama rotasi manual (v1.7.0): jangan
                // dimatikan bila ada lari manual yang masih jalan.
                if (relayJob?.isActive != true) {
                    AutoRelayService.stop(this@MainActivity)
                }
            }
        }
    }

    private fun stopAutoMode() {
        if (autoJob?.isActive == true || autoRunningGroupId != null) {
            relayStopRequested = true
            relayStatusText = "Menghentikan Mode Otomatis…"
        }
    }

    /** Pemanasan sesi saat aplikasi dibuka (v1.6.7, v1.6.9).
     *  Rotasi memakai WebView yang sama dengan tab Akun (obtainRelayWebView
     *  mengambil dari cache hangat dulu), jadi kalau sesi sudah dimuat sejak
     *  aplikasi dibuka, giliran pertama tidak perlu menunggu WebView dibuat
     *  + halaman muse.ai dimuat dari nol.
     *  Berjalan di latar, satu akun per satu, hanya untuk akun yang punya
     *  cookie (sudah login). Urutan: anggota grup dulu, lalu akun lain yang
     *  login — sampai batas 10 WebView hangat (MAX_WARM_WEBVIEWS). */
    private fun warmGroupSessions() {
        lifecycleScope.launch {
            val memberIds = groups.flatMap { it.memberIds }.distinct()
            val orderedIds = (memberIds + accounts.map { it.id }).distinct()
            val warmable = orderedIds.mapNotNull { id -> accounts.firstOrNull { it.id == id } }
                .filter { webViewManager.peekWebView(it.id) == null }
                .take(10)
            if (warmable.isEmpty()) return@launch
            RelayLog.add("ROTASI", "pemanasan sesi saat aplikasi dibuka: ${warmable.size} akun")
            val withCookies = webViewManager.accountsWithCookies(warmable.map { it.id })
            for (account in warmable) {
                // v1.7.0: pemanasan BERHENTI begitu rotasi/otomatis mulai —
                // membuat WebView baru mem-pause WebView lain (pauseOthers),
                // jadi pemanasan yang jalan berbarengan dengan giliran bisa
                // membekukan halaman giliran itu (log 09:54: eosxda tidak
                // pernah dapat composer sementara pemanasan denzxda jalan).
                if (relayJob?.isActive == true || autoJob?.isActive == true) {
                    RelayLog.add("ROTASI", "pemanasan dihentikan — rotasi/otomatis sedang berjalan")
                    return@launch
                }
                if (account.id !in withCookies) {
                    RelayLog.add("ROTASI", "lewati ${account.label} (belum login — tanpa cookie)")
                    continue
                }
                val webView = runCatching { obtainRelayWebView(account) }.getOrNull()
                if (webView == null) {
                    RelayLog.add("ROTASI", "pemanasan ${account.label} gagal")
                    continue
                }
                // Tunggu sampai kolom chat benar-benar terlihat — baru
                // sesinya terhitung hangat; kalau tidak, pemanasan sia-sia.
                val readyStart = System.currentTimeMillis()
                var ready = false
                while (System.currentTimeMillis() - readyStart < 30_000L) {
                    if (GroupRelay.checkComposer(webView) == "ready") { ready = true; break }
                    delay(1_000L)
                }
                if (ready) {
                    RelayLog.add("ROTASI", "sesi ${account.label} hangat")
                } else {
                    RelayLog.add("ROTASI", "sesi ${account.label} belum siap setelah 30 detik")
                }
                delay(1_500L)
            }
        }
    }

    /** Wadah panggung rotasi permanen (v1.7.0) — diisi composable RelayStageHost. */
    private var relayStageContainer: FrameLayout? = null

    /** Menempelkan WebView giliran ke panggung permanen, bila belum menempel
     *  di mana pun (mis. baru dibuat, atau lepas saat layar sesi ditutup).
     *  WebView yang sedang tampil di layar sesi TIDAK dicuri — giliran tetap
     *  jalan di WebView yang terlihat itu. */
    private fun attachToRelayStage(webView: WebView) {
        val container = relayStageContainer ?: return
        if (webView.parent != null) return
        container.removeAllViews()
        container.addView(
            webView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        webView.resumeTimers()
        webView.onResume()
    }

    /** v1.9.45: buat halaman mengira dirinya terlihat — saat aplikasi
     *  diminimize, Chromium menandai halaman tersembunyi
     *  (document.hidden) dan muse.ai bisa menahan/menunda balasan.
     *  Dipanggil tiap giliran setelah halaman termuat (dan setelah muat
     *  ulang) supaya lari tetap jalan di latar belakang. */
    private suspend fun keepPageVisible(webView: WebView) {
        GroupRelay.evalJs(
            webView,
            "(function(){try{" +
                "Object.defineProperty(Document.prototype,'visibilityState',{get:function(){return 'visible';},configurable:true});" +
                "Object.defineProperty(Document.prototype,'hidden',{get:function(){return false;},configurable:true});" +
                "}catch(e){} return 'ok';})()"
        )
    }

    /** v1.9.19: "bangunkan hantu" v3 — ketuk di AREA PESAN (di atas composer),
     *  bukan di tengah WebView. v1.9.15 (ghost v2) masih memunculkan keyboard
     *  sekali (video 17:54, giliran Blackxda): bila sesi sedang di halaman
     *  beranda, composer "Kirim pesan" berada di tengah layar sehingga
     *  ketukan tengah mengenainya. v3 membaca kotak composer lewat JS lalu
     *  mengetuk 40dp di ATAS tepi atas composer (area pesan, tidak pernah
     *  composer); bila kotak tidak terbaca, jatuh ke seperempat atas layar.
     *  Tetap tanpa focus() dan dengan jaring pengaman sembunyikan keyboard
     *  700ms setelah ketuk. Mengembalikan cara bangunkan, untuk log teknis. */
    private suspend fun wakeRelayWebView(webView: WebView): String {
        val rect = GroupRelay.composerRect(webView)
        val tapped = withContext(Dispatchers.Main) {
            val w = webView.width
            val h = webView.height
            if (w <= 0 || h <= 0) return@withContext "no-view"
            val density = webView.resources.displayMetrics.density
            val (x, y) = if (rect != null) {
                val aboveComposer = rect.y * webView.scale - 40f * density
                val clampedY = aboveComposer.coerceIn(
                    16f * density,
                    (h - 16f * density).coerceAtLeast(16f * density)
                )
                (w / 2f) to clampedY
            } else {
                (w / 2f) to (h * 0.25f)
            }
            webView.requestFocus()
            val downTime = SystemClock.uptimeMillis()
            webView.dispatchTouchEvent(
                MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
            )
            webView.dispatchTouchEvent(
                MotionEvent.obtain(downTime, downTime + 80, MotionEvent.ACTION_UP, x, y, 0)
            )
            if (rect != null) "atas-composer" else "fallback-atas"
        }
        delay(700L)
        withContext(Dispatchers.Main) {
            val imm = webView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(webView.windowToken, 0)
        }
        return "ghost v3 $tapped"
    }

    /**
     * Panggung rotasi permanen (v1.7.0). WebView giliran rotasi tinggal di
     * sini — di root Activity, di luar layar grup — supaya pindah tab, tutup
     * layar grup, atau buka tab lain tidak melepas WebView dari jendela.
     * Sebelum ini panggungnya ada di dalam GroupChatView: begitu layar grup
     * ditinggal, AndroidView-nya dibuang, WebView lepas dari jendela dan
     * halamannya membeku (log 09:32 & 09:54: composer tidak pernah muncul,
     * balasan tidak mengalir).
     * v1.9.4: panggung TERLIHAT sebagai jendela kecil saat rotasi berjalan —
     * sesi muse.ai hanya aktif kalau dibuka (terlihat) dan diklik. Saat tidak
     * ada lari, panggung kembali tersembunyi (alpha 0, di luar layar).
     * v1.9.5: jendela bisa digeser (seret bilah atas) dan dikecilkan/dibesarkan
     * (ketuk ⤢/⤡) — keluhan "nutupin". Satu AndroidView yang sama dipertahankan
     * di semua keadaan supaya WebView tidak pernah lepas.
     */
    @Composable
    /** Panggung rotasi — SELALU tersembunyi (v1.9.9). WebView giliran tetap
     *  terpasang di sini (satu FrameLayout, satu AndroidView, key tetap) agar
     *  sesi tetap hidup dan bisa dibangunkan lewat ketukan composer; jendelanya
     *  sendiri tidak pernah muncul di layar (Yagi: "tab ngga perlu muncul").
     *  Bangunkan manual lewat titik indikator di gir setelan. */
    private fun RelayStageHost(stageAccountId: String?, accounts: List<MuseAccount>) {
        val containerRef = remember { mutableStateOf<FrameLayout?>(null) }
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .alpha(0f)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(0, 0) { placeable.placeRelative(3000, 0) }
                    }
                    .fillMaxWidth()
            ) {
                key("relay-stage-view") {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(210.dp),
                        factory = { ctx -> FrameLayout(ctx).also { relayStageContainer = it; containerRef.value = it } }
                    )
                }
            }
        }
        LaunchedEffect(stageAccountId) {
            val id = stageAccountId ?: return@LaunchedEffect
            val account = accounts.firstOrNull { it.id == id } ?: return@LaunchedEffect
            if (containerRef.value == null) return@LaunchedEffect
            val webView = obtainRelayWebView(account)
            attachToRelayStage(webView)
            if (webView.url.isNullOrBlank() || webView.url == "about:blank") {
                webView.loadUrl(account.targetUrl)
            }
        }
    }

    /** v1.9.9: bangunkan semua anggota grup secara manual — dipicu dari titik
     *  indikator di gir setelan. Tiap akun: pastikan WebView-nya terpasang di
     *  panggung dan termuat, tunggu composer siap (maks 15 detik), lalu ketuk
     *  composer tepat sasaran (wakeRelayWebView) supaya sesi aktif. Panggung
     *  tetap tersembunyi; ketukan bekerja pada WebView yang terpasang.
     *  Ditolak bila rotasi / mode otomatis grup itu sedang jalan. */
    // v1.9.41: penjaga wake-all — ketukan titik indikator berulang
    // (log 21:29: 185 entri wake-all dalam 5 detik, ~17 lari tumpang
    // tindih) membuat keyboard terus muncul-tenggelam di layar grup:
    // tiap lari memanggil requestFocus() + ketuk hantu di WebView
    // tersembunyi, dan sembunyikan-keyboard 700ms tiap anggota tidak
    // pernah menetap karena lari lain mengetuk lagi. Selama satu
    // wake-all grup masih jalan, ketukan berikutnya diabaikan.
    private var wakeAllRunningGroupId: String? = null

    private fun wakeAllMembers(group: LocalGroup) {
        if (relayRunningGroupId == group.id || autoRunningGroupId == group.id) {
            Toast.makeText(this, "Rotasi sedang jalan — tunggu selesai dulu.", Toast.LENGTH_SHORT).show()
            return
        }
        if (wakeAllRunningGroupId == group.id) {
            RelayLog.add("wake-all", "masih jalan — ketukan diabaikan")
            return
        }
        wakeAllRunningGroupId = group.id
        lifecycleScope.launch {
            try {
            val members = accounts.filter { it.id in group.memberIds }
            if (members.isEmpty()) {
                Toast.makeText(this@MainActivity, "Grup ini belum punya anggota.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            // v1.9.37: toast "Membangunkan N akun…" dihapus (Yagi:
            // "Ini juga hapus") — proses bangun jalan diam-diam,
            // hasilnya tercatat di log rotasi.
            for (member in members) {
                try {
                    val webView = obtainRelayWebView(member)
                    withContext(Dispatchers.Main) {
                        attachToRelayStage(webView)
                        if (webView.url.isNullOrBlank() || webView.url == "about:blank") {
                            webView.loadUrl(member.targetUrl)
                        }
                    }
                    var ready = GroupRelay.checkComposer(webView) == "ready"
                    if (!ready) {
                        val start = System.currentTimeMillis()
                        while (System.currentTimeMillis() - start < 15_000L) {
                            if (GroupRelay.checkComposer(webView) == "ready") { ready = true; break }
                            delay(1_000L)
                        }
                    }
                    if (!ready) {
                        RelayLog.add("wake-all", "${member.label}: composer tidak siap — dilewati")
                        continue
                    }
                    val how = wakeRelayWebView(webView)
                    RelayLog.add("wake-all", "bangunkan sesi ${member.label} (ghost: $how)")
                } catch (e: Exception) {
                    RelayLog.add("wake-all", "${member.label}: gagal — ${e.message}")
                }
            }
            // v1.9.37: toast selesai "Selesai: X dari N akun
            // dibangunkan." juga dihapus — satu paket dengan toast
            // "Membangunkan…" di atas. Peringatan (rotasi sedang
            // jalan / grup belum punya anggota) tetap dipertahankan.
            } finally {
                wakeAllRunningGroupId = null
                // v1.9.41: pastikan keyboard turun setelah seluruh
                // lari wake-all selesai (bukan hanya tiap anggota).
                withContext(Dispatchers.Main) {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(window.decorView.windowToken, 0)
                }
            }
        }
    }

    private suspend fun obtainRelayWebView(account: MuseAccount): WebView {
        webViewManager.peekWebView(account.id)?.let { return it }
        return withContext(Dispatchers.Main) {
            registerAccountEventCallbacks(account)
            webViewManager.getOrCreateWebView(
                context = this@MainActivity,
                account = account,
                onProgressChanged = {},
                onUsageCaptured = { captured, isManual ->
                    handleUsageCaptured(account.id, captured, showToast = isManual)
                },
                onUsageSyncFailed = {},
                onRendererGone = { warmAccountIds = webViewManager.warmAccountIds },
                onShowFileChooser = ::launchFileChooser
            ).also { warmAccountIds = webViewManager.warmAccountIds }
        }
    }

    private fun describeProbe(p: GroupRelay.ProbeState?): String {
        if (p == null) return "probe=null"
        return "url=${p.url} judul=\"${p.title}\" composer=${p.composerFound} " +
            "isiKolom=${p.composerLen}char cuplikan=\"${p.composerSnippet}\" " +
            "pesanUser=${p.userCount} pesanAssistant=${p.assistantCount} " +
            "generating=${p.generating} teksBalasan=${p.lastAssistantText.length}char"
    }

    /** Nama tampilan sebuah URI lampiran (kolom OpenableColumns, atau nama file). */
    private fun attachmentDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            runCatching {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { return it }
                        }
                    }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    /** Membaca isi URI lampiran, maksimal [maxBytes]; null bila gagal / terlalu besar. */
    private fun readAttachmentBytes(uri: Uri, maxBytes: Int): ByteArray? {
        return runCatching {
            val stream = if (uri.scheme == "file") {
                java.io.FileInputStream(java.io.File(uri.path ?: return null))
            } else {
                contentResolver.openInputStream(uri) ?: return null
            }
            stream.use {
                val buf = ByteArray(32 * 1024)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val n = it.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > maxBytes) return null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private suspend fun runRelayTurn(
        account: MuseAccount,
        prompt: String,
        attachmentUri: Uri? = null
    ): RelayTurnResult {
        val tag = "ROTASI"
        val webView = obtainRelayWebView(account)
        attachToRelayStage(webView)
        webViewManager.resumeActiveWebView(account.id)
        RelayLog.add(tag, "--- giliran ${account.label} ---")
        RelayLog.add(tag, "prompt (${prompt.length} char): " + prompt.replace("\n", " ⏎ ").take(500))

        val currentUrl = withContext(Dispatchers.Main) { webView.url }
        if (currentUrl.isNullOrBlank() || currentUrl == "about:blank") {
            withContext(Dispatchers.Main) { webView.loadUrl(account.targetUrl) }
            RelayLog.add(tag, "memuat ${account.targetUrl}")
        }

        // Tunggu kolom chat muncul (halaman selesai dimuat & akun sudah login).
        relayStatusText = "Membuka sesi ${account.label}…"
        var composerState = "no-composer"
        val waitStart = System.currentTimeMillis()
        var lastLoggedState = ""
        while (System.currentTimeMillis() - waitStart < 45_000L) {
            if (relayStopRequested) throw RelayException("dihentikan pengguna.")
            composerState = GroupRelay.checkComposer(webView)
            if (composerState != lastLoggedState) {
                RelayLog.add(tag, "cek composer ${account.label}: $composerState")
                lastLoggedState = composerState
            }
            if (composerState == "ready") break
            if (composerState == "login") {
                throw RelayException(
                    "akun ${account.label} belum login di muse.ai. Buka akunnya di tab Akun, login dulu, lalu coba lagi."
                )
            }
            delay(1_000L)
        }
        if (composerState != "ready") {
            RelayLog.add(tag, "composer tidak siap: ${describeProbe(GroupRelay.probeState(webView))}")
            throw RelayException(
                "kolom chat muse.ai untuk akun ${account.label} tidak ditemukan (halaman belum siap / tampilan berubah)."
            )
        }
        delay(800L)
        // v1.9.45: halaman harus mengira dirinya terlihat — kalau aplikasi
        // diminimize, Chromium menandai halaman tersembunyi dan muse.ai
        // bisa menahan balasan. Dipanggil tiap giliran setelah halaman
        // termuat (dan setelah muat ulang) supaya lari jalan di latar.
        keepPageVisible(webView)

        // v1.9.12: bangunkan sesi cara hantu — tanpa keyboard.
        val wakeHow = wakeRelayWebView(webView)
        RelayLog.add(tag, "bangunkan sesi ${account.label} (ghost: $wakeHow)")

        // v1.9.7: pastikan masih di halaman chat setelah ketukan — bila halaman
        // berpindah (mis. ke daftar chat), muat ulang sesi dan tunggu composer.
        var composerState2 = GroupRelay.checkComposer(webView)
        if (composerState2 != "ready") {
            RelayLog.add(tag, "composer ${account.label} hilang setelah ketukan ($composerState2) — muat ulang halaman")
            withContext(Dispatchers.Main) { webView.loadUrl(account.targetUrl) }
            val recoverStart = System.currentTimeMillis()
            var recovered = false
            while (System.currentTimeMillis() - recoverStart < 30_000L) {
                if (relayStopRequested) throw RelayException("dihentikan pengguna.")
                composerState2 = GroupRelay.checkComposer(webView)
                if (composerState2 == "ready") { recovered = true; break }
                if (composerState2 == "login") {
                    throw RelayException(
                        "akun ${account.label} belum login di muse.ai. Buka akunnya di tab Akun, login dulu, lalu coba lagi."
                    )
                }
                delay(1_000L)
            }
            if (!recovered) {
                throw RelayException(
                    "kolom chat muse.ai untuk akun ${account.label} tidak ditemukan setelah muat ulang (halaman berpindah saat membangunkan sesi)."
                )
            }
            delay(800L)
            keepPageVisible(webView)
        }

        val baseline = GroupRelay.probeState(webView)
        RelayLog.add(tag, "baseline ${account.label}: ${describeProbe(baseline)}")
        val baseAssistant = baseline?.assistantCount ?: 0
        val baseUser = baseline?.userCount ?: 0

        // v1.9.38: jeda penyelesaian 1 detik DIHAPUS (Yagi: "potong jeda") —
        // pengaman kirim yang ketat (prompt harus tampak di halaman, sampai
        // 3 percobaan + kirim ulang) sudah cukup; hemat ~1 dtk/giliran.
        RelayLog.add(tag, "sensus DOM ${account.label}: " + GroupRelay.domCensus(webView).take(900))

        // Lampiran balasan yang sudah ada di halaman (acuan untuk mendeteksi
        // lampiran baru yang dibagikan akun ini di balasannya).
        val baseLinks = GroupRelay.attachmentLinks(webView)

        if (attachmentUri != null) {
            relayPendingAttachmentUri = attachmentUri
            relayAttachmentDelivered = false
            relayStatusText = "Melampirkan file ke ${account.label}…"
            // Langkah 0 (v1.5.8): injeksi data. Pemilih file WebView TIDAK PERNAH
            // terbuka dari klik JS (log 07:30 & 07:33: input & tombol terklik,
            // chooser tetap diam — klik tanpa gestur pengguna tidak memicu
            // chooser di WebView ini), jadi berkas disuntikkan langsung ke
            // input file composer lewat DataTransfer + event 'change', memakai
            // jalur unggah halaman itu sendiri. Batas 8 MB (base64 via JS).
            val attachName = attachmentDisplayName(attachmentUri)
            val attachMime = contentResolver.getType(attachmentUri) ?: "application/octet-stream"
            val attachBytes = withContext(Dispatchers.IO) {
                readAttachmentBytes(attachmentUri, 8 * 1024 * 1024)
            }
            if (attachBytes != null && attachName != null) {
                val b64 = android.util.Base64.encodeToString(attachBytes, android.util.Base64.NO_WRAP)
                val dataResult = GroupRelay.attachFileData(webView, b64, attachName, attachMime)
                RelayLog.add(tag, "lampirkan ke ${account.label} [data]: $dataResult")
                if (dataResult == "injected") {
                    // Unggahan butuh waktu: tunggu nama file muncul sebagai
                    // chip lampiran di composer (maks 10 detik).
                    val probeStart = System.currentTimeMillis()
                    while (System.currentTimeMillis() - probeStart < 10_000L) {
                        if (GroupRelay.pageText(webView).contains(attachName)) {
                            relayAttachmentDelivered = true
                            break
                        }
                        delay(1_000L)
                    }
                    RelayLog.add(
                        tag,
                        if (relayAttachmentDelivered) "chip lampiran '$attachName' terlihat di composer ${account.label}"
                        else "chip lampiran '$attachName' tidak muncul di composer ${account.label} setelah injeksi"
                    )
                }
            } else {
                RelayLog.add(tag, "lampiran ${account.label}: lewati injeksi data (nama/file tidak terbaca atau >8 MB)")
            }
            if (!relayAttachmentDelivered) {
                // Cadangan: pemilih file (input, tombol, menu) — sejauh ini
                // tidak pernah membuka chooser, tapi tetap dicoba.
                val attachSteps = listOf(
                    "input" to suspend { GroupRelay.clickAttachInput(webView) },
                    "tombol" to suspend { GroupRelay.clickAttach(webView) },
                    "menu" to suspend { GroupRelay.clickAttachMenu(webView) }
                )
                for ((stepName, step) in attachSteps) {
                    if (relayAttachmentDelivered) break
                    val result = step()
                    RelayLog.add(tag, "lampirkan ke ${account.label} [$stepName]: $result")
                    if (result.startsWith("clicked")) {
                        val attachStart = System.currentTimeMillis()
                        while (System.currentTimeMillis() - attachStart < 2_500L) {
                            if (relayAttachmentDelivered) break
                            delay(500L)
                        }
                    }
                }
            }
            if (relayAttachmentDelivered) {
                RelayLog.add(tag, "lampiran TERPASANG di sesi ${account.label}")
            } else {
                RelayLog.add(tag, "lampiran tidak terpasang di sesi ${account.label} (chooser tidak terbuka) — lanjut teks saja")
            }
            relayPendingAttachmentUri = null
        }
        // Jangkar teks: selector pesan halaman ini tidak stabil (hitungan pesan
        // selalu 0 di log), jadi verifikasi kirim & tangkap balasan memakai teks
        // halaman (innerText) dengan jangkar kepala & ekor prompt. Kemunculan
        // kepala prompt harus BERTAMBAH dari baseline — sesi yang sama bisa
        // berisi prompt lama yang identik dari lari sebelumnya.
        val promptHead = prompt.take(80)
        val promptTail = prompt.substringAfterLast("\n").takeLast(60)
        fun occOf(text: String): Int =
            if (promptHead.isEmpty()) 0 else text.split(promptHead).size - 1
        // v1.9.2 (log #8): saat model belum mulai menulis, area balasan berisi
        // label status "Masih mengirim" — teks statis yang lolos uji stabilitas
        // (3-6 poll tak berubah) lalu tercatat sebagai balasan palsu 14 char dan
        // meracuni transkrip (9 dari 28 giliran di log #8). Baris-baris status
        // ini dibuang; bila tak tersisa teks, anggap belum ada balasan.
        val generatingStatusLines = setOf(
            "masih mengirim",
            "mengirim",
            "mengetik",
            "masih mengetik",
            "memuat",
            "memuat obrolan",
            "memuat pesan yang diformat",
            "memuat navigasi seluler"
        )
        fun isGeneratingStatusLine(line: String): Boolean {
            val normalized = line.trim().trimEnd('…', '.').trim().lowercase()
            return normalized in generatingStatusLines
        }
        fun extractReply(text: String, minOcc: Int): String {
            if (occOf(text) <= minOcc) return ""
            val headIdx = text.lastIndexOf(promptHead)
            if (headIdx < 0) return ""
            val tailIdx = text.indexOf(promptTail, headIdx)
            if (tailIdx < 0) return ""
            var rest = text.substring(tailIdx + promptTail.length)
            val cut = rest.indexOf("Kirim pesan")
            if (cut >= 0) rest = rest.substring(0, cut)
            var cleaned = rest.lines()
                .map { it.trim() }
                .filter { line -> line.isNotEmpty() && !isGeneratingStatusLine(line) }
                .joinToString("\n")
                .trim()
            if (cleaned.lowercase().startsWith("masih mengirim")) {
                cleaned = cleaned.substring("masih mengirim".length)
                    .trim().trimStart('…', '.', ':', '—').trim()
            }
            return cleaned.take(2_500).trim()
        }
        val baseOcc = occOf(GroupRelay.pageText(webView))
        RelayLog.add(tag, "jangkar teks ${account.label}: kemunculan prompt di baseline=$baseOcc")

        suspend fun finishTurn(reply: String): RelayTurnResult {
            val replyAttachment = captureReplyAttachment(webView, baseLinks)
            return RelayTurnResult(reply.take(6_000), replyAttachment)
        }

        // Kirim dengan percobaan berulang. Pesan dianggap terkirim HANYA bila pesan
        // pengguna/balasan benar-benar muncul di halaman, atau halaman sedang
        // memproses (generating) dengan kolom kosong pada dua probe berurutan.
        // (Pelajaran dari log 2026-12-07: kolom kosong saja BUKAN bukti terkirim —
        // pesan bisa hilang diam-diam bila klien chat belum siap.)
        relayStatusText = "Mengirim pesan ke ${account.label}…"
        var sent = false
        var attempt = 0
        while (!sent && attempt < 3) {
            attempt++
            val before = GroupRelay.probeState(webView)
            if ((before?.composerLen ?: 0) < prompt.length / 2) {
                val fillResult = GroupRelay.fillComposer(webView, prompt)
                RelayLog.add(tag, "percobaan #$attempt isi composer ${account.label}: $fillResult")
                if (fillResult == "no-composer") {
                    delay(1_000L)
                    continue
                }
                delay(700L)
                val afterFill = GroupRelay.probeState(webView)
                RelayLog.add(tag, "percobaan #$attempt setelah isi: ${describeProbe(afterFill)}")
                val snippet = afterFill?.composerSnippet?.trim().orEmpty()
                val fillOk = (afterFill?.composerLen ?: 0) >= prompt.length / 2 ||
                    (snippet.length >= 12 && prompt.contains(snippet.take(24)))
                if (!fillOk) {
                    RelayLog.add(tag, "percobaan #$attempt teks tidak masuk kolom — ulangi")
                    delay(1_000L)
                    continue
                }
            }
            val sendResult = GroupRelay.clickSend(webView)
            RelayLog.add(tag, "percobaan #$attempt klik kirim ${account.label}: $sendResult")
            if (sendResult == "no-send") {
                GroupRelay.pressEnter(webView)
                RelayLog.add(tag, "percobaan #$attempt tombol kirim tidak ada — pakai Enter")
            }
            val watchStart = System.currentTimeMillis()
            var genEmptyStreak = 0
            while (System.currentTimeMillis() - watchStart < 12_000L) {
                if (relayStopRequested) throw RelayException("dihentikan pengguna.")
                delay(1_000L)
                val p = GroupRelay.probeState(webView)
                RelayLog.add(tag, "percobaan #$attempt verifikasi: ${describeProbe(p)}")
                val occNow = occOf(GroupRelay.pageText(webView))
                if (occNow > baseOcc) {
                    RelayLog.add(tag, "percobaan #$attempt prompt TAMPAK di halaman (kemunculan $occNow > baseline $baseOcc)")
                    sent = true
                    break
                }
                if (p != null && p.generating && p.composerLen == 0) {
                    genEmptyStreak++
                    if (genEmptyStreak >= 2) {
                        sent = true
                        break
                    }
                } else {
                    genEmptyStreak = 0
                }
            }
            if (!sent) {
                RelayLog.add(tag, "percobaan #$attempt TIDAK terbukti terkirim")
                delay(1_000L)
            }
        }
        if (!sent) {
            throw RelayException(
                "pesan tidak benar-benar terkirim dari sesi ${account.label} setelah 3 percobaan " +
                    "(pesan tidak muncul di halaman chat-nya). Keadaan halamannya tercatat di log teknis."
            )
        }
        RelayLog.add(tag, "pesan TERKIRIM ke ${account.label} (percobaan #$attempt), menunggu balasan…")

        // Tunggu balasan baru selesai ditulis. Stabilitas teks adalah sinyal utama;
        // status generating hanya memperketat syarat (tombol stop bisa berasal dari elemen lain).
        relayStatusText = "Menunggu balasan ${account.label}…"
        val deadline = System.currentTimeMillis() + 240_000L
        var stableText: String? = null
        var stablePolls = 0
        var pollNo = 0
        var lastSummary = ""
        var sentAt = System.currentTimeMillis()
        var resent = false
        // v1.9.3: hitung poll berturut-turut saat akun tampak tidak konek.
        var idleStreak = 0
        while (System.currentTimeMillis() < deadline) {
            if (relayStopRequested) throw RelayException("dihentikan pengguna.")
            delay(1_000L)
            pollNo++
            val poll = GroupRelay.probeState(webView)
            val pageTxt = GroupRelay.pageText(webView)
            val occNow = occOf(pageTxt)
            val replyNow = extractReply(pageTxt, baseOcc)
            val summary = "kemunculan=$occNow gen=${poll?.generating} balasan=${replyNow.length}char"
            if (summary != lastSummary || pollNo % 10 == 0) {
                RelayLog.add(tag, "tunggu balasan #$pollNo: $summary")
                lastSummary = summary
            }
            // Pesan terdeteksi jatuh: prompt tidak tampak di halaman sama sekali
            // setelah 25 detik dan halaman tidak sedang memproses.
            if (!resent && occNow <= baseOcc && poll?.generating != true &&
                System.currentTimeMillis() - sentAt > 25_000L
            ) {
                resent = true
                RelayLog.add(tag, "pesan terdeteksi JATUH (prompt tak tampak di halaman) — kirim ulang sekali")
                relayStatusText = "Mengirim ulang ke ${account.label}…"
                GroupRelay.fillComposer(webView, prompt)
                delay(700L)
                GroupRelay.clickSend(webView)
                sentAt = System.currentTimeMillis()
                idleStreak = 0
                relayStatusText = "Menunggu balasan ${account.label}…"
                continue
            }
            if (replyNow.isEmpty()) {
                stableText = null
                stablePolls = 0
                // v1.9.3: akun tidak konek di muse.ai ("Tidak ada aktivitas")
                // tidak akan menjawab — jangan bakar waktu sampai timeout
                // 4 menit. Bila balasan masih kosong DAN label itu tampak
                // terus-menerus, lewati anggota ini. Batas 30 detik bila
                // tidak sedang memproses; 120 detik bila generating==true
                // tapi teks tak kunjung muncul (giliran paling lambat yang
                // pernah tercatat baru keluar teks di detik ke-65, log #9).
                if (pageTxt.contains("tidak ada aktivitas", ignoreCase = true)) {
                    idleStreak++
                    val limit = if (poll?.generating == true) 120 else 30
                    if (idleStreak >= limit) {
                        RelayLog.add(tag, "akun ${account.label} TIDAK KONEK (Tidak ada aktivitas, $idleStreak detik tanpa teks, generating=${poll?.generating}) — giliran dilewati")
                        throw MemberOfflineException(
                            "akun ${account.label} tidak konek (Tidak ada aktivitas di muse.ai)"
                        )
                    }
                } else {
                    idleStreak = 0
                }
                continue
            }
            idleStreak = 0
            if (replyNow == stableText) {
                stablePolls++
                // v1.9.38: syarat stabil dipotong 3→2 poll saat tidak
                // generating (Yagi: "potong jeda") — model sudah berhenti,
                // teks sama 2 dtk berturut-turut = selesai. Saat generating
                // tetap 6 poll; filter label status tetap jalan.
                val needed = if (poll?.generating == true) 6 else 2
                if (stablePolls >= needed) {
                    RelayLog.add(tag, "balasan DITERIMA dari ${account.label} (${replyNow.length} char)")
                    return finishTurn(replyNow)
                }
            } else {
                stableText = replyNow
                stablePolls = 0
            }
        }
        // Timeout: pakai balasan yang sudah stabil bila ada, daripada gagal total.
        val finalReply = extractReply(GroupRelay.pageText(webView), baseOcc)
        RelayLog.add(tag, "timeout — balasan akhir terdeteksi: ${finalReply.length} char")
        if (finalReply.length >= 2 && finalReply == stableText) {
            RelayLog.add(tag, "balasan stabil dipakai meski timeout (${finalReply.length} char)")
            return finishTurn(finalReply)
        }
        // Pesan di grup dibuat SINGKAT — penjelasan lengkapnya hanya di log teknis.
        RelayLog.add(tag, "kemungkinan menunggu persetujuan di sesi ${account.label} — buka akun itu di tab Akun untuk menyetujui, lalu kirim pesan lagi")
        throw RelayException("akun ${account.label} tidak jawab dalam 4 menit")
    }

    /** Lampiran baru yang dibagikan akun di balasannya (bila ada) — diunduh
     *  dari sesinya supaya masuk ke grup sebagai lampiran balasan itu. */
    private suspend fun captureReplyAttachment(
        webView: WebView,
        baseLinks: List<GroupRelay.AttachmentLink>
    ): GroupAttachment? {
        val now = GroupRelay.attachmentLinks(webView)
        val baseHrefs = baseLinks.map { it.href }.toSet()
        val fresh = now.firstOrNull { it.href !in baseHrefs } ?: return null
        RelayLog.add("ROTASI", "lampiran balasan terdeteksi: ${fresh.name} (${fresh.href.take(120)})")
        return downloadSessionFile(fresh)
    }

    private suspend fun downloadSessionFile(link: GroupRelay.AttachmentLink): GroupAttachment? {
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = if (link.href.startsWith("http")) link.href else "https://muse.ai" + link.href
                val safeName = link.name.replace(Regex("[^a-zA-Z0-9._-]+"), "_").take(100)
                    .ifBlank { "lampiran" }
                val tempDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: return@runCatching null
                val tempName = UUID.randomUUID().toString().take(8) + "_$safeName"
                val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                    setTitle("Lampiran rotasi: $safeName")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN)
                    setDestinationInExternalFilesDir(
                        this@MainActivity, Environment.DIRECTORY_DOWNLOADS, tempName
                    )
                }
                val downloadId = dm.enqueue(request)
                val deadline = System.currentTimeMillis() + 60_000L
                var done = false
                while (System.currentTimeMillis() < deadline) {
                    val status = dm.query(DownloadManager.Query().setFilterById(downloadId)).use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        } else -1
                    }
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        done = true
                        break
                    }
                    if (status == DownloadManager.STATUS_FAILED) break
                    delay(1_000L)
                }
                if (!done) return@runCatching null
                val tempFile = File(tempDir, tempName)
                if (!tempFile.exists() || tempFile.length() == 0L) return@runCatching null
                val dir = File(filesDir, "group_attachments").apply { mkdirs() }
                val dest = File(dir, tempName)
                if (!tempFile.renameTo(dest)) {
                    tempFile.copyTo(dest, overwrite = true)
                    tempFile.delete()
                }
                val ext = safeName.substringAfterLast('.', "").lowercase()
                GroupAttachment(
                    uri = FileProvider.getUriForFile(this@MainActivity, FILE_PROVIDER_AUTHORITY, dest),
                    name = link.name,
                    mime = android.webkit.MimeTypeMap.getSingleton()
                        .getMimeTypeFromExtension(ext),
                    size = dest.length()
                )
            }.getOrNull()
        }
    }

    private fun returnToHome() {
        flushActiveSessionDuration()
        webViewManager.flushAllCookies()
        webViewManager.pauseAllWebViews()
        activeAccountId = null
        refreshTelemetry(probeNetwork = true, checkCookies = true)
    }

    private fun flushActiveSessionDuration() {
        val currentId = activeAccountId ?: return
        if (sessionStartElapsedMs <= 0L) return

        val elapsedSeconds = ((SystemClock.elapsedRealtime() - sessionStartElapsedMs) / 1000L)
            .coerceAtLeast(0L)
        sessionStartElapsedMs = 0L
        if (elapsedSeconds == 0L) return

        val updated = accounts.map { item ->
            if (item.id == currentId) {
                item.copy(totalSessionSeconds = item.totalSessionSeconds + elapsedSeconds)
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun reorderAccounts(orderedFiltered: List<MuseAccount>) {
        // v1.9.42: susun ulang kartu profil — urutan baru dari layar
        // Akun (yang terfilter) digabung kembali ke daftar penuh:
        // akun yang tidak terfilter tetap di tempatnya.
        val filteredIds = orderedFiltered.map { it.id }.toSet()
        val iterator = orderedFiltered.iterator()
        val updated = accounts.map { if (it.id in filteredIds) iterator.next() else it }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun openAccount(account: MuseAccount) {
        if (activeAccountId != null && activeAccountId != account.id) {
            flushActiveSessionDuration()
        }

        val nowMs = System.currentTimeMillis()
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.ACTIVE,
                    lastOpenedText = accountRepository.formatOpenedTimestamp(),
                    openCount = item.openCount + 1,
                    lastOpenedEpochMs = nowMs,
                    unreadCount = 0
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        activeAccountId = account.id
    }

    private fun createAndOpenAccount(label: String, accentId: String) {
        val nowMs = System.currentTimeMillis()
        val newAccount = MuseAccount(
            id = accountRepository.newProfileId(),
            label = label,
            status = AccountStatus.ACTIVE,
            accentId = accentId,
            lastOpenedText = accountRepository.formatOpenedTimestamp(),
            openCount = 1,
            lastOpenedEpochMs = nowMs
        )
        val updated = accounts + newAccount
        accounts = updated
        accountRepository.saveAccounts(updated)
        accountRepository.recordDailyOpen()
        dailyActivity = accountRepository.loadRecentDailyActivity()
        sessionStartElapsedMs = SystemClock.elapsedRealtime()
        activeAccountId = newAccount.id
    }

    private fun renameAccount(account: MuseAccount, newLabel: String) {
        val updated = accounts.map { item ->
            if (item.id == account.id) item.copy(label = newLabel) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    private fun resetAccountSession(account: MuseAccount) {
        if (activeAccountId == account.id) {
            flushActiveSessionDuration()
            activeAccountId = null
        }
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.map { item ->
            if (item.id == account.id) {
                item.copy(
                    status = AccountStatus.NEW,
                    lastOpenedText = "Sesi direset",
                    usageQuota = null
                )
            } else {
                item
            }
        }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun handleUsageCaptured(
        accountId: String,
        captured: MuseUsageQuota,
        showToast: Boolean
    ) {
        val target = accounts.firstOrNull { it.id == accountId } ?: return
        val normalized = captured.copy(syncedAtText = accountRepository.formatSyncTimestamp())
        val previous = target.usageQuota
        val valuesChanged = previous == null ||
            previous.planName != normalized.planName ||
            previous.weeklyUsedPercent != normalized.weeklyUsedPercent ||
            previous.weeklyResetText != normalized.weeklyResetText ||
            previous.additionalUsedPercent != normalized.additionalUsedPercent ||
            previous.additionalLeftText != normalized.additionalLeftText ||
            previous.additionalPermanent != normalized.additionalPermanent

        val updated = accounts.map { item ->
            if (item.id == accountId) item.copy(usageQuota = normalized) else item
        }
        accounts = updated
        accountRepository.saveAccounts(updated)

        if (showToast) {
            val parts = buildList {
                normalized.weeklyUsedPercent?.let { add("Weekly $it%") }
                normalized.additionalUsedPercent?.let { add("Extra $it%") }
            }.joinToString(" • ")
            val suffix = if (parts.isNotEmpty()) ": $parts" else ""
            Toast.makeText(
                this,
                "Kuota ${target.label} tersimpan$suffix",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun deleteAccount(account: MuseAccount) {
        if (activeAccountId == account.id) {
            sessionStartElapsedMs = 0L
            activeAccountId = null
        }
        webViewManager.resetOrDeleteProfile(account.id)
        warmAccountIds = webViewManager.warmAccountIds
        val updated = accounts.filterNot { it.id == account.id }
        accounts = updated
        accountRepository.saveAccounts(updated)
        refreshTelemetry(probeNetwork = false, checkCookies = true)
    }

    private fun closeWarmTab(account: MuseAccount) {
        webViewManager.destroyWebView(account.id, clearCache = false)
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun closeAllWarmTabs() {
        webViewManager.destroyAll()
        warmAccountIds = webViewManager.warmAccountIds
        refreshTelemetry(probeNetwork = false, checkCookies = false)
    }

    private fun launchFileChooser(
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: WebChromeClient.FileChooserParams
    ): Boolean {
        // Cabang programatik (rotasi): lampiran yang sedang dikirim langsung
        // diserahkan ke chooser tanpa membuka pemilih file.
        val relayUri = relayPendingAttachmentUri
        if (relayUri != null) {
            relayPendingAttachmentUri = null
            relayAttachmentDelivered = true
            filePathCallback.onReceiveValue(arrayOf(relayUri))
            return true
        }
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = filePathCallback

        val intent = runCatching {
            fileChooserParams.createIntent().apply {
                if (fileChooserParams.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            return false
        }

        return runCatching {
            fileChooserLauncher.launch(intent)
            true
        }.getOrElse {
            pendingFileCallback = null
            filePathCallback.onReceiveValue(null)
            false
        }
    }

    private fun parseFileChooserResult(resultCode: Int, data: Intent?): Array<Uri>? {
        if (resultCode != Activity.RESULT_OK || data == null) return null

        val clipData = data.clipData
        if (clipData != null && clipData.itemCount > 0) {
            return Array(clipData.itemCount) { index ->
                clipData.getItemAt(index).uri
            }
        }
        return WebChromeClient.FileChooserParams.parseResult(resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        // v1.9.0: ketukan notifikasi obrolan grup -> buka tab Grup + grup itu.
        val targetGroupId = intent?.getStringExtra(MuseNotificationHelper.EXTRA_GROUP_ID)
        if (targetGroupId != null && groups.any { it.id == targetGroupId }) {
            selectedHomeTab = HomeTab.GROUPS
            GroupChatNavigation.pendingOpenGroupId = targetGroupId
        }
        val targetAccountId = intent?.getStringExtra(MuseNotificationHelper.EXTRA_ACCOUNT_ID) ?: return
        val target = accounts.firstOrNull { it.id == targetAccountId } ?: return
        openAccount(target)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun updateAccountField(accountId: String, transform: (MuseAccount) -> MuseAccount) {
        val updated = accounts.map { if (it.id == accountId) transform(it) else it }
        accounts = updated
        accountRepository.saveAccounts(updated)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(stopAutoReceiver) }
        flushActiveSessionDuration()
        pendingFileCallback?.onReceiveValue(null)
        pendingFileCallback = null
        webViewManager.destroyAll()
        super.onDestroy()
    }
}
