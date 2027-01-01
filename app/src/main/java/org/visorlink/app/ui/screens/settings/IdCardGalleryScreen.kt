package org.visorlink.app.ui.screens.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import org.visorlink.app.R
import org.visorlink.app.data.idcard.IdCard
import org.visorlink.app.data.idcard.IdCardGenerator
import org.visorlink.app.data.idcard.IdCardTraits
import org.visorlink.app.data.idcard.IdCustomLook
import org.visorlink.app.data.idcard.IdFinish
import org.visorlink.app.data.idcard.IdFoil
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.idcard.IdPattern
import org.visorlink.app.data.repository.FlagsRepository
import org.visorlink.app.ui.components.VlTopAppBar
import org.visorlink.app.ui.components.VlTopAppBarButton
import org.visorlink.app.ui.components.idcard.IdCardPerson
import org.visorlink.app.ui.components.idcard.VlIdCard
import org.visorlink.app.ui.components.idcard.editionName
import org.visorlink.app.ui.components.idcard.finishName
import org.visorlink.app.ui.components.idcard.foilName
import org.visorlink.app.ui.components.idcard.modeLabel
import kotlin.random.Random

private data class GalleryEntry(
    val key: String,
    val title: String,
    val subtitle: String? = null,
    val card: IdCard,
)

private val GALLERY_PERSON = IdCardPerson(
    displayName = "Aria Volkov",
    username = "aria_vl",
    avatarUrl = null,
)

private fun gallerySpecies(mode: IdMode): String? = when (mode) {
    IdMode.PROTOGEN -> "Protogen MK-II"
    IdMode.BEAST -> "Snow leopard"
    IdMode.STANDARD -> null
}

private fun makeDemoCard(
    mode: IdMode,
    seedBase: Long,
    index: Int,
    finish: IdFinish = IdFinish.BASE,
    foil: IdFoil = IdFoil.CLASSIC,
    custom: IdCustomLook? = null,
): IdCard {
    val seed = ((seedBase + index * 7919L) and 0xFFFFFFFFL).let { if (it == 0L) 1L else it }
    val generated = IdCardGenerator.generateTraits(seed)
    val traits = IdCardTraits(
        seed = seed,
        finish = finish,
        laminated = true,
        wear = 0,
        foil = foil,
        variant = 0,
        tilt = generated.tilt,
    )
    val now = System.currentTimeMillis()
    return IdCard(
        mode = mode,
        species = gallerySpecies(mode),
        serial = IdCardGenerator.generateSerial(seed),
        traits = traits,
        issuedAt = now,
        registeredAt = now - 400L * 86_400_000L,
        modeChangedAt = now,
        version = 1,
        custom = custom,
    )
}

/**
 * Лаборатория / галерея ID-карт (аналог `src/pages/VlLab.jsx` на вебе).
 * Показывается только на устройствах с включённым серверным `test_flag`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdCardGalleryScreen(
    onBack: () -> Unit,
    flagsRepository: FlagsRepository = koinInject(),
) {
    val flagsState by flagsRepository.flags.collectAsStateWithLifecycle()

    // Строгая защита: галерея доступна только при включённом test_flag
    if (!flagsState.testFlag) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var selectedMode by remember { mutableStateOf(IdMode.STANDARD) }
    var seedBase by remember { mutableLongStateOf(0x51A0L) }

    val modes = remember(seedBase) {
        listOf(IdMode.STANDARD, IdMode.PROTOGEN, IdMode.BEAST).mapIndexed { i, m ->
            m to makeDemoCard(m, seedBase, i, finish = IdFinish.BASE, foil = IdFoil.CLASSIC)
        }
    }

    val editions = remember(selectedMode, seedBase) {
        listOf(
            GalleryEntry("ed_common", "Обычный", "Базовая отделка, классическая фольга.", makeDemoCard(selectedMode, seedBase, 10, IdFinish.BASE, IdFoil.CLASSIC)),
            GalleryEntry("ed_uncommon", "Необычный", "Перламутр с призматической фольгой.", makeDemoCard(selectedMode, seedBase, 11, IdFinish.PEARL, IdFoil.PRISM)),
            GalleryEntry("ed_rare", "Редкий", "Обсидиан: тёмный глянец.", makeDemoCard(selectedMode, seedBase, 12, IdFinish.OBSIDIAN, IdFoil.CLASSIC)),
            GalleryEntry("ed_epic", "Эпический", "Золото с классической фольгой.", makeDemoCard(selectedMode, seedBase, 13, IdFinish.GOLD, IdFoil.CLASSIC)),
            GalleryEntry("ed_legendary", "Легендарный", "Золото и фольга «аврора».", makeDemoCard(selectedMode, seedBase, 14, IdFinish.GOLD, IdFoil.AURORA)),
        )
    }

    val finishes = remember(selectedMode, seedBase) {
        IdFinish.entries.mapIndexed { i, f ->
            f to makeDemoCard(selectedMode, seedBase, 20 + i, finish = f, foil = IdFoil.NONE)
        }
    }

    val foils = remember(selectedMode, seedBase) {
        IdFoil.entries.mapIndexed { i, f ->
            f to makeDemoCard(selectedMode, seedBase, 30 + i, finish = IdFinish.BASE, foil = f)
        }
    }

    val customs = remember(selectedMode, seedBase) {
        val holoEntries = IdCardGenerator.HoloShape.entries.mapIndexed { i, h ->
            GalleryEntry(
                key = "holo_${h.name}",
                title = "Голограмма: ${h.name}",
                card = makeDemoCard(
                    selectedMode, seedBase, 40 + i, IdFinish.BASE, IdFoil.CLASSIC,
                    custom = IdCustomLook("#1B1F26", "#7C9BFF", "#FF4FD8", h, "CUSTOM", null),
                ),
            )
        }
        val neko = GalleryEntry(
            key = "pat_neko",
            title = "Neko",
            subtitle = "Авторский узор",
            card = makeDemoCard(
                selectedMode, seedBase, 50, IdFinish.BASE, IdFoil.CLASSIC,
                custom = IdCustomLook("#1A1220", "#FF7AB8", "#7AFFC8", IdCardGenerator.HoloShape.HEX, null, IdPattern.NEKO),
            ),
        )
        val root = GalleryEntry(
            key = "pat_root",
            title = "Root",
            subtitle = "Карта администратора · 1/1",
            card = makeDemoCard(
                selectedMode, seedBase, 51, IdFinish.OBSIDIAN, IdFoil.GALAXY,
                custom = IdCustomLook("#0E0F12", "#E8B64C", "#3DF2FF", null, "ROOT · ADMIN · 1/1", IdPattern.ROOT),
            ),
        )
        holoEntries + neko + root
    }

    val vlCards = remember(selectedMode, seedBase) {
        listOf(
            Triple(IdPattern.VL_ION, "VL Ion", IdCustomLook("#ECE9E3", "#FF5A1F", "#3DF2FF", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_ION)) to "Clean Room · фарфор, гравировка диафрагмы",
            Triple(IdPattern.VL_BLACKOUT, "VL Blackout", IdCustomLook("#15171B", "#3DF2FF", "#FF3D9A", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_BLACKOUT)) to "Blackout LED · графит, точёный металл",
            Triple(IdPattern.VL_PULSE, "VL Pulse", IdCustomLook("#101015", "#FF3D9A", "#3DF2FF", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_PULSE)) to "Blackout · розовый, скрытая ЭКГ",
            Triple(IdPattern.VL_PRISM, "VL Prism", IdCustomLook("#E9EEF2", "#4F7BFF", "#FF5A1F", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_PRISM)) to "Молочное стекло · спектральные полосы",
            Triple(IdPattern.VL_BUDDY, "VL Buddy", IdCustomLook("#EDEEEC", "#19C8D8", "#FF3D9A", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_BUDDY)) to "Clean Room · живое LED-лицо",
            Triple(IdPattern.VL_LUMEN, "VL Lumen", IdCustomLook("#0C0B10", "#FFB23D", "#FF4F6B", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_LUMEN)) to "Обсидиан · янтарный фонарик со звёздной системой",
            Triple(IdPattern.VL_WARP, "VL Warp", IdCustomLook("#0A0818", "#3DF2FF", "#FF3D9A", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_WARP)) to "Эпический · глубокий космос, туннель из карт",
            Triple(IdPattern.VL_FERRO, "VL Ferro", IdCustomLook("#F2EFEC", "#FF3D9A", "#3DF2FF", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_FERRO)) to "Эпический · фарфор, феррожидкость и шкала MAG",
            Triple(IdPattern.VL_VITAL, "VL Vital", IdCustomLook("#12090E", "#FF3D78", "#3DF2FF", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_VITAL)) to "Эпический · биометрический сенсор",
            Triple(IdPattern.VL_PRO_AURUM, "VL Pro Aurum", IdCustomLook("#F3E6C8", "#C8962E", "#7A5A1E", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_PRO_AURUM)) to "PRO · шампань и золотой гильош",
            Triple(IdPattern.VL_PRO_NOIR, "VL Pro Noir", IdCustomLook("#12100C", "#E2B65A", "#F5E6C4", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_PRO_NOIR)) to "PRO · чёрный бархат и золотое тиснение",
            Triple(IdPattern.VL_FROST, "VL Frost", IdCustomLook("#0A131E", "#6BE6FF", "#FFD166", IdCardGenerator.HoloShape.HEX, null, IdPattern.VL_FROST)) to "Лимитка (архив) · кристалл снежинки",
        ).mapIndexed { i, (meta, desc) ->
            val (pattern, title, custom) = meta
            GalleryEntry(
                key = pattern.id,
                title = title,
                subtitle = desc,
                card = makeDemoCard(selectedMode, seedBase, 60 + i, IdFinish.BASE, IdFoil.CLASSIC, custom = custom),
            )
        }
    }

    Scaffold(
        topBar = {
            VlTopAppBar(
                title = { Text(stringResource(R.string.settings_card_gallery_title)) },
                navigationIcon = {
                    VlTopAppBarButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    VlTopAppBarButton(onClick = { seedBase = Random.nextLong(1L, 0xFFFFFFFFL) }) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Перетасовать")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "mode_picker") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(IdMode.STANDARD, IdMode.PROTOGEN, IdMode.BEAST).forEach { m ->
                        FilterChip(
                            selected = selectedMode == m,
                            onClick = { selectedMode = m },
                            label = { Text(modeLabel(m)) },
                        )
                    }
                }
            }

            item(key = "hdr_modes") {
                GallerySectionHeader("Режимы", "Три режима карты: Standard, Protogen и Beast.")
            }
            items(modes, key = { "mode_${it.first.id}" }) { (m, card) ->
                GalleryCardBlock(title = modeLabel(m), subtitle = null, card = card)
            }

            item(key = "hdr_editions") {
                GallerySectionHeader("Тиражи", "Редкость считается по отделке и фольге.")
            }
            items(editions, key = { it.key }) { entry ->
                GalleryCardBlock(title = entry.title, subtitle = entry.subtitle, card = entry.card)
            }

            item(key = "hdr_finishes") {
                GallerySectionHeader("Отделки", "Материал корпуса карты, без фольги.")
            }
            items(finishes, key = { "fin_${it.first.id}" }) { (f, card) ->
                GalleryCardBlock(title = finishName(f), subtitle = null, card = card)
            }

            item(key = "hdr_foils") {
                GallerySectionHeader("Фольга", "Голографическая плёнка поверх базовой отделки.")
            }
            items(foils, key = { "foil_${it.first.id}" }) { (f, card) ->
                GalleryCardBlock(title = foilName(f), subtitle = null, card = card)
            }

            item(key = "hdr_custom") {
                GallerySectionHeader("Кастомные и авторские", "Формы голограмм, Neko и Root.")
            }
            items(customs, key = { it.key }) { entry ->
                GalleryCardBlock(title = entry.title, subtitle = entry.subtitle, card = entry.card)
            }

            item(key = "hdr_vl") {
                GallerySectionHeader("Серия VL (Forge)", "Все узоры серии VL, включая эпические, PRO и архивный VL Frost.")
            }
            items(vlCards, key = { it.key }) { entry ->
                GalleryCardBlock(title = entry.title, subtitle = entry.subtitle, card = entry.card)
            }

            item(key = "bottom_space") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun GallerySectionHeader(title: String, hint: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GalleryCardBlock(title: String, subtitle: String?, card: IdCard) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VlIdCard(
            card = card,
            person = GALLERY_PERSON,
            width = 320.dp,
            interactive = true,
            gyroEnabled = false,
        )
        Text(
            text = "$title · ${editionName(card.edition)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
