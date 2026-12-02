package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CafeExtendedColors(
    val vegIndicator: Color,
    val nonVegIndicator: Color,
    val receiptPaper: Color,
    val receiptInk: Color,
    val heroScrimBottom: Color,
    val heroScrimMid: Color,
    val heroBadgeBg: Color,
    val heroGoldAccent: Color,
    val paidBadgeBg: Color,
    val paidBadgeText: Color,
    val unpaidBadgeBg: Color,
    val unpaidBadgeText: Color
)

val LocalCafeExtendedColors = staticCompositionLocalOf {
    CafeExtendedColors(
        vegIndicator = VegIndicatorGoldTheme,
        nonVegIndicator = NonVegIndicatorGoldTheme,
        receiptPaper = ReceiptPaperLuxury,
        receiptInk = ReceiptInkLuxury,
        heroScrimBottom = HeroScrimBottom,
        heroScrimMid = HeroScrimMid,
        heroBadgeBg = HeroBadgeBg,
        heroGoldAccent = HeroGoldAccent,
        paidBadgeBg = PaidBadgeBg,
        paidBadgeText = PaidBadgeText,
        unpaidBadgeBg = UnpaidBadgeBg,
        unpaidBadgeText = UnpaidBadgeText
    )
}

private val LuxuryBlackGoldColorScheme = darkColorScheme(
    primary = MetallicGoldPrimary,
    onPrimary = OnMetallicGold,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = OnGoldContainerDark,
    secondary = EmeraldVegSecondary,
    onSecondary = OnEmeraldSecondary,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = OnEmeraldContainerDark,
    tertiary = WarmAmberTertiary,
    onTertiary = OnWarmAmber,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = MatteBlackBg,
    onBackground = ChampagneIvoryText,
    surface = ObsidianCardSurface,
    onSurface = ChampagneIvoryText,
    surfaceVariant = DarkBronzeSurfaceVariant,
    onSurfaceVariant = MutedChampagneText,
    outline = SubtleGoldOutline,
    outlineVariant = SubtleGoldOutlineVariant,
    error = LuxuryRubyError,
    onError = OnLuxuryRuby,
    errorContainer = LuxuryRubyContainer,
    onErrorContainer = OnLuxuryRubyContainer,
    inverseSurface = InverseGoldSurface,
    inverseOnSurface = InverseOnGoldSurface
)

// Tight commercial radii for utilitarian Black & Gold POS precision
private val CafeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun JeeteshwarCafeTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = CafeExtendedColors(
        vegIndicator = VegIndicatorGoldTheme,
        nonVegIndicator = NonVegIndicatorGoldTheme,
        receiptPaper = ReceiptPaperLuxury,
        receiptInk = ReceiptInkLuxury,
        heroScrimBottom = HeroScrimBottom,
        heroScrimMid = HeroScrimMid,
        heroBadgeBg = HeroBadgeBg,
        heroGoldAccent = HeroGoldAccent,
        paidBadgeBg = PaidBadgeBg,
        paidBadgeText = PaidBadgeText,
        unpaidBadgeBg = UnpaidBadgeBg,
        unpaidBadgeText = UnpaidBadgeText
    )

    CompositionLocalProvider(LocalCafeExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = LuxuryBlackGoldColorScheme,
            typography = JeeteshwarCafeTypography,
            shapes = CafeShapes,
            content = content
        )
    }
}

object CafeTheme {
    val extended: CafeExtendedColors
        @Composable
        get() = LocalCafeExtendedColors.current
}
