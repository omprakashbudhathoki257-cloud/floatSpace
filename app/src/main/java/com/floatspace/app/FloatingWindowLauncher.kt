package com.floatspace.app

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.util.Log

class FloatingWindowLauncher(private val context: Context) {
    fun launch(packageName: String): LaunchOutcome {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return LaunchOutcome(LaunchResult.NOT_INSTALLED, "This application is not installed or has no public launcher entry.")
        return try {
            val bounds = sensibleBounds()
            val options = ActivityOptions.makeBasic().apply {
                // This is the supported Android API. ColorOS decides whether the
                // requested bounds become a true freeform window on this device.
                setLaunchBounds(bounds)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent, options.toBundle())
            LaunchOutcome(
                LaunchResult.STARTED,
                "Launch request sent. Android/ColorOS decides whether this app opens floating or fullscreen."
            )
        } catch (security: SecurityException) {
            Log.w(TAG, "Floating launch rejected by system", security)
            LaunchOutcome(LaunchResult.FAILED, "The system rejected this launch request. Check floating-window permissions and device settings.")
        } catch (error: Exception) {
            Log.e(TAG, "Floating launch failed", error)
            LaunchOutcome(LaunchResult.FAILED, "Could not start this application: ${error.message ?: "unknown error"}")
        }
    }

    private fun sensibleBounds(): Rect {
        val metrics = context.resources.displayMetrics
        val width = (metrics.widthPixels * 0.78f).toInt().coerceAtLeast(480)
        val height = (metrics.heightPixels * 0.62f).toInt().coerceAtLeast(700)
        return Rect(
            ((metrics.widthPixels - width) / 2).coerceAtLeast(0),
            (metrics.heightPixels * 0.13f).toInt(),
            ((metrics.widthPixels + width) / 2).coerceAtMost(metrics.widthPixels),
            ((metrics.heightPixels * 0.13f).toInt() + height).coerceAtMost(metrics.heightPixels)
        )
    }

    companion object { private const val TAG = "FloatSpaceLauncher" }
}
