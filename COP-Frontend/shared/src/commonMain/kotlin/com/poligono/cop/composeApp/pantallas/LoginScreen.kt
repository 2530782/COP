package com.poligono.cop.composeApp.pantallas

import com.poligono.cop.composeApp.tema.BarraGuinda
import com.poligono.cop.plataforma.abrirEnlace
import com.poligono.cop.domain.util.EnlacesExternos
import com.poligono.cop.composeApp.tema.DoradoClaro
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poligono.cop.composeApp.componentes.Aviso
import com.poligono.cop.composeApp.componentes.Iconos
import com.poligono.cop.composeApp.componentes.coloresCampo
import com.poligono.cop.composeApp.tema.Dorado
import com.poligono.cop.composeApp.tema.DoradoOscuro
import com.poligono.cop.composeApp.tema.DoradoSobreGuinda
import com.poligono.cop.domain.biometria.AccesoBiometrico
import com.poligono.cop.domain.model.Usuario
import com.poligono.cop.ui.LoginViewModel
import com.poligono.cop.plataforma.nombreDispositivo

/**
 * Pantalla de inicio de sesión.
 * - Lee el estado del LoginViewModel y lo dibuja.
 * - Cuando el login es exitoso, avisa a la navegación con onLoginExitoso(usuario).
 */
@Composable
fun LoginScreen(
    acceso: AccesoBiometrico,
    onLoginExitoso: (Usuario) -> Unit,
    mensajeInicial: String? = null,
    onRegistrarse: () -> Unit = {},
    onRecuperar: () -> Unit = {},
    onVerPoligonos: () -> Unit = {},
    onAyuda: () -> Unit = {},
    viewModel: LoginViewModel = viewModel { LoginViewModel() }
) {
    // collectAsState: cada vez que el StateFlow cambia, la pantalla se vuelve a dibujar
    val estado by viewModel.estado.collectAsState()

    // Estado SOLO visual (no le importa al ViewModel): mostrar u ocultar contraseña
    var verPassword by remember { mutableStateOf(false) }

    // Efecto: cuando aparece un usuario autenticado, navegamos UNA vez
    LaunchedEffect(estado.usuarioAutenticado) {
        estado.usuarioAutenticado?.let { usuario ->
            // Si marcó "Recordar", guardamos las credenciales para la próxima vez con huella
            if (estado.recordarHuella) {
                acceso.guardarCredenciales(estado.username, estado.password)
            }
            viewModel.sesionConsumida()   // limpiamos el formulario para la próxima vez
            onLoginExitoso(usuario)       // y la navegación lo manda a la vista de su rol
        }
    }

    // Sin márgenes automáticos: la franja guinda llega hasta arriba (detrás de la barra de estado)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterno)
                .verticalScroll(rememberScrollState())   // por si el teclado tapa los campos
        ) {
            // ---------- Franja guinda con el nombre de la app ----------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BarraGuinda)
                    .greca()
                    .statusBarsPadding()
                    .padding(start = 28.dp, end = 28.dp, top = 36.dp, bottom = 60.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)        // en tablets no se estira de más (COP-RI-05)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "PRESIDENCIA MUNICIPAL DE TULANCINGO DE BRAVO",
                        color = DoradoSobreGuinda,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp
                    )

                    // Monograma: "COP" dentro de un marco dorado
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .drawBehind {
                                drawRoundRect(
                                    color = Dorado,
                                    style = Stroke(width = 2.dp.toPx()),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COP",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Citas Oficiales\nPolígono",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Centro de Desarrollo Comunitario\nPolígono Guadalupe",
                            color = Color(0xFFF3E6D3),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // ---------- Hoja blanca con el formulario ----------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-28).dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 28.dp, vertical = 28.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                ) {
                    // Detalle dorado y título
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Dorado)
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Inicia sesión",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(18.dp))

                    // Ej. "Tu sesión se cerró por inactividad" (COP-RNN-08)
                    if (mensajeInicial != null) {
                        Aviso(mensajeInicial)
                        Spacer(Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = estado.username,
                        onValueChange = viewModel::onUsernameChange,
                        label = { Text("Usuario o correo") },
                        singleLine = true,
                        enabled = !estado.cargando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = coloresCampo(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = estado.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = { Text("Contraseña") },
                        singleLine = true,
                        enabled = !estado.cargando,
                        visualTransformation = if (verPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()   // muestra ••••
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { viewModel.entrar() }),
                        trailingIcon = {
                            TextButton(onClick = { verPassword = !verPassword }) {
                                Text(
                                    text = if (verPassword) "Ocultar" else "Ver",
                                    color = DoradoOscuro
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = coloresCampo(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Recuperar contraseña, junto al campo de la contraseña
                    TextButton(
                        onClick = onRecuperar,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = DoradoOscuro
                        )
                    }

                    // Mensaje de error (validación, contraseña incorrecta, cuenta bloqueada, sin conexión)
                    estado.error?.let { mensaje ->
                        Text(
                            text = mensaje,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(12.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    Button(
                        onClick = { viewModel.entrar() },
                        enabled = !estado.cargando,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        if (estado.cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Entrar", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    // ---------- Huella dactilar ----------
                    // Se vuelve a revisar al tocar "Revisar de nuevo" (por si la persona
                    // acaba de registrar su huella en los ajustes del teléfono).
                    var revision by remember { mutableStateOf(0) }
                    val huellaDisponible = remember(revision) { acceso.disponible() }

                    Spacer(Modifier.height(12.dp))

                    if (!huellaDisponible) {
                        // El teléfono no tiene huella registrada (o no tiene sensor):
                        // se explica en lugar de ocultar la opción.
                        Text(
                            text = "Entrar con huella: registra una huella en " +
                                "Ajustes > Seguridad de tu teléfono para usar esta opción.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = { revision++ },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Revisar de nuevo")
                        }
                    } else {
                        if (acceso.hayCredenciales()) {
                            OutlinedButton(
                                onClick = {
                                    acceso.autenticar(
                                        onExito = {
                                            acceso.leerCredenciales()?.let { (usuario, clave) ->
                                                viewModel.onUsernameChange(usuario)
                                                viewModel.onPasswordChange(clave)
                                                viewModel.entrar()
                                            }
                                        },
                                        onError = { viewModel.mostrarError(it) }
                                    )
                                },
                                enabled = !estado.cargando,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Dorado),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(
                                    imageVector = Iconos.Huella,
                                    contentDescription = null,
                                    tint = DoradoOscuro,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Entrar con huella", style = MaterialTheme.typography.titleSmall)
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = estado.recordarHuella,
                                    onCheckedChange = viewModel::onRecordarChange,
                                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                                )
                                Text("Recordar para entrar con huella")
                            }
                        }
                    }

                    // ---------- Cuenta nueva ----------
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "¿Primera vez aquí?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onRegistrarse,
                            enabled = !estado.cargando
                        ) {
                            Text(
                                text = "Crear una cuenta",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // ---------- Mapa y ayuda ----------
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onVerPoligonos) {
                            Icon(
                                imageVector = Iconos.Ubicacion,
                                contentDescription = null,
                                tint = DoradoOscuro,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Polígonos cercanos", color = DoradoOscuro)
                        }
                        TextButton(onClick = onAyuda) {
                            Icon(
                                imageVector = Iconos.Ayuda,
                                contentDescription = null,
                                tint = DoradoOscuro,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Ayuda y contacto", color = DoradoOscuro)
                        }
                    }

                    // ---------- Enlace a BTP (Bolsa de Trabajo Polígono, del mismo Centro) ----------
                    Spacer(Modifier.height(10.dp))
                    TarjetaBtp()

                    // ---------- Versión de la app y plataforma donde corre ----------
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "VERSIÓN 1.5 · ${nombreDispositivo().uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

/**
 * Greca de rombos dorados muy tenue sobre la franja guinda (solo decoración).
 * Se dibuja en la mitad derecha para no estorbar la lectura del texto.
 */
private fun Modifier.greca(): Modifier = drawBehind {
    val lado = 26.dp.toPx()
    val paso = 36.dp.toPx()
    val trazo = Stroke(width = 1.5.dp.toPx())
    val color = Dorado.copy(alpha = 0.16f)

    var y = -paso / 2
    while (y < size.height + paso) {
        var x = size.width * 0.45f
        while (x < size.width + paso) {
            val rombo = Path().apply {
                moveTo(x, y - lado / 2)
                lineTo(x + lado / 2, y)
                lineTo(x, y + lado / 2)
                lineTo(x - lado / 2, y)
                close()
            }
            drawPath(rombo, color = color, style = trazo)
            drawCircle(color = color, radius = lado / 6, center = Offset(x, y), style = trazo)
            x += paso
        }
        y += paso
    }
}

/** Tarjeta "Bolsa de Trabajo (BTP)": abre la web de empleo del Centro en el navegador. */
@Composable
fun TarjetaBtp() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, DoradoOscuro.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .background(DoradoClaro)
            .clickable { abrirEnlace(EnlacesExternos.BTP) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Iconos.Maletin,
            contentDescription = null,
            tint = DoradoOscuro,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Bolsa de Trabajo (BTP)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Busca empleo cerca de ti en la bolsa de trabajo del Centro",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
