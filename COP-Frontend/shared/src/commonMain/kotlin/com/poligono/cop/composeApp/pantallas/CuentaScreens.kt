package com.poligono.cop.composeApp.pantallas

import kotlinx.coroutines.delay
import com.poligono.cop.plataforma.programarRecordatorio
import com.poligono.cop.plataforma.pedirAvisosConAppCerrada
import com.poligono.cop.plataforma.notificacionesPermitidas
import com.poligono.cop.plataforma.avisosConAppCerradaPermitidos
import com.poligono.cop.plataforma.ahoraMillis
import com.poligono.cop.plataforma.abrirAjustesNotificaciones
import com.poligono.cop.domain.model.Rol
import com.poligono.cop.composeApp.tema.PreferenciaTema
import com.poligono.cop.composeApp.tema.ModoTema
import com.poligono.cop.composeApp.componentes.Fichas
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poligono.cop.composeApp.componentes.Aviso
import com.poligono.cop.composeApp.componentes.Cargando
import com.poligono.cop.composeApp.componentes.TituloSeccion
import com.poligono.cop.composeApp.componentes.CampoTexto
import com.poligono.cop.composeApp.componentes.DialogoAvisoPrivacidad
import com.poligono.cop.composeApp.componentes.PantallaSimple
import com.poligono.cop.domain.biometria.AccesoBiometrico
import com.poligono.cop.domain.model.Usuario
import com.poligono.cop.ui.MiCuentaViewModel
import com.poligono.cop.ui.RecuperarViewModel
import com.poligono.cop.ui.RegistroViewModel

/** COP-RN-01: crear cuenta, con aviso de privacidad (COP-RC-05). */
@Composable
fun RegistroScreen(
    onRegistrado: (Usuario) -> Unit,
    onRegresar: () -> Unit,
    vm: RegistroViewModel = viewModel { RegistroViewModel() }
) {
    val estado by vm.estado.collectAsState()
    var verAviso by remember { mutableStateOf(false) }

    // Al crearse la cuenta la sesión ya quedó iniciada: se va al panel del usuario
    LaunchedEffect(estado.usuarioCreado) {
        estado.usuarioCreado?.let { usuario ->
            vm.registroConsumido()
            onRegistrado(usuario)
        }
    }

    PantallaSimple(titulo = "Crear cuenta", onRegresar = onRegresar) {
        CampoTexto(estado.nombre, vm::onNombreChange, "Nombre completo")
        CampoTexto(estado.telefono, vm::onTelefonoChange, "Teléfono (10 dígitos)", KeyboardType.Phone)
        CampoTexto(estado.correo, vm::onCorreoChange, "Correo electrónico", KeyboardType.Email)
        Text(
            text = "Si olvidas tu contraseña, a este correo te llegará el código para cambiarla.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoTexto(estado.username, vm::onUsernameChange, "Usuario para entrar (sin espacios)")
        CampoTexto(estado.password, vm::onPasswordChange, "Contraseña (6 o más, letras y números)", KeyboardType.Password, esContrasena = true)
        CampoTexto(estado.confirmar, vm::onConfirmarChange, "Repite la contraseña", KeyboardType.Password, esContrasena = true)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = estado.aceptaPrivacidad,
                onCheckedChange = vm::onAceptaChange
            )
            Text("He leído y acepto el aviso de privacidad")
        }

        TextButton(onClick = { verAviso = true }) {
            Text("Leer aviso de privacidad")
        }

        estado.error?.let { Aviso(it, esError = true) }

        Button(
            onClick = vm::crearCuenta,
            enabled = !estado.cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (estado.cargando) "Creando cuenta…" else "Crear cuenta")
        }
    }

    if (verAviso) {
        DialogoAvisoPrivacidad(onCerrar = { verAviso = false })
    }
}

/** COP-RN-02: recuperar la contraseña con un código de 6 dígitos. */
@Composable
fun RecuperarScreen(
    onRegresar: () -> Unit,
    vm: RecuperarViewModel = viewModel { RecuperarViewModel() }
) {
    val estado by vm.estado.collectAsState()

    PantallaSimple(titulo = "Recuperar contraseña", onRegresar = onRegresar) {
        Text(
            "Escribe tu usuario o tu correo. Te enviaremos un código de 6 dígitos al correo " +
                "registrado en tu cuenta para que crees una contraseña nueva."
        )

        CampoTexto(estado.username, vm::onUsernameChange, "Usuario o correo")

        if (!estado.codigoEnviado) {
            Button(
                onClick = vm::pedirCodigo,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Solicitar código")
            }
        } else {
            CampoTexto(estado.codigo, vm::onCodigoChange, "Código de 6 dígitos", KeyboardType.Number)
            CampoTexto(estado.nueva, vm::onNuevaChange, "Contraseña nueva", KeyboardType.Password, esContrasena = true)

            Button(
                onClick = vm::cambiar,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cambiar contraseña")
            }
        }

        estado.info?.let { Aviso(it) }
        estado.error?.let { Aviso(it, esError = true) }
    }
}

/**
 * "Mi cuenta" (cualquier rol): correo para recuperar la contraseña y cambio de contraseña.
 * Si la persona entra con huella, también se actualiza la contraseña guardada para la huella.
 */
@Composable
fun MiCuentaScreen(
    usuario: Usuario,
    acceso: AccesoBiometrico,
    onRegresar: () -> Unit,
    vm: MiCuentaViewModel = viewModel { MiCuentaViewModel() }
) {
    val estado by vm.estado.collectAsState()

    // Si cambió la contraseña y tenía la huella guardada con esta cuenta, se guarda la nueva
    LaunchedEffect(estado.contrasenaNueva) {
        val nueva = estado.contrasenaNueva ?: return@LaunchedEffect
        val guardadas = acceso.leerCredenciales()

        if (guardadas != null && guardadas.first.equals(usuario.username, ignoreCase = true)) {
            acceso.guardarCredenciales(guardadas.first, nueva)
        }
        vm.huellaActualizada()
    }

    PantallaSimple(titulo = "Mi cuenta", onRegresar = onRegresar) {
        if (estado.cargando) {
            Cargando()
        }

        // ---------- Datos de la cuenta ----------
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = usuario.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Usuario: ${usuario.username} · ${usuario.rol.etiqueta}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---------- Correo ----------
        TituloSeccion("Correo para recuperar tu contraseña")
        Text(
            text = "Si olvidas tu contraseña, te enviaremos un código a este correo. " +
                "También puedes usarlo para iniciar sesión.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoTexto(estado.correo, vm::onCorreoChange, "Correo electrónico", KeyboardType.Email)
        Button(
            onClick = vm::guardarCorreo,
            enabled = !estado.guardandoCorreo && !estado.cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar correo")
        }
        estado.infoCorreo?.let { Aviso(it) }
        estado.errorCorreo?.let { Aviso(it, esError = true) }

        // ---------- Contraseña ----------
        TituloSeccion("Cambiar mi contraseña")
        CampoTexto(estado.actual, vm::onActualChange, "Contraseña actual", KeyboardType.Password, esContrasena = true)
        CampoTexto(estado.nueva, vm::onNuevaChange, "Contraseña nueva", KeyboardType.Password, esContrasena = true)
        CampoTexto(estado.confirmar, vm::onConfirmarChange, "Confirma la contraseña nueva", KeyboardType.Password, esContrasena = true)
        Text(
            text = "Al menos 6 caracteres, con letras y números.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = vm::cambiarContrasena,
            enabled = !estado.cambiandoContrasena,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cambiar contraseña")
        }
        estado.infoContrasena?.let { Aviso(it) }
        estado.errorContrasena?.let { Aviso(it, esError = true) }

        // ---------- Apariencia ----------
        TituloSeccion("Apariencia")
        SeccionApariencia()

        // ---------- Avisos en el teléfono (los pacientes reciben recordatorios y avisos) ----------
        if (usuario.rol == Rol.USUARIO) {
            TituloSeccion("Avisos en este teléfono")
            SeccionAvisosDelTelefono()
        }
    }
}

/** Modo claro, oscuro o el mismo del teléfono; se aplica al momento y se recuerda. */
@Composable
private fun SeccionApariencia() {
    val modo by PreferenciaTema.modo.collectAsState()

    Fichas(
        opciones = ModoTema.entries.map { it.etiqueta },
        seleccion = modo.etiqueta,
        onElegir = { elegida ->
            val nuevo = ModoTema.entries.first { it.etiqueta == elegida }
            PreferenciaTema.cambiar(nuevo)
        }
    )
}

/**
 * Estado de los permisos que hacen que los avisos lleguen con sonido y aparezcan en la
 * pantalla aunque la app esté cerrada, con botones para activarlos y para probarlos.
 */
@Composable
private fun SeccionAvisosDelTelefono() {
    var permitidas by remember { mutableStateOf(notificacionesPermitidas()) }
    var sinAhorro by remember { mutableStateOf(avisosConAppCerradaPermitidos()) }
    var pruebaEnviada by remember { mutableStateOf(false) }

    // Al regresar de los ajustes del teléfono se vuelve a revisar
    LaunchedEffect(Unit) {
        while (true) {
            permitidas = notificacionesPermitidas()
            sinAhorro = avisosConAppCerradaPermitidos()
            delay(2_000)
        }
    }

    Text(
        text = "Los recordatorios de tus citas y entrevistas y los avisos del Centro suenan y aparecen " +
            "en la pantalla del teléfono, aunque la app esté cerrada.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (permitidas) {
        Aviso("Notificaciones activadas.")
    } else {
        Aviso("Las notificaciones están desactivadas: los avisos solo se verán dentro de la app.", esError = true)
        Button(
            onClick = { abrirAjustesNotificaciones() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Activar notificaciones")
        }
    }

    if (!sinAhorro) {
        Text(
            text = "El ahorro de batería puede retrasar los avisos cuando la app está cerrada.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { pedirAvisosConAppCerrada() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Permitir avisos con la app cerrada")
        }
    }

    TextButton(
        onClick = {
            programarRecordatorio(
                id = ID_AVISO_PRUEBA,
                titulo = "Aviso de prueba de COP",
                mensaje = "Así te llegarán los recordatorios de tus citas y los avisos del Centro.",
                cuandoMillis = ahoraMillis() + 10_000
            )
            pruebaEnviada = true
        },
        enabled = permitidas,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Probar un aviso (llega en 10 segundos)")
    }

    if (pruebaEnviada) {
        Text(
            text = "Puedes cerrar la app o bloquear el teléfono para ver cómo llega.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private const val ID_AVISO_PRUEBA = 999_999
