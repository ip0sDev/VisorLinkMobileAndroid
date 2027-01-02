package org.visorlink.app.ui.screens.auth

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.visorlink.app.R

private const val TURNSTILE_BRIDGE_URL = "https://visorlink.org/turnstile-bridge"

/**
 * Диалог прохождения Cloudflare Turnstile для standalone-сборок (GitHub / Ipos Store),
 * когда Play Integrity App Check недоступен. Загружает страницу-мост на visorlink.org
 * и возвращает одноразовый токен через JavascriptInterface.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TurnstileChallengeDialog(
    onToken: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var completed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = cs.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.auth_turnstile_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val host = request?.url?.host.orEmpty().lowercase()
                                    val allowed = host == "visorlink.org" || host.endsWith(".visorlink.org") || host.endsWith("cloudflare.com")
                                    return !allowed
                                }
                            }
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun onToken(token: String?) {
                                        val clean = token?.trim().orEmpty()
                                        if (clean.isNotEmpty() && !completed) {
                                            completed = true
                                            post { onToken(clean) }
                                        }
                                    }

                                    @JavascriptInterface
                                    fun onError(reason: String?) {
                                        // Оставляем окно открытым — пользователь видит сообщение и может закрыть
                                    }
                                },
                                "VisorLinkTurnstile",
                            )
                            loadUrl(TURNSTILE_BRIDGE_URL)
                        }
                    },
                )
            }
        }
    }
}
