package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val LocalReducedMotion = compositionLocalOf { false }

private val VyoraDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = StarlightText,
    primaryContainer = DeepViolet,
    onPrimaryContainer = SoftViolet,
    secondary = ElectricBlue,
    onSecondary = StarlightText,
    secondaryContainer = DeepSapphire,
    onSecondaryContainer = StarlightText,
    tertiary = CyanHighlight,
    onTertiary = MidnightVoid,
    tertiaryContainer = CosmicSurfaceHigh,
    onTertiaryContainer = SoftCyan,
    background = MidnightVoid,
    onBackground = StarlightText,
    surface = ObsidianSurface,
    onSurface = StarlightText,
    surfaceVariant = CosmicSurfaceContainer,
    onSurfaceVariant = NebulaMutedText,
    surfaceContainerLowest = MidnightVoid,
    surfaceContainerLow = CosmicSurfaceLow,
    surfaceContainer = CosmicSurfaceContainer,
    surfaceContainerHigh = CosmicSurfaceHigh,
    surfaceContainerHighest = CosmicSurfaceHighest,
    outline = GlassOutline,
    outlineVariant = GlassOutlineSubtle,
    error = CrimsonAlert,
    onError = StarlightText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
)

val VyoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VyoraTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = VyoraDarkColorScheme,
            typography = VyoraTypography,
            shapes = VyoraShapes,
            content = content
        )
    }
}
