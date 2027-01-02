package com.example.engine

import com.example.domain.model.CardRarity
import com.example.domain.model.EventChoice
import com.example.domain.model.EventEffectType
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.StatusType
import com.example.domain.model.TileEvent
import com.example.domain.model.TileType

/**
 * 99 Unique Named Events (33 Red Hazards + 33 Green Boons + 33 Blue Mystic Wildcards)
 * plus 8 Site-Exclusive punishments/rewards, each tagged with CardRarity and mapped across
 * our 24 painterly card illustrations (8 Red, 8 Green, 8 Blue).
 */
object TileEventRegistry {

    // 33 RED TILES — JUNGLE HAZARDS
    val RED_EVENTS: List<TileEvent> = listOf(
        TileEvent(
            "R01", TileType.RED, "Quicksand Pit",
            "The ground swallows your boots! Pull free fast or wait patiently for sturdy vines.",
            setOf("TRAP", "TERRAIN", "CHOICE"), EventEffectType.CHOICE_ONLY, -3, sfxKey = "tile_red",
            choices = listOf(
                EventChoice("struggle", "Pull Free", "50% escape safe / 50% sink -4 tiles", isRisky = true),
                EventChoice("brace", "Wait for Vines", "Guaranteed -2 tiles")
            ),
            rarity = CardRarity.COMMON, artResName = "card_r_quicksand"
        ),
        TileEvent("R02", TileType.RED, "Venomous Viper", "Lose 1 Heart and gain Poisoned (lose 20G next 2 turns).", setOf("POISON", "BEAST"), EventEffectType.HEART_DELTA, -1, statusApplied = StatusType.POISONED, statusTurns = 2, sfxKey = "beast_roar", rarity = CardRarity.RARE, artResName = "card_r_viper"),
        TileEvent("R03", TileType.RED, "Carnivorous Vines", "Gain Rooted — skip your next movement roll.", setOf("PLANT", "TRAP"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.ROOTED, statusTurns = 1, sfxKey = "tile_red", rarity = CardRarity.COMMON, artResName = "img_event_hazard"),
        TileEvent("R04", TileType.RED, "Monsoon Mudslide", "Slide back 4 tiles; sets Global Weather to Monsoon (2 rounds).", setOf("WEATHER", "TERRAIN"), EventEffectType.MOVE_DELTA, -4, weatherApplied = GlobalWeather.MONSOON, sfxKey = "weather_thunder", rarity = CardRarity.RARE, artResName = "card_r_bridge"),
        TileEvent("R05", TileType.RED, "Stampeding Rhinos", "Knocked back 5 tiles; nearby rivals also slide back 2 tiles.", setOf("BEAST", "STAMPEDE"), EventEffectType.STAMPEDE_KNOCK, -5, sfxKey = "beast_roar", rarity = CardRarity.EPIC, artResName = "card_r_rhino"),
        TileEvent(
            "R06", TileType.RED, "Cursed Idol",
            "A gleaming emerald idol hums with dark magic. Pocket the fortune or leave it untouched?",
            setOf("CURSE", "MAGIC", "CHOICE"), EventEffectType.CHOICE_ONLY, 0, sfxKey = "tile_red",
            choices = listOf(
                EventChoice("pocket", "Pocket the Idol", "+120G, but gain Hexed (3 turns)", isRisky = true),
                EventChoice("leave", "Leave It", "Safe — no reward, no curse")
            ),
            rarity = CardRarity.CURSED, artResName = "card_r_eclipse"
        ),
        TileEvent("R07", TileType.RED, "Swarm of Hornets", "Lose 1 Heart and move back 2 tiles.", setOf("BEAST", "POISON"), EventEffectType.HEART_DELTA, -1, moveDelta = -2, sfxKey = "heart_lose", rarity = CardRarity.COMMON, artResName = "card_r_viper"),
        TileEvent("R08", TileType.RED, "Dart Trap", "Lose 1 Heart unless shielded against poison darts.", setOf("TRAP", "POISON"), EventEffectType.HEART_DELTA, -1, sfxKey = "trap_snap", rarity = CardRarity.COMMON, artResName = "img_event_hazard"),
        TileEvent(
            "R09", TileType.RED, "Thieving Monkeys",
            "A troop descends on your pack! Fight them off or toss coins as a distraction.",
            setOf("BEAST", "THEFT", "CHOICE"), EventEffectType.CHOICE_ONLY, -60, sfxKey = "beast_roar",
            choices = listOf(
                EventChoice("shoo", "Fight Them Off", "50% keep all / 50% lose 1 item or 70G", isRisky = true),
                EventChoice("bribe", "Toss Coins", "Lose 45G safely, keep all gear")
            ),
            rarity = CardRarity.COMMON, artResName = "card_r_jaguar"
        ),
        TileEvent(
            "R10", TileType.RED, "Collapsing Rope Bridge",
            "Planks snap under your weight! Sprint for the far ledge or backtrack carefully.",
            setOf("TERRAIN", "FALL", "CHOICE"), EventEffectType.CHOICE_ONLY, -6, sfxKey = "tile_red",
            choices = listOf(
                EventChoice("sprint", "Sprint Across", "50% leap +2 tiles / 50% fall -6", isRisky = true),
                EventChoice("detour", "Careful Detour", "Guaranteed -2 tiles")
            ),
            rarity = CardRarity.RARE, artResName = "card_r_bridge"
        ),
        TileEvent("R11", TileType.RED, "Blood-Moon Eclipse", "Sets Global Weather to Eclipse (2 rounds: Red penalties +1).", setOf("WEATHER", "CURSE"), EventEffectType.SET_WEATHER, 2, weatherApplied = GlobalWeather.ECLIPSE, sfxKey = "weather_thunder", rarity = CardRarity.CURSED, artResName = "card_r_eclipse"),
        TileEvent(
            "R12", TileType.RED, "Spiked Pitfall",
            "Wooden spikes gleam below a cracked floor. Leap across or spend gold anchoring a detour?",
            setOf("TRAP", "FALL", "CHOICE"), EventEffectType.CHOICE_ONLY, -1, goldDelta = -40, sfxKey = "trap_snap",
            choices = listOf(
                EventChoice("leap", "Leap the Gap", "50% dodge safe / 50% -1 ♥ & -40G", isRisky = true),
                EventChoice("climb", "Climb Around", "Lose 40G safely, keep Hearts")
            ),
            rarity = CardRarity.RARE, artResName = "card_r_quicksand"
        ),
        TileEvent("R13", TileType.RED, "Hypnotic Spores", "Gain Confused — your next dice roll moves you backward.", setOf("PLANT", "POISON"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.CONFUSED, statusTurns = 1, sfxKey = "tile_red", rarity = CardRarity.CURSED, artResName = "img_event_hazard"),
        TileEvent(
            "R14", TileType.RED, "Jaguar Ambush",
            "Golden eyes lock onto you from the branches! Stand your ground or sprint back down the trail.",
            setOf("BEAST", "AMBUSH", "CHOICE"), EventEffectType.CHOICE_ONLY, -1, moveDelta = -3, sfxKey = "beast_roar",
            choices = listOf(
                EventChoice("stand", "Stand Ground", "50% scare off / 50% -1 ♥ & -3 tiles", isRisky = true),
                EventChoice("flee", "Sprint Back", "Avoid Heart loss, retreat -3 tiles")
            ),
            rarity = CardRarity.RARE, artResName = "card_r_jaguar"
        ),
        TileEvent(
            "R15", TileType.RED, "Rotting Backpack",
            "Mildew ruins your straps! Try salvaging your relics or dump loose coins to patch it.",
            setOf("LOSS", "CURSE", "CHOICE"), EventEffectType.CHOICE_ONLY, -30, sfxKey = "tile_red",
            choices = listOf(
                EventChoice("salvage", "Salvage Gear", "50% save all / 50% lose item & 40G", isRisky = true),
                EventChoice("dump", "Patch with Gold", "Pay 30G safely, keep all gear")
            ),
            rarity = CardRarity.COMMON, artResName = "card_r_quicksand"
        ),
        TileEvent("R16", TileType.RED, "Flash Flood", "Move back 3 tiles; all explorers behind you retreat 1 tile.", setOf("WEATHER", "WATER"), EventEffectType.FLASH_FLOOD, -3, sfxKey = "weather_thunder", rarity = CardRarity.RARE, artResName = "card_r_bridge"),
        TileEvent("R17", TileType.RED, "Bramble Thicket", "Next turn, roll only 1 die instead of 2 (Slowed).", setOf("PLANT", "TERRAIN"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SLOWED, statusTurns = 1, sfxKey = "tile_red", rarity = CardRarity.COMMON, artResName = "img_event_hazard"),
        TileEvent(
            "R18", TileType.RED, "Ancient Toll Gate",
            "Stone guardians demand tribute. Pay 80G for safe passage and supplies, or sneak through the shadows.",
            setOf("LOSS", "RUINS", "CHOICE"), EventEffectType.CHOICE_ONLY, -80, secondaryMagnitude = -4, sfxKey = "tile_red",
            choices = listOf(
                EventChoice("pay", "Pay 80G Toll", "Safe passage & +1 Tactical Charge"),
                EventChoice("sneak", "Sneak Past", "Risk -1 ♥ or retreat -4 tiles", isRisky = true)
            ),
            rarity = CardRarity.RARE, artResName = "card_r_boulder"
        ),
        TileEvent("R19", TileType.RED, "Fever Mist", "Lose 1 Heart and silence your Active Ability for 2 turns.", setOf("POISON", "WEATHER"), EventEffectType.HEART_DELTA, -1, statusApplied = StatusType.SILENCED, statusTurns = 2, sfxKey = "heart_lose", rarity = CardRarity.CURSED, artResName = "card_r_eclipse"),
        TileEvent(
            "R20", TileType.RED, "Rolling Boulder",
            "A giant carved sphere thunders behind you! Try outrunning it or dive into a tight alcove.",
            setOf("TRAP", "RUINS", "CHOICE"), EventEffectType.CHOICE_ONLY, -5, sfxKey = "trap_snap",
            choices = listOf(
                EventChoice("outrun", "Outrun It", "50% leap +1 tile / 50% knocked -5", isRisky = true),
                EventChoice("duck", "Duck in Alcove", "Guaranteed -2 tiles")
            ),
            rarity = CardRarity.EPIC, artResName = "card_r_boulder"
        ),
        TileEvent("R21", TileType.RED, "Leech Bog", "Lose 50 Gold and gain Slowed for 1 turn.", setOf("WATER", "BEAST"), EventEffectType.GOLD_DELTA, -50, statusApplied = StatusType.SLOWED, statusTurns = 1, sfxKey = "tile_red", rarity = CardRarity.COMMON, artResName = "card_r_quicksand"),
        TileEvent("R22", TileType.RED, "Shattered Compass", "Next turn, your movement roll is capped at 4.", setOf("LOSS", "CURSE"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.CAPPED_FOUR, statusTurns = 1, sfxKey = "tile_red", rarity = CardRarity.COMMON, artResName = "card_r_boulder"),
        TileEvent("R23", TileType.RED, "Quake Fissure", "You retreat 3 tiles; rivals within 3 tiles retreat 2.", setOf("TERRAIN", "QUAKE"), EventEffectType.QUAKE, -3, sfxKey = "weather_thunder", rarity = CardRarity.EPIC, artResName = "card_r_boulder"),
        TileEvent(
            "R24", TileType.RED, "Shadow Stalker",
            "Cold claws scrape the stone behind you! Confront it (Torch repels free) or slip away.",
            setOf("AMBUSH", "CURSE", "CHOICE"), EventEffectType.CHOICE_ONLY, -1, sfxKey = "beast_roar",
            choices = listOf(
                EventChoice("confront", "Confront It", "Torch saves free; else 50% -1 ♥", isRisky = true),
                EventChoice("retreat", "Back Away", "Avoid Heart loss, retreat -3 tiles")
            ),
            rarity = CardRarity.RARE, artResName = "card_r_jaguar"
        ),
        TileEvent("R25", TileType.RED, "Temple Guardian's Wrath", "Hurled back to the previous Red tile (min -3, max -8).", setOf("RUINS", "CURSE"), EventEffectType.PREV_RED, -5, sfxKey = "weather_thunder", rarity = CardRarity.CURSED, artResName = "card_r_eclipse"),
        // 8 NEW Red Hazards (Zone 4 / Boss-tier additions to reach 33 Red!)
        TileEvent(
            "R26", TileType.RED, "Obsidian Spikes",
            "Razor temple shards burst from the floor! Vault over them or pry past carefully.",
            setOf("TRAP", "RUINS", "CHOICE"), EventEffectType.CHOICE_ONLY, -1, goldDelta = -35, sfxKey = "trap_snap",
            choices = listOf(
                EventChoice("vault", "Vault Over", "50% clear safe / 50% -1 ♥ & -35G", isRisky = true),
                EventChoice("pry", "Pry Slowly", "Lose 40G safely, keep Hearts")
            ),
            rarity = CardRarity.RARE, artResName = "card_r_boulder"
        ),
        TileEvent("R27", TileType.RED, "Razor Canopy Gale", "Howling wind whips you back 4 tiles into the gorge.", setOf("WEATHER", "FALL"), EventEffectType.MOVE_DELTA, -4, weatherApplied = GlobalWeather.MONSOON, sfxKey = "weather_thunder", rarity = CardRarity.RARE, artResName = "card_r_bridge"),
        TileEvent("R28", TileType.RED, "Stone Anaconda", "Crushing coils! Gain Rooted and lose 25 Gold.", setOf("BEAST", "TRAP"), EventEffectType.GOLD_DELTA, -25, statusApplied = StatusType.ROOTED, statusTurns = 1, sfxKey = "beast_roar", rarity = CardRarity.RARE, artResName = "card_r_viper"),
        TileEvent(
            "R29", TileType.RED, "Chasm Collapse",
            "The final ridge fractures beneath your feet! Leap the gap or anchor down safely.",
            setOf("TERRAIN", "FALL", "CHOICE"), EventEffectType.CHOICE_ONLY, -5, sfxKey = "weather_thunder",
            choices = listOf(
                EventChoice("jump", "Leap the Ridge", "50% surge +2 / 50% plummet -5", isRisky = true),
                EventChoice("anchor", "Anchor Down", "Guaranteed -2 tiles")
            ),
            rarity = CardRarity.EPIC, artResName = "card_r_bridge"
        ),
        TileEvent("R30", TileType.RED, "Phantom Ambush", "Spectral claws slash you for 1 Heart and Hexed.", setOf("CURSE", "AMBUSH"), EventEffectType.HEART_DELTA, -1, statusApplied = StatusType.HEXED, statusTurns = 2, sfxKey = "beast_roar", rarity = CardRarity.CURSED, artResName = "card_r_jaguar"),
        TileEvent("R31", TileType.RED, "Warthog Charge", "Blindsided! Knocked back 4 tiles; lose 20 Gold.", setOf("BEAST", "STAMPEDE"), EventEffectType.MOVE_DELTA, -4, secondaryMagnitude = -20, sfxKey = "beast_roar", rarity = CardRarity.COMMON, artResName = "card_r_rhino"),
        TileEvent("R32", TileType.RED, "Sinking Altar", "Cursed masonry drops you back 3 tiles & Slows you.", setOf("RUINS", "CURSE"), EventEffectType.MOVE_DELTA, -3, statusApplied = StatusType.SLOWED, statusTurns = 1, sfxKey = "trap_snap", rarity = CardRarity.RARE, artResName = "card_r_quicksand"),
        TileEvent("R33", TileType.RED, "Idol of Despair", "Eclipse erupts! Lose 1 Heart unless shielded.", setOf("CURSE", "WEATHER"), EventEffectType.HEART_DELTA, -1, weatherApplied = GlobalWeather.ECLIPSE, sfxKey = "weather_thunder", rarity = CardRarity.CURSED, artResName = "card_r_eclipse")
    )

    // 33 GREEN TILES — JUNGLE BOONS
    val GREEN_EVENTS: List<TileEvent> = listOf(
        TileEvent("G01", TileType.GREEN, "Sharp Machete", "Gain Machete (cuts Plant hazards & +2 bonus tiles).", setOf("GEAR", "BLADE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.MACHETE, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "card_g_machete"),
        TileEvent("G02", TileType.GREEN, "Healing Spring", "Restore +1 Heart (max 4) and cure Poisoned.", setOf("HEAL", "WATER"), EventEffectType.HEART_DELTA, 1, sfxKey = "heart_heal", rarity = CardRarity.COMMON, artResName = "card_g_spring"),
        TileEvent("G03", TileType.GREEN, "Canopy Zip-Line", "Surge forward 5 tiles immediately!", setOf("SHORTCUT", "SPEED"), EventEffectType.MOVE_DELTA, 5, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "card_g_zipline"),
        TileEvent("G04", TileType.GREEN, "Golden Idol Cache", "Collect +100 Gold from hidden carvings.", setOf("FORTUNE", "RUINS"), EventEffectType.GOLD_DELTA, 100, sfxKey = "gold_collect", rarity = CardRarity.RARE, artResName = "card_g_idol"),
        TileEvent("G05", TileType.GREEN, "Antidote Herbs", "Gain Antidote (auto-blocks next Poison & heals +1).", setOf("GEAR", "HEAL"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.ANTIDOTE, sfxKey = "heart_heal", rarity = CardRarity.COMMON, artResName = "card_g_spring"),
        TileEvent("G06", TileType.GREEN, "Swift Boots", "Gain Swift (+2 to your next 2 dice rolls).", setOf("SPEED", "GEAR"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SWIFT, statusTurns = 2, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "img_event_boon"),
        TileEvent("G07", TileType.GREEN, "Explorers' Torch", "Gain Torch (repels Ambush & Beast hazards).", setOf("GEAR", "FIRE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.TORCH, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "img_event_boon"),
        TileEvent("G08", TileType.GREEN, "Ancient Vine Shield", "Gain Shielded (blocks the next Red hazard completely).", setOf("SHIELD", "PLANT"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.SHIELDED, statusTurns = 3, sfxKey = "shield_block", rarity = CardRarity.RARE, artResName = "card_g_shield"),
        TileEvent("G09", TileType.GREEN, "Secret Tunnel", "Jump forward 4 tiles, bypassing traps along the way.", setOf("SHORTCUT", "RUINS"), EventEffectType.MOVE_DELTA, 4, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_g_zipline"),
        TileEvent("G10", TileType.GREEN, "Lucky Totem", "Take an immediate extra turn!", setOf("EXTRA_TURN", "MAGIC"), EventEffectType.EXTRA_TURN, 1, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_g_idol"),
        TileEvent("G11", TileType.GREEN, "Climbing Rope", "Gain Rope (negates Fall and Trap setbacks).", setOf("GEAR", "ESCAPE"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.ROPE, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "card_g_machete"),
        TileEvent("G12", TileType.GREEN, "Sunlit Clearing", "Sets weather to Sunlit and grants +50 Gold.", setOf("WEATHER", "FORTUNE"), EventEffectType.GOLD_DELTA, 50, weatherApplied = GlobalWeather.SUNLIT, sfxKey = "gold_collect", rarity = CardRarity.COMMON, artResName = "card_g_spring"),
        TileEvent("G13", TileType.GREEN, "Friendly Elephant", "Ride forward 6 glorious tiles!", setOf("BEAST", "SHORTCUT"), EventEffectType.MOVE_DELTA, 6, sfxKey = "tile_green", rarity = CardRarity.EPIC, artResName = "card_g_elephant"),
        TileEvent("G14", TileType.GREEN, "Emerald Compass", "Gain Compass & +25 Gold for smart navigation.", setOf("GEAR", "SPEED"), EventEffectType.ADD_ITEM, 25, itemReward = ItemType.COMPASS, sfxKey = "gold_collect", rarity = CardRarity.RARE, artResName = "card_g_compass"),
        TileEvent("G15", TileType.GREEN, "Merchant's Camp", "Gain +70 Gold and restore +1 Heart.", setOf("FORTUNE", "HEAL"), EventEffectType.GOLD_DELTA, 70, secondaryMagnitude = 1, sfxKey = "heart_heal", rarity = CardRarity.RARE, artResName = "img_event_boon"),
        TileEvent("G16", TileType.GREEN, "Sacred Amulet", "Gain Amulet (blocks & reflects the next Curse).", setOf("GEAR", "MAGIC"), EventEffectType.ADD_ITEM, 0, itemReward = ItemType.AMULET, sfxKey = "shield_block", rarity = CardRarity.RARE, artResName = "card_g_shield"),
        TileEvent("G17", TileType.GREEN, "Tailwind Breeze", "Move forward 3 tiles and gain +30 Gold.", setOf("WEATHER", "SPEED"), EventEffectType.MOVE_DELTA, 3, secondaryMagnitude = 30, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "card_g_zipline"),
        TileEvent("G18", TileType.GREEN, "Treehouse Shelter", "Gain Shielded and collect +40 Gold.", setOf("SHIELD", "FORTUNE"), EventEffectType.GOLD_DELTA, 40, statusApplied = StatusType.SHIELDED, statusTurns = 2, sfxKey = "shield_block", rarity = CardRarity.COMMON, artResName = "card_g_shield"),
        TileEvent("G19", TileType.GREEN, "Ancient Map Fragment", "Advance 3 tiles and earn +1 Tactical Charge.", setOf("RUINS", "CHART"), EventEffectType.MOVE_DELTA, 3, secondaryMagnitude = 1, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "card_g_compass"),
        TileEvent("G20", TileType.GREEN, "Firefly Lantern", "Gain +60 Gold and remove all active debuffs.", setOf("HEAL", "FIRE"), EventEffectType.CLEAR_DEBUFFS, 60, sfxKey = "heart_heal", rarity = CardRarity.COMMON, artResName = "card_g_spring"),
        TileEvent("G21", TileType.GREEN, "Double-Gold Blessing", "Gain Gold x2 for the next 3 turns!", setOf("FORTUNE", "MAGIC"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.GOLD_X2, statusTurns = 3, sfxKey = "gold_collect", rarity = CardRarity.EPIC, artResName = "card_g_idol"),
        TileEvent("G22", TileType.GREEN, "Jungle Guide", "Advance straight to the next Green tile ahead (max +7).", setOf("SHORTCUT", "CHART"), EventEffectType.NEXT_GREEN, 7, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "card_g_elephant"),
        TileEvent("G23", TileType.GREEN, "Loaded Dice Relic", "Next turn, roll twice and keep the higher result.", setOf("SPEED", "MAGIC"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.DOUBLE_ROLL, statusTurns = 2, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_g_compass"),
        TileEvent("G24", TileType.GREEN, "Waterfall Shortcut", "Move forward 4 tiles and cure Poisoned/Slowed.", setOf("WATER", "SHORTCUT"), EventEffectType.MOVE_DELTA, 4, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "card_g_spring"),
        TileEvent("G25", TileType.GREEN, "Temple Blessing", "Restore +1 Heart, gain +50 Gold, and advance +2 tiles.", setOf("HEAL", "FORTUNE"), EventEffectType.MOVE_DELTA, 2, secondaryMagnitude = 50, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_g_shield"),
        // 8 NEW Green Boons (reaching 33 Green!)
        TileEvent("G26", TileType.GREEN, "Jade Cartographer", "Move +4 tiles along a hidden ridge shortcut!", setOf("CHART", "SHORTCUT"), EventEffectType.MOVE_DELTA, 4, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "card_g_compass"),
        TileEvent("G27", TileType.GREEN, "Sun-Crowned Crown", "Collect +140 Gold from a buried sun vault!", setOf("FORTUNE", "RUINS"), EventEffectType.GOLD_DELTA, 140, sfxKey = "gold_collect", rarity = CardRarity.EPIC, artResName = "card_g_idol"),
        TileEvent("G28", TileType.GREEN, "Emerald Canopy Glide", "Soar +5 tiles forward with zero trap risk!", setOf("SPEED", "SHORTCUT"), EventEffectType.MOVE_DELTA, 5, sfxKey = "tile_green", rarity = CardRarity.RARE, artResName = "card_g_zipline"),
        TileEvent("G29", TileType.GREEN, "Guardian's Blessing", "Restore +1 Heart and gain Shielded for 3 turns.", setOf("HEAL", "SHIELD"), EventEffectType.HEART_DELTA, 1, statusApplied = StatusType.SHIELDED, statusTurns = 3, sfxKey = "shield_block", rarity = CardRarity.RARE, artResName = "card_g_shield"),
        TileEvent("G30", TileType.GREEN, "Master Machete", "Gain Machete and slice +35 Gold worth of loot.", setOf("GEAR", "BLADE"), EventEffectType.ADD_ITEM, 35, itemReward = ItemType.MACHETE, sfxKey = "tile_green", rarity = CardRarity.COMMON, artResName = "card_g_machete"),
        TileEvent("G31", TileType.GREEN, "Royal Elephant Parade", "Ride forward 5 tiles and collect +45 Gold!", setOf("BEAST", "FORTUNE"), EventEffectType.MOVE_DELTA, 5, secondaryMagnitude = 45, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_g_elephant"),
        TileEvent("G32", TileType.GREEN, "Clear Skies Totem", "Summon Sunlit weather, heal +1, and gain +40G.", setOf("WEATHER", "HEAL"), EventEffectType.GOLD_DELTA, 40, secondaryMagnitude = 1, weatherApplied = GlobalWeather.SUNLIT, sfxKey = "heart_heal", rarity = CardRarity.RARE, artResName = "card_g_spring"),
        TileEvent("G33", TileType.GREEN, "Golden Compass Echo", "Gain Swift +2 and advance +3 tiles right away.", setOf("SPEED", "CHART"), EventEffectType.MOVE_DELTA, 3, statusApplied = StatusType.SWIFT, statusTurns = 2, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_g_compass")
    )

    // 33 BLUE TILES — MYSTIC WILDCARDS
    val BLUE_EVENTS: List<TileEvent> = listOf(
        TileEvent(
            "B01", TileType.BLUE, "Ancient Totem Swap",
            "Swap board positions with the leader OR claim +80 Gold.",
            setOf("SWAP", "CHOICE"), EventEffectType.CHOICE_ONLY, 80, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("swap", "Swap with Leader", "Trade spots right now", isRisky = true),
                EventChoice("gold", "Take +80 Gold", "Safe guaranteed payout")
            ),
            rarity = CardRarity.EPIC, artResName = "img_event_totem"
        ),
        TileEvent("B02", TileType.BLUE, "Mysterious Chest", "50% chance: +150G & random Gear; 50% chance: Mimic (-1 Heart)!", setOf("GAMBLE", "FORTUNE"), EventEffectType.MYSTERY_CHEST, 150, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_chest"),
        TileEvent("B03", TileType.BLUE, "Shifting Ruins", "All players simultaneously shift +2 OR -2 tiles.", setOf("GLOBAL", "RUINS"), EventEffectType.GLOBAL_SHIFT, 2, sfxKey = "weather_thunder", rarity = CardRarity.RARE, artResName = "card_b_vortex"),
        TileEvent("B04", TileType.BLUE, "Vortex Portal", "Teleport randomly between -5 and +7 tiles.", setOf("PORTAL", "GAMBLE"), EventEffectType.TELEPORT_RANDOM, 7, secondaryMagnitude = -5, sfxKey = "portal_warp", rarity = CardRarity.EPIC, artResName = "card_b_vortex"),
        TileEvent("B05", TileType.BLUE, "Dice Duel", "Roll off against the nearest rival! Winner +3, loser -2.", setOf("DUEL", "CHOICE"), EventEffectType.DUEL, 3, secondaryMagnitude = -2, sfxKey = "dice_land", rarity = CardRarity.RARE, artResName = "card_b_duel"),
        TileEvent(
            "B06", TileType.BLUE, "Bartering Shaman",
            "Trade 1 Heart for +6 tiles OR pay 60 Gold for +1 Heart.",
            setOf("CHOICE", "MAGIC"), EventEffectType.CHOICE_ONLY, 6, secondaryMagnitude = 60, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("dash", "Trade 1 Heart", "Leap +6 tiles ahead", isRisky = true),
                EventChoice("heal", "Pay 60 Gold", "Restore +1 Heart")
            ),
            rarity = CardRarity.RARE, artResName = "card_b_shaman"
        ),
        TileEvent("B07", TileType.BLUE, "Echoing Drums", "Roll 1 die: Even moves forward, Odd moves backward!", setOf("GAMBLE", "MAGIC"), EventEffectType.ECHO_DRUMS, 0, sfxKey = "dice_land", rarity = CardRarity.COMMON, artResName = "card_b_drums"),
        TileEvent("B08", TileType.BLUE, "Rival's Burden", "Transfer a debuff to the leader (or gain +40 Gold if clean).", setOf("SWAP", "CURSE"), EventEffectType.TRANSFER_DEBUFF, 40, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "img_event_totem"),
        TileEvent("B09", TileType.BLUE, "Jungle Mirage", "50/50: Leap to next Green tile OR slip to previous Red tile.", setOf("GAMBLE", "WEATHER"), EventEffectType.MIRAGE, 0, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_vortex"),
        TileEvent(
            "B10", TileType.BLUE, "Relic Auction",
            "Pay 70 Gold to steal a relic/90G from the leader, or skip for +20G.",
            setOf("CHOICE", "THEFT"), EventEffectType.CHOICE_ONLY, 70, sfxKey = "gold_collect",
            choices = listOf(
                EventChoice("steal", "Pay 70G & Steal", "Take leader's relic or 90G", isRisky = true),
                EventChoice("skip", "Pass Auction", "Gain +20 Gold")
            ),
            rarity = CardRarity.EPIC, artResName = "card_b_chest"
        ),
        TileEvent("B11", TileType.BLUE, "Time Warp", "Echo the boon of the expedition: +2 tiles & +35 Gold!", setOf("MAGIC", "CHAIN"), EventEffectType.TIME_WARP, 2, secondaryMagnitude = 35, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_shaman"),
        TileEvent(
            "B12", TileType.BLUE, "Rope Swing Gamble",
            "Take a safe +2 tiles OR gamble (50/50 for +6 or -3 tiles).",
            setOf("CHOICE", "GAMBLE"), EventEffectType.CHOICE_ONLY, 6, secondaryMagnitude = -3, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("safe", "Play Safe", "Advance +2 tiles"),
                EventChoice("risk", "Big Swing!", "+6 tiles or -3 slip", isRisky = true)
            ),
            rarity = CardRarity.COMMON, artResName = "card_b_duel"
        ),
        TileEvent(
            "B13", TileType.BLUE, "Weather Totem",
            "Summon Sunlit blessing (+30G & Shield) OR Monsoon storm (slows rivals).",
            setOf("WEATHER", "CHOICE"), EventEffectType.CHOICE_ONLY, 2, sfxKey = "weather_thunder",
            choices = listOf(
                EventChoice("sun", "Summon Sunlit", "Gain Shield & +30G"),
                EventChoice("rain", "Summon Monsoon", "Slow all rivals 1 turn", isRisky = true)
            ),
            rarity = CardRarity.RARE, artResName = "img_event_totem"
        ),
        TileEvent("B14", TileType.BLUE, "Twin Paths", "Gain Twin Paths — your next Red tile turns into a +4 surge!", setOf("MAGIC", "INVERT"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.TWIN_PATHS, statusTurns = 3, sfxKey = "portal_warp", rarity = CardRarity.EPIC, artResName = "card_b_tablets"),
        TileEvent("B15", TileType.BLUE, "Lost Caravan", "Everyone gains +40 Gold, except the leader who drops 40 Gold.", setOf("GLOBAL", "FORTUNE"), EventEffectType.CARAVAN_TAX, 40, sfxKey = "gold_collect", rarity = CardRarity.COMMON, artResName = "card_b_chest"),
        TileEvent(
            "B16", TileType.BLUE, "Spirit Bargain",
            "Discard 1 item (or 30G) for an extra turn, OR bank +25 Gold.",
            setOf("CHOICE", "EXTRA_TURN"), EventEffectType.CHOICE_ONLY, 30, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("extra", "Extra Turn", "Spend 1 item or 30G", isRisky = true),
                EventChoice("pass", "Keep Gear", "Gain +25 Gold")
            ),
            rarity = CardRarity.EPIC, artResName = "card_b_shaman"
        ),
        TileEvent(
            "B17", TileType.BLUE, "Cursed Treasure",
            "Claim +120 Gold and accept Hexed, OR step forward +1 safely.",
            setOf("CHOICE", "CURSE"), EventEffectType.CHOICE_ONLY, 120, sfxKey = "gold_collect",
            choices = listOf(
                EventChoice("curse", "Take +120 Gold", "Gain Hexed debuff", isRisky = true),
                EventChoice("walk", "Walk Away", "Advance +1 tile safely")
            ),
            rarity = CardRarity.CURSED, artResName = "card_b_chest"
        ),
        TileEvent("B18", TileType.BLUE, "Wild Stampede", "Every explorer shuffles positions with the rival right behind!", setOf("GLOBAL", "SWAP"), EventEffectType.STAMPEDE_SHUFFLE, 0, sfxKey = "beast_roar", rarity = CardRarity.EPIC, artResName = "card_b_drums"),
        TileEvent("B19", TileType.BLUE, "Mystery Potion", "Drink up: random effect (+2 Hearts, +5 tiles, Poison, or Confused).", setOf("GAMBLE", "POISON"), EventEffectType.MYSTERY_POTION, 0, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_potion"),
        TileEvent("B20", TileType.BLUE, "Bridge Toll", "Rivals behind you pay 30G each; if last, advance +4 tiles!", setOf("GLOBAL", "FORTUNE"), EventEffectType.BRIDGE_TOLL, 30, secondaryMagnitude = 4, sfxKey = "gold_collect", rarity = CardRarity.COMMON, artResName = "card_b_drums"),
        TileEvent("B21", TileType.BLUE, "Phantom Dice", "Next turn, phantom luck checks 3 dice for a +6 jump!", setOf("GAMBLE", "SPEED"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.PHANTOM_DICE, statusTurns = 1, sfxKey = "tile_blue", rarity = CardRarity.RARE, artResName = "card_b_duel"),
        TileEvent(
            "B22", TileType.BLUE, "Ancient Riddle",
            "Which symbol opens the Emerald Gate? Pick wisely!",
            setOf("CHOICE", "RUINS"), EventEffectType.CHOICE_ONLY, 4, secondaryMagnitude = -2, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("emerald", "Sun Emerald", "Ancient temple crest", isRisky = false),
                EventChoice("obsidian", "Cracked Fang", "Volcanic idol mark", isRisky = true)
            ),
            rarity = CardRarity.COMMON, artResName = "card_b_tablets"
        ),
        TileEvent(
            "B23", TileType.BLUE, "Magnet Relic",
            "Pull the leader back 3 tiles OR boost yourself +3 tiles.",
            setOf("CHOICE", "SWAP"), EventEffectType.CHOICE_ONLY, 3, sfxKey = "portal_warp",
            choices = listOf(
                EventChoice("pull", "Pull Leader -3", "Drag the frontrunner back", isRisky = true),
                EventChoice("push", "Boost Self +3", "Close the gap fast")
            ),
            rarity = CardRarity.RARE, artResName = "img_event_totem"
        ),
        TileEvent("B24", TileType.BLUE, "Chaos Totem", "Rotates every explorer's Inventory items clockwise!", setOf("GLOBAL", "SWAP"), EventEffectType.CHAOS_INVENTORY, 0, sfxKey = "portal_warp", rarity = CardRarity.EPIC, artResName = "img_event_totem"),
        TileEvent(
            "B25", TileType.BLUE, "Temple Whisper",
            "Pick one sealed stone tablet — one holds Boon, one holds Hazard.",
            setOf("CHOICE", "GAMBLE"), EventEffectType.CHOICE_ONLY, 4, secondaryMagnitude = -2, sfxKey = "tile_blue",
            choices = listOf(
                EventChoice("left", "Jade Tablet", "Hums softly in emerald"),
                EventChoice("right", "Amber Tablet", "Pulses warm with fire", isRisky = true)
            ),
            rarity = CardRarity.RARE, artResName = "card_b_tablets"
        ),
        // 8 NEW Blue Wildcards (reaching 33 Blue!)
        TileEvent("B26", TileType.BLUE, "Rift of Echoes", "Phase through time: gain +3 tiles and +45 Gold.", setOf("PORTAL", "FORTUNE"), EventEffectType.TIME_WARP, 3, secondaryMagnitude = 45, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_vortex"),
        TileEvent("B27", TileType.BLUE, "War-Drum Surge", "The temple drums roar! All explorers shift +2 or -2!", setOf("GLOBAL", "MAGIC"), EventEffectType.GLOBAL_SHIFT, 2, sfxKey = "weather_thunder", rarity = CardRarity.RARE, artResName = "card_b_drums"),
        TileEvent("B28", TileType.BLUE, "Alchemist's Vial", "Drink the glowing elixir for a wild random fate!", setOf("GAMBLE", "MAGIC"), EventEffectType.MYSTERY_POTION, 0, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_potion"),
        TileEvent("B29", TileType.BLUE, "Lightning Dice", "Roll off against your nearest rival for glory!", setOf("DUEL", "GAMBLE"), EventEffectType.DUEL, 4, secondaryMagnitude = -2, sfxKey = "dice_land", rarity = CardRarity.EPIC, artResName = "card_b_duel"),
        TileEvent("B30", TileType.BLUE, "Mirage Gateway", "Step into the shimmering arch — next Green or prev Red!", setOf("PORTAL", "GAMBLE"), EventEffectType.MIRAGE, 0, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_vortex"),
        TileEvent("B31", TileType.BLUE, "Shaman's Tribute", "Transfer your worst curse to the leader, or bank +55G!", setOf("SWAP", "MAGIC"), EventEffectType.TRANSFER_DEBUFF, 55, sfxKey = "portal_warp", rarity = CardRarity.RARE, artResName = "card_b_shaman"),
        TileEvent("B32", TileType.BLUE, "Golden Mimic Vault", "Crack the lock: massive +150G reward OR bite!", setOf("GAMBLE", "FORTUNE"), EventEffectType.MYSTERY_CHEST, 150, sfxKey = "portal_warp", rarity = CardRarity.EPIC, artResName = "card_b_chest"),
        TileEvent("B33", TileType.BLUE, "Twin Rune Tablets", "Gain Twin Paths — next Red hazard flips to a +4 leap!", setOf("MAGIC", "INVERT"), EventEffectType.ADD_STATUS, 0, statusApplied = StatusType.TWIN_PATHS, statusTurns = 3, sfxKey = "combo_trigger", rarity = CardRarity.EPIC, artResName = "card_b_tablets")
    )

    // SITE-EXCLUSIVE PUNISHMENTS & REWARDS (2 per expedition site)
    val SITE_EXCLUSIVE_EVENTS: List<TileEvent> = listOf(
        TileEvent("S_EC_R", TileType.RED, "Strangler Canopy Trap", "Hanging vines yank you back 3 tiles and steal 20 Gold.", setOf("TRAP", "PLANT"), EventEffectType.SITE_PUNISHMENT, -3, secondaryMagnitude = -20, sfxKey = "trap_snap", siteExclusiveId = "emerald_canopy", rarity = CardRarity.CURSED, artResName = "img_event_hazard"),
        TileEvent("S_EC_G", TileType.GREEN, "Emerald Macaw Guide", "Guides you +4 tiles forward and gifts +1 Tactical Charge!", setOf("SHORTCUT", "FORTUNE"), EventEffectType.SITE_REWARD, 4, secondaryMagnitude = 40, sfxKey = "combo_trigger", siteExclusiveId = "emerald_canopy", rarity = CardRarity.EPIC, artResName = "card_g_zipline"),
        TileEvent("S_SR_R", TileType.RED, "Tidal Undertow", "Flooded stairs pull you back 4 tiles and inflict Slowed.", setOf("WATER", "RUINS"), EventEffectType.SITE_PUNISHMENT, -4, secondaryMagnitude = -15, statusApplied = StatusType.SLOWED, sfxKey = "weather_thunder", siteExclusiveId = "sunken_ruins", rarity = CardRarity.CURSED, artResName = "card_r_bridge"),
        TileEvent("S_SR_G", TileType.GREEN, "Sunken Vault Relic", "Discover +120 Gold and a free Shield inside a turquoise chest!", setOf("RUINS", "FORTUNE"), EventEffectType.SITE_REWARD, 2, secondaryMagnitude = 120, statusApplied = StatusType.SHIELDED, sfxKey = "gold_collect", siteExclusiveId = "sunken_ruins", rarity = CardRarity.EPIC, artResName = "card_g_idol"),
        TileEvent("S_VC_R", TileType.RED, "Magma Fissure", "Scorching blast! Lose 1 Heart and drop 30 Gold.", setOf("FALL", "TRAP"), EventEffectType.SITE_PUNISHMENT, -2, secondaryMagnitude = -30, sfxKey = "heart_lose", siteExclusiveId = "volcanic_cavern", rarity = CardRarity.CURSED, artResName = "card_r_eclipse"),
        TileEvent("S_VC_G", TileType.GREEN, "Obsidian Vein", "Jackpot! Harvest +150 Gold and surge forward +3 tiles.", setOf("FORTUNE", "SPEED"), EventEffectType.SITE_REWARD, 3, secondaryMagnitude = 150, sfxKey = "gold_collect", siteExclusiveId = "volcanic_cavern", rarity = CardRarity.EPIC, artResName = "card_g_idol"),
        TileEvent("S_MS_R", TileType.RED, "Bioluminescent Miasma", "Eerie spores inflict Hexed and drain 35 Gold.", setOf("POISON", "CURSE"), EventEffectType.SITE_PUNISHMENT, -2, secondaryMagnitude = -35, statusApplied = StatusType.HEXED, sfxKey = "tile_red", siteExclusiveId = "mystic_swamp", rarity = CardRarity.CURSED, artResName = "card_r_viper"),
        TileEvent("S_MS_G", TileType.GREEN, "Spirit Lantern Cache", "Heal +1 Heart, clear debuffs, gain +90G & +1 Charge!", setOf("MAGIC", "HEAL"), EventEffectType.SITE_REWARD, 3, secondaryMagnitude = 90, sfxKey = "combo_trigger", siteExclusiveId = "mystic_swamp", rarity = CardRarity.EPIC, artResName = "card_g_spring")
    )

    val ALL_STANDARD_EVENTS: List<TileEvent> = RED_EVENTS + GREEN_EVENTS + BLUE_EVENTS

    private val byIdMap: Map<String, TileEvent> by lazy {
        (ALL_STANDARD_EVENTS + SITE_EXCLUSIVE_EVENTS).associateBy { it.id }
    }

    fun byId(eventId: String): TileEvent? = byIdMap[eventId]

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
