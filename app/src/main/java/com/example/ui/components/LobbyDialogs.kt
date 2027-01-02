package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.BotDifficulty
import com.example.domain.model.ExplorerType
import com.example.domain.model.GameSpeed
import com.example.domain.model.LobbySeatConfig
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentLight
import com.example.ui.theme.ParchmentMid
import com.example.ui.theme.RubyHazard

/**
 * Carved modal dialog used both to edit an existing party seat and to configure a new seat
 * immediately when tapping "+ ADD EXPLORER".
 */
@Composable
fun EditExplorerDialog(
    editingSeat: LobbySeatConfig?,
    allSeats: List<LobbySeatConfig>,
    canRemove: Boolean,
    onSave: (name: String, explorer: ExplorerType, isBot: Boolean, difficulty: BotDifficulty) -> Unit,
    onRemove: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val isCreating = editingSeat == null
    val defaultExplorer = remember(editingSeat, allSeats) {
        editingSeat?.explorer
            ?: ExplorerType.entries.firstOrNull { exp -> allSeats.none { it.explorer == exp } }
            ?: ExplorerType.entries.first()
    }
    var selectedExplorer by remember(editingSeat) { mutableStateOf(defaultExplorer) }
    var isBot by remember(editingSeat) { mutableStateOf(editingSeat?.isBot ?: false) }
    var botDifficulty by remember(editingSeat) { mutableStateOf(editingSeat?.botDifficulty ?: BotDifficulty.TACTICAL) }
    var name by remember(editingSeat) {
        mutableStateOf(
            editingSeat?.name ?: nextAutoSeatName(allSeats, isBot = false, excludeSlot = -1)
        )
    }

    fun switchMode(nextIsBot: Boolean, nextDifficulty: BotDifficulty) {
        val isAutoPlayer = name.matches(Regex("P\\d+"))
        val isAutoBot = name.matches(Regex("Bot \\d+"))
        if (nextIsBot && isAutoPlayer) {
            name = nextAutoSeatName(allSeats, isBot = true, excludeSlot = editingSeat?.slotIndex ?: -1)
        } else if (!nextIsBot && isAutoBot) {
            name = nextAutoSeatName(allSeats, isBot = false, excludeSlot = editingSeat?.slotIndex ?: -1)
        }
        isBot = nextIsBot
        botDifficulty = nextDifficulty
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = BrightGold,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCreating) "ADD EXPLORER" else "EDIT EXPLORER",
                        style = MaterialTheme.typography.titleLarge,
                        color = BrightGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("edit_explorer_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = ParchmentLight
                        )
                    }
                }

                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(12) },
                    label = { Text("SEAT NAME", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrightGold,
                        unfocusedBorderColor = CarvedBronze,
                        focusedTextColor = ParchmentLight,
                        unfocusedTextColor = ParchmentLight,
                        focusedLabelColor = BrightGold,
                        unfocusedLabelColor = ParchmentMid,
                        cursorColor = BrightGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_explorer_name_input")
                )

                // Role Segmented Pills: HUMAN | EASY BOT | SMART BOT
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoleChoiceChip(
                        label = "HUMAN",
                        selected = !isBot,
                        accent = EmeraldGlow,
                        onClick = { switchMode(false, BotDifficulty.TACTICAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("role_chip_human")
                    )
                    RoleChoiceChip(
                        label = "EASY BOT",
                        selected = isBot && botDifficulty == BotDifficulty.EASY,
                        accent = Color(0xFFFFC16B),
                        onClick = { switchMode(true, BotDifficulty.EASY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("role_chip_easy_bot")
                    )
                    RoleChoiceChip(
                        label = "SMART BOT",
                        selected = isBot && botDifficulty == BotDifficulty.TACTICAL,
                        accent = Color(0xFFFF914D),
                        onClick = { switchMode(true, BotDifficulty.TACTICAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("role_chip_smart_bot")
                    )
                }

                // 2x3 Visual Explorer Picker Grid
                Text(
                    text = "CHOOSE EXPLORER",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExplorerType.entries.chunked(3).forEach { rowExplorers ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowExplorers.forEach { explorer ->
                                val isSelected = selectedExplorer == explorer
                                val holder = allSeats.firstOrNull {
                                    it.explorer == explorer && it.slotIndex != editingSeat?.slotIndex
                                }
                                val portraitRes = explorerPortraitRes(explorer)
                                val previewPainter = if (LocalInspectionMode.current) {
                                    painterResource(portraitRes)
                                } else null

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.92f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MahoganyDark.copy(alpha = 0.85f))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.2.dp,
                                            color = if (isSelected) BrightGold else explorer.accentColor.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedExplorer = explorer }
                                        .testTag("picker_explorer_${explorer.id}")
                                ) {
                                    AsyncImage(
                                        model = portraitRes,
                                        contentDescription = explorer.displayName,
                                        placeholder = previewPainter,
                                        error = previewPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 4.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = explorer.displayName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) BrightGold else ParchmentLight,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (holder != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(MahoganyDark.copy(alpha = 0.92f))
                                                .border(1.dp, CarvedBronze, RoundedCornerShape(5.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = holder.name.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrightGold,
                                                maxLines = 1
                                            )
                                        }
                                    } else if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(BrightGold)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "PICKED",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MahoganyDark,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Explorer Traits Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(1.dp, selectedExplorer.accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = selectedExplorer.displayName.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Passive: ${selectedExplorer.passiveDesc}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Active (${selectedExplorer.activeCooldownTurns}T): ${selectedExplorer.activeName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlow,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isCreating && canRemove) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RubyHazard.copy(alpha = 0.18f))
                                .border(1.5.dp, RubyHazard, RoundedCornerShape(12.dp))
                                .clickable(onClick = onRemove)
                                .testTag("edit_explorer_remove"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove player",
                                tint = RubyHazard
                            )
                        }
                    }
                    JewelActionButton(
                        text = "CANCEL",
                        isGoldStyle = true,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                    JewelActionButton(
                        text = if (isCreating) "ADD SEAT" else "SAVE",
                        onClick = { onSave(name, selectedExplorer, isBot, botDifficulty) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_explorer_save")
                    )
                }
            }
        }
    }
}

/**
 * Compact carved dialog housing Exact Roll finish toggle and Game Speed selector.
 */
@Composable
fun MatchRulesTuneDialog(
    exactRollRequired: Boolean,
    gameSpeed: GameSpeed,
    onToggleExactRoll: () -> Unit,
    onSelectSpeed: (GameSpeed) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CarvedWoodPanel(
            cornerRadius = 20.dp,
            borderColor = BrightGold,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "MATCH RULES",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = ParchmentLight
                        )
                    }
                }

                // Exact Roll Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .border(
                            width = 1.2.dp,
                            color = if (exactRollRequired) EmeraldGlow else CarvedBronze,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onToggleExactRoll)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("tune_exact_roll_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "EXACT ROLL FINISH",
                            style = MaterialTheme.typography.labelLarge,
                            color = ParchmentLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Must land squarely on the Temple tile to win.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentMid
                        )
                    }
                    Switch(
                        checked = exactRollRequired,
                        onCheckedChange = { onToggleExactRoll() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MahoganyDark,
                            checkedTrackColor = EmeraldGlow,
                            uncheckedThumbColor = ParchmentMid,
                            uncheckedTrackColor = MahoganyDark
                        )
                    )
                }

                // Game Speed Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "GAME SPEED",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GameSpeed.entries.forEach { sp ->
                            val selected = gameSpeed == sp
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) BrightGold.copy(alpha = 0.24f)
                                        else Color.Black.copy(alpha = 0.34f)
                                    )
                                    .border(
                                        width = if (selected) 1.8.dp else 1.dp,
                                        color = if (selected) BrightGold else CarvedBronze.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectSpeed(sp) }
                                    .testTag("tune_speed_${sp.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = sp.label.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) BrightGold else ParchmentMid,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                JewelActionButton(
                    text = "DONE",
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tune_done_button")
                )
            }
        }
    }
}

@Composable
private fun RoleChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.34f))
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) accent else CarvedBronze.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) Color.White else ParchmentMid,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

private fun nextAutoSeatName(
    seats: List<LobbySeatConfig>,
    isBot: Boolean,
    excludeSlot: Int
): String {
    val existing = seats.filter { it.slotIndex != excludeSlot }.map { it.name }.toSet()
    val prefix = if (isBot) "Bot " else "P"
    val num = (1..12).firstOrNull { "$prefix$it" !in existing } ?: (seats.size + 1)
    return "$prefix$num"
}
