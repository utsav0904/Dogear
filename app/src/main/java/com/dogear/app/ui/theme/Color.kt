package com.dogear.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.dogear.app.data.model.ColorSchemeOption

// Signature Olive Forest palette — calm borderless tonal hierarchy
val OliveDarkBg = Color(0xFF151B11)
val OliveDarkSurface = Color(0xFF1A2116)
val OliveDarkSurfaceLow = Color(0xFF1D2418)
val OliveDarkSurfaceContainer = Color(0xFF222A1D)
val OliveDarkCard = Color(0xFF262F20)
val OliveDarkCardBorder = Color(0xFF333F2B)
val OliveDarkElevated = Color(0xFF2E3827)
val OliveDarkNavPill = Color(0xFF3D4B32)
val OliveSagePrimary = Color(0xFF9DB87E)
val OliveSageOnPrimary = Color(0xFF182210)
val OliveCountBadge = Color(0xFF6A8A4B)
val OliveCountOnBadge = Color(0xFF131B0E)
val ProGreenBadge = Color(0xFF4B9B3D)
val ProGreenOnBadge = Color(0xFFFFFFFF)
val OliveTextPrimary = Color(0xFFE6EAD9)
val OliveTextSecondary = Color(0xFF9FA993)
val OliveStarGold = Color(0xFFE8BF58)

private val OliveDarkScheme = darkColorScheme(
    primary = OliveSagePrimary,
    onPrimary = OliveSageOnPrimary,
    primaryContainer = OliveCountBadge,
    onPrimaryContainer = OliveCountOnBadge,
    secondary = Color(0xFFB5C4A1),
    onSecondary = Color(0xFF222B1B),
    secondaryContainer = OliveDarkNavPill,
    onSecondaryContainer = OliveTextPrimary,
    tertiary = Color(0xFFC5B388),
    onTertiary = Color(0xFF2D2512),
    background = OliveDarkBg,
    onBackground = OliveTextPrimary,
    surface = OliveDarkSurface,
    onSurface = OliveTextPrimary,
    surfaceVariant = OliveDarkCard,
    onSurfaceVariant = OliveTextSecondary,
    surfaceContainerLowest = Color(0xFF141910),
    surfaceContainerLow = OliveDarkSurfaceLow,
    surfaceContainer = OliveDarkSurfaceContainer,
    surfaceContainerHigh = OliveDarkCard,
    surfaceContainerHighest = OliveDarkElevated,
    outline = OliveDarkCardBorder,
    outlineVariant = Color(0xFF2E3826),
    error = Color(0xFFCF7669),
    onError = Color(0xFF2A0D0A)
)

private val OliveLightScheme = lightColorScheme(
    primary = Color(0xFF4D6A32),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCAE3AC),
    onPrimaryContainer = Color(0xFF18260C),
    secondary = Color(0xFF566348),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E6C9),
    onSecondaryContainer = Color(0xFF182110),
    tertiary = Color(0xFF7D693C),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F5EE),
    onBackground = Color(0xFF1B2116),
    surface = Color(0xFFF6F8F2),
    onSurface = Color(0xFF1B2116),
    surfaceVariant = Color(0xFFE4E9DC),
    onSurfaceVariant = Color(0xFF515B48),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF0E7),
    surfaceContainer = Color(0xFFE7ECDF),
    surfaceContainerHigh = Color(0xFFE1E6D8),
    surfaceContainerHighest = Color(0xFFD8DFCD),
    outline = Color(0xFFC5CEBA),
    outlineVariant = Color(0xFFD9E0CF),
    error = Color(0xFFB33A2E),
    onError = Color(0xFFFFFFFF)
)

private val OceanDarkScheme = OliveDarkScheme.copy(
    primary = Color(0xFF88BED2),
    onPrimary = Color(0xFF0E232B),
    primaryContainer = Color(0xFF4B7D91),
    onPrimaryContainer = Color(0xFF0B191F),
    secondaryContainer = Color(0xFF2D434D),
    background = Color(0xFF11181C),
    surface = Color(0xFF151E23),
    surfaceVariant = Color(0xFF1F2B32),
    surfaceContainerLowest = Color(0xFF0D1316),
    surfaceContainerLow = Color(0xFF172126),
    surfaceContainer = Color(0xFF1B262C),
    surfaceContainerHigh = Color(0xFF212E36),
    surfaceContainerHighest = Color(0xFF283740),
    outline = Color(0xFF334550),
    outlineVariant = Color(0xFF25323B)
)

private val OceanLightScheme = OliveLightScheme.copy(
    primary = Color(0xFF356A7E),
    primaryContainer = Color(0xFFC2E3EF),
    secondaryContainer = Color(0xFFD3E4EB),
    background = Color(0xFFF1F6F8),
    surface = Color(0xFFF4F8FA),
    surfaceVariant = Color(0xFFDFE9ED),
    surfaceContainerLow = Color(0xFFE8F0F3),
    surfaceContainer = Color(0xFFE1EAEE),
    surfaceContainerHigh = Color(0xFFDAE4E9),
    surfaceContainerHighest = Color(0xFFD1DDE3),
    outline = Color(0xFFB8CAD2),
    outlineVariant = Color(0xFFCFDEE4)
)

private val TerracottaDarkScheme = OliveDarkScheme.copy(
    primary = Color(0xFFDFA387),
    onPrimary = Color(0xFF2D160B),
    primaryContainer = Color(0xFF8E5A43),
    onPrimaryContainer = Color(0xFF211008),
    secondaryContainer = Color(0xFF47332A),
    background = Color(0xFF1B1412),
    surface = Color(0xFF221916),
    surfaceVariant = Color(0xFF2D211D),
    surfaceContainerLowest = Color(0xFF150F0D),
    surfaceContainerLow = Color(0xFF241B17),
    surfaceContainer = Color(0xFF2A201B),
    surfaceContainerHigh = Color(0xFF322620),
    surfaceContainerHighest = Color(0xFF3B2D26),
    outline = Color(0xFF4B3830),
    outlineVariant = Color(0xFF372822)
)

private val TerracottaLightScheme = OliveLightScheme.copy(
    primary = Color(0xFF8C4E35),
    primaryContainer = Color(0xFFF1D4C5),
    secondaryContainer = Color(0xFFEBDBD3),
    background = Color(0xFFF8F3F1),
    surface = Color(0xFFFAF5F3),
    surfaceVariant = Color(0xFFEDE2DD),
    surfaceContainerLow = Color(0xFFF2E9E5),
    surfaceContainer = Color(0xFFEDE2DC),
    surfaceContainerHigh = Color(0xFFE7DAD4),
    surfaceContainerHighest = Color(0xFFE0D1CA),
    outline = Color(0xFFD1BCB3),
    outlineVariant = Color(0xFFE3D3CC)
)

private val LavenderDarkScheme = OliveDarkScheme.copy(
    primary = Color(0xFFC2ABE0),
    onPrimary = Color(0xFF221633),
    primaryContainer = Color(0xFF705891),
    onPrimaryContainer = Color(0xFF170E23),
    secondaryContainer = Color(0xFF3B324A),
    background = Color(0xFF15131B),
    surface = Color(0xFF1B1822),
    surfaceVariant = Color(0xFF25212F),
    surfaceContainerLowest = Color(0xFF100E15),
    surfaceContainerLow = Color(0xFF1D1A25),
    surfaceContainer = Color(0xFF231F2C),
    surfaceContainerHigh = Color(0xFF2A2535),
    surfaceContainerHighest = Color(0xFF322C3F),
    outline = Color(0xFF413950),
    outlineVariant = Color(0xFF2E2839)
)

private val LavenderLightScheme = OliveLightScheme.copy(
    primary = Color(0xFF634886),
    primaryContainer = Color(0xFFE3D6F3),
    secondaryContainer = Color(0xFFE3DCEB),
    background = Color(0xFFF5F3F8),
    surface = Color(0xFFF7F5FA),
    surfaceVariant = Color(0xFFE8E3EE),
    surfaceContainerLow = Color(0xFFEEEAF4),
    surfaceContainer = Color(0xFFE8E3EE),
    surfaceContainerHigh = Color(0xFFE1DBE9),
    surfaceContainerHighest = Color(0xFFD9D1E3),
    outline = Color(0xFFC5BBD1),
    outlineVariant = Color(0xFFDAD2E3)
)

private val AmberDarkScheme = OliveDarkScheme.copy(
    primary = Color(0xFFDEC37F),
    onPrimary = Color(0xFF2B2009),
    primaryContainer = Color(0xFF8C7338),
    onPrimaryContainer = Color(0xFF1E1605),
    secondaryContainer = Color(0xFF433B27),
    background = Color(0xFF191710),
    surface = Color(0xFF201D15),
    surfaceVariant = Color(0xFF2A261B),
    surfaceContainerLowest = Color(0xFF13110C),
    surfaceContainerLow = Color(0xFF221F16),
    surfaceContainer = Color(0xFF28241A),
    surfaceContainerHigh = Color(0xFF2F2A1F),
    surfaceContainerHighest = Color(0xFF383224),
    outline = Color(0xFF48402E),
    outlineVariant = Color(0xFF352F21)
)

private val AmberLightScheme = OliveLightScheme.copy(
    primary = Color(0xFF7B6328),
    primaryContainer = Color(0xFFEEE0B8),
    secondaryContainer = Color(0xFFE8E1CD),
    background = Color(0xFFF7F5EF),
    surface = Color(0xFFF9F7F2),
    surfaceVariant = Color(0xFFECE7D9),
    surfaceContainerLow = Color(0xFFF1EDE2),
    surfaceContainer = Color(0xFFECE7D9),
    surfaceContainerHigh = Color(0xFFE5DFCE),
    surfaceContainerHighest = Color(0xFFDED7C4),
    outline = Color(0xFFCCC3AB),
    outlineVariant = Color(0xFFDFD8C5)
)

fun colorSchemeFor(option: ColorSchemeOption, darkTheme: Boolean): ColorScheme = when (option) {
    ColorSchemeOption.OLIVE_FOREST -> if (darkTheme) OliveDarkScheme else OliveLightScheme
    ColorSchemeOption.OCEAN_SLATE -> if (darkTheme) OceanDarkScheme else OceanLightScheme
    ColorSchemeOption.TERRACOTTA -> if (darkTheme) TerracottaDarkScheme else TerracottaLightScheme
    ColorSchemeOption.LAVENDER_DUSK -> if (darkTheme) LavenderDarkScheme else LavenderLightScheme
    ColorSchemeOption.MIDNIGHT_AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
}
