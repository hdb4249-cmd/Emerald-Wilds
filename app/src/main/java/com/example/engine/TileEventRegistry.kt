package com.example.engine

import com.example.domain.model.EventChoice
import com.example.domain.model.EventEffectType
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.StatusType
import com.example.domain.model.TileEvent
import com.example.domain.model.TileType

object TileEventRegistry {

    // 25 RED TILES — JUNGLE HAZARDS
    val RED_EVENTS: List<TileEvent> = listOf(
        TileEvent("R01", TileType.RED, "Quicksand Pit", "Sink in! Move back 3 tiles unless holding a Rope.", setOf("TRAP", "TERRAIN"), EventEffectType.MOVE_DELTA, -3, sfxKey = "tile_red"),
        TileEvent("R02", TileType.RED, "Venomous Viper", "Lose 1 Heart and gain Poisoned (lose 20G next 2 turns).", setOf("POISON", "BEAST"), EventEffectType.HEART_DELTA, -1, statusApplied = StatusType.POISONED, statusTurns = 2, sfxKey = "beast_roar"),
        TileEvent("R03", TileType.RED, "Carnivorous Vines", "Gain Rooted — skip your next movement roll.", setOf("PLANT", "TRAP"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.ROOTED, statusTurns = 1, sfxKey = "tile_red"),
        TileEvent("R04", TileType.RED, "Monsoon Mudslide", "Slide back 4 tiles; sets Global Weather to Monsoon (2 rounds).", setOf("WEATHER", "TERRAIN"), EventEffectType.MOVE_DELTA, -4, weatherApplied = GlobalWeather.MONSOON, sfxKey = "weather_thunder"),
        TileEvent("R05", TileType.RED, "Stampeding Rhinos", "Knocked back 5 tiles; nearby rivals also slide back 2 tiles.", setOf("BEAST", "STAMPEDE"), EventEffectType.STAMPEDE_KNOCK, -5, sfxKey = "beast_roar"),
        TileEvent("R06", TileType.RED, "Cursed Idol", "Gain Hexed — your next Green tile acts as a Red tile.", setOf("CURSE", "MAGIC"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.HEXED, statusTurns = 3, sfxKey = "tile_red"),
        TileEvent("R07", TileType.RED, "Swarm of Hornets", "Lose 1 Heart and move back 2 tiles.", setOf("BEAST", "POISON"), EventEffectType.HEART_DELTA, -1, secondaryMagnitude = -2, sfxKey = "heart_lose"),
        TileEvent("R08", TileType.RED, "Dart Trap", "Lose 1 Heart unless shielded against poison darts.", setOf("TRAP", "POISON"), EventEffectType.HEART_DELTA, -1, sfxKey = "trap_snap"),
        TileEvent("R09", TileType.RED, "Thieving Monkeys", "Lose 1 random Inventory item (or 60 Gold if empty).", setOf("BEAST", "THEFT"), EventEffectType.REMOVE_ITEM, -60, sfxKey = "beast_roar"),
        TileEvent("R10", TileType.RED, "Collapsing Rope Bridge", "Plunge back 6 tiles down the canyon.", setOf("TERRAIN", "FALL"), EventEffectType.MOVE_DELTA, -6, sfxKey = "tile_red"),
        TileEvent("R11", TileType.RED, "Blood-Moon Eclipse", "Sets Global Weather to Eclipse (2 rounds: Red penalties +1).", setOf("WEATHER", "CURSE"), EventEffectType.SET_WEATHER, 2, weatherApplied = GlobalWeather.ECLIPSE, sfxKey = "weather_thunder"),
        TileEvent("R12", TileType.RED, "Spiked Pitfall", "Lose 1 Heart and drop 40 Gold into the pit.", setOf("TRAP", "FALL"), EventEffectType.HEART_DELTA, -1, secondaryMagnitude = -40, sfxKey = "trap_snap"),
        TileEvent("R13", TileType.RED, "Hypnotic Spores", "Gain Confused — your next dice roll moves you backward.", setOf("PLANT", "POISON"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.CONFUSED, statusTurns = 1, sfxKey = "tile_red"),
        TileEvent("R14", TileType.RED, "Jaguar Ambush", "Lose 1 Heart; if alone on your tile, retreat 3 tiles.", setOf("BEAST", "AMBUSH"), EventEffectType.HEART_DELTA, -1, secondaryMagnitude = -3, sfxKey = "beast_roar"),
        TileEvent("R15", TileType.RED, "Rotting Backpack", "Discard your oldest item and lose 30 Gold.", setOf("LOSS", "CURSE"), EventEffectType.REMOVE_ITEM, -30, sfxKey = "tile_red"),
        TileEvent("R16", TileType.RED, "Flash Flood", "Move back 3 tiles; all explorers behind you retreat 1 tile.", setOf("WEATHER", "WATER"), EventEffectType.FLASH_FLOOD, -3, sfxKey = "weather_thunder"),
        TileEvent("R17", TileType.RED, "Bramble Thicket", "Next turn, roll only 1 die instead of 2 (Slowed).", setOf("PLANT", "TERRAIN"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SLOWED, statusTurns = 1, sfxKey = "tile_red"),
        TileEvent("R18", TileType.RED, "Ancient Toll Gate", "Pay 80 Gold to pass safely, or move back 4 tiles.", setOf("LOSS", "RUINS"), EventEffectType.TOLL_GATE, -80, secondaryMagnitude = -4, sfxKey = "tile_red"),
        TileEvent("R19", TileType.RED, "Fever Mist", "Lose 1 Heart and silence your Active Ability for 2 turns.", setOf("POISON", "WEATHER"), EventEffectType.HEART_DELTA, -1, statusApplied = StatusType.SILENCED, statusTurns = 2, sfxKey = "heart_lose"),
        TileEvent("R20", TileType.RED, "Rolling Boulder", "Move back 5 tiles as ancient stone tumbles behind you.", setOf("TRAP", "RUINS"), EventEffectType.MOVE_DELTA, -5, sfxKey = "trap_snap"),
        TileEvent("R21", TileType.RED, "Leech Bog", "Lose 50 Gold and gain Slowed for 1 turn.", setOf("WATER", "BEAST"), EventEffectType.GOLD_DELTA, -50, statusApplied = StatusType.SLOWED, statusTurns = 1, sfxKey = "tile_red"),
        TileEvent("R22", TileType.RED, "Shattered Compass", "Next turn, your movement roll is capped at 4.", setOf("LOSS", "CURSE"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.CAPPED_FOUR, statusTurns = 1, sfxKey = "tile_red"),
        TileEvent("R23", TileType.RED, "Quake Fissure", "You retreat 3 tiles; rivals within 3 tiles retreat 2.", setOf("TERRAIN", "QUAKE"), EventEffectType.QUAKE, -3, sfxKey = "weather_thunder"),
        TileEvent("R24", TileType.RED, "Shadow Stalker", "Lose 1 Heart unless carrying an Explorers' Torch.", setOf("AMBUSH", "CURSE"), EventEffectType.HEART_DELTA, -1, sfxKey = "beast_roar"),
        TileEvent("R25", TileType.RED, "Temple Guardian's Wrath", "Hurled back to the previous Red tile (min -3, max -8).", setOf("RUINS", "CURSE"), EventEffectType.PREV_RED, -5, sfxKey = "weather_thunder")
    )

    // 25 GREEN TILES — JUNGLE BOONS
    val GREEN_EVENTS: List<TileEvent> = listOf(
        TileEvent("G01", TileType.GREEN, "Sharp Machete", "Gain Machete (cuts Plant hazards & +2 bonus tiles).", setOf("GEAR", "BLADE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.MACHETE, sfxKey = "tile_green"),
        TileEvent("G02", TileType.GREEN, "Healing Spring", "Restore +1 Heart (max 4) and cure Poisoned.", setOf("HEAL", "WATER"), EventEffectType.HEART_DELTA, 1, sfxKey = "heart_heal"),
        TileEvent("G03", TileType.GREEN, "Canopy Zip-Line", "Surge forward 5 tiles immediately!", setOf("SHORTCUT", "SPEED"), EventEffectType.MOVE_DELTA, 5, sfxKey = "tile_green"),
        TileEvent("G04", TileType.GREEN, "Golden Idol Cache", "Collect +100 Gold from hidden carvings.", setOf("FORTUNE", "RUINS"), EventEffectType.GOLD_DELTA, 100, sfxKey = "gold_collect"),
        TileEvent("G05", TileType.GREEN, "Antidote Herbs", "Gain Antidote (auto-blocks next Poison & heals +1).", setOf("GEAR", "HEAL"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.ANTIDOTE, sfxKey = "heart_heal"),
        TileEvent("G06", TileType.GREEN, "Swift Boots", "Gain Swift (+2 to your next 2 dice rolls).", setOf("SPEED", "GEAR"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SWIFT, statusTurns = 2, sfxKey = "tile_green"),
        TileEvent("G07", TileType.GREEN, "Explorers' Torch", "Gain Torch (repels Ambush & Beast hazards).", setOf("GEAR", "FIRE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.TORCH, sfxKey = "tile_green"),
        TileEvent("G08", TileType.GREEN, "Ancient Vine Shield", "Gain Shielded (blocks the next Red hazard completely).", setOf("SHIELD", "PLANT"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SHIELDED, statusTurns = 3, sfxKey = "shield_block"),
        TileEvent("G09", TileType.GREEN, "Secret Tunnel", "Jump forward 4 tiles, bypassing traps along the way.", setOf("SHORTCUT", "RUINS"), EventEffectType.MOVE_DELTA, 4, sfxKey = "portal_warp"),
        TileEvent("G10", TileType.GREEN, "Lucky Totem", "Take an immediate extra turn!", setOf("EXTRA_TURN", "MAGIC"), EventEffectType.EXTRA_TURN, 1, sfxKey = "combo_trigger"),
        TileEvent("G11", TileType.GREEN, "Climbing Rope", "Gain Rope (negates Fall and Trap setbacks).", setOf("GEAR", "ESCAPE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.ROPE, sfxKey = "tile_green"),
        TileEvent("G12", TileType.GREEN, "Sunlit Clearing", "Sets weather to Sunlit and grants +50 Gold.", setOf("WEATHER", "FORTUNE"), EventEffectType.GOLD_DELTA, 50, weatherApplied = GlobalWeather.SUNLIT, sfxKey = "gold_collect"),
        TileEvent("G13", TileType.GREEN, "Friendly Elephant", "Ride forward 6 glorious tiles!", setOf("BEAST", "SHORTCUT"), EventEffectType.MOVE_DELTA, 6, sfxKey = "tile_green"),
        TileEvent("G14", TileType.GREEN, "Emerald Compass", "Gain Compass & +25 Gold for smart navigation.", setOf("GEAR", "SPEED"), EventEffectType.ADD_ITEM, 25, itemReward = ItemType.COMPASS, sfxKey = "gold_collect"),
        TileEvent("G15", TileType.GREEN, "Merchant's Camp", "Gain +70 Gold and restore +1 Heart.", setOf("FORTUNE", "HEAL"), EventEffectType.GOLD_DELTA, 70, secondaryMagnitude = 1, sfxKey = "heart_heal"),
        TileEvent("G16", TileType.GREEN, "Sacred Amulet", "Gain Amulet (blocks & reflects the next Curse).", setOf("GEAR", "MAGIC"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.AMULET, sfxKey = "shield_block"),
        TileEvent("G17", TileType.GREEN, "Tailwind Breeze", "Move forward 3 tiles and gain +30 Gold.", setOf("WEATHER", "SPEED"), EventEffectType.MOVE_DELTA, 3, secondaryMagnitude = 30, sfxKey = "tile_green"),
        TileEvent("G18", TileType.GREEN, "Treehouse Shelter", "Gain Shielded and collect +40 Gold.", setOf("SHIELD", "FORTUNE"), EventEffectType.GOLD_DELTA, 40, statusApplied = StatusType.SHIELDED, statusTurns = 2, sfxKey = "shield_block"),
        TileEvent("G19", TileType.GREEN, "Ancient Map Fragment", "Advance 3 tiles and earn +1 Tactical Charge.", setOf("RUINS", "CHART"), EventEffectType.MOVE_DELTA, 3, secondaryMagnitude = 1, sfxKey = "tile_green"),
        TileEvent("G20", TileType.GREEN, "Firefly Lantern", "Gain +60 Gold and remove all active debuffs.", setOf("HEAL", "FIRE"), EventEffectType.CLEAR_DEBUFFS, 60, sfxKey = "heart_heal"),
        TileEvent("G21", TileType.GREEN, "Double-Gold Blessing", "Gain Gold x2 for the next 3 turns!", setOf("FORTUNE", "MAGIC"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.GOLD_X2, statusTurns = 3, sfxKey = "gold_collect"),
        TileEvent("G22", TileType.GREEN, "Jungle Guide", "Advance straight to the next Green tile ahead (max +7).", setOf("SHORTCUT", "CHART"), EventEffectType.NEXT_GREEN, 7, sfxKey = "tile_green"),
        TileEvent("G23", TileType.GREEN, "Loaded Dice Relic", "Next turn, roll twice and keep the higher result.", setOf("SPEED", "MAGIC"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.DOUBLE_ROLL, statusTurns = 2, sfxKey = "combo_trigger"),
        TileEvent("G24", TileType.GREEN, "Waterfall Shortcut", "Move forward 4 tiles and cure Poisoned/Slowed.", setOf("WATER", "SHORTCUT"), EventEffectType.MOVE_DELTA, 4, sfxKey = "tile_green"),
        TileEvent("G25", TileType.GREEN, "Temple Blessing", "Restore +1 Heart, gain +50 Gold, and advance +2 tiles.", setOf("HEAL", "FORTUNE"), EventEffectType.MOVE_DELTA, 2, secondaryMagnitude = 50, sfxKey = "combo_trigger")
    )

    // 25 BLUE TILES — MYSTIC WILDCARDS
    val BLUE_EVENTS: List<TileEvent> = listOf(
        TileEvent(
            "B01", TileType.BLUE, "Ancient Totem Swap",
            "Swap board positions with the leader OR claim +80 Gold.",
            setOf("SWAP", "CHOICE"), EventEffectType.CHOICE_ONLY, 80, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("swap", "Swap with Leader", "Trade spots right now", isRisky = true),
                EventChoice("gold", "Take +80 Gold", "Safe guaranteed payout")
            )
        ),
        TileEvent("B02", TileType.BLUE, "Mysterious Chest", "50% chance: +150G & random Gear; 50% chance: Mimic (-1 Heart)!", setOf("GAMBLE", "FORTUNE"), EventEffectType.MYSTERY_CHEST, 150, sfxKey = "portal_warp"),
        TileEvent("B03", TileType.BLUE, "Shifting Ruins", "All players simultaneously shift +2 OR -2 tiles.", setOf("GLOBAL", "RUINS"), EventEffectType.GLOBAL_SHIFT, 2, sfxKey = "weather_thunder"),
        TileEvent("B04", TileType.BLUE, "Vortex Portal", "Teleport randomly between -5 and +7 tiles.", setOf("PORTAL", "GAMBLE"), EventEffectType.TELEPORT_RANDOM, 7, secondaryMagnitude = -5, sfxKey = "portal_warp"),
        TileEvent("B05", TileType.BLUE, "Dice Duel", "Roll off against the nearest rival! Winner +3, loser -2.", setOf("DUEL", "CHOICE"), EventEffectType.DUEL, 3, secondaryMagnitude = -2, sfxKey = "dice_land"),
        TileEvent(
            "B06", TileType.BLUE, "Bartering Shaman",
            "Trade 1 Heart for +6 tiles OR pay 60 Gold for +1 Heart.",
            setOf("CHOICE", "MAGIC"), EventEffectType.CHOICE_ONLY, 6, secondaryMagnitude = 60, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("dash", "Trade 1 Heart", "Leap +6 tiles ahead", isRisky = true),
                EventChoice("heal", "Pay 60 Gold", "Restore +1 Heart")
            )
        ),
        TileEvent("B07", TileType.BLUE, "Echoing Drums", "Roll 1 die: Even moves forward, Odd moves backward!", setOf("GAMBLE", "MAGIC"), EventEffectType.ECHO_DRUMS, 0, sfxKey = "dice_land"),
        TileEvent("B08", TileType.BLUE, "Rival's Burden", "Transfer a debuff to the leader (or gain +40 Gold if clean).", setOf("SWAP", "CURSE"), EventEffectType.TRANSFER_DEBUFF, 40, sfxKey = "portal_warp"),
        TileEvent("B09", TileType.BLUE, "Jungle Mirage", "50/50: Leap to next Green tile OR slip to previous Red tile.", setOf("GAMBLE", "WEATHER"), EventEffectType.MIRAGE, 0, sfxKey = "portal_warp"),
        TileEvent(
            "B10", TileType.BLUE, "Relic Auction",
            "Pay 70 Gold to steal a relic/50G from the leader, or skip for +20G.",
            setOf("CHOICE", "THEFT"), EventEffectType.CHOICE_ONLY, 70, sfxKey = "gold_collect",
            choices = listOf(
                EventChoice("steal", "Pay 70G & Steal", "Take leader's relic or 90G", isRisky = true),
                EventChoice("skip", "Pass Auction", "Gain +20 Gold")
            )
        ),
        TileEvent("B11", TileType.BLUE, "Time Warp", "Echo the boon of the expedition: +2 tiles & +35 Gold!", setOf("MAGIC", "CHAIN"), EventEffectType.TIME_WARP, 2, secondaryMagnitude = 35, sfxKey = "portal_warp"),
        TileEvent(
            "B12", TileType.BLUE, "Rope Swing Gamble",
            "Take a safe +2 tiles OR gamble (50/50 for +6 or -3 tiles).",
            setOf("CHOICE", "GAMBLE"), EventEffectType.CHOICE_ONLY, 6, secondaryMagnitude = -3, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("safe", "Play Safe", "Advance +2 tiles"),
                EventChoice("risk", "Big Swing!", "+6 tiles or -3 slip", isRisky = true)
            )
        ),
        TileEvent(
            "B13", TileType.BLUE, "Weather Totem",
            "Summon Sunlit blessing (+2 boost) OR Monsoon storm (slows rivals).",
            setOf("WEATHER", "CHOICE"), EventEffectType.CHOICE_ONLY, 2, sfxKey = "weather_thunder",
            choices = listOf(
                EventChoice("sun", "Summon Sunlit", "Heal shield & +30G"),
                EventChoice("rain", "Summon Monsoon", "Slow leader 1 turn", isRisky = true)
            )
        ),
        TileEvent("B14", TileType.BLUE, "Twin Paths", "Gain Twin Paths — your next Red tile turns into a +4 surge!", setOf("MAGIC", "INVERT"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.TWIN_PATHS, statusTurns = 3, sfxKey = "portal_warp"),
        TileEvent("B15", TileType.BLUE, "Lost Caravan", "Everyone gains +40 Gold, except the leader who drops 40 Gold.", setOf("GLOBAL", "FORTUNE"), EventEffectType.CARAVAN_TAX, 40, sfxKey = "gold_collect"),
        TileEvent(
            "B16", TileType.BLUE, "Spirit Bargain",
            "Discard 1 item (or 30G) for an extra turn, OR bank +25 Gold.",
            setOf("CHOICE", "EXTRA_TURN"), EventEffectType.CHOICE_ONLY, 30, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("extra", "Extra Turn", "Spend 1 item or 30G", isRisky = true),
                EventChoice("pass", "Keep Gear", "Gain +25 Gold")
            )
        ),
        TileEvent(
            "B17", TileType.BLUE, "Cursed Treasure",
            "Claim +120 Gold and accept Hexed, OR step forward +1 safely.",
            setOf("CHOICE", "CURSE"), EventEffectType.CHOICE_ONLY, 120, sfxKey = "gold_collect",
            choices = listOf(
                EventChoice("curse", "Take +120 Gold", "Gain Hexed debuff", isRisky = true),
                EventChoice("walk", "Walk Away", "Advance +1 tile safely")
            )
        ),
        TileEvent("B18", TileType.BLUE, "Wild Stampede", "Every explorer shuffles positions with the rival right behind!", setOf("GLOBAL", "SWAP"), EventEffectType.STAMPEDE_SHUFFLE, 0, sfxKey = "beast_roar"),
        TileEvent("B19", TileType.BLUE, "Mystery Potion", "Drink up: random effect (+2 Hearts, +5 tiles, Poison, or Confused).", setOf("GAMBLE", "POISON"), EventEffectType.MYSTERY_POTION, 0, sfxKey = "portal_warp"),
        TileEvent("B20", TileType.BLUE, "Bridge Toll", "Rivals behind you pay 30G each; if last, advance +4 tiles!", setOf("GLOBAL", "FORTUNE"), EventEffectType.BRIDGE_TOLL, 30, secondaryMagnitude = 4, sfxKey = "gold_collect"),
        TileEvent("B21", TileType.BLUE, "Phantom Dice", "Next turn, phantom luck checks 3 dice for a +6 jump!", setOf("GAMBLE", "SPEED"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.PHANTOM_DICE, statusTurns = 1, sfxKey = "tile_blue"),
        TileEvent(
            "B22", TileType.BLUE, "Ancient Riddle",
            "Which symbol opens the Emerald Gate? Pick wisely!",
            setOf("CHOICE", "RUINS"), EventEffectType.CHOICE_ONLY, 4, secondaryMagnitude = -2, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("emerald", "Sun Emerald", "Ancient temple crest", isRisky = false),
                EventChoice("obsidian", "Cracked Fang", "Volcanic idol mark", isRisky = true)
            )
        ),
        TileEvent(
            "B23", TileType.BLUE, "Magnet Relic",
            "Pull the leader back 3 tiles OR boost yourself +3 tiles.",
            setOf("CHOICE", "SWAP"), EventEffectType.CHOICE_ONLY, 3, sfxKey = "portal_warp",
            choices = listOf(
                EventChoice("pull", "Pull Leader -3", "Drag the frontrunner back", isRisky = true),
                EventChoice("push", "Boost Self +3", "Close the gap fast")
            )
        ),
        TileEvent("B24", TileType.BLUE, "Chaos Totem", "Rotates every explorer's Inventory items clockwise!", setOf("GLOBAL", "SWAP"), EventEffectType.CHAOS_INVENTORY, 0, sfxKey = "portal_warp"),
        TileEvent(
            "B25", TileType.BLUE, "Temple Whisper",
            "Pick one sealed stone tablet — one holds Boon, one holds Hazard.",
            setOf("CHOICE", "GAMBLE"), EventEffectType.CHOICE_ONLY, 4, secondaryMagnitude = -2, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("left", "Jade Tablet", "Hums softly in emerald"),
                EventChoice("right", "Amber Tablet", "Pulses warm with fire", isRisky = true)
            )
        )
    )

    // SITE-EXCLUSIVE PUNISHMENTS & REWARDS (2 per expedition site)
    val SITE_EXCLUSIVE_EVENTS: List<TileEvent> = listOf(
        // Emerald Canopy
        TileEvent("S_EC_R", TileType.RED, "Strangler Canopy Trap", "Hanging vines yank you back 3 tiles and steal 20 Gold.", setOf("TRAP", "PLANT"), EventEffectType.SITE_PUNISHMENT, -3, secondaryMagnitude = -20, sfxKey = "trap_snap", siteExclusiveId = "emerald_canopy"),
        TileEvent("S_EC_G", TileType.GREEN, "Emerald Macaw Guide", "Guides you +4 tiles forward and gifts +1 Tactical Charge!", setOf("SHORTCUT", "FORTUNE"), EventEffectType.SITE_REWARD, 4, secondaryMagnitude = 40, sfxKey = "combo_trigger", siteExclusiveId = "emerald_canopy"),
        // Sunken Ruins
        TileEvent("S_SR_R", TileType.RED, "Tidal Undertow", "Flooded stairs pull you back 4 tiles and inflict Slowed.", setOf("WATER", "RUINS"), EventEffectType.SITE_PUNISHMENT, -4, secondaryMagnitude = -15, statusApplied = StatusType.SLOWED, sfxKey = "weather_thunder", siteExclusiveId = "sunken_ruins"),
        TileEvent("S_SR_G", TileType.GREEN, "Sunken Vault Relic", "Discover +120 Gold and a free Shield inside a turquoise chest!", setOf("RUINS", "FORTUNE"), EventEffectType.SITE_REWARD, 2, secondaryMagnitude = 120, statusApplied = StatusType.SHIELDED, sfxKey = "gold_collect", siteExclusiveId = "sunken_ruins"),
        // Volcanic Cavern
        TileEvent("S_VC_R", TileType.RED, "Magma Fissure", "Scorching blast! Lose 1 Heart and drop 30 Gold.", setOf("FALL", "TRAP"), EventEffectType.SITE_PUNISHMENT, -2, secondaryMagnitude = -30, sfxKey = "heart_lose", siteExclusiveId = "volcanic_cavern"),
        TileEvent("S_VC_G", TileType.GREEN, "Obsidian Vein", "Jackpot! Harvest +150 Gold and surge forward +3 tiles.", setOf("FORTUNE", "SPEED"), EventEffectType.SITE_REWARD, 3, secondaryMagnitude = 150, sfxKey = "gold_collect", siteExclusiveId = "volcanic_cavern"),
        // Mystic Swamp
        TileEvent("S_MS_R", TileType.RED, "Bioluminescent Miasma", "Eerie spores inflict Hexed and drain 35 Gold.", setOf("POISON", "CURSE"), EventEffectType.SITE_PUNISHMENT, -2, secondaryMagnitude = -35, statusApplied = StatusType.HEXED, sfxKey = "tile_red", siteExclusiveId = "mystic_swamp"),
        TileEvent("S_MS_G", TileType.GREEN, "Spirit Lantern Cache", "Heal +1 Heart, clear debuffs, gain +90G & +1 Charge!", setOf("MAGIC", "HEAL"), EventEffectType.SITE_REWARD, 3, secondaryMagnitude = 90, sfxKey = "combo_trigger", siteExclusiveId = "mystic_swamp")
    )

    val ALL_STANDARD_EVENTS: List<TileEvent> = RED_EVENTS + GREEN_EVENTS + BLUE_EVENTS

    fun eventsForSiteAndType(siteId: String, type: TileType): List<TileEvent> {
        val base = when (type) {
            TileType.RED -> RED_EVENTS
            TileType.GREEN -> GREEN_EVENTS
            TileType.BLUE -> BLUE_EVENTS
            else -> emptyList()
        }
        val exclusive = SITE_EXCLUSIVE_EVENTS.filter { it.siteExclusiveId == siteId && it.color == type }
        return base + exclusive
    }
}
