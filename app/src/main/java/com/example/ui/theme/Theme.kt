package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.DarkModeSetting
import com.example.data.model.ThemePreset

private val OceanicDarkScheme = darkColorScheme(
    primary = OceanCyan,
    onPrimary = Color(0xFF002026),
    primaryContainer = Color(0xFF003B47),
    onPrimaryContainer = Color(0xFFB3F4FF),
    secondary = OceanMint,
    onSecondary = Color(0xFF002117),
    secondaryContainer = Color(0xFF004030),
    onSecondaryContainer = Color(0xFFA8FFE0),
    tertiary = Color(0xFF70B5FF),
    background = OceanDeepBg,
    onBackground = Color(0xFFE8F1FC),
    surface = OceanSurface,
    onSurface = Color(0xFFE8F1FC),
    surfaceVariant = OceanSurfaceVariant,
    onSurfaceVariant = Color(0xFF9FB4D1),
    outline = Color(0xFF28426B),
    error = AlertRed
)

private val OceanicLightScheme = lightColorScheme(
    primary = OceanCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F4FB),
    onPrimaryContainer = Color(0xFF002026),
    secondary = Color(0xFF007A5B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8F7E8),
    onSecondaryContainer = Color(0xFF002117),
    background = OceanLightBg,
    onBackground = Color(0xFF0B1628),
    surface = OceanLightSurface,
    onSurface = Color(0xFF0B1628),
    surfaceVariant = OceanLightSurfaceVar,
    onSurfaceVariant = Color(0xFF475C77),
    outline = Color(0xFFBCCEE3),
    error = Color(0xFFBA1A1A)
)

private val ObsidianDarkScheme = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = Color(0xFF002415),
    primaryContainer = Color(0xFF00452B),
    onPrimaryContainer = Color(0xFFAEFFD9),
    secondary = OceanCyan,
    onSecondary = Color(0xFF002026),
    background = ObsidianBg,
    onBackground = Color(0xFFF0F4F8),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF0F4F8),
    surfaceVariant = ObsidianSurfaceVar,
    onSurfaceVariant = Color(0xFF9BA7B8),
    outline = Color(0xFF283244),
    error = AlertRed
)

private val ObsidianLightScheme = lightColorScheme(
    primary = ObsidianPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F9E2),
    onPrimaryContainer = Color(0xFF002415),
    secondary = OceanCyanDark,
    background = Color(0xFFF5F8F6),
    onBackground = Color(0xFF0E1512),
    surface = Color.White,
    onSurface = Color(0xFF0E1512),
    surfaceVariant = Color(0xFFE3ECE7),
    onSurfaceVariant = Color(0xFF46554E),
    outline = Color(0xFFB8C9C0)
)

private val SolarisDarkScheme = darkColorScheme(
    primary = SolarisPrimary,
    onPrimary = Color(0xFF281800),
    primaryContainer = Color(0xFF4E3000),
    onPrimaryContainer = Color(0xFFFFDFB0),
    secondary = SolarisSecondary,
    onSecondary = Color(0xFF2E0B00),
    background = SolarisBg,
    onBackground = Color(0xFFF7EFE4),
    surface = SolarisSurface,
    onSurface = Color(0xFFF7EFE4),
    surfaceVariant = SolarisSurfaceVar,
    onSurfaceVariant = Color(0xFFC6B7A4),
    outline = Color(0xFF4B3D2C),
    error = AlertRed
)

private val SolarisLightScheme = lightColorScheme(
    primary = SolarisPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5BE),
    onPrimaryContainer = Color(0xFF281800),
    secondary = Color(0xFFC44225),
    background = SolarisLightBg,
    onBackground = Color(0xFF1F1810),
    surface = Color.White,
    onSurface = Color(0xFF1F1810),
    surfaceVariant = Color(0xFFF0E4D4),
    onSurfaceVariant = Color(0xFF5D5143),
    outline = Color(0xFFD6C5B1)
)

private val CyberDarkScheme = darkColorScheme(
    primary = CyberPrimary,
    onPrimary = Color(0xFF180A44),
    primaryContainer = Color(0xFF341E80),
    onPrimaryContainer = Color(0xFFE4DCFF),
    secondary = CyberSecondary,
    onSecondary = Color(0xFF002026),
    background = CyberBg,
    onBackground = Color(0xFFEEEBFF),
    surface = CyberSurface,
    onSurface = Color(0xFFEEEBFF),
    surfaceVariant = CyberSurfaceVar,
    onSurfaceVariant = Color(0xFFB2A8D6),
    outline = Color(0xFF382E63),
    error = AlertRed
)

private val CyberLightScheme = lightColorScheme(
    primary = CyberPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6DEFF),
    onPrimaryContainer = Color(0xFF180A44),
    secondary = OceanCyanDark,
    background = CyberLightBg,
    onBackground = Color(0xFF151029),
    surface = Color.White,
    onSurface = Color(0xFF151029),
    surfaceVariant = Color(0xFFE7E2FA),
    onSurfaceVariant = Color(0xFF4E466D),
    outline = Color(0xFFC5BDE3)
)

val FreeFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FreeFlowTheme(
    themePreset: ThemePreset = ThemePreset.OCEANIC_TEAL,
    darkModeSetting: DarkModeSetting = DarkModeSetting.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModeSetting) {
        DarkModeSetting.SYSTEM -> isSystemInDarkTheme()
        DarkModeSetting.DARK -> true
        DarkModeSetting.LIGHT -> false
    }

    val context = LocalContext.current
    val colorScheme: ColorScheme = when (themePreset) {
        ThemePreset.SYSTEM_DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) OceanicDarkScheme else OceanicLightScheme
            }
        }
        ThemePreset.OCEANIC_TEAL -> if (isDark) OceanicDarkScheme else OceanicLightScheme
        ThemePreset.MIDNIGHT_OBSIDIAN -> if (isDark) ObsidianDarkScheme else ObsidianLightScheme
        ThemePreset.SOLARIS_AMBER -> if (isDark) SolarisDarkScheme else SolarisLightScheme
        ThemePreset.CYBER_VIOLET -> if (isDark) CyberDarkScheme else CyberLightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FreeFlowTypography,
        shapes = FreeFlowShapes,
        content = content
    )
}
