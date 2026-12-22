package com.heartraders.m07

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.Executors

class NotificacionListener : NotificationListenerService() {

    private val client = OkHttpClient()
    private val executor = Executors.newSingleThreadExecutor()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)
        val modoDueno = prefs.getBoolean("modo_dueno_activo", false)
        val token = prefs.getString("token", "")?.trim().orEmpty()
        if (!modoDueno || token.isEmpty()) return

        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val extras = sbn.notification.extras
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val texto = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        if (titulo.isBlank() && texto.isBlank()) return

        executor.execute {
            try {
                val payload = JSONObject()
                    .put("token", token)
                    .put("source", "push")
                    .put("app", pkg)
                    .put("titulo", titulo)
                    .put("texto", texto)
                    .toString()

                val request = Request.Builder()
                    .url("${MonitorService.SUPABASE_URL}/functions/v1/bridge-ingest")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(request).execute().close()
            } catch (_: Exception) {
            }
        }
    }
}
