package com.heartraders.m07

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class NotificacionListener : NotificationListenerService() {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val scheduler = Executors.newScheduledThreadPool(2)
    private val recientes = ConcurrentHashMap<String, Long>()
    private val demorasReintento = longArrayOf(3L, 10L, 30L)

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            requestRebind(ComponentName(this, NotificacionListener::class.java))
        } catch (_: Exception) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.isOngoing) return

        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)
        val modoDueno = prefs.getBoolean("modo_dueno_activo", false)
        val token = prefs.getString("token", "")?.trim().orEmpty()
        if (!modoDueno || token.isEmpty()) return

        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        // Filtro obligatorio por política de privacidad: solo leer apps autorizadas por el usuario
        val leerTodas = prefs.getBoolean("leer_todas_apps", false)
        if (!leerTodas) {
            val appsPermitidas = prefs.getStringSet("apps_permitidas", emptySet()).orEmpty()
            if (!appsPermitidas.contains(pkg)) return
        }

        val extras = sbn.notification.extras ?: return
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val texto = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()).trim()

        if (titulo.isBlank() && texto.isBlank()) return

        val ahora = System.currentTimeMillis()
        val firma = "$pkg|$titulo|$texto"
        val ultimoEnvio = recientes[firma]
        if (ultimoEnvio != null && (ahora - ultimoEnvio) < 10_000L) return
        recientes[firma] = ahora
        if (recientes.size > 100) {
            recientes.entries.removeIf { (ahora - it.value) > 60_000L }
        }

        val payload = JSONObject()
            .put("token", token)
            .put("source", "push")
            .put("app", pkg)
            .put("titulo", titulo)
            .put("texto", texto)
            .toString()

        enviarConReintentos(payload, 0)
    }

    private fun enviarConReintentos(payload: String, intento: Int) {
        scheduler.execute {
            var debeReintentar = false
            try {
                val request = Request.Builder()
                    .url("${MonitorService.SUPABASE_URL}/functions/v1/bridge-ingest")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(request).execute().use { response ->
                    val code = response.code
                    if (!response.isSuccessful && (code >= 500 || code == 408 || code == 429)) {
                        debeReintentar = true
                    }
                }
            } catch (_: Exception) {
                debeReintentar = true
            }

            if (debeReintentar && intento < demorasReintento.size) {
                val esperaSeg = demorasReintento[intento]
                scheduler.schedule({
                    enviarConReintentos(payload, intento + 1)
                }, esperaSeg, TimeUnit.SECONDS)
            }
        }
    }

    override fun onDestroy() {
        scheduler.shutdownNow()
        super.onDestroy()
    }
}
