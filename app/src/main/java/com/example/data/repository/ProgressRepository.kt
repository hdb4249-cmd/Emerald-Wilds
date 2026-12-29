package com.example.data.repository

import com.example.data.local.GameDao
import com.example.data.local.MatchRecordEntity
import com.example.data.local.PlayerProfileEntity
import com.example.domain.model.DiceSkin
import com.example.domain.model.HopTrailStyle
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
    val exactRollDefault: Boolean = false,
    val ownedDiceSkinIds: Set<String> = setOf(DiceSkin.IVORY_BONE.id),
    val equippedDiceSkin: DiceSkin = DiceSkin.IVORY_BONE,
    val ownedHopTrailIds: Set<String> = setOf(HopTrailStyle.CLASSIC.id),
    val equippedHopTrail: HopTrailStyle = HopTrailStyle.CLASSIC,
    val lastDailyChestDayEpoch: Long = 0L,
    val dailyBonusAdDayEpoch: Long = 0L
) {
    fun canClaimDailyFree(todayEpoch: Long): Boolean = lastDailyChestDayEpoch < todayEpoch
    fun canClaimDailyAdBonus(todayEpoch: Long): Boolean = dailyBonusAdDayEpoch < todayEpoch
}

class ProgressRepository(private val dao: GameDao) {

    val progressFlow: Flow<UserProgress> = dao.observeProfile().map { entity ->
        val p = entity ?: PlayerProfileEntity()
        val ownedDice = p.ownedDiceSkinsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet() + DiceSkin.IVORY_BONE.id
        val ownedTrails = p.ownedHopTrailsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet() + HopTrailStyle.CLASSIC.id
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
            exactRollDefault = p.exactRollDefault,
            ownedDiceSkinIds = ownedDice,
            equippedDiceSkin = DiceSkin.fromId(p.equippedDiceSkin),
            ownedHopTrailIds = ownedTrails,
            equippedHopTrail = HopTrailStyle.fromId(p.equippedHopTrail),
            lastDailyChestDayEpoch = p.lastDailyChestDayEpoch,
            dailyBonusAdDayEpoch = p.dailyBonusAdDayEpoch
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

    suspend fun addBonusGold(amount: Int) {
        if (amount <= 0) return
        val profile = ensureProfile()
        dao.upsertProfile(
            profile.copy(bankedGold = profile.bankedGold + amount)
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

    suspend fun buyOrEquipDiceSkin(skin: DiceSkin): Pair<Boolean, String> {
        val profile = ensureProfile()
        val owned = profile.ownedDiceSkinsCsv
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        owned.add(DiceSkin.IVORY_BONE.id)
        return if (skin.id in owned) {
            dao.upsertProfile(profile.copy(equippedDiceSkin = skin.id))
            true to "${skin.displayName} equipped!"
        } else if (profile.bankedGold >= skin.costGold) {
            owned.add(skin.id)
            dao.upsertProfile(
                profile.copy(
                    bankedGold = profile.bankedGold - skin.costGold,
                    ownedDiceSkinsCsv = owned.joinToString(","),
                    equippedDiceSkin = skin.id
                )
            )
            true to "Unlocked & equipped ${skin.displayName}!"
        } else {
            val need = skin.costGold - profile.bankedGold
            false to "Need ${need}G more to unlock ${skin.displayName}."
        }
    }

    suspend fun buyOrEquipHopTrail(trail: HopTrailStyle): Pair<Boolean, String> {
        val profile = ensureProfile()
        val owned = profile.ownedHopTrailsCsv
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        owned.add(HopTrailStyle.CLASSIC.id)
        return if (trail.id in owned) {
            dao.upsertProfile(profile.copy(equippedHopTrail = trail.id))
            true to "${trail.displayName} equipped!"
        } else if (profile.bankedGold >= trail.costGold) {
            owned.add(trail.id)
            dao.upsertProfile(
                profile.copy(
                    bankedGold = profile.bankedGold - trail.costGold,
                    ownedHopTrailsCsv = owned.joinToString(","),
                    equippedHopTrail = trail.id
                )
            )
            true to "Unlocked & equipped ${trail.displayName}!"
        } else {
            val need = trail.costGold - profile.bankedGold
            false to "Need ${need}G more to unlock ${trail.displayName}."
        }
    }

    suspend fun claimDailyChestFree(todayEpoch: Long, goldAmount: Int = 75): Boolean {
        val profile = ensureProfile()
        if (profile.lastDailyChestDayEpoch >= todayEpoch) return false
        dao.upsertProfile(
            profile.copy(
                bankedGold = profile.bankedGold + goldAmount,
                lastDailyChestDayEpoch = todayEpoch
            )
        )
        return true
    }

    suspend fun claimDailyChestAdBonus(todayEpoch: Long, goldAmount: Int = 50): Boolean {
        val profile = ensureProfile()
        if (profile.dailyBonusAdDayEpoch >= todayEpoch) return false
        dao.upsertProfile(
            profile.copy(
                bankedGold = profile.bankedGold + goldAmount,
                dailyBonusAdDayEpoch = todayEpoch
            )
        )
        return true
    }
}
