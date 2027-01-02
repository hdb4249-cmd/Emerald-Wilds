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
import com.example.domain.model.DiceSkin
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.ExplorerType
import com.example.domain.model.GameSpeed
import com.example.domain.model.GameState
import com.example.domain.model.HopTrailStyle
import com.example.domain.model.LobbySeatConfig
import com.example.domain.model.MatchLength
import com.example.domain.model.PendingCardKind
import com.example.domain.model.PlayMode
import com.example.domain.model.StatusType
import com.example.domain.model.TacticalActionType
import com.example.domain.model.TileType
import com.example.domain.model.TrapType
import com.example.domain.model.TurnPhase
import com.example.engine.BoardGenerator
import com.example.engine.GameEngine
import com.example.engine.TileEventRegistry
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

data class PawnHopAnim(
    val seqId: Long = System.nanoTime(),
    val playerId: Int,
    val fromTile: Int,
    val toTile: Int,
    val durationMs: Long,
    val targetDestinationTile: Int? = null,
    val trailTiles: List<Int> = emptyList(),
    val isTeleport: Boolean = false
)

data class MainUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val selectedSiteId: String = ExpeditionSites.EMERALD_CANOPY.id,
    val trialSiteId: String? = null,
    val victoryGoldDoubled: Boolean = false,
    val seats: List<LobbySeatConfig> = defaultSeats(),
    val exactRollRequired: Boolean = false,
    val playMode: PlayMode = PlayMode.TABLETOP_FLAT,
    val matchLength: MatchLength = MatchLength.FULL_100,
    val gameSpeed: GameSpeed = GameSpeed.NORMAL,
    val gameState: GameState = GameState(),
    val isDiceRolling: Boolean = false,
    val showDiceCalloutPill: Boolean = false,
    val isAnimatingMove: Boolean = false,
    val hoppingPlayerId: Int? = null,
    val hopBounceFraction: Float = 0f,
    val pawnHopAnim: PawnHopAnim? = null,
    val pawnTileOverrides: Map<Int, Int> = emptyMap(),
    val trailTiles: List<Int> = emptyList(),
    val targetBeaconTile: Int? = null,
    val inspectedPlayerId: Int? = null,
    val selectedGearTooltip: String? = null,
    val showTacticsSheet: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showHowToPlayDialog: Boolean = false,
    val showMatchLogDialog: Boolean = false,
    val showMatchHistoryDialog: Boolean = false,
    val showVaultDialog: Boolean = false,
    val showDailyChestDialog: Boolean = false,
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
    private var turnAnimJob: Job? = null
    private var vfxClearJob: Job? = null
    private var popupsClearJob: Job? = null
    private var toastClearJob: Job? = null
    private var cardMoveOriginByPlayer: Map<Int, Int> = emptyMap()
    private var exactRollInitialized = false

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.progressFlow.collect { progress ->
                audio.updatePreferences(progress.musicEnabled, progress.sfxEnabled, progress.hapticsEnabled)
                if (!exactRollInitialized) {
                    exactRollInitialized = true
                    _uiState.update { it.copy(exactRollRequired = progress.exactRollDefault) }
                }
            }
        }
        audio.setScene("menu", intense = false)
    }

    private fun scaled(baseMs: Long): Long =
        (baseMs / _uiState.value.gameSpeed.speedFactor).toLong().coerceAtLeast(80L)

    private fun cancelActiveMatchJobs() {
        botJob?.cancel()
        botJob = null
        turnAnimJob?.cancel()
        turnAnimJob = null
    }

    fun onHostResume() {
        audio.resume()
    }

    fun onHostPause() {
        audio.pause()
    }

    override fun onCleared() {
        super.onCleared()
        cancelActiveMatchJobs()
        audio.release()
    }

    fun navigateTo(screen: AppScreen) {
        audio.playSfx("ui_tap")
        cancelActiveMatchJobs()
        cardMoveOriginByPlayer = emptyMap()
        _uiState.update {
            it.copy(
                screen = screen,
                showPauseMenu = false,
                showTacticsSheet = false,
                showMatchHistoryDialog = false,
                inspectedPlayerId = null,
                toastMessage = null,
                isDiceRolling = false,
                isAnimatingMove = false,
                hoppingPlayerId = null,
                hopBounceFraction = 0f,
                pawnHopAnim = null,
                pawnTileOverrides = emptyMap(),
                trailTiles = emptyList(),
                targetBeaconTile = null
            )
        }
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

    private fun nextAvailableName(seats: List<LobbySeatConfig>, isBot: Boolean, excludeSlot: Int = -1): String {
        val existing = seats.filter { it.slotIndex != excludeSlot }.map { it.name }.toSet()
        val prefix = if (isBot) "Bot " else "P"
        val num = (1..12).firstOrNull { "$prefix$it" !in existing } ?: (seats.size + 1)
        return "$prefix$num"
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
                name = nextAvailableName(state.seats, isBot),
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
                    val isAutoPlayerName = seat.name.matches(Regex("P\\d+"))
                    val isAutoBotName = seat.name.matches(Regex("Bot \\d+"))
                    val autoName = when {
                        isBot && isAutoPlayerName -> nextAvailableName(state.seats, true, excludeSlot = slotIndex)
                        !isBot && isAutoBotName -> nextAvailableName(state.seats, false, excludeSlot = slotIndex)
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

    fun addConfiguredSeat(
        name: String,
        explorer: ExplorerType,
        isBot: Boolean,
        botDifficulty: BotDifficulty
    ) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            if (state.seats.size >= 6) {
                showToast("Maximum 6 explorers per expedition!")
                return@update state
            }
            val cleanedName = name.trim().take(12).ifEmpty {
                nextAvailableName(state.seats, isBot)
            }
            val holder = state.seats.firstOrNull { it.explorer == explorer }
            val unusedExplorer = ExplorerType.entries.firstOrNull { e -> state.seats.none { it.explorer == e } }
                ?: ExplorerType.entries.first()
            val adjustedSeats = if (holder != null) {
                showToast("Swapped ${explorer.displayName} with ${holder.name}!")
                state.seats.map { s ->
                    if (s.slotIndex == holder.slotIndex) s.copy(explorer = unusedExplorer) else s
                }
            } else {
                state.seats
            }
            val newSeat = LobbySeatConfig(
                slotIndex = adjustedSeats.size,
                name = cleanedName,
                explorer = explorer,
                isBot = isBot,
                botDifficulty = botDifficulty
            )
            state.copy(seats = adjustedSeats + newSeat)
        }
    }

    fun updateSeatConfig(
        slotIndex: Int,
        name: String,
        explorer: ExplorerType,
        isBot: Boolean,
        botDifficulty: BotDifficulty
    ) {
        audio.playSfx("ui_tap")
        _uiState.update { state ->
            val targetSeat = state.seats.firstOrNull { it.slotIndex == slotIndex } ?: return@update state
            val holder = state.seats.firstOrNull { it.explorer == explorer && it.slotIndex != slotIndex }
            val cleanedName = name.trim().take(12).ifEmpty {
                nextAvailableName(state.seats, isBot, excludeSlot = slotIndex)
            }
            val updated = state.seats.map { seat ->
                when {
                    seat.slotIndex == slotIndex -> seat.copy(
                        name = cleanedName,
                        explorer = explorer,
                        isBot = isBot,
                        botDifficulty = botDifficulty
                    )
                    holder != null && seat.slotIndex == holder.slotIndex -> seat.copy(
                        explorer = targetSeat.explorer
                    )
                    else -> seat
                }
            }
            if (holder != null) {
                showToast("Swapped ${explorer.displayName} with ${holder.name}!")
            }
            state.copy(seats = updated)
        }
    }

    fun isSitePlayable(siteId: String): Boolean {
        return siteId in userProgress.value.unlockedSiteIds || siteId == _uiState.value.trialSiteId
    }

    fun selectOrUnlockSite(siteId: String) {
        val site = ExpeditionSites.byId(siteId)
        val progress = userProgress.value
        if (siteId in progress.unlockedSiteIds || siteId == _uiState.value.trialSiteId) {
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
                _uiState.update {
                    it.copy(
                        selectedSiteId = siteId,
                        trialSiteId = if (it.trialSiteId == siteId) null else it.trialSiteId
                    )
                }
                audio.setScene(siteId, intense = false)
                showToast("Unlocked ${site.name}!")
            } else {
                audio.playSfx("heart_lose")
                val need = site.unlockCost - progress.bankedGold
                showToast("Need $need more Gold to unlock ${site.name}.")
            }
        }
    }

    fun grantSiteTrial(siteId: String) {
        val site = ExpeditionSites.byId(siteId)
        audio.playSfx("unlock_chime")
        audio.haptic(strong = true)
        _uiState.update {
            it.copy(
                trialSiteId = siteId,
                selectedSiteId = siteId
            )
        }
        audio.setScene(siteId, intense = false)
        showToast("1-Match Trial ready for ${site.name}!")
    }

    fun toggleExactRoll() {
        audio.playSfx("ui_tap")
        val next = !_uiState.value.exactRollRequired
        _uiState.update { it.copy(exactRollRequired = next) }
        viewModelScope.launch { repository.updateSettings(exactRollDefault = next) }
    }

    fun setGameSpeed(speed: GameSpeed) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(gameSpeed = speed) }
        showToast("Game speed: ${speed.label}")
    }

    fun cycleGameSpeed() {
        val next = _uiState.value.gameSpeed.next()
        setGameSpeed(next)
    }

    fun setPlayMode(mode: PlayMode) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(playMode = mode) }
    }

    fun togglePlayMode() {
        val next = if (_uiState.value.playMode == PlayMode.TABLETOP_FLAT) {
            PlayMode.HANDHELD
        } else {
            PlayMode.TABLETOP_FLAT
        }
        setPlayMode(next)
        showToast(
            if (next == PlayMode.TABLETOP_FLAT) "Switched to Tabletop Flat Mode"
            else "Switched to Handheld Mode"
        )
    }

    fun setMatchLength(length: MatchLength) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(matchLength = length) }
    }

    fun setVaultVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showVaultDialog = visible) }
    }

    fun setDailyChestVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showDailyChestDialog = visible) }
    }

    fun selectGearTooltip(hint: String?) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(selectedGearTooltip = if (it.selectedGearTooltip == hint) null else hint) }
    }

    fun buyOrEquipDiceSkin(skin: DiceSkin) {
        viewModelScope.launch {
            val (ok, msg) = repository.buyOrEquipDiceSkin(skin)
            audio.playSfx(if (ok) "unlock_chime" else "heart_lose")
            if (ok) audio.haptic(strong = true)
            showToast(msg)
        }
    }

    fun buyOrEquipHopTrail(trail: HopTrailStyle) {
        viewModelScope.launch {
            val (ok, msg) = repository.buyOrEquipHopTrail(trail)
            audio.playSfx(if (ok) "unlock_chime" else "heart_lose")
            if (ok) audio.haptic(strong = true)
            showToast(msg)
        }
    }

    fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun claimDailyChestFree() {
        viewModelScope.launch {
            val claimed = repository.claimDailyChestFree(currentEpochDay(), 75)
            if (claimed) {
                audio.playSfx("gold_collect")
                audio.haptic(strong = true)
                showToast("Daily Chest claimed! +75G banked.")
            } else {
                showToast("Daily Chest already claimed today!")
            }
        }
    }

    fun claimDailyChestAdBonus() {
        viewModelScope.launch {
            val claimed = repository.claimDailyChestAdBonus(currentEpochDay(), 50)
            if (claimed) {
                audio.playSfx("unlock_chime")
                audio.haptic(strong = true)
                showToast("Bonus Gold claimed! +50G banked.")
            } else {
                showToast("Daily bonus already claimed today!")
            }
        }
    }

    fun updateAudioSettings(music: Boolean? = null, sfx: Boolean? = null, haptics: Boolean? = null) {
        viewModelScope.launch {
            repository.updateSettings(musicEnabled = music, sfxEnabled = sfx, hapticsEnabled = haptics)
        }
        audio.playSfx("ui_tap")
    }

    fun startNewExpedition() {
        cancelActiveMatchJobs()
        cardMoveOriginByPlayer = emptyMap()
        val state = _uiState.value
        val isTrialMatch = state.selectedSiteId == state.trialSiteId &&
            state.selectedSiteId !in userProgress.value.unlockedSiteIds
        val siteId = if (state.selectedSiteId in userProgress.value.unlockedSiteIds || isTrialMatch) {
            state.selectedSiteId
        } else {
            ExpeditionSites.EMERALD_CANOPY.id
        }
        val newGame = GameEngine.createNewMatch(
            seats = state.activeSeats,
            siteId = siteId,
            exactRollRequired = state.exactRollRequired,
            matchLength = state.matchLength
        )
        audio.playSfx("unlock_chime")
        audio.haptic(strong = true)
        audio.setScene(siteId, intense = false)
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = newGame,
                selectedSiteId = if (isTrialMatch) ExpeditionSites.EMERALD_CANOPY.id else it.selectedSiteId,
                trialSiteId = if (isTrialMatch) null else it.trialSiteId,
                victoryGoldDoubled = false,
                showDiceCalloutPill = false,
                selectedGearTooltip = null,
                showPauseMenu = false,
                showTacticsSheet = false,
                showMatchHistoryDialog = false,
                inspectedPlayerId = null,
                toastMessage = null,
                isDiceRolling = false,
                isAnimatingMove = false,
                hoppingPlayerId = null,
                hopBounceFraction = 0f,
                pawnHopAnim = null,
                pawnTileOverrides = emptyMap(),
                trailTiles = emptyList(),
                targetBeaconTile = null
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

    fun inspectPlayer(playerId: Int?) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(inspectedPlayerId = playerId) }
    }

    fun peekTile(tileIndex: Int) {
        val gs = _uiState.value.gameState
        val tile = gs.boardTiles.getOrNull(tileIndex) ?: return
        audio.playSfx("ui_tap")
        val actor = gs.activePlayer
        val isMapmakerPeek = actor != null &&
            actor.explorer == ExplorerType.MAPMAKER &&
            !actor.isEliminated &&
            tileIndex in (actor.tileIndex + 1)..(actor.tileIndex + 3)
        val isRevealed = gs.isTileRevealed(tileIndex) || isMapmakerPeek
        val typeLabel = if (!isRevealed) {
            "Unexplored Stone"
        } else {
            when (tile.type) {
                TileType.START -> "Base Camp"
                TileType.TEMPLE -> "Heart of the Temple (Finish!)"
                TileType.RED -> "Red Hazard"
                TileType.GREEN -> "Green Boon"
                TileType.BLUE -> "Blue Mystery"
                TileType.CAMP -> "Supply Crate"
            }
        }
        val eventHint = if (isMapmakerPeek && tile.assignedEventId.isNotEmpty()) {
            TileEventRegistry.byId(tile.assignedEventId)?.title?.let { " — $it" } ?: ""
        } else ""
        val trapHint = if (gs.traps.any { it.tileIndex == tileIndex }) " • Trap!" else ""
        val obsHint = if (gs.obstructions.any { it.tileIndex == tileIndex }) " • Blocked Log" else ""
        showToast("Tile #${tile.index} • $typeLabel$eventHint$trapHint$obsHint")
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

    fun setMatchHistoryVisible(visible: Boolean) {
        audio.playSfx("ui_tap")
        _uiState.update { it.copy(showMatchHistoryDialog = visible) }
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
        if (current.turnPhase != TurnPhase.PRE_ROLL || _uiState.value.isAnimatingMove) return
        val beforeTiles = current.players.associate { it.id to it.tileIndex }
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
            val movedRival = updated.players.firstOrNull { p ->
                val old = beforeTiles[p.id] ?: p.tileIndex
                old != p.tileIndex
            }
            _uiState.update { it.copy(gameState = updated, showTacticsSheet = false) }
            if (movedRival != null) {
                val from = beforeTiles[movedRival.id] ?: movedRival.tileIndex
                launchBriefPawnShift(movedRival.id, from, movedRival.tileIndex)
            }
            scheduleVfxClear()
        }
        showToast(msg)
    }

    fun triggerActiveAbility() {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.PRE_ROLL || _uiState.value.isAnimatingMove) return
        val beforeTiles = current.players.associate { it.id to it.tileIndex }
        val (updated, msg) = GameEngine.activateCharacterAbility(current)
        if (updated !== current) {
            audio.playSfx("ability_cast")
            audio.haptic(strong = true)
            val moved = updated.players.firstOrNull { p ->
                val old = beforeTiles[p.id] ?: p.tileIndex
                old != p.tileIndex
            }
            _uiState.update { it.copy(gameState = updated) }
            if (moved != null) {
                val from = beforeTiles[moved.id] ?: moved.tileIndex
                launchBriefPawnShift(moved.id, from, moved.tileIndex)
            }
            scheduleVfxClear()
        }
        showToast(msg)
    }

    private fun launchBriefPawnShift(playerId: Int, fromTile: Int, toTile: Int) {
        if (fromTile == toTile) return
        turnAnimJob?.cancel()
        turnAnimJob = viewModelScope.launch {
            _uiState.update { it.copy(isAnimatingMove = true, pawnTileOverrides = mapOf(playerId to fromTile)) }
            animateDisplacement(playerId, fromTile, toTile, isTeleport = abs(toTile - fromTile) > 6)
            _uiState.update {
                it.copy(
                    isAnimatingMove = false,
                    hoppingPlayerId = null,
                    hopBounceFraction = 0f,
                    pawnHopAnim = null,
                    pawnTileOverrides = emptyMap(),
                    trailTiles = emptyList(),
                    targetBeaconTile = null
                )
            }
        }
    }

    fun rollDice() {
        val current = _uiState.value
        if (current.isDiceRolling || current.isAnimatingMove || current.gameState.turnPhase != TurnPhase.PRE_ROLL) return
        val actor = current.gameState.activePlayer ?: return
        if (actor.isEliminated || actor.hearts <= 0) return

        val playerIdx = current.gameState.activePlayerIndex
        turnAnimJob?.cancel()
        turnAnimJob = viewModelScope.launch {
            val outcome = GameEngine.calculateRoll(actor, templeAwakened = current.gameState.templeAwakened)
            _uiState.update {
                it.copy(
                    isDiceRolling = true,
                    showTacticsSheet = false,
                    trailTiles = emptyList(),
                    targetBeaconTile = null,
                    gameState = it.gameState.copy(
                        die1 = outcome.die1,
                        die2 = outcome.die2,
                        lastRollTotal = 0,
                        lastRollNote = "",
                        pendingDoublesChoice = null,
                        turnPhase = TurnPhase.ROLLING,
                        statusBanner = "${actor.name} is rolling the dice..."
                    )
                )
            }
            audio.playSfx("dice_shake")
            audio.haptic(strong = false)

            // Wait for Die3DCube's one-shot 680ms 3D tumble + damped multi-bounce settle
            delay(scaled(700L))

            audio.playSfx("dice_land")
            audio.haptic(strong = true)

            val moveBanner = buildString {
                append("${actor.name} rolled ${outcome.totalMove}")
                if (outcome.note.isNotEmpty()) append(" (${outcome.note})")
            }

            _uiState.update { st ->
                st.copy(
                    isDiceRolling = false,
                    showDiceCalloutPill = true,
                    gameState = st.gameState.copy(
                        die1 = outcome.die1,
                        die2 = outcome.die2,
                        lastRollTotal = outcome.totalMove,
                        lastRollNote = outcome.note,
                        lastRollBreakdown = outcome.breakdown,
                        turnPhase = TurnPhase.MOVING,
                        statusBanner = moveBanner
                    )
                )
            }

            // Hold so everyone sees the exact dice math callout pill before the pawn begins hopping
            delay(scaled(650L))
            _uiState.update { it.copy(showDiceCalloutPill = false) }

            val canChooseDoubles = outcome.wasDoubles &&
                outcome.totalMove > 0 &&
                !actor.hasStatus(StatusType.PHANTOM_DICE) &&
                !actor.hasStatus(StatusType.CONFUSED)
            if (canChooseDoubles) {
                val gsNow = _uiState.value.gameState
                val doubles = GameEngine.buildDoublesChoice(gsNow, playerIdx, outcome)
                if (doubles.fullTile != doubles.halfTile) {
                    audio.playSfx("combo_trigger")
                    _uiState.update { st ->
                        st.copy(
                            gameState = st.gameState.copy(
                                turnPhase = TurnPhase.DOUBLES_CHOICE,
                                pendingDoublesChoice = doubles,
                                statusBanner = "DOUBLES! ${actor.name}: Full Surge (+${doubles.fullMove}) or Controlled Step (+${doubles.halfMove})?"
                            )
                        )
                    }
                    scheduleBotIfNeeded()
                    return@launch
                }
            }
            animatePawnMovement(playerIdx, outcome.totalMove)
        }
    }

    fun selectDoublesChoice(useFull: Boolean, fromBot: Boolean = false) {
        val ui = _uiState.value
        val gs = ui.gameState
        val doubles = gs.pendingDoublesChoice ?: return
        if (gs.turnPhase != TurnPhase.DOUBLES_CHOICE) return
        val actor = gs.activePlayer ?: return
        if (actor.isBot && !fromBot) return

        val chosenMove = if (useFull) doubles.fullMove else doubles.halfMove
        val label = if (useFull) "Full Surge (+$chosenMove)" else "Controlled Step (+$chosenMove)"
        audio.playSfx("ui_tap")
        _uiState.update { st ->
            st.copy(
                gameState = st.gameState.copy(
                    turnPhase = TurnPhase.MOVING,
                    pendingDoublesChoice = null,
                    statusBanner = "${actor.name} chose $label!"
                )
            )
        }
        turnAnimJob?.cancel()
        turnAnimJob = viewModelScope.launch {
            animatePawnMovement(gs.activePlayerIndex, chosenMove)
        }
    }

    private suspend fun animatePawnMovement(playerIdx: Int, delta: Int) {
        val startState = _uiState.value.gameState
        val goalTile = startState.goalTile
        val player = startState.players.getOrNull(playerIdx) ?: return
        val startTile = player.tileIndex
        val rawTarget = startTile + delta

        // Build hop path honoring exact-roll bounce back at goalTile (#50 or #100)
        val hopPath = mutableListOf<Int>()
        if (delta > 0) {
            if (rawTarget > goalTile && startState.exactRollRequired) {
                for (t in (startTile + 1)..goalTile) hopPath.add(t)
                val finalTile = GameEngine.computeTargetTile(startTile, delta, true, goalTile)
                for (t in (goalTile - 1) downTo finalTile) hopPath.add(t)
            } else {
                val end = rawTarget.coerceAtMost(goalTile)
                for (t in (startTile + 1)..end) hopPath.add(t)
            }
        } else if (delta < 0) {
            val end = rawTarget.coerceAtLeast(0)
            for (t in (startTile - 1) downTo end) hopPath.add(t)
        }

        val finalBeacon = hopPath.lastOrNull()
        val visited = mutableListOf(startTile)
        var prevTile = startTile
        var trapTriggered = false
        val hopDurationMs = scaled(320L)

        _uiState.update {
            it.copy(
                isAnimatingMove = true,
                hoppingPlayerId = player.id,
                trailTiles = visited.toList(),
                targetBeaconTile = finalBeacon
            )
        }

        for ((stepIdx, tilePos) in hopPath.withIndex()) {
            // Trigger smooth vsync parabolic hop from prevTile -> tilePos on the board canvas
            _uiState.update { st ->
                st.copy(
                    pawnHopAnim = PawnHopAnim(
                        playerId = player.id,
                        fromTile = prevTile,
                        toTile = tilePos,
                        durationMs = hopDurationMs,
                        targetDestinationTile = finalBeacon,
                        trailTiles = visited.toList()
                    ),
                    hopBounceFraction = 1f
                )
            }
            audio.playSfx("pawn_hop", hopStep = stepIdx.coerceAtMost(8))
            delay(hopDurationMs)

            // Commit landed step to GameState after visual arc finishes
            val currentGs = _uiState.value.gameState
            val players = currentGs.players.toMutableList()
            players[playerIdx] = players[playerIdx].copy(tileIndex = tilePos)
            visited.add(tilePos)
            prevTile = tilePos
            _uiState.update {
                it.copy(
                    gameState = currentGs.copy(players = players),
                    hopBounceFraction = 0f,
                    pawnHopAnim = null,
                    trailTiles = visited.toList()
                )
            }

            // Brief rhythmic beat between hops so each stone step reads clearly
            delay(scaled(55L))

            // Check Temple Awakens final-stretch twist (last 18% of trail, once per match)
            val (templeChecked, templeMsg) = GameEngine.checkTempleAwakens(_uiState.value.gameState, playerIdx, tilePos)
            if (templeMsg != null) {
                audio.playSfx("combo_trigger")
                audio.haptic(strong = true)
                showToast(templeMsg)
                _uiState.update { it.copy(gameState = templeChecked) }
                scheduleVfxClear()
            }

            // Check Zone Milestone Gate first-explorer bonus (#25, #50, #75)
            val (gateChecked, gateMsg) = GameEngine.checkMilestoneGateCrossing(_uiState.value.gameState, playerIdx, tilePos)
            if (gateMsg != null) {
                audio.playSfx("gold_collect")
                audio.haptic(strong = true)
                showToast(gateMsg)
                _uiState.update { it.copy(gameState = gateChecked) }
                scheduleVfxClear()
            }

            // Queue per-player Campfire Bazaar when crossing a gate for the first time
            val bazaarQueued = GameEngine.recordBazaarGateCrossing(_uiState.value.gameState, playerIdx, tilePos)
            if (bazaarQueued !== _uiState.value.gameState) {
                _uiState.update { it.copy(gameState = bazaarQueued) }
            }

            // Check mid-hop traps or obstructions
            val (checkedState, trapMsg) = GameEngine.checkTrapAndObstructionAt(_uiState.value.gameState, playerIdx, tilePos)
            if (trapMsg != null) {
                audio.playSfx("trap_snap")
                audio.haptic(strong = true)
                showToast(trapMsg)
                _uiState.update { it.copy(gameState = checkedState) }
                scheduleVfxClear()
                trapTriggered = true
                delay(scaled(880L))

                val afterTrapPlayer = checkedState.players[playerIdx]
                // If Snare Trap pulled the player backward, animate the pullback & STOP remaining hops!
                if (afterTrapPlayer.tileIndex != tilePos) {
                    animateDisplacement(player.id, tilePos, afterTrapPlayer.tileIndex, isTeleport = false)
                    break
                }
                // If Dart Trap reduced Hearts to 0, stop hopping immediately so they can't heal/win later!
                if (afterTrapPlayer.hearts <= 0) {
                    break
                }
            }
        }

        // Clear hop state, mark final landed tile revealed immediately so the flip plays before the card, then hold briefly
        val landedTileNow = _uiState.value.gameState.players.getOrNull(playerIdx)?.tileIndex ?: startTile
        _uiState.update {
            it.copy(
                isAnimatingMove = false,
                hoppingPlayerId = null,
                hopBounceFraction = 0f,
                pawnHopAnim = null,
                trailTiles = emptyList(),
                targetBeaconTile = null,
                gameState = it.gameState.copy(revealedTiles = it.gameState.revealedTiles + landedTileNow)
            )
        }
        delay(scaled(if (trapTriggered) 420L else 560L))

        val preCardState = _uiState.value.gameState
        val activeAfterHop = preCardState.players.getOrNull(playerIdx)
        val bazaarGate = preCardState.pendingBazaarGate
        if (bazaarGate != null && activeAfterHop != null && activeAfterHop.hearts > 0 && activeAfterHop.tileIndex < preCardState.goalTile) {
            val bazaarState = GameEngine.buildCampfireBazaarState(preCardState, bazaarGate)
            audio.playSfx("gold_collect")
            _uiState.update { it.copy(gameState = bazaarState) }
            scheduleBotIfNeeded()
            return
        }

        resolveAndPresentTileLanding(preCardState)
    }

    private fun resolveAndPresentTileLanding(preCardState: GameState) {
        val preTiles = preCardState.players.associate { it.id to it.tileIndex }
        val resolved = GameEngine.resolveTileLanding(preCardState.copy(deferredTileLanding = false))
        // Defer visual pawn movement caused by non-choice card effects until after modal closes
        val changedAfterCard = resolved.players.filter { p -> preTiles[p.id] != p.tileIndex }
        cardMoveOriginByPlayer = if (changedAfterCard.isNotEmpty() && resolved.turnPhase == TurnPhase.RESOLVING_CARD) {
            preTiles
        } else {
            emptyMap()
        }
        _uiState.update {
            it.copy(
                gameState = resolved,
                pawnTileOverrides = if (cardMoveOriginByPlayer.isNotEmpty()) preTiles else emptyMap()
            )
        }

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
        if (resolved.turnPhase == TurnPhase.ELIMINATED_NOTICE) {
            audio.playSfx("heart_lose")
            audio.haptic(strong = true)
            scheduleVfxClear()
        }

        if (resolved.turnPhase == TurnPhase.VICTORY) {
            recordMatchVictory(resolved)
        } else {
            audio.setScene(resolved.siteId, resolved.isLateGameIntensity)
            scheduleBotIfNeeded()
        }
    }

    private suspend fun animateDisplacement(playerId: Int, fromTile: Int, toTile: Int, isTeleport: Boolean) {
        if (fromTile == toTile) return
        if (isTeleport || abs(toTile - fromTile) > 6) {
            val dur = scaled(650L)
            _uiState.update {
                it.copy(
                    hoppingPlayerId = playerId,
                    pawnHopAnim = PawnHopAnim(
                        playerId = playerId,
                        fromTile = fromTile,
                        toTile = toTile,
                        durationMs = dur,
                        targetDestinationTile = toTile,
                        isTeleport = true
                    ),
                    pawnTileOverrides = it.pawnTileOverrides + (playerId to toTile)
                )
            }
            audio.playSfx("portal_warp")
            delay(dur)
        } else {
            val step = if (toTile > fromTile) 1 else -1
            var prev = fromTile
            val dur = scaled(260L)
            val path = mutableListOf(fromTile)
            var t = fromTile + step
            while (if (step > 0) t <= toTile else t >= toTile) {
                _uiState.update {
                    it.copy(
                        hoppingPlayerId = playerId,
                        pawnHopAnim = PawnHopAnim(
                            playerId = playerId,
                            fromTile = prev,
                            toTile = t,
                            durationMs = dur,
                            targetDestinationTile = toTile,
                            trailTiles = path.toList()
                        ),
                        pawnTileOverrides = it.pawnTileOverrides + (playerId to prev)
                    )
                }
                audio.playSfx("pawn_hop", hopStep = path.size.coerceAtMost(8))
                delay(dur)
                path.add(t)
                prev = t
                t += step
                delay(scaled(40L))
            }
        }
    }

    fun selectEventChoice(choiceId: String, fromBot: Boolean = false) {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.CHOICE_PENDING) return
        if (current.activePlayer?.isBot == true && !fromBot) return

        val preTiles = current.players.associate { it.id to it.tileIndex }
        val resolved = GameEngine.resolveChoiceCard(current, choiceId)
        val changedAfterChoice = resolved.players.any { p -> preTiles[p.id] != p.tileIndex }
        if (changedAfterChoice) {
            cardMoveOriginByPlayer = preTiles
        }
        audio.playSfx(if (resolved.pendingCard?.combos?.isNotEmpty() == true) "combo_trigger" else "card_flip")
        _uiState.update {
            it.copy(
                gameState = resolved,
                pawnTileOverrides = if (changedAfterChoice) preTiles else emptyMap()
            )
        }
        scheduleVfxClear()
        scheduleBotIfNeeded()
    }

    fun rerollCurrentCard() {
        val current = _uiState.value.gameState
        if (current.turnPhase != TurnPhase.RESOLVING_CARD || current.adRerollUsedThisTurn) return
        if (current.activePlayer?.isBot == true) return
        val baseTiles = current.pendingCard?.preEventSnapshot?.players?.associate { it.id to it.tileIndex }
            ?: cardMoveOriginByPlayer.ifEmpty { current.players.associate { it.id to it.tileIndex } }
        val rerolled = GameEngine.rerollPendingCard(current)
        if (rerolled !== current) {
            val changed = rerolled.players.any { p -> baseTiles[p.id] != p.tileIndex }
            cardMoveOriginByPlayer = if (changed && rerolled.turnPhase == TurnPhase.RESOLVING_CARD) baseTiles else emptyMap()
            audio.playSfx("unlock_chime")
            audio.haptic(strong = true)
            _uiState.update {
                it.copy(
                    gameState = rerolled,
                    pawnTileOverrides = if (cardMoveOriginByPlayer.isNotEmpty()) baseTiles else emptyMap()
                )
            }
            showToast("Card re-rolled into ${rerolled.pendingCard?.event?.title ?: "a new blessing"}!")
            scheduleVfxClear()
        }
    }

    fun showExternalToast(message: String) {
        showToast(message)
    }

    fun reviveActivePlayer() {
        val current = _uiState.value.gameState
        val actor = current.activePlayer ?: return
        val revived = GameEngine.revivePlayer(current, current.activePlayerIndex)
        if (revived !== current) {
            audio.playSfx("unlock_chime")
            audio.haptic(strong = true)
            _uiState.update { it.copy(gameState = revived) }
            showToast("${actor.name} revived with 1 Heart & 2-turn Shield!")
            scheduleVfxClear()
        }
    }

    fun continueFromCard(fromBot: Boolean = false) {
        val ui = _uiState.value
        val current = ui.gameState
        if (current.turnPhase != TurnPhase.RESOLVING_CARD && current.turnPhase != TurnPhase.ELIMINATED_NOTICE) return
        if (current.activePlayer?.isBot == true && !fromBot) return
        if (ui.isAnimatingMove) return

        audio.playSfx("ui_tap")
        val movedEntries = if (cardMoveOriginByPlayer.isNotEmpty() && current.turnPhase == TurnPhase.RESOLVING_CARD) {
            current.players.mapNotNull { p ->
                val old = cardMoveOriginByPlayer[p.id]
                if (old != null && old != p.tileIndex) Triple(p.id, old, p.tileIndex) else null
            }
        } else emptyList()
        cardMoveOriginByPlayer = emptyMap()

        if (movedEntries.isEmpty()) {
            advanceAfterCard(current, previousActiveIndex = current.activePlayerIndex)
            return
        }

        // Dismiss modal first, animate every card-caused pawn movement visibly on the board, then advance!
        val nextPreview = current.copy(pendingCard = null)
        turnAnimJob?.cancel()
        turnAnimJob = viewModelScope.launch {
            _uiState.update { it.copy(isAnimatingMove = true, gameState = nextPreview) }
            val multiMove = movedEntries.size > 1
            movedEntries.forEach { (pid, fromTile, toTile) ->
                animateDisplacement(pid, fromTile, toTile, isTeleport = multiMove || abs(toTile - fromTile) > 6)
            }
            delay(scaled(380L))
            val settledState = _uiState.value.gameState
            _uiState.update {
                it.copy(
                    isAnimatingMove = false,
                    hoppingPlayerId = null,
                    hopBounceFraction = 0f,
                    pawnHopAnim = null,
                    pawnTileOverrides = emptyMap(),
                    trailTiles = emptyList(),
                    targetBeaconTile = null
                )
            }
            // Carry over card metadata (kind & deferredTileLanding) into post-animation routing
            val carrierState = settledState.copy(
                pendingCard = current.pendingCard,
                deferredTileLanding = current.deferredTileLanding
            )
            advanceAfterCard(carrierState, previousActiveIndex = current.activePlayerIndex)
        }
    }

    private fun advanceAfterCard(stateAfterCard: GameState, previousActiveIndex: Int) {
        val active = stateAfterCard.activePlayer
        val kind = stateAfterCard.pendingCard?.kind
        val isElimNotice = stateAfterCard.turnPhase == TurnPhase.ELIMINATED_NOTICE

        // 1. After Campfire Bazaar, resolve the actual landed tile (also checking Temple Awakens if Press On +2 crossed it!)
        if (!isElimNotice && stateAfterCard.deferredTileLanding && active != null && active.hearts > 0) {
            val (templeChecked, templeMsg) = GameEngine.checkTempleAwakens(
                stateAfterCard.copy(pendingCard = null, deferredTileLanding = false),
                stateAfterCard.activePlayerIndex,
                active.tileIndex
            )
            if (templeMsg != null) {
                audio.playSfx("combo_trigger")
                audio.haptic(strong = true)
                showToast(templeMsg)
            }
            resolveAndPresentTileLanding(templeChecked)
            return
        }

        // 2. After a regular Tile Event card, trigger Jungle Clash if an alive rival shares the same tile!
        if (!isElimNotice && kind == PendingCardKind.TILE_EVENT && active != null && active.hearts > 0 && !active.isEliminated) {
            val clashTarget = GameEngine.findClashTarget(stateAfterCard, stateAfterCard.activePlayerIndex, active.tileIndex)
            if (clashTarget != null) {
                val clashState = GameEngine.buildJungleClashState(stateAfterCard, clashTarget)
                audio.playSfx("backstab_slash")
                audio.haptic(strong = true)
                _uiState.update { it.copy(gameState = clashState, pawnTileOverrides = emptyMap()) }
                scheduleBotIfNeeded()
                return
            }
        }

        // 3. Otherwise finish turn cleanly
        val next = GameEngine.finishTurn(stateAfterCard)
        _uiState.update { it.copy(gameState = next, pawnTileOverrides = emptyMap()) }
        if (next.turnPhase == TurnPhase.VICTORY) {
            recordMatchVictory(next)
        } else {
            if (next.activePlayerIndex != previousActiveIndex) audio.playSfx("turn_change")
            audio.setScene(next.siteId, next.isLateGameIntensity)
            scheduleBotIfNeeded()
        }
    }

    private fun recordMatchVictory(gs: GameState) {
        cancelActiveMatchJobs()
        audio.playSfx("victory_fanfare")
        audio.haptic(strong = true)
        val winner = gs.players.firstOrNull { it.id == gs.winnerId }
            ?: gs.players.filter { !it.isEliminated }.maxByOrNull { it.tileIndex }
            ?: gs.players.maxByOrNull { it.tileIndex }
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
        _uiState.update {
            it.copy(
                screen = AppScreen.VICTORY,
                victoryGoldDoubled = false,
                pawnHopAnim = null,
                pawnTileOverrides = emptyMap(),
                trailTiles = emptyList(),
                targetBeaconTile = null,
                isAnimatingMove = false,
                hoppingPlayerId = null
            )
        }
    }

    fun doubleVictoryGold() {
        val st = _uiState.value
        val bonus = st.gameState.matchGoldEarnedForBank
        if (st.screen != AppScreen.VICTORY || st.victoryGoldDoubled || bonus <= 0) return
        _uiState.update { it.copy(victoryGoldDoubled = true) }
        viewModelScope.launch { repository.addBonusGold(bonus) }
        audio.playSfx("gold_collect")
        audio.haptic(strong = true)
        showToast("2× Gold claimed! +$bonus bonus G banked.")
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
                    // If somehow an eliminated bot ever reached here, advance immediately
                    if (actor.isEliminated || actor.hearts <= 0) {
                        val next = GameEngine.finishTurn(_uiState.value.gameState)
                        _uiState.update { it.copy(gameState = next) }
                        if (next.turnPhase == TurnPhase.VICTORY) recordMatchVictory(next) else scheduleBotIfNeeded()
                        return@launch
                    }

                    // Natural pause so players notice the turn handoff and camera glide
                    delay(scaled(1150L))

                    // Consider bot active ability
                    val freshActor = _uiState.value.gameState.activePlayer ?: return@launch
                    if (freshActor.activeCooldown == 0 &&
                        !freshActor.hasStatus(StatusType.SILENCED) &&
                        freshActor.botDifficulty == BotDifficulty.TACTICAL &&
                        Random.nextFloat() < 0.45f
                    ) {
                        triggerActiveAbility()
                        delay(scaled(1350L))
                        // Wait if Mapmaker's shortcut animated a pawn shift
                        while (_uiState.value.isAnimatingMove) delay(80L)
                    }

                    // Consider bot tactical action (Trap / Backstab / Obstruct)
                    val gsAfterAbility = _uiState.value.gameState
                    val tactic = GameEngine.decideAiPreRollAction(gsAfterAbility, gsAfterAbility.activePlayer ?: freshActor)
                    if (tactic != null) {
                        useTacticalAction(tactic.first, tactic.second, tactic.third, TrapType.entries.random())
                        delay(scaled(1450L))
                        while (_uiState.value.isAnimatingMove) delay(80L)
                    }
                    rollDice()
                }
                TurnPhase.DOUBLES_CHOICE -> {
                    delay(scaled(1150L))
                    val cur = _uiState.value.gameState
                    val doubles = cur.pendingDoublesChoice ?: return@launch
                    val pickFull = GameEngine.chooseBotDoublesMove(cur, cur.activePlayer ?: actor, doubles)
                    _uiState.update { st ->
                        st.copy(
                            gameState = st.gameState.copy(
                                pendingDoublesChoice = st.gameState.pendingDoublesChoice?.copy(botPickFull = pickFull)
                            )
                        )
                    }
                    delay(scaled(750L))
                    selectDoublesChoice(useFull = pickFull, fromBot = true)
                }
                TurnPhase.CHOICE_PENDING -> {
                    // Give players time to read the dilemma card & options after 480ms flip
                    delay(scaled(2200L))
                    val cur = _uiState.value.gameState
                    val event = cur.pendingCard?.event ?: return@launch
                    val pick = GameEngine.chooseAiChoice(event, cur.activePlayer ?: actor, cur)
                    // Highlight the bot's chosen option briefly before resolving
                    _uiState.update { st ->
                        st.copy(
                            gameState = st.gameState.copy(
                                pendingCard = st.gameState.pendingCard?.copy(botSelectedChoiceId = pick)
                            )
                        )
                    }
                    delay(scaled(1050L))
                    selectEventChoice(pick, fromBot = true)
                }
                TurnPhase.RESOLVING_CARD -> {
                    val hasCombos = gs.pendingCard?.combos?.isNotEmpty() == true
                    delay(scaled(if (hasCombos) 3400L else 2600L))
                    continueFromCard(fromBot = true)
                }
                TurnPhase.ELIMINATED_NOTICE -> {
                    delay(scaled(2500L))
                    continueFromCard(fromBot = true)
                }
                else -> Unit
            }
        }
    }

    private fun scheduleVfxClear() {
        vfxClearJob?.cancel()
        vfxClearJob = viewModelScope.launch {
            delay(scaled(2200L))
            _uiState.update { st -> st.copy(gameState = st.gameState.copy(activeVfx = null)) }
        }
        popupsClearJob?.cancel()
        popupsClearJob = viewModelScope.launch {
            delay(scaled(2000L))
            _uiState.update { st -> st.copy(gameState = st.gameState.copy(floatingPopups = emptyList())) }
        }
    }

    private fun showToast(message: String) {
        toastClearJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastClearJob = viewModelScope.launch {
            delay(scaled(3000L).coerceAtLeast(1800L))
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
}
