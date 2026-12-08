package com.devsorg.pdftoolkit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Built-in color palettes for PDF-616.
 * Every palette defines full surfaceContainer* roles so no default M3 blue/purple leaks through.
 */
enum class AppThemePalette(
    val label: String,
    val primaryPreview: Color,
    val secondaryPreview: Color,
    val tertiaryPreview: Color
) {
    GREEN(
        label = "Emerald Green",
        primaryPreview = Color(0xFF1B6D3A),
        secondaryPreview = Color(0xFFA3F5B5),
        tertiaryPreview = Color(0xFF4C662B)
    ),
    MINT_SAGE(
        label = "Mint Sage",
        primaryPreview = Color(0xFF2E6B58),
        secondaryPreview = Color(0xFFB3F1D8),
        tertiaryPreview = Color(0xFF476474)
    ),
    DEEP_FOREST(
        label = "Deep Forest",
        primaryPreview = Color(0xFF3B691E),
        secondaryPreview = Color(0xFFBCEE96),
        tertiaryPreview = Color(0xFF2B6859)
    ),
    SPIDER_BLUE(
        label = "Spider Blue",
        primaryPreview = Color(0xFFB3261E),
        secondaryPreview = Color(0xFF2D5DA7),
        tertiaryPreview = Color(0xFFFFDAD6)
    ),
    CRIMSON_GOLD(
        label = "Crimson Gold",
        primaryPreview = Color(0xFFAA1E1E),
        secondaryPreview = Color(0xFFE0A100),
        tertiaryPreview = Color(0xFF00677F)
    ),
    RUBY_ROSE(
        label = "Ruby Rose",
        primaryPreview = Color(0xFFA9264B),
        secondaryPreview = Color(0xFFFFD9E0),
        tertiaryPreview = Color(0xFF7B5733)
    ),
    COBALT_SHIELD(
        label = "Cobalt Shield",
        primaryPreview = Color(0xFF1A4E9C),
        secondaryPreview = Color(0xFFB72727),
        tertiaryPreview = Color(0xFFD8E3F8)
    ),
    SKY_AZURE(
        label = "Sky Azure",
        primaryPreview = Color(0xFF0061A4),
        secondaryPreview = Color(0xFFD1E4FF),
        tertiaryPreview = Color(0xFF4A5C92)
    ),
    OCEAN_TEAL(
        label = "Ocean Teal",
        primaryPreview = Color(0xFF006874),
        secondaryPreview = Color(0xFF9EEFFD),
        tertiaryPreview = Color(0xFF3E6657)
    ),
    ROYAL_VIOLET(
        label = "Royal Violet",
        primaryPreview = Color(0xFF6750A4),
        secondaryPreview = Color(0xFFEADDFF),
        tertiaryPreview = Color(0xFF7D5260)
    ),
    BAT_NOIR(
        label = "Bat Noir",
        primaryPreview = Color(0xFF2B2D30),
        secondaryPreview = Color(0xFFE6C245),
        tertiaryPreview = Color(0xFF535960)
    ),
    NOIR(
        label = "Noir",
        primaryPreview = Color(0xFF3A3D40),
        secondaryPreview = Color(0xFFC8CCD0),
        tertiaryPreview = Color(0xFF6B6F73)
    )
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

// ---------------------------------------------------------------------------
// 1. Emerald Green (Default)
// ---------------------------------------------------------------------------
val GreenLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1B6D3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA3F5B5),
    onPrimaryContainer = Color(0xFF00210C),
    secondary = Color(0xFF4B6350),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE9D0),
    onSecondaryContainer = Color(0xFF082010),
    tertiary = Color(0xFF4C662B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCDEDA3),
    onTertiaryContainer = Color(0xFF102000),
    background = Color(0xFFF5FBF3),
    onBackground = Color(0xFF171D18),
    surface = Color(0xFFF5FBF3),
    onSurface = Color(0xFF171D18),
    surfaceVariant = Color(0xFFDCE5DB),
    onSurfaceVariant = Color(0xFF404942),
    surfaceTint = Color(0xFF1B6D3A),
    inverseSurface = Color(0xFF2C322C),
    inverseOnSurface = Color(0xFFECF2EA),
    inversePrimary = Color(0xFF88D89B),
    outline = Color(0xFF707971),
    outlineVariant = Color(0xFFC0C9BF),
    surfaceDim = Color(0xFFD6DCD4),
    surfaceBright = Color(0xFFF5FBF3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5ED),
    surfaceContainer = Color(0xFFE9EFE7),
    surfaceContainerHigh = Color(0xFFE4EAE2),
    surfaceContainerHighest = Color(0xFFDEE4DC)
)

val GreenDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF88D89B),
    onPrimary = Color(0xFF003919),
    primaryContainer = Color(0xFF005327),
    onPrimaryContainer = Color(0xFFA3F5B5),
    secondary = Color(0xFFB2CCB5),
    onSecondary = Color(0xFF1E3524),
    secondaryContainer = Color(0xFF344C39),
    onSecondaryContainer = Color(0xFFCDE9D0),
    tertiary = Color(0xFFB1D18A),
    onTertiary = Color(0xFF1F3701),
    tertiaryContainer = Color(0xFF354E16),
    onTertiaryContainer = Color(0xFFCDEDA3),
    background = Color(0xFF0F1510),
    onBackground = Color(0xFFDEE4DC),
    surface = Color(0xFF0F1510),
    onSurface = Color(0xFFDEE4DC),
    surfaceVariant = Color(0xFF404942),
    onSurfaceVariant = Color(0xFFC0C9BF),
    surfaceTint = Color(0xFF88D89B),
    inverseSurface = Color(0xFFDEE4DC),
    inverseOnSurface = Color(0xFF2C322C),
    inversePrimary = Color(0xFF1B6D3A),
    outline = Color(0xFF8A938A),
    outlineVariant = Color(0xFF404942),
    surfaceDim = Color(0xFF0F1510),
    surfaceBright = Color(0xFF353B35),
    surfaceContainerLowest = Color(0xFF0A100B),
    surfaceContainerLow = Color(0xFF171D18),
    surfaceContainer = Color(0xFF1B211C),
    surfaceContainerHigh = Color(0xFF252C26),
    surfaceContainerHighest = Color(0xFF303630)
)

// ---------------------------------------------------------------------------
// 2. Spider-Man (Classic Red & Web Blue)
// ---------------------------------------------------------------------------
val Spider616LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFB3261E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF2D5DA7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E2FF),
    onSecondaryContainer = Color(0xFF001B3F),
    tertiary = Color(0xFF775652),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD6),
    onTertiaryContainer = Color(0xFF2C1512),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF231918),
    surface = Color(0xFFFFF8F7),
    onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5DDDA),
    onSurfaceVariant = Color(0xFF534341),
    surfaceTint = Color(0xFFB3261E),
    outline = Color(0xFF857370),
    outlineVariant = Color(0xFFD8C2BF),
    surfaceDim = Color(0xFFE8D6D4),
    surfaceBright = Color(0xFFFFF8F7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0EE),
    surfaceContainer = Color(0xFFFCEAE7),
    surfaceContainerHigh = Color(0xFFF6E4E2),
    surfaceContainerHighest = Color(0xFFF0DEDC)
)

val Spider616DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFACC7FF),
    onSecondary = Color(0xFF002F67),
    secondaryContainer = Color(0xFF06458E),
    onSecondaryContainer = Color(0xFFD7E2FF),
    tertiary = Color(0xFFE7BDB8),
    onTertiary = Color(0xFF442926),
    tertiaryContainer = Color(0xFF5D3F3B),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A1110),
    onBackground = Color(0xFFF0DEDC),
    surface = Color(0xFF1A1110),
    onSurface = Color(0xFFF0DEDC),
    surfaceVariant = Color(0xFF534341),
    onSurfaceVariant = Color(0xFFD8C2BF),
    surfaceTint = Color(0xFFFFB4AB),
    outline = Color(0xFFA08C8A),
    outlineVariant = Color(0xFF534341),
    surfaceDim = Color(0xFF1A1110),
    surfaceBright = Color(0xFF423735),
    surfaceContainerLowest = Color(0xFF140C0B),
    surfaceContainerLow = Color(0xFF231918),
    surfaceContainer = Color(0xFF271D1C),
    surfaceContainerHigh = Color(0xFF322826),
    surfaceContainerHighest = Color(0xFF3D3231)
)

// ---------------------------------------------------------------------------
// 3. Iron Man (Crimson Armor, Gold & Arc Reactor Cyan)
// ---------------------------------------------------------------------------
val IronManLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFAA1E1E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD5),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF8C5E00),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDFA0),
    onSecondaryContainer = Color(0xFF2D1C00),
    tertiary = Color(0xFF00677F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB5EBFF),
    onTertiaryContainer = Color(0xFF001F28),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF241917),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF241917),
    surfaceVariant = Color(0xFFF5DDD8),
    onSurfaceVariant = Color(0xFF534340),
    surfaceTint = Color(0xFFAA1E1E),
    outline = Color(0xFF85736F),
    outlineVariant = Color(0xFFD8C2BD),
    surfaceDim = Color(0xFFE9D6D2),
    surfaceBright = Color(0xFFFFF8F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0ED),
    surfaceContainer = Color(0xFFFCEAE6),
    surfaceContainerHigh = Color(0xFFF6E4E0),
    surfaceContainerHighest = Color(0xFFF0DEDA)
)

val IronManDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF680005),
    primaryContainer = Color(0xFF8B0E11),
    onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFFFC14D),
    onSecondary = Color(0xFF4A3000),
    secondaryContainer = Color(0xFF6B4600),
    onSecondaryContainer = Color(0xFFFFDFA0),
    tertiary = Color(0xFF83D2EC),
    onTertiary = Color(0xFF003543),
    tertiaryContainer = Color(0xFF004E60),
    onTertiaryContainer = Color(0xFFB5EBFF),
    background = Color(0xFF1B1110),
    onBackground = Color(0xFFF0DEDA),
    surface = Color(0xFF1B1110),
    onSurface = Color(0xFFF0DEDA),
    surfaceVariant = Color(0xFF534340),
    onSurfaceVariant = Color(0xFFD8C2BD),
    surfaceTint = Color(0xFFFFB4A9),
    outline = Color(0xFFA08C88),
    outlineVariant = Color(0xFF534340),
    surfaceDim = Color(0xFF1B1110),
    surfaceBright = Color(0xFF423735),
    surfaceContainerLowest = Color(0xFF150C0B),
    surfaceContainerLow = Color(0xFF241917),
    surfaceContainer = Color(0xFF281D1B),
    surfaceContainerHigh = Color(0xFF332825),
    surfaceContainerHighest = Color(0xFF3E3230)
)

// ---------------------------------------------------------------------------
// 4. Captain America (Cobalt Blue, Vibranium Shield Red & Silver)
// ---------------------------------------------------------------------------
val CaptainAmericaLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1A4E9C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E2FF),
    onPrimaryContainer = Color(0xFF001944),
    secondary = Color(0xFFB72727),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF410003),
    tertiary = Color(0xFF545F71),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8E3F8),
    onTertiaryContainer = Color(0xFF111C2B),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C22),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C22),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF44474F),
    surfaceTint = Color(0xFF1A4E9C),
    outline = Color(0xFF747780),
    outlineVariant = Color(0xFFC4C6D0),
    surfaceDim = Color(0xFFD8DAE2),
    surfaceBright = Color(0xFFF8F9FF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3FA),
    surfaceContainer = Color(0xFFECEEF5),
    surfaceContainerHigh = Color(0xFFE6E8EF),
    surfaceContainerHighest = Color(0xFFE1E2E9)
)

val CaptainAmericaDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFACC7FF),
    onPrimary = Color(0xFF002D6C),
    primaryContainer = Color(0xFF004397),
    onPrimaryContainer = Color(0xFFD7E2FF),
    secondary = Color(0xFFFFB4AC),
    onSecondary = Color(0xFF690007),
    secondaryContainer = Color(0xFF930B11),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFFBCC7DC),
    onTertiary = Color(0xFF263141),
    tertiaryContainer = Color(0xFF3C4758),
    onTertiaryContainer = Color(0xFFD8E3F8),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE1E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE1E2E9),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC4C6D0),
    surfaceTint = Color(0xFFACC7FF),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474F),
    surfaceDim = Color(0xFF111318),
    surfaceBright = Color(0xFF37393F),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1D2026),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B)
)

// ---------------------------------------------------------------------------
// 5. Batman (Gotham Charcoal & Bat-Signal Gold)
// ---------------------------------------------------------------------------
val BatmanLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2B2D30),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE082),
    onPrimaryContainer = Color(0xFF241A00),
    secondary = Color(0xFF7B6100),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE590),
    onSecondaryContainer = Color(0xFF271D00),
    tertiary = Color(0xFF535960),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE1E7),
    onTertiaryContainer = Color(0xFF16191D),
    background = Color(0xFFF8F8F9),
    onBackground = Color(0xFF1A1B1D),
    surface = Color(0xFFF8F8F9),
    onSurface = Color(0xFF1A1B1D),
    surfaceVariant = Color(0xFFE2E2E6),
    onSurfaceVariant = Color(0xFF45464A),
    surfaceTint = Color(0xFF2B2D30),
    outline = Color(0xFF76777B),
    outlineVariant = Color(0xFFC6C6CA),
    surfaceDim = Color(0xFFD9D9DD),
    surfaceBright = Color(0xFFF8F8F9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F4),
    surfaceContainer = Color(0xFFECECEF),
    surfaceContainerHigh = Color(0xFFE7E7EA),
    surfaceContainerHighest = Color(0xFFE1E1E5)
)

val BatmanDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFE6C245),
    onPrimary = Color(0xFF3B2E00),
    primaryContainer = Color(0xFF544300),
    onPrimaryContainer = Color(0xFFFFE082),
    secondary = Color(0xFFD2D5DA),
    onSecondary = Color(0xFF242629),
    secondaryContainer = Color(0xFF3A3D42),
    onSecondaryContainer = Color(0xFFE6E8EC),
    tertiary = Color(0xFFB3B9C0),
    onTertiary = Color(0xFF22262A),
    tertiaryContainer = Color(0xFF383C41),
    onTertiaryContainer = Color(0xFFDCE1E7),
    background = Color(0xFF0E0F11),
    onBackground = Color(0xFFE2E3E6),
    surface = Color(0xFF0E0F11),
    onSurface = Color(0xFFE2E3E6),
    surfaceVariant = Color(0xFF3D3F43),
    onSurfaceVariant = Color(0xFFC2C4C8),
    surfaceTint = Color(0xFFE6C245),
    outline = Color(0xFF8C8E92),
    outlineVariant = Color(0xFF3D3F43),
    surfaceDim = Color(0xFF0E0F11),
    surfaceBright = Color(0xFF34363A),
    surfaceContainerLowest = Color(0xFF090A0C),
    surfaceContainerLow = Color(0xFF16181B),
    surfaceContainer = Color(0xFF1B1D20),
    surfaceContainerHigh = Color(0xFF26282B),
    surfaceContainerHighest = Color(0xFF313337)
)

// ---------------------------------------------------------------------------
// 6. Spider-Noir (Monochrome)
// ---------------------------------------------------------------------------
val NoirLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF3A3D40),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE0E5),
    onPrimaryContainer = Color(0xFF16181A),
    secondary = Color(0xFF5B5F63),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E3E8),
    onSecondaryContainer = Color(0xFF181C1F),
    tertiary = Color(0xFF6B6F73),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE6E8EC),
    onTertiaryContainer = Color(0xFF202225),
    background = Color(0xFFF9F9FA),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFF9F9FA),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE2E4E7),
    onSurfaceVariant = Color(0xFF45474A),
    surfaceTint = Color(0xFF3A3D40),
    outline = Color(0xFF75787B),
    outlineVariant = Color(0xFFC5C7CA),
    surfaceDim = Color(0xFFDADCDF),
    surfaceBright = Color(0xFFF9F9FA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4F6),
    surfaceContainer = Color(0xFFEDEFF1),
    surfaceContainerHigh = Color(0xFFE7E9EC),
    surfaceContainerHighest = Color(0xFFE1E3E6)
)

val NoirDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFC8CCD0),
    onPrimary = Color(0xFF232629),
    primaryContainer = Color(0xFF3B3F42),
    onPrimaryContainer = Color(0xFFE4E7EB),
    secondary = Color(0xFFBDC1C6),
    onSecondary = Color(0xFF292C2F),
    secondaryContainer = Color(0xFF404347),
    onSecondaryContainer = Color(0xFFDFE2E6),
    tertiary = Color(0xFFAAB0B6),
    onTertiary = Color(0xFF25282B),
    tertiaryContainer = Color(0xFF3B3F43),
    onTertiaryContainer = Color(0xFFD6DAE0),
    background = Color(0xFF121314),
    onBackground = Color(0xFFE3E5E7),
    surface = Color(0xFF121314),
    onSurface = Color(0xFFE3E5E7),
    surfaceVariant = Color(0xFF44474A),
    onSurfaceVariant = Color(0xFFC4C7CA),
    surfaceTint = Color(0xFFC8CCD0),
    outline = Color(0xFF8E9194),
    outlineVariant = Color(0xFF44474A),
    surfaceDim = Color(0xFF121314),
    surfaceBright = Color(0xFF383A3D),
    surfaceContainerLowest = Color(0xFF0D0E0F),
    surfaceContainerLow = Color(0xFF1A1C1E),
    surfaceContainer = Color(0xFF1E2022),
    surfaceContainerHigh = Color(0xFF292B2D),
    surfaceContainerHighest = Color(0xFF343638)
)

// ---------------------------------------------------------------------------
// Helper for clean, complete shade palettes (zero baseline color leaks)
// ---------------------------------------------------------------------------
private fun shadeLightColorScheme(
    primary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color,
    surfaceTintBase: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = Color.White,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = Color(0xFFFAFBFB).copy(
        red = (0.97f + surfaceTintBase.red * 0.02f).coerceIn(0f, 1f),
        green = (0.97f + surfaceTintBase.green * 0.02f).coerceIn(0f, 1f),
        blue = (0.97f + surfaceTintBase.blue * 0.02f).coerceIn(0f, 1f)
    ),
    onBackground = Color(0xFF191C1D),
    surface = Color(0xFFFAFBFB).copy(
        red = (0.97f + surfaceTintBase.red * 0.02f).coerceIn(0f, 1f),
        green = (0.97f + surfaceTintBase.green * 0.02f).coerceIn(0f, 1f),
        blue = (0.97f + surfaceTintBase.blue * 0.02f).coerceIn(0f, 1f)
    ),
    onSurface = Color(0xFF191C1D),
    surfaceVariant = Color(0xFFE0E3E5),
    onSurfaceVariant = Color(0xFF434749),
    surfaceTint = primary,
    outline = Color(0xFF73777A),
    outlineVariant = Color(0xFFC3C7CA),
    surfaceDim = Color(0xFFD8DADC),
    surfaceBright = Color(0xFFFAFBFB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F5F6),
    surfaceContainer = Color(0xFFEDEFF0),
    surfaceContainerHigh = Color(0xFFE7E9EB),
    surfaceContainerHighest = Color(0xFFE1E3E5)
)

private fun shadeDarkColorScheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    onTertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = Color(0xFF111314),
    onBackground = Color(0xFFE2E4E6),
    surface = Color(0xFF111314),
    onSurface = Color(0xFFE2E4E6),
    surfaceVariant = Color(0xFF424648),
    onSurfaceVariant = Color(0xFFC2C6C9),
    surfaceTint = primary,
    outline = Color(0xFF8C9093),
    outlineVariant = Color(0xFF424648),
    surfaceDim = Color(0xFF111314),
    surfaceBright = Color(0xFF373A3C),
    surfaceContainerLowest = Color(0xFF0C0E0F),
    surfaceContainerLow = Color(0xFF191C1D),
    surfaceContainer = Color(0xFF1D2022),
    surfaceContainerHigh = Color(0xFF282B2D),
    surfaceContainerHighest = Color(0xFF333638)
)

// 7. Mint Sage
val MintSageLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFF2E6B58),
    primaryContainer = Color(0xFFB3F1D8),
    onPrimaryContainer = Color(0xFF002117),
    secondary = Color(0xFF4B6359),
    secondaryContainer = Color(0xFFCDE9DC),
    onSecondaryContainer = Color(0xFF072018),
    tertiary = Color(0xFF476474),
    tertiaryContainer = Color(0xFFCBE7F9),
    onTertiaryContainer = Color(0xFF021F2E),
    surfaceTintBase = Color(0xFF2E6B58)
)

val MintSageDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFF97D5BD),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF11513F),
    onPrimaryContainer = Color(0xFFB3F1D8),
    secondary = Color(0xFFB2CCC0),
    onSecondary = Color(0xFF1D352C),
    secondaryContainer = Color(0xFF344C42),
    onSecondaryContainer = Color(0xFFCDE9DC),
    tertiary = Color(0xFFAFCCDE),
    onTertiary = Color(0xFF173443),
    tertiaryContainer = Color(0xFF2F4B5B),
    onTertiaryContainer = Color(0xFFCBE7F9)
)

// 8. Deep Forest
val DeepForestLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFF3B691E),
    primaryContainer = Color(0xFFBCEE96),
    onPrimaryContainer = Color(0xFF0C2000),
    secondary = Color(0xFF55624C),
    secondaryContainer = Color(0xFFD8E7CB),
    onSecondaryContainer = Color(0xFF131F0D),
    tertiary = Color(0xFF2B6859),
    tertiaryContainer = Color(0xFFAFEFDC),
    onTertiaryContainer = Color(0xFF002019),
    surfaceTintBase = Color(0xFF3B691E)
)

val DeepForestDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFFA1D17C),
    onPrimary = Color(0xFF183800),
    primaryContainer = Color(0xFF265006),
    onPrimaryContainer = Color(0xFFBCEE96),
    secondary = Color(0xFFBCCBB0),
    onSecondary = Color(0xFF273420),
    secondaryContainer = Color(0xFF3E4A35),
    onSecondaryContainer = Color(0xFFD8E7CB),
    tertiary = Color(0xFF94D3C0),
    onTertiary = Color(0xFF00382D),
    tertiaryContainer = Color(0xFF0E5042),
    onTertiaryContainer = Color(0xFFAFEFDC)
)

// 9. Ruby Rose
val RubyRoseLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFFA9264B),
    primaryContainer = Color(0xFFFFD9E0),
    onPrimaryContainer = Color(0xFF3F0016),
    secondary = Color(0xFF75565C),
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2B151A),
    tertiary = Color(0xFF7B5733),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2D1600),
    surfaceTintBase = Color(0xFFA9264B)
)

val RubyRoseDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFFFFB2C0),
    onPrimary = Color(0xFF660027),
    primaryContainer = Color(0xFF8A0E36),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Color(0xFFE4BDC3),
    onSecondary = Color(0xFF43292E),
    secondaryContainer = Color(0xFF5B3F45),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFEDBE91),
    onTertiary = Color(0xFF472A09),
    tertiaryContainer = Color(0xFF61401E),
    onTertiaryContainer = Color(0xFFFFDCBE)
)

// 10. Sky Azure
val SkyAzureLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFF0061A4),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF4A5C92),
    tertiaryContainer = Color(0xFFDCE1FF),
    onTertiaryContainer = Color(0xFF00174B),
    surfaceTintBase = Color(0xFF0061A4)
)

val SkyAzureDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFF9ECAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFB4C4FF),
    onTertiary = Color(0xFF1A2D60),
    tertiaryContainer = Color(0xFF324478),
    onTertiaryContainer = Color(0xFFDCE1FF)
)

// 11. Ocean Teal
val OceanTealLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFF006874),
    primaryContainer = Color(0xFF9EEFFD),
    onPrimaryContainer = Color(0xFF001F24),
    secondary = Color(0xFF4A6267),
    secondaryContainer = Color(0xFFCDE7EC),
    onSecondaryContainer = Color(0xFF051F23),
    tertiary = Color(0xFF3E6657),
    tertiaryContainer = Color(0xFFC1ECD9),
    onTertiaryContainer = Color(0xFF002117),
    surfaceTintBase = Color(0xFF006874)
)

val OceanTealDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFF82D3E0),
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFF9EEFFD),
    secondary = Color(0xFFB1CBD0),
    onSecondary = Color(0xFF1C3438),
    secondaryContainer = Color(0xFF334B4F),
    onSecondaryContainer = Color(0xFFCDE7EC),
    tertiary = Color(0xFFA5D0BD),
    onTertiary = Color(0xFF0B372A),
    tertiaryContainer = Color(0xFF264E40),
    onTertiaryContainer = Color(0xFFC1ECD9)
)

// 12. Royal Violet
val RoyalVioletLightColorScheme = shadeLightColorScheme(
    primary = Color(0xFF6750A4),
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = Color(0xFF7D5260),
    tertiaryContainer = Color(0xFFFFD8E4),
    onTertiaryContainer = Color(0xFF31111D),
    surfaceTintBase = Color(0xFF6750A4)
)

val RoyalVioletDarkColorScheme = shadeDarkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4)
)
