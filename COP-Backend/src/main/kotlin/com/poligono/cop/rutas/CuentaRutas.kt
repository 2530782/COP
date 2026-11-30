package com.poligono.cop.rutas

import com.poligono.cop.models.ActualizarCorreoRequest
import com.poligono.cop.models.CambiarContrasenaRequest
import com.poligono.cop.models.RespuestaOk
import com.poligono.cop.data.UsuarioRepositorio
import com.poligono.cop.services.AuthService
import com.poligono.cop.services.ErrorNegocio
import com.poligono.cop.usuarioActual
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.put

/**
 * "Mi cuenta": cualquier persona con sesión (paciente, especialista, personal o administrador)
 * consulta sus datos, registra su correo y cambia su propia contraseña. Requiere sesión.
 */
fun Route.rutasCuenta(auth: AuthService) {

    get("/cuenta") {
        call.respond(call.usuarioActual())
    }

    put("/cuenta/correo") {
        val usuario = call.usuarioActual()
        val peticion = call.receive<ActualizarCorreoRequest>()

        auth.actualizarCorreo(usuario.username, peticion.correo)

        val actualizado = UsuarioRepositorio.buscar(usuario.username)
            ?: throw ErrorNegocio(HttpStatusCode.NotFound, "La cuenta no existe.")

        call.respond(actualizado.aPublico())
    }

    put("/cuenta/contrasena") {
        val usuario = call.usuarioActual()
        val peticion = call.receive<CambiarContrasenaRequest>()

        auth.cambiarContrasena(usuario.username, peticion.actual, peticion.nueva)

        call.respond(RespuestaOk(mensaje = "Tu contraseña se cambió. La próxima vez entra con la nueva."))
    }
}
