package org.visorlink.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.visorlink.app.R
import org.visorlink.app.ui.theme.BiolumeBrandStyle
import org.visorlink.app.ui.theme.VlTheme

/**
 * Название приложения.
 *
 * В Biolume рендерится Space Grotesk — единственное место, где эта гарнитура
 * применяется: в ней нет кириллицы, а `app_name` («VisorLink») латинский в обеих
 * локалях и не переводится. Остальной интерфейс идёт на Inter, см. `Type.kt`.
 *
 * В MATERIAL3 — обычный `headlineLarge`, чтобы «чистая» тема осталась чистой.
 */
@Composable
fun VlBrandText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
) {
    val tokens = VlTheme.tokens
    val style = if (tokens.isBiolume) BiolumeBrandStyle else MaterialTheme.typography.headlineLarge

    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = if (fontSize != TextUnit.Unspecified) style.copy(fontSize = fontSize) else style,
        textAlign = textAlign,
    )
}

/**
 * Векторный логотип VisorLink из верхнего слоя адаптивной иконки (`ic_launcher_foreground`).
 * Увеличивает саму маску, компенсируя safe-zone (scaleX/Y = 0.58 и смещение группы в XML),
 * чтобы знак был крупным и не обрезался границами адаптивной иконки.
 */
@Composable
fun VlBrandLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .requiredSize(size * 1.92f)
                .graphicsLayer {
                    translationX = -size.toPx() * 0.04f
                    translationY = size.toPx() * 0.04f
                },
        )
    }
}

/**
 * Название приложения в шапке экрана. В Biolume — фирменный вордмарк, в Forge —
 * Unbounded Light (titleLarge), в остальных темах — жирный заголовок панели.
 */
@Composable
fun VlBarBrandText(
    text: String,
    modifier: Modifier = Modifier,
) {
    val tokens = VlTheme.tokens
    if (tokens.isBiolume) {
        VlBrandText(
            text = text,
            modifier = modifier,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
        )
    } else {
        Text(
            text = text,
            modifier = modifier,
            style = if (tokens.isForge) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
