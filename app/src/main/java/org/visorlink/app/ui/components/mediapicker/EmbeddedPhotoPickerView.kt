package org.visorlink.app.ui.components.mediapicker

import android.content.res.Configuration
import android.graphics.Outline
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.ext.SdkExtensions
import android.view.Display
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewOutlineProvider
import android.widget.photopicker.EmbeddedPhotoPickerClient
import android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo
import android.widget.photopicker.EmbeddedPhotoPickerProviderFactory
import android.widget.photopicker.EmbeddedPhotoPickerSession
import androidx.annotation.RequiresExtension
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.sentry.Sentry
import org.visorlink.app.R

/**
 * Проверяет доступность нативного Android Embedded Photo Picker на текущем устройстве.
 * Требуется Android 14+ (API 34) с SDK Extensions 15 и выше.
 */
fun isEmbeddedPhotoPickerSupported(): Boolean {
    return try {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 15
    } catch (_: Throwable) {
        false
    }
}

/**
 * Compose-обёртка над системным `android.widget.photopicker.EmbeddedPhotoPickerProvider`.
 * Работает без дополнительных Gradle-зависимостей и отображает системную галерею прямо внутри
 * разметки экрана через [SurfaceView].
 *
 * При ошибке создания сессии вызывает [onFallbackNeeded], чтобы переключиться на системный диалог.
 */
@Composable
fun EmbeddedPhotoPickerHost(
    mimeTypes: List<String>,
    maxSelection: Int,
    orderedSelection: Boolean,
    isDarkTheme: Boolean,
    isExpanded: Boolean,
    onUrisGranted: (uris: List<Uri>, revoke: (List<Uri>) -> Unit) -> Unit,
    onUrisRevoked: (List<Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    onFallbackNeeded: (Throwable?) -> Unit,
    modifier: Modifier = Modifier,
    onRequestExpand: () -> Unit = {},
) {
    if (!isEmbeddedPhotoPickerSupported()) {
        LaunchedEffect(Unit) { onFallbackNeeded(null) }
        return
    }

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val accentColorInt = cs.primary.toArgb()

    // Используем rememberUpdatedState, чтобы колбэки внутри SurfaceHolder/Client всегда были актуальными
    val currentOnGranted by rememberUpdatedState(onUrisGranted)
    val currentOnRevoked by rememberUpdatedState(onUrisRevoked)
    val currentOnComplete by rememberUpdatedState(onSelectionComplete)
    val currentOnFallback by rememberUpdatedState(onFallbackNeeded)
    val currentOnRequestExpand by rememberUpdatedState(onRequestExpand)

    EmbeddedPhotoPickerHostInternal(
        mimeTypes = mimeTypes,
        maxSelection = maxSelection,
        orderedSelection = orderedSelection,
        isDarkTheme = isDarkTheme,
        isExpanded = isExpanded,
        accentColorInt = accentColorInt,
        onUrisGranted = { uris, revoke -> currentOnGranted(uris, revoke) },
        onUrisRevoked = { uris -> currentOnRevoked(uris) },
        onSelectionComplete = { currentOnComplete() },
        onFallbackNeeded = { err -> currentOnFallback(err) },
        onRequestExpand = { currentOnRequestExpand() },
        modifier = modifier,
    )
}

@RequiresExtension(extension = Build.VERSION_CODES.UPSIDE_DOWN_CAKE, version = 15)
@Composable
private fun EmbeddedPhotoPickerHostInternal(
    mimeTypes: List<String>,
    maxSelection: Int,
    orderedSelection: Boolean,
    isDarkTheme: Boolean,
    isExpanded: Boolean,
    accentColorInt: Int,
    onUrisGranted: (uris: List<Uri>, revoke: (List<Uri>) -> Unit) -> Unit,
    onUrisRevoked: (List<Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    onFallbackNeeded: (Throwable?) -> Unit,
    onRequestExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var activeSession by remember { mutableStateOf<EmbeddedPhotoPickerSession?>(null) }
    var isSessionReady by remember { mutableStateOf(false) }
    var isDisposed by remember { mutableStateOf(false) }
    val currentIsExpanded by rememberUpdatedState(isExpanded)
    val currentOnRequestExpand by rememberUpdatedState(onRequestExpand)

    // Уведомляем встроенный пикер об изменении состояния разворачивания
    LaunchedEffect(isExpanded, activeSession) {
        try {
            activeSession?.notifyPhotoPickerExpanded(isExpanded)
        } catch (_: Throwable) {
            // Игнорируем, если сессия уже закрывается
        }
    }

    DisposableEffect(mimeTypes, maxSelection, orderedSelection, isDarkTheme) {
        isDisposed = false
        onDispose {
            isDisposed = true
            try {
                activeSession?.notifyVisibilityChanged(false)
                activeSession?.close()
            } catch (_: Throwable) {
                // Безопасное закрытие
            }
            activeSession = null
            isSessionReady = false
        }
    }

    val provider = remember(context) {
        try {
            EmbeddedPhotoPickerProviderFactory.create(context)
        } catch (t: Throwable) {
            Sentry.captureException(t)
            null
        }
    }

    if (provider == null) {
        LaunchedEffect(Unit) { onFallbackNeeded(null) }
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val cornerPx = 22f * ctx.resources.displayMetrics.density
                val touchSlop = ViewConfiguration.get(ctx).scaledTouchSlop
                object : SurfaceView(ctx) {
                    private var downY = 0f
                    private var expandTriggered = false

                    override fun onTouchEvent(event: MotionEvent): Boolean {
                        if (currentIsExpanded) return super.onTouchEvent(event)
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                downY = event.y
                                expandTriggered = false
                                return true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                if (!expandTriggered && (downY - event.y) > touchSlop) {
                                    expandTriggered = true
                                    currentOnRequestExpand()
                                }
                                return true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                expandTriggered = false
                                return true
                            }
                        }
                        return super.onTouchEvent(event)
                    }
                }.apply {
                    // Внутри ModalBottomSheet (Dialog) SurfacePackage обязан быть поверх окна,
                    // иначе шторка перехватывает все касания и скролл.
                    // PixelFormat.TRANSLUCENT убирает чёрную подложку под прозрачным фоном системного пикера.
                    setZOrderOnTop(true)
                    holder.setFormat(PixelFormat.TRANSLUCENT)
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            outline.setRoundRect(0, 0, view.width, view.height, cornerPx)
                        }
                    }
                    clipToOutline = true

                    var opened = false
                    var latestWidth = 0
                    var latestHeight = 0

                    fun tryOpenOrResize() {
                        val surfaceView = this
                        val hostToken = surfaceView.hostToken
                        if (isDisposed || hostToken == null || latestWidth <= 0 || latestHeight <= 0) {
                            return
                        }

                        if (opened) {
                            try {
                                activeSession?.notifyResized(latestWidth, latestHeight)
                            } catch (_: Throwable) {
                                // Сессия может быть уже закрыта
                            }
                            return
                        }

                        opened = true
                        val displayId = surfaceView.display?.displayId ?: Display.DEFAULT_DISPLAY
                        val featureInfo = EmbeddedPhotoPickerFeatureInfo.Builder()
                            .setMimeTypes(mimeTypes)
                            .setMaxSelectionLimit(maxSelection)
                            .setOrderedSelection(orderedSelection)
                            .setAccentColor(accentColorInt.toLong() and 0xFFFFFFL)
                            .setThemeNightMode(
                                if (isDarkTheme) Configuration.UI_MODE_NIGHT_YES
                                else Configuration.UI_MODE_NIGHT_NO
                            )
                            .setPickerLaunchedInExpandedState(isExpanded)
                            .build()

                        val client = object : EmbeddedPhotoPickerClient {
                            override fun onSessionOpened(session: EmbeddedPhotoPickerSession) {
                                if (isDisposed) {
                                    try {
                                        session.close()
                                    } catch (_: Throwable) {}
                                    return
                                }
                                activeSession = session
                                try {
                                    val pkg = session.surfacePackage
                                    if (pkg != null) {
                                        surfaceView.setChildSurfacePackage(pkg)
                                    }
                                    session.notifyVisibilityChanged(true)
                                    if (latestWidth > 0 && latestHeight > 0) {
                                        session.notifyResized(latestWidth, latestHeight)
                                    }
                                    isSessionReady = true
                                } catch (t: Throwable) {
                                    Sentry.captureException(t)
                                    onFallbackNeeded(t)
                                }
                            }

                            override fun onSessionError(throwable: Throwable) {
                                Sentry.captureException(throwable)
                                isSessionReady = false
                                onFallbackNeeded(throwable)
                            }

                            override fun onUriPermissionGranted(uris: MutableList<Uri>) {
                                if (uris.isEmpty()) return
                                val session = activeSession
                                onUrisGranted(uris.toList()) { toRevoke ->
                                    if (toRevoke.isNotEmpty()) {
                                        try {
                                            session?.requestRevokeUriPermission(toRevoke)
                                        } catch (_: Throwable) {}
                                    }
                                }
                            }

                            override fun onUriPermissionRevoked(uris: MutableList<Uri>) {
                                if (uris.isEmpty()) return
                                onUrisRevoked(uris.toList())
                            }

                            override fun onSelectionComplete() {
                                onSelectionComplete()
                            }
                        }

                        try {
                            provider.openSession(
                                hostToken,
                                displayId,
                                latestWidth,
                                latestHeight,
                                featureInfo,
                                mainExecutor,
                                client,
                            )
                        } catch (t: Throwable) {
                            opened = false
                            Sentry.captureException(t)
                            onFallbackNeeded(t)
                        }
                    }

                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            latestWidth = width
                            latestHeight = height
                            tryOpenOrResize()
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            w: Int,
                            h: Int,
                        ) {
                            latestWidth = w
                            latestHeight = h
                            tryOpenOrResize()
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            opened = false
                            isSessionReady = false
                            try {
                                activeSession?.notifyVisibilityChanged(false)
                                activeSession?.close()
                            } catch (_: Throwable) {}
                            activeSession = null
                        }
                    })
                }
            },
        )

        AnimatedVisibility(
            visible = !isSessionReady,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    color = cs.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = stringResource(R.string.media_picker_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}
