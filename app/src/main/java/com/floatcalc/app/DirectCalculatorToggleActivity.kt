package com.floatcalc.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat

/**
 * Transparent, no-history trampoline Activity that lets external apps toggle
 * FloatCalc's calculator panel directly (without showing the floating orb).
 *
 * Routing through an Activity ensures legal foreground-service startup on
 * Android 12+ and allows launching the overlay permission settings screen
 * automatically if permission has not been granted yet.
 */
class DirectCalculatorToggleActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleToggleIntent(intent)
        finishSilently()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        handleToggleIntent(intent)
        finishSilently()
    }

    private fun handleToggleIntent(incomingIntent: Intent?) {
        if (incomingIntent?.action != ACTION_TOGGLE_DIRECT_CALCULATOR) {
            return
        }

        if (!hasOverlayPermission()) {
            getSharedPreferences(FloatCalcPreferences.PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(FloatCalcPreferences.PREF_FLOATING_CALCULATOR, false)
                .apply()
            GlobalCalculatorTileService.requestRefresh(this)
            Toast.makeText(
                this,
                "Allow Display over other apps for FloatCalc",
                Toast.LENGTH_SHORT
            ).show()
            openOverlayPermissionSettings()
            return
        }

        val serviceIntent = Intent(this, CalculatorOverlayService::class.java).apply {
            action = CalculatorOverlayService.ACTION_TOGGLE_DIRECT
        }
        ContextCompat.startForegroundService(this, serviceIntent)
    }

    private fun hasOverlayPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun openOverlayPermissionSettings() {
        val appSettingsIntent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            startActivity(appSettingsIntent)
            return
        } catch (_: Exception) {
        }

        val generalSettingsIntent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(generalSettingsIntent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Open Settings > Apps > Special app access > Display over other apps",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun finishSilently() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object {
        const val ACTION_TOGGLE_DIRECT_CALCULATOR =
            "com.floatcalc.app.action.TOGGLE_DIRECT_CALCULATOR"
    }
}
