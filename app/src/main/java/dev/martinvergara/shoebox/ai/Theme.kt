package dev.martinvergara.shoebox.ai

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The accent. [System] follows the wallpaper. */
enum class BoxColor(val color: Color?, val label: Int) {
    System(null, R.string.color_system),
    Yellow(Color(0xFFFFCB3D), R.string.color_yellow),
    Green(Color(0xFFA9D18E), R.string.color_green),
    Blue(Color(0xFF9CC3F0), R.string.color_blue),
    Pink(Color(0xFFF2B0C0), R.string.color_pink),
}

private val INK = Color(0xFF1A1A18)
private val PAPER = Color(0xFFF4F3EE)

private val Familjen = FontFamily(listOf(400, 500, 600).map { w ->
    Font(R.font.familjen_grotesk, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
})

private val Type = Typography().run {
    fun TextStyle.own(weight: Int? = null) = copy(fontFamily = Familjen, letterSpacing = 0.sp, fontWeight = weight?.let(::FontWeight) ?: fontWeight)
    copy(
        headlineMedium = headlineMedium.own(600).copy(fontSize = 34.sp, lineHeight = 40.sp),
        headlineSmall = headlineSmall.own(600), titleLarge = titleLarge.own(600), titleMedium = titleMedium.own(600).copy(fontSize = 18.sp), titleSmall = titleSmall.own(600),
        bodyLarge = bodyLarge.own(), bodyMedium = bodyMedium.own(), bodySmall = bodySmall.own(), labelLarge = labelLarge.own(600), labelMedium = labelMedium.own(500), labelSmall = labelSmall.own(500),
    )
}

/** Shoebox's look: plain interior, ink, and one color for the box. */
@Composable
fun AiTheme(state: State, content: @Composable () -> Unit) {
    val dark = when (state.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val interior = if (dark) Color(0xFF161615) else Color.White
    val ink = if (dark) PAPER else INK
    val box = state.color.color ?: colorResource(android.R.color.system_accent1_200)
    val onBox = if (box.luminance() > 0.18f) INK else Color.White
    fun tint(a: Float) = ink.copy(alpha = a).compositeOver(interior)
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = ink, onPrimary = interior, primaryContainer = box, onPrimaryContainer = onBox,
        secondary = ink, onSecondary = interior, secondaryContainer = box, onSecondaryContainer = onBox,
        background = interior, onBackground = ink, surface = interior, onSurface = ink, surfaceVariant = tint(0.07f), onSurfaceVariant = tint(0.7f),
        surfaceContainerLowest = interior, surfaceContainerLow = tint(0.02f), surfaceContainer = tint(0.04f), surfaceContainerHigh = tint(0.05f), surfaceContainerHighest = tint(0.08f),
        outline = tint(0.55f), outlineVariant = tint(0.14f),
        error = if (dark) Color(0xFFFFB4AB) else Color(0xFFB3261E),
    )
    val shapes = Shapes(RoundedCornerShape(3.dp), RoundedCornerShape(4.dp), RoundedCornerShape(4.dp), RoundedCornerShape(6.dp), RoundedCornerShape(8.dp))
    MaterialTheme(scheme, typography = Type, shapes = shapes, content = content)
}
