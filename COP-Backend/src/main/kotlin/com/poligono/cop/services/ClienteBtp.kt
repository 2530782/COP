package com.poligono.cop.services

import com.poligono.cop.Configuracion
import com.poligono.cop.models.ConfirmacionParaBtp
import com.poligono.cop.models.RespuestaDeBtp
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json

/** Lo que respondió BTP al pedirle confirmar una entrevista. */
sealed class ResultadoConfirmacion {
    /** 200: BTP la confirmó. */
    data class Aceptada(val estado: String, val mensaje: String) : ResultadoConfirmacion()

    /** 404: ya no existe o el candidato quitó el permiso. */
    data class NoExiste(val mensaje: String) : ResultadoConfirmacion()

    /** 409: no se puede confirmar (cancelada, realizada o ya pasó); trae el estado actual. */
    data class NoSePuede(val estado: String?, val mensaje: String) : ResultadoConfirmacion()

    /** 401, 503, error de red o tiempo agotado: no se cambia nada. */
    data object Fallo : ResultadoConfirmacion()
}

/**
 * Cliente HTTP de COP hacia BTP (Bolsa de Trabajo Polígono).
 * POST {BTP_URL_BASE}/integracion/cop/entrevistas/{id}/confirmar con el encabezado X-Clave-Retorno.
 */
object ClienteBtp {

    /** Solo para las pruebas: motor simulado (MockEngine) en lugar de la red real. */
    var motorPruebas: HttpClientEngine? = null

    private val json = Json { ignoreUnknownKeys = true }

    private fun crearCliente(): HttpClient {
        val configuracion: HttpClientConfig<*>.() -> Unit = {
            expectSuccess = false

            // BTP en Render gratis tarda hasta un minuto en despertar
            install(HttpTimeout) {
                requestTimeoutMillis = 70_000
                connectTimeoutMillis = 70_000
                socketTimeoutMillis = 70_000
            }
        }

        val motor = motorPruebas

        return if (motor != null) {
            HttpClient(motor, configuracion)
        } else {
            HttpClient(CIO, configuracion)
        }
    }

    suspend fun confirmar(
        idEntrevista: Int,
        correoCandidato: String
    ): ResultadoConfirmacion {
        val clave = Configuracion.btpClaveRetorno ?: return ResultadoConfirmacion.Fallo
        val url = "${Configuracion.btpUrlBase.trimEnd('/')}/integracion/cop/entrevistas/$idEntrevista/confirmar"

        return try {
            crearCliente().use { http ->
                val respuesta = http.post(url) {
                    header("X-Clave-Retorno", clave)
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(ConfirmacionParaBtp.serializer(), ConfirmacionParaBtp(correoCandidato)))
                }

                val cuerpo = runCatching {
                    json.decodeFromString(RespuestaDeBtp.serializer(), respuesta.bodyAsText())
                }.getOrNull()

                when (respuesta.status.value) {
                    200 -> ResultadoConfirmacion.Aceptada(
                        estado = cuerpo?.estado ?: "Confirmada",
                        mensaje = cuerpo?.mensaje ?: "Tu asistencia quedó confirmada."
                    )
                    404 -> ResultadoConfirmacion.NoExiste(
                        mensaje = cuerpo?.mensaje ?: "Esta entrevista ya no está disponible."
                    )
                    409 -> ResultadoConfirmacion.NoSePuede(
                        estado = cuerpo?.estado,
                        mensaje = cuerpo?.mensaje ?: "Esta entrevista ya no se puede confirmar."
                    )
                    else -> ResultadoConfirmacion.Fallo
                }
            }
        } catch (e: Exception) {
            // Red caída, BTP dormido más de 70 s, etc.: no se cambia nada
            ResultadoConfirmacion.Fallo
        }
    }
}
