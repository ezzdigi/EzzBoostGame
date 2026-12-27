package com.ezzdigi.ezzgameboost

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.provider.Settings
import android.os.Build
import android.telephony.CellInfo
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoGsm
import android.telephony.CellInfoWcdma
import android.telephony.TelephonyManager
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

private const val SMART_TOWER_PERMISSION_REQUEST = 711

internal fun MainActivity.buildSmartTower() {
    content.removeAllViews()
    section("SMART TOWER")
    content.addView(label("اطلاعات دکل و کیفیت سیگنال شبکه موبایل", 13f, muted), vlp(0, 12))

    val hasFine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val hasPhone = checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    if (!hasFine || !hasPhone) {
        val permissionCard = card()
        permissionCard.addView(label("برای خواندن اطلاعات سلول‌های مخابراتی، دسترسی موقعیت مکانی دقیق و وضعیت تلفن لازم است.", 13f, white))
        permissionCard.addView(label("این دسترسی برای نمایش اطلاعات دکل و سلول‌های اطراف استفاده می‌شود؛ برنامه موقعیت شما را به سرور ارسال نمی‌کند.", 11f, muted), vlp(8, 12))
        permissionCard.addView(button("اعطای دسترسی و بررسی دکل", true) {
            val needed = ArrayList<String>()
            if (!hasFine) needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (!hasPhone) needed.add(Manifest.permission.READ_PHONE_STATE)
            requestPermissions(needed.toTypedArray(), SMART_TOWER_PERMISSION_REQUEST)
        })
        content.addView(permissionCard, vlp(0, 12))
        content.addView(label("توجه: برای نمایش سلول‌های اطراف، روشن بودن Location گوشی نیز ممکن است لازم باشد.", 11f, muted), vlp(0, 8))
        return
    }

    val tm = getSystemService(android.content.Context.TELEPHONY_SERVICE) as TelephonyManager
    val networkType = try { networkTypeName(tm) } catch (_: Throwable) { "نامشخص" }
    val summary = card()
    summary.addView(label("شبکه فعلی", 12f, muted, true))
    summary.addView(label(networkType, 23f, accent, true), vlp(4, 8))
    val operator = try { tm.networkOperatorName?.takeIf { it.isNotBlank() } ?: "نامشخص" } catch (_: Throwable) { "نامشخص" }
    summary.addView(label("اپراتور: $operator", 12f, white))
    content.addView(summary, vlp(0, 12))

    val refresh = button("به‌روزرسانی اطلاعات دکل", true) { renderSmartTowerCells(tm) }
    content.addView(refresh, vlp(0, 12))
    renderSmartTowerCells(tm)

    val note = card()
    note.addView(label("درباره انتخاب دکل", 13f, accent, true))
    note.addView(label("اندروید معمولاً اجازه انتخاب اجباری دکل یا جابه‌جایی مستقیم بین دکل‌ها را به برنامه‌های عادی نمی‌دهد. Smart Tower سلول‌های قابل مشاهده را می‌خواند، کیفیت سیگنال را مقایسه می‌کند و گزینه مناسب‌تر را پیشنهاد می‌دهد؛ تصمیم نهایی اتصال با مودم و سیستم‌عامل است.", 12f, muted), vlp(6, 0))
    content.addView(note, vlp(0, 14))
}

private fun MainActivity.renderSmartTowerCells(tm: TelephonyManager) {
    // Replace the previous dynamic cell list; keep the screen header, summary and refresh button.
    while (content.childCount > 4) content.removeViewAt(4)

    section("دو گزینه برتر Smart Tower")
    val cells = try {
        tm.allCellInfo ?: emptyList()
    } catch (_: SecurityException) {
        emptyList()
    } catch (_: Throwable) {
        emptyList()
    }

    if (cells.isEmpty()) {
        content.addView(
            label("اطلاعات سلول در دسترس نیست. Location گوشی را روشن کنید و دوباره بررسی کنید.", 12f, warn),
            vlp(0, 10)
        )
        return
    }

    // Rank by reported signal strength and show only the two strongest visible cells.
    val topTwo = cells
        .distinctBy { cellStableKey(it) }
        .sortedByDescending { cellDbm(it) ?: -999 }
        .take(2)

    topTwo.forEachIndexed { index, info ->
        content.addView(cellCard(info, index + 1), vlp(0, 9))
    }

    content.addView(
        label(
            "دکمه انتخاب شبکه، تنظیمات شبکه موبایل گوشی را باز می‌کند. انتخاب مستقیم یک دکل مشخص توسط برنامه‌های عادی اندروید پشتیبانی نمی‌شود.",
            11f,
            muted
        ),
        vlp(0, 8)
    )
}

private fun cellStableKey(info: CellInfo): String = try {
    when (info) {
        is CellInfoLte -> "LTE:${info.cellIdentity.ci}:${info.cellIdentity.pci}:${info.isRegistered}"
        is CellInfoNr -> "NR:${readCellInt(info.cellIdentity, "getNci")}:${readCellInt(info.cellIdentity, "getPci")}:${info.isRegistered}"
        is CellInfoWcdma -> "WCDMA:${info.cellIdentity.cid}:${info.cellIdentity.psc}:${info.isRegistered}"
        is CellInfoGsm -> "GSM:${info.cellIdentity.cid}:${info.cellIdentity.bsic}:${info.isRegistered}"
        else -> info.toString()
    }
} catch (_: Throwable) {
    info.toString()
}

private fun MainActivity.cellCard(info: CellInfo, rank: Int): LinearLayout {
    val c = card(13)
    val tech = when (info) {
        is CellInfoLte -> "4G LTE"
        is CellInfoNr -> "5G NR"
        is CellInfoWcdma -> "3G WCDMA"
        is CellInfoGsm -> "2G GSM"
        else -> "شبکه موبایل"
    }
    val dbm = cellDbm(info)
    val strength = when {
        dbm == null -> "نامشخص"
        dbm >= -85 -> "عالی"
        dbm >= -100 -> "خوب"
        dbm >= -110 -> "متوسط"
        else -> "ضعیف"
    }
    c.addView(label("رتبه $rank  •  " + (if (info.isRegistered) "● سلول متصل  •  " else "○ سلول قابل مشاهده  •  ") + tech, 13f, if (info.isRegistered) good else accent, true))
    c.addView(label("قدرت سیگنال: ${dbm?.let { "$it dBm" } ?: "نامشخص"}  |  کیفیت: $strength", 12f, white), vlp(5, 5))
    val details = ArrayList<String>()
    when (info) {
        is CellInfoLte -> {
            val id = info.cellIdentity
            if (id.pci != Int.MAX_VALUE) details.add("PCI: ${id.pci}")
            if (id.tac != Int.MAX_VALUE) details.add("TAC: ${id.tac}")
            if (id.earfcn != Int.MAX_VALUE) {
                details.add("باند LTE: ${lteBandFromEarfcn(id.earfcn) ?: "نامشخص"}")
                details.add("EARFCN: ${id.earfcn}")
            }
            if (id.mccString != null && id.mncString != null) details.add("PLMN: ${id.mccString}-${id.mncString}")
        }
        is CellInfoNr -> {
            // Read Android 10+ NR identity fields through reflection. This avoids
            // compile-time API-stub differences across Android SDK installations.
            if (Build.VERSION.SDK_INT >= 29) {
                val id = info.cellIdentity
                readCellInt(id, "getPci")?.let { details.add("PCI: $it") }
                readCellInt(id, "getTac")?.let { details.add("TAC: $it") }
                readCellInt(id, "getNrarfcn")?.let {
                    details.add("NR-ARFCN: $it (شماره کانال؛ باند دقیق ممکن است توسط دستگاه ارائه نشود)")
                }
                val mcc = readCellString(id, "getMccString")
                val mnc = readCellString(id, "getMncString")
                if (!mcc.isNullOrBlank() && !mnc.isNullOrBlank()) details.add("PLMN: $mcc-$mnc")
            }
        }
        is CellInfoWcdma -> {
            val id = info.cellIdentity
            if (id.lac != Int.MAX_VALUE) details.add("LAC: ${id.lac}")
            if (id.cid != Int.MAX_VALUE) details.add("CID: ${id.cid}")
            if (id.psc != Int.MAX_VALUE) details.add("PSC: ${id.psc}")
        }
        is CellInfoGsm -> {
            val id = info.cellIdentity
            if (id.lac != Int.MAX_VALUE) details.add("LAC: ${id.lac}")
            if (id.cid != Int.MAX_VALUE) details.add("CID: ${id.cid}")
            if (id.bsic != Int.MAX_VALUE) details.add("BSIC: ${id.bsic}")
        }
    }
    c.addView(label(if (details.isEmpty()) "شناسه و باند: توسط دستگاه ارائه نشده" else details.joinToString("  •  "), 11f, muted), vlp(0, 0))

    val actionText = if (info.isRegistered) "در حال حاضر متصل است" else "رفتن به تنظیمات انتخاب شبکه"
    c.addView(button(actionText, !info.isRegistered) {
        if (!info.isRegistered) {
            try {
                startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))
            } catch (_: Throwable) {
                try {
                    startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                } catch (_: Throwable) {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }
    }, vlp(0, 10))
    return c
}

private fun cellDbm(info: CellInfo): Int? = try {
    val value = when (info) {
        is CellInfoLte -> info.cellSignalStrength.dbm
        is CellInfoNr -> if (Build.VERSION.SDK_INT >= 29) info.cellSignalStrength.dbm else Int.MAX_VALUE
        is CellInfoWcdma -> info.cellSignalStrength.dbm
        is CellInfoGsm -> info.cellSignalStrength.dbm
        else -> Int.MAX_VALUE
    }
    value.takeIf { it != Int.MAX_VALUE && it < 0 }
} catch (_: Throwable) { null }

private fun networkTypeName(tm: TelephonyManager): String = when (tm.dataNetworkType) {
    TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
    TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
    TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP,
    TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
    TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
    TelephonyManager.NETWORK_TYPE_GPRS, TelephonyManager.NETWORK_TYPE_EDGE,
    TelephonyManager.NETWORK_TYPE_CDMA, TelephonyManager.NETWORK_TYPE_1xRTT -> "2G"
    else -> "نامشخص"
}


private fun lteBandFromEarfcn(channel: Int): String? = when (channel) {
    in 0..599 -> "B1"
    in 600..1199 -> "B2"
    in 1200..1949 -> "B3"
    in 1950..2399 -> "B4"
    in 2400..2649 -> "B5"
    in 2750..3449 -> "B7"
    in 3450..3799 -> "B8"
    in 6150..6449 -> "B20"
    in 9210..9659 -> "B28"
    in 37750..38249 -> "B38"
    in 38650..39649 -> "B40"
    in 39650..41589 -> "B41"
    else -> null
}


// Reflection helpers keep optional cellular identity fields compatible with
// devices and SDK stubs where newer NR accessors are not exposed to Kotlin.
private fun readCellInt(target: Any, methodName: String): Int? = try {
    val value = target.javaClass.methods.firstOrNull {
        it.name == methodName && it.parameterTypes.isEmpty()
    }?.invoke(target) as? Number
    value?.toInt()?.takeIf { it >= 0 && it != Int.MAX_VALUE }
} catch (_: Throwable) { null }

private fun readCellString(target: Any, methodName: String): String? = try {
    target.javaClass.methods.firstOrNull {
        it.name == methodName && it.parameterTypes.isEmpty()
    }?.invoke(target) as? String
} catch (_: Throwable) { null }
