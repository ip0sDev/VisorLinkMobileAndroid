package org.visorlink.app.data.repository

import org.visorlink.app.data.remote.EconomyCaller

data class NewYearBitsStatus(
    val available: Boolean = false,
    val claimed: Boolean = false,
    val windowActive: Boolean = false,
    val amount: Int = 2000,
    val year: Int = 2026,
)

data class NewYearBitsClaimResult(
    val already: Boolean = false,
    val amount: Int = 2000,
    val year: Int = 2026,
)

/**
 * Репозиторий новогоднего подарка 2000 Bits (31 декабря): callable `newYearBitsGift`.
 */
class NewYearBitsRepository {
    companion object {
        private const val FN_NAME = "newYearBitsGift"
        const val DEFAULT_AMOUNT = 2000
    }

    suspend fun status(): NewYearBitsStatus = try {
        val raw = EconomyCaller.callEconomy(FN_NAME, mapOf("action" to "status"))
        NewYearBitsStatus(
            available = raw["available"] as? Boolean ?: false,
            claimed = raw["claimed"] as? Boolean ?: false,
            windowActive = raw["windowActive"] as? Boolean ?: false,
            amount = (raw["amount"] as? Number)?.toInt() ?: DEFAULT_AMOUNT,
            year = (raw["year"] as? Number)?.toInt() ?: 2026,
        )
    } catch (_: Exception) {
        NewYearBitsStatus()
    }

    suspend fun claim(): NewYearBitsClaimResult {
        val raw = EconomyCaller.callEconomy(FN_NAME, mapOf("action" to "claim"))
        return NewYearBitsClaimResult(
            already = raw["already"] as? Boolean ?: false,
            amount = (raw["amount"] as? Number)?.toInt() ?: DEFAULT_AMOUNT,
            year = (raw["year"] as? Number)?.toInt() ?: 2026,
        )
    }
}
