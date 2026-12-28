package com.example.data.repository

import com.example.data.local.GameDao
import com.example.data.local.MatchRecordEntity
import com.example.data.local.PlayerProfileEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class UserProgress(
    val bankedGold: Int = 150,
    val unlockedSiteIds: Set<String> = setOf("emerald_canopy"),
    val totalMatches: Int = 0,
    val totalCombos: Int = 0,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val exactRollDefault: Boolean = false
)

class ProgressRepository(private val dao: GameDao) {

    val progressFlow: Flow<UserProgress> = dao.observeProfile().map { entity ->
        val p = entity ?: PlayerProfileEntity()
        UserProgress(
            bankedGold = p.bankedGold,
            unlockedSiteIds = p.unlockedSitesCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet() + "emerald_canopy",
            totalMatches = p.totalMatches,
            totalCombos = p.totalCombos,
            musicEnabled = p.musicEnabled,
            sfxEnabled = p.sfxEnabled,
            hapticsEnabled = p.hapticsEnabled,
            exactRollDefault = p.exactRollDefault
        )
    }

    val recentMatchesFlow: Flow<List<MatchRecordEntity>> = dao.observeRecentMatches()

    private suspend fun ensureProfile(): PlayerProfileEntity {
        val current = dao.getProfileOnce()
        if (current != null) return current
        val initial = PlayerProfileEntity()
        dao.upsertProfile(initial)
        return initial
    }

    suspend fun ensureInitialized() {
        ensureProfile()
    }

    suspend fun unlockSite(siteId: String, cost: Int): Boolean {
        val profile = ensureProfile()
        val unlocked = profile.unlockedSitesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        if (siteId in unlocked) return true
        if (profile.bankedGold < cost) return false
        unlocked.add(siteId)
        dao.upsertProfile(
            profile.copy(
                bankedGold = profile.bankedGold - cost,
                unlockedSitesCsv = unlocked.joinToString(",")
            )
        )
        return true
    }

    suspend fun addGoldAndRecordMatch(record: MatchRecordEntity) {
        val profile = ensureProfile()
        dao.insertMatch(record)
        dao.upsertProfile(
            profile.copy(
                bankedGold = profile.bankedGold + record.goldEarned,
                totalMatches = profile.totalMatches + 1,
                totalCombos = profile.totalCombos + record.combosTriggered
            )
        )
    }

    suspend fun updateSettings(
        musicEnabled: Boolean? = null,
        sfxEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null,
        exactRollDefault: Boolean? = null
    ) {
        val profile = ensureProfile()
        dao.upsertProfile(
            profile.copy(
                musicEnabled = musicEnabled ?: profile.musicEnabled,
                sfxEnabled = sfxEnabled ?: profile.sfxEnabled,
                hapticsEnabled = hapticsEnabled ?: profile.hapticsEnabled,
                exactRollDefault = exactRollDefault ?: profile.exactRollDefault
            )
        )
    }
}
