package org.visorlink.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.visorlink.app.ui.components.led.VlLedExpression
import org.visorlink.app.ui.components.led.VlLedFace
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.PI
import kotlin.math.sin

/**
 * Дружелюбный кибер-новогодний попап VisorLink:
 * - тёмный визор-экран (как LED-дисплей Forge) с голографической кибер-ёлкой из неоновых PCB-дорожек,
 *   интерактивной музыкальной гирляндой сверху и живой LED-мордочкой Линка в углу
 * - тёплый человеческий текст о том, что мы украсили приложение к праздникам
 */
@Composable
fun WinterThemePromoDialog(
    onEnable: () -> Unit,
    onDisable: () -> Unit,
) {
    val haptic = rememberHaptic()
    val tokens = VlTheme.tokens
    val isDark = tokens.isDark
    val reduceMotion = tokens.reduceMotion
    val isRu = !LocalConfiguration.current.locales[0].language.equals("en", ignoreCase = true)

    val cardBg = if (isDark) Color(0xFF0D141E) else Color(0xFFF5F9FD)
    val titleColor = if (isDark) Color(0xFFF0F8FF) else Color(0xFF0C1B2A)
    val bodyColor = if (isDark) Color(0xFFA4BDD4) else Color(0xFF425B73)
    val mutedColor = if (isDark) Color(0xFF637E96) else Color(0xFF748DA3)
    val secondaryBg = if (isDark) Color(0xFF172434) else Color(0xFFE3EDF6)
    val secondaryFg = if (isDark) Color(0xFFD2E4F4) else Color(0xFF1E354B)
    val cyberCyan = Color(0xFF3DF2FF)
    val cyberMint = Color(0xFF18F2B2)
    val primaryBg = if (isDark) Color(0xFF3DF2FF) else Color(0xFF0891B2)
    val primaryFg = if (isDark) Color(0xFF041821) else Color(0xFFFFFFFF)

    val cardBorder = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                cyberCyan.copy(alpha = 0.42f),
                cyberMint.copy(alpha = 0.18f),
                Color(0xFFFFD166).copy(alpha = 0.28f),
            )
        } else {
            listOf(
                Color(0xFF0891B2).copy(alpha = 0.28f),
                Color(0xFF0D9488).copy(alpha = 0.14f),
            )
        }
    )

    val pulse = if (!reduceMotion) {
        val t = rememberInfiniteTransition(label = "cyber_tree_anim")
        val p by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
            label = "pulse",
        )
        p
    } else 0.5f

    val breathe = if (!reduceMotion) {
        val t = rememberInfiniteTransition(label = "cyber_tree_breathe")
        val b by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(2400, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "breathe",
        )
        b
    } else 0.5f

    Dialog(
        onDismissRequest = onEnable,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 368.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = cardBg,
                border = BorderStroke(1.2.dp, cardBorder),
                shadowElevation = 28.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // ── Верхний кибер-визор с голографической ёлкой, гирляндой и живым Линком ──
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(206.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF060C14),
                                        Color(0xFF0A1624),
                                        Color(0xFF07101B),
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = cyberCyan.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(18.dp),
                            ),
                    ) {
                        // Canvas со scanlines, HUD-рамкой и голографической кибер-ёлкой
                        CyberTreeCanvas(
                            pulse = pulse,
                            breathe = breathe,
                            modifier = Modifier.fillMaxSize(),
                        )

                        // Интерактивная звенящая гирлянда прямо под верхним краем визора
                        WinterGarland(
                            enabled = true,
                            bulbCount = 9,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp),
                        )

                        // Статус-бейдж в левом нижнем углу визора
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF050B12).copy(alpha = 0.78f))
                                .border(0.8.dp, cyberCyan.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(cyberMint)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "HOLIDAY_OS // 2027",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = cyberCyan.copy(alpha = 0.9f),
                            )
                        }

                        // Живой Линк (LED-мордочка) — только в особых режимах (Protogen / Beast) без маскировки
                        if (VlTheme.tokens.led != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF050B12).copy(alpha = 0.85f))
                                    .border(0.8.dp, cyberCyan.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                VlLedFace(
                                    expression = VlLedExpression.PARTY,
                                    interactive = true,
                                    dot = 1.45.dp,
                                    gap = 0.45.dp,
                                    color = cyberCyan,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // ── Тёплый дружелюбный текст без сухих характеристик ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (isRu) {
                                "Принарядили VisorLink к праздникам!"
                            } else {
                                "Dressed up for the holidays!"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.5.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = titleColor,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (isRu) {
                                "Мы с Линком решили добавить зимнего уюта: развесили звенящие огоньки, впустили снег и зажгли северное сияние, чтобы переписываться в праздники было теплее."
                            } else {
                                "Link and the team decided to bring in some winter warmth: we strung up musical lights, let the snow fall and lit the northern glow to make holiday chats cozier."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.8.sp,
                                lineHeight = 19.5.sp,
                            ),
                            color = bodyColor,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(secondaryBg)
                                    .clickable {
                                        haptic.perform(HapticType.CLICK, true)
                                        onDisable()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isRu) "Как было" else "Keep classic",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryFg,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.32f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            if (isDark) {
                                                listOf(Color(0xFF3DF2FF), Color(0xFF22D3EE), Color(0xFF34D399))
                                            } else {
                                                listOf(Color(0xFF0891B2), Color(0xFF0284C7))
                                            }
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable {
                                        haptic.perform(HapticType.SUCCESS, true)
                                        WinterSoundSynth.playFestiveChord()
                                        WinterFxBus.triggerFireworks(count = 32)
                                        onEnable()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isRu) "Зажечь огни!" else "Light it up!",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryFg,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = if (isRu) {
                                "Переключить обратно можно в любой момент в Настройках"
                            } else {
                                "You can switch back anytime in Settings"
                            },
                            fontSize = 11.sp,
                            color = mutedColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Голографическая Кибер-Ёлка на экране визора:
 * - тонкие горизонтальные CRT-scanlines и угловые HUD-скобки
 * - светящаяся голографическая база-проектор снизу с конусом луча
 * - 4 яруса неоновых граней и PCB-дорожек (циан + кибер-мята) с бегущими импульсами тока
 * - светящиеся LED-узлы и острая 4-лучевая кибер-звезда на вершине
 */
@Composable
private fun CyberTreeCanvas(
    pulse: Float,
    breathe: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        val cyan = Color(0xFF3DF2FF)
        val mint = Color(0xFF18F2B2)
        val gold = Color(0xFFFFD166)
        val berry = Color(0xFFFF4D8D)

        // 1. Тонкие горизонтальные CRT scanlines на фоне визора
        val scanStep = 4.5f * density
        var sy = scanStep
        while (sy < h) {
            drawLine(
                color = cyan.copy(alpha = 0.028f),
                start = Offset(0f, sy),
                end = Offset(w, sy),
                strokeWidth = 1f,
            )
            sy += scanStep
        }

        // 2. Мягкое голографическое облако света позади ёлки
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    mint.copy(alpha = 0.16f + 0.05f * breathe),
                    cyan.copy(alpha = 0.10f),
                    Color.Transparent,
                ),
                center = Offset(cx, h * 0.52f),
                radius = h * 0.62f,
            ),
            radius = h * 0.62f,
            center = Offset(cx, h * 0.52f),
        )

        // 3. Голографический проектор у основания и конус проекции вверх
        val baseY = h * 0.86f
        val baseRx = 42f * density
        val baseRy = 8f * density

        val beamCone = Path().apply {
            moveTo(cx - baseRx * 0.7f, baseY)
            lineTo(cx - 56f * density, h * 0.76f)
            lineTo(cx, h * 0.19f)
            lineTo(cx + 56f * density, h * 0.76f)
            lineTo(cx + baseRx * 0.7f, baseY)
            close()
        }
        drawPath(
            path = beamCone,
            brush = Brush.verticalGradient(
                colors = listOf(
                    cyan.copy(alpha = 0.04f),
                    mint.copy(alpha = 0.09f),
                    cyan.copy(alpha = 0.18f),
                ),
                startY = h * 0.19f,
                endY = baseY,
            )
        )

        // Кольца голографической платформы
        drawOval(
            color = cyan.copy(alpha = 0.22f),
            topLeft = Offset(cx - baseRx * 1.15f, baseY - baseRy * 1.15f),
            size = Size(baseRx * 2.3f, baseRy * 2.3f),
            style = Stroke(
                width = 1f * density,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 4f * density), pulse * 20f * density),
            ),
        )
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(cyan.copy(alpha = 0.5f), mint.copy(alpha = 0.85f), cyan.copy(alpha = 0.5f)),
                startX = cx - baseRx,
                endX = cx + baseRx,
            ),
            topLeft = Offset(cx - baseRx, baseY - baseRy),
            size = Size(baseRx * 2f, baseRy * 2f),
            style = Stroke(width = 1.6f * density),
        )

        // Центральная энергетическая ось («ствол»-шина)
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(gold.copy(alpha = 0.7f), cyan.copy(alpha = 0.55f), mint.copy(alpha = 0.8f)),
                startY = h * 0.20f,
                endY = baseY,
            ),
            start = Offset(cx, h * 0.20f),
            end = Offset(cx, baseY),
            strokeWidth = 1.5f * density,
            cap = StrokeCap.Round,
        )

        // 4. Ярусы Кибер-Ёлки: острые неоновые шевроны с технологичными изломами и стеклянными гранями
        data class CyberTier(val topY: Float, val botY: Float, val halfW: Float, val notchW: Float)
        val tiers = listOf(
            CyberTier(h * 0.20f, h * 0.38f, 21f * density, 10f * density),
            CyberTier(h * 0.31f, h * 0.52f, 33f * density, 16f * density),
            CyberTier(h * 0.44f, h * 0.66f, 45f * density, 22f * density),
            CyberTier(h * 0.57f, h * 0.79f, 57f * density, 28f * density),
        )

        tiers.forEachIndexed { idx, tier ->
            val leftTip = Offset(cx - tier.halfW, tier.botY)
            val rightTip = Offset(cx + tier.halfW, tier.botY)
            val leftNotch = Offset(cx - tier.notchW, tier.botY - 5f * density)
            val rightNotch = Offset(cx + tier.notchW, tier.botY - 5f * density)
            val apex = Offset(cx, tier.topY)

            // Полупрозрачная голографическая грань яруса
            val fillPath = Path().apply {
                moveTo(apex.x, apex.y)
                lineTo(leftTip.x, leftTip.y)
                lineTo(leftNotch.x, leftNotch.y)
                lineTo(cx, tier.botY + 2f * density)
                lineTo(rightNotch.x, rightNotch.y)
                lineTo(rightTip.x, rightTip.y)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        cyan.copy(alpha = 0.06f),
                        mint.copy(alpha = 0.16f),
                    ),
                    startY = tier.topY,
                    endY = tier.botY,
                ),
            )

            // Внешнее мягкое неоновое свечение контура
            val wire = Path().apply {
                moveTo(leftNotch.x, leftNotch.y)
                lineTo(leftTip.x, leftTip.y)
                lineTo(apex.x, apex.y)
                lineTo(rightTip.x, rightTip.y)
                lineTo(rightNotch.x, rightNotch.y)
            }
            val tierBrush = Brush.horizontalGradient(
                colors = if (idx % 2 == 0) {
                    listOf(cyan, mint, cyan)
                } else {
                    listOf(mint, cyan, gold.copy(alpha = 0.9f))
                },
                startX = leftTip.x,
                endX = rightTip.x,
            )
            drawPath(
                path = wire,
                color = mint.copy(alpha = 0.25f),
                style = Stroke(width = 4.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = wire,
                brush = tierBrush,
                style = Stroke(width = 1.7f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Внутренние PCB-дорожки (circuit traces) на ярусе
            val traceY = (tier.topY + tier.botY) * 0.54f
            val traceW = tier.halfW * 0.52f
            val dir = if (idx % 2 == 0) 1f else -1f
            val p1 = Offset(cx, traceY - 4f * density)
            val p2 = Offset(cx + dir * traceW * 0.6f, traceY + 2f * density)
            val p3 = Offset(cx + dir * traceW, traceY + 2f * density)
            val tracePath = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
            }
            drawPath(
                path = tracePath,
                color = cyan.copy(alpha = 0.55f),
                style = Stroke(width = 1.1f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Светящиеся LED-пины (игрушки) на кончиках дорожек и крыльев
            val nodeColor = when (idx % 3) {
                0 -> gold
                1 -> berry
                else -> cyan
            }
            val nodeGlow = 0.55f + 0.45f * ((sin((pulse * 2f * PI.toFloat()) + idx * 1.4f) + 1f) * 0.5f)
            drawLedPin(p3, nodeColor, nodeGlow, 2.5f * density)
            drawLedPin(leftTip, if (idx % 2 == 0) cyan else gold, 0.75f, 2.1f * density)
            drawLedPin(rightTip, if (idx % 2 == 0) gold else berry, 0.75f, 2.1f * density)
        }

        // Бегущий вверх по центральной шине световой импульс энергии
        val packetY = baseY - ((pulse * 1.25f) % 1f) * (baseY - h * 0.20f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, cyan.copy(alpha = 0.7f), Color.Transparent),
                center = Offset(cx, packetY),
                radius = 7f * density,
            ),
            radius = 7f * density,
            center = Offset(cx, packetY),
        )

        // 5. Неоновая 4-лучевая Кибер-Звезда на вершине с вращающимся прицельным кольцом
        val starCenter = Offset(cx, h * 0.19f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(gold.copy(alpha = 0.55f + 0.25f * breathe), cyan.copy(alpha = 0.18f), Color.Transparent),
                center = starCenter,
                radius = 20f * density,
            ),
            radius = 20f * density,
            center = starCenter,
        )
        rotate(degrees = pulse * 360f, pivot = starCenter) {
            drawCircle(
                color = gold.copy(alpha = 0.42f),
                radius = 10.5f * density,
                center = starCenter,
                style = Stroke(
                    width = 0.9f * density,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * density, 4f * density)),
                ),
            )
        }
        val srLong = (9.5f + 2f * breathe) * density
        val srShort = 2.4f * density
        val starPath = Path().apply {
            moveTo(starCenter.x, starCenter.y - srLong)
            lineTo(starCenter.x + srShort, starCenter.y - srShort)
            lineTo(starCenter.x + srLong, starCenter.y)
            lineTo(starCenter.x + srShort, starCenter.y + srShort)
            lineTo(starCenter.x, starCenter.y + srLong)
            lineTo(starCenter.x - srShort, starCenter.y + srShort)
            lineTo(starCenter.x - srLong, starCenter.y)
            lineTo(starCenter.x - srShort, starCenter.y - srShort)
            close()
        }
        drawPath(starPath, color = gold)
        drawCircle(Color.White, radius = 2.2f * density, center = starCenter)

        // 6. Парящие голографические пиксели вокруг кибер-ёлки
        val pixels = listOf(
            Triple(-68f, 0.36f, cyan),
            Triple(64f, 0.30f, gold),
            Triple(-52f, 0.62f, mint),
            Triple(72f, 0.56f, berry),
            Triple(-36f, 0.24f, gold),
            Triple(42f, 0.23f, cyan),
        )
        pixels.forEachIndexed { i, (dx, baseFy, c) ->
            val floatFy = baseFy - ((pulse + i * 0.17f) % 1f) * 0.10f
            val alpha = sin(((pulse + i * 0.17f) % 1f) * PI.toFloat()).coerceIn(0.15f, 0.85f)
            val px = cx + dx * density
            val py = h * floatFy
            val s = 2.6f * density
            drawRoundRect(
                color = c.copy(alpha = alpha),
                topLeft = Offset(px - s * 0.5f, py - s * 0.5f),
                size = Size(s, s),
                cornerRadius = CornerRadius(0.7f * density, 0.7f * density),
            )
        }
    }
}

private fun DrawScope.drawLedPin(center: Offset, color: Color, intensity: Float, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.55f * intensity), Color.Transparent),
            center = center,
            radius = radius * 3.2f,
        ),
        radius = radius * 3.2f,
        center = center,
    )
    drawCircle(color = color.copy(alpha = intensity), radius = radius, center = center)
    drawCircle(color = Color.White.copy(alpha = 0.8f * intensity), radius = radius * 0.42f, center = center)
}
