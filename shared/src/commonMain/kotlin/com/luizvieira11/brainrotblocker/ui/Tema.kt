package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import brainrotblocker.shared.generated.resources.Res
import brainrotblocker.shared.generated.resources.figtree_bold
import brainrotblocker.shared.generated.resources.figtree_medium
import brainrotblocker.shared.generated.resources.figtree_regular
import brainrotblocker.shared.generated.resources.figtree_semibold
import com.luizvieira11.brainrotblocker.regras.Tema
import org.jetbrains.compose.resources.Font

// DESIGN 2.1. Sem cor dinâmica.
const val INVERSE_SURFACE_CLARO_ARGB = 0xFF2A2E3A.toInt()
const val INVERSE_ON_SURFACE_CLARO_ARGB = 0xFFEEF0F7.toInt()
const val INVERSE_SURFACE_ESCURO_ARGB = 0xFFE3E5EE.toInt()
const val INVERSE_ON_SURFACE_ESCURO_ARGB = 0xFF2A2E3A.toInt()

private val claro = lightColorScheme(
    primary = Color(0xFF1F4FD1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE4FF),
    onPrimaryContainer = Color(0xFF0A1D5C),
    inversePrimary = Color(0xFFB4C5FF),
    secondary = Color(0xFF4B5675),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE3F2),
    onSecondaryContainer = Color(0xFF1A2238),
    tertiary = Color(0xFF006A66),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB8EEE8),
    onTertiaryContainer = Color(0xFF00201F),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF2F4F9),
    onBackground = Color(0xFF12141C),
    surface = Color(0xFFF2F4F9),
    onSurface = Color(0xFF12141C),
    surfaceVariant = Color(0xFFD6DBE8),
    onSurfaceVariant = Color(0xFF444A5C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE4E8F2),
    surfaceContainer = Color(0xFFDCE0EC),
    surfaceContainerHigh = Color(0xFFD4D9E6),
    surfaceContainerHighest = Color(0xFFCBD1E0),
    surfaceDim = Color(0xFFC2C8D8),
    surfaceBright = Color(0xFFF2F4F9),
    surfaceTint = Color(0xFF1F4FD1),
    outline = Color(0xFF676E82),
    outlineVariant = Color(0xFFB5BCCE),
    inverseSurface = Color(INVERSE_SURFACE_CLARO_ARGB),
    inverseOnSurface = Color(INVERSE_ON_SURFACE_CLARO_ARGB),
    scrim = Color(0xFF000000),
)

private val escuro = darkColorScheme(
    primary = Color(0xFFA9BDFF),
    onPrimary = Color(0xFF0A2378),
    primaryContainer = Color(0xFF1C3BAE),
    onPrimaryContainer = Color(0xFFDCE4FF),
    inversePrimary = Color(0xFF1F4FD1),
    secondary = Color(0xFFC1C7DD),
    onSecondary = Color(0xFF2B3144),
    secondaryContainer = Color(0xFF41485D),
    onSecondaryContainer = Color(0xFFDFE3F2),
    tertiary = Color(0xFF7DD8D0),
    onTertiary = Color(0xFF003734),
    tertiaryContainer = Color(0xFF00504D),
    onTertiaryContainer = Color(0xFFA6F2EA),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1017),
    onBackground = Color(0xFFE3E5EE),
    surface = Color(0xFF0E1017),
    onSurface = Color(0xFFE3E5EE),
    surfaceVariant = Color(0xFF2E3342),
    onSurfaceVariant = Color(0xFFC2C7D6),
    surfaceContainerLowest = Color(0xFF090B11),
    surfaceContainerLow = Color(0xFF161922),
    surfaceContainer = Color(0xFF1A1D27),
    surfaceContainerHigh = Color(0xFF242833),
    surfaceContainerHighest = Color(0xFF2F3340),
    surfaceDim = Color(0xFF0E1017),
    surfaceBright = Color(0xFF343845),
    surfaceTint = Color(0xFFA9BDFF),
    outline = Color(0xFF8C92A4),
    outlineVariant = Color(0xFF444A5A),
    inverseSurface = Color(INVERSE_SURFACE_ESCURO_ARGB),
    inverseOnSurface = Color(INVERSE_ON_SURFACE_ESCURO_ARGB),
    scrim = Color(0xFF000000),
)

/** DESIGN 2.2 e 2.3: o que não cabe no `ColorScheme`. `danger`, `info` e `paused` são papéis dele. */
class CoresExtras(
    val escuro: Boolean,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val gradiente: Array<Pair<Float, Color>>,
)

private val extrasClaras = CoresExtras(
    escuro = false,
    success = Color(0xFF1B6E3A),
    successContainer = Color(0xFFD3F2DC),
    onSuccessContainer = Color(0xFF06311A),
    warning = Color(0xFF8A5300),
    warningContainer = Color(0xFFFFE2BF),
    onWarningContainer = Color(0xFF2E1A00),
    gradiente = arrayOf(0f to Color(0xFF0F2E9E), 0.55f to Color(0xFF1F4FD1), 1f to Color(0xFF3366E8)),
)

private val extrasEscuras = CoresExtras(
    escuro = true,
    success = Color(0xFF8BD9A2),
    successContainer = Color(0xFF0F3D22),
    onSuccessContainer = Color(0xFFB9F0C9),
    warning = Color(0xFFFFC27A),
    warningContainer = Color(0xFF4A2D00),
    onWarningContainer = Color(0xFFFFDDB5),
    gradiente = arrayOf(0f to Color(0xFF0B1F6E), 0.55f to Color(0xFF1A3FB8), 1f to Color(0xFF2C5BDB)),
)

val LocalCores = staticCompositionLocalOf { extrasClaras }

// DESIGN 3.4. "full" é `CircleShape`.
private val formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** DESIGN 3.1 e 3.2. */
@Composable
private fun tipografia(): Typography {
    val figtree = FontFamily(
        Font(Res.font.figtree_regular, FontWeight.Normal),
        Font(Res.font.figtree_medium, FontWeight.Medium),
        Font(Res.font.figtree_semibold, FontWeight.SemiBold),
        Font(Res.font.figtree_bold, FontWeight.Bold),
    )
    fun TextStyle.figtree(tamanho: Int, linha: Int, peso: FontWeight, espaco: Float = 0f) = copy(
        fontFamily = figtree,
        fontSize = tamanho.sp,
        lineHeight = linha.sp,
        fontWeight = peso,
        letterSpacing = espaco.sp,
    )
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = figtree),
        displayMedium = base.displayMedium.copy(fontFamily = figtree),
        displaySmall = base.displaySmall.figtree(36, 44, FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = figtree),
        headlineMedium = base.headlineMedium.figtree(28, 36, FontWeight.Bold, -0.25f),
        headlineSmall = base.headlineSmall.figtree(24, 32, FontWeight.SemiBold, -0.25f),
        titleLarge = base.titleLarge.figtree(22, 28, FontWeight.SemiBold),
        titleMedium = base.titleMedium.figtree(17, 24, FontWeight.SemiBold),
        titleSmall = base.titleSmall.figtree(14, 20, FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.figtree(16, 24, FontWeight.Normal),
        bodyMedium = base.bodyMedium.figtree(14, 20, FontWeight.Normal),
        bodySmall = base.bodySmall.copy(fontFamily = figtree),
        labelLarge = base.labelLarge.figtree(14, 20, FontWeight.SemiBold),
        labelMedium = base.labelMedium.figtree(12, 16, FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontFamily = figtree),
    )
}

/** RN-61. */
@Composable
fun TemaDoApp(tema: Tema, conteudo: @Composable () -> Unit) {
    val noite = when (tema) {
        Tema.SISTEMA -> isSystemInDarkTheme()
        Tema.CLARO -> false
        Tema.ESCURO -> true
    }
    CompositionLocalProvider(LocalCores provides if (noite) extrasEscuras else extrasClaras) {
        MaterialTheme(
            colorScheme = if (noite) escuro else claro,
            typography = tipografia(),
            shapes = formas,
            content = conteudo,
        )
    }
}

/** DESIGN 2.2: 135 graus pelo tamanho real do elemento. Sobre ele, só branco opaco. */
@Composable
fun Modifier.gradientePrincipal(forma: Shape): Modifier {
    val paradas = LocalCores.current.gradiente
    return clip(forma).drawBehind {
        drawRect(Brush.linearGradient(*paradas, start = Offset.Zero, end = Offset(size.width, size.height)))
    }
}
