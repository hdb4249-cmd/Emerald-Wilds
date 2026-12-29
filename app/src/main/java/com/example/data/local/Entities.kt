package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val bankedGold: Int = 150,
    val unlockedSitesCsv: String = "emerald_canopy",
    val totalMatches: Int = 0,
    val totalCombos: Int = 0,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val exactRollDefault: Boolean = false,
    val ownedDiceSkinsCsv: String = "ivory_bone",
    val equippedDiceSkin: String = "ivory_bone",
    val ownedHopTrailsCsv: String = "classic",
    val equippedHopTrail: String = "classic",
    val lastDailyChestDayEpoch: Long = 0L,
    val dailyBonusAdDayEpoch: Long = 0L
)

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val winnerName: String,
    val winnerCharacterId: String,
    val siteId: String,
    val playerCount: Int,
    val rounds: Int,
    val combosTriggered: Int,
    val trapsSprung: Int,
    val goldEarned: Int,
    val timestampMs: Long = System.currentTimeMillis()
)
