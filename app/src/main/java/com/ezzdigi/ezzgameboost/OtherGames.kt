package com.ezzdigi.ezzgameboost

import android.graphics.Color
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.LinearLayout

// Tab 9: "سرور گیمبنگ سایر بازی‌ها". The page lives in assets/other-games.html
// and its game logos in assets/games/.
internal fun MainActivity.buildOtherGames() {
    val web = WebView(this)
    web.setBackgroundColor(Color.TRANSPARENT)
    web.settings.javaScriptEnabled = true
    web.settings.domStorageEnabled = true
    web.settings.cacheMode = WebSettings.LOAD_DEFAULT
    web.settings.allowFileAccess = true
    web.settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    web.webChromeClient = WebChromeClient()
    content.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(720)))
    web.loadUrl("file:///android_asset/other-games.html")
}
