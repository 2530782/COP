package com.poligono.cop

import com.poligono.cop.data.BaseDatos
import com.poligono.cop.data.Esquema
import com.poligono.cop.models.Roles
import com.poligono.cop.seguridad.Contrasenas
import com.poligono.cop.services.AuthService
import com.poligono.cop.services.ResultadoLogin
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pruebas del backend. Se corren con:  ./gradlew test
 * testApplication levanta el servidor "de mentiritas" (sin abrir el puerto 8080)
 * y cada prueba usa su propia base de datos EN MEMORIA, con los datos de resources/data.
 *
 * La versión final ya no trae pacientes de prueba: cada prueba crea los que necesita.
 */
class ApplicationTest {

    private var contador = 0

    private fun baseNueva(): String {
        contador++
        return "jdbc:h2:mem:prueba${System.nanoTime()}$contador;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"
    }

    /** Crea un paciente directo en la base (como si se hubiera registrado desde la app). */
    private fun crearPaciente(
        username: String,
        password: String,
        nombre: String,
        activo: Boolean = true
    ) {
        BaseDatos.ejecutar(
            """
            INSERT INTO usuarios
                (username, contrasena_hash, nombre, rol, telefono, activo, acepto_privacidad, creado)
            VALUES (?, ?, ?, ?, ?, ?, TRUE, ?)
            """.trimIndent(),
            username,
            Contrasenas.cifrar(password),
            nombre,
            Roles.USUARIO,
            "7751234567",
            activo,
            System.currentTimeMillis()
        )
    }

    /** Crea una cita directo en la base. */
    private fun crearCita(
        paciente: String,
        profesional: String,
        servicioId: String,
        fecha: String
    ) {
        val ahora = System.currentTimeMillis()

        BaseDatos.insertar(
            """
            INSERT INTO citas
                (servicio_id, profesional, paciente, fecha, hora, estado, creado_por, creado, actualizado)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            servicioId,
            profesional,
            paciente,
            fecha,
            "10:00",
            "PENDIENTE",
            Roles.USUARIO,
            ahora,
            ahora
        )
    }

    /** Inicia sesión y regresa el token. */
    private suspend fun token(cliente: HttpClient, usuario: String, password: String): String {
        val respuesta = cliente.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"$usuario","password":"$password"}""")
        }
        val json = Json.parseToJsonElement(respuesta.bodyAsText()).jsonObject
        return json["token"]!!.jsonPrimitive.content
    }

    /** Pide un código de recuperación y regresa el código de modo demo (o null si no se mostró). */
    private suspend fun codigoRecuperacion(cliente: HttpClient, usuario: String): String? {
        val respuesta = cliente.post("/recuperar") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"$usuario"}""")
        }
        val json = Json.parseToJsonElement(respuesta.bodyAsText()).jsonObject
        return json["codigoDemo"]?.jsonPrimitive?.contentOrNull
    }

    @Test
    fun elServidorResponde() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val respuesta = client.get("/")
        assertEquals(HttpStatusCode.OK, respuesta.status)
    }

    @Test
    fun loginCorrectoRegresaElRolYToken() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val respuesta = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"personal","password":"Personal2026!"}""")
        }
        assertEquals(HttpStatusCode.OK, respuesta.status)
        val texto = respuesta.bodyAsText()
        assertTrue(texto.contains("\"rol\": \"PERSONAL\""))
        assertTrue(texto.contains("\"token\""))
    }

    @Test
    fun loginIncorrectoRegresa401() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val respuesta = client.post("/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"admin","password":"equivocada"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, respuesta.status)
    }

    @Test
    fun citasPidenSesion() = testApplication {
        val url = baseNueva()
        application { module(url) }
        assertEquals(HttpStatusCode.Unauthorized, client.get("/citas").status)
    }

    @Test
    fun cadaUsuarioSoloVeSusCitas() = testApplication {
        val url = baseNueva()
        application { module(url) }
        client.get("/")

        crearPaciente("ana", "Paciente2026!", "Ana López")
        crearPaciente("luis", "Paciente2026!", "Luis Torres")
        crearCita("ana", "fisio", "FIS", "2026-12-10")
        crearCita("luis", "nutri", "NUT", "2026-12-11")

        val tokenLuis = token(client, "luis", "Paciente2026!")

        // Aunque pida las de Ana, el servidor solo le regresa las suyas (COP-RC-04)
        val texto = client.get("/citas?paciente=ana") {
            header(HttpHeaders.Authorization, "Bearer $tokenLuis")
        }.bodyAsText()

        assertTrue(texto.contains("Luis Torres"))
        assertTrue(!texto.contains("Ana López"))
    }

    @Test
    fun agendarYNoDuplicar() = testApplication {
        val url = baseNueva()
        application { module(url) }
        client.get("/")

        crearPaciente("ana", "Paciente2026!", "Ana López")
        crearPaciente("sofia", "Paciente2026!", "Sofía Castillo")
        val tokenAna = token(client, "ana", "Paciente2026!")
        val tokenSofia = token(client, "sofia", "Paciente2026!")

        val fechas = Json.parseToJsonElement(
            client.get("/disponibilidad/fechas?profesional=fisio") {
                header(HttpHeaders.Authorization, "Bearer $tokenAna")
            }.bodyAsText()
        ).jsonArray
        val fecha = fechas.first().jsonObject["fecha"]!!.jsonPrimitive.content

        val horas = Json.parseToJsonElement(
            client.get("/disponibilidad?profesional=fisio&fecha=$fecha") {
                header(HttpHeaders.Authorization, "Bearer $tokenAna")
            }.bodyAsText()
        ).jsonArray
        val hora = horas.first().jsonPrimitive.content

        val cuerpo = """{"profesional":"fisio","fecha":"$fecha","hora":"$hora"}"""

        val primera = client.post("/citas") {
            header(HttpHeaders.Authorization, "Bearer $tokenAna")
            contentType(ContentType.Application.Json)
            setBody(cuerpo)
        }
        assertEquals(HttpStatusCode.Created, primera.status)

        // COP-RNN-01: nadie más puede tomar ese mismo horario
        val segunda = client.post("/citas") {
            header(HttpHeaders.Authorization, "Bearer $tokenSofia")
            contentType(ContentType.Application.Json)
            setBody(cuerpo)
        }
        assertEquals(HttpStatusCode.Conflict, segunda.status)
    }

    @Test
    fun tresIntentosFallidosBloqueanLaCuenta() {
        BaseDatos.iniciar(baseNueva())
        crearPaciente("ana", "Paciente2026!", "Ana López")
        var ahora = System.currentTimeMillis()
        val auth = AuthService(reloj = { ahora })

        assertIs<ResultadoLogin.Incorrecto>(auth.iniciarSesion("ana", "x"))
        assertIs<ResultadoLogin.Incorrecto>(auth.iniciarSesion("ana", "x"))
        assertIs<ResultadoLogin.Bloqueado>(auth.iniciarSesion("ana", "x"))
        // Aunque ahora ponga bien la contraseña, sigue bloqueada
        assertIs<ResultadoLogin.Bloqueado>(auth.iniciarSesion("ana", "Paciente2026!"))
        // Pasa el tiempo de bloqueo y ya puede entrar
        ahora += Configuracion.segundosBloqueo * 1000
        assertIs<ResultadoLogin.Exito>(auth.iniciarSesion("ana", "Paciente2026!"))
    }

    @Test
    fun cuentaDesactivadaNoEntra() {
        BaseDatos.iniciar(baseNueva())
        crearPaciente("pedro", "Paciente2026!", "Pedro Sánchez", activo = false)
        val auth = AuthService()
        assertIs<ResultadoLogin.Desactivado>(auth.iniciarSesion("pedro", "Paciente2026!"))
    }

    // ---------- Versión final 1.3 ----------

    @Test
    fun laVersionFinalNoTraePacientesNiCitasDePrueba() {
        BaseDatos.iniciar(baseNueva())

        assertEquals(0, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE rol = ?", Roles.USUARIO))
        assertEquals(0, BaseDatos.entero("SELECT COUNT(*) FROM citas"))
    }

    @Test
    fun hayDosEspecialistasPorServicioYTerapiaDeLenguajeActiva() {
        BaseDatos.iniciar(baseNueva())

        assertEquals(7, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE rol = ?", Roles.PROFESIONAL))
        assertEquals(2, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE servicio_id = ?", "FIS"))
        assertEquals(2, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE servicio_id = ?", "NUT"))
        assertEquals(2, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE servicio_id = ?", "PSI"))
        assertEquals(1, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE servicio_id = ?", "TLE"))
        assertEquals(1, BaseDatos.entero("SELECT COUNT(*) FROM servicios WHERE id = ? AND activo = TRUE", "TLE"))

        // Cada especialista nuevo ya tiene su horario de lunes a viernes
        assertEquals(5, BaseDatos.entero("SELECT COUNT(*) FROM horarios WHERE profesional = ?", "lenguaje"))
    }

    @Test
    fun laLimpiezaBorraLosDatosDeMuestraUnaSolaVez() {
        BaseDatos.iniciar(baseNueva())

        // Simula la base que ya existe en Render (con Ana y su cita, y sin la marca de limpieza)
        BaseDatos.ejecutar("DELETE FROM bitacora WHERE nivel = ?", "SISTEMA")
        crearPaciente("ana", "ana123", "Ana López")
        crearCita("ana", "fisio", "FIS", "2026-10-01")

        Esquema.limpiarDatosDeMuestra()

        assertEquals(0, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE username = ?", "ana"))
        assertEquals(0, BaseDatos.entero("SELECT COUNT(*) FROM citas WHERE paciente = ?", "ana"))

        // Si después alguien real se registra como "ana", ya no se borra
        crearPaciente("ana", "Paciente2026!", "Ana Martínez")
        Esquema.limpiarDatosDeMuestra()

        assertEquals(1, BaseDatos.entero("SELECT COUNT(*) FROM usuarios WHERE username = ?", "ana"))
    }

    @Test
    fun laContrasenaDelServidorSeAplicaUnaSolaVez() {
        BaseDatos.iniciar(baseNueva())
        val auth = AuthService()

        Esquema.aplicarContrasenasDelCentro { rol ->
            if (rol == Roles.ADMINISTRADOR) "ClaveDelCentro2026!" else null
        }

        assertIs<ResultadoLogin.Exito>(auth.iniciarSesion("admin", "ClaveDelCentro2026!"))
        assertIs<ResultadoLogin.Incorrecto>(auth.iniciarSesion("admin", "Admin2026!"))

        // Si el administrador después cambia su contraseña, reiniciar no la regresa a la de Render
        BaseDatos.ejecutar(
            "UPDATE usuarios SET contrasena_hash = ? WHERE username = ?",
            Contrasenas.cifrar("OtraClave2026!"),
            "admin"
        )

        Esquema.aplicarContrasenasDelCentro { rol ->
            if (rol == Roles.ADMINISTRADOR) "ClaveDelCentro2026!" else null
        }

        assertIs<ResultadoLogin.Exito>(auth.iniciarSesion("admin", "OtraClave2026!"))
    }

    @Test
    fun recuperarNoMuestraElCodigoDeLasCuentasDelCentro() = testApplication {
        val url = baseNueva()
        application { module(url) }
        client.get("/")
        crearPaciente("ana", "Paciente2026!", "Ana López")

        // Nadie puede cambiar la contraseña del administrador o de un especialista solo con su usuario
        assertNull(codigoRecuperacion(client, "admin"))
        assertNull(codigoRecuperacion(client, "fisio"))

        // A los pacientes se les sigue mostrando mientras no haya servicio de correo (modo demo)
        assertNotNull(codigoRecuperacion(client, "ana"))
    }

    // ---------- Mi cuenta: cambiar contraseña y correo ----------

    @Test
    fun cadaQuienCambiaSuPropiaContrasena() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val tokenFisio = token(client, "fisio", "Especialista2026!")

        // Con la contraseña actual equivocada no se cambia
        val mal = client.put("/cuenta/contrasena") {
            header(HttpHeaders.Authorization, "Bearer $tokenFisio")
            contentType(ContentType.Application.Json)
            setBody("""{"actual":"otra123","nueva":"MiClave2026"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, mal.status)

        val bien = client.put("/cuenta/contrasena") {
            header(HttpHeaders.Authorization, "Bearer $tokenFisio")
            contentType(ContentType.Application.Json)
            setBody("""{"actual":"Especialista2026!","nueva":"MiClave2026"}""")
        }
        assertEquals(HttpStatusCode.OK, bien.status)

        val auth = AuthService()
        assertIs<ResultadoLogin.Exito>(auth.iniciarSesion("fisio", "MiClave2026"))
    }

    @Test
    fun cambiarContrasenaPideSesion() = testApplication {
        val url = baseNueva()
        application { module(url) }

        val respuesta = client.put("/cuenta/contrasena") {
            contentType(ContentType.Application.Json)
            setBody("""{"actual":"x","nueva":"MiClave2026"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, respuesta.status)
    }

    @Test
    fun cadaQuienRegistraSuCorreo() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val tokenPersonal = token(client, "personal", "Personal2026!")

        val invalido = client.put("/cuenta/correo") {
            header(HttpHeaders.Authorization, "Bearer $tokenPersonal")
            contentType(ContentType.Application.Json)
            setBody("""{"correo":"no-es-correo"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, invalido.status)

        val valido = client.put("/cuenta/correo") {
            header(HttpHeaders.Authorization, "Bearer $tokenPersonal")
            contentType(ContentType.Application.Json)
            setBody("""{"correo":"martha.ramirez@ejemplo.com"}""")
        }
        assertEquals(HttpStatusCode.OK, valido.status)
        assertTrue(valido.bodyAsText().contains("martha.ramirez@ejemplo.com"))
    }

    @Test
    fun cincoCodigosEquivocadosAnulanElCodigo() {
        BaseDatos.iniciar(baseNueva())
        crearPaciente("ana", "Paciente2026!", "Ana López")
        val auth = AuthService()
        val codigo = auth.generarCodigo("ana")!!
        val equivocado = if (codigo == "000000") "111111" else "000000"

        repeat(5) {
            runCatching { auth.restablecer("ana", equivocado, "NuevaClave2026") }
        }

        // Aunque ahora escriba el código correcto, ya no sirve: debe pedir uno nuevo
        val resultado = runCatching { auth.restablecer("ana", codigo, "NuevaClave2026") }
        assertTrue(resultado.isFailure)
    }

    // ---------- Pacientes sin correo: contraseña temporal en el Centro ----------

    @Test
    fun elPersonalDaUnaContrasenaTemporalAUnPaciente() = testApplication {
        val url = baseNueva()
        application { module(url) }
        client.get("/")
        crearPaciente("ana", "Paciente2026!", "Ana López")
        val tokenPersonal = token(client, "personal", "Personal2026!")

        // Lo busca por su nombre
        val lista = client.get("/pacientes?buscar=ana") {
            header(HttpHeaders.Authorization, "Bearer $tokenPersonal")
        }.bodyAsText()
        assertTrue(lista.contains("Ana López"))

        val respuesta = client.post("/pacientes/ana/contrasena-temporal") {
            header(HttpHeaders.Authorization, "Bearer $tokenPersonal")
        }
        assertEquals(HttpStatusCode.OK, respuesta.status)

        val temporal = Json.parseToJsonElement(respuesta.bodyAsText())
            .jsonObject["contrasenaTemporal"]!!.jsonPrimitive.content

        // La contraseña anterior ya no sirve y la temporal sí
        val auth = AuthService()
        assertIs<ResultadoLogin.Incorrecto>(auth.iniciarSesion("ana", "Paciente2026!"))
        assertIs<ResultadoLogin.Exito>(auth.iniciarSesion("ana", temporal))
    }

    @Test
    fun soloAdminYPersonalDanContrasenasTemporales() = testApplication {
        val url = baseNueva()
        application { module(url) }
        client.get("/")
        crearPaciente("ana", "Paciente2026!", "Ana López")
        val tokenFisio = token(client, "fisio", "Especialista2026!")

        val respuesta = client.post("/pacientes/ana/contrasena-temporal") {
            header(HttpHeaders.Authorization, "Bearer $tokenFisio")
        }
        assertEquals(HttpStatusCode.Forbidden, respuesta.status)
    }

    @Test
    fun noSeDaContrasenaTemporalAUnaCuentaDelCentro() = testApplication {
        val url = baseNueva()
        application { module(url) }
        val tokenPersonal = token(client, "personal", "Personal2026!")

        // Ni el personal puede cambiarle la contraseña al administrador de esta forma
        val respuesta = client.post("/pacientes/admin/contrasena-temporal") {
            header(HttpHeaders.Authorization, "Bearer $tokenPersonal")
        }
        assertEquals(HttpStatusCode.NotFound, respuesta.status)
    }

    @Test
    fun registrarseExigeCorreo() = testApplication {
        val url = baseNueva()
        application { module(url) }

        val sinCorreo = client.post("/registro") {
            contentType(ContentType.Application.Json)
            setBody(
                """{"username":"maria","password":"MiClave2026","nombre":"María Pérez",""" +
                    """"telefono":"7751234567","correo":"","aceptaPrivacidad":true}"""
            )
        }
        assertEquals(HttpStatusCode.BadRequest, sinCorreo.status)

        val conCorreo = client.post("/registro") {
            contentType(ContentType.Application.Json)
            setBody(
                """{"username":"maria","password":"MiClave2026","nombre":"María Pérez",""" +
                    """"telefono":"7751234567","correo":"maria.perez@ejemplo.com","aceptaPrivacidad":true}"""
            )
        }
        assertEquals(HttpStatusCode.Created, conCorreo.status)
    }
}
