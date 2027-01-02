package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class AppScreen {
    TITLE,
    LOBBY,
    GAME,
    VICTORY
}

enum class PlayMode(val label: String) {
    TABLETOP_FLAT("Tabletop Flat"),
    HANDHELD("Handheld")
}

enum class MatchLength(
    val label: String,
    val goalTile: Int,
    val approxMinutes: String,
    val gateTiles: List<Int>,
    val bountyLeadThreshold: Int
) {
    SPRINT_50("Sprint", 50, "~6 min", listOf(25), 8),
    FULL_100("Full Expedition", 100, "~15 min", listOf(25, 50, 75), 12);

    val templeThresholdTile: Int get() = (goalTile * 0.82f).toInt()
}

enum class DiceSkin(
    val id: String,
    val displayName: String,
    val costGold: Int,
    val desc: String
) {
    IVORY_BONE("ivory_bone", "Ivory Bone", 0, "Classic carved expedition dice"),
    GLOWING_JADE("glowing_jade", "Glowing Jade", 250, "Translucent emerald rune stone"),
    MOLTEN_OBSIDIAN("molten_obsidian", "Molten Obsidian", 450, "Cracked volcanic lava core"),
    SUN_GOLD("sun_gold", "Sun-Gold Filigree", 700, "Ancient sapphire-studded gold");

    companion object {
        fun fromId(id: String): DiceSkin = entries.firstOrNull { it.id == id } ?: IVORY_BONE
    }
}

enum class HopTrailStyle(
    val id: String,
    val displayName: String,
    val costGold: Int,
    val desc: String
) {
    CLASSIC("classic", "Classic", 0, "Clean stone stepping arc"),
    FIREFLY_GLOW("firefly_glow", "Firefly Glow", 200, "Golden forest motes trail"),
    JADE_SPARKS("jade_sparks", "Jade Sparks", 350, "Emerald crystal shard wake"),
    EMBER_FOOTPRINTS("ember_footprints", "Ember Footprints", 500, "Scorching magma step marks");

    companion object {
        fun fromId(id: String): HopTrailStyle = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class TileType {
    START,
    RED,
    GREEN,
    BLUE,
    CAMP,
    TEMPLE
}

enum class ItemType(val displayName: String, val shortDesc: String) {
    MACHETE("Machete", "Cuts Plant hazards & +2 tiles"),
    ANTIDOTE("Antidote", "Blocks Poison & heals +1 Heart"),
    TORCH("Torch", "Repels Beast & Ambush hazards"),
    ROPE("Rope", "Escapes Trap & Fall setbacks"),
    AMULET("Amulet", "Reflects Curses to leader"),
    COMPASS("Compass", "Bonus shortcut guidance");

    fun comboHint(): String = when (this) {
        MACHETE -> "Machete — Negates Vine & Bramble hazards for +2 tiles & +40G."
        ANTIDOTE -> "Antidote — Blocks Poison damage & restores +1 Heart."
        TORCH -> "Torch — Repels Beast & Ambush hazards with bonus counter push."
        ROPE -> "Rope — Escapes Pit, Fall & Trap setbacks safely."
        AMULET -> "Amulet — Reflects incoming Curses onto the leading rival."
        COMPASS -> "Compass — Boosts Shortcut & Ruins discovery for extra tiles."
    }
}

enum class StatusType(val displayName: String, val isBuff: Boolean) {
    SHIELDED("Shielded", true),
    POISONED("Poisoned", false),
    ROOTED("Rooted", false),
    CONFUSED("Confused", false),
    SLOWED("Slowed", false),
    SWIFT("Swift +2", true),
    GOLD_X2("Gold x2", true),
    DOUBLE_ROLL("Lucky Roll", true),
    HEXED("Hexed", false),
    SILENCED("Fever Mist", false),
    TWIN_PATHS("Twin Paths", true),
    CAPPED_FOUR("Capped 4", false),
    PHANTOM_DICE("Phantom", true)
}

data class StatusEffect(
    val type: StatusType,
    val turnsRemaining: Int,
    val skipNextTick: Boolean = false
)

enum class GlobalWeather(val displayName: String, val effectSummary: String) {
    CLEAR("Clear", "Standard expedition rules"),
    SUNLIT("Sunlit", "Heals overheal into Shield"),
    MONSOON("Monsoon", "Water/Terrain hazards hit harder"),
    ECLIPSE("Eclipse", "Red penalties +1; Gambles doubled")
}

enum class BotDifficulty(val label: String) {
    EASY("Easy"),
    TACTICAL("Tactical")
}

enum class GameSpeed(val speedFactor: Float, val label: String) {
    NORMAL(1.0f, "1x"),
    BRISK(1.5f, "1.5x"),
    FAST(2.0f, "2x");

    fun next(): GameSpeed = when (this) {
        NORMAL -> BRISK
        BRISK -> FAST
        FAST -> NORMAL
    }
}

enum class ExplorerType(
    val id: String,
    val displayName: String,
    val roleBadge: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val passiveName: String,
    val passiveDesc: String,
    val activeName: String,
    val activeDesc: String,
    val activeCooldownTurns: Int,
    val comboAffinity: String
) {
    SAFARI_SCOUT(
        id = "safari_scout",
        displayName = "Safari Scout",
        roleBadge = "TRAILBLAZER",
        accentHex = 0xFFE59A38,
        secondaryHex = 0xFF8C5319,
        passiveName = "Sure Footing",
        passiveDesc = "+1 bonus tile whenever rolling doubles.",
        activeName = "Trail Dash",
        activeDesc = "Add +3 bonus tiles to your next roll this turn.",
        activeCooldownTurns = 3,
        comboAffinity = "SHORTCUT, SPEED"
    ),
    JUNGLE_BOTANIST(
        id = "jungle_botanist",
        displayName = "Jungle Botanist",
        roleBadge = "HERBALIST",
        accentHex = 0xFF33C474,
        secondaryHex = 0xFF145E37,
        passiveName = "Field Apothecary",
        passiveDesc = "Immune to Poison Gold drain; crafts Antidote on Plant tiles.",
        activeName = "Healing Brew",
        activeDesc = "Restore +1 Heart (max 4) and cure all debuffs.",
        activeCooldownTurns = 4,
        comboAffinity = "PLANT, HEAL"
    ),
    RELIC_HUNTER(
        id = "relic_hunter",
        displayName = "Relic Hunter",
        roleBadge = "FORTUNE",
        accentHex = 0xFFF2C14E,
        secondaryHex = 0xFF8D6315,
        passiveName = "Golden Eye",
        passiveDesc = "+35% Gold from all sources; starts with +50 Gold.",
        activeName = "Golden Snatch",
        activeDesc = "Siphon 45 Gold directly from the leading rival.",
        activeCooldownTurns = 4,
        comboAffinity = "FORTUNE, GAMBLE"
    ),
    SHADOW_TRACKER(
        id = "shadow_tracker",
        displayName = "Shadow Tracker",
        roleBadge = "STEALTH",
        accentHex = 0xFF8B72E8,
        secondaryHex = 0xFF3C2D75,
        passiveName = "Silent Step",
        passiveDesc = "50% chance to dodge Ambush & Trap hazards completely.",
        activeName = "Smoke Vanish",
        activeDesc = "Gain Shielded and bypass traps for this turn.",
        activeCooldownTurns = 4,
        comboAffinity = "TRAP, AMBUSH"
    ),
    MAPMAKER(
        id = "mapmaker",
        displayName = "Mapmaker",
        roleBadge = "CHARTING",
        accentHex = 0xFF3CBEC4,
        secondaryHex = 0xFF185E63,
        passiveName = "Surveyor",
        passiveDesc = "Sees 3 tiles ahead; +2 bonus tiles on Ruins tiles.",
        activeName = "Chart Shortcut",
        activeDesc = "Leap forward to the nearest Green tile within 5 spaces.",
        activeCooldownTurns = 4,
        comboAffinity = "RUINS, CHART"
    ),
    MYSTIC_GUIDE(
        id = "mystic_guide",
        displayName = "Mystic Guide",
        roleBadge = "SPIRIT SENSE",
        accentHex = 0xFF56D2FF,
        secondaryHex = 0xFF195F7A,
        passiveName = "Ancestral Echo",
        passiveDesc = "+25 Gold on every Blue tile and mystic fortune bonus.",
        activeName = "Spirit Ward",
        activeDesc = "Cleanse debuffs, gain +35 Gold, and slow the leader.",
        activeCooldownTurns = 3,
        comboAffinity = "MAGIC, BLUE"
    );

    val accentColor: Color get() = Color(accentHex)
    val secondaryColor: Color get() = Color(secondaryHex)
}

enum class TrapType(val displayName: String, val shortDesc: String) {
    SNARE_TRAP("Snare Trap", "Pulls victim back 3 tiles"),
    DART_TRAP("Dart Trap", "Deals 1 Heart damage"),
    QUICKSAND_TRAP("Quicksand", "Slows victim & steals 25G")
}

data class PlacedTrap(
    val tileIndex: Int,
    val ownerId: Int,
    val ownerName: String,
    val ownerColorHex: Long,
    val type: TrapType
)

data class BoardObstruction(
    val tileIndex: Int,
    val ownerId: Int,
    val label: String,
    val turnsRemaining: Int
)

enum class TacticalActionType(
    val title: String,
    val goldCost: Int,
    val summary: String
) {
    HELP(
        title = "Help Ally",
        goldCost = 40,
        summary = "Heal +1 Heart, grant Shield & +15G Goodwill"
    ),
    BACKSTAB(
        title = "Backstab",
        goldCost = 60,
        summary = "Steal 45G & knock rival back 2 tiles"
    ),
    OBSTRUCT(
        title = "Obstruct",
        goldCost = 55,
        summary = "Slow rival & drop vine barrier ahead"
    ),
    SET_TRAP(
        title = "Set Trap",
        goldCost = 50,
        summary = "Plant hidden hazard on any board tile"
    )
}

data class PlayerStats(
    val combosTriggered: Int = 0,
    val trapsSprung: Int = 0,
    val rivalsHelped: Int = 0,
    val backstabsLanded: Int = 0,
    val redTilesHit: Int = 0,
    val greenTilesHit: Int = 0,
    val blueTilesHit: Int = 0
)

data class PlayerState(
    val id: Int,
    val name: String,
    val explorer: ExplorerType,
    val isBot: Boolean = false,
    val botDifficulty: BotDifficulty = BotDifficulty.TACTICAL,
    val tileIndex: Int = 0,
    val hearts: Int = 3,
    val maxHearts: Int = 4,
    val gold: Int = 100,
    val inventory: List<ItemType> = emptyList(),
    val statuses: List<StatusEffect> = emptyList(),
    val activeCooldown: Int = 0,
    val dashBonus: Int = 0,
    val tacticalCharges: Int = 1,
    val preRollActionUsed: Boolean = false,
    val isEliminated: Boolean = false,
    val hasUsedRevive: Boolean = false,
    val stats: PlayerStats = PlayerStats()
) {
    fun hasStatus(type: StatusType): Boolean = statuses.any { it.type == type }
    fun hasItem(type: ItemType): Boolean = inventory.contains(type)
}

enum class CardRarity(val label: String, val accentHex: Long) {
    COMMON("COMMON", 0xFFD9C7A3),
    RARE("RARE", 0xFF4BE8D8),
    EPIC("EPIC", 0xFFFFD66B),
    CURSED("CURSED", 0xFFFF5E5B)
}

data class FloatingPopup(
    val id: Long = System.nanoTime(),
    val tileIndex: Int,
    val text: String,
    val colorHex: Long
)

data class BoardTile(
    val index: Int,
    val type: TileType,
    val normX: Float,
    val normY: Float,
    val emblemIndex: Int = 0,
    val zoneIndex: Int = 0,
    val assignedEventId: String = ""
)

data class EventChoice(
    val id: String,
    val label: String,
    val subLabel: String,
    val isRisky: Boolean = false
)

enum class EventEffectType {
    MOVE_DELTA,
    GOLD_DELTA,
    HEART_DELTA,
    ADD_ITEM,
    ADD_STATUS,
    REMOVE_ITEM,
    CLEAR_DEBUFFS,
    SET_WEATHER,
    EXTRA_TURN,
    SWAP_LEADER,
    TELEPORT_RANDOM,
    DUEL,
    GLOBAL_SHIFT,
    CARAVAN_TAX,
    BRIDGE_TOLL,
    STAMPEDE_SHUFFLE,
    CHAOS_INVENTORY,
    NEXT_GREEN,
    PREV_RED,
    MYSTERY_CHEST,
    MYSTERY_POTION,
    ECHO_DRUMS,
    TIME_WARP,
    MIRAGE,
    TRANSFER_DEBUFF,
    TOLL_GATE,
    QUAKE,
    STAMPEDE_KNOCK,
    FLASH_FLOOD,
    SITE_PUNISHMENT,
    SITE_REWARD,
    CHOICE_ONLY
}

data class TileEvent(
    val id: String,
    val color: TileType,
    val title: String,
    val description: String,
    val tags: Set<String>,
    val effectType: EventEffectType,
    val magnitude: Int = 0,
    val secondaryMagnitude: Int = 0,
    val goldDelta: Int = 0,
    val moveDelta: Int = 0,
    val itemReward: ItemType? = null,
    val statusApplied: StatusType? = null,
    val statusTurns: Int = 2,
    val weatherApplied: GlobalWeather? = null,
    val sfxKey: String = "card_flip",
    val choices: List<EventChoice> = emptyList(),
    val siteExclusiveId: String? = null,
    val rarity: CardRarity = CardRarity.COMMON,
    val artResName: String = ""
)

data class ComboTriggerResult(
    val name: String,
    val description: String,
    val sourceLabel: String,
    val targetLabel: String,
    val negatePenalty: Boolean = false,
    val bonusTiles: Int = 0,
    val bonusGold: Int = 0,
    val bonusHearts: Int = 0,
    val addStatus: StatusType? = null,
    val addItem: ItemType? = null,
    val consumeItem: ItemType? = null,
    val knockRivalBack: Int = 0,
    val grantExtraTurn: Boolean = false,
    val reflectCurseToLeader: Boolean = false,
    val clearPoison: Boolean = false,
    val doubleOutcome: Boolean = false,
    val extraRedKnockback: Int = 0
)

enum class VfxKind {
    HELP,
    BACKSTAB,
    OBSTRUCT,
    TRAP_PLACE,
    TRAP_SNAP,
    COMBO,
    HEAL,
    GOLD,
    HAZARD,
    ABILITY
}

data class ActiveVfx(
    val id: Long = System.nanoTime(),
    val kind: VfxKind,
    val message: String,
    val tileIndex: Int? = null,
    val targetPlayerId: Int? = null,
    val accentHex: Long = 0xFFFFD97D
)

enum class TurnPhase {
    PASS_DEVICE,
    PRE_ROLL,
    ROLLING,
    DOUBLES_CHOICE,
    MOVING,
    RESOLVING_CARD,
    CHOICE_PENDING,
    ELIMINATED_NOTICE,
    VICTORY
}

enum class PendingCardKind {
    TILE_EVENT,
    CAMPFIRE_BAZAAR,
    JUNGLE_CLASH
}

data class DoublesChoiceState(
    val dieValue: Int,
    val fullMove: Int,
    val halfMove: Int,
    val fullTile: Int,
    val halfTile: Int,
    val fullBadge: String = "",
    val halfBadge: String = "",
    val botPickFull: Boolean? = null
)

data class PreEventSnapshot(
    val players: List<PlayerState>,
    val weather: GlobalWeather,
    val weatherRoundsLeft: Int,
    val traps: List<PlacedTrap>,
    val obstructions: List<BoardObstruction>
)

data class PendingCardState(
    val event: TileEvent,
    val combos: List<ComboTriggerResult>,
    val resolvedSummary: String,
    val tileIndex: Int,
    val grantsExtraTurn: Boolean = false,
    val outcomeIsNegative: Boolean = false,
    val botSelectedChoiceId: String? = null,
    val preEventSnapshot: PreEventSnapshot? = null,
    val kind: PendingCardKind = PendingCardKind.TILE_EVENT,
    val targetPlayerId: Int? = null
)

data class LobbySeatConfig(
    val slotIndex: Int,
    val name: String,
    val explorer: ExplorerType,
    val isBot: Boolean,
    val botDifficulty: BotDifficulty = BotDifficulty.TACTICAL
)

data class GameState(
    val siteId: String = "emerald_canopy",
    val exactRollRequired: Boolean = false,
    val roundNumber: Int = 1,
    val activePlayerIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.PRE_ROLL,
    val players: List<PlayerState> = emptyList(),
    val boardTiles: List<BoardTile> = emptyList(),
    val traps: List<PlacedTrap> = emptyList(),
    val obstructions: List<BoardObstruction> = emptyList(),
    val weather: GlobalWeather = GlobalWeather.CLEAR,
    val weatherRoundsLeft: Int = 0,
    val die1: Int = 3,
    val die2: Int = 5,
    val lastRollTotal: Int = 0,
    val lastRollNote: String = "",
    val lastEvent: TileEvent? = null,
    val pendingCard: PendingCardState? = null,
    val eliminationMessage: String? = null,
    val winnerId: Int? = null,
    val victoryByLastStanding: Boolean = false,
    val statusBanner: String = "",
    val recentLog: List<String> = emptyList(),
    val activeVfx: ActiveVfx? = null,
    val floatingPopups: List<FloatingPopup> = emptyList(),
    val shakeTriggerId: Long = 0L,
    val adRerollUsedThisTurn: Boolean = false,
    val matchGoldEarnedForBank: Int = 0,
    val revealedTiles: Set<Int> = setOf(0, 100),
    val goalTile: Int = 100,
    val matchLength: MatchLength = MatchLength.FULL_100,
    val claimedGates: Set<Int> = emptySet(),
    val bountyPlayerId: Int? = null,
    val lastRollBreakdown: String = "",
    val turnFlashSeqId: Long = 0L,
    val templeAwakened: Boolean = false,
    val visitedBazaarGates: Map<Int, Set<Int>> = emptyMap(),
    val pendingBazaarGate: Int? = null,
    val pendingDoublesChoice: DoublesChoiceState? = null,
    val deferredTileLanding: Boolean = false
) {
    val activePlayer: PlayerState? get() = players.getOrNull(activePlayerIndex)
    val alivePlayers: List<PlayerState> get() = players.filter { !it.isEliminated }
    val maxTileReached: Int get() = players.filter { !it.isEliminated }.maxOfOrNull { it.tileIndex } ?: (players.maxOfOrNull { it.tileIndex } ?: 0)
    val isLateGameIntensity: Boolean get() = maxTileReached >= (goalTile * 0.75f).toInt()
    fun isTileRevealed(index: Int): Boolean = index == 0 || index == goalTile || index in revealedTiles
    val currentZoneName: String
        get() = if (goalTile <= 50) {
            when {
                maxTileReached >= 26 -> "Inner Temple Ascent"
                else -> "Outer Canopy & Camp"
            }
        } else {
            when {
                maxTileReached >= 76 -> "Inner Temple Ascent"
                maxTileReached >= 51 -> "Ancient Mossy Ruins"
                maxTileReached >= 26 -> "River Gorge & Falls"
                else -> "Outer Canopy & Camp"
            }
        }
}
