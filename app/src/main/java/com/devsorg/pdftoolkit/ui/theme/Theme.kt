package com.devsorg.pdftoolkit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun resolveDarkTheme(themeMode: AppThemeMode): Boolean {
    return when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PDF616Theme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    themePalette: AppThemePalette = AppThemePalette.GREEN,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = resolveDarkTheme(themeMode)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> when (themePalette) {
            AppThemePalette.GREEN -> if (darkTheme) GreenDarkColorScheme else GreenLightColorScheme
            AppThemePalette.MINT_SAGE -> if (darkTheme) MintSageDarkColorScheme else MintSageLightColorScheme
            AppThemePalette.DEEP_FOREST -> if (darkTheme) DeepForestDarkColorScheme else DeepForestLightColorScheme
            AppThemePalette.SPIDER_BLUE -> if (darkTheme) Spider616DarkColorScheme else Spider616LightColorScheme
            AppThemePalette.CRIMSON_GOLD -> if (darkTheme) IronManDarkColorScheme else IronManLightColorScheme
            AppThemePalette.RUBY_ROSE -> if (darkTheme) RubyRoseDarkColorScheme else RubyRoseLightColorScheme
            AppThemePalette.COBALT_SHIELD -> if (darkTheme) CaptainAmericaDarkColorScheme else CaptainAmericaLightColorScheme
            AppThemePalette.SKY_AZURE -> if (darkTheme) SkyAzureDarkColorScheme else SkyAzureLightColorScheme
            AppThemePalette.OCEAN_TEAL -> if (darkTheme) OceanTealDarkColorScheme else OceanTealLightColorScheme
            AppThemePalette.ROYAL_VIOLET -> if (darkTheme) RoyalVioletDarkColorScheme else RoyalVioletLightColorScheme
            AppThemePalette.BAT_NOIR -> if (darkTheme) BatmanDarkColorScheme else BatmanLightColorScheme
            AppThemePalette.NOIR -> if (darkTheme) NoirDarkColorScheme else NoirLightColorScheme
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
        content = content
    )
}
