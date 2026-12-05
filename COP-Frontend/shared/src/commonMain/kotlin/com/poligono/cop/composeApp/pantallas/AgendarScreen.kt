package com.poligono.cop.composeApp.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poligono.cop.composeApp.componentes.Aviso
import com.poligono.cop.composeApp.componentes.CampoTexto
import com.poligono.cop.composeApp.componentes.Cargando
import com.poligono.cop.composeApp.componentes.ChipsFechas
import com.poligono.cop.composeApp.componentes.Fichas
import com.poligono.cop.composeApp.componentes.Iconos
import com.poligono.cop.composeApp.componentes.iniciales
import com.poligono.cop.composeApp.componentes.PantallaSimple
import com.poligono.cop.composeApp.componentes.TarjetaCita
import com.poligono.cop.composeApp.componentes.TituloSeccion
import com.poligono.cop.composeApp.navegacion.Pantalla
import com.poligono.cop.composeApp.tema.Dorado
import com.poligono.cop.composeApp.tema.DoradoOscuro
import com.poligono.cop.composeApp.tema.TextoSobreDorado
import com.poligono.cop.data.local.PoligonosRespaldo
import com.poligono.cop.domain.util.FechasApp
import com.poligono.cop.plataforma.ManejarAtras
import com.poligono.cop.plataforma.abrirComoLlegar
import com.poligono.cop.ui.AgendarViewModel

/**
 * Agendar una cita en máximo 5 pasos desde el panel (COP-RC-06):
 * 1 servicio · 2 profesional · 3 día · 4 hora · 5 confirmar.
 * Con pantalla.manual = true el personal registra una cita presencial o telefónica (COP-RN-15).
 */
@Composable
fun AgendarScreen(
    pantalla: Pantalla.Agendar,
    onTerminar: () -> Unit,
    onRegresar: () -> Unit
) {
    val vm: AgendarViewModel = viewModel(key = "agendar-${pantalla.visita}") {
        AgendarViewModel(manual = pantalla.manual, servicioInicial = pantalla.servicioId)
    }
    val estado by vm.estado.collectAsState()

    // El botón "atrás" del teléfono primero regresa al paso anterior
    ManejarAtras(habilitado = estado.paso > 1 && estado.citaCreada == null) {
        vm.pasoAnterior()
    }

    val titulo = when {
        estado.citaCreada != null -> "Listo"
        pantalla.manual -> "Cita presencial · paso ${estado.paso} de 5"
        else -> "Agendar · paso ${estado.paso} de 5"
    }

    PantallaSimple(
        titulo = titulo,
        onRegresar = {
            if (!vm.pasoAnterior()) {
                onRegresar()
            }
        }
    ) {
        val creada = estado.citaCreada

        if (creada != null) {
            if (pantalla.manual) {
                Aviso("Cita registrada y confirmada.")
            } else {
                Aviso("Tu solicitud quedó PENDIENTE. Te avisaremos cuando el Centro la confirme. Un día antes recibirás un recordatorio.")
            }

            TarjetaCita(creada, mostrarPaciente = pantalla.manual, mostrarProfesional = true)

            if (pantalla.manual) {
                Button(onClick = vm::otraCita, modifier = Modifier.fillMaxWidth()) {
                    Text("Registrar otra cita")
                }
            } else {
                OutlinedButton(
                    onClick = {
                        val p = PoligonosRespaldo.principal
                        abrirComoLlegar(p.latitud, p.longitud, p.nombre)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cómo llegar al Polígono Guadalupe")
                }
            }

            Button(onClick = onTerminar, modifier = Modifier.fillMaxWidth()) {
                Text("Terminar")
            }
            return@PantallaSimple
        }

        IndicadorPasos(estado.paso)

        estado.error?.let { Aviso(it, esError = true) }

        if (estado.cargando) {
            Cargando()
        }

        when (estado.paso) {
            1 -> {
                TituloSeccion("1. ¿Qué servicio necesitas?")
                for (s in estado.servicios) {
                    Opcion(
                        titulo = s.nombre,
                        detalle = "${s.descripcion} (${s.duracionMinutos} min)",
                        onClick = { vm.elegirServicio(s) }
                    )
                }
            }

            2 -> {
                TituloSeccion("2. Elige al profesional de ${estado.servicio?.nombre ?: ""}")
                if (estado.profesionales.isEmpty() && !estado.cargando) {
                    Aviso("Por ahora no hay profesionales disponibles para este servicio.")
                }
                for (p in estado.profesionales) {
                    Opcion(
                        titulo = p.nombre,
                        detalle = estado.servicio?.nombre ?: "",
                        onClick = { vm.elegirProfesional(p) }
                    )
                }
            }

            3 -> {
                TituloSeccion("3. Elige el día")
                Text(
                    text = "Debajo de cada día: lugares libres.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (estado.fechas.isEmpty() && !estado.cargando) {
                    Aviso("No hay días disponibles en los próximos 30 días. Prueba con otro profesional.")
                }
                ChipsFechas(estado.fechas, estado.fecha, vm::elegirFecha)
            }

            4 -> {
                TituloSeccion("4. Elige la hora del ${estado.fecha?.let { FechasApp.larga(it) } ?: ""}")
                if (estado.horas.isEmpty()) {
                    Cargando("Buscando horarios…")
                }
                Fichas(estado.horas, estado.hora, vm::elegirHora)
            }

            else -> {
                TituloSeccion("5. Confirma la cita")

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Servicio: ${estado.servicio?.nombre}")
                        Text("Profesional: ${estado.profesional?.nombre}")
                        Text("Día: ${estado.fecha?.let { FechasApp.larga(it) }}")
                        Text("Hora: ${estado.hora}")
                        Text("Lugar: Polígono Guadalupe")
                    }
                }

                if (pantalla.manual) {
                    CampoTexto(estado.nombreContacto, vm::onNombreChange, "Nombre de la persona")
                    CampoTexto(estado.telefonoContacto, vm::onTelefonoChange, "Teléfono (10 dígitos)", KeyboardType.Phone)
                }

                CampoTexto(estado.notas, vm::onNotasChange, "Comentario para el profesional (opcional)", lineas = 3)

                Button(
                    onClick = vm::confirmar,
                    enabled = !estado.cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (pantalla.manual) "Registrar cita" else "Solicitar cita")
                }
            }
        }
    }
}

@Composable
private fun Opcion(
    titulo: String,
    detalle: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Iniciales en un círculo dorado claro (servicio o profesional)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = iniciales(titulo),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = DoradoOscuro
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Iconos.Siguiente,
                contentDescription = null,
                tint = Dorado,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Pasos para agendar: los terminados en dorado, el actual en guinda. */
@Composable
private fun IndicadorPasos(paso: Int) {
    val nombres = listOf("Servicio", "Profesional", "Día", "Hora", "Confirmar")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        nombres.forEachIndexed { indice, nombre ->
            val numero = indice + 1
            val hecho = numero < paso
            val actual = numero == paso

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                hecho -> Dorado
                                actual -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (hecho) {
                        Icon(
                            imageVector = Iconos.Listo,
                            contentDescription = null,
                            tint = TextoSobreDorado,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = numero.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (actual) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.sp,
                    color = if (actual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
