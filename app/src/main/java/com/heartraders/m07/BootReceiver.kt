package com.heartraders.m07

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val esReinicio = action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED

        if (!esReinicio) return

        val prefs = context.getSharedPreferences("m07_prefs", Context.MODE_PRIVATE)
        val slug = prefs.getString("slug", "")?.trim().orEmpty()
        val pin = prefs.getString("pin", "")?.trim().orEmpty()

        if (slug.isNotEmpty() && pin.isNotEmpty()) {
            try {
                val serviceIntent = Intent(context, MonitorService::class.java)
                ContextCompat.startForegroundService(context, serviceIntent)
            } catch (_: Exception) {
            }
        }
    }
}
