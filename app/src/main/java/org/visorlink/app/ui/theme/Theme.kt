package org.visorlink.app.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.idcard.ModeStyle
import org.visorlink.app.data.idcard.ModeTheme
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ColorPreset
import org.visorlink.app.data.model.ProfileAppearance
import org.visorlink.app.data.model.ThemeMode
import org.visorlink.app.data.model.UserProfile
import java.util.concurrent.atomic.AtomicInteger

// ── M3 Expressive ─────────────────────────────────────────────────────────────

internal val LightM3 = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFFDB2777),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = Color(0xFF831843),
    background = Color(0xFFFAFAFF),
    onBackground = Color(0xFF0F0A1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1B2E),
    surfaceVariant = Color(0xFFEEF0FF),
    onSurfaceVariant = Color(0xFF4A4660),
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F4FF),
    surfaceContainer = Color(0xFFEFEEFF),
    surfaceContainerHigh = Color(0xFFE9E8FA),
    surfaceContainerHighest = Color(0xFFE4E3F5),
)

internal val DarkM3 = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF831843),
    tertiaryContainer = Color(0xFF9D174D),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF0F0E17),
    onBackground = Color(0xFFE8E4FF),
    surface = Color(0xFF1A1825),
    onSurface = Color(0xFFE0DCF5),
    surfaceVariant = Color(0xFF252336),
    onSurfaceVariant = Color(0xFFB0ACCC),
    outline = Color(0xFF6E6A84),
    outlineVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFF0B0A14),
    surfaceContainerLow = Color(0xFF1C1B2E),
    surfaceContainer = Color(0xFF201F32),
    surfaceContainerHigh = Color(0xFF2B293C),
    surfaceContainerHighest = Color(0xFF353347),
)

private val Material3ShapeScale = Shapes(medium = RoundedCornerShape(16.dp))

/** Формы M3 Expressive (единая тема приложения). */
val Material3Shapes = VlShapeTokens(
    button = RoundedCornerShape(16.dp),
    buttonPressed = RoundedCornerShape(16.dp),
    card = RoundedCornerShape(24.dp),
    field = RoundedCornerShape(16.dp),
    chip = RoundedCornerShape(50),
    fab = RoundedCornerShape(16.dp),
    bar = RoundedCornerShape(32.dp),
    inputPanel = RoundedCornerShape(32.dp),
    pill = RoundedCornerShape(percent = 50),
    indicator = CircleShape,
    avatar = CircleShape,
    cardRadius = 24.dp,
    buttonRadius = 20.dp,
)

/** M3E: лёгкое сжатие пружиной. */
internal val Material3Motion = VlMotionTokens(
    pressStyle = VlPressStyle.SCALE,
    pressScale = 0.97f,
    useSpring = true,
    dampingRatio = 1f,
    stiffness = 1500f,
    durationMs = 200,
)

/**
 * Акцент пресета или PRO-цвета для M3E. Контейнеры смешиваются с поверхностью,
 * подписи на них подбираются по реальному контрасту WCAG.
 */
internal fun ColorScheme.withMaterialAccent(accent: Color?, isDark: Boolean): ColorScheme {
    if (accent == null) return this
    val tone = if (isDark) lerp(accent, Color.White, 0.30f) else accent
    val primary = tone.withContrastAgainst(background, min = 3f, towards = if (isDark) Color.White else Color.Black)
    val primaryContainer = lerp(surface, accent, if (isDark) 0.32f else 0.18f)
    val secondaryContainer = lerp(surface, accent, if (isDark) 0.22f else 0.12f)
    return copy(
        primary = primary,
        onPrimary = onColorFor(primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = readableOn(primaryContainer, accent),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = readableOn(secondaryContainer, accent),
        inversePrimary = if (isDark) accent else lerp(accent, Color.White, 0.30f),
        surfaceTint = primary,
    )
}

/** Сдвигает цвет к [towards] шагами по 5%, пока контраст с [bg] не станет ≥ [min]. */
internal fun Color.withContrastAgainst(bg: Color, min: Float, towards: Color): Color {
    var c = this
    var t = 0f
    while (wcagContrast(c, bg) < min && t < 1f) {
        t += 0.05f
        c = lerp(this, towards, t)
    }
    return c
}

private fun readableOn(bg: Color, accent: Color): Color {
    val toDark = lerp(accent, Color.Black, 0.65f)
    val toLight = lerp(accent, Color.White, 0.80f)
    return if (wcagContrast(toDark, bg) >= wcagContrast(toLight, bg)) toDark else toLight
}

internal fun onColorFor(accent: Color): Color {
    val dark = Color(0xFF06131A)
    return if (wcagContrast(accent, dark) >= wcagContrast(accent, Color.White)) dark else Color.White
}

private fun wcagContrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    val hi = maxOf(la, lb)
    val lo = minOf(la, lb)
    return (hi + 0.05f) / (lo + 0.05f)
}

// ── Действующая тема зрителя ─────────────────────────────────────────────────

/**
 * Тема, которую зритель видит сейчас: после входа её решает режим ID-карты
 * (Biolume / Forge), а при выключенных ID-картах — выбор в настройках. Задаёт MainActivity;
 * обёртки профиля и чата накладывают оформление владельца поверх неё.
 *
 * @property modeDriven тему решает режим ID-карты — `customization.theme` владельца не читается.
 * @property proAccent цвет профиля PRO — акцент всего интерфейса ([ProAccent]): в Biolume, пока
 *   на устройстве выбран акцент «По умолчанию», в Forge — заменяет оттенок клавиш ([ForgeV2.Flavor.tintedBy]).
 */
// ── Новогодняя палитра (порт winter.css: чистый Cryo-Forge и морозный Biolume) ──

internal val WinterIceAccent = Color(0xFF4FD8F7)
internal val WinterGoldAccent = Color(0xFFFFD166)

internal val WinterDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FD8F7),
    onPrimary = Color(0xFF041E2B),
    primaryContainer = Color(0xFF123244),
    onPrimaryContainer = Color(0xFFD4F4FF),
    secondary = Color(0xFFFFD166),
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF362B14),
    onSecondaryContainer = Color(0xFFFFEBB8),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F28),
    tertiaryContainer = Color(0xFF113B35),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0A1016),
    onBackground = Color(0xFFEAF4FC),
    surface = Color(0xFF101820),
    onSurface = Color(0xFFE6F1FA),
    surfaceVariant = Color(0xFF18232E),
    onSurfaceVariant = Color(0xFF96AFC4),
    outline = Color(0xFF3A5268),
    outlineVariant = Color(0xFF213140),
    surfaceContainerLowest = Color(0xFF070C11),
    surfaceContainerLow = Color(0xFF141E27),
    surfaceContainer = Color(0xFF18232E),
    surfaceContainerHigh = Color(0xFF1F2D3A),
    surfaceContainerHighest = Color(0xFF273847),
)

internal val WinterLightColorScheme = lightColorScheme(
    primary = Color(0xFF0B789E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0EEFA),
    onPrimaryContainer = Color(0xFF002333),
    secondary = Color(0xFFD97706),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF3B1D00),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFEDF3F8),
    onBackground = Color(0xFF0F1D2A),
    surface = Color(0xFFF7FAFD),
    onSurface = Color(0xFF122130),
    surfaceVariant = Color(0xFFE4EDF5),
    onSurfaceVariant = Color(0xFF4A6278),
    outline = Color(0xFF7B95AC),
    outlineVariant = Color(0xFFCBD9E6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF2F7),
    surfaceContainer = Color(0xFFE4EDF5),
    surfaceContainerHigh = Color(0xFFD8E5F1),
    surfaceContainerHighest = Color(0xFFCCDCEB),
)

@Immutable
data class ViewerTheme(
    val appTheme: AppTheme,
    val themeMode: ThemeMode,
    val colorPreset: ColorPreset,
    val modeDriven: Boolean = false,
    val proAccent: Color? = null,
    val winterTheme: Boolean = false,
    /** Оттенок особого режима (Protogen / Beast); null для обычного аккаунта и при включённой маскировке. */
    val modeFlavor: IdMode? = null,
)

/**
 * Цвет профиля PRO как акцент интерфейса: только при активном PRO — истёкшая подписка оставляет
 * в профиле цвет, но тема его больше не носит. См. [ProAccent].
 */
fun UserProfile.proAccent(): Color? = ProAccent.of(this)

val LocalViewerTheme = staticCompositionLocalOf<ViewerTheme?> { null }
val LocalWinterThemeActive = compositionLocalOf { false }

// ── User Profile Theme Wrapper ─────────────────────────────────────────────

/**
 * Оформление владельца [profile], применяемое при просмотре его профиля или чата.
 *
 * Что показывать, решает [ProfileAppearance.resolve]: своё — всегда, чужое —
 * только при активном PRO владельца и если зритель не отключил чужое оформление.
 * Всё незаданное берётся из глобальных настроек зрителя.
 */
@Composable
fun UserProfileTheme(
    profile: UserProfile?,
    currentUser: UserProfile?,
    /** Произвольный HEX-акцент применяется только на экранах профиля, не в чате. */
    applyAccentHex: Boolean = false,
    /**
     * Тема режима владельца поверх темы зрителя (спека §7, `ownerProfileThemeAttrs`):
     * смотрящий с особым режимом видит чужой профиль в гамме владельца. Только для
     * экрана чужого профиля — у чата свои правила (контекст чата).
     */
    ownerModeTheme: ModeTheme? = null,
    content: @Composable () -> Unit
) {
    val resolved = ProfileAppearance.resolve(owner = profile, viewer = currentUser)
    val viewer = LocalViewerTheme.current ?: ViewerTheme(AppTheme.MATERIAL3_EXPRESSIVE, ThemeMode.SYSTEM, ColorPreset.DEFAULT)
    // При включённой новогодней теме игнорируем пользовательскую кастомизацию цветов — оставляем праздничную палитру
    if (viewer.winterTheme) {
        content()
        return
    }
    val appearance = if (applyAccentHex) resolved else resolved.copy(accentHex = null)
    // Цвет профиля владельца с PRO — акцент его профиля и чата (важнее акцента смотрящего),
    // если смотрящий видит чужое оформление
    val ownerProAccent = if (resolved.isEmpty) null else profile?.proAccent()
    if (ownerModeTheme == null) {
        ProfileAppearanceTheme(appearance = appearance, proAccent = ownerProAccent, modeFlavor = viewer.modeFlavor, content = content)
        return
    }
    val ownerFlavor = ownerModeTheme.takeIf { it.style == ModeStyle.FORGE }?.flavor
    CompositionLocalProvider(
        // В гамме владельца — его оттенок и акцент, но светлая/тёмная тема остаётся за зрителем
        LocalViewerTheme provides viewer.copy(
            appTheme = ownerModeTheme.toAppTheme(), modeDriven = true, proAccent = ownerProAccent, modeFlavor = ownerFlavor,
        ),
    ) {
        ProfileAppearanceTheme(appearance = appearance, proAccent = ownerProAccent, modeFlavor = ownerFlavor, content = content)
    }
}

/** Тема интерфейса для правил режима: теперь всегда M3 Expressive. */
fun ModeTheme.toAppTheme(): AppTheme = AppTheme.MATERIAL3_EXPRESSIVE

/**
 * Применяет [appearance] поверх настроек зрителя из [ThemeViewModel].
 * Режим светлая/тёмная всегда зрителя: оформление профиля его не меняет.
 */
@Composable
fun ProfileAppearanceTheme(
    appearance: ProfileAppearance,
    /** Цвет профиля PRO владельца; `null` — остаётся акцент смотрящего. */
    proAccent: Color? = null,
    /** Оттенок особого режима; `null` — используется значение из [LocalViewerTheme]. */
    modeFlavor: IdMode? = null,
    content: @Composable () -> Unit,
) {
    val themeVm: ThemeViewModel = koinViewModel()
    val settingsTheme by themeVm.appTheme.collectAsStateWithLifecycle()
    val settingsMode by themeVm.themeMode.collectAsStateWithLifecycle()
    val settingsPreset by themeVm.colorPreset.collectAsStateWithLifecycle()
    val showDebugIds by themeVm.showDebugIds.collectAsStateWithLifecycle()
    val viewer = LocalViewerTheme.current ?: ViewerTheme(settingsTheme, settingsMode, settingsPreset)
    if (viewer.winterTheme) {
        content()
        return
    }

    ProfileAppearanceTheme(
        // Тему решает режим ID-карты — выбор темы владельцем не читается (спека §7)
        appearance = if (viewer.modeDriven) appearance.copy(theme = null) else appearance,
        viewerTheme = viewer.appTheme,
        viewerMode = viewer.themeMode,
        viewerPreset = viewer.colorPreset,
        showDebugIds = showDebugIds,
        // Тема по режиму меняется при входе в чат — внутренняя тема чата перетекает так же
        animateColors = viewer.modeDriven,
        proAccent = proAccent ?: viewer.proAccent,
        modeFlavor = modeFlavor ?: viewer.modeFlavor,
        content = content,
    )
}

/** Чистая версия без ViewModel — для превью и скриншот-тестов. */
@Composable
fun ProfileAppearanceTheme(
    appearance: ProfileAppearance,
    viewerTheme: AppTheme,
    viewerMode: ThemeMode,
    viewerPreset: ColorPreset,
    showDebugIds: Boolean = LocalShowDebugIds.current,
    animateColors: Boolean = false,
    proAccent: Color? = null,
    modeFlavor: IdMode? = null,
    content: @Composable () -> Unit,
) {
    val theme = appearance.theme ?: viewerTheme
    VisorLinkTheme(
        appTheme = theme,
        themeMode = viewerMode,
        colorPreset = appearance.accent ?: viewerPreset,
        accentOverride = appearance.accentHexColor,
        showDebugIds = showDebugIds,
        // Статус-бар остаётся за внешней темой: режим светлая/тёмная тот же,
        // а при уходе с экрана внешняя тема не перезапустила бы свой SideEffect
        setStatusBarColor = false,
        typographyOverride = appearance.font?.let { baseTypography(theme).withProfileFont(it) },
        animateColors = animateColors,
        proAccent = proAccent,
        modeFlavor = modeFlavor,
        content = content,
    )
}

// ── VisorLink Theme Composable ────────────────────────────────────────────────

val LocalShowDebugIds = compositionLocalOf { false }

/**
 * Единственная точка, где решается «как выглядит приложение».
 *
 * Помимо [MaterialTheme] раздаёт [LocalVlTokens] — расширение токенов, которого в
 * M3 нет (неоморфный рельеф, сигнальное свечение, success/warning, data-роли).
 * Благодаря этому компоненты в `ui/components` сами подстраиваются под тему, а
 * экраны остаются тема-независимыми и НЕ получают `appTheme` параметром.
 */
@Composable
fun VisorLinkTheme(
    appTheme: AppTheme = AppTheme.MATERIAL3_EXPRESSIVE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPreset: ColorPreset = ColorPreset.DEFAULT,
    dynamicColor: Boolean = true,
    /** Произвольный цвет акцента поверх пресета (HEX из оформления профиля). */
    accentOverride: androidx.compose.ui.graphics.Color? = null,
    showDebugIds: Boolean = LocalShowDebugIds.current,
    setStatusBarColor: Boolean = true,
    /** Подмена гарнитур для PRO-кастомизации; шкала кеглей при этом сохраняется. */
    typographyOverride: androidx.compose.material3.Typography? = null,
    /** Устарел и игнорируется: палитру не анимируем, переход делает ThemeCrossfade. */
    @Suppress("unused")
    animateColors: Boolean = false,
    /**
     * Цвет профиля PRO — акцент всего интерфейса ([ProAccent], веб `ProfileAccentSync`).
     * Biolume: действует, пока [colorPreset] — «По умолчанию» и нет [accentOverride] (явный выбор
     * важнее). Forge: заменяет оттенок клавиш ([ForgeV2.Flavor.tintedBy]), оставляя поверхности и LED.
     */
    proAccent: Color? = null,
    /** Новогодняя тема активна — игнорирует пользовательские цвета кастомизации и рисует зимнюю палитру. */
    winterTheme: Boolean = false,
    /** Оттенок особого режима (Protogen/Beast) для палитры Forge и LED-слоя; null — Material You без LED. */
    modeFlavor: IdMode? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val seed = if (winterTheme) null else (accentOverride ?: colorPreset.seedColor)
    val effectiveForgeAccent = if (winterTheme) WinterIceAccent else (proAccent ?: seed)
    val forgeFlavor = remember(modeFlavor, effectiveForgeAccent) {
        val base = when (modeFlavor) {
            IdMode.PROTOGEN -> ForgeV2.Protogen
            IdMode.BEAST -> ForgeV2.Beast
            else -> null
        }
        base?.let { if (effectiveForgeAccent != null) it.tintedBy(effectiveForgeAccent) else it }
    }
    val darkTheme = when (themeMode) {
        ThemeMode.DARK   -> true
        ThemeMode.LIGHT  -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current

    // Системная настройка «убрать анимации» (§6, §8): читаем один раз и раздаём
    // вниз через токены, чтобы каждый компонент не лез в Settings сам.
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }

    val targetScheme = when {
        // Protogen / Beast: родные цветовые палитры Forge (на НГ — с крио-акцентом WinterIceAccent)
        forgeFlavor != null -> forgeV2ColorScheme(forgeFlavor, darkTheme)
        // Обычный аккаунт или маскировка на НГ — синеватая зимняя палитра
        winterTheme -> if (darkTheme) WinterDarkColorScheme else WinterLightColorScheme
        // Обычный аккаунт или маскировка — системная Material You / M3E
        proAccent != null && accentOverride == null -> (if (darkTheme) DarkM3 else LightM3).withMaterialAccent(proAccent, darkTheme)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && colorPreset == ColorPreset.DEFAULT && accentOverride == null ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> (if (darkTheme) DarkM3 else LightM3).withMaterialAccent(seed, darkTheme)
    }
    val colorScheme = targetScheme

    val tokens = remember(darkTheme, reduceMotion, colorScheme, proAccent, forgeFlavor) {
        VlTokens(
            style = VlStyle.MATERIAL3,
            isDark = darkTheme,
            structure = VlStructureTokens.Disabled,
            signal = VlSignalTokens.Disabled,
            shapes = Material3Shapes,
            motion = Material3Motion,
            status = if (forgeFlavor != null) {
                forgeV2Status(forgeFlavor, darkTheme)
            } else {
                VlStatusTokens(
                    success = if (darkTheme) Color(0xFF7BD88F) else Color(0xFF2E7D32),
                    onSuccess = if (darkTheme) Color(0xFF0A2E12) else Color.White,
                    warning = if (darkTheme) Color(0xFFFFC24E) else Color(0xFF8F6200),
                    onWarning = if (darkTheme) Color(0xFF2B1B00) else Color.White,
                )
            },
            selectionFill = if (forgeFlavor != null) {
                forgeSelectionFill(colorScheme.primary, darkTheme)
            } else if (proAccent != null) {
                colorScheme.primaryContainer
            } else {
                colorScheme.secondaryContainer
            },
            bubbles = if (forgeFlavor != null) {
                forgeV2Bubbles(forgeFlavor, darkTheme)
            } else {
                VlBubbleTokens(
                    mineBg = colorScheme.primaryContainer,
                    mineFg = colorScheme.onSurface,
                    otherBg = colorScheme.surfaceVariant,
                    otherFg = colorScheme.onSurface,
                )
            },
            data = Material3DataTypography,
            reduceMotion = reduceMotion,
            // LED-эффекты и Линк активны только в особых режимах (Protogen / Beast) без маскировки
            led = forgeFlavor?.let { forgeV2Led(it, darkTheme) },
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode && setStatusBarColor) {
        SideEffect {
            var ctx = view.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalVlTokens provides tokens,
        LocalSignalCounter provides remember { AtomicInteger(0) },
        LocalShowDebugIds provides showDebugIds,
        LocalWinterThemeActive provides winterTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            // Шкала форм для M3-компонентов, которые берут форму из темы, а не из
            // наших токенов (BottomSheet, Menu, Snackbar и т.п.).
            shapes = Material3ShapeScale,
            typography = typographyOverride ?: baseTypography(appTheme),
            content = content
        )
    }
}

// ── Плавная смена палитры ────────────────────────────────────────────────────

// Анимация палитры удалена: во Flutter палитру не анимируют вовсе (F vl_tokens.dart:354) —
// переход темы целиком делает растворение снимка (ThemeCrossfade 420 мс).
