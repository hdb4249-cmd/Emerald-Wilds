package com.example.engine

import com.example.domain.model.ComboTriggerResult
import com.example.domain.model.ExplorerType
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusType
import com.example.domain.model.TileEvent
import com.example.domain.model.TileType

/**
 * Rule-driven Emergent Combo Engine implementing all 18 core synergies
 * combining Items, Buffs/Debuffs, Explorer Passives, and Global Weather.
 */
object ComboResolver {

    fun evaluate(
        player: PlayerState,
        event: TileEvent,
        weather: GlobalWeather
    ): List<ComboTriggerResult> {
        val results = mutableListOf<ComboTriggerResult>()
        val tags = event.tags

        // 1. Vine Cleaver: Machete + PLANT Red Tile (single-use save)
        if (player.hasItem(ItemType.MACHETE) && event.color == TileType.RED && "PLANT" in tags) {
            results += ComboTriggerResult(
                name = "Vine Cleaver!",
                description = "Machete slashes the hazard away: +2 tiles & +40G (consumed).",
                sourceLabel = "Machete",
                targetLabel = event.title,
                negatePenalty = true,
                bonusTiles = 2,
                bonusGold = 40,
                consumeItem = ItemType.MACHETE
            )
        }

        // 2. Venom Immunity: Antidote + POISON tile (single-use save)
        if (player.hasItem(ItemType.ANTIDOTE) && "POISON" in tags && event.color != TileType.GREEN) {
            results += ComboTriggerResult(
                name = "Venom Immunity!",
                description = "Antidote purges toxin, heals +1 Heart & grants Shield (consumed).",
                sourceLabel = "Antidote",
                targetLabel = "Poison",
                negatePenalty = true,
                bonusHearts = 1,
                addStatus = StatusType.SHIELDED,
                clearPoison = true,
                consumeItem = ItemType.ANTIDOTE
            )
        }

        // 3. Fire Repellent: Torch + BEAST/AMBUSH Red tile (single-use save)
        if (player.hasItem(ItemType.TORCH) && event.color == TileType.RED && ("BEAST" in tags || "AMBUSH" in tags)) {
            results += ComboTriggerResult(
                name = "Fire Repellent!",
                description = "Torch scares the beast toward the closest rival (-2 tiles, consumed)!",
                sourceLabel = "Torch",
                targetLabel = "Beast",
                negatePenalty = true,
                knockRivalBack = 2,
                consumeItem = ItemType.TORCH
            )
        }

        // 4. Master Climber: Rope + FALL/TRAP Red tile (single-use save)
        if (player.hasItem(ItemType.ROPE) && event.color == TileType.RED && ("FALL" in tags || "TRAP" in tags)) {
            results += ComboTriggerResult(
                name = "Master Climber!",
                description = "Rope swings safely over danger & advances +2 tiles (consumed).",
                sourceLabel = "Rope",
                targetLabel = "Trap/Fall",
                negatePenalty = true,
                bonusTiles = 2,
                consumeItem = ItemType.ROPE
            )
        }

        // 5. Hex Reflection: Amulet + CURSE tile (single-use save)
        if (player.hasItem(ItemType.AMULET) && "CURSE" in tags) {
            results += ComboTriggerResult(
                name = "Hex Reflection!",
                description = "Amulet bounces the curse to the leader & grants +50G (consumed)!",
                sourceLabel = "Amulet",
                targetLabel = "Curse",
                negatePenalty = true,
                reflectCurseToLeader = true,
                bonusGold = 50,
                consumeItem = ItemType.AMULET
            )
        }

        // 6. Canopy Express: Swift + SHORTCUT Green tile
        if (player.hasStatus(StatusType.SWIFT) && event.color == TileType.GREEN && "SHORTCUT" in tags) {
            results += ComboTriggerResult(
                name = "Canopy Express!",
                description = "Swift Boots supercharge shortcut (+3 extra tiles)!",
                sourceLabel = "Swift Boots",
                targetLabel = "Shortcut",
                bonusTiles = 3
            )
        }

        // 7. Treasure Fever: Gold x2 + FORTUNE tile
        if (player.hasStatus(StatusType.GOLD_X2) && "FORTUNE" in tags) {
            results += ComboTriggerResult(
                name = "Treasure Fever!",
                description = "Double-Gold Blessing yields massive riches & +1 Heart if rich!",
                sourceLabel = "Gold x2",
                targetLabel = "Fortune",
                doubleOutcome = true,
                bonusGold = 50,
                bonusHearts = if (player.gold >= 250) 1 else 0
            )
        }

        // 8. Flash Flood Chain: Monsoon + WATER/TERRAIN Red tile
        if (weather == GlobalWeather.MONSOON && event.color == TileType.RED && ("WATER" in tags || "TERRAIN" in tags)) {
            results += ComboTriggerResult(
                name = "Mega Flood Chain!",
                description = "Monsoon surges hazards — rivals also slide back 2 tiles!",
                sourceLabel = "Monsoon",
                targetLabel = "Flood",
                extraRedKnockback = 1,
                knockRivalBack = 2
            )
        }

        // 9. Blood-Moon Overdrive: Eclipse + CURSE/GAMBLE Blue tile
        if (weather == GlobalWeather.ECLIPSE && event.color == TileType.BLUE && ("CURSE" in tags || "GAMBLE" in tags)) {
            results += ComboTriggerResult(
                name = "Blood-Moon Overdrive!",
                description = "Eclipse amplifies mystic stakes: double reward odds!",
                sourceLabel = "Eclipse",
                targetLabel = event.title,
                doubleOutcome = true,
                bonusGold = 35
            )
        }

        // 10. Sunlit Blessing: Sunlit + HEAL Green tile
        if (weather == GlobalWeather.SUNLIT && event.color == TileType.GREEN && "HEAL" in tags) {
            results += ComboTriggerResult(
                name = "Sunlit Blessing!",
                description = "Warm rays overheal you into a protective Shield!",
                sourceLabel = "Sunlit",
                targetLabel = "Heal",
                addStatus = StatusType.SHIELDED,
                bonusGold = 25
            )
        }

        // 11. Inverted Chaos: Twin Paths + any Red tile
        if (player.hasStatus(StatusType.TWIN_PATHS) && event.color == TileType.RED) {
            results += ComboTriggerResult(
                name = "Inverted Chaos!",
                description = "Twin Paths flips the hazard into +4 tiles & +60 Gold!",
                sourceLabel = "Twin Paths",
                targetLabel = event.title,
                negatePenalty = true,
                bonusTiles = 4,
                bonusGold = 60
            )
        }

        // 12. Double-Down Gamble: DoubleRoll + GAMBLE Blue tile
        if (player.hasStatus(StatusType.DOUBLE_ROLL) && event.color == TileType.BLUE && "GAMBLE" in tags) {
            results += ComboTriggerResult(
                name = "Double-Down Gamble!",
                description = "Lucky Roll bends fate: +40 bonus Gold & +1 tile!",
                sourceLabel = "Lucky Roll",
                targetLabel = "Gamble",
                bonusGold = 40,
                bonusTiles = 1
            )
        }

        // 13. Aegis Shatter: Shielded + STAMPEDE or QUAKE
        if (player.hasStatus(StatusType.SHIELDED) && ("STAMPEDE" in tags || "QUAKE" in tags)) {
            results += ComboTriggerResult(
                name = "Aegis Shatter!",
                description = "Shield absorbs shockwave & grants an EXTRA TURN!",
                sourceLabel = "Shield",
                targetLabel = event.title,
                negatePenalty = true,
                grantExtraTurn = true
            )
        }

        // 14. Poisoned Greed: Poisoned + FORTUNE tile
        if (player.hasStatus(StatusType.POISONED) && "FORTUNE" in tags) {
            results += ComboTriggerResult(
                name = "Poisoned Greed!",
                description = "Spends 25G from your bounty to purge Poison instantly.",
                sourceLabel = "Poisoned",
                targetLabel = "Fortune",
                bonusGold = -25,
                clearPoison = true
            )
        }

        // 15. Mapmaker's Shortcut: Mapmaker + RUINS tile
        if (player.explorer == ExplorerType.MAPMAKER && "RUINS" in tags) {
            results += ComboTriggerResult(
                name = "Surveyor's Shortcut!",
                description = "Mapmaker reads the ruins: +2 bonus tiles!",
                sourceLabel = "Mapmaker",
                targetLabel = "Ruins",
                bonusTiles = 2
            )
        }

        // 16. Herbalist's Brew: Jungle Botanist + PLANT or HEAL tile (skip G05 Antidote Herbs collision)
        if (player.explorer == ExplorerType.JUNGLE_BOTANIST && ("PLANT" in tags || "HEAL" in tags) &&
            player.inventory.size < 3 && !player.hasItem(ItemType.ANTIDOTE) &&
            event.itemReward != ItemType.ANTIDOTE
        ) {
            results += ComboTriggerResult(
                name = "Herbalist's Brew!",
                description = "Botanist crafts a free Antidote from wild herbs!",
                sourceLabel = "Botanist",
                targetLabel = "Plant/Heal",
                addItem = ItemType.ANTIDOTE
            )
        }

        // 17. Fortune Hunter's Jackpot: Relic Hunter + GAMBLE or FORTUNE
        if (player.explorer == ExplorerType.RELIC_HUNTER && ("GAMBLE" in tags || "FORTUNE" in tags)) {
            results += ComboTriggerResult(
                name = "Hunter's Jackpot!",
                description = "Relic Hunter scores +35 bonus Gold from lucky intuition!",
                sourceLabel = "Relic Hunter",
                targetLabel = "Fortune",
                bonusGold = 35
            )
        }

        // 18. Spirit Resonance: Mystic Guide + BLUE tile
        if (player.explorer == ExplorerType.MYSTIC_GUIDE && event.color == TileType.BLUE) {
            results += ComboTriggerResult(
                name = "Spirit Resonance!",
                description = "Mystic Guide channels +25 Gold from the arcane tile!",
                sourceLabel = "Mystic Guide",
                targetLabel = "Blue Wild",
                bonusGold = 25
            )
        }

        // 19. Compass Guidance: Compass + SHORTCUT or CHART tile
        if (player.hasItem(ItemType.COMPASS) && ("SHORTCUT" in tags || "CHART" in tags)) {
            results += ComboTriggerResult(
                name = "True North!",
                description = "Compass charts a cleaner trail: +2 bonus tiles!",
                sourceLabel = "Compass",
                targetLabel = "Shortcut/Chart",
                bonusTiles = 2
            )
        }

        return results
    }
}
