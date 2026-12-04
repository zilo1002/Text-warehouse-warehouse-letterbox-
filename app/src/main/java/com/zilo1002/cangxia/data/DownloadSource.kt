package com.zilo1002.cangxia.data

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale
import java.util.TimeZone

/**
 * 1.7.2: where updates and cloud fonts come from. In mainland China, Gitee (fast there, GitHub is often blocked);
 * everywhere else, GitHub (Gitee is slow abroad, and new versions reach GitHub first). The other source is the
 * fallback. The decision follows the mobile network the phone is on right now, so a mainland user travelling
 * abroad switches automatically; without a mobile network it falls back to the SIM, then the time zone.
 */
enum class DownloadSource(
    val latestReleaseApi: String,
    val fontsBaseUrl: String,
) {
    GITEE(
        "https://gitee.com/api/v5/repos/zilozarael/cangxia/releases/latest",
        "https://gitee.com/zilozarael/cangxia/releases/download/fonts-1/",
    ),
    GITHUB(
        "https://api.github.com/repos/zilo1002/cangxia/releases/latest",
        "https://github.com/zilo1002/cangxia/releases/download/fonts-1/",
    ),
    ;

    companion object {
        private val mainlandZones = setOf("Asia/Shanghai", "Asia/Chongqing", "Asia/Chungking", "Asia/Harbin", "Asia/Urumqi", "Asia/Kashgar", "PRC")

        /** Pure, unit-tested: the order to try sources in. */
        fun order(networkCountry: String?, simCountry: String?, timeZoneId: String?): List<DownloadSource> {
            val net = networkCountry?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val sim = simCountry?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val mainland = when {
                net.isNotEmpty() -> net == "cn"
                sim.isNotEmpty() -> sim == "cn"
                else -> timeZoneId in mainlandZones
            }
            return if (mainland) listOf(GITEE, GITHUB) else listOf(GITHUB, GITEE)
        }

        fun order(context: Context): List<DownloadSource> {
            val tm = runCatching { context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }.getOrNull()
            val net = runCatching { tm?.networkCountryIso }.getOrNull()
            val sim = runCatching { tm?.simCountryIso }.getOrNull()
            return order(net, sim, TimeZone.getDefault().id)
        }
    }
}
