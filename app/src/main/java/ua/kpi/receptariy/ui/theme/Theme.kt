package ua.kpi.receptariy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkBeigeColorScheme = darkColorScheme(
    primary = WarmSandPrimary,
    onPrimary = InkOnSand,
    primaryContainer = WarmSandContainer,
    onPrimaryContainer = WarmSandLight,
    secondary = TerracottaSecondary,
    onSecondary = InkOnTerracotta,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaLight,
    tertiary = SageTertiary,
    onTertiary = InkOnSage,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = ParchmentTextPrimary,
    background = EspressoBackground,
    onBackground = ParchmentTextPrimary,
    surface = DarkBeigeSurface,
    onSurface = ParchmentTextPrimary,
    surfaceVariant = DarkBeigeSurfaceVariant,
    onSurfaceVariant = MutedBeigeText,
    surfaceContainerLowest = DarkBeigeSurfaceLowest,
    surfaceContainerLow = EspressoBackground,
    surfaceContainer = DarkBeigeSurface,
    surfaceContainerHigh = DarkBeigeSurfaceVariant,
    surfaceContainerHighest = DarkBeigeSurfaceElevated,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = WarmError,
    onError = Color.White,
    errorContainer = WarmErrorContainer,
    onErrorContainer = WarmOnErrorContainer,
    inverseSurface = LightParchmentSurface,
    inverseOnSurface = LightEspressoText,
    inversePrimary = LightSandPrimary
)

private val LightBeigeColorScheme = lightColorScheme(
    primary = LightSandPrimary,
    onPrimary = Color.White,
    primaryContainer = LightSandContainer,
    onPrimaryContainer = LightEspressoText,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    tertiary = SageTertiary,
    onTertiary = InkOnSage,
    background = LightParchmentBackground,
    onBackground = LightEspressoText,
    surface = LightParchmentSurface,
    onSurface = LightEspressoText,
    surfaceVariant = LightParchmentVariant,
    onSurfaceVariant = LightMutedText,
    outline = Color(0xFFB5A493),
    outlineVariant = Color(0xFFDFD3C5),
    error = WarmError,
    onError = Color.White
)

/** Уніфікована система заокруглень компонентів інтерфейсу. */
val ReceptariyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Коренева тема Material Design 3 у темній бежевій палітрі. */
@Composable
fun ReceptariyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkBeigeColorScheme else LightBeigeColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ReceptariyTypography,
        shapes = ReceptariyShapes,
        content = content
    )
}
