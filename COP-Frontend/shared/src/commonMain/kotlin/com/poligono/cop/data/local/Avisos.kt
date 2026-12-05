package com.poligono.cop.data.local

import com.poligono.cop.plataforma.leerLocal
import com.poligono.cop.plataforma.guardarLocal
import com.poligono.cop.plataforma.borrarLocal
import com.poligono.cop.domain.model.MisEntrevistas
import com.poligono.cop.domain.model.Cita
import com.poligono.cop.domain.model.Entrevista
import com.poligono.cop.domain.model.Notificacion
import com.poligono.cop.domain.util.FechasApp
import com.poligono.cop.plataforma.ahoraMillis
import com.poligono.cop.plataforma.cancelarRecordatorio
import com.poligono.cop.plataforma.mostrarNotificacion
import com.poligono.cop.plataforma.programarRecordatorio

/** COP-RN-10, COP-RN-11, COP-RI-02 y COP-RNN-07: recordatorios y avisos de citas. */
object Avisos {

    private const val HORA_MS = 3_600_000L

    // Los ids de las notificaciones no deben chocar: citas (id), avisos (100000+), entrevistas (200000+)
    private const val BASE_ENTREVISTAS = 200_000
    private const val CLAVE_ENTREVISTAS = "entrevistas_conocidas"

    /** Programa un recordatorio 24 h antes de cada cita activa y quita los de citas que ya no aplican. */
    fun sincronizarRecordatorios(citas: List<Cita>) {
        val ahora = ahoraMillis()
        val anticipacion = AlmacenLocal.leerConfiguracion().horasRecordatorio * HORA_MS

        for (cita in citas) {
            val momentoAviso = FechasApp.millisDe(cita.fecha, cita.hora) - anticipacion

            if (cita.estado.activa && momentoAviso > ahora) {
                programarRecordatorio(
                    id = cita.id,
                    titulo = "Recordatorio de tu cita",
                    mensaje = "Mañana tienes ${cita.servicio} a las ${cita.hora} en el Polígono Guadalupe.",
                    cuandoMillis = momentoAviso
                )
            } else {
                cancelarRecordatorio(cita.id)
            }
        }
    }

    /** COP-RNN-07: citas de las próximas 24 horas, para mostrarlas DENTRO de la app. */
    fun citasProximas(citas: List<Cita>): List<Cita> {
        val ahora = ahoraMillis()
        val limite = ahora + AlmacenLocal.leerConfiguracion().horasRecordatorio * HORA_MS

        return citas.filter { cita ->
            cita.estado.activa && FechasApp.millisDe(cita.fecha, cita.hora) in ahora..limite
        }
    }

    /** Entrevistas de trabajo (de BTP) de las próximas horas, para el mismo recordatorio dentro de la app. */
    fun entrevistasProximas(entrevistas: List<Entrevista>): List<Entrevista> {
        val ahora = ahoraMillis()
        val limite = ahora + AlmacenLocal.leerConfiguracion().horasRecordatorio * HORA_MS

        return entrevistas.filter { entrevista ->
            entrevista.activa && FechasApp.millisDe(entrevista.fecha, entrevista.hora) in ahora..limite
        }
    }

    /**
     * Entrevistas de trabajo (BTP): avisa cuando llega una nueva, cuando cambia la fecha u hora,
     * y cuando se cancela; además programa su recordatorio igual que el de las citas.
     * La primera vez (recién iniciada la sesión) solo se guardan, sin avisar de golpe.
     */
    fun avisarEntrevistas(mias: MisEntrevistas) {
        val conocidas = leerEntrevistasConocidas()
        val actuales = mias.proximas + mias.anteriores
        val ahora = ahoraMillis()
        val anticipacion = AlmacenLocal.leerConfiguracion().horasRecordatorio * HORA_MS

        if (conocidas != null) {
            for (e in mias.proximas) {
                val antes = conocidas[e.id]

                if (antes == null && e.activa) {
                    mostrarNotificacion(
                        BASE_ENTREVISTAS + e.id,
                        "Nueva entrevista de trabajo",
                        "${e.empresa} te agendó una entrevista para ${e.puesto}: ${FechasApp.larga(e.fecha)} a las ${e.hora}."
                    )
                } else if (antes != null && e.estado == "Cancelada" && !antes.startsWith("Cancelada|")) {
                    mostrarNotificacion(
                        BASE_ENTREVISTAS + e.id,
                        "Entrevista cancelada",
                        "${e.empresa} canceló la entrevista para ${e.puesto}."
                    )
                } else if (antes != null && e.activa && !antes.endsWith("|${e.fecha}|${e.hora}")) {
                    mostrarNotificacion(
                        BASE_ENTREVISTAS + e.id,
                        "Cambió tu entrevista",
                        "${e.empresa}: ahora es el ${FechasApp.larga(e.fecha)} a las ${e.hora}."
                    )
                }
            }

            // Las que BTP borró: sin recordatorio
            for (id in conocidas.keys) {
                if (actuales.none { it.id == id }) {
                    cancelarRecordatorio(BASE_ENTREVISTAS + id)
                }
            }
        }

        for (e in actuales) {
            val momentoAviso = FechasApp.millisDe(e.fecha, e.hora) - anticipacion

            if (e.activa && momentoAviso > ahora) {
                programarRecordatorio(
                    id = BASE_ENTREVISTAS + e.id,
                    titulo = "Recordatorio de entrevista",
                    mensaje = "Tienes entrevista con ${e.empresa} el ${FechasApp.larga(e.fecha)} a las ${e.hora}.",
                    cuandoMillis = momentoAviso
                )
            } else {
                cancelarRecordatorio(BASE_ENTREVISTAS + e.id)
            }
        }

        guardarEntrevistasConocidas(actuales)
    }

    /** Al cerrar sesión se olvida lo que se sabía de las entrevistas de esa cuenta. */
    fun olvidarEntrevistas() {
        borrarLocal(CLAVE_ENTREVISTAS)
    }

    /** id -> "estado|fecha|hora", o null si nunca se han revisado en esta sesión. */
    private fun leerEntrevistasConocidas(): Map<Int, String>? {
        val texto = leerLocal(CLAVE_ENTREVISTAS) ?: return null

        return texto.split(";")
            .filter { it.isNotBlank() }
            .mapNotNull { linea ->
                val id = linea.substringBefore("=").toIntOrNull() ?: return@mapNotNull null
                id to linea.substringAfter("=")
            }
            .toMap()
    }

    private fun guardarEntrevistasConocidas(entrevistas: List<Entrevista>) {
        val texto = entrevistas.joinToString(";") { "${it.id}=${it.estado}|${it.fecha}|${it.hora}" }
        guardarLocal(CLAVE_ENTREVISTAS, texto)
    }

    /** Muestra como notificación del teléfono los avisos que todavía no se habían mostrado. */
    fun mostrarNuevos(avisos: List<Notificacion>) {
        val mostrados = AlmacenLocal.avisosMostrados().toMutableSet()

        // Recién iniciada la sesión: no se muestran de golpe los avisos viejos
        if (mostrados.isEmpty()) {
            AlmacenLocal.guardarAvisosMostrados(avisos.map { it.id }.toSet() + setOf(0))
            return
        }

        val nuevos = avisos.filter { !it.leida && it.id !in mostrados }

        for (aviso in nuevos) {
            // Se suma 100000 para que no choque con el id de los recordatorios
            mostrarNotificacion(100_000 + aviso.id, aviso.titulo, aviso.mensaje)
            mostrados.add(aviso.id)
        }

        if (nuevos.isNotEmpty()) {
            AlmacenLocal.guardarAvisosMostrados(mostrados)
        }
    }
}
