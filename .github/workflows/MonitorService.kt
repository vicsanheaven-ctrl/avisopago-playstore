package com.heartraders.m07

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

class MonitorService : Service(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsListo = false
    private var scheduler: ScheduledExecutorService? = null
    private val client = OkHttpClient()
    private val pagosVistos = HashSet<String>()
    private var primeraCarga = true

    companion object {
        const val SUPABASE_URL = "https://lkvpvaybrxmznahznsln.supabase.co"
        const val SUPABASE_KEY = "sb_publishable_YMHx-XXLMzrqmguHuqqPwg_DWZ0LYdU"
        const val CHANNEL_ID = "m07_monitor_canal"
        var activo = false
    }

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
        crearCanalNotificacion()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("es", "CO")
            ttsListo = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)
        val slug = prefs.getString("slug", "")?.trim().orEmpty()
        val pin = prefs.getString("pin", "")?.trim().orEmpty()

        val notificacion = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Nexo Sync Activo")
            .setContentText("Escuchando transferencias para: $slug")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()

        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, 1, notificacion, tipo)

        activo = true
        primeraCarga = true
        pagosVistos.clear()

        scheduler?.shutdownNow()
        scheduler = Executors.newSingleThreadScheduledExecutor()
        scheduler?.scheduleWithFixedDelay({
            consultarPagos(slug, pin)
        }, 0, 4, TimeUnit.SECONDS)

        return START_STICKY
    }

    private fun consultarPagos(slug: String, pin: String) {
        if (slug.isEmpty() || pin.isEmpty()) return
        try {
            val payload = JSONObject()
                .put("p_slug", slug)
                .put("p_pin", pin)
                .toString()

            val request = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/rpc/iniciar_monitor_caja")
                .addHeader("apikey", SUPABASE_KEY)
                .addHeader("Authorization", "Bearer $SUPABASE_KEY")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return
                val bodyStr = response.body?.string() ?: return
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("ok", false)) return

                val pagos = json.optJSONArray("pagos") ?: return
                if (primeraCarga) {
                    for (i in 0 until pagos.length()) {
                        val id = pagos.getJSONObject(i).optString("id")
                        if (id.isNotEmpty()) pagosVistos.add(id)
                    }
                    primeraCarga = false
                    return
                }

                for (i in pagos.length() - 1 downTo 0) {
                    val p = pagos.getJSONObject(i)
                    val id = p.optString("id")
                    if (id.isNotEmpty() && !pagosVistos.contains(id)) {
                        pagosVistos.add(id)
                        val monto = Math.round(p.optDouble("monto", 0.0))
                        val plataforma = p.optString("plataforma", "transferencia")
                        hablar("Recibió $monto pesos por $plataforma")
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun hablar(texto: String) {
        if (ttsListo) {
            tts?.speak(texto, TextToSpeech.QUEUE_ADD, null, "pago_${System.currentTimeMillis()}")
        }
    }

    private fun crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CHANNEL_ID,
                ""Nexo Sync - Monitor en Segundo Plano"",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
        }
    }

    override fun onDestroy() {
        activo = false
        scheduler?.shutdownNow()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
