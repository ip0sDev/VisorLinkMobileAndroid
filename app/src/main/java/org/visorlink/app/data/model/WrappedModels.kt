package org.visorlink.app.data.model

import androidx.compose.ui.graphics.Color
import org.visorlink.app.data.idcard.IdCard

const val WRAPPED_YEAR = 2026

enum class WrappedArchetype(
    val id: String,
    val gradTop: Color,
    val gradMid: Color,
    val gradBot: Color,
    val accent: Color,
) {
    NIGHT_OWL(
        id = "night_owl",
        gradTop = Color(0xFF1E1B4B),
        gradMid = Color(0xFF312E81),
        gradBot = Color(0xFF0F172A),
        accent = Color(0xFF818CF8),
    ),
    EARLY_BIRD(
        id = "early_bird",
        gradTop = Color(0xFF451A03),
        gradMid = Color(0xFF92400E),
        gradBot = Color(0xFF1C1917),
        accent = Color(0xFFFBBF24),
    ),
    VOICE_MASTER(
        id = "voice_master",
        gradTop = Color(0xFF064E3B),
        gradMid = Color(0xFF065F46),
        gradBot = Color(0xFF0F172A),
        accent = Color(0xFF34D399),
    ),
    SIGNAL_ENGINE(
        id = "signal_engine",
        gradTop = Color(0xFF4C0519),
        gradMid = Color(0xFF9F1239),
        gradBot = Color(0xFF111827),
        accent = Color(0xFFFB7185),
    ),
    EMOTION_COLLECTOR(
        id = "emotion_collector",
        gradTop = Color(0xFF500724),
        gradMid = Color(0xFF831843),
        gradBot = Color(0xFF18181B),
        accent = Color(0xFFF472B6),
    ),
    LINK_ARCHITECT(
        id = "link_architect",
        gradTop = Color(0xFF0C4A6E),
        gradMid = Color(0xFF1E3A8A),
        gradBot = Color(0xFF090D16),
        accent = Color(0xFF38BDF8),
    ),
}

data class WrappedPeer(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val count: Int = 0,
)

data class WrappedGroup(
    val chatId: String = "",
    val name: String = "",
    val count: Int = 0,
)

data class WrappedSticker(
    val stickerId: String = "",
    val count: Int = 0,
    val url: String? = null,
    val previewUrl: String? = null,
    val format: String? = null,
)

data class WrappedReaction(
    val emoji: String = "",
    val count: Int = 0,
)

data class WrappedProfile(
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
)

data class WrappedMessaging(
    val sentTotal: Int = 0,
    val receivedTotal: Int = 0,
    val peakMonth: Int? = null,
    val peakMonthCount: Int = 0,
    val peakHour: Int? = null,
    val peakHourCount: Int = 0,
    val months: List<Int> = List(12) { 0 },
    val hours: List<Int> = List(24) { 0 },
    val voiceCount: Int = 0,
    val voiceSeconds: Int = 0,
    val mediaCount: Int = 0,
    val topPeers: List<WrappedPeer> = emptyList(),
    val topGroup: WrappedGroup? = null,
)

data class WrappedEmotions(
    val stickerCount: Int = 0,
    val topStickers: List<WrappedSticker> = emptyList(),
    val reactionsGiven: Int = 0,
    val reactionsReceived: Int = 0,
    val topReactions: List<WrappedReaction> = emptyList(),
)

data class WrappedSignal(
    val streakCurrent: Int = 0,
    val streakBest: Int = 0,
    val activeDays: Int = 0,
    val bitsBalance: Int = 0,
    val achievementsCount: Int = 0,
    val stepsTotal: Long = 0L,
    val stepsActiveDays: Int = 0,
)

data class WrappedSocial(
    val giftsSent: Int = 0,
    val giftsReceived: Int = 0,
    val activeSkin: String? = null,
    val activeCard: IdCard? = null,
)

data class WrappedData(
    val year: Int = WRAPPED_YEAR,
    val generatedAt: Long = 0L,
    val viewedAt: Long? = null,
    val profile: WrappedProfile = WrappedProfile(),
    val messaging: WrappedMessaging = WrappedMessaging(),
    val emotions: WrappedEmotions = WrappedEmotions(),
    val signal: WrappedSignal = WrappedSignal(),
    val social: WrappedSocial = WrappedSocial(),
) {
    fun resolveArchetype(): WrappedArchetype {
        if (messaging.voiceSeconds >= 3600 && messaging.voiceCount >= 100) {
            return WrappedArchetype.VOICE_MASTER
        }
        val ph = messaging.peakHour
        if (ph != null && (ph >= 22 || ph <= 4)) return WrappedArchetype.NIGHT_OWL
        if (ph != null && ph in 5..10) return WrappedArchetype.EARLY_BIRD
        if (signal.streakBest >= 30 || signal.stepsTotal >= 250_000L) return WrappedArchetype.SIGNAL_ENGINE
        if (emotions.stickerCount + emotions.reactionsGiven >= 500) return WrappedArchetype.EMOTION_COLLECTOR
        return WrappedArchetype.LINK_ARCHITECT
    }
}
