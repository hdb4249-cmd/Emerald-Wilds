package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SynthesizedAudioEngine
import com.example.data.local.EmeraldDatabase
import com.example.data.local.MatchRecordEntity
import com.example.data.repository.ProgressRepository
import com.example.data.repository.UserProgress
import com.example.domain.model.AppScreen
import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GameState
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TrapType
import com.example.domain.model.TurnPhase
import com.example.engine.BoardGenerator
import com.example.engine.GameEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

data class MainUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val selectedSiteId: String = ExpeditionSites.EMERALD_CANOPY.id,
    val seats: List<LobbySeatConfig> = defaultSeats(),
    val exactRollRequired: Boolean = false,
    val gameState: GameState = GameState(),
    val isDiceRolling: Boolean = false,
    val hoppingPlayerId: Int? = null,
    val hopBounceFraction: Float = 0f,
    val showTacticsSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showHowToPlayDialog: Boolean = false,
    val showMatchLogDialog: Boolean = false,
    val showPauseMenu: Boolean = false,
    val toastMessage: String? = null
) {
    val activeSeats: List<LobbySeatConfig> get() = seats
    val playerCount: Int get() = seats.size
}

private fun defaultSeats(): List<LobbySeatConfig> {
    val explorers = ExplorerType.entries
    return listOf(
        LobbySeatConfig(0, "P1", explorers[0], isBot = false, botDifficulty = BotDifficulty.TACTICAL),
        LobbySeatConfig(1, "P2", explorers[1], isBot = false, botDifficulty = BotDifficulty.TACTICAL),
        LobbySeatConfig(2, "Bot 1", explorers[2], isBot = true, botDifficulty = BotDifficulty.TACTICAL)
    )
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val database = EmeraldDatabase.getInstance(application)
    private val repository = ProgressRepository(database.gameDao())
    val audio = SynthesizedAudioEngine(application)

    val userProgress: StateFlow<UserProgress> = repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserProgress()
    )

    val recentMatches: StateFlow<List<MatchRecordEntity>> = repository.recentMatchesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var botJob: Job? = null
    private var vfxClearJob: Job? = null
    private var popupsClearJob: Job? = null
    private var toastClearJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.progressFlow.collect { progress ->
                audio.updatePreferences(progress.musicEnabled, progress.sfxEnabled, progress.hapticsEnabled)
                _uiState.update { it.copy(exactRollRequired = progress.exactRollDefault) }
            }
        }
        audio.setScene("menu", intense = false)
    }

    fun onHostResume() {
        audio.resume()
    }

    fun onHostPause() {
        audio.pause()
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }

    fun navigateTo(screen: AppScreen) {
        audio.playSfx("ui_tap")
        botJob?.cancel()
        _uiState.update { it.copy(screen = screen, showPauseMenu = false, showTacticsSheet = false) }
        when (screen) {
            AppScreen.TITLE, AppScreen.LOBBY -> audio.setScene("menu", intense = false)
            AppScreen.GAME -> {
                val gs = _uiState.value.gameState
                audio.setScene(gs.siteId, gs.isLateGameIntensity)
                scheduleBotIfNeeded()
            }
            AppScreen.VICTORY -> audio.playSfx("victory_fanfare")
        }
    }

    fun addSeat(isBot: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            if (state.seats.size >= 6) {
                showToast("Maximum 6 explorers per expedition!")
                return@update state
            }
            val used = state.seats.map { it.explorer }.toSet()
            val nextExplorer = ExplorerType.entries.firstOrNull { it !in used } ?: ExplorerType.entries.first()
            val nextIndex = state.seats.size
            val newSeat = LobbySeatConfig(
                slotIndex = nextIndex,
                name = if (isBot) "Bot ${state.seats.count { it.isBot } + 1}" else "P${nextIndex + 1}",
                explorer = nextExplorer,
                isBot = isBot,
                botDifficulty = BotDifficulty.TACTICAL
            )
            state.copy(seats = state.seats + newSeat)
        }
    }

    fun removeSeat(slotIndex: Int) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            if (state.seats.size <= 2) {
                showToast("Need at least 2 explorers to start!")
                return@update state
            }
            val filtered = state.seats.filter { it.slotIndex != slotIndex }
                .mapIndexed { idx, seat -> seat.copy(slotIndex = idx) }
            state.copy(seats = filtered)
        }
    }

    fun setSeatMode(slotIndex: Int, isBot: Boolean, difficulty: BotDifficulty = BotDifficulty.TACTICAL) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            val updated = state.seats.map { seat ->
                if (seat.slotIndex == slotIndex) {
                    val autoName = when {
                        isBot && seat.name.startsWith("P") -> "Bot ${slotIndex + 1}"
                        !isBot && seat.name.startsWith("Bot") -> "P${slotIndex + 1}"
                        else -> seat.name
                    }
                    seat.copy(isBot = isBot, botDifficulty = difficulty, name = autoName)
                } else seat
            }
            state.copy(seats = updated)
        }
    }

    fun renameSeat(slotIndex: Int, newName: String) {
        val cleaned = newName.trim().take(12)
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            val updated = state.seats.map { seat ->
                if (seat.slotIndex == slotIndex) seat.copy(name = cleaned) else seat
            }
            state.copy(seats = updated)
        }
    }

    fun assignExplorerToSeat(slotIndex: Int, explorer: ExplorerType) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            val targetSeat = state.seats.firstOrNull { it.slotIndex == slotIndex } ?: return@update state
            if (targetSeat.explorer == explorer) return@update state
            val holder = state.seats.firstOrNull { it.explorer == explorer && it.slotIndex != slotIndex }
            val updated = state.seats.map { seat ->
                when {
                    seat.slotIndex == slotIndex -> seat.copy(explorer = explorer)
                    holder != null && seat.slotIndex == holder.slotIndex -> seat.copy(explorer = targetSeat.explorer)
                    else -> seat
                }
            }
            if (holder != null) {
                showToast("Swapped ${explorer.displayName} with ${holder.name}!")
            }
            state.copy(seats = updated)
        }
    }

    fun selectOrUnlockSite(siteId: String) {
        val site = ExpeditionSites.byId(siteId)
        val progress = userProgress.value
        if (siteId in progress.unlockedSiteIds) {
            audio.playSfx("ui_tap")
            _uiState.update { it.copy(selectedSiteId = siteId) }
            audio.setScene(siteId, intense = false)
            return
        }
        viewModelScope.launch {
            val unlocked = repository.unlockSite(siteId, site.unlockCost)
            if (unlocked) {
                audio.playSfx("unlock_chime")
                audio.haptic(strong = true)
                _uiState.update { it.copy(selectedSiteId = siteId) }
                audio.setScene(siteId, intense = false)
                showToast("Unlocked ${site.name}!")
            } else {
                audio.playSfx("heart_lose")
                val need = site.unlockCost - progress.bankedGold
                showToast("Need $need more Gold to unlock ${site.name}.")
            }
        }
    }

    fun toggleExactRoll() {
        audio.playSfx("ui_tap")
        val next = !_uiState.value.exactRollRequired
        _uiState.update { it.copy(exactRollRequired = next) }
        viewModelScope.launch { repository.updateSettings(exactRollDefault = next) }
    }

    fun updateAudioSettings(music: Boolean? = null, sfx: Boolean? = null, haptics: Boolean? = null) {
        viewModelScope.launch {
            repository.updateSettings(musicEnabled = music, sfxEnabled = sfx, hapticsEnabled = haptics)
        }
        audio.playSfx("ui_tap")
    }

    fun startNewExpedition() {
        val state = _uiState.value
        val siteId = if (state.selectedSiteId in userProgress.value.unlockedSiteIds) {
            state.selectedSiteId
        } else {
            ExpeditionSites.EMERALD_CANOPY.id
        }
        val newGame = GameEngine.createNewMatch(
            seats = state.activeSeats,
            siteId = siteId,
            exactRollRequired = state.exactRollRequired
        )
        audio.playSfx("unlock_chime")
        audio.haptic(strong = true)
        audio.setScene(siteId, intense = false)
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = newGame,
                showPauseMenu = false,
                showTacticsSheet = false,
                isDiceRolling = false
            )
        }
        scheduleBotIfNeeded()
    }

    fun dismissPassDevice() {
        audio.playSfx("ui_tap")
        _uiState.update {
            if (it.gameState.turnPhase == TurnPhase.PASS_DEVICE) {
                it.copy(gameState = it.gameState.copy(turnPhase = TurnPhase.PRE_ROLL))
            } else it
        }
    }

    fun setTacticsSheetVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showTacticsSheet = visible) }
    }

    fun setSettingsVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showSettingsDialog = visible) }
    }

    fun setHowToPlayVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showHowToPlayDialog = visible) }
    }

    fun setMatchLogVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showMatchLogDialog = visible) }
    }

    fun setPauseMenuVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showPauseMenu = visible) }
    }

    fun useTacticalAction(
        action: TacticalActionType,
        targetPlayerId: Int? = null,
        targetTileIndex: Int? = null,
        trapType: TrapType = TrapType.SNARE_TRAP,
        useCharge: Boolean = true
    ) {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.PRE_ROLL) return
        val (updated, msg) = GameEngine.applyPreRollTacticalAction(
            current, action, targetPlayerId, targetTileIndex, trapType, useCharge
        )
        if (updated !== current) {
            val sfx = when (action) {
                TacticalActionType.HELP -> "help_chime"
                TacticalActionType.BACKSTAB -> "backstab_slash"
                TacticalActionType.OBSTRUCT -> "obstruct_thud"
                TacticalActionType.SET_TRAP -> "trap_snap"
            }
            audio.playSfx(sfx)
            audio.haptic(strong = action == TacticalActionType.BACKSTAB)
            _uiState.update { it.copy(gameState = updated, showTacticsSheet = false) }
            scheduleVfxClear()
        }
        showToast(msg)
    }

    fun triggerActiveAbility() {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.PRE_ROLL) return
        val (updated, msg) = GameEngine.activateCharacterAbility(current)
        if (updated !== current) {
            audio.playSfx("ability_cast")
            audio.haptic(strong = true)
            _uiState.update { it.copy(gameState = updated) }
            scheduleVfxClear()
        }
        showToast(msg)
    }

    fun rollDice() {
        val current = _uiState.value
        if (current.isDiceRolling || current.gameState.turnPhase != TurnPhase.PRE_ROLL) return
        val actor = current.gameState.activePlayer ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDiceRolling = true,
                    showTacticsSheet = false,
                    gameState = it.gameState.copy(turnPhase = TurnPhase.ROLLING)
                )
            }
            audio.playSfx("dice_shake")
            audio.haptic(strong = false)

            // Tumble animation cycling die faces smoothly
            repeat(7) {
                delay(75L)
                _uiState.update { st ->
                    st.copy(
                        gameState = st.gameState.copy(
                            die1 = Random.nextInt(1, 7),
                            die2 = if (actor.hasStatus(com.example.domain.model.StatusType.SLOWED)) 0 else Random.nextInt(1, 7)
                        )
                    )
                }
            }

            val outcome = GameEngine.calculateRoll(actor)
            audio.playSfx("dice_land")
            audio.haptic(strong = true)

            val moveBanner = buildString {
                append("${actor.name} rolled ${outcome.totalMove}")
                if (outcome.note.isNotEmpty()) append(" (${outcome.note})")
            }

            _uiState.update { st ->
                st.copy(
                    isDiceRolling = false,
                    gameState = st.gameState.copy(
                        die1 = outcome.die1,
                        die2 = outcome.die2,
                        lastRollTotal = outcome.totalMove,
                        turnPhase = TurnPhase.MOVING,
                        statusBanner = moveBanner
                    )
                )
            }

            delay(220L)
            animatePawnMovement(current.gameState.activePlayerIndex, outcome.totalMove)
        }
    }

    private suspend fun animatePawnMovement(playerIdx: Int, delta: Int) {
        val startState = _uiState.value.gameState
        val player = startState.players.getOrNull(playerIdx) ?: return
        val startTile = player.tileIndex
        val rawTarget = startTile + delta

        // Build hop path honoring exact-roll bounce back at Tile #60
        val hopPath = mutableListOf<Int>()
        if (delta > 0) {
            if (rawTarget > BoardGenerator.TOTAL_TILES && startState.exactRollRequired) {
                for (t in (startTile + 1)..BoardGenerator.TOTAL_TILES) hopPath.add(t)
                val finalTile = GameEngine.computeTargetTile(startTile, delta, true)
                for (t in (BoardGenerator.TOTAL_TILES - 1) downTo finalTile) hopPath.add(t)
            } else {
                val end = rawTarget.coerceAtMost(BoardGenerator.TOTAL_TILES)
                for (t in (startTile + 1)..end) hopPath.add(t)
            }
        } else if (delta < 0) {
            val end = rawTarget.coerceAtLeast(0)
            for (t in (startTile - 1) downTo end) hopPath.add(t)
        }

        _uiState.update { it.copy(hoppingPlayerId = player.id) }
        var trapTriggered = false

        hopPath.forEachIndexed { stepIdx, tilePos ->
            val currentGs = _uiState.value.gameState
            val players = currentGs.players.toMutableList()
            players[playerIdx] = players[playerIdx].copy(tileIndex = tilePos)
            _uiState.update {
                it.copy(
                    gameState = currentGs.copy(players = players),
                    hopBounceFraction = 1f
                )
            }
            audio.playSfx("pawn_hop", hopStep = stepIdx.coerceAtMost(8))
            delay(85L)
            _uiState.update { it.copy(hopBounceFraction = 0f) }
            delay(75L)

            // Check mid-hop traps or obstructions on landing step or any crossed step
            val (checkedState, trapMsg) = GameEngine.checkTrapAndObstructionAt(_uiState.value.gameState, playerIdx, tilePos)
            if (trapMsg != null) {
                audio.playSfx("trap_snap")
                audio.haptic(strong = true)
                showToast(trapMsg)
                _uiState.update { it.copy(gameState = checkedState) }
                scheduleVfxClear()
                trapTriggered = true
                delay(420L)
                if (tilePos != checkedState.players[playerIdx].tileIndex) return@forEachIndexed
            }
        }

        _uiState.update { it.copy(hoppingPlayerId = null, hopBounceFraction = 0f) }
        if (trapTriggered) {
            delay(180L)
        }

        val resolved = GameEngine.resolveTileLanding(_uiState.value.gameState)
        _uiState.update { it.copy(gameState = resolved) }

        // Dynamic sound feedback for landed event & combos
        resolved.pendingCard?.let { card ->
            if (card.combos.isNotEmpty()) {
                audio.playSfx("combo_trigger")
                audio.haptic(strong = true)
            } else {
                audio.playSfx(card.event.sfxKey)
            }
            scheduleVfxClear()
        }

        if (resolved.turnPhase == TurnPhase.VICTORY) {
            recordMatchVictory(resolved)
        } else {
            audio.setScene(resolved.siteId, resolved.isLateGameIntensity)
            scheduleBotIfNeeded()
        }
    }

    fun selectEventChoice(choiceId: String) {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.CHOICE_PENDING) return
        val resolved = GameEngine.resolveChoiceCard(current, choiceId)
        audio.playSfx(if (resolved.pendingCard?.combos?.isNotEmpty() == true) "combo_trigger" else "card_flip")
        _uiState.update { it.copy(gameState = resolved) }
        scheduleVfxClear()
        scheduleBotIfNeeded()
    }

    fun rerollCurrentCard() {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.RESOLVING_CARD || current.adRerollUsedThisTurn) return
        val rerolled = GameEngine.rerollPendingCard(current)
        if (rerolled !== current) {
            audio.playSfx("unlock_chime")
            audio.haptic(strong = true)
            _uiState.update { it.copy(gameState = rerolled) }
            showToast("Card re-rolled into ${rerolled.pendingCard?.event?.title ?: "a new blessing"}!")
            scheduleVfxClear()
        }
    }

    fun showExternalToast(message: String) {
        showToast(message)
    }

    fun continueFromCard() {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.RESOLVING_CARD && current.turnPhase != TurnPhase.ELIMINATED_NOTICE) return
        audio.playSfx("ui_tap")
        val next = GameEngine.finishTurn(current)
        _uiState.update { it.copy(gameState = next) }

        if (next.turnPhase == TurnPhase.VICTORY) {
            recordMatchVictory(next)
        } else {
            audio.setScene(next.siteId, next.isLateGameIntensity)
            scheduleBotIfNeeded()
        }
    }

    private fun recordMatchVictory(gs: GameState) {
        audio.playSfx("victory_fanfare")
        audio.haptic(strong = true)
        val winner = gs.players.firstOrNull { it.id == gs.winnerId } ?: gs.players.maxByOrNull { it.tileIndex }
        val totalCombos = gs.players.sumOf { it.stats.combosTriggered }
        val totalTraps = gs.players.sumOf { it.stats.trapsSprung }

        if (winner != null) {
            viewModelScope.launch {
                repository.addGoldAndRecordMatch(
                    MatchRecordEntity(
                        winnerName = winner.name,
                        winnerCharacterId = winner.explorer.id,
                        siteId = gs.siteId,
                        playerCount = gs.players.size,
                        rounds = gs.roundNumber,
                        combosTriggered = totalCombos,
                        trapsSprung = totalTraps,
                        goldEarned = gs.matchGoldEarnedForBank
                    )
                )
            }
        }
        _uiState.update { it.copy(screen = AppScreen.VICTORY) }
    }

    private fun scheduleBotIfNeeded() {
        botJob?.cancel()
        val ui = _uiState.value
        if (ui.screen != AppScreen.GAME) return
        val gs = ui.gameState
        val actor = gs.activePlayer ?: return
        if (!actor.isBot) return

        botJob = viewModelScope.launch {
            when (gs.turnPhase) {
                TurnPhase.PRE_ROLL -> {
                    delay(650L)
                    // Consider bot active ability
                    if (actor.activeCooldown == 0 && !actor.hasStatus(com.example.domain.model.StatusType.SILENCED) &&
                        actor.botDifficulty == BotDifficulty.TACTICAL && Random.nextFloat() < 0.45f
                    ) {
                        triggerActiveAbility()
                        delay(550L)
                    }
                    // Consider bot tactical action (Trap / Backstab / Obstruct)
                    val tactic = GameEngine.decideAiPreRollAction(_uiState.value.gameState, _uiState.value.gameState.activePlayer ?: actor)
                    if (tactic != null) {
                        useTacticalAction(tactic.first, tactic.second, tactic.third, TrapType.entries.random())
                        delay(600L)
                    }
                    rollDice()
                }
                TurnPhase.CHOICE_PENDING -> {
                    delay(950L)
                    val event = _uiState.value.gameState.pendingCard?.event ?: return@launch
                    val pick = GameEngine.chooseAiChoice(event, actor)
                    selectEventChoice(pick)
                }
                TurnPhase.RESOLVING_CARD, TurnPhase.ELIMINATED_NOTICE -> {
                    delay(1450L)
                    continueFromCard()
                }
                else -> Unit
            }
        }
    }

    private fun scheduleVfxClear() {
        vfxClearJob?.cancel()
        vfxClearJob = viewModelScope.launch {
            delay(1800L)
            _uiState.update { st -> st.copy(gameState = st.gameState.copy(activeVfx = null)) }
        }
        popupsClearJob?.cancel()
        popupsClearJob = viewModelScope.launch {
            delay(1600L)
            _uiState.update { st -> st.copy(gameState = st.gameState.copy(floatingPopups = emptyList())) }
        }
    }

    private fun showToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastClearJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
}
