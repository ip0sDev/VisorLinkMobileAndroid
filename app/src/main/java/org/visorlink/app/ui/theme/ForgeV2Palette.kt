package org.visorlink.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/**
 * Цветовые палитры и LED-токены особых режимов (Protogen и Beast) поверх геометрии M3 Expressive.
 * В обычном режиме и при включённой маскировке не применяются (используется Material You и led = null).
 */
object ForgeV2 {

    // ── Clean Room (светлая) ──
    val CleanBackground = Color(0xFFEEEFEE)
    val CleanSurface = Color(0xFFF8F8F6)
    val CleanContainerLowest = Color(0xFFFFFFFF)
    val CleanContainerLow = Color(0xFFF5F5F4)
    val CleanContainer = Color(0xFFF1F1F0)
    val CleanContainerHigh = Color(0xFFE9EAE9)
    val CleanContainerHighest = Color(0xFFE1E2E3)
    val CleanOnSurface = Color(0xFF17181B)
    val CleanOnSurfaceVariant = Color(0xFF55585F)
    val CleanKey = Color(0xFFFF5A1F)
    val CleanGraphite = Color(0xFF26272B)
    val CleanTertiary = Color(0xFF0F7A6A)
    val CleanError = Color(0xFFC8243C)
    val CleanScreen = Color(0xFFFAFAF9)

    // ── Blackout LED (тёмная) ──
    val BlackoutBackground = Color(0xFF131418)
    val BlackoutSurface = Color(0xFF1A1B1F)
    val BlackoutContainerLowest = Color(0xFF0A0A0C)
    val BlackoutContainerLow = Color(0xFF1D1E22)
    val BlackoutContainer = Color(0xFF222327)
    val BlackoutContainerHigh = Color(0xFF2A2B30)
    val BlackoutContainerHighest = Color(0xFF33353B)
    val BlackoutOnSurface = Color(0xFFF2F2F4)
    val BlackoutOnSurfaceVariant = Color(0xFFA3A6AE)
    val BlackoutKey = Color(0xFFFF3D9A) // Розовый акцент Protogen
    val BlackoutKeyBeast = Color(0xFFFF8A3D) // Тёплый акцент Beast
    val BlackoutError = Color(0xFFFF4F6B)
    val BlackoutScreen = Color(0xFF050507)

    data class Flavor(
        val led: Color,
        val beast: Boolean = false,
        val proAccent: Color? = null,
    ) {
        val background: Color get() = BlackoutBackground
        val surface: Color get() = BlackoutSurface
        val primary: Color get() = forgeKey(this, dark = true)
        val success: Color get() = if (beast) Color(0xFFA8DB6E) else Color(0xFF5CFFA8)
        val warning: Color get() = if (beast) Color(0xFFFFD36B) else Color(0xFFFFD23D)
    }

    val Protogen = Flavor(
        led = Color(0xFF3DF2FF),
        beast = false,
    )

    val Beast = Flavor(
        led = Color(0xFFFFB04D),
        beast = true,
    )

    /** `color-mix(in srgb, a p%, b)` для непрозрачного b. */
    internal fun mix(a: Color, fraction: Float, b: Color): Color = a.copy(alpha = fraction).compositeOver(b)
}

/** Цвет профиля PRO (или зимний акцент) перекрашивает primary, оставляя поверхности и LED-слой режима. */
internal fun ForgeV2.Flavor.tintedBy(accent: Color): ForgeV2.Flavor =
    copy(proAccent = accent)

fun forgeKey(f: ForgeV2.Flavor, dark: Boolean): Color {
    if (f.proAccent != null) {
        return ProAccent.readable(f.proAccent, light = !dark).withContrastAgainst(
            bg = if (dark) ForgeV2.BlackoutContainerHigh else ForgeV2.CleanBackground,
            min = if (dark) 4.5f else 3f,
            towards = if (dark) Color.White else Color.Black,
        )
    }
    if (!dark) {
        return ForgeV2.CleanKey
    }
    return if (f.beast) ForgeV2.BlackoutKeyBeast else ForgeV2.BlackoutKey
}

/** Цветовая схема особых режимов Protogen/Beast (тёмная — Blackout LED, светлая — Clean Room). */
fun forgeV2ColorScheme(f: ForgeV2.Flavor, dark: Boolean = true): ColorScheme {
    val primary = forgeKey(f, dark)
    val onPrimary = onColorFor(primary)
    if (dark) {
        val sec = f.proAccent ?: f.led
        val tert = if (f.beast) Color(0xFFFFD36B) else Color(0xFFB6FF3B)
        return darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = ForgeV2.mix(primary, 0.18f, ForgeV2.BlackoutContainer),
            onPrimaryContainer = lerp(primary, Color.White, 0.55f),
            inversePrimary = ForgeV2.CleanKey,

            secondary = sec,
            onSecondary = Color(0xFF00191D),
            secondaryContainer = ForgeV2.mix(sec, 0.14f, ForgeV2.BlackoutContainer),
            onSecondaryContainer = lerp(sec, Color.White, 0.55f),

            tertiary = tert,
            onTertiary = Color(0xFF192400),
            tertiaryContainer = ForgeV2.mix(tert, 0.14f, ForgeV2.BlackoutContainer),
            onTertiaryContainer = lerp(tert, Color.White, 0.55f),

            error = ForgeV2.BlackoutError,
            onError = Color(0xFF2A0008),
            errorContainer = ForgeV2.mix(ForgeV2.BlackoutError, 0.16f, ForgeV2.BlackoutContainer),
            onErrorContainer = lerp(ForgeV2.BlackoutError, Color.White, 0.55f),

            background = ForgeV2.BlackoutBackground,
            onBackground = ForgeV2.BlackoutOnSurface,
            surface = ForgeV2.BlackoutSurface,
            onSurface = ForgeV2.BlackoutOnSurface,
            surfaceVariant = ForgeV2.BlackoutContainerHigh,
            onSurfaceVariant = ForgeV2.BlackoutOnSurfaceVariant,
            surfaceTint = primary,

            surfaceContainerLowest = ForgeV2.BlackoutContainerLowest,
            surfaceContainerLow = ForgeV2.BlackoutContainerLow,
            surfaceContainer = ForgeV2.BlackoutContainer,
            surfaceContainerHigh = ForgeV2.BlackoutContainerHigh,
            surfaceContainerHighest = ForgeV2.BlackoutContainerHighest,
            surfaceDim = ForgeV2.BlackoutBackground,
            surfaceBright = ForgeV2.BlackoutContainerHighest,

            outline = Color.White.copy(alpha = 0.12f),
            outlineVariant = Color.White.copy(alpha = 0.06f),

            inverseSurface = ForgeV2.BlackoutOnSurface,
            inverseOnSurface = ForgeV2.BlackoutSurface,
            scrim = Color.Black,
        )
    }

    val primaryContainer = ForgeV2.mix(primary, 0.14f, ForgeV2.CleanContainer)
    val tertiaryContainer = ForgeV2.mix(ForgeV2.CleanTertiary, 0.12f, ForgeV2.CleanContainer)

    return lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = lerp(primary, Color.Black, 0.35f),
        inversePrimary = ForgeV2.BlackoutKey,

        secondary = ForgeV2.CleanGraphite,
        onSecondary = Color(0xFFF4F4F2),
        secondaryContainer = ForgeV2.mix(ForgeV2.CleanGraphite, 0.10f, ForgeV2.CleanContainer),
        onSecondaryContainer = ForgeV2.CleanGraphite,

        tertiary = ForgeV2.CleanTertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = ForgeV2.CleanTertiary,

        error = ForgeV2.CleanError,
        onError = Color.White,
        errorContainer = ForgeV2.mix(ForgeV2.CleanError, 0.12f, ForgeV2.CleanContainer),
        onErrorContainer = ForgeV2.CleanError,

        background = ForgeV2.CleanBackground,
        onBackground = ForgeV2.CleanOnSurface,
        surface = ForgeV2.CleanSurface,
        onSurface = ForgeV2.CleanOnSurface,
        surfaceVariant = ForgeV2.CleanContainerHigh,
        onSurfaceVariant = ForgeV2.CleanOnSurfaceVariant,
        surfaceTint = primary,

        surfaceContainerLowest = ForgeV2.CleanContainerLowest,
        surfaceContainerLow = ForgeV2.CleanContainerLow,
        surfaceContainer = ForgeV2.CleanContainer,
        surfaceContainerHigh = ForgeV2.CleanContainerHigh,
        surfaceContainerHighest = ForgeV2.CleanContainerHighest,
        surfaceDim = ForgeV2.CleanContainerHigh,
        surfaceBright = ForgeV2.CleanContainerLowest,

        outline = Color.Black.copy(alpha = 0.14f),
        outlineVariant = Color.Black.copy(alpha = 0.08f),

        inverseSurface = ForgeV2.CleanGraphite,
        inverseOnSurface = ForgeV2.CleanSurface,
        scrim = Color.Black,
    )
}

internal fun forgeV2Status(f: ForgeV2.Flavor, dark: Boolean = true) = if (dark) {
    VlStatusTokens(
        success = f.success,
        onSuccess = Color(0xFF002114),
        warning = f.warning,
        onWarning = Color(0xFF261900),
    )
} else {
    VlStatusTokens(
        success = Color(0xFF1B8556),
        onSuccess = Color.White,
        warning = Color(0xFFC77700),
        onWarning = Color.White,
    )
}

internal fun forgeV2Bubbles(f: ForgeV2.Flavor, dark: Boolean = true): VlBubbleTokens {
    val primary = forgeKey(f, dark)
    return if (dark) {
        VlBubbleTokens(
            mineBg = lerp(ForgeV2.BlackoutContainerHigh, primary, 0.24f),
            mineFg = ForgeV2.BlackoutOnSurface,
            otherBg = ForgeV2.BlackoutContainer,
            otherFg = ForgeV2.BlackoutOnSurface,
            mineBorder = primary.copy(alpha = 0.38f),
            otherBorder = Color.White.copy(alpha = 0.08f),
        )
    } else {
        VlBubbleTokens(
            mineBg = ForgeV2.CleanGraphite,
            mineFg = Color(0xFFF4F4F2),
            otherBg = ForgeV2.CleanContainerLowest,
            otherFg = ForgeV2.CleanOnSurface,
            mineBorder = Color.Black.copy(alpha = 0.18f),
            otherBorder = Color.Black.copy(alpha = 0.08f),
        )
    }
}

fun forgeSelectionFill(primary: Color, dark: Boolean): Color =
    if (dark) ForgeV2.mix(primary, 0.18f, ForgeV2.BlackoutContainer) else ForgeV2.mix(primary, 0.14f, ForgeV2.CleanContainer)

/** LED-слой особых режимов Protogen/Beast (в обычном режиме и маскировке `led = null`). */
fun forgeV2Led(f: ForgeV2.Flavor, dark: Boolean = true): VlLedTokens = if (dark) {
    VlLedTokens(
        color = f.proAccent ?: f.led,
        screen = if (f.beast) Color(0xFF080605) else ForgeV2.BlackoutScreen,
        offAlpha = 0.08f,
        glowBlur = 6.dp,
    )
} else {
    VlLedTokens(
        color = f.proAccent ?: ForgeV2.CleanKey,
        screen = ForgeV2.CleanScreen,
        offAlpha = 0.06f,
        glowBlur = 0.dp,
    )
}
