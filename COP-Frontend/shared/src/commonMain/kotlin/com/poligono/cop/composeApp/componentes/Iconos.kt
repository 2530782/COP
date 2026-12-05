package com.poligono.cop.composeApp.componentes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/*
 * Íconos de línea de la app (sustituyen a los emojis).
 * Se dibujan con trazos SVG de 24 x 24; el color se pone con "tint" en Icon(...),
 * así el mismo ícono sirve en dorado, guinda o blanco.
 */
object Iconos {

    val Calendario: ImageVector by lazy {
        icono(
            "calendario",
            rectangulo(3f, 5f, 18f, 16f, 3f),
            "M3 10h18M8 3v4M16 3v4"
        )
    }

    val Agendar: ImageVector by lazy {
        icono(
            "agendar",
            rectangulo(3f, 5f, 18f, 16f, 3f),
            "M3 10h18M8 3v4M16 3v4M12 13v5M9.5 15.5h5"
        )
    }

    val Campana: ImageVector by lazy {
        icono(
            "campana",
            "M6 8a6 6 0 0 1 12 0c0 7 3 8 3 8H3s3 -1 3 -8",
            "M10.3 20a2 2 0 0 0 3.4 0"
        )
    }

    val Ubicacion: ImageVector by lazy {
        icono(
            "ubicacion",
            "M12 21s-7 -6.2 -7 -11a7 7 0 0 1 14 0c0 4.8 -7 11 -7 11z",
            circulo(12f, 10f, 2.5f)
        )
    }

    val Ayuda: ImageVector by lazy {
        icono(
            "ayuda",
            circulo(12f, 12f, 9f),
            "M9.5 9.5a2.5 2.5 0 0 1 4.6 1.3c0 1.7 -2.1 2 -2.1 3.2",
            "M12 17h0.01"
        )
    }

    val Telefono: ImageVector by lazy {
        icono(
            "telefono",
            "M5 4h4l2 5 -2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1 -2 2A16 16 0 0 1 3 6a2 2 0 0 1 2 -2"
        )
    }

    val Especialistas: ImageVector by lazy {
        icono(
            "especialistas",
            circulo(9f, 8f, 3.5f),
            "M3 20a6 6 0 0 1 12 0",
            "M17 8v6M14 11h6"
        )
    }

    val Reloj: ImageVector by lazy {
        icono(
            "reloj",
            circulo(12f, 12f, 9f),
            "M12 7v5l3 2"
        )
    }

    val Documento: ImageVector by lazy {
        icono(
            "documento",
            "M14 3H7a2 2 0 0 0 -2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2V8z",
            "M14 3v5h5M12 11v6M9.5 14.5L12 17l2.5 -2.5"
        )
    }

    val Alerta: ImageVector by lazy {
        icono(
            "alerta",
            "M12 3L2 20h20z",
            "M12 10v4M12 17h0.01"
        )
    }

    val Informacion: ImageVector by lazy {
        icono(
            "informacion",
            circulo(12f, 12f, 9f),
            "M12 11v5M12 8h0.01"
        )
    }

    val Atras: ImageVector by lazy {
        icono(
            "atras",
            "M15 5l-7 7 7 7"
        )
    }

    val Siguiente: ImageVector by lazy {
        icono(
            "siguiente",
            "M9 5l7 7 -7 7"
        )
    }

    val Salir: ImageVector by lazy {
        icono(
            "salir",
            "M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-3",
            "M10 8l-4 4 4 4M6 12h10"
        )
    }

    val Huella: ImageVector by lazy {
        icono(
            "huella",
            "M12 11v3a8 8 0 0 1 -1.2 4.2",
            "M8.5 9.5A3.5 3.5 0 0 1 15.5 11v2.5a12 12 0 0 1 -0.7 4",
            "M5.6 7.5A7 7 0 0 1 19 11v2a16 16 0 0 1 -0.5 4",
            "M5 11v2a5 5 0 0 1 -1 3",
            "M8.5 13.5a6 6 0 0 1 -1.3 3.7"
        )
    }

    val Listo: ImageVector by lazy {
        icono(
            "listo",
            "M5 12l5 5 9 -10"
        )
    }

    val Usuario: ImageVector by lazy {
        icono(
            "usuario",
            circulo(12f, 8f, 4f),
            "M4 21a8 8 0 0 1 16 0"
        )
    }

    val Pacientes: ImageVector by lazy {
        icono(
            "pacientes",
            circulo(9f, 8f, 3.5f),
            "M3 20a6 6 0 0 1 12 0",
            circulo(17f, 9f, 2.5f),
            "M16 14.2a5 5 0 0 1 5 5.8"
        )
    }

    val Maletin: ImageVector by lazy {
        icono(
            "maletin",
            rectangulo(3f, 7f, 18f, 13f, 2f),
            "M8 7V5a2 2 0 0 1 2 -2h4a2 2 0 0 1 2 2v2",
            "M3 13h18"
        )
    }

    val Video: ImageVector by lazy {
        icono(
            "video",
            rectangulo(2f, 6f, 14f, 12f, 2f),
            "M16 10l6 -3v10l-6 -3z"
        )
    }

    val Edificio: ImageVector by lazy {
        icono(
            "edificio",
            "M4 21V5a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v16",
            "M16 9h3a1 1 0 0 1 1 1v11",
            "M3 21h18",
            "M8 7h4M8 11h4M8 15h4"
        )
    }

    val Lista: ImageVector by lazy {
        icono(
            "lista",
            "M4 6h16M4 12h16M4 18h10"
        )
    }
}

/**
 * Ícono de línea que corresponde al emoji que usaban los botones del menú.
 * Así las pantallas siguen llamando BotonMenu("📅", ...) sin cambiar nada más.
 * Si un emoji no está en la lista, regresa null y se muestra el emoji.
 */
fun iconoDeMenu(emoji: String): ImageVector? {
    return when (emoji) {
        "📅" -> Iconos.Agendar
        "🔔" -> Iconos.Campana
        "📍" -> Iconos.Ubicacion
        "❓" -> Iconos.Ayuda
        "🩺" -> Iconos.Especialistas
        "🕘" -> Iconos.Reloj
        "☎️", "☎" -> Iconos.Telefono
        "📄" -> Iconos.Documento
        "🛠️", "🛠" -> Iconos.Alerta
        "📋" -> Iconos.Lista
        "👤" -> Iconos.Usuario
        "👥" -> Iconos.Pacientes
        "💼" -> Iconos.Maletin
        "🏢" -> Iconos.Edificio
        else -> null
    }
}

/** Arma un ícono con uno o varios trazos SVG (sin relleno, puntas redondas). */
private fun icono(
    nombre: String,
    vararg trazos: String
): ImageVector {
    val constructor = ImageVector.Builder(
        name = nombre,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    )

    for (trazo in trazos) {
        constructor.addPath(
            pathData = addPathNodes(trazo),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }

    return constructor.build()
}

/** Círculo como trazo SVG (dos medios arcos). */
private fun circulo(
    cx: Float,
    cy: Float,
    r: Float
): String {
    return "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
}

/** Rectángulo con esquinas redondeadas como trazo SVG. */
private fun rectangulo(
    x: Float,
    y: Float,
    ancho: Float,
    alto: Float,
    radio: Float
): String {
    return "M${x + radio} ${y}" +
        "h${ancho - 2 * radio}" +
        "a$radio $radio 0 0 1 $radio $radio" +
        "v${alto - 2 * radio}" +
        "a$radio $radio 0 0 1 ${-radio} $radio" +
        "h${-(ancho - 2 * radio)}" +
        "a$radio $radio 0 0 1 ${-radio} ${-radio}" +
        "v${-(alto - 2 * radio)}" +
        "a$radio $radio 0 0 1 $radio ${-radio}z"
}
