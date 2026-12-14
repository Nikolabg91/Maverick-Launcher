package com.maverick.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.maverick.launcher.MainActivity
import com.maverick.launcher.data.LauncherSystem
import com.maverick.launcher.data.SettingsRepository

/**
 * Servis pristupacnosti koji Home dugme vodi na Maverick (i preskace sistemski launcher)
 * na uredjajima gde se podrazumevani launcher ne moze promeniti (npr. Google TV).
 * Radi samo ako ga korisnik ukljuci u Podesavanja -> Opste.
 */
class HomeButtonService : AccessibilityService() {

    private val settings get() = SettingsRepository.get(this).settings.value

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || !settings.overrideHome) return false
        if (event.action == KeyEvent.ACTION_UP) openLauncher()
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !settings.skipStockLauncher) return
        if (event.packageName?.toString() in LauncherSystem.STOCK_LAUNCHERS) openLauncher()
    }

    override fun onInterrupt() = Unit

    private fun openLauncher() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
        )
    }
}
