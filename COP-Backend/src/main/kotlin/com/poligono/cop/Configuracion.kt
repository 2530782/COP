package com.poligono.cop

import com.poligono.cop.models.Roles
import java.time.ZoneId

/**
 * Valores que se pueden cambiar sin tocar el código, con variables de entorno
 * (en Render o Railway: sección Environment / Variables del servicio).
 */
object Configuracion {

    // Render y Railway asignan el puerto en la variable PORT; en la PC se usa 8080
    val puerto: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080

    // Clave para firmar los tokens. En el servidor se debe poner una propia y larga.
    val secretoJwt: String = System.getenv("JWT_SECRETO") ?: "cop-clave-solo-para-desarrollo-cambiar-en-el-servidor"

    // Duración del token de sesión
    const val HORAS_TOKEN: Long = 8

    // Zona horaria del Centro (Tulancingo)
    val zona: ZoneId = ZoneId.of("America/Mexico_City")

    // COP-RNN-04 / COP-RP-05: plazo mínimo para cancelar o reprogramar (confirmar con el Centro)
    val plazoHorasCambio: Long = System.getenv("PLAZO_HORAS_CAMBIO")?.toLongOrNull() ?: 24

    // COP-RN-10: anticipación del recordatorio
    const val HORAS_RECORDATORIO: Int = 24

    // COP-RNN-08: minutos sin usar la app antes de cerrar la sesión
    val minutosInactividad: Int = System.getenv("MINUTOS_INACTIVIDAD")?.toIntOrNull() ?: 10

    // COP-RNN-02: bloqueo tras tres intentos fallidos seguidos
    const val MAX_INTENTOS: Int = 3
    val segundosBloqueo: Long = System.getenv("SEGUNDOS_BLOQUEO")?.toLongOrNull() ?: 60

    // Sin servicio de correo todavía: en modo demo el código de recuperación se regresa en la respuesta
    val modoDemo: Boolean = (System.getenv("MODO_DEMO") ?: "true").lowercase() == "true"

    // Contraseñas de las cuentas del Centro en el servidor. Se ponen en Render (Environment)
    // para que NO queden públicas en GitHub. Si cambias una y reinicias, se aplica de nuevo:
    // así también se puede restablecer la contraseña del administrador o del personal.
    // En la PC, si no existen, se usan las de resources/data/usuarios.json.
    val contrasenaAdministrador: String? = variable("CONTRASENA_ADMINISTRADOR")
    val contrasenaPersonal: String? = variable("CONTRASENA_PERSONAL")
    val contrasenaProfesionales: String? = variable("CONTRASENA_PROFESIONALES")

    /** Contraseña definida en el servidor para un rol del Centro (null = usar la de usuarios.json). */
    fun contrasenaDelCentro(rol: String): String? = when (rol) {
        Roles.ADMINISTRADOR -> contrasenaAdministrador
        Roles.PERSONAL -> contrasenaPersonal
        Roles.PROFESIONAL -> contrasenaProfesionales
        else -> null
    }

    // Correo para los códigos de recuperación (Brevo, por HTTPS).
    // Render bloquea el correo normal (SMTP) en el plan gratis, por eso se usa la API de Brevo.
    // BREVO_API_KEY: la clave de la API de Brevo.  CORREO_REMITENTE: el correo verificado en Brevo.
    val brevoApiKey: String? = variable("BREVO_API_KEY")
    val correoRemitente: String? = variable("CORREO_REMITENTE")
    val nombreRemitente: String = variable("NOMBRE_REMITENTE") ?: "Centro de Desarrollo Comunitario Polígono Guadalupe"

    // Integración con BTP (Bolsa de Trabajo Polígono). Las claves las genera el equipo de BTP y
    // deben ser IGUALES aquí y en BTP (Cop__ClaveIntegracion y Cop__ClaveRetorno). Nunca en GitHub.
    // Son "var" solo para que las pruebas puedan ponerlas.
    //   BTP_CLAVE_INTEGRACION: BTP -> COP, encabezado X-Clave-Integracion (manda entrevistas)
    //   BTP_CLAVE_RETORNO:     COP -> BTP, encabezado X-Clave-Retorno (pide confirmar asistencia)
    //   BTP_URL_BASE:          dirección de BTP
    var btpClaveIntegracion: String? = variable("BTP_CLAVE_INTEGRACION")
    var btpClaveRetorno: String? = variable("BTP_CLAVE_RETORNO")
    var btpUrlBase: String = variable("BTP_URL_BASE") ?: "https://btp-bolsa-trabajo-poligono.onrender.com"

    private fun variable(nombre: String): String? = System.getenv(nombre)?.takeIf { it.isNotBlank() }

    // Contacto que la app muestra en Ayuda (COP-RS-07)
    val telefonoCentro: String = System.getenv("TELEFONO_CENTRO") ?: "775 755 8450 ext. 1135"
    val whatsappCentro: String = System.getenv("WHATSAPP_CENTRO") ?: "7753599248"
}
