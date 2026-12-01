package io.appfactory.shelfmind.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.Freshness

val Sage = Color(0xFF2D6A4F)
val Cream = Color(0xFFFBF8F1)
val OliveCharcoal = Color(0xFF121613)
val Terracotta = Color(0xFFC85A32)
private val Moss = Color(0xFFDCEBDD)
private val Bark = Color(0xFF1E2A22)
private val Amber = Color(0xFF9A7418)

@Immutable
private data class FreshnessSemanticPalette(val fresh: Color, val soon: Color, val urgent: Color)

private val LightFreshness =
    FreshnessSemanticPalette(
        fresh = Sage,
        soon = Color(0xFF7D5B0C),
        urgent = Color(0xFFA93F1A),
    )

private val DarkFreshness =
    FreshnessSemanticPalette(
        fresh = Color(0xFF8FD0A9),
        soon = Color(0xFFE5BF55),
        urgent = Color(0xFFF39D78),
    )

private val LocalFreshnessPalette = staticCompositionLocalOf { LightFreshness }

private val LightColors =
    lightColorScheme(
        primary = Sage,
        onPrimary = Color.White,
        primaryContainer = Moss,
        onPrimaryContainer = Color(0xFF0B2A1B),
        secondary = Amber,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF4E8C5),
        onSecondaryContainer = Color(0xFF3B2C00),
        tertiary = Terracotta,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDBCF),
        onTertiaryContainer = Color(0xFF3A0E00),
        background = Cream,
        onBackground = Bark,
        surface = Cream,
        onSurface = Bark,
        surfaceVariant = Color(0xFFEFEADC),
        onSurfaceVariant = Color(0xFF454E46),
        surfaceContainerLow = Color(0xFFF6F2E8),
        surfaceContainer = Color(0xFFF1EDE1),
        surfaceContainerHigh = Color(0xFFEBE7DA),
        outline = Color(0xFF7A857B),
        outlineVariant = Color(0xFFCFD6CC),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF8FD0A9),
        onPrimary = Color(0xFF0B2A1B),
        primaryContainer = Color(0xFF1F4A37),
        onPrimaryContainer = Color(0xFFC6EBD3),
        secondary = Color(0xFFE0B94E),
        onSecondary = Color(0xFF3B2C00),
        secondaryContainer = Color(0xFF4A3A0A),
        onSecondaryContainer = Color(0xFFF4E8C5),
        tertiary = Color(0xFFF0936D),
        onTertiary = Color(0xFF4A1500),
        tertiaryContainer = Color(0xFF7A2E10),
        onTertiaryContainer = Color(0xFFFFDBCF),
        background = OliveCharcoal,
        onBackground = Color(0xFFE3E8E2),
        surface = OliveCharcoal,
        onSurface = Color(0xFFE3E8E2),
        surfaceVariant = Color(0xFF2A302B),
        onSurfaceVariant = Color(0xFFBFC8BF),
        surfaceContainerLow = Color(0xFF181D19),
        surfaceContainer = Color(0xFF1C221E),
        surfaceContainerHigh = Color(0xFF242B26),
        outline = Color(0xFF8A958B),
        outlineVariant = Color(0xFF3B443D),
    )

private val Newsreader =
    FontFamily(
        Font(R.font.newsreader_regular, FontWeight.Normal),
        Font(R.font.newsreader_semibold, FontWeight.SemiBold),
        Font(R.font.newsreader_semibold, FontWeight.Bold),
        Font(R.font.newsreader_italic, FontWeight.Normal, FontStyle.Italic),
    )

private val Atkinson =
    FontFamily(
        Font(R.font.atkinson_hyperlegible_regular, FontWeight.Normal),
        Font(R.font.atkinson_hyperlegible_regular, FontWeight.Medium),
        Font(R.font.atkinson_hyperlegible_bold, FontWeight.SemiBold),
        Font(R.font.atkinson_hyperlegible_bold, FontWeight.Bold),
    )

private fun display(size: Int, line: Int) = TextStyle(
    fontFamily = Newsreader,
    fontWeight = FontWeight.SemiBold,
    fontSize = size.sp,
    lineHeight = line.sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Atkinson,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

private val ShelfTypography =
    Typography(
        displayLarge = display(52, 60),
        displayMedium = display(42, 50),
        displaySmall = display(34, 42),
        headlineLarge = display(30, 38),
        headlineMedium = display(26, 34),
        headlineSmall = display(22, 30),
        titleLarge = display(20, 28),
        titleMedium = body(17, 24, FontWeight.Bold),
        titleSmall = body(15, 22, FontWeight.Bold),
        bodyLarge = body(17, 26),
        bodyMedium = body(15, 22),
        bodySmall = body(13, 18),
        labelLarge = body(15, 20, FontWeight.Bold),
        labelMedium = body(13, 18, FontWeight.Bold),
        labelSmall = body(12, 16, FontWeight.Medium),
    )

private val ShelfShapes =
    Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(50),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

val Typography.hintItalic: TextStyle
    get() =
        TextStyle(
            fontFamily = Newsreader,
            fontStyle = FontStyle.Italic,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

/** Fixed high-contrast Organic Calm semantic freshness tones independent of dynamic color. */
@Composable
fun freshnessColor(freshness: Freshness): Color {
    val palette = LocalFreshnessPalette.current
    return when (freshness) {
        Freshness.FRESH -> palette.fresh
        Freshness.SOON -> palette.soon
        Freshness.URGENT, Freshness.EXPIRED -> palette.urgent
    }
}

val LocalHapticsEnabled = staticCompositionLocalOf { true }

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    haptics: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColors
            else -> LightColors
        }
    val freshnessPalette = if (darkTheme) DarkFreshness else LightFreshness
    CompositionLocalProvider(
        LocalHapticsEnabled provides haptics,
        LocalFreshnessPalette provides freshnessPalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ShelfTypography,
            shapes = ShelfShapes,
            content = content,
        )
    }
}
