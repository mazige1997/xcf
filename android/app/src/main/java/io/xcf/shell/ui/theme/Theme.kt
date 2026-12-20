package io.xcf.shell.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import io.xcf.shell.data.ThemeMode

@Composable
fun XcfTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = BrandOrange,
            secondary = BrandGreen,
            background = DarkBackground,
            surface = DarkSurface,
        )
    } else {
        lightColorScheme(
            primary = BrandOrange,
            secondary = BrandGreen,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = XcfTypography,
        content = content,
    )
}
