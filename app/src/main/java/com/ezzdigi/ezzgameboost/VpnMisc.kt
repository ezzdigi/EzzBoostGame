package com.ezzdigi.ezzgameboost

import android.Manifest
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.ByteArrayInputStream
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.net.Uri
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.atomic.AtomicLong
import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

// ----- BRAND / ONBOARDING / MISC ----------------------------------------

internal fun MainActivity.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        toast("مرورگری برای باز کردن لینک پیدا نشد.")
    }
}

private const val APP_APK_URL =
    "https://github.com/ezzdigi/EzzBoostGame/releases/download/V2.2.0/EzzGameBOOST-V2.2.0.apk"

internal fun MainActivity.shareApp() {
    val i = Intent(Intent.ACTION_SEND)
    i.type = "text/plain"
    i.putExtra(
        Intent.EXTRA_TEXT,
        "EzzGameBOOST 🎮\n" +
            Tr.t("بهترین پینگ، بهترین ریجستری، تجربه‌ی بهترین بازی") + " ⚡\n\n" +
            Tr.t("دانلود:") + "\n" +
            APP_APK_URL
    )
    try {
        startActivity(Intent.createChooser(i, null))
    } catch (_: Exception) {
    }
}

internal fun MainActivity.setLang(l: String) {
    prefs.edit().putString("lang", l).apply()
    Tr.load(this)
    buildShell()
    showTab(tab)
}

@Suppress("DEPRECATION")
internal fun MainActivity.showOnboarding() {
    val rv = LinearLayout(this)
    rv.orientation = LinearLayout.VERTICAL
    rv.setBackgroundColor(bg0)
    rv.layoutDirection = if (Tr.en) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
    rv.setOnApplyWindowInsetsListener { v, insets ->
        v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
        insets
    }
    val sv = ScrollView(this)
    sv.isVerticalScrollBarEnabled = false
    val col = LinearLayout(this)
    col.orientation = LinearLayout.VERTICAL
    col.gravity = Gravity.CENTER_HORIZONTAL
    col.setPadding(dp(24), dp(28), dp(24), dp(24))

    val logoImg = android.widget.ImageView(this)
    logoImg.setImageResource(R.drawable.ezz_logo)
    logoImg.adjustViewBounds = true
    logoImg.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
    logoImg.alpha = 0f
    logoImg.scaleX = 0.7f
    logoImg.scaleY = 0.7f
    col.addView(logoImg, LinearLayout.LayoutParams(MATCH, WRAP))
    val floatAnim = android.animation.ObjectAnimator.ofFloat(logoImg, "translationY", 0f, -dp(8).toFloat()).apply {
        duration = 1800
        repeatCount = android.animation.ValueAnimator.INFINITE
        repeatMode = android.animation.ValueAnimator.REVERSE
        interpolator = android.view.animation.AccelerateDecelerateInterpolator()
    }
    logoImg.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {}
        override fun onViewDetachedFromWindow(v: View) {
            floatAnim.cancel()
        }
    })
    logoImg.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700)
        .setInterpolator(android.view.animation.OvershootInterpolator(1.4f))
        .withEndAction { floatAnim.start() }
        .start()
    col.addView(label("", 8f, muted), vlp(0, 6))

    val langRow = LinearLayout(this)
    langRow.orientation = LinearLayout.HORIZONTAL
    val l1 = LinearLayout.LayoutParams(WRAP, WRAP)
    l1.marginEnd = dp(8)
    langRow.addView(chip("فارسی", !Tr.en, false) {
        prefs.edit().putString("lang", "fa").apply()
        Tr.load(this)
        showOnboarding()
    }, l1)
    langRow.addView(chip("English", Tr.en, false) {
        prefs.edit().putString("lang", "en").apply()
        Tr.load(this)
        showOnboarding()
    })
    val lrp = LinearLayout.LayoutParams(WRAP, WRAP)
    lrp.topMargin = dp(14)
    col.addView(langRow, lrp)

    val graffiti = GraffitiView(
        this,
        listOf(
            Tr.t("نوسان پینگ پایین"),
            Tr.t("ریجستر عالی"),
            Tr.t("مناسب برای همه"),
            Tr.t("بازی‌های آنلاین"),
            Tr.t(" لذت بازی با"),
            "EzzGameBoost"
        ),
        intArrayOf(
            Color.rgb(0, 229, 255),
            Color.rgb(255, 46, 147),
            Color.rgb(255, 210, 31),
            Color.rgb(255, 210, 31),
            Color.rgb(57, 255, 20),
            accent
        ),
        !Tr.en
    )
    val priv = label(
        " برای بهبود بازیهای آنلاین تلاش میکنه تجربه بازی بهتری داشته باشید EzzGameBoost تیم سازنده: .",
        11.5f, muted
    )
    priv.gravity = Gravity.CENTER
    // The welcome text sits in a frosted-glass card: translucent gradient fill + thin light edge.
    val lightTheme = resolveLight()
    val glass = LinearLayout(this)
    glass.orientation = LinearLayout.VERTICAL
    glass.gravity = Gravity.CENTER_HORIZONTAL
    val glassBg = android.graphics.drawable.GradientDrawable(
        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
        if (lightTheme) intArrayOf(Color.argb(190, 255, 255, 255), Color.argb(100, 255, 255, 255))
        else intArrayOf(Color.argb(64, 255, 255, 255), Color.argb(20, 255, 255, 255))
    )
    glassBg.cornerRadius = dp(22).toFloat()
    glassBg.setStroke(dp(1), if (lightTheme) Color.argb(60, 0, 0, 0) else Color.argb(80, 255, 255, 255))
    glass.background = glassBg
    glass.setPadding(dp(14), dp(6), dp(14), dp(14))
    glass.addView(graffiti, LinearLayout.LayoutParams(MATCH, WRAP))
    glass.addView(priv, vlp(8, 0))
    col.addView(glass, vlp(18, 14))
    col.addView(button("شروع") {
        prefs.edit().putBoolean("onboarded", true).apply()
        startMain()
    }, LinearLayout.LayoutParams(MATCH, WRAP))
    sv.addView(col, ViewGroup.LayoutParams(MATCH, WRAP))
    rv.addView(sv, LinearLayout.LayoutParams(MATCH, MATCH))
    setContentView(rv)
}

// ----- VPN: WireGuard configs + custom DNS -----------------------------

internal fun MainActivity.cfgDir(kind: String): java.io.File {
    val d = java.io.File(filesDir, kind)
    if (!d.exists()) d.mkdirs()
    return d
}

internal fun MainActivity.listCfg(kind: String): List<String> {
    val files = cfgDir(kind).listFiles() ?: return emptyList()
    val names = ArrayList<String>()
    for (f in files) if (f.isFile) names.add(f.name)
    names.sort()
    return names
}

internal fun MainActivity.readCfg(kind: String, file: String): String =
    try {
        java.io.File(cfgDir(kind), file).readText()
    } catch (_: Exception) {
        ""
    }

internal fun MainActivity.writeCfg(kind: String, file: String, text: String) {
    java.io.File(cfgDir(kind), file).writeText(text)
}

internal fun MainActivity.deleteCfg(kind: String, file: String) {
    try {
        java.io.File(cfgDir(kind), file).delete()
    } catch (_: Exception) {
    }
}

internal fun MainActivity.cleanName(raw: String, fallback: String): String {
    var n = raw.trim().substringBeforeLast(".conf").substringBeforeLast(".txt").substringBeforeLast(".ezz")
    n = n.replace(Regex("[^A-Za-z0-9_=+-]"), "_").trim('_')
    if (n.isEmpty()) n = fallback
    return n.take(15)
}

internal fun MainActivity.uniqueFile(kind: String, base: String, ext: String): String {
    var n = base
    var i = 1
    while (java.io.File(cfgDir(kind), n + ext).exists()) {
        val suffix = i.toString()
        n = base.take(15 - suffix.length - 1) + "_" + suffix
        i++
    }
    return n + ext
}

internal fun MainActivity.wgEndpoint(text: String): String {
    for (line in text.lines()) {
        val l = line.trim()
        if (l.startsWith("Endpoint", ignoreCase = true)) return l.substringAfter("=").trim()
    }
    return ""
}

internal fun MainActivity.clipText(): String {
    return try {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val c = cm.primaryClip
        if (c != null && c.itemCount > 0) c.getItemAt(0).coerceToText(this).toString() else ""
    } catch (_: Exception) {
        ""
    }
}

internal fun MainActivity.pickFile(code: Int) {
    val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
    i.addCategory(Intent.CATEGORY_OPENABLE)
    i.type = "*/*"
    try {
        startActivityForResult(i, code)
    } catch (_: Exception) {
        toast("فایل‌منیجر پیدا نشد.")
    }
}

internal fun MainActivity.displayName(uri: Uri): String {
    var name = ""
    try {
        val c = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        if (c != null) {
            if (c.moveToFirst()) name = c.getString(0) ?: ""
            c.close()
        }
    } catch (_: Exception) {
    }
    return name
}

internal fun MainActivity.readUriBytes(uri: Uri): ByteArray? = try {
    contentResolver.openInputStream(uri)?.use { st ->
        val bytes = st.readBytes()
        if (bytes.size > 262144) null else bytes
    }
} catch (_: Exception) {
    null
}

// Shared text reader used by WireGuard, DNS WireGuard and V2 imports.
// Supports ordinary text files plus EzzDigi's encrypted .ezz package.
internal fun MainActivity.readUriText(uri: Uri): String? {
    val bytes = readUriBytes(uri) ?: return null
    val name = displayName(uri).lowercase(Locale.ROOT)
    val isEzz = name.endsWith(".ezz") ||
        (bytes.size >= 4 && bytes[0] == 'E'.code.toByte() && bytes[1] == 'Z'.code.toByte() &&
            bytes[2] == 'Z'.code.toByte() && bytes[3] == '1'.code.toByte())
    return if (isEzz) {
        EzzLock.openPackage(bytes) ?: try {
            val legacy = String(bytes, Charsets.UTF_8)
            if (EzzLock.isSealed(legacy)) EzzLock.open(legacy) else null
        } catch (_: Exception) {
            null
        }
    } else {
        String(bytes, Charsets.UTF_8)
    }
}

internal fun MainActivity.importFromUri(uri: Uri) {
    val nm = displayName(uri)
    runBg {
        val bytes = readUriBytes(uri)
        val lowerName = nm.lowercase(java.util.Locale.ROOT)
        val isEzz = lowerName.endsWith(".ezz") ||
            (bytes != null && bytes.size >= 4 &&
                bytes[0] == 'E'.code.toByte() && bytes[1] == 'Z'.code.toByte() &&
                bytes[2] == 'Z'.code.toByte() && bytes[3] == '1'.code.toByte())
        val text = if (bytes == null) null else if (isEzz) {
            // Support both the binary EzzDigi package and the legacy textual EZZ1: export.
            val binary = EzzLock.openPackage(bytes)
            binary ?: try {
                val legacy = String(bytes, Charsets.UTF_8)
                if (EzzLock.isSealed(legacy)) EzzLock.open(legacy) else null
            } catch (_: Exception) { null }
        } else {
            String(bytes, Charsets.UTF_8)
        }
        ui {
            if (text == null || text.isBlank()) {
                toast("فایل خوانده نشد، رمزگشایی نشد یا فرمت آن پشتیبانی نمی‌شود.")
            } else if (listCfg("wg").size >= 20) {
                toast(Tr.t("حداکثر ۲۰ کانفیگ وایرگارد قابل ذخیره است."))
            } else {
                importWg(text, if (importName.isNotBlank()) importName else nm) { vpnRender?.invoke() }
            }
        }
    }
}

internal fun MainActivity.importWg(raw: String, wantedName: String, onDone: () -> Unit) {
    // "EZZ1:" configs built in the "ساخت کانفیگ" tab are opened here (and only here).
    val text = wgNormalizeEndpointConfig(if (EzzLock.isSealed(raw)) (EzzLock.open(raw) ?: "") else raw)
    runBg {
        var err = ""
        try {
            wgParseCheck(text)
        } catch (e: Throwable) {
            err = (e.message ?: e.javaClass.simpleName).take(120)
        }
        ui {
            if (err.isNotEmpty()) {
                toast(Tr.t("کانفیگ وایرگارد نامعتبر است:") + " " + err)
            } else {
                val file = uniqueFile("wg", cleanName(wantedName, "wg"), ".conf")
                // Store the normalized config so a hostname Endpoint is preserved consistently.
                writeCfg("wg", file, text)
                toast(Tr.t("کانفیگ ذخیره شد"))
                onDone()
            }
        }
    }
}

// ----- WireGuard config test ----------------------------------------------

class WgTestTun : Tunnel {
    override fun getName(): String = "ezztest"
    override fun onStateChange(newState: Tunnel.State) {
    }
}

internal fun MainActivity.wgScopeToPackages(text: String, pkgs: List<String>): String? {
    val out = ArrayList<String>()
    var inserted = false
    for (line in text.split("\n")) {
        val t = line.trim()
        val low = t.lowercase()
        if (low.startsWith("includedapplications") || low.startsWith("excludedapplications")) continue
        out.add(line)
        if (!inserted && t.equals("[Interface]", ignoreCase = true)) {
            out.add("IncludedApplications = " + pkgs.joinToString(", "))
            inserted = true
        }
    }
    if (!inserted) return null
    val joined = out.joinToString("\n")
    val runtimeConfig = if (wgIsDnsOnly(joined)) wgDnsOnlyConfig(joined) else wgTuneForGaming(wgEnsureKeepalive(wgEnsureFullRoute(joined)))
    // Resolve DNS Endpoint hosts before bringing up the tunnel, while keeping the imported file intact.
    return wgResolveEndpoints(runtimeConfig)
}

internal fun MainActivity.testWg(base: String, speed: Boolean = true) {
    if (wgBusy || dnsBenchRunning) return
    if (WgState.up || V2VpnService.running || V2VpnService.busy || DnsVpnService.running) {
        wgTestRes[base] = "⚠️ اول اتصال فعلی (وایرگارد یا V2Ray) را قطع کن، بعد تست کن."
        vpnRender?.invoke()
        return
    }
    val prep = try {
        VpnService.prepare(this)
    } catch (_: Exception) {
        null
    }
    if (prep != null) {
        pendingWgTest = base
        pendingWgTestSpeed = speed
        try {
            startActivityForResult(prep, 4760)
        } catch (_: Exception) {
            toast("این دستگاه از VPN محلی پشتیبانی نمی‌کند.")
        }
    } else {
        runWgTest(base, speed)
    }
}

// Brings the tunnel up for this app only (never the whole phone), sends a small
// request through it and reports whether the server answered.
// Blocking: brings the config up for this app only, sends one small request through it and
// brings it down again. Returns a one-line result. Call from a background thread.
internal fun MainActivity.wgSelfCheck(text: String, fast: Boolean = false, speed: Boolean = false): String {
    var result = ""
    var stop: (() -> Unit)? = null
    var waitHs: ((Long) -> Boolean)? = null
    try {
        val scoped = wgScopeToPackages(text, listOf(packageName))
        if (scoped == null) {
            result = "❌ کانفیگ ساختار معتبر ندارد."
        } else {
            if (isAwgConfig(scoped)) {
                val cfg = AwgEngine.parse(scoped)
                val be = AwgEngine.backend(applicationContext)
                val tun = AwgTestTun()
                be.setState(tun, org.amnezia.awg.backend.Tunnel.State.UP, cfg)
                stop = { be.setState(tun, org.amnezia.awg.backend.Tunnel.State.DOWN, null) }
                waitHs = { ms -> awgWaitHandshake(be, tun, ms) }
            } else {
                val cfg = Config.parse(ByteArrayInputStream(scoped.toByteArray(Charsets.UTF_8)))
                val be = wgBackendGet()
                val tun = WgTestTun()
                be.setState(tun, Tunnel.State.UP, cfg)
                stop = { be.setState(tun, Tunnel.State.DOWN, null) }
                waitHs = { ms -> waitWgHandshake(be, tun, ms) }
            }
            // First tell apart "server never answered" from "tunnel is up but carries nothing".
            // A DNS-only config has no server: it passes as soon as the tunnel is up.
            val dnsOnly = wgIsDnsOnly(scoped)
            val hsOk = dnsOnly || (waitHs?.invoke(if (fast) { if (isAwgConfig(scoped)) 6500L else 5000L } else { if (isAwgConfig(scoped)) 12000L else 9000L }) ?: false)
            var ms = -1L
            // Fast Gaming Pro batch: one endpoint and a short timeout; manual checks keep the fallback.
            val urls = if (fast) listOf("https://1.1.1.1/cdn-cgi/trace") else listOf("https://1.1.1.1/cdn-cgi/trace", "https://api.ipify.org")
            for (u in (if (dnsOnly) emptyList() else urls)) {
                val t0 = System.currentTimeMillis()
                val timeout = if (fast) 2500 else 4000
                val b = httpGet(u, if (fast) timeout else 6000, timeout)
                if (b != null) {
                    ms = System.currentTimeMillis() - t0
                    break
                }
            }
            result = if (dnsOnly) {
                "✅ وصل است"
            } else if (!hsOk) {
                "❌ سرور جواب نمی‌دهد (هندشیک نشد: Endpoint، کلید یا پورت UDP را چک کن)"
            } else if (ms >= 0) {
                "✅ وصل است · پینگ تقریبی ${ms} ms"
            } else {
                "⚠️ تونل برقرار شد ولی اینترنت از آن رد نمی‌شود (DNS یا فیلتر سرور)"
            }
            // Quick Gaming Pro check: reuse the single successful probe above; do not run
            // a second batch of ping/loss samples for every server.
            if (!dnsOnly && hsOk && ms >= 0 && !speed) {
                result += "\n📊 Ping: $ms ms"
            } else if (!dnsOnly && hsOk && ms >= 0 && speed) {
                result += "\n" + wgSpeedReport()
            }
        }
    } catch (e: Throwable) {
        result = "❌ " + hideAddr((e.message ?: e.javaClass.simpleName).take(120))
    }
    val st = stop
    if (st != null) {
        try {
            st()
        } catch (_: Throwable) {
        }
        // Keep sequential batch checks safe while avoiding a long idle delay after each fast probe.
        try {
            Thread.sleep(if (fast) 500 else 2000)
        } catch (_: Throwable) {
        }
    }
    return result
}

internal fun MainActivity.testWgBatch(bases: List<String>) {
    if (bases.isEmpty()) { toast("کانفیگ اشتراکی برای تست وجود ندارد."); return }
    if (wgBusy || WgState.up || V2VpnService.running || V2VpnService.busy || DnsVpnService.running || dnsBenchRunning) {
        toast("برای تست گروهی، ابتدا اتصال فعال را قطع کن.")
        return
    }
    val prep = try { VpnService.prepare(this) } catch (_: Exception) { null }
    if (prep != null) {
        pendingWgBatch = ArrayList(bases)
        try { startActivityForResult(prep, 4761) }
        catch (_: Exception) { pendingWgBatch = null; toast("این دستگاه از VPN محلی پشتیبانی نمی‌کند.") }
    } else runWgBatch(bases)
}

internal fun MainActivity.runWgBatch(bases: List<String>) {
    if (wgBusy || WgState.up || V2VpnService.running || V2VpnService.busy || DnsVpnService.running || dnsBenchRunning) {
        toast("برای تست گروهی، ابتدا همه اتصال‌های VPN را قطع کن.")
        return
    }
    wgBusy = true
    bases.forEach { wgTestRes[it] = "⏳ در صف تست گروهی…" }
    vpnRefresh?.invoke()
    runBg {
        for (base in bases) {
            val cfg = readCfg("wg", "$base.conf")
            val result = if (cfg.isBlank()) "❌ فایل کانفیگ پیدا نشد." else wgSelfCheck(cfg, true, false)
            wgTestRes[base] = result
            ui { vpnRefresh?.invoke() }
        }
        ui {
            wgBusy = false
            vpnRender?.invoke()
            homeRefresh?.invoke()
            toast("تست همه کانفیگ‌ها تمام شد.")
        }
    }
}

internal fun MainActivity.runWgTest(base: String, speed: Boolean = true) {
    if (wgBusy || WgState.up || V2VpnService.running || V2VpnService.busy || DnsVpnService.running || dnsBenchRunning) {
        toast("برای تست کانفیگ، ابتدا همه اتصال‌های VPN را قطع کن.")
        return
    }
    val text = readCfg("wg", base + ".conf")
    if (text.isEmpty()) {
        toast("کانفیگ پیدا نشد.")
        return
    }
    wgBusy = true
    wgTestRes[base] = if (speed) "⏳ در حال تست (پکت‌لاس و سرعت؛ حدود ۳۰ ثانیه)…" else "⏳ در حال تست…"
    vpnRefresh?.invoke()
    runBg {
        val result = wgSelfCheck(text, false, speed)
        WgState.up = false
        WgState.activeName = ""
        ui {
            wgBusy = false
            wgTestRes[base] = result
            vpnRender?.invoke()
            homeRefresh?.invoke()
        }
    }
}

// AmneziaWG configs carry obfuscation keys (Jc, Jmin, S1, H1, I1 ...) that the standard
// WireGuard library cannot parse; they run on the AmneziaWG backend (Awg.kt).
internal fun isAwgConfig(text: String): Boolean {
    val keys = setOf("jc", "jmin", "jmax", "s1", "s2", "s3", "s4", "h1", "h2", "h3", "h4", "i1", "i2", "i3", "i4", "i5", "j1", "j2", "j3", "itime")
    for (ln in text.lines()) {
        val k = ln.substringBefore('=').trim().lowercase()
        if (ln.contains('=') && keys.contains(k)) return true
    }
    return false
}

// ----- Default online gaming-server list (wireguard.json in the repo) -----

internal fun MainActivity.importDefaultWgList(silent: Boolean = false, onDone: () -> Unit) {
    if (!silent) toast("در حال دریافت سرورهای گیمینگ…")
    runBg {
        var body: String? = null
        for (u in listUrls("wireguard.json")) {
            val b = httpGet(u, 6000, 1500000)
            if (b != null && b.trimStart().startsWith("{")) {
                body = b
                break
            }
            if (b != null) lastHttpErr = "فایل JSON نیست"
        }
        var added = 0
        var awg = 0
        var err = ""
        val listed = ArrayList<String>()
        if (body == null) {
            err = "لیست سرورها دریافت نشد. (" + lastHttpErr + ")"
        } else {
            try {
                val arr = org.json.JSONObject(body).getJSONArray("configs")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val nm = o.optString("name")
                    var text = wgNormalizeEndpointConfig(o.optString("conf").replace("\\n", "\n"))
                    val url = o.optString("url")
                    if (text.isEmpty() && url.isNotEmpty()) text = httpGet(githubRawUrl(url), 10000, 262144) ?: ""
                    if (!text.contains("[Interface]")) continue
                    try {
                        wgParseCheck(text)
                    } catch (_: Throwable) {
                        if (isAwgConfig(text)) awg++
                        continue
                    }
                    val base = cleanName(nm, "wg")
                    // never overwrite an account server with a free one of the same name
                    if (subWgNameSet().contains(base)) continue
                    listed.add(base)
                    val exists = java.io.File(cfgDir("wg"), base + ".conf").exists()
                    if (!exists && listCfg("wg").size >= 20) continue
                    writeCfg("wg", base + ".conf", text)
                    added++
                }
            } catch (_: Throwable) {
                err = "لیست سرورها معتبر نیست."
            }
            if (added == 0 && err.isEmpty()) {
                err = if (awg > 0) {
                    awg.toString() + " کانفیگ AmneziaWG پیدا شد ولی پارامترهای آن (Jc/S1/H1/…) معتبر نبود."
                } else {
                    "سرور گیمینگ معتبری پیدا نشد."
                }
            }
        }
        ui {
            if (listed.isNotEmpty()) markNewKeys("wg", listed)
            if (silent) {
                if (added > 0) onDone()
            } else if (added > 0) {
                toast(added.toString() + " " + Tr.t("کانفیگ اضافه شد"))
                onDone()
            } else {
                toast(err)
            }
        }
    }
}

// ----- Import WireGuard configs from GitHub -------------------------------

internal fun githubRawUrl(u: String): String {
    var s = u.trim()
    if (!s.startsWith("http")) s = "https://" + s
    val isGh = s.contains("://github.com/") || s.contains("://gist.github.com/")
    if (isGh) s = s.substringBefore("#").substringBefore("?")
    val m = Regex("^https?://github\\.com/([^/]+)/([^/]+)/(?:blob|raw)/(.+)$").find(s)
    if (m != null) {
        return "https://raw.githubusercontent.com/" + m.groupValues[1] + "/" + m.groupValues[2] + "/" + m.groupValues[3]
    }
    val g = Regex("^https?://gist\\.github\\.com/([^/]+)/([0-9a-fA-F]+)").find(s)
    if (g != null) {
        return "https://gist.githubusercontent.com/" + g.groupValues[1] + "/" + g.groupValues[2] + "/raw"
    }
    return s
}

internal fun MainActivity.importFromGithub(url: String, wantedName: String, onDone: () -> Unit) {
    val u = url.trim()
    if (u.isEmpty()) {
        toast("لینک GitHub را وارد کن.")
        return
    }
    if (listCfg("wg").size >= 20) {
        toast(Tr.t("حداکثر ۲۰ کانفیگ وایرگارد قابل ذخیره است."))
        return
    }
    toast("در حال دریافت از GitHub…")
    runBg {
        var added = 0
        var err = ""
        try {
            val files = ArrayList<Pair<String, String>>()
            val clean = u.substringBefore("#").substringBefore("?").trimEnd('/')
            val m = Regex("^(?:https?://)?github\\.com/([^/]+)/([^/]+?)(?:\\.git)?(?:/tree/([^/]+)(?:/(.*))?)?$").find(clean)
            if (m != null) {
                val dir = m.groupValues[4].replace(" ", "%20")
                var api = "https://api.github.com/repos/" + m.groupValues[1] + "/" + m.groupValues[2] + "/contents"
                if (dir.isNotEmpty()) api += "/" + dir
                if (m.groupValues[3].isNotEmpty()) api += "?ref=" + m.groupValues[3]
                val body = httpGet(api, 10000, 1500000)
                if (body == null) {
                    err = "لیست فایل‌ها از GitHub دریافت نشد. (" + lastHttpErr + ")"
                } else {
                    val arr = org.json.JSONArray(body)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val nm = o.optString("name")
                        val dl = o.optString("download_url")
                        if (o.optString("type") == "file" && nm.endsWith(".conf", ignoreCase = true) && dl.isNotEmpty()) {
                            files.add(Pair(nm, dl))
                        }
                    }
                    if (files.isEmpty()) err = "هیچ فایل .conf در این مسیر پیدا نشد."
                }
            } else {
                val raw = githubRawUrl(u)
                files.add(Pair(raw.substringAfterLast('/').substringBefore('?'), raw))
            }
            var failed = 0
            var awgN = 0
            for (f in files) {
                if (listCfg("wg").size >= 20) break
                val downloaded = httpGet(f.second, 10000, 262144)
                val text = downloaded?.let { wgNormalizeEndpointConfig(it) }
                if (text == null || !text.contains("[Interface]", ignoreCase = true)) {
                    failed++
                    continue
                }
                try {
                    wgParseCheck(text)
                } catch (_: Throwable) {
                    if (isAwgConfig(text)) awgN++ else failed++
                    continue
                }
                val nm = if (files.size == 1 && wantedName.isNotBlank()) wantedName else f.first
                writeCfg("wg", uniqueFile("wg", cleanName(nm, "wg"), ".conf"), text)
                added++
            }
            if (added == 0 && err.isEmpty()) {
                err = if (awgN > 0) {
                    "کانفیگ AmneziaWG پیدا شد ولی پارامترهای آن (Jc/S1/H1/…) معتبر نبود."
                } else if (failed > 0) {
                    "کانفیگ معتبر وایرگارد پیدا نشد."
                } else {
                    "دریافت از GitHub ناموفق بود."
                }
            }
        } catch (e: Throwable) {
            if (err.isEmpty()) err = "دریافت از GitHub ناموفق بود."
        }
        ui {
            if (added > 0) {
                toast(added.toString() + " " + Tr.t("کانفیگ اضافه شد"))
                onDone()
            } else {
                toast(err)
            }
        }
    }
}

// ----- Custom DNS (IPv4 / IPv6) -------------------------------------------

internal fun MainActivity.isIpv4(s: String): Boolean {
    val p = s.split(".")
    if (p.size != 4) return false
    for (x in p) {
        if (x.isEmpty() || x.length > 3) return false
        val n = x.toIntOrNull() ?: return false
        if (n < 0 || n > 255) return false
    }
    return true
}

internal fun MainActivity.isIpv6(s: String): Boolean {
    if (!s.contains(":")) return false
    if (!Regex("^[0-9a-fA-F:.]+\$").matches(s)) return false
    return try {
        InetAddress.getByName(s) is java.net.Inet6Address
    } catch (_: Exception) {
        false
    }
}

internal fun MainActivity.customDnsLines(): List<List<String>> {
    val raw = prefs.getString("customDns", "") ?: ""
    val out = ArrayList<List<String>>()
    for (line in raw.split("\n")) {
        if (line.isBlank()) continue
        val p = line.split("\t")
        if (p.size >= 5) out.add(p)
    }
    return out
}

internal fun MainActivity.writeCustomDns(lines: List<List<String>>) {
    prefs.edit().putString("customDns", lines.joinToString("\n") { it.joinToString("\t") }).apply()
    dnsCache = null
}

internal fun MainActivity.testDnsAddrs(addrs: List<Pair<String, String>>, onDone: (String) -> Unit) {
    runBg {
        val sb = StringBuilder()
        for (a in addrs) {
            var best = -1
            for (k in 0 until 2) {
                val ms = dnsPingMs(a.second, 2000)
                if (ms >= 0 && (best < 0 || ms < best)) best = ms
            }
            sb.append(a.first).append(":  ").append(a.second).append("  →  ")
            sb.append(if (best >= 0) "$best ms ✅" else "✕").append("\n")
        }
        ui { onDone(sb.toString().trim()) }
    }
}

// True once the server has answered the handshake. PersistentKeepalive makes the tunnel start one
// right away, so no handshake within a few seconds means wrong endpoint/key or a closed UDP port.
internal fun wgLatestHandshake(be: GoBackend, tun: Tunnel): Long {
    var best = 0L
    try {
        val st = be.getStatistics(tun)
        for (k in st.peers()) {
            val ps = st.peer(k)
            if (ps != null && ps.latestHandshakeEpochMillis() > best) best = ps.latestHandshakeEpochMillis()
        }
    } catch (_: Throwable) {
    }
    return best
}

internal fun waitWgHandshake(be: GoBackend, tun: Tunnel, timeoutMs: Long): Boolean {
    val end = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < end) {
        if (wgLatestHandshake(be, tun) > 0L) return true
        try {
            Thread.sleep(500)
        } catch (_: Throwable) {
        }
    }
    return false
}

// One line for the active row: how often the watchdog had to bring the tunnel back, and why.
internal fun wgHealthInfo(): String =
    if (WgState.reconnects > 0 || WgState.lastDrop.isNotEmpty()) {
        "\n🔁 " + WgState.reconnects + " بار دوباره وصل شد" +
            (if (WgState.lastDrop.isNotEmpty()) " • " + WgState.lastDrop else "")
    } else {
        ""
    }

internal fun MainActivity.wgBackendGet(): GoBackend {
    var b = wgBackend
    if (b == null) {
        b = GoBackend(applicationContext)
        wgBackend = b
    }
    return b
}

internal fun MainActivity.connectWg(base: String) {
    if (V2VpnService.running || V2VpnService.busy || DnsVpnService.running || dnsBenchRunning) {
        toast("برای جلوگیری از اختلال، ابتدا اتصال VPN فعلی را قطع کن؛ سپس Pro Gaming را وصل کن.")
        return
    }
    if (wgBusy) return
    pendingWg = base
    val prep = try {
        VpnService.prepare(this)
    } catch (_: Exception) {
        null
    }
    if (prep != null) {
        try {
            startActivityForResult(prep, 4720)
        } catch (_: Exception) {
            toast("این دستگاه از VPN محلی پشتیبانی نمی‌کند.")
        }
    } else {
        doConnectWg(base)
    }
}

internal fun MainActivity.doConnectWg(base: String) {
    val text = readCfg("wg", base + ".conf")
    if (text.isEmpty()) {
        toast("کانفیگ پیدا نشد.")
        return
    }
    wgBusy = true
    toast(Tr.t("در حال اتصال به") + " " + base + "…")
    vpnRefresh?.invoke()
    WgState.wanted = false
    runBg {
        var err = ""
        var noGames = false
        var noReply = false
        var isAwg = false
        var dnsOnly = false
        try {
            val scoped = try {
                wgScopedConfig(base, text)
            } catch (_: Throwable) {
                null
            }
            if (scoped == null) {
                noGames = true
            } else {
                isAwg = isAwgConfig(scoped)
                dnsOnly = wgIsDnsOnly(scoped)
                // Only one tunnel at a time, whichever engine it runs on.
                wgStopCurrent()
                var replied: Boolean
                if (isAwg) {
                    val cfg = AwgEngine.parse(scoped)
                    val be = AwgEngine.backend(applicationContext)
                    val tun = AwgTun(base)
                    be.setState(tun, org.amnezia.awg.backend.Tunnel.State.UP, cfg)
                    // Junk packets make the first handshake a little slower than plain WireGuard.
                    replied = dnsOnly || awgWaitHandshake(be, tun, 12000L)
                    if (replied) {
                        AwgEngine.tunnel = tun
                    } else {
                        try {
                            be.setState(tun, org.amnezia.awg.backend.Tunnel.State.DOWN, null)
                        } catch (_: Throwable) {
                        }
                        AwgEngine.tunnel = null
                    }
                } else {
                    val cfg = Config.parse(ByteArrayInputStream(scoped.toByteArray(Charsets.UTF_8)))
                    val be = wgBackendGet()
                    val tun = WgTun(base)
                    be.setState(tun, Tunnel.State.UP, cfg)
                    replied = dnsOnly || waitWgHandshake(be, tun, 9000L)
                    if (replied) {
                        wgTunnel = tun
                    } else {
                        try {
                            be.setState(tun, Tunnel.State.DOWN, null)
                        } catch (_: Throwable) {
                        }
                        wgTunnel = null
                    }
                }
                if (!replied) {
                    // Do not show "connected" for a tunnel that carries nothing.
                    WgState.up = false
                    WgState.activeName = ""
                    WgState.awg = false
                    WgState.dnsOnly = false
                    noReply = true
                } else {
                    // the other engine holds no tunnel any more
                    if (isAwg) wgTunnel = null else AwgEngine.tunnel = null
                    WgState.awg = isAwg
                    WgState.dnsOnly = dnsOnly
                    WgState.activeName = base
                    WgState.up = true
                    WgState.baseName = base
                    WgState.cfgText = scoped
                    WgState.upSince = System.currentTimeMillis()
                    WgState.attempts = 0
                    WgState.reconnects = 0
                    WgState.lastDrop = ""
                    WgState.wanted = true
                    // keep the process alive (foreground) while the tunnel is up
                    try {
                        startForegroundService(Intent(this, WgKeepService::class.java).putExtra("name", base))
                    } catch (_: Throwable) {
                    }
                    try {
                        val pk = wgIncludePackages(base)
                        val labels = loadApps().filter { pk.contains(it.pkg) }.map { it.label }
                        wgAppsInfo[base] = if (labels.isEmpty()) "" else labels.take(4).joinToString("، ") + (if (labels.size > 4) " +" + (labels.size - 4) else "")
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (e: Throwable) {
            err = (e.message ?: e.javaClass.simpleName).take(160)
        }
        ui {
            wgBusy = false
            if (noGames) {
                toast(Tr.t("بازی‌ای پیدا نشد. یک بازی نصب کن یا آن را در تب بازی‌ها علاقه‌مند کن."))
            } else if (noReply) {
                if (isAwg) {
                    toast(Tr.t("سرور AmneziaWG جواب نداد (Endpoint یا کلید اشتباه، پورت UDP بسته، یا پارامترهای Jc/S1/H1 با سرور یکی نیست). این کانفیگ را عوض کن."))
                } else {
                    toast(Tr.t("سرور وایرگارد جواب نداد (Endpoint یا کلید اشتباه، یا پورت UDP بسته). این کانفیگ را عوض کن."))
                }
            } else if (err.isEmpty()) {
                toast(Tr.t("متصل شد"))
            } else {
                toast(Tr.t(if (isAwg) "خطای AmneziaWG:" else "خطای وایرگارد:") + " " + hideAddr(err))
            }
            vpnRefresh?.invoke()
            homeRefresh?.invoke()
            launchPendingSoon(300)
        }
    }
}

internal fun MainActivity.disconnectWg() {
    if (wgBusy) return
    WgState.wanted = false
    wgBusy = true
    runBg {
        wgStopCurrent()
        WgState.up = false
        WgState.activeName = ""
        WgState.awg = false
        WgState.dnsOnly = false
        try {
            stopService(Intent(this, WgKeepService::class.java))
        } catch (_: Throwable) {
        }
        ui {
            wgBusy = false
            toast(Tr.t("وایرگارد قطع شد"))
            vpnRefresh?.invoke()
            homeRefresh?.invoke()
        }
    }
}

internal fun MainActivity.smallBtn(text: String, filled: Boolean, action: () -> Unit): TextView {
    val b = button(text, filled, action)
    b.textSize = 12.5f
    b.setPadding(dp(14), dp(8), dp(14), dp(8))
    return b
}

internal fun MainActivity.buildVpn() {
    // ---------------- WireGuard
    section("WireGuard Gaming")
    val wCard = card()
    val wStatus = label("", 15f, white, true, false)
    wCard.addView(wStatus)
    val nameIn = input("نام کانفیگ (اختیاری)")
    wCard.addView(nameIn, vlp(8, 8))
    val wRow = LinearLayout(this)
    wRow.orientation = LinearLayout.HORIZONTAL
    val bFile = button("📁 افزودن فایل .conf / .ezz", false) {
        importName = nameIn.text.toString()
        pickFile(4730)
    }
    val bClip = button("📋 از کلیپ‌بورد", false) {
        val txt = clipText().trim()
        if (txt.isEmpty() || !(txt.contains("[Interface]") || EzzLock.isSealed(txt))) {
            toast(Tr.t("کانفیگ وایرگارد در کلیپ‌بورد پیدا نشد."))
        } else if (listCfg("wg").size >= 20) {
            toast(Tr.t("حداکثر ۲۰ کانفیگ وایرگارد قابل ذخیره است."))
        } else {
            importWg(txt, nameIn.text.toString()) { vpnRender?.invoke() }
        }
    }
    val lp1 = LinearLayout.LayoutParams(0, WRAP, 1f)
    lp1.marginEnd = dp(4)
    val lp2 = LinearLayout.LayoutParams(0, WRAP, 1f)
    lp2.marginStart = dp(4)
    wRow.addView(bFile, lp1)
    wRow.addView(bClip, lp2)
    wCard.addView(wRow, vlp(0, 10))
    val ghIn = input("لینک GitHub (اختیاری: فایل .conf، پوشه یا ریپو)")
    wCard.addView(ghIn, vlp(0, 8))
    val bGh = button("دریافت سرور گیمینگ وایرگارد", true) {
        val gl = ghIn.text.toString().trim()
        if (gl.isEmpty()) importDefaultWgList { vpnRender?.invoke() }
        else importFromGithub(gl, nameIn.text.toString()) {
            ghIn.setText("")
            vpnRender?.invoke()
        }
    }
    wCard.addView(bGh, vlp(0, 10))
    val wList = LinearLayout(this)
    wList.orientation = LinearLayout.VERTICAL
    wCard.addView(wList)
    content.addView(wCard, vlp(0, 4))

    var wKey = ""
    fun renderW(force: Boolean) {
        val up = WgState.up
        val act = WgState.activeName
        wStatus.text = if (wgBusy) "⏳ ..." else if (up) Tr.t("🟢 متصل: ") + act else Tr.t("⚪ قطع")
        wStatus.setTextColor(if (up) good else white)
        val acct = subWgNameSet()
        val dnsWg = dnsWgNameSet()
        val names = listCfg("wg").filter { !acct.contains(it.removeSuffix(".conf")) && !dnsWg.contains(it.removeSuffix(".conf")) }
        val key = "$up|$act|$wgBusy|" + names.joinToString(",") + "|" + wgTestRes.toString() + "|" + (System.currentTimeMillis() / 3600000L)
        if (!force && key == wKey) return
        wKey = key
        wList.removeAllViews()
        if (names.isEmpty()) {
            wList.addView(label("هنوز کانفیگی اضافه نشده.", 12.5f, muted))
            return
        }
        for (file in names) {
            val base = file.removeSuffix(".conf")
            val isActive = up && act == base
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(12), dp(10), dp(12), dp(10))
            row.background = rounded(if (isActive) accentAlpha(35) else panel2, 12, if (isActive) accent else stroke)
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.addView(label((if (isActive) "$base  ✓" else base) + (if (wgIsAwgBase(base)) "  🛡 AWG" else "") + (if (isNewKey("wg", base)) "  🆕 جدید" else ""), 13.5f, white, true, false))
            val gi = if (isActive) ((wgAppsInfo[base] ?: "") + wgHealthInfo()) else ""
            if (gi.isNotEmpty()) col.addView(label("🎮 " + gi, 11.5f, muted, false, false))
            val tr = wgTestRes[base] ?: ""
            if (tr.isNotEmpty()) col.addView(label(tr, 11.5f, white, false, false), vlp(2, 2))
            row.addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
            val tbtn = smallBtn("🧪 تست", false) { testWg(base) }
            val tlp = LinearLayout.LayoutParams(WRAP, WRAP)
            tlp.marginEnd = dp(6)
            row.addView(tbtn, tlp)
            row.addView(smallBtn(if (isActive) "قطع اتصال" else "اتصال", !isActive) {
                if (isActive) disconnectWg() else connectWg(base)
            })
            val del = smallBtn("🗑", false) {
                if (isActive) disconnectWg()
                deleteCfg("wg", file)
                renderW(true)
            }
            val dlp = LinearLayout.LayoutParams(WRAP, WRAP)
            dlp.marginStart = dp(6)
            row.addView(del, dlp)
            wList.addView(row, vlp(0, 6))
        }
    }

    val renderV = buildV2Section()

    // ---------------- Custom DNS (IPv4 / IPv6)
    section("CUSTOM DNS • IPv4 / IPv6")
    val cCard = card()
    val cName = input("نام (اختیاری)")
    val c4a = input("IPv4 اصلی  (مثل 1.1.1.1)")
    val c4b = input("IPv4 دوم  (مثل 1.0.0.1)")
    val c6a = input("IPv6 اصلی  (مثل 2606:4700:4700::1111)")
    val c6b = input("IPv6 دوم  (مثل 2606:4700:4700::1001)")
    for (e in arrayOf(c4a, c4b, c6a, c6b)) {
        e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        e.textDirection = View.TEXT_DIRECTION_LTR
    }
    cCard.addView(cName, vlp(8, 0))
    cCard.addView(c4a, vlp(8, 0))
    cCard.addView(c4b, vlp(8, 0))
    cCard.addView(c6a, vlp(8, 0))
    cCard.addView(c6b, vlp(8, 0))

    fun collect(): List<Pair<String, String>>? {
        val out = ArrayList<Pair<String, String>>()
        val fields = arrayOf(
            Pair("IPv4 #1", c4a), Pair("IPv4 #2", c4b),
            Pair("IPv6 #1", c6a), Pair("IPv6 #2", c6b)
        )
        for ((i, f) in fields.withIndex()) {
            val v = f.second.text.toString().trim()
            if (v.isEmpty()) continue
            val ok = if (i < 2) isIpv4(v) else isIpv6(v)
            if (!ok) {
                toast(f.first + ": " + Tr.t("آدرس نامعتبر است"))
                return null
            }
            out.add(Pair(f.first, v))
        }
        if (out.isEmpty()) {
            toast(Tr.t("حداقل یک آدرس DNS وارد کن"))
            return null
        }
        return out
    }

    val cRes = label("", 12.5f, white, false, false)
    val cRow = LinearLayout(this)
    cRow.orientation = LinearLayout.HORIZONTAL
    val bTest = button("🧪 تست آدرس‌ها", false) {
        val a = collect()
        if (a != null) {
            cRes.text = Tr.t("در حال تست…")
            testDnsAddrs(a) { cRes.text = it }
        }
    }
    val bSave = button("💾 ذخیره‌ی DNS") {
        val a = collect()
        if (a != null) {
            val lines = ArrayList<List<String>>(customDnsLines())
            if (lines.size >= 20) {
                toast(Tr.t("حداکثر ۲۰ DNS دلخواه قابل ذخیره است."))
            } else {
                var nm = cName.text.toString().trim().replace("\t", " ").replace("\n", " ").take(24)
                if (nm.isEmpty()) nm = "Custom " + (lines.size + 1)
                lines.add(
                    listOf(
                        nm,
                        c4a.text.toString().trim(), c4b.text.toString().trim(),
                        c6a.text.toString().trim(), c6b.text.toString().trim()
                    )
                )
                writeCustomDns(lines)
                toast(Tr.t("DNS ذخیره شد"))
                vpnRender?.invoke()
            }
        }
    }
    val lpT = LinearLayout.LayoutParams(0, WRAP, 1f)
    lpT.marginEnd = dp(4)
    val lpS = LinearLayout.LayoutParams(0, WRAP, 1f)
    lpS.marginStart = dp(4)
    cRow.addView(bTest, lpT)
    cRow.addView(bSave, lpS)
    cCard.addView(cRow, vlp(10, 6))
    cCard.addView(cRes, vlp(0, 6))
    val cList = LinearLayout(this)
    cList.orientation = LinearLayout.VERTICAL
    cCard.addView(cList)
    content.addView(cCard, vlp(0, 4))

    var cKey = ""
    fun renderC(force: Boolean) {
        val lines = customDnsLines()
        val key = lines.joinToString("|") { it.joinToString(",") } + "|" +
            DnsVpnService.running + "|" + DnsVpnService.activeName
        if (!force && key == cKey) return
        cKey = key
        cList.removeAllViews()
        if (lines.isEmpty()) {
            cList.addView(label("هنوز DNS دلخواهی ذخیره نشده.", 12.5f, muted))
            return
        }
        for ((idx, ln) in lines.withIndex()) {
            val nm = ln[0]
            val addrs = ArrayList<String>()
            for (j in 1..4) if (ln[j].isNotBlank()) addrs.add(ln[j])
            val provName = "★ " + nm
            val isActive = DnsVpnService.running && DnsVpnService.activeName == provName
            val box = LinearLayout(this)
            box.orientation = LinearLayout.VERTICAL
            box.setPadding(dp(12), dp(10), dp(12), dp(10))
            box.background = rounded(if (isActive) accentAlpha(35) else panel2, 12, if (isActive) accent else stroke)
            box.addView(label(if (isActive) "$nm  ✓" else nm, 13.5f, white, true, false))
            box.addView(label(addrs.joinToString("\n"), 11.5f, muted, false, false))
            val br = LinearLayout(this)
            br.orientation = LinearLayout.HORIZONTAL
            val b1 = smallBtn(if (isActive) "قطع اتصال" else "اتصال", !isActive) {
                if (isActive) {
                    stopDns()
                } else {
                    val pr = dnsProviders.firstOrNull { it.name == provName }
                    if (pr != null) connectDns(pr)
                }
            }
            val b2 = smallBtn("🧪", false) {
                val pairs = ArrayList<Pair<String, String>>()
                for (a in addrs) pairs.add(Pair(if (a.contains(":")) "IPv6" else "IPv4", a))
                cRes.text = Tr.t("در حال تست…")
                testDnsAddrs(pairs) { cRes.text = it }
            }
            val b3 = smallBtn("🗑", false) {
                if (isActive) stopDns()
                val l = ArrayList<List<String>>(customDnsLines())
                if (idx < l.size) l.removeAt(idx)
                writeCustomDns(l)
                renderC(true)
            }
            val m1 = LinearLayout.LayoutParams(WRAP, WRAP)
            m1.marginEnd = dp(6)
            val m2 = LinearLayout.LayoutParams(WRAP, WRAP)
            m2.marginEnd = dp(6)
            br.addView(b1, m1)
            br.addView(b2, m2)
            br.addView(b3)
            box.addView(br, vlp(8, 0))
            cList.addView(box, vlp(0, 6))
        }
    }

    vpnRefresh = {
        renderW(false)
        renderC(false)
        renderV(false)
    }
    vpnRender = {
        renderW(true)
        renderC(true)
        renderV(true)
    }
    renderW(true)
    renderC(true)
}
