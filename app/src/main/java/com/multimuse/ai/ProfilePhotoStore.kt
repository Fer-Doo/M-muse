package com.multimuse.ai

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.net.URL

/**
 * Foto profil per nama anggota Bridge (v1.9.173). Anggota mengganti
 * foto profilnya sendiri lewat format Bridge:
 *   [foto-profil: https://.../foto.jpg]
 * Bos juga bisa mengubah foto anggota dari app (ketuk avatar di
 * popup profil). Tersimpan lokal di HP Bos.
 */
object ProfilePhotoStore {
    private const val PREFS = "muse_multi_profile_photos"
    private const val KEY = "photos_json"

    private val markerRegex = Regex(
        """^\[(?:foto-profil|profil-foto)\s*:\s*(https?://[^\]\s]+)\]""",
        RegexOption.IGNORE_CASE
    )

    fun parseMarkerUrl(text: String): String? =
        markerRegex.find(text.trimStart())?.groupValues?.getOrNull(1)

    fun get(context: Context, name: String): String? {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return null
        return runCatching {
            JSONObject(raw).optString(PrivateBridge.normalize(name))
                .takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun set(context: Context, name: String, uriString: String) {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val obj = runCatching {
            JSONObject(prefs.getString(KEY, null) ?: "{}")
        }.getOrDefault(JSONObject())
        obj.put(PrivateBridge.normalize(name), uriString)
        prefs.edit().putString(KEY, obj.toString()).apply()
    }

    /**
     * Terapkan marker foto profil dari pesan Bridge: unduh gambar,
     * simpan lokal, pasang ke nama pengirim + akun lokal bila cocok.
     * Panggil dari thread IO. True bila marker dikenali.
     */
    fun applyMarker(context: Context, senderName: String, text: String): Boolean {
        val url = parseMarkerUrl(text) ?: return false
        runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val out = File(
                dir,
                "bridge_${PrivateBridge.normalize(senderName)}_${System.currentTimeMillis()}.img"
            )
            URL(url).openStream().use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
            val uriString = Uri.fromFile(out).toString()
            set(context, senderName, uriString)
            val accountRepository = AccountRepository(context)
            val accounts = accountRepository.loadAccounts()
            val key = PrivateBridge.normalize(senderName)
            val matched = accounts.firstOrNull {
                PrivateBridge.normalize(it.label) == key ||
                    PrivateBridge.normalize(it.detectedName.orEmpty()) == key
            }
            if (matched != null) {
                accountRepository.saveAccounts(
                    accounts.map {
                        if (it.id == matched.id) it.copy(avatarUri = uriString) else it
                    }
                )
            }
        }
        return true
    }
}
