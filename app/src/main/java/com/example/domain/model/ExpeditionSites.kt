package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class AmbientParticleKind {
    FIREFLY,
    MIST_DROP,
    EMBER,
    SPORE
}

data class ExpeditionSite(
    val id: String,
    val name: String,
    val shortName: String,
    val tagline: String,
    val unlockCost: Int,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val frameOuterHex: Long,
    val frameInnerHex: Long,
    val boardGroundHex: Long,
    val boardGroundAltHex: Long,
    val templeBaseHex: Long,
    val templeGlowHex: Long,
    val particleHex: Long,
    val particleKind: AmbientParticleKind,
    val redTileHex: Long,
    val greenTileHex: Long,
    val blueTileHex: Long,
    val campTileHex: Long,
    val rewardMultiplier: Float,
    val sitePunishmentTitle: String,
    val sitePunishmentDesc: String,
    val siteRewardTitle: String,
    val siteRewardDesc: String,
    val twistBadge: String,
    val redBias: Int,
    val greenBias: Int,
    val blueBias: Int,
    val preferredTags: Set<String>
) {
    val bgTop: Color get() = Color(bgTopHex)
    val bgBottom: Color get() = Color(bgBottomHex)
    val frameOuter: Color get() = Color(frameOuterHex)
    val frameInner: Color get() = Color(frameInnerHex)
    val boardGround: Color get() = Color(boardGroundHex)
    val boardGroundAlt: Color get() = Color(boardGroundAltHex)
    val templeBase: Color get() = Color(templeBaseHex)
    val templeGlow: Color get() = Color(templeGlowHex)
    val particleColor: Color get() = Color(particleHex)
    val redTileColor: Color get() = Color(redTileHex)
    val greenTileColor: Color get() = Color(greenTileHex)
    val blueTileColor: Color get() = Color(blueTileHex)
    val campTileColor: Color get() = Color(campTileHex)
}

object ExpeditionSites {
    val EMERALD_CANOPY = ExpeditionSite(
        id = "emerald_canopy",
        name = "Emerald Canopy",
        shortName = "Canopy",
        tagline = "Ancient mahogany jungle spiral lit by warm torches.",
        unlockCost = 0,
        bgTopHex = 0xFF143D29,
        bgBottomHex = 0xFF0A1F18,
        frameOuterHex = 0xFF4D2B19,
        frameInnerHex = 0xFF7B4E2C,
        boardGroundHex = 0xFF28472D,
        boardGroundAltHex = 0xFF1C3522,
        templeBaseHex = 0xFF6B7364,
        templeGlowHex = 0xFF2CE68B,
        particleHex = 0xFFFFEA8A,
        particleKind = AmbientParticleKind.FIREFLY,
        redTileHex = 0xFFD93B3B,
        greenTileHex = 0xFF2AB35E,
        blueTileHex = 0xFF2D8FE0,
        campTileHex = 0xFF9F7A52,
        rewardMultiplier = 1.0f,
        sitePunishmentTitle = "Canopy Snare",
        sitePunishmentDesc = "Red traps have a chance to sap 15 extra Gold.",
        siteRewardTitle = "Sunlit Bounty",
        siteRewardDesc = "Camp crates restore +10 extra Gold & +1 Charge faster.",
        twistBadge = "BALANCED",
        redBias = 20,
        greenBias = 18,
        blueBias = 16,
        preferredTags = setOf("SHORTCUT", "PLANT", "BEAST")
    )

    val SUNKEN_RUINS = ExpeditionSite(
        id = "sunken_ruins",
        name = "Sunken Ruins",
        shortName = "Ruins",
        tagline = "Flooded sandstone temple courtyards & turquoise glyphs.",
        unlockCost = 500,
        bgTopHex = 0xFF0F3B4C,
        bgBottomHex = 0xFF071C24,
        frameOuterHex = 0xFF4B5650,
        frameInnerHex = 0xFF7D8E84,
        boardGroundHex = 0xFF1F4C54,
        boardGroundAltHex = 0xFF143840,
        templeBaseHex = 0xFF839188,
        templeGlowHex = 0xFF3CECE5,
        particleHex = 0xFFA2F7F5,
        particleKind = AmbientParticleKind.MIST_DROP,
        redTileHex = 0xFFCF4856,
        greenTileHex = 0xFF28B59B,
        blueTileHex = 0xFF3AA6F0,
        campTileHex = 0xFF7E9990,
        rewardMultiplier = 1.15f,
        sitePunishmentTitle = "Tidal Undertow",
        sitePunishmentDesc = "Water & Ruins Red tiles push explorers 1 extra tile back.",
        siteRewardTitle = "Relic Resonance",
        siteRewardDesc = "Green tiles grant +20 bonus Gold & more Relic drops.",
        twistBadge = "+15% GOLD • RUINS",
        redBias = 19,
        greenBias = 17,
        blueBias = 18,
        preferredTags = setOf("RUINS", "WATER", "CHART")
    )

    val VOLCANIC_CAVERN = ExpeditionSite(
        id = "volcanic_cavern",
        name = "Volcanic Cavern",
        shortName = "Volcano",
        tagline = "Obsidian stone spiral laced with glowing molten magma.",
        unlockCost = 1000,
        bgTopHex = 0xFF4A1811,
        bgBottomHex = 0xFF1A0907,
        frameOuterHex = 0xFF352828,
        frameInnerHex = 0xFF6B3A26,
        boardGroundHex = 0xFF2C1E1D,
        boardGroundAltHex = 0xFF201312,
        templeBaseHex = 0xFF534848,
        templeGlowHex = 0xFFFF8826,
        particleHex = 0xFFFFAE42,
        particleKind = AmbientParticleKind.EMBER,
        redTileHex = 0xFFE8412C,
        greenTileHex = 0xFF7EBC38,
        blueTileHex = 0xFF4E86F5,
        campTileHex = 0xFF8A5A42,
        rewardMultiplier = 1.25f,
        sitePunishmentTitle = "Magma Scorch",
        sitePunishmentDesc = "Red hazard knockbacks deal +1 extra tile & singe 20 Gold.",
        siteRewardTitle = "Obsidian Jackpot",
        siteRewardDesc = "All Gold rewards boosted +25% across the entire match!",
        twistBadge = "+25% GOLD • HIGH STAKES",
        redBias = 22,
        greenBias = 16,
        blueBias = 16,
        preferredTags = setOf("TRAP", "FALL", "FORTUNE")
    )

    val MYSTIC_SWAMP = ExpeditionSite(
        id = "mystic_swamp",
        name = "Mystic Swamp",
        shortName = "Swamp",
        tagline = "Bioluminescent cypress bog swirling with spirit spores.",
        unlockCost = 1500,
        bgTopHex = 0xFF2A1846,
        bgBottomHex = 0xFF100C24,
        frameOuterHex = 0xFF372C47,
        frameInnerHex = 0xFF604A7A,
        boardGroundHex = 0xFF232B3A,
        boardGroundAltHex = 0xFF161E2B,
        templeBaseHex = 0xFF685F7A,
        templeGlowHex = 0xFFC56EFF,
        particleHex = 0xFFD994FF,
        particleKind = AmbientParticleKind.SPORE,
        redTileHex = 0xFFD93E7A,
        greenTileHex = 0xFF33D4A3,
        blueTileHex = 0xFF6A8BFF,
        campTileHex = 0xFF6E6288,
        rewardMultiplier = 1.35f,
        sitePunishmentTitle = "Spore Miasma",
        sitePunishmentDesc = "Blue gambles & Poison hazards drain 15 Gold to the swamp.",
        siteRewardTitle = "Spirit Surge",
        siteRewardDesc = "Combos award +40 bonus Gold & +35% bank payout!",
        twistBadge = "+35% GOLD • MAGIC",
        redBias = 18,
        greenBias = 16,
        blueBias = 20,
        preferredTags = setOf("MAGIC", "POISON", "CURSE", "GAMBLE")
    )

    val ALL: List<ExpeditionSite> = listOf(
        EMERALD_CANOPY,
        SUNKEN_RUINS,
        VOLCANIC_CAVERN,
        MYSTIC_SWAMP
    )

    fun byId(id: String): ExpeditionSite = ALL.firstOrNull { it.id == id } ?: EMERALD_CANOPY
}
