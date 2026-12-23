package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class MeshSemanticColors(
    val online: Color = EmeraldSignal,
    val onlineContainer: Color = EmeraldContainer,
    val onOnlineContainer: Color = OnEmeraldContainer,
    val warning: Color = AmberPulse,
    val warningContainer: Color = AmberContainer,
    val onWarningContainer: Color = OnAmberContainer,
    val borderSubtle: Color = SlateBorder,
    val surfaceDeep: Color = ObsidianVoid,
    val textMuted: Color = TextMuted
)

val LocalMeshColors = staticCompositionLocalOf { MeshSemanticColors() }

private val MeshDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = EmeraldSignal,
    onSecondary = ObsidianVoid,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = AmberPulse,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = ObsidianNavy,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianNavy,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SlateHigh,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1C2B47),
    error = CoralCritical,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = OnCoralContainer
)

private val MeshShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MeshMdmTheme(
    useBengali: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMeshColors provides MeshSemanticColors()) {
        MaterialTheme(
            colorScheme = MeshDarkColorScheme,
            typography = buildMeshTypography(useBengali),
            shapes = MeshShapes,
            content = content
        )
    }
}
