package com.zilo1002.cangxia

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 2.6.6.4 更新后预加载: right after an update is installed (MY_PACKAGE_REPLACED, delivered before she
 * opens the app), get the first launch ready so a writer with a 开屏动画 never sees a blank frame first:
 *  - write the bundled startup profile now (profileinstaller would otherwise only do it after the first
 *    launch), so the system can compile the start-up path instead of interpreting it on that launch;
 *  - decode the 开屏动画 picture / video cover once, regenerating the cover cache if it is missing,
 *    so onCreate's synchronous first-frame decode is a quick cached read;
 *  - leave the process warm (classes loaded, preferences read) for the tap that follows.
 * Nothing here changes any setting or file she sees; every step is best-effort.
 */
class UpdateWarmupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val result = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                runCatching { androidx.profileinstaller.ProfileInstaller.writeProfile(app) }
                runCatching {
                    val cfg = com.zilo1002.cangxia.ui.splash.SplashStore.load(app)
                    val file = java.io.File(com.zilo1002.cangxia.ui.splash.SplashStore.dir(app), cfg.file)
                    if (cfg.enabled && cfg.file.isNotEmpty() && file.isFile) {
                        com.zilo1002.cangxia.ui.splash.SplashPreload.preloadSync(app, cfg)
                        // A video with no cover yet: preloadSync started an async decode that also writes
                        // the cover cache; make sure it is written before the broadcast is finished.
                        if (cfg.type == "video") com.zilo1002.cangxia.ui.splash.splashFirstFrameCached(app, file, cfg.type)
                    }
                }
                runCatching { com.zilo1002.cangxia.ui.theme.UserTheme.load(app) }
            } finally {
                result.finish()
            }
        }.start()
    }
}
