package com.poligono.cop.composeApp.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poligono.cop.recursos.Res
import com.poligono.cop.recursos.montserrat_bold
import com.poligono.cop.recursos.montserrat_extrabold
import com.poligono.cop.recursos.montserrat_medium
import com.poligono.cop.recursos.montserrat_regular
import com.poligono.cop.recursos.montserrat_semibold
import org.jetbrains.compose.resources.Font

/*
 * Identidad visual de COP: colores institucionales de la Presidencia Municipal
 * de Tulancingo de Bravo (el Centro de Desarrollo Comunitario pertenece a ella).
 *
 *   Guinda  -> color principal (barras, botones, títulos importantes)
 *   Dorado  -> acentos (líneas, iconos, selección, detalles)
 *   Blanco  -> fondos y texto sobre guinda (máximo contraste)
 *
 * El texto siempre va en guinda oscuro, gris cálido o blanco para que se lea bien
 * (COP-RC-07 Accesibilidad) y todas las pantallas usan esta misma paleta (COP-RC-10).
 * Para ajustar un tono basta con cambiar el valor aquí.
 *
 * Modo oscuro: mismos colores institucionales sobre fondos oscuros cálidos. Las franjas de
 * encabezado siguen siendo guinda (más profundo) y el dorado se aclara para leerse bien.
 * DoradoOscuro, DoradoClaro y BarraGuinda cambian solos según el modo (ver abajo).
 */

// ---------- Guinda ----------
val Guinda = Color(0xFF691C32)
val GuindaOscuro = Color(0xFF4A1023)
val GuindaClaro = Color(0xFFF6E7EB)

// ---------- Dorado ----------
val Dorado = Color(0xFFBC955C)
private val DoradoTextoClaro = Color(0xFF7D5E2C)     // dorado para TEXTO sobre blanco
private val DoradoTextoOscuro = Color(0xFFE3CBA4)    // dorado para TEXTO sobre fondo oscuro
private val DoradoFondoClaro = Color(0xFFF5ECDD)     // fondo dorado suave (modo claro)
private val DoradoFondoOscuro = Color(0xFF3A2E1F)    // fondo dorado suave (modo oscuro)
val DoradoSobreGuinda = Color(0xFFE3CBA4)  // dorado claro para TEXTO sobre guinda
val TextoSobreDorado = Color(0xFF3F2E10)

// ---------- Neutros cálidos ----------
val Blanco = Color.White
val FondoCop = Color(0xFFFAF7F3)
val SuperficieSuave = Color(0xFFF3EDE6)
val BordeSuave = Color(0xFFEADFD2)
val BordeCampo = Color(0xFF8F807B)
val TextoPrincipal = Color(0xFF23191C)
val TextoSecundario = Color(0xFF5E5053)

// ---------- Modo oscuro ----------
private val GuindaBarraOscura = Color(0xFF4E1426)
private val FondoOscuro = Color(0xFF161012)
private val SuperficieOscura = Color(0xFF1F181A)
private val TextoClaro = Color(0xFFEDE0E2)

/** true cuando la app se está mostrando en modo oscuro. */
val LocalModoOscuro = staticCompositionLocalOf { false }

/** Dorado para texto e iconos (oscuro sobre blanco, claro sobre fondo oscuro). */
val DoradoOscuro: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalModoOscuro.current) DoradoTextoOscuro else DoradoTextoClaro

/** Fondo dorado suave para avisos, etiquetas y tarjetas destacadas. */
val DoradoClaro: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalModoOscuro.current) DoradoFondoOscuro else DoradoFondoClaro

/** Fondo de las franjas guinda (encabezados); el texto encima siempre es blanco. */
val BarraGuinda: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalModoOscuro.current) GuindaBarraOscura else Guinda

private val ColoresCop = lightColorScheme(
    primary = Guinda,
    onPrimary = Blanco,
    primaryContainer = GuindaClaro,
    onPrimaryContainer = GuindaOscuro,
    inversePrimary = Color(0xFFFFB1C3),

    secondary = DoradoTextoClaro,
    onSecondary = Blanco,
    secondaryContainer = DoradoFondoClaro,
    onSecondaryContainer = TextoSobreDorado,

    tertiary = Dorado,
    onTertiary = TextoSobreDorado,
    tertiaryContainer = DoradoFondoClaro,
    onTertiaryContainer = TextoSobreDorado,

    background = FondoCop,
    onBackground = TextoPrincipal,
    surface = Blanco,
    onSurface = TextoPrincipal,
    surfaceVariant = SuperficieSuave,
    onSurfaceVariant = TextoSecundario,
    surfaceTint = Guinda,
    inverseSurface = Color(0xFF382E30),
    inverseOnSurface = Color(0xFFFBEEF0),

    // Fondos de menús, diálogos y tarjetas de Material 3 (sin tonos morados)
    surfaceBright = Blanco,
    surfaceDim = Color(0xFFE9E1D9),
    surfaceContainerLowest = Blanco,
    surfaceContainerLow = Color(0xFFFCFAF7),
    surfaceContainer = Color(0xFFF7F2EC),
    surfaceContainerHigh = Color(0xFFF3EDE6),
    surfaceContainerHighest = Color(0xFFEDE5DC),

    outline = BordeCampo,
    outlineVariant = BordeSuave,
    scrim = Color.Black,

    error = Color(0xFFB3261E),
    onError = Blanco,
    errorContainer = Color(0xFFFADBD8),
    onErrorContainer = Color(0xFF5F1410)
)

private val ColoresCopOscuro = darkColorScheme(
    primary = Color(0xFFF2B5C4),               // guinda rosado: se lee sobre fondo oscuro
    onPrimary = Color(0xFF4F1027),
    primaryContainer = Color(0xFF6B2340),
    onPrimaryContainer = Color(0xFFFFD9E1),
    inversePrimary = Guinda,

    secondary = DoradoTextoOscuro,
    onSecondary = TextoSobreDorado,
    secondaryContainer = Color(0xFF4A3B24),
    onSecondaryContainer = Color(0xFFF5E6CC),

    tertiary = Dorado,
    onTertiary = TextoSobreDorado,
    tertiaryContainer = Color(0xFF4A3B24),
    onTertiaryContainer = Color(0xFFF5E6CC),

    background = FondoOscuro,
    onBackground = TextoClaro,
    surface = SuperficieOscura,
    onSurface = TextoClaro,
    surfaceVariant = Color(0xFF2E2427),
    onSurfaceVariant = Color(0xFFD3C3C6),
    surfaceTint = Color(0xFFF2B5C4),
    inverseSurface = TextoClaro,
    inverseOnSurface = Color(0xFF2E2427),

    surfaceBright = Color(0xFF3D3336),
    surfaceDim = FondoOscuro,
    surfaceContainerLowest = Color(0xFF110B0D),
    surfaceContainerLow = Color(0xFF1C1517),
    surfaceContainer = Color(0xFF221B1D),
    surfaceContainerHigh = Color(0xFF2C2427),
    surfaceContainerHighest = Color(0xFF372F31),

    outline = Color(0xFF9E8C90),
    outlineVariant = Color(0xFF4A3D41),
    scrim = Color.Black,

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Tipografía: Montserrat (la que usa la imagen institucional), incluida en
 * shared/src/commonMain/composeResources/font. Licencia libre SIL OFL 1.1.
 */
@Composable
private fun familiaMontserrat(): FontFamily {
    return FontFamily(
        Font(Res.font.montserrat_regular, FontWeight.Normal),
        Font(Res.font.montserrat_medium, FontWeight.Medium),
        Font(Res.font.montserrat_semibold, FontWeight.SemiBold),
        Font(Res.font.montserrat_bold, FontWeight.Bold),
        Font(Res.font.montserrat_extrabold, FontWeight.ExtraBold)
    )
}

private fun TextStyle.con(familia: FontFamily, peso: FontWeight? = null): TextStyle {
    return copy(
        fontFamily = familia,
        fontWeight = peso ?: fontWeight
    )
}

/** Tamaños de Material 3 con Montserrat, títulos firmes y etiquetas legibles. */
private fun tipografiaCop(familia: FontFamily): Typography {
    val base = Typography()

    return Typography(
        displayLarge = base.displayLarge.con(familia),
        displayMedium = base.displayMedium.con(familia),
        displaySmall = base.displaySmall.con(familia),
        headlineLarge = base.headlineLarge.con(familia, FontWeight.ExtraBold),
        headlineMedium = base.headlineMedium.con(familia, FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.con(familia, FontWeight.Bold),
        titleLarge = base.titleLarge.con(familia, FontWeight.Bold),
        titleMedium = base.titleMedium.con(familia, FontWeight.Bold),
        titleSmall = base.titleSmall.con(familia, FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp).con(familia),
        bodyMedium = base.bodyMedium.copy(lineHeight = 21.sp).con(familia),
        bodySmall = base.bodySmall.con(familia),
        labelLarge = base.labelLarge.copy(letterSpacing = 0.3.sp).con(familia, FontWeight.Bold),
        labelMedium = base.labelMedium.con(familia, FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(letterSpacing = 1.2.sp).con(familia, FontWeight.Bold)
    )
}

/** Esquinas redondeadas amplias: aspecto actual y amable. */
private val FormasCop = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Envuelve toda la app para que cada pantalla use estos colores, letras y formas.
 * El modo (Sistema / Claro / Oscuro) lo elige el usuario en "Mi cuenta" (PreferenciaTema).
 */
@Composable
fun CopTheme(contenido: @Composable () -> Unit) {
    val familia = familiaMontserrat()
    val tipografia = remember(familia) { tipografiaCop(familia) }

    val modo by PreferenciaTema.modo.collectAsState()
    val oscuro = when (modo) {
        ModoTema.CLARO -> false
        ModoTema.OSCURO -> true
        ModoTema.SISTEMA -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(LocalModoOscuro provides oscuro) {
        MaterialTheme(
            colorScheme = if (oscuro) ColoresCopOscuro else ColoresCop,
            typography = tipografia,
            shapes = FormasCop,
            content = contenido
        )
    }
}
