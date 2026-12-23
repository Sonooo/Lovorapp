package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LovoraLightColorScheme = lightColorScheme(
    primary = TerracottaRose,
    onPrimary = PorcelainSurface,
    primaryContainer = PetalContainer,
    onPrimaryContainer = OnPetalContainer,
    secondary = DustySage,
    onSecondary = PorcelainSurface,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = HoneyGold,
    onTertiary = PorcelainSurface,
    tertiaryContainer = HoneyContainer,
    onTertiaryContainer = OnHoneyContainer,
    background = CreamBackground,
    onBackground = PlumEspresso,
    surface = PorcelainSurface,
    onSurface = PlumEspresso,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = WarmTaupe,
    outline = SoftRoseOutline,
    outlineVariant = SoftRoseOutlineVariant,
    error = RoseError,
    onError = PorcelainSurface
)

private val LovoraDarkColorScheme = darkColorScheme(
    primary = DarkRosePrimary,
    onPrimary = OnPetalContainer,
    primaryContainer = DarkRoseContainer,
    onPrimaryContainer = DarkInk,
    secondary = DarkSageSecondary,
    onSecondary = OnSageContainer,
    secondaryContainer = DarkSageContainer,
    onSecondaryContainer = DarkInk,
    tertiary = DarkHoneyTertiary,
    onTertiary = OnHoneyContainer,
    tertiaryContainer = DarkHoneyContainer,
    onTertiaryContainer = DarkInk,
    background = DarkCocoaBg,
    onBackground = DarkInk,
    surface = DarkCocoaSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkCocoaVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    outlineVariant = DarkCocoaVariant,
    error = RoseError,
    onError = PorcelainSurface
)

val LovoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LovoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LovoraDarkColorScheme else LovoraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LovoraTypography,
        shapes = LovoraShapes,
        content = content
    )
}
