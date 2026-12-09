package com.suzhang.app.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.suzhang.app.data.preferences.AppFontScale
import com.suzhang.app.data.preferences.AppFontStyle

private val WeReadLightColorScheme = lightColorScheme(
    primary = WeReadBlue,
    onPrimary = Color.White,
    primaryContainer = WeReadBlueSoft,
    onPrimaryContainer = WeReadBlue,
    secondary = WeReadTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = WeReadSurfaceGray,
    onSecondaryContainer = WeReadTextPrimary,
    background = WeReadBackground,
    onBackground = WeReadTextPrimary,
    surface = WeReadCard,
    onSurface = WeReadTextPrimary,
    surfaceVariant = WeReadSurfaceGray,
    onSurfaceVariant = WeReadTextSecondary,
    outline = WeReadDivider,
    outlineVariant = WeReadDivider,
    error = WeReadDangerRed
)

val LocalCurrencySymbol = compositionLocalOf { "¥" }
val LocalHapticEnabled = compositionLocalOf { true }

@Composable
fun SuZhangTheme(
    fontStyle: AppFontStyle = AppFontStyle.SANS,
    fontScale: AppFontScale = AppFontScale.STANDARD,
    currencySymbol: String = "¥",
    hapticEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = WeReadBackground.toArgb()
            window.navigationBarColor = Color.White.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    val typography = remember(fontStyle) { buildQingJiTypography(fontStyle) }
    val family = remember(fontStyle) { resolveFontFamily(fontStyle) }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * fontScale.scaleFactor
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalCurrencySymbol provides currencySymbol,
        LocalHapticEnabled provides hapticEnabled
    ) {
        MaterialTheme(
            colorScheme = WeReadLightColorScheme,
            typography = typography
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = family),
                content = content
            )
        }
    }
}
