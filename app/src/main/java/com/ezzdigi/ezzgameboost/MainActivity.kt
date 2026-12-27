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

class MainActivity : Activity() {

    internal lateinit var prefs: SharedPreferences
    internal val executor: ExecutorService = Executors.newFixedThreadPool(4)
    internal val handler = Handler(Looper.getMainLooper())

    internal var bg0 = Color.rgb(8, 9, 14)
    internal var panel = Color.rgb(20, 22, 31)
    internal var panel2 = Color.rgb(29, 32, 45)
    internal var stroke = Color.rgb(44, 48, 66)
    internal var white = Color.rgb(242, 243, 247) // main text color (dark text in the light theme)
    internal var muted = Color.rgb(141, 147, 167)
    internal var good = Color.rgb(45, 255, 138)
    internal var warn = Color.rgb(255, 176, 32)
    internal var bad = Color.rgb(255, 55, 70)

    // Theme mode: "auto" follows the phone's dark/light setting, otherwise the user's choice.
    internal fun resolveLight(): Boolean {
        val mode = prefs.getString("themeMode", null)
            ?: (if (prefs.contains("light")) (if (prefs.getBoolean("light", false)) "light" else "dark") else "auto")
        return when (mode) {
            "light" -> true
            "dark" -> false
            else -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) !=
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    internal fun applyPalette(light: Boolean) {
        uiLight = light
        if (light) {
            bg0 = Color.rgb(244, 245, 249)
            panel = Color.rgb(255, 255, 255)
            panel2 = Color.rgb(235, 238, 246)
            stroke = Color.rgb(212, 217, 230)
            white = Color.rgb(22, 24, 34)
            muted = Color.rgb(98, 105, 126)
            good = Color.rgb(0, 150, 75)
            warn = Color.rgb(195, 115, 0)
            bad = Color.rgb(210, 30, 50)
        } else {
            bg0 = Color.rgb(8, 9, 14)
            panel = Color.rgb(20, 22, 31)
            panel2 = Color.rgb(29, 32, 45)
            stroke = Color.rgb(44, 48, 66)
            white = Color.rgb(242, 243, 247)
            muted = Color.rgb(141, 147, 167)
            good = Color.rgb(45, 255, 138)
            warn = Color.rgb(255, 176, 32)
            bad = Color.rgb(255, 55, 70)
        }
        applySystemBars()
    }

    @Suppress("DEPRECATION")
    internal fun applySystemBars() {
        try {
            val w = window
            w.statusBarColor = bg0
            w.navigationBarColor = bg0
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val c = w.insetsController
                val mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                c?.setSystemBarsAppearance(if (uiLight) mask else 0, mask)
            } else {
                var f = w.decorView.systemUiVisibility
                val m = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    (if (android.os.Build.VERSION.SDK_INT >= 26) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
                f = if (uiLight) f or m else f and m.inv()
                w.decorView.systemUiVisibility = f
            }
        } catch (_: Throwable) {
        }
    }

    internal val accents = intArrayOf(
        Color.rgb(255, 55, 70),
        Color.rgb(25, 227, 255),
        Color.rgb(168, 85, 247),
        Color.rgb(45, 255, 138),
        Color.rgb(255, 176, 32)
    )
    internal val accentNames = arrayOf("قرمز", "فیروزه‌ای", "بنفش", "سبز", "نارنجی")
    internal var accent = accents[0]

    internal val tabIcons = arrayOf("🏠", "🎮", "📡", "🔐", "💎", "📊", "🛡️", "⚡", "🛠️", "🕹️", "📶")
    internal val tabNames = arrayOf("خانه", "بازی‌ها", "سرور گیمینگ کالاف دیوتی", "سرور گیمینگ", "اشتراک ویژه", "آمار", "PRO DNS", "Pro Gaming", "سرور گیمینگ", "سرور گیمینگ سایر بازی‌ها", "Smart Tower")
    internal val tabIconRes = intArrayOf(
        R.drawable.ic_tab_home, R.drawable.ic_tab_games, R.drawable.ic_tab_cod, R.drawable.ic_tab_games,
        R.drawable.ic_tab_premium, R.drawable.ic_tab_stats, R.drawable.ic_tab_shield, R.drawable.ic_tab_bolt,
        R.drawable.ic_tab_bolt, R.drawable.ic_tab_joystick, R.drawable.ic_tab_stats
    )
    // The Home (0) and Gaming server (3) tabs are removed from the app. Indices stay the same so the
    // other tabs keep working; those two are neither shown nor built.
    // "ساخت کانفیگ" (8) is a Pro-subscription tab: it appears only while an account is logged in.
    internal val visibleTabs: IntArray
        get() = intArrayOf(1, 2, 9, 4, 6, 7, 5, 10)

    internal var dnsCache: List<DnsProvider>? = null
    internal val dnsProviders: List<DnsProvider>
        get() {
            var c = dnsCache
            if (c == null) {
                c = DnsList.all(this)
                dnsCache = c
            }
            return c
        }

    internal val pingTargets = arrayOf(
        Triple("Cloudflare", "1.1.1.1", 443),
        Triple("Google", "8.8.8.8", 443),
        Triple("Quad9", "9.9.9.9", 443),
        Triple("AdGuard", "94.140.14.14", 443),
        Triple("OpenDNS", "208.67.222.222", 443)
    )

    internal var tab = 1
    internal lateinit var content: LinearLayout
    internal lateinit var scroll: ScrollView
    internal lateinit var tabBar: LinearLayout
    internal lateinit var tabScroll: HorizontalScrollView
    internal var homeRefresh: (() -> Unit)? = null
    internal var netRefresh: (() -> Unit)? = null
    internal var lastAutoRefresh = 0L
    internal var vpnRefresh: (() -> Unit)? = null
    internal var vpnRender: (() -> Unit)? = null
    internal var wgBackend: GoBackend?
        get() = WgState.backend
        set(v) {
            WgState.backend = v
        }
    internal var wgTunnel: WgTun?
        get() = WgState.tunnel
        set(v) {
            WgState.tunnel = v
        }
    internal var wgBusy = false
    internal var pendingWg: String? = null
    internal var pendingWgTest: String? = null
    internal var pendingWgTestSpeed = true
    internal var pendingWgBatch: ArrayList<String>? = null
    internal val wgTestRes = HashMap<String, String>()
    internal var importName = ""
    internal var pendingDns: DnsProvider? = null
    internal var pendingLaunch: String? = null
    internal var pendingV2: Triple<String, String, String>? = null
    internal val dnsPing = HashMap<String, Int>()
    internal var dnsBenchRunning = false

    @Volatile
    internal var pingToken = 0
    internal var netTarget = 0

    internal var appsCache: List<AppItem>? = null
    internal var appsLoading = false
    internal var gamesFilter = 0
    internal var gamesQuery = ""

    internal val ticker = object : Runnable {
        override fun run() {
            try {
                homeRefresh?.invoke()
            } catch (_: Throwable) {
            }
            try {
                netRefresh?.invoke()
            } catch (_: Throwable) {
            }
            try {
                vpnRefresh?.invoke()
            } catch (_: Throwable) {
            }
            handler.postDelayed(this, 3000)
        }
    }

    // ----- lifecycle -------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("ezzgameboost", Context.MODE_PRIVATE)
        installCrashLog()
        Tr.load(this)
        ProNetWatch.start(this) { proNetworkChanged(); proAutoFlow() }
        val idx = prefs.getInt("accent", 0)
        accent = accents[idx.coerceIn(0, accents.size - 1)]
        applyPalette(resolveLight())
        // Welcome screen with the logo shows on every fresh launch (not on rotation / process restore).
        if (savedInstanceState == null) {
            // Update the online lists first, while the welcome screen is showing.
            autoRefreshOnLaunch()
            showOnboarding()
        } else {
            startMain()
        }
        handler.postDelayed({ showLastCrash() }, 600)
    }

    internal fun installCrashLog() {
        try {
            val prev = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { t, e ->
                try {
                    val sw = java.io.StringWriter()
                    e.printStackTrace(java.io.PrintWriter(sw))
                    java.io.File(filesDir, "crash.txt").writeText(("[" + t.name + "] " + sw.toString()).take(6000))
                } catch (_: Throwable) {
                }
                if (prev != null) prev.uncaughtException(t, e)
            }
        } catch (_: Throwable) {
        }
    }

    internal fun showLastCrash() {
        var txt = ""
        try {
            val f = java.io.File(filesDir, "crash.txt")
            if (f.exists()) {
                txt = f.readText()
                f.delete()
            }
        } catch (_: Throwable) {
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try {
                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val l = am.getHistoricalProcessExitReasons(packageName, 0, 1)
                if (l.isNotEmpty()) {
                    val r = l[0]
                    val seen = prefs.getLong("exitSeen", 0L)
                    if (r.timestamp > seen) {
                        prefs.edit().putLong("exitSeen", r.timestamp).apply()
                        val bad = r.reason == android.app.ApplicationExitInfo.REASON_CRASH ||
                            r.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE ||
                            r.reason == android.app.ApplicationExitInfo.REASON_ANR ||
                            r.reason == android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE
                        if (bad && txt.isEmpty()) txt = "exit reason=" + r.reason + "  " + (r.description ?: "")
                    }
                }
            } catch (_: Throwable) {
            }
        }
        val stage = prefs.getString("v2Stage", "") ?: ""
        if (stage.isNotEmpty()) {
            prefs.edit().remove("v2Stage").apply()
            if (txt.isNotEmpty()) txt = "V2Ray: " + stage + "\n" + txt
        }
        if (txt.isEmpty() || isDestroyed || isFinishing) return
        val shown = txt
        try {
            android.app.AlertDialog.Builder(this)
                .setTitle(Tr.t("آخرین خطای اپ"))
                .setMessage(shown.take(3500))
                .setPositiveButton(Tr.t("کپی")) { _, _ -> copyText("crash", shown) }
                .setNegativeButton(Tr.t("بستن"), null)
                .show()
        } catch (_: Throwable) {
        }
    }

    internal fun refreshUpdateNotice() {
        if (tab == 5 && !isFinishing && !isDestroyed) showTab(5)
    }

    internal fun startMain() {
        buildShell()
        applyWindowToggles()
        showTab(1)
        checkUpdate(false) { result ->
            if (result == "new") showUpdateDialogIfNeeded()
            refreshUpdateNotice()
        }
        showUpdateDialogIfNeeded()
        refreshUpdateNotice()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        if (tab == 6) vpnRefresh?.invoke()
        // Coming back after a long time in the background: refresh the lists again.
        if (lastAutoRefresh != 0L && System.currentTimeMillis() - lastAutoRefresh > 1800000L) autoRefreshOnLaunch()
    }

    @Deprecated("Deprecated in Android API; retained for compatibility with the app permission flow")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 711 && tab == 10) buildSmartTower()
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        ProNetWatch.stop()
        handler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
    }

    // ----- shell ----------------------------------------------------------

    @Suppress("DEPRECATION")
    internal fun buildShell() {
        val rootView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg0)
            layoutDirection = if (Tr.en) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
        }
        rootView.setOnApplyWindowInsetsListener { v, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(10))
        }
        val titleView = TextView(this).apply {
            val sb = SpannableStringBuilder("EzzGameBOOST")
            sb.setSpan(ForegroundColorSpan(accent), 7, 12, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text = sb
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            letterSpacing = 0.04f
        }
        val logo = LogoView(this, accent, panel)
        val logoLp = LinearLayout.LayoutParams(dp(40), dp(40))
        logoLp.marginEnd = dp(10)
        header.addView(logo, logoLp)
        val titleCol = LinearLayout(this)
        titleCol.orientation = LinearLayout.VERTICAL
        titleCol.addView(titleView)
        header.addView(titleCol, LinearLayout.LayoutParams(0, WRAP, 1f))
        val ver = TextView(this).apply {
            text = "v" + currentVersion()
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accent)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = rounded(Color.TRANSPARENT, 10, accent)
        }
        header.addView(ver)

        val glow = View(this)
        glow.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(accent, Color.TRANSPARENT)
        )

        scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(6), dp(16), dp(22))
        }
        scroll.addView(content, ViewGroup.LayoutParams(MATCH, WRAP))

        val divider = View(this)
        divider.setBackgroundColor(stroke)
        tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(panel)
        }

        rootView.addView(header)
        rootView.addView(glow, LinearLayout.LayoutParams(MATCH, dp(2)))
        rootView.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))
        rootView.addView(divider, LinearLayout.LayoutParams(MATCH, 1))
        tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = true
            setBackgroundColor(panel)
            addView(tabBar, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        rootView.addView(tabScroll, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(rootView)
    }

    internal fun refreshTabBar() {
        tabBar.removeAllViews()
        val itemW = maxOf(dp(78), resources.displayMetrics.widthPixels / visibleTabs.size)
        var selectedItem: View? = null
        for (i in visibleTabs) {
            val selected = i == tab
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(7), dp(2), dp(7))
            }
            val pill = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                if (selected) {
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(Color.argb(48, Color.red(accent), Color.green(accent), Color.blue(accent)))
                        setStroke(dp(1), Color.argb(170, Color.red(accent), Color.green(accent), Color.blue(accent)))
                    }
                }
            }
            val ic = ImageView(this).apply {
                setImageResource(tabIconRes[i])
                setColorFilter(if (selected) accent else muted)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            pill.addView(ic, LinearLayout.LayoutParams(dp(23), dp(23)))
            item.addView(pill, LinearLayout.LayoutParams(dp(48), dp(30)))
            val tx = TextView(this).apply {
                text = Tr.t(tabNames[i])
                textSize = 9.5f
                maxLines = 2
                gravity = Gravity.CENTER
                setLineSpacing(0f, 0.95f)
                setTextColor(if (selected) accent else muted)
                if (selected) typeface = Typeface.DEFAULT_BOLD
            }
            item.addView(tx, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(3) })
            item.setOnClickListener { if (tab != i) showTab(i) }
            tabBar.addView(item, LinearLayout.LayoutParams(itemW, WRAP))
            if (selected) selectedItem = item
        }
        selectedItem?.let { v ->
            tabScroll.post { tabScroll.smoothScrollTo(v.left - (tabScroll.width - v.width) / 2, 0) }
        }
    }

    internal fun showTab(i0: Int) {
        val i = if (i0 == 0 || i0 == 3) 1 else i0
        tab = i
        homeRefresh = null
        netRefresh = null
        vpnRefresh = null
        vpnRender = null
        pingToken++
        content.removeAllViews()
        refreshTabBar()
        when (i) {
            0 -> buildHome()
            1 -> buildGames()
            2 -> buildNetwork()
            3 -> buildVpn()
            4 -> buildSubscription()
            6 -> buildProDnsTab()
            7 -> buildSubWg()
            8 -> buildSubMake()
            9 -> buildOtherGames()
            10 -> buildSmartTower()
            else -> buildStats()
        }
        scroll.scrollTo(0, 0)
    }

    // ----- helpers ---------------------------------------------------------

    internal fun runBg(block: () -> Unit) {
        executor.execute {
            try {
                block()
            } catch (_: Throwable) {
            }
        }
    }

    internal fun ui(block: () -> Unit) {
        if (!isDestroyed && !isFinishing) runOnUiThread {
            try {
                block()
            } catch (_: Throwable) {
            }
        }
    }

    internal fun toast(msg: String) {
        Toast.makeText(this, Tr.t(msg), Toast.LENGTH_SHORT).show()
    }

    internal fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    internal fun accentAlpha(a: Int): Int =
        Color.argb(a, Color.red(accent), Color.green(accent), Color.blue(accent))

    internal fun onAccent(): Int {
        val lum = 0.299 * Color.red(accent) + 0.587 * Color.green(accent) + 0.114 * Color.blue(accent)
        return if (lum > 150) Color.rgb(8, 9, 14) else Color.WHITE
    }

    internal fun rounded(color: Int, radiusDp: Int, strokeColor: Int = 0, strokeDp: Int = 1): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != 0) d.setStroke(dp(strokeDp), strokeColor)
        return d
    }

    internal fun heroBg(): GradientDrawable {
        val d = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(accentAlpha(70), panel)
        )
        d.cornerRadius = dp(18).toFloat()
        d.setStroke(dp(1), accentAlpha(140))
        return d
    }

    internal fun vlp(topDp: Int = 0, bottomDp: Int = 10): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(MATCH, WRAP)
        p.topMargin = dp(topDp)
        p.bottomMargin = dp(bottomDp)
        return p
    }

    internal fun label(text: CharSequence, sizeSp: Float, color: Int, bold: Boolean = false, tr: Boolean = true): TextView {
        val t = TextView(this)
        t.text = if (tr) Tr.t(text.toString()) else text
        t.textSize = sizeSp
        t.setTextColor(color)
        if (bold) t.typeface = Typeface.DEFAULT_BOLD
        t.setLineSpacing(dp(2).toFloat(), 1f)
        return t
    }

    internal fun section(text: String) {
        val t = label(text, 12f, accent, true)
        t.letterSpacing = 0.12f
        t.setPadding(dp(4), dp(14), 0, dp(8))
        content.addView(t)
    }

    internal fun card(padDp: Int = 14): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(padDp), dp(padDp), dp(padDp), dp(padDp))
        c.background = rounded(panel, 16, stroke)
        return c
    }

    internal fun button(text: String, filled: Boolean = true, action: () -> Unit): TextView {
        val b = TextView(this)
        b.text = Tr.t(text)
        b.gravity = Gravity.CENTER
        b.textSize = 14f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(if (filled) onAccent() else white)
        b.setPadding(dp(14), dp(12), dp(14), dp(12))
        b.background = if (filled) rounded(accent, 12) else rounded(panel2, 12, stroke)
        b.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            action()
        }
        return b
    }

    internal fun chip(text: String, selected: Boolean, tr: Boolean = true, action: () -> Unit): TextView {
        val c = TextView(this)
        c.text = if (tr) Tr.t(text) else text
        c.textSize = 12.5f
        c.gravity = Gravity.CENTER
        c.setPadding(dp(14), dp(8), dp(14), dp(8))
        c.setTextColor(if (selected) onAccent() else muted)
        if (selected) c.typeface = Typeface.DEFAULT_BOLD
        c.background = if (selected) rounded(accent, 20) else rounded(panel2, 20, stroke)
        c.setOnClickListener { action() }
        return c
    }

    internal fun input(hintText: String): EditText {
        val e = EditText(this)
        e.hint = Tr.t(hintText)
        e.setHintTextColor(muted)
        e.setTextColor(white)
        e.textSize = 14f
        e.setSingleLine(true)
        e.setPadding(dp(14), dp(12), dp(14), dp(12))
        e.background = rounded(panel2, 12, stroke)
        return e
    }

    internal fun infoRow(parent: LinearLayout, key: String): TextView {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.setPadding(0, dp(6), 0, dp(6))
        val k = label(key, 13f, muted)
        val v = label("-", 13f, white, true)
        v.gravity = Gravity.END
        r.addView(k, LinearLayout.LayoutParams(0, WRAP, 1f))
        r.addView(v, LinearLayout.LayoutParams(WRAP, WRAP))
        parent.addView(r, LinearLayout.LayoutParams(MATCH, WRAP))
        return v
    }

    internal fun barRow(name: String, valueText: String, frac: Float, color: Int, strong: Boolean): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(5), 0, dp(5))
        val n = label(name, 13f, if (strong) white else muted, strong, false)
        n.maxLines = 1
        n.ellipsize = TextUtils.TruncateAt.END
        row.addView(n, LinearLayout.LayoutParams(dp(92), WRAP))
        val track = LinearLayout(this)
        track.orientation = LinearLayout.HORIZONTAL
        track.background = rounded(panel2, 6)
        val f = frac.coerceIn(0.04f, 1f)
        val bar = View(this)
        bar.background = rounded(color, 6)
        track.addView(bar, LinearLayout.LayoutParams(0, dp(10), f))
        track.addView(View(this), LinearLayout.LayoutParams(0, dp(10), 1f - f))
        val tp = LinearLayout.LayoutParams(0, WRAP, 1f)
        tp.marginStart = dp(8)
        tp.marginEnd = dp(8)
        row.addView(track, tp)
        val vt = label(valueText, 12.5f, white, true)
        vt.gravity = Gravity.END
        vt.minWidth = dp(70)
        row.addView(vt, LinearLayout.LayoutParams(WRAP, WRAP))
        return row
    }

    internal fun mb(bytes: Long): Long = bytes / (1024L * 1024L)

    internal fun gb(bytes: Long): String =
        String.format(Locale.US, "%.1f", bytes / 1073741824.0)

    internal fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    internal fun copyText(name: String, text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(name, text))
        toast("کپی شد: $text")
    }

    internal fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    // ----- system data ------------------------------------------------------

    internal fun ramInfo(): Pair<Long, Long> {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return Pair(mi.availMem, mi.totalMem)
    }

    internal fun storageInfo(): Pair<Long, Long> {
        val st = StatFs(Environment.getDataDirectory().path)
        return Pair(st.availableBlocksLong * st.blockSizeLong, st.blockCountLong * st.blockSizeLong)
    }

    internal fun battery(): BatteryState {
        val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val temp = (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        return BatteryState(pct, temp, charging)
    }

    internal fun thermalText(): String {
        if (Build.VERSION.SDK_INT < 29) return "نامشخص"
        return try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            when (pm.currentThermalStatus) {
                0 -> "عادی ✅"
                1 -> "کمی گرم"
                2 -> "گرم"
                3 -> "خیلی گرم ⚠️"
                4 -> "بحرانی 🔥"
                else -> "اضطراری 🔥"
            }
        } catch (_: Exception) {
            "نامشخص"
        }
    }

    @Suppress("DEPRECATION")
    internal fun refreshRateText(): String = try {
        "${windowManager.defaultDisplay.refreshRate.toInt()} Hz"
    } catch (_: Exception) {
        "نامشخص"
    }

    internal fun networkText(): String {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return "بدون اتصال"
            val caps = cm.getNetworkCapabilities(net) ?: return "نامشخص"
            val type = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "موبایل"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "شبکه"
            }
            val down = caps.linkDownstreamBandwidthKbps / 1000
            if (down > 0) "$type • ~${down} Mbps" else type
        } catch (_: Exception) {
            "نامشخص"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4711) {
            val pr = pendingDns
            if (resultCode == Activity.RESULT_OK && pr != null) {
                startDnsService(pr)
            } else {
                toast("اجازه‌ی VPN داده نشد؛ بدون آن DNS تغییر نمی‌کند.")
                launchPendingSoon(0)
            }
        } else if (requestCode == 4720) {
            val n = pendingWg
            if (resultCode == Activity.RESULT_OK && n != null) {
                doConnectWg(n)
            } else {
                toast("اجازه‌ی VPN داده نشد؛ بدون آن اتصال ممکن نیست.")
                launchPendingSoon(0)
            }
        } else if (requestCode == 4760) {
            val n = pendingWgTest
            pendingWgTest = null
            if (resultCode == Activity.RESULT_OK && n != null) runWgTest(n, pendingWgTestSpeed)
            else toast("اجازه‌ی VPN داده نشد؛ بدون آن تست ممکن نیست.")
        } else if (requestCode == 4761) {
            val batch = pendingWgBatch
            pendingWgBatch = null
            if (resultCode == Activity.RESULT_OK && !batch.isNullOrEmpty()) runWgBatch(batch)
            else toast("اجازه‌ی VPN داده نشد؛ بدون آن تست گروهی ممکن نیست.")
        } else if (requestCode == 4731) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) importDnsWgFromUri(uri)
        } else if (requestCode == 4730) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) importFromUri(uri)
        } else if (requestCode == 4750) {
            if (resultCode == Activity.RESULT_OK && pendingV2 != null) {
                startV2Service()
            } else {
                toast(Tr.t("اجازه‌ی VPN داده نشد؛ بدون آن اتصال V2Ray ممکن نیست."))
            }
        } else if (requestCode == 4740) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) importV2FromUri(uri)
        } else if (requestCode == 4770) {
            val uri = data?.data
            if (resultCode == Activity.RESULT_OK && uri != null) saveMadeConfig(uri) else madeConfPending = ""
        }
    }
}
