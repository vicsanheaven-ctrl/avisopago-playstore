package com.heartraders.m07

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

class MonitorService : Service(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsListo = false
    private val ttsLock = Any()
    private val colaPendiente = ConcurrentLinkedQueue<String>()

    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private var scheduler: ScheduledExecutorService? = null
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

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
        audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .build()
        inicializarTts()
        crearCanalNotificacion()
    }

    private fun inicializarTts() {
        synchronized(ttsLock) {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
            ttsListo = false
            tts = TextToSpeech(this, this)
        }
    }

    override fun onInit(status: Int) {
        synchronized(ttsLock) {
            if (status == TextToSpeech.SUCCESS) {
                val motor = tts ?: return
                motor.setAudioAttributes(audioAttributes)
                val resCo = motor.setLanguage(Locale("es", "CO"))
                if (resCo == TextToSpeech.LANG_MISSING_DATA || resCo == TextToSpeech.LANG_NOT_SUPPORTED) {
                    motor.setLanguage(Locale("es", "ES"))
                }
                motor.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        liberarFocoAudio()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        liberarFocoAudio()
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        liberarFocoAudio()
                    }
                })
                ttsListo = true
                vaciarColaPendiente()
            } else {
                ttsListo = false
            }
        }
    }

    private fun vaciarColaPendiente() {
        while (true) {
            val texto = colaPendiente.poll() ?: break
            reproducirAhora(texto)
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
        synchronized(ttsLock) {
            if (!ttsListo || tts == null) {
                colaPendiente.add(texto)
                inicializarTts()
                return
            }
            val resultado = reproducirAhora(texto)
            if (resultado == TextToSpeech.ERROR) {
                colaPendiente.add(texto)
                inicializarTts()
            }
        }
    }

    private fun reproducirAhora(texto: String): Int {
        return try {
            focusRequest?.let { audioManager?.requestAudioFocus(it) }
            tts?.speak(texto, TextToSpeech.QUEUE_ADD, null, "pago_${System.currentTimeMillis()}")
                ?: TextToSpeech.ERROR
        } catch (_: Exception) {
            TextToSpeech.ERROR
        }
    }

    private fun liberarFocoAudio() {
        try {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        } catch (_: Exception) {
        }
    }

    private fun crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CHANNEL_ID,
                "Nexo Sync - Monitor en Segundo Plano",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
        }
    }

    override fun onDestroy() {
        activo = false
        scheduler?.shutdownNow()
        liberarFocoAudio()
        synchronized(ttsLock) {
            ttsListo = false
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
