package com.example.engine

import com.example.domain.model.ActiveVfx
import com.example.domain.model.BoardObstruction
import com.example.domain.model.BotDifficulty
import com.example.domain.model.CardRarity
import com.example.domain.model.ComboTriggerResult
import com.example.domain.model.DoublesChoiceState
import com.example.domain.model.EventChoice
import com.example.domain.model.EventEffectType
import com.example.domain.model.ExpeditionSite
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.FloatingPopup
import com.example.domain.model.GameState
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.MatchLength
import com.example.domain.model.PendingCardKind
import com.example.domain.model.PendingCardState
import com.example.domain.model.PlacedTrap
import com.example.domain.model.PlayerState
import com.example.domain.model.PreEventSnapshot
import com.example.domain.model.StatusEffect
import com.example.domain.model.StatusType
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TileEvent
import com.example.domain.model.TileType
import com.example.domain.model.TrapType
import com.example.domain.model.TurnPhase
import com.example.domain.model.VfxKind
import kotlin.math.abs
import kotlin.random.Random

data class DiceRollOutcome(
    val die1: Int,
    val die2: Int,
    val totalMove: Int,
    val wasDoubles: Boolean,
    val note: String,
    val breakdown: String = ""
)

object GameEngine {

    const val GATE_BONUS_GOLD = 60
    const val BOUNTY_GOLD = 75

    private val deckCursor = mutableMapOf<String, MutableList<TileEvent>>()

    fun createNewMatch(
        seats: List<LobbySeatConfig>,
        siteId: String,
        exactRollRequired: Boolean,
        seed: Long = System.currentTimeMillis(),
        matchLength: MatchLength = MatchLength.FULL_100
    ): GameState {
        val site = ExpeditionSites.byId(siteId)
        val tiles = BoardGenerator.generateBoard(site, seed, matchLength.goalTile)
        deckCursor.clear()

        val players = seats.mapIndexed { idx, seat ->
            val bonusStartGold = if (seat.explorer == ExplorerType.RELIC_HUNTER) 50 else 0
            PlayerState(
                id = idx,
                name = seat.name.ifBlank { "P${idx + 1}" },
                explorer = seat.explorer,
                isBot = seat.isBot,
                botDifficulty = seat.botDifficulty,
                tileIndex = 0,
                hearts = 3,
                maxHearts = 4,
                gold = 100 + bonusStartGold,
                tacticalCharges = 1
            )
        }

        val firstPlayer = players.first()
        val openingBanner = if (firstPlayer.isBot) {
            "${site.name} • ${firstPlayer.name}'s turn — thinking..."
        } else {
            "${site.name} • ${firstPlayer.name}'s turn — Tap ROLL DICE!"
        }
        val lengthLabel = if (matchLength == MatchLength.SPRINT_50) "50-tile Sprint" else "100-tile trail (99 unique cards)"
        val openingRevealed = withMapmakerReveal(
            revealed = setOf(0, matchLength.goalTile),
            player = firstPlayer,
            goalTile = matchLength.goalTile
        )
        return GameState(
            siteId = site.id,
            exactRollRequired = exactRollRequired,
            roundNumber = 1,
            activePlayerIndex = 0,
            turnPhase = TurnPhase.PRE_ROLL,
            players = players,
            boardTiles = tiles,
            statusBanner = openingBanner,
            recentLog = listOf("Expedition launched at ${site.name} (${site.twistBadge}) — $lengthLabel."),
            revealedTiles = openingRevealed,
            goalTile = matchLength.goalTile,
            matchLength = matchLength,
            claimedGates = emptySet(),
            bountyPlayerId = null,
            turnFlashSeqId = System.nanoTime()
        )
    }

    private fun withMapmakerReveal(
        revealed: Set<Int>,
        player: PlayerState,
        goalTile: Int
    ): Set<Int> {
        if (player.explorer != ExplorerType.MAPMAKER || player.isEliminated) return revealed
        val ahead = (1..3)
            .map { player.tileIndex + it }
            .filter { it in 1..goalTile }
        return revealed + ahead
    }

    /**
     * Splits 2–6 players evenly across the tabletop edges:
     * bottom (upright, includes P1) gets ceil(N/2), top (rotated 180°) gets floor(N/2).
     * Returns Pair(topPlayers, bottomPlayers).
     */
    fun splitTabletopPlayers(players: List<PlayerState>): Pair<List<PlayerState>, List<PlayerState>> {
        if (players.size <= 1) return emptyList<PlayerState>() to players
        val bottomCount = (players.size + 1) / 2
        val bottom = players.take(bottomCount)
        val top = players.drop(bottomCount)
        return top to bottom
    }

    fun calculateRoll(
        player: PlayerState,
        random: Random = Random.Default,
        templeAwakened: Boolean = false
    ): DiceRollOutcome {
        if (player.hasStatus(StatusType.ROOTED)) {
            return DiceRollOutcome(1, 1, 0, false, "Rooted! Movement skipped.", "ROOTED (0)")
        }
        var d1 = random.nextInt(1, 7)
        var d2 = if (player.hasStatus(StatusType.SLOWED)) 0 else random.nextInt(1, 7)
        var note = ""

        if (player.hasStatus(StatusType.DOUBLE_ROLL) && d2 > 0) {
            val alt1 = random.nextInt(1, 7)
            val alt2 = random.nextInt(1, 7)
            if (alt1 + alt2 > d1 + d2) {
                d1 = alt1; d2 = alt2
            }
            note = "Lucky Roll!"
        }

        var move: Int
        val baseFormula: String
        val wasDoubles: Boolean
        if (player.hasStatus(StatusType.PHANTOM_DICE)) {
            val p1 = random.nextInt(1, 7)
            val p2 = random.nextInt(1, 7)
            val p3 = random.nextInt(1, 7)
            val (shown1, shown2, matched) = when {
                p1 == p2 -> Triple(p1, p2, true)
                p1 == p3 -> Triple(p1, p3, true)
                p2 == p3 -> Triple(p2, p3, true)
                else -> Triple(p1, p2, false)
            }
            d1 = shown1
            d2 = shown2
            move = if (matched) 6 else -2
            wasDoubles = matched
            baseFormula = if (matched) "PHANTOM (+6)" else "PHANTOM (-2)"
            note = if (matched) "Phantom [$p1,$p2,$p3] match! +6!" else "Phantom [$p1,$p2,$p3] miss! -2"
        } else {
            move = d1 + d2
            baseFormula = if (d2 > 0) "$d1 + $d2" else "1 Die"
            wasDoubles = d2 > 0 && d1 == d2
        }

        val modParts = mutableListOf<String>()
        if (player.hasStatus(StatusType.CAPPED_FOUR) && move > 4) {
            move = 4
            note = (if (note.isEmpty()) "" else "$note · ") + "Shattered Compass cap (4)"
            modParts += "Cap 4"
        }
        if (!player.hasStatus(StatusType.PHANTOM_DICE) && wasDoubles && player.explorer == ExplorerType.SAFARI_SCOUT) {
            move += 1
            note = (if (note.isEmpty()) "" else "$note · ") + "Scout doubles +1!"
            modParts += "+1 Scout"
        }
        if (player.hasStatus(StatusType.SWIFT)) {
            move += 2
            note = (if (note.isEmpty()) "" else "$note · ") + "Swift +2"
            modParts += "+2 Swift"
        }
        if (player.dashBonus > 0) {
            move += player.dashBonus
            note = (if (note.isEmpty()) "" else "$note · ") + "Dash +${player.dashBonus}"
            modParts += "+${player.dashBonus} Dash"
        }
        if (templeAwakened && !player.hasStatus(StatusType.CONFUSED) && move >= 10) {
            move += 2
            note = (if (note.isEmpty()) "" else "$note · ") + "Temple Surge +2!"
            modParts += "+2 Temple"
        }
        if (player.hasStatus(StatusType.CONFUSED)) {
            if (move > 0) move = -move
            note = (if (note.isEmpty()) "" else "$note · ") + "Confused! Moving backward!"
            modParts += "Confused"
        }
        val suffix = if (modParts.isNotEmpty()) " (${modParts.joinToString(", ")})" else ""
        val breakdown = when {
            player.hasStatus(StatusType.PHANTOM_DICE) -> "$baseFormula = $move$suffix"
            d2 > 0 -> "$baseFormula = $move$suffix"
            else -> "$d1 = $move$suffix"
        }
        return DiceRollOutcome(d1, d2.coerceAtLeast(0), move, wasDoubles, note, breakdown)
    }

    private fun describeLandingBadge(state: GameState, player: PlayerState, targetTile: Int): String {
        if (targetTile >= state.goalTile) return "Temple!"
        val hasTrap = state.traps.any { it.tileIndex == targetTile && it.ownerId != player.id }
        if (hasTrap) return "Trap!"
        if (state.obstructions.any { it.tileIndex == targetTile }) return "Blocked"
        val tile = state.boardTiles.getOrNull(targetTile) ?: return ""
        val canSee = state.isTileRevealed(targetTile) ||
            (player.explorer == ExplorerType.MAPMAKER && targetTile in (player.tileIndex + 1)..(player.tileIndex + 3))
        if (!canSee) return ""
        return when (tile.type) {
            TileType.GREEN -> "Boon"
            TileType.RED -> "Hazard"
            TileType.BLUE -> "Mystery"
            TileType.CAMP -> "Camp"
            TileType.TEMPLE -> "Temple!"
            TileType.START -> "Start"
        }
    }

    fun buildDoublesChoice(
        state: GameState,
        playerIdx: Int,
        outcome: DiceRollOutcome
    ): DoublesChoiceState {
        val player = state.players[playerIdx]
        val fullMove = outcome.totalMove
        val halfMove = outcome.die1.coerceAtLeast(1)
        val fullTile = computeTargetTile(player.tileIndex, fullMove, state.exactRollRequired, state.goalTile)
        val halfTile = computeTargetTile(player.tileIndex, halfMove, state.exactRollRequired, state.goalTile)
        return DoublesChoiceState(
            dieValue = outcome.die1,
            fullMove = fullMove,
            halfMove = halfMove,
            fullTile = fullTile,
            halfTile = halfTile,
            fullBadge = describeLandingBadge(state, player, fullTile),
            halfBadge = describeLandingBadge(state, player, halfTile)
        )
    }

    fun chooseBotDoublesMove(
        state: GameState,
        actor: PlayerState,
        doubles: DoublesChoiceState
    ): Boolean {
        if (actor.botDifficulty == BotDifficulty.EASY) return true
        if (doubles.fullTile >= state.goalTile) return true
        if (doubles.halfTile >= state.goalTile) return false
        val fullTrap = state.traps.any { it.tileIndex == doubles.fullTile && it.ownerId != actor.id }
        val halfTrap = state.traps.any { it.tileIndex == doubles.halfTile && it.ownerId != actor.id }
        if (fullTrap && !halfTrap) return false
        val fullObs = state.obstructions.any { it.tileIndex == doubles.fullTile }
        val halfObs = state.obstructions.any { it.tileIndex == doubles.halfTile }
        if (fullObs && !halfObs) return false
        val fullTileObj = state.boardTiles.getOrNull(doubles.fullTile)
        val halfTileObj = state.boardTiles.getOrNull(doubles.halfTile)
        val fullRed = state.isTileRevealed(doubles.fullTile) && fullTileObj?.type == TileType.RED
        val halfSafeGreen = state.isTileRevealed(doubles.halfTile) &&
            (halfTileObj?.type == TileType.GREEN || halfTileObj?.type == TileType.CAMP)
        if (fullRed && halfSafeGreen) return false
        if (fullRed && actor.hearts <= 1 && !halfTrap) return false
        return true
    }

    fun checkTempleAwakens(
        state: GameState,
        playerIdx: Int,
        newTileIndex: Int
    ): Pair<GameState, String?> {
        if (state.templeAwakened || newTileIndex < state.matchLength.templeThresholdTile) {
            return state to null
        }
        val triggerPlayer = state.players.getOrNull(playerIdx) ?: return state to null
        val players = state.players.toMutableList()
        var grantedCount = 0
        players.forEachIndexed { idx, p ->
            if (idx != playerIdx && !p.isEliminated && p.tileIndex < newTileIndex) {
                val nextCharges = (p.tacticalCharges + 1).coerceAtMost(2)
                players[idx] = p.copy(tacticalCharges = nextCharges)
                grantedCount++
            }
        }
        val msg = if (grantedCount > 0) {
            "THE TEMPLE AWAKENS! ${triggerPlayer.name} reached #${state.matchLength.templeThresholdTile} — trailing rivals gain +1 Charge! (10+ rolls surge +2, Relic Counters +80G)"
        } else {
            "THE TEMPLE AWAKENS! 10+ rolls surge +2 & Relic Counters award +80G!"
        }
        val updated = state.copy(
            players = players,
            templeAwakened = true,
            statusBanner = msg,
            recentLog = (listOf("🔥 $msg") + state.recentLog).take(12),
            activeVfx = ActiveVfx(
                kind = VfxKind.ABILITY,
                message = "TEMPLE AWAKENS!",
                tileIndex = newTileIndex,
                accentHex = 0xFFFFD66B
            ),
            floatingPopups = listOf(
                FloatingPopup(tileIndex = newTileIndex, text = "TEMPLE AWAKENS!", colorHex = 0xFFFFD66B)
            ),
            shakeTriggerId = System.nanoTime()
        )
        return updated to msg
    }

    fun recordBazaarGateCrossing(
        state: GameState,
        playerIdx: Int,
        tilePos: Int
    ): GameState {
        if (tilePos !in state.matchLength.gateTiles) return state
        val player = state.players.getOrNull(playerIdx) ?: return state
        val visited = state.visitedBazaarGates[player.id].orEmpty()
        if (tilePos in visited) return state
        val newMap = state.visitedBazaarGates.toMutableMap()
        newMap[player.id] = visited + tilePos
        return state.copy(
            visitedBazaarGates = newMap,
            pendingBazaarGate = tilePos
        )
    }

    fun buildCampfireBazaarState(state: GameState, gateTile: Int): GameState {
        val player = state.activePlayer ?: return state
        val gateName = when (gateTile) {
            25 -> "Hanging Rope Bridge"
            50 -> "Mossy Sunken Arch"
            75 -> "Obsidian Guardian Gate"
            else -> "Gate #$gateTile"
        }
        val bazaarEvent = TileEvent(
            id = "BAZAAR_GATE_$gateTile",
            color = TileType.CAMP,
            title = "Campfire Bazaar",
            description = "$gateName Crossroads (${player.gold}G). Spend gold to recover, hire a smuggler, or surge ahead free!",
            tags = setOf("CAMP", "BAZAAR", "CHOICE"),
            effectType = EventEffectType.CHOICE_ONLY,
            sfxKey = "gold_collect",
            choices = listOf(
                EventChoice("rest", "Rest & Mend", "40G • +1 ♥ & cleanse Poison/Hex"),
                EventChoice("smuggler", "Hire a Smuggler", "70G • Random Relic (or Swift +2)"),
                EventChoice("press_on", "Press On", "Free • Surge +2 tiles forward")
            ),
            rarity = CardRarity.RARE,
            artResName = "img_event_boon"
        )
        return state.copy(
            pendingBazaarGate = null,
            deferredTileLanding = true,
            pendingCard = PendingCardState(
                event = bazaarEvent,
                combos = emptyList(),
                resolvedSummary = bazaarEvent.description,
                tileIndex = gateTile,
                kind = PendingCardKind.CAMPFIRE_BAZAAR
            ),
            turnPhase = TurnPhase.CHOICE_PENDING,
            statusBanner = "${player.name} visits the Campfire Bazaar at Gate #$gateTile!"
        )
    }

    fun findClashTarget(state: GameState, playerIdx: Int, tileIndex: Int): PlayerState? {
        if (tileIndex <= 0 || tileIndex >= state.goalTile || tileIndex in state.matchLength.gateTiles) {
            return null
        }
        val active = state.players.getOrNull(playerIdx) ?: return null
        if (active.isEliminated || active.hearts <= 0) return null
        val rivals = state.players.filter {
            it.id != active.id && !it.isEliminated && it.hearts > 0 && it.tileIndex == tileIndex
        }
        if (rivals.isEmpty()) return null
        return rivals.sortedWith(
            compareByDescending<PlayerState> { it.id == state.bountyPlayerId }
                .thenByDescending { it.gold }
                .thenBy { it.id }
        ).first()
    }

    fun buildJungleClashState(state: GameState, target: PlayerState): GameState {
        val active = state.activePlayer ?: return state
        val bountyTag = if (target.id == state.bountyPlayerId) " [BOUNTY +${BOUNTY_GOLD}G!]" else ""
        val clashEvent = TileEvent(
            id = "JUNGLE_CLASH",
            color = TileType.BLUE,
            title = "Jungle Clash!",
            description = "Same tile as ${target.name}$bountyTag! Challenge them to a 1-Die Duel or forge a Truce.",
            tags = setOf("DUEL", "CLASH", "CHOICE"),
            effectType = EventEffectType.CHOICE_ONLY,
            sfxKey = "backstab_slash",
            choices = listOf(
                EventChoice("duel", "Challenge (1-Die Duel)", "Win 50G & knock -2${if (target.id == state.bountyPlayerId) " +75G Bounty" else ""}", isRisky = true),
                EventChoice("truce", "Forge Truce", "Both gain +20G & +1 Charge")
            ),
            rarity = CardRarity.EPIC,
            artResName = "card_b_totem"
        )
        return state.copy(
            deferredTileLanding = false,
            pendingCard = PendingCardState(
                event = clashEvent,
                combos = emptyList(),
                resolvedSummary = clashEvent.description,
                tileIndex = active.tileIndex,
                kind = PendingCardKind.JUNGLE_CLASH,
                targetPlayerId = target.id
            ),
            turnPhase = TurnPhase.CHOICE_PENDING,
            statusBanner = "JUNGLE CLASH! ${active.name} vs ${target.name}!"
        )
    }

    fun computeTargetTile(
        current: Int,
        delta: Int,
        exactRollRequired: Boolean,
        goalTile: Int = BoardGenerator.TOTAL_TILES
    ): Int {
        val raw = current + delta
        if (raw <= 0) return 0
        if (raw <= goalTile) return raw
        return if (exactRollRequired) {
            val overshoot = raw - goalTile
            (goalTile - overshoot).coerceAtLeast(0)
        } else {
            goalTile
        }
    }

    fun checkMilestoneGateCrossing(
        state: GameState,
        playerIdx: Int,
        newTileIndex: Int
    ): Pair<GameState, String?> {
        val crossedGates = state.matchLength.gateTiles.filter { gate ->
            newTileIndex >= gate && gate !in state.claimedGates
        }
        if (crossedGates.isEmpty()) return state to null

        val player = state.players.getOrNull(playerIdx) ?: return state to null
        val players = state.players.toMutableList()
        val totalBonus = GATE_BONUS_GOLD * crossedGates.size
        players[playerIdx] = player.copy(gold = player.gold + totalBonus)

        val gateLabels = crossedGates.map { gate ->
            val name = when (gate) {
                25 -> "Hanging Rope Bridge"
                50 -> "Mossy Sunken Arch"
                75 -> "Obsidian Guardian Gate"
                else -> "Milestone Gate #$gate"
            }
            "#$gate ($name)"
        }
        val msg = if (crossedGates.size == 1) {
            "GATE ${gateLabels.first()}! ${player.name} claims +${totalBonus}G First-Explorer Bonus!"
        } else {
            "GATES ${gateLabels.joinToString(" & ")}! ${player.name} claims +${totalBonus}G First-Explorer Bonus!"
        }
        val topGate = crossedGates.last()
        val popups = crossedGates.map { gate ->
            FloatingPopup(tileIndex = gate, text = "GATE +${GATE_BONUS_GOLD}G!", colorHex = 0xFFFFD66B)
        }
        val updated = state.copy(
            players = players,
            claimedGates = state.claimedGates + crossedGates,
            statusBanner = msg,
            recentLog = (listOf(msg) + state.recentLog).take(12),
            activeVfx = ActiveVfx(
                kind = VfxKind.GOLD,
                message = if (crossedGates.size == 1) "GATE #$topGate +${totalBonus}G!" else "${crossedGates.size} GATES +${totalBonus}G!",
                tileIndex = topGate,
                accentHex = 0xFFFFD66B
            ),
            floatingPopups = popups
        )
        return updated to msg
    }

    fun updateLeaderBounty(state: GameState): GameState {
        val alive = state.players.filter { !it.isEliminated }.sortedByDescending { it.tileIndex }
        if (alive.size < 2) return state.copy(bountyPlayerId = null)
        val leader = alive[0]
        val second = alive[1]
        val threshold = state.matchLength.bountyLeadThreshold
        val newBountyId = if (leader.tileIndex > 0 && leader.tileIndex - second.tileIndex >= threshold) {
            leader.id
        } else {
            null
        }
        return if (newBountyId == state.bountyPlayerId) state else state.copy(bountyPlayerId = newBountyId)
    }

    fun scaleGoldForPlayer(player: PlayerState, baseGold: Int, site: ExpeditionSite): Int {
        if (baseGold <= 0) return baseGold
        var mult = site.rewardMultiplier
        if (player.explorer == ExplorerType.RELIC_HUNTER) mult *= 1.35f
        if (player.hasStatus(StatusType.GOLD_X2)) mult *= 2f
        return (baseGold * mult).toInt()
    }

    fun drawEvent(siteId: String, type: TileType, random: Random = Random.Default): TileEvent {
        val key = "${siteId}_${type.name}"
        val queue = deckCursor.getOrPut(key) {
            TileEventRegistry.eventsForSiteAndType(siteId, type).shuffled(random).toMutableList()
        }
        if (queue.isEmpty()) {
            queue.addAll(TileEventRegistry.eventsForSiteAndType(siteId, type).shuffled(random))
        }
        return queue.removeAt(0)
    }

    private fun aliveOtherIndices(players: List<PlayerState>, excludeIdx: Int): List<Int> =
        players.indices.filter { it != excludeIdx && !players[it].isEliminated }

    private fun aliveIndices(players: List<PlayerState>): List<Int> =
        players.indices.filter { !players[it].isEliminated }

    private fun snapshotOf(state: GameState): PreEventSnapshot = PreEventSnapshot(
        players = state.players,
        weather = state.weather,
        weatherRoundsLeft = state.weatherRoundsLeft,
        traps = state.traps,
        obstructions = state.obstructions
    )

    fun applyPreRollTacticalAction(
        state: GameState,
        action: TacticalActionType,
        targetPlayerId: Int? = null,
        targetTileIndex: Int? = null,
        trapType: TrapType = TrapType.SNARE_TRAP,
        useCharge: Boolean = true
    ): Pair<GameState, String> {
        val actor = state.activePlayer ?: return state to "No active player"
        if (actor.isEliminated || actor.hearts <= 0) return state to "${actor.name} is eliminated."
        if (actor.preRollActionUsed) return state to "Already used a tactical action this turn."

        val canUseCharge = useCharge && actor.tacticalCharges > 0
        val costGold = if (canUseCharge) 0 else action.goldCost
        if (!canUseCharge && actor.gold < action.goldCost) {
            return state to "Need ${action.goldCost}G or 1 Tactical Charge."
        }

        val players = state.players.toMutableList()
        val updatedActor = actor.copy(
            tacticalCharges = if (canUseCharge) actor.tacticalCharges - 1 else actor.tacticalCharges,
            gold = actor.gold - costGold,
            preRollActionUsed = true
        )
        players[state.activePlayerIndex] = updatedActor

        val traps = state.traps.toMutableList()
        val obstructions = state.obstructions.toMutableList()

        return when (action) {
            TacticalActionType.HELP -> {
                val targetIdx = players.indexOfFirst { it.id == targetPlayerId && it.id != actor.id && !it.isEliminated }
                if (targetIdx < 0) return state to "Pick an active rival to help."
                val target = players[targetIdx]
                val goodwill = scaleGoldForPlayer(updatedActor, 15, ExpeditionSites.byId(state.siteId))
                val healed = target.hearts < target.maxHearts
                players[targetIdx] = target.copy(
                    hearts = target.hearts + if (healed) 1 else 0,
                    statuses = addOrRefreshStatus(target.statuses, StatusType.SHIELDED, 2)
                )
                players[state.activePlayerIndex] = updatedActor.copy(
                    gold = updatedActor.gold + goodwill,
                    stats = updatedActor.stats.copy(rivalsHelped = updatedActor.stats.rivalsHelped + 1)
                )
                val healNote = if (healed) "+1 Heart, " else ""
                val msg = "${actor.name} helped ${target.name}! (${healNote}+Shield & +${goodwill}G goodwill)"
                state.copy(
                    players = players,
                    statusBanner = msg,
                    recentLog = (listOf(msg) + state.recentLog).take(12),
                    activeVfx = ActiveVfx(kind = VfxKind.HELP, message = "HELPED ${target.name}!", targetPlayerId = target.id, accentHex = 0xFF38D487)
                ) to msg
            }

            TacticalActionType.BACKSTAB -> {
                val targetIdx = players.indexOfFirst { it.id == targetPlayerId && it.id != actor.id && !it.isEliminated }
                if (targetIdx < 0) return state to "Pick an active rival to backstab."
                val target = players[targetIdx]
                val stolen = minOf(target.gold, 45)
                val backTile = (target.tileIndex - 2).coerceAtLeast(0)
                if (target.hasStatus(StatusType.SHIELDED)) {
                    players[targetIdx] = target.copy(statuses = target.statuses.filterNot { it.type == StatusType.SHIELDED })
                    val msg = "${target.name}'s Shield blocked ${actor.name}'s Backstab!"
                    state.copy(
                        players = players,
                        statusBanner = msg,
                        recentLog = (listOf(msg) + state.recentLog).take(12),
                        activeVfx = ActiveVfx(kind = VfxKind.OBSTRUCT, message = "SHIELD BLOCKED!", targetPlayerId = target.id, accentHex = 0xFF56D2FF)
                    ) to msg
                } else {
                    val bountyClaimed = state.bountyPlayerId == target.id
                    val bountyBonus = if (bountyClaimed) BOUNTY_GOLD else 0
                    players[targetIdx] = target.copy(
                        gold = target.gold - stolen,
                        tileIndex = backTile
                    )
                    players[state.activePlayerIndex] = updatedActor.copy(
                        gold = updatedActor.gold + stolen + bountyBonus,
                        stats = updatedActor.stats.copy(backstabsLanded = updatedActor.stats.backstabsLanded + 1)
                    )
                    val bountyNote = if (bountyClaimed) " +${BOUNTY_GOLD}G BOUNTY CLAIMED!" else ""
                    val msg = "${actor.name} backstabbed ${target.name}! Stole ${stolen}G & pushed back 2 tiles!$bountyNote"
                    val popups = mutableListOf(FloatingPopup(tileIndex = backTile, text = "-${stolen}G · -2", colorHex = 0xFFFF5E5B))
                    if (bountyClaimed) popups += FloatingPopup(tileIndex = actor.tileIndex, text = "BOUNTY +${BOUNTY_GOLD}G!", colorHex = 0xFFFFD66B)
                    state.copy(
                        players = players,
                        bountyPlayerId = if (bountyClaimed) null else state.bountyPlayerId,
                        statusBanner = msg,
                        recentLog = (listOf(msg) + state.recentLog).take(12),
                        activeVfx = ActiveVfx(
                            kind = if (bountyClaimed) VfxKind.GOLD else VfxKind.BACKSTAB,
                            message = if (bountyClaimed) "BOUNTY +${BOUNTY_GOLD}G!" else "BACKSTAB! -${stolen}G",
                            targetPlayerId = target.id,
                            accentHex = if (bountyClaimed) 0xFFFFD66B else 0xFFE04848
                        ),
                        floatingPopups = popups,
                        shakeTriggerId = System.nanoTime()
                    ) to msg
                }
            }

            TacticalActionType.OBSTRUCT -> {
                val targetIdx = players.indexOfFirst { it.id == targetPlayerId && it.id != actor.id && !it.isEliminated }
                val tileToBlock = targetTileIndex?.coerceIn(1, state.goalTile - 1)
                    ?: targetIdx.takeIf { it >= 0 }?.let { (players[it].tileIndex + 3).coerceIn(1, state.goalTile - 1) }
                    ?: ((actor.tileIndex + 4).coerceIn(1, state.goalTile - 1))

                if (targetIdx >= 0) {
                    val target = players[targetIdx]
                    players[targetIdx] = target.copy(
                        statuses = addOrRefreshStatus(target.statuses, StatusType.SLOWED, 1)
                    )
                }
                obstructions.removeAll { it.tileIndex == tileToBlock }
                obstructions.add(BoardObstruction(tileToBlock, actor.id, "Fallen Log", turnsRemaining = 3))
                val targetLabel = if (targetIdx >= 0) "${players[targetIdx].name} slowed & " else ""
                val msg = "${actor.name} obstructed Tile #$tileToBlock! (${targetLabel}barrier placed)"
                state.copy(
                    players = players,
                    obstructions = obstructions,
                    statusBanner = msg,
                    recentLog = (listOf(msg) + state.recentLog).take(12),
                    activeVfx = ActiveVfx(kind = VfxKind.OBSTRUCT, message = "BARRIER TILE #$tileToBlock", tileIndex = tileToBlock, accentHex = 0xFF8C7A6B)
                ) to msg
            }

            TacticalActionType.SET_TRAP -> {
                val tile = targetTileIndex?.coerceIn(1, state.goalTile - 1)
                    ?: findSmartTrapTile(state, actor)
                traps.removeAll { it.tileIndex == tile }
                traps.add(
                    PlacedTrap(
                        tileIndex = tile,
                        ownerId = actor.id,
                        ownerName = actor.name,
                        ownerColorHex = actor.explorer.accentHex,
                        type = trapType
                    )
                )
                val msg = "${actor.name} concealed a ${trapType.displayName} on Tile #$tile!"
                state.copy(
                    players = players,
                    traps = traps,
                    statusBanner = msg,
                    recentLog = (listOf(msg) + state.recentLog).take(12),
                    activeVfx = ActiveVfx(kind = VfxKind.TRAP_PLACE, message = "TRAP SET!", tileIndex = tile, accentHex = 0xFFB566F2)
                ) to msg
            }
        }
    }

    fun activateCharacterAbility(state: GameState): Pair<GameState, String> {
        val actor = state.activePlayer ?: return state to "No active player"
        if (actor.isEliminated || actor.hearts <= 0) return state to "${actor.name} is eliminated."
        if (actor.activeCooldown > 0) return state to "Ability recharging (${actor.activeCooldown} turns left)."
        if (actor.hasStatus(StatusType.SILENCED)) return state to "Silenced by Fever Mist!"

        val players = state.players.toMutableList()
        val site = ExpeditionSites.byId(state.siteId)
        val leaderIdx = aliveOtherIndices(players, state.activePlayerIndex)
            .maxByOrNull { players[it].tileIndex }

        val updatedActor: PlayerState
        val msg: String

        when (actor.explorer) {
            ExplorerType.SAFARI_SCOUT -> {
                updatedActor = actor.copy(
                    dashBonus = actor.dashBonus + 3,
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} used Trail Dash! (+3 to this roll)"
            }
            ExplorerType.JUNGLE_BOTANIST -> {
                updatedActor = actor.copy(
                    hearts = (actor.hearts + 1).coerceAtMost(actor.maxHearts),
                    statuses = actor.statuses.filter { it.type.isBuff },
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} drank Healing Brew! (+1 Heart & debuffs cured)"
            }
            ExplorerType.RELIC_HUNTER -> {
                val snatch = if (leaderIdx != null) {
                    val target = players[leaderIdx]
                    val amt = minOf(target.gold, 45)
                    players[leaderIdx] = target.copy(gold = target.gold - amt)
                    amt
                } else 30
                val gained = scaleGoldForPlayer(actor, snatch, site)
                updatedActor = actor.copy(
                    gold = actor.gold + gained,
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} used Golden Snatch! (+${gained}G from leader)"
            }
            ExplorerType.SHADOW_TRACKER -> {
                updatedActor = actor.copy(
                    statuses = addOrRefreshStatus(actor.statuses, StatusType.SHIELDED, 2, skipNextTick = true),
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} used Smoke Vanish! (Shielded vs hazards & traps)"
            }
            ExplorerType.MAPMAKER -> {
                val nextGreen = state.boardTiles
                    .firstOrNull { it.index > actor.tileIndex && it.index <= actor.tileIndex + 5 && it.type == TileType.GREEN }
                    ?.index ?: (actor.tileIndex + 3).coerceAtMost(state.goalTile)
                updatedActor = actor.copy(
                    tileIndex = nextGreen,
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} charted a Shortcut to Tile #$nextGreen!"
            }
            ExplorerType.MYSTIC_GUIDE -> {
                if (leaderIdx != null) {
                    val leader = players[leaderIdx]
                    players[leaderIdx] = leader.copy(
                        statuses = addOrRefreshStatus(leader.statuses, StatusType.SLOWED, 1)
                    )
                }
                val bonus = scaleGoldForPlayer(actor, 35, site)
                updatedActor = actor.copy(
                    gold = actor.gold + bonus,
                    statuses = actor.statuses.filter { it.type.isBuff },
                    activeCooldown = actor.explorer.activeCooldownTurns
                )
                msg = "${actor.name} cast Spirit Ward! (+${bonus}G, cleansed & leader slowed)"
            }
        }

        players[state.activePlayerIndex] = updatedActor
        return state.copy(
            players = players,
            statusBanner = msg,
            recentLog = (listOf(msg) + state.recentLog).take(12),
            activeVfx = ActiveVfx(
                kind = VfxKind.ABILITY,
                message = actor.explorer.activeName.uppercase(),
                tileIndex = updatedActor.tileIndex,
                accentHex = actor.explorer.accentHex
            )
        ) to msg
    }

    /**
     * Checks whether the moving player triggers an opponent's trap or hits a board obstruction.
     */
    fun checkTrapAndObstructionAt(state: GameState, playerIdx: Int, tileIndex: Int): Pair<GameState, String?> {
        val player = state.players[playerIdx]
        if (player.isEliminated) return state to null
        val traps = state.traps.toMutableList()
        val obs = state.obstructions.toMutableList()
        val players = state.players.toMutableList()
        val notes = mutableListOf<String>()
        var updatedPlayer = player
        var vfx: ActiveVfx? = null

        var bountyClaimed = false
        val hitTrap = traps.firstOrNull { it.tileIndex == tileIndex && it.ownerId != player.id }
        if (hitTrap != null) {
            traps.remove(hitTrap)
            if (updatedPlayer.hasStatus(StatusType.SHIELDED)) {
                updatedPlayer = updatedPlayer.copy(statuses = updatedPlayer.statuses.filterNot { it.type == StatusType.SHIELDED })
                notes += "Shield blocked ${hitTrap.ownerName}'s ${hitTrap.type.displayName}!"
            } else if (updatedPlayer.explorer == ExplorerType.SHADOW_TRACKER && Random.nextBoolean()) {
                notes += "${updatedPlayer.name} silently dodged ${hitTrap.ownerName}'s trap!"
            } else {
                val ownerIdx = players.indexOfFirst { it.id == hitTrap.ownerId }
                if (ownerIdx >= 0) {
                    val owner = players[ownerIdx]
                    bountyClaimed = state.bountyPlayerId == player.id
                    players[ownerIdx] = owner.copy(
                        gold = owner.gold + if (bountyClaimed) BOUNTY_GOLD else 0,
                        stats = owner.stats.copy(trapsSprung = owner.stats.trapsSprung + 1)
                    )
                }
                when (hitTrap.type) {
                    TrapType.SNARE_TRAP -> {
                        updatedPlayer = updatedPlayer.copy(tileIndex = (tileIndex - 3).coerceAtLeast(0))
                        notes += "SPRUNG! ${hitTrap.ownerName}'s Snare pulled ${updatedPlayer.name} back 3 tiles!"
                    }
                    TrapType.DART_TRAP -> {
                        val remainingHearts = (updatedPlayer.hearts - 1).coerceAtLeast(0)
                        updatedPlayer = updatedPlayer.copy(hearts = remainingHearts)
                        notes += if (remainingHearts <= 0) {
                            "FATAL! ${hitTrap.ownerName}'s Dart Trap eliminated ${updatedPlayer.name}!"
                        } else {
                            "SPRUNG! ${hitTrap.ownerName}'s Dart Trap dealt 1 Heart damage!"
                        }
                    }
                    TrapType.QUICKSAND_TRAP -> {
                        val lost = minOf(updatedPlayer.gold, 25)
                        updatedPlayer = updatedPlayer.copy(
                            gold = updatedPlayer.gold - lost,
                            statuses = addOrRefreshStatus(updatedPlayer.statuses, StatusType.SLOWED, 1, skipNextTick = true)
                        )
                        if (ownerIdx >= 0 && !players[ownerIdx].isEliminated) {
                            players[ownerIdx] = players[ownerIdx].copy(gold = players[ownerIdx].gold + lost)
                        }
                        notes += "SPRUNG! ${hitTrap.ownerName}'s Quicksand slowed you & took ${lost}G!"
                    }
                }
                if (bountyClaimed) {
                    notes += "${hitTrap.ownerName} claimed the +${BOUNTY_GOLD}G BOUNTY!"
                }
                vfx = ActiveVfx(
                    kind = if (bountyClaimed) VfxKind.GOLD else VfxKind.TRAP_SNAP,
                    message = if (bountyClaimed) "BOUNTY +${BOUNTY_GOLD}G!" else "TRAP SPRUNG!",
                    tileIndex = tileIndex,
                    accentHex = if (bountyClaimed) 0xFFFFD66B else 0xFFB566F2
                )
            }
        }

        val hitObs = obs.firstOrNull { it.tileIndex == tileIndex && it.ownerId != player.id }
        if (hitObs != null && updatedPlayer.hearts > 0) {
            obs.remove(hitObs)
            updatedPlayer = updatedPlayer.copy(
                statuses = addOrRefreshStatus(updatedPlayer.statuses, StatusType.SLOWED, 1, skipNextTick = true)
            )
            notes += "Blocked by ${hitObs.label}! Slowed next turn."
            if (vfx == null) {
                vfx = ActiveVfx(kind = VfxKind.OBSTRUCT, message = "OBSTRUCTED!", tileIndex = tileIndex, accentHex = 0xFF8C7A6B)
            }
        }

        players[playerIdx] = updatedPlayer
        if (notes.isEmpty()) return state to null
        val joined = notes.joinToString(" ")
        return state.copy(
            players = players,
            traps = traps,
            obstructions = obs,
            bountyPlayerId = if (bountyClaimed) null else state.bountyPlayerId,
            statusBanner = joined,
            recentLog = (listOf(joined) + state.recentLog).take(12),
            activeVfx = vfx,
            floatingPopups = listOf(
                FloatingPopup(
                    tileIndex = tileIndex,
                    text = if (bountyClaimed) "BOUNTY +${BOUNTY_GOLD}G!" else if (hitTrap != null) "TRAP!" else "BLOCKED!",
                    colorHex = if (bountyClaimed) 0xFFFFD66B else 0xFFFF6FE3
                )
            ),
            shakeTriggerId = if (hitTrap != null) System.nanoTime() else state.shakeTriggerId
        ) to joined
    }

    /**
     * Resolves landing on a board tile (Camp, Temple, or drawing a Red/Green/Blue event + Combo check).
     */
    fun resolveTileLanding(state: GameState, random: Random = Random.Default): GameState {
        val playerIdx = state.activePlayerIndex
        val player = state.players[playerIdx]
        val site = ExpeditionSites.byId(state.siteId)

        // If player lost their last heart mid-hop (e.g., Dart Trap), eliminate them immediately!
        if (player.isEliminated || player.hearts <= 0) {
            return markPlayerEliminated(state, playerIdx, "${player.name} fell to a jungle hazard and is eliminated!")
        }

        val tile = state.boardTiles.getOrNull(player.tileIndex) ?: return state
        val revealedSet = state.revealedTiles + tile.index

        // Check Temple Victory first
        if (tile.index >= state.goalTile && player.hearts > 0) {
            val bankGold = ((player.gold * 0.6f) + 120 * site.rewardMultiplier).toInt()
            return state.copy(
                turnPhase = TurnPhase.VICTORY,
                winnerId = player.id,
                victoryByLastStanding = false,
                matchGoldEarnedForBank = bankGold,
                revealedTiles = revealedSet,
                statusBanner = "${player.name} claims the Heart of the Temple!",
                recentLog = (listOf("🏆 ${player.name} won the expedition! (+${bankGold}G banked)") + state.recentLog).take(12)
            )
        }

        val preSnapshot = snapshotOf(state)

        // Check Camp / Base Camp
        if (tile.type == TileType.CAMP || tile.type == TileType.START) {
            val baseCampGold = if (site.id == ExpeditionSites.EMERALD_CANOPY.id) 30 else 20
            val rewardGold = scaleGoldForPlayer(player, baseCampGold, site)
            val players = state.players.toMutableList()
            val bonusCharge = if (player.tacticalCharges < 2 && site.id == ExpeditionSites.EMERALD_CANOPY.id) 1 else 0
            players[playerIdx] = player.copy(
                gold = player.gold + rewardGold,
                tacticalCharges = player.tacticalCharges + bonusCharge
            )
            val campEvent = TileEvent(
                id = "CAMP_${tile.index}",
                color = TileType.GREEN,
                title = if (tile.type == TileType.START) "Base Camp" else "Supply Crate",
                description = "Safe breather! Collect +${rewardGold}G" + (if (bonusCharge > 0) " and +1 Tactical Charge." else "."),
                tags = setOf("FORTUNE"),
                effectType = EventEffectType.GOLD_DELTA,
                magnitude = 0,
                sfxKey = "gold_collect"
            )
            return state.copy(
                players = players,
                lastEvent = campEvent,
                pendingCard = PendingCardState(
                    event = campEvent,
                    combos = emptyList(),
                    resolvedSummary = campEvent.description,
                    tileIndex = tile.index,
                    outcomeIsNegative = false,
                    preEventSnapshot = preSnapshot
                ),
                turnPhase = TurnPhase.RESOLVING_CARD,
                revealedTiles = revealedSet,
                statusBanner = "${player.name} found a supply crate (+${rewardGold}G)!",
                activeVfx = ActiveVfx(kind = VfxKind.GOLD, message = "+${rewardGold}G", tileIndex = tile.index, accentHex = 0xFFFFD97D)
            )
        }

        // Handle Hexed flipping a Green tile into Red
        var effectiveType = tile.type
        val players = state.players.toMutableList()
        var currentPlayer = player
        if (effectiveType == TileType.GREEN && currentPlayer.hasStatus(StatusType.HEXED)) {
            effectiveType = TileType.RED
            currentPlayer = currentPlayer.copy(statuses = currentPlayer.statuses.filterNot { it.type == StatusType.HEXED })
            players[playerIdx] = currentPlayer
        }

        // Deterministic unique card per tile (1..99), unless Hexed flipped a Green tile into a Red hazard!
        val event = if (effectiveType == tile.type && tile.assignedEventId.isNotEmpty()) {
            TileEventRegistry.byId(tile.assignedEventId) ?: drawEvent(state.siteId, effectiveType, random)
        } else {
            drawEvent(state.siteId, effectiveType, random)
        }
        val combos = ComboResolver.evaluate(currentPlayer, event, state.weather)

        val updatedStats = currentPlayer.stats.copy(
            combosTriggered = currentPlayer.stats.combosTriggered + combos.size,
            redTilesHit = currentPlayer.stats.redTilesHit + if (effectiveType == TileType.RED) 1 else 0,
            greenTilesHit = currentPlayer.stats.greenTilesHit + if (effectiveType == TileType.GREEN) 1 else 0,
            blueTilesHit = currentPlayer.stats.blueTilesHit + if (effectiveType == TileType.BLUE) 1 else 0
        )
        players[playerIdx] = currentPlayer.copy(stats = updatedStats)

        val tempState = state.copy(players = players, lastEvent = event, revealedTiles = revealedSet)
        val comboNegatesHazard = event.color == TileType.RED && combos.any { it.negatePenalty }
        if (event.choices.isNotEmpty() && !comboNegatesHazard) {
            val preview = "${event.title}: Choose your fate!"
            return tempState.copy(
                pendingCard = PendingCardState(
                    event = event,
                    combos = combos,
                    resolvedSummary = preview,
                    tileIndex = tile.index,
                    preEventSnapshot = preSnapshot
                ),
                turnPhase = TurnPhase.CHOICE_PENDING,
                revealedTiles = revealedSet,
                statusBanner = "${currentPlayer.name} landed on ${event.title}!"
            )
        }

        val (appliedState, summary, extraTurn) = applyEventAndCombos(tempState, event, combos, null, random)
        val afterPlayer = appliedState.players[playerIdx]
        val (popups, outcomeNegative, shouldShake) = buildOutcomeFeedback(currentPlayer, afterPlayer, effectiveType, event, combos, tile.index)

        return appliedState.copy(
            pendingCard = PendingCardState(
                event = event,
                combos = combos,
                resolvedSummary = summary,
                tileIndex = tile.index,
                grantsExtraTurn = extraTurn,
                outcomeIsNegative = outcomeNegative,
                preEventSnapshot = preSnapshot
            ),
            turnPhase = TurnPhase.RESOLVING_CARD,
            revealedTiles = revealedSet,
            statusBanner = summary,
            recentLog = (listOf("${currentPlayer.name}: $summary") + appliedState.recentLog).take(12),
            activeVfx = if (combos.isNotEmpty()) {
                ActiveVfx(kind = VfxKind.COMBO, message = "COMBO: ${combos.first().name}", tileIndex = tile.index, accentHex = 0xFFFFD97D)
            } else null,
            floatingPopups = popups,
            shakeTriggerId = if (shouldShake) System.nanoTime() else appliedState.shakeTriggerId
        )
    }

    private fun buildOutcomeFeedback(
        before: PlayerState,
        after: PlayerState,
        effectiveType: TileType,
        event: TileEvent,
        combos: List<ComboTriggerResult>,
        tileIndex: Int
    ): Triple<List<FloatingPopup>, Boolean, Boolean> {
        val popups = mutableListOf<FloatingPopup>()
        val goldDiff = after.gold - before.gold
        val heartDiff = after.hearts - before.hearts
        val tileDiff = after.tileIndex - before.tileIndex
        if (goldDiff > 0) popups.add(FloatingPopup(tileIndex = after.tileIndex, text = "+${goldDiff}G", colorHex = 0xFFFFD66B))
        if (goldDiff < 0) popups.add(FloatingPopup(tileIndex = after.tileIndex, text = "${goldDiff}G", colorHex = 0xFFFF8A80))
        if (heartDiff > 0) popups.add(FloatingPopup(tileIndex = after.tileIndex, text = "+$heartDiff ♥", colorHex = 0xFF4BE8A0))
        if (heartDiff < 0) popups.add(FloatingPopup(tileIndex = after.tileIndex, text = "$heartDiff ♥", colorHex = 0xFFFF5E5B))
        if (tileDiff > 0) popups.add(FloatingPopup(tileIndex = tileIndex, text = "+$tileDiff TILES", colorHex = 0xFF4BE8A0))
        if (tileDiff < 0) popups.add(FloatingPopup(tileIndex = tileIndex, text = "$tileDiff TILES", colorHex = 0xFFFF8A80))
        if (combos.isNotEmpty()) popups.add(FloatingPopup(tileIndex = after.tileIndex, text = "COMBO!", colorHex = 0xFFFFE57F))

        val negative = (heartDiff < 0 || goldDiff < 0 || tileDiff < 0 ||
            (effectiveType == TileType.RED && combos.none { it.negatePenalty } && goldDiff <= 0 && heartDiff <= 0 && tileDiff <= 0))
        val shouldShake = heartDiff < 0 || event.effectType == EventEffectType.STAMPEDE_KNOCK || event.effectType == EventEffectType.QUAKE ||
            (effectiveType == TileType.RED && negative)
        return Triple(popups, negative, shouldShake)
    }

    /**
     * Re-rolls a player's pending tile card (triggered by watching a Rewarded Ad once per turn).
     * Restores the pre-event snapshot first so re-rolling a Red hazard cleanly undoes its penalty!
     */
    fun rerollPendingCard(state: GameState, random: Random = Random.Default): GameState {
        val pending = state.pendingCard ?: return state
        if (state.adRerollUsedThisTurn) return state
        val playerIdx = state.activePlayerIndex

        // Roll back the original card's penalties/changes before applying the fresh card
        val restoredState = pending.preEventSnapshot?.let { snap ->
            state.copy(
                players = snap.players,
                weather = snap.weather,
                weatherRoundsLeft = snap.weatherRoundsLeft,
                traps = snap.traps,
                obstructions = snap.obstructions
            )
        } ?: state

        val currentPlayer = restoredState.players.getOrNull(playerIdx) ?: return state
        val freshType = if (pending.event.color == TileType.RED) {
            if (random.nextFloat() < 0.65f) TileType.GREEN else TileType.BLUE
        } else {
            if (random.nextBoolean()) TileType.GREEN else TileType.BLUE
        }
        val altPool = TileEventRegistry.eventsForSiteAndType(state.siteId, freshType)
            .filter { it.id != pending.event.id }
        val freshEvent = altPool.randomOrNull(random) ?: return state
        val combos = ComboResolver.evaluate(currentPlayer, freshEvent, restoredState.weather)
        val newSnapshot = pending.preEventSnapshot ?: snapshotOf(restoredState)

        if (freshEvent.choices.isNotEmpty()) {
            return restoredState.copy(
                pendingCard = PendingCardState(
                    event = freshEvent,
                    combos = combos,
                    resolvedSummary = "${freshEvent.title}: Choose your new fate!",
                    tileIndex = pending.tileIndex,
                    preEventSnapshot = newSnapshot
                ),
                turnPhase = TurnPhase.CHOICE_PENDING,
                adRerollUsedThisTurn = true,
                lastEvent = freshEvent,
                statusBanner = "RE-ROLLED! ${freshEvent.title}!"
            )
        }
        val (applied, summary, extraTurn) = applyEventAndCombos(restoredState, freshEvent, combos, null, random)
        val afterPlayer = applied.players[playerIdx]
        val (popups, negative, shouldShake) = buildOutcomeFeedback(currentPlayer, afterPlayer, freshType, freshEvent, combos, pending.tileIndex)
        return applied.copy(
            pendingCard = PendingCardState(
                event = freshEvent,
                combos = combos,
                resolvedSummary = "RE-ROLLED! $summary",
                tileIndex = pending.tileIndex,
                grantsExtraTurn = extraTurn,
                outcomeIsNegative = negative,
                preEventSnapshot = newSnapshot
            ),
            turnPhase = TurnPhase.RESOLVING_CARD,
            adRerollUsedThisTurn = true,
            lastEvent = freshEvent,
            statusBanner = "RE-ROLLED! $summary",
            recentLog = (listOf("${currentPlayer.name} re-rolled into ${freshEvent.title}!") + applied.recentLog).take(12),
            floatingPopups = listOf(FloatingPopup(tileIndex = pending.tileIndex, text = "RE-ROLLED!", colorHex = 0xFFFFD66B)) + popups,
            shakeTriggerId = if (shouldShake) System.nanoTime() else applied.shakeTriggerId
        )
    }

    fun resolveChoiceCard(state: GameState, choiceId: String, random: Random = Random.Default): GameState {
        val pending = state.pendingCard ?: return state
        val playerIdx = state.activePlayerIndex
        val beforePlayer = state.players.getOrNull(playerIdx) ?: return state

        if (pending.kind == PendingCardKind.CAMPFIRE_BAZAAR) {
            val players = state.players.toMutableList()
            var p = beforePlayer
            val notes = mutableListOf<String>()
            var negative = false
            when (choiceId) {
                "rest" -> if (p.gold >= 40) {
                    val healed = (p.hearts + 1).coerceAtMost(p.maxHearts)
                    val cleansed = p.statuses.filterNot { it.type == StatusType.POISONED || it.type == StatusType.HEXED }
                    p = p.copy(gold = p.gold - 40, hearts = healed, statuses = cleansed)
                    notes += "Rested & mended (-40G): +1 ♥ & cleansed Poison/Hex!"
                } else {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                    notes += "Not enough Gold (need 40G) — pressed on +2 tiles!"
                }
                "smuggler" -> if (p.gold >= 70) {
                    p = p.copy(gold = p.gold - 70)
                    if (p.inventory.size < 3) {
                        val pool = ItemType.entries.filterNot { p.hasItem(it) }.ifEmpty { ItemType.entries }
                        val gear = pool.random(random)
                        p = p.copy(inventory = p.inventory + gear)
                        notes += "Smuggler delivered ${gear.displayName} (-70G)!"
                    } else {
                        p = p.copy(statuses = addOrRefreshStatus(p.statuses, StatusType.SWIFT, 2, skipNextTick = true))
                        notes += "Bag full — Smuggler granted Swift +2 for 2 turns (-70G)!"
                    }
                } else {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                    notes += "Not enough Gold (need 70G) — pressed on +2 tiles!"
                }
                else -> {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                    notes += "Pressed on! Surged +2 tiles forward!"
                }
            }
            players[playerIdx] = p
            val summary = notes.joinToString(" ")
            val (popups, _, _) = buildOutcomeFeedback(beforePlayer, p, TileType.GREEN, pending.event, emptyList(), pending.tileIndex)
            return state.copy(
                players = players,
                pendingCard = pending.copy(resolvedSummary = summary, outcomeIsNegative = negative, botSelectedChoiceId = choiceId),
                turnPhase = TurnPhase.RESOLVING_CARD,
                statusBanner = summary,
                recentLog = (listOf("${beforePlayer.name} (Bazaar): $summary") + state.recentLog).take(12),
                activeVfx = ActiveVfx(kind = VfxKind.HEAL, message = if (choiceId == "press_on") "SURGE +2!" else "BAZAAR!", tileIndex = pending.tileIndex, accentHex = 0xFFFFD66B),
                floatingPopups = popups
            )
        }

        if (pending.kind == PendingCardKind.JUNGLE_CLASH) {
            val targetIdx = state.players.indexOfFirst { it.id == pending.targetPlayerId && !it.isEliminated }
            val players = state.players.toMutableList()
            var p = beforePlayer
            if (targetIdx < 0) {
                val summary = "Rival slipped away before the clash!"
                return state.copy(
                    pendingCard = pending.copy(resolvedSummary = summary, botSelectedChoiceId = choiceId),
                    turnPhase = TurnPhase.RESOLVING_CARD,
                    statusBanner = summary
                )
            }
            var target = players[targetIdx]
            val summary: String
            var negative = false
            var shouldShake = false
            var bountyCleared = false
            val popups = mutableListOf<FloatingPopup>()
            if (choiceId == "truce") {
                p = p.copy(gold = p.gold + 20, tacticalCharges = (p.tacticalCharges + 1).coerceAtMost(2))
                target = target.copy(gold = target.gold + 20, tacticalCharges = (target.tacticalCharges + 1).coerceAtMost(2))
                summary = "Truce forged! Both ${p.name} & ${target.name} gain +20G & +1 Charge."
                popups += FloatingPopup(tileIndex = pending.tileIndex, text = "TRUCE +20G!", colorHex = 0xFF4BE8A0)
            } else {
                var r1 = random.nextInt(1, 7)
                var r2 = random.nextInt(1, 7)
                var tieCount = 0
                while (r1 == r2 && tieCount < 5) {
                    r1 = random.nextInt(1, 7)
                    r2 = random.nextInt(1, 7)
                    tieCount++
                }
                val challengerWon = r1 >= r2
                val tieNote = if (tieCount > 0) " (re-rolled $tieCount×)" else ""
                shouldShake = true
                if (challengerWon) {
                    val stolen = minOf(target.gold, 50)
                    val bountyGain = if (state.bountyPlayerId == target.id) BOUNTY_GOLD else 0
                    if (bountyGain > 0) bountyCleared = true
                    p = p.copy(gold = p.gold + stolen + bountyGain)
                    target = target.copy(
                        gold = target.gold - stolen,
                        tileIndex = (target.tileIndex - 2).coerceAtLeast(0)
                    )
                    val bountyText = if (bountyGain > 0) " +${bountyGain}G BOUNTY!" else ""
                    summary = "${p.name} won the Clash ($r1 vs $r2)$tieNote! Stole ${stolen}G$bountyText & knocked ${target.name} back 2!"
                    popups += FloatingPopup(tileIndex = pending.tileIndex, text = "+${stolen + bountyGain}G DUEL WIN!", colorHex = 0xFFFFD66B)
                } else {
                    val stolen = minOf(p.gold, 50)
                    val bountyGain = if (state.bountyPlayerId == p.id) BOUNTY_GOLD else 0
                    if (bountyGain > 0) bountyCleared = true
                    p = p.copy(
                        gold = p.gold - stolen,
                        tileIndex = (p.tileIndex - 2).coerceAtLeast(0)
                    )
                    target = target.copy(gold = target.gold + stolen + bountyGain)
                    negative = true
                    val bountyText = if (bountyGain > 0) " +${bountyGain}G BOUNTY!" else ""
                    summary = "${target.name} won the Clash ($r2 vs $r1)$tieNote! Stole ${stolen}G$bountyText & knocked ${p.name} back 2!"
                    popups += FloatingPopup(tileIndex = pending.tileIndex, text = "LOST -${stolen}G / -2", colorHex = 0xFFFF5E5B)
                }
            }
            players[playerIdx] = p
            players[targetIdx] = target
            val updated = updateLeaderBounty(
                state.copy(
                    players = players,
                    bountyPlayerId = if (bountyCleared) null else state.bountyPlayerId,
                    pendingCard = pending.copy(
                        resolvedSummary = summary,
                        outcomeIsNegative = negative,
                        botSelectedChoiceId = choiceId
                    ),
                    turnPhase = TurnPhase.RESOLVING_CARD,
                    statusBanner = summary,
                    recentLog = (listOf("⚔ $summary") + state.recentLog).take(12),
                    activeVfx = ActiveVfx(
                        kind = if (choiceId == "truce") VfxKind.HELP else VfxKind.BACKSTAB,
                        message = if (choiceId == "truce") "TRUCE!" else if (!negative) "CLASH WIN!" else "CLASH LOST!",
                        tileIndex = pending.tileIndex,
                        accentHex = if (choiceId == "truce") 0xFF4BE8A0 else 0xFFFFD66B
                    ),
                    floatingPopups = popups,
                    shakeTriggerId = if (shouldShake) System.nanoTime() else state.shakeTriggerId
                )
            )
            return updated
        }

        val (appliedState, summary, extraTurn) = applyEventAndCombos(
            state, pending.event, pending.combos, choiceId, random
        )
        val afterPlayer = appliedState.players[playerIdx]
        val (popups, negative, shouldShake) = buildOutcomeFeedback(
            beforePlayer, afterPlayer, pending.event.color, pending.event, pending.combos, pending.tileIndex
        )
        return appliedState.copy(
            pendingCard = pending.copy(
                resolvedSummary = summary,
                grantsExtraTurn = extraTurn,
                outcomeIsNegative = negative,
                botSelectedChoiceId = choiceId
            ),
            turnPhase = TurnPhase.RESOLVING_CARD,
            statusBanner = summary,
            recentLog = (listOf("${beforePlayer.name}: $summary") + appliedState.recentLog).take(12),
            activeVfx = if (pending.combos.isNotEmpty()) {
                ActiveVfx(kind = VfxKind.COMBO, message = "COMBO: ${pending.combos.first().name}", tileIndex = pending.tileIndex, accentHex = 0xFFFFD97D)
            } else null,
            floatingPopups = popups,
            shakeTriggerId = if (shouldShake) System.nanoTime() else appliedState.shakeTriggerId
        )
    }

    private fun applyEventAndCombos(
        state: GameState,
        event: TileEvent,
        combos: List<ComboTriggerResult>,
        choiceId: String?,
        random: Random
    ): Triple<GameState, String, Boolean> {
        val site = ExpeditionSites.byId(state.siteId)
        val players = state.players.toMutableList()
        val pIdx = state.activePlayerIndex
        var p = players[pIdx]
        var weather = state.weather
        var weatherRounds = state.weatherRoundsLeft
        var extraTurn = combos.any { it.grantExtraTurn }
        val notes = mutableListOf<String>()

        val negatedByCombo = combos.any { it.negatePenalty }
        val eclipsePenalty = if (weather == GlobalWeather.ECLIPSE && event.color == TileType.RED) 1 else 0
        val doubleMult = if (combos.any { it.doubleOutcome }) 2 else 1

        // Shadow Tracker stealth dodge on Ambush/Trap red tiles
        val stealthDodged = !negatedByCombo &&
            event.color == TileType.RED &&
            p.explorer == ExplorerType.SHADOW_TRACKER &&
            ("AMBUSH" in event.tags || "TRAP" in event.tags) &&
            random.nextBoolean()

        // Shield block on Red tiles
        val shieldBlocked = !negatedByCombo && !stealthDodged &&
            event.color == TileType.RED &&
            p.hasStatus(StatusType.SHIELDED)

        val blockedHazard = negatedByCombo || stealthDodged || shieldBlocked
        if (stealthDodged) notes += "Shadow Tracker dodged!"
        if (shieldBlocked) {
            p = p.copy(statuses = p.statuses.filterNot { it.type == StatusType.SHIELDED })
            notes += "Shield absorbed hazard!"
        }

        // Handle explicit Blue Choice cards first
        if (choiceId != null) {
            when (event.id) {
                "B01" -> if (choiceId == "swap") {
                    val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                    if (leaderIdx != null && players[leaderIdx].tileIndex > p.tileIndex) {
                        val leaderTile = players[leaderIdx].tileIndex
                        players[leaderIdx] = players[leaderIdx].copy(tileIndex = p.tileIndex)
                        p = p.copy(tileIndex = leaderTile)
                        notes += "Swapped with ${players[leaderIdx].name} to Tile #$leaderTile!"
                    } else {
                        val g = scaleGoldForPlayer(p, 80, site)
                        p = p.copy(gold = p.gold + g); notes += "Already leading! +${g}G."
                    }
                } else {
                    val g = scaleGoldForPlayer(p, 80, site)
                    p = p.copy(gold = p.gold + g); notes += "Banked +${g}G safely."
                }
                "B06" -> if (choiceId == "dash") {
                    p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0), tileIndex = computeTargetTile(p.tileIndex, 6, state.exactRollRequired, state.goalTile))
                    notes += "Traded 1 Heart for +6 tiles!"
                } else if (p.gold >= 60) {
                    p = p.copy(gold = p.gold - 60, hearts = (p.hearts + 1).coerceAtMost(p.maxHearts))
                    notes += "Paid 60G for +1 Heart."
                } else notes += "Not enough Gold — kept moving."
                "B10" -> if (choiceId == "steal" && p.gold >= 70) {
                    val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                    p = p.copy(gold = p.gold - 70)
                    if (leaderIdx != null) {
                        val leader = players[leaderIdx]
                        if (leader.inventory.isNotEmpty() && p.inventory.size < 3) {
                            val item = leader.inventory.last()
                            players[leaderIdx] = leader.copy(inventory = leader.inventory.dropLast(1))
                            p = p.copy(inventory = p.inventory + item)
                            notes += "Stole ${item.displayName} from ${leader.name}!"
                        } else {
                            val take = minOf(leader.gold, 90)
                            players[leaderIdx] = leader.copy(gold = leader.gold - take)
                            p = p.copy(gold = p.gold + take)
                            notes += "Won ${take}G from ${leader.name}!"
                        }
                    }
                } else {
                    val g = scaleGoldForPlayer(p, 20, site)
                    p = p.copy(gold = p.gold + g); notes += "Skipped auction (+${g}G)."
                }
                "B12" -> if (choiceId == "safe") {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                    notes += "Safe swing: +2 tiles."
                } else {
                    val win = random.nextBoolean()
                    val delta = if (win) 6 else -3
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += if (win) "Epic swing! +6 tiles!" else "Rope snapped! -3 tiles."
                }
                "B13" -> if (choiceId == "sun") {
                    weather = GlobalWeather.SUNLIT; weatherRounds = 2
                    val g = scaleGoldForPlayer(p, 30, site)
                    p = p.copy(gold = p.gold + g, statuses = addOrRefreshStatus(p.statuses, StatusType.SHIELDED, 2, skipNextTick = true))
                    notes += "Summoned Sunlit! (+Shield & +${g}G)"
                } else {
                    weather = GlobalWeather.MONSOON; weatherRounds = 2
                    aliveOtherIndices(players, pIdx).forEach { idx ->
                        players[idx] = players[idx].copy(statuses = addOrRefreshStatus(players[idx].statuses, StatusType.SLOWED, 1))
                    }
                    notes += "Summoned Monsoon! Active rivals slowed."
                }
                "B16" -> if (choiceId == "extra") {
                    if (p.inventory.isNotEmpty()) {
                        p = p.copy(inventory = p.inventory.drop(1)); extraTurn = true; notes += "Traded relic for Extra Turn!"
                    } else if (p.gold >= 30) {
                        p = p.copy(gold = p.gold - 30); extraTurn = true; notes += "Paid 30G for Extra Turn!"
                    } else notes += "Not enough tribute."
                } else {
                    val g = scaleGoldForPlayer(p, 25, site)
                    p = p.copy(gold = p.gold + g); notes += "Kept gear (+${g}G)."
                }
                "B17" -> if (choiceId == "curse") {
                    val g = scaleGoldForPlayer(p, 120 * doubleMult, site)
                    val reflected = combos.any { it.reflectCurseToLeader } || negatedByCombo
                    p = if (reflected) {
                        notes += "Claimed +${g}G — Amulet deflected Hexed!"
                        p.copy(gold = p.gold + g)
                    } else {
                        notes += "Claimed +${g}G, accepted Hexed!"
                        p.copy(gold = p.gold + g, statuses = addOrRefreshStatus(p.statuses, StatusType.HEXED, 3, skipNextTick = true))
                    }
                } else {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 1, state.exactRollRequired, state.goalTile))
                    notes += "Walked safely (+1 tile)."
                }
                "B22" -> if (choiceId == "emerald") {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 4, state.exactRollRequired, state.goalTile))
                    notes += "Correct riddle! +4 tiles."
                } else {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, -2, state.exactRollRequired, state.goalTile))
                    notes += "Wrong answer! -2 tiles."
                }
                "B23" -> if (choiceId == "pull") {
                    val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                    if (leaderIdx != null) {
                        players[leaderIdx] = players[leaderIdx].copy(tileIndex = (players[leaderIdx].tileIndex - 3).coerceAtLeast(0))
                        notes += "Pulled ${players[leaderIdx].name} back 3 tiles!"
                    }
                } else {
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 3, state.exactRollRequired, state.goalTile))
                    notes += "Boosted forward +3 tiles!"
                }
                "B25" -> {
                    val lucky = (choiceId == "left" && random.nextFloat() < 0.7f) || (choiceId == "right" && random.nextFloat() < 0.45f)
                    val delta = if (lucky) 4 else -2
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += if (lucky) "Tablet glowed emerald! +4 tiles!" else "Tablet cracked! -2 tiles."
                }
                // --- 12 Upgraded Red Hazard Risk-vs-Safe Dilemmas ---
                "R01" -> if (choiceId == "struggle") {
                    if (random.nextBoolean()) {
                        notes += "Pulled free safely!"
                    } else {
                        val delta = -4 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Sank deeper! $delta tiles."
                    }
                } else {
                    val delta = -2 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Waited for sturdy vines ($delta tiles)."
                }
                "R06" -> if (choiceId == "pocket") {
                    val g = scaleGoldForPlayer(p, 120 * doubleMult, site)
                    val reflected = combos.any { it.reflectCurseToLeader } || negatedByCombo
                    p = if (reflected) {
                        notes += "Pocketed +${g}G — curse deflected!"
                        p.copy(gold = p.gold + g)
                    } else {
                        notes += "Pocketed +${g}G, but gained Hexed (3T)!"
                        p.copy(gold = p.gold + g, statuses = addOrRefreshStatus(p.statuses, StatusType.HEXED, 3, skipNextTick = true))
                    }
                } else {
                    notes += "Left the Cursed Idol untouched. Safe!"
                }
                "R09" -> if (choiceId == "shoo") {
                    if (random.nextBoolean()) {
                        notes += "Scared the monkeys away! Kept everything!"
                    } else if (p.inventory.isNotEmpty()) {
                        val lost = p.inventory.first()
                        p = p.copy(inventory = p.inventory.drop(1))
                        notes += "Monkeys snatched ${lost.displayName}!"
                    } else {
                        p = p.copy(gold = (p.gold - 70).coerceAtLeast(0))
                        notes += "Monkeys raided 70G!"
                    }
                } else {
                    p = p.copy(gold = (p.gold - 45).coerceAtLeast(0))
                    notes += "Tossed 45G distraction — kept all gear!"
                }
                "R10" -> if (choiceId == "sprint") {
                    if (random.nextBoolean()) {
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                        notes += "Cleared the bridge! Leapt +2 tiles!"
                    } else {
                        val delta = -6 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Bridge snapped! Fell $delta tiles!"
                    }
                } else {
                    val delta = -2 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Careful detour ($delta tiles)."
                }
                "R12" -> if (choiceId == "leap") {
                    if (shieldBlocked || stealthDodged || random.nextBoolean()) {
                        notes += if (shieldBlocked || stealthDodged) "Evaded the spikes safely!" else "Leapt clean over the spiked pitfall!"
                    } else {
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0), gold = (p.gold - 40).coerceAtLeast(0))
                        notes += "Fell into the pit! -1 ♥ & -40G."
                    }
                } else {
                    p = p.copy(gold = (p.gold - 40).coerceAtLeast(0))
                    notes += "Climbed safely around (-40G)."
                }
                "R14" -> if (choiceId == "stand") {
                    if (shieldBlocked || stealthDodged || random.nextBoolean()) {
                        notes += if (shieldBlocked || stealthDodged) "Defended against the Jaguar!" else "Scared off the Jaguar!"
                    } else {
                        val delta = -3 - eclipsePenalty
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0), tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Jaguar pounced! -1 ♥ & $delta tiles."
                    }
                } else {
                    val delta = -3 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Sprinted clear! No ♥ lost ($delta tiles)."
                }
                "R15" -> if (choiceId == "salvage") {
                    if (random.nextBoolean()) {
                        notes += "Saved all your gear and gold!"
                    } else {
                        val lostName = p.inventory.firstOrNull()?.displayName
                        p = p.copy(
                            inventory = if (p.inventory.isNotEmpty()) p.inventory.drop(1) else p.inventory,
                            gold = (p.gold - 40).coerceAtLeast(0)
                        )
                        notes += if (lostName != null) "Lost $lostName & 40G!" else "Lost 40G in the rot!"
                    }
                } else {
                    p = p.copy(gold = (p.gold - 30).coerceAtLeast(0))
                    notes += "Patched pack with 30G — kept all gear!"
                }
                "R18" -> if (choiceId == "pay") {
                    if (p.gold >= 80) {
                        val newCharge = (p.tacticalCharges + 1).coerceAtMost(2)
                        p = p.copy(gold = p.gold - 80, tacticalCharges = newCharge)
                        notes += "Paid 80G toll! Safe passage & +1 Charge."
                    } else {
                        val delta = -4 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Not enough Gold (need 80G) — forced back $delta tiles!"
                    }
                } else {
                    if (shieldBlocked || stealthDodged) {
                        notes += "Slipped past the toll guardians unharmed!"
                    } else if (random.nextBoolean() && p.hearts > 1) {
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0))
                        notes += "Caught sneaking! Lost 1 ♥."
                    } else {
                        val delta = -4 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Caught sneaking! Retreated $delta tiles."
                    }
                }
                "R20" -> if (choiceId == "outrun") {
                    if (random.nextBoolean()) {
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 1, state.exactRollRequired, state.goalTile))
                        notes += "Outran the boulder! Dashed +1 tile!"
                    } else {
                        val delta = -5 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Clipped by the boulder! $delta tiles!"
                    }
                } else {
                    val delta = -2 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Ducked into alcove ($delta tiles)."
                }
                "R24" -> if (choiceId == "confront") {
                    if (p.hasItem(ItemType.TORCH)) {
                        p = p.copy(inventory = p.inventory - ItemType.TORCH)
                        notes += "Torch repelled Shadow Stalker! (Used up)"
                    } else if (shieldBlocked || stealthDodged || random.nextBoolean()) {
                        notes += "Drove the Shadow Stalker back safely!"
                    } else {
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0))
                        notes += "Shadow Stalker slashed you! -1 ♥."
                    }
                } else {
                    val delta = -3 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Backed away safely ($delta tiles)."
                }
                "R26" -> if (choiceId == "vault") {
                    if (shieldBlocked || stealthDodged || random.nextBoolean()) {
                        notes += "Vaulted clean over the obsidian spikes!"
                    } else {
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0), gold = (p.gold - 35).coerceAtLeast(0))
                        notes += "Caught by spikes! -1 ♥ & -35G."
                    }
                } else {
                    p = p.copy(gold = (p.gold - 40).coerceAtLeast(0))
                    notes += "Pried safely around (-40G)."
                }
                "R29" -> if (choiceId == "jump") {
                    if (random.nextBoolean()) {
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 2, state.exactRollRequired, state.goalTile))
                        notes += "Epic leap! Surged +2 tiles!"
                    } else {
                        val delta = -5 - eclipsePenalty
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                        notes += "Ridge crumbled! Plummeted $delta tiles!"
                    }
                } else {
                    val delta = -2 - eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Anchored safely ($delta tiles)."
                }
            }
        } else if (!blockedHazard) {
            when (event.effectType) {
                EventEffectType.MOVE_DELTA -> {
                    var delta = event.magnitude
                    if (delta < 0) delta -= eclipsePenalty
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += if (delta >= 0) "Moved +$delta tiles." else "Pushed back ${abs(delta)} tiles."
                    if (event.secondaryMagnitude > 0) {
                        if (event.id == "G19") {
                            val beforeCharges = p.tacticalCharges
                            p = p.copy(tacticalCharges = (p.tacticalCharges + 1).coerceAtMost(2))
                            notes += if (p.tacticalCharges > beforeCharges) "+1 Tactical Charge!" else "Charges already maxed (2/2)."
                        } else {
                            val g = scaleGoldForPlayer(p, event.secondaryMagnitude * doubleMult, site)
                            p = p.copy(gold = p.gold + g); notes += "+${g}G."
                        }
                    } else if (event.secondaryMagnitude < 0) {
                        p = p.copy(gold = (p.gold + event.secondaryMagnitude).coerceAtLeast(0))
                        notes += "Lost ${abs(event.secondaryMagnitude)}G."
                    }
                    if (event.id == "G24" || event.id == "G25") {
                        p = p.copy(statuses = p.statuses.filter { it.type.isBuff })
                        if (event.id == "G25") {
                            p = p.copy(hearts = (p.hearts + 1).coerceAtMost(p.maxHearts))
                            notes += "+1 Heart & debuffs cleared!"
                        } else {
                            notes += "Debuffs cleared!"
                        }
                    }
                    event.statusApplied?.let {
                        p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, event.statusTurns, skipNextTick = true))
                        notes += "Gained ${it.displayName}!"
                    }
                    event.weatherApplied?.let { weather = it; weatherRounds = 2; notes += "Weather: ${it.displayName}!" }
                }
                EventEffectType.GOLD_DELTA -> {
                    val amt = if (event.magnitude > 0) scaleGoldForPlayer(p, event.magnitude * doubleMult, site) else event.magnitude
                    p = p.copy(gold = (p.gold + amt).coerceAtLeast(0))
                    notes += if (amt >= 0) "+${amt}G." else "Lost ${abs(amt)}G."
                    if (event.secondaryMagnitude > 0) {
                        p = p.copy(hearts = (p.hearts + event.secondaryMagnitude).coerceAtMost(p.maxHearts))
                        notes += "+${event.secondaryMagnitude} Heart."
                    }
                    event.statusApplied?.let {
                        p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, event.statusTurns, skipNextTick = true))
                        notes += "${it.displayName}!"
                    }
                    event.weatherApplied?.let { weather = it; weatherRounds = 2; notes += "Weather: ${it.displayName}!" }
                }
                EventEffectType.HEART_DELTA -> {
                    if (event.magnitude < 0) {
                        val torchSafe = event.id == "R24" && p.hasItem(ItemType.TORCH)
                        if (torchSafe) {
                            p = p.copy(inventory = p.inventory - ItemType.TORCH)
                            notes += "Torch repelled Shadow Stalker! (Used up)"
                        } else {
                            p = p.copy(hearts = (p.hearts + event.magnitude).coerceAtLeast(0))
                            notes += "Lost ${abs(event.magnitude)} Heart."
                            if (event.goldDelta != 0) {
                                p = p.copy(gold = (p.gold + event.goldDelta).coerceAtLeast(0))
                                notes += if (event.goldDelta < 0) "Dropped ${abs(event.goldDelta)}G." else "+${event.goldDelta}G."
                            }
                            if (event.moveDelta != 0) {
                                val isAlone = aliveOtherIndices(players, pIdx).none { players[it].tileIndex == p.tileIndex }
                                if (event.id != "R14" || isAlone) {
                                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, event.moveDelta - eclipsePenalty, state.exactRollRequired, state.goalTile))
                                    notes += if (event.moveDelta < 0) "Pushed back ${abs(event.moveDelta)} tiles." else "+${event.moveDelta} tiles."
                                }
                            }
                            event.statusApplied?.let {
                                p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, event.statusTurns, skipNextTick = true))
                                notes += "${it.displayName}!"
                            }
                            event.weatherApplied?.let {
                                weather = it; weatherRounds = 2
                                notes += "Weather: ${it.displayName}!"
                            }
                        }
                    } else {
                        p = p.copy(
                            hearts = (p.hearts + event.magnitude).coerceAtMost(p.maxHearts),
                            statuses = p.statuses.filterNot { it.type == StatusType.POISONED }
                        )
                        notes += "+${event.magnitude} Heart & cured Poison."
                        event.statusApplied?.let {
                            p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, event.statusTurns, skipNextTick = true))
                            notes += "Gained ${it.displayName}!"
                        }
                    }
                }
                EventEffectType.ADD_ITEM -> {
                    event.itemReward?.let { item ->
                        if (p.inventory.size < 3) {
                            p = p.copy(inventory = p.inventory + item)
                            notes += "Acquired ${item.displayName}!"
                        } else {
                            val g = scaleGoldForPlayer(p, 50, site)
                            p = p.copy(gold = p.gold + g)
                            notes += "Bag full — sold ${item.displayName} for +${g}G."
                        }
                    }
                    if (event.magnitude > 0) {
                        val g = scaleGoldForPlayer(p, event.magnitude, site)
                        p = p.copy(gold = p.gold + g)
                        notes += "+${g}G."
                    }
                }
                EventEffectType.ADD_STATUS -> {
                    event.statusApplied?.let {
                        p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, event.statusTurns, skipNextTick = true))
                        notes += "Gained ${it.displayName}."
                    }
                }
                EventEffectType.REMOVE_ITEM -> {
                    if (p.inventory.isNotEmpty()) {
                        val dropped = p.inventory.first()
                        p = p.copy(inventory = p.inventory.drop(1))
                        notes += "Lost ${dropped.displayName}."
                    } else {
                        val loss = abs(event.magnitude)
                        p = p.copy(gold = (p.gold - loss).coerceAtLeast(0))
                        notes += "Lost ${loss}G."
                    }
                }
                EventEffectType.CLEAR_DEBUFFS -> {
                    val g = scaleGoldForPlayer(p, event.magnitude, site)
                    p = p.copy(gold = p.gold + g, statuses = p.statuses.filter { it.type.isBuff })
                    notes += "Debuffs cleared & +${g}G!"
                }
                EventEffectType.SET_WEATHER -> {
                    event.weatherApplied?.let {
                        weather = it; weatherRounds = event.magnitude.coerceAtLeast(2)
                        notes += "Global Weather → ${it.displayName}!"
                    }
                }
                EventEffectType.EXTRA_TURN -> {
                    extraTurn = true; notes += "Extra turn earned!"
                }
                EventEffectType.NEXT_GREEN -> {
                    val target = state.boardTiles.firstOrNull {
                        it.index > p.tileIndex && it.index <= p.tileIndex + event.magnitude && it.type == TileType.GREEN
                    }?.index ?: computeTargetTile(p.tileIndex, 3, state.exactRollRequired, state.goalTile)
                    p = p.copy(tileIndex = target)
                    notes += "Guided to Green Tile #$target!"
                }
                EventEffectType.PREV_RED -> {
                    val prev = state.boardTiles.lastOrNull {
                        it.index < p.tileIndex && it.index >= p.tileIndex - 8 && it.type == TileType.RED
                    }?.index ?: (p.tileIndex - 4).coerceAtLeast(0)
                    p = p.copy(tileIndex = prev.coerceAtLeast(0))
                    notes += "Hurled back to Tile #$prev!"
                }
                EventEffectType.STAMPEDE_KNOCK -> {
                    val origin = p.tileIndex
                    p = p.copy(tileIndex = computeTargetTile(origin, event.magnitude - eclipsePenalty, state.exactRollRequired, state.goalTile))
                    aliveOtherIndices(players, pIdx).filter { abs(players[it].tileIndex - origin) <= 3 }
                        .forEach { idx ->
                            players[idx] = players[idx].copy(tileIndex = (players[idx].tileIndex - 2).coerceAtLeast(0))
                        }
                    notes += "Stampede knocked you back & scattered rivals!"
                }
                EventEffectType.FLASH_FLOOD -> {
                    val origin = p.tileIndex
                    p = p.copy(tileIndex = computeTargetTile(origin, event.magnitude - eclipsePenalty, state.exactRollRequired, state.goalTile))
                    aliveOtherIndices(players, pIdx).filter { players[it].tileIndex < origin }
                        .forEach { idx ->
                            players[idx] = players[idx].copy(tileIndex = (players[idx].tileIndex - 1).coerceAtLeast(0))
                        }
                    notes += "Flash Flood swept explorers back!"
                }
                EventEffectType.QUAKE -> {
                    val origin = p.tileIndex
                    p = p.copy(tileIndex = computeTargetTile(origin, event.magnitude - eclipsePenalty, state.exactRollRequired, state.goalTile))
                    aliveOtherIndices(players, pIdx).filter { abs(players[it].tileIndex - origin) <= 3 }
                        .forEach { idx ->
                            players[idx] = players[idx].copy(tileIndex = (players[idx].tileIndex - 2).coerceAtLeast(0))
                        }
                    notes += "Quake shook everyone nearby!"
                }
                EventEffectType.TOLL_GATE -> {
                    if (p.gold >= 80) {
                        p = p.copy(gold = p.gold - 80); notes += "Paid 80G toll to pass."
                    } else {
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, -4, state.exactRollRequired, state.goalTile))
                        notes += "Couldn't pay toll — retreated 4 tiles."
                    }
                }
                EventEffectType.GLOBAL_SHIFT -> {
                    val dir = if (random.nextBoolean()) event.magnitude else -event.magnitude
                    aliveIndices(players).forEach { idx ->
                        val pl = if (idx == pIdx) p else players[idx]
                        val updated = pl.copy(tileIndex = computeTargetTile(pl.tileIndex, dir, state.exactRollRequired, state.goalTile))
                        if (idx == pIdx) p = updated else players[idx] = updated
                    }
                    notes += if (dir > 0) "All active explorers surged +$dir!" else "All active explorers slid $dir!"
                }
                EventEffectType.TELEPORT_RANDOM -> {
                    val delta = random.nextInt(event.secondaryMagnitude, event.magnitude + 1)
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += when {
                        delta > 0 -> "Portal jumped +$delta tiles!"
                        delta < 0 -> "Portal dropped $delta tiles!"
                        else -> "Portal shimmered — stayed on Tile #${p.tileIndex}."
                    }
                }
                EventEffectType.DUEL -> {
                    val rivalIdx = aliveOtherIndices(players, pIdx).minByOrNull { abs(players[it].tileIndex - p.tileIndex) }
                    if (rivalIdx != null) {
                        val winMove = event.magnitude.coerceAtLeast(1)
                        val loseMove = event.secondaryMagnitude.takeIf { it < 0 } ?: -2
                        val r1 = random.nextInt(1, 7); val r2 = random.nextInt(1, 7)
                        if (r1 >= r2) {
                            p = p.copy(tileIndex = computeTargetTile(p.tileIndex, winMove, state.exactRollRequired, state.goalTile))
                            players[rivalIdx] = players[rivalIdx].copy(tileIndex = computeTargetTile(players[rivalIdx].tileIndex, loseMove, state.exactRollRequired, state.goalTile))
                            notes += "Won duel ($r1 vs $r2)! You +$winMove, ${players[rivalIdx].name} $loseMove."
                        } else {
                            p = p.copy(tileIndex = computeTargetTile(p.tileIndex, loseMove, state.exactRollRequired, state.goalTile))
                            players[rivalIdx] = players[rivalIdx].copy(tileIndex = computeTargetTile(players[rivalIdx].tileIndex, winMove, state.exactRollRequired, state.goalTile))
                            notes += "Lost duel ($r1 vs $r2) to ${players[rivalIdx].name} ($loseMove / +$winMove)."
                        }
                    } else {
                        notes += "No rivals standing to duel!"
                    }
                }
                EventEffectType.MYSTERY_CHEST -> {
                    if (random.nextBoolean()) {
                        val g = scaleGoldForPlayer(p, event.magnitude.coerceAtLeast(150) * doubleMult, site)
                        val pool = ItemType.entries.filterNot { p.hasItem(it) }.ifEmpty { ItemType.entries }
                        val gear = pool.random(random)
                        p = if (p.inventory.size < 3) {
                            notes += "Treasure Chest! +${g}G & ${gear.displayName}!"
                            p.copy(gold = p.gold + g, inventory = p.inventory + gear)
                        } else {
                            val bonus = scaleGoldForPlayer(p, 50, site)
                            notes += "Treasure Chest! +${g + bonus}G (bag full)!"
                            p.copy(gold = p.gold + g + bonus)
                        }
                    } else {
                        p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0))
                        notes += "Mimic attack! -1 Heart."
                    }
                }
                EventEffectType.ECHO_DRUMS -> {
                    val roll = random.nextInt(1, 7)
                    val delta = if (roll % 2 == 0) roll else -roll
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, delta, state.exactRollRequired, state.goalTile))
                    notes += "Drums rolled $roll (${if (delta > 0) "+$delta" else "$delta"} tiles)."
                }
                EventEffectType.TRANSFER_DEBUFF -> {
                    val debuff = p.statuses.firstOrNull { !it.type.isBuff }
                    val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                    if (debuff != null && leaderIdx != null) {
                        p = p.copy(statuses = p.statuses - debuff)
                        players[leaderIdx] = players[leaderIdx].copy(statuses = addOrRefreshStatus(players[leaderIdx].statuses, debuff.type, 2))
                        notes += "Passed ${debuff.type.displayName} to ${players[leaderIdx].name}!"
                    } else {
                        val g = scaleGoldForPlayer(p, event.magnitude.coerceAtLeast(40), site)
                        p = p.copy(gold = p.gold + g); notes += "Clean slate! +${g}G."
                    }
                }
                EventEffectType.MIRAGE -> {
                    if (random.nextBoolean()) {
                        val target = state.boardTiles.firstOrNull { it.index > p.tileIndex && it.type == TileType.GREEN }?.index
                            ?: (p.tileIndex + 3).coerceAtMost(state.goalTile)
                        p = p.copy(tileIndex = target); notes += "Mirage boon! Jumped to #$target."
                    } else {
                        val target = state.boardTiles.lastOrNull { it.index < p.tileIndex && it.type == TileType.RED }?.index
                            ?: (p.tileIndex - 3).coerceAtLeast(0)
                        p = p.copy(tileIndex = target); notes += "Mirage fade! Slipped to #$target."
                    }
                }
                EventEffectType.TIME_WARP -> {
                    val g = scaleGoldForPlayer(p, event.secondaryMagnitude, site)
                    p = p.copy(tileIndex = computeTargetTile(p.tileIndex, event.magnitude, state.exactRollRequired, state.goalTile), gold = p.gold + g)
                    notes += "Time Warp! +${event.magnitude} tiles & +${g}G."
                }
                EventEffectType.CARAVAN_TAX -> {
                    val alive = aliveIndices(players)
                    val leaderIdx = alive.maxByOrNull { if (it == pIdx) p.tileIndex else players[it].tileIndex }
                    alive.forEach { idx ->
                        val pl = if (idx == pIdx) p else players[idx]
                        val updated = if (idx == leaderIdx) pl.copy(gold = (pl.gold - 40).coerceAtLeast(0)) else pl.copy(gold = pl.gold + 40)
                        if (idx == pIdx) p = updated else players[idx] = updated
                    }
                    notes += "Caravan paid everyone +40G except leader (-40G)."
                }
                EventEffectType.BRIDGE_TOLL -> {
                    var gained = 0
                    aliveOtherIndices(players, pIdx).filter { players[it].tileIndex < p.tileIndex }.forEach { idx ->
                        val take = minOf(players[idx].gold, 30)
                        players[idx] = players[idx].copy(gold = players[idx].gold - take)
                        gained += take
                    }
                    if (gained > 0) {
                        p = p.copy(gold = p.gold + gained); notes += "Collected ${gained}G in tolls!"
                    } else {
                        p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 4, state.exactRollRequired, state.goalTile))
                        notes += "Trailing explorer surged +4 tiles!"
                    }
                }
                EventEffectType.STAMPEDE_SHUFFLE -> {
                    val alive = aliveIndices(players)
                    if (alive.size >= 2) {
                        val sorted = alive.sortedBy { if (it == pIdx) p.tileIndex else players[it].tileIndex }
                        val positions = sorted.map { if (it == pIdx) p.tileIndex else players[it].tileIndex }
                        sorted.forEachIndexed { posIdx, playerSlot ->
                            val newTile = positions[(posIdx - 1 + positions.size) % positions.size]
                            if (playerSlot == pIdx) p = p.copy(tileIndex = newTile)
                            else players[playerSlot] = players[playerSlot].copy(tileIndex = newTile)
                        }
                        notes += "Stampede shuffled all active explorers' positions!"
                    }
                }
                EventEffectType.CHAOS_INVENTORY -> {
                    val alive = aliveIndices(players)
                    if (alive.size >= 2) {
                        val invs = alive.map { idx -> if (idx == pIdx) p.inventory else players[idx].inventory }
                        alive.forEachIndexed { posIdx, playerSlot ->
                            val rotated = invs[(posIdx - 1 + invs.size) % invs.size]
                            if (playerSlot == pIdx) p = p.copy(inventory = rotated)
                            else players[playerSlot] = players[playerSlot].copy(inventory = rotated)
                        }
                        notes += "Chaos Totem rotated all relics clockwise!"
                    }
                }
                EventEffectType.MYSTERY_POTION -> {
                    when (random.nextInt(4)) {
                        0 -> { p = p.copy(hearts = (p.hearts + 2).coerceAtMost(p.maxHearts)); notes += "Potion healed +2 Hearts!" }
                        1 -> { p = p.copy(tileIndex = computeTargetTile(p.tileIndex, 5, state.exactRollRequired, state.goalTile)); notes += "Potion zoomed +5 tiles!" }
                        2 -> { p = p.copy(statuses = addOrRefreshStatus(p.statuses, StatusType.POISONED, 2, skipNextTick = true)); notes += "Potion was toxic (Poisoned)!" }
                        else -> { p = p.copy(statuses = addOrRefreshStatus(p.statuses, StatusType.CONFUSED, 1, skipNextTick = true)); notes += "Potion spun your head (Confused)!" }
                    }
                }
                EventEffectType.SITE_PUNISHMENT -> {
                    if (event.id == "S_VC_R") p = p.copy(hearts = (p.hearts - 1).coerceAtLeast(0))
                    else p = p.copy(tileIndex = computeTargetTile(p.tileIndex, event.magnitude, state.exactRollRequired, state.goalTile))
                    p = p.copy(gold = (p.gold + event.secondaryMagnitude).coerceAtLeast(0))
                    event.statusApplied?.let { p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, 2, skipNextTick = true)) }
                    notes += "${site.sitePunishmentTitle}: ${event.description}"
                }
                EventEffectType.SITE_REWARD -> {
                    val g = scaleGoldForPlayer(p, event.secondaryMagnitude, site)
                    p = p.copy(
                        tileIndex = computeTargetTile(p.tileIndex, event.magnitude, state.exactRollRequired, state.goalTile),
                        gold = p.gold + g,
                        tacticalCharges = (p.tacticalCharges + 1).coerceAtMost(2)
                    )
                    if (event.id == "S_MS_G") {
                        p = p.copy(hearts = (p.hearts + 1).coerceAtMost(p.maxHearts), statuses = p.statuses.filter { it.type.isBuff })
                    }
                    event.statusApplied?.let { p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, 2, skipNextTick = true)) }
                    notes += "${site.siteRewardTitle}! +$g Gold & +${event.magnitude} tiles."
                }
                EventEffectType.SWAP_LEADER -> {
                    val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                    if (leaderIdx != null && players[leaderIdx].tileIndex > p.tileIndex) {
                        val leaderTile = players[leaderIdx].tileIndex
                        players[leaderIdx] = players[leaderIdx].copy(tileIndex = p.tileIndex)
                        p = p.copy(tileIndex = leaderTile)
                        notes += "Swapped spots with ${players[leaderIdx].name}!"
                    }
                }
                EventEffectType.CHOICE_ONLY -> Unit
            }
        }

        // Apply subtle site-specific modifiers on top of standard events (with visible notes!)
        if (!blockedHazard && event.color == TileType.RED) {
            if (site.id == ExpeditionSites.VOLCANIC_CAVERN.id) {
                p = p.copy(gold = (p.gold - 20).coerceAtLeast(0))
                notes += "(Magma -20G)"
            } else if (site.id == ExpeditionSites.SUNKEN_RUINS.id && ("WATER" in event.tags || "RUINS" in event.tags)) {
                p = p.copy(tileIndex = (p.tileIndex - 1).coerceAtLeast(0))
                notes += "(Undertow -1 tile)"
            } else if (site.id == ExpeditionSites.MYSTIC_SWAMP.id && "POISON" in event.tags) {
                p = p.copy(gold = (p.gold - 15).coerceAtLeast(0))
                notes += "(Miasma -15G)"
            }
        } else if (event.color == TileType.GREEN && site.id == ExpeditionSites.SUNKEN_RUINS.id) {
            p = p.copy(gold = p.gold + 20)
            notes += "(Ruins +20G)"
        }

        // Apply triggered Combo bonuses & single-use gear consumption
        combos.forEach { combo ->
            combo.consumeItem?.let { used ->
                if (p.hasItem(used)) {
                    p = p.copy(inventory = p.inventory - used)
                    notes += "(${used.displayName} used up)"
                }
            }
            if (combo.bonusTiles > 0) p = p.copy(tileIndex = computeTargetTile(p.tileIndex, combo.bonusTiles, state.exactRollRequired, state.goalTile))
            if (combo.bonusGold != 0) p = p.copy(gold = (p.gold + combo.bonusGold).coerceAtLeast(0))
            if (combo.bonusHearts > 0) p = p.copy(hearts = (p.hearts + combo.bonusHearts).coerceAtMost(p.maxHearts))
            if (combo.clearPoison) p = p.copy(statuses = p.statuses.filterNot { it.type == StatusType.POISONED })
            combo.addStatus?.let { p = p.copy(statuses = addOrRefreshStatus(p.statuses, it, 2, skipNextTick = true)) }
            combo.addItem?.let { item ->
                if (p.inventory.size < 3 && !p.hasItem(item)) p = p.copy(inventory = p.inventory + item)
            }
            if (combo.knockRivalBack > 0) {
                val rivalIdx = aliveOtherIndices(players, pIdx).minByOrNull { abs(players[it].tileIndex - p.tileIndex) }
                if (rivalIdx != null) {
                    players[rivalIdx] = players[rivalIdx].copy(tileIndex = (players[rivalIdx].tileIndex - combo.knockRivalBack).coerceAtLeast(0))
                }
            }
            if (combo.reflectCurseToLeader) {
                val leaderIdx = aliveOtherIndices(players, pIdx).maxByOrNull { players[it].tileIndex }
                if (leaderIdx != null) {
                    players[leaderIdx] = players[leaderIdx].copy(statuses = addOrRefreshStatus(players[leaderIdx].statuses, StatusType.HEXED, 2))
                }
            }
            if (site.id == ExpeditionSites.MYSTIC_SWAMP.id) {
                p = p.copy(gold = p.gold + 40)
                notes += "(Swamp Combo +40G)"
            }
        }

        // Temple Approach twist: countering a Red Hazard with Gear in the Temple zone awards +80G Relic Mastery!
        if (event.color == TileType.RED &&
            negatedByCombo &&
            state.templeAwakened &&
            p.tileIndex >= state.matchLength.templeThresholdTile
        ) {
            p = p.copy(gold = p.gold + 80)
            notes += "Temple Relic Mastery +80G!"
        }

        players[pIdx] = p
        val summary = if (notes.isEmpty()) event.description else notes.joinToString(" ")
        return Triple(
            state.copy(players = players, weather = weather, weatherRoundsLeft = weatherRounds),
            summary,
            extraTurn
        )
    }

    private fun markPlayerEliminated(state: GameState, playerIdx: Int, reason: String? = null): GameState {
        val players = state.players.toMutableList()
        val current = players[playerIdx]
        val droppedGold = current.gold
        players[playerIdx] = current.copy(
            hearts = 0,
            isEliminated = true,
            statuses = emptyList(),
            activeCooldown = 0,
            dashBonus = 0,
            preRollActionUsed = true
        )
        val remaining = players.filter { !it.isEliminated }
        val elimMsg = reason ?: if (remaining.size == 1) {
            "${current.name} is ELIMINATED! Lost all Hearts (${droppedGold}G left behind). ${remaining.first().name} is the last explorer standing!"
        } else {
            "${current.name} is ELIMINATED! Lost all Hearts and is out of the expedition."
        }
        return state.copy(
            players = players,
            pendingCard = null,
            eliminationMessage = elimMsg,
            turnPhase = TurnPhase.ELIMINATED_NOTICE,
            statusBanner = elimMsg,
            recentLog = (listOf("☠ $elimMsg") + state.recentLog).take(12),
            activeVfx = ActiveVfx(kind = VfxKind.HAZARD, message = "${current.name} ELIMINATED!", tileIndex = current.tileIndex, accentHex = 0xFFE04848),
            floatingPopups = listOf(FloatingPopup(tileIndex = current.tileIndex, text = "OUT!", colorHex = 0xFFFF5E5B)),
            shakeTriggerId = System.nanoTime()
        )
    }

    fun revivePlayer(state: GameState, playerIdx: Int): GameState {
        val current = state.players.getOrNull(playerIdx) ?: return state
        if (current.hasUsedRevive) return state
        if (!current.isEliminated && current.hearts > 0) return state
        val players = state.players.toMutableList()
        players[playerIdx] = current.copy(
            hearts = 1,
            isEliminated = false,
            hasUsedRevive = true,
            statuses = addOrRefreshStatus(current.statuses, StatusType.SHIELDED, 2),
            preRollActionUsed = false
        )
        val msg = "${current.name} used Emergency Revive! Restored to 1 Heart with a 2-turn Shield."
        return state.copy(
            players = players,
            pendingCard = null,
            eliminationMessage = null,
            turnPhase = TurnPhase.PRE_ROLL,
            statusBanner = msg,
            recentLog = (listOf("✦ $msg") + state.recentLog).take(12),
            activeVfx = ActiveVfx(
                kind = VfxKind.HEAL,
                message = "${current.name} REVIVED!",
                tileIndex = current.tileIndex,
                targetPlayerId = current.id,
                accentHex = 0xFF33C474
            ),
            floatingPopups = listOf(
                FloatingPopup(tileIndex = current.tileIndex, text = "REVIVED!", colorHex = 0xFF33C474)
            )
        )
    }

    private fun buildLastStandingVictory(state: GameState, players: List<PlayerState>): GameState {
        val site = ExpeditionSites.byId(state.siteId)
        val survivor = players.firstOrNull { !it.isEliminated }
            ?: players.maxWithOrNull(compareBy<PlayerState> { it.tileIndex }.thenBy { it.gold })
            ?: return state
        val bankGold = ((survivor.gold * 0.6f) + 120 * site.rewardMultiplier).toInt()
        return state.copy(
            players = players,
            pendingCard = null,
            eliminationMessage = null,
            turnPhase = TurnPhase.VICTORY,
            winnerId = survivor.id,
            victoryByLastStanding = true,
            matchGoldEarnedForBank = bankGold,
            statusBanner = "${survivor.name} wins as the last explorer standing!",
            recentLog = (listOf("🏆 ${survivor.name} won by survival! (+${bankGold}G banked)") + state.recentLog).take(12)
        )
    }

    fun finishTurn(state: GameState): GameState {
        val pending = state.pendingCard
        val players = state.players.toMutableList()
        val pIdx = state.activePlayerIndex
        val current = players[pIdx]
        val wasElimNotice = state.turnPhase == TurnPhase.ELIMINATED_NOTICE

        // Check Temple Victory after card bonuses pushed an alive player to goal tile
        if (!wasElimNotice && !current.isEliminated && current.tileIndex >= state.goalTile && current.hearts > 0) {
            val site = ExpeditionSites.byId(state.siteId)
            val bankGold = ((current.gold * 0.6f) + 120 * site.rewardMultiplier).toInt()
            return state.copy(
                pendingCard = null,
                turnPhase = TurnPhase.VICTORY,
                winnerId = current.id,
                victoryByLastStanding = false,
                matchGoldEarnedForBank = bankGold,
                statusBanner = "${current.name} reached the Temple Heart!",
                recentLog = (listOf("🏆 ${current.name} won the expedition! (+${bankGold}G banked)") + state.recentLog).take(12)
            )
        }

        // Permanent 0-Heart Elimination (shows notice once; continuing from notice advances turns!)
        if (!wasElimNotice && (current.hearts <= 0 || current.isEliminated)) {
            return markPlayerEliminated(state, pIdx)
        }

        // If only 1 (or 0) explorer remains alive after an elimination, declare Last Survivor Victory!
        if (players.count { !it.isEliminated } <= 1) {
            return buildLastStandingVictory(state, players)
        }

        // Helper: tick down statuses at the END of a player's turn (preserving freshly applied ones)
        fun tickEndOfTurnStatuses(statuses: List<StatusEffect>): List<StatusEffect> =
            statuses.mapNotNull { s ->
                if (s.skipNextTick) {
                    s.copy(skipNextTick = false)
                } else {
                    val left = s.turnsRemaining - 1
                    if (left > 0) s.copy(turnsRemaining = left) else null
                }
            }

        // Extra turn keeps active alive player
        if (!wasElimNotice && !current.isEliminated && pending?.grantsExtraTurn == true) {
            players[pIdx] = current.copy(
                statuses = tickEndOfTurnStatuses(current.statuses),
                preRollActionUsed = false,
                dashBonus = 0
            )
            return updateLeaderBounty(
                state.copy(
                    players = players,
                    pendingCard = null,
                    adRerollUsedThisTurn = false,
                    turnPhase = TurnPhase.PRE_ROLL,
                    revealedTiles = withMapmakerReveal(state.revealedTiles, players[pIdx], state.goalTile),
                    turnFlashSeqId = System.nanoTime(),
                    statusBanner = "${current.name} gets an EXTRA TURN!"
                )
            )
        }

        // Tick down the departing player's statuses (so 1-turn debuffs/buffs always last their full upcoming turn!)
        if (!wasElimNotice && !current.isEliminated) {
            players[pIdx] = current.copy(
                statuses = tickEndOfTurnStatuses(current.statuses),
                dashBonus = 0
            )
        }

        // Advance to next NON-ELIMINATED explorer, accurately detecting round wrap even if P0 is out
        var nextIdx = (pIdx + 1) % players.size
        var wrappedRound = nextIdx <= pIdx
        var guard = 0
        while (players[nextIdx].isEliminated && guard < players.size) {
            val prev = nextIdx
            nextIdx = (nextIdx + 1) % players.size
            if (nextIdx <= prev) wrappedRound = true
            guard++
        }

        // Safety fallback if everyone somehow ended up eliminated
        if (players[nextIdx].isEliminated) {
            return buildLastStandingVictory(state, players)
        }

        val newRound = if (wrappedRound) state.roundNumber + 1 else state.roundNumber
        var weather = state.weather
        var weatherLeft = state.weatherRoundsLeft
        if (wrappedRound && weatherLeft > 0) {
            weatherLeft -= 1
            if (weatherLeft == 0) weather = GlobalWeather.CLEAR
        }

        val obs = if (wrappedRound) {
            state.obstructions.mapNotNull {
                val r = it.turnsRemaining - 1
                if (r > 0) it.copy(turnsRemaining = r) else null
            }
        } else state.obstructions

        // Refresh tactical charges for ALL alive players every 4 rounds
        if (wrappedRound && newRound % 4 == 0) {
            aliveIndices(players).forEach { idx ->
                val pl = players[idx]
                players[idx] = pl.copy(tacticalCharges = (pl.tacticalCharges + 1).coerceAtMost(2))
            }
        }

        // Apply start-of-turn Poison drain & cooldown tick for the incoming explorer
        var nextPlayer = players[nextIdx]
        var poisonNote = ""
        if (nextPlayer.hasStatus(StatusType.POISONED) && nextPlayer.explorer != ExplorerType.JUNGLE_BOTANIST) {
            nextPlayer = nextPlayer.copy(gold = (nextPlayer.gold - 20).coerceAtLeast(0))
            poisonNote = " (Poison -20G)"
        }

        players[nextIdx] = nextPlayer.copy(
            activeCooldown = (nextPlayer.activeCooldown - 1).coerceAtLeast(0),
            dashBonus = 0,
            preRollActionUsed = false
        )

        val banner = if (players[nextIdx].isBot) {
            "${players[nextIdx].name}'s turn$poisonNote — thinking..."
        } else {
            "${players[nextIdx].name}'s turn$poisonNote — Tap ROLL DICE!"
        }

        return updateLeaderBounty(
            state.copy(
                players = players,
                obstructions = obs,
                roundNumber = newRound,
                activePlayerIndex = nextIdx,
                weather = weather,
                weatherRoundsLeft = weatherLeft,
                pendingCard = null,
                eliminationMessage = null,
                adRerollUsedThisTurn = false,
                turnPhase = TurnPhase.PRE_ROLL,
                revealedTiles = withMapmakerReveal(state.revealedTiles, players[nextIdx], state.goalTile),
                turnFlashSeqId = System.nanoTime(),
                statusBanner = banner
            )
        )
    }

    fun chooseAiChoice(event: TileEvent, player: PlayerState, state: GameState? = null): String {
        if (event.choices.isEmpty()) return ""
        val tactical = player.botDifficulty == BotDifficulty.TACTICAL
        return when (event.id) {
            // Campfire Bazaar choices
            "BAZAAR_GATE_25", "BAZAAR_GATE_50", "BAZAAR_GATE_75" -> when {
                player.gold >= 40 && (player.hearts <= 2 || player.hasStatus(StatusType.POISONED) || player.hasStatus(StatusType.HEXED)) -> "rest"
                tactical && player.gold >= 70 && player.inventory.size < 3 -> "smuggler"
                else -> "press_on"
            }
            // Jungle Clash choices
            "JUNGLE_CLASH" -> {
                val targetId = state?.pendingCard?.targetPlayerId
                val isBounty = targetId != null && targetId == state.bountyPlayerId
                when {
                    isBounty -> "duel"
                    tactical && (player.gold >= 40 || player.tileIndex > 20) -> "duel"
                    player.tacticalCharges == 0 -> "truce"
                    else -> if (tactical) "duel" else "truce"
                }
            }
            // Blue Wildcards
            "B01" -> if (player.tileIndex < 35 && tactical) "swap" else "gold"
            "B06" -> when {
                player.hearts <= 1 -> "heal" // never suicide-dash at 1 heart
                player.hearts >= 3 && tactical -> "dash"
                else -> "heal"
            }
            "B10" -> if (player.gold >= 70 && tactical) "steal" else "skip"
            "B12" -> if (tactical) "risk" else "safe"
            "B13" -> if (tactical) "rain" else "sun"
            "B16" -> if ((player.inventory.isNotEmpty() || player.gold >= 50) && tactical) "extra" else "pass"
            "B17" -> if (player.hasItem(ItemType.AMULET) || (tactical && player.hearts >= 3)) "curse" else "walk"
            "B22" -> "emerald"
            "B23" -> if (tactical && player.tileIndex < 80) "pull" else "push"
            "B25" -> "left" // Jade Tablet has 70% favorable odds
            // 12 Upgraded Red Hazard Dilemmas
            "R01" -> if (tactical) "struggle" else "brace"
            "R06" -> if (player.hasItem(ItemType.AMULET) || (tactical && player.gold < 120)) "pocket" else "leave"
            "R09" -> if (player.gold >= 45 && player.inventory.isNotEmpty()) "bribe" else "shoo"
            "R10" -> if (tactical) "sprint" else "detour"
            "R12" -> if (player.hearts <= 1 && player.gold >= 40) "climb" else if (tactical) "leap" else "climb"
            "R14" -> if (player.hearts <= 1) "flee" else if (tactical) "stand" else "flee"
            "R15" -> if (player.gold >= 30 && player.inventory.isNotEmpty()) "dump" else "salvage"
            "R18" -> if (player.gold >= 80 && (player.hearts <= 1 || player.tacticalCharges == 0)) "pay" else "sneak"
            "R20" -> if (tactical) "outrun" else "duck"
            "R24" -> if (player.hasItem(ItemType.TORCH)) "confront" else if (player.hearts <= 1) "retreat" else if (tactical) "confront" else "retreat"
            "R26" -> if (player.hearts <= 1 && player.gold >= 40) "pry" else if (tactical) "vault" else "pry"
            "R29" -> if (tactical) "jump" else "anchor"
            else -> event.choices.first().id
        }
    }

    fun findSmartTrapTile(state: GameState, actor: PlayerState): Int {
        val rivalAhead = state.players
            .filter { it.id != actor.id && !it.isEliminated && it.tileIndex < state.goalTile - 2 }
            .maxByOrNull { it.tileIndex }
        val base = (if (rivalAhead != null) rivalAhead.tileIndex + 3 else actor.tileIndex + 5)
            .coerceIn(2, state.goalTile - 2)
        val occupied = state.traps.map { it.tileIndex }.toSet() + state.obstructions.map { it.tileIndex }.toSet()
        if (base !in occupied) return base
        // Pick the closest clear tile near the leader instead of overwriting an existing trap
        for (offset in 1..10) {
            val forward = base + offset
            if (forward in 2..(state.goalTile - 2) && forward !in occupied) return forward
            val back = base - offset
            if (back in 2..(state.goalTile - 2) && back !in occupied) return back
        }
        return base
    }

    fun decideAiPreRollAction(state: GameState, bot: PlayerState): Triple<TacticalActionType, Int?, Int?>? {
        if (bot.isEliminated || bot.preRollActionUsed) return null
        val hasCharge = bot.tacticalCharges > 0
        if (!hasCharge && bot.gold < TacticalActionType.SET_TRAP.goldCost) return null
        if (bot.botDifficulty == BotDifficulty.EASY && Random.nextFloat() < 0.65f) return null
        if (Random.nextFloat() < 0.40f) return null

        val leader = state.players
            .filter { it.id != bot.id && !it.isEliminated }
            .maxByOrNull { it.tileIndex }
            ?: return null

        val canBackstab = hasCharge || bot.gold >= TacticalActionType.BACKSTAB.goldCost
        val canObstruct = hasCharge || bot.gold >= TacticalActionType.OBSTRUCT.goldCost
        return when {
            canBackstab && leader.tileIndex > bot.tileIndex + 4 && Random.nextBoolean() ->
                Triple(TacticalActionType.BACKSTAB, leader.id, null)
            Random.nextFloat() < 0.6f ->
                Triple(TacticalActionType.SET_TRAP, null, findSmartTrapTile(state, bot))
            canObstruct ->
                Triple(TacticalActionType.OBSTRUCT, leader.id, (leader.tileIndex + 2).coerceIn(1, state.goalTile - 2))
            else -> null
        }
    }

    private fun addOrRefreshStatus(
        current: List<StatusEffect>,
        type: StatusType,
        turns: Int,
        skipNextTick: Boolean = false
    ): List<StatusEffect> {
        val filtered = current.filterNot { it.type == type }
        return filtered + StatusEffect(type, turns.coerceAtLeast(1), skipNextTick = skipNextTick)
    }
}
