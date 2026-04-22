package com.autosign.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AutoSignLightColors = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF4F46E5),
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFE4E0FF),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF1B1464),
    secondary = androidx.compose.ui.graphics.Color(0xFF0F766E),
    onSecondary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFD7F6F2),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF00201D),
    tertiary = androidx.compose.ui.graphics.Color(0xFFB45309),
    onTertiary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDDB7),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF2B1700),
    background = androidx.compose.ui.graphics.Color(0xFFF6F7FB),
    onBackground = androidx.compose.ui.graphics.Color(0xFF151827),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    onSurface = androidx.compose.ui.graphics.Color(0xFF151827),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE7E8F2),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF5D6275),
    outline = androidx.compose.ui.graphics.Color(0xFFC4C7D6),
    error = androidx.compose.ui.graphics.Color(0xFFB42318),
    errorContainer = androidx.compose.ui.graphics.Color(0xFFFFE2E0),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFF410002),
)

private val AutoSignDarkColors = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFFC3BEFF),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF221B73),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF3730A3),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFE4E0FF),
    secondary = androidx.compose.ui.graphics.Color(0xFF8BDED5),
    onSecondary = androidx.compose.ui.graphics.Color(0xFF003732),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF005049),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFD7F6F2),
    tertiary = androidx.compose.ui.graphics.Color(0xFFFFB86C),
    onTertiary = androidx.compose.ui.graphics.Color(0xFF4A2800),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF693C00),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDDB7),
    background = androidx.compose.ui.graphics.Color(0xFF0F1220),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE8EAF6),
    surface = androidx.compose.ui.graphics.Color(0xFF171A2B),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE8EAF6),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF2A2F45),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFC5C8D8),
    outline = androidx.compose.ui.graphics.Color(0xFF8E93A8),
    error = androidx.compose.ui.graphics.Color(0xFFFFB4AB),
    errorContainer = androidx.compose.ui.graphics.Color(0xFF93000A),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFFFFDAD6),
)

@Composable
fun AutoSignTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AutoSignDarkColors else AutoSignLightColors,
        typography = MaterialTheme.typography,
        content = content,
    )
}
