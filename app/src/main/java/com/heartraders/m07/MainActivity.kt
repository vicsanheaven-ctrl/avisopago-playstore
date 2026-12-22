package com.heartraders.m07

import android.Manifest
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var badgeGlobal: TextView
    private lateinit var txtPermisoEstado: TextView
    private lateinit var btnPermiso: Button

    // Paquetes de apps bancarias principales
    private val bancosDisponibles = listOf(
        "Nequi" to "com.nequi.MobileApp",
        "Daviplata" to "com.davivienda.daviplataapp",
        "Bancolombia" to "com.todo1.mobile",
        "Bancolombia A la Mano" to "com.bancolombia.alamano",
        "Davivienda" to "com.davivienda.daviviendaapp",
        "Nu (Nubank)" to "com.nu.production",
        "Lulo Bank" to "com.lulobank.app",
        "Dale!" to "com.aval.dale",
        "Banco Caja Social" to "com.bcs.app"
    )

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

        // Inicializar bancos por defecto la primera vez
        if (!prefs.contains("apps_permitidas")) {
            val defaults = bancosDisponibles.map { it.second }.toSet()
            prefs.edit().putStringSet("apps_permitidas", defaults).apply()
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 56, 48, 84)
        }
        scroll.addView(root)

        fun fondo(colorBg: String, colorBorde: String = "#334155", radio: Float = 28f, grosor: Int = 2) =
            GradientDrawable().apply {
                setColor(Color.parseColor(colorBg))
                setStroke(grosor, Color.parseColor(colorBorde))
                cornerRadius = radio
            }

        fun tarjeta(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = fondo("#111827", "#1F2937", 36f)
            setPadding(40, 36, 40, 36)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, 0, 26)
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
            setTextColor(Color.parseColor("#94A3B8"))
            setLineSpacing(4f, 1.0f)
            setPadding(0, 0, 0, 18)
        }

        fun campo(hintText: String, valor: String, esPin: Boolean = false) = EditText(this).apply {
            hint = hintText
            setText(valor)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            background = fondo("#0F172A", "#334155", 22f)
            setPadding(34, 28, 34, 28)
            if (esPin) {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 4, 0, 16)
            layoutParams = lp
        }

        fun botonPrimario(texto: String, onClick: () -> Unit) = Button(this).apply {
            text = texto
            isAllCaps = false
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            background = fondo("#10B981", "#10B981", 22f, 0)
            setTextColor(Color.parseColor("#052E16"))
            setPadding(24, 26, 24, 26)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 4, 0, 12)
            layoutParams = lp
            setOnClickListener { onClick() }
        }

        fun botonSecundario(texto: String, colorTexto: String = "#E2E8F0", onClick: () -> Unit) = Button(this).apply {
            text = texto
            isAllCaps = false
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            background = fondo("#1E293B", "#334155", 22f, 2)
            setTextColor(Color.parseColor(colorTexto))
            setPadding(24, 24, 24, 24)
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
            setTextColor(Color.parseColor("#E2E8F0"))
            setPadding(0, 8, 0, 16)
            setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        }

        // ==================== ENCABEZADO PAYVOICE ====================
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 28)
        }
        header.addView(TextView(this).apply {
            text = "PayVoice"
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        header.addView(TextView(this).apply {
            text = "Escucha cada transferencia real en tu caja al instante."
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            setPadding(0, 6, 0, 16)
        })
        badgeGlobal = TextView(this).apply {
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(26, 12, 26, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        header.addView(badgeGlobal)
        root.addView(header)

        // ==================== SELECTOR DE MODO (DUEÑO VS CAJA) ====================
        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = fondo("#111827", "#1F2937", 26f)
            setPadding(10, 10, 10, 10)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 0, 0, 24)
            layoutParams = lp
        }

        val tabDueno = TextView(this).apply {
            text = "Modo Dueño"
            gravity = Gravity.CENTER
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(16, 22, 16, 22)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tabCaja = TextView(this).apply {
            text = "Modo Caja (Voz)"
            gravity = Gravity.CENTER
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(16, 22, 16, 22)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        tabBar.addView(tabDueno)
        tabBar.addView(tabCaja)
        root.addView(tabBar)

        // ==================== PANEL 1: MODO DUEÑO (EMISOR) ====================
        val panelDueno = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Tarjeta de Permiso con Divulgación Obligatoria de Google Play
        val cardPermiso = tarjeta()
        cardPermiso.addView(etiquetaPaso("PASO 1 DE 3"))
        cardPermiso.addView(tituloTarjeta("Permiso de notificaciones"))
        txtPermisoEstado = descripcion("Necesario únicamente en el celular del dueño para detectar pagos entrantes con la pantalla apagada.")
        cardPermiso.addView(txtPermisoEstado)
        btnPermiso = botonSecundario("Activar permiso en Android") {
            mostrarDivulgacionPrivacidad()
        }
        cardPermiso.addView(btnPermiso)
        panelDueno.addView(cardPermiso)

        // Tarjeta de Token del Comercio
        val cardToken = tarjeta()
        cardToken.addView(etiquetaPaso("PASO 2 DE 3"))
        cardToken.addView(tituloTarjeta("Conectar tu negocio"))
        cardToken.addView(descripcion("Pega el Token que recibiste al crear tu prueba gratis de 5 días / 50 pagos."))
        val inputToken = campo("Token de tu comercio", prefs.getString("token", "") ?: "")
        val swDueno = interruptor("Envío automático de pagos activo", prefs.getBoolean("modo_dueno_activo", false)) { checked ->
            prefs.edit().putBoolean("modo_dueno_activo", checked).apply()
            actualizarEstadoUI()
        }
        cardToken.addView(inputToken)
        cardToken.addView(swDueno)
        cardToken.addView(botonPrimario("Guardar y activar Modo Dueño") {
            val tk = inputToken.text.toString().trim()
            if (tk.isEmpty()) {
                Toast.makeText(this, "Pega primero el Token de tu comercio", Toast.LENGTH_SHORT).show()
                return@botonPrimario
            }
            prefs.edit().putString("token", tk).putBoolean("modo_dueno_activo", true).apply()
            swDueno.isChecked = true
            actualizarEstadoUI()
            Toast.makeText(this, "¡Listo! Modo Dueño activado", Toast.LENGTH_SHORT).show()
        })
        cardToken.addView(botonSecundario("¿No tienes cuenta? Crear 5 días gratis →", "#22C55E") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vicsanheaven-ctrl.github.io/m07-alerta-pagos/registro.html")))
        })
        panelDueno.addView(cardToken)

        // Tarjeta de Selector de Bancos / Apps
        val cardBancos = tarjeta()
        cardBancos.addView(etiquetaPaso("PASO 3 DE 3"))
        cardBancos.addView(tituloTarjeta("Apps bancarias autorizadas"))
        cardBancos.addView(descripcion("PayVoice solo leerá notificaciones de las apps que dejes marcadas aquí."))

        val swTodas = interruptor("Permitir cualquier app bancaria o billetera", prefs.getBoolean("leer_todas_apps", false)) { checked ->
            prefs.edit().putBoolean("leer_todas_apps", checked).apply()
        }
        cardBancos.addView(swTodas)

        val seleccionadas = prefs.getStringSet("apps_permitidas", emptySet()).orEmpty().toMutableSet()
        bancosDisponibles.forEach { (nombre, pkg) ->
            val cb = CheckBox(this).apply {
                text = nombre
                isChecked = seleccionadas.contains(pkg)
                setTextColor(Color.parseColor("#E2E8F0"))
                textSize = 14f
                setPadding(12, 10, 12, 10)
                setOnCheckedChangeListener { _, isChecked ->
                    val actual = prefs.getStringSet("apps_permitidas", emptySet()).orEmpty().toMutableSet()
                    if (isChecked) actual.add(pkg) else actual.remove(pkg)
                    prefs.edit().putStringSet("apps_permitidas", actual).apply()
                }
            }
            cardBancos.addView(cb)
        }
        panelDueno.addView(cardBancos)
        root.addView(panelDueno)

        // ==================== PANEL 2: MODO CAJA (RECEPTOR / VOZ) ====================
        val panelCaja = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        val cardCajero = tarjeta()
        cardCajero.addView(etiquetaPaso("PUNTO DE VENTA / ALTAVOZ"))
        cardCajero.addView(tituloTarjeta("Anunciar pagos en voz alta"))
        cardCajero.addView(descripcion("Ideal para el celular o tablet del mostrador. No requiere permisos bancarios."))
        val inputSlug = campo("Código de tienda (ej: laplace)", prefs.getString("slug", "") ?: "")
        val inputPin = campo("PIN de caja", prefs.getString("pin", "") ?: "", true)
        val txtEstadoCajero = descripcion(if (MonitorService.activo) "● Escuchando pagos en voz alta" else "Estado: Detenido")

        cardCajero.addView(inputSlug)
        cardCajero.addView(inputPin)
        cardCajero.addView(txtEstadoCajero)

        cardCajero.addView(botonPrimario("Activar voz en caja") {
            val slug = inputSlug.text.toString().trim().lowercase()
            val pin = inputPin.text.toString().trim()
            if (slug.isEmpty() || pin.isEmpty()) {
                Toast.makeText(this, "Ingresa el código de tienda y el PIN", Toast.LENGTH_SHORT).show()
                return@botonPrimario
            }
            prefs.edit().putString("slug", slug).putString("pin", pin).apply()
            ContextCompat.startForegroundService(this, Intent(this, MonitorService::class.java))
            txtEstadoCajero.text = "● Escuchando pagos en voz alta"
            Toast.makeText(this, "Voz activada. Ya puedes bloquear la pantalla.", Toast.LENGTH_LONG).show()
        })

        cardCajero.addView(botonSecundario("Abrir Monitor Visual en pantalla") {
            val slug = inputSlug.text.toString().trim().lowercase()
            val url = if (slug.isNotEmpty()) {
                "https://vicsanheaven-ctrl.github.io/m07-alerta-pagos/?tienda=$slug"
            } else {
                "https://vicsanheaven-ctrl.github.io/m07-alerta-pagos/"
            }
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        })

        cardCajero.addView(botonSecundario("Detener voz", "#F87171") {
            stopService(Intent(this, MonitorService::class.java))
            txtEstadoCajero.text = "Estado: Detenido"
            Toast.makeText(this, "Monitor detenido", Toast.LENGTH_SHORT).show()
        })

        panelCaja.addView(cardCajero)
        root.addView(panelCaja)

        // ==================== ENLACE POLÍTICA DE PRIVACIDAD ====================
        val txtPrivacidad = TextView(this).apply {
            text = "Ver Política de Privacidad de PayVoice"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#64748B"))
            setPadding(16, 12, 16, 20)
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vicsanheaven-ctrl.github.io/m07-alerta-pagos/privacidad.html")))
            }
        }
        root.addView(txtPrivacidad)

        fun seleccionarTab(esDueno: Boolean) {
            panelDueno.visibility = if (esDueno) View.VISIBLE else View.GONE
            panelCaja.visibility = if (esDueno) View.GONE else View.VISIBLE

            tabDueno.background = if (esDueno) fondo("#10B981", "#10B981", 20f, 0) else null
            tabDueno.setTextColor(if (esDueno) Color.parseColor("#052E16") else Color.parseColor("#94A3B8"))

            tabCaja.background = if (!esDueno) fondo("#10B981", "#10B981", 20f, 0) else null
            tabCaja.setTextColor(if (!esDueno) Color.parseColor("#052E16") else Color.parseColor("#94A3B8"))
        }

        tabDueno.setOnClickListener { seleccionarTab(true) }
        tabCaja.setOnClickListener { seleccionarTab(false) }
        seleccionarTab(true)

        setContentView(scroll)
        actualizarEstadoUI()
    }

    override fun onResume() {
        super.onResume()
        actualizarEstadoUI()
    }

    private fun mostrarDivulgacionPrivacidad() {
        AlertDialog.Builder(this)
            .setTitle("Uso de Acceso a Notificaciones")
            .setMessage(
                "PayVoice solicita permiso de Acceso a Notificaciones únicamente para leer el monto y remitente de las transferencias entrantes de las apps bancarias que tú selecciones, y anunciarlas en voz alta en tu caja.\n\n" +
                "• Nunca pedimos claves ni accedemos a tu saldo.\n" +
                "• Ignoramos chats, correos y notificaciones personales.\n" +
                "• Los registros se eliminan automáticamente cada 48 horas."
            )
            .setPositiveButton("Entiendo y autorizo") { _, _ ->
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun tienePermisoNotificaciones(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val cn = ComponentName(this, NotificacionListener::class.java).flattenToString()
        return flat.contains(cn) || flat.contains(packageName)
    }

    private fun actualizarEstadoUI() {
        val permisoOk = tienePermisoNotificaciones()
        val prefs = getSharedPreferences("m07_prefs", MODE_PRIVATE)
        val duenoOk = prefs.getBoolean("modo_dueno_activo", false) && !prefs.getString("token", "").isNullOrBlank()

        val bgBadge = GradientDrawable().apply { cornerRadius = 50f }
        if (permisoOk && duenoOk) {
            badgeGlobal.text = "● PayVoice activo en segundo plano"
            badgeGlobal.setTextColor(Color.parseColor("#34D399"))
            bgBadge.setColor(Color.parseColor("#064E3B"))
            bgBadge.setStroke(2, Color.parseColor("#10B981"))
        } else {
            badgeGlobal.text = "● Configura tu modo para comenzar"
            badgeGlobal.setTextColor(Color.parseColor("#FBBF24"))
            bgBadge.setColor(Color.parseColor("#451A03"))
            bgBadge.setStroke(2, Color.parseColor("#B45309"))
        }
        badgeGlobal.background = bgBadge

        if (permisoOk) {
            txtPermisoEstado.text = "✓ Permiso activo. PayVoice ya puede detectar tus pagos con la pantalla apagada."
            txtPermisoEstado.setTextColor(Color.parseColor("#34D399"))
            btnPermiso.text = "Revisar permiso en Android"
        } else {
            txtPermisoEstado.text = "Activa este permiso para detectar pagos entrantes incluso con el celular bloqueado."
            txtPermisoEstado.setTextColor(Color.parseColor("#94A3B8"))
            btnPermiso.text = "Activar permiso en Android"
        }
    }
}
