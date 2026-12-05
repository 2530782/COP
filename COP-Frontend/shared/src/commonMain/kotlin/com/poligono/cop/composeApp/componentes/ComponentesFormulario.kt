package com.poligono.cop.composeApp.componentes

import com.poligono.cop.composeApp.tema.BarraGuinda
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.poligono.cop.composeApp.tema.Dorado
import com.poligono.cop.composeApp.tema.DoradoOscuro
import com.poligono.cop.composeApp.tema.TextoSobreDorado
import com.poligono.cop.domain.model.FechaDisponible
import com.poligono.cop.domain.util.FechasApp

/*
 * Piezas para las pantallas de formularios y acciones.
 * Mismo estilo que Componentes.kt (COP-RC-10 coherencia, COP-RC-07 accesibilidad).
 */

/**
 * Esqueleto de las pantallas que se abren desde un panel (agendar, avisos, ayuda...):
 * barra superior con "Regresar" y el contenido con scroll.
 * Si [desplazable] es false, el contenido no se envuelve en scroll (pantalla del mapa).
 */
@Composable
fun PantallaSimple(
    titulo: String,
    onRegresar: () -> Unit,
    desplazable: Boolean = true,
    accion: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            Column {
                Surface(color = BarraGuinda, contentColor = Color.White) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onRegresar,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                        ) {
                            Icon(
                                imageVector = Iconos.Atras,
                                contentDescription = "Regresar",
                                tint = Color.White
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = titulo,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        accion?.invoke()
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
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { espacioInterno ->
        val base = Modifier
            .fillMaxSize()
            .padding(espacioInterno)

        Column(
            modifier = if (desplazable) {
                base
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            } else {
                base
            },
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = contenido
        )
    }
}

/** Recuadro de aviso (informativo, éxito o advertencia). */
@Composable
fun Aviso(texto: String, esError: Boolean = false) {
    val fondo = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val color = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val acento = if (esError) MaterialTheme.colorScheme.error else DoradoOscuro

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fondo)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (esError) Iconos.Alerta else Iconos.Informacion,
            contentDescription = null,
            tint = acento,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = texto,
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun Cargando(texto: String = "Cargando…") {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(12.dp))
        Text(texto)
    }
}

/** Botón del menú de cada panel (fácil de tocar), en forma de renglón. */
@Composable
fun BotonMenu(
    icono: String,
    texto: String,
    onClick: () -> Unit,
    insignia: Int = 0
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CuadroIcono(icono)
            Spacer(Modifier.width(14.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (insignia > 0) {
                Insignia(insignia)
                Spacer(Modifier.width(8.dp))
            }
            // Flecha dorada: indica que se abre otra pantalla
            Icon(
                imageVector = Iconos.Siguiente,
                contentDescription = null,
                tint = Dorado,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Una opción del menú en cuadrícula (pantalla de inicio del paciente). */
data class OpcionMenu(
    val icono: String,
    val texto: String,
    val onClick: () -> Unit,
    val insignia: Int = 0,
    val destacada: Boolean = false
)

/**
 * Menú en cuadrícula de 2 columnas: cada opción es un cuadro grande con su ícono.
 * Si son impares, la primera opción ocupa todo el ancho (ej. "Agendar una cita").
 */
@Composable
fun MenuCuadricula(opciones: List<OpcionMenu>) {
    val primeraSola = opciones.size % 2 == 1
    val resto = if (primeraSola) opciones.drop(1) else opciones

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (primeraSola) {
            CuadroMenu(opciones.first(), Modifier.fillMaxWidth())
        }

        for (fila in resto.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (opcion in fila) {
                    CuadroMenu(opcion, Modifier.weight(1f))
                }
                // Si la última fila tiene una sola opción, se deja el hueco
                if (fila.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CuadroMenu(opcion: OpcionMenu, modifier: Modifier) {
    val fondo = if (opcion.destacada) BarraGuinda else MaterialTheme.colorScheme.surface
    val colorTexto = if (opcion.destacada) Color.White else MaterialTheme.colorScheme.primary
    val colorIcono = if (opcion.destacada) Dorado else DoradoOscuro

    Card(
        onClick = opcion.onClick,
        modifier = modifier.height(96.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = fondo),
        border = if (opcion.destacada) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val imagen = iconoDeMenu(opcion.icono)
                if (imagen != null) {
                    Icon(
                        imageVector = imagen,
                        contentDescription = null,
                        tint = colorIcono,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Text(opcion.icono, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.weight(1f))
                if (opcion.insignia > 0) {
                    Insignia(opcion.insignia)
                }
            }
            Text(
                text = opcion.texto,
                style = MaterialTheme.typography.titleSmall,
                color = colorTexto
            )
        }
    }
}

/** Cuadro dorado claro con el ícono de línea (o el emoji si no hay ícono). */
@Composable
private fun CuadroIcono(icono: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        val imagen = iconoDeMenu(icono)
        if (imagen != null) {
            Icon(
                imageVector = imagen,
                contentDescription = null,
                tint = DoradoOscuro,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(icono, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Numerito dorado (avisos sin leer). */
@Composable
private fun Insignia(numero: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Dorado)
            .padding(horizontal = 9.dp, vertical = 2.dp)
    ) {
        Text(
            text = numero.toString(),
            color = TextoSobreDorado,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    teclado: KeyboardType = KeyboardType.Text,
    esContrasena: Boolean = false,
    lineas: Int = 1
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = lineas == 1,
        minLines = lineas,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        visualTransformation = if (esContrasena) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(12.dp),
        colors = coloresCampo(),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Colores de los campos de texto: fondo blanco, borde suave y guinda al escribir. */
@Composable
fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedLabelColor = MaterialTheme.colorScheme.primary
)

/** Colores de las fichas: blancas con borde suave; la elegida, guinda. */
@Composable
private fun coloresFicha() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.primary,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
)

@Composable
private fun bordeFicha(elegida: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = elegida,
    borderColor = MaterialTheme.colorScheme.outlineVariant,
    selectedBorderColor = MaterialTheme.colorScheme.primary,
    borderWidth = 1.5.dp,
    selectedBorderWidth = 1.5.dp
)

/** Lista desplegable sencilla. Con [permitirTodos] aparece la opción "Todos" (= null). */
@Composable
fun <T> Selector(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T?,
    texto: (T) -> String,
    onElegir: (T?) -> Unit,
    permitirTodos: Boolean = false
) {
    var abierto by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { abierto = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            val actual = if (seleccion != null) texto(seleccion) else if (permitirTodos) "Todos" else "Elegir"
            Text("$etiqueta: $actual  ▾")
        }

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false }
        ) {
            if (permitirTodos) {
                DropdownMenuItem(
                    text = { Text("Todos") },
                    onClick = {
                        abierto = false
                        onElegir(null)
                    }
                )
            }
            for (opcion in opciones) {
                DropdownMenuItem(
                    text = { Text(texto(opcion)) },
                    onClick = {
                        abierto = false
                        onElegir(opcion)
                    }
                )
            }
        }
    }
}

/** Días disponibles como fichas: "lun 9 nov (5)". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipsFechas(
    fechas: List<FechaDisponible>,
    seleccion: String?,
    onElegir: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (f in fechas) {
            val elegida = f.fecha == seleccion

            FilterChip(
                selected = elegida,
                onClick = { onElegir(f.fecha) },
                label = {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = FechasApp.corta(f.fecha),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${f.espaciosLibres} libres",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = coloresFicha(),
                border = bordeFicha(elegida)
            )
        }
    }
}

/** Fichas de texto (horas, pestañas, filtros). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Fichas(
    opciones: List<String>,
    seleccion: String?,
    onElegir: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (opcion in opciones) {
            val elegida = opcion == seleccion

            FilterChip(
                selected = elegida,
                onClick = { onElegir(opcion) },
                label = {
                    Text(
                        text = opcion,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = coloresFicha(),
                border = bordeFicha(elegida)
            )
        }
    }
}

/** Diálogo para confirmar una acción; con [pedirMotivo] se escribe un motivo para el usuario. */
@Composable
fun DialogoConfirmar(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    pedirMotivo: Boolean,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    var motivo by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(texto)
                if (pedirMotivo) {
                    CampoTexto(
                        valor = motivo,
                        onCambio = { motivo = it },
                        etiqueta = "Motivo (se le avisa al usuario)"
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmar(motivo) }) {
                Text(textoConfirmar)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text("Regresar")
            }
        }
    )
}

/** Texto base del aviso de privacidad (COP-RC-05). Debe revisarlo y aprobarlo el Centro. */
const val AVISO_PRIVACIDAD = """El Centro de Desarrollo Comunitario Polígono Guadalupe (Tulancingo, Hgo.) es responsable del tratamiento de tus datos personales.

Datos que se recaban: nombre, teléfono, correo electrónico (opcional) y la información de tus citas (servicio, fecha, hora y estado).

Finalidad: agendar, confirmar, recordar, reprogramar y cancelar tus citas de fisioterapia, nutrición, psicología y otros servicios del Centro, y avisarte de cambios.

Los datos de tus citas pueden referirse a servicios de salud; solo tú y el personal autorizado del Centro pueden consultarlos. No se comparten con terceros, salvo obligación legal.

Puedes ejercer tus derechos de acceso, rectificación, cancelación y oposición (ARCO) acudiendo al Centro o llamando al 775 755 8450 ext. 1135.

Ubicación: la app usa el GPS solo mientras ves el mapa de polígonos, para mostrarte cuál te queda más cerca. Tu ubicación no se envía ni se guarda en el servidor.

Huella: si eliges entrar con huella, la huella nunca sale de tu teléfono; el sistema solo le confirma a la app que eres tú.

Este aviso se emite conforme a la Ley Federal de Protección de Datos Personales en Posesión de los Particulares."""

@Composable
fun DialogoAvisoPrivacidad(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Aviso de privacidad") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(AVISO_PRIVACIDAD)
            }
        },
        confirmButton = {
            Button(onClick = onCerrar) {
                Text("Entendido")
            }
        }
    )
}
