package org.visorlink.app.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import org.visorlink.app.data.model.StickerItem
import org.visorlink.app.data.model.StickerPack
import org.visorlink.app.utils.ChatDataCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import com.google.firebase.firestore.Query

class StickerPackRepository(
    private val auth: FirebaseAuth,
    private val context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        private const val TAG = "StickerPackRepository"
        const val PREF_STICKER_CACHE_VERSION = "official_curated_v6"
        private const val PREFS_NAME = "sticker_prefs"
        private const val KEY_CACHE_VERSION = "sticker_cache_version"

        val forgeLedStickers = listOf(
            StickerItem(id = "led_happy", url = "led:happy", emoji = "😊", format = "led", sortOrder = 0),
            StickerItem(id = "led_boop", url = "led:boop", emoji = "✨", format = "led", sortOrder = 1),
            StickerItem(id = "led_heart", url = "led:heart", emoji = "❤️", format = "led", sortOrder = 2),
            StickerItem(id = "led_cat", url = "led:cat", emoji = "🐱", format = "led", sortOrder = 3),
            StickerItem(id = "led_cool", url = "led:cool", emoji = "😎", format = "led", sortOrder = 4),
            StickerItem(id = "led_wide", url = "led:wide", emoji = "😳", format = "led", sortOrder = 5),
            StickerItem(id = "led_sleepy", url = "led:sleepy", emoji = "💤", format = "led", sortOrder = 6),
            StickerItem(id = "led_glitch", url = "led:glitch", emoji = "⚡", format = "led", sortOrder = 7),
            StickerItem(id = "led_cry", url = "led:cry", emoji = "🥺", format = "led", sortOrder = 8),
            StickerItem(id = "led_angry", url = "led:angry", emoji = "💢", format = "led", sortOrder = 9),
            StickerItem(id = "led_scan", url = "led:scan", emoji = "🤖", format = "led", sortOrder = 10),
        )

        val builtinForgeLedPack = StickerPack(
            id = "forge_led_faces",
            name = "Forge LED",
            emoji = "🤖",
            authorId = "official",
            authorName = "VisorLink Forge",
            stickerCount = 11,
            isOfficial = true,
            stickers = forgeLedStickers,
        )
        val linkProtogenStickers = listOf(
            StickerItem(id = "link_happy", url = "link:happy", emoji = "😊", format = "link", sortOrder = 0),
            StickerItem(id = "link_boop", url = "link:boop", emoji = "❤️", format = "link", sortOrder = 1),
            StickerItem(id = "link_party", url = "link:party", emoji = "🎉", format = "link", sortOrder = 2),
            StickerItem(id = "link_wave", url = "link:wave", emoji = "👋", format = "link", sortOrder = 3),
            StickerItem(id = "link_peek", url = "link:peek", emoji = "👀", format = "link", sortOrder = 4),
            StickerItem(id = "link_curious", url = "link:curious", emoji = "🤔", format = "link", sortOrder = 5),
            StickerItem(id = "link_confused", url = "link:confused", emoji = "❓", format = "link", sortOrder = 6),
            StickerItem(id = "link_concerned", url = "link:concerned", emoji = "❗", format = "link", sortOrder = 7),
            StickerItem(id = "link_sad", url = "link:sad", emoji = "🥺", format = "link", sortOrder = 8),
            StickerItem(id = "link_offended", url = "link:offended", emoji = "💢", format = "link", sortOrder = 9),
            StickerItem(id = "link_sleepy", url = "link:sleepy", emoji = "💤", format = "link", sortOrder = 10),
            StickerItem(id = "link_touch", url = "link:touch", emoji = "😖", format = "link", sortOrder = 11),
            StickerItem(id = "link_sit", url = "link:sit", emoji = "😌", format = "link", sortOrder = 12),
            StickerItem(id = "link_eat_cache", url = "link:eat_cache", emoji = "💾", format = "link", sortOrder = 13),
            StickerItem(id = "link_heitrel", url = "link:heitrel", emoji = "⚡", format = "link", sortOrder = 14),
        )

        val builtinLinkPack = StickerPack(
            id = "link_protogen",
            name = "Линк",
            emoji = "🦊",
            authorId = "official",
            authorName = "VisorLink",
            stickerCount = linkProtogenStickers.size,
            isOfficial = true,
            stickers = linkProtogenStickers,
        )

        val builtinPacks = listOf(builtinLinkPack, builtinForgeLedPack)
    }

    private val currentUid get() = auth.currentUser?.uid ?: ""
    private val _storePacksFlow = MutableStateFlow<List<StickerPack>>(emptyList())
    private val _userPacksFlow = MutableStateFlow<List<StickerPack>>(builtinPacks)
    private var listenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null

    init {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                purgeLegacyCacheIfNeeded()
                val uid = currentUid.ifBlank { "global" }
                val cached = ChatDataCache.loadStickerPacks(context, uid)
                if (cached.isNotEmpty()) {
                    _storePacksFlow.value = cached.filter { it.isOfficial }
                    val userPackIds = ChatDataCache.loadProfile(context, uid)?.stickerPackIds ?: emptyList()
                    val loaded = cached.filter { it.id in userPackIds || (it.authorId == uid && !it.isOfficial) }
                    _userPacksFlow.value = (builtinPacks + loaded).distinctBy { it.id }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to preload stickers from cache", e)
            }
        }
        startListening()
    }

    private fun startListening() {
        val query = firestore.collection("stickerPacks").whereEqualTo("isOfficial", true)
        listenerRegistration?.remove()
        listenerRegistration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Sticker pack listen failed", error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                CoroutineScope(Dispatchers.IO).launch {
                    processSnapshot(snapshot)
                }
            }
        }
    }

    private fun parseSticker(sDoc: com.google.firebase.firestore.DocumentSnapshot): StickerItem? {
        val url = sDoc.getString("url") ?: return null
        if (url.contains("api.visorlink.org") || (url.contains("/f/") && !url.contains("firebasestorage"))) {
            return null
        }
        return StickerItem(
            id = sDoc.id,
            url = url,
            emoji = sDoc.getString("emoji") ?: "🎭",
            storagePath = sDoc.getString("storagePath") ?: "",
            sortOrder = sDoc.getLong("sortOrder")?.toInt() ?: 0,
            format = sDoc.getString("format"),
            previewUrl = sDoc.getString("previewUrl")?.takeIf { it.isNotBlank() }
        )
    }

        private suspend fun processSnapshot(snapshot: com.google.firebase.firestore.QuerySnapshot) = withContext(Dispatchers.IO) {
        val uid = currentUid.ifBlank { "global" }
        try {
            val packs = snapshot.documents.map { doc ->
                async {
                    try {
                        val id = doc.id
                        val name = doc.getString("name") ?: "Sticker Pack"
                        val emoji = doc.getString("emoji") ?: "✨"
                        val authorId = doc.getString("authorId") ?: "official"
                        val authorName = doc.getString("authorName") ?: doc.getString("author") ?: "VisorLink Official"
                        val isOfficial = doc.getBoolean("isOfficial") ?: true

                        val stickersSnapshot = try {
                            firestore.collection("stickerPacks").document(id).collection("stickers")
                                .orderBy("createdAt", Query.Direction.ASCENDING).get().await()
                        } catch (e: Exception) {
                            firestore.collection("stickerPacks").document(id).collection("stickers").get().await()
                        }

                        val stickers = stickersSnapshot.documents.mapNotNull(::parseSticker).sortedBy { it.sortOrder }

                        if (stickers.isEmpty()) return@async null

                        StickerPack(
                            id = id,
                            name = name,
                            emoji = emoji,
                            authorId = authorId,
                            authorName = authorName,
                            stickerCount = stickers.size,
                            isOfficial = isOfficial,
                            stickers = stickers
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Error parsing sticker pack doc ${doc.id}", e)
                        null
                    }
                }
            }.awaitAll().filterNotNull()

            val profile = ChatDataCache.loadProfile(context, uid)
            var userPackIds = profile?.stickerPackIds ?: emptyList()

            // Если в кэше профиля список пуст, подгружаем актуальные ID из Firestore
            if (userPackIds.isEmpty() && uid.isNotBlank() && uid != "global") {
                try {
                    val userDoc = firestore.collection("users").document(uid).get().await()
                    val ids = (userDoc.get("stickerPackIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (ids.isNotEmpty()) {
                        userPackIds = ids
                        val currentProf = profile ?: org.visorlink.app.data.model.UserProfile(uid = uid)
                        ChatDataCache.saveProfile(context, currentProf.copy(stickerPackIds = ids))
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to load user pack IDs from Firestore", e)
                }
            }

            // Объединяем с ID паков в памяти, чтобы не стереть оптимистичные обновления
            val memoryUserPackIds = _userPacksFlow.value.map { it.id }
            val allUserPackIds = (userPackIds + memoryUserPackIds).toSet()

            _storePacksFlow.value = packs.filter { it.isOfficial }

            val officialOrAuthorPacks = packs.filter { it.id in allUserPackIds || (it.authorId == currentUid && !it.isOfficial) }
            val existingUserPacks = _userPacksFlow.value.filter { it.id in allUserPackIds }

            val missingPackIds = allUserPackIds - officialOrAuthorPacks.map { it.id }.toSet() - existingUserPacks.map { it.id }.toSet()
            val extraPacks = missingPackIds.map { pId ->
                async { fetchPackDetails(pId) }
            }.awaitAll().filterNotNull()

            val updatedUserPacks = (builtinPacks + officialOrAuthorPacks + existingUserPacks + extraPacks).distinctBy { it.id }
            _userPacksFlow.value = updatedUserPacks

            val allKnownPacks = (packs + updatedUserPacks).distinctBy { it.id }
            ChatDataCache.saveStickerPacks(context, uid, allKnownPacks)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process snapshot", e)
        }
    }

    fun observeStorePacks(): Flow<List<StickerPack>> = _storePacksFlow.asStateFlow()
    fun observeUserPacks(): Flow<List<StickerPack>> = _userPacksFlow.asStateFlow()

    private suspend fun purgeLegacyCacheIfNeeded() = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersion = prefs.getString(KEY_CACHE_VERSION, null)
        if (savedVersion != PREF_STICKER_CACHE_VERSION) {
            ChatDataCache.clearAllStickerPacks(context)
            prefs.edit().putString(KEY_CACHE_VERSION, PREF_STICKER_CACHE_VERSION).apply()
            Log.i(TAG, "Legacy sticker cache purged for version $PREF_STICKER_CACHE_VERSION")
        }
    }

    suspend fun refreshPacks(forceServer: Boolean = true) = withContext(Dispatchers.IO) {
        try {
            purgeLegacyCacheIfNeeded()
            val query = firestore.collection("stickerPacks").whereEqualTo("isOfficial", true)
            // 1. Мгновенная выдача из кэша
            try {
                val cachedSnap = query.get(Source.CACHE).await()
                if (!cachedSnap.isEmpty) {
                    processSnapshot(cachedSnap)
                }
            } catch (_: Exception) {}
            // 2. Сетевое обновление в фоне
            val snapshot = try {
                if (forceServer) {
                    query.get(Source.SERVER).await()
                } else {
                    query.get().await()
                }
            } catch (serverEx: Exception) {
                Log.w(TAG, "Server sticker query failed, fallback to default source: ${serverEx.message}")
                query.get().await()
            }
            processSnapshot(snapshot)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch official sticker packs", e)
        }
    }

    suspend fun getPackById(packId: String): StickerPack? {
        val inMemory = _storePacksFlow.value.find { it.id == packId } ?: _userPacksFlow.value.find { it.id == packId }
        if (inMemory != null) return inMemory
        return fetchPackDetails(packId)
    }

    suspend fun hasPack(packId: String): Boolean {
        return _userPacksFlow.value.any { it.id == packId }
    }

    suspend fun fetchPackDetails(packId: String): StickerPack? = withContext(Dispatchers.IO) {
        val local = _storePacksFlow.value.find { it.id == packId } ?: _userPacksFlow.value.find { it.id == packId }
        if (local != null) return@withContext local

        try {
            val doc = firestore.collection("stickerPacks").document(packId).get().await()
            if (!doc.exists()) return@withContext null

            val name = doc.getString("name") ?: "Sticker Pack"
            val emoji = doc.getString("emoji") ?: "✨"
            val authorId = doc.getString("authorId") ?: "official"
            val authorName = doc.getString("authorName") ?: doc.getString("author") ?: "VisorLink Official"
            val isOfficial = doc.getBoolean("isOfficial") ?: true

            val stickersSnapshot = try {
                firestore.collection("stickerPacks").document(packId).collection("stickers")
                    .orderBy("createdAt", Query.Direction.ASCENDING).get().await()
            } catch (e: Exception) {
                firestore.collection("stickerPacks").document(packId).collection("stickers").get().await()
            }

            val stickers = stickersSnapshot.documents.mapNotNull(::parseSticker).sortedBy { it.sortOrder }

            if (stickers.isEmpty()) return@withContext null

            StickerPack(
                id = doc.id,
                name = name,
                emoji = emoji,
                authorId = authorId,
                authorName = authorName,
                stickerCount = stickers.size,
                isOfficial = isOfficial,
                stickers = stickers
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch pack details for $packId", e)
            null
        }
    }

    suspend fun addPackToUser(packId: String): String = withContext(Dispatchers.IO) {
        val uid = currentUid.ifBlank { return@withContext "Error" }

        // 1. Оптимистичное обновление в памяти
        val targetPack = _storePacksFlow.value.find { it.id == packId }
            ?: _userPacksFlow.value.find { it.id == packId }
            ?: fetchPackDetails(packId)

        if (targetPack != null) {
            _userPacksFlow.update { current ->
                if (current.none { it.id == packId }) current + targetPack else current
            }
        }

        // 2. Обновление локального профиля
        val profile = ChatDataCache.loadProfile(context, uid)
        val currentIds = profile?.stickerPackIds ?: emptyList()
        val newIds = if (!currentIds.contains(packId)) currentIds + packId else currentIds
        val updatedProfile = (profile ?: org.visorlink.app.data.model.UserProfile(uid = uid)).copy(stickerPackIds = newIds)
        ChatDataCache.saveProfile(context, updatedProfile)

        // 3. Сохранение в SQLite кэш стикеров
        val allKnownPacks = (_storePacksFlow.value + _userPacksFlow.value).distinctBy { it.id }
        ChatDataCache.saveStickerPacks(context, uid, allKnownPacks)

        // 4. Синхронизация с Firestore
        try {
            firestore.collection("users").document(uid).set(
                mapOf("stickerPackIds" to com.google.firebase.firestore.FieldValue.arrayUnion(packId)),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add pack to user in firestore", e)
        }

        targetPack?.name ?: "Pack Added"
    }

    suspend fun deletePack(packId: String, isOwner: Boolean) = withContext(Dispatchers.IO) {
        val uid = currentUid.ifBlank { return@withContext }
        try {
            _userPacksFlow.update { list -> list.filter { it.id != packId } }
            
            val profile = ChatDataCache.loadProfile(context, uid)
            if (profile != null) {
                ChatDataCache.saveProfile(context, profile.copy(stickerPackIds = profile.stickerPackIds - packId))
            }

            if (isOwner) {
                _storePacksFlow.update { list -> list.filter { it.id != packId } }
            }

            val allKnownPacks = (_storePacksFlow.value + _userPacksFlow.value).distinctBy { it.id }
            ChatDataCache.saveStickerPacks(context, uid, allKnownPacks)

            firestore.collection("users").document(uid)
                .update("stickerPackIds", com.google.firebase.firestore.FieldValue.arrayRemove(packId)).await()

            if (isOwner) {
                firestore.collection("stickerPacks").document(packId).delete().await()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete pack $packId", e)
        }
    }
}
