package org.visorlink.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ColorPreset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Тесты контраста палитр M3 Expressive и идентификаторов тем.
 */
class ThemeContrastTest {

    private fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double {
        val r = (color.red * 255f + 0.5f).toInt()
        val g = (color.green * 255f + 0.5f).toInt()
        val b = (color.blue * 255f + 0.5f).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun contrast(fg: Color, bg: Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun composite(fg: Color, bg: Color): Color {
        val a = fg.alpha
        return Color(
            red = fg.red * a + bg.red * (1 - a),
            green = fg.green * a + bg.green * (1 - a),
            blue = fg.blue * a + bg.blue * (1 - a),
            alpha = 1f,
        )
    }

    private fun assertReadable(name: String, fg: Color, bg: Color, min: Double = 4.5) {
        val ratio = contrast(composite(fg, bg), bg)
        assertTrue(
            "$name: контраст ${"%.2f".format(ratio)}:1 ниже требуемых $min:1",
            ratio >= min,
        )
    }

    private fun assertSchemeReadable(label: String, cs: ColorScheme) {
        assertReadable("$label onSurface/surface", cs.onSurface, cs.surface)
        assertReadable("$label onBackground/background", cs.onBackground, cs.background)
        assertReadable("$label onPrimary/primary", cs.onPrimary, cs.primary)
        assertReadable("$label onSecondary/secondary", cs.onSecondary, cs.secondary)
        assertReadable("$label onTertiary/tertiary", cs.onTertiary, cs.tertiary)
        assertReadable("$label onError/error", cs.onError, cs.error)
        assertReadable("$label onSurface/surfaceContainer", cs.onSurface, cs.surfaceContainer)
        assertReadable("$label onSurface/surfaceContainerHigh", cs.onSurface, cs.surfaceContainerHigh)
        assertReadable("$label onPrimaryContainer/primaryContainer", cs.onPrimaryContainer, composite(cs.primaryContainer, cs.surface))
        assertReadable("$label onSecondaryContainer/secondaryContainer", cs.onSecondaryContainer, composite(cs.secondaryContainer, cs.surface))
        assertReadable("$label onTertiaryContainer/tertiaryContainer", cs.onTertiaryContainer, composite(cs.tertiaryContainer, cs.surface))
        assertReadable("$label onErrorContainer/errorContainer", cs.onErrorContainer, composite(cs.errorContainer, cs.surface))
    }

    @Test
    fun `forge v2 palettes for Protogen and Beast meet text contrast requirements`() {
        assertSchemeReadable("Forge v2 Protogen dark", forgeV2ColorScheme(ForgeV2.Protogen, dark = true))
        assertSchemeReadable("Forge v2 Beast dark", forgeV2ColorScheme(ForgeV2.Beast, dark = true))
    }

    @Test
    fun `forge v2 tinted by any pro accent stays readable and recognizable`() {
        val accents = listOf(Color(0xFFFFE45C), Color(0xFFE11D48), Color(0xFF0EA5E9), Color(0xFF1A1A1A), Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF10B981))
        listOf("Protogen" to ForgeV2.Protogen, "Beast" to ForgeV2.Beast).forEach { (name, base) ->
            accents.forEach { accent ->
                val f = base.tintedBy(accent)
                val cs = forgeV2ColorScheme(f, dark = true)
                val p = "Forge v2 $name/$accent"
                assertEquals("$p: оттенок режима сохраняется", base.beast, f.beast)
                assertReadable("$p primary/background", cs.primary, cs.background)
                assertReadable("$p primary/surfaceContainer", cs.primary, cs.surfaceContainer)
                assertReadable("$p onPrimary/primary", cs.onPrimary, cs.primary)
                assertReadable("$p onSurface/surfaceContainerHigh", cs.onSurface, cs.surfaceContainerHigh)
                assertReadable("$p onSurfaceVariant/surface", cs.onSurfaceVariant, cs.surface)
            }
        }
    }

    @Test
    fun `every color preset keeps M3E readable`() {
        listOf(Triple("M3E dark", DarkM3, true), Triple("M3E light", LightM3, false))
            .forEach { (label, base, isDark) ->
                ColorPreset.entries.forEach { preset ->
                    val cs = base.withMaterialAccent(preset.seedColor, isDark)
                    val p = "$label/${preset.name}"
                    assertReadable("$p onPrimary/primary", cs.onPrimary, cs.primary, min = 4.5)
                    assertReadable("$p onPrimaryContainer/primaryContainer", cs.onPrimaryContainer, cs.primaryContainer, min = 4.5)
                    assertReadable("$p onSecondaryContainer/secondaryContainer", cs.onSecondaryContainer, cs.secondaryContainer, min = 4.5)
                    assertReadable("$p bubble text onSurface/primaryContainer", cs.onSurface, cs.primaryContainer, min = 4.5)
                    assertReadable("$p primary/background", cs.primary, cs.background, min = 3.0)
                }
            }
    }
}

/** Персист темы: id пишется в prefs и в профиль PRO-кастомизации. */
class AppThemeIdTest {

    @Test
    fun `ids are unique and stable`() {
        val ids = AppTheme.entries.map { it.id }
        assertEquals("id тем должны быть уникальны", ids.size, ids.distinct().size)
        assertEquals("m3e", AppTheme.MATERIAL3_EXPRESSIVE.id)
    }

    @Test
    fun `removed themes fall back to M3E`() {
        assertSame(AppTheme.MATERIAL3_EXPRESSIVE, AppTheme.fromId("forge"))
        assertSame(AppTheme.MATERIAL3_EXPRESSIVE, AppTheme.fromId("biolume"))
        assertSame(AppTheme.MATERIAL3_EXPRESSIVE, AppTheme.fromId("forge_protogen"))
        assertSame(AppTheme.MATERIAL3_EXPRESSIVE, AppTheme.fromId("forge_beast"))
    }

    @Test
    fun `fromId round-trips every selectable theme`() {
        AppTheme.selectableEntries.forEach { theme ->
            assertSame(theme, AppTheme.fromId(theme.id))
        }
    }

    @Test
    fun `fromId falls back to default on unknown or null input`() {
        assertSame(AppTheme.Default, AppTheme.fromId(null))
        assertSame(AppTheme.Default, AppTheme.fromId(""))
        assertSame(AppTheme.Default, AppTheme.fromId("forge_industrial"))
        assertSame(AppTheme.Default, AppTheme.fromId("BIOLUME"))
    }

    @Test
    fun `structure and signal layers are disabled for material3`() {
        assertTrue(!VlStructureTokens.Disabled.enabled)
        assertTrue(!VlSignalTokens.Disabled.enabled)
    }
}
