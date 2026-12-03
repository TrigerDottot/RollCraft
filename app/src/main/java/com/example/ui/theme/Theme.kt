package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.model.TabletopTheme

val LocalTabletopTheme = staticCompositionLocalOf { TabletopTheme.SLATE_FELT }

@Composable
fun RollcraftTheme(
    tabletopTheme: TabletopTheme = TabletopTheme.SLATE_FELT,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = tabletopTheme.primaryAccent,
        onPrimary = Color(0xFF101318),
        primaryContainer = tabletopTheme.surfaceElevated,
        onPrimaryContainer = tabletopTheme.onSurfacePrimary,
        secondary = tabletopTheme.secondaryAccent,
        onSecondary = Color(0xFF0E131B),
        secondaryContainer = tabletopTheme.surfaceContainer,
        onSecondaryContainer = tabletopTheme.onSurfacePrimary,
        background = tabletopTheme.backgroundBase,
        onBackground = tabletopTheme.onSurfacePrimary,
        surface = tabletopTheme.backgroundBase,
        onSurface = tabletopTheme.onSurfacePrimary,
        surfaceVariant = tabletopTheme.surfaceContainer,
        onSurfaceVariant = tabletopTheme.onSurfaceMuted,
        outline = tabletopTheme.borderColor,
        outlineVariant = tabletopTheme.borderColor.copy(alpha = 0.55f),
        error = CoralDanger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalTabletopTheme provides tabletopTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RollcraftTypography,
            content = content
        )
    }
}
