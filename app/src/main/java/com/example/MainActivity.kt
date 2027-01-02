package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobManager
import com.example.domain.model.AppScreen
import com.example.domain.model.ExpeditionSites
import com.example.domain.model.PlayMode
import com.example.domain.model.TurnPhase
import com.example.engine.GameEngine
import com.example.ui.GameViewModel
import com.example.domain.model.ExplorerType
import com.example.ui.components.CarvedWoodPanel
import com.example.ui.components.DailyChestDialog
import com.example.ui.components.EliminationModal
import com.example.ui.components.EventCardModal
import com.example.ui.components.HowToPlayDialog
import com.example.ui.components.JewelActionButton
import com.example.ui.components.MatchHistoryDialog
import com.example.ui.components.MatchLogDialog
import com.example.ui.components.PlayerInspectDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.TacticsActionDialog
import com.example.ui.components.VaultDialog
import com.example.ui.components.siteBoardArtRes
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MainBoardScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.VictoryScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.EmeraldWildsTheme
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import kotlin.math.sqrt

class MainActivity : ComponentActivity(), SensorEventListener {

    private val viewModel: GameViewModel by viewModels()
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        AdMobManager.initializeWithConsent(this)

        setContent {
            EmeraldWildsTheme {
                EmeraldWildsApp(
                    viewModel = viewModel,
                    onWatchAdReroll = {
                        AdMobManager.showRewardedAd(
                            activity = this@MainActivity,
                            onRewarded = { viewModel.rerollCurrentCard() },
                            onUnavailable = { msg -> viewModel.showExternalToast(msg) }
                        )
                    },
                    onWatchAdSiteTrial = { siteId ->
                        AdMobManager.showRewardedAd(
                            activity = this@MainActivity,
                            onRewarded = { viewModel.grantSiteTrial(siteId) },
                            onUnavailable = { msg -> viewModel.showExternalToast(msg) }
                        )
                    },
                    onWatchAdRevive = {
                        AdMobManager.showRewardedAd(
                            activity = this@MainActivity,
                            onRewarded = { viewModel.reviveActivePlayer() },
                            onUnavailable = { msg -> viewModel.showExternalToast(msg) }
                        )
                    },
                    onShowInterstitial = { onDone ->
                        AdMobManager.showInterstitialIfReady(
                            activity = this@MainActivity,
                            onComplete = onDone
                        )
                    },
                    onWatchAdDoubleGold = {
                        AdMobManager.showRewardedAd(
                            activity = this@MainActivity,
                            onRewarded = { viewModel.doubleVictoryGold() },
                            onUnavailable = { msg -> viewModel.showExternalToast(msg) }
                        )
                    },
                    onWatchAdDailyBonus = {
                        AdMobManager.showRewardedAd(
                            activity = this@MainActivity,
                            onRewarded = { viewModel.claimDailyChestAdBonus() },
                            onUnavailable = { msg -> viewModel.showExternalToast(msg) }
                        )
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHostResume()
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onHostPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > 2.35f && now - lastShakeTime > 1200L) {
            lastShakeTime = now
            val ui = viewModel.uiState.value
            if (ui.screen == AppScreen.GAME &&
                ui.playMode != PlayMode.TABLETOP_FLAT &&
                ui.gameState.turnPhase == TurnPhase.PRE_ROLL &&
                !ui.isDiceRolling &&
                !ui.isAnimatingMove &&
                ui.gameState.activePlayer?.isBot == false &&
                ui.gameState.activePlayer?.isEliminated == false
            ) {
                viewModel.rollDice()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

@Composable
fun EmeraldWildsApp(
    viewModel: GameViewModel,
    onWatchAdReroll: () -> Unit = {},
    onWatchAdSiteTrial: (String) -> Unit = {},
    onWatchAdRevive: () -> Unit = {},
    onWatchAdDoubleGold: () -> Unit = {},
    onWatchAdDailyBonus: () -> Unit = {},
    onShowInterstitial: (() -> Unit) -> Unit = { it() }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by viewModel.userProgress.collectAsStateWithLifecycle()
    val recentMatches by viewModel.recentMatches.collectAsStateWithLifecycle()
    val todayEpoch = viewModel.currentEpochDay()

    // Auto-open the visual How to Play guide once on a brand-new player's first match
    var hasAutoShownGuide by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.screen, progress.totalMatches) {
        if (uiState.screen == AppScreen.GAME && progress.totalMatches == 0 && !hasAutoShownGuide) {
            hasAutoShownGuide = true
            viewModel.setHowToPlayVisible(true)
        }
    }

    // Proper Back navigation across custom screen states
    BackHandler(
        enabled = uiState.screen != AppScreen.TITLE ||
            uiState.showMatchHistoryDialog ||
            uiState.showVaultDialog ||
            uiState.showDailyChestDialog
    ) {
        when {
            uiState.showVaultDialog -> viewModel.setVaultVisible(false)
            uiState.showDailyChestDialog -> viewModel.setDailyChestVisible(false)
            uiState.inspectedPlayerId != null -> viewModel.inspectPlayer(null)
            uiState.showMatchHistoryDialog -> viewModel.setMatchHistoryVisible(false)
            uiState.showTacticsSheet -> viewModel.setTacticsSheetVisible(false)
            uiState.showSettingsDialog -> viewModel.setSettingsVisible(false)
            uiState.showHowToPlayDialog -> viewModel.setHowToPlayVisible(false)
            uiState.showMatchLogDialog -> viewModel.setMatchLogVisible(false)
            uiState.showPauseMenu -> viewModel.setPauseMenuVisible(false)
            uiState.screen == AppScreen.GAME -> viewModel.setPauseMenuVisible(true)
            uiState.screen == AppScreen.LOBBY -> viewModel.navigateTo(AppScreen.TITLE)
            uiState.screen == AppScreen.VICTORY -> viewModel.navigateTo(AppScreen.LOBBY)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = uiState.screen,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))) togetherWith
                    fadeOut(tween(150))
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                AppScreen.TITLE -> TitleScreen(
                    progress = progress,
                    canClaimDailyFree = progress.canClaimDailyFree(todayEpoch),
                    canClaimDailyAdBonus = progress.canClaimDailyAdBonus(todayEpoch),
                    onPlayClick = { viewModel.navigateTo(AppScreen.LOBBY) },
                    onVaultClick = { viewModel.setVaultVisible(true) },
                    onSitesClick = { viewModel.navigateTo(AppScreen.LOBBY) },
                    onDailyChestClick = { viewModel.setDailyChestVisible(true) },
                    onHowToPlayClick = { viewModel.setHowToPlayVisible(true) },
                    onSettingsClick = { viewModel.setSettingsVisible(true) },
                    onHistoryClick = { viewModel.setMatchHistoryVisible(true) }
                )

                AppScreen.LOBBY -> LobbyScreen(
                    uiState = uiState,
                    progress = progress,
                    onBack = { viewModel.navigateTo(AppScreen.TITLE) },
                    onSettings = { viewModel.setSettingsVisible(true) },
                    onAddConfiguredSeat = viewModel::addConfiguredSeat,
                    onUpdateSeatConfig = viewModel::updateSeatConfig,
                    onRemoveSeat = viewModel::removeSeat,
                    onSelectOrUnlockSite = viewModel::selectOrUnlockSite,
                    onWatchAdSiteTrial = onWatchAdSiteTrial,
                    onToggleExactRoll = viewModel::toggleExactRoll,
                    onSelectPlayMode = viewModel::setPlayMode,
                    onSelectMatchLength = viewModel::setMatchLength,
                    onSelectGameSpeed = viewModel::setGameSpeed,
                    onStartExpedition = viewModel::startNewExpedition
                )

                AppScreen.GAME -> MainBoardScreen(
                    uiState = uiState,
                    onRollDice = viewModel::rollDice,
                    onOpenTactics = { viewModel.setTacticsSheetVisible(true) },
                    onUseAbility = viewModel::triggerActiveAbility,
                    onOpenMenu = { viewModel.setPauseMenuVisible(true) },
                    onOpenLog = { viewModel.setMatchLogVisible(true) },
                    onCycleSpeed = viewModel::cycleGameSpeed,
                    onTogglePlayMode = viewModel::togglePlayMode,
                    onSelectDoublesChoice = viewModel::selectDoublesChoice,
                    onInspectPlayer = viewModel::inspectPlayer,
                    onPeekTile = viewModel::peekTile,
                    equippedDiceSkin = progress.equippedDiceSkin,
                    equippedHopTrail = progress.equippedHopTrail,
                    onSelectGearTooltip = viewModel::selectGearTooltip
                )

                AppScreen.VICTORY -> VictoryScreen(
                    gameState = uiState.gameState,
                    progress = progress,
                    victoryGoldDoubled = uiState.victoryGoldDoubled,
                    onWatchAdDoubleGold = onWatchAdDoubleGold,
                    onPlayAgain = { onShowInterstitial { viewModel.startNewExpedition() } },
                    onBackToLobby = { onShowInterstitial { viewModel.navigateTo(AppScreen.LOBBY) } }
                )
            }
        }

        // In-Game Modals (automatically rotated 180° when a top-edge player is acting in Tabletop Flat Mode)
        if (uiState.screen == AppScreen.GAME) {
            val gs = uiState.gameState
            val site = ExpeditionSites.byId(gs.siteId)
            val actor = gs.activePlayer
            val topPlayers = GameEngine.splitTabletopPlayers(gs.players).first
            val rotateForTop = uiState.playMode == PlayMode.TABLETOP_FLAT &&
                actor != null &&
                topPlayers.any { it.id == actor.id }

            if ((gs.turnPhase == TurnPhase.CHOICE_PENDING || gs.turnPhase == TurnPhase.RESOLVING_CARD) &&
                gs.pendingCard != null
            ) {
                EventCardModal(
                    pending = gs.pendingCard,
                    site = site,
                    isChoiceMode = gs.turnPhase == TurnPhase.CHOICE_PENDING,
                    isBotTurn = actor?.isBot == true,
                    adRerollUsed = gs.adRerollUsedThisTurn,
                    rotate180 = rotateForTop,
                    isRelicHunter = actor?.explorer == ExplorerType.RELIC_HUNTER,
                    onSelectChoice = { choiceId -> viewModel.selectEventChoice(choiceId) },
                    onWatchAdReroll = onWatchAdReroll,
                    onContinue = { viewModel.continueFromCard() }
                )
            }

            if (gs.turnPhase == TurnPhase.ELIMINATED_NOTICE && gs.eliminationMessage != null) {
                EliminationModal(
                    message = gs.eliminationMessage,
                    isBotTurn = actor?.isBot == true,
                    canRevive = actor != null && !actor.isBot && !actor.hasUsedRevive,
                    rotate180 = rotateForTop,
                    onWatchAdRevive = onWatchAdRevive,
                    onContinue = { viewModel.continueFromCard() }
                )
            }

            if (uiState.showTacticsSheet) {
                TacticsActionDialog(
                    gameState = gs,
                    rotate180 = rotateForTop,
                    onExecute = viewModel::useTacticalAction,
                    onDismiss = { viewModel.setTacticsSheetVisible(false) }
                )
            }

            uiState.inspectedPlayerId?.let { pid ->
                gs.players.firstOrNull { it.id == pid }?.let { target ->
                    val rotateForInspected = uiState.playMode == PlayMode.TABLETOP_FLAT &&
                        topPlayers.any { it.id == target.id }
                    PlayerInspectDialog(
                        player = target,
                        rotate180 = rotateForInspected,
                        onDismiss = { viewModel.inspectPlayer(null) }
                    )
                }
            }

            if (uiState.showPauseMenu) {
                PauseMenuDialog(
                    playMode = uiState.playMode,
                    onResume = { viewModel.setPauseMenuVisible(false) },
                    onTogglePlayMode = {
                        viewModel.togglePlayMode()
                        viewModel.setPauseMenuVisible(false)
                    },
                    onSettings = {
                        viewModel.setPauseMenuVisible(false)
                        viewModel.setSettingsVisible(true)
                    },
                    onHowToPlay = {
                        viewModel.setPauseMenuVisible(false)
                        viewModel.setHowToPlayVisible(true)
                    },
                    onLobby = { viewModel.navigateTo(AppScreen.LOBBY) }
                )
            }
        }

        if (uiState.showSettingsDialog) {
            SettingsDialog(
                progress = progress,
                exactRoll = uiState.exactRollRequired,
                gameSpeed = uiState.gameSpeed,
                onToggleMusic = { viewModel.updateAudioSettings(music = it) },
                onToggleSfx = { viewModel.updateAudioSettings(sfx = it) },
                onToggleHaptics = { viewModel.updateAudioSettings(haptics = it) },
                onToggleExactRoll = viewModel::toggleExactRoll,
                onSelectSpeed = viewModel::setGameSpeed,
                onDismiss = { viewModel.setSettingsVisible(false) }
            )
        }

        if (uiState.showHowToPlayDialog) {
            val activeSiteId = if (uiState.screen == AppScreen.GAME) uiState.gameState.siteId else uiState.selectedSiteId
            HowToPlayDialog(
                siteArtRes = siteBoardArtRes(activeSiteId),
                onDismiss = { viewModel.setHowToPlayVisible(false) }
            )
        }

        if (uiState.showMatchLogDialog) {
            MatchLogDialog(
                logs = uiState.gameState.recentLog,
                players = uiState.gameState.players,
                onDismiss = { viewModel.setMatchLogVisible(false) }
            )
        }

        if (uiState.showMatchHistoryDialog) {
            MatchHistoryDialog(
                matches = recentMatches,
                onDismiss = { viewModel.setMatchHistoryVisible(false) }
            )
        }

        if (uiState.showVaultDialog) {
            VaultDialog(
                progress = progress,
                onBuyOrEquipDice = viewModel::buyOrEquipDiceSkin,
                onBuyOrEquipTrail = viewModel::buyOrEquipHopTrail,
                onDismiss = { viewModel.setVaultVisible(false) }
            )
        }

        if (uiState.showDailyChestDialog) {
            DailyChestDialog(
                canClaimFree = progress.canClaimDailyFree(todayEpoch),
                canClaimAdBonus = progress.canClaimDailyAdBonus(todayEpoch),
                bankedGold = progress.bankedGold,
                onClaimFree = viewModel::claimDailyChestFree,
                onWatchAdBonus = onWatchAdDailyBonus,
                onDismiss = { viewModel.setDailyChestVisible(false) }
            )
        }

        // Subtle floating notification toast
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            uiState.toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MahoganyDark.copy(alpha = 0.96f))
                        .border(1.5.dp, BrightGold, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentLight,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PauseMenuDialog(
    playMode: PlayMode,
    onResume: () -> Unit,
    onTogglePlayMode: () -> Unit,
    onSettings: () -> Unit,
    onHowToPlay: () -> Unit,
    onLobby: () -> Unit
) {
    val isTabletop = playMode == PlayMode.TABLETOP_FLAT
    Dialog(onDismissRequest = onResume) {
        CarvedWoodPanel(cornerRadius = 20.dp, borderColor = BrightGold, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("EXPEDITION PAUSED", style = MaterialTheme.typography.headlineMedium, color = BrightGold)
                JewelActionButton(text = "RESUME", onClick = onResume, modifier = Modifier.fillMaxWidth())
                JewelActionButton(
                    text = if (isTabletop) "SWITCH TO HANDHELD" else "SWITCH TO TABLETOP",
                    leadingIcon = if (isTabletop) Icons.Rounded.Smartphone else Icons.Rounded.Dashboard,
                    isGoldStyle = true,
                    onClick = onTogglePlayMode,
                    modifier = Modifier.fillMaxWidth()
                )
                JewelActionButton(text = "SETTINGS", isGoldStyle = true, onClick = onSettings, modifier = Modifier.fillMaxWidth())
                JewelActionButton(text = "EXPEDITION GUIDE", isGoldStyle = true, onClick = onHowToPlay, modifier = Modifier.fillMaxWidth())
                JewelActionButton(text = "EXIT TO LOBBY", isGoldStyle = true, onClick = onLobby, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
