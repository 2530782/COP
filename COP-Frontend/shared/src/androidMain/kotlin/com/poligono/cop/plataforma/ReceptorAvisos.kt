package com.poligono.cop.plataforma

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Recibe, aunque la app esté cerrada:
 *  - la alarma de un recordatorio (muestra la notificación con sonido), y
 *  - el reinicio del teléfono o la actualización de la app (vuelve a programar los
 *    recordatorios y revisa si hay avisos nuevos).
 * Se declara en el AndroidManifest.xml de androidApp.
 */
class ReceptorAvisos : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intent: Intent) {
        ContextoAndroid.iniciar(contexto)

        when (intent.action) {
            ACCION_RECORDATORIO -> {
                val id = intent.getIntExtra("id", 0)
                val titulo = intent.getStringExtra("titulo") ?: "Recordatorio"
                val mensaje = intent.getStringExtra("mensaje") ?: "Tienes una cita en el Polígono Guadalupe."

                mostrarNotificacion(id, titulo, mensaje)
                olvidarRecordatorio(contexto, id)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                reprogramarRecordatoriosGuardados(contexto)
                revisarAhora(contexto)
            }
        }
    }

    /** Una revisión de avisos en cuanto haya internet (la periódica sigue cada 15 min). */
    private fun revisarAhora(contexto: Context) {
        val restricciones = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val peticion = OneTimeWorkRequestBuilder<RevisarAvisosWorker>()
            .setConstraints(restricciones)
            .build()

        WorkManager.getInstance(contexto).enqueue(peticion)
    }

    companion object {
        const val ACCION_RECORDATORIO = "com.poligono.cop.RECORDATORIO"
    }
}
