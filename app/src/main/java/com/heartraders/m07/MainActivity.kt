package com.heartraders.m07

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var badgeGlobal: TextView
    private lateinit var txtPermisoEstado: TextView
    private lateinit var btnPermiso: Button
    private lateinit var txtLogs: TextView
    private val testExecutor = Executors.newSingleThreadExecutor()
    private val testClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }

        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#050507"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 60, 48, 84)
        }
        scroll.addView(root)

        fun fondo(colorBg: String, colorBorde: String = "#27272A", radio: Float = 28f, grosor: Int = 2) =
            GradientDrawable().apply {
                setColor(Color.parseColor(colorBg))
                setStroke(grosor, Color.parseColor(colorBorde))
                cornerRadius = radio
            }

        fun tarjeta(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = fondo("#0E0E12", "#1F1F24", 36f)
            setPadding(40, 36, 40, 36)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, 0, 28)
            layoutParams = lp
        }

        fun etiquetaPaso(texto: String) = TextView(this).apply {
            text = texto
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#10B981"))
            letterSpacing = 0.08f
            setPadding(0, 0, 0, 6)
        }

        fun tituloTarjeta(texto: String) = TextView(this).apply {
            text = texto
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 8)
        }

        fun descripcion(texto: String) = TextView(this).apply {
            text = texto
            textSize = 13f
            setTextColor(Color.parseColor("#A1A1AA"))
            setLineSpacing(4f, 1.0f)
            setPadding(0, 0, 0, 20)
        }

        fun campo(hintText: String, valor: String, esPin: Boolean = false) = EditText(this).apply {
            hint = hintText
            setText(valor)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#52525B"))
            background = fondo("#050507", "#27272A", 24f)
            setPadding(36, 30, 36, 30)
            if (esPin) {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 4, 0, 18)
            layoutParams = lp
        }

        fun botonPrimario(texto: String, onClick: () -> Unit) = Button(this).apply {
            text = texto
            isAllCaps = false
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            background = fondo("#10B981", "#10B981", 24f, 0)
            setTextColor(Color.parseColor("#050507"))
            setPadding(24, 28, 24, 28)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 4, 0, 14)
            layoutParams = lp
            setOnClickListener { onClick() }
        }

        fun botonSecundario(texto: String, colorTexto: String = "#E4E4E7", onClick: () -> Unit) = Button(this).apply {
            text = texto
            isAllCaps = false
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            background = fondo("#18181B", "#27272A", 24f, 2)
            setTextColor(Color.parseColor(colorTexto))
            setPadding(24, 26, 24, 26)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 4, 0, 12)
            layoutParams = lp
            setOnClickListener { onClick() }
        }

        fun interruptor(texto: String, activo: Boolean, onChange: (Boolean) -> Unit) = Switch(this).apply {
            text = texto
            isChecked = activo
            textSize = 14f
            setTextColor(Color.parseColor("#E4E4E7"))
            setPadding(0, 8, 0, 18)
            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        }

        // ==================== ENCABEZADO ====================
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 32)
        }
        header.addView(TextView(this).apply {
            text = "AlDía Conector."
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        header.addView(TextView(this).apply {
            text = "Sincroniza tus notificaciones bancarias en segundos."
            textSize = 13f
            setTextColor(Color.parseColor("#A1A1AA"))
            setPadding(0, 6, 0, 18)
        })
        badgeGlobal = TextView(this).apply {
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(28, 14, 28, 14)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        header.addView(badgeGlobal)
        root.addView(header)

        // ==================== PASO 1: PERMISO DE ANDROID ====================
        val cardPermiso = tarjeta()
        cardPermiso.addView(etiquetaPaso("PASO 1 DE 2"))
        cardPermiso.addView(tituloTarjeta("Permiso de lectura"))
        txtPermisoEstado = descripcion("Activa este permiso para que la app detecte tus notificaciones bancarias incluso con la pantalla apagada.")
        cardPermiso.addView(txtPermisoEstado)
        btnPermiso = botonSecundario("Activar permiso en Android") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        cardPermiso.addView(btnPermiso)
        root.addView(cardPermiso)

        // ==================== SELECTOR DE APP (TABS) ====================
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = fondo("#0E0E12", "#1F1F24", 28f)
            setPadding(10, 10, 10, 10)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, 0, 24)
            layoutParams = lp
        }

        val tabAlDia = TextView(this).apply {
            text = "AlDía (Gastos)"
            gravity = Gravity.CENTER
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(16, 22, 16, 22)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tabPagos = TextView(this).apply {
            text = "Alerta de Pagos"
            gravity = Gravity.CENTER
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(16, 22, 16, 22)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        tabBar.addView(tabAlDia)
        tabBar.addView(tabPagos)
        root.addView(tabBar)

        // ==================== CONTENEDOR: ALDÍA (M-06) ====================
        val panelAlDia = tarjeta()
        panelAlDia.addView(etiquetaPaso("PASO 2 DE 2"))
        panelAlDia.addView(tituloTarjeta("Conectar con AlDía"))
        panelAlDia.addView(descripcion("Abre AlDía en tu navegador, toca el botón \"Conectar\", copia tu código privado y pégalo aquí."))

        val inputM06Token = campo("Pega aquí tu código privado", prefs.getString("m06_token", "") ?: "")
        val swM06 = interruptor("Registro automático de gastos", prefs.getBoolean("m06_activo", false)) { checked ->
            prefs.edit().putBoolean("m06_activo", checked).apply()
            actualizarEstadoUI()
        }

        panelAlDia.addView(inputM06Token)
        panelAlDia.addView(swM06)
        panelAlDia.addView(botonPrimario("Guardar y activar") {
            val tk = inputM06Token.text.toString().trim()
            if (tk.isEmpty()) {
                Toast.makeText(this, "Pega primero tu código privado de AlDía", Toast.LENGTH_SHORT).show()
                return@botonPrimario
            }
            prefs.edit().putString("m06_token", tk).putBoolean("m06_activo", true).apply()
            swM06.isChecked = true
            actualizarEstadoUI()
            Toast.makeText(this, "¡Listo! AlDía quedó conectado", Toast.LENGTH_SHORT).show()
        })
        panelAlDia.addView(botonSecundario("Probar conexión ahora") {
            val tk = inputM06Token.text.toString().trim()
            if (tk.isEmpty()) {
                Toast.makeText(this, "Primero guarda tu código privado", Toast.LENGTH_SHORT).show()
                return@botonSecundario
            }
            enviarPruebaM06(tk)
        })
        root.addView(panelAlDia)

        // ==================== CONTENEDOR: ALERTA DE PAGOS (M-07) ====================
        val panelPagos = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        val cardDueno = tarjeta()
        cardDueno.addView(etiquetaPaso("DUEÑO DEL NEGOCIO"))
        cardDueno.addView(tituloTarjeta("Enviar pagos recibidos"))
        cardDueno.addView(descripcion("Conecta este celular para anunciar cada transferencia en tu caja."))
        val inputM07Token = campo("Código del comercio", prefs.getString("token", "") ?: "")
        val swM07 = interruptor("Envío automático activo", prefs.getBoolean("modo_dueno_activo", false)) { checked ->
            prefs.edit().putBoolean("modo_dueno_activo", checked).apply()
            actualizarEstadoUI()
        }
        cardDueno.addView(inputM07Token)
        cardDueno.addView(swM07)
        cardDueno.addView(botonPrimario("Guardar Modo Dueño") {
            val tk = inputM07Token.text.toString().trim()
            if (tk.isEmpty()) {
                Toast.makeText(this, "Pega el código del comercio", Toast.LENGTH_SHORT).show()
                return@botonPrimario
            }
            prefs.edit().putString("token", tk).putBoolean("modo_dueno_activo", true).apply()
            swM07.isChecked = true
            actualizarEstadoUI()
            Toast.makeText(this, "Modo Dueño activado", Toast.LENGTH_SHORT).show()
        })
        panelPagos.addView(cardDueno)

        val cardCajero = tarjeta()
        cardCajero.addView(etiquetaPaso("CAJERO / ALTAVOZ"))
        cardCajero.addView(tituloTarjeta("Anunciar pagos en voz alta"))
        val inputSlug = campo("Código de tienda (ej: demo)", prefs.getString("slug", "") ?: "")
        val inputPin = campo("PIN de caja", prefs.getString("pin", "") ?: "", true)
        val txtEstadoCajero = descripcion(if (MonitorService.activo) "● Escuchando pagos en voz alta" else "Estado: Detenido")
        cardCajero.addView(inputSlug)
        cardCajero.addView(inputPin)
        cardCajero.addView(txtEstadoCajero)
        cardCajero.addView(botonPrimario("Activar voz en caja") {
            val slug = inputSlug.text.toString().trim().lowercase()
            val pin = inputPin.text.toString().trim()
            if (slug.isEmpty() || pin.isEmpty()) {
                Toast.makeText(this, "Ingresa código de tienda y PIN", Toast.LENGTH_SHORT).show()
                return@botonPrimario
            }
            prefs.edit().putString("slug", slug).putString("pin", pin).apply()
            ContextCompat.startForegroundService(this, Intent(this, MonitorService::class.java))
            txtEstadoCajero.text = "● Escuchando pagos en voz alta"
            Toast.makeText(this, "Voz activada. Ya puedes bloquear la pantalla.", Toast.LENGTH_LONG).show()
        })
        cardCajero.addView(botonSecundario("Detener voz", "#F87171") {
            stopService(Intent(this, MonitorService::class.java))
            txtEstadoCajero.text = "Estado: Detenido"
            Toast.makeText(this, "Monitor detenido", Toast.LENGTH_SHORT).show()
        })
        panelPagos.addView(cardCajero)
        root.addView(panelPagos)

        fun seleccionarTab(esAlDia: Boolean) {
            panelAlDia.visibility = if (esAlDia) View.VISIBLE else View.GONE
            panelPagos.visibility = if (esAlDia) View.GONE else View.VISIBLE

            tabAlDia.background = if (esAlDia) fondo("#10B981", "#10B981", 22f, 0) else null
            tabAlDia.setTextColor(if (esAlDia) Color.parseColor("#050507") else Color.parseColor("#A1A1AA"))

            tabPagos.background = if (!esAlDia) fondo("#10B981", "#10B981", 22f, 0) else null
            tabPagos.setTextColor(if (!esAlDia) Color.parseColor("#050507") else Color.parseColor("#A1A1AA"))
        }

        tabAlDia.setOnClickListener { seleccionarTab(true) }
        tabPagos.setOnClickListener { seleccionarTab(false) }
        seleccionarTab(true)

        // ==================== OPCIONES AVANZADAS (OCULTAS POR DEFECTO) ====================
        val panelAvanzado = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        val btnToggleAvanzado = TextView(this).apply {
            text = "Opciones avanzadas ▾"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#71717A"))
            setPadding(16, 20, 16, 24)
            setOnClickListener {
                val abrir = panelAvanzado.visibility == View.GONE
                panelAvanzado.visibility = if (abrir) View.VISIBLE else View.GONE
                text = if (abrir) "Ocultar opciones avanzadas ▴" else "Opciones avanzadas ▾"
            }
        }
        root.addView(btnToggleAvanzado)

        val cardAvanzado = tarjeta()
        cardAvanzado.addView(etiquetaPaso("CONFIGURACIÓN TÉCNICA"))
        cardAvanzado.addView(tituloTarjeta("Filtro y Webhook Universal"))
        cardAvanzado.addView(
            interruptor("Filtrar solo bancos, billeteras y SMS", prefs.getBoolean("solo_bancos", true)) { checked ->
                prefs.edit().putBoolean("solo_bancos", checked).apply()
            }
        )
        val inputCustomUrl = campo("URL destino personalizada (https://...)", prefs.getString("custom_url", "") ?: "")
        val inputCustomToken = campo("Token opcional", prefs.getString("custom_token", "") ?: "")
        val swCustom = interruptor("Activar webhook personalizado", prefs.getBoolean("custom_activo", false)) { checked ->
            prefs.edit().putBoolean("custom_activo", checked).apply()
        }
        cardAvanzado.addView(inputCustomUrl)
        cardAvanzado.addView(inputCustomToken)
        cardAvanzado.addView(swCustom)
        cardAvanzado.addView(botonSecundario("Guardar Webhook") {
            prefs.edit()
                .putString("custom_url", inputCustomUrl.text.toString().trim())
                .putString("custom_token", inputCustomToken.text.toString().trim())
                .apply()
            Toast.makeText(this, "Webhook guardado", Toast.LENGTH_SHORT).show()
        })

        cardAvanzado.addView(TextView(this).apply {
            text = "Actividad reciente"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, 24, 0, 10)
        })
        txtLogs = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#A1A1AA"))
            typeface = Typeface.MONOSPACE
            setPadding(0, 4, 0, 16)
        }
        cardAvanzado.addView(txtLogs)
        cardAvanzado.addView(botonSecundario("Actualizar registro") { actualizarEstadoUI() })
        cardAvanzado.addView(botonSecundario("Limpiar registro", "#A1A1AA") {
            prefs.edit().remove("historial_logs").apply()
            actualizarEstadoUI()
        })

        panelAvanzado.addView(cardAvanzado)
        root.addView(panelAvanzado)

        setContentView(scroll)
        actualizarEstadoUI()
    }

    override fun onResume() {
        super.onResume()
        actualizarEstadoUI()
    }

    private fun tienePermisoNotificaciones(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val cn = ComponentName(this, NotificacionListener::class.java).flattenToString()
        return flat.contains(cn) || flat.contains(packageName)
    }

    private fun actualizarEstadoUI() {
        val permisoOk = tienePermisoNotificaciones()
        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)
        val m06Ok = prefs.getBoolean("m06_activo", false) && !prefs.getString("m06_token", "").isNullOrBlank()
        val m07Ok = prefs.getBoolean("modo_dueno_activo", false) && !prefs.getString("token", "").isNullOrBlank()

        val bgBadge = GradientDrawable().apply { cornerRadius = 50f }
        if (permisoOk && (m06Ok || m07Ok)) {
            badgeGlobal.text = "● Conectado y funcionando en segundo plano"
            badgeGlobal.setTextColor(Color.parseColor("#34D399"))
            bgBadge.setColor(Color.parseColor("#064E3B"))
            bgBadge.setStroke(2, Color.parseColor("#10B981"))
        } else {
            badgeGlobal.text = "● Completa los 2 pasos para activar"
            badgeGlobal.setTextColor(Color.parseColor("#FBBF24"))
            bgBadge.setColor(Color.parseColor("#451A03"))
            bgBadge.setStroke(2, Color.parseColor("#B45309"))
        }
        badgeGlobal.background = bgBadge

        if (permisoOk) {
            txtPermisoEstado.text = "✓ Permiso concedido. La app ya puede leer tus alertas bancarias en segundo plano."
            txtPermisoEstado.setTextColor(Color.parseColor("#34D399"))
            btnPermiso.text = "Revisar permiso en Android"
        } else {
            txtPermisoEstado.text = "Activa este permiso para detectar tus compras y transferencias incluso con la pantalla bloqueada."
            txtPermisoEstado.setTextColor(Color.parseColor("#A1A1AA"))
            btnPermiso.text = "Activar permiso en Android"
        }

        val logs = prefs.getString("historial_logs", "") ?: ""
        txtLogs.text = if (logs.isBlank()) "Sin envíos registrados todavía." else logs
    }

    private fun enviarPruebaM06(token: String) {
        Toast.makeText(this, "Enviando compra de prueba...", Toast.LENGTH_SHORT).show()
        testExecutor.execute {
            try {
                val payload = JSONObject()
                    .put("token", token)
                    .put("source", "sms")
                    .put("sender", "Bancolombia")
                    .put("body", "Bancolombia le informa Compra por \$12.500,00 en PRUEBA CELULAR ${System.currentTimeMillis() % 1000}.")
                    .toString()

                val req = Request.Builder()
                    .url("${MonitorService.SUPABASE_URL}/functions/v1/m06-ingest")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                testClient.newCall(req).execute().use { resp ->
                    val ok = resp.isSuccessful
                    //NotificacionListener.registrarLog(this, "Prueba AlDía", if (ok) "OK (${resp.code})" else "Error ${resp.code}")
                    runOnUiThread {
                        actualizarEstadoUI()
                        Toast.makeText(
                            this,
                            if (ok) "¡Conexión exitosa! Revisa tu panel de AlDía" else "Error HTTP ${resp.code}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                //NotificacionListener.registrarLog(this, "Prueba AlDía", "Fallo red")
                runOnUiThread {
                    actualizarEstadoUI()
                    Toast.makeText(this, "Sin conexión: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
