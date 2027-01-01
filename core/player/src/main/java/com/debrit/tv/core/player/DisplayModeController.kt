package com.debrit.tv.core.player

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import kotlin.math.abs

class DisplayModeController(private val activity: Activity) {

    private var originalModeId: Int? = null

    fun applyDisplayMode(
        frameRate: Float?,
        targetWidth: Int?,
        targetHeight: Int?,
        matchResolution: Boolean,
        matchFrameRate: Boolean
    ) {
        val display = currentDisplay() ?: return
        val window = activity.window
        val params = window.attributes

        if (originalModeId == null) {
            originalModeId = params.preferredDisplayModeId.takeIf { it > 0 } ?: display.mode.modeId
        }

        val currentMode = display.mode
        val modes = display.supportedModes.orEmpty()
        if (modes.isEmpty()) return

        val desiredW = if (matchResolution && targetWidth != null && targetWidth > 0) targetWidth else currentMode.physicalWidth
        val desiredH = if (matchResolution && targetHeight != null && targetHeight > 0) targetHeight else currentMode.physicalHeight

        val bestMode = if (matchFrameRate && frameRate != null && frameRate > 1f) {
            modes
                .filter { mode ->
                    if (matchResolution) {
                        mode.physicalWidth == desiredW && mode.physicalHeight == desiredH
                    } else {
                        mode.physicalWidth == currentMode.physicalWidth && mode.physicalHeight == currentMode.physicalHeight
                    }
                }
                .minByOrNull { mode -> frameRateDistance(mode.refreshRate, frameRate) }
                ?: modes.minByOrNull { mode -> frameRateDistance(mode.refreshRate, frameRate) }
        } else {
            modes.firstOrNull { it.physicalWidth == desiredW && it.physicalHeight == desiredH }
        }

        if (bestMode != null && bestMode.modeId != params.preferredDisplayModeId) {
            params.preferredDisplayModeId = bestMode.modeId
            window.attributes = params
        }
    }

    fun applySurfaceFrameRate(surface: Surface?, frameRate: Float?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        if (surface == null || !surface.isValid) return
        if (frameRate == null || frameRate <= 1f) return

        val compatibility = if (frameRate in 23.5f..24.5f || frameRate in 29.5f..30.5f || frameRate in 59.5f..60.5f) {
            Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
        } else {
            Surface.FRAME_RATE_COMPATIBILITY_DEFAULT
        }
        surface.setFrameRate(frameRate, compatibility)
    }

    fun restoreOriginalMode() {
        val savedModeId = originalModeId ?: return
        val window = activity.window
        val params = window.attributes
        if (params.preferredDisplayModeId != savedModeId) {
            params.preferredDisplayModeId = savedModeId
            window.attributes = params
        }
        originalModeId = null
    }

    private fun currentDisplay(): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        } ?: activity.getSystemService(WindowManager::class.java)?.defaultDisplay
    }

    private fun frameRateDistance(displayHz: Float, contentFps: Float): Float {
        val direct = abs(displayHz - contentFps)
        val doubleRate = abs(displayHz - (contentFps * 2f))
        return minOf(direct, doubleRate)
    }
}
