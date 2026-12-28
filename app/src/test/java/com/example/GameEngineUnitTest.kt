package com.example

import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GlobalWeather
import com.example.domain.model.ItemType
import com.example.domain.model.LobbySeatConfig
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
}
