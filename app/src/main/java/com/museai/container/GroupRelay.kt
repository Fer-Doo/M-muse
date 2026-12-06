package com.museai.container

import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/**
 * Driver estafet grup: mengoperasikan halaman chat muse.ai di dalam WebView
 * milik satu akun (mengisi composer, mengirim, lalu menunggu & mengambil
 * balasan) supaya akun-akun Muse bisa saling menanggapi di dalam grup.
 *
 * Selector pesan assistant memakai pola yang sama dengan observer kuota di
 * MuseWebViewManager yang sudah terbukti jalan di muse.ai.
 */
object GroupRelay {

    fun buildPrompt(
        groupName: String,
        memberLabel: String,
        memberNames: List<String>,
        entries: List<Pair<String, String>>
    ): String {
        val others = memberNames.filter { it != memberLabel }
        val transcript = entries.joinToString("\n\n") { (label, text) ->
            val shown = if (label == "Kamu") "Pengguna (pemilik grup)" else label
            "[$shown]: $text"
        }
        return buildString {
            append("Kamu adalah \"$memberLabel\", salah satu anggota diskusi grup \"$groupName\" ")
            append("bersama akun Muse lain")
            if (others.isNotEmpty()) {
                append(": ")
                append(others.joinToString(", "))
            }
            append(". Berikut pesan-pesan terbaru di grup:\n\n")
            append(transcript)
            append("\n\nSekarang giliranmu menanggapi. Tulis balasanmu sebagai satu pesan grup: ")
            append("tanggapi isi percakapan (setuju, bantah, atau tambahkan hal baru), ")
            append("singkat dan padat (maksimal sekitar 150 kata), tanpa sapaan pembuka yang berulang.")
        }
    }

    /** Menjalankan JS di WebView (thread utama) dan mengembalikan string hasilnya. */
    suspend fun evalJs(webView: WebView, script: String): String? =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                try {
                    webView.evaluateJavascript(script) { raw ->
                        if (cont.isActive) cont.resume(decodeJsString(raw))
                    }
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

    private fun decodeJsString(raw: String?): String? {
        if (raw == null || raw == "null") return null
        return runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull() ?: raw
    }

    /** "ready" bila kolom chat ditemukan, "login" bila terdeteksi halaman login, selain itu "no-composer". */
    suspend fun checkComposer(webView: WebView): String =
        evalJs(webView, CHECK_JS) ?: "no-composer"

    /** Mengisi composer dengan teks prompt. Hasil: "filled-textarea" / "filled-editable" / "no-composer". */
    suspend fun fillComposer(webView: WebView, text: String): String =
        evalJs(webView, FILL_JS.replace("__RELAY_TEXT__", JSONObject.quote(text))) ?: "no-composer"

    /** Menekan tombol kirim di dekat composer, atau Enter sebagai cadangan. Hasil: "clicked" / "enter" / "no-send". */
    suspend fun clickSend(webView: WebView): String =
        evalJs(webView, SEND_JS) ?: "no-send"

    data class PollResult(
        val assistantCount: Int,
        val lastText: String,
        val generating: Boolean
    )

    suspend fun pollAssistant(webView: WebView): PollResult? {
        val raw = evalJs(webView, POLL_JS) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            PollResult(
                assistantCount = obj.optInt("count", 0),
                lastText = obj.optString("lastText", ""),
                generating = obj.optBoolean("generating", false)
            )
        }.getOrNull()
    }

    private const val FIND_COMPOSER_FN = """
        function relayVis(el) {
          if (!el) return false;
          var r = el.getBoundingClientRect();
          var s = window.getComputedStyle(el);
          return r.width > 0 && r.height > 0 && s.display !== 'none' && s.visibility !== 'hidden';
        }
        function relayFindComposer() {
          var tas = Array.prototype.slice.call(document.querySelectorAll('textarea'));
          var tv = tas.filter(relayVis);
          if (tv.length) return tv[tv.length - 1];
          var ces = Array.prototype.slice.call(
            document.querySelectorAll('[contenteditable="true"], [contenteditable=""]')
          );
          var cv = ces.filter(relayVis);
          if (cv.length) return cv[cv.length - 1];
          return null;
        }
    """

    private val CHECK_JS = """
        (function() {
        $FIND_COMPOSER_FN
          if (relayFindComposer()) return 'ready';
          if (document.querySelector('input[type="password"]')) return 'login';
          var p = (location.pathname || '').toLowerCase();
          if (p.indexOf('login') !== -1 || p.indexOf('auth') !== -1) return 'login';
          return 'no-composer';
        })()
    """.trimIndent()

    private val FILL_JS = """
        (function() {
          var TEXT = __RELAY_TEXT__;
        $FIND_COMPOSER_FN
          var c = relayFindComposer();
          if (!c) return 'no-composer';
          try { c.focus(); } catch (e) {}
          if (c.tagName === 'TEXTAREA') {
            var setter = Object.getOwnPropertyDescriptor(
              window.HTMLTextAreaElement.prototype, 'value'
            ).set;
            setter.call(c, TEXT);
            c.dispatchEvent(new Event('input', { bubbles: true }));
            c.dispatchEvent(new Event('change', { bubbles: true }));
            return 'filled-textarea';
          }
          var sel = window.getSelection();
          try {
            var range = document.createRange();
            range.selectNodeContents(c);
            sel.removeAllRanges();
            sel.addRange(range);
          } catch (e) {}
          var ok = false;
          try { ok = document.execCommand('insertText', false, TEXT); } catch (e) {}
          if (!ok) {
            c.textContent = TEXT;
          }
          c.dispatchEvent(new InputEvent('input', {
            bubbles: true, inputType: 'insertText', data: TEXT
          }));
          return 'filled-editable';
        })()
    """.trimIndent()

    private val SEND_JS = """
        (function() {
        $FIND_COMPOSER_FN
          function isSendButton(b) {
            var t = (
              (b.getAttribute('aria-label') || '') + ' ' +
              (b.getAttribute('data-testid') || '') + ' ' +
              (b.getAttribute('title') || '')
            ).toLowerCase();
            if (t.indexOf('stop') !== -1) return false;
            return t.indexOf('send') !== -1 || t.indexOf('kirim') !== -1;
          }
          function findSendNear(root) {
            if (!root) return null;
            var btns = Array.prototype.slice.call(
              root.querySelectorAll('button, [role="button"]')
            ).filter(relayVis);
            for (var i = 0; i < btns.length; i++) {
              if (isSendButton(btns[i]) && !btns[i].disabled) return btns[i];
            }
            return null;
          }
          var c = relayFindComposer();
          var send = null;
          var node = c;
          for (var depth = 0; depth < 7 && node && !send; depth++) {
            send = findSendNear(node);
            node = node.parentElement;
          }
          if (!send) {
            send = findSendNear(document.body);
          }
          if (send) { send.click(); return 'clicked'; }
          if (c) {
            try { c.focus(); } catch (e) {}
            ['keydown', 'keypress', 'keyup'].forEach(function(type) {
              c.dispatchEvent(new KeyboardEvent(type, {
                key: 'Enter', code: 'Enter', keyCode: 13, which: 13,
                bubbles: true, cancelable: true
              }));
            });
            return 'enter';
          }
          return 'no-send';
        })()
    """.trimIndent()

    private val POLL_JS = """
        (function() {
          function relayVis(el) {
            if (!el) return false;
            var r = el.getBoundingClientRect();
            var s = window.getComputedStyle(el);
            return r.width > 0 && r.height > 0 && s.display !== 'none' && s.visibility !== 'hidden';
          }
          var SEL = '[aria-label*="Assistant message" i], [data-testid*="assistant-message" i]';
          var msgs = document.querySelectorAll(SEL);
          var last = msgs.length ? (msgs[msgs.length - 1].innerText || '') : '';
          var generating = false;
          var all = document.querySelectorAll('button, [role="button"]');
          for (var i = 0; i < all.length; i++) {
            var b = all[i];
            var t = (
              (b.getAttribute('aria-label') || '') + ' ' +
              (b.getAttribute('data-testid') || '')
            ).toLowerCase();
            if (t.indexOf('stop') !== -1 && relayVis(b)) { generating = true; break; }
          }
          return JSON.stringify({
            count: msgs.length,
            lastText: last.slice(0, 9000),
            generating: generating
          });
        })()
    """.trimIndent()
}
