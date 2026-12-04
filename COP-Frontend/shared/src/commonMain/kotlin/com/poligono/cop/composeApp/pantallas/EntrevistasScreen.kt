package com.poligono.cop.composeApp.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poligono.cop.composeApp.componentes.Aviso
import com.poligono.cop.composeApp.componentes.BloqueFecha
import com.poligono.cop.composeApp.componentes.Cargando
import com.poligono.cop.composeApp.componentes.MensajeVacio
import com.poligono.cop.composeApp.componentes.PantallaSimple
import com.poligono.cop.composeApp.componentes.TituloSeccion
import com.poligono.cop.composeApp.tema.DoradoClaro
import com.poligono.cop.composeApp.tema.DoradoOscuro
import com.poligono.cop.domain.model.Entrevista
import com.poligono.cop.domain.util.FechasApp
import com.poligono.cop.plataforma.abrirEnlace
import com.poligono.cop.ui.EntrevistasViewModel
import io.ktor.http.encodeURLParameter

/**
 * Integración con BTP: entrevistas de trabajo que una empresa le agendó al candidato en la
 * Bolsa de Trabajo Polígono. Solo lectura: se confirman, cambian o cancelan en BTP.
 * El Centro no las administra ni las ve.
 */
@Composable
fun EntrevistasScreen(
    onRegresar: () -> Unit,
    vm: EntrevistasViewModel = viewModel { EntrevistasViewModel() }
) {
    val estado by vm.estado.collectAsState()
    val hoy = FechasApp.hoy()
    val proximas = estado.entrevistas.filter { it.fecha >= hoy }
    val pasadas = estado.entrevistas.filter { it.fecha < hoy }

    PantallaSimple(titulo = "Entrevistas de trabajo", onRegresar = onRegresar) {
        Text(
            text = "Las agenda la empresa en la Bolsa de Trabajo Polígono (BTP). Para confirmar tu " +
                "asistencia o pedir otro horario, entra a BTP.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        estado.error?.let { Aviso(it, esError = true) }

        if (estado.cargando) {
            Cargando("Buscando tus entrevistas…")
        } else if (estado.entrevistas.isEmpty() && estado.error == null) {
            MensajeVacio(
                "Aquí verás las entrevistas que una empresa te agende en la Bolsa de Trabajo Polígono, " +
                    "si activaste la opción en tu perfil de BTP y usas el mismo correo en las dos."
            )
        }

        if (proximas.isNotEmpty()) {
            TituloSeccion("Próximas")
            for (entrevista in proximas) {
                TarjetaEntrevista(entrevista)
            }
        }

        if (pasadas.isNotEmpty()) {
            TituloSeccion("Anteriores")
            for (entrevista in pasadas) {
                TarjetaEntrevista(entrevista)
            }
        }

        TextButton(onClick = vm::cargar, modifier = Modifier.fillMaxWidth()) {
            Text("Actualizar")
        }
    }
}

@Composable
private fun TarjetaEntrevista(e: Entrevista) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                BloqueFecha(e.fecha)

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = e.puesto,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        EtiquetaEstadoEntrevista(e.estado)
                    }
                    Text(
                        text = e.empresa,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${e.hora} h · ${e.duracionMinutos} min · ${e.modalidad}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (e.lugar.isNotBlank()) {
                        Text(
                            text = e.lugar,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (e.notas.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Indicaciones de la empresa: ${e.notas}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DoradoClaro)
                        .padding(12.dp)
                )
            }

            // Acciones: solo abren enlaces; COP no cambia nada de la entrevista
            if (e.activa) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (e.modalidad == "Presencial" && e.lugar.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                abrirEnlace("https://www.google.com/maps/search/?api=1&query=" + e.lugar.encodeURLParameter())
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cómo llegar")
                        }
                    }
                    if (e.modalidad == "En línea" && e.enlace.isNotBlank()) {
                        OutlinedButton(
                            onClick = { abrirEnlace(e.enlace) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Unirme a la entrevista")
                        }
                    }
                    if (e.urlBtp.isNotBlank()) {
                        Button(
                            onClick = { abrirEnlace(e.urlBtp) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Confirmar o pedir cambio en BTP")
                        }
                    }
                }
            }
        }
    }
}

/** Etiqueta de color con el estado (siempre con texto, no solo color). */
@Composable
private fun EtiquetaEstadoEntrevista(estado: String) {
    val (fondo, texto) = when (estado) {
        "Confirmada" -> Color(0xFFDDF0E2) to Color(0xFF1B5E2B)
        "Cambio solicitado" -> Color(0xFFFCE3D2) to Color(0xFF7A3300)
        "Cancelada" -> Color(0xFFF8DCE2) to Color(0xFF7A1631)
        "Realizada" -> Color(0xFFE8E4E1) to Color(0xFF4A4144)
        else -> DoradoClaro to DoradoOscuro      // Programada
    }

    Text(
        text = estado,
        color = texto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
