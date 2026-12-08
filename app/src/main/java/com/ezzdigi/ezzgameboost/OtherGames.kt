package com.ezzdigi.ezzgameboost

import android.graphics.Color
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.LinearLayout
import org.json.JSONObject
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// Tab 9: "سرور گیمینگ سایر بازی‌ها". The page lives in assets/other-games.html.
// Free V2Ray links are taken from the public barry-far/V2ray-Config lists, tested 30 at a time
// (TCP), and a candidate is kept only after the tunnel's own end-to-end probe passes.

internal object OtherGamesState {
    @Volatile var busy = false
    @Volatile var cancel = false
    @Volatile var msg = ""
    @Volatile var game = ""
    @Volatile var ping = 0
    @Volatile var connectedId = ""
}

private val OG_FILES = arrayOf("Sub1.txt", "Sub3.txt", "Sub11.txt")
private const val OG_RAW = "https://raw.githubusercontent.com/barry-far/V2ray-Config/main/"
private const val OG_CDN = "https://cdn.jsdelivr.net/gh/barry-far/V2ray-Config@main/"
private const val OG_POOL = 900
private const val OG_BATCH = 30

internal fun MainActivity.buildOtherGames() {
    val web = WebView(this)
    web.setBackgroundColor(Color.TRANSPARENT)
    web.settings.javaScriptEnabled = true
    web.settings.domStorageEnabled = true
    web.settings.cacheMode = WebSettings.LOAD_DEFAULT
    web.settings.allowFileAccess = true
    web.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    web.isVerticalScrollBarEnabled = false
    web.isHorizontalScrollBarEnabled = false
    web.overScrollMode = android.view.View.OVER_SCROLL_NEVER
    web.webChromeClient = WebChromeClient()
    web.addJavascriptInterface(OtherGamesBridge(this), "Android")
    // The page is one fixed screen: the WebView takes exactly the visible height, so nothing scrolls.
    val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(560))
    content.addView(web, lp)
    scroll.post {
        val h = scroll.height - content.paddingTop - content.paddingBottom
        if (h > dp(300)) {
            lp.height = h
            web.layoutParams = lp
        }
    }
    web.loadUrl("file:///android_asset/other-games.html")
}

internal class OtherGamesBridge(private val activity: MainActivity) {
    @JavascriptInterface
    fun getState(): String {
        val st = OtherGamesState
        val on = !st.busy && st.connectedId.isNotEmpty() && V2VpnService.running && V2VpnService.activeId == st.connectedId
        if (!st.busy && st.connectedId.isNotEmpty() && !on && !V2VpnService.busy) {
            st.connectedId = ""
            st.msg = "اتصال قطع شد"
        }
        val state = if (st.busy) "busy" else if (on) "on" else "idle"
        return JSONObject()
            .put("state", state)
            .put("msg", st.msg)
            .put("game", st.game)
            .put("ping", st.ping)
            .toString()
    }

    @JavascriptInterface
    fun connect(game: String) {
        activity.runOnUiThread { activity.otherGamesConnect(game) }
    }

    @JavascriptInterface
    fun disconnect() {
        activity.runOnUiThread { activity.otherGamesDisconnect() }
    }
}

internal fun MainActivity.otherGamesDisconnect() {
    OtherGamesState.cancel = true
    OtherGamesState.connectedId = ""
    OtherGamesState.msg = "قطع شد"
    V2VpnService.requestStop(this)
}

internal fun MainActivity.otherGamesConnect(game: String) {
    val st = OtherGamesState
    if (st.busy) return
    if (WgState.up || WgState.wanted || wgBusy) {
        st.msg = "ابتدا Pro Gaming را قطع کن"
        return
    }
    if (V2VpnService.running || V2VpnService.busy) V2VpnService.requestStop(this)
    st.busy = true
    st.cancel = false
    st.msg = ""
    st.game = game
    st.ping = 0
    st.connectedId = ""
    Thread {
        try {
            ogRun()
        } catch (_: Throwable) {
            if (!OtherGamesState.cancel) OtherGamesState.msg = "خطا در اتصال؛ دوباره امتحان کن"
        } finally {
            OtherGamesState.busy = false
        }
    }.start()
}

private fun MainActivity.ogFetch(): List<V2Item> {
    val seen = HashSet<String>()
    val out = ArrayList<V2Item>()
    for (f in OG_FILES) {
        if (OtherGamesState.cancel) break
        var body: String? = null
        for (base in arrayOf(OG_RAW, OG_CDN)) {
            body = httpGet(base + f, 15000, 8_000_000)
            if (!body.isNullOrBlank()) break
        }
        var text = body ?: continue
        if (!text.contains("://")) text = v2Decode(text) ?: continue
        for (line in text.lineSequence()) {
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            val v = try { parseV2Link(l) } catch (_: Throwable) { null } ?: continue
            if (!v2Supported(v.proto)) continue
            if (v.host.isBlank() || v.port !in 1..65535) continue
            if (seen.add(v.proto + "|" + v.host + ":" + v.port)) out.add(v)
        }
    }
    out.shuffle()
    return out.take(OG_POOL)
}

// 0 = this candidate failed (try next), 1 = connected and verified, 2 = stop everything
private fun MainActivity.ogTry(c: V2Item): Int {
    val st = OtherGamesState
    if (V2VpnService.running || V2VpnService.busy) {
        V2VpnService.requestStop(this)
        Thread.sleep(700)
    }
    V2VpnService.lastError = ""
    V2VpnService.probe = ""
    runOnUiThread { connectV2(c) }

    var waited = 0
    var started = false
    while (waited < 60) {
        if (st.cancel) return ogAbort()
        Thread.sleep(500)
        waited++
        if (V2VpnService.running && !V2VpnService.busy) {
            started = true
            break
        }
        if (!V2VpnService.busy && !V2VpnService.running && V2VpnService.lastError.isNotBlank()) return ogFail()
    }
    if (!started) {
        V2VpnService.requestStop(this)
        st.msg = "اجازه‌ی VPN داده نشد یا سرویس شروع نشد"
        return 2
    }
    var p = 0
    while (p < 40) {
        if (st.cancel) return ogAbort()
        val pr = V2VpnService.probe
        if (pr.startsWith("✅")) {
            st.connectedId = V2VpnService.activeId
            st.ping = Regex("(\\d+)\\s*ms").find(pr)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            st.msg = ""
            return 1
        }
        if (pr.startsWith("⚠️") || !V2VpnService.running) return ogFail()
        Thread.sleep(500)
        p++
    }
    return ogFail()
}

private fun MainActivity.ogFail(): Int {
    V2VpnService.requestStop(this)
    Thread.sleep(500)
    return 0
}

private fun MainActivity.ogAbort(): Int {
    V2VpnService.requestStop(this)
    return 2
}

private fun MainActivity.ogRun() {
    val st = OtherGamesState
    val cands = ogFetch()
    if (st.cancel) return
    if (cands.isEmpty()) {
        st.msg = "لیست کانفیگ‌ها دریافت نشد؛ اینترنت را بررسی کن"
        return
    }
    val pool = Executors.newFixedThreadPool(OG_BATCH)
    try {
        var i = 0
        while (i < cands.size && !st.cancel) {
            val batch = cands.subList(i, minOf(i + OG_BATCH, cands.size))
            i += OG_BATCH
            val tasks = batch.map { c -> Callable { Pair(c, tcpPing(c.host, c.port, 2500)) } }
            val done = pool.invokeAll(tasks, 8, TimeUnit.SECONDS)
            val healthy = done.mapNotNull { f ->
                try { if (f.isCancelled) null else f.get() } catch (_: Throwable) { null }
            }.filter { it.second >= 0 }.sortedBy { it.second }
            for ((c, _) in healthy.take(5)) {
                if (st.cancel) return
                val r = ogTry(c)
                if (r == 1 || r == 2) return
            }
        }
    } finally {
        pool.shutdownNow()
    }
    if (!st.cancel) st.msg = "کانفیگ سالمی پیدا نشد؛ دوباره امتحان کن"
}
