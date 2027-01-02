package org.visorlink.app.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.visorlink.app.R
import org.visorlink.app.data.idcard.IdCard
import org.visorlink.app.data.idcard.IdCardPosition
import org.visorlink.app.data.idcard.IdCardRules
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.idcard.IdSkinRules
import org.visorlink.app.data.repository.IdCardRepository
import org.visorlink.app.data.repository.IdCardState
import org.visorlink.app.data.repository.IdSkinsState
import org.visorlink.app.ui.components.VlDialogButton
import org.visorlink.app.ui.components.VlSegmentedControl
import org.visorlink.app.ui.components.VlSettingsSection
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.idcard.LocalIdCardHdrEnabled
import org.visorlink.app.ui.components.idcard.VlIdCard
import org.visorlink.app.ui.idcard.EditionChip
import org.visorlink.app.ui.idcard.IdSkinInventory
import org.visorlink.app.ui.idcard.IdSkinThumb
import org.visorlink.app.ui.idcard.MaskSection
import org.visorlink.app.ui.idcard.ModeOption
import org.visorlink.app.ui.idcard.QuietLink
import org.visorlink.app.ui.idcard.SpeciesField
import org.visorlink.app.ui.idcard.formatWait
import org.visorlink.app.ui.idcard.idCardAccent
import org.visorlink.app.ui.idcard.idCardEmojis
import org.visorlink.app.ui.idcard.idCardPerson
import org.visorlink.app.ui.idcard.rememberCountdown
import org.visorlink.app.ui.idcard.skinErrorText
import org.visorlink.app.ui.idcard.wearer
import org.visorlink.app.ui.theme.IdCardMaterials
import org.visorlink.app.ui.theme.VlTheme
import org.visorlink.app.utils.HapticType
import org.visorlink.app.utils.rememberHaptic
import kotlin.math.absoluteValue
import kotlin.math.max

private enum class IdSettingsTab(val label: String, val icon: ImageVector) {
    MODE("Режим", Icons.Default.Tune),
    SKINS("Скины", Icons.Default.AutoAwesome),
    PUBLIC("Визитка", Icons.Default.Link)
}

/**
 * Настройки ID-карты (спека §6).
 * Под флагом design_m3e_refresh — карусель карт с пререндером и единым загрузочным экраном,
 * плавный свайп между скинами (гироскоп активен только у центральной карты),
 * и унифицированные вкладки-пилюли (Режим / Скины / Визитка).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdCardSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: IdCardSettingsViewModel = koinViewModel(),
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val cardState by viewModel.card.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val uiExperiment = true
    val isM3E = true

    Scaffold(
        containerColor = cs.background,
        topBar = {
            VlTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.idcard_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = if (uiExperiment && isM3E) FontWeight.Black else FontWeight.Bold
                    )
                },
                navigationIcon = {
                    org.visorlink.app.ui.components.VlTopAppBarButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        val card = (cardState as? IdCardState.Ready)?.card
        val me = profile
        if (cardState !is IdCardState.Ready || me == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                when (cardState) {
                    is IdCardState.Ready -> Text(stringResource(R.string.idcard_tab_no_card))
                    IdCardState.Unavailable, IdCardState.Denied -> Text(stringResource(R.string.idcard_load_failed), color = cs.onSurfaceVariant)
                    else -> {
                        if (uiExperiment) {
                            IdCardLoadingSkeleton()
                        } else {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
            return@Scaffold
        }
        if (card == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.idcard_tab_no_card), color = cs.onSurfaceVariant)
            }
            return@Scaffold
        }

        var showSpecial by rememberSaveable { mutableStateOf(false) }
        var speciesDraft by rememberSaveable(card.species, card.mode) { mutableStateOf<String?>(null) }
        val special = card.mode.isSpecial
        val speciesValue = speciesDraft ?: card.species.orEmpty()
        val speciesDirty = special && speciesValue.trim() != card.species.orEmpty()
        val modeLeft = rememberCountdown(max(IdCardRules.modeAvailableAt(card), ui.serverWaitUntil))

        if (uiExperiment) {
            val tokens = VlTheme.tokens
            val reduceMotion = tokens.reduceMotion
            val isDark = cs.surface.luminance() < 0.5f
            val cardBg = if (isM3E) cs.surfaceContainerLow else cs.surfaceContainer.copy(alpha = if (isDark) 0.78f else 0.90f)
            val cardShape = RoundedCornerShape(if (isM3E) 26.dp else 22.dp)
            val cardBorder = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.45f))
            val pillShape = RoundedCornerShape(50)
            val haptic = rememberHaptic()

            val repo: IdCardRepository = koinInject()
            val skinsState by remember(me.uid) { repo.skinsFlow(me.uid) }.collectAsStateWithLifecycle(initialValue = IdSkinsState.Loading)
            val rawSkins = (skinsState as? IdSkinsState.Ready)?.skins.orEmpty()
            val inventoryItems = remember(card, rawSkins) { IdSkinRules.inventoryOf(card, rawSkins) }
            val equippedId = remember(card, inventoryItems) { IdSkinRules.equippedId(card, inventoryItems) }
            val wearer = remember(card, me) { card.wearer(me) }
            val person = remember(me) { me.idCardPerson() }
            val scope = rememberCoroutineScope()
            val context = androidx.compose.ui.platform.LocalContext.current
            val hdrPrefs = remember { context.getSharedPreferences("idcard_prefs", android.content.Context.MODE_PRIVATE) }
            var hdrEnabled by remember { mutableStateOf(hdrPrefs.getBoolean("hdr_enabled", true)) }
            var inspectSkinId by remember { mutableStateOf<String?>(null) }

            if (skinsState is IdSkinsState.Loading) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    IdCardLoadingSkeleton()
                }
                return@Scaffold
            }

            val totalPages = if (inventoryItems.isNotEmpty()) inventoryItems.size else 1
            val initialPage = remember(inventoryItems.isNotEmpty(), equippedId) {
                inventoryItems.indexOfFirst { it.id == equippedId }.coerceAtLeast(0)
            }
            val pagerState = rememberPagerState(initialPage = initialPage) { totalPages }
            val railState = rememberLazyListState()
            var equippingId by remember { mutableStateOf<String?>(null) }
            var equipError by remember { mutableStateOf<String?>(null) }
            var activeTab by rememberSaveable { mutableStateOf(IdSettingsTab.MODE) }

            // Тактильный щелчок барабана + авто-подкрутка нижней ленты-индекса
            var lastSettledPage by remember { mutableIntStateOf(pagerState.settledPage) }
            LaunchedEffect(pagerState.settledPage) {
                if (pagerState.settledPage != lastSettledPage) {
                    lastSettledPage = pagerState.settledPage
                    haptic.perform(HapticType.SELECTION)
                }
                if (inventoryItems.size > 1 && pagerState.settledPage in inventoryItems.indices) {
                    railState.animateScrollToItem((pagerState.settledPage - 1).coerceAtLeast(0))
                }
            }

            val activeSkin = inventoryItems.getOrNull(pagerState.settledPage)
            val glowTargetColor = activeSkin?.let { IdCardMaterials.edition(it.edition) } ?: cs.primary
            val drumGlowColor by animateColorAsState(
                targetValue = glowTargetColor,
                animationSpec = if (reduceMotion) snap() else tween(420, easing = FastOutSlowInEasing),
                label = "drum_ambient_glow"
            )
            val settledPage by remember(pagerState) { derivedStateOf { pagerState.settledPage } }
            val isDrumScrolling by remember(pagerState) { derivedStateOf { pagerState.isScrollInProgress } }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── 3D Cover-Flow барабан ID-карт (в памяти до 5 карт в 3D-дуге) ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(
                                        drumGlowColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, size.height * 0.34f),
                                    radius = size.width * 0.78f,
                                )
                            )
                        }
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = if (totalPages > 1) 46.dp else 28.dp),
                        pageSpacing = if (totalPages > 1) (-30).dp else 0.dp,
                        beyondViewportPageCount = 2,
                        key = { page -> inventoryItems.getOrNull(page)?.id ?: "default_card" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) { page ->
                        val isSettledCenter = page == settledPage
                        val pageZ by remember(pagerState, page) {
                            derivedStateOf {
                                val off = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                                10f - off.coerceAtMost(2.5f) * 3.5f
                            }
                        }
                        val skin = inventoryItems.getOrNull(page)
                        val pageGlow = remember(skin, cs.primary) {
                            skin?.let { IdCardMaterials.edition(it.edition) } ?: cs.primary
                        }

                        CompositionLocalProvider(LocalIdCardHdrEnabled provides hdrEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(pageZ)
                                    .then(
                                        if (!isSettledCenter) {
                                            Modifier.clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                haptic.perform(HapticType.CLICK)
                                                scope.launch { pagerState.animateScrollToPage(page) }
                                            }
                                        } else Modifier
                                    )
                                    .graphicsLayer {
                                        // Чтение offset СТРОГО в фазе отрисовки — ноль лишних рекомпозиций при 3D-вращении
                                        val signedOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                            .coerceIn(-2f, 2f)
                                        val absOffset = signedOffset.absoluteValue
                                        val nearT = absOffset.coerceAtMost(1f)
                                        val farT = (absOffset - 1f).coerceIn(0f, 1f)
                                        val scale = lerp(1f, 0.80f, nearT) * lerp(1f, 0.84f, farT)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = lerp(1f, 0.78f, nearT) * lerp(1f, 0.45f, farT)
                                        clip = false
                                        if (!reduceMotion) {
                                            // Вогнутый 3D Cover-Flow: боковые карты повёрнуты лицом к зрителю
                                            rotationY = -signedOffset.coerceIn(-1.5f, 1.5f) * 34f
                                            rotationX = absOffset.coerceAtMost(1.2f) * 5.5f
                                            rotationZ = -signedOffset.coerceIn(-1.5f, 1.5f) * 2.4f
                                            translationY = (absOffset * 12.dp.toPx()) + (absOffset * absOffset * 5.dp.toPx())
                                            translationX = -signedOffset * 10.dp.toPx()
                                            cameraDistance = 12f * density
                                        }
                                    }
                                    .padding(bottom = 18.dp)
                                    .drawBehind {
                                        // Парящая 3D-тень / светящийся подиум под картой
                                        val off = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                            .absoluteValue.coerceAtMost(1.2f)
                                        val shadowAlpha = (1f - off * 0.75f).coerceIn(0f, 1f)
                                        if (shadowAlpha > 0.02f) {
                                            val w = size.width * 0.78f * (1f - off * 0.18f)
                                            val h = 18.dp.toPx()
                                            val left = (size.width - w) / 2f
                                            val top = size.height - h * 0.85f
                                            drawOval(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        pageGlow.copy(alpha = (if (isDark) 0.34f else 0.22f) * shadowAlpha),
                                                        Color.Black.copy(alpha = (if (isDark) 0.42f else 0.16f) * shadowAlpha),
                                                        Color.Transparent,
                                                    ),
                                                    center = Offset(size.width / 2f, top + h / 2f),
                                                    radius = w * 0.55f,
                                                ),
                                                topLeft = Offset(left, top),
                                                size = Size(w, h),
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (skin != null) {
                                    IdSkinThumb(
                                        look = skin.look,
                                        wearer = wearer,
                                        person = person,
                                        mintedAt = skin.mintedAt,
                                        interactive = isSettledCenter,
                                        gyroEnabled = isSettledCenter && !isDrumScrolling,
                                        width = 296.dp,
                                    )
                                } else {
                                    VlIdCard(
                                        card = card,
                                        person = person,
                                        width = 296.dp,
                                        accent = me.idCardAccent(),
                                        emojis = me.idCardEmojis(),
                                        interactive = isSettledCenter,
                                        gyroEnabled = isSettledCenter && !isDrumScrolling,
                                    )
                                }
                            }
                        }
                    }

                    // ── Лёгкая лента-индекс барабана (БЕЗ рендера мини-карт, мгновенный прыжок) ──
                    if (totalPages > 1) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val dotCount = totalPages.coerceAtMost(9)
                                val activeDot = if (totalPages <= 9) {
                                    settledPage
                                } else {
                                    ((settledPage.toFloat() / (totalPages - 1).coerceAtLeast(1)) * (dotCount - 1)).toInt()
                                }
                                repeat(dotCount) { idx ->
                                    val selected = idx == activeDot
                                    val dotW by animateDpAsState(
                                        targetValue = if (selected) 22.dp else 6.dp,
                                        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.68f, stiffness = 460f),
                                        label = "drum_dot_w_$idx"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) drumGlowColor else cs.outlineVariant.copy(alpha = 0.55f),
                                        animationSpec = if (reduceMotion) snap() else tween(200),
                                        label = "drum_dot_c_$idx"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(dotW)
                                            .clip(pillShape)
                                            .background(dotColor)
                                    )
                                }
                            }

                            LazyRow(
                                state = railState,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(
                                    items = inventoryItems,
                                    key = { _, s -> "rail_${s.id}" }
                                ) { idx, skin ->
                                    val selected = idx == settledPage
                                    val equipped = skin.id == equippedId
                                    val ed = IdCardMaterials.edition(skin.edition)
                                    val chipInteraction = remember { MutableInteractionSource() }
                                    val chipPressed by chipInteraction.collectIsPressedAsState()
                                    val chipScale by animateFloatAsState(
                                        targetValue = if (chipPressed) 0.92f else 1f,
                                        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.62f, stiffness = 480f),
                                        label = "rail_chip_scale_$idx"
                                    )
                                    val chipBg by animateColorAsState(
                                        targetValue = if (selected) ed.copy(alpha = if (isDark) 0.28f else 0.18f) else cardBg,
                                        animationSpec = if (reduceMotion) snap() else tween(180),
                                        label = "rail_chip_bg_$idx"
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = chipScale
                                                scaleY = chipScale
                                            }
                                            .clickable(
                                                interactionSource = chipInteraction,
                                                indication = null,
                                            ) {
                                                haptic.perform(HapticType.CLICK)
                                                scope.launch { pagerState.animateScrollToPage(idx) }
                                            },
                                        shape = pillShape,
                                        color = chipBg,
                                        border = BorderStroke(
                                            if (selected) 1.25.dp else 0.75.dp,
                                            if (selected) ed else cs.outlineVariant.copy(alpha = 0.40f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(ed)
                                            )
                                            Text(
                                                text = skin.serial.takeLast(4),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                fontWeight = if (selected || equipped) FontWeight.Bold else FontWeight.Medium,
                                                color = cs.onSurface,
                                                maxLines = 1
                                            )
                                            if (equipped) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = tokens.status.success,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Плашка выбранной карты с AnimatedContent и действиями ──
                    if (activeSkin != null) {
                        val isEquipped = activeSkin.id == equippedId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            border = cardBorder
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedContent(
                                    targetState = activeSkin,
                                    transitionSpec = {
                                        if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                                        else (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                            (slideOutVertically(tween(130)) { -it / 3 } + fadeOut(tween(120)))
                                    },
                                    modifier = Modifier.weight(1f),
                                    label = "active_skin_meta"
                                ) { skin ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            EditionChip(skin.edition)
                                            Text(
                                                text = "${settledPage + 1} / $totalPages",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                            )
                                        }
                                        Text(
                                            text = skin.serial,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Кнопка подробностей/продажи (открывает IdSkinSheet во вкладке Скины)
                                FilledTonalIconButton(
                                    onClick = {
                                        haptic.perform(HapticType.CLICK)
                                        activeTab = IdSettingsTab.SKINS
                                        inspectSkinId = activeSkin.id
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreHoriz,
                                        contentDescription = "Подробнее о карте",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                AnimatedContent(
                                    targetState = isEquipped,
                                    transitionSpec = {
                                        if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                                        else (scaleIn(spring(dampingRatio = 0.65f, stiffness = 460f), initialScale = 0.8f) + fadeIn(tween(150))) togetherWith
                                            (scaleOut(tween(100), targetScale = 0.85f) + fadeOut(tween(100)))
                                    },
                                    label = "active_skin_equip_btn"
                                ) { eq ->
                                    if (eq) {
                                        Surface(
                                            shape = pillShape,
                                            color = tokens.status.success.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = tokens.status.success,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Надета",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.status.success
                                                )
                                            }
                                        }
                                    } else {
                                        val busyEquip = equippingId != null
                                        Button(
                                            onClick = {
                                                haptic.perform(HapticType.SELECTION)
                                                equipError = null
                                                equippingId = activeSkin.id
                                                scope.launch {
                                                    try {
                                                        repo.equipSkin(activeSkin.id)
                                                    } catch (e: Exception) {
                                                        equipError = e.message ?: "Не удалось надеть скин"
                                                    } finally {
                                                        equippingId = null
                                                    }
                                                }
                                            },
                                            enabled = !busyEquip,
                                            shape = pillShape,
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            if (equippingId == activeSkin.id) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = cs.onPrimary
                                                )
                                            } else {
                                                Text(
                                                    text = "Надеть",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    equipError?.let {
                        Text(
                            text = it,
                            color = cs.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // ── Вкладки-пилюли (Режим / Скины / Визитка) ──────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(pillShape)
                        .background(cs.surfaceContainerHigh)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IdSettingsTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        val tabInteraction = remember { MutableInteractionSource() }
                        val tabPressed by tabInteraction.collectIsPressedAsState()
                        val tabScale by animateFloatAsState(
                            targetValue = if (tabPressed) 0.94f else 1f,
                            animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.65f, stiffness = 480f),
                            label = "id_tab_scale_${tab.name}"
                        )
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) cs.primary else Color.Transparent,
                            animationSpec = if (reduceMotion) snap() else tween(200),
                            label = "id_tab_bg_${tab.name}"
                        )
                        val tabFg by animateColorAsState(
                            targetValue = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                            animationSpec = if (reduceMotion) snap() else tween(200),
                            label = "id_tab_fg_${tab.name}"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
                                .clip(pillShape)
                                .background(tabBg)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = null,
                                ) {
                                    if (!isSelected) haptic.perform(HapticType.TAB_SWITCH)
                                    activeTab = tab
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = tabFg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tabFg,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // ── Плавное переключение содержимого вкладок ──────────────────
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        if (reduceMotion) EnterTransition.None togetherWith ExitTransition.None
                        else {
                            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { dir * (it / 10) } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -dir * (it / 12) } + fadeOut(tween(130)))
                        }
                    },
                    label = "id_settings_tab_content"
                ) { tab ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when (tab) {
                    IdSettingsTab.MODE -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = cardShape,
                            color = cardBg,
                            border = cardBorder
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.idcard_tab_mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                )
                                val modes = if (showSpecial || special) IdMode.entries else listOf(IdMode.STANDARD)
                                modes.forEach { m ->
                                    ModeOption(
                                        mode = m,
                                        desc = stringResource(
                                            when (m) {
                                                IdMode.STANDARD -> R.string.idcard_tab_desc_standard
                                                IdMode.PROTOGEN -> R.string.idcard_tab_desc_protogen
                                                IdMode.BEAST -> R.string.idcard_tab_desc_beast
                                            },
                                        ),
                                        selected = card.mode == m,
                                        enabled = !ui.busy && (card.mode == m || modeLeft == 0L),
                                        onClick = { if (card.mode != m) viewModel.setMode(m, card.mode, speciesValue) { speciesDraft = null } },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (!showSpecial && !special) {
                                    QuietLink(stringResource(R.string.idcard_tab_show_special)) { showSpecial = true }
                                }
                                if (modeLeft > 0) {
                                    Text(
                                        stringResource(R.string.idcard_tab_mode_wait, formatWait(modeLeft)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                if (special) {
                                    SpeciesField(
                                        mode = card.mode,
                                        value = speciesValue,
                                        onChange = { speciesDraft = it.take(IdCardRules.SPECIES_MAX) },
                                        modifier = Modifier.fillMaxWidth(),
                                        trailing = {
                                            VlDialogButton(
                                                onClick = { viewModel.saveSpecies(card.mode, speciesValue) { speciesDraft = null } },
                                                enabled = !ui.busy && speciesDirty && modeLeft == 0L,
                                                isPrimary = true,
                                            ) { Text(stringResource(R.string.idcard_tab_save)) }
                                        },
                                    )
                                }
                            }
                        }

                        // Эффекты карты (HDR-блики и голографический блеск)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = cardShape,
                            color = cardBg,
                            border = cardBorder,
                            onClick = {
                                val next = !hdrEnabled
                                hdrEnabled = next
                                hdrPrefs.edit().putBoolean("hdr_enabled", next).apply()
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "HDR-блики и голограмма",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "Яркий перелив и блики при наклоне карты",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = hdrEnabled,
                                    onCheckedChange = { next ->
                                        hdrEnabled = next
                                        hdrPrefs.edit().putBoolean("hdr_enabled", next).apply()
                                    }
                                )
                            }
                        }

                        // Место карты в профиле
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = cardShape,
                            color = cardBg,
                            border = cardBorder
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.idcard_position_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                val positions = IdCardPosition.entries
                                val selectedPos = positions.indexOf(IdCardPosition.of(me.customization))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(pillShape)
                                        .background(cs.surfaceContainerHigh)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    positions.forEachIndexed { idx, pos ->
                                        val selected = idx == selectedPos
                                        val label = stringResource(
                                            when (pos) {
                                                IdCardPosition.TOP -> R.string.idcard_position_top
                                                IdCardPosition.AFTER_HEADER -> R.string.idcard_position_after_header
                                                IdCardPosition.BOTTOM -> R.string.idcard_position_bottom
                                            }
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(pillShape)
                                                .background(if (selected) cs.primary else Color.Transparent)
                                                .clickable { viewModel.setPosition(pos) }
                                                .padding(vertical = 9.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (special || org.visorlink.app.ui.idcard.LocalIdModeState.current.mask.active) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = cardShape,
                                color = cardBg,
                                border = cardBorder
                            ) {
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = stringResource(R.string.idcard_mask_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                    MaskSection(Modifier.padding(vertical = 6.dp))
                                }
                            }
                        }
                    }

                    IdSettingsTab.SKINS -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = cardShape,
                            color = cardBg,
                            border = cardBorder
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                IdSkinInventory(
                                    card = card,
                                    profile = me,
                                    skinsStateOverride = skinsState,
                                    showGrid = false,
                                    externalOpenSkinId = inspectSkinId,
                                    onExternalOpenDismiss = { inspectSkinId = null },
                                    activeSkinIndex = settledPage,
                                    onJumpToSkin = { idx ->
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                                )
                            }
                        }
                    }

                    IdSettingsTab.PUBLIC -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = cardShape,
                            color = cardBg,
                            border = cardBorder
                        ) {
                            PublicCardSection(card = card, viewModel = viewModel)
                        }
                    }
                }
                }
                }

                ui.error?.let {
                    Text(
                        skinErrorText(it),
                        color = cs.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
            }
            return@Scaffold
        }

        // ── Прежний UI (при выключенном design_m3e_refresh) ───────────────────
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
        ) {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                VlIdCard(card, me.idCardPerson(), width = 320.dp, accent = me.idCardAccent(), emojis = me.idCardEmojis())
            }

            VlSettingsSection(title = stringResource(R.string.idcard_tab_mode)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val modes = if (showSpecial || special) IdMode.entries else listOf(IdMode.STANDARD)
                    modes.forEach { m ->
                        ModeOption(
                            mode = m,
                            desc = stringResource(
                                when (m) {
                                    IdMode.STANDARD -> R.string.idcard_tab_desc_standard
                                    IdMode.PROTOGEN -> R.string.idcard_tab_desc_protogen
                                    IdMode.BEAST -> R.string.idcard_tab_desc_beast
                                },
                            ),
                            selected = card.mode == m,
                            enabled = !ui.busy && (card.mode == m || modeLeft == 0L),
                            onClick = { if (card.mode != m) viewModel.setMode(m, card.mode, speciesValue) { speciesDraft = null } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (!showSpecial && !special) {
                        QuietLink(stringResource(R.string.idcard_tab_show_special)) { showSpecial = true }
                    }
                    if (modeLeft > 0) {
                        Text(stringResource(R.string.idcard_tab_mode_wait, formatWait(modeLeft)), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    if (special) {
                        SpeciesField(
                            mode = card.mode,
                            value = speciesValue,
                            onChange = { speciesDraft = it.take(IdCardRules.SPECIES_MAX) },
                            modifier = Modifier.fillMaxWidth(),
                            trailing = {
                                VlDialogButton(
                                    onClick = { viewModel.saveSpecies(card.mode, speciesValue) { speciesDraft = null } },
                                    enabled = !ui.busy && speciesDirty && modeLeft == 0L,
                                    isPrimary = true,
                                ) { Text(stringResource(R.string.idcard_tab_save)) }
                            },
                        )
                    }
                }
            }

            VlSettingsSection(title = stringResource(R.string.idskin_title)) {
                IdSkinInventory(card = card, profile = me)
            }

            VlSettingsSection(title = stringResource(R.string.public_card_title)) {
                PublicCardSection(card = card, viewModel = viewModel)
            }

            if (special || org.visorlink.app.ui.idcard.LocalIdModeState.current.mask.active) {
                VlSettingsSection(title = stringResource(R.string.idcard_mask_title)) {
                    MaskSection(Modifier.padding(vertical = 12.dp))
                }
            }

            VlSettingsSection(title = stringResource(R.string.idcard_position_title)) {
                val positions = IdCardPosition.entries
                VlSegmentedControl(
                    labels = positions.map {
                        stringResource(
                            when (it) {
                                IdCardPosition.TOP -> R.string.idcard_position_top
                                IdCardPosition.AFTER_HEADER -> R.string.idcard_position_after_header
                                IdCardPosition.BOTTOM -> R.string.idcard_position_bottom
                            },
                        )
                    },
                    selectedIndex = positions.indexOf(IdCardPosition.of(me.customization)),
                    onSelected = { viewModel.setPosition(positions[it]) },
                    modifier = Modifier.padding(16.dp),
                )
            }

            ui.error?.let {
                Text(
                    skinErrorText(it),
                    color = cs.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun IdCardLoadingSkeleton() {
    val cs = MaterialTheme.colorScheme
    val reduceMotion = VlTheme.tokens.reduceMotion
    val pulse = if (reduceMotion) 0.5f else {
        rememberInfiniteTransition(label = "idcard_skeleton")
            .animateFloat(
                initialValue = 0.25f,
                targetValue = 0.72f,
                animationSpec = infiniteRepeatable(
                    animation = tween(950, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "idcard_skeleton_pulse",
            ).value
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.586f)
                .graphicsLayer { alpha = 0.65f + 0.35f * pulse },
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        cs.primary.copy(alpha = 0.20f + 0.28f * pulse),
                        cs.outlineVariant.copy(alpha = 0.22f)
                    )
                )
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    strokeWidth = 3.dp,
                    color = cs.primary
                )
            }
        }
        Text(
            text = "Подготовка ID-карт…",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = cs.onSurfaceVariant
        )
    }
}

/** «Моя визитка» (спека ANDROID_AUTH_2FA_ACCENT_SPEC.md, часть 6): публикация, снятие, ссылка. */
@Composable
private fun PublicCardSection(card: IdCard, viewModel: IdCardSettingsViewModel) {
    val state by viewModel.publicCard.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val published = card.publicCard
    var tagline by rememberSaveable { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (published != null) stringResource(R.string.public_card_on, published.url.removePrefix("https://"))
            else stringResource(R.string.public_card_off),
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        org.visorlink.app.ui.components.VlTextField(
            value = tagline,
            onValueChange = { tagline = it.take(org.visorlink.app.data.idcard.PublicCardRef.TAGLINE_MAX) },
            label = stringResource(R.string.public_card_tagline),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { viewModel.publishPublicCard(tagline) },
                enabled = !state.busy,
                shape = RoundedCornerShape(50)
            ) {
                if (state.busy) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = cs.onPrimary)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    stringResource(if (published != null) R.string.public_card_update else R.string.public_card_publish),
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (published != null) {
                FilledTonalButton(
                    onClick = { uriHandler.openUri(published.url) },
                    enabled = !state.busy,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(stringResource(R.string.public_card_open), maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { viewModel.unpublishPublicCard() },
                    enabled = !state.busy,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.5f))
                ) {
                    Text(stringResource(R.string.public_card_unpublish), maxLines = 1, softWrap = false)
                }
            }
        }
        state.message?.let { Text(it.asString(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
    }
}
