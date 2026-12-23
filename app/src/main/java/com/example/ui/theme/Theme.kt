package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class BdLoanExtendedColors(
    val gold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val approvedBg: Color,
    val approvedFg: Color,
    val pendingBg: Color,
    val pendingFg: Color,
    val paidBg: Color,
    val paidFg: Color,
    val rejectedBg: Color,
    val rejectedFg: Color,
    val heroTint: Color,
)

private val LightExtendedColors = BdLoanExtendedColors(
    gold = GoldAccent,
    goldContainer = GoldContainer,
    onGoldContainer = OnGoldContainer,
    approvedBg = StatusApprovedBgLight,
    approvedFg = StatusApprovedFgLight,
    pendingBg = StatusPendingBgLight,
    pendingFg = StatusPendingFgLight,
    paidBg = StatusPaidBgLight,
    paidFg = StatusPaidFgLight,
    rejectedBg = StatusRejectedBgLight,
    rejectedFg = StatusRejectedFgLight,
    heroTint = EmeraldPrimaryDeep,
)

private val DarkExtendedColors = BdLoanExtendedColors(
    gold = GoldAccentDark,
    goldContainer = GoldContainerDark,
    onGoldContainer = OnGoldContainerDark,
    approvedBg = StatusApprovedBgDark,
    approvedFg = StatusApprovedFgDark,
    pendingBg = StatusPendingBgDark,
    pendingFg = StatusPendingFgDark,
    paidBg = StatusPaidBgDark,
    paidFg = StatusPaidFgDark,
    rejectedBg = StatusRejectedBgDark,
    rejectedFg = StatusRejectedFgDark,
    heroTint = EmeraldPrimaryDeep,
)

val LocalBdLoanColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = SlateTeal,
    onSecondary = Color.White,
    secondaryContainer = SlateTealContainer,
    onSecondaryContainer = OnSlateTealContainer,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = OnEmeraldPrimaryContainerDark,
    secondary = SlateTealDark,
    onSecondary = Color(0xFF0A2A22),
    secondaryContainer = SlateTealContainerDark,
    onSecondaryContainer = Color(0xFFC2ECE0),
    tertiary = GoldAccentDark,
    onTertiary = OnGoldAccentDark,
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object BdLoanTheme {
    val extendedColors: BdLoanExtendedColors
        @Composable
        get() = LocalBdLoanColors.current
}

@Composable
fun BdLoanSiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalBdLoanColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
