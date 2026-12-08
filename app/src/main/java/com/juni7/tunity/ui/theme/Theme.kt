package com.juni7.tunity.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Pink80,
    onPrimary = OnPink80,
    primaryContainer = PinkContainerDark,
    onPrimaryContainer = OnPinkContainerDark,
    secondary = Red80,
    onSecondary = OnRed80,
    secondaryContainer = RedContainerDark,
    onSecondaryContainer = OnRedContainerDark,
    tertiary = Red80,
    onTertiary = OnRed80,
    tertiaryContainer = RedContainerDark,
    onTertiaryContainer = OnRedContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = Pink40,
    onPrimary = OnPink40,
    primaryContainer = PinkContainerLight,
    onPrimaryContainer = OnPinkContainerLight,
    secondary = Red40,
    onSecondary = OnRed40,
    secondaryContainer = RedContainerLight,
    onSecondaryContainer = OnRedContainerLight,
    tertiary = Red40,
    onTertiary = OnRed40,
    tertiaryContainer = RedContainerLight,
    onTertiaryContainer = OnRedContainerLight
)

@Composable
fun TunityTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Set dynamicColor to false by default to use Tunity's Pink & Red brand palette
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
