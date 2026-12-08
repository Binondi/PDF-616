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
    COBALT_SHIELD(
        label = "Cobalt Shield",
        primaryPreview = Color(0xFF1A4E9C),
        secondaryPreview = Color(0xFFB72727),
        tertiaryPreview = Color(0xFFD8E3F8)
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
