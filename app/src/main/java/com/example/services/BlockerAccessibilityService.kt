package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class BlockerAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var lastBlockedPackage: String? = null
    private var overlayShown = false
    private var overlayView: View? = null
    private var temporarilyAllowedPackage: String? = null
    private var allowUntilTime: Long = 0L

    override fun onServiceConnected() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.packageName == null) return

        val currentPackage = event.packageName.toString()
        val now = System.currentTimeMillis()

        // Ignore our own app & system UI
        if (currentPackage == packageName || currentPackage == "com.android.systemui") return

        // Temporary allow window
        if (
            temporarilyAllowedPackage == currentPackage &&
            now < allowUntilTime
        ) {
            return
        }

        // Allow window expired → reset
        if (now >= allowUntilTime) {
            temporarilyAllowedPackage = null
        }

        if (isBlocked(currentPackage)) {
            if (!overlayShown || lastBlockedPackage != currentPackage) {
                lastBlockedPackage = currentPackage
                showOverlay(currentPackage)
                overlayShown = true
            }
        } else {
            if (overlayShown) {
                removeOverlay()
                overlayShown = false
                lastBlockedPackage = null
            }
        }
    }

    override fun onInterrupt() {}

    private fun isBlocked(pkg: String): Boolean {
        AppBlockConfig.blockedApps.forEach {
            if (pkg.contains(it, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun showOverlay(pkg: String) {
        if (overlayView != null) return

        val inflater = LayoutInflater.from(this)
        overlayView = inflater.inflate(R.layout.overlay_blocked, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )
        overlayView!!.findViewById<View>(R.id.hiddenButton).setOnClickListener {

            // Allow this app for 10 seconds
            temporarilyAllowedPackage = pkg
            allowUntilTime = System.currentTimeMillis() + 3_000

            // Exit current app safely
            performGlobalAction(GLOBAL_ACTION_HOME)

            removeOverlay()
            overlayShown = false
            lastBlockedPackage = null
        }

        windowManager?.addView(overlayView, params)
    }

    private fun removeOverlay() {
        try {
            if (overlayView != null) {
                windowManager?.removeView(overlayView)
                overlayView = null
            }
        } catch (_: Exception) {
            overlayView = null
        }
    }
    override fun onDestroy() {
        removeOverlay()
        overlayShown = false
        lastBlockedPackage = null
        temporarilyAllowedPackage = null
        super.onDestroy()
    }
}