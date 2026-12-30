package org.visorlink.app.ui.wrapped

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.visorlink.app.data.idcard.IdCard
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.model.AppTheme
import org.visorlink.app.data.model.ThemeMode
import org.visorlink.app.data.model.flags.AppFlags
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.data.repository.IdCardRepository
import org.visorlink.app.data.repository.IdCardState
import org.visorlink.app.data.repository.SettingsRepository
import org.visorlink.app.data.repository.UserRepository
import org.visorlink.app.data.repository.WrappedRepository
import org.visorlink.app.ui.theme.VisorLinkTheme
import org.visorlink.app.utils.MaskModeManager
import org.visorlink.app.utils.MaskState

/**
 * Нативные Robolectric-тесты (SDK 36, GraphicsMode.NATIVE) для VisorLink Wrapped:
 * проверяют, что HDR-градиенты (Extended-sRGB), AGSL RuntimeShader, Haze backdrop-блюр
 * и полный запуск WrappedOverlay выполняются без исключений.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [36], qualifiers = "ru-w412dp-h915dp-xxhdpi")
class WrappedOverlayTest {

    @get:Rule
    val compose = createComposeRule()

    private val flagsRepository = mock<FlagsRepository> {
        on { flags } doReturn MutableStateFlow(AppFlags())
    }
    private val settingsRepository = mock<SettingsRepository> {
        on { hapticEnabled } doReturn MutableStateFlow(false)
    }
    private val idCardRepository = mock<IdCardRepository> {
        on { cardFlow(anyOrNull()) } doReturn flowOf(
            IdCardState.Ready(
                IdCard(mode = IdMode.PROTOGEN, species = "Protogen", serial = "VL-2026-0042")
            )
        )
    }
    private val userRepository = mock<UserRepository> {
        on { currentUserFlow() } doReturn flowOf(null)
    }
    private val maskModeManager = mock<MaskModeManager> {
        on { state } doReturn MutableStateFlow(MaskState.Off)
    }

    @Before
    fun setUp() {
        startKoin {
            modules(
                module {
                    single { flagsRepository }
                    single { settingsRepository }
                    single { idCardRepository }
                    single { userRepository }
                    single { maskModeManager }
                }
            )
        }
    }

    @After
    fun tearDown() {
        WrappedSoundEngine.stopAll()
        stopKoin()
    }

    @Test
    fun hdrGradientsAgslAndHazeRenderWithoutCrash() {
        val hdr = WrappedHdrState(isHdrActive = true, isWideGamut = true, headroom = 2.0f)
        val mockData = WrappedRepository.mockData()
        compose.mainClock.autoAdvance = false

        compose.setContent {
            VisorLinkTheme(appTheme = AppTheme.MATERIAL3_EXPRESSIVE, themeMode = ThemeMode.DARK, setStatusBarColor = false) {
                val haze = remember { HazeState() }
                val layer = rememberGraphicsLayer()
                val haptics = rememberWrappedHaptics()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().hazeSource(haze)) {
                        WrappedBackdropCanvas(
                            step = 0,
                            sceneMs = 2000L,
                            paused = false,
                            mode = IdMode.PROTOGEN,
                            tilt = Offset(0.3f, -0.2f),
                            hdr = hdr,
                            touchPoint = Offset(180f, 320f),
                            touchEnergy = 0.85f,
                        )
                    }
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        WrappedCircleControl(
                            icon = Icons.Default.Close,
                            contentDescription = "Close",
                            hazeState = haze,
                            blurReady = true,
                            hdr = hdr,
                            accent = Color(0xFF3DF2FF),
                            onClick = {},
                        )
                        WrappedGlassCard(
                            hazeState = haze,
                            blurReady = true,
                            hdr = hdr,
                            accent = Color(0xFF3DF2FF),
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        ) {
                            Text("HDR Glass OK", color = Color.White.hdrBoost(hdr, 1.5f))
                        }
                        InteractiveHoloPoster(
                            data = mockData,
                            archetype = mockData.resolveArchetype(),
                            archetypeTitle = "Архитектор связей",
                            archetypeDesc = "Тест коллекционного постера",
                            activeMode = IdMode.PROTOGEN,
                            gyroTilt = Offset(0.2f, 0.1f),
                            hdr = hdr,
                            sharing = false,
                            compact = false,
                            posterGraphicsLayer = layer,
                            haptics = haptics,
                            onInteractingChanged = {},
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        WrappedActionButton(
                            hazeState = haze,
                            blurReady = true,
                            hdr = hdr,
                            primary = false,
                            accent = Color(0xFF6BE6FF),
                            gradient = listOf(Color(0xFF0E4D8A), Color(0xFF1A6FA8)),
                            onClick = {},
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        ) {
                            Text("VL Frost", color = Color.White)
                        }
                    }
                }
            }
        }

        compose.mainClock.advanceTimeBy(320)
        // Принудительный нативный рендер (libhwui / GradientShader / RuntimeShader / Haze)
        compose.onRoot().captureToImage()
    }

    @Test
    fun wrappedOverlayLaunchesAndAdvancesCleanly() {
        val mockData = WrappedRepository.mockData()
        compose.mainClock.autoAdvance = false

        compose.setContent {
            VisorLinkTheme(appTheme = AppTheme.MATERIAL3_EXPRESSIVE, themeMode = ThemeMode.DARK, setStatusBarColor = false) {
                WrappedOverlay(
                    data = mockData,
                    uid = "test_uid",
                    isPreview = true,
                    forceFrost = true,
                    onDismiss = {},
                    idCardRepo = idCardRepository,
                    userRepo = userRepository,
                    maskModeManager = maskModeManager,
                )
            }
        }

        // Прокручиваем старт интро, кульминацию (1500 мс) и переход на следующий слайд
        compose.mainClock.advanceTimeBy(160)
        compose.mainClock.advanceTimeBy(1800)
        compose.mainClock.advanceTimeBy(4500)
        compose.mainClock.advanceTimeBy(4000)
    }
}
