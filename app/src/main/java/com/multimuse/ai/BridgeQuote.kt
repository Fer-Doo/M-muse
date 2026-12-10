package com.multimuse.ai

/**
 * v1.9.166: balas kutip dua arah lewat Bridge.
 * Format marker baris pertama: [kutip: Nama|isi pesan dikutip]
 * lalu baris berikutnya isi balasan. App merender marker sebagai
 * kotak kutipan di atas bubble, bukan teks mentah. Anggota Bridge
 * memakai format yang sama untuk mengutip Bos/anggota lain.
 */
object BridgeQuote {
    private val pattern = Regex(
        """^\[kutip:\s*([^|\]]+)\|(.*?)\]\s*\n?(.*)$""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    fun encode(label: String, quotedText: String, replyText: String): String {
        val safeLabel = label.replace("|", "/").replace("\n", " ").trim()
        val safeQuote = quotedText.replace("|", "/")
            .replace("]", ")").replace(Regex("\\s+"), " ").trim().take(200)
        return "[kutip: $safeLabel|$safeQuote]\n$replyText"
    }

    data class Parsed(val label: String, val quotedText: String, val text: String)

    /** Isi pesan tanpa marker kutip (untuk pratinjau/salin/kutip ulang). */
    fun displayText(text: String): String =
        parse(text)?.text?.takeIf { it.isNotBlank() } ?: parse(text)?.quotedText ?: text

    fun parse(text: String): Parsed? {
        val match = pattern.matchEntire(text.trim()) ?: return null
        return Parsed(
            label = match.groupValues[1].trim(),
            quotedText = match.groupValues[2].trim(),
            text = match.groupValues[3].trim()
        )
    }
}
