package com.multimuse.ai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

// v1.9.126: fitur tim Musenatix lokal — ruangan divisi, polling,
// approval izin, stok konten, transfer/daftar skill. Data JSON di
// SharedPreferences muse_multi_team (ikut backup).
data class DivisionRoom(val id: String, val name: String, val groupName: String)
data class PollOption(val text: String, val votes: Int)
data class TeamPoll(val id: String, val groupId: String, val question: String, val options: List<PollOption>)
data class ApprovalItem(val id: String, val groupId: String, val text: String, val status: String)
data class ContentItem(val id: String, val title: String, val status: String)
data class SkillItem(val id: String, val name: String, val content: String)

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

    // ---- Ruangan divisi ----
    fun divisions(context: Context): List<DivisionRoom> {
        val arr = loadArray(context, "divisions")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DivisionRoom(o.optString("id"), o.optString("name"), o.optString("groupName"))
        }
    }

    fun addDivision(context: Context, name: String, groupName: String) {
        if (name.isBlank()) return
        val arr = loadArray(context, "divisions")
        arr.put(JSONObject().put("id", newId("div")).put("name", name.trim()).put("groupName", groupName))
        saveArray(context, "divisions", arr)
    }

    fun deleteDivision(context: Context, id: String) {
        val arr = loadArray(context, "divisions")
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) out.put(o)
        }
        saveArray(context, "divisions", out)
    }

    // ---- Polling ----
    fun polls(context: Context, groupId: String): List<TeamPoll> {
        val arr = loadArray(context, "polls")
        val result = mutableListOf<TeamPoll>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("groupId") != groupId) continue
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

    fun addPoll(context: Context, groupId: String, question: String, options: List<String>) {
        val clean = options.map { it.trim() }.filter { it.isNotBlank() }
        if (question.isBlank() || clean.size < 2) return
        val arr = loadArray(context, "polls")
        val opts = JSONArray()
        clean.forEach { opts.put(JSONObject().put("text", it).put("votes", 0)) }
        arr.put(
            JSONObject().put("id", newId("poll")).put("groupId", groupId)
                .put("question", question.trim()).put("options", opts)
        )
        saveArray(context, "polls", arr)
    }

    fun votePoll(context: Context, pollId: String, optionIndex: Int) {
        val arr = loadArray(context, "polls")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != pollId) continue
            val opts = o.optJSONArray("options") ?: continue
            if (optionIndex in 0 until opts.length()) {
                val oo = opts.getJSONObject(optionIndex)
                oo.put("votes", oo.optInt("votes") + 1)
            }
        }
        saveArray(context, "polls", arr)
    }

    // ---- Approval izin ----
    fun approvals(context: Context, groupId: String): List<ApprovalItem> {
        val arr = loadArray(context, "approvals")
        val result = mutableListOf<ApprovalItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("groupId") != groupId) continue
            result.add(ApprovalItem(o.optString("id"), groupId, o.optString("text"), o.optString("status", "pending")))
        }
        return result
    }

    fun addApproval(context: Context, groupId: String, text: String) {
        if (text.isBlank()) return
        val arr = loadArray(context, "approvals")
        arr.put(
            JSONObject().put("id", newId("appr")).put("groupId", groupId)
                .put("text", text.trim()).put("status", "pending")
        )
        saveArray(context, "approvals", arr)
    }

    fun setApprovalStatus(context: Context, id: String, status: String) {
        val arr = loadArray(context, "approvals")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == id) o.put("status", status)
        }
        saveArray(context, "approvals", arr)
    }

    // ---- Stok konten ----
    fun contents(context: Context): List<ContentItem> {
        val arr = loadArray(context, "contents")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ContentItem(o.optString("id"), o.optString("title"), o.optString("status", "Menunggu ACC"))
        }
    }

    fun addContent(context: Context, title: String) {
        if (title.isBlank()) return
        val arr = loadArray(context, "contents")
        arr.put(JSONObject().put("id", newId("stok")).put("title", title.trim()).put("status", "Menunggu ACC"))
        saveArray(context, "contents", arr)
    }

    fun cycleContentStatus(context: Context, id: String) {
        val order = listOf("Menunggu ACC", "Siap tayang", "Sudah tayang")
        val arr = loadArray(context, "contents")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") == id) {
                val next = order[(order.indexOf(o.optString("status")) + 1).mod(order.size)]
                o.put("status", next)
            }
        }
        saveArray(context, "contents", arr)
    }

    // ---- Transfer & daftar skill ----
    fun skills(context: Context): List<SkillItem> {
        val arr = loadArray(context, "skills")
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SkillItem(o.optString("id"), o.optString("name"), o.optString("content"))
        }
    }

    fun addSkill(context: Context, name: String, content: String) {
        if (name.isBlank() || content.isBlank()) return
        val arr = loadArray(context, "skills")
        arr.put(JSONObject().put("id", newId("skill")).put("name", name.trim()).put("content", content.trim()))
        saveArray(context, "skills", arr)
    }

    fun deleteSkill(context: Context, id: String) {
        val arr = loadArray(context, "skills")
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("id") != id) out.put(o)
        }
        saveArray(context, "skills", out)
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
