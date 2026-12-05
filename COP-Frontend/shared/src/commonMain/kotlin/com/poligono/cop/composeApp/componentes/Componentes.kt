package com.poligono.cop.composeApp.componentes

import com.poligono.cop.composeApp.tema.BarraGuinda
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poligono.cop.composeApp.tema.Dorado
import com.poligono.cop.composeApp.tema.DoradoClaro
import com.poligono.cop.composeApp.tema.DoradoOscuro
import com.poligono.cop.composeApp.tema.DoradoSobreGuinda
import com.poligono.cop.composeApp.tema.GuindaOscuro
import com.poligono.cop.domain.model.Rol
import com.poligono.cop.domain.util.FechasApp
import com.poligono.cop.domain.model.Cita
import com.poligono.cop.domain.model.EstadoCita
import com.poligono.cop.domain.model.Servicio
import com.poligono.cop.domain.model.Usuario

/*
 * Piezas visuales que se repiten en varias pantallas.
 * Hacerlas una sola vez = mismo estilo en toda la app (COP-RC-10).
 */

/**
 * Barra superior de cada panel: iniciales, nombre, rol y botón para salir.
 * Si [onRegresar] no es null, en lugar de "Salir" se muestra "Regresar".
 */
@Composable
fun EncabezadoPanel(usuario: Usuario, onCerrarSesion: () -> Unit, onRegresar: (() -> Unit)? = null) {
    // Al paciente se le saluda por su nombre; al personal se le muestra su nombre completo
    val titulo = if (usuario.rol == Rol.USUARIO) {
        "Hola, ${primerNombre(usuario.nombre)}"
    } else {
        usuario.nombre
    }

    Column {
        Surface(color = BarraGuinda, contentColor = Color.White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()   // no se encima con la barra de estado del teléfono
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Círculo dorado con las iniciales del usuario
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Dorado),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iniciales(usuario.nombre),
                        color = GuindaOscuro,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = usuario.rol.etiqueta.uppercase() + " · POLÍGONO GUADALUPE",
                        color = DoradoSobreGuinda,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                BotonEncabezado(
                    texto = if (onRegresar != null) "Regresar" else "Salir",
                    onClick = onRegresar ?: onCerrarSesion
                )
            }
        }

        // Franja dorada debajo de la barra guinda
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(Dorado)
        )
    }
}

/** Botón claro para las barras guinda ("Salir", "Regresar"). */
@Composable
fun BotonEncabezado(texto: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = if (texto == "Salir") Iconos.Salir else Iconos.Atras,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(texto, color = Color.White)
    }
}

/** Título de cada sección: texto corto en mayúsculas y en dorado. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        color = DoradoOscuro,
        modifier = modifier.padding(top = 14.dp, bottom = 2.dp)
    )
}

/** Tarjeta pequeña con un número grande (ej. "3  Por confirmar"). */
@Composable
fun TarjetaResumen(numero: Int, texto: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 14.dp)
        ) {
            Text(
                text = numero.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Fila de 3 tarjetas de resumen del mismo ancho. */
@Composable
fun FilaResumen(vararg datos: Pair<Int, String>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        datos.forEach { (numero, texto) ->
            TarjetaResumen(numero, texto, Modifier.weight(1f))
        }
    }
}

/**
 * Tarjeta de una cita (COP-RN-06: servicio, fecha, horario y estado).
 * Según quién la vea se muestra el paciente, el profesional o ambos.
 */
@Composable
fun TarjetaCita(
    cita: Cita,
    mostrarPaciente: Boolean,
    mostrarProfesional: Boolean,
    acciones: @Composable ColumnScope.() -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                BloqueFecha(cita.fecha)

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = cita.servicio,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        EtiquetaEstado(cita.estado)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${cita.hora} h · ${formatearFecha(cita.fecha)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (mostrarProfesional) {
                        Text(
                            text = "Atiende: ${cita.profesional}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (mostrarPaciente) {
                        val telefono = if (cita.pacienteTelefono.isNotBlank()) " · ${cita.pacienteTelefono}" else ""
                        Text(
                            text = "Paciente: ${cita.paciente}$telefono",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (cita.notas.isNotBlank()) {
                        Text(
                            text = "Comentario: ${cita.notas}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (cita.motivo.isNotBlank()) {
                        Text(
                            text = cita.motivo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            acciones()
        }
    }
}

/** Cuadro guinda con el día de la cita: "JUE / 3 / DIC". */
@Composable
fun BloqueFecha(fecha: String) {
    // FechasApp.corta da "jue 3 dic"
    val partes = FechasApp.corta(fecha).split(" ")
    val dia = partes.getOrNull(0)?.uppercase() ?: ""
    val numero = partes.getOrNull(1) ?: ""
    val mes = partes.getOrNull(2)?.uppercase() ?: ""

    Column(
        modifier = Modifier
            .width(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(BarraGuinda)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dia,
            color = DoradoSobreGuinda,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = numero,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = mes,
            color = DoradoSobreGuinda,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

/** Etiqueta de color con el estado. Siempre lleva TEXTO, no solo color (accesibilidad). */
@Composable
fun EtiquetaEstado(estado: EstadoCita) {
    val (fondo, texto) = when (estado) {
        EstadoCita.PENDIENTE -> DoradoClaro to DoradoOscuro
        EstadoCita.CONFIRMADA -> Color(0xFFDDF0E2) to Color(0xFF1B5E2B)
        EstadoCita.CANCELADA -> Color(0xFFF8DCE2) to Color(0xFF7A1631)
        EstadoCita.RECHAZADA -> Color(0xFFF8DCE2) to Color(0xFF7A1631)
        EstadoCita.ATENDIDA -> Color(0xFFE8E4E1) to Color(0xFF4A4144)
        EstadoCita.INASISTENCIA -> Color(0xFFFCE3D2) to Color(0xFF7A3300)
    }
    Text(
        text = estado.etiqueta,
        color = texto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Tarjeta de un servicio del Centro (COP-RN-03 y COP-RN-04). */
@Composable
fun TarjetaServicio(servicio: Servicio, profesionales: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = servicio.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${servicio.duracionMinutos} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = servicio.descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (profesionales.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Profesionales: ${profesionales.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!servicio.activo) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Servicio inactivo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Mensaje gris para cuando una lista está vacía. */
@Composable
fun MensajeVacio(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        textAlign = TextAlign.Center
    )
}

/** Recuadro de error con botón para volver a intentar. */
@Composable
fun MensajeError(texto: String, onReintentar: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = texto, color = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onReintentar) { Text("Reintentar") }
        }
    }
}

// ---------- Funciones de apoyo (no dibujan nada) ----------

/** "Ana López" -> "AL",  "Lic. Carlos Ortiz" -> "CO" (se ignoran títulos como "Lic.") */
fun iniciales(nombre: String): String =
    nombre.split(" ")
        .filter { it.isNotBlank() && it.first().isLetter() && !it.endsWith(".") }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

/** "Lic. Carlos Ortiz" -> "Carlos",  "Ana López" -> "Ana" */
fun primerNombre(nombre: String): String =
    nombre.split(" ")
        .firstOrNull { it.isNotBlank() && !it.endsWith(".") }
        ?: nombre

/** "2026-10-12" -> "12/10/2026" */
fun formatearFecha(fecha: String): String {
    val partes = fecha.split("-")
    return if (partes.size == 3) "${partes[2]}/${partes[1]}/${partes[0]}" else fecha
}
