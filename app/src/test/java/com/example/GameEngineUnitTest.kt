package com.example

import com.example.ads.AdMobManager
import com.example.audio.SynthesizedAudioEngine
import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.MatchLength
import com.example.domain.model.PlayerState
import com.example.domain.model.StatusEffect
import com.example.domain.model.StatusType
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TileType
import com.example.domain.model.TrapType
import com.example.domain.model.TurnPhase
import com.example.engine.BoardGenerator
import com.example.engine.ComboResolver
import com.example.engine.GameEngine
import com.example.engine.TileEventRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineUnitTest {

    @Test
    fun registryContainsAll99StandardEventsPlusSiteExclusives() {
        assertEquals(33, TileEventRegistry.RED_EVENTS.size)
        assertEquals(33, TileEventRegistry.GREEN_EVENTS.size)
        assertEquals(33, TileEventRegistry.BLUE_EVENTS.size)
        assertEquals(99, TileEventRegistry.ALL_STANDARD_EVENTS.size)
        assertEquals(8, TileEventRegistry.SITE_EXCLUSIVE_EVENTS.size)
    }

    @Test
    fun verticalBoardHas101NodesUniqueCardsAndNoTripleRedClustering() {
        ExpeditionSites.ALL.forEach { site ->
            val tiles = BoardGenerator.generateBoard(site, seed = 1234L)
            assertEquals(101, tiles.size)
            assertEquals(TileType.START, tiles.first().type)
            assertEquals(TileType.TEMPLE, tiles.last().type)
            val middleEventIds = tiles.subList(1, tiles.size - 1).map { it.assignedEventId }
            assertEquals("Expected 99 unique tile events on ${site.name}", 99, middleEventIds.toSet().size)
            for (i in 2 until tiles.size - 1) {
                val tripleRed = tiles[i].type == TileType.RED &&
                    tiles[i - 1].type == TileType.RED &&
                    tiles[i - 2].type == TileType.RED
                assertFalse("Triple Red found on ${site.name} at $i", tripleRed)
            }
            // Verify constant arc-length spacing leaves generous room with zero overlaps (~1:1.55 portrait aspect)
            for (i in 1 until tiles.size) {
                val dx = tiles[i].normX - tiles[i - 1].normX
                val dy = (tiles[i].normY - tiles[i - 1].normY) * 1.55f
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                assertTrue("Tile $i too close to ${i - 1} (dist=$dist)", dist >= 0.14f)
            }
        }
    }

    @Test
    fun diceRollRespectsBoundsAndExactBounce() {
        val player = PlayerState(id = 0, name = "Scout", explorer = ExplorerType.SAFARI_SCOUT)
        val rng = Random(42)
        repeat(100) {
            val roll = GameEngine.calculateRoll(player, rng)
            assertTrue(roll.die1 in 1..6)
            assertTrue(roll.die2 in 1..6)
            assertTrue(roll.totalMove in 2..13)
        }
        assertEquals(97, GameEngine.computeTargetTile(98, 5, exactRollRequired = true))
        assertEquals(100, GameEngine.computeTargetTile(98, 5, exactRollRequired = false))
    }

    @Test
    fun comboResolverTriggersCoreSynergies() {
        val vineEvent = TileEventRegistry.RED_EVENTS.first { it.id == "R03" }
        val machetePlayer = PlayerState(
            id = 0,
            name = "Hero",
            explorer = ExplorerType.SAFARI_SCOUT,
            inventory = listOf(ItemType.MACHETE)
        )
        val vineCombos = ComboResolver.evaluate(machetePlayer, vineEvent, GlobalWeather.CLEAR)
        assertTrue(vineCombos.any { it.name == "Vine Cleaver!" && it.negatePenalty && it.bonusTiles == 2 })

        val poisonEvent = TileEventRegistry.RED_EVENTS.first { it.id == "R02" }
        val antidotePlayer = machetePlayer.copy(inventory = listOf(ItemType.ANTIDOTE))
        val poisonCombos = ComboResolver.evaluate(antidotePlayer, poisonEvent, GlobalWeather.CLEAR)
        assertTrue(poisonCombos.any { it.name == "Venom Immunity!" && it.clearPoison })

        val blueEvent = TileEventRegistry.BLUE_EVENTS.first { it.id == "B01" }
        val mysticPlayer = PlayerState(id = 1, name = "Mystic", explorer = ExplorerType.MYSTIC_GUIDE)
        val mysticCombos = ComboResolver.evaluate(mysticPlayer, blueEvent, GlobalWeather.CLEAR)
        assertTrue(mysticCombos.any { it.name == "Spirit Resonance!" && it.bonusGold == 25 })

        val twinPlayer = machetePlayer.copy(statuses = listOf(StatusEffect(StatusType.TWIN_PATHS, 2)))
        val twinCombos = ComboResolver.evaluate(twinPlayer, vineEvent, GlobalWeather.CLEAR)
        assertTrue(twinCombos.any { it.name == "Inverted Chaos!" && it.bonusTiles == 4 })
    }

    @Test
    fun tacticalActionsAndTrapTriggerWorkProperly() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false),
            LobbySeatConfig(2, "Bot", ExplorerType.MAPMAKER, true, BotDifficulty.EASY)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 7L)

        // Set a Snare trap on tile 5 by P1 using free tactical charge
        val (trappedState, trapMsg) = GameEngine.applyPreRollTacticalAction(
            state = state,
            action = TacticalActionType.SET_TRAP,
            targetTileIndex = 5,
            trapType = TrapType.SNARE_TRAP,
            useCharge = true
        )
        assertTrue(trapMsg.contains("Snare Trap"))
        assertEquals(1, trappedState.traps.size)
        assertTrue(trappedState.players[0].preRollActionUsed)

        // P2 steps on tile 5 and triggers the trap
        val (afterTrap, snapMsg) = GameEngine.checkTrapAndObstructionAt(trappedState, playerIdx = 1, tileIndex = 5)
        assertNotNull(snapMsg)
        assertTrue(afterTrap.traps.isEmpty())
        assertEquals(2, afterTrap.players[1].tileIndex)
        assertEquals(1, afterTrap.players[0].stats.trapsSprung)

        // Test Help action gives target shield and goodwill gold
        state = state.copy(players = state.players.map { it.copy(preRollActionUsed = false, tacticalCharges = 1) })
        val (helped, _) = GameEngine.applyPreRollTacticalAction(
            state = state,
            action = TacticalActionType.HELP,
            targetPlayerId = 1,
            useCharge = true
        )
        assertTrue(helped.players[1].hasStatus(StatusType.SHIELDED))
        assertEquals(1, helped.players[0].stats.rivalsHelped)
        assertEquals(115, helped.players[0].gold)
    }

    @Test
    fun activeAbilitiesMutateStateAndSetCooldown() {
        val seats = listOf(
            LobbySeatConfig(0, "Scout", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Bot", ExplorerType.RELIC_HUNTER, true),
            LobbySeatConfig(2, "Bot2", ExplorerType.MAPMAKER, true)
        )
        val state = GameEngine.createNewMatch(seats, ExpeditionSites.VOLCANIC_CAVERN.id, false, seed = 9L)
        val (afterAbility, msg) = GameEngine.activateCharacterAbility(state)
        assertTrue(msg.contains("Trail Dash"))
        assertEquals(3, afterAbility.players[0].dashBonus)
        assertEquals(ExplorerType.SAFARI_SCOUT.activeCooldownTurns, afterAbility.players[0].activeCooldown)
    }

    @Test
    fun ludoTurnsSkipPassDeviceAndSupportTwoToSixPlayers() {
        val twoPlayers = listOf(
            LobbySeatConfig(0, "Alex", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Maya", ExplorerType.JUNGLE_BOTANIST, false)
        )
        val state2 = GameEngine.createNewMatch(twoPlayers, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 11L)
        assertEquals(2, state2.players.size)
        assertEquals(TurnPhase.PRE_ROLL, state2.turnPhase)
        val nextTurn = GameEngine.finishTurn(state2)
        assertEquals(1, nextTurn.activePlayerIndex)
        assertEquals(TurnPhase.PRE_ROLL, nextTurn.turnPhase)

        val sixPlayers = ExplorerType.entries.mapIndexed { idx, explorer ->
            LobbySeatConfig(idx, "P${idx + 1}", explorer, isBot = idx >= 4, botDifficulty = BotDifficulty.TACTICAL)
        }
        val state6 = GameEngine.createNewMatch(sixPlayers, ExpeditionSites.MYSTIC_SWAMP.id, true, seed = 22L)
        assertEquals(6, state6.players.size)
        assertEquals(TurnPhase.PRE_ROLL, state6.turnPhase)
        val wrapped = GameEngine.finishTurn(state6.copy(activePlayerIndex = 5))
        assertEquals(0, wrapped.activePlayerIndex)
        assertEquals(TurnPhase.PRE_ROLL, wrapped.turnPhase)
        assertEquals(2, wrapped.roundNumber)
    }

    @Test
    fun rerollPendingCardWorksOncePerTurnAndResetsOnFinishTurn() {
        val seats = listOf(
            LobbySeatConfig(0, "Alex", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Maya", ExplorerType.JUNGLE_BOTANIST, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 99L)
        val redTile = base.boardTiles.first { it.type == TileType.RED }
        val landed = GameEngine.resolveTileLanding(
            base.copy(players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = redTile.index) else p }),
            random = Random(3)
        )
        assertNotNull(landed.pendingCard)
        val rerolled = GameEngine.rerollPendingCard(landed, random = Random(7))
        assertTrue(rerolled.adRerollUsedThisTurn)
        assertTrue(rerolled.pendingCard?.event?.color != TileType.RED)

        // Calling a second time on the same turn is a no-op
        val secondAttempt = GameEngine.rerollPendingCard(rerolled, random = Random(11))
        assertEquals(rerolled.pendingCard?.event?.id, secondAttempt.pendingCard?.event?.id)

        val nextTurn = GameEngine.finishTurn(rerolled)
        assertFalse(nextTurn.adRerollUsedThisTurn)
    }

    @Test
    fun permanentEliminationSkipsTurnsWrapsRoundsAndAwardsLastSurvivor() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false),
            LobbySeatConfig(2, "Bot", ExplorerType.MAPMAKER, true)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 42L)
        // Drop P1 to 0 hearts -> finishTurn shows ELIMINATED_NOTICE once and marks P1 permanently out
        state = state.copy(players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(hearts = 0) else p })
        val notice = GameEngine.finishTurn(state)
        assertEquals(TurnPhase.ELIMINATED_NOTICE, notice.turnPhase)
        assertTrue(notice.players[0].isEliminated)
        assertEquals(0, notice.players[0].hearts)

        // Continuing from ELIMINATED_NOTICE advances to P2
        val p2Turn = GameEngine.finishTurn(notice)
        assertEquals(TurnPhase.PRE_ROLL, p2Turn.turnPhase)
        assertEquals(1, p2Turn.activePlayerIndex)

        // P2 -> Bot (index 2)
        val botTurn = GameEngine.finishTurn(p2Turn)
        assertEquals(2, botTurn.activePlayerIndex)
        assertEquals(1, botTurn.roundNumber)

        // Bot (index 2) -> skips eliminated P1 (index 0) and wraps cleanly to P2 (index 1) incrementing roundNumber!
        val wrappedToP2 = GameEngine.finishTurn(botTurn)
        assertEquals(1, wrappedToP2.activePlayerIndex)
        assertEquals(2, wrappedToP2.roundNumber)

        // Tactical charges refresh for ALL alive players on round 4 (even though P0 is eliminated)
        val round3End = wrappedToP2.copy(
            roundNumber = 3,
            activePlayerIndex = 2,
            players = wrappedToP2.players.map { it.copy(tacticalCharges = 0) }
        )
        val round4Start = GameEngine.finishTurn(round3End)
        assertEquals(4, round4Start.roundNumber)
        assertEquals(0, round4Start.players[0].tacticalCharges) // eliminated stays 0
        assertEquals(1, round4Start.players[1].tacticalCharges)
        assertEquals(1, round4Start.players[2].tacticalCharges)

        // Eliminating P2 leaves only Bot alive -> ELIMINATED_NOTICE -> Last Explorer Standing Victory!
        val p2DeadNotice = GameEngine.finishTurn(
            round4Start.copy(players = round4Start.players.mapIndexed { idx, p -> if (idx == 1) p.copy(hearts = 0) else p })
        )
        assertEquals(TurnPhase.ELIMINATED_NOTICE, p2DeadNotice.turnPhase)
        val victory = GameEngine.finishTurn(p2DeadNotice)
        assertEquals(TurnPhase.VICTORY, victory.turnPhase)
        assertTrue(victory.victoryByLastStanding)
        assertEquals(2, victory.winnerId)
    }

    @Test
    fun midHopFatalDartTrapPreventsVictoryAndEliminatesPlayer() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 55L)
        val lowHpState = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hearts = 0, tileIndex = BoardGenerator.TOTAL_TILES) else p
            }
        )
        val resolved = GameEngine.resolveTileLanding(lowHpState)
        assertEquals(TurnPhase.ELIMINATED_NOTICE, resolved.turnPhase)
        assertTrue(resolved.players[0].isEliminated)
    }

    @Test
    fun rerollPendingCardRollsBackHazardPenalty() {
        val seats = listOf(
            LobbySeatConfig(0, "Alex", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Maya", ExplorerType.JUNGLE_BOTANIST, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 77L)
        val viperEvent = TileEventRegistry.RED_EVENTS.first { it.id == "R02" }
        val patchedTiles = base.boardTiles.map {
            if (it.index == 4) it.copy(type = TileType.RED, assignedEventId = viperEvent.id) else it
        }
        val positioned = base.copy(
            boardTiles = patchedTiles,
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 4, hearts = 3) else p }
        )
        val afterRed = GameEngine.resolveTileLanding(positioned, random = Random(1))
        assertEquals(2, afterRed.players[0].hearts) // took -1 Heart from Viper
        assertTrue(afterRed.players[0].hasStatus(StatusType.POISONED))

        val rerolled = (1..100).asSequence()
            .map { GameEngine.rerollPendingCard(afterRed, random = Random(it)) }
            .first { it.pendingCard?.event?.color == TileType.GREEN }
        assertTrue(rerolled.players[0].hearts >= 3) // rolled back -1 Heart penalty!
        assertFalse(rerolled.players[0].hasStatus(StatusType.POISONED))
    }

    @Test
    fun moveDeltaStatusHeartDeltaWeatherAndAmuletChoiceWork() {
        val seats = listOf(
            LobbySeatConfig(0, "Hero", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Rival", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 33L)

        // G33 Golden Compass Echo applies Swift +2 on MOVE_DELTA
        val g33 = TileEventRegistry.GREEN_EVENTS.first { it.id == "G33" }
        val g33State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 5) it.copy(type = TileType.GREEN, assignedEventId = g33.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 5) else p }
        )
        val afterG33 = GameEngine.resolveTileLanding(g33State)
        assertTrue(afterG33.players[0].hasStatus(StatusType.SWIFT))
        assertEquals(8, afterG33.players[0].tileIndex)

        // R33 Idol of Despair triggers ECLIPSE weather on HEART_DELTA
        val r33 = TileEventRegistry.RED_EVENTS.first { it.id == "R33" }
        val r33State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 6) it.copy(type = TileType.RED, assignedEventId = r33.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 6) else p }
        )
        val afterR33 = GameEngine.resolveTileLanding(r33State)
        assertEquals(GlobalWeather.ECLIPSE, afterR33.weather)

        // B17 Cursed Treasure with Amulet reflects Hexed to leader without hexing self
        val b17 = TileEventRegistry.BLUE_EVENTS.first { it.id == "B17" }
        val b17State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 7) it.copy(type = TileType.BLUE, assignedEventId = b17.id) else it },
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 7, inventory = listOf(ItemType.AMULET))
                else p.copy(tileIndex = 20)
            }
        )
        val pendingB17 = GameEngine.resolveTileLanding(b17State)
        val resolvedB17 = GameEngine.resolveChoiceCard(pendingB17, "curse")
        assertFalse(resolvedB17.players[0].hasStatus(StatusType.HEXED))
        assertTrue(resolvedB17.players[1].hasStatus(StatusType.HEXED))

        // Compass True North combo triggers on SHORTCUT tile
        val g03 = TileEventRegistry.GREEN_EVENTS.first { it.id == "G03" }
        val compassPlayer = PlayerState(0, "Nav", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.COMPASS))
        assertTrue(ComboResolver.evaluate(compassPlayer, g03, GlobalWeather.CLEAR).any { it.name == "True North!" })
    }

    @Test
    fun aiChoiceAvoidsLowHeartSuicideAndUnaffordableSteal() {
        val b06 = TileEventRegistry.BLUE_EVENTS.first { it.id == "B06" }
        val lowHpBot = PlayerState(0, "Bot", ExplorerType.SAFARI_SCOUT, isBot = true, botDifficulty = BotDifficulty.TACTICAL, hearts = 1, gold = 0)
        assertEquals("heal", GameEngine.chooseAiChoice(b06, lowHpBot))

        val b10 = TileEventRegistry.BLUE_EVENTS.first { it.id == "B10" }
        val brokeBot = lowHpBot.copy(hearts = 3, gold = 20)
        assertEquals("skip", GameEngine.chooseAiChoice(b10, brokeBot))
    }

    @Test
    fun oneTurnStatusesSurviveToPlayersUpcomingRollAndExpireAfterwards() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 101L)
        val vines = TileEventRegistry.RED_EVENTS.first { it.id == "R03" } // ROOTED (1 turn)
        val patched = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 3) it.copy(type = TileType.RED, assignedEventId = vines.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 3) else p }
        )
        val afterVines = GameEngine.resolveTileLanding(patched)
        assertTrue(afterVines.players[0].hasStatus(StatusType.ROOTED))

        // End P1 turn -> ROOTED must stay active with turnsRemaining == 1 for P1's next roll!
        val p2Turn = GameEngine.finishTurn(afterVines)
        assertTrue(p2Turn.players[0].hasStatus(StatusType.ROOTED))
        assertEquals(1, p2Turn.players[0].statuses.first { it.type == StatusType.ROOTED }.turnsRemaining)

        // End P2 turn -> P1 starts turn 2 STILL ROOTED so roll skips movement!
        val p1Turn2 = GameEngine.finishTurn(p2Turn)
        assertTrue(p1Turn2.players[0].hasStatus(StatusType.ROOTED))
        assertEquals(0, GameEngine.calculateRoll(p1Turn2.players[0]).totalMove)

        // End P1 turn 2 -> ROOTED expires cleanly!
        val p2Turn2 = GameEngine.finishTurn(p1Turn2)
        assertFalse(p2Turn2.players[0].hasStatus(StatusType.ROOTED))
    }

    @Test
    fun phantomDiceDisplaysMatchingPairAndSmartTrapAvoidsOccupiedTile() {
        val phantomPlayer = PlayerState(
            id = 0,
            name = "Mystic",
            explorer = ExplorerType.MYSTIC_GUIDE,
            statuses = listOf(StatusEffect(StatusType.PHANTOM_DICE, 1))
        )
        val rng = Random(123)
        repeat(40) {
            val roll = GameEngine.calculateRoll(phantomPlayer, rng)
            if (roll.totalMove == 6) {
                assertEquals("Matching Phantom Dice should show the matched pair", roll.die1, roll.die2)
            }
        }

        val seats = listOf(
            LobbySeatConfig(0, "Bot", ExplorerType.MAPMAKER, true),
            LobbySeatConfig(1, "Lead", ExplorerType.SAFARI_SCOUT, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 8L)
        assertTrue(base.statusBanner.contains("thinking"))

        val withLead = base.copy(
            players = base.players.mapIndexed { idx, p -> if (idx == 1) p.copy(tileIndex = 10) else p }
        )
        val (trapped, _) = GameEngine.applyPreRollTacticalAction(
            state = withLead,
            action = TacticalActionType.SET_TRAP,
            targetTileIndex = 13,
            trapType = TrapType.SNARE_TRAP
        )
        val nextTrapTile = GameEngine.findSmartTrapTile(trapped, trapped.players[0])
        assertTrue("Smart trap should avoid occupied tile 13", nextTrapTile != 13)
    }

    @Test
    fun mysteryTilesStartHiddenAndRevealPermanentlyOnLanding() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val initial = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 21L)
        assertEquals(setOf(0, BoardGenerator.TOTAL_TILES), initial.revealedTiles)
        assertTrue(initial.isTileRevealed(0))
        assertTrue(initial.isTileRevealed(100))
        assertFalse(initial.isTileRevealed(7))
        assertFalse(initial.isTileRevealed(55))

        // Move P1 to tile 7 and resolve landing
        val onTile7 = initial.copy(
            players = initial.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 7) else p }
        )
        val resolved = GameEngine.resolveTileLanding(onTile7, Random(3))
        assertTrue("Tile 7 must be revealed after landing", resolved.isTileRevealed(7))
        assertFalse("Unvisited tile 8 must stay hidden", resolved.isTileRevealed(8))

        // Finish turn — tile 7 stays permanently revealed!
        val afterTurn = GameEngine.finishTurn(resolved)
        assertTrue("Tile 7 must remain permanently revealed after turn ends", afterTurn.isTileRevealed(7))
    }

    @Test
    fun tabletopSplitBalancesTwoToSixPlayers() {
        val explorers = ExplorerType.entries
        val expectedSplits = mapOf(
            2 to (1 to 1),
            3 to (1 to 2),
            4 to (2 to 2),
            5 to (2 to 3),
            6 to (3 to 3)
        )
        expectedSplits.forEach { (count, expected) ->
            val players = (0 until count).map { i ->
                PlayerState(id = i, name = "P${i + 1}", explorer = explorers[i % explorers.size])
            }
            val (top, bottom) = GameEngine.splitTabletopPlayers(players)
            assertEquals("Top count mismatch for $count players", expected.first, top.size)
            assertEquals("Bottom count mismatch for $count players", expected.second, bottom.size)
            assertEquals("P1 should sit upright on bottom edge", 0, bottom.first().id)
            assertEquals(count, (top + bottom).map { it.id }.toSet().size)
        }
    }

    @Test
    fun revivePlayerRestoresOneHeartAndShieldOncePerMatch() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 64L)
        state = state.copy(players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(hearts = 0) else p })
        val eliminated = GameEngine.finishTurn(state)
        assertEquals(TurnPhase.ELIMINATED_NOTICE, eliminated.turnPhase)
        assertTrue(eliminated.players[0].isEliminated)

        val revived = GameEngine.revivePlayer(eliminated, 0)
        assertEquals(TurnPhase.PRE_ROLL, revived.turnPhase)
        assertFalse(revived.players[0].isEliminated)
        assertEquals(1, revived.players[0].hearts)
        assertTrue(revived.players[0].hasStatus(StatusType.SHIELDED))
        assertTrue(revived.players[0].hasUsedRevive)

        // Second revive attempt for the same player must be ignored
        val knockedOutAgain = revived.copy(
            players = revived.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hearts = 0, isEliminated = true) else p
            },
            turnPhase = TurnPhase.ELIMINATED_NOTICE
        )
        val secondAttempt = GameEngine.revivePlayer(knockedOutAgain, 0)
        assertTrue(secondAttempt.players[0].isEliminated)
        assertEquals(0, secondAttempt.players[0].hearts)
    }

    @Test
    fun interstitialCooldownEnforcesFiveMinutes() {
        assertEquals(300_000L, AdMobManager.INTERSTITIAL_COOLDOWN_MS)
        assertTrue(AdMobManager.isCooldownElapsed(lastShownAtMs = 0L, nowMs = 1_000L))
        assertFalse(AdMobManager.isCooldownElapsed(lastShownAtMs = 100_000L, nowMs = 399_999L))
        assertTrue(AdMobManager.isCooldownElapsed(lastShownAtMs = 100_000L, nowMs = 400_000L))
    }

    @Test
    fun directRawAudioMapsCoverAllBundledTracks() {
        assertEquals(23, SynthesizedAudioEngine.RAW_SFX_MAP.size)
        SynthesizedAudioEngine.RAW_SFX_MAP.forEach { (key, resId) ->
            assertTrue("Expected valid R.raw id for sfx $key", resId != 0)
        }
        val bgmIds = mutableSetOf<Int>()
        listOf("emerald_canopy", "sunken_ruins", "volcanic_cavern", "mystic_swamp").forEach { site ->
            val calm = SynthesizedAudioEngine.resolveBgmResId(site, intense = false)
            val intense = SynthesizedAudioEngine.resolveBgmResId(site, intense = true)
            assertNotNull(calm)
            assertNotNull(intense)
            assertTrue("Expected calm and intense BGM to differ for $site", calm != intense)
            bgmIds.add(calm!!)
            bgmIds.add(intense!!)
        }
        val menu = SynthesizedAudioEngine.resolveBgmResId("menu", intense = false)
        assertNotNull(menu)
        bgmIds.add(menu!!)
        assertEquals(9, bgmIds.size)
    }

    @Test
    fun sprint50BoardHas51NodesGateAt25AndScalesBountyAt8Lead() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val state = GameEngine.createNewMatch(
            seats = seats,
            siteId = ExpeditionSites.EMERALD_CANOPY.id,
            exactRollRequired = false,
            seed = 77L,
            matchLength = MatchLength.SPRINT_50
        )
        assertEquals(50, state.goalTile)
        assertEquals(51, state.boardTiles.size)
        assertEquals(TileType.START, state.boardTiles.first().type)
        assertEquals(TileType.TEMPLE, state.boardTiles.last().type)
        assertEquals(listOf(25), state.matchLength.gateTiles)
        assertEquals(8, state.matchLength.bountyLeadThreshold)
        assertTrue(state.isTileRevealed(50))

        // 7-tile lead in Sprint does not trigger Bounty
        val lead7 = state.copy(
            players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 12) else p.copy(tileIndex = 5) }
        )
        assertNull(GameEngine.updateLeaderBounty(lead7).bountyPlayerId)

        // 8-tile lead in Sprint DOES trigger Bounty
        val lead8 = state.copy(
            players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 13) else p.copy(tileIndex = 5) }
        )
        assertEquals(0, GameEngine.updateLeaderBounty(lead8).bountyPlayerId)
    }

    @Test
    fun milestoneGateAwardsFirstCrossBonusOnce() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val initial = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 15L)
        val startGoldP0 = initial.players[0].gold
        val startGoldP1 = initial.players[1].gold

        // First explorer crosses gate #25 -> claims +60G
        val (afterP0, msgP0) = GameEngine.checkMilestoneGateCrossing(initial, playerIdx = 0, newTileIndex = 26)
        assertNotNull(msgP0)
        assertEquals(startGoldP0 + GameEngine.GATE_BONUS_GOLD, afterP0.players[0].gold)
        assertTrue(25 in afterP0.claimedGates)

        // Second explorer crosses gate #25 -> no duplicate bonus
        val (afterP1, msgP1) = GameEngine.checkMilestoneGateCrossing(afterP0, playerIdx = 1, newTileIndex = 27)
        assertNull(msgP1)
        assertEquals(startGoldP1, afterP1.players[1].gold)
    }

    @Test
    fun leaderBountyTransfersOnBackstabAndClears() {
        val seats = listOf(
            LobbySeatConfig(0, "Hunter", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Leader", ExplorerType.RELIC_HUNTER, false)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 29L)
        state = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 1) p.copy(tileIndex = 20, gold = 120) else p.copy(tileIndex = 6, gold = 100)
            },
            activePlayerIndex = 0
        )
        state = GameEngine.updateLeaderBounty(state)
        assertEquals(1, state.bountyPlayerId)

        val (afterBackstab, msg) = GameEngine.applyPreRollTacticalAction(
            state = state,
            action = TacticalActionType.BACKSTAB,
            targetPlayerId = 1,
            useCharge = true
        )
        assertTrue(msg.contains("BOUNTY CLAIMED"))
        assertNull(afterBackstab.bountyPlayerId)
        assertEquals(100 + 45 + GameEngine.BOUNTY_GOLD, afterBackstab.players[0].gold)
        assertEquals(120 - 45, afterBackstab.players[1].gold)
    }

    @Test
    fun diceRollBreakdownIncludesModifiers() {
        val swiftPlayer = PlayerState(
            id = 0,
            name = "Runner",
            explorer = ExplorerType.SAFARI_SCOUT,
            statuses = listOf(StatusEffect(StatusType.SWIFT, 2)),
            dashBonus = 3
        )
        val outcome = GameEngine.calculateRoll(swiftPlayer, Random(42))
        assertEquals(outcome.die1 + outcome.die2 + 2 + 3 + (if (outcome.wasDoubles) 1 else 0), outcome.totalMove)
        assertTrue("Expected formula in breakdown: ${outcome.breakdown}", outcome.breakdown.contains("${outcome.die1} + ${outcome.die2} = ${outcome.totalMove}"))
        assertTrue("Expected +2 Swift in breakdown: ${outcome.breakdown}", outcome.breakdown.contains("+2 Swift"))
        assertTrue("Expected +3 Dash in breakdown: ${outcome.breakdown}", outcome.breakdown.contains("+3 Dash"))

        val rootedPlayer = swiftPlayer.copy(statuses = listOf(StatusEffect(StatusType.ROOTED, 1)))
        val rooted = GameEngine.calculateRoll(rootedPlayer, Random(1))
        assertEquals(0, rooted.totalMove)
        assertEquals("ROOTED (0)", rooted.breakdown)
    }

    @Test
    fun campGatesArePlacedAt25_50_75AndGrantEmeraldCanopyBonus() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val full = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 12L)
        assertEquals(TileType.CAMP, full.boardTiles[25].type)
        assertEquals(TileType.CAMP, full.boardTiles[50].type)
        assertEquals(TileType.CAMP, full.boardTiles[75].type)

        val onCamp25 = full.copy(
            players = full.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 25, tacticalCharges = 0, gold = 100) else p }
        )
        val landed = GameEngine.resolveTileLanding(onCamp25)
        assertEquals(130, landed.players[0].gold) // +30G Emerald Canopy camp crate
        assertEquals(1, landed.players[0].tacticalCharges) // +1 Charge bonus

        val sprint = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 12L, matchLength = MatchLength.SPRINT_50)
        assertEquals(TileType.CAMP, sprint.boardTiles[25].type)
        assertEquals(TileType.TEMPLE, sprint.boardTiles[50].type)
    }

    @Test
    fun defensiveGearIsConsumedAfterOneTriggeredSave() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 88L)
        val vines = TileEventRegistry.RED_EVENTS.first { it.id == "R03" } // PLANT red
        val macheteState = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 4) it.copy(type = TileType.RED, assignedEventId = vines.id) else it },
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 4, inventory = listOf(ItemType.MACHETE)) else p
            }
        )
        val afterVine = GameEngine.resolveTileLanding(macheteState)
        assertFalse("Machete must be consumed after Vine Cleaver triggers", afterVine.players[0].hasItem(ItemType.MACHETE))
        assertEquals(6, afterVine.players[0].tileIndex) // +2 tiles from Vine Cleaver

        // Verify all 5 defensive combos declare consumeItem
        assertEquals(ItemType.MACHETE, ComboResolver.evaluate(PlayerState(0, "A", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.MACHETE)), vines, GlobalWeather.CLEAR).first { it.name == "Vine Cleaver!" }.consumeItem)
        assertEquals(ItemType.ANTIDOTE, ComboResolver.evaluate(PlayerState(0, "A", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.ANTIDOTE)), TileEventRegistry.RED_EVENTS.first { it.id == "R02" }, GlobalWeather.CLEAR).first { it.name == "Venom Immunity!" }.consumeItem)
        assertEquals(ItemType.TORCH, ComboResolver.evaluate(PlayerState(0, "A", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.TORCH)), TileEventRegistry.RED_EVENTS.first { it.id == "R14" }, GlobalWeather.CLEAR).first { it.name == "Fire Repellent!" }.consumeItem)
        assertEquals(ItemType.ROPE, ComboResolver.evaluate(PlayerState(0, "A", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.ROPE)), TileEventRegistry.RED_EVENTS.first { it.id == "R01" }, GlobalWeather.CLEAR).first { it.name == "Master Climber!" }.consumeItem)
        assertEquals(ItemType.AMULET, ComboResolver.evaluate(PlayerState(0, "A", ExplorerType.SAFARI_SCOUT, inventory = listOf(ItemType.AMULET)), TileEventRegistry.RED_EVENTS.first { it.id == "R06" }, GlobalWeather.CLEAR).first { it.name == "Hex Reflection!" }.consumeItem)

        // R24 Shadow Stalker consumes Torch on save
        val stalker = TileEventRegistry.RED_EVENTS.first { it.id == "R24" }
        val r24State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 6) it.copy(type = TileType.RED, assignedEventId = stalker.id) else it },
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 6, hearts = 3, inventory = listOf(ItemType.TORCH)) else p
            }
        )
        val afterR24 = GameEngine.resolveTileLanding(r24State)
        assertEquals(3, afterR24.players[0].hearts)
        assertFalse(afterR24.players[0].hasItem(ItemType.TORCH))
    }

    @Test
    fun phantomDiceStacksWithSwiftDashCappedAndConfused() {
        val buffedPhantom = PlayerState(
            id = 0,
            name = "Scout",
            explorer = ExplorerType.SAFARI_SCOUT,
            statuses = listOf(
                StatusEffect(StatusType.PHANTOM_DICE, 1),
                StatusEffect(StatusType.SWIFT, 2)
            ),
            dashBonus = 3
        )
        val rng = Random(7)
        repeat(40) {
            val roll = GameEngine.calculateRoll(buffedPhantom, rng)
            val expectedBase = if (roll.wasDoubles) 6 else -2
            assertEquals("Phantom Dice should stack +2 Swift and +3 Dash", expectedBase + 5, roll.totalMove)
            assertTrue(roll.breakdown.contains("+2 Swift"))
            assertTrue(roll.breakdown.contains("+3 Dash"))
        }

        val cappedPhantom = PlayerState(
            id = 0,
            name = "Capped",
            explorer = ExplorerType.SAFARI_SCOUT,
            statuses = listOf(
                StatusEffect(StatusType.PHANTOM_DICE, 1),
                StatusEffect(StatusType.CAPPED_FOUR, 1),
                StatusEffect(StatusType.CONFUSED, 1)
            )
        )
        repeat(20) {
            val roll = GameEngine.calculateRoll(cappedPhantom, Random(it))
            if (roll.wasDoubles) {
                assertEquals(-4, roll.totalMove) // +6 capped to 4, then Confused flips to -4
            } else {
                assertEquals(-2, roll.totalMove) // -2 miss stays -2 when Confused
            }
        }
    }

    @Test
    fun botanistDoesNotTriggerHerbalistsBrewOnAntidoteHerbs() {
        val botanist = PlayerState(0, "Flora", ExplorerType.JUNGLE_BOTANIST, inventory = emptyList())
        val g05 = TileEventRegistry.GREEN_EVENTS.first { it.id == "G05" }
        val combos = ComboResolver.evaluate(botanist, g05, GlobalWeather.CLEAR)
        assertFalse("Herbalist's Brew must not collide with G05 Antidote Herbs", combos.any { it.name == "Herbalist's Brew!" })

        val g02 = TileEventRegistry.GREEN_EVENTS.first { it.id == "G02" }
        val g02Combos = ComboResolver.evaluate(botanist, g02, GlobalWeather.CLEAR)
        assertTrue("Herbalist's Brew should still trigger on Healing Spring", g02Combos.any { it.name == "Herbalist's Brew!" })
    }

    @Test
    fun poisonedGreedDeducts25GoldAndHelpSummaryAdvertisesHeal() {
        assertTrue(TacticalActionType.HELP.summary.contains("+1 Heart"))

        val fortuneEvent = TileEventRegistry.GREEN_EVENTS.first { it.id == "G04" } // +100G FORTUNE
        val poisonedPlayer = PlayerState(
            id = 0,
            name = "Greedy",
            explorer = ExplorerType.SAFARI_SCOUT,
            gold = 100,
            statuses = listOf(StatusEffect(StatusType.POISONED, 2))
        )
        val combo = ComboResolver.evaluate(poisonedPlayer, fortuneEvent, GlobalWeather.CLEAR)
            .first { it.name == "Poisoned Greed!" }
        assertEquals(-25, combo.bonusGold)

        val seats = listOf(
            LobbySeatConfig(0, "Greedy", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 4L)
        val state = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 5) it.copy(type = TileType.GREEN, assignedEventId = fortuneEvent.id) else it },
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 5, gold = 100, statuses = listOf(StatusEffect(StatusType.POISONED, 2))) else p
            }
        )
        val resolved = GameEngine.resolveTileLanding(state)
        assertFalse(resolved.players[0].hasStatus(StatusType.POISONED))
        assertEquals(175, resolved.players[0].gold) // 100 + 100 - 25
    }

    @Test
    fun heartDeltaUsesExplicitGoldAndMoveDeltasAndR14ChecksAlone() {
        val r07 = TileEventRegistry.RED_EVENTS.first { it.id == "R07" }
        val r12 = TileEventRegistry.RED_EVENTS.first { it.id == "R12" }
        val r14 = TileEventRegistry.RED_EVENTS.first { it.id == "R14" }
        val r26 = TileEventRegistry.RED_EVENTS.first { it.id == "R26" }
        assertEquals(-2, r07.moveDelta)
        assertEquals(0, r07.goldDelta)
        assertEquals(-40, r12.goldDelta)
        assertEquals(0, r12.moveDelta)
        assertEquals(-3, r14.moveDelta)
        assertEquals(-35, r26.goldDelta)

        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val base = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 10L)
        // R12 is now a 2-choice dilemma: landing enters CHOICE_PENDING, "climb" pays 40G safely keeping Hearts
        val r12State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 10) it.copy(type = TileType.RED, assignedEventId = r12.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 10, gold = 90, hearts = 3) else p }
        )
        val pendingR12 = GameEngine.resolveTileLanding(r12State)
        assertEquals(TurnPhase.CHOICE_PENDING, pendingR12.turnPhase)
        val afterClimb = GameEngine.resolveChoiceCard(pendingR12, "climb")
        assertEquals(3, afterClimb.players[0].hearts)
        assertEquals(50, afterClimb.players[0].gold)
        assertEquals(10, afterClimb.players[0].tileIndex)

        // R14 is now a 2-choice dilemma: "flee" avoids Heart loss and retreats 3 tiles
        val r14State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 10) it.copy(type = TileType.RED, assignedEventId = r14.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 10, hearts = 3) else p.copy(tileIndex = 2) }
        )
        val pendingR14 = GameEngine.resolveTileLanding(r14State)
        assertEquals(TurnPhase.CHOICE_PENDING, pendingR14.turnPhase)
        val afterFlee = GameEngine.resolveChoiceCard(pendingR14, "flee")
        assertEquals(3, afterFlee.players[0].hearts)
        assertEquals(7, afterFlee.players[0].tileIndex)

        // R07 remains auto-resolving HEART_DELTA with -2 moveDelta
        val r07State = base.copy(
            boardTiles = base.boardTiles.map { if (it.index == 10) it.copy(type = TileType.RED, assignedEventId = r07.id) else it },
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 10, hearts = 3) else p.copy(tileIndex = 2) }
        )
        val afterR07 = GameEngine.resolveTileLanding(r07State, random = Random(1))
        assertEquals(2, afterR07.players[0].hearts)
        assertEquals(8, afterR07.players[0].tileIndex)
    }

    @Test
    fun mapmakerAutoRevealsThreeTilesAheadOnStartAndTurnHandoff() {
        val seats = listOf(
            LobbySeatConfig(0, "Carto", ExplorerType.MAPMAKER, false),
            LobbySeatConfig(1, "Rival", ExplorerType.SAFARI_SCOUT, false)
        )
        val start = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 9L)
        assertTrue(start.isTileRevealed(1))
        assertTrue(start.isTileRevealed(2))
        assertTrue(start.isTileRevealed(3))
        assertFalse(start.isTileRevealed(4))

        val moved = start.copy(
            activePlayerIndex = 1,
            players = start.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 10) else p }
        )
        val handedBack = GameEngine.finishTurn(moved)
        assertEquals(0, handedBack.activePlayerIndex)
        assertTrue(handedBack.isTileRevealed(11))
        assertTrue(handedBack.isTileRevealed(12))
        assertTrue(handedBack.isTileRevealed(13))
        assertFalse(handedBack.isTileRevealed(14))
    }

    @Test
    fun siteExclusiveCardsAppearInBothSprint50AndFull100() {
        ExpeditionSites.ALL.forEach { site ->
            val expectedIds = TileEventRegistry.SITE_EXCLUSIVE_EVENTS
                .filter { it.siteExclusiveId == site.id }
                .map { it.id }
                .toSet()

            // Verify across several seeds on both Sprint 50 and Full 100
            listOf(1L, 7L, 42L, 99L).forEach { seed ->
                val sprintIds = BoardGenerator.generateBoard(site, seed = seed, goalTile = BoardGenerator.SPRINT_TILES)
                    .map { it.assignedEventId }
                    .toSet()
                val fullIds = BoardGenerator.generateBoard(site, seed = seed, goalTile = BoardGenerator.TOTAL_TILES)
                    .map { it.assignedEventId }
                    .toSet()
                assertTrue("Sprint 50 missing site exclusives for ${site.id} (seed=$seed)", sprintIds.containsAll(expectedIds))
                assertTrue("Full 100 missing site exclusives for ${site.id} (seed=$seed)", fullIds.containsAll(expectedIds))
            }
        }
    }

    @Test
    fun phantomDiceMissWithConfusedPreservesMinusTwoPenalty() {
        val confusedPhantom = PlayerState(
            id = 0,
            name = "Lost",
            explorer = ExplorerType.SAFARI_SCOUT,
            statuses = listOf(
                StatusEffect(StatusType.PHANTOM_DICE, 1),
                StatusEffect(StatusType.CONFUSED, 1)
            )
        )
        var sawMiss = false
        var sawMatch = false
        repeat(40) {
            val roll = GameEngine.calculateRoll(confusedPhantom, Random(it + 1))
            if (roll.wasDoubles) {
                sawMatch = true
                assertEquals("Matched Phantom +6 flips to -6 when Confused", -6, roll.totalMove)
            } else {
                sawMiss = true
                assertEquals("Missed Phantom -2 must stay -2 (not -1) when Confused", -2, roll.totalMove)
            }
        }
        assertTrue(sawMiss && sawMatch)
    }

    @Test
    fun milestoneGateCrossingClaimsAllSkippedGatesAtOnce() {
        val seats = listOf(
            LobbySeatConfig(0, "Warper", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        val initial = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 25L)
        val startGold = initial.players[0].gold
        val (afterWarp, msg) = GameEngine.checkMilestoneGateCrossing(initial, playerIdx = 0, newTileIndex = 55)
        assertNotNull(msg)
        assertTrue(25 in afterWarp.claimedGates)
        assertTrue(50 in afterWarp.claimedGates)
        assertFalse(75 in afterWarp.claimedGates)
        assertEquals(startGold + GameEngine.GATE_BONUS_GOLD * 2, afterWarp.players[0].gold)
        assertEquals(2, afterWarp.floatingPopups.size)
    }

    @Test
    fun campfireBazaarTriggersPerPlayerAndResolvesAllThreeChoices() {
        val seats = listOf(
            LobbySeatConfig(0, "P1", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 31L)
        state = GameEngine.recordBazaarGateCrossing(state, 0, 25)
        assertEquals(25, state.pendingBazaarGate)
        // Repeat crossing for same player does not re-queue
        val again = GameEngine.recordBazaarGateCrossing(state.copy(pendingBazaarGate = null), 0, 25)
        assertNull(again.pendingBazaarGate)
        // Second player still gets their own Bazaar visit at gate #25
        val p2Queued = GameEngine.recordBazaarGateCrossing(again, 1, 25)
        assertEquals(25, p2Queued.pendingBazaarGate)

        // Test Rest & Mend (40G -> +1 heart & cleanse Poison/Hex)
        val damaged = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 25, gold = 120, hearts = 2, statuses = listOf(StatusEffect(StatusType.POISONED, 2), StatusEffect(StatusType.HEXED, 2)))
                else p
            }
        )
        val bazaar = GameEngine.buildCampfireBazaarState(damaged, 25)
        assertEquals(TurnPhase.CHOICE_PENDING, bazaar.turnPhase)
        val afterRest = GameEngine.resolveChoiceCard(bazaar, "rest")
        assertEquals(80, afterRest.players[0].gold)
        assertEquals(3, afterRest.players[0].hearts)
        assertFalse(afterRest.players[0].hasStatus(StatusType.POISONED))
        assertFalse(afterRest.players[0].hasStatus(StatusType.HEXED))

        // Test Smuggler with full bag grants Swift +2
        val fullBag = damaged.copy(
            players = damaged.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(inventory = listOf(ItemType.MACHETE, ItemType.ROPE, ItemType.TORCH))
                else p
            }
        )
        val afterSmuggler = GameEngine.resolveChoiceCard(GameEngine.buildCampfireBazaarState(fullBag, 25), "smuggler")
        assertEquals(50, afterSmuggler.players[0].gold)
        assertTrue(afterSmuggler.players[0].hasStatus(StatusType.SWIFT))

        // Test Press On (free +2 tiles)
        val afterPress = GameEngine.resolveChoiceCard(GameEngine.buildCampfireBazaarState(damaged, 25), "press_on")
        assertEquals(27, afterPress.players[0].tileIndex)
        assertEquals(120, afterPress.players[0].gold)
    }

    @Test
    fun controlledStepDoublesChoiceAndBotTrapAvoidance() {
        val seats = listOf(
            LobbySeatConfig(0, "Bot", ExplorerType.SAFARI_SCOUT, true, BotDifficulty.TACTICAL),
            LobbySeatConfig(1, "P2", ExplorerType.RELIC_HUNTER, false)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 41L)
        state = state.copy(
            players = state.players.mapIndexed { idx, p -> if (idx == 0) p.copy(tileIndex = 10) else p },
            traps = listOf(com.example.domain.model.PlacedTrap(tileIndex = 18, ownerId = 1, ownerName = "P2", ownerColorHex = 0xFFFFD66B, type = TrapType.SNARE_TRAP))
        )
        val outcome = com.example.engine.DiceRollOutcome(4, 4, 8, true, "", "4 + 4 = 8")
        val choice = GameEngine.buildDoublesChoice(state, 0, outcome)
        assertEquals(18, choice.fullTile)
        assertEquals(14, choice.halfTile)
        assertEquals("Trap!", choice.fullBadge)
        // Tactical bot should dodge the trap on #18 by picking Controlled Step (#14)
        assertFalse(GameEngine.chooseBotDoublesMove(state, state.players[0], choice))
    }

    @Test
    fun jungleClashTargetsBountyHolderAndResolvesDuelAndTruce() {
        val seats = listOf(
            LobbySeatConfig(0, "Challenger", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "RichRival", ExplorerType.RELIC_HUNTER, false),
            LobbySeatConfig(2, "BountyLeader", ExplorerType.MAPMAKER, false)
        )
        val state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 51L).copy(
            bountyPlayerId = 2,
            players = listOf(
                PlayerState(0, "Challenger", ExplorerType.SAFARI_SCOUT, tileIndex = 30, gold = 100, tacticalCharges = 0),
                PlayerState(1, "RichRival", ExplorerType.RELIC_HUNTER, tileIndex = 30, gold = 400),
                PlayerState(2, "BountyLeader", ExplorerType.MAPMAKER, tileIndex = 30, gold = 150)
            )
        )
        // Must auto-target Bounty holder even though RichRival has more gold
        val target = GameEngine.findClashTarget(state, 0, 30)
        assertNotNull(target)
        assertEquals(2, target?.id)

        // Gates and Start tile never trigger Clash
        assertNull(GameEngine.findClashTarget(state.copy(players = state.players.map { it.copy(tileIndex = 25) }), 0, 25))
        assertNull(GameEngine.findClashTarget(state.copy(players = state.players.map { it.copy(tileIndex = 0) }), 0, 0))

        // Truce grants +20G and +1 Charge to both
        val clashState = GameEngine.buildJungleClashState(state, target!!)
        val afterTruce = GameEngine.resolveChoiceCard(clashState, "truce")
        assertEquals(120, afterTruce.players[0].gold)
        assertEquals(170, afterTruce.players[2].gold)
        assertEquals(1, afterTruce.players[0].tacticalCharges)

        // Duel resolves cleanly with knockback -2 and gold transfer (+75G bounty if challenger wins)
        val afterDuel = GameEngine.resolveChoiceCard(clashState, "duel", random = Random(2))
        val p0Moved = afterDuel.players[0].tileIndex == 28
        val p2Moved = afterDuel.players[2].tileIndex == 28
        assertTrue("Exactly one duelist should be knocked back 2 tiles", p0Moved xor p2Moved)
    }

    @Test
    fun allTwelveHazardDilemmasResolveAndTempleAwakensWorks() {
        val dilemmaIds = listOf("R01", "R06", "R09", "R10", "R12", "R14", "R15", "R18", "R20", "R24", "R26", "R29")
        dilemmaIds.forEach { id ->
            val ev = TileEventRegistry.byId(id)
            assertNotNull("Missing event $id", ev)
            assertEquals("Expected 2 choices on $id", 2, ev!!.choices.size)
        }

        // Temple threshold checks
        assertEquals(82, MatchLength.FULL_100.templeThresholdTile)
        assertEquals(41, MatchLength.SPRINT_50.templeThresholdTile)

        val seats = listOf(
            LobbySeatConfig(0, "Leader", ExplorerType.SAFARI_SCOUT, false),
            LobbySeatConfig(1, "Trailer", ExplorerType.RELIC_HUNTER, false)
        )
        var state = GameEngine.createNewMatch(seats, ExpeditionSites.EMERALD_CANOPY.id, false, seed = 61L).copy(
            players = listOf(
                PlayerState(0, "Leader", ExplorerType.SAFARI_SCOUT, tileIndex = 83, gold = 100, tacticalCharges = 0, inventory = listOf(ItemType.ROPE)),
                PlayerState(1, "Trailer", ExplorerType.RELIC_HUNTER, tileIndex = 60, gold = 100, tacticalCharges = 0)
            )
        )
        val (awakened, msg) = GameEngine.checkTempleAwakens(state, 0, 83)
        assertNotNull(msg)
        assertTrue(awakened.templeAwakened)
        assertEquals(0, awakened.players[0].tacticalCharges)
        assertEquals(1, awakened.players[1].tacticalCharges)

        // Second crossing never re-triggers
        val (_, secondMsg) = GameEngine.checkTempleAwakens(awakened, 0, 88)
        assertNull(secondMsg)

        // Verify Temple Surge +2 on 10+ roll when awakened
        val highRoller = PlayerState(0, "Sprinter", ExplorerType.MAPMAKER)
        var sawSurge = false
        repeat(80) {
            val roll = GameEngine.calculateRoll(highRoller, Random(it + 1), templeAwakened = true)
            if (roll.die1 + roll.die2 >= 10) {
                sawSurge = true
                assertEquals(roll.die1 + roll.die2 + 2, roll.totalMove)
            }
        }
        assertTrue("Expected at least one 10+ roll with Temple Surge", sawSurge)

        // Verify R01 Quicksand with Rope inside awakened Temple zone auto-counters + awards +80G Relic Mastery!
        val r01Tile = awakened.boardTiles.first { it.assignedEventId == "R01" }.index
        val beforeMastery = awakened.copy(
            boardTiles = awakened.boardTiles.map { t ->
                if (t.index == 85) t.copy(type = TileType.RED, assignedEventId = "R01") else t
            },
            players = awakened.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tileIndex = 85, gold = 100, inventory = listOf(ItemType.ROPE)) else p
            }
        )
        val masteryResult = GameEngine.resolveTileLanding(beforeMastery, random = Random(1))
        assertTrue("Expected combo counter on R01 with Rope (r01Tile=$r01Tile)", masteryResult.pendingCard?.combos?.any { it.negatePenalty } == true)
        assertEquals(TurnPhase.RESOLVING_CARD, masteryResult.turnPhase)
        assertTrue("Expected +80G Relic Mastery bonus", masteryResult.players[0].gold >= 180)
        assertTrue(masteryResult.pendingCard?.resolvedSummary?.contains("Relic Mastery +80G") == true)
    }
}

