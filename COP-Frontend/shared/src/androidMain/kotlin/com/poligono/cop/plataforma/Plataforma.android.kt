package com.poligono.cop.plataforma

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Contexto de la aplicación. MainActivity llama a ContextoAndroid.iniciar(applicationContext)
 * y los Workers también, porque pueden ejecutarse con la app cerrada.
 */
object ContextoAndroid {

    lateinit var app: Context
        private set

    /**
     * Canal de avisos con importancia ALTA: suena, vibra, aparece arriba de la pantalla
     * (aunque se esté usando otra app) y en la pantalla de bloqueo.
     * Android no deja subir la importancia de un canal ya creado, por eso tiene id nuevo.
     */
    const val CANAL_CITAS = "cop_avisos"
    private const val CANAL_VIEJO = "cop_citas"

    fun iniciar(contexto: Context) {
        app = contexto.applicationContext
        crearCanal()
    }

    fun preferencias(): SharedPreferences {
        return app.getSharedPreferences("cop_datos", Context.MODE_PRIVATE)
    }

    private fun crearCanal() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sonido = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val atributosSonido = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val canal = NotificationChannel(
                CANAL_CITAS,
                "Avisos de citas",
                NotificationManager.IMPORTANCE_HIGH
            )
            canal.description = "Recordatorios y cambios en tus citas y entrevistas"
            canal.setSound(sonido, atributosSonido)
            canal.enableVibration(true)
            canal.vibrationPattern = longArrayOf(0, 300, 200, 300)
            canal.enableLights(true)
            canal.lightColor = COLOR_GUINDA
            canal.lockscreenVisibility = Notification.VISIBILITY_PRIVATE

            val manager = app.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(canal)

            // El canal de la versión anterior (sin sonido ni ventana emergente) ya no se usa
            manager.deleteNotificationChannel(CANAL_VIEJO)
        }
    }

    /** Guinda institucional para el ícono de las notificaciones. */
    val COLOR_GUINDA: Int = 0xFF691C32.toInt()
}

// ---------- Almacenamiento local ----------

actual fun guardarLocal(clave: String, valor: String) {
    ContextoAndroid.preferencias()
        .edit()
        .putString(clave, valor)
        .apply()
}

actual fun leerLocal(clave: String): String? {
    return ContextoAndroid.preferencias().getString(clave, null)
}

actual fun borrarLocal(clave: String) {
    ContextoAndroid.preferencias()
        .edit()
        .remove(clave)
        .apply()
}

// ---------- Reloj ----------

actual fun ahoraMillis(): Long {
    return System.currentTimeMillis()
}

actual fun desfaseZonaMinutos(): Int {
    return TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
}

actual fun nombreDispositivo(): String {
    return "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
}

// ---------- Acciones del sistema ----------

private fun iniciarActividad(intent: Intent): Boolean {
    return try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ContextoAndroid.app.startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }
}

actual fun abrirEnlace(url: String): Boolean {
    return iniciarActividad(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

actual fun llamarTelefono(numero: String): Boolean {
    // ACTION_DIAL abre el marcador sin necesitar permiso de llamadas
    val soloNumero = numero.substringBefore("ext").filter { it.isDigit() }
    return iniciarActividad(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$soloNumero")))
}

actual fun abrirWhatsapp(numero: String, mensaje: String): Boolean {
    val soloNumero = numero.filter { it.isDigit() }
    val url = "https://wa.me/52$soloNumero?text=${Uri.encode(mensaje)}"
    return iniciarActividad(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

actual fun abrirComoLlegar(latitud: Double, longitud: Double, nombre: String): Boolean {
    // Google Maps u otra app de mapas instalada; si no hay, se abre en el navegador
    val geo = Uri.parse("geo:0,0?q=$latitud,$longitud(${Uri.encode(nombre)})")

    if (iniciarActividad(Intent(Intent.ACTION_VIEW, geo))) {
        return true
    }

    val web = "https://www.google.com/maps/dir/?api=1&destination=$latitud,$longitud"
    return abrirEnlace(web)
}

actual fun agregarAlCalendario(
    titulo: String,
    descripcion: String,
    ubicacion: String,
    inicioMillis: Long,
    finMillis: Long
): Boolean {
    val intent = Intent(Intent.ACTION_INSERT)
    intent.data = CalendarContract.Events.CONTENT_URI
    intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, inicioMillis)
    intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, finMillis)
    intent.putExtra(CalendarContract.Events.TITLE, titulo)
    intent.putExtra(CalendarContract.Events.DESCRIPTION, descripcion)
    intent.putExtra(CalendarContract.Events.EVENT_LOCATION, ubicacion)

    return iniciarActividad(intent)
}

// ---------- Notificaciones y recordatorios ----------

@SuppressLint("MissingPermission")
actual fun mostrarNotificacion(id: Int, titulo: String, mensaje: String) {
    val contexto = ContextoAndroid.app

    // COP-RNN-07: si no hay permiso, el aviso se ve dentro de la app (pantalla de inicio)
    if (!notificacionesPermitidas()) {
        return
    }

    val abrirApp = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName) ?: Intent()
    val pendiente = PendingIntent.getActivity(
        contexto,
        id,
        abrirApp,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // En la pantalla de bloqueo, si el usuario eligió ocultar el contenido, se ve solo esto
    val versionPublica = NotificationCompat.Builder(contexto, ContextoAndroid.CANAL_CITAS)
        .setSmallIcon(iconoNotificacion(contexto))
        .setColor(ContextoAndroid.COLOR_GUINDA)
        .setContentTitle("COP")
        .setContentText("Tienes un aviso nuevo")
        .build()

    val notificacion = NotificationCompat.Builder(contexto, ContextoAndroid.CANAL_CITAS)
        .setSmallIcon(iconoNotificacion(contexto))
        .setColor(ContextoAndroid.COLOR_GUINDA)
        .setContentTitle(titulo)
        .setContentText(mensaje)
        .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
        .setContentIntent(pendiente)
        .setAutoCancel(true)
        // Android 7 o anterior (sin canales): sonido, vibración y ventana emergente
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setPublicVersion(versionPublica)
        .setShowWhen(true)
        .setWhen(System.currentTimeMillis())
        .build()

    NotificationManagerCompat.from(contexto).notify(id, notificacion)
}

/** Ícono blanco de la app para la barra de estado (res/drawable/ic_notificacion.xml de androidApp). */
private fun iconoNotificacion(contexto: Context): Int {
    val propio = contexto.resources.getIdentifier("ic_notificacion", "drawable", contexto.packageName)
    return if (propio != 0) propio else android.R.drawable.ic_popup_reminder
}

/*
 * Recordatorios: se programan con AlarmManager (setAndAllowWhileIdle), que despierta al teléfono
 * aunque la app esté cerrada y el teléfono en reposo, sin pedir permisos especiales.
 * Se guardan en el teléfono para volver a programarlos si el teléfono se reinicia (ReceptorAvisos).
 */
private const val PREFIJO_RECORDATORIO = "recordatorio_"

actual fun programarRecordatorio(id: Int, titulo: String, mensaje: String, cuandoMillis: Long) {
    if (cuandoMillis <= System.currentTimeMillis()) {
        return
    }

    val contexto = ContextoAndroid.app

    // Versiones anteriores lo programaban con WorkManager: se quita para no repetirlo
    WorkManager.getInstance(contexto).cancelUniqueWork("recordatorio_$id")

    ContextoAndroid.preferencias().edit()
        .putString(PREFIJO_RECORDATORIO + id, listOf(cuandoMillis.toString(), titulo, mensaje).joinToString(SEPARADOR))
        .apply()

    programarAlarma(contexto, id, titulo, mensaje, cuandoMillis)
}

actual fun cancelarRecordatorio(id: Int) {
    val contexto = ContextoAndroid.app

    WorkManager.getInstance(contexto).cancelUniqueWork("recordatorio_$id")
    ContextoAndroid.preferencias().edit().remove(PREFIJO_RECORDATORIO + id).apply()

    val alarmas = contexto.getSystemService(AlarmManager::class.java)
    alarmas.cancel(intentRecordatorio(contexto, id, "", ""))
}

private const val SEPARADOR = "\u001F"

internal fun programarAlarma(
    contexto: Context,
    id: Int,
    titulo: String,
    mensaje: String,
    cuandoMillis: Long
) {
    val alarmas = contexto.getSystemService(AlarmManager::class.java)
    val pendiente = intentRecordatorio(contexto, id, titulo, mensaje)

    alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuandoMillis, pendiente)
}

private fun intentRecordatorio(
    contexto: Context,
    id: Int,
    titulo: String,
    mensaje: String
): PendingIntent {
    val intent = Intent(contexto, ReceptorAvisos::class.java)
    intent.action = ReceptorAvisos.ACCION_RECORDATORIO
    intent.putExtra("id", id)
    intent.putExtra("titulo", titulo)
    intent.putExtra("mensaje", mensaje)

    return PendingIntent.getBroadcast(
        contexto,
        id,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}

/** Vuelve a programar los recordatorios guardados (después de reiniciar el teléfono). */
internal fun reprogramarRecordatoriosGuardados(contexto: Context) {
    val preferencias = contexto.getSharedPreferences("cop_datos", Context.MODE_PRIVATE)
    val ahora = System.currentTimeMillis()
    val vencidos = mutableListOf<String>()

    for ((clave, valor) in preferencias.all) {
        if (!clave.startsWith(PREFIJO_RECORDATORIO) || valor !is String) {
            continue
        }

        val partes = valor.split(SEPARADOR)
        val id = clave.removePrefix(PREFIJO_RECORDATORIO).toIntOrNull()
        val cuando = partes.getOrNull(0)?.toLongOrNull()

        if (id == null || cuando == null || partes.size < 3 || cuando <= ahora) {
            vencidos.add(clave)
        } else {
            programarAlarma(contexto, id, partes[1], partes[2], cuando)
        }
    }

    val editor = preferencias.edit()
    vencidos.forEach { editor.remove(it) }
    editor.apply()
}

/** Quita el recordatorio ya mostrado de la lista guardada. */
internal fun olvidarRecordatorio(contexto: Context, id: Int) {
    contexto.getSharedPreferences("cop_datos", Context.MODE_PRIVATE)
        .edit()
        .remove(PREFIJO_RECORDATORIO + id)
        .apply()
}

actual fun programarRevisionAvisos() {
    val restricciones = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val peticion = PeriodicWorkRequestBuilder<RevisarAvisosWorker>(15, TimeUnit.MINUTES)
        .setConstraints(restricciones)
        .build()

    WorkManager.getInstance(ContextoAndroid.app).enqueueUniquePeriodicWork(
        "revisar_avisos",
        ExistingPeriodicWorkPolicy.KEEP,
        peticion
    )
}

actual fun cancelarRevisionAvisos() {
    val contexto = ContextoAndroid.app
    val manager = WorkManager.getInstance(contexto)
    manager.cancelUniqueWork("revisar_avisos")
    manager.cancelAllWork()

    // Al cerrar sesión no deben quedar recordatorios de esta cuenta en el teléfono
    val preferencias = ContextoAndroid.preferencias()
    val ids = preferencias.all.keys
        .filter { it.startsWith(PREFIJO_RECORDATORIO) }
        .mapNotNull { it.removePrefix(PREFIJO_RECORDATORIO).toIntOrNull() }

    ids.forEach { cancelarRecordatorio(it) }
}

// ---------- Permisos de avisos ----------

actual fun notificacionesPermitidas(): Boolean {
    val contexto = ContextoAndroid.app

    val conPermiso = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    return conPermiso && NotificationManagerCompat.from(contexto).areNotificationsEnabled()
}

actual fun abrirAjustesNotificaciones(): Boolean {
    val contexto = ContextoAndroid.app

    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${contexto.packageName}"))
    }

    return iniciarActividad(intent)
}

/** La app no está limitada por el ahorro de batería (los avisos llegan con la app cerrada). */
actual fun avisosConAppCerradaPermitidos(): Boolean {
    val contexto = ContextoAndroid.app
    val energia = contexto.getSystemService(PowerManager::class.java)

    return energia.isIgnoringBatteryOptimizations(contexto.packageName)
}

@SuppressLint("BatteryLife")
actual fun pedirAvisosConAppCerrada(): Boolean {
    val contexto = ContextoAndroid.app
    val intent = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${contexto.packageName}")
    )

    // Si el teléfono no tiene esa pantalla, se abre la lista general de batería
    return iniciarActividad(intent) || iniciarActividad(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}

// ---------- Composables ----------

@Composable
actual fun ManejarAtras(habilitado: Boolean, alRegresar: () -> Unit) {
    BackHandler(enabled = habilitado, onBack = alRegresar)
}

@Composable
actual fun PedirPermisoNotificaciones() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return
    }

    val contexto = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        val concedido = ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (!concedido) {
            lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
