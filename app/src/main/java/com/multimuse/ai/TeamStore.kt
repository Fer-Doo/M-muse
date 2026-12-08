package com.multimuse.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

// v1.9.126: fitur tim Musenatix lokal — ruangan divisi, polling,
// approval izin, stok konten, transfer/daftar skill. Data JSON di
// SharedPreferences muse_multi_team (ikut backup).
data class DivisionRoom(val id: String, val name: String, val groupName: String)
data class PollOption(val text: String, val votes: Int)
data class TeamPoll(val id: String, val groupId: String, val question: String, val options: List<PollOption>)
data class ApprovalItem(val id: String, val groupId: String, val text: String, val status: String)
data class ContentItem(val id: String, val title: String, val status: String)
data class SkillItem(val id: String, val name: String, val content: String)
data class DivisionChatMessage(
    val id: String, val divisionId: String, val divisionName: String,
    val groupName: String, val sender: String, val text: String, val epochMs: Long
)

object TeamStore {
    const val PREFS = "muse_multi_team"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun loadArray(context: Context, key: String): JSONArray =
        runCatching { JSONArray(prefs(context).getString(key, "[]") ?: "[]") }
            .getOrDefault(JSONArray())

    private fun saveArray(context: Context, key: String, array: JSONArray) {
        prefs(context).edit().putString(key, array.toString()).apply()
    }

    private fun newId(prefix: String) =
        prefix + "_" + UUID.randomUUID().toString().replace("-", "").take(10)

    // ---- Sinkron Bridge v1.9.127 ----
    // Marker: [tim:<jenis>] <JSON item>. Jenis: divisi, divisi-chat,
    // polling, approval, stok, skill. Hapus = {"id":..., "deleted":true}.
    // v1.9.130: item membawa groupName asal; impor hanya tampil di grup
    // bernama sama. Item lama tanpa groupName tampil di semua grup.
    private fun marker(type: String, item: JSONObject): String =
        "[tim:$type] $item"

    fun isTeamMarker(text: String): Boolean = text.trimStart().startsWith("[tim:")

    /** Kirim marker ke Bridge; diam saja bila Bridge belum diatur/gagal. */
    fun sendMarker(context: Context, markerText: String?) {
        if (markerText.isNullOrBlank()) return
        val appContext = context.applicationContext
        val settings = BridgeSettingsStore.load(appContext)
        if (!settings.isConfigured) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                BridgeSyncLock.mutex.withLock {
                    MuseTalkBridgeClient.sync(
                        settings = settings,
                        cursor = Long.MAX_VALUE / 2,
                        outgoingText = markerText
                    )
                }
            }
        }
    }

    /** Impor marker tim dari Bridge; upsert per id, tanpa duplikat. */
    fun importMarker(context: Context, text: String): Boolean {
        val trimmed = text.trim()
        val match = Regex("""^\[tim:(divisi-chat|divisi|polling|approval|stok|skill)]\s*(\{.*})$""", RegexOption.DOT_MATCHES_ALL)
            .find(trimmed) ?: return false
        val key = when (match.groupValues[1]) {
            "divisi-chat" -> "divisionChats"
            "divisi" -> "divisions"
            "polling" -> "polls"
            "approval" -> "approvals"
            "stok" -> "contents"
            else -> "skills"
        }
        val item = runCatching { JSONObject(match.groupValues[2]) }.getOrNull() ?: return false
        val id = item.optString("id")
        if (id.isBlank()) return false
        // groupId lokal tiap HP beda; kosongkan, kunci per grup memakai
        // groupName (v1.9.130). Tanpa groupName = item lama, tampil semua.
        if (item.has("groupId")) item.put("groupId", "")
        val arr = loadArray(context, key)
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) out.put(o)
        }
        if (!item.optBoolean("deleted", false)) out.put(item)
        saveArray(context, key, out)
        return true
    }

    // ---- Ruangan divisi ----
    fun divisions(context: Context, groupName: String): List<DivisionRoom> {
        val arr = loadArray(context, "divisions")
        val result = mutableListOf<DivisionRoom>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val gn = o.optString("groupName")
            if (gn.isNotBlank() && gn != groupName) continue
            result.add(DivisionRoom(o.optString("id"), o.optString("name"), gn))
        }
        return result
    }

    // ---- Chat ruangan divisi (v1.9.130) ----
    fun divisionChats(context: Context, divisionId: String): List<DivisionChatMessage> {
        val arr = loadArray(context, "divisionChats")
        val result = mutableListOf<DivisionChatMessage>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("divisionId") != divisionId) continue
            result.add(
                DivisionChatMessage(
                    o.optString("id"), divisionId, o.optString("divisionName"),
                    o.optString("groupName"), o.optString("sender"),
                    o.optString("text"), o.optLong("epochMs")
                )
            )
        }
        return result.sortedBy { it.epochMs }
    }

    fun addDivisionChat(context: Context, division: DivisionRoom, text: String): String? {
        if (text.isBlank()) return null
        val sender = BridgeSettingsStore.load(context).memberName.ifBlank { "Saya" }
        val arr = loadArray(context, "divisionChats")
        val item = JSONObject().put("id", newId("dchat"))
            .put("divisionId", division.id).put("divisionName", division.name)
            .put("groupName", division.groupName).put("sender", sender)
            .put("text", text.trim()).put("epochMs", System.currentTimeMillis())
        arr.put(item)
        saveArray(context, "divisionChats", arr)
        return marker("divisi-chat", item)
    }

    fun addDivision(context: Context, name: String, groupName: String): String? {
        if (name.isBlank()) return null
        val arr = loadArray(context, "divisions")
        val item = JSONObject().put("id", newId("div")).put("name", name.trim()).put("groupName", groupName)
        arr.put(item)
        saveArray(context, "divisions", arr)
        return marker("divisi", item)
    }

    fun deleteDivision(context: Context, id: String, groupName: String = ""): String? {
        val arr = loadArray(context, "divisions")
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) out.put(o)
        }
        saveArray(context, "divisions", out)
        return marker("divisi", JSONObject().put("id", id).put("groupName", groupName).put("deleted", true))
    }

    // ---- Polling ----
    fun polls(context: Context, groupId: String, groupName: String): List<TeamPoll> {
        val arr = loadArray(context, "polls")
        val result = mutableListOf<TeamPoll>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val gn = o.optString("groupName")
            val local = o.optString("groupId").isNotBlank() && o.optString("groupId") == groupId
            if (!local && gn.isNotBlank() && gn != groupName) continue
            if (!local && gn.isBlank() && o.optString("groupId").isNotBlank()) continue
            val opts = o.optJSONArray("options") ?: JSONArray()
            result.add(
                TeamPoll(
                    o.optString("id"), groupId, o.optString("question"),
                    List(opts.length()) { j ->
                        val oo = opts.getJSONObject(j)
                        PollOption(oo.optString("text"), oo.optInt("votes"))
                    }
                )
            )
        }
        return result
    }

    fun addPoll(context: Context, groupId: String, groupName: String, question: String, options: List<String>): String? {
        val clean = options.map { it.trim() }.filter { it.isNotBlank() }
        if (question.isBlank() || clean.size < 2) return null
        val arr = loadArray(context, "polls")
        val opts = JSONArray()
        clean.forEach { opts.put(JSONObject().put("text", it).put("votes", 0)) }
        val item = JSONObject().put("id", newId("poll")).put("groupId", groupId).put("groupName", groupName)
            .put("question", question.trim()).put("options", opts)
        arr.put(item)
        saveArray(context, "polls", arr)
        return marker("polling", item)
    }

    fun votePoll(context: Context, pollId: String, optionIndex: Int, groupName: String = ""): String? {
        val arr = loadArray(context, "polls")
        var changed: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != pollId) continue
            val opts = o.optJSONArray("options") ?: continue
            if (optionIndex in 0 until opts.length()) {
                val oo = opts.getJSONObject(optionIndex)
                oo.put("votes", oo.optInt("votes") + 1)
                if (o.optString("groupName").isBlank() && groupName.isNotBlank()) o.put("groupName", groupName)
                changed = o
            }
        }
        saveArray(context, "polls", arr)
        return changed?.let { marker("polling", it) }
    }

    // ---- Approval izin ----
    fun approvals(context: Context, groupId: String, groupName: String): List<ApprovalItem> {
        val arr = loadArray(context, "approvals")
        val result = mutableListOf<ApprovalItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val gn = o.optString("groupName")
            val local = o.optString("groupId").isNotBlank() && o.optString("groupId") == groupId
            if (!local && gn.isNotBlank() && gn != groupName) continue
            if (!local && gn.isBlank() && o.optString("groupId").isNotBlank()) continue
            result.add(ApprovalItem(o.optString("id"), groupId, o.optString("text"), o.optString("status", "pending")))
        }
        return result
    }

    fun addApproval(context: Context, groupId: String, groupName: String, text: String): String? {
        if (text.isBlank()) return null
        val arr = loadArray(context, "approvals")
        val item = JSONObject().put("id", newId("appr")).put("groupId", groupId).put("groupName", groupName)
            .put("text", text.trim()).put("status", "pending")
        arr.put(item)
        saveArray(context, "approvals", arr)
        return marker("approval", item)
    }

    fun setApprovalStatus(context: Context, id: String, status: String, groupName: String = ""): String? {
        val arr = loadArray(context, "approvals")
        var changed: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == id) {
                o.put("status", status)
                if (o.optString("groupName").isBlank() && groupName.isNotBlank()) o.put("groupName", groupName)
                changed = o
            }
        }
        saveArray(context, "approvals", arr)
        return changed?.let { marker("approval", it) }
    }

    // ---- Stok konten ----
    fun contents(context: Context, groupName: String): List<ContentItem> {
        val arr = loadArray(context, "contents")
        val result = mutableListOf<ContentItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val gn = o.optString("groupName")
            if (gn.isNotBlank() && gn != groupName) continue
            result.add(ContentItem(o.optString("id"), o.optString("title"), o.optString("status", "Menunggu ACC")))
        }
        return result
    }

    fun addContent(context: Context, groupName: String, title: String): String? {
        if (title.isBlank()) return null
        val arr = loadArray(context, "contents")
        val item = JSONObject().put("id", newId("stok")).put("groupName", groupName)
            .put("title", title.trim()).put("status", "Menunggu ACC")
        arr.put(item)
        saveArray(context, "contents", arr)
        return marker("stok", item)
    }

    fun cycleContentStatus(context: Context, id: String, groupName: String = ""): String? {
        val order = listOf("Menunggu ACC", "Siap tayang", "Sudah tayang")
        val arr = loadArray(context, "contents")
        var changed: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == id) {
                val next = order[(order.indexOf(o.optString("status")) + 1).mod(order.size)]
                o.put("status", next)
                if (o.optString("groupName").isBlank() && groupName.isNotBlank()) o.put("groupName", groupName)
                changed = o
            }
        }
        saveArray(context, "contents", arr)
        return changed?.let { marker("stok", it) }
    }

    // ---- Transfer & daftar skill ----
    fun skills(context: Context, groupName: String): List<SkillItem> {
        val arr = loadArray(context, "skills")
        val result = mutableListOf<SkillItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val gn = o.optString("groupName")
            if (gn.isNotBlank() && gn != groupName) continue
            result.add(SkillItem(o.optString("id"), o.optString("name"), o.optString("content")))
        }
        return result
    }

    fun addSkill(context: Context, groupName: String, name: String, content: String): String? {
        if (name.isBlank() || content.isBlank()) return null
        val arr = loadArray(context, "skills")
        val item = JSONObject().put("id", newId("skill")).put("groupName", groupName)
            .put("name", name.trim()).put("content", content.trim())
        arr.put(item)
        saveArray(context, "skills", arr)
        // Isi skill sangat panjang tidak disinkronkan (dokumen Bridge
        // satu JSON bersama); tetap tersimpan lokal.
        return if (content.length <= 8000) marker("skill", item) else null
    }

    fun deleteSkill(context: Context, id: String, groupName: String = ""): String? {
        val arr = loadArray(context, "skills")
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) out.put(o)
        }
        saveArray(context, "skills", out)
        return marker("skill", JSONObject().put("id", id).put("groupName", groupName).put("deleted", true))
    }
}

// v1.9.126: update langsung dari aplikasi — cek rilis GitHub terbaru.
object UpdateChecker {
    private val executor = Executors.newSingleThreadExecutor()

    data class Result(val tag: String, val url: String, val isNewer: Boolean)

    fun check(currentVersion: String, onResult: (Result?) -> Unit) {
        executor.execute {
            val result = runCatching {
                val conn = URL("https://api.github.com/repos/vinoxda24/muse-multi/releases/latest")
                    .openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                val body = conn.inputStream.bufferedReader().readText()
                val obj = JSONObject(body)
                val tag = obj.optString("tag_name")
                var url = obj.optString("html_url")
                val assets = obj.optJSONArray("assets")
                if (assets != null && assets.length() > 0) {
                    val dl = assets.getJSONObject(0).optString("browser_download_url")
                    if (dl.isNotBlank()) url = dl
                }
                Result(tag, url, compare(tag.removePrefix("v"), currentVersion) > 0)
            }.getOrNull()
            android.os.Handler(android.os.Looper.getMainLooper()).post { onResult(result) }
        }
    }

    private fun compare(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = (pa.getOrElse(i) { 0 }) - (pb.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }
}
