package com.poligono.cop.services

import com.poligono.cop.Configuracion
import com.poligono.cop.data.Bitacora
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Envío de correos (códigos para recuperar la contraseña).
 *
 * Usa la API de Brevo por HTTPS porque Render bloquea el correo normal (SMTP)
 * en el plan gratis. Se configura con las variables de entorno:
 *   BREVO_API_KEY     clave de la API de Brevo
 *   CORREO_REMITENTE  correo verificado en Brevo (el que aparece como remitente)
 * Si no existen, no se envía nada y la app sigue funcionando como antes.
 */
object Correo {

    private const val URL_BREVO = "https://api.brevo.com/v3/smtp/email"

    private val cliente: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    /** true si el servidor tiene configurado el servicio de correo. */
    val configurado: Boolean
        get() = Configuracion.brevoApiKey != null && Configuracion.correoRemitente != null

    /** Envía el código de 6 dígitos. Regresa true si Brevo aceptó el correo. */
    fun enviarCodigo(
        para: String,
        nombre: String,
        codigo: String
    ): Boolean {
        val html = """
            <div style="font-family: Arial, sans-serif; color: #23191C">
              <div style="background: #691C32; color: #FFFFFF; padding: 16px 20px; border-bottom: 4px solid #BC955C">
                <strong>Citas Oficiales Polígono</strong>
              </div>
              <div style="padding: 20px">
                <p>Hola, $nombre:</p>
                <p>Tu código para cambiar tu contraseña es:</p>
                <p style="font-size: 28px; font-weight: bold; letter-spacing: 6px; color: #691C32">$codigo</p>
                <p>Vence en 15 minutos. Si tú no lo pediste, ignora este correo: tu contraseña no cambia.</p>
                <p style="color: #5E5053">Centro de Desarrollo Comunitario Polígono Guadalupe</p>
              </div>
            </div>
        """.trimIndent()

        return enviar(
            para = para,
            asunto = "Tu código para cambiar la contraseña: $codigo",
            html = html
        )
    }

    fun enviar(
        para: String,
        asunto: String,
        html: String
    ): Boolean {
        val clave = Configuracion.brevoApiKey ?: return false
        val remitente = Configuracion.correoRemitente ?: return false

        // El JSON se arma con la librería para que los textos queden bien escapados
        val cuerpo = buildJsonObject {
            putJsonObject("sender") {
                put("name", Configuracion.nombreRemitente)
                put("email", remitente)
            }
            putJsonArray("to") {
                addJsonObject {
                    put("email", para)
                }
            }
            put("subject", asunto)
            put("htmlContent", html)
        }

        val peticion = HttpRequest.newBuilder()
            .uri(URI.create(URL_BREVO))
            .timeout(Duration.ofSeconds(15))
            .header("api-key", clave)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(cuerpo.toString()))
            .build()

        return try {
            val respuesta = cliente.send(peticion, HttpResponse.BodyHandlers.ofString())

            if (respuesta.statusCode() in 200..299) {
                Bitacora.info("Correo enviado: $asunto")
                true
            } else {
                Bitacora.error("Brevo respondió ${respuesta.statusCode()}: ${respuesta.body().take(300)}", null)
                false
            }
        } catch (e: Exception) {
            Bitacora.error("No se pudo enviar el correo", e)
            false
        }
    }

    /** "josue.macias@gmail.com" -> "jo***@gmail.com" (para no mostrar el correo completo). */
    fun ocultar(correo: String): String {
        val partes = correo.split("@")

        if (partes.size != 2) {
            return "tu correo"
        }

        return partes[0].take(2) + "***@" + partes[1]
    }
}
