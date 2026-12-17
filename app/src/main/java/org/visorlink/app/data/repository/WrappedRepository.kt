package org.visorlink.app.data.repository

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.visorlink.app.data.idcard.IdCard
import org.visorlink.app.data.idcard.IdMode
import org.visorlink.app.data.model.WRAPPED_YEAR
import org.visorlink.app.data.model.WrappedData
import org.visorlink.app.data.model.WrappedEmotions
import org.visorlink.app.data.model.WrappedGroup
import org.visorlink.app.data.model.WrappedMessaging
import org.visorlink.app.data.model.WrappedPeer
import org.visorlink.app.data.model.WrappedProfile
import org.visorlink.app.data.model.WrappedReaction
import org.visorlink.app.data.model.WrappedSignal
import org.visorlink.app.data.model.WrappedSocial
import org.visorlink.app.data.model.WrappedSticker

/**
 * Репозиторий годовых итогов VisorLink Wrapped (users/{uid}/wrapped/{year}).
 * Читает предварительно собранные агрегаты из Firestore и хранит локальный флаг скрытия баннера.
 */
class WrappedRepository(
    private val db: FirebaseFirestore,
    context: Context,
) {
    private val prefs = context.getSharedPreferences("vl_wrapped_prefs", Context.MODE_PRIVATE)

    fun isBannerDismissed(uid: String, year: Int = WRAPPED_YEAR): Boolean =
        uid.isNotBlank() && prefs.getBoolean("dismissed_${uid}_$year", false)

    fun dismissBanner(uid: String, year: Int = WRAPPED_YEAR) {
        if (uid.isBlank()) return
        prefs.edit().putBoolean("dismissed_${uid}_$year", true).apply()
    }

    fun resetBannerDismiss(uid: String, year: Int = WRAPPED_YEAR) {
        if (uid.isBlank()) return
        prefs.edit().remove("dismissed_${uid}_$year").apply()
    }

    suspend fun fetchWrapped(uid: String, year: Int = WRAPPED_YEAR): WrappedData? {
        if (uid.isBlank()) return null
        val snap = db.collection("users")
            .document(uid)
            .collection("wrapped")
            .document(year.toString())
            .get()
            .await()
        if (!snap.exists()) return null
        val raw = snap.data ?: return null
        return parseWrapped(raw, year)
    }

    suspend fun markViewed(uid: String, year: Int = WRAPPED_YEAR) {
        if (uid.isBlank()) return
        try {
            db.collection("users")
                .document(uid)
                .collection("wrapped")
                .document(year.toString())
                .update("viewedAt", System.currentTimeMillis())
                .await()
        } catch (_: Exception) {
            // Не блокируем показ при ошибке записи метки просмотра
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseWrapped(raw: Map<String, Any?>, fallbackYear: Int): WrappedData {
        val profileMap = raw["profile"] as? Map<String, Any?> ?: emptyMap()
        val msgMap = raw["messaging"] as? Map<String, Any?> ?: emptyMap()
        val emoMap = raw["emotions"] as? Map<String, Any?> ?: emptyMap()
        val sigMap = raw["signal"] as? Map<String, Any?> ?: emptyMap()
        val socMap = raw["social"] as? Map<String, Any?> ?: emptyMap()

        val peersRaw = msgMap["topPeers"] as? List<Map<String, Any?>> ?: emptyList()
        val topPeers = peersRaw.map { p ->
            WrappedPeer(
                uid = p["uid"] as? String ?: "",
                displayName = p["displayName"] as? String ?: "",
                username = p["username"] as? String ?: "",
                avatarUrl = p["avatarUrl"] as? String,
                count = (p["count"] as? Number)?.toInt() ?: 0,
            )
        }

        val groupRaw = msgMap["topGroup"] as? Map<String, Any?>
        val topGroup = groupRaw?.let {
            WrappedGroup(
                chatId = it["chatId"] as? String ?: "",
                name = it["name"] as? String ?: "",
                count = (it["count"] as? Number)?.toInt() ?: 0,
            )
        }

        val stickersRaw = emoMap["topStickers"] as? List<Map<String, Any?>> ?: emptyList()
        val topStickers = stickersRaw.map { s ->
            WrappedSticker(
                stickerId = s["stickerId"] as? String ?: "",
                count = (s["count"] as? Number)?.toInt() ?: 0,
                url = s["url"] as? String,
                previewUrl = s["previewUrl"] as? String,
                format = s["format"] as? String,
            )
        }.filter { !isDeadStickerUrl(it.url) && !isDeadStickerUrl(it.previewUrl) }

        val reactionsRaw = emoMap["topReactions"] as? List<Map<String, Any?>> ?: emptyList()
        val topReactions = reactionsRaw.map { r ->
            WrappedReaction(
                emoji = r["emoji"] as? String ?: "",
                count = (r["count"] as? Number)?.toInt() ?: 0,
            )
        }.filter { it.emoji.isNotBlank() }

        val monthsRaw = (msgMap["months"] as? List<*>)?.map { (it as? Number)?.toInt() ?: 0 }
        val months = if (monthsRaw != null && monthsRaw.size == 12) monthsRaw else List(12) { 0 }

        val hoursRaw = (msgMap["hours"] as? List<*>)?.map { (it as? Number)?.toInt() ?: 0 }
        val hours = if (hoursRaw != null && hoursRaw.size == 24) hoursRaw else List(24) { 0 }

        val cardRaw = socMap["activeCard"] as? Map<String, Any?>
        val activeCard = cardRaw?.let { c ->
            val modeStr = (c["mode"] as? String)?.lowercase()
            val mode = when (modeStr) {
                "protogen" -> IdMode.PROTOGEN
                "beast" -> IdMode.BEAST
                else -> IdMode.STANDARD
            }
            IdCard(
                mode = mode,
                species = c["species"] as? String,
                serial = c["serial"] as? String ?: "",
                issuedAt = (c["issuedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                registeredAt = (c["registeredAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                version = (c["version"] as? Number)?.toInt() ?: 1,
            )
        }

        return WrappedData(
            year = (raw["year"] as? Number)?.toInt() ?: fallbackYear,
            generatedAt = (raw["generatedAt"] as? Number)?.toLong() ?: 0L,
            viewedAt = (raw["viewedAt"] as? Number)?.toLong(),
            profile = WrappedProfile(
                displayName = profileMap["displayName"] as? String ?: "",
                username = profileMap["username"] as? String ?: "",
                avatarUrl = profileMap["avatarUrl"] as? String,
            ),
            messaging = WrappedMessaging(
                sentTotal = (msgMap["sentTotal"] as? Number)?.toInt() ?: 0,
                receivedTotal = (msgMap["receivedTotal"] as? Number)?.toInt() ?: 0,
                peakMonth = (msgMap["peakMonth"] as? Number)?.toInt(),
                peakMonthCount = (msgMap["peakMonthCount"] as? Number)?.toInt() ?: 0,
                peakHour = (msgMap["peakHour"] as? Number)?.toInt(),
                peakHourCount = (msgMap["peakHourCount"] as? Number)?.toInt() ?: 0,
                months = months,
                hours = hours,
                voiceCount = (msgMap["voiceCount"] as? Number)?.toInt() ?: 0,
                voiceSeconds = (msgMap["voiceSeconds"] as? Number)?.toInt() ?: 0,
                mediaCount = (msgMap["mediaCount"] as? Number)?.toInt() ?: 0,
                topPeers = topPeers,
                topGroup = topGroup,
            ),
            emotions = WrappedEmotions(
                stickerCount = (emoMap["stickerCount"] as? Number)?.toInt() ?: 0,
                topStickers = topStickers,
                reactionsGiven = (emoMap["reactionsGiven"] as? Number)?.toInt() ?: 0,
                reactionsReceived = (emoMap["reactionsReceived"] as? Number)?.toInt() ?: 0,
                topReactions = topReactions,
            ),
            signal = WrappedSignal(
                streakCurrent = (sigMap["streakCurrent"] as? Number)?.toInt() ?: 0,
                streakBest = (sigMap["streakBest"] as? Number)?.toInt() ?: 0,
                activeDays = (sigMap["activeDays"] as? Number)?.toInt() ?: 0,
                bitsBalance = (sigMap["bitsBalance"] as? Number)?.toInt() ?: 0,
                achievementsCount = (sigMap["achievementsCount"] as? Number)?.toInt() ?: 0,
                stepsTotal = (sigMap["stepsTotal"] as? Number)?.toLong() ?: 0L,
                stepsActiveDays = (sigMap["stepsActiveDays"] as? Number)?.toInt() ?: 0,
            ),
            social = WrappedSocial(
                giftsSent = (socMap["giftsSent"] as? Number)?.toInt() ?: 0,
                giftsReceived = (socMap["giftsReceived"] as? Number)?.toInt() ?: 0,
                activeSkin = socMap["activeSkin"] as? String,
                activeCard = activeCard,
            ),
        )
    }

    private fun isDeadStickerUrl(u: String?): Boolean {
        if (u.isNullOrBlank()) return false
        return u.contains("api.visorlink.org/", ignoreCase = true) || u.endsWith("api.visorlink.org", ignoreCase = true)
    }

    companion object {
        fun mockData(
            displayName: String = "Alexey",
            username: String = "alexey",
            year: Int = WRAPPED_YEAR,
        ): WrappedData = WrappedData(
            year = year,
            generatedAt = System.currentTimeMillis(),
            profile = WrappedProfile(displayName = displayName.ifBlank { "User" }, username = username),
            messaging = WrappedMessaging(
                sentTotal = 14820,
                receivedTotal = 16340,
                peakMonth = 9,
                peakMonthCount = 2140,
                peakHour = 23,
                peakHourCount = 1890,
                months = listOf(820, 910, 1100, 1050, 1240, 1320, 980, 1150, 1490, 2140, 1780, 840),
                voiceCount = 312,
                voiceSeconds = 7420,
                mediaCount = 945,
                topPeers = listOf(
                    WrappedPeer("m1", "Кирилл", "kirya", null, 4820),
                    WrappedPeer("m2", "Алина", "alina", null, 2910),
                    WrappedPeer("m3", "Дима", "dima", null, 1640),
                ),
                topGroup = WrappedGroup("mg", "VisorLink Core", 1920),
            ),
            emotions = WrappedEmotions(
                stickerCount = 1240,
                topStickers = listOf(
                    WrappedSticker("led:party", 320, "led:party"),
                    WrappedSticker("led:heart", 245, "led:heart"),
                    WrappedSticker("led:cool", 180, "led:cool"),
                ),
                reactionsGiven = 2890,
                reactionsReceived = 3410,
                topReactions = listOf(
                    WrappedReaction("🔥", 840),
                    WrappedReaction("❤️", 690),
                    WrappedReaction("😂", 510),
                    WrappedReaction("👍", 430),
                    WrappedReaction("⚡", 290),
                ),
            ),
            signal = WrappedSignal(
                streakCurrent = 48,
                streakBest = 94,
                activeDays = 287,
                bitsBalance = 4250,
                achievementsCount = 8,
                stepsTotal = 1_420_800L,
                stepsActiveDays = 241,
            ),
            social = WrappedSocial(
                giftsSent = 14,
                giftsReceived = 19,
                activeSkin = "VL Frost",
                activeCard = IdCard(
                    mode = IdMode.PROTOGEN,
                    species = "Protogen",
                    serial = "VL-2026-0042",
                ),
            ),
        )
    }
}
